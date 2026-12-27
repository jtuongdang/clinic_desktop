package vn.clinicmanagement.domain.common.enums;

public enum TrangThaiDieuChinhChamCong {
    CHO_DUYET(1, "Chờ duyệt"),
    DA_DUYET(2, "Đã duyệt"),
    TU_CHOI(3, "Từ chối");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    TrangThaiDieuChinhChamCong(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static TrangThaiDieuChinhChamCong fromValue(int value) {
        for (TrangThaiDieuChinhChamCong phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown TrangThaiDieuChinhChamCong value: " + value);
    }
}
