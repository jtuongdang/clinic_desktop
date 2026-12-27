package vn.clinicmanagement.domain.patient;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TienSuBenhTest {

    @Test
    void defaultsToUnscopedForLegacyHydration() {
        TienSuBenh lichSu = new TienSuBenh();

        assertNull(lichSu.getMaCoSo());
        assertNull(lichSu.getMaKhoa());
        assertFalse(lichSu.hasExactOwnershipScope(1, 1));
    }

    @Test
    void assignsAndMatchesOnlyTheExactPositivePair() {
        TienSuBenh lichSu = new TienSuBenh();

        lichSu.setOwnershipScope(7, 12);

        assertTrue(lichSu.hasExactOwnershipScope(7, 12));
        assertFalse(lichSu.hasExactOwnershipScope(7, 13));
        assertFalse(lichSu.hasExactOwnershipScope(8, 12));
        assertFalse(lichSu.hasExactOwnershipScope(0, 12));
    }

    @Test
    void rejectsPartialAndNonPositiveOwnershipPairsWithoutChangingExistingScope() {
        TienSuBenh lichSu = new TienSuBenh();
        lichSu.setOwnershipScope(7, 12);

        assertThrows(IllegalArgumentException.class, () -> lichSu.setOwnershipScope(7, null));
        assertThrows(IllegalArgumentException.class, () -> lichSu.setOwnershipScope(null, 12));
        assertThrows(IllegalArgumentException.class, () -> lichSu.setOwnershipScope(0, 12));
        assertThrows(IllegalArgumentException.class, () -> lichSu.setOwnershipScope(7, -1));
        assertTrue(lichSu.hasExactOwnershipScope(7, 12));
    }

    @Test
    void acceptsNullPairForLegacyHydrationButNotAsAnExactScope() {
        TienSuBenh lichSu = new TienSuBenh();

        lichSu.setOwnershipScope(null, null);

        assertNull(lichSu.getMaCoSo());
        assertNull(lichSu.getMaKhoa());
        assertFalse(lichSu.hasExactOwnershipScope(7, 12));
    }
}
