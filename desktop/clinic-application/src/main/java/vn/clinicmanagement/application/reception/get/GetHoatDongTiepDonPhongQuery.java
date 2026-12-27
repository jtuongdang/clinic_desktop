package vn.clinicmanagement.application.reception.get;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQuery;
import vn.clinicmanagement.domain.facility.PhongKham;

import java.util.List;

/**
 * Yêu cầu chọn phòng đang hoạt động đã được bảo vệ quyền truy cập.
 */
public record GetHoatDongTiepDonPhongQuery(PhanQuyenNguCanh nguCanhPhanQuyen,
                                           KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan)
        implements IQuery<List<PhongKham>> {}
