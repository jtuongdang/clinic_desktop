package vn.clinicmanagement.domain.identity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VaiTroTest {

    @Test
    void initializesRoleDefaultsAndBaseEntityMetadata() {
        VaiTro vaiTro = new VaiTro();

        assertEquals("", vaiTro.getTenVaiTro());
        assertNull(vaiTro.getMoTa());
        assertEquals(0L, vaiTro.getVersion());
        assertFalse(vaiTro.isDeleted());
        assertNotNull(vaiTro.getCreatedAt());
    }

    @Test
    void exposesRoleAndBaseEntityPropertiesThroughGettersAndSetters() {
        VaiTro vaiTro = new VaiTro();
        LocalDateTime createdAt = LocalDateTime.of(2024, 1, 2, 8, 30);

        vaiTro.setId(9);
        vaiTro.setTenVaiTro("Bac si");
        vaiTro.setMoTa("Synthetic role description");
        vaiTro.setVersion(3L);
        vaiTro.setCreatedAt(createdAt);
        vaiTro.setCreatedBy(12);

        assertEquals(9, vaiTro.getId());
        assertEquals("Bac si", vaiTro.getTenVaiTro());
        assertEquals("Synthetic role description", vaiTro.getMoTa());
        assertEquals(3L, vaiTro.getVersion());
        assertEquals(createdAt, vaiTro.getCreatedAt());
        assertEquals(12, vaiTro.getCreatedBy());

        vaiTro.setTenVaiTro(null);
        vaiTro.setMoTa(null);
        assertNull(vaiTro.getTenVaiTro());
        assertNull(vaiTro.getMoTa());
    }

    @Test
    void supportsUpdateSoftDeleteAndRestoreLifecycle() {
        VaiTro vaiTro = new VaiTro();

        vaiTro.markAsUpdated(31);
        assertEquals(31, vaiTro.getUpdatedBy());
        assertNotNull(vaiTro.getUpdatedAt());

        vaiTro.softDelete(32);
        assertTrue(vaiTro.isDeleted());
        assertEquals(32, vaiTro.getDeletedBy());
        assertNotNull(vaiTro.getDeletedAt());

        vaiTro.restore();
        assertFalse(vaiTro.isDeleted());
        assertNull(vaiTro.getDeletedAt());
        assertNull(vaiTro.getDeletedBy());
    }

    @Test
    void rejectsInvalidLifecycleActorsAndCreatorMetadata() {
        VaiTro vaiTro = new VaiTro();

        assertThrows(IllegalArgumentException.class, () -> vaiTro.markAsUpdated(0));
        assertThrows(IllegalArgumentException.class, () -> vaiTro.softDelete(-1));
        assertThrows(IllegalArgumentException.class, () -> vaiTro.setCreatedBy(0));
        assertThrows(IllegalArgumentException.class, () -> vaiTro.setCreatedBy(-1));
    }
}
