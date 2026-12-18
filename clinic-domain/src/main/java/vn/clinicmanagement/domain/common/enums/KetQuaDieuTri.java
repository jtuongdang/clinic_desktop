package vn.clinicmanagement.domain.common.enums;

public enum KetQuaDieuTri {
    KHOI(1, "Khỏi"),
    DO_GIAM(2, "Đỡ / Giảm"),
    KHONG_THAY_DOI(3, "Không thay đổi"),
    NANG_HON(4, "Nặng hơn"),
    TU_VONG(5, "Tử vong");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    KetQuaDieuTri(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static KetQuaDieuTri fromValue(int value) {
        for (KetQuaDieuTri phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown KetQuaDieuTri value: " + value);
    }
}
