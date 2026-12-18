package vn.clinicmanagement.domain.billing;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.domain.common.events.ThanhToanDaGhiNhanSuKien;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.facility.CoSo;
import vn.clinicmanagement.domain.patient.BenhNhan;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HoaDonTest {

    @Test
    void defaultsToUnpaidInvoiceWithEmptyCollections() {
        HoaDon hoaDon = new HoaDon();

        assertEquals("", hoaDon.getSoHoaDon());
        assertEquals(0, hoaDon.getMaLuotKham());
        assertEquals(0, hoaDon.getMaBenhNhan());
        assertEquals(0, hoaDon.getMaCoSo());
        assertNotNull(hoaDon.getNgayLap());
        assertEquals(BigDecimal.ZERO, hoaDon.getTongTien());
        assertEquals(BigDecimal.ZERO, hoaDon.getSoTienBaoHiemChiTra());
        assertEquals(BigDecimal.ZERO, hoaDon.getSoTienBenhNhanChiTra());
        assertEquals(BigDecimal.ZERO, hoaDon.getDaThanhToan());
        assertEquals(TrangThaiHoaDon.CHO_THANH_TOAN, hoaDon.getTrangThai());
        assertEquals("", hoaDon.getGhiChu());
        assertEquals(BigDecimal.ZERO, hoaDon.getSoTienTamUng());
        assertEquals(BigDecimal.ZERO, hoaDon.getSoTienGiamGia());
        assertEquals(BigDecimal.ZERO, hoaDon.getChietKhauPhanTram());
        assertEquals("", hoaDon.getLyDoGiamGia());
        assertEquals(BigDecimal.ZERO, hoaDon.getSoTienHoanTra());
        assertEquals("", hoaDon.getSoHoaDonDienTu());
        assertEquals("", hoaDon.getMaTraCuuHddt());
        assertNull(hoaDon.getLuotKham());
        assertNull(hoaDon.getBenhNhan());
        assertNull(hoaDon.getCoSo());
        assertTrue(hoaDon.getChiTietHoaDons().isEmpty());
        assertTrue(hoaDon.getPhieuThus().isEmpty());
        assertNull(hoaDon.getCongNoBenhNhan());
    }

    @Test
    void exposesInvoicePropertiesAndAssociationsThroughGettersAndSetters() {
        HoaDon hoaDon = new HoaDon();
        LocalDateTime createdAt = LocalDateTime.of(2026, 11, 7, 9, 30);
        LuotKham luotKham = new LuotKham();
        BenhNhan benhNhan = new BenhNhan();
        CoSo coSo = new CoSo();
        List<ChiTietHoaDon> cacChiTiet = new ArrayList<>(List.of(new ChiTietHoaDon()));
        List<PhieuThu> cacPhieuThu = new ArrayList<>(List.of(new PhieuThu()));
        CongNoBenhNhan congNo = new CongNoBenhNhan();

        hoaDon.setSoHoaDon("HD-SYNTHETIC-001");
        hoaDon.setMaLuotKham(12);
        hoaDon.setMaBenhNhan(34);
        hoaDon.setMaCoSo(56);
        hoaDon.setNgayLap(createdAt);
        hoaDon.setTongTien(new BigDecimal("1250.00"));
        hoaDon.setSoTienBaoHiemChiTra(new BigDecimal("250.00"));
        hoaDon.setSoTienBenhNhanChiTra(new BigDecimal("1000.00"));
        hoaDon.setDaThanhToan(new BigDecimal("300.00"));
        hoaDon.setTrangThai(TrangThaiHoaDon.THANH_TOAN_MOT_PHAN);
        hoaDon.setGhiChu("Synthetic invoice");
        hoaDon.setSoTienTamUng(new BigDecimal("100.00"));
        hoaDon.setSoTienGiamGia(new BigDecimal("50.00"));
        hoaDon.setChietKhauPhanTram(new BigDecimal("5.00"));
        hoaDon.setLyDoGiamGia("Synthetic discount");
        hoaDon.setSoTienHoanTra(new BigDecimal("25.00"));
        hoaDon.setSoHoaDonDienTu("E-SYNTHETIC-001");
        hoaDon.setMaTraCuuHddt("LOOKUP-SYNTHETIC-001");
        hoaDon.setLuotKham(luotKham);
        hoaDon.setBenhNhan(benhNhan);
        hoaDon.setCoSo(coSo);
        hoaDon.setChiTietHoaDons(cacChiTiet);
        hoaDon.setPhieuThu(cacPhieuThu);
        hoaDon.setCongNoBenhNhan(congNo);

        assertEquals("HD-SYNTHETIC-001", hoaDon.getSoHoaDon());
        assertEquals(12, hoaDon.getMaLuotKham());
        assertEquals(34, hoaDon.getMaBenhNhan());
        assertEquals(56, hoaDon.getMaCoSo());
        assertEquals(createdAt, hoaDon.getNgayLap());
        assertEquals(new BigDecimal("1250.00"), hoaDon.getTongTien());
        assertEquals(new BigDecimal("250.00"), hoaDon.getSoTienBaoHiemChiTra());
        assertEquals(new BigDecimal("1000.00"), hoaDon.getSoTienBenhNhanChiTra());
        assertEquals(new BigDecimal("300.00"), hoaDon.getDaThanhToan());
        assertEquals(TrangThaiHoaDon.THANH_TOAN_MOT_PHAN, hoaDon.getTrangThai());
        assertEquals("Synthetic invoice", hoaDon.getGhiChu());
        assertEquals(new BigDecimal("100.00"), hoaDon.getSoTienTamUng());
        assertEquals(new BigDecimal("50.00"), hoaDon.getSoTienGiamGia());
        assertEquals(new BigDecimal("5.00"), hoaDon.getChietKhauPhanTram());
        assertEquals("Synthetic discount", hoaDon.getLyDoGiamGia());
        assertEquals(new BigDecimal("25.00"), hoaDon.getSoTienHoanTra());
        assertEquals("E-SYNTHETIC-001", hoaDon.getSoHoaDonDienTu());
        assertEquals("LOOKUP-SYNTHETIC-001", hoaDon.getMaTraCuuHddt());
        assertEquals(luotKham, hoaDon.getLuotKham());
        assertEquals(benhNhan, hoaDon.getBenhNhan());
        assertEquals(coSo, hoaDon.getCoSo());
        assertEquals(cacChiTiet, hoaDon.getChiTietHoaDons());
        assertEquals(cacPhieuThu, hoaDon.getPhieuThus());
        assertEquals(congNo, hoaDon.getCongNoBenhNhan());
    }

    @Test
    void recordsPartialThenFullPaymentsAndPublishesPaymentEvents() {
        HoaDon hoaDon = new HoaDon();
        hoaDon.setId(42);
        hoaDon.setSoTienBenhNhanChiTra(new BigDecimal("1000.00"));

        hoaDon.recordPayment(new BigDecimal("400.00"), PhuongThucThanhToan.TIEN_MAT, 7, "First payment");

        assertEquals(new BigDecimal("400.00"), hoaDon.getDaThanhToan());
        assertEquals(TrangThaiHoaDon.THANH_TOAN_MOT_PHAN, hoaDon.getTrangThai());
        assertEquals(1, hoaDon.getPhieuThus().size());
        PhieuThu dauTienPhieuThu = hoaDon.getPhieuThus().get(0);
        assertEquals(42, dauTienPhieuThu.getMaHoaDon());
        assertEquals(new BigDecimal("400.00"), dauTienPhieuThu.getSoTien());
        assertEquals(PhuongThucThanhToan.TIEN_MAT, dauTienPhieuThu.getPhuongThuc());
        assertEquals(7, dauTienPhieuThu.getNguoiThu());
        assertEquals("First payment", dauTienPhieuThu.getGhiChu());

        hoaDon.recordPayment(new BigDecimal("600.00"), PhuongThucThanhToan.CHUYEN_KHOAN, 8, "Final payment");

        assertEquals(new BigDecimal("1000.00"), hoaDon.getDaThanhToan());
        assertEquals(TrangThaiHoaDon.DA_THANH_TOAN, hoaDon.getTrangThai());
        assertEquals(2, hoaDon.getPhieuThus().size());
        assertEquals(2, hoaDon.getDomainEvents().size());
        ThanhToanDaGhiNhanSuKien dauTienSuKien = assertInstanceOf(
                ThanhToanDaGhiNhanSuKien.class, hoaDon.getDomainEvents().get(0));
        assertEquals(42, dauTienSuKien.getInvoiceId());
        assertEquals(new BigDecimal("400.00"), dauTienSuKien.getAmountPaid());
        assertEquals(PhuongThucThanhToan.TIEN_MAT.name(), dauTienSuKien.getPaymentMethod());
        ThanhToanDaGhiNhanSuKien thuHaiSuKien = assertInstanceOf(
                ThanhToanDaGhiNhanSuKien.class, hoaDon.getDomainEvents().get(1));
        assertEquals(42, thuHaiSuKien.getInvoiceId());
        assertEquals(new BigDecimal("600.00"), thuHaiSuKien.getAmountPaid());
        assertEquals(PhuongThucThanhToan.CHUYEN_KHOAN.name(), thuHaiSuKien.getPaymentMethod());
    }

    @Test
    void rejectsNullZeroAndNegativePaymentsWithoutChangingInvoice() {
        HoaDon hoaDon = new HoaDon();
        hoaDon.setSoTienBenhNhanChiTra(new BigDecimal("100.00"));

        assertThrows(IllegalArgumentException.class,
                () -> hoaDon.recordPayment(null, PhuongThucThanhToan.TIEN_MAT, 7, ""));
        assertThrows(IllegalArgumentException.class,
                () -> hoaDon.recordPayment(BigDecimal.ZERO, PhuongThucThanhToan.TIEN_MAT, 7, ""));
        assertThrows(IllegalArgumentException.class,
                () -> hoaDon.recordPayment(new BigDecimal("-0.01"), PhuongThucThanhToan.TIEN_MAT, 7, ""));

        assertEquals(BigDecimal.ZERO, hoaDon.getDaThanhToan());
        assertEquals(TrangThaiHoaDon.CHO_THANH_TOAN, hoaDon.getTrangThai());
        assertTrue(hoaDon.getPhieuThus().isEmpty());
        assertTrue(hoaDon.getDomainEvents().isEmpty());
    }
}
