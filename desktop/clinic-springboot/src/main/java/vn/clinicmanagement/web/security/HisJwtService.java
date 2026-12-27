package vn.clinicmanagement.web.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

@Service
public class HisJwtService {
    private static final String HEADER_B64 = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
    private static final long TTL_SECONDS = 12 * 3600L;

    private final byte[] secretBytes;
    private final ObjectMapper mapper;

    public HisJwtService(@Value("${clinic.jwt.secret}") String secret, ObjectMapper mapper) {
        if (secret == null || secret.trim().length() < 32) {
            throw new IllegalArgumentException("CLINIC_HIS_JWT_SECRET phải được cấu hình riêng và có ít nhất 32 ký tự.");
        }
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.mapper = mapper;
    }

    public String issue(HisSessionPrincipal principal) {
        try {
            long exp = Instant.now().getEpochSecond() + TTL_SECONDS;
            HisSessionPrincipal withExp = new HisSessionPrincipal(
                    principal.userId(), principal.username(), principal.fullName(),
                    principal.roleId(), principal.roleCode(), principal.roleName(),
                    principal.facilityId(), principal.facilityName(),
                    principal.departmentId(), principal.departmentName(),
                    principal.sessionId(), exp);
            String payloadB64 = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mapper.writeValueAsBytes(withExp));
            String signingInput = HEADER_B64 + "." + payloadB64;
            String sigB64 = sign(signingInput);
            return signingInput + "." + sigB64;
        } catch (Exception ex) {
            throw new IllegalStateException("Không thể tạo JWT phiên HIS.", ex);
        }
    }

    public Optional<HisSessionPrincipal> verify(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        String[] parts = token.split("\\.");
        if (parts.length != 3) return Optional.empty();
        try {
            String expectedSig = sign(parts[0] + "." + parts[1]);
            if (!MessageDigest.isEqual(
                    expectedSig.getBytes(StandardCharsets.UTF_8),
                    parts[2].getBytes(StandardCharsets.UTF_8))) {
                return Optional.empty();
            }
            byte[] decoded = Base64.getUrlDecoder().decode(parts[1]);
            HisSessionPrincipal principal = mapper.readValue(decoded, HisSessionPrincipal.class);
            if (principal.exp() < Instant.now().getEpochSecond()) {
                return Optional.empty();
            }
            return Optional.of(principal);
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    private String sign(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }
}
