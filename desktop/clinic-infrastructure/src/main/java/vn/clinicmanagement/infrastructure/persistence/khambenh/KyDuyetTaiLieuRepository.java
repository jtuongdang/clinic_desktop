package vn.clinicmanagement.infrastructure.persistence.khambenh;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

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
        public boolean isDaKyHoacDuyet() {
            return "DA_KY".equals(status) || "DA_DUYET".equals(status);
        }

        public boolean isDaHuy() {
            return "DA_HUY".equals(status);
        }

        public String trangThaiHienThi() {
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
        String hopLeDoc = docType == null ? "" : docType.trim();
        String hopLeThamChieu = refCode == null || refCode.isBlank() ? "UNKNOWN" : refCode.trim();
        String noiDungHopLe = contentSummary == null ? "" : contentSummary.trim();
        return sha256(hopLeDoc + "|" + hopLeThamChieu + "|" + noiDungHopLe);
    }

    public static String recordThaoTacKyDuyet(
            String docType, String refCode, String title, String contentSummary,
            String status, String note, int userId, String userName) {
        return recordVaLayBanGhiKyDuyet(docType, refCode, title, contentSummary, status, note, userId, userName).signerName();
    }

    public static SignatureRecord recordVaLayBanGhiKyDuyet(
            String docType, String refCode, String title, String contentSummary,
            String status, String note, int userId, String userName) {
        if (userName == null || userName.isBlank()) userName = "Bác sĩ #" + userId;
        String maBam = computeContentHash(docType, refCode, contentSummary);
        LocalDateTime hienTai = LocalDateTime.now();

        String sql = "INSERT INTO dbo.KyDuyetTaiLieu (loaiTaiLieu, maThamChieu, tieuDe, nguoiKyId, tenNguoiKy, ngayKy, maBamNoiDung, trangThai, ghiChu, createdAt, createdBy, isDeleted) "
                + "VALUES (?, ?, ?, ?, ?, SYSDATETIME(), ?, ?, ?, SYSDATETIME(), ?, 0)";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
            lenhTruyVan.setString(1, docType);
            lenhTruyVan.setString(2, refCode == null || refCode.isBlank() ? "UNKNOWN" : refCode);
            lenhTruyVan.setString(3, title);
            lenhTruyVan.setInt(4, userId);
            lenhTruyVan.setString(5, userName);
            lenhTruyVan.setString(6, maBam);
            lenhTruyVan.setString(7, status);
            lenhTruyVan.setString(8, note);
            lenhTruyVan.setInt(9, userId);
            lenhTruyVan.executeUpdate();
            return new SignatureRecord(status, userName, hienTai, maBam, note);
        } catch (Exception ex) {
            throw new IllegalStateException("Không lưu được trạng thái ký duyệt tài liệu vào CSDL: " + ex.getMessage(), ex);
        }
    }

    public static SignatureRecord findBanGhiMoiNhat(String docType, String refCode) {
        if (refCode == null || refCode.isBlank()) return null;
        String sql = "SELECT TOP 1 trangThai, tenNguoiKy, ngayKy, maBamNoiDung, ghiChu FROM dbo.KyDuyetTaiLieu "
                + "WHERE loaiTaiLieu = ? AND maThamChieu = ? AND isDeleted = 0 ORDER BY id DESC";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
            lenhTruyVan.setString(1, docType);
            lenhTruyVan.setString(2, refCode);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (ketQuaTruyVan.next()) {
                    Timestamp ts = ketQuaTruyVan.getTimestamp(3);
                    return new SignatureRecord(
                            ketQuaTruyVan.getString(1),
                            ketQuaTruyVan.getString(2),
                            ts != null ? ts.toLocalDateTime() : LocalDateTime.now(),
                            ketQuaTruyVan.getString(4),
                            ketQuaTruyVan.getString(5)
                    );
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public static String getTrangThaiMoiNhat(String docType, String refCode) {
        SignatureRecord rec = findBanGhiMoiNhat(docType, refCode);
        return rec != null ? rec.trangThaiHienThi() : null;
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
