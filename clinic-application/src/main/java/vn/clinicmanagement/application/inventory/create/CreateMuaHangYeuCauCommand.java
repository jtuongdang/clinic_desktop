package vn.clinicmanagement.application.inventory.create;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.Command;

import java.util.List;
import java.util.UUID;

public record CreateMuaHangYeuCauCommand(
        String soDonDatHang,
        int idNhaCungCap,
        List<MuaHangYeuCauMatHangDauVao> cacMatHang,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements Command<CreateMuaHangYeuCauBienNhan> {

    public CreateMuaHangYeuCauCommand(
            String soDonDatHang,
            int supplierId,
            List<MuaHangYeuCauMatHangDauVao> items,
            PhanQuyenNguCanh authorizationContext) {
        this(soDonDatHang, supplierId, items, authorizationContext, taoTacNhanKiemToan(authorizationContext));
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
