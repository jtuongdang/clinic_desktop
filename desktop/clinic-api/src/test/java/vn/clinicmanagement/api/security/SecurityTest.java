package vn.clinicmanagement.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SecurityTest {
    @Test
    void passwordHasherCompatibleWithDesktopVerifier() {
        PasswordHasher hasher = new PasswordHasher();
        String hash = hasher.hash("MatKhau123!");
        assertTrue(hash.startsWith("pbkdf2_sha256$"));
        assertTrue(hasher.verify("MatKhau123!", hash));
        assertFalse(hasher.verify("SaiMatKhau", hash));
    }

    @Test
    void tokenServiceIssuesAndVerifiesClaims() {
        TokenService service = new TokenService("test-secret-key", new ObjectMapper());
        String token = service.issue(42, "0912345678");
        var claims = service.verify(token);
        assertTrue(claims.isPresent());
        assertEquals(42, claims.get().patientId());
        assertEquals("0912345678", claims.get().phone());
        assertTrue(service.verify(token + "tampered").isEmpty());
    }
}
