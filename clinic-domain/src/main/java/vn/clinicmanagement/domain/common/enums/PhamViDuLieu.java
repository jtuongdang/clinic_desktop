package vn.clinicmanagement.domain.common.enums;

public enum PhamViDuLieu {
    TOAN_HE_THONG(1, "Toàn hệ thống"),
    CO_SO(2, "Cơ sở"),
    KHOA_PHONG(3, "Khoa phòng"),
    CHI_NHANH(4, "Chi nhánh"),
    PHAN_CONG(5, "Theo phân công"),
    CA_NHAN(6, "Cá nhân"),
    KHO_DUOC_GIAO(7, "Kho được giao");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    PhamViDuLieu(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static PhamViDuLieu fromValue(int value) {
        for (PhamViDuLieu phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown PhamViDuLieu value: " + value);
    }
}
