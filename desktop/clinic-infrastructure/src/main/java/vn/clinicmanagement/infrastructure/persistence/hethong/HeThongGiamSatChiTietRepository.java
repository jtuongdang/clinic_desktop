package vn.clinicmanagement.infrastructure.persistence.hethong;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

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

    private static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private HeThongGiamSatChiTietRepository() {}

    public static String getTrongPhamVi(String type, String id, int facility, int department) {
        if (type == null || id == null || facility <= 0 || department < 0) return "";
        int resource;
        try { resource = Integer.parseInt(id.trim()); } catch (NumberFormatException ex) { return ""; }
        if (resource <= 0) return "";
        String sql = switch (type.trim().toUpperCase(java.util.Locale.ROOT)) {
            case "VISIT" -> "SELECT 1 FROM dbo.LuotKham l WHERE l.id=? AND l.maCoSo=? AND l.maKhoa=? AND l.isDeleted=0";
            case "PATIENT" -> "SELECT 1 FROM dbo.LuotKham l WHERE l.maBenhNhan=? AND l.maCoSo=? AND l.maKhoa=? AND l.isDeleted=0";
            case "PRESCRIPTION" -> "SELECT 1 FROM dbo.DonThuoc d JOIN dbo.LuotKham l ON l.id=d.maLuotKham WHERE d.id=? AND l.maCoSo=? AND l.maKhoa=? AND d.isDeleted=0 AND l.isDeleted=0";
            case "INVOICE" -> "SELECT 1 FROM dbo.HoaDon h JOIN dbo.LuotKham l ON l.id=h.maLuotKham AND l.maCoSo=h.maCoSo WHERE h.id=? AND l.maCoSo=? AND l.maKhoa=? AND h.isDeleted=0 AND l.isDeleted=0";
            default -> null;
        };
        if (sql == null) return "";
        if (department == 0) sql = sql.replace("AND l.maKhoa=? ", "");
        try (var connection = SqlConnection.getConnection(); var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, resource); statement.setInt(2, facility); if (department != 0) statement.setInt(3, department);
            try (var rows = statement.executeQuery()) { if (!rows.next()) return ""; }
        } catch (SQLException ex) { throw new IllegalStateException("Không thể kiểm tra phạm vi chi tiết.", ex); }
        return getTomTatBanGhiGiamSat(type, Integer.toString(resource));
    }

    public static String getTomTatBanGhiGiamSat(String resourceType, String resourceId) {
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

        try (Connection ketNoi = SqlConnection.getConnection()) {
            return switch (resourceType.trim().toUpperCase()) {
                case "VISIT" -> getTomTatLuotKham(ketNoi, id);
                case "PATIENT" -> getTomTatBenhNhan(ketNoi, id);
                case "PRESCRIPTION" -> getTomTatDonThuoc(ketNoi, id);
                case "INVOICE" -> getTomTatHoaDon(ketNoi, id);
                default -> "";
            };
        } catch (Throwable ex) {
            return "(Không thể truy vấn chi tiết từ CSDL: " + ex.getMessage() + ")";
        }
    }

    private static String getTomTatLuotKham(Connection conn, int visitId) throws SQLException {
        StringBuilder sb = new StringBuilder();
        String sqlLuotKham = "SELECT ISNULL(l.maLuotKham, CAST(l.id AS VARCHAR(20))) AS maLuotKham, "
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
        try (PreparedStatement lenhTruyVan = conn.prepareStatement(sqlLuotKham)) {
            lenhTruyVan.setInt(1, visitId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) return "(Không tìm thấy lượt khám #" + visitId + ")";
                Timestamp ts = ketQuaTruyVan.getTimestamp("thoiGianTiepNhan");
                sb.append("Lượt khám: ").append(ketQuaTruyVan.getString("maLuotKham"))
                  .append(" (ID: ").append(visitId).append(")\n");
                sb.append("Bệnh nhân: ").append(ketQuaTruyVan.getString("tenBN"))
                  .append(" [").append(ketQuaTruyVan.getString("maBN")).append("]\n");
                sb.append("Khoa / Phòng: ").append(ketQuaTruyVan.getString("tenKhoa"));
                String phong = ketQuaTruyVan.getString("tenPhong");
                if (!phong.isBlank()) sb.append(" - ").append(phong);
                sb.append("\n");
                String bs = ketQuaTruyVan.getString("tenBS");
                if (!bs.isBlank()) sb.append("Bác sĩ phụ trách: ").append(bs).append("\n");
                sb.append("Tiếp nhận: ").append(ts != null ? ts.toLocalDateTime().format(DINH_DANG_NGAY_GIO) : "")
                  .append(" | Trạng thái: ").append(ketQuaTruyVan.getString("trangThai")).append("\n");
                String loiDan = ketQuaTruyVan.getString("loiDan");
                if (!loiDan.isBlank()) sb.append("Lời dặn bác sĩ: ").append(loiDan).append("\n");
            }
        }

        String diagSql = "SELECT cd.laChinh, ISNULL(icd.maICD, '') AS icdCode, "
                + "ISNULL(NULLIF(cd.chanDoanText, N''), ISNULL(icd.tenBenh, N'')) AS diagText "
                + "FROM dbo.ChanDoan cd LEFT JOIN dbo.ICD icd ON icd.id = cd.maICD "
                + "WHERE cd.maLuotKham = ? AND cd.isDeleted = 0 ORDER BY cd.laChinh DESC, cd.id ASC";
        try (PreparedStatement lenhTruyVan = conn.prepareStatement(diagSql)) {
            lenhTruyVan.setInt(1, visitId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                int idx = 0;
                while (ketQuaTruyVan.next()) {
                    if (idx == 0) sb.append("\nChẩn đoán hiện tại:\n");
                    idx++;
                    String vaiTro = ketQuaTruyVan.getBoolean("laChinh") ? "[Chính]" : "[Phụ]";
                    String icd = Objects.toString(ketQuaTruyVan.getString("icdCode"), "").trim();
                    String txt = Objects.toString(ketQuaTruyVan.getString("diagText"), "").trim();
                    sb.append("  ").append(idx).append(". ").append(vaiTro).append(" ");
                    if (!icd.isEmpty()) sb.append(icd).append(" - ");
                    sb.append(txt).append("\n");
                }
            }
        }

        String rxSql = "SELECT d.id, d.ngayKe, ISNULL(d.trangThai, N'') AS trangThai, "
                + "(SELECT COUNT(*) FROM dbo.ChiTietDonThuoc c WHERE c.maDonThuoc = d.id AND c.isDeleted = 0) AS soThuoc "
                + "FROM dbo.DonThuoc d WHERE d.maLuotKham = ? AND d.isDeleted = 0 ORDER BY d.id DESC";
        try (PreparedStatement lenhTruyVan = conn.prepareStatement(rxSql)) {
            lenhTruyVan.setInt(1, visitId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                int idx = 0;
                while (ketQuaTruyVan.next()) {
                    if (idx == 0) sb.append("\nĐơn thuốc:\n");
                    idx++;
                    Timestamp ts = ketQuaTruyVan.getTimestamp("ngayKe");
                    sb.append("  - Đơn #").append(ketQuaTruyVan.getInt("id"))
                      .append(" (").append(ketQuaTruyVan.getInt("soThuoc")).append(" thuốc, ")
                      .append(ketQuaTruyVan.getString("trangThai")).append(") - ")
                      .append(ts != null ? ts.toLocalDateTime().format(DINH_DANG_NGAY_GIO) : "").append("\n");
                }
            }
        }
        return sb.toString().trim();
    }

    private static String getTomTatBenhNhan(Connection conn, int patientId) throws SQLException {
        String sql = "SELECT ISNULL(maBenhNhanFormat, CAST(id AS VARCHAR(20))) AS maBN, "
                + "ISNULL(ho + N' ' + ten, N'') AS hoTen, ngaySinh, ISNULL(gioiTinh, N'') AS gioiTinh, "
                + "ISNULL(dienThoai, N'') AS dienThoai, ISNULL(diaChi, N'') AS diaChi "
                + "FROM dbo.BenhNhan WHERE id = ? AND isDeleted = 0";
        try (PreparedStatement lenhTruyVan = conn.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, patientId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) return "(Không tìm thấy bệnh nhân #" + patientId + ")";
                Date ngaySinh2 = ketQuaTruyVan.getDate("ngaySinh");
                return "Mã BN: " + ketQuaTruyVan.getString("maBN") + "\n"
                        + "Họ tên: " + ketQuaTruyVan.getString("hoTen") + " (" + ketQuaTruyVan.getString("gioiTinh") + ")\n"
                        + "Ngày sinh: " + (ngaySinh2 != null ? ngaySinh2.toString() : "") + "\n"
                        + "Điện thoại: " + ketQuaTruyVan.getString("dienThoai") + "\n"
                        + "Địa chỉ: " + ketQuaTruyVan.getString("diaChi");
            }
        }
    }

    private static String getTomTatDonThuoc(Connection conn, int rxId) throws SQLException {
        StringBuilder sb = new StringBuilder();
        String sqlDau = "SELECT d.id, d.ngayKe, ISNULL(d.trangThai, N'') AS trangThai, ISNULL(d.loiDanDonThuoc, N'') AS loiDan, "
                + "ISNULL(b.ho + N' ' + b.ten, N'') AS tenBN, ISNULL(nv.ho + N' ' + nv.ten, N'') AS tenBS "
                + "FROM dbo.DonThuoc d "
                + "LEFT JOIN dbo.LuotKham l ON l.id = d.maLuotKham "
                + "LEFT JOIN dbo.BenhNhan b ON b.id = l.maBenhNhan "
                + "LEFT JOIN dbo.NhanVien nv ON nv.id = d.maBacSi "
                + "WHERE d.id = ? AND d.isDeleted = 0";
        try (PreparedStatement lenhTruyVan = conn.prepareStatement(sqlDau)) {
            lenhTruyVan.setInt(1, rxId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) return "(Không tìm thấy đơn thuốc #" + rxId + ")";
                Timestamp ts = ketQuaTruyVan.getTimestamp("ngayKe");
                sb.append("Đơn thuốc #").append(rxId).append(" | Trạng thái: ").append(ketQuaTruyVan.getString("trangThai")).append("\n");
                sb.append("Bệnh nhân: ").append(ketQuaTruyVan.getString("tenBN")).append("\n");
                sb.append("Bác sĩ kê: ").append(ketQuaTruyVan.getString("tenBS"))
                  .append(" | Ngày kê: ").append(ts != null ? ts.toLocalDateTime().format(DINH_DANG_NGAY_GIO) : "").append("\n");
                String loiDan = ketQuaTruyVan.getString("loiDan");
                if (!loiDan.isBlank()) sb.append("Lời dặn: ").append(loiDan).append("\n");
            }
        }

        String sqlPhanTu = "SELECT ISNULL(i.tenItem, N'Thuốc') AS tenThuoc, c.soLuongKe, ISNULL(i.donViCoBan, N'') AS dvt, ISNULL(c.huongDan, N'') AS hd "
                + "FROM dbo.ChiTietDonThuoc c LEFT JOIN dbo.Item i ON i.id = c.maItem "
                + "WHERE c.maDonThuoc = ? AND c.isDeleted = 0 ORDER BY c.id ASC";
        try (PreparedStatement lenhTruyVan = conn.prepareStatement(sqlPhanTu)) {
            lenhTruyVan.setInt(1, rxId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                int idx = 0;
                while (ketQuaTruyVan.next()) {
                    if (idx == 0) sb.append("\nDanh sách thuốc:\n");
                    idx++;
                    sb.append("  ").append(idx).append(". ").append(ketQuaTruyVan.getString("tenThuoc"))
                      .append(" — SL: ").append(ketQuaTruyVan.getBigDecimal("soLuongKe")).append(" ").append(ketQuaTruyVan.getString("dvt"));
                    String hd = ketQuaTruyVan.getString("hd");
                    if (!hd.isBlank()) sb.append(" (").append(hd).append(")");
                    sb.append("\n");
                }
            }
        }
        return sb.toString().trim();
    }

    private static String getTomTatHoaDon(Connection conn, int invoiceId) throws SQLException {
        String sql = "SELECT h.id, ISNULL(h.trangThai, N'') AS trangThai, ISNULL(h.tongTien, 0) AS tongTien, "
                + "ISNULL(h.daThanhToan, 0) AS daThanhToan, ISNULL(b.ho + N' ' + b.ten, N'') AS tenBN "
                + "FROM dbo.HoaDon h "
                + "LEFT JOIN dbo.LuotKham l ON l.id = h.maLuotKham "
                + "LEFT JOIN dbo.BenhNhan b ON b.id = l.maBenhNhan "
                + "WHERE h.id = ? AND h.isDeleted = 0";
        try (PreparedStatement lenhTruyVan = conn.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, invoiceId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) return "(Không tìm thấy hóa đơn #" + invoiceId + ")";
                return "Hóa đơn #" + invoiceId + " | Trạng thái: " + ketQuaTruyVan.getString("trangThai") + "\n"
                        + "Bệnh nhân: " + ketQuaTruyVan.getString("tenBN") + "\n"
                        + "Tổng tiền: " + ketQuaTruyVan.getBigDecimal("tongTien") + " VNĐ | Đã thu: " + ketQuaTruyVan.getBigDecimal("daThanhToan") + " VNĐ";
            }
        }
    }
}
