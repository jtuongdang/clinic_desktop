package vn.clinicmanagement.application.payroll.calculate;

import vn.clinicmanagement.application.common.interfaces.ICommand;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;

import java.math.BigDecimal;

public record CalculateTienLuongCommand(
        int idKyLuong,
        int idNhanVien,
        BigDecimal luongCoBan,
        BigDecimal heSoLuong,
        BigDecimal tongPhuCap,
        BigDecimal tongPhiKham,
        BigDecimal tongKhoanTru,
        PhanQuyenNguCanh nguCanhPhanQuyen
) implements ICommand<CalculateTienLuongBienNhan> {
    public CalculateTienLuongCommand(int idKyLuong, int idNhanVien, BigDecimal luongCoBan,
            BigDecimal heSoLuong, BigDecimal tongPhuCap, BigDecimal tongPhiKham, BigDecimal tongKhoanTru) {
        this(idKyLuong, idNhanVien, luongCoBan, heSoLuong, tongPhuCap, tongPhiKham, tongKhoanTru, null);
    }
}
