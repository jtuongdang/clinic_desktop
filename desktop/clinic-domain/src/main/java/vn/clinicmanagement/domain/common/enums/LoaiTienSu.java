package vn.clinicmanagement.domain.common.enums;

public enum LoaiTienSu {
    BENH_NEN(1, "Bệnh nền"),
    DI_UNG(2, "Dị ứng"),
    PHAU_THUAT(3, "Phẫu thuật"),
    TIEN_SU_GIA_DINH(4, "Tiền sử gia đình"),
    THOI_QUEN_SINH_HOAT(5, "Thói quen sinh hoạt");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    LoaiTienSu(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static LoaiTienSu fromValue(int value) {
        for (LoaiTienSu phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown LoaiTienSu value: " + value);
    }
}
