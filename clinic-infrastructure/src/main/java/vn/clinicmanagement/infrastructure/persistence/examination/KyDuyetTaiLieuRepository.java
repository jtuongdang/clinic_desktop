package vn.clinicmanagement.infrastructure.persistence.examination;

import vn.clinicmanagement.infrastructure.persistence.SqlConnection;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.HexFormat;

public final class KyDuyetTaiLieuRepository {
    private KyDuyetTaiLieuRepository() {}

    public record SignatureRecord(
            String status,
            String signerName,
            LocalDateTime signedAt,
            String contentHash,
            String note
    ) {
        public boolean isSignedOrApproved() {
            return "DA_KY".equals(status) || "DA_DUYET".equals(status);
        }

        public boolean isCancelled() {
            return "DA_HUY".equals(status);
        }

        public String displayStatus() {
            return switch (status == null ? "" : status) {
                case "DA_KY" -> "Đã ký (" + signerName + ")";
                case "DA_DUYET" -> "Đã duyệt (" + signerName + ")";
                case "DA_LUU" -> "Đã lưu hồ sơ";
                case "DA_HUY" -> "Đã hủy ký";
                default -> status != null ? status : "Chưa ký !";
            };
        }
    }

    public static String computeContentHash(String docType, String refCode, String contentSummary) {
        String safeDoc = docType == null ? "" : docType.trim();
        String safeRef = refCode == null || refCode.isBlank() ? "UNKNOWN" : refCode.trim();
        String safeContent = contentSummary == null ? "" : contentSummary.trim();
        return sha256(safeDoc + "|" + safeRef + "|" + safeContent);
    }

    public static String recordAction(
            String docType, String refCode, String title, String contentSummary,
            String status, String note, int userId, String userName) {
        return recordActionAndReturn(docType, refCode, title, contentSummary, status, note, userId, userName).signerName();
    }

    public static SignatureRecord recordActionAndReturn(
            String docType, String refCode, String title, String contentSummary,
            String status, String note, int userId, String userName) {
        if (userName == null || userName.isBlank()) userName = "Bác sĩ #" + userId;
        String hash = computeContentHash(docType, refCode, contentSummary);
        LocalDateTime now = LocalDateTime.now();

        String sql = "INSERT INTO dbo.KyDuyetTaiLieu (loaiTaiLieu, maThamChieu, tieuDe, nguoiKyId, tenNguoiKy, ngayKy, maBamNoiDung, trangThai, ghiChu, createdAt, createdBy, isDeleted) "
                + "VALUES (?, ?, ?, ?, ?, SYSDATETIME(), ?, ?, ?, SYSDATETIME(), ?, 0)";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, docType);
            ps.setString(2, refCode == null || refCode.isBlank() ? "UNKNOWN" : refCode);
            ps.setString(3, title);
            ps.setInt(4, userId);
            ps.setString(5, userName);
            ps.setString(6, hash);
            ps.setString(7, status);
            ps.setString(8, note);
            ps.setInt(9, userId);
            ps.executeUpdate();
            return new SignatureRecord(status, userName, now, hash, note);
        } catch (Exception ex) {
            throw new IllegalStateException("Không lưu được trạng thái ký duyệt tài liệu vào CSDL: " + ex.getMessage(), ex);
        }
    }

    public static SignatureRecord latestRecord(String docType, String refCode) {
        if (refCode == null || refCode.isBlank()) return null;
        String sql = "SELECT TOP 1 trangThai, tenNguoiKy, ngayKy, maBamNoiDung, ghiChu FROM dbo.KyDuyetTaiLieu "
                + "WHERE loaiTaiLieu = ? AND maThamChieu = ? AND isDeleted = 0 ORDER BY id DESC";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, docType);
            ps.setString(2, refCode);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Timestamp ts = rs.getTimestamp(3);
                    return new SignatureRecord(
                            rs.getString(1),
                            rs.getString(2),
                            ts != null ? ts.toLocalDateTime() : LocalDateTime.now(),
                            rs.getString(4),
                            rs.getString(5)
                    );
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public static String latestStatus(String docType, String refCode) {
        SignatureRecord rec = latestRecord(docType, refCode);
        return rec != null ? rec.displayStatus() : null;
    }

    private static String sha256(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            return Integer.toHexString(text.hashCode());
        }
    }
}
