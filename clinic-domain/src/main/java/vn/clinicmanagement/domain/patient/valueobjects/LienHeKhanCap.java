package vn.clinicmanagement.domain.patient.valueobjects;

import vn.clinicmanagement.domain.common.valueobjects.DienThoaiSo;

import java.io.Serializable;

/** Value Object bất biến biểu diễn thông tin người liên hệ khẩn cấp của bệnh nhân. */
public record LienHeKhanCap(String ten, String dienThoai) implements Serializable {
    public static final LienHeKhanCap EMPTY = new LienHeKhanCap(null, null);

    public boolean isEmpty() {
        return (ten == null || ten.isBlank()) && (dienThoai == null || dienThoai.isBlank());
    }

    public DienThoaiSo toDienThoaiSo() {
        return dienThoai == null || dienThoai.isBlank() ? null : new DienThoaiSo(dienThoai);
    }
}
