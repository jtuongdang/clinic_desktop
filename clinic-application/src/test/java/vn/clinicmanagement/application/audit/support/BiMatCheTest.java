package vn.clinicmanagement.application.audit.support;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("SecretMasker Tests (AUD-01 Secret Masking)")
class BiMatCheTest {

    @Test
    @DisplayName("Che giấu mật khẩu trong chuỗi JSON")
    void shouldMaskPasswordInJson() {
        String json = "{\"username\": \"admin\", \"password\": \"SecretPassword123!\", \"email\": \"admin@clinic.vn\"}";
        String daChe = BiMatChe.mask(json);

        assertFalse(daChe.contains("SecretPassword123!"));
        assertTrue(daChe.contains("\"password\": \"******\""));
        assertTrue(daChe.contains("\"username\": \"admin\""));
        assertTrue(daChe.contains("\"email\": \"admin@clinic.vn\""));
    }

    @Test
    @DisplayName("Che giấu passwordHash và matKhau")
    void shouldMaskPasswordHashAndMatKhau() {
        String json = "{\"user\": \"tiennv\", \"passwordHash\": \"$2a$10$abcdef123456789\", \"matKhau\": \"P@ssw0rd\"}";
        String daChe = BiMatChe.mask(json);

        assertFalse(daChe.contains("$2a$10$abcdef123456789"));
        assertFalse(daChe.contains("P@ssw0rd"));
        assertTrue(daChe.contains("\"passwordHash\": \"******\""));
        assertTrue(daChe.contains("\"matKhau\": \"******\""));
    }

    @Test
    @DisplayName("Che giấu token, accessToken và refreshToken")
    void shouldMaskTokens() {
        String json = "{\"token\": \"jwt.header.payload\", \"refreshToken\": \"rt_12345678\", \"accessToken\": \"at_abcdef\"}";
        String daChe = BiMatChe.mask(json);

        assertFalse(daChe.contains("jwt.header.payload"));
        assertFalse(daChe.contains("rt_12345678"));
        assertFalse(daChe.contains("at_abcdef"));
        assertTrue(daChe.contains("\"token\": \"******\""));
        assertTrue(daChe.contains("\"refreshToken\": \"******\""));
        assertTrue(daChe.contains("\"accessToken\": \"******\""));
    }

    @Test
    @DisplayName("Che giấu apiKey, secretKey và chuoiBiMat")
    void shouldMaskApiKeysAndSecrets() {
        String vanBan = "Cau hinh cong BHYT: apiKey=VN_BHYT_KEY_999, secretKey=sec_8888_secret, chuoiBiMat=top_secret_code";
        String daChe = BiMatChe.mask(vanBan);

        assertFalse(daChe.contains("VN_BHYT_KEY_999"));
        assertFalse(daChe.contains("sec_8888_secret"));
        assertFalse(daChe.contains("top_secret_code"));
        assertTrue(daChe.contains("apiKey=******"));
        assertTrue(daChe.contains("secretKey=******"));
        assertTrue(daChe.contains("chuoiBiMat=******"));
    }

    @Test
    @DisplayName("Che giấu Bearer Token trong header hoặc log message")
    void shouldMaskBearerTokens() {
        String vanBan = "Outgoing request with header Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.e30.t-ID";
        String daChe = BiMatChe.mask(vanBan);

        assertFalse(daChe.contains("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.e30.t-ID"));
        assertTrue(daChe.contains("Bearer ******"));
    }

    @Test
    @DisplayName("Bảo toàn nội dung bình thường không có thông tin nhạy cảm")
    void shouldPreserveNonSensitiveContent() {
        String vanBanBinhThuong = "User admin updated room PK-01 status to ACTIVE at 2026-11-07 10:00:00";
        String daChe = BiMatChe.mask(vanBanBinhThuong);

        assertEquals(vanBanBinhThuong, daChe);
    }

    @Test
    @DisplayName("Xử lý chuỗi rỗng hoặc null an toàn")
    void shouldHandleNullOrEmptyInputGracefully() {
        assertNull(BiMatChe.mask(null));
        assertEquals("", BiMatChe.mask(""));
        assertEquals("   ", BiMatChe.mask("   "));
    }
}
