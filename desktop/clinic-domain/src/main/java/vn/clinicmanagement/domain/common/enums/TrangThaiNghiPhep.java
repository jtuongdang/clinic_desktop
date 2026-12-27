package vn.clinicmanagement.domain.common.enums;

public enum TrangThaiNghiPhep {
    CHO_DUYET(1, "Chờ duyệt"),
    DA_DUYET(2, "Đã duyệt"),
    TU_CHOI(3, "Từ chối"),
    HUY(4, "Đã hủy");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    TrangThaiNghiPhep(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static TrangThaiNghiPhep fromValue(int value) {
        for (TrangThaiNghiPhep phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown TrangThaiNghiPhep value: " + value);
    }
}
