package vn.clinicmanagement.application.cls;

import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;

/** Phạm vi tạo/hủy chỉ định tại khoa khám và ghi nhận thực hiện tại khoa phụ trách dịch vụ. */
public interface PhamViGhiCls {
    boolean canOrder(PhanQuyenNguCanh context, int visitId, Integer performingRoomId);

    boolean canCancel(PhanQuyenNguCanh context, int orderId);

    boolean canRecord(PhanQuyenNguCanh context, int orderId);
}
