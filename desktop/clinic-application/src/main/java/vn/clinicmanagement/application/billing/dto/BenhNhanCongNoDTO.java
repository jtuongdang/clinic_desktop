package vn.clinicmanagement.application.billing.dto;

import vn.clinicmanagement.domain.common.enums.TrangThaiCongNo;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BenhNhanCongNoDTO(
        int id,
        int idHoaDon,
        String soHoaDon,
        int idBenhNhan,
        BigDecimal tongNo,
        BigDecimal soTienDaThanhToan,
        BigDecimal noConLai,
        LocalDate ngayDenHan,
        TrangThaiCongNo trangThai
) {}
