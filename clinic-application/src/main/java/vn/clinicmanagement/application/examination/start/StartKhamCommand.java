package vn.clinicmanagement.application.examination.start;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;

import java.util.UUID;

public record StartKhamCommand(
        int idLuotKham,
        int idBacSi,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements ICommand<StartKhamBienNhan> {

    public StartKhamCommand(int visitId, int doctorId, PhanQuyenNguCanh authorizationContext) {
        this(visitId, doctorId, authorizationContext,
                authorizationContext != null && authorizationContext.isValid()
                        ? new KiemToanTacNhanNguCanh(
                                authorizationContext.idNhanVien(),
                                authorizationContext.idVaiTro(),
                                authorizationContext.maVaiTro(),
                                authorizationContext.idCoSo(),
                                authorizationContext.idKhoa(),
                                null,
                                UUID.randomUUID())
                        : null);
    }
}
