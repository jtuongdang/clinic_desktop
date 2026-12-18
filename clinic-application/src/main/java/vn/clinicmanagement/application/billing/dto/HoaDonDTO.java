package vn.clinicmanagement.application.billing.dto;

import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record HoaDonDTO(
        int id,
        String soHoaDon,
        int idLuotKham,
        int idBenhNhan,
        int idCoSo,
        LocalDateTime ngayHoaDon,
        BigDecimal tongSoTien,
        BigDecimal soTienBaoHiemDaTra,
        BigDecimal soTienTamUng,
        BigDecimal soTienGiamGia,
        BigDecimal phanTramGiamGia,
        String lyDoGiamGia,
        BigDecimal soTienBenhNhanDaTra,
        BigDecimal soTienDaThanhToan,
        BigDecimal soTienConLai,
        TrangThaiHoaDon trangThai,
        String ghiChu,
        List<HoaDonDongDTO> cacDong,
        List<BienNhanDTO> cacPhieuThu,
        BigDecimal soTienGiamGiaDichVu,
        BigDecimal soTienHoanTien,
        BigDecimal soTienChoHoan,
        List<BienNhanHoanTraDTO> cacKhoanHoanTien
) {
    public HoaDonDTO(
            int id,
            String invoiceNumber,
            int visitId,
            int patientId,
            int facilityId,
            LocalDateTime invoiceDate,
            BigDecimal totalAmount,
            BigDecimal insurancePaidAmount,
            BigDecimal advanceAmount,
            BigDecimal discountAmount,
            BigDecimal discountPercentage,
            String discountReason,
            BigDecimal patientPaidAmount,
            BigDecimal amountPaid,
            BigDecimal remainingAmount,
            TrangThaiHoaDon status,
            String notes,
            List<HoaDonDongDTO> lines,
            List<BienNhanDTO> receipts
    ) {
        this(id, invoiceNumber, visitId, patientId, facilityId, invoiceDate,
                totalAmount, insurancePaidAmount, advanceAmount, discountAmount, discountPercentage, discountReason,
                patientPaidAmount, amountPaid, remainingAmount, status, notes, lines, receipts,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                (amountPaid != null && patientPaidAmount != null)
                        ? amountPaid.subtract(patientPaidAmount).max(BigDecimal.ZERO)
                        : BigDecimal.ZERO,
                List.of());
    }
}
