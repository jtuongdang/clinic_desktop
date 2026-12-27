package vn.clinicmanagement.application.reports.dto;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * DTO chi tiết từng hạng mục doanh thu (RPT-01).
 * Hỗ trợ hiển thị bảng phân tích và ánh xạ 7 cột chuẩn của ClinicReportPanel.
 */
public class DoanhThuBaoCaoMatHangDTO {

    private final int stt;
    private final String danhMucThanhVien;
    private final String donViThanhVien;
    private final long soLuongPhanTuThanhVien;
    private final BigDecimal soTienThanhVien;
    private final BigDecimal soTienTruoc;
    private final Double tyLeTangTruong;
    private final BigDecimal soTienBaoHiem;
    private final BigDecimal soTienBenhNhanThanhVien;
    private final Double phanTram;
    private final String ghiChuThanhVien;

    public DoanhThuBaoCaoMatHangDTO(int stt, String category, String unit, long itemCount,
                                BigDecimal amount, BigDecimal previousAmount, Double growthRate,
                                BigDecimal insuranceAmount, BigDecimal patientAmount,
                                Double percentage, String note) {
        this.stt = stt;
        this.danhMucThanhVien = category != null ? category : "";
        this.donViThanhVien = unit != null ? unit : "VNĐ";
        this.soLuongPhanTuThanhVien = itemCount;
        this.soTienThanhVien = amount != null ? amount : BigDecimal.ZERO;
        this.soTienTruoc = previousAmount != null ? previousAmount : BigDecimal.ZERO;
        this.tyLeTangTruong = growthRate;
        this.soTienBaoHiem = insuranceAmount != null ? insuranceAmount : BigDecimal.ZERO;
        this.soTienBenhNhanThanhVien = patientAmount != null ? patientAmount : BigDecimal.ZERO;
        this.phanTram = percentage != null ? percentage : 0.0;
        this.ghiChuThanhVien = note != null ? note : "";
    }

    public DoanhThuBaoCaoMatHangDTO(int stt, String category, long itemCount,
                                BigDecimal amount, BigDecimal insuranceAmount, BigDecimal patientAmount,
                                Double percentage, String note) {
        this(stt, category, "VNĐ", itemCount, amount, BigDecimal.ZERO, null, insuranceAmount, patientAmount, percentage, note);
    }

    public DoanhThuBaoCaoMatHangDTO(String category, long itemCount,
                                BigDecimal amount, BigDecimal insuranceAmount, BigDecimal patientAmount,
                                Double percentage, String note) {
        this(0, category, "VNĐ", itemCount, amount, BigDecimal.ZERO, null, insuranceAmount, patientAmount, percentage, note);
    }

    public int getStt() { return stt; }
    public int stt() { return stt; }

    public String getCategory() { return danhMucThanhVien; }
    public String category() { return danhMucThanhVien; }
    public String getGroupName() { return danhMucThanhVien; }
    public String groupName() { return danhMucThanhVien; }

    public String getUnit() { return donViThanhVien; }
    public String unit() { return donViThanhVien; }

    public long getItemCount() { return soLuongPhanTuThanhVien; }
    public long itemCount() { return soLuongPhanTuThanhVien; }

    public BigDecimal getAmount() { return soTienThanhVien; }
    public BigDecimal amount() { return soTienThanhVien; }
    public BigDecimal getRevenue() { return soTienThanhVien; }
    public BigDecimal revenue() { return soTienThanhVien; }

    public BigDecimal getPreviousAmount() { return soTienTruoc; }
    public BigDecimal previousAmount() { return soTienTruoc; }

    public Double getGrowthRate() { return tyLeTangTruong; }
    public Double growthRate() { return tyLeTangTruong; }

    public BigDecimal getInsuranceAmount() { return soTienBaoHiem; }
    public BigDecimal insuranceAmount() { return soTienBaoHiem; }

    public BigDecimal getPatientAmount() { return soTienBenhNhanThanhVien; }
    public BigDecimal patientAmount() { return soTienBenhNhanThanhVien; }

    public Double getPercentage() { return phanTram; }
    public Double percentage() { return phanTram; }

    public String getNote() { return ghiChuThanhVien; }
    public String note() { return ghiChuThanhVien; }

    /**
     * Chuyển đổi thành hàng 7 cột tương thích với bảng ClinicReportPanel:
     * {"STT", "Chỉ Tiêu / Hạng Mục", "Đơn Vị Tính", "Kỳ Trước", "Kỳ Này", "Tăng/Giảm (%)", "Ghi Chú"}
     */
    public Object[] toTableRow(int rowIndex) {
        NumberFormat fmt = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"));
        String tangTruongChuoi = tyLeTangTruong != null ? String.format(Locale.ROOT, "%+.1f%%", tyLeTangTruong) : "-";
        return new Object[] {
                String.valueOf(rowIndex),
                danhMucThanhVien,
                donViThanhVien,
                soTienTruoc.compareTo(BigDecimal.ZERO) > 0 ? fmt.format(soTienTruoc) : "-",
                fmt.format(soTienThanhVien),
                tangTruongChuoi,
                ghiChuThanhVien
        };
    }
}
