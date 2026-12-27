package vn.clinicmanagement.application.authorization.model;

import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

/**
 * Yêu cầu phân quyền bất biến; bộ đánh giá từ chối trường `null` hoặc không hợp lệ.
 */
public record PhanQuyenYeuCau(
        PhanQuyenNguCanh nguCanh,
        String maPhanHe,
        HanhDongQuyen hanhDong,
        int idCoSoDichDen,
        int idKhoaDichDen) {

    @Override
    public String toString() {
        return "AuthorizationRequest[redacted]";
    }
}
