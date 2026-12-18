package vn.clinicmanagement.application.inventory.create;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.Command;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateMatHangCommand(
        String maMatHang,
        String tenMatHang,
        LoaiMatHang loaiMatHang,
        String hoatChat,
        String hamLuong,
        String donViCoBan,
        String quyCachDongGoi,
        BigDecimal giaNhapMacDinh,
        BigDecimal giaBanMacDinh,
        BigDecimal tonToiThieu,
        BigDecimal tonToiDa,
        String dangBaoChe,
        String nuocSanXuat,
        String hangSanXuat,
        String soDangKy,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements Command<CreateMatHangBienNhan> {

    public CreateMatHangCommand(
            String maItem,
            String tenItem,
            LoaiMatHang loaiItem,
            String hoatChat,
            String hamLuong,
            String donViCoBan,
            String quyCachDongGoi,
            BigDecimal giaNhapMacDinh,
            BigDecimal giaBanMacDinh,
            BigDecimal tonToiThieu,
            BigDecimal tonToiDa,
            String dangBaoChe,
            String nuocSanXuat,
            String hangSanXuat,
            String soDangKy,
            PhanQuyenNguCanh authorizationContext) {
        this(maItem, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, quyCachDongGoi,
                giaNhapMacDinh, giaBanMacDinh, tonToiThieu, tonToiDa, dangBaoChe, nuocSanXuat,
                hangSanXuat, soDangKy, authorizationContext, taoTacNhanKiemToan(authorizationContext));
    }

    private static KiemToanTacNhanNguCanh taoTacNhanKiemToan(PhanQuyenNguCanh context) {
        return context != null && context.isValid()
                ? new KiemToanTacNhanNguCanh(context.idNhanVien(), context.idVaiTro(), context.maVaiTro(),
                        context.idCoSo(), context.idKhoa(), null, UUID.randomUUID())
                : null;
    }
}
