package vn.clinicmanagement.domain.common.enums;

public enum LoaiBaoHiem {
    BHYT(1, "Bảo hiểm y tế"),
    BAO_HIEM_SUC_KHOE_TU_NHAN(2, "Bảo hiểm tư nhân"),
    BAO_HIEM_TAI_NAN(3, "Bảo hiểm tai nạn"),
    KHAC(4, "Khác");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    LoaiBaoHiem(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static LoaiBaoHiem fromValue(int value) {
        for (LoaiBaoHiem phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown LoaiBaoHiem value: " + value);
    }
}
