package vn.clinicmanagement.infrastructure.persistence.nhansu;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;
import vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.PermissionRow;

/** Ghi lịch sử bằng chính kết nối đang thay đổi quyền. */
final class LichSuPhanQuyenRepository {
    private LichSuPhanQuyenRepository() {}

    static void write(Connection c, int facility, int actor, String type, int target,
                      String reason, String before, String after) throws SQLException {
        if (facility <= 0 || actor <= 0 || target <= 0 || reason == null || reason.isBlank()
                || reason.length() > 500) throw new IllegalArgumentException("Thông tin lịch sử không hợp lệ.");
        try (var ps = c.prepareStatement("""
                INSERT INTO dbo.LichSuQuanLyPhanQuyen
                    (maCoSo, maNguoiThucHien, loai, maDoiTuong, lyDo, truocThayDoi, sauThayDoi)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """)) {
            ps.setInt(1, facility); ps.setInt(2, actor); ps.setString(3, type); ps.setInt(4, target);
            ps.setNString(5, reason); ps.setNString(6, before); ps.setNString(7, after);
            ps.executeUpdate();
        }
    }
    // Chuyển danh sách vai trò và khoa phòng thành chuỗi mô tả để lưu vào lịch sử phân quyền.
    static String assignment(List<Integer> roles, List<Integer> departments) {
        return "Vai trò (ID): " + ids(roles) + "\nKhoa phòng (ID): " + ids(departments);
    }

    // Chuyển danh sách các quyền thành chuỗi mô tả để lưu vào lịch sử phân quyền.
    private static String ids(List<Integer> ids) {
        return ids.stream().sorted().map(String::valueOf).collect(Collectors.joining(", "));
    }

    // Chuyển danh sách các quyền thành chuỗi mô tả để lưu vào lịch sử phân quyền.
    static String permission(PermissionRow row) {
        return row == null ? "Chưa có"
                : row.phanHe() + " / " + row.hanhDong() + " = "
                + (row.duocPhep() ? "Được cấp" : "Chưa cấp") + " [" + row.phamViDuLieu() + "]";
    }
}
