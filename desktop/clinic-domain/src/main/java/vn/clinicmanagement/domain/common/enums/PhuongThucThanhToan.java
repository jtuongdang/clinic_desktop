package vn.clinicmanagement.domain.common.enums;

public enum PhuongThucThanhToan {
    TIEN_MAT(1, "Tiền mặt"),
    CHUYEN_KHOAN(2, "Chuyển khoản"),
    THE(3, "Thẻ ngân hàng"),
    BAO_HIEM(4, "Bảo hiểm chi trả");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    PhuongThucThanhToan(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static PhuongThucThanhToan fromValue(int value) {
        for (PhuongThucThanhToan phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown PhuongThucThanhToan value: " + value);
    }
}
