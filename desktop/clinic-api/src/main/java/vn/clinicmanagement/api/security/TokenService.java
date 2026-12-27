package vn.clinicmanagement.api.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Tạo và xác thực JWT (HMAC-SHA256) gọn nhẹ cho phiên đăng nhập bệnh nhân.
 */
public final class TokenService {
    private static final long TTL_SECONDS = 7L * 24 * 60 * 60; // 7 ngày
    private static final Base64.Encoder B64_ENC = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64_DEC = Base64.getUrlDecoder();

    private final byte[] secret;
    private final ObjectMapper mapper;

    public TokenService(String secretText, ObjectMapper mapper) {
        String key = (secretText != null && !secretText.isBlank())
                ? secretText.trim()
                : "clinic-can-tho-patient-portal-dev-secret-2026";
        this.secret = key.getBytes(StandardCharsets.UTF_8);
        this.mapper = mapper;
    }

    public record TokenClaims(int patientId, String phone) {}

    public String issue(int patientId, String phone) {
        try {
            String headerJson = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
            long now = Instant.now().getEpochSecond();
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sub", patientId);
            payload.put("phone", phone);
            payload.put("iat", now);
            payload.put("exp", now + TTL_SECONDS);

            String header = B64_ENC.encodeToString(headerJson.getBytes(StandardCharsets.UTF_8));
            String body = B64_ENC.encodeToString(mapper.writeValueAsBytes(payload));
            String signingInput = header + "." + body;
            String sig = B64_ENC.encodeToString(hmacSha256(signingInput));
            return signingInput + "." + sig;
        } catch (Exception e) {
            throw new IllegalStateException("Không thể tạo token đăng nhập.", e);
        }
    }

    public Optional<TokenClaims> verify(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        String[] parts = token.trim().split("\\.");
        if (parts.length != 3) return Optional.empty();
        try {
            String signingInput = parts[0] + "." + parts[1];
            byte[] expectedSig = hmacSha256(signingInput);
            byte[] actualSig = B64_DEC.decode(parts[2]);
            if (!MessageDigest.isEqual(expectedSig, actualSig)) {
                return Optional.empty();
            }
            byte[] payloadBytes = B64_DEC.decode(parts[1]);
            JsonNode node = mapper.readTree(payloadBytes);
            long exp = node.path("exp").asLong(0);
            if (exp <= Instant.now().getEpochSecond()) {
                return Optional.empty();
            }
            int patientId = node.path("sub").asInt(0);
            String phone = node.path("phone").asText("");
            if (patientId <= 0) return Optional.empty();
            return Optional.of(new TokenClaims(patientId, phone));
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    private byte[] hmacSha256(String input) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        return mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
    }
}
