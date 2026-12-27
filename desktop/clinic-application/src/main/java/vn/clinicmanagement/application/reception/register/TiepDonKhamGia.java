package vn.clinicmanagement.application.reception.register;

import java.math.BigDecimal;

/** Giá dịch vụ đã được chốt cho lượt khám lúc đăng ký. */
public record TiepDonKhamGia(int idLuotKham, int idDichVu, String tenDichVu, BigDecimal donGia) {
}
