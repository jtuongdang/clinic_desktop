package vn.clinicmanagement.desktop.modules.paraclinical.support;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.*;

/**
 * Client gọi dịch vụ AI X-quang ngực nội bộ (PneumoAI FastAPI: U-Net++ & YOLOv11m)
 * dành cho ứng dụng Java Swing desktop — không cần thêm dependency JSON ngoài.
 */
public final class CxrAiDesktopClient {

    public record Lesion(String className, String lungZone, double confidence) {
        public String classNameVi() {
            return switch (className) {
                case "Cardiomegaly" -> "Bóng tim to";
                case "Aortic enlargement" -> "Quai động mạch chủ giãn/vồng";
                case "Pleural pathology" -> "Bệnh lý màng phổi";
                case "Parenchymal opacity" -> "Đám mờ nhu mô phổi";
                default -> (className == null || className.isBlank()) ? "Tổn thương chưa phân loại" : className;
            };
        }

        public String lungZoneVi() {
            return switch (lungZone) {
                case "Apical / Upper Zone" -> "vùng đỉnh/trên";
                case "Mid Lung Zone" -> "vùng giữa phổi";
                case "Basal / Lower Zone" -> "vùng đáy/dưới";
                default -> (lungZone == null || lungZone.isBlank()) ? "chưa xác định vùng" : lungZone;
            };
        }
    }

    public record AnalysisResult(
            String examId,
            String sourceFilename,
            String dimensions,
            double totalMs,
            Double ctrValue,
            boolean ptxDetected,
            double collapsePercent,
            int ptxPixels,
            List<Lesion> lesions,
            BufferedImage rawImage,
            BufferedImage compositeImage,
            BufferedImage segImage,
            BufferedImage detImage,
            String summaryText,
            String draftConclusion
    ) {
        public AnalysisResult(
                String examId, String sourceFilename, String dimensions, double totalMs,
                Double ctrValue, boolean ptxDetected, double collapsePercent, int ptxPixels,
                List<Lesion> lesions, BufferedImage rawImage, BufferedImage compositeImage,
                BufferedImage segImage, BufferedImage detImage, String summaryText) {
            this(examId, sourceFilename, dimensions, totalMs, ctrValue, ptxDetected, collapsePercent,
                    ptxPixels, lesions, rawImage, compositeImage, segImage, detImage, summaryText, "");
        }
    }

    private static final String DEFAULT_BASE_URL = "http://127.0.0.1:8000";
    private static final Path ARTIFACT_DIR = Path.of(System.getProperty("user.dir"), "uploads", "cdha", "ai");

    private final String baseUrl;
    private final HttpClient httpClient;

    public CxrAiDesktopClient() {
        String env = System.getenv("CLINIC_CXR_AI_URL");
        String prop = System.getProperty("clinic.cxr-ai.url");
        String chosen = (prop != null && !prop.isBlank()) ? prop : ((env != null && !env.isBlank()) ? env : DEFAULT_BASE_URL);
        chosen = chosen.trim();
        this.baseUrl = chosen.endsWith("/") ? chosen.substring(0, chosen.length() - 1) : chosen;
        this.httpClient = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(5)).build();
    }

    public String baseUrl() {
        return baseUrl;
    }

    public AnalysisResult analyzeFile(int orderId, File imageFile) throws IOException, InterruptedException {
        if (imageFile == null || !imageFile.exists()) {
            throw new IOException("Không tìm thấy tệp ảnh để phân tích AI.");
        }
        Files.createDirectories(ARTIFACT_DIR);

        byte[] imageBytes = Files.readAllBytes(imageFile.toPath());
        String boundary = "----DesktopCxrAi" + UUID.randomUUID().toString().replace("-", "");
        byte[] body = buildMultipartBody(boundary, "file", imageFile.getName(), guessContentType(imageFile.getName()), imageBytes);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/predict/upload"))
                .timeout(Duration.ofSeconds(120))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                .build();

        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IOException("Không kết nối được dịch vụ AI X-quang tại " + baseUrl + ". Hãy chạy ./run-ai-cxr.sh trước.", e);
        }

        if (response.statusCode() != 200) {
            throw new IOException("Dịch vụ AI trả lỗi HTTP " + response.statusCode() + ": " + truncate(response.body(), 240));
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> root = (Map<String, Object>) JsonParser.parse(response.body());
        String examId = asString(root.get("exam_id"), "EXAM");
        String dimensions = asString(root.get("dimensions"), "");
        Map<String, Object> latency = asMap(root.get("latency"));
        double totalMs = asDouble(latency.get("total_ms"), 0.0);

        Map<String, Object> biomarkers = asMap(root.get("biomarkers"));
        Map<String, Object> ctrMap = asMap(biomarkers.get("cardiothoracic_ratio"));
        Double ctrValue = ctrMap.get("ctr_value") instanceof Number n ? n.doubleValue() : null;

        Map<String, Object> findings = asMap(root.get("findings"));
        Map<String, Object> ptxMap = asMap(findings.get("pneumothorax_segmentation"));
        boolean ptxDetected = Boolean.TRUE.equals(ptxMap.get("detected"));
        double collapsePct = asDouble(ptxMap.get("collapse_percentage"), 0.0);
        int ptxPixels = (int) Math.round(asDouble(ptxMap.get("ptx_pixels"), 0.0));

        List<Lesion> lesions = new ArrayList<>();
        Object rawLesions = findings.get("localized_lesions");
        if (rawLesions instanceof List<?> list) {
            for (Object item : list) {
                Map<String, Object> m = asMap(item);
                lesions.add(new Lesion(
                        asString(m.get("class_name"), ""),
                        asString(m.get("lung_zone"), ""),
                        asDouble(m.get("confidence"), 0.0)
                ));
            }
        }

        Map<String, Object> artifacts = asMap(root.get("artifacts"));
        BufferedImage rawImg = fetchAndCacheImage(orderId, examId, "raw", asString(artifacts.get("raw_url"), ""));
        BufferedImage compImg = fetchAndCacheImage(orderId, examId, "composite", asString(artifacts.get("composite_url"), ""));
        BufferedImage segImg = fetchAndCacheImage(orderId, examId, "seg", asString(artifacts.get("seg_url"), ""));
        BufferedImage detImg = fetchAndCacheImage(orderId, examId, "det", asString(artifacts.get("det_url"), ""));

        String summary = formatSummary(ptxDetected, ptxPixels, collapsePct, ctrValue, lesions);
        String conclusion = formatConclusion(ptxDetected, collapsePct, lesions);
        return new AnalysisResult(
                examId, imageFile.getName(), dimensions, totalMs,
                ctrValue, ptxDetected, collapsePct, ptxPixels,
                lesions, rawImg, compImg, segImg, detImg, summary, conclusion
        );
    }

    private BufferedImage fetchAndCacheImage(int orderId, String examId, String tag, String remotePath) {
        if (remotePath == null || remotePath.isBlank()) return null;
        String url = remotePath.startsWith("http://") || remotePath.startsWith("https://")
                ? remotePath
                : baseUrl + (remotePath.startsWith("/") ? remotePath : "/" + remotePath);
        try {
            HttpRequest req = HttpRequest.newBuilder().uri(URI.create(url)).timeout(Duration.ofSeconds(30)).GET().build();
            HttpResponse<byte[]> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofByteArray());
            if (resp.statusCode() != 200 || resp.body().length == 0) return null;

            String safeExam = examId.replaceAll("[^a-zA-Z0-9_-]", "_");
            String localName = "order_" + orderId + "_" + safeExam + "_" + tag + ".png";
            Path target = ARTIFACT_DIR.resolve(localName).normalize();
            if (target.startsWith(ARTIFACT_DIR.normalize())) {
                Path tmp = ARTIFACT_DIR.resolve(localName + ".tmp").normalize();
                Files.write(tmp, resp.body());
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return ImageIO.read(new ByteArrayInputStream(resp.body()));
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            return null;
        }
    }

    private static String formatSummary(boolean ptxDetected, int ptxPixels, double collapsePct, Double ctrValue, List<Lesion> lesions) {
        StringBuilder sb = new StringBuilder();
        sb.append("[Hỗ trợ AI X-quang ngực - PneumoAI (U-Net++ & YOLOv11m)]\n");
        if (ptxDetected) {
            sb.append(String.format(Locale.US,
                    "- Màng phổi (U-Net++): Ghi nhận vùng nghi tràn khí màng phổi (%d px, ước tính xẹp phổi %.1f%%).\n",
                    ptxPixels, collapsePct));
        } else {
            sb.append("- Màng phổi (U-Net++): Không ghi nhận vùng tràn khí màng phổi trên phân đoạn AI.\n");
        }
        if (ctrValue != null) {
            sb.append(String.format(Locale.US, "- Chỉ số tim - ngực ước tính (CTR): %.3f.\n", ctrValue));
        } else {
            sb.append("- Chỉ số tim - ngực ước tính (CTR): Chưa ghi nhận khung bao bóng tim bất thường để tính CTR.\n");
        }
        if (lesions.isEmpty()) {
            sb.append("- Định vị tổn thương (YOLOv11m): Không phát hiện vùng bất thường vượt ngưỡng 25%.\n");
        } else {
            sb.append("- Định vị tổn thương (YOLOv11m):\n");
            for (Lesion l : lesions) {
                sb.append(String.format(Locale.US, "  + %s (%s, độ tin cậy AI %.1f%%)\n",
                        l.classNameVi(), l.lungZoneVi(), l.confidence() * 100.0));
            }
        }
        sb.append("(Lưu ý: Bác sĩ cần đối chiếu phim gốc và lâm sàng trước khi ký trả kết quả.)");
        return sb.toString();
    }

    private static String formatConclusion(boolean ptxDetected, double collapsePct, List<Lesion> lesions) {
        List<String> parts = new ArrayList<>();
        if (ptxDetected) {
            parts.add(String.format(Locale.US, "nghi tràn khí màng phổi (ước tính xẹp phổi %.1f%%)", collapsePct));
        }
        Set<String> classes = new LinkedHashSet<>();
        for (Lesion l : lesions) {
            classes.add(l.classNameVi());
        }
        parts.addAll(classes);
        if (parts.isEmpty()) {
            return "AI chưa ghi nhận bất thường rõ trên phim X-quang ngực — chờ bác sĩ đọc và kết luận.";
        }
        return "AI gợi ý cần rà soát: " + String.join(", ", parts) + " — đề nghị bác sĩ đối chiếu phim gốc và lâm sàng.";
    }

    private static byte[] buildMultipartBody(String boundary, String fieldName, String filename, String contentType, byte[] data)
            throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String crlf = "\r\n";
        out.write(("--" + boundary + crlf).getBytes(StandardCharsets.UTF_8));
        out.write(("Content-Disposition: form-data; name=\"" + fieldName + "\"; filename=\"" + filename.replace("\"", "_") + "\"" + crlf)
                .getBytes(StandardCharsets.UTF_8));
        out.write(("Content-Type: " + contentType + crlf + crlf).getBytes(StandardCharsets.UTF_8));
        out.write(data);
        out.write((crlf + "--" + boundary + "--" + crlf).getBytes(StandardCharsets.UTF_8));
        return out.toByteArray();
    }

    private static String guessContentType(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".webp")) return "image/webp";
        return "image/png";
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object obj) {
        return obj instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    private static String asString(Object obj, String fallback) {
        return obj == null ? fallback : String.valueOf(obj);
    }

    private static double asDouble(Object obj, double fallback) {
        if (obj instanceof Number n) return n.doubleValue();
        try { return obj == null ? fallback : Double.parseDouble(String.valueOf(obj)); } catch (Exception e) { return fallback; }
    }

    /** Parser JSON gọn nhẹ chuẩn RFC 8259 cho phản hồi của FastAPI. */
    private static final class JsonParser {
        private final String s;
        private int pos;

        private JsonParser(String s) { this.s = s == null ? "" : s; }

        static Object parse(String json) { return new JsonParser(json).readValue(); }

        private void skipWs() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) pos++;
        }

        private Object readValue() {
            skipWs();
            if (pos >= s.length()) return null;
            char c = s.charAt(pos);
            return switch (c) {
                case '{' -> readObject();
                case '[' -> readArray();
                case '"' -> readString();
                case 't' -> { pos += 4; yield Boolean.TRUE; }
                case 'f' -> { pos += 5; yield Boolean.FALSE; }
                case 'n' -> { pos += 4; yield null; }
                default -> readNumber();
            };
        }

        private Map<String, Object> readObject() {
            Map<String, Object> map = new LinkedHashMap<>();
            pos++; // '{'
            skipWs();
            if (pos < s.length() && s.charAt(pos) == '}') { pos++; return map; }
            while (pos < s.length()) {
                skipWs();
                String key = readString();
                skipWs();
                if (pos < s.length() && s.charAt(pos) == ':') pos++;
                Object val = readValue();
                map.put(key, val);
                skipWs();
                if (pos < s.length() && s.charAt(pos) == ',') { pos++; continue; }
                if (pos < s.length() && s.charAt(pos) == '}') { pos++; break; }
                break;
            }
            return map;
        }

        private List<Object> readArray() {
            List<Object> list = new ArrayList<>();
            pos++; // '['
            skipWs();
            if (pos < s.length() && s.charAt(pos) == ']') { pos++; return list; }
            while (pos < s.length()) {
                list.add(readValue());
                skipWs();
                if (pos < s.length() && s.charAt(pos) == ',') { pos++; continue; }
                if (pos < s.length() && s.charAt(pos) == ']') { pos++; break; }
                break;
            }
            return list;
        }

        private String readString() {
            StringBuilder sb = new StringBuilder();
            if (pos < s.length() && s.charAt(pos) == '"') pos++;
            while (pos < s.length()) {
                char c = s.charAt(pos++);
                if (c == '"') break;
                if (c == '\\' && pos < s.length()) {
                    char esc = s.charAt(pos++);
                    switch (esc) {
                        case '"', '\\', '/' -> sb.append(esc);
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            if (pos + 4 <= s.length()) {
                                sb.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16));
                                pos += 4;
                            }
                        }
                        default -> sb.append(esc);
                    }
                } else {
                    sb.append(c);
                }
            }
            return sb.toString();
        }

        private Number readNumber() {
            int start = pos;
            while (pos < s.length() && "-+0123456789.eE".indexOf(s.charAt(pos)) >= 0) pos++;
            String tok = s.substring(start, pos);
            if (tok.isEmpty()) return 0;
            try {
                if (tok.contains(".") || tok.contains("e") || tok.contains("E")) return Double.parseDouble(tok);
                return Long.parseLong(tok);
            } catch (NumberFormatException e) {
                return Double.NaN;
            }
        }
    }
}
