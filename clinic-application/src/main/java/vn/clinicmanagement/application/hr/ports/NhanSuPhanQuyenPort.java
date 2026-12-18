package vn.clinicmanagement.application.hr.ports;

import java.util.List;

/** Cổng đọc/ghi ma trận phân quyền vai trò trong phân hệ Nhân sự. */
public interface NhanSuPhanQuyenPort {

    record PermissionRow(
            int id,
            int idVaiTro,
            String phanHe,
            String hanhDong,
            String phamViDuLieu,
            boolean duocPhep
    ) {}

    default List<PermissionRow> layDanhSachQuyenVaiTro(int roleId) { return List.of(); }

    default void luuDanhSachQuyenVaiTro(int roleId, List<PermissionRow> permissions, int actorId) {}

    default boolean coQuyenTrenChucNang(String roleName, String phanHe, String hanhDong) { return true; }
}
