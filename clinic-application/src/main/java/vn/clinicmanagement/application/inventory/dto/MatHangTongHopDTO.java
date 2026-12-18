package vn.clinicmanagement.application.inventory.dto;

import vn.clinicmanagement.domain.common.enums.LoaiMatHang;

import java.math.BigDecimal;

public record MatHangTongHopDTO(
        int id,
        String maMatHang,
        String tenMatHang,
        LoaiMatHang loaiMatHang,
        String hoatChat,
        String hamLuong,
        String donViCoBan,
        BigDecimal giaBanMacDinh,
        boolean hoatDong) {
}
