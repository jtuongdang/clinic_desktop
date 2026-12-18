package vn.clinicmanagement.domain.common.enums;

public enum LoaiMatHang {
    THUOC(1, "Thuốc"),
    VAT_TU(2, "Vật tư y tế"),
    HOA_CHAT(3, "Hóa chất");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    LoaiMatHang(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static LoaiMatHang fromValue(int value) {
        for (LoaiMatHang phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown LoaiItem value: " + value);
    }
}
