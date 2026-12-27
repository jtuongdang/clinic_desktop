package vn.clinicmanagement.domain.common.enums;

public enum LoaiDichVu {
    KHAM(1, "Khám bệnh"),
    XET_NGHIEM(2, "Xét nghiệm"),
    CHAN_DOAN_HINH_ANH(3, "Chẩn đoán hình ảnh"),
    DICH_VU_KY_THUAT(4, "Dịch vụ kỹ thuật");

    private final int giaTriThanhVien;
    private final String moTaThanhVien;

    LoaiDichVu(int value, String description) {
        this.giaTriThanhVien = value;
        this.moTaThanhVien = description;
    }

    public int getValue() { return giaTriThanhVien; }
    public String getDescription() { return moTaThanhVien; }

    public static LoaiDichVu fromValue(int value) {
        for (LoaiDichVu phanTu : values()) {
            if (phanTu.giaTriThanhVien == value) return phanTu;
        }
        throw new IllegalArgumentException("Unknown LoaiDichVu value: " + value);
    }
}
