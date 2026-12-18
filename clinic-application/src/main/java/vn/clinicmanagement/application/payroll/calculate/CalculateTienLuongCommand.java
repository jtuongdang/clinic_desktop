package vn.clinicmanagement.application.payroll.calculate;

import vn.clinicmanagement.application.common.Command;

import java.math.BigDecimal;

public record CalculateTienLuongCommand(
        int idKyLuong,
        int idNhanVien,
        BigDecimal luongCoBan,
        BigDecimal heSoLuong,
        BigDecimal tongPhuCap,
        BigDecimal tongPhiKham,
        BigDecimal tongKhoanTru
) implements Command<CalculateTienLuongBienNhan> {}
