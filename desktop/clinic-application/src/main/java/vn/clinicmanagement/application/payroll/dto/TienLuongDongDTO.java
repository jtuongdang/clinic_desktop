package vn.clinicmanagement.application.payroll.dto;

import java.math.BigDecimal;

public record TienLuongDongDTO(
        int idBangLuong,
        int idNhanVien,
        BigDecimal luongCoBan,
        BigDecimal heSoLuong,
        BigDecimal tongPhuCap,
        BigDecimal tongPhiKham,
        BigDecimal tongKhoanTru,
        BigDecimal luongThucLanh) {}
