package vn.clinicmanagement.application.billing.refund;

import vn.clinicmanagement.domain.common.enums.TrangThaiCongNo;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RecordHoanTraBienNhan(
        int idHoanTien,
        int idHoaDon,
        BigDecimal soTienDaHoan,
        BigDecimal soTienThucThu,
        BigDecimal tongSoTienDaHoan,
        BigDecimal soTienChoHoan,
        BigDecimal soTienConLai,
        TrangThaiHoaDon trangThaiHoaDon,
        TrangThaiCongNo trangThaiNo,
        LocalDateTime thoiDiemHoanTien
) {}
