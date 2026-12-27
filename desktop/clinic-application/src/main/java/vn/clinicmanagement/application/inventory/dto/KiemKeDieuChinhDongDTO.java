package vn.clinicmanagement.application.inventory.dto;

import java.math.BigDecimal;

public record KiemKeDieuChinhDongDTO(
        int idTonKho,
        BigDecimal soLuongTruoc,
        BigDecimal soLuongSau,
        BigDecimal chenhLech) {
}
