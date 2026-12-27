package vn.clinicmanagement.application.prescription.get;

import vn.clinicmanagement.application.prescription.DonThuocDTO;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQuery;

import java.util.List;
import java.util.UUID;

public record GetDonThuocTheoLuotKhamQuery(
        int idLuotKham,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements IQuery<List<DonThuocDTO>> {

    public GetDonThuocTheoLuotKhamQuery(int visitId, PhanQuyenNguCanh authorizationContext) {
        this(visitId, authorizationContext, createTacNhanKiemToan(authorizationContext));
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
