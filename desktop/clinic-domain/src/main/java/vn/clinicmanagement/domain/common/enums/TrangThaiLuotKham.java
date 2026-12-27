package vn.clinicmanagement.domain.common.enums;

public enum TrangThaiLuotKham {
    CHO_KHAM(1, "Chờ khám"),
    DANG_KHAM(2, "Đang khám"),
    DA_KHAM(3, "Đã khám"),
    KET_LUAN(4, "Kết luận"),
    HOAN_THANH(5, "Hoàn thành"),
    DA_HUY(6, "Đã hủy"),
    CHO_CLS(7, "Chờ cận lâm sàng");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    TrangThaiLuotKham(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static TrangThaiLuotKham fromValue(int value) {
        for (TrangThaiLuotKham phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown TrangThaiLuotKham value: " + value);
    }
}
