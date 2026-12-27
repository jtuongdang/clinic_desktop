package vn.clinicmanagement.domain.billing;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ChiTietHoaDonTest {

    @Test
    void defaultsToOneUnitWithZeroPriceAndNoInvoice() {
        ChiTietHoaDon chiTiet = new ChiTietHoaDon();

        assertEquals(0, chiTiet.getMaHoaDon());
        assertEquals("", chiTiet.getLoaiDoiTuong());
        assertEquals(0, chiTiet.getMaDoiTuong());
        assertEquals("", chiTiet.getMoTa());
        assertEquals(BigDecimal.ONE, chiTiet.getSoLuong());
        assertEquals(BigDecimal.ZERO, chiTiet.getDonGia());
        assertNull(chiTiet.getHoaDon());
    }

    @Test
    void storesInvoiceLinePropertiesAndAssociation() {
        ChiTietHoaDon chiTiet = new ChiTietHoaDon();
        HoaDon hoaDon = new HoaDon();

        chiTiet.setMaHoaDon(42);
        chiTiet.setLoaiDoiTuong("DICH_VU");
        chiTiet.setMaDoiTuong(17);
        chiTiet.setMoTa("Synthetic consultation service");
        chiTiet.setSoLuong(new BigDecimal("2.50"));
        chiTiet.setDonGia(new BigDecimal("125.00"));
        chiTiet.setHoaDon(hoaDon);

        assertEquals(42, chiTiet.getMaHoaDon());
        assertEquals("DICH_VU", chiTiet.getLoaiDoiTuong());
        assertEquals(17, chiTiet.getMaDoiTuong());
        assertEquals("Synthetic consultation service", chiTiet.getMoTa());
        assertEquals(new BigDecimal("2.50"), chiTiet.getSoLuong());
        assertEquals(new BigDecimal("125.00"), chiTiet.getDonGia());
        assertEquals(hoaDon, chiTiet.getHoaDon());
    }
}
