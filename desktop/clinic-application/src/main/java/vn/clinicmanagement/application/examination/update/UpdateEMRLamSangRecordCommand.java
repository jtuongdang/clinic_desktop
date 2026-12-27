package vn.clinicmanagement.application.examination.update;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;

import java.util.UUID;

public record UpdateEMRLamSangRecordCommand(
        int idLuotKham,
        int idBacSi,
        String quaTrinhBenhLy,
        String tienSuBanThan,
        String tienSuGiaDinh,
        String khamToanThan,
        String khamBoPhan,
        String tomTatBenhAn,
        String huongDieuTri,
        String loiDanBacSi,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan
) implements ICommand<UpdateEMRLamSangRecordBienNhan> {

    public UpdateEMRLamSangRecordCommand(
            int visitId,
            int doctorId,
            String quaTrinhBenhLy,
            String tienSuBanThan,
            String tienSuGiaDinh,
            String khamToanThan,
            String khamBoPhan,
            String tomTatBenhAn,
            String huongDieuTri,
            String loiDanBacSi,
            PhanQuyenNguCanh authorizationContext
    ) {
        this(visitId, doctorId, quaTrinhBenhLy, tienSuBanThan, tienSuGiaDinh,
                khamToanThan, khamBoPhan, tomTatBenhAn, huongDieuTri, loiDanBacSi,
                authorizationContext, createTacNhanKiemToan(authorizationContext));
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
