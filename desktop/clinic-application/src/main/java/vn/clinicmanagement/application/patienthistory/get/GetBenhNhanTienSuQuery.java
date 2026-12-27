package vn.clinicmanagement.application.patienthistory.get;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQuery;
import vn.clinicmanagement.domain.patient.TienSuBenh;

import java.util.List;

/**
 * Yêu cầu đọc tiền sử bệnh nhân, gắn với các ngữ cảnh của thao tác đã xác thực.
 */
public record GetBenhNhanTienSuQuery(
        int idBenhNhan,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements IQuery<List<TienSuBenh>> {
}
