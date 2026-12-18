package vn.clinicmanagement.domain.patient;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.facility.CoSo;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BenhNhanCoSoTest {

    @Test
    void initializesRegistrationTimeAndUnassignedRelationships() {
        LocalDateTime truocTao = LocalDateTime.now();
        BenhNhanCoSo dangKy = new BenhNhanCoSo();
        LocalDateTime sauTao = LocalDateTime.now();

        assertEquals(0, dangKy.getMaBenhNhan());
        assertEquals(0, dangKy.getMaCoSo());
        assertNotNull(dangKy.getNgayDangKy());
        assertFalse(dangKy.getNgayDangKy().isBefore(truocTao));
        assertFalse(dangKy.getNgayDangKy().isAfter(sauTao));
        assertNull(dangKy.getBenhNhan());
        assertNull(dangKy.getCoSo());
        assertFalse(dangKy.isDeleted());
        assertNotNull(dangKy.getCreatedAt());
    }

    @Test
    void exposesPatientFacilityAndRegistrationPropertiesThroughGettersAndSetters() {
        BenhNhanCoSo dangKy = new BenhNhanCoSo();
        BenhNhan benhNhan = new BenhNhan();
        CoSo coSo = new CoSo();
        LocalDateTime daDangKyTai = LocalDateTime.of(2025, 6, 15, 9, 30);

        dangKy.setMaBenhNhan(73);
        dangKy.setMaCoSo(19);
        dangKy.setNgayDangKy(daDangKyTai);
        dangKy.setBenhNhan(benhNhan);
        dangKy.setCoSo(coSo);

        assertEquals(73, dangKy.getMaBenhNhan());
        assertEquals(19, dangKy.getMaCoSo());
        assertEquals(daDangKyTai, dangKy.getNgayDangKy());
        assertEquals(benhNhan, dangKy.getBenhNhan());
        assertEquals(coSo, dangKy.getCoSo());

        dangKy.setNgayDangKy(null);
        assertNull(dangKy.getNgayDangKy());
    }

    @Test
    void supportsUpdateSoftDeleteAndRestoreLifecycleAndValidatesActors() {
        BenhNhanCoSo dangKy = new BenhNhanCoSo();

        dangKy.markAsUpdated(41);
        assertEquals(41, dangKy.getUpdatedBy());
        assertNotNull(dangKy.getUpdatedAt());
        assertThrows(IllegalArgumentException.class, () -> dangKy.markAsUpdated(0));
        assertThrows(IllegalArgumentException.class, () -> dangKy.softDelete(-1));

        dangKy.softDelete(42);
        assertTrue(dangKy.isDeleted());
        assertEquals(42, dangKy.getDeletedBy());
        assertNotNull(dangKy.getDeletedAt());

        dangKy.restore();
        assertFalse(dangKy.isDeleted());
        assertNull(dangKy.getDeletedAt());
        assertNull(dangKy.getDeletedBy());
    }
}
