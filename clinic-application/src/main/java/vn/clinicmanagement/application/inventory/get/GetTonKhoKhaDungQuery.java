package vn.clinicmanagement.application.inventory.get;

import vn.clinicmanagement.application.inventory.dto.TonKhoKhaDungDTO;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.Query;

import java.util.UUID;

public record GetTonKhoKhaDungQuery(
        int idKho,
        int idMatHang,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements Query<TonKhoKhaDungDTO> {

    public GetTonKhoKhaDungQuery(int warehouseId, int itemId, PhanQuyenNguCanh authorizationContext) {
        this(warehouseId, itemId, authorizationContext, taoTacNhanKiemToan(authorizationContext));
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
