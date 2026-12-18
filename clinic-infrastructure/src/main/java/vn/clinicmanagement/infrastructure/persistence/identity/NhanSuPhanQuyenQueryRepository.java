package vn.clinicmanagement.infrastructure.persistence.identity;

import vn.clinicmanagement.application.hr.ports.NhanSuHoSoPort.RoleOption;
import vn.clinicmanagement.application.hr.ports.NhanSuPhanQuyenPort.PermissionRow;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.support.JdbcTemplateHoTro;
import vn.clinicmanagement.infrastructure.persistence.support.ResultSetDocHoTro;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** Truy vấn vai trò và ma trận phân quyền cho phân hệ Nhân sự. */
final class NhanSuPhanQuyenQueryRepository {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    NhanSuPhanQuyenQueryRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = connections;
    }

    List<RoleOption> listRoles() {
        String sql = "SELECT id, tenVaiTro FROM dbo.VaiTro WHERE isDeleted = 0 ORDER BY id";
        return List.copyOf(JdbcTemplateHoTro.queryList(nguonKetNoiThanhVien, sql, null, rs -> {
            String ten = ResultSetDocHoTro.text(rs, "tenVaiTro");
            return new RoleOption(rs.getInt("id"), ten, ten);
        }, "Không thể tải danh sách vai trò."));
    }

    void replaceRoleIds(int employeeId, List<Integer> roleIds) {
        JdbcTemplateHoTro.withConnection(nguonKetNoiThanhVien, c -> {
            replaceRoleIds(c, employeeId, roleIds);
            return null;
        }, "Không thể cập nhật vai trò nhân viên.");
    }

    static void replaceRoleIds(Connection c, int employeeId, List<Integer> roleIds) throws SQLException {
        JdbcTemplateHoTro.executeUpdate(c,
                "UPDATE dbo.NhanVienVaiTro SET isDeleted = 1, deletedAt = SYSUTCDATETIME() WHERE maNhanVien = ? AND isDeleted = 0",
                ps -> ps.setInt(1, employeeId));
        if (roleIds != null) {
            try (var baoHiem = c.prepareStatement("INSERT INTO dbo.NhanVienVaiTro (maNhanVien, maVaiTro) VALUES (?, ?)")) {
                for (Integer maVaiTro2 : roleIds) {
                    if (maVaiTro2 == null || maVaiTro2 <= 0) continue;
                    baoHiem.setInt(1, employeeId);
                    baoHiem.setInt(2, maVaiTro2);
                    baoHiem.addBatch();
                }
                baoHiem.executeBatch();
            }
        }
    }

    List<PermissionRow> listRolePermissions(int roleId) {
        String sql = "SELECT id, maVaiTro, phanHe, hanhDong, ISNULL(phamViDuLieu, 'TOAN_HE_THONG') phamViDuLieu, duocPhep "
                + "FROM dbo.MaTranPhanQuyen WHERE maVaiTro = ? AND isDeleted = 0 ORDER BY phanHe, hanhDong";
        return List.copyOf(JdbcTemplateHoTro.queryList(nguonKetNoiThanhVien, sql, ps -> ps.setInt(1, roleId),
                rs -> new PermissionRow(
                        rs.getInt("id"), rs.getInt("maVaiTro"),
                        ResultSetDocHoTro.text(rs, "phanHe"), ResultSetDocHoTro.text(rs, "hanhDong"),
                        ResultSetDocHoTro.text(rs, "phamViDuLieu"), rs.getBoolean("duocPhep")),
                "Không thể tải ma trận phân quyền."));
    }

    void saveRolePermissions(int roleId, List<PermissionRow> permissions, int actorId) {
        JdbcTemplateHoTro.withConnection(nguonKetNoiThanhVien, c -> {
            JdbcTemplateHoTro.executeUpdate(c,
                    "UPDATE dbo.MaTranPhanQuyen SET isDeleted = 1, deletedAt = SYSUTCDATETIME(), deletedBy = ? WHERE maVaiTro = ? AND isDeleted = 0",
                    ps -> {
                        ps.setInt(1, actorId);
                        ps.setInt(2, roleId);
                    });
            if (permissions != null && !permissions.isEmpty()) {
                String sqlBaoHiem = "INSERT INTO dbo.MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep, createdBy) VALUES (?, ?, ?, ?, ?, ?)";
                try (var baoHiem = c.prepareStatement(sqlBaoHiem)) {
                    for (PermissionRow p : permissions) {
                        baoHiem.setInt(1, roleId);
                        baoHiem.setString(2, p.phanHe());
                        baoHiem.setString(3, p.hanhDong());
                        baoHiem.setString(4, p.phamViDuLieu() != null && !p.phamViDuLieu().isBlank() ? p.phamViDuLieu() : "TOAN_HE_THONG");
                        baoHiem.setBoolean(5, p.duocPhep());
                        baoHiem.setInt(6, actorId);
                        baoHiem.addBatch();
                    }
                    baoHiem.executeBatch();
                }
            }
            return null;
        }, "Không thể lưu ma trận phân quyền.");
    }

    boolean hasPermission(String roleName, String phanHe, String hanhDong) {
        if (roleName == null || roleName.isBlank() || "ADMIN".equalsIgnoreCase(roleName)) {
            return true;
        }
        String sql = """
                SELECT TOP 1 m.duocPhep
                FROM dbo.MaTranPhanQuyen m
                JOIN dbo.VaiTro vt ON vt.id = m.maVaiTro
                WHERE vt.tenVaiTro = ? AND m.phanHe = ? AND m.hanhDong = ?
                  AND m.isDeleted = 0 AND vt.isDeleted = 0
                """;
        try {
            return JdbcTemplateHoTro.queryOne(nguonKetNoiThanhVien, sql, ps -> {
                ps.setString(1, roleName);
                ps.setString(2, phanHe);
                ps.setString(3, hanhDong);
            }, rs -> rs.getBoolean("duocPhep"), "Không thể kiểm tra phân quyền.").orElse(true);
        } catch (RuntimeException ignored) {
            return true;
        }
    }
}
