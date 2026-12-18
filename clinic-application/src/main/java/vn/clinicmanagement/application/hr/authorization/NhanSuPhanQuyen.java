package vn.clinicmanagement.application.hr.authorization;

/**
 * Xác định quyền quản trị từ ngữ cảnh ứng dụng đã xác thực.
 */
@FunctionalInterface
public interface NhanSuPhanQuyen {
    boolean coQuyenQuanLyNhanSu(int actorId);
}
