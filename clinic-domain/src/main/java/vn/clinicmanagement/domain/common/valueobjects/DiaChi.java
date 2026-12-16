package vn.clinicmanagement.domain.common.valueobjects;

import java.io.Serializable;

/** Value Object bất biến biểu diễn địa chỉ hành chính và số nhà/thôn/phố. */
public record DiaChi(String soNhaThonPho, String maXa, String diaChiDayDu) implements Serializable {
    public static final DiaChi EMPTY = new DiaChi(null, null, null);

    public boolean isEmpty() {
        return (soNhaThonPho == null || soNhaThonPho.isBlank())
                && (maXa == null || maXa.isBlank())
                && (diaChiDayDu == null || diaChiDayDu.isBlank());
    }
}
