package vn.clinicmanagement.domain.common.enums;

public enum TrangThaiPhieuNhap {
    TAM(1, "Lưu tạm"),
    CHO_DUYET(2, "Chờ duyệt"),
    DA_NHAP(3, "Đã nhập"),
    DA_HUY(4, "Đã hủy");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    TrangThaiPhieuNhap(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static TrangThaiPhieuNhap fromValue(int value) {
        for (TrangThaiPhieuNhap phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown TrangThaiPhieuNhap value: " + value);
    }
}
