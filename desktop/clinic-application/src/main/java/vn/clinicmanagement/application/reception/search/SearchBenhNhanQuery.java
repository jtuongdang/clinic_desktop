package vn.clinicmanagement.application.reception.search;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQuery;

import java.util.List;

/**
 * Yêu cầu tìm bệnh nhân được bảo vệ. Các ngữ cảnh được chụp lại cho thao tác này.
 */
public record SearchBenhNhanQuery(String tuKhoa, PhanQuyenNguCanh nguCanhPhanQuyen,
                                  KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements IQuery<List<BenhNhanSearchMatHang>> {
    /** Các điểm gọi cũ bị từ chối an toàn vì không có ngữ cảnh thao tác đã xác thực. */
    @Deprecated
    public SearchBenhNhanQuery(String keyword) { this(keyword, null, null); }
}
