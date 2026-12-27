package vn.clinicmanagement.domain.facility;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.common.IAggregateRoot;
import vn.clinicmanagement.domain.common.enums.LoaiCoSo;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoSoTest {

    @Test
    void initializesDefaultsAndEmptyDepartmentCollection() {
        CoSo coSo = new CoSo();

        assertInstanceOf(IAggregateRoot.class, coSo);
        assertEquals("", coSo.getTenCoSo());
        assertEquals("", coSo.getDiaChi());
        assertEquals("", coSo.getDienThoai());
        assertNull(coSo.getEmail());
        assertEquals(LoaiCoSo.PHONG_KHAM_DA_KHOA, coSo.getLoaiCoSo());
        assertTrue(coSo.isHoatDong());
        assertNotNull(coSo.getKhoas());
        assertTrue(coSo.getKhoas().isEmpty());
        assertFalse(coSo.isDeleted());
        assertNotNull(coSo.getCreatedAt());
    }

    @Test
    void exposesFacilityPropertiesAndDepartmentCollectionThroughGettersAndSetters() {
        CoSo coSo = new CoSo();
        Khoa khoa = new Khoa();
        List<Khoa> cacKhoa = new ArrayList<>(List.of(khoa));

        coSo.setId(31);
        coSo.setTenCoSo("Phòng khám mẫu");
        coSo.setDiaChi("Đường Tổng hợp");
        coSo.setDienThoai("0281234567");
        coSo.setEmail("clinic@example.test");
        coSo.setLoaiCoSo(LoaiCoSo.PHONG_KHAM_DA_KHOA);
        coSo.setHoatDong(false);
        coSo.setKhoas(cacKhoa);

        assertEquals(31, coSo.getId());
        assertEquals("Phòng khám mẫu", coSo.getTenCoSo());
        assertEquals("Đường Tổng hợp", coSo.getDiaChi());
        assertEquals("0281234567", coSo.getDienThoai());
        assertEquals("clinic@example.test", coSo.getEmail());
        assertEquals(LoaiCoSo.PHONG_KHAM_DA_KHOA, coSo.getLoaiCoSo());
        assertFalse(coSo.isHoatDong());
        assertEquals(cacKhoa, coSo.getKhoas());
        assertEquals(khoa, coSo.getKhoas().get(0));

        coSo.setEmail(null);
        coSo.setKhoas(null);
        assertNull(coSo.getEmail());
        assertNull(coSo.getKhoas());
    }

    @Test
    void supportsUpdateSoftDeleteAndRestoreLifecycleAndValidatesActors() {
        CoSo coSo = new CoSo();
        LocalDateTime truocCapNhat = LocalDateTime.now();

        coSo.markAsUpdated(61);

        assertEquals(61, coSo.getUpdatedBy());
        assertNotNull(coSo.getUpdatedAt());
        assertFalse(coSo.getUpdatedAt().isBefore(truocCapNhat));
        assertThrows(IllegalArgumentException.class, () -> coSo.markAsUpdated(0));
        assertThrows(IllegalArgumentException.class, () -> coSo.softDelete(-1));

        coSo.softDelete(62);
        assertTrue(coSo.isDeleted());
        assertEquals(62, coSo.getDeletedBy());
        assertNotNull(coSo.getDeletedAt());

        coSo.restore();
        assertFalse(coSo.isDeleted());
        assertNull(coSo.getDeletedAt());
        assertNull(coSo.getDeletedBy());
    }
}
