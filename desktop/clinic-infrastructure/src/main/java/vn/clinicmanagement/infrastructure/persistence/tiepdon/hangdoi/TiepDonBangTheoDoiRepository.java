package vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public final class TiepDonBangTheoDoiRepository {
    private TiepDonBangTheoDoiRepository() {}

    public record Luot(int id, String queue, LocalDateTime receivedAt, String code, String patientCode,
                       String patientName, String phone, String room, String status, boolean priority, String note) {}

    public static List<Luot> getLuotKhamTheoKhoangThoiGian(int facilityId, LocalDateTime fromTs, LocalDateTime toTs, String statusFilter)
            throws SQLException {
        List<Luot> cacDong = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT l.id AS visitId, ISNULL(l.soThuTuDisplay, CAST(ISNULL(l.soThuTu, 0) AS VARCHAR(20))) AS stt, "
                + "l.thoiGianTiepNhan, CONCAT('LK-', l.id) AS maLuot, "
                + "ISNULL(b.maBenhNhanFormat, CAST(b.id AS VARCHAR(20))) AS maBN, "
                + "ISNULL(b.ho + N' ' + b.ten, N'') AS tenBN, ISNULL(b.dienThoai, '') AS sdt, "
                + "ISNULL(pk.tenPhong, N'') AS tenPhong, ISNULL(l.trangThai, N'') AS trangThai, "
                + "ISNULL(l.uuTienTiepDon, 0) AS uuTien, ISNULL(l.ghiChuTiepDon, N'') AS ghiChu "
                + "FROM dbo.LuotKham l "
                + "JOIN dbo.BenhNhan b ON b.id = l.maBenhNhan "
                + "LEFT JOIN dbo.PhongKham pk ON pk.id = l.maPhongKham "
                + "WHERE l.isDeleted = 0 AND l.maCoSo = ? AND l.thoiGianTiepNhan >= ? AND l.thoiGianTiepNhan < ? ");
        if (statusFilter != null) {
            sql.append("AND l.trangThai = ? ");
        }
        sql.append("ORDER BY l.thoiGianTiepNhan DESC, l.id DESC");

        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql.toString())) {
            lenhTruyVan.setInt(1, facilityId);
            lenhTruyVan.setTimestamp(2, Timestamp.valueOf(fromTs));
            lenhTruyVan.setTimestamp(3, Timestamp.valueOf(toTs));
            if (statusFilter != null) {
                lenhTruyVan.setString(4, statusFilter);
            }
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    Timestamp ts = ketQuaTruyVan.getTimestamp("thoiGianTiepNhan");
                    cacDong.add(new Luot(ketQuaTruyVan.getInt("visitId"), ketQuaTruyVan.getString("stt"), ts == null ? null : ts.toLocalDateTime(),
                            ketQuaTruyVan.getString("maLuot"), ketQuaTruyVan.getString("maBN"), ketQuaTruyVan.getString("tenBN"), ketQuaTruyVan.getString("sdt"),
                            ketQuaTruyVan.getString("tenPhong"), ketQuaTruyVan.getString("trangThai"), ketQuaTruyVan.getBoolean("uuTien"), ketQuaTruyVan.getString("ghiChu")));
                }
            }
        }
        return cacDong;
    }

    public record RoomQueueInfo(String roomName, String currentServing, List<String> waitingList) {}

    public record LichTrucPhongHomNay(int roomId, String roomName, int doctorId, String doctorName, String shiftText) {}

    public static Map<Integer, LichTrucPhongHomNay> loadLichTrucPhongHomNay(int facilityId) throws SQLException {
        Map<Integer, LichTrucPhongHomNay> ketQua = new LinkedHashMap<>();
        String sql = "SELECT l.maPhongKham, ISNULL(pk.tenPhong, N'') AS tenPhong, l.maNhanVien, "
                + "LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) AS hoTen, "
                + "ISNULL(ca.tenCa, N'Ca trực') AS tenCa, "
                + "CONVERT(VARCHAR(5), ca.gioBatDau, 108) AS sTime, "
                + "CONVERT(VARCHAR(5), ca.gioKetThuc, 108) AS eTime "
                + "FROM dbo.LichLamViec l "
                + "JOIN dbo.PhongKham pk ON pk.id = l.maPhongKham "
                + "JOIN dbo.NhanVien nv ON nv.id = l.maNhanVien "
                + "LEFT JOIN dbo.CaTruc ca ON ca.id = l.maCaTruc "
                + "WHERE l.isDeleted = 0 AND l.maCoSo = ? AND l.maPhongKham IS NOT NULL "
                + "AND l.ngayLamViec = CAST(GETDATE() AS DATE) "
                + "ORDER BY pk.tenPhong ASC, ca.gioBatDau ASC, l.id ASC";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement ps = ketNoi.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int rId = rs.getInt("maPhongKham");
                    String shift = rs.getString("tenCa");
                    String st = rs.getString("sTime");
                    String et = rs.getString("eTime");
                    if (st != null && !st.isBlank() && et != null && !et.isBlank()) {
                        shift = (shift == null ? "Ca trực" : shift.trim()) + " (" + st.trim() + "-" + et.trim() + ")";
                    }
                    ketQua.putIfAbsent(rId, new LichTrucPhongHomNay(
                            rId,
                            rs.getString("tenPhong") == null ? "" : rs.getString("tenPhong").trim(),
                            rs.getInt("maNhanVien"),
                            rs.getString("hoTen") == null ? "" : rs.getString("hoTen").trim(),
                            shift == null ? "" : shift.trim()));
                }
            }
        }
        return ketQua;
    }

    public static void ganBacSiTrucNeuChuaCo(int visitId, int facilityId, int roomId) {
        if (visitId <= 0 || roomId <= 0) return;
        try {
            LichTrucPhongHomNay truc = loadLichTrucPhongHomNay(facilityId).get(roomId);
            if (truc == null || truc.doctorId() <= 0) return;
            try (Connection ketNoi = SqlConnection.getConnection();
                 PreparedStatement ps = ketNoi.prepareStatement(
                         "UPDATE dbo.LuotKham SET maBacSi = ? WHERE id = ? AND maBacSi IS NULL AND isDeleted = 0")) {
                ps.setInt(1, truc.doctorId());
                ps.setInt(2, visitId);
                ps.executeUpdate();
            }
        } catch (SQLException ignored) {
            // Không làm gián đoạn luồng đăng ký nếu không tra được lịch trực
        }
    }

    public static List<RoomQueueInfo> getBangTheoDoiTiepDon(int facilityId) throws SQLException {
        Map<Integer, String> phongCacTen = new LinkedHashMap<>();
        Map<Integer, String> dangPhucVu = new LinkedHashMap<>();
        Map<Integer, List<String>> dangCho = new LinkedHashMap<>();

        try (Connection ketNoi = SqlConnection.getConnection()) {
            String sqlPhong = "SELECT p.id, p.tenPhong FROM dbo.PhongKham p "
                    + "JOIN dbo.Khoa k ON k.id = p.maKhoa "
                    + "WHERE k.maCoSo = ? AND p.isDeleted = 0 AND p.hoatDong = 1 "
                    + "ORDER BY p.tenPhong";
            try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sqlPhong)) {
                lenhTruyVan.setInt(1, facilityId);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    while (ketQuaTruyVan.next()) {
                        int id = ketQuaTruyVan.getInt(1);
                        phongCacTen.put(id, ketQuaTruyVan.getString(2));
                        dangCho.put(id, new ArrayList<>());
                    }
                }
            }

            String qSql = "SELECT l.maPhongKham, ISNULL(l.soThuTuDisplay, CAST(ISNULL(l.soThuTu, 0) AS VARCHAR(20))) AS stt, "
                    + "ISNULL(b.ho + N' ' + b.ten, N'') AS tenBN, l.trangThai "
                    + "FROM dbo.LuotKham l JOIN dbo.BenhNhan b ON b.id = l.maBenhNhan "
                    + "WHERE l.isDeleted = 0 AND l.maCoSo = ? AND l.ngayKham = CAST(GETDATE() AS DATE) "
                    + "AND l.trangThai IN ('DANG_KHAM', 'CHO_KHAM') AND l.maPhongKham IS NOT NULL "
                    + "ORDER BY l.uuTienTiepDon DESC, l.soThuTu ASC, l.id ASC";
            try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(qSql)) {
                lenhTruyVan.setInt(1, facilityId);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    while (ketQuaTruyVan.next()) {
                        int maPhong = ketQuaTruyVan.getInt(1);
                        String stt = ketQuaTruyVan.getString(2);
                        String benhNhan = ketQuaTruyVan.getString(3);
                        String trangThai2 = ketQuaTruyVan.getString(4);
                        String hienThi = stt + " - " + benhNhan;
                        if ("DANG_KHAM".equals(trangThai2) && !dangPhucVu.containsKey(maPhong)) {
                            dangPhucVu.put(maPhong, hienThi);
                        } else if ("CHO_KHAM".equals(trangThai2)) {
                            dangCho.computeIfAbsent(maPhong, k -> new ArrayList<>()).add(hienThi);
                        }
                    }
                }
            }
        }
        List<RoomQueueInfo> danhSach = new ArrayList<>();
        phongCacTen.forEach((id, name) -> danhSach.add(new RoomQueueInfo(
                name, dangPhucVu.getOrDefault(id, "Chưa có lượt đang khám"),
                dangCho.getOrDefault(id, List.of()))));
        return danhSach;
    }
}
