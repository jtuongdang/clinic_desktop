package vn.clinicmanagement.domain.common.enums;

public enum TrangThaiHoaDon {
    CHO_THANH_TOAN(1, "Chờ thanh toán"),
    THANH_TOAN_MOT_PHAN(2, "Thanh toán một phần"),
    DA_THANH_TOAN(3, "Đã thanh toán"),
    DA_HUY(4, "Đã hủy");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    TrangThaiHoaDon(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static TrangThaiHoaDon fromValue(int value) {
        for (TrangThaiHoaDon phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown TrangThaiHoaDon value: " + value);
    }
}
