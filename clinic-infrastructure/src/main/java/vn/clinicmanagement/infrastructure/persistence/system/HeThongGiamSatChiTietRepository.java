package vn.clinicmanagement.infrastructure.persistence.system;

import vn.clinicmanagement.infrastructure.persistence.CoSoDuLieuKetNoi;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Truy vấn tóm tắt nội dung đối tượng liên quan theo {@code resourceType} và {@code resourceId}
 * để hiển thị khi quản trị viên nhấp đúp xem chi tiết dòng nhật ký thao tác.
 */
public final class HeThongGiamSatChiTietRepository {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private HeThongGiamSatChiTietRepository() {}

    public static String loadResourceSummary(String resourceType, String resourceId) {
        if (resourceType == null || resourceType.isBlank() || resourceId == null || resourceId.isBlank()) {
            return "";
        }
        int id;
        try {
            id = Integer.parseInt(resourceId.trim());
        } catch (NumberFormatException ex) {
            return "";
        }
        if (id <= 0) return "";

        try (Connection conn = CoSoDuLieuKetNoi.getConnection()) {
            return switch (resourceType.trim().toUpperCase()) {
                case "VISIT" -> loadVisitSummary(conn, id);
                case "PATIENT" -> loadPatientSummary(conn, id);
                case "PRESCRIPTION" -> loadPrescriptionSummary(conn, id);
                case "INVOICE" -> loadInvoiceSummary(conn, id);
                default -> "";
            };
        } catch (Throwable ex) {
            return "(Không thể truy vấn chi tiết từ CSDL: " + ex.getMessage() + ")";
        }
    }

    private static String loadVisitSummary(Connection conn, int visitId) throws SQLException {
        StringBuilder sb = new StringBuilder();
        String visitSql = "SELECT ISNULL(l.maLuotKham, CAST(l.id AS VARCHAR(20))) AS maLuotKham, "
                + "l.thoiGianTiepNhan, ISNULL(l.trangThai, N'') AS trangThai, ISNULL(l.loiDanBacSi, N'') AS loiDan, "
                + "ISNULL(b.maBenhNhanFormat, CAST(b.id AS VARCHAR(20))) AS maBN, "
                + "ISNULL(b.ho + N' ' + b.ten, N'') AS tenBN, "
                + "ISNULL(nv.ho + N' ' + nv.ten, N'') AS tenBS, "
                + "ISNULL(k.tenKhoa, N'') AS tenKhoa, ISNULL(pk.tenPhong, N'') AS tenPhong "
                + "FROM dbo.LuotKham l "
                + "JOIN dbo.BenhNhan b ON b.id = l.maBenhNhan "
                + "LEFT JOIN dbo.NhanVien nv ON nv.id = l.maBacSi "
                + "LEFT JOIN dbo.Khoa k ON k.id = l.maKhoa "
                + "LEFT JOIN dbo.PhongKham pk ON pk.id = l.maPhongKham "
                + "WHERE l.id = ? AND l.isDeleted = 0";
        try (PreparedStatement ps = conn.prepareStatement(visitSql)) {
            ps.setInt(1, visitId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return "(Không tìm thấy lượt khám #" + visitId + ")";
                Timestamp ts = rs.getTimestamp("thoiGianTiepNhan");
                sb.append("Lượt khám: ").append(rs.getString("maLuotKham"))
                  .append(" (ID: ").append(visitId).append(")\n");
                sb.append("Bệnh nhân: ").append(rs.getString("tenBN"))
                  .append(" [").append(rs.getString("maBN")).append("]\n");
                sb.append("Khoa / Phòng: ").append(rs.getString("tenKhoa"));
                String phong = rs.getString("tenPhong");
                if (!phong.isBlank()) sb.append(" - ").append(phong);
                sb.append("\n");
                String bs = rs.getString("tenBS");
                if (!bs.isBlank()) sb.append("Bác sĩ phụ trách: ").append(bs).append("\n");
                sb.append("Tiếp nhận: ").append(ts != null ? ts.toLocalDateTime().format(DT_FMT) : "")
                  .append(" | Trạng thái: ").append(rs.getString("trangThai")).append("\n");
                String loiDan = rs.getString("loiDan");
                if (!loiDan.isBlank()) sb.append("Lời dặn bác sĩ: ").append(loiDan).append("\n");
            }
        }

        String diagSql = "SELECT cd.laChinh, ISNULL(icd.maICD, '') AS icdCode, "
                + "ISNULL(NULLIF(cd.chanDoanText, N''), ISNULL(icd.tenBenh, N'')) AS diagText "
                + "FROM dbo.ChanDoan cd LEFT JOIN dbo.ICD icd ON icd.id = cd.maICD "
                + "WHERE cd.maLuotKham = ? AND cd.isDeleted = 0 ORDER BY cd.laChinh DESC, cd.id ASC";
        try (PreparedStatement ps = conn.prepareStatement(diagSql)) {
            ps.setInt(1, visitId);
            try (ResultSet rs = ps.executeQuery()) {
                int idx = 0;
                while (rs.next()) {
                    if (idx == 0) sb.append("\nChẩn đoán hiện tại:\n");
                    idx++;
                    String role = rs.getBoolean("laChinh") ? "[Chính]" : "[Phụ]";
                    String icd = Objects.toString(rs.getString("icdCode"), "").trim();
                    String txt = Objects.toString(rs.getString("diagText"), "").trim();
                    sb.append("  ").append(idx).append(". ").append(role).append(" ");
                    if (!icd.isEmpty()) sb.append(icd).append(" - ");
                    sb.append(txt).append("\n");
                }
            }
        }

        String rxSql = "SELECT d.id, d.ngayKe, ISNULL(d.trangThai, N'') AS trangThai, "
                + "(SELECT COUNT(*) FROM dbo.ChiTietDonThuoc c WHERE c.maDonThuoc = d.id AND c.isDeleted = 0) AS soThuoc "
                + "FROM dbo.DonThuoc d WHERE d.maLuotKham = ? AND d.isDeleted = 0 ORDER BY d.id DESC";
        try (PreparedStatement ps = conn.prepareStatement(rxSql)) {
            ps.setInt(1, visitId);
            try (ResultSet rs = ps.executeQuery()) {
                int idx = 0;
                while (rs.next()) {
                    if (idx == 0) sb.append("\nĐơn thuốc:\n");
                    idx++;
                    Timestamp ts = rs.getTimestamp("ngayKe");
                    sb.append("  - Đơn #").append(rs.getInt("id"))
                      .append(" (").append(rs.getInt("soThuoc")).append(" thuốc, ")
                      .append(rs.getString("trangThai")).append(") - ")
                      .append(ts != null ? ts.toLocalDateTime().format(DT_FMT) : "").append("\n");
                }
            }
        }
        return sb.toString().trim();
    }

    private static String loadPatientSummary(Connection conn, int patientId) throws SQLException {
        String sql = "SELECT ISNULL(maBenhNhanFormat, CAST(id AS VARCHAR(20))) AS maBN, "
                + "ISNULL(ho + N' ' + ten, N'') AS hoTen, ngaySinh, ISNULL(gioiTinh, N'') AS gioiTinh, "
                + "ISNULL(dienThoai, N'') AS dienThoai, ISNULL(diaChi, N'') AS diaChi "
                + "FROM dbo.BenhNhan WHERE id = ? AND isDeleted = 0";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return "(Không tìm thấy bệnh nhân #" + patientId + ")";
                Date dob = rs.getDate("ngaySinh");
                return "Mã BN: " + rs.getString("maBN") + "\n"
                        + "Họ tên: " + rs.getString("hoTen") + " (" + rs.getString("gioiTinh") + ")\n"
                        + "Ngày sinh: " + (dob != null ? dob.toString() : "") + "\n"
                        + "Điện thoại: " + rs.getString("dienThoai") + "\n"
                        + "Địa chỉ: " + rs.getString("diaChi");
            }
        }
    }

    private static String loadPrescriptionSummary(Connection conn, int rxId) throws SQLException {
        StringBuilder sb = new StringBuilder();
        String headSql = "SELECT d.id, d.ngayKe, ISNULL(d.trangThai, N'') AS trangThai, ISNULL(d.loiDanDonThuoc, N'') AS loiDan, "
                + "ISNULL(b.ho + N' ' + b.ten, N'') AS tenBN, ISNULL(nv.ho + N' ' + nv.ten, N'') AS tenBS "
                + "FROM dbo.DonThuoc d "
                + "LEFT JOIN dbo.LuotKham l ON l.id = d.maLuotKham "
                + "LEFT JOIN dbo.BenhNhan b ON b.id = l.maBenhNhan "
                + "LEFT JOIN dbo.NhanVien nv ON nv.id = d.maBacSi "
                + "WHERE d.id = ? AND d.isDeleted = 0";
        try (PreparedStatement ps = conn.prepareStatement(headSql)) {
            ps.setInt(1, rxId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return "(Không tìm thấy đơn thuốc #" + rxId + ")";
                Timestamp ts = rs.getTimestamp("ngayKe");
                sb.append("Đơn thuốc #").append(rxId).append(" | Trạng thái: ").append(rs.getString("trangThai")).append("\n");
                sb.append("Bệnh nhân: ").append(rs.getString("tenBN")).append("\n");
                sb.append("Bác sĩ kê: ").append(rs.getString("tenBS"))
                  .append(" | Ngày kê: ").append(ts != null ? ts.toLocalDateTime().format(DT_FMT) : "").append("\n");
                String loiDan = rs.getString("loiDan");
                if (!loiDan.isBlank()) sb.append("Lời dặn: ").append(loiDan).append("\n");
            }
        }

        String itemSql = "SELECT ISNULL(i.tenItem, N'Thuốc') AS tenThuoc, c.soLuongKe, ISNULL(i.donViCoBan, N'') AS dvt, ISNULL(c.huongDan, N'') AS hd "
                + "FROM dbo.ChiTietDonThuoc c LEFT JOIN dbo.Item i ON i.id = c.maItem "
                + "WHERE c.maDonThuoc = ? AND c.isDeleted = 0 ORDER BY c.id ASC";
        try (PreparedStatement ps = conn.prepareStatement(itemSql)) {
            ps.setInt(1, rxId);
            try (ResultSet rs = ps.executeQuery()) {
                int idx = 0;
                while (rs.next()) {
                    if (idx == 0) sb.append("\nDanh sách thuốc:\n");
                    idx++;
                    sb.append("  ").append(idx).append(". ").append(rs.getString("tenThuoc"))
                      .append(" — SL: ").append(rs.getBigDecimal("soLuongKe")).append(" ").append(rs.getString("dvt"));
                    String hd = rs.getString("hd");
                    if (!hd.isBlank()) sb.append(" (").append(hd).append(")");
                    sb.append("\n");
                }
            }
        }
        return sb.toString().trim();
    }

    private static String loadInvoiceSummary(Connection conn, int invoiceId) throws SQLException {
        String sql = "SELECT h.id, ISNULL(h.trangThai, N'') AS trangThai, ISNULL(h.tongTien, 0) AS tongTien, "
                + "ISNULL(h.daThanhToan, 0) AS daThanhToan, ISNULL(b.ho + N' ' + b.ten, N'') AS tenBN "
                + "FROM dbo.HoaDon h "
                + "LEFT JOIN dbo.LuotKham l ON l.id = h.maLuotKham "
                + "LEFT JOIN dbo.BenhNhan b ON b.id = l.maBenhNhan "
                + "WHERE h.id = ? AND h.isDeleted = 0";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, invoiceId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return "(Không tìm thấy hóa đơn #" + invoiceId + ")";
                return "Hóa đơn #" + invoiceId + " | Trạng thái: " + rs.getString("trangThai") + "\n"
                        + "Bệnh nhân: " + rs.getString("tenBN") + "\n"
                        + "Tổng tiền: " + rs.getBigDecimal("tongTien") + " VNĐ | Đã thu: " + rs.getBigDecimal("daThanhToan") + " VNĐ";
            }
        }
    }
}
