package vn.clinicmanagement.domain.common.enums;

public enum TrangThaiNhaCungCap {
    HOAT_DONG(1, "Đang hợp tác"),
    NGUNG_HOP_TAC(2, "Ngừng hợp tác");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    TrangThaiNhaCungCap(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static TrangThaiNhaCungCap fromValue(int value) {
        for (TrangThaiNhaCungCap phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown TrangThaiNhaCungCap value: " + value);
    }
}
