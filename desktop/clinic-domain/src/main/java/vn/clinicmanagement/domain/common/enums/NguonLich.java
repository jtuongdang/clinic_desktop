package vn.clinicmanagement.domain.common.enums;

public enum NguonLich {
    TU_DONG_THEO_LICH_MAU(1, "Tự động theo lịch mẫu"),
    PHAT_SINH_THU_CONG(2, "Phát sinh thủ công"),
    DOI_CA(3, "Đổi ca");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    NguonLich(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static NguonLich fromValue(int value) {
        for (NguonLich phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown NguonLich value: " + value);
    }
}
