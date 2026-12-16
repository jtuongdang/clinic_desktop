package vn.clinicmanagement.domain.identity.valueobjects;

import vn.clinicmanagement.domain.common.valueobjects.Tien;

import java.io.Serializable;
import java.math.BigDecimal;

/** Value Object bất biến biểu diễn cấu trúc lương cơ bản, hệ số và phụ cấp của nhân viên. */
public record ThongTinLuongNhanVien(BigDecimal luongCoBan, BigDecimal heSoLuong, BigDecimal phuCap) implements Serializable {
    public static final ThongTinLuongNhanVien EMPTY = new ThongTinLuongNhanVien(BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ZERO);

    public ThongTinLuongNhanVien {
        luongCoBan = luongCoBan != null ? luongCoBan : BigDecimal.ZERO;
        heSoLuong = heSoLuong != null ? heSoLuong : BigDecimal.ONE;
        phuCap = phuCap != null ? phuCap : BigDecimal.ZERO;
        if (luongCoBan.signum() < 0) throw new IllegalArgumentException("Lương cơ bản không được âm.");
        if (heSoLuong.signum() <= 0) throw new IllegalArgumentException("Hệ số lương phải lớn hơn 0.");
        if (phuCap.signum() < 0) throw new IllegalArgumentException("Phụ cấp không được âm.");
    }

    public Tien luongTheoHeSo() {
        return new Tien(luongCoBan.multiply(heSoLuong));
    }

    public Tien tongThuNhapCoDinh() {
        return new Tien(luongCoBan.multiply(heSoLuong).add(phuCap));
    }
}
