package vn.clinicmanagement.infrastructure.persistence.identity;

import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.payroll.GhiKyLuongRepository;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.YearMonth;

public final class GhiKyLuongJdbcRepository implements GhiKyLuongRepository {
    private static final String EXAM_COMMISSION = """
            OUTER APPLY (
                SELECT COUNT_BIG(*) AS visits
                FROM dbo.LuotKham l
                WHERE l.maBacSi = bl.maNhanVien AND l.isDeleted = 0
                  AND l.thoiGianTiepNhan >= ? AND l.thoiGianTiepNhan < ?
            ) AS commission
            """;

    private static final String ATTENDANCE_SUMMARY = """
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

    private static final String POLICY_MATCH = """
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

    private static final String RESOLVED_POLICY = """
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

    private final JdbcConnectionProvider connections;

    public GhiKyLuongJdbcRepository(JdbcConnectionProvider connections) {
        this.connections = connections;
    }

    @Override
    public KetQua<Integer> calculate(YearMonth month, int actorId) {
        try (var lease = acquireTransaction()) {
            var c = lease.connection();
            if (!lockMonth(c, month)) {
                return KetQua.failure("PAYROLL_PERIOD_BUSY", "Kỳ lương đang được tính, vui lòng thử lại.");
            }
            Period existing = findPeriod(c, """
                    SELECT id, daChot, thang, nam FROM dbo.KyLuong
                    WHERE nam = ? AND thang = ? AND isDeleted = 0
                    """, month.getYear(), month.getMonthValue());
            int periodId;
            if (existing == null) {
                periodId = createPeriod(c, month, actorId);
            } else {
                Period period = lockPeriod(c, existing.id());
                if (period == null) {
                    return KetQua.failure("PAYROLL_PERIOD_NOT_FOUND", "Không tìm thấy kỳ lương.");
                }
                if (period.closed()) {
                    return locked();
                }
                periodId = period.id();
            }
            insertMissingLines(c, periodId, actorId);
            refreshLines(c, month, periodId, actorId);
            return KetQua.success(periodId);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tính lương tháng " + month, ex);
        }
    }

    @Override
    public KetQua<Integer> setClosed(int periodId, boolean closed, int actorId) {
        try (var lease = acquireTransaction()) {
            var c = lease.connection();
            Period period = lockPeriod(c, periodId);
            if (period == null) {
                return KetQua.failure("PAYROLL_PERIOD_NOT_FOUND", "Không tìm thấy kỳ lương.");
            }
            if (period.closed() == closed) {
                return KetQua.failure("PAYROLL_PERIOD_STATE_UNCHANGED",
                        closed ? "Kỳ lương đã được chốt." : "Kỳ lương đang mở.");
            }
            try (var ps = c.prepareStatement("""
                    UPDATE dbo.KyLuong
                    SET daChot = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ?, version = version + 1
                    WHERE id = ? AND isDeleted = 0
                    """)) {
                ps.setBoolean(1, closed);
                ps.setInt(2, actorId);
                ps.setInt(3, periodId);
                if (ps.executeUpdate() != 1) {
                    return KetQua.failure("PAYROLL_PERIOD_NOT_FOUND", "Không tìm thấy kỳ lương.");
                }
            }
            return KetQua.success(periodId);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể cập nhật trạng thái kỳ lương.", ex);
        }
    }

    @Override
    public KetQua<Integer> adjust(int lineId, BigDecimal allowance, BigDecimal commission,
                                  BigDecimal deduction, int actorId) {
        try (var lease = acquireTransaction()) {
            var c = lease.connection();
            Integer periodId = findLinePeriodId(c, lineId);
            Period period = periodId == null ? null : lockPeriod(c, periodId);
            if (period == null) {
                return KetQua.failure("PAYROLL_LINE_NOT_FOUND", "Không tìm thấy dòng lương.");
            }
            if (period.closed()) {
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
                    """ + EXAM_COMMISSION + ATTENDANCE_SUMMARY + POLICY_MATCH + RESOLVED_POLICY + """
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
            try (var ps = c.prepareStatement(sql)) {
                ps.setBoolean(1, allowance != null);
                ps.setBoolean(2, commission != null);
                ps.setBoolean(3, deduction != null);
                ps.setInt(4, actorId);
                bindMonth(ps, 5, period.month());
                bindMonth(ps, 7, period.month());
                ps.setBigDecimal(9, allowance);
                ps.setBigDecimal(10, commission);
                ps.setBigDecimal(11, deduction);
                ps.setInt(12, lineId);
                if (ps.executeUpdate() != 1) {
                    return KetQua.failure("PAYROLL_LINE_NOT_FOUND", "Không tìm thấy dòng lương.");
                }
            }
            return KetQua.success(lineId);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể điều chỉnh dòng lương.", ex);
        }
    }

    private JdbcConnectionProvider.Lease acquireTransaction() throws SQLException {
        if (!connections.isTransactionActive()) {
            throw new IllegalStateException("Ghi kỳ lương yêu cầu giao dịch đang hoạt động.");
        }
        return connections.acquire();
    }

    private static boolean lockMonth(Connection c, YearMonth month) throws SQLException {
        try (var ps = c.prepareStatement("""
                DECLARE @result INT;
                EXEC @result = sys.sp_getapplock
                    @Resource = ?, @LockMode = 'Exclusive', @LockOwner = 'Transaction', @LockTimeout = 10000;
                SELECT @result;
                """)) {
            ps.setString(1, "clinic-payroll:" + month);
            try (var rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) >= 0;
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
        try (var ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) {
                ps.setInt(i + 1, args[i]);
            }
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Period period = new Period(rs.getInt("id"), rs.getBoolean("daChot"),
                        YearMonth.of(rs.getInt("nam"), rs.getInt("thang")));
                if (rs.next()) {
                    throw new IllegalStateException("Có nhiều kỳ lương đang hoạt động cho cùng tháng.");
                }
                return period;
            }
        }
    }

    private static Integer findLinePeriodId(Connection c, int lineId) throws SQLException {
        try (var ps = c.prepareStatement("SELECT maKyLuong FROM dbo.BangLuong WHERE id = ? AND isDeleted = 0")) {
            ps.setInt(1, lineId);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private static int createPeriod(Connection c, YearMonth month, int actorId) throws SQLException {
        try (var ps = c.prepareStatement("""
                INSERT dbo.KyLuong (tenKy, thang, nam, tuNgay, denNgay, daChot, createdBy)
                OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, 0, ?)
                """)) {
            ps.setString(1, "Kỳ lương Tháng " + month.getMonthValue() + "/" + month.getYear());
            ps.setInt(2, month.getMonthValue());
            ps.setInt(3, month.getYear());
            ps.setDate(4, Date.valueOf(month.atDay(1)));
            ps.setDate(5, Date.valueOf(month.atEndOfMonth()));
            ps.setInt(6, actorId);
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Tạo kỳ lương không trả về mã kỳ.");
                }
                return rs.getInt(1);
            }
        }
    }

    private static void insertMissingLines(Connection c, int periodId, int actorId) throws SQLException {
        try (var ps = c.prepareStatement("""
                INSERT dbo.BangLuong (maKyLuong, maNhanVien, createdBy)
                SELECT ?, nv.id, ?
                FROM dbo.NhanVien nv
                WHERE nv.isDeleted = 0 AND nv.hoatDong = 1
                  AND NOT EXISTS (SELECT 1 FROM dbo.BangLuong bl
                                  WHERE bl.maKyLuong = ? AND bl.maNhanVien = nv.id AND bl.isDeleted = 0)
                """)) {
            ps.setInt(1, periodId);
            ps.setInt(2, actorId);
            ps.setInt(3, periodId);
            ps.executeUpdate();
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
                """ + EXAM_COMMISSION + ATTENDANCE_SUMMARY + POLICY_MATCH + RESOLVED_POLICY + """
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
        try (var ps = c.prepareStatement(sql)) {
            ps.setInt(1, actorId);
            bindMonth(ps, 2, month);
            bindMonth(ps, 4, month);
            ps.setInt(6, periodId);
            ps.executeUpdate();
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
