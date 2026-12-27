package vn.clinicmanagement.application.billing.create;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;

import java.math.BigDecimal;
import java.util.List;

public record CreateHoaDonCommand(
        int idLuotKham,
        int idBenhNhan,
        int idCoSo,
        BigDecimal soTienBaoHiemDaTra,
        BigDecimal soTienTamUng,
        BigDecimal soTienGiamGia,
        BigDecimal phanTramGiamGia,
        String lyDoGiamGia,
        String ghiChu,
        List<HoaDonMatHangDauVao> cacMatHang,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan
) implements ICommand<CreateHoaDonBienNhan> {}
