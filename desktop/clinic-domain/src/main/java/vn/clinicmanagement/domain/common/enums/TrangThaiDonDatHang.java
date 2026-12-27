package vn.clinicmanagement.domain.common.enums;

public enum TrangThaiDonDatHang {
    CHO_DUYET(1, "Chờ duyệt"),
    DA_DAT(2, "Đã đặt hàng"),
    GIAO_MOT_PHAN(3, "Giao một phần"),
    HOAN_THANH(4, "Hoàn thành"),
    DA_HUY(5, "Đã hủy");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    TrangThaiDonDatHang(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static TrangThaiDonDatHang fromValue(int value) {
        for (TrangThaiDonDatHang phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown TrangThaiDonDatHang value: " + value);
    }
}
