package vn.clinicmanagement.application.hr.interfaces;

import java.util.List;

/** Cổng đọc/ghi ma trận phân quyền vai trò trong phân hệ Nhân sự. */
public interface INhanSuPhanQuyenRepository {

    /** Thay đổi phân công trong cơ sở hiện tại, kiểm tra bản đã đọc để tránh ghi đè. */
    default void savePhanCong(int employeeId, int facilityId, int actorId,
            List<Integer> oldRoles, List<Integer> oldDepartments,
            List<Integer> roles, List<Integer> departments, String reason) {
        throw new UnsupportedOperationException("Nguồn dữ liệu chưa hỗ trợ phân công.");
    }

    record MatrixChange(PermissionRow before, PermissionRow after) {}
    record PendingPermission(String module, String action, String note) {
        public String key() { return module + "::" + action; }
    }
    record PermissionHistory(long id, int actorId, String actorName, String type, int targetId,
            String reason, String before, String after, java.time.LocalDateTime time) {}

    default void saveMaTranCoLichSu(int roleId, List<MatrixChange> changes, int facilityId, int actorId, String reason) {
        throw new UnsupportedOperationException("Nguồn dữ liệu chưa hỗ trợ lịch sử phân quyền.");
    }
    default void saveMaTranCoLichSu(int roleId, List<MatrixChange> changes, List<String> resolved,
            int facilityId, int actorId, String reason) {
        throw new UnsupportedOperationException("Nguồn dữ liệu chưa hỗ trợ chốt quyền.");
    }
    default List<PendingPermission> getChoChotPhanQuyen(int roleId) { return List.of(); }
    default List<PermissionHistory> getLichSuPhanQuyen(int facilityId, String type, int page, int size) {
        throw new UnsupportedOperationException("Nguồn dữ liệu chưa hỗ trợ lịch sử phân quyền.");
    }

    default int countNhanVienTheoVaiTro(int roleId) { return -1; }

    default List<String> getTenKhoDuocGiao(int employeeId, int facilityId, int departmentId) { return List.of(); }

    record PermissionRow(
            int id,
            int idVaiTro,
            String phanHe,
            String hanhDong,
            String phamViDuLieu,
            boolean duocPhep
    ) {}

    default List<PermissionRow> getDanhSachQuyenVaiTro(int roleId) { return List.of(); }

    default void saveDanhSachQuyenVaiTro(int roleId, List<PermissionRow> permissions, int actorId) {}

    default boolean hasQuyenTrenChucNang(String roleName, String phanHe, String hanhDong) { return true; }
}
