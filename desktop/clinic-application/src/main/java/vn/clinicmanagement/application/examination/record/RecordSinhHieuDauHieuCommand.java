package vn.clinicmanagement.application.examination.record;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;

import java.math.BigDecimal;
import java.util.UUID;

public record RecordSinhHieuDauHieuCommand(
        int idLuotKham,
        Integer mach,
        BigDecimal nhietDo,
        Integer huyetApTamThu,
        Integer huyetApTamTruong,
        Integer nhipTho,
        BigDecimal canNang,
        BigDecimal chieuCao,
        BigDecimal spo2,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements ICommand<RecordSinhHieuDauHieuBienNhan> {

    public RecordSinhHieuDauHieuCommand(
            int visitId,
            Integer mach,
            BigDecimal nhietDo,
            Integer huyetApTamThu,
            Integer huyetApTamTruong,
            Integer nhipTho,
            BigDecimal canNang,
            BigDecimal chieuCao,
            BigDecimal spo2,
            PhanQuyenNguCanh authorizationContext) {
        this(visitId, mach, nhietDo, huyetApTamThu, huyetApTamTruong, nhipTho, canNang, chieuCao, spo2,
                authorizationContext, auditActor(authorizationContext));
    }

    public RecordSinhHieuDauHieuCommand(int visitId, PhanQuyenNguCanh authorizationContext) {
        this(visitId, null, null, null, null, null, null, null, null, authorizationContext);
    }

    private static KiemToanTacNhanNguCanh auditActor(PhanQuyenNguCanh context) {
        return context != null && context.isValid()
                ? new KiemToanTacNhanNguCanh(context.idNhanVien(), context.idVaiTro(), context.maVaiTro(),
                        context.idCoSo(), context.idKhoa(), null, UUID.randomUUID())
                : null;
    }
}
