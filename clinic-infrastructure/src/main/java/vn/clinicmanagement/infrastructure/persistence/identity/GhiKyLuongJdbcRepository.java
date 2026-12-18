package vn.clinicmanagement.infrastructure.persistence.identity;

import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.payroll.ports.GhiKyLuongRepository;
import vn.clinicmanagement.application.payroll.dto.KyLuongChotKiemTra;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public final class GhiKyLuongJdbcRepository implements GhiKyLuongRepository {
    private static final String KHAM_HOA_HONG = """
            OUTER APPLY (
                SELECT COUNT_BIG(*) AS visits
                FROM dbo.LuotKham l
                WHERE l.maBacSi = bl.maNhanVien AND l.isDeleted = 0
                  AND l.thoiGianTiepNhan >= ? AND l.thoiGianTiepNhan < ?
            ) AS commission
            """;

    private static final String TONG_HOP_CHAM_CONG = """
            OUTER APPLY (
                SELECT COUNT_BIG(*) AS totalRecords,
                       ISNULL(SUM(CASE WHEN cc.trangThai IN (N'VANG_MAT', N'NGHI_KHONG_PHEP') THEN 1 ELSE 0 END), 0) AS absentDays,
                       ISNULL(SUM(CASE WHEN cc.trangThai NOT IN (N'VANG_MAT', N'NGHI_KHONG_PHEP', N'NGHI_PHEP')
                                       THEN ISNULL(cc.soGioDiMuon, 0) + ISNULL(cc.soGioVeSom, 0) ELSE 0 END), 0) AS lateEarlyHours,
                       ISNULL(SUM(CASE WHEN cc.trangThai NOT IN (N'VANG_MAT', N'NGHI_KHONG_PHEP', N'NGHI_PHEP')
                                       THEN ISNULL(cc.soGioLam, 0) ELSE 0 END), 0) AS workedHours,
                       ISNULL(SUM(CASE WHEN cc.trangThai NOT IN (N'VANG_MAT', N'NGHI_KHONG_PHEP', N'NGHI_PHEP')
                                        AND (UPPER(ISNULL(ct.tenCa, N'')) LIKE N'%TRỰC%'
                                          OR UPPER(ISNULL(ct.tenCa, N'')) LIKE N'%TRUC%'
                                          OR UPPER(ISNULL(ct.tenCa, N'')) LIKE N'%ĐÊM%'
                                          OR UPPER(ISNULL(ct.tenCa, N'')) LIKE N'%DEM%')
                                       THEN 1 ELSE 0 END), 0) AS onCallShifts
                FROM dbo.ChamCong cc
                JOIN dbo.LichLamViec llv ON llv.id = cc.maLichLamViec AND llv.isDeleted = 0
                LEFT JOIN dbo.CaTruc ct ON ct.id = llv.maCaTruc
                WHERE llv.maNhanVien = bl.maNhanVien AND cc.isDeleted = 0
                  AND llv.ngayLamViec >= ? AND llv.ngayLamViec < ?
            ) AS attendance
            """;

    private static final String CHINH_SACH_KET_QUA_KHOP = """
            OUTER APPLY (
                SELECT TOP 1
                       cfg.donGiaLuotKham, cfg.soNgayCongChuan, cfg.soGioCongChuan,
                       cfg.heSoTangCa, cfg.phuCapCaTruc, cfg.thuongChuyenCan, cfg.tyLeBhxh
                FROM dbo.CauHinhThamSoLuong cfg
                WHERE cfg.isDeleted = 0 AND cfg.hoatDong = 1
                  AND (cfg.maVaiTro IS NULL OR EXISTS (
                       SELECT 1 FROM dbo.NhanVienVaiTro nvt
                       WHERE nvt.maNhanVien = bl.maNhanVien AND nvt.maVaiTro = cfg.maVaiTro AND nvt.isDeleted = 0))
                  AND (cfg.maKhoa IS NULL OR EXISTS (
                       SELECT 1 FROM dbo.NhanVienKhoa nk
                       WHERE nk.maNhanVien = bl.maNhanVien AND nk.maKhoa = cfg.maKhoa AND nk.isDeleted = 0))
                ORDER BY
                  CASE WHEN cfg.maVaiTro IS NOT NULL AND cfg.maKhoa IS NOT NULL THEN 0
                       WHEN cfg.maVaiTro IS NOT NULL THEN 1
                       WHEN cfg.maKhoa IS NOT NULL THEN 2
                       ELSE 3 END,
                  cfg.id
            ) AS policy
            """;

    private static final String DA_XAC_DINH_CHINH_SACH = """
            CROSS APPLY (VALUES (
                COALESCE(policy.donGiaLuotKham, CAST(30000 AS DECIMAL(18,2))),
                COALESCE(policy.soNgayCongChuan, CAST(26 AS DECIMAL(6,2))),
                COALESCE(policy.soGioCongChuan, CAST(208 AS DECIMAL(6,2))),
                COALESCE(policy.heSoTangCa, CAST(1.50 AS DECIMAL(6,2))),
                COALESCE(policy.phuCapCaTruc, CAST(0 AS DECIMAL(18,2))),
                COALESCE(policy.thuongChuyenCan, CAST(0 AS DECIMAL(18,2))),
                COALESCE(policy.tyLeBhxh, CAST(0 AS DECIMAL(6,4)))
            )) ruleValues(visitRate, stdDays, stdHours, otMul, shiftAllow, perfectBonus, bhxhRate)
            """;

    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    public GhiKyLuongJdbcRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = connections;
    }

    @Override
    public KetQua<Integer> tinhKyLuong(YearMonth month, int actorId) {
        return calculate(month, actorId, false);
    }

    @Override
    public KetQua<Integer> taoKyLuong(YearMonth month, int actorId) {
        return calculate(month, actorId, true);
    }

    private KetQua<Integer> calculate(YearMonth month, int actorId, boolean createOnly) {
        try (var phienMuonKetNoi = acquireTransaction()) {
            var c = phienMuonKetNoi.connection();
            if (!lockMonth(c, month)) {
                return KetQua.failure("PAYROLL_PERIOD_BUSY", "Kỳ lương đang được tính, vui lòng thử lại.");
            }
            Period existing = findPeriod(c, """
                    SELECT id, daChot, thang, nam FROM dbo.KyLuong
                    WHERE nam = ? AND thang = ? AND isDeleted = 0
                    """, month.getYear(), month.getMonthValue());
            int maKy;
            if (existing == null) {
                maKy = createPeriod(c, month, actorId);
            } else {
                if (createOnly) {
                    return KetQua.failure("PAYROLL_PERIOD_EXISTS", "Kỳ lương đã tồn tại. Chọn kỳ đó để xem hoặc tính lại.");
                }
                Period ky = lockPeriod(c, existing.id());
                if (ky == null) {
                    return KetQua.failure("PAYROLL_PERIOD_NOT_FOUND", "Không tìm thấy kỳ lương.");
                }
                if (ky.closed()) {
                    return locked();
                }
                maKy = ky.id();
            }
            insertMissingLines(c, maKy, actorId);
            refreshLines(c, month, maKy, actorId);
            return KetQua.success(maKy);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tính lương tháng " + month, ex);
        }
    }

    @Override
    public KetQua<Integer> capNhatTrangThaiKhoaKyLuong(int periodId, boolean closed, int actorId) {
        try (var phienMuonKetNoi = acquireTransaction()) {
            var c = phienMuonKetNoi.connection();
            Period ky = lockPeriod(c, periodId);
            if (ky == null) {
                return KetQua.failure("PAYROLL_PERIOD_NOT_FOUND", "Không tìm thấy kỳ lương.");
            }
            if (ky.closed() == closed) {
                return KetQua.failure("PAYROLL_PERIOD_STATE_UNCHANGED",
                        closed ? "Kỳ lương đã được chốt." : "Kỳ lương đang mở.");
            }
            if (closed) {
                return KetQua.failure("PAYROLL_CLOSE_CONFIRMATION_REQUIRED", "Vui lòng kiểm tra số nhân viên và tổng tiền rồi xác nhận chốt kỳ lương.");
            }
            try (var lenhTruyVan = c.prepareStatement("""
                    UPDATE dbo.KyLuong
                    SET daChot = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ?, version = version + 1
                    WHERE id = ? AND isDeleted = 0
                    """)) {
                lenhTruyVan.setBoolean(1, closed);
                lenhTruyVan.setInt(2, actorId);
                lenhTruyVan.setInt(3, periodId);
                if (lenhTruyVan.executeUpdate() != 1) {
                    return KetQua.failure("PAYROLL_PERIOD_NOT_FOUND", "Không tìm thấy kỳ lương.");
                }
            }
            return KetQua.success(periodId);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể cập nhật trạng thái kỳ lương.", ex);
        }
    }

    @Override
    public KetQua<KyLuongChotKiemTra> inspectClosing(int periodId) {
        try (var phienMuonKetNoi = acquireTransaction()) {
            return closingSnapshot(phienMuonKetNoi.connection(), periodId);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể kiểm tra dữ liệu trước khi chốt kỳ lương.", ex);
        }
    }

    @Override
    public KetQua<Integer> chotKyLuongDaXacNhan(int periodId, String confirmationToken, int actorId) {
        try (var phienMuonKetNoi = acquireTransaction()) {
            var c = phienMuonKetNoi.connection();
            var ketQua = closingSnapshot(c, periodId);
            if (ketQua.isFailure()) return KetQua.failure(ketQua.getErrorCode().orElseThrow(), ketQua.getError().orElseThrow().thongDiep());
            var anhChup = ketQua.valueOrThrow();
            if (!anhChup.nhanVienConThieu().isEmpty()) {
                return KetQua.failure("PAYROLL_EMPLOYEES_MISSING", "Còn " + anhChup.nhanVienConThieu().size()
                        + " nhân viên hoạt động chưa có dòng lương. Mở chi tiết và tính lại kỳ trước khi chốt.");
            }
            if (anhChup.soNhanVien() == 0) return KetQua.failure("PAYROLL_EMPTY", "Kỳ lương chưa có dòng lương, không thể chốt.");
            if (confirmationToken == null || confirmationToken.isBlank()) {
                return KetQua.failure("PAYROLL_CLOSE_CONFIRMATION_REQUIRED", "Vui lòng kiểm tra và xác nhận số nhân viên, tổng tiền trước khi chốt.");
            }
            if (!anhChup.maXacNhan().equals(confirmationToken)) {
                return KetQua.failure("PAYROLL_CLOSE_CHANGED", "Dữ liệu kỳ lương hoặc danh sách nhân viên đã thay đổi sau khi kiểm tra. Bấm Chốt kỳ để xem số liệu mới và xác nhận lại.");
            }
            try (var lenhTruyVan = c.prepareStatement("""
                    UPDATE dbo.KyLuong SET daChot=1, updatedAt=SYSUTCDATETIME(), updatedBy=?, version=version+1
                    WHERE id=? AND isDeleted=0 AND daChot=0
                    """)) {
                lenhTruyVan.setInt(1, actorId); lenhTruyVan.setInt(2, periodId);
                if (lenhTruyVan.executeUpdate() != 1) return KetQua.failure("PAYROLL_PERIOD_STATE_UNCHANGED", "Trạng thái kỳ lương đã thay đổi.");
            }
            return KetQua.success(periodId);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể xác nhận chốt kỳ lương.", ex);
        }
    }

    // Hold the period, active employee range and payroll rows until the enclosing transaction ends.
    // This prevents staff changes, added/deleted lines or wage adjustments racing the final check.
    private static KetQua<KyLuongChotKiemTra> closingSnapshot(Connection c, int periodId) throws SQLException {
        Period ky = lockPeriod(c, periodId);
        if (ky == null) return KetQua.failure("PAYROLL_PERIOD_NOT_FOUND", "Không tìm thấy kỳ lương.");
        if (ky.closed()) return KetQua.failure("PAYROLL_PERIOD_STATE_UNCHANGED", "Kỳ lương đã được chốt.");
        MessageDigest giaTriBam;
        try { giaTriBam = MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
        String ten2; java.time.LocalDate tu, to;
        try (var lenhTruyVan = c.prepareStatement("SELECT tenKy,tuNgay,denNgay,version FROM dbo.KyLuong WHERE id=?")) {
            lenhTruyVan.setInt(1, periodId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) return KetQua.failure("PAYROLL_PERIOD_NOT_FOUND", "Không tìm thấy kỳ lương.");
                ten2=ketQuaTruyVan.getString(1); tu=ketQuaTruyVan.getDate(2).toLocalDate(); to=ketQuaTruyVan.getDate(3).toLocalDate();
                tokenPart(giaTriBam, periodId); tokenPart(giaTriBam, ten2); tokenPart(giaTriBam, tu); tokenPart(giaTriBam, to); tokenPart(giaTriBam, ketQuaTruyVan.getLong(4));
            }
        }
        Map<Integer, KyLuongChotKiemTra.MissingEmployee> hoatDong2 = new LinkedHashMap<>();
        try (var lenhTruyVan = c.prepareStatement("""
                SELECT id,maNhanVien,LTRIM(RTRIM(CONCAT(ho,N' ',ten))),version
                FROM dbo.NhanVien WITH (HOLDLOCK) WHERE isDeleted=0 AND hoatDong=1 ORDER BY id
                """); var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) {
                int id=ketQuaTruyVan.getInt(1);
                hoatDong2.put(id, new KyLuongChotKiemTra.MissingEmployee(id,ketQuaTruyVan.getString(2),ketQuaTruyVan.getString(3)));
                tokenPart(giaTriBam, id); tokenPart(giaTriBam, ketQuaTruyVan.getLong(4));
            }
        }
        int soLuong=0; BigDecimal tong=BigDecimal.ZERO; Set<Integer> paid=new HashSet<>();
        try (var lenhTruyVan = c.prepareStatement("""
                SELECT id,maNhanVien,ISNULL(thucLinh,0),version FROM dbo.BangLuong WITH (HOLDLOCK)
                WHERE maKyLuong=? AND isDeleted=0 ORDER BY id
                """)) {
            lenhTruyVan.setInt(1, periodId);
            try (var ketQuaTruyVan=lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    if (!paid.add(ketQuaTruyVan.getInt(2))) return KetQua.failure("PAYROLL_DUPLICATE_EMPLOYEE", "Có nhân viên bị trùng dòng lương. Kiểm tra bảng lương trước khi chốt.");
                    soLuong++; tong=tong.add(ketQuaTruyVan.getBigDecimal(3));
                    for (int col=1;col<=4;col++) tokenPart(giaTriBam, ketQuaTruyVan.getObject(col));
                }
            }
        }
        var conThieu=hoatDong2.entrySet().stream().filter(e -> !paid.contains(e.getKey())).map(Map.Entry::getValue).toList();
        return KetQua.success(new KyLuongChotKiemTra(periodId,ten2,tu,to,soLuong,hoatDong2.size(),conThieu,tong,HexFormat.of().formatHex(giaTriBam.digest())));
    }

    private static void tokenPart(MessageDigest digest, Object value) {
        byte[] bytes=String.valueOf(value).getBytes(StandardCharsets.UTF_8);
        digest.update(java.nio.ByteBuffer.allocate(4).putInt(bytes.length).array()); digest.update(bytes);
    }

    @Override
    public KetQua<Integer> dieuChinhDongLuong(int lineId, BigDecimal allowance, BigDecimal commission,
                                  BigDecimal deduction, int actorId) {
        try (var phienMuonKetNoi = acquireTransaction()) {
            var c = phienMuonKetNoi.connection();
            Integer maKy = findLinePeriodId(c, lineId);
            Period ky = maKy == null ? null : lockPeriod(c, maKy);
            if (ky == null) {
                return KetQua.failure("PAYROLL_LINE_NOT_FOUND", "Không tìm thấy dòng lương.");
            }
            if (ky.closed()) {
                return locked();
            }
            String sql = """
                    UPDATE bl
                    SET tongPhuCap = amounts.allowance, tongThuLaoKham = amounts.fee, tongKhauTru = amounts.deduction,
                        phuCapThuCong = ?, thuLaoKhamThuCong = ?, khauTruThuCong = ?,
                        thucLinh = ISNULL(bl.luongCoBan, 0) * ISNULL(bl.heSoLuong, 1)
                                   + amounts.allowance + amounts.fee - amounts.deduction,
                        updatedAt = SYSUTCDATETIME(), updatedBy = ?, version = bl.version + 1
                    FROM dbo.BangLuong bl
                    JOIN dbo.NhanVien nv ON nv.id = bl.maNhanVien
                    """ + KHAM_HOA_HONG + TONG_HOP_CHAM_CONG + CHINH_SACH_KET_QUA_KHOP + DA_XAC_DINH_CHINH_SACH + """
                    CROSS APPLY (VALUES (
                        COALESCE(CAST(? AS DECIMAL(18,2)),
                                 ISNULL(nv.phuCap, 0)
                                 + CAST(ROUND((CASE WHEN attendance.workedHours > ruleValues.stdHours
                                                    THEN attendance.workedHours - ruleValues.stdHours ELSE 0 END)
                                              * (ISNULL(bl.luongCoBan, 0) / ruleValues.stdHours) * ruleValues.otMul, 0) AS DECIMAL(18,2))
                                 + attendance.onCallShifts * ruleValues.shiftAllow
                                 + CASE WHEN attendance.totalRecords > 0 AND attendance.absentDays = 0 AND attendance.lateEarlyHours = 0
                                        THEN ruleValues.perfectBonus ELSE 0 END),
                        COALESCE(CAST(? AS DECIMAL(18,2)), commission.visits * ruleValues.visitRate),
                        COALESCE(CAST(? AS DECIMAL(18,2)),
                                 CAST(ROUND((ISNULL(bl.luongCoBan, 0) / ruleValues.stdHours) * attendance.lateEarlyHours
                                          + (ISNULL(bl.luongCoBan, 0) / ruleValues.stdDays) * attendance.absentDays
                                          + ISNULL(bl.luongCoBan, 0) * ruleValues.bhxhRate, 0) AS DECIMAL(18,2)))
                    )) amounts(allowance, fee, deduction)
                    WHERE bl.id = ? AND bl.isDeleted = 0
                    """;
            try (var lenhTruyVan = c.prepareStatement(sql)) {
                lenhTruyVan.setBoolean(1, allowance != null);
                lenhTruyVan.setBoolean(2, commission != null);
                lenhTruyVan.setBoolean(3, deduction != null);
                lenhTruyVan.setInt(4, actorId);
                bindMonth(lenhTruyVan, 5, ky.month());
                bindMonth(lenhTruyVan, 7, ky.month());
                lenhTruyVan.setBigDecimal(9, allowance);
                lenhTruyVan.setBigDecimal(10, commission);
                lenhTruyVan.setBigDecimal(11, deduction);
                lenhTruyVan.setInt(12, lineId);
                if (lenhTruyVan.executeUpdate() != 1) {
                    return KetQua.failure("PAYROLL_LINE_NOT_FOUND", "Không tìm thấy dòng lương.");
                }
            }
            return KetQua.success(lineId);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể điều chỉnh dòng lương.", ex);
        }
    }

    private JdbcConnectionProvider.Lease acquireTransaction() throws SQLException {
        if (!nguonKetNoiThanhVien.isTransactionActive()) {
            throw new IllegalStateException("Ghi kỳ lương yêu cầu giao dịch đang hoạt động.");
        }
        return nguonKetNoiThanhVien.acquire();
    }

    private static boolean lockMonth(Connection c, YearMonth month) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement("""
                DECLARE @result INT;
                EXEC @result = sys.sp_getapplock
                    @Resource = ?, @LockMode = 'Exclusive', @LockOwner = 'Transaction', @LockTimeout = 10000;
                SELECT @result;
                """)) {
            lenhTruyVan.setString(1, "clinic-payroll:" + month);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                return ketQuaTruyVan.next() && ketQuaTruyVan.getInt(1) >= 0;
            }
        }
    }

    private static Period lockPeriod(Connection c, int id) throws SQLException {
        return findPeriod(c, """
                SELECT id, daChot, thang, nam
                FROM dbo.KyLuong WITH (UPDLOCK, HOLDLOCK)
                WHERE id = ? AND isDeleted = 0
                """, id);
    }

    private static Period findPeriod(Connection c, String sql, int... args) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) {
                lenhTruyVan.setInt(i + 1, args[i]);
            }
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) {
                    return null;
                }
                Period ky = new Period(ketQuaTruyVan.getInt("id"), ketQuaTruyVan.getBoolean("daChot"),
                        YearMonth.of(ketQuaTruyVan.getInt("nam"), ketQuaTruyVan.getInt("thang")));
                if (ketQuaTruyVan.next()) {
                    throw new IllegalStateException("Có nhiều kỳ lương đang hoạt động cho cùng tháng.");
                }
                return ky;
            }
        }
    }

    private static Integer findLinePeriodId(Connection c, int lineId) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement("SELECT maKyLuong FROM dbo.BangLuong WHERE id = ? AND isDeleted = 0")) {
            lenhTruyVan.setInt(1, lineId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                return ketQuaTruyVan.next() ? ketQuaTruyVan.getInt(1) : null;
            }
        }
    }

    private static int createPeriod(Connection c, YearMonth month, int actorId) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement("""
                INSERT dbo.KyLuong (tenKy, thang, nam, tuNgay, denNgay, daChot, createdBy)
                OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, 0, ?)
                """)) {
            lenhTruyVan.setString(1, "Kỳ lương Tháng " + month.getMonthValue() + "/" + month.getYear());
            lenhTruyVan.setInt(2, month.getMonthValue());
            lenhTruyVan.setInt(3, month.getYear());
            lenhTruyVan.setDate(4, Date.valueOf(month.atDay(1)));
            lenhTruyVan.setDate(5, Date.valueOf(month.atEndOfMonth()));
            lenhTruyVan.setInt(6, actorId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) {
                    throw new SQLException("Tạo kỳ lương không trả về mã kỳ.");
                }
                return ketQuaTruyVan.getInt(1);
            }
        }
    }

    private static void insertMissingLines(Connection c, int periodId, int actorId) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement("""
                INSERT dbo.BangLuong (maKyLuong, maNhanVien, createdBy)
                SELECT ?, nv.id, ?
                FROM dbo.NhanVien nv
                WHERE nv.isDeleted = 0 AND nv.hoatDong = 1
                  AND NOT EXISTS (SELECT 1 FROM dbo.BangLuong bl
                                  WHERE bl.maKyLuong = ? AND bl.maNhanVien = nv.id AND bl.isDeleted = 0)
                """)) {
            lenhTruyVan.setInt(1, periodId);
            lenhTruyVan.setInt(2, actorId);
            lenhTruyVan.setInt(3, periodId);
            lenhTruyVan.executeUpdate();
        }
    }

    private static void refreshLines(Connection c, YearMonth month, int periodId, int actorId) throws SQLException {
        String sql = """
                UPDATE bl
                SET luongCoBan = amounts.base, heSoLuong = amounts.factor,
                    tongPhuCap = amounts.allowance, tongThuLaoKham = amounts.fee, tongKhauTru = amounts.deduction,
                    thucLinh = amounts.base * amounts.factor + amounts.allowance + amounts.fee - amounts.deduction,
                    updatedAt = SYSUTCDATETIME(), updatedBy = ?, version = bl.version + 1
                FROM dbo.BangLuong bl
                JOIN dbo.NhanVien nv ON nv.id = bl.maNhanVien
                """ + KHAM_HOA_HONG + TONG_HOP_CHAM_CONG + CHINH_SACH_KET_QUA_KHOP + DA_XAC_DINH_CHINH_SACH + """
                CROSS APPLY (VALUES (COALESCE(nv.luongCoBan, bl.luongCoBan, 0), COALESCE(nv.heSoLuong, bl.heSoLuong, 1))) baseValues(base, factor)
                CROSS APPLY (VALUES (
                    baseValues.base,
                    baseValues.factor,
                    CASE WHEN bl.phuCapThuCong = 0
                         THEN ISNULL(nv.phuCap, 0)
                              + CAST(ROUND((CASE WHEN attendance.workedHours > ruleValues.stdHours
                                                 THEN attendance.workedHours - ruleValues.stdHours ELSE 0 END)
                                           * (baseValues.base / ruleValues.stdHours) * ruleValues.otMul, 0) AS DECIMAL(18,2))
                              + attendance.onCallShifts * ruleValues.shiftAllow
                              + CASE WHEN attendance.totalRecords > 0 AND attendance.absentDays = 0 AND attendance.lateEarlyHours = 0
                                     THEN ruleValues.perfectBonus ELSE 0 END
                         ELSE ISNULL(bl.tongPhuCap, 0) END,
                    CASE WHEN bl.thuLaoKhamThuCong = 0
                         THEN commission.visits * ruleValues.visitRate
                         ELSE ISNULL(bl.tongThuLaoKham, 0) END,
                    CASE WHEN bl.khauTruThuCong = 0
                         THEN CAST(ROUND((baseValues.base / ruleValues.stdHours) * attendance.lateEarlyHours
                                       + (baseValues.base / ruleValues.stdDays) * attendance.absentDays
                                       + baseValues.base * ruleValues.bhxhRate, 0) AS DECIMAL(18,2))
                         ELSE ISNULL(bl.tongKhauTru, 0) END
                )) amounts(base, factor, allowance, fee, deduction)
                WHERE bl.maKyLuong = ? AND bl.isDeleted = 0
                """;
        try (var lenhTruyVan = c.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, actorId);
            bindMonth(lenhTruyVan, 2, month);
            bindMonth(lenhTruyVan, 4, month);
            lenhTruyVan.setInt(6, periodId);
            lenhTruyVan.executeUpdate();
        }
    }

    private static void bindMonth(PreparedStatement ps, int start, YearMonth month) throws SQLException {
        ps.setDate(start, Date.valueOf(month.atDay(1)));
        ps.setDate(start + 1, Date.valueOf(month.plusMonths(1).atDay(1)));
    }

    private static KetQua<Integer> locked() {
        return KetQua.failure("PAYROLL_PERIOD_LOCKED", "Kỳ lương đã chốt, không thể tính lại hoặc điều chỉnh.");
    }

    private record Period(int id, boolean closed, YearMonth month) {}
}
