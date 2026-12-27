package vn.clinicmanagement.application.authorization.model;

import java.util.UUID;

/** Thông tin bất biến tối thiểu về tác nhân và phạm vi làm việc được chọn cho một lần kiểm tra quyền. */
public record PhanQuyenNguCanh(
        int idNhanVien,
        int idVaiTro,
        String maVaiTro,
        int idCoSo,
        int idKhoa,
        UUID idPhien) {

    public boolean isValid() {
        return idNhanVien > 0 && idVaiTro > 0 && maVaiTro != null && !maVaiTro.isBlank()
                && idCoSo > 0 && idKhoa > 0 && idPhien != null;
    }

    @Override
    public String toString() {
        return "AuthorizationContext[redacted]";
    }
}
