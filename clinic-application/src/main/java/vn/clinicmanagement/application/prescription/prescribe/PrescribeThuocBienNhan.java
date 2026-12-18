package vn.clinicmanagement.application.prescription.prescribe;

import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PrescribeThuocBienNhan(
        int idDonThuoc,
        int idLuotKham,
        int soMatHang,
        BigDecimal tongSoTien,
        TrangThaiDonThuoc trangThai,
        LocalDateTime thoiDiemKeDon) {
}
