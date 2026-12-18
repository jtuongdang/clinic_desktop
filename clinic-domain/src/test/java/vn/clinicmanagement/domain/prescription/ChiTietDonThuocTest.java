package vn.clinicmanagement.domain.prescription;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.inventory.MatHang;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ChiTietDonThuocTest {

    @Test
    void defaultsQuantitiesAndDosageFieldsToSafeEmptyValues() {
        ChiTietDonThuoc dongChiTietPhanTu = new ChiTietDonThuoc();

        assertEquals(BigDecimal.ZERO, dongChiTietPhanTu.getSoLuongKe());
        assertEquals(BigDecimal.ZERO, dongChiTietPhanTu.getSoLuongDaXuat());
        assertEquals(BigDecimal.ZERO, dongChiTietPhanTu.getDonGiaKe());
        assertEquals("", dongChiTietPhanTu.getLieuDung());
        assertEquals("", dongChiTietPhanTu.getTanSuat());
        assertNull(dongChiTietPhanTu.getSoNgay());
        assertEquals("", dongChiTietPhanTu.getHuongDan());
        assertEquals("Uống", dongChiTietPhanTu.getDuongDung());
        assertEquals(BigDecimal.ZERO, dongChiTietPhanTu.getSang());
        assertEquals(BigDecimal.ZERO, dongChiTietPhanTu.getTrua());
        assertEquals(BigDecimal.ZERO, dongChiTietPhanTu.getChieu());
        assertEquals(BigDecimal.ZERO, dongChiTietPhanTu.getToi());
        assertNull(dongChiTietPhanTu.getDonThuoc());
        assertNull(dongChiTietPhanTu.getItem());
    }

    @Test
    void storesPrescriptionItemQuantitiesAndCompleteDosageInstructions() {
        ChiTietDonThuoc dongChiTietPhanTu = new ChiTietDonThuoc();
        DonThuoc donThuoc = new DonThuoc();
        MatHang matHang = new MatHang();
        BigDecimal prescribed = new BigDecimal("12.50");
        BigDecimal dispensed = new BigDecimal("4.25");
        BigDecimal gia = new BigDecimal("1500.00");

        dongChiTietPhanTu.setMaDonThuoc(42);
        dongChiTietPhanTu.setMaItem(17);
        dongChiTietPhanTu.setSoLuongKe(prescribed);
        dongChiTietPhanTu.setSoLuongDaXuat(dispensed);
        dongChiTietPhanTu.setDonGiaKe(gia);
        dongChiTietPhanTu.setLieuDung("1 viên");
        dongChiTietPhanTu.setTanSuat("Ngày 2 lần");
        dongChiTietPhanTu.setSoNgay(7);
        dongChiTietPhanTu.setHuongDan("Dùng sau ăn");
        dongChiTietPhanTu.setDuongDung("Uống");
        dongChiTietPhanTu.setSang(new BigDecimal("1"));
        dongChiTietPhanTu.setTrua(BigDecimal.ZERO);
        dongChiTietPhanTu.setChieu(new BigDecimal("1"));
        dongChiTietPhanTu.setToi(BigDecimal.ZERO);
        dongChiTietPhanTu.setDonThuoc(donThuoc);
        dongChiTietPhanTu.setItem(matHang);

        assertEquals(42, dongChiTietPhanTu.getMaDonThuoc());
        assertEquals(17, dongChiTietPhanTu.getMaItem());
        assertEquals(prescribed, dongChiTietPhanTu.getSoLuongKe());
        assertEquals(dispensed, dongChiTietPhanTu.getSoLuongDaXuat());
        assertEquals(gia, dongChiTietPhanTu.getDonGiaKe());
        assertEquals("1 viên", dongChiTietPhanTu.getLieuDung());
        assertEquals("Ngày 2 lần", dongChiTietPhanTu.getTanSuat());
        assertEquals(7, dongChiTietPhanTu.getSoNgay());
        assertEquals("Dùng sau ăn", dongChiTietPhanTu.getHuongDan());
        assertEquals("Uống", dongChiTietPhanTu.getDuongDung());
        assertEquals(new BigDecimal("1"), dongChiTietPhanTu.getSang());
        assertEquals(BigDecimal.ZERO, dongChiTietPhanTu.getTrua());
        assertEquals(new BigDecimal("1"), dongChiTietPhanTu.getChieu());
        assertEquals(BigDecimal.ZERO, dongChiTietPhanTu.getToi());
        assertEquals(donThuoc, dongChiTietPhanTu.getDonThuoc());
        assertEquals(matHang, dongChiTietPhanTu.getItem());
    }
}
