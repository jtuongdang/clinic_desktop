package vn.clinicmanagement.application.hr;

import java.util.List;

/** Cổng đọc/ghi ma trận phân quyền vai trò trong phân hệ Nhân sự. */
public interface NhanSuPhanQuyenPort {

    record PermissionRow(
            int id,
            int roleId,
            String phanHe,
            String hanhDong,
            String phamViDuLieu,
            boolean duocPhep
    ) {}

    default List<PermissionRow> listRolePermissions(int roleId) { return List.of(); }

    default void saveRolePermissions(int roleId, List<PermissionRow> permissions, int actorId) {}

    default boolean hasPermission(String roleName, String phanHe, String hanhDong) { return true; }
}
