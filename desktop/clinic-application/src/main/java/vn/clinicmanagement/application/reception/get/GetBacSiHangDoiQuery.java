package vn.clinicmanagement.application.reception.get;

import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQuery;

import java.time.LocalDate;
import java.util.List;

/**
 * Yêu cầu xem hàng đợi nhóm bác sĩ đang hoạt động trong phạm vi làm việc đã chọn.
 */
public record GetBacSiHangDoiQuery(LocalDate ngay, PhanQuyenNguCanh nguCanhPhanQuyen,
                                  KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements IQuery<List<TiepDonHangDoiMatHang>> {}
