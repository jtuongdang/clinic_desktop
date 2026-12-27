package vn.clinicmanagement.api.security;

import vn.clinicmanagement.application.auth.security.PBKDF2XacMinhMatKhau;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Băm và xác minh mật khẩu tương thích 100% với PBKDF2XacMinhMatKhau của Clinic Desktop.
 * Định dạng: pbkdf2_sha256$iterations$saltBase64$hashBase64
 */
public final class PasswordHasher {
    private static final int ITERATIONS = 120_000;
    private static final int KEY_BITS = 256;
    private static final int SALT_BYTES = 16;

    private final SecureRandom random = new SecureRandom();
    private final PBKDF2XacMinhMatKhau verifier = new PBKDF2XacMinhMatKhau();

    public String hash(String rawPassword) {
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new IllegalArgumentException("Mật khẩu không được để trống.");
        }
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        char[] chars = rawPassword.toCharArray();
        PBEKeySpec spec = new PBEKeySpec(chars, salt, ITERATIONS, KEY_BITS);
        try {
            byte[] derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec)
                    .getEncoded();
            return "pbkdf2_sha256$" + ITERATIONS + "$"
                    + Base64.getEncoder().encodeToString(salt) + "$"
                    + Base64.getEncoder().encodeToString(derived);
        } catch (Exception e) {
            throw new IllegalStateException("Không thể băm mật khẩu.", e);
        } finally {
            spec.clearPassword();
            java.util.Arrays.fill(chars, '\0');
        }
    }

    public boolean verify(String rawPassword, String encodedHash) {
        if (rawPassword == null || encodedHash == null) return false;
        char[] chars = rawPassword.toCharArray();
        try {
            return verifier.xacMinhMatKhau(chars, encodedHash);
        } finally {
            java.util.Arrays.fill(chars, '\0');
        }
    }
}
