package vn.clinicmanagement.domain.common.enums;

public enum TrangThaiKiemKe {
    MOI_TAO(1, "Mới tạo"),
    DA_NOP(2, "Đã nộp"),
    DA_DUYET(3, "Đã duyệt"),
    DA_HUY(4, "Đã hủy");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    TrangThaiKiemKe(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static TrangThaiKiemKe fromValue(int value) {
        for (TrangThaiKiemKe phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown TrangThaiKiemKe value: " + value);
    }
}
