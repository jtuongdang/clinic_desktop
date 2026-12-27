package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaiKhoanDangNhapGioiHanTanSuatDiCuTest {
    private static final String DUONG_DAN_KICH_BAN = "migrations/V11__Add_Account_Login_Throttle.sql";

    @Test
    void addsDefaultSafeThrottleColumnsWithoutRewritingEmployeeRows() throws IOException {
        String kichBan = readScript();
        String tren = kichBan.toUpperCase();

        assertTrue(tren.contains("LOGINFAILUREWINDOWSTARTEDAT DATETIME2(7) NULL"));
        assertTrue(tren.contains("LOGINFAILURECOUNT INT NOT NULL"));
        assertTrue(tren.contains("DEFAULT (0) WITH VALUES"));
        assertTrue(tren.contains("LOGINLASTFAILUREAT DATETIME2(7) NULL"));
        assertTrue(tren.contains("LOGINDELAYSECONDS INT NOT NULL"));
        assertTrue(tren.contains("LOGINNEXTALLOWEDAT DATETIME2(7) NULL"));
        assertTrue(tren.contains("CK_NHANVIEN_LOGINTHROTTLE_STATE"));
        assertTrue(tren.contains("IN (0, 30, 60, 120, 240, 480, 900)"));
        assertTrue(tren.contains("COL_LENGTH('DBO.NHANVIEN'"));
        assertFalse(Pattern.compile("(?im)^\\s*(?:UPDATE|DELETE)\\s+(?:DBO\\.)?NHANVIEN\\b")
                .matcher(kichBan).find(), "V11 must not rewrite or delete employee data");
        assertFalse(tren.contains("DROP DATABASE"));
        assertFalse(tren.contains("DROP TABLE"));
    }

    private static String readScript() throws IOException {
        try (InputStream dauVao = TaiKhoanDangNhapGioiHanTanSuatDiCuTest.class.getClassLoader()
                .getResourceAsStream(DUONG_DAN_KICH_BAN)) {
            if (dauVao == null) throw new AssertionError("Missing migration script: " + DUONG_DAN_KICH_BAN);
            return new String(dauVao.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
