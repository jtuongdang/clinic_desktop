package vn.clinicmanagement.application.prescription.get;

import vn.clinicmanagement.application.prescription.DonThuocDTO;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.Query;

import java.util.List;
import java.util.UUID;

public record GetDonThuocTheoLuotKhamQuery(
        int idLuotKham,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements Query<List<DonThuocDTO>> {

    public GetDonThuocTheoLuotKhamQuery(int visitId, PhanQuyenNguCanh authorizationContext) {
        this(visitId, authorizationContext, taoTacNhanKiemToan(authorizationContext));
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
