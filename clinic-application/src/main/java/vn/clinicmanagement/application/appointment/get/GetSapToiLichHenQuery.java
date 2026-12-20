package vn.clinicmanagement.application.appointment.get;

import vn.clinicmanagement.application.appointment.LichHenTongHopDTO;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQuery;

import java.util.List;

/**
 * Truy vấn lấy các lịch hẹn sắp tới của bệnh nhân.
 */
public record GetSapToiLichHenQuery(
        int idBenhNhan,
        PhanQuyenNguCanh nguCanhPhien,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements IQuery<List<LichHenTongHopDTO>> {

    public GetSapToiLichHenQuery(int patientId, PhanQuyenNguCanh sessionContext) {
        this(patientId, sessionContext, null);
    }

    public GetSapToiLichHenQuery(int patientId) {

        this(patientId, null, null);
    }

    public PhanQuyenNguCanh authorizationContext() {
        return nguCanhPhien;
    }

    public KiemToanTacNhanNguCanh auditContext() {
        return nguCanhTacNhanKiemToan;
    }
}
