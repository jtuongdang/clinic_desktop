package vn.clinicmanagement.web.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

@Component
public class HisAuthFilter extends OncePerRequestFilter {
    public static final String ATTR_PRINCIPAL = "HIS_PRINCIPAL";
    private static final ThreadLocal<HisSessionPrincipal> CURRENT = new ThreadLocal<>();
    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/his/health",
            "/api/his/auth/login",
            "/api/his/auth/select-scope"
    );

    private final HisJwtService jwtService;

    public HisAuthFilter(HisJwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            chain.doFilter(req, res);
            return;
        }
        String path = req.getRequestURI();
        if (!path.startsWith("/api/his/") || PUBLIC_PATHS.contains(path)) {
            chain.doFilter(req, res);
            return;
        }
        String auth = req.getHeader("Authorization");
        String rawToken = null;
        if (auth != null && auth.startsWith("Bearer ")) {
            rawToken = auth.substring(7).trim();
        } else if ("GET".equalsIgnoreCase(req.getMethod())
                && (path.startsWith("/api/his/paraclinical/images/")
                    || path.startsWith("/api/his/paraclinical/imaging/ai/artifacts/"))) {
            String qt = req.getParameter("token");
            if (qt != null && !qt.isBlank()) rawToken = qt.trim();
        }
        if (rawToken == null || rawToken.isBlank()) {
            writeUnauthorized(res, "Vui lòng đăng nhập phiên HIS.");
            return;
        }
        var principalOpt = jwtService.verify(rawToken);
        if (principalOpt.isEmpty()) {
            writeUnauthorized(res, "Phiên đăng nhập không hợp lệ hoặc đã hết hạn.");
            return;
        }
        HisSessionPrincipal principal = principalOpt.get();
        req.setAttribute(ATTR_PRINCIPAL, principal);
        CURRENT.set(principal);
        try {
            chain.doFilter(req, res);
        } finally {
            CURRENT.remove();
        }
    }

    public static HisSessionPrincipal currentPrincipal() {
        return CURRENT.get();
    }

    public static PhanQuyenNguCanh currentContext() {
        HisSessionPrincipal p = CURRENT.get();
        return p == null ? null : p.toPhanQuyenNguCanh();
    }

    public static HisSessionPrincipal requirePrincipal(HttpServletRequest req) {
        Object attr = req.getAttribute(ATTR_PRINCIPAL);
        if (attr instanceof HisSessionPrincipal p) return p;
        throw new IllegalStateException("Thiếu ngữ cảnh phiên HIS đã xác thực.");
    }

    private static void writeUnauthorized(HttpServletResponse res, String msg) throws IOException {
        res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        res.setContentType("application/json; charset=utf-8");
        String body = "{\"code\":\"UNAUTHORIZED\",\"message\":\"" + msg.replace("\"", "'") + "\",\"status\":401}";
        res.getOutputStream().write(body.getBytes(StandardCharsets.UTF_8));
    }
}
