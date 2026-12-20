package vn.clinicmanagement.application.reception.get;

import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiAnhChup;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQuery;

import java.time.LocalDate;

/**
 * Yêu cầu xem hàng đợi và phần tổng hợp phòng đã được bảo vệ.
 */
public record GetTiepDonHangDoiQuery(LocalDate ngay, PhanQuyenNguCanh nguCanhPhanQuyen,
                                     KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements IQuery<TiepDonHangDoiAnhChup> {
    /** Các điểm gọi cũ bị từ chối an toàn vì không có ngữ cảnh thao tác đã xác thực. */
    @Deprecated
    public GetTiepDonHangDoiQuery(LocalDate date) { this(date, null, null); }
}
