package vn.clinicmanagement.application.inventory.dto;

import java.math.BigDecimal;

public record DaCapPhatMatHangPhanBoDTO(
        int idMatHang,
        int idTonKho,
        String soLo,
        BigDecimal soLuongDaCapPhat) {
}
