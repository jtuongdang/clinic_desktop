package vn.clinicmanagement.application.inventory.receive;

import java.math.BigDecimal;

public record ReceiveKhoTonKhoBienNhan(
        int idPhieuThu,
        String soPhieuNhap,
        BigDecimal tongTien,
        int tongSoLoDaNhap) {
}
