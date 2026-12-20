package vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong;

import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.payroll.interfaces.IQuanLyKyLuongRepository;
import vn.clinicmanagement.application.payroll.dto.KyLuongChotKiemTra;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.YearMonth;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import vn.clinicmanagement.domain.payroll.TinhLuongTheoCong.GhiTay;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public final class QuanLyKyLuongRepository implements IQuanLyKyLuongRepository {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    private final Clock clock;

    public QuanLyKyLuongRepository(JdbcConnectionProvider connections) {
        this(connections, Clock.system(ZoneId.of("Asia/Ho_Chi_Minh")));
    }

    public QuanLyKyLuongRepository(JdbcConnectionProvider connections, Clock clock) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public KetQua<Integer> calculateKyLuong(YearMonth month, int actorId) {
        return calculateLuong(month, actorId, false);
    }

    @Override
    public KetQua<Integer> createKyLuong(YearMonth month, int actorId) {
        return calculateLuong(month, actorId, true);
    }

    private KetQua<Integer> calculateLuong(YearMonth month, int actorId, boolean createOnly) {
        try (var phienMuonKetNoi = acquireTransaction()) {
            var c = phienMuonKetNoi.connection();
            if (!lockThangTinhLuong(c, month)) {
                return KetQua.failure("PAYROLL_PERIOD_BUSY", "Kỳ lương đang được tính, vui lòng thử lại.");
            }
            Period existing = findKyLuong(c, """
                    SELECT id, daChot, thang, nam FROM dbo.KyLuong
                    WHERE nam = ? AND thang = ? AND isDeleted = 0
                    """, month.getYear(), month.getMonthValue());
            int maKy;
            if (existing == null) {
                maKy = createKyTinhLuong(c, month, actorId);
            } else {
                if (createOnly) {
                    return KetQua.failure("PAYROLL_PERIOD_EXISTS", "Kỳ lương đã tồn tại. Chọn kỳ đó để xem hoặc tính lại.");
                }
                Period ky = lockKyTinhLuong(c, existing.id());
                if (ky == null) {
                    return KetQua.failure("PAYROLL_PERIOD_NOT_FOUND", "Không tìm thấy kỳ lương.");
                }
                if (ky.closed()) {
                    return isDaKhoa();
                }
                maKy = ky.id();
            }
            addDongLuongConThieu(c, maKy, actorId);
            updateDongLuong(c, month, maKy, actorId);
            return KetQua.success(maKy);
        } catch (IllegalArgumentException ex) {
            return KetQua.failure("PAYROLL_INVALID_AMOUNTS", ex.getMessage());
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tính lương tháng " + month, ex);
        }
    }

    @Override
    public KetQua<Integer> updateTrangThaiKhoaKyLuong(int periodId, boolean closed, int actorId) {
        try (var phienMuonKetNoi = acquireTransaction()) {
            var c = phienMuonKetNoi.connection();
            Period ky = lockKyTinhLuong(c, periodId);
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
    public KetQua<KyLuongChotKiemTra> checkDieuKienChotLuong(int periodId) {
        try (var phienMuonKetNoi = acquireTransaction()) {
            return getDuLieuChotLuong(phienMuonKetNoi.connection(), periodId);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể kiểm tra dữ liệu trước khi chốt kỳ lương.", ex);
        }
    }

    @Override
    public KetQua<Integer> closeKyLuongDaXacNhan(int periodId, String confirmationToken, int actorId) {
        try (var phienMuonKetNoi = acquireTransaction()) {
            var c = phienMuonKetNoi.connection();
            var ketQua = getDuLieuChotLuong(c, periodId);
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

    // Lay so lieu va ma xac nhan chot luong
    // Giu khoa ky luong nhan vien va dong luong den het giao dich
    private static KetQua<KyLuongChotKiemTra> getDuLieuChotLuong(Connection c, int periodId) throws SQLException {
        Period ky = lockKyTinhLuong(c, periodId);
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
                FROM dbo.NhanVien WITH (HOLDLOCK) WHERE isDeleted=0 AND hoatDong=1
                  AND (ngayVaoLam IS NULL OR ngayVaoLam <= ?)
                  AND (ngayNghiViec IS NULL OR ngayNghiViec > ?)
                ORDER BY id
                """)) {
            lenhTruyVan.setDate(1, Date.valueOf(to));
            lenhTruyVan.setDate(2, Date.valueOf(tu));
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    int id=ketQuaTruyVan.getInt(1);
                    hoatDong2.put(id, new KyLuongChotKiemTra.MissingEmployee(id,ketQuaTruyVan.getString(2),ketQuaTruyVan.getString(3)));
                    tokenPart(giaTriBam, id); tokenPart(giaTriBam, ketQuaTruyVan.getLong(4));
                }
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
    public KetQua<Integer> adjustDongLuong(int lineId, BigDecimal allowance, BigDecimal commission,
                                  BigDecimal deduction, int actorId) {
        try (var phienMuonKetNoi = acquireTransaction()) {
            var c = phienMuonKetNoi.connection();
            Integer maKy = findIdKyLuongCuaDong(c, lineId);
            Period ky = maKy == null ? null : lockKyTinhLuong(c, maKy);
            if (ky == null) {
                return KetQua.failure("PAYROLL_LINE_NOT_FOUND", "Không tìm thấy dòng lương.");
            }
            if (ky.closed()) {
                return isDaKhoa();
            }
            int updated = LuongTheoCongJdbc.update(c, ky.month(), maKy, lineId, actorId,
                    LocalDateTime.now(clock), new GhiTay(allowance, commission, deduction));
            if (updated != 1) return KetQua.failure("PAYROLL_LINE_NOT_FOUND", "Không tìm thấy dòng lương.");
            return KetQua.success(lineId);
        } catch (IllegalArgumentException ex) {
            return KetQua.failure("PAYROLL_INVALID_AMOUNTS", ex.getMessage());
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

    private static boolean lockThangTinhLuong(Connection c, YearMonth month) throws SQLException {
        // JDBC implicit transactions start on table access, not on sp_getapplock.
        // Anchor the managed transaction without returning an extra result set or writing rows.
        try (var lenhTruyVan = c.prepareStatement("""
                DECLARE @transactionAnchor INT;
                SELECT @transactionAnchor = id FROM dbo.KyLuong WHERE 1 = 0;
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

    private static Period lockKyTinhLuong(Connection c, int id) throws SQLException {
        return findKyLuong(c, """
                SELECT id, daChot, thang, nam
                FROM dbo.KyLuong WITH (UPDLOCK, HOLDLOCK)
                WHERE id = ? AND isDeleted = 0
                """, id);
    }

    private static Period findKyLuong(Connection c, String sql, int... args) throws SQLException {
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

    private static Integer findIdKyLuongCuaDong(Connection c, int lineId) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement("SELECT maKyLuong FROM dbo.BangLuong WHERE id = ? AND isDeleted = 0")) {
            lenhTruyVan.setInt(1, lineId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                return ketQuaTruyVan.next() ? ketQuaTruyVan.getInt(1) : null;
            }
        }
    }

    private static int createKyTinhLuong(Connection c, YearMonth month, int actorId) throws SQLException {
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

    private static void addDongLuongConThieu(Connection c, int periodId, int actorId) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement("""
                INSERT dbo.BangLuong (maKyLuong, maNhanVien, createdBy)
                SELECT ?, nv.id, ?
                FROM dbo.NhanVien nv
                JOIN dbo.KyLuong ky ON ky.id = ?
                WHERE nv.isDeleted = 0 AND nv.hoatDong = 1
                  AND (nv.ngayVaoLam IS NULL OR nv.ngayVaoLam <= ky.denNgay)
                  AND (nv.ngayNghiViec IS NULL OR nv.ngayNghiViec > ky.tuNgay)
                  AND NOT EXISTS (SELECT 1 FROM dbo.BangLuong bl
                                  WHERE bl.maKyLuong = ? AND bl.maNhanVien = nv.id AND bl.isDeleted = 0)
                """)) {
            lenhTruyVan.setInt(1, periodId);
            lenhTruyVan.setInt(2, actorId);
            lenhTruyVan.setInt(3, periodId);
            lenhTruyVan.setInt(4, periodId);
            lenhTruyVan.executeUpdate();
        }
    }

    private void updateDongLuong(Connection c, YearMonth month, int periodId, int actorId) throws SQLException {
        LuongTheoCongJdbc.update(c, month, periodId, null, actorId, LocalDateTime.now(clock), null);
    }


    private static KetQua<Integer> isDaKhoa() {
        return KetQua.failure("PAYROLL_PERIOD_LOCKED", "Kỳ lương đã chốt, không thể tính lại hoặc điều chỉnh.");
    }

    private record Period(int id, boolean closed, YearMonth month) {}
}
