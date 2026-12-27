package vn.clinicmanagement.domain.inventory.valueobjects;

import vn.clinicmanagement.domain.common.valueobjects.Tien;

import java.io.Serializable;
import java.math.BigDecimal;

/** Value Object bất biến biểu diễn cặp giá nhập và giá bán mặc định của mặt hàng. */
public record GiaMatHang(BigDecimal giaNhap, BigDecimal giaBan) implements Serializable {
    public static final GiaMatHang KHONG = new GiaMatHang(BigDecimal.ZERO, BigDecimal.ZERO);

    public GiaMatHang {
        giaNhap = giaNhap != null ? giaNhap : BigDecimal.ZERO;
        giaBan = giaBan != null ? giaBan : BigDecimal.ZERO;
        if (giaNhap.signum() < 0 || giaBan.signum() < 0) {
            throw new IllegalArgumentException("Giá nhập và giá bán không được âm.");
        }
    }

    public Tien giaNhapVO() { return new Tien(giaNhap); }
    public Tien giaBanVO() { return new Tien(giaBan); }

    public BigDecimal bienLoiNhuan() {
        return giaBan.subtract(giaNhap);
    }
}
