package vn.clinicmanagement.application.cls.request;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record YeuCauDichVuBienNhan(
        int idChiDinh,
        int idLuotKham,
        int idDichVu,
        String tenDichVu,
        BigDecimal soLuong,
        BigDecimal donGia,
        String trangThai,
        LocalDateTime thoiDiemChiDinh
) {}
