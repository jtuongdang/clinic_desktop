package vn.clinicmanagement.infrastructure.persistence.reception;

import vn.clinicmanagement.infrastructure.persistence.CoSoDuLieuKetNoi;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public final class TiepDonBangTheoDoiRepository {
    private TiepDonBangTheoDoiRepository() {}

    public record Luot(int id, String queue, LocalDateTime receivedAt, String code, String patientCode,
                       String patientName, String phone, String room, String status, boolean priority, String note) {}

    public static List<Luot> loadVisits(int facilityId, LocalDateTime fromTs, LocalDateTime toTs, String statusFilter)
            throws SQLException {
        List<Luot> rows = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT l.id AS visitId, ISNULL(l.soThuTuDisplay, CAST(ISNULL(l.soThuTu, 0) AS VARCHAR(20))) AS stt, "
                + "l.thoiGianTiepNhan, ISNULL(l.maLuotKham, CAST(l.id AS VARCHAR(20))) AS maLuot, "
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

        try (Connection conn = CoSoDuLieuKetNoi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setInt(1, facilityId);
            ps.setTimestamp(2, Timestamp.valueOf(fromTs));
            ps.setTimestamp(3, Timestamp.valueOf(toTs));
            if (statusFilter != null) {
                ps.setString(4, statusFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("thoiGianTiepNhan");
                    rows.add(new Luot(rs.getInt("visitId"), rs.getString("stt"), ts == null ? null : ts.toLocalDateTime(),
                            rs.getString("maLuot"), rs.getString("maBN"), rs.getString("tenBN"), rs.getString("sdt"),
                            rs.getString("tenPhong"), rs.getString("trangThai"), rs.getBoolean("uuTien"), rs.getString("ghiChu")));
                }
            }
        }
        return rows;
    }

    public record RoomQueueInfo(String roomName, String currentServing, List<String> waitingList) {}

    public static List<RoomQueueInfo> loadBoard(int facilityId) throws SQLException {
        Map<Integer, String> roomNames = new LinkedHashMap<>();
        Map<Integer, String> serving = new LinkedHashMap<>();
        Map<Integer, List<String>> waiting = new LinkedHashMap<>();

        try (Connection conn = CoSoDuLieuKetNoi.getConnection()) {
            String roomSql = "SELECT p.id, p.tenPhong FROM dbo.PhongKham p "
                    + "JOIN dbo.Khoa k ON k.id = p.maKhoa "
                    + "WHERE k.maCoSo = ? AND p.isDeleted = 0 AND p.hoatDong = 1 "
                    + "ORDER BY p.tenPhong";
            try (PreparedStatement ps = conn.prepareStatement(roomSql)) {
                ps.setInt(1, facilityId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int id = rs.getInt(1);
                        roomNames.put(id, rs.getString(2));
                        waiting.put(id, new ArrayList<>());
                    }
                }
            }

            String qSql = "SELECT l.maPhongKham, ISNULL(l.soThuTuDisplay, CAST(ISNULL(l.soThuTu, 0) AS VARCHAR(20))) AS stt, "
                    + "ISNULL(b.ho + N' ' + b.ten, N'') AS tenBN, l.trangThai "
                    + "FROM dbo.LuotKham l JOIN dbo.BenhNhan b ON b.id = l.maBenhNhan "
                    + "WHERE l.isDeleted = 0 AND l.maCoSo = ? AND l.ngayKham = CAST(GETDATE() AS DATE) "
                    + "AND l.trangThai IN ('DANG_KHAM', 'CHO_KHAM') AND l.maPhongKham IS NOT NULL "
                    + "ORDER BY l.uuTienTiepDon DESC, l.soThuTu ASC, l.id ASC";
            try (PreparedStatement ps = conn.prepareStatement(qSql)) {
                ps.setInt(1, facilityId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int roomId = rs.getInt(1);
                        String stt = rs.getString(2);
                        String pat = rs.getString(3);
                        String status = rs.getString(4);
                        String display = stt + " - " + pat;
                        if ("DANG_KHAM".equals(status) && !serving.containsKey(roomId)) {
                            serving.put(roomId, display);
                        } else if ("CHO_KHAM".equals(status)) {
                            waiting.computeIfAbsent(roomId, k -> new ArrayList<>()).add(display);
                        }
                    }
                }
            }
        }
        List<RoomQueueInfo> list = new ArrayList<>();
        roomNames.forEach((id, name) -> list.add(new RoomQueueInfo(
                name, serving.getOrDefault(id, "Chưa có lượt đang khám"),
                waiting.getOrDefault(id, List.of()))));
        return list;
    }
}
