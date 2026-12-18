package vn.clinicmanagement.domain.common.enums;

public enum HanhDongQuyen {
    XEM(1, "Xem"),
    TAO(2, "Tạo"),
    SUA(3, "Sửa"),
    XOA(4, "Xóa"),
    DUYET(5, "Duyệt"),
    IN(6, "In"),
    XUAT_FILE(7, "Xuất file"),
    MO_KHOA_EMR(8, "Mở khóa EMR"),
    AUDIT_READ(9, "Đọc nhật ký kiểm toán"),
    XUAT_KHO(10, "Xuất kho"),
    NHAN_KHO(11, "Nhận kho"),
    DAO_GIAO_DICH(12, "Đảo giao dịch"),
    GHI_NHAN_TIEU_HAO(13, "Ghi nhận tiêu hao dịch vụ");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    HanhDongQuyen(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static HanhDongQuyen fromValue(int value) {
        for (HanhDongQuyen phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown HanhDongQuyen value: " + value);
    }
}
