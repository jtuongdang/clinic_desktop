package vn.clinicmanagement.domain.billing;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class PhieuThuTest {

    @Test
    void defaultsToCashReceiptWithZeroAmount() {
        PhieuThu phieuThu = new PhieuThu();

        assertEquals(0, phieuThu.getMaHoaDon());
        assertEquals(BigDecimal.ZERO, phieuThu.getSoTien());
        assertNotNull(phieuThu.getNgayThu());
        assertEquals(PhuongThucThanhToan.TIEN_MAT, phieuThu.getPhuongThuc());
        assertEquals(0, phieuThu.getNguoiThu());
        assertNull(phieuThu.getGhiChu());
        assertNull(phieuThu.getHoaDon());
    }

    @Test
    void storesReceiptPropertiesAndInvoiceAssociation() {
        PhieuThu phieuThu = new PhieuThu();
        HoaDon hoaDon = new HoaDon();
        LocalDateTime daNhanTai = LocalDateTime.of(2026, 11, 7, 10, 15);

        phieuThu.setMaHoaDon(42);
        phieuThu.setSoTien(new BigDecimal("275.50"));
        phieuThu.setNgayThu(daNhanTai);
        phieuThu.setPhuongThuc(PhuongThucThanhToan.THE);
        phieuThu.setNguoiThu(9);
        phieuThu.setGhiChu("Synthetic receipt");
        phieuThu.setHoaDon(hoaDon);

        assertEquals(42, phieuThu.getMaHoaDon());
        assertEquals(new BigDecimal("275.50"), phieuThu.getSoTien());
        assertEquals(daNhanTai, phieuThu.getNgayThu());
        assertEquals(PhuongThucThanhToan.THE, phieuThu.getPhuongThuc());
        assertEquals(9, phieuThu.getNguoiThu());
        assertEquals("Synthetic receipt", phieuThu.getGhiChu());
        assertEquals(hoaDon, phieuThu.getHoaDon());
    }
}
