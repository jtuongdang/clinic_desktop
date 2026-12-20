package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TienSuBenhPhamViDiCuTest {

    private static final String DUONG_DAN_KICH_BAN = "migrations/V10__Add_TienSuBenh_Facility_Department_Scope.sql";

    @Test
    void addsNullablePairConstraintsAndQueryIndexWithoutBackfillingLegacyRows() throws IOException {
        String kichBan = readScript();
        String tren = kichBan.toUpperCase();

        assertTrue(tren.contains("ADD MACOSO INT NULL"));
        assertTrue(tren.contains("ADD MAKHOA INT NULL"));
        assertTrue(tren.contains("CK_TIENSUBENH_FACILITY_DEPARTMENT_PAIR"));
        assertTrue(Pattern.compile("(?is)CHECK\\s*\\(\\s*\\(MACOSO IS NULL AND MAKHOA IS NULL\\)"
                + "\\s*OR\\s*\\(MACOSO IS NOT NULL AND MAKHOA IS NOT NULL\\)\\s*\\)")
                .matcher(tren).find());
        assertTrue(tren.contains("FOREIGN KEY (MAKHOA, MACOSO) REFERENCES DBO.KHOA(ID, MACOSO)"));
        assertTrue(tren.contains("IX_TIENSUBENH_FACILITY_DEPARTMENT_PATIENT"));
        assertTrue(tren.contains("TR_TIENSUBENH_REQUIRE_SCOPE_ON_INSERT"));
        assertTrue(tren.contains("AFTER INSERT"));
        assertTrue(tren.contains("THROW 51010"));
        assertFalse(Pattern.compile("(?im)^\\s*UPDATE\\s+(?:DBO\\.)?TIENSUBENH\\b").matcher(kichBan).find(),
                "V10 must preserve legacy rows without inferred scope");
        assertFalse(Pattern.compile("(?im)^\\s*INSERT\\s+INTO\\s+(?:DBO\\.)?TIENSUBENH\\b")
                .matcher(kichBan).find());
        assertTrue(tren.contains("COL_LENGTH('DBO.TIENSUBENH', 'MACOSO') IS NULL"));
        assertTrue(tren.contains("COL_LENGTH('DBO.TIENSUBENH', 'MAKHOA') IS NULL"));
    }

    private static String readScript() throws IOException {
        try (InputStream dauVao = TienSuBenhPhamViDiCuTest.class.getClassLoader()
                .getResourceAsStream(DUONG_DAN_KICH_BAN)) {
            if (dauVao == null) throw new AssertionError("Missing migration script: " + DUONG_DAN_KICH_BAN);
            return new String(dauVao.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
