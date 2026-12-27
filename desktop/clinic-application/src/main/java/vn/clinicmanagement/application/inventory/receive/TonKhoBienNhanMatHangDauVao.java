package vn.clinicmanagement.application.inventory.receive;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TonKhoBienNhanMatHangDauVao(
        int idMatHang,
        String soLo,
        LocalDate hanSuDung,
        BigDecimal soLuong,
        BigDecimal giaNhap,
        BigDecimal giaBan) {
}
