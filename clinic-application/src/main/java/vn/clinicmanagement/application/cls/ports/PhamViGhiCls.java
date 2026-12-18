package vn.clinicmanagement.application.cls.ports;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;

/** Phạm vi tạo/hủy chỉ định tại khoa khám và ghi nhận thực hiện tại khoa phụ trách dịch vụ. */
public interface PhamViGhiCls {
    boolean coQuyenChiDinhDichVu(PhanQuyenNguCanh context, int visitId, Integer performingRoomId);

    boolean coQuyenHuyChiDinhDichVu(PhanQuyenNguCanh context, int orderId);

    boolean coQuyenGhiNhanKetQuaDichVu(PhanQuyenNguCanh context, int orderId);
}
