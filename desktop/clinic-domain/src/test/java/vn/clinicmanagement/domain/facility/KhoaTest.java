package vn.clinicmanagement.domain.facility;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KhoaTest {

    @Test
    void initializesDefaultsAndEmptyRoomCollection() {
        Khoa khoa = new Khoa();

        assertEquals(0, khoa.getMaCoSo());
        assertEquals("", khoa.getTenKhoa());
        assertNull(khoa.getMoTa());
        assertTrue(khoa.isHoatDong());
        assertNull(khoa.getCoSo());
        assertNotNull(khoa.getPhongKhams());
        assertTrue(khoa.getPhongKhams().isEmpty());
        assertFalse(khoa.isDeleted());
        assertNotNull(khoa.getCreatedAt());
    }

    @Test
    void exposesDepartmentPropertiesAndRoomCollectionThroughGettersAndSetters() {
        Khoa khoa = new Khoa();
        CoSo coSo = new CoSo();
        PhongKham phong = new PhongKham();
        List<PhongKham> cacPhong = new ArrayList<>(List.of(phong));

        khoa.setId(23);
        khoa.setMaCoSo(12);
        khoa.setTenKhoa("Nội tổng quát");
        khoa.setMoTa("Khoa khám bệnh tổng hợp");
        khoa.setHoatDong(false);
        khoa.setCoSo(coSo);
        khoa.setPhongKhams(cacPhong);

        assertEquals(23, khoa.getId());
        assertEquals(12, khoa.getMaCoSo());
        assertEquals("Nội tổng quát", khoa.getTenKhoa());
        assertEquals("Khoa khám bệnh tổng hợp", khoa.getMoTa());
        assertFalse(khoa.isHoatDong());
        assertEquals(coSo, khoa.getCoSo());
        assertEquals(cacPhong, khoa.getPhongKhams());
        assertEquals(phong, khoa.getPhongKhams().get(0));

        khoa.setMoTa(null);
        khoa.setCoSo(null);
        khoa.setPhongKhams(null);
        assertNull(khoa.getMoTa());
        assertNull(khoa.getCoSo());
        assertNull(khoa.getPhongKhams());
    }

    @Test
    void supportsUpdateSoftDeleteAndRestoreLifecycleAndValidatesActors() {
        Khoa khoa = new Khoa();
        LocalDateTime truocCapNhat = LocalDateTime.now();

        khoa.markAsUpdated(51);

        assertEquals(51, khoa.getUpdatedBy());
        assertNotNull(khoa.getUpdatedAt());
        assertFalse(khoa.getUpdatedAt().isBefore(truocCapNhat));
        assertThrows(IllegalArgumentException.class, () -> khoa.markAsUpdated(0));
        assertThrows(IllegalArgumentException.class, () -> khoa.softDelete(-1));

        khoa.softDelete(52);
        assertTrue(khoa.isDeleted());
        assertEquals(52, khoa.getDeletedBy());
        assertNotNull(khoa.getDeletedAt());

        khoa.restore();
        assertFalse(khoa.isDeleted());
        assertNull(khoa.getDeletedAt());
        assertNull(khoa.getDeletedBy());
    }
}
