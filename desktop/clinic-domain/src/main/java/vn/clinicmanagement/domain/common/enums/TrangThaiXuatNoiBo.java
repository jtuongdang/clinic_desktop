package vn.clinicmanagement.domain.common.enums;

public enum TrangThaiXuatNoiBo {
    CHO_DUYET(0, "Chờ duyệt"),
    DA_DUYET(1, "Đã duyệt"),
    DA_NHAN_HANG(2, "Đã nhận hàng"),
    TU_CHOI(3, "Từ chối");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    TrangThaiXuatNoiBo(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static TrangThaiXuatNoiBo fromValue(int value) {
        for (TrangThaiXuatNoiBo phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown TrangThaiXuatNoiBo value: " + value);
    }
}
