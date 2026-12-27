package vn.clinicmanagement.domain.common.enums;

public enum TrangThaiKho {
    HOAT_DONG(1, "Hoạt động"),
    TAM_NGUNG(2, "Tạm ngưng"),
    DONG_CUA(3, "Đóng cửa");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    TrangThaiKho(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static TrangThaiKho fromValue(int value) {
        for (TrangThaiKho phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown TrangThaiKho value: " + value);
    }
}
