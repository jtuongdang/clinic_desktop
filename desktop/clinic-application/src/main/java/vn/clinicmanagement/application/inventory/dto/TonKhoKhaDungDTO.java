package vn.clinicmanagement.application.inventory.dto;

import java.math.BigDecimal;
import java.util.List;

public record TonKhoKhaDungDTO(
        int idKho,
        int idMatHang,
        String maMatHang,
        String tenMatHang,
        BigDecimal tongTonKhaDung,
        List<TonKhoLoDTO> cacLo) {
}
