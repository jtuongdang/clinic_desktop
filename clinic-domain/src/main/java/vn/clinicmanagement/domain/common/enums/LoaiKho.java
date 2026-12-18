package vn.clinicmanagement.domain.common.enums;

public enum LoaiKho {
    THUOC(1, "Kho thuốc"),
    VAT_TU(2, "Kho vật tư"),
    TONG_HOP(3, "Kho tổng hợp");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    LoaiKho(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static LoaiKho fromValue(int value) {
        for (LoaiKho phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown LoaiKho value: " + value);
    }
}
