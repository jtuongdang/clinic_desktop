package vn.clinicmanagement.domain.common.valueobjects;

import java.io.Serializable;
import java.util.Objects;
import java.util.regex.Pattern;

public final class DienThoaiSo implements Serializable {
    private static final Pattern SO_DIEN_THOAI_MAU = Pattern.compile("^(0|\\+84)[35789][0-9]{8}$");
    private final String value;

    public DienThoaiSo(String rawPhone) {
        if (rawPhone == null || rawPhone.isBlank()) throw new IllegalArgumentException("Số điện thoại không được trống.");
        String cleaned = rawPhone.replaceAll("[\\s.-]", "");
        if (!SO_DIEN_THOAI_MAU.matcher(cleaned).matches()) throw new IllegalArgumentException("Số điện thoại không hợp lệ.");
        this.value = cleaned;
    }

    public String getValue() { return value; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DienThoaiSo doiTuongSoSanh = (DienThoaiSo) o;
        return Objects.equals(value, doiTuongSoSanh.value);
    }

    @Override
    public int hashCode() { return Objects.hash(value); }

    @Override
    public String toString() { return value; }
}
