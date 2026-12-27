package vn.clinicmanagement.domain.common.enums;

public enum HinhThucDieuTri {
    NGOAI_TRU(1, "Ngoại trú"),
    NOI_TRU(2, "Nội trú"),
    CAP_CUU(3, "Cấp cứu");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    HinhThucDieuTri(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static HinhThucDieuTri fromValue(int value) {
        for (HinhThucDieuTri phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown HinhThucDieuTri value: " + value);
    }
}
