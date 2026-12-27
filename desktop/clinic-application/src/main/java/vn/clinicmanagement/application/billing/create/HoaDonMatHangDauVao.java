package vn.clinicmanagement.application.billing.create;

import java.math.BigDecimal;

public record HoaDonMatHangDauVao(
        String loaiMatHang,
        int idNguon,
        String moTa,
        BigDecimal soLuong,
        BigDecimal donGia
) {}
