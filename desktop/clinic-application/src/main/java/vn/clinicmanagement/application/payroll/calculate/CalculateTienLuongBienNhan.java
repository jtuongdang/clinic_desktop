package vn.clinicmanagement.application.payroll.calculate;

import java.math.BigDecimal;

public record CalculateTienLuongBienNhan(
        int idBangLuong,
        int idKyLuong,
        int idNhanVien,
        BigDecimal luongCoBan,
        BigDecimal heSoLuong,
        BigDecimal tongPhuCap,
        BigDecimal tongPhiKham,
        BigDecimal tongKhoanTru,
        BigDecimal luongThucLanh) {}
