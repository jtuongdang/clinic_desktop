package vn.clinicmanagement.application.examination.add;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;

import java.util.UUID;

public record AddChanDoanCommand(
        int idLuotKham,
        int idBacSi,
        Integer idICD,
        String chanDoanDangChu,
        boolean laChinh,
        String loaiChanDoan,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements ICommand<AddChanDoanBienNhan> {

    public AddChanDoanCommand(int visitId, int doctorId, Integer icdId, String chanDoanText,
                               boolean laChinh, String loaiChanDoan, PhanQuyenNguCanh authorizationContext) {
        this(visitId, doctorId, icdId, chanDoanText, laChinh, loaiChanDoan, authorizationContext,
                createTacNhanKiemToan(authorizationContext));
    }

    public AddChanDoanCommand(int visitId, int doctorId, String chanDoanText, boolean laChinh,
                               PhanQuyenNguCanh authorizationContext) {
        this(visitId, doctorId, null, chanDoanText, laChinh, null, authorizationContext);
    }

    private static KiemToanTacNhanNguCanh createTacNhanKiemToan(PhanQuyenNguCanh context) {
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
