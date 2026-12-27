package vn.clinicmanagement.application.billing;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.billing.record.RecordThanhToanBienNhan;
import vn.clinicmanagement.application.billing.record.RecordThanhToanCommand;
import vn.clinicmanagement.application.billing.record.RecordThanhToanHandler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.billing.CongNoBenhNhan;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.TrangThaiCongNo;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecordThanhToanHandlerTest {

    private CreateHoaDonHandlerTest.InMemoryInvoiceRepo hoaDonKhoLuuTruThanhVien;
    private CreateHoaDonHandlerTest.RecordingAuditPort congKiemToanThanhVien;
    private RecordThanhToanHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        hoaDonKhoLuuTruThanhVien = new CreateHoaDonHandlerTest.InMemoryInvoiceRepo();
        congKiemToanThanhVien = new CreateHoaDonHandlerTest.RecordingAuditPort();
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new RecordThanhToanHandler(hoaDonKhoLuuTruThanhVien, congKiemToanThanhVien));
    }

    @Test
    @DisplayName("Cashier records partial payment, creates debt record, and transitions to THANH_TOAN_MOT_PHAN")
    void recordPartialPaymentCreatesDebt() {
        HoaDon hoaDon = new HoaDon();
        hoaDon.setMaCoSo(1);
        hoaDon.setId(10);
        hoaDon.setSoHoaDon("HD261107-1010");
        hoaDon.setMaLuotKham(201);
        hoaDon.setMaBenhNhan(301);
        hoaDon.setMaCoSo(1);
        hoaDon.setTongTien(new BigDecimal("500000"));
        hoaDon.setSoTienBenhNhanChiTra(new BigDecimal("500000"));
        hoaDon.setDaThanhToan(BigDecimal.ZERO);
        hoaDon.setTrangThai(TrangThaiHoaDon.CHO_THANH_TOAN);
        hoaDonKhoLuuTruThanhVien.luu(hoaDon);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                40, 5, "CASHIER", 1, 1, UUID.randomUUID());
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(
                40, 5, "CASHIER", 1, 1, "WS-CASHIER-01", UUID.randomUUID());

        RecordThanhToanCommand lenh = new RecordThanhToanCommand(
                10,
                new BigDecimal("200000"),
                PhuongThucThanhToan.TIEN_MAT,
                LocalDate.now().plusDays(15),
                "Bệnh nhân trả trước một phần",
                auth,
                nguoiThucHien
        );

        KetQua<RecordThanhToanBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertTrue(ketQua.isSuccess());

        RecordThanhToanBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(new BigDecimal("200000"), phieuThu.soTienThanhToanLanNay());
        assertEquals(new BigDecimal("200000"), phieuThu.tongSoTienDaThanhToan());
        assertEquals(new BigDecimal("300000"), phieuThu.noConLai());
        assertEquals(TrangThaiHoaDon.THANH_TOAN_MOT_PHAN, phieuThu.trangThaiHoaDon());
        assertEquals(TrangThaiCongNo.DANG_NO, phieuThu.trangThaiNo());

        // Kiểm tra công nợ đã được lưu.
        Optional<CongNoBenhNhan> congNoTuyChon = hoaDonKhoLuuTruThanhVien.findCongNoTheoHoaDon(10);
        assertTrue(congNoTuyChon.isPresent());
        CongNoBenhNhan congNo = congNoTuyChon.get();
        assertEquals(new BigDecimal("500000"), congNo.getSoTienNo());
        assertEquals(new BigDecimal("200000"), congNo.getSoTienDaTra());
        assertEquals(new BigDecimal("300000"), congNo.getSoTienConLai());
        assertEquals(TrangThaiCongNo.DANG_NO, congNo.getTrangThai());

        // Kiểm tra biên nhận.
        assertEquals(1, hoaDonKhoLuuTruThanhVien.cacPhieuThuThanhVien.size());
        assertEquals(new BigDecimal("200000"), hoaDonKhoLuuTruThanhVien.cacPhieuThuThanhVien.get(0).getSoTien());

        // Kiểm tra kiểm toán.
        assertFalse(congKiemToanThanhVien.heThongCacBanGhi.isEmpty());
        assertEquals(KiemToanHanhDongMa.BILL_PAYMENT_COLLECTED, congKiemToanThanhVien.heThongCacBanGhi.get(0).maHanhDong());
    }

    @Test
    @DisplayName("Cashier records second payment completing total, transitions to DA_THANH_TOAN and clears debt")
    void recordFullPaymentClearsDebt() {
        HoaDon hoaDon = new HoaDon();
        hoaDon.setMaCoSo(1);
        hoaDon.setId(11);
        hoaDon.setSoHoaDon("HD261107-1011");
        hoaDon.setMaLuotKham(202);
        hoaDon.setMaBenhNhan(302);
        hoaDon.setMaCoSo(1);
        hoaDon.setTongTien(new BigDecimal("300000"));
        hoaDon.setSoTienBenhNhanChiTra(new BigDecimal("300000"));
        hoaDon.setDaThanhToan(new BigDecimal("100000"));
        hoaDon.setTrangThai(TrangThaiHoaDon.THANH_TOAN_MOT_PHAN);
        hoaDonKhoLuuTruThanhVien.luu(hoaDon);

        var truocDoPhieuThu = new vn.clinicmanagement.domain.billing.PhieuThu();
        truocDoPhieuThu.setMaHoaDon(11);
        truocDoPhieuThu.setSoTien(new BigDecimal("100000"));
        hoaDonKhoLuuTruThanhVien.savePhieuThu(truocDoPhieuThu);

        CongNoBenhNhan hienCoCongNo = new CongNoBenhNhan();
        hienCoCongNo.setMaHoaDon(11);
        hienCoCongNo.setMaBenhNhan(302);
        hienCoCongNo.setSoTienNo(new BigDecimal("300000"));
        hienCoCongNo.setSoTienDaTra(new BigDecimal("100000"));
        hienCoCongNo.setHanThanhToan(LocalDate.now().plusDays(20));
        hienCoCongNo.setTrangThai(TrangThaiCongNo.DANG_NO);
        hoaDonKhoLuuTruThanhVien.saveCongNo(hienCoCongNo);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                40, 5, "CASHIER", 1, 1, UUID.randomUUID());
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(
                40, 5, "CASHIER", 1, 1, "WS-CASHIER-01", UUID.randomUUID());

        RecordThanhToanCommand lenh = new RecordThanhToanCommand(
                11,
                new BigDecimal("200000"),
                PhuongThucThanhToan.CHUYEN_KHOAN,
                null,
                "Tất toán phần còn lại bằng chuyển khoản",
                auth,
                nguoiThucHien
        );

        KetQua<RecordThanhToanBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertTrue(ketQua.isSuccess());

        RecordThanhToanBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(new BigDecimal("200000"), phieuThu.soTienThanhToanLanNay());
        assertEquals(new BigDecimal("300000"), phieuThu.tongSoTienDaThanhToan());
        assertEquals(BigDecimal.ZERO, phieuThu.noConLai());
        assertEquals(TrangThaiHoaDon.DA_THANH_TOAN, phieuThu.trangThaiHoaDon());
        assertEquals(TrangThaiCongNo.DA_TAT_TOAN, phieuThu.trangThaiNo());

        Optional<CongNoBenhNhan> congNoTuyChon = hoaDonKhoLuuTruThanhVien.findCongNoTheoHoaDon(11);
        assertTrue(congNoTuyChon.isPresent());
        assertEquals(TrangThaiCongNo.DA_TAT_TOAN, congNoTuyChon.get().getTrangThai());
    }

    @Test
    @DisplayName("Overpayment exceeding remaining debt returns OVERPAYMENT error")
    void overpaymentReturnsError() {
        HoaDon hoaDon = new HoaDon();
        hoaDon.setMaCoSo(1);
        hoaDon.setId(12);
        hoaDon.setTongTien(new BigDecimal("100000"));
        hoaDon.setSoTienBenhNhanChiTra(new BigDecimal("100000"));
        hoaDon.setDaThanhToan(new BigDecimal("80000"));
        hoaDon.setTrangThai(TrangThaiHoaDon.THANH_TOAN_MOT_PHAN);
        hoaDonKhoLuuTruThanhVien.luu(hoaDon);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(40, 5, "CASHIER", 1, 1, UUID.randomUUID());

        RecordThanhToanCommand lenh = new RecordThanhToanCommand(
                12, new BigDecimal("50000"), PhuongThucThanhToan.TIEN_MAT, null, "", auth, null);

        KetQua<RecordThanhToanBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertTrue(ketQua.isFailure());
        assertEquals("OVERPAYMENT", ketQua.getErrorCode().orElse(""));
    }

    @Test
    @DisplayName("Payment on already paid invoice returns ALREADY_PAID")
    void alreadyPaidInvoiceReturnsError() {
        HoaDon hoaDon = new HoaDon();
        hoaDon.setMaCoSo(1);
        hoaDon.setId(13);
        hoaDon.setTongTien(new BigDecimal("100000"));
        hoaDon.setSoTienBenhNhanChiTra(new BigDecimal("100000"));
        hoaDon.setDaThanhToan(new BigDecimal("100000"));
        hoaDon.setTrangThai(TrangThaiHoaDon.DA_THANH_TOAN);
        hoaDonKhoLuuTruThanhVien.luu(hoaDon);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(40, 5, "CASHIER", 1, 1, UUID.randomUUID());

        RecordThanhToanCommand lenh = new RecordThanhToanCommand(
                13, new BigDecimal("10000"), PhuongThucThanhToan.TIEN_MAT, null, "", auth, null);

        KetQua<RecordThanhToanBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertTrue(ketQua.isFailure());
        assertEquals("ALREADY_PAID", ketQua.getErrorCode().orElse(""));
    }

    @Test
    @DisplayName("Payment on cancelled invoice returns INVOICE_CANCELLED")
    void cancelledInvoiceReturnsError() {
        HoaDon hoaDon = new HoaDon();
        hoaDon.setMaCoSo(1);
        hoaDon.setId(14);
        hoaDon.setTrangThai(TrangThaiHoaDon.DA_HUY);
        hoaDonKhoLuuTruThanhVien.luu(hoaDon);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(40, 5, "CASHIER", 1, 1, UUID.randomUUID());

        RecordThanhToanCommand lenh = new RecordThanhToanCommand(
                14, new BigDecimal("10000"), PhuongThucThanhToan.TIEN_MAT, null, "", auth, null);

        KetQua<RecordThanhToanBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertTrue(ketQua.isFailure());
        assertEquals("INVOICE_CANCELLED", ketQua.getErrorCode().orElse(""));
    }

    @Test
    @DisplayName("Unauthorized role fails with AUTHORIZATION_DENIED")
    void unauthorizedRoleFails() {
        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(20, 2, "DOCTOR", 1, 1, UUID.randomUUID());

        RecordThanhToanCommand lenh = new RecordThanhToanCommand(
                10, new BigDecimal("10000"), PhuongThucThanhToan.TIEN_MAT, null, "", auth, null);

        KetQua<RecordThanhToanBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertTrue(ketQua.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getErrorCode().orElse(""));
    }
}
