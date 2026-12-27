package vn.clinicmanagement.application.billing.dto;

import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BienNhanHoanTraDTO(
        int id,
        int idHoaDon,
        BigDecimal soTien,
        LocalDateTime thoiDiemHoanTien,
        PhuongThucThanhToan phuongThucThanhToan,
        int idThuNgan,
        String lyDo
) {}
