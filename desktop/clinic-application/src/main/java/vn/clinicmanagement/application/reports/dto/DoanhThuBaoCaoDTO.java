package vn.clinicmanagement.application.reports.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

/**
 * DTO tổng hợp báo cáo doanh thu tài chính phòng khám (RPT-01).
 * Cung cấp đầy đủ số liệu đa chiều: nhóm dịch vụ, đối soát BHYT, hình thức thanh toán.
 */
public class DoanhThuBaoCaoDTO {

    private final LocalDate tuNgayThanhVien;
    private final LocalDate denNgayThanhVien;
    private final BigDecimal tongDoanhThuThanhVien;
    private final BigDecimal tuVanDoanhThuThanhVien;
    private final BigDecimal canLamSangDoanhThuThanhVien;
    private final BigDecimal thuocDoanhThuThanhVien;
    private final BigDecimal khacDoanhThuThanhVien;
    private final BigDecimal soTienBaoHiemDaTra;
    private final BigDecimal soTienBenhNhanDaTra;
    private final BigDecimal tienMat;
    private final BigDecimal soTienChuyen;
    private final BigDecimal soTienGiamGiaThanhVien;
    private final BigDecimal soTienTamUngThanhVien;
    private final long tongCacHoaDonThanhVien;
    private final long daTraCacHoaDonThanhVien;
    private final List<DoanhThuBaoCaoMatHangDTO> cacPhanTuThanhVien;

    public DoanhThuBaoCaoDTO(LocalDate fromDate, LocalDate toDate,
                            BigDecimal totalRevenue,
                            BigDecimal consultationRevenue,
                            BigDecimal paraclinicalRevenue,
                            BigDecimal medicationRevenue,
                            BigDecimal otherRevenue,
                            BigDecimal insurancePaidAmount,
                            BigDecimal patientPaidAmount,
                            BigDecimal cashAmount,
                            BigDecimal transferAmount,
                            BigDecimal discountAmount,
                            BigDecimal advanceAmount,
                            long totalInvoices,
                            long paidInvoices,
                            List<DoanhThuBaoCaoMatHangDTO> items) {
        this.tuNgayThanhVien = fromDate;
        this.denNgayThanhVien = toDate;
        this.tongDoanhThuThanhVien = totalRevenue != null ? totalRevenue : BigDecimal.ZERO;
        this.tuVanDoanhThuThanhVien = consultationRevenue != null ? consultationRevenue : BigDecimal.ZERO;
        this.canLamSangDoanhThuThanhVien = paraclinicalRevenue != null ? paraclinicalRevenue : BigDecimal.ZERO;
        this.thuocDoanhThuThanhVien = medicationRevenue != null ? medicationRevenue : BigDecimal.ZERO;
        this.khacDoanhThuThanhVien = otherRevenue != null ? otherRevenue : BigDecimal.ZERO;
        this.soTienBaoHiemDaTra = insurancePaidAmount != null ? insurancePaidAmount : BigDecimal.ZERO;
        this.soTienBenhNhanDaTra = patientPaidAmount != null ? patientPaidAmount : BigDecimal.ZERO;
        this.tienMat = cashAmount != null ? cashAmount : BigDecimal.ZERO;
        this.soTienChuyen = transferAmount != null ? transferAmount : BigDecimal.ZERO;
        this.soTienGiamGiaThanhVien = discountAmount != null ? discountAmount : BigDecimal.ZERO;
        this.soTienTamUngThanhVien = advanceAmount != null ? advanceAmount : BigDecimal.ZERO;
        this.tongCacHoaDonThanhVien = totalInvoices;
        this.daTraCacHoaDonThanhVien = paidInvoices;
        this.cacPhanTuThanhVien = items != null ? List.copyOf(items) : List.of();
    }

    public LocalDate getFromDate() { return tuNgayThanhVien; }
    public LocalDate fromDate() { return tuNgayThanhVien; }

    public LocalDate getToDate() { return denNgayThanhVien; }
    public LocalDate toDate() { return denNgayThanhVien; }

    public BigDecimal getTotalRevenue() { return tongDoanhThuThanhVien; }
    public BigDecimal totalRevenue() { return tongDoanhThuThanhVien; }

    public BigDecimal getConsultationRevenue() { return tuVanDoanhThuThanhVien; }
    public BigDecimal consultationRevenue() { return tuVanDoanhThuThanhVien; }

    public BigDecimal getParaclinicalRevenue() { return canLamSangDoanhThuThanhVien; }
    public BigDecimal paraclinicalRevenue() { return canLamSangDoanhThuThanhVien; }

    public BigDecimal getMedicationRevenue() { return thuocDoanhThuThanhVien; }
    public BigDecimal medicationRevenue() { return thuocDoanhThuThanhVien; }

    public BigDecimal getOtherRevenue() { return khacDoanhThuThanhVien; }
    public BigDecimal otherRevenue() { return khacDoanhThuThanhVien; }

    public BigDecimal getInsurancePaidAmount() { return soTienBaoHiemDaTra; }
    public BigDecimal insurancePaidAmount() { return soTienBaoHiemDaTra; }

    public BigDecimal getPatientPaidAmount() { return soTienBenhNhanDaTra; }
    public BigDecimal patientPaidAmount() { return soTienBenhNhanDaTra; }

    public BigDecimal getCashAmount() { return tienMat; }
    public BigDecimal cashAmount() { return tienMat; }

    public BigDecimal getTransferAmount() { return soTienChuyen; }
    public BigDecimal transferAmount() { return soTienChuyen; }

    public BigDecimal getDiscountAmount() { return soTienGiamGiaThanhVien; }
    public BigDecimal discountAmount() { return soTienGiamGiaThanhVien; }

    public BigDecimal getAdvanceAmount() { return soTienTamUngThanhVien; }
    public BigDecimal advanceAmount() { return soTienTamUngThanhVien; }

    public long getTotalInvoices() { return tongCacHoaDonThanhVien; }
    public long totalInvoices() { return tongCacHoaDonThanhVien; }

    public long getPaidInvoices() { return daTraCacHoaDonThanhVien; }
    public long paidInvoices() { return daTraCacHoaDonThanhVien; }

    public List<DoanhThuBaoCaoMatHangDTO> getItems() { return cacPhanTuThanhVien; }
    public List<DoanhThuBaoCaoMatHangDTO> items() { return cacPhanTuThanhVien; }

    public double getConsultationPercentage() {
        return calculatePercentage(tuVanDoanhThuThanhVien);
    }

    public double getParaclinicalPercentage() {
        return calculatePercentage(canLamSangDoanhThuThanhVien);
    }

    public double getMedicationPercentage() {
        return calculatePercentage(thuocDoanhThuThanhVien);
    }

    private double calculatePercentage(BigDecimal part) {
        if (tongDoanhThuThanhVien.compareTo(BigDecimal.ZERO) <= 0 || part == null || part.compareTo(BigDecimal.ZERO) <= 0) {
            return 0.0;
        }
        return part.multiply(new BigDecimal("100"))
                .divide(tongDoanhThuThanhVien, 2, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
