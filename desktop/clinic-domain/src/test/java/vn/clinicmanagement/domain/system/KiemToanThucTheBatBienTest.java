package vn.clinicmanagement.domain.system;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.common.BaseEntity;

import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class KiemToanThucTheBatBienTest {

    @Test
    void systemAuditRejectsLifecycleMutation() {
        assertLifecycleMutationRejected(NhatKyHeThong::new);
    }

    @Test
    void medicalRecordAuditRejectsLifecycleMutation() {
        assertLifecycleMutationRejected(NhatKyHoSoBenhAn::new);
    }

    private static void assertLifecycleMutationRejected(Supplier<? extends BaseEntity<Integer>> factory) {
        BaseEntity<Integer> thucThe = factory.get();

        assertThrows(UnsupportedOperationException.class, () -> thucThe.markAsUpdated(1));
        assertThrows(UnsupportedOperationException.class, () -> thucThe.softDelete(1));
        assertThrows(UnsupportedOperationException.class, thucThe::restore);
        assertThrows(UnsupportedOperationException.class, () -> thucThe.setDeleted(true));
        assertFalse(thucThe.isDeleted());
    }
}
