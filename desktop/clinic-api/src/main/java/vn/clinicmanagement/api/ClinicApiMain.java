package vn.clinicmanagement.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import vn.clinicmanagement.api.model.ApiModels.*;
import vn.clinicmanagement.api.security.PasswordHasher;
import vn.clinicmanagement.api.security.TokenService;
import vn.clinicmanagement.api.service.ClinicPortalService;
import vn.clinicmanagement.api.service.ClinicPortalService.ApiException;
import vn.clinicmanagement.api.service.MockVnPayService;
import vn.clinicmanagement.api.service.PatientQrPaymentService;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;

/**
 * Máy chủ REST API cổng bệnh nhân (mặc định http://127.0.0.1:8080).
 * Phục vụ /api/public/* (đặt lịch, tra cứu, hủy lịch) và /api/auth/* (tài khoản bệnh nhân).
 */
public final class ClinicApiMain {
    private final ObjectMapper mapper;
    private final TokenService tokenService;
    private final ClinicPortalService service;
    private final MockVnPayService vnPayService;
    private final PatientQrPaymentService patientPayments;
    private final String corsOrigin;

    public ClinicApiMain(int facilityId, String jwtSecret, String corsOrigin, int port) {
        this.mapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .setSerializationInclusion(JsonInclude.Include.NON_NULL);
        this.tokenService = new TokenService(jwtSecret, mapper);
        this.service = new ClinicPortalService(facilityId, new PasswordHasher(), tokenService);
        this.vnPayService = new MockVnPayService(System.getenv("VNPAY_MOCK_SECRET"), port);
        this.patientPayments = new PatientQrPaymentService(facilityId, port);
        this.corsOrigin = (corsOrigin != null && !corsOrigin.isBlank()) ? corsOrigin.trim() : "*";
    }

    public static void main(String[] args) throws IOException {
        int port = parseEnvInt("API_PORT", 8080);
        int facilityId = parseEnvInt("API_FACILITY_ID", 1);
        String jwtSecret = System.getenv("API_JWT_SECRET");
        if (jwtSecret == null || jwtSecret.trim().length() < 32) {
            throw new IllegalStateException("API_JWT_SECRET must be configured with at least 32 characters.");
        }
        String corsOrigin = System.getenv("API_CORS_ORIGIN");

        ClinicApiMain app = new ClinicApiMain(facilityId, jwtSecret, corsOrigin, port);
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.createContext("/api/", app::handle);
        server.createContext("/pay/", app::handlePayPage);
        server.createContext("/pay/patient/", app::handlePatientPayPage);
        server.setExecutor(Executors.newFixedThreadPool(16));
        server.start();
        System.out.println("Clinic Web API + VNPay-QR Mock listening on http://0.0.0.0:" + port + " (facilityId=" + facilityId + ")");
    }

    private void handle(HttpExchange ex) throws IOException {
        addCorsHeaders(ex);
        String method = ex.getRequestMethod().toUpperCase();
        if ("OPTIONS".equals(method)) {
            ex.sendResponseHeaders(204, -1);
            ex.close();
            return;
        }

        String path = ex.getRequestURI().getPath();
        Map<String, String> query = parseQuery(ex.getRequestURI().getRawQuery());

        try {
            // Health check
            if ("GET".equals(method) && "/api/health".equals(path)) {
                sendJson(ex, 200, Map.of("status", "ok", "service", "clinic-api"));
                return;
            }

            // Public catalog & booking routes
            if ("GET".equals(method) && "/api/public/departments".equals(path)) {
                sendJson(ex, 200, service.getDepartments());
                return;
            }
            if ("GET".equals(method) && "/api/public/doctors".equals(path)) {
                sendJson(ex, 200, service.getDoctors());
                return;
            }
            if ("GET".equals(method) && "/api/public/packages".equals(path)) {
                sendJson(ex, 200, service.getPackages());
                return;
            }
            if ("GET".equals(method) && "/api/public/equipment".equals(path)) {
                sendJson(ex, 200, service.getEquipment());
                return;
            }
            if ("GET".equals(method) && "/api/public/slots".equals(path)) {
                sendJson(ex, 200, service.getSlots(query.get("departmentId"), query.get("doctorId"), query.get("date")));
                return;
            }
            if ("POST".equals(method) && "/api/public/appointments".equals(path)) {
                AppointmentRequest req = readJson(ex, AppointmentRequest.class);
                Integer patientId = resolveOptionalPatientId(ex).orElse(null);
                sendJson(ex, 201, service.bookAppointment(req, patientId));
                return;
            }
            if ("GET".equals(method) && "/api/public/appointments/lookup".equals(path)) {
                if (query.containsKey("page") || query.containsKey("pageSize")) {
                    int page = parseIntOrDefault(query.get("page"), 1);
                    int pageSize = parseIntOrDefault(query.get("pageSize"), 20);
                    sendJson(ex, 200, service.lookupAppointmentsPaged(query.get("code"), query.get("phone"), page, pageSize));
                } else {
                    var paged = service.lookupAppointmentsPaged(query.get("code"), query.get("phone"), 1, 100);
                    ex.getResponseHeaders().set("X-Total-Count", String.valueOf(paged.total()));
                    sendJson(ex, 200, paged.items());
                }
                return;
            }
            if ("PATCH".equals(method) && path.startsWith("/api/public/appointments/") && path.endsWith("/cancel")) {
                String code = path.substring("/api/public/appointments/".length(), path.length() - "/cancel".length());
                CancelRequest req = readJson(ex, CancelRequest.class);
                sendJson(ex, 200, service.cancelAppointment(code, req != null ? req.reason() : null));
                return;
            }

            // Patient account / auth routes
            if ("POST".equals(method) && "/api/auth/register".equals(path)) {
                RegisterRequest req = readJson(ex, RegisterRequest.class);
                sendJson(ex, 201, service.register(req));
                return;
            }
            if ("POST".equals(method) && "/api/auth/login".equals(path)) {
                LoginRequest req = readJson(ex, LoginRequest.class);
                sendJson(ex, 200, service.login(req));
                return;
            }
            if ("GET".equals(method) && "/api/auth/me".equals(path)) {
                int patientId = requirePatientId(ex);
                sendJson(ex, 200, Map.of("patient", service.getProfile(patientId)));
                return;
            }
            if ("PUT".equals(method) && "/api/auth/profile".equals(path)) {
                int patientId = requirePatientId(ex);
                ProfileUpdateRequest req = readJson(ex, ProfileUpdateRequest.class);
                sendJson(ex, 200, Map.of("patient", service.updateProfile(patientId, req)));
                return;
            }
            if ("GET".equals(method) && "/api/auth/appointments".equals(path)) {
                int patientId = requirePatientId(ex);
                if (query.containsKey("page") || query.containsKey("pageSize")) {
                    int page = parseIntOrDefault(query.get("page"), 1);
                    int pageSize = parseIntOrDefault(query.get("pageSize"), 20);
                    sendJson(ex, 200, service.getMyAppointmentsPaged(patientId, page, pageSize));
                } else {
                    var paged = service.getMyAppointmentsPaged(patientId, 1, 100);
                    ex.getResponseHeaders().set("X-Total-Count", String.valueOf(paged.total()));
                    sendJson(ex, 200, paged.items());
                }
                return;
            }
            if ("PATCH".equals(method) && path.startsWith("/api/auth/appointments/") && path.endsWith("/cancel")) {
                int patientId = requirePatientId(ex);
                String code = path.substring("/api/auth/appointments/".length(), path.length() - "/cancel".length());
                CancelRequest req = readJson(ex, CancelRequest.class);
                sendJson(ex, 200, service.cancelMyAppointment(patientId, code, req != null ? req.reason() : null));
                return;
            }

            if ("GET".equals(method) && "/api/auth/visits".equals(path)) {
                int patientId = requirePatientId(ex);
                int page = parseIntOrDefault(query.get("page"), 1);
                int pageSize = parseIntOrDefault(query.get("pageSize"), 20);
                sendJson(ex, 200, service.getMyVisitsPaged(patientId, page, pageSize));
                return;
            }
            if ("GET".equals(method) && path.startsWith("/api/auth/visits/")) {
                int patientId = requirePatientId(ex);
                String idText = path.substring("/api/auth/visits/".length());
                int visitId = parseIntOrDefault(idText, -1);
                if (visitId <= 0) throw new ApiException(404, "NOT_FOUND", "Không tìm thấy lượt khám.");
                sendJson(ex, 200, service.getMyVisitDetail(patientId, visitId));
                return;
            }

            if ("GET".equals(method) && "/api/auth/invoices".equals(path)) {
                int patientId = requirePatientId(ex);
                Integer visit = query.containsKey("visitId") ? parseIntOrDefault(query.get("visitId"), -1) : null;
                ex.getResponseHeaders().set("Cache-Control", "no-store");
                sendJson(ex, 200, patientPayments.invoices(patientId, visit));
                return;
            }
            if ("POST".equals(method) && path.matches("/api/auth/invoices/[0-9]+/qr")) {
                int patientId = requirePatientId(ex);
                int id = parseIntOrDefault(path.split("/")[4], -1);
                ex.getResponseHeaders().set("Cache-Control", "no-store");
                sendJson(ex, 201, patientPayments.create(patientId, id));
                return;
            }
            if (path.matches("/api/auth/qr-payments/[a-f0-9-]{36}") && ("GET".equals(method) || "POST".equals(method))) {
                int patientId = requirePatientId(ex);
                String reference = path.substring("/api/auth/qr-payments/".length());
                ex.getResponseHeaders().set("Cache-Control", "no-store");
                sendJson(ex, 200, "POST".equals(method) ? patientPayments.confirm(reference, patientId, null)
                        : patientPayments.status(patientId, reference));
                return;
            }

            // Mock VNPay-QR payment gateway routes for cashier clients.
            if ("POST".equals(method) && "/api/vnpay-mock/create".equals(path)) {
                MockVnPayService.CreateRequest req = readJson(ex, MockVnPayService.CreateRequest.class);
                sendJson(ex, 201, vnPayService.create(req));
                return;
            }
            if ("GET".equals(method) && path.startsWith("/api/vnpay-mock/status/")) {
                String txnRef = path.substring("/api/vnpay-mock/status/".length());
                sendJson(ex, 200, vnPayService.getStatus(txnRef));
                return;
            }
            if ("POST".equals(method) && path.startsWith("/api/vnpay-mock/confirm/")) {
                String txnRef = path.substring("/api/vnpay-mock/confirm/".length());
                MockVnPayService.ConfirmRequest req = readJson(ex, MockVnPayService.ConfirmRequest.class);
                sendJson(ex, 200, vnPayService.confirm(txnRef, req));
                return;
            }

            sendJson(ex, 404, new ErrorResponse("NOT_FOUND", "Không tìm thấy endpoint: " + path));
        } catch (ApiException e) {
            sendJson(ex, e.status(), new ErrorResponse(e.code(), e.getMessage()));
        } catch (Exception e) {
            System.err.println("[ClinicApiMain] Error on " + method + " " + path + ": " + e.getMessage());
            e.printStackTrace(System.err);
            sendJson(ex, 500, new ErrorResponse("INTERNAL_ERROR", "Lỗi hệ thống máy chủ: " + e.getMessage()));
        } finally {
            ex.close();
        }
    }

    private void handlePayPage(HttpExchange ex) throws IOException {
        try {
            String path = ex.getRequestURI().getPath();
            String txnRef = path.length() > "/pay/".length() ? path.substring("/pay/".length()) : "";
            String html = vnPayService.renderCheckoutHtml(txnRef);
            byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
            ex.getResponseHeaders().set("Cache-Control", "no-store");
            ex.sendResponseHeaders(200, bytes.length);
            try (OutputStream out = ex.getResponseBody()) {
                out.write(bytes);
            }
        } catch (ApiException e) {
            byte[] bytes = ("<h2>" + e.getMessage() + "</h2>").getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
            ex.sendResponseHeaders(e.status(), bytes.length);
            try (OutputStream out = ex.getResponseBody()) {
                out.write(bytes);
            }
        } finally {
            ex.close();
        }
    }

    private void handlePatientPayPage(HttpExchange ex) throws IOException {
        try {
            String reference = ex.getRequestURI().getPath().substring("/pay/patient/".length());
            String proof = parseQuery(ex.getRequestURI().getRawQuery()).get("proof");
            if (!reference.matches("[a-f0-9-]{36}") || proof == null || !proof.matches("[a-f0-9-]{36}")) {
                throw new ApiException(404, "PAYMENT_NOT_FOUND", "Không tìm thấy giao dịch QR.");
            }
            var payment = switch (ex.getRequestMethod()) {
                case "GET" -> patientPayments.checkout(reference, proof);
                case "POST" -> patientPayments.confirm(reference, null, proof);
                default -> throw new ApiException(405, "METHOD_NOT_ALLOWED", "Yêu cầu không được hỗ trợ.");
            };
            String content = switch (payment.status()) {
                case "THANH_CONG" -> "<h1>Thanh toán mô phỏng thành công</h1><p>Phiếu thu đã được ghi nhận vào hóa đơn viện phí.</p>";
                case "CHO_THANH_TOAN" -> """
                        <h1>Thanh toán viện phí</h1><p class="amount">%s ₫</p>
                        <p>Mã có hiệu lực trong 15 phút kể từ lúc tạo.</p>
                        <form method="post"><button type="submit">Xác nhận thanh toán mô phỏng</button></form>
                        """.formatted(NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).format(payment.amount()));
                default -> "<h1>Mã QR đã hết hiệu lực</h1><p>Mở lại hóa đơn để tạo mã mới.</p>";
            };
            sendPatientCheckout(ex, 200, content);
        } catch (ApiException e) {
            String message = e.status() == 409 ? "Hóa đơn đã thay đổi. Mở hóa đơn để kiểm tra lại số tiền."
                    : e.status() == 404 ? "Không tìm thấy giao dịch QR." : "Không thể xử lý giao dịch QR lúc này.";
            sendPatientCheckout(ex, e.status(), "<h1>Không thể thanh toán</h1><p>" + message + "</p>");
        } catch (java.sql.SQLException e) {
            sendPatientCheckout(ex, 503, "<h1>Không thể kết nối dịch vụ thanh toán</h1><p>Vui lòng thử lại sau.</p>");
        } finally {
            ex.close();
        }
    }

    private void sendPatientCheckout(HttpExchange ex, int status, String content) throws IOException {
        byte[] bytes = """
                <!doctype html>
                <html lang="vi"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
                <title>VNPay-QR mô phỏng</title><style>
                *{box-sizing:border-box}body{margin:0;padding:20px;min-height:100dvh;display:grid;place-items:center;
                background:#eef6fb;color:#13324a;font:16px system-ui}main{width:min(100%%,430px);padding:28px;
                border:1px solid #cfdfec;border-radius:18px;background:#fff}h1{font-size:1.5rem}p{line-height:1.5}
                .simulation{color:#115682;font-weight:700}.amount{font-size:2rem;font-weight:750;color:#075e8c}
                button{width:100%%;padding:13px;border:0;border-radius:10px;background:#075e8c;color:#fff;font:inherit;
                font-weight:700;cursor:pointer}</style></head><body><main>
                <div class="simulation">VNPay-QR · Mô phỏng</div>%s<p>Giao dịch thử nghiệm, không chuyển tiền thật.</p>
                </main></body></html>
                """.formatted(content).getBytes(StandardCharsets.UTF_8);
        var headers = ex.getResponseHeaders();
        headers.set("Content-Type", "text/html; charset=utf-8");
        headers.set("Cache-Control", "no-store");
        headers.set("Referrer-Policy", "no-referrer");
        headers.set("Content-Security-Policy", "default-src 'none'; style-src 'unsafe-inline'; form-action 'self'; frame-ancestors 'none'");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    private Optional<Integer> resolveOptionalPatientId(HttpExchange ex) {
        String auth = ex.getRequestHeaders().getFirst("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) return Optional.empty();
        return tokenService.verify(auth.substring(7)).map(TokenService.TokenClaims::patientId);
    }

    private int requirePatientId(HttpExchange ex) {
        return resolveOptionalPatientId(ex)
                .orElseThrow(() -> new ApiException(401, "UNAUTHORIZED", "Phiên đăng nhập không hợp lệ hoặc đã hết hạn."));
    }

    private <T> T readJson(HttpExchange ex, Class<T> type) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            byte[] bytes = in.readAllBytes();
            if (bytes.length == 0) return null;
            return mapper.readValue(bytes, type);
        } catch (Exception e) {
            throw new ApiException(400, "INVALID_JSON", "Dữ liệu JSON gửi lên không hợp lệ.");
        }
    }

    private void sendJson(HttpExchange ex, int status, Object payload) throws IOException {
        byte[] bytes = mapper.writeValueAsBytes(payload);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    private void addCorsHeaders(HttpExchange ex) {
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", corsOrigin);
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PATCH, DELETE, OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }

    private static int parseIntOrDefault(String raw, int fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> map = new HashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) return map;
        for (String pair : rawQuery.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                String k = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    private static int parseEnvInt(String name, int fallback) {
        String val = System.getenv(name);
        if (val == null || val.isBlank()) return fallback;
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
