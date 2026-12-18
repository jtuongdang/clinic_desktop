package vn.clinicmanagement.domain.common.events;

public class ThanhToanDaGhiNhanSuKien extends TruuTuongMienNghiepVuSuKien {
    private final int maHoaDonThanhVien2;
    private final java.math.BigDecimal soTienDaTraThanhVien;
    private final String thanhToanPhuongThuc;

    public ThanhToanDaGhiNhanSuKien(int invoiceId, java.math.BigDecimal amountPaid, String paymentMethod) {
        super();
        this.maHoaDonThanhVien2 = invoiceId;
        this.soTienDaTraThanhVien = amountPaid;
        this.thanhToanPhuongThuc = paymentMethod;
    }

    public int getInvoiceId() { return maHoaDonThanhVien2; }
    public java.math.BigDecimal getAmountPaid() { return soTienDaTraThanhVien; }
    public String getPaymentMethod() { return thanhToanPhuongThuc; }
}
