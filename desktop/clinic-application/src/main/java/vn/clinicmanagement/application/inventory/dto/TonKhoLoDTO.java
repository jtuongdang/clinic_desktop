package vn.clinicmanagement.application.inventory.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TonKhoLoDTO(
        int idTonKho,
        String soLo,
        LocalDate hanSuDung,
        BigDecimal soLuongTon,
        BigDecimal giaNhap,
        BigDecimal giaBan,
        boolean hetHan) {
}
