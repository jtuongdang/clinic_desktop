package vn.clinicmanagement.application.prescription.approve;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.Command;

import java.util.UUID;

public record ApproveDonThuocCommand(
        int idDonThuoc,
        int idBacSi,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements Command<ApproveDonThuocBienNhan> {

    public ApproveDonThuocCommand(
            int prescriptionId, int doctorId, PhanQuyenNguCanh authorizationContext) {
        this(prescriptionId, doctorId, authorizationContext, taoTacNhanKiemToan(authorizationContext));
    }

    private static KiemToanTacNhanNguCanh taoTacNhanKiemToan(PhanQuyenNguCanh context) {
        return context != null && context.isValid()
                ? new KiemToanTacNhanNguCanh(
                        context.idNhanVien(),
                        context.idVaiTro(),
                        context.maVaiTro(),
                        context.idCoSo(),
                        context.idKhoa(),
                        null,
                        UUID.randomUUID())
                : null;
    }
}
