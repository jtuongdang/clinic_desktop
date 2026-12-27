package vn.clinicmanagement.domain.payroll.valueobjects;

import vn.clinicmanagement.domain.common.valueobjects.Tien;

import java.io.Serializable;
import java.math.BigDecimal;

/** Value Object bất biến tổng hợp các khoản cấu thành bảng lương nhân viên. */
public record TongHopLuong(
        BigDecimal luongCoBan,
        BigDecimal heSoLuong,
        BigDecimal tongPhuCap,
        BigDecimal tongThuLaoKham,
        BigDecimal tongKhauTru,
        BigDecimal thucLinh
) implements Serializable {
    public TongHopLuong {
        luongCoBan = nz(luongCoBan);
        heSoLuong = heSoLuong != null ? heSoLuong : BigDecimal.ONE;
        tongPhuCap = nz(tongPhuCap);
        tongThuLaoKham = nz(tongThuLaoKham);
        tongKhauTru = nz(tongKhauTru);
        thucLinh = nz(thucLinh);
    }

    public Tien tongThuNhapTruocKhauTru() {
        return new Tien(luongCoBan.multiply(heSoLuong).add(tongPhuCap).add(tongThuLaoKham));
    }

    public Tien thucLinhVO() {
        return new Tien(thucLinh.max(BigDecimal.ZERO));
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
