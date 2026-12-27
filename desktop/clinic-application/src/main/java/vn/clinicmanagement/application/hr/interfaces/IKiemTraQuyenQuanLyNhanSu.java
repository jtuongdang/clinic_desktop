package vn.clinicmanagement.application.hr.interfaces;

import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

/**
 * Xác định quyền quản trị từ ngữ cảnh ứng dụng đã xác thực.
 */
@FunctionalInterface
public interface IKiemTraQuyenQuanLyNhanSu {
    boolean hasQuyenQuanLyNhanSu(int actorId);

    default boolean hasQuyen(int actorId, HanhDongQuyen action) {
        return false;
    }
}
