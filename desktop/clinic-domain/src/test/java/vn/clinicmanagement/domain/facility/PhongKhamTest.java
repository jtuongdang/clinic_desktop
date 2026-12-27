package vn.clinicmanagement.domain.facility;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhongKhamTest {

    @Test
    void initializesDefaultsAndUnassignedDepartment() {
        PhongKham phong = new PhongKham();

        assertEquals(0, phong.getMaKhoa());
        assertEquals("", phong.getTenPhong());
        assertNull(phong.getViTri());
        assertTrue(phong.isHoatDong());
        assertNull(phong.getKhoa());
        assertEquals(0L, phong.getVersion());
        assertNotNull(phong.getCreatedAt());
        assertFalse(phong.isDeleted());
    }

    @Test
    void exposesRoomPropertiesThroughGettersAndSetters() {
        PhongKham phong = new PhongKham();
        Khoa khoa = new Khoa();

        phong.setId(17);
        phong.setMaKhoa(8);
        phong.setTenPhong("Phòng khám tổng hợp");
        phong.setViTri("Tầng 2");
        phong.setHoatDong(false);
        phong.setKhoa(khoa);

        assertEquals(17, phong.getId());
        assertEquals(8, phong.getMaKhoa());
        assertEquals("Phòng khám tổng hợp", phong.getTenPhong());
        assertEquals("Tầng 2", phong.getViTri());
        assertFalse(phong.isHoatDong());
        assertEquals(khoa, phong.getKhoa());

        phong.setViTri(null);
        phong.setKhoa(null);
        assertNull(phong.getViTri());
        assertNull(phong.getKhoa());
    }

    @Test
    void supportsUpdateSoftDeleteAndRestoreLifecycleAndValidatesActors() {
        PhongKham phong = new PhongKham();
        LocalDateTime truocCapNhat = LocalDateTime.now();

        phong.markAsUpdated(41);

        assertEquals(41, phong.getUpdatedBy());
        assertNotNull(phong.getUpdatedAt());
        assertFalse(phong.getUpdatedAt().isBefore(truocCapNhat));
        assertThrows(IllegalArgumentException.class, () -> phong.markAsUpdated(0));
        assertThrows(IllegalArgumentException.class, () -> phong.softDelete(-1));

        phong.softDelete(42);
        assertTrue(phong.isDeleted());
        assertEquals(42, phong.getDeletedBy());
        assertNotNull(phong.getDeletedAt());

        phong.restore();
        assertFalse(phong.isDeleted());
        assertNull(phong.getDeletedAt());
        assertNull(phong.getDeletedBy());
    }
}
