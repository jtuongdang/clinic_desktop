package vn.clinicmanagement.application.billing.record;

import vn.clinicmanagement.domain.common.enums.TrangThaiCongNo;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RecordThanhToanBienNhan(
        int idPhieuThu,
        int idHoaDon,
        BigDecimal soTienThanhToanLanNay,
        BigDecimal tongSoTienDaThanhToan,
        BigDecimal noConLai,
        TrangThaiHoaDon trangThaiHoaDon,
        TrangThaiCongNo trangThaiNo,
        LocalDateTime thoiDiemThanhToan
) {}
