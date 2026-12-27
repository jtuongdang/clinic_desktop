package vn.clinicmanagement.domain.common.enums;

public enum HuongXuTri {
    CHO_VE_TOA(1, "Cho về toa / Ngoại trú"),
    HEN_TAI_KHAM(2, "Hẹn tái khám"),
    NHAP_VIEN_NOI_TRU(3, "Nhập viện nội trú"),
    CHUYEN_TUYEN_TREN(4, "Chuyển viện tuyến trên"),
    CHUYEN_CHUYEN_KHOA(5, "Chuyển chuyên khoa"),
    BO_KHAM(6, "Bỏ khám"),
    TU_VONG(7, "Tử vong"),
    CAP_GIAY_TO(8, "Cấp giấy tờ"),
    THEO_DOI(9, "Theo dõi tại phòng khám");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    HuongXuTri(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static HuongXuTri fromValue(int value) {
        for (HuongXuTri phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown HuongXuTri value: " + value);
    }
}
