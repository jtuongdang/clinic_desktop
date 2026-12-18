package vn.clinicmanagement.application.billing;

import vn.clinicmanagement.application.billing.dto.HoaDonDTO;

import vn.clinicmanagement.application.billing.get.GetHoaDonTheoLuotKhamHandler;
import vn.clinicmanagement.application.billing.get.GetHoaDonTheoLuotKhamQuery;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GetHoaDonTheoLuotKhamHandlerTest {

    private CreateHoaDonHandlerTest.InMemoryInvoiceRepo hoaDonKhoLuuTruThanhVien;
    private CreateHoaDonHandlerTest.RecordingAuditPort congKiemToanThanhVien;
    private GetHoaDonTheoLuotKhamHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        hoaDonKhoLuuTruThanhVien = new CreateHoaDonHandlerTest.InMemoryInvoiceRepo();
        congKiemToanThanhVien = new CreateHoaDonHandlerTest.RecordingAuditPort();
        boXuLyThanhVien = new GetHoaDonTheoLuotKhamHandler(hoaDonKhoLuuTruThanhVien, congKiemToanThanhVien);
    }

    @Test
    @DisplayName("Returns invoice with lines and receipts for cashier")
    void returnsInvoiceWithLinesAndReceipts() {
        HoaDon hoaDon = new HoaDon();
        hoaDon.setId(10);
        hoaDon.setSoHoaDon("HD261107-1001");
        hoaDon.setMaLuotKham(201);
        hoaDon.setMaBenhNhan(301);
        hoaDon.setMaCoSo(1);
        hoaDon.setTongTien(new BigDecimal("200000"));
        hoaDon.setSoTienBenhNhanChiTra(new BigDecimal("200000"));
        hoaDon.setDaThanhToan(new BigDecimal("100000"));
        hoaDon.setTrangThai(TrangThaiHoaDon.THANH_TOAN_MOT_PHAN);

        ChiTietHoaDon phanTu = new ChiTietHoaDon();
        phanTu.setId(1);
        phanTu.setLoaiDoiTuong("KHAM_BENH");
        phanTu.setMoTa("Khám lâm sàng tổng quát");
        phanTu.setSoLuong(BigDecimal.ONE);
        phanTu.setDonGia(new BigDecimal("200000"));
        hoaDon.addChiTiet(phanTu);
        hoaDonKhoLuuTruThanhVien.save(hoaDon);

        PhieuThu pt = new PhieuThu();
        pt.setId(5);
        pt.setMaHoaDon(10);
        pt.setSoTien(new BigDecimal("100000"));
        pt.setPhuongThuc(PhuongThucThanhToan.TIEN_MAT);
        pt.setNguoiThu(40);
        pt.setNgayThu(LocalDateTime.now());
        hoaDonKhoLuuTruThanhVien.savePhieuThu(pt);

        PhanQuyenNguCanh auth = new PhanQuyenNguCanh(
                40, 5, "CASHIER", 1, 1, UUID.randomUUID());
        GetHoaDonTheoLuotKhamQuery truyVan = new GetHoaDonTheoLuotKhamQuery(201, auth, null);

        KetQua<HoaDonDTO> ketQua = boXuLyThanhVien.handle(truyVan);
        assertTrue(ketQua.isSuccess());

        HoaDonDTO dto = ketQua.getValue().orElseThrow();
        assertEquals("HD261107-1001", dto.soHoaDon());
        assertEquals(new BigDecimal("200000"), dto.tongSoTien());
        assertEquals(new BigDecimal("100000"), dto.soTienDaThanhToan());
        assertEquals(new BigDecimal("100000"), dto.soTienConLai());
        assertEquals(1, dto.cacDong().size());
        assertEquals(1, dto.cacPhieuThu().size());
        assertEquals(new BigDecimal("100000"), dto.cacPhieuThu().get(0).soTien());
    }

    @Test
    @DisplayName("Invoice not found returns INVOICE_NOT_FOUND")
    void invoiceNotFoundReturnsError() {
        PhanQuyenNguCanh auth = new PhanQuyenNguCanh(
                40, 5, "CASHIER", 1, 1, UUID.randomUUID());
        GetHoaDonTheoLuotKhamQuery truyVan = new GetHoaDonTheoLuotKhamQuery(999, auth, null);

        KetQua<HoaDonDTO> ketQua = boXuLyThanhVien.handle(truyVan);
        assertTrue(ketQua.isFailure());
        assertEquals("INVOICE_NOT_FOUND", ketQua.getErrorCode().orElse(""));
    }

    @Test
    @DisplayName("Unauthorized role is denied")
    void unauthorizedRoleIsDenied() {
        PhanQuyenNguCanh auth = new PhanQuyenNguCanh(
                50, 6, "PHARMACIST", 1, 1, UUID.randomUUID());
        GetHoaDonTheoLuotKhamQuery truyVan = new GetHoaDonTheoLuotKhamQuery(201, auth, null);

        KetQua<HoaDonDTO> ketQua = boXuLyThanhVien.handle(truyVan);
        assertTrue(ketQua.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getErrorCode().orElse(""));
    }
}
