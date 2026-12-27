package vn.clinicmanagement.application.billing;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.billing.sync.ClsVienPhiDongBo;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.billing.record.*;
import vn.clinicmanagement.domain.billing.*;
import vn.clinicmanagement.domain.common.enums.*;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class ClsVienPhiDongBoTest {
    private final CreateHoaDonHandlerTest.InMemoryInvoiceRepo khoLuuTruThanhVien2 = new CreateHoaDonHandlerTest.InMemoryInvoiceRepo();
    private final ClsVienPhiDongBo vienPhiThanhVien = new ClsVienPhiDongBo(khoLuuTruThanhVien2);
    private final RecordThanhToanHandler cacThanhToan = PhanQuyenTestFixture.gan(new RecordThanhToanHandler(khoLuuTruThanhVien2, new CreateHoaDonHandlerTest.RecordingAuditPort()));
    private final PhanQuyenNguCanh thuNganThanhVien = PhanQuyenTestFixture.nguCanh(40, 5, "CASHIER", 1, 1, UUID.randomUUID());

    @Test void consultationThenTwoClsChargesAndSecondPaymentKeepTwoReceipts() {
        HoaDon hoaDon = invoice();
        assertTrue(cacThanhToan.handle(payment(hoaDon, "120000")).isSuccess());
        int maDauTienPhieuThu = khoLuuTruThanhVien2.cacPhieuThuThanhVien.get(0).getId();
        assertTrue(vienPhiThanhVien.addKhoanThuDichVu(order(101, "85000"), "Xét nghiệm", 10, 1).isSuccess());
        assertTrue(vienPhiThanhVien.addKhoanThuDichVu(order(102, "150000"), "Siêu âm", 10, 1).isSuccess());
        assertBalance(hoaDon, "355000", "120000", TrangThaiHoaDon.THANH_TOAN_MOT_PHAN);
        assertTrue(cacThanhToan.handle(payment(hoaDon, "235000")).isSuccess());
        assertBalance(hoaDon, "355000", "355000", TrangThaiHoaDon.DA_THANH_TOAN);
        assertEquals(2, khoLuuTruThanhVien2.cacPhieuThuThanhVien.size());
        assertEquals(maDauTienPhieuThu, khoLuuTruThanhVien2.cacPhieuThuThanhVien.get(0).getId());
        assertMoney("120000", khoLuuTruThanhVien2.cacPhieuThuThanhVien.get(0).getSoTien());
    }

    @Test void cancelBeforePaymentReducesDebtThenReturnsToPaid() {
        HoaDon hoaDon = invoice();
        cacThanhToan.handle(payment(hoaDon, "120000")).valueOrThrow();
        vienPhiThanhVien.addKhoanThuDichVu(order(101, "85000"), "Xét nghiệm", 10, 1).valueOrThrow();
        vienPhiThanhVien.addKhoanThuDichVu(order(102, "150000"), "Siêu âm", 10, 1).valueOrThrow();
        vienPhiThanhVien.cancelPhiChiDinhDichVu(order(102, "150000"), 10, 1).valueOrThrow();
        assertBalance(hoaDon, "205000", "120000", TrangThaiHoaDon.THANH_TOAN_MOT_PHAN);
        vienPhiThanhVien.cancelPhiChiDinhDichVu(order(101, "85000"), 10, 1).valueOrThrow();
        assertBalance(hoaDon, "120000", "120000", TrangThaiHoaDon.DA_THANH_TOAN);
        assertEquals(2, hoaDon.getChiTietHoaDons().stream().filter(ChiTietHoaDon::isDeleted).count());
        assertEquals(1, khoLuuTruThanhVien2.cacPhieuThuThanhVien.size());
    }

    @Test void refundRequiredDoesNotChangeLineOrAmounts() {
        HoaDon hoaDon = invoice();
        vienPhiThanhVien.addKhoanThuDichVu(order(101, "85000"), "Xét nghiệm", 10, 1).valueOrThrow();
        cacThanhToan.handle(payment(hoaDon, "205000")).valueOrThrow();
        var ketQua = vienPhiThanhVien.cancelPhiChiDinhDichVu(order(101, "85000"), 10, 1);
        assertEquals("REFUND_REQUIRED", ketQua.getErrorCode().orElseThrow());
        assertBalance(hoaDon, "205000", "205000", TrangThaiHoaDon.DA_THANH_TOAN);
        assertTrue(hoaDon.getChiTietHoaDons().stream().noneMatch(ChiTietHoaDon::isDeleted));
    }

    @Test void repeatedChargeAndPaymentRequestsAreIdempotent() {
        HoaDon hoaDon = invoice();
        vienPhiThanhVien.addKhoanThuDichVu(order(101, "85000"), "Xét nghiệm", 10, 1).valueOrThrow();
        vienPhiThanhVien.addKhoanThuDichVu(order(101, "85000"), "Xét nghiệm", 10, 1).valueOrThrow();
        assertEquals(2, hoaDon.getChiTietHoaDons().size());
        var lenh = payment(hoaDon, "50000");
        var dauTien = cacThanhToan.handle(lenh).valueOrThrow();
        var thuLai = cacThanhToan.handle(lenh).valueOrThrow();
        assertEquals(dauTien.idPhieuThu(), thuLai.idPhieuThu());
        assertEquals(1, khoLuuTruThanhVien2.cacPhieuThuThanhVien.size());
        assertBalance(hoaDon, "205000", "50000", TrangThaiHoaDon.THANH_TOAN_MOT_PHAN);
        var reused = new RecordThanhToanCommand(hoaDon.getId(), new BigDecimal("10000"),
                PhuongThucThanhToan.TIEN_MAT, null, "", thuNganThanhVien, null, lenh.idYeuCau());
        assertEquals("PAYMENT_REQUEST_CONFLICT", cacThanhToan.handle(reused).getErrorCode().orElseThrow());
    }

    @Test void cancelledMissingForeignAndFinalizedInvoicesRejectCharges() {
        var chiDinh = order(101, "85000");
        assertEquals("INVOICE_NOT_FOUND", vienPhiThanhVien.addKhoanThuDichVu(chiDinh, "XN", 10, 1).getErrorCode().orElseThrow());
        HoaDon hoaDon = invoice();
        assertEquals("AUTH_ACCESS_DENIED", vienPhiThanhVien.addKhoanThuDichVu(chiDinh, "XN", 10, 2).getErrorCode().orElseThrow());
        hoaDon.setTrangThai(TrangThaiHoaDon.DA_HUY);
        assertEquals("INVOICE_CANCELLED", vienPhiThanhVien.addKhoanThuDichVu(chiDinh, "XN", 10, 1).getErrorCode().orElseThrow());
        hoaDon.setTrangThai(TrangThaiHoaDon.CHO_THANH_TOAN);
        hoaDon.setSoHoaDonDienTu("E-1");
        assertEquals("INVOICE_FINALIZED", vienPhiThanhVien.addKhoanThuDichVu(chiDinh, "XN", 10, 1).getErrorCode().orElseThrow());
        assertEquals(1, hoaDon.getChiTietHoaDons().size());
    }

    @Test void insuranceAdvanceAndDiscountArePreservedAndReceiptMismatchIsBlocked() {
        HoaDon hoaDon = invoice();
        hoaDon.setSoTienBaoHiemChiTra(new BigDecimal("20000"));
        hoaDon.setSoTienTamUng(new BigDecimal("10000"));
        hoaDon.setSoTienGiamGia(new BigDecimal("5000"));
        vienPhiThanhVien.addKhoanThuDichVu(order(101, "85000"), "XN", 10, 1).valueOrThrow();
        assertMoney("170000", hoaDon.getSoTienBenhNhanChiTra());
        hoaDon.setDaThanhToan(BigDecimal.ONE);
        assertEquals("BILLING_BALANCE_MISMATCH", vienPhiThanhVien.cancelPhiChiDinhDichVu(order(101, "85000"), 10, 1).getErrorCode().orElseThrow());
        assertEquals("BILLING_BALANCE_MISMATCH", cacThanhToan.handle(payment(hoaDon, "10000")).getErrorCode().orElseThrow());
    }

    private HoaDon invoice() {
        HoaDon hoaDon = new HoaDon();
        hoaDon.setMaLuotKham(1); hoaDon.setMaBenhNhan(2); hoaDon.setMaCoSo(1); hoaDon.setSoHoaDon("TEST");
        ChiTietHoaDon tuVan = new ChiTietHoaDon();
        tuVan.setLoaiDoiTuong("DICH_VU_KHAM"); tuVan.setMaDoiTuong(11);
        tuVan.setMoTa("Khám Nhi"); tuVan.setSoLuong(BigDecimal.ONE); tuVan.setDonGia(new BigDecimal("120000"));
        hoaDon.addChiTiet(tuVan); hoaDon.recalculateCharges(); khoLuuTruThanhVien2.luu(hoaDon);
        return hoaDon;
    }
    private ChiDinhDichVu order(int id, String price) {
        ChiDinhDichVu chiDinh = new ChiDinhDichVu();
        chiDinh.setId(id); chiDinh.setMaLuotKham(1); chiDinh.setSoLuong(BigDecimal.ONE); chiDinh.setDonGia(new BigDecimal(price));
        return chiDinh;
    }
    private RecordThanhToanCommand payment(HoaDon invoice, String amount) {
        return new RecordThanhToanCommand(invoice.getId(), new BigDecimal(amount), PhuongThucThanhToan.TIEN_MAT, null, "", thuNganThanhVien, null);
    }
    private void assertBalance(HoaDon invoice, String total, String paid, TrangThaiHoaDon status) {
        assertMoney(total, invoice.getTongTien()); assertMoney(total, invoice.getSoTienBenhNhanChiTra());
        assertMoney(paid, invoice.getDaThanhToan()); assertEquals(status, invoice.getTrangThai());
        var congNo = khoLuuTruThanhVien2.findCongNoTheoHoaDon(invoice.getId()).orElseThrow();
        assertMoney(total, congNo.getSoTienNo()); assertMoney(paid, congNo.getSoTienDaTra());
        assertEquals(status == TrangThaiHoaDon.DA_THANH_TOAN ? TrangThaiCongNo.DA_TAT_TOAN : TrangThaiCongNo.DANG_NO, congNo.getTrangThai());
    }
    private static void assertMoney(String amount, BigDecimal actual) {
        assertEquals(0, new BigDecimal(amount).compareTo(actual));
    }
}
