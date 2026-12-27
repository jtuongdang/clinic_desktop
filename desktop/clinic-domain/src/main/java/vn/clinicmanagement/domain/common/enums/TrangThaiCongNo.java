package vn.clinicmanagement.domain.common.enums;

public enum TrangThaiCongNo {
    DANG_NO(1, "Đang nợ"),
    DA_TAT_TOAN(2, "Đã tất toán"),
    QUA_HAN(3, "Quá hạn");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    TrangThaiCongNo(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static TrangThaiCongNo fromValue(int value) {
        for (TrangThaiCongNo phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown TrangThaiCongNo value: " + value);
    }
}
