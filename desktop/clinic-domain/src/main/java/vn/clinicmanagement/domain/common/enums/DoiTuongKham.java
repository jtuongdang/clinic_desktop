package vn.clinicmanagement.domain.common.enums;

public enum DoiTuongKham {
    BHYT(1, "Bảo hiểm y tế"),
    THU_PHI(2, "Viện phí / Thu phí"),
    DICH_VU_YEU_CAU(3, "Dịch vụ theo yêu cầu"),
    MIEN_PHI(4, "Miễn phí"),
    UU_TIEN(5, "Ưu tiên (Trẻ em <6t, Người già >75t)");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    DoiTuongKham(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static DoiTuongKham fromValue(int value) {
        for (DoiTuongKham phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown DoiTuongKham value: " + value);
    }
}
