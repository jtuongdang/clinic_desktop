package vn.clinicmanagement.domain.prescription.valueobjects;

import java.io.Serializable;
import java.math.BigDecimal;

/** Value Object bất biến gom nhóm chỉ dẫn liều dùng thuốc của một dòng chi tiết đơn thuốc. */
public record LieuDungThuoc(
        String duongDung,
        String lieuDung,
        String tanSuat,
        Integer soNgay,
        BigDecimal sang,
        BigDecimal trua,
        BigDecimal chieu,
        BigDecimal toi,
        String huongDan
) implements Serializable {
    public static final LieuDungThuoc EMPTY = new LieuDungThuoc(
            "Uống", "", "", null, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, "");

    public boolean hasChiDanLieu() {
        return (lieuDung != null && !lieuDung.isBlank())
                || isPositive(sang) || isPositive(trua) || isPositive(chieu) || isPositive(toi);
    }

    public BigDecimal tongLieuMotNgay() {
        return nz(sang).add(nz(trua)).add(nz(chieu)).add(nz(toi));
    }

    private static boolean isPositive(BigDecimal v) {
        return v != null && v.signum() > 0;
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
