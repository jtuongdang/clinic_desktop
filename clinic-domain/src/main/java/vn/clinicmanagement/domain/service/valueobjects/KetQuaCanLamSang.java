package vn.clinicmanagement.domain.service.valueobjects;

import java.io.Serializable;

/** Value Object bất biến gom nhóm kết quả, kết luận và liên kết hình ảnh PACS/DICOM của chỉ định CLS. */
public record KetQuaCanLamSang(String ketQua, String ketLuan, String danhSachHinhAnhUrl) implements Serializable {
    public static final KetQuaCanLamSang EMPTY = new KetQuaCanLamSang(null, null, "");

    public boolean coKetQua() {
        return (ketQua != null && !ketQua.isBlank()) || (ketLuan != null && !ketLuan.isBlank());
    }
}
