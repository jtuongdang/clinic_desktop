package vn.clinicmanagement.domain.common.enums;

public enum TrangThaiLichLamViec {
    LAM_VIEC(1, "Làm việc"),
    NGHI(2, "Nghỉ"),
    HUY(3, "Hủy");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    TrangThaiLichLamViec(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static TrangThaiLichLamViec fromValue(int value) {
        for (TrangThaiLichLamViec phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown TrangThaiLichLamViec value: " + value);
    }
}
