package vn.clinicmanagement.domain.common.enums;

public enum LoaiGiaoDichKho {
    NHAP(1, "Nhập kho"),
    XUAT_DON(2, "Xuất đơn thuốc"),
    XUAT_BAN_LE(3, "Xuất bán lẻ"),
    XUAT_THU_THUAT(4, "Xuất thủ thuật"),
    DIEU_CHINH(5, "Điều chỉnh"),
    HUY(6, "Hủy"),
    TRA_NCC(7, "Trả NCC"),
    NHAP_TRA_BENH_NHAN(8, "Bệnh nhân hoàn trả"),
    XUAT_CAP_PHAT_KHOA_PHONG(9, "Cấp phát khoa phòng");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    LoaiGiaoDichKho(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static LoaiGiaoDichKho fromValue(int value) {
        for (LoaiGiaoDichKho phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown LoaiGiaoDichKho value: " + value);
    }
}
