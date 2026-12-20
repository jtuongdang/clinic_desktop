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
