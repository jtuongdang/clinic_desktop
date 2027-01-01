package vn.clinicmanagement.domain.common.enums;

public enum TrangThaiLichHen {
    CHO_XAC_NHAN(1, "Chờ xác nhận"),
    DA_XAC_NHAN(2, "Đã xác nhận"),
    DA_DEN(3, "Đã đến"),
    DA_HUY(4, "Đã hủy"),
    HOAN_THANH(5, "Hoàn thành"),
    KHONG_DEN(6, "Không đến");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    TrangThaiLichHen(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static TrangThaiLichHen fromValue(int value) {
        for (TrangThaiLichHen phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown TrangThaiLichHen value: " + value);
    }
}
