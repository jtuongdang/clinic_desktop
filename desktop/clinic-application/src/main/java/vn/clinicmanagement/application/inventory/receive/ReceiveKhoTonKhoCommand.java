package vn.clinicmanagement.application.inventory.receive;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;

import java.util.List;
import java.util.UUID;

public record ReceiveKhoTonKhoCommand(
        String soPhieuNhap,
        int idKho,
        int idNhaCungCap,
        List<TonKhoBienNhanMatHangDauVao> cacMatHang,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements ICommand<ReceiveKhoTonKhoBienNhan> {

    public ReceiveKhoTonKhoCommand {
        cacMatHang = cacMatHang != null ? List.copyOf(cacMatHang) : null;
    }

    public ReceiveKhoTonKhoCommand(
            String soPhieuNhap,
            int warehouseId,
            int supplierId,
            List<TonKhoBienNhanMatHangDauVao> items,
            PhanQuyenNguCanh authorizationContext) {
        this(soPhieuNhap, warehouseId, supplierId, items, authorizationContext, createTacNhanKiemToan(authorizationContext));
    }

    public static KiemToanTacNhanNguCanh createTacNhanKiemToan(PhanQuyenNguCanh authorizationContext) {
        if (authorizationContext == null || !authorizationContext.isValid()) {
            return null;
        }
        return new KiemToanTacNhanNguCanh(
                authorizationContext.idNhanVien(),
                authorizationContext.idVaiTro(),
                authorizationContext.maVaiTro(),
                authorizationContext.idCoSo(),
                authorizationContext.idKhoa(),
                null,
                authorizationContext.idPhien() != null ? authorizationContext.idPhien() : UUID.randomUUID());
    }
}
