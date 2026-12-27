package vn.clinicmanagement.domain.common.enums;

public enum TrangThaiDonThuoc {
    TAM(1, "Lưu tạm"),
    DA_DUYET(2, "Đã duyệt"),
    DA_XUAT_HET(3, "Đã xuất hết"),
    HUY(4, "Đã hủy");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    TrangThaiDonThuoc(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static TrangThaiDonThuoc fromValue(int value) {
        for (TrangThaiDonThuoc phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown TrangThaiDonThuoc value: " + value);
    }
}
