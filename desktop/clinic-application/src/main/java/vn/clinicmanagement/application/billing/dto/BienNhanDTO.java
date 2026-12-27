package vn.clinicmanagement.application.billing.dto;

import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BienNhanDTO(
        int id,
        int idHoaDon,
        BigDecimal soTien,
        LocalDateTime thoiDiemThanhToan,
        PhuongThucThanhToan phuongThucThanhToan,
        int idThuNgan,
        String ghiChu
) {}
