package vn.clinicmanagement.application.billing;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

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
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new GetHoaDonTheoLuotKhamHandler(hoaDonKhoLuuTruThanhVien, new CreateHoaDonHandlerTest.InMemoryVisitRepo(), congKiemToanThanhVien));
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
        hoaDonKhoLuuTruThanhVien.luu(hoaDon);

        PhieuThu pt = new PhieuThu();
        pt.setId(5);
        pt.setMaHoaDon(10);
        pt.setSoTien(new BigDecimal("100000"));
        pt.setPhuongThuc(PhuongThucThanhToan.TIEN_MAT);
        pt.setNguoiThu(40);
        pt.setNgayThu(LocalDateTime.now());
        hoaDonKhoLuuTruThanhVien.savePhieuThu(pt);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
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
        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                40, 5, "CASHIER", 1, 1, UUID.randomUUID());
        GetHoaDonTheoLuotKhamQuery truyVan = new GetHoaDonTheoLuotKhamQuery(999, auth, null);

        KetQua<HoaDonDTO> ketQua = boXuLyThanhVien.handle(truyVan);
        assertTrue(ketQua.isFailure());
        assertEquals("INVOICE_NOT_FOUND", ketQua.getErrorCode().orElse(""));
    }

    @Test
    @DisplayName("Unauthorized role is denied")
    void unauthorizedRoleIsDenied() {
        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                50, 6, "PHARMACIST", 1, 1, UUID.randomUUID());
        GetHoaDonTheoLuotKhamQuery truyVan = new GetHoaDonTheoLuotKhamQuery(201, auth, null);

        KetQua<HoaDonDTO> ketQua = boXuLyThanhVien.handle(truyVan);
        assertTrue(ketQua.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getErrorCode().orElse(""));
    }
    @Test
    void batchReadRequiresPermissionBeforeAccessingTheRepository() {
        var auth = PhanQuyenTestFixture.nguCanh(50, 6, "PHARMACIST", 1, 1, UUID.randomUUID());
        var reader = new BatchReader();
        var result = boXuLyThanhVien.taiDanhSach(java.util.List.of(201), auth, null, reader);
        assertEquals("AUTHORIZATION_DENIED", result.getErrorCode().orElseThrow());
        assertEquals(0, reader.calls);
    }

    @Test
    void batchReadPassesDoctorAssignmentAndFacilityToTheRepository() {
        var auth = PhanQuyenTestFixture.nguCanh(40, 2, "DOCTOR", 1, 3, UUID.randomUUID());
        var reader = new BatchReader();
        assertTrue(boXuLyThanhVien.taiDanhSach(java.util.List.of(201, 201, 202), auth, null, reader).isSuccess());
        assertEquals(java.util.List.of(201, 202), reader.ids);
        assertEquals(1, reader.facility);
        assertEquals(null, reader.department);
        assertEquals(40, reader.doctor);
    }

    @Test
    void unsupportedBatchRepositoryPreservesTheSingleReadFallback() {
        var auth = PhanQuyenTestFixture.nguCanh(40, 5, "CASHIER", 1, 1, UUID.randomUUID());
        vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository reader =
                (id, facility) -> java.util.Optional.empty();
        var result = boXuLyThanhVien.taiDanhSach(java.util.List.of(201), auth, null, reader);
        assertTrue(result.isSuccess());
        assertTrue(result.valueOrThrow().isEmpty());
    }

    @Test
    void batchReadRejectsOversizedOrInvalidVisitLists() {
        var auth = PhanQuyenTestFixture.nguCanh(40, 5, "CASHIER", 1, 1, UUID.randomUUID());
        var reader = new BatchReader();
        assertTrue(boXuLyThanhVien.taiDanhSach(java.util.stream.IntStream.rangeClosed(1, 101).boxed().toList(), auth, null, reader).isFailure());
        assertTrue(boXuLyThanhVien.taiDanhSach(java.util.List.of(0), auth, null, reader).isFailure());
        assertEquals(0, reader.calls);
    }

    @Test
    void batchReadAuditsEachInvoiceAndRejectsCrossFacilityOrUnrequestedRows() {
        var auth = PhanQuyenTestFixture.nguCanh(40, 5, "CASHIER", 1, 1, UUID.randomUUID());
        var actor = new vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh(
                40, 5, "CASHIER", 1, 1, null, UUID.randomUUID());
        var reader = new BatchReader();
        reader.rows = java.util.List.of(batchRow(10, 201, 1), batchRow(11, 202, 1));
        assertTrue(boXuLyThanhVien.taiDanhSach(java.util.List.of(201, 202), auth, actor, reader).isSuccess());
        assertEquals(java.util.List.of(10, 11), congKiemToanThanhVien.heThongCacBanGhi.stream()
                .map(entry -> entry.idTaiNguyen()).toList());
        reader.rows = java.util.List.of(batchRow(12, 201, 2));
        assertTrue(boXuLyThanhVien.taiDanhSach(java.util.List.of(201), auth, actor, reader).isFailure());
        reader.rows = java.util.List.of(batchRow(13, 999, 1));
        assertTrue(boXuLyThanhVien.taiDanhSach(java.util.List.of(201), auth, actor, reader).isFailure());
        assertEquals(2, congKiemToanThanhVien.heThongCacBanGhi.size());
    }

    private static vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository.HoaDonDaTai
            batchRow(int id, int visit, int facility) {
        var invoice = new HoaDon(); invoice.setId(id); invoice.setMaLuotKham(visit); invoice.setMaCoSo(facility);
        return new vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository.HoaDonDaTai(
                vn.clinicmanagement.application.billing.dto.AnhXaHoaDonDTO.chuyen(invoice, java.util.List.of(), java.util.List.of()), null);
    }

    private static class BatchReader implements vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository {
        int calls, facility;
        java.util.List<HoaDonDaTai> rows = java.util.List.of();
        Integer department, doctor;
        java.util.List<Integer> ids;
        public java.util.Optional<ThongTin> getHoaDonTheoLuotKham(int id, int facility) { throw new AssertionError("Unexpected single read"); }
        public java.util.Optional<java.util.List<HoaDonDaTai>> taiNhieuHoaDon(java.util.List<Integer> ids, int facility, Integer department, Integer doctor) {
            calls++; this.ids = ids; this.facility = facility; this.department = department; this.doctor = doctor;
            return java.util.Optional.of(rows);
        }
    }

}
