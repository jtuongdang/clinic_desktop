package vn.clinicmanagement.domain.common.enums;

public enum LoaiNghiPhep {
    PHEP_NAM(1, "Phép năm"),
    PHEP_BENH(2, "Phép bệnh"),
    PHEP_RIENG(3, "Phép riêng"),
    KHONG_LUONG(4, "Không lương");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    LoaiNghiPhep(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static LoaiNghiPhep fromValue(int value) {
        for (LoaiNghiPhep phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown LoaiNghiPhep value: " + value);
    }
}
