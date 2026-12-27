package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertTrue;

class HoatDongBenhNhanCoSoDiCuTest {
    private static final String DUONG_DAN_KICH_BAN = "migrations/V9__Enforce_Active_Patient_Facility_Uniqueness.sql";

    @Test
    void migrationFailsSafelyOnDuplicateActivePairsAndCreatesFilteredUniqueIndex() throws IOException {
        String diCu;
        try (InputStream luong = getClass().getClassLoader().getResourceAsStream(DUONG_DAN_KICH_BAN)) {
            if (luong == null) throw new AssertionError("Missing migration script: " + DUONG_DAN_KICH_BAN);
            diCu = new String(luong.readAllBytes(), StandardCharsets.UTF_8);
        }

        String normalized = diCu.replaceAll("\\s+", " ").toUpperCase();
        assertTrue(normalized.contains("FROM BENHNHANCOSO WHERE ISDELETED = 0 GROUP BY MABENHNHAN, MACOSO HAVING COUNT(*) > 1"));
        assertTrue(normalized.contains("THROW 51090"));
        assertTrue(normalized.contains("CREATE UNIQUE NONCLUSTERED INDEX UX_BENHNHANCOSO_ACTIVE_PATIENT_FACILITY"));
        assertTrue(normalized.contains("ON BENHNHANCOSO(MABENHNHAN, MACOSO) WHERE ISDELETED = 0"));
    }
}
