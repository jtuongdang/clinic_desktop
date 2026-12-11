package vn.clinicmanagement.infrastructure.persistence.examination;

import vn.clinicmanagement.infrastructure.persistence.CoSoDuLieuKetNoi;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HexFormat;

public final class KyDuyetTaiLieuRepository {
    private KyDuyetTaiLieuRepository() {}

    public static String recordAction(
            String docType, String refCode, String title, String contentSummary,
            String status, String note, int userId, String userName) {
        if (userName == null || userName.isBlank()) userName = "Bác sĩ #" + userId;
        String hash = sha256(docType + "|" + refCode + "|" + contentSummary + "|" + status);

        String sql = "INSERT INTO dbo.KyDuyetTaiLieu (loaiTaiLieu, maThamChieu, tieuDe, nguoiKyId, tenNguoiKy, ngayKy, maBamNoiDung, trangThai, ghiChu, createdAt, createdBy, isDeleted) "
                + "VALUES (?, ?, ?, ?, ?, SYSDATETIME(), ?, ?, ?, SYSDATETIME(), ?, 0)";
        try (Connection conn = CoSoDuLieuKetNoi.getConnection();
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
            return userName;
        } catch (Exception ex) {
            throw new IllegalStateException("Không lưu được trạng thái ký duyệt tài liệu vào CSDL: " + ex.getMessage(), ex);
        }
    }

    public static String latestStatus(String docType, String refCode) {
        if (refCode == null || refCode.isBlank()) return null;
        String sql = "SELECT TOP 1 trangThai, tenNguoiKy FROM dbo.KyDuyetTaiLieu "
                + "WHERE loaiTaiLieu = ? AND maThamChieu = ? AND isDeleted = 0 ORDER BY id DESC";
        try (Connection conn = CoSoDuLieuKetNoi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, docType);
            ps.setString(2, refCode);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String st = rs.getString(1);
                    String who = rs.getString(2);
                    return switch (st) {
                        case "DA_KY" -> "Đã ký (" + who + ")";
                        case "DA_DUYET" -> "Đã duyệt (" + who + ")";
                        case "DA_LUU" -> "Đã lưu hồ sơ";
                        case "DA_HUY" -> "Đã hủy ký";
                        default -> st;
                    };
                }
            }
        } catch (Exception ignored) {
        }
        return null;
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
