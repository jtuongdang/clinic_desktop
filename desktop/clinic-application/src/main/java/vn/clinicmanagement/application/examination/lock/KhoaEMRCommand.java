package vn.clinicmanagement.application.examination.lock;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;

import java.util.UUID;

public record KhoaEMRCommand(
        int idLuotKham,
        int idBacSi,
        String chuKy,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements ICommand<KhoaEMRBienNhan> {

    public KhoaEMRCommand(int visitId, int doctorId, String signature,
                          PhanQuyenNguCanh authorizationContext) {
        this(visitId, doctorId, signature, authorizationContext,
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
