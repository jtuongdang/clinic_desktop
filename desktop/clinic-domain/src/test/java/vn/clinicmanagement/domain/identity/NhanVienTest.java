package vn.clinicmanagement.domain.identity;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.common.enums.GioiTinh;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NhanVienTest {

    @Test
    void initializesEmployeeDefaultsAndBaseEntityMetadata() {
        NhanVien nhanVien = new NhanVien();

        assertEquals("", nhanVien.getMaNhanVien());
        assertEquals("", nhanVien.getHo());
        assertEquals("", nhanVien.getTen());
        assertEquals("", nhanVien.getHoTen());
        assertEquals("", nhanVien.getSoDienThoai());
        assertNull(nhanVien.getEmail());
        assertNull(nhanVien.getDiaChi());
        assertEquals(GioiTinh.M, nhanVien.getGioiTinh());
        assertNull(nhanVien.getNgaySinh());
        assertNull(nhanVien.getMaChucVu());
        assertEquals("", nhanVien.getUsername());
        assertEquals("", nhanVien.getPasswordHash());
        assertTrue(nhanVien.isHoatDong());
        assertNull(nhanVien.getDangNhapCuoi());
        assertNull(nhanVien.getChungChiHanhNghe());
        assertNull(nhanVien.getNgayVaoLam());
        assertNull(nhanVien.getNgayNghiViec());
        assertNull(nhanVien.getLyDoNghiViec());
        assertEquals(BigDecimal.ZERO, nhanVien.getLuongCoBan());
        assertEquals(BigDecimal.ONE, nhanVien.getHeSoLuong());
        assertEquals(BigDecimal.ZERO, nhanVien.getPhuCap());
        assertEquals(0L, nhanVien.getVersion());
        assertFalse(nhanVien.isDeleted());
        assertNotNull(nhanVien.getCreatedAt());
    }

    @Test
    void exposesEmployeePropertiesThroughGettersAndSetters() {
        NhanVien nhanVien = new NhanVien();
        LocalDate ngay = LocalDate.of(1990, 5, 20);
        LocalDateTime thoiGianDangNhap = LocalDateTime.of(2024, 3, 10, 9, 15);
        BigDecimal luongCoBan = new BigDecimal("12500000.00");
        BigDecimal luongHeSo = new BigDecimal("1.25");
        BigDecimal phuCap = new BigDecimal("750000.00");

        nhanVien.setId(42);
        nhanVien.setMaNhanVien("NV-SYN-001");
        nhanVien.setHo("Nguyen");
        nhanVien.setTen("An");
        nhanVien.setSoDienThoai("0900000000");
        nhanVien.setEmail("an@example.test");
        nhanVien.setDiaChi("Synthetic address");
        nhanVien.setGioiTinh(GioiTinh.F);
        nhanVien.setNgaySinh(ngay);
        nhanVien.setMaChucVu(7);
        nhanVien.setUsername("synthetic-user");
        nhanVien.setPasswordHash("synthetic-hash");
        nhanVien.setHoatDong(false);
        nhanVien.setDangNhapCuoi(thoiGianDangNhap);
        nhanVien.setChungChiHanhNghe("Synthetic certificate");
        nhanVien.setNgayVaoLam(ngay.plusYears(20));
        nhanVien.setNgayNghiViec(ngay.plusYears(30));
        nhanVien.setLyDoNghiViec("Synthetic reason");
        nhanVien.setLuongCoBan(luongCoBan);
        nhanVien.setHeSoLuong(luongHeSo);
        nhanVien.setPhuCap(phuCap);

        assertEquals(42, nhanVien.getId());
        assertEquals("NV-SYN-001", nhanVien.getMaNhanVien());
        assertEquals("Nguyen", nhanVien.getHo());
        assertEquals("An", nhanVien.getTen());
        assertEquals("Nguyen An", nhanVien.getHoTen());
        assertEquals("0900000000", nhanVien.getSoDienThoai());
        assertEquals("an@example.test", nhanVien.getEmail());
        assertEquals("Synthetic address", nhanVien.getDiaChi());
        assertEquals(GioiTinh.F, nhanVien.getGioiTinh());
        assertEquals(ngay, nhanVien.getNgaySinh());
        assertEquals(7, nhanVien.getMaChucVu());
        assertEquals("synthetic-user", nhanVien.getUsername());
        assertEquals("synthetic-hash", nhanVien.getPasswordHash());
        assertFalse(nhanVien.isHoatDong());
        assertEquals(thoiGianDangNhap, nhanVien.getDangNhapCuoi());
        assertEquals("Synthetic certificate", nhanVien.getChungChiHanhNghe());
        assertEquals(ngay.plusYears(20), nhanVien.getNgayVaoLam());
        assertEquals(ngay.plusYears(30), nhanVien.getNgayNghiViec());
        assertEquals("Synthetic reason", nhanVien.getLyDoNghiViec());
        assertEquals(luongCoBan, nhanVien.getLuongCoBan());
        assertEquals(luongHeSo, nhanVien.getHeSoLuong());
        assertEquals(phuCap, nhanVien.getPhuCap());
    }

    @Test
    void composesFullNameFromAvailableNameParts() {
        NhanVien nhanVien = new NhanVien();

        assertEquals("", nhanVien.getHoTen());
        nhanVien.setHo(" Nguyen ");
        assertEquals("Nguyen", nhanVien.getHoTen());
        nhanVien.setTen(" An ");
        assertEquals("Nguyen   An", nhanVien.getHoTen());
        nhanVien.setHo("");
        assertEquals("An", nhanVien.getHoTen());
    }

    @Test
    void supportsUpdateSoftDeleteAndRestoreLifecycle() {
        NhanVien nhanVien = new NhanVien();

        nhanVien.markAsUpdated(21);
        assertEquals(21, nhanVien.getUpdatedBy());
        assertNotNull(nhanVien.getUpdatedAt());

        nhanVien.softDelete(22);
        assertTrue(nhanVien.isDeleted());
        assertEquals(22, nhanVien.getDeletedBy());
        assertNotNull(nhanVien.getDeletedAt());

        nhanVien.restore();
        assertFalse(nhanVien.isDeleted());
        assertNull(nhanVien.getDeletedAt());
        assertNull(nhanVien.getDeletedBy());
    }

    @Test
    void rejectsInvalidLifecycleActors() {
        NhanVien nhanVien = new NhanVien();

        assertThrows(IllegalArgumentException.class, () -> nhanVien.markAsUpdated(0));
        assertThrows(IllegalArgumentException.class, () -> nhanVien.markAsUpdated(-1));
        assertThrows(IllegalArgumentException.class, () -> nhanVien.softDelete(0));
        assertThrows(IllegalArgumentException.class, () -> nhanVien.softDelete(-1));
    }
}
