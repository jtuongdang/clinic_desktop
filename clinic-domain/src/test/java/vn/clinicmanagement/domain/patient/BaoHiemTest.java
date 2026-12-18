package vn.clinicmanagement.domain.patient;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.common.enums.LoaiBaoHiem;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BaoHiemTest {

    @Test
    void defaultsToHealthInsuranceAndStandardEligibilityFlags() {
        BaoHiem baoHiem = new BaoHiem();

        assertEquals(0, baoHiem.getMaBenhNhan());
        assertEquals(LoaiBaoHiem.BHYT, baoHiem.getLoaiBaoHiem());
        assertEquals("", baoHiem.getSoBaoHiem());
        assertNull(baoHiem.getNgayBatDau());
        assertNull(baoHiem.getNgayHetHan());
        assertEquals(0, baoHiem.getMucHuong());
        assertEquals("", baoHiem.getNoiDangKyKCB());
        assertEquals("", baoHiem.getMaNoiSong());
        assertEquals("", baoHiem.getMaNoiDangKyKCB());
        assertEquals("", baoHiem.getDiaChiThe());
        assertTrue(baoHiem.isDungTuyen());
        assertFalse(baoHiem.isCoGiayKhaiSinh());
        assertFalse(baoHiem.isKhongGiuThe());
        assertFalse(baoHiem.isMienCungChiTra());
        assertNull(baoHiem.getNgayMienCungChiTra());
        assertNull(baoHiem.getNgayDu5NamLienTuc());
        assertNull(baoHiem.getBenhNhan());
        assertFalse(baoHiem.isDeleted());
        assertNotNull(baoHiem.getCreatedAt());
    }

    @Test
    void exposesInsuranceAndPatientPropertiesThroughGettersAndSetters() {
        BaoHiem baoHiem = new BaoHiem();
        BenhNhan benhNhan = new BenhNhan();
        LocalDate batDau = LocalDate.of(2024, 1, 1);
        LocalDate ketThuc = LocalDate.of(2024, 12, 31);
        LocalDate mienDongChiTra = LocalDate.of(2024, 3, 1);
        LocalDate baoHiemLienTuc = LocalDate.of(2025, 1, 1);

        baoHiem.setMaBenhNhan(73);
        baoHiem.setLoaiBaoHiem(LoaiBaoHiem.BAO_HIEM_SUC_KHOE_TU_NHAN);
        baoHiem.setSoBaoHiem("SYNTHETIC-POLICY-001");
        baoHiem.setNgayBatDau(batDau);
        baoHiem.setNgayHetHan(ketThuc);
        baoHiem.setMucHuong(80);
        baoHiem.setNoiDangKyKCB("Synthetic facility");
        baoHiem.setMaNoiSong("K2");
        baoHiem.setMaNoiDangKyKCB("01-025");
        baoHiem.setDiaChiThe("Synthetic card address");
        baoHiem.setDungTuyen(false);
        baoHiem.setCoGiayKhaiSinh(true);
        baoHiem.setKhongGiuThe(true);
        baoHiem.setMienCungChiTra(true);
        baoHiem.setNgayMienCungChiTra(mienDongChiTra);
        baoHiem.setNgayDu5NamLienTuc(baoHiemLienTuc);
        baoHiem.setBenhNhan(benhNhan);

        assertEquals(73, baoHiem.getMaBenhNhan());
        assertEquals(LoaiBaoHiem.BAO_HIEM_SUC_KHOE_TU_NHAN, baoHiem.getLoaiBaoHiem());
        assertEquals("SYNTHETIC-POLICY-001", baoHiem.getSoBaoHiem());
        assertEquals(batDau, baoHiem.getNgayBatDau());
        assertEquals(ketThuc, baoHiem.getNgayHetHan());
        assertEquals(80, baoHiem.getMucHuong());
        assertEquals("Synthetic facility", baoHiem.getNoiDangKyKCB());
        assertEquals("K2", baoHiem.getMaNoiSong());
        assertEquals("01-025", baoHiem.getMaNoiDangKyKCB());
        assertEquals("Synthetic card address", baoHiem.getDiaChiThe());
        assertFalse(baoHiem.isDungTuyen());
        assertTrue(baoHiem.isCoGiayKhaiSinh());
        assertTrue(baoHiem.isKhongGiuThe());
        assertTrue(baoHiem.isMienCungChiTra());
        assertEquals(mienDongChiTra, baoHiem.getNgayMienCungChiTra());
        assertEquals(baoHiemLienTuc, baoHiem.getNgayDu5NamLienTuc());
        assertEquals(benhNhan, baoHiem.getBenhNhan());
    }

    @Test
    void supportsUpdateSoftDeleteAndRestoreLifecycleAndValidatesActors() {
        BaoHiem baoHiem = new BaoHiem();

        baoHiem.markAsUpdated(31);
        assertEquals(31, baoHiem.getUpdatedBy());
        assertNotNull(baoHiem.getUpdatedAt());
        assertThrows(IllegalArgumentException.class, () -> baoHiem.markAsUpdated(0));
        assertThrows(IllegalArgumentException.class, () -> baoHiem.softDelete(-1));

        baoHiem.softDelete(32);
        assertTrue(baoHiem.isDeleted());
        assertEquals(32, baoHiem.getDeletedBy());
        assertNotNull(baoHiem.getDeletedAt());

        baoHiem.restore();
        assertFalse(baoHiem.isDeleted());
        assertNull(baoHiem.getDeletedAt());
        assertNull(baoHiem.getDeletedBy());
    }
}
