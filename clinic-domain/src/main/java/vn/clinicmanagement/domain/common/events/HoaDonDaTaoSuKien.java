package vn.clinicmanagement.domain.common.events;

public class HoaDonDaTaoSuKien extends TruuTuongMienNghiepVuSuKien {
    private final int maHoaDonThanhVien2;
    private final int maLuotKhamThanhVien;
    private final java.math.BigDecimal soTienTongThanhVien;

    public HoaDonDaTaoSuKien(int invoiceId, int visitId, java.math.BigDecimal totalAmount) {
        super();
        this.maHoaDonThanhVien2 = invoiceId;
        this.maLuotKhamThanhVien = visitId;
        this.soTienTongThanhVien = totalAmount;
    }

    public int getInvoiceId() { return maHoaDonThanhVien2; }
    public int getVisitId() { return maLuotKhamThanhVien; }
    public java.math.BigDecimal getTotalAmount() { return soTienTongThanhVien; }
}
