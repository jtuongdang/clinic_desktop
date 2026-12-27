package vn.clinicmanagement.web.paraclinical;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.clinicmanagement.web.common.ApiException;

import java.io.ByteArrayOutputStream;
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

@Component
public class CxrAiClient {

    private final String baseUrl;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public CxrAiClient(
            @Value("${clinic.cxr-ai.url:http://127.0.0.1:8000}") String baseUrl,
            ObjectMapper objectMapper) {
        String trimmed = baseUrl == null ? "http://127.0.0.1:8000" : baseUrl.trim();
        this.baseUrl = trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public Map<String, Object> checkHealth() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/health"))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                return Map.of(
                        "online", false,
                        "unetModelLoaded", false,
                        "yoloModelLoaded", false,
                        "device", "",
                        "error", "HTTP " + response.statusCode()
                );
            }
            JsonNode node = objectMapper.readTree(response.body());
            boolean unet = node.path("unet_model_loaded").asBoolean(false);
            boolean yolo = node.path("yolo_model_loaded").asBoolean(false);
            String device = node.path("device").asText("");
            return Map.of(
                    "online", "online".equalsIgnoreCase(node.path("status").asText()),
                    "unetModelLoaded", unet,
                    "yoloModelLoaded", yolo,
                    "device", device
            );
        } catch (Exception e) {
            return Map.of(
                    "online", false,
                    "unetModelLoaded", false,
                    "yoloModelLoaded", false,
                    "device", "",
                    "error", e.getMessage() == null ? "Không kết nối được dịch vụ AI CXR." : e.getMessage()
            );
        }
    }

    public Map<String, Object> analyze(int orderId, String sourceFilename, byte[] imageBytes, Path artifactDir)
            throws IOException {
        Files.createDirectories(artifactDir);
        String boundary = "----ClinicCxrAi" + UUID.randomUUID().toString().replace("-", "");
        String safeName = (sourceFilename == null || sourceFilename.isBlank()) ? "cxr.png" : Path.of(sourceFilename).getFileName().toString();
        byte[] multipartBody = buildMultipartBody(boundary, "file", safeName, guessContentType(safeName), imageBytes);

        HttpResponse<String> response;
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/predict/upload"))
                    .timeout(Duration.ofSeconds(120))
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(multipartBody))
                    .build();
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(504, "AI_INTERRUPTED", "Yêu cầu phân tích AI bị gián đoạn.");
        } catch (IOException e) {
            throw new ApiException(503, "AI_SERVICE_UNAVAILABLE",
                    "Không kết nối được dịch vụ AI X-quang (" + baseUrl + "). Vui lòng khởi chạy ./run-ai-cxr.sh.");
        }

        if (response.statusCode() != 200) {
            throw new ApiException(502, "AI_SERVICE_ERROR",
                    "Dịch vụ AI trả lỗi HTTP " + response.statusCode() + ": " + truncate(response.body(), 240));
        }

        JsonNode root = objectMapper.readTree(response.body());
        String examId = root.path("exam_id").asText("EXAM");
        JsonNode artifactsNode = root.path("artifacts");

        Map<String, String> cachedArtifacts = new LinkedHashMap<>();
        cachedArtifacts.put("rawUrl", fetchArtifact(orderId, examId, "raw", artifactsNode.path("raw_url").asText(""), artifactDir));
        cachedArtifacts.put("compositeUrl", fetchArtifact(orderId, examId, "composite", artifactsNode.path("composite_url").asText(""), artifactDir));
        cachedArtifacts.put("segUrl", fetchArtifact(orderId, examId, "seg", artifactsNode.path("seg_url").asText(""), artifactDir));
        cachedArtifacts.put("detUrl", fetchArtifact(orderId, examId, "det", artifactsNode.path("det_url").asText(""), artifactDir));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("examId", examId);
        result.put("sourceFilename", safeName);
        result.put("dimensions", root.path("dimensions").asText(""));
        result.put("latency", objectMapper.convertValue(root.path("latency"), Map.class));
        result.put("triageAlert", objectMapper.convertValue(root.path("triage_alert"), Map.class));
        result.put("biomarkers", objectMapper.convertValue(root.path("biomarkers"), Map.class));
        result.put("findings", objectMapper.convertValue(root.path("findings"), Map.class));
        result.put("artifacts", cachedArtifacts);
        result.put("draftKetQua", formatDraftFindings(root));
        result.put("draftKetLuan", formatDraftConclusion(root));
        result.put("disclaimer", "Kết quả AI chỉ mang tính hỗ trợ tham khảo đo đạc, không thay thế chẩn đoán và quyết định lâm sàng của bác sĩ.");
        return result;
    }

    private String fetchArtifact(int orderId, String examId, String tag, String remotePath, Path artifactDir) {
        if (remotePath == null || remotePath.isBlank()) return "";
        String url = remotePath.startsWith("http://") || remotePath.startsWith("https://")
                ? remotePath
                : baseUrl + (remotePath.startsWith("/") ? remotePath : "/" + remotePath);
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(30))
                    .GET()
                    .build();
            HttpResponse<byte[]> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofByteArray());
            if (resp.statusCode() != 200 || resp.body().length == 0) return "";

            String safeExam = examId.replaceAll("[^a-zA-Z0-9_-]", "_");
            String localName = "order_" + orderId + "_" + safeExam + "_" + tag + ".png";
            Path target = artifactDir.resolve(localName).normalize();
            if (!target.startsWith(artifactDir.normalize())) return "";
            Path tmp = artifactDir.resolve(localName + ".tmp").normalize();
            Files.write(tmp, resp.body());
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            return "/api/his/paraclinical/imaging/ai/artifacts/" + localName;
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            return "";
        }
    }

    private static String formatDraftFindings(JsonNode root) {
        StringBuilder sb = new StringBuilder();
        sb.append("[Hỗ trợ AI X-quang ngực - PneumoAI (U-Net++ & YOLOv11m)]\n");

        JsonNode ptx = root.path("findings").path("pneumothorax_segmentation");
        boolean ptxDetected = ptx.path("detected").asBoolean(false);
        double collapsePct = ptx.path("collapse_percentage").asDouble(0.0);
        int ptxPixels = ptx.path("ptx_pixels").asInt(0);
        if (ptxDetected) {
            sb.append(String.format(Locale.US,
                    "- Màng phổi (U-Net++): Ghi nhận vùng nghi tràn khí màng phổi (diện tích %d px, ước tính xẹp phổi %.1f%%).\n",
                    ptxPixels, collapsePct));
        } else {
            sb.append("- Màng phổi (U-Net++): Không ghi nhận vùng tràn khí màng phổi trên phân đoạn AI.\n");
        }

        JsonNode ctr = root.path("biomarkers").path("cardiothoracic_ratio").path("ctr_value");
        if (!ctr.isMissingNode() && !ctr.isNull()) {
            sb.append(String.format(Locale.US,
                    "- Chỉ số tim - ngực ước tính (CTR): %.3f.\n", ctr.asDouble()));
        } else {
            sb.append("- Chỉ số tim - ngực ước tính (CTR): Chưa ghi nhận khung bao bóng tim bất thường để tính CTR.\n");
        }

        JsonNode lesions = root.path("findings").path("localized_lesions");
        if (lesions.isArray() && !lesions.isEmpty()) {
            sb.append("- Định vị tổn thương (YOLOv11m):\n");
            for (JsonNode d : lesions) {
                String cls = translateClass(d.path("class_name").asText(""));
                double conf = d.path("confidence").asDouble(0.0) * 100.0;
                String zone = translateZone(d.path("lung_zone").asText(""));
                sb.append(String.format(Locale.US, "  + %s (%s, độ tin cậy AI %.1f%%)\n", cls, zone, conf));
            }
        } else {
            sb.append("- Định vị tổn thương (YOLOv11m): Không phát hiện vùng bất thường vượt ngưỡng 25%.\n");
        }

        sb.append("(Lưu ý: Bác sĩ cần đối chiếu phim gốc và lâm sàng trước khi ký trả kết quả.)");
        return sb.toString();
    }

    private static String formatDraftConclusion(JsonNode root) {
        JsonNode ptx = root.path("findings").path("pneumothorax_segmentation");
        boolean ptxDetected = ptx.path("detected").asBoolean(false);
        double collapsePct = ptx.path("collapse_percentage").asDouble(0.0);
        JsonNode lesions = root.path("findings").path("localized_lesions");

        List<String> parts = new ArrayList<>();
        if (ptxDetected) {
            parts.add(String.format(Locale.US, "nghi tràn khí màng phổi (ước tính xẹp phổi %.1f%%)", collapsePct));
        }
        if (lesions.isArray() && !lesions.isEmpty()) {
            Set<String> classes = new LinkedHashSet<>();
            for (JsonNode d : lesions) {
                classes.add(translateClass(d.path("class_name").asText("")));
            }
            parts.addAll(classes);
        }

        if (parts.isEmpty()) {
            return "AI chưa ghi nhận bất thường rõ trên phim X-quang ngực — chờ bác sĩ đọc và kết luận.";
        }
        return "AI gợi ý cần rà soát: " + String.join(", ", parts) + " — đề nghị bác sĩ đối chiếu phim gốc và lâm sàng.";
    }

    private static String translateClass(String raw) {
        return switch (raw) {
            case "Cardiomegaly" -> "Bóng tim to";
            case "Aortic enlargement" -> "Quai động mạch chủ giãn/vồng";
            case "Pleural pathology" -> "Bệnh lý màng phổi";
            case "Parenchymal opacity" -> "Đám mờ nhu mô phổi";
            default -> raw.isBlank() ? "Tổn thương chưa phân loại" : raw;
        };
    }

    private static String translateZone(String raw) {
        return switch (raw) {
            case "Apical / Upper Zone" -> "vùng đỉnh/trên";
            case "Mid Lung Zone" -> "vùng giữa phổi";
            case "Basal / Lower Zone" -> "vùng đáy/dưới";
            default -> raw.isBlank() ? "chưa xác định vùng" : raw;
        };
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

    private static String guessContentType(String filename) {
        String lower = filename.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".webp")) return "image/webp";
        return "image/png";
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }
}
