package vn.clinicmanagement.domain.common.enums;

public enum GioiTinh {
    M(1, "Nam"),
    F(2, "Nữ"),
    O(3, "Khác");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    GioiTinh(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static GioiTinh fromValue(int value) {
        for (GioiTinh phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown GioiTinh value: " + value);
    }
}
