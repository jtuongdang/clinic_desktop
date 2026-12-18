package vn.clinicmanagement.domain.common.enums;

public enum LoaiCoSo {
    PHONG_KHAM_DA_KHOA(3, "Phòng khám đa khoa");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    LoaiCoSo(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static LoaiCoSo fromValue(int value) {
        for (LoaiCoSo phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown LoaiCoSo value: " + value);
    }
}
