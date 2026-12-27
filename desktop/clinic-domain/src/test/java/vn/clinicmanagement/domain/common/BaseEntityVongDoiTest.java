package vn.clinicmanagement.domain.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BaseEntityVongDoiTest {

    @Test
    void lifecycleActorsMustBePositiveAndLifecycleDoesNotAdvanceVersion() {
        TestEntity thucThe = new TestEntity();
        thucThe.setVersion(7L);

        thucThe.markAsUpdated(12);
        assertEquals(12, thucThe.getUpdatedBy());
        assertEquals(7L, thucThe.getVersion());

        thucThe.softDelete(13);
        assertTrue(thucThe.isDeleted());
        assertEquals(13, thucThe.getDeletedBy());
        assertEquals(7L, thucThe.getVersion());

        thucThe.restore();
        assertFalse(thucThe.isDeleted());
        assertNull(thucThe.getDeletedBy());
        assertEquals(7L, thucThe.getVersion());
    }

    @Test
    void rejectsNonPositiveActorsInLifecycleMethodsAndNullableMetadataSetters() {
        TestEntity thucThe = new TestEntity();

        assertThrows(IllegalArgumentException.class, () -> thucThe.markAsUpdated(0));
        assertThrows(IllegalArgumentException.class, () -> thucThe.markAsUpdated(-1));
        assertThrows(IllegalArgumentException.class, () -> thucThe.softDelete(0));
        assertThrows(IllegalArgumentException.class, () -> thucThe.softDelete(-1));
        assertThrows(IllegalArgumentException.class, () -> thucThe.setUpdatedBy(0));
        assertThrows(IllegalArgumentException.class, () -> thucThe.setUpdatedBy(-1));
        assertThrows(IllegalArgumentException.class, () -> thucThe.setDeletedBy(0));
        assertThrows(IllegalArgumentException.class, () -> thucThe.setDeletedBy(-1));

        thucThe.setUpdatedBy(null);
        thucThe.setDeletedBy(null);
        assertNull(thucThe.getUpdatedBy());
        assertNull(thucThe.getDeletedBy());
    }

    @Test
    void equalityUsesConcreteClassAndPreservesNullIdBehavior() {
        TestEntity dauTien = new TestEntity();
        TestEntity thuHai = new TestEntity();
        OtherTestEntity thucTheKhacLop = new OtherTestEntity();

        assertEquals(dauTien, dauTien);
        assertNotEquals(dauTien, thuHai);
        assertNotEquals(dauTien, thucTheKhacLop);
        int maBamTruocKhiLuu = dauTien.hashCode();

        dauTien.setId(42);
        thuHai.setId(42);
        thucTheKhacLop.setId(42);
        assertEquals(dauTien, thuHai);
        assertNotEquals(dauTien, thucTheKhacLop);
        assertEquals(maBamTruocKhiLuu, dauTien.hashCode());

        thuHai.setId(43);
        assertNotEquals(dauTien, thuHai);
        assertEquals(maBamTruocKhiLuu, thuHai.hashCode());
    }

    private static class TestEntity extends BaseEntity<Integer> {
    }

    private static final class OtherTestEntity extends BaseEntity<Integer> {
    }
}
