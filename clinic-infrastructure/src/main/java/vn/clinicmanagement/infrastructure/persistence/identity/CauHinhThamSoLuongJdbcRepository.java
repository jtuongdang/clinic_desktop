package vn.clinicmanagement.infrastructure.persistence.identity;

import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.payroll.CauHinhThamSoLuongDuLieu;
import vn.clinicmanagement.application.payroll.CauHinhThamSoLuongRepository;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Triển khai JDBC đọc/ghi bảng CauHinhThamSoLuong. */
public final class CauHinhThamSoLuongJdbcRepository implements CauHinhThamSoLuongRepository {
    private final JdbcConnectionProvider connections;

    public CauHinhThamSoLuongJdbcRepository(JdbcConnectionProvider connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public List<CauHinhThamSoLuongDuLieu> listAll() {
        String sql = """
                SELECT c.id, c.maVaiTro, ISNULL(vt.tenVaiTro, N'Tất cả vai trò') AS tenVaiTro,
                       c.maKhoa, ISNULL(k.tenKhoa, N'Tất cả khoa') AS tenKhoa,
                       c.donGiaLuotKham, c.soNgayCongChuan, c.soGioCongChuan,
                       c.heSoTangCa, c.phuCapCaTruc, c.thuongChuyenCan, c.tyLeBhxh, c.hoatDong
                FROM dbo.CauHinhThamSoLuong c
                LEFT JOIN dbo.VaiTro vt ON vt.id = c.maVaiTro
                LEFT JOIN dbo.Khoa k ON k.id = c.maKhoa
                WHERE c.isDeleted = 0
                ORDER BY CASE WHEN c.maVaiTro IS NULL AND c.maKhoa IS NULL THEN 0 ELSE 1 END,
                         tenVaiTro, tenKhoa, c.id
                """;
        List<CauHinhThamSoLuongDuLieu> rows = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql);
             var rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(map(rs));
            }
            return List.copyOf(rows);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được cấu hình tham số lương.", ex);
        }
    }

    @Override
    public KetQua<Integer> save(CauHinhThamSoLuongDuLieu policy, int actorId) {
        if (!connections.isTransactionActive()) {
            throw new IllegalStateException("Lưu cấu hình tham số lương yêu cầu giao dịch đang hoạt động.");
        }
        try (var lease = connections.acquire()) {
            var c = lease.connection();
            // Kiểm tra trùng phạm vi (maVaiTro, maKhoa)
            String dupSql = """
                    SELECT id FROM dbo.CauHinhThamSoLuong
                    WHERE isDeleted = 0 AND id <> ?
                      AND ((maVaiTro IS NULL AND ? IS NULL) OR maVaiTro = ?)
                      AND ((maKhoa IS NULL AND ? IS NULL) OR maKhoa = ?)
                    """;
            try (var ps = c.prepareStatement(dupSql)) {
                ps.setInt(1, policy.id());
                setNullableInt(ps, 2, policy.roleId());
                setNullableInt(ps, 3, policy.roleId());
                setNullableInt(ps, 4, policy.departmentId());
                setNullableInt(ps, 5, policy.departmentId());
                try (var rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return KetQua.failure("DUPLICATE_PAYROLL_POLICY",
                                "Đã tồn tại cấu hình lương cho cặp Vai trò và Khoa này.");
                    }
                }
            }

            if (policy.id() <= 0) {
                String insertSql = """
                        INSERT INTO dbo.CauHinhThamSoLuong
                            (maVaiTro, maKhoa, donGiaLuotKham, soNgayCongChuan, soGioCongChuan,
                             heSoTangCa, phuCapCaTruc, thuongChuyenCan, tyLeBhxh, hoatDong, createdBy)
                        OUTPUT INSERTED.id
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """;
                try (var ps = c.prepareStatement(insertSql)) {
                    bindFields(ps, policy);
                    ps.setInt(11, actorId);
                    try (var rs = ps.executeQuery()) {
                        if (rs.next()) {
                            return KetQua.success(rs.getInt(1));
                        }
                    }
                }
                return KetQua.failure("PAYROLL_POLICY_SAVE_FAILED", "Không thể tạo mới cấu hình tham số lương.");
            }

            String updateSql = """
                    UPDATE dbo.CauHinhThamSoLuong
                    SET maVaiTro = ?, maKhoa = ?, donGiaLuotKham = ?, soNgayCongChuan = ?, soGioCongChuan = ?,
                        heSoTangCa = ?, phuCapCaTruc = ?, thuongChuyenCan = ?, tyLeBhxh = ?, hoatDong = ?,
                        updatedAt = SYSUTCDATETIME(), updatedBy = ?, version = version + 1
                    WHERE id = ? AND isDeleted = 0
                    """;
            try (var ps = c.prepareStatement(updateSql)) {
                bindFields(ps, policy);
                ps.setInt(11, actorId);
                ps.setInt(12, policy.id());
                if (ps.executeUpdate() != 1) {
                    return KetQua.failure("PAYROLL_POLICY_NOT_FOUND", "Không tìm thấy dòng cấu hình tham số lương.");
                }
            }
            return KetQua.success(policy.id());
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu cấu hình tham số lương.", ex);
        }
    }

    @Override
    public KetQua<Integer> delete(int id, int actorId) {
        if (!connections.isTransactionActive()) {
            throw new IllegalStateException("Xóa cấu hình tham số lương yêu cầu giao dịch đang hoạt động.");
        }
        try (var lease = connections.acquire()) {
            var c = lease.connection();
            try (var check = c.prepareStatement(
                    "SELECT maVaiTro, maKhoa FROM dbo.CauHinhThamSoLuong WHERE id = ? AND isDeleted = 0")) {
                check.setInt(1, id);
                try (var rs = check.executeQuery()) {
                    if (!rs.next()) {
                        return KetQua.failure("PAYROLL_POLICY_NOT_FOUND", "Không tìm thấy cấu hình tham số lương.");
                    }
                    if (rs.getObject("maVaiTro") == null && rs.getObject("maKhoa") == null) {
                        return KetQua.failure("DEFAULT_PAYROLL_POLICY_PROTECTED",
                                "Không thể xóa dòng cấu hình mặc định toàn hệ thống.");
                    }
                }
            }
            try (var ps = c.prepareStatement("""
                    UPDATE dbo.CauHinhThamSoLuong
                    SET isDeleted = 1, hoatDong = 0, updatedAt = SYSUTCDATETIME(), updatedBy = ?, version = version + 1
                    WHERE id = ? AND isDeleted = 0
                    """)) {
                ps.setInt(1, actorId);
                ps.setInt(2, id);
                ps.executeUpdate();
            }
            return KetQua.success(id);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể xóa cấu hình tham số lương.", ex);
        }
    }

    private static void bindFields(PreparedStatement ps, CauHinhThamSoLuongDuLieu p) throws SQLException {
        setNullableInt(ps, 1, p.roleId());
        setNullableInt(ps, 2, p.departmentId());
        ps.setBigDecimal(3, p.examVisitRate());
        ps.setBigDecimal(4, p.standardWorkDays());
        ps.setBigDecimal(5, p.standardWorkHours());
        ps.setBigDecimal(6, p.overtimeMultiplier());
        ps.setBigDecimal(7, p.onCallShiftAllowance());
        ps.setBigDecimal(8, p.perfectAttendanceBonus());
        ps.setBigDecimal(9, p.socialInsuranceRate());
        ps.setBoolean(10, p.active());
    }

    private static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null || value <= 0) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    private static CauHinhThamSoLuongDuLieu map(ResultSet rs) throws SQLException {
        return new CauHinhThamSoLuongDuLieu(
                rs.getInt("id"),
                (Integer) rs.getObject("maVaiTro"),
                rs.getString("tenVaiTro"),
                (Integer) rs.getObject("maKhoa"),
                rs.getString("tenKhoa"),
                nz(rs.getBigDecimal("donGiaLuotKham")),
                nz(rs.getBigDecimal("soNgayCongChuan")),
                nz(rs.getBigDecimal("soGioCongChuan")),
                nz(rs.getBigDecimal("heSoTangCa")),
                nz(rs.getBigDecimal("phuCapCaTruc")),
                nz(rs.getBigDecimal("thuongChuyenCan")),
                nz(rs.getBigDecimal("tyLeBhxh")),
                rs.getBoolean("hoatDong")
        );
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
