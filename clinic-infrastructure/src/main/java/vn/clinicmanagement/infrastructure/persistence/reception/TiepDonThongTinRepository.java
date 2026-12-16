package vn.clinicmanagement.infrastructure.persistence.reception;

import vn.clinicmanagement.infrastructure.persistence.SqlConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class TiepDonThongTinRepository {
    private TiepDonThongTinRepository() {}

    public static List<Object[]> loadPatients() throws SQLException {
        List<Object[]> rows = new ArrayList<>();
        String sql = "SELECT TOP 300 b.id, ISNULL(b.maBenhNhanFormat, CAST(b.id AS VARCHAR(20))) AS maBN, "
                + "ISNULL(b.ho + N' ' + b.ten, N'') AS hoTen, b.ngaySinh, ISNULL(b.gioiTinh, '') AS gioiTinh, "
                + "ISNULL(b.soCCCD, '') AS cccd, ISNULL(b.dienThoai, '') AS sdt, "
                + "ISNULL((SELECT TOP 1 bh.soBaoHiem FROM dbo.BaoHiem bh WHERE bh.maBenhNhan = b.id AND bh.isDeleted = 0 ORDER BY bh.ngayHetHan DESC, bh.id DESC), '') AS bhyt, "
                + "ISNULL(b.diaChi, N'') AS diaChi, ISNULL(b.nguoiLienHeTen, N'') AS nlTen, ISNULL(b.nguoiLienHeDienThoai, '') AS nlSdt, "
                + "(SELECT COUNT(*) FROM dbo.LuotKham l WHERE l.maBenhNhan = b.id AND l.isDeleted = 0) AS soLuot "
                + "FROM dbo.BenhNhan b WHERE b.isDeleted = 0 ORDER BY b.id DESC";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Date dob = rs.getDate("ngaySinh");
                rows.add(new Object[]{
                        rs.getInt("id"),
                        rs.getString("maBN"),
                        rs.getString("hoTen"),
                        dob != null ? dob.toString() : "",
                        rs.getString("gioiTinh"),
                        rs.getString("cccd"),
                        rs.getString("sdt"),
                        rs.getString("bhyt"),
                        rs.getString("diaChi"),
                        rs.getString("nlTen"),
                        rs.getString("nlSdt"),
                        rs.getInt("soLuot")
                });
            }
        }
        return rows;
    }

    public static void saveContact(int patientId, String phone, String address, String contactName, String contactPhone) throws SQLException {
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE dbo.BenhNhan SET dienThoai=?, diaChi=?, nguoiLienHeTen=?, nguoiLienHeDienThoai=?, updatedAt=GETDATE() WHERE id=? AND isDeleted=0")) {
            ps.setString(1, phone);
            ps.setString(2, address);
            ps.setString(3, contactName);
            ps.setString(4, contactPhone);
            ps.setInt(5, patientId);
            ps.executeUpdate();
        }
    }

    public record ThongTin(
            String patName, String phone, String cccd, String issued, String place, String bhyt,
            String famName, String famPhone, String authStatus, String authNote, String recNote,
            boolean priority, String pulse, String temp, String sys, String dia, String resp,
            String weight, String height, String bmi, String spo2) { }

    public static ThongTin loadContext(Integer pid, Integer vid, String activePatientName) {
        String patName = activePatientName, phone = "", cccd = "", issued = "", place = "", bhyt = "";
        String famName = "", famPhone = "", authStatus = "Chưa xác thực", authNote = "", recNote = "";
        boolean priority = false;
        String pulse = "", temp = "", sys = "", dia = "", resp = "", weight = "", height = "", bmi = "", spo2 = "";

        try (Connection conn = SqlConnection.getConnection()) {
            if (pid != null && pid > 0) {
                String pSql = "SELECT ISNULL(ho + N' ' + ten, N''), ISNULL(dienThoai, ''), ISNULL(soCCCD, ''), "
                        + "ngayCapCCCD, ISNULL(noiCapCCCD, N''), ISNULL(nguoiLienHeTen, N''), ISNULL(nguoiLienHeDienThoai, ''), "
                        + "ISNULL((SELECT TOP 1 soBaoHiem FROM dbo.BaoHiem WHERE maBenhNhan = b.id AND isDeleted = 0 ORDER BY ngayHetHan DESC, id DESC), '') "
                        + "FROM dbo.BenhNhan b WHERE b.id = ? AND b.isDeleted = 0";
                try (PreparedStatement ps = conn.prepareStatement(pSql)) {
                    ps.setInt(1, pid);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            patName = rs.getString(1);
                            phone = rs.getString(2);
                            cccd = rs.getString(3);
                            Date d = rs.getDate(4);
                            issued = d != null ? d.toString() : "";
                            place = rs.getString(5);
                            famName = rs.getString(6);
                            famPhone = rs.getString(7);
                            bhyt = rs.getString(8);
                        }
                    }
                }
            }
            if (vid != null && vid > 0) {
                String vSql = "SELECT ISNULL(ghiChuTiepDon, N''), ISNULL(uuTienTiepDon, 0), "
                        + "ISNULL(xacThucTrangThai, N'Chưa xác thực'), ISNULL(xacThucGhiChu, N'') "
                        + "FROM dbo.LuotKham WHERE id = ? AND isDeleted = 0";
                try (PreparedStatement ps = conn.prepareStatement(vSql)) {
                    ps.setInt(1, vid);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            recNote = rs.getString(1);
                            priority = rs.getBoolean(2);
                            String st = rs.getString(3);
                            if (!st.isBlank()) authStatus = st;
                            authNote = rs.getString(4);
                        }
                    }
                }
                String sSql = "SELECT TOP 1 mach, nhietDo, huyetApTamThu, huyetApTamTruong, nhipTho, canNang, chieuCao, bmi, spo2 "
                        + "FROM dbo.SinhHieu WHERE maLuotKham = ? AND isDeleted = 0 ORDER BY id DESC";
                try (PreparedStatement ps = conn.prepareStatement(sSql)) {
                    ps.setInt(1, vid);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            pulse = str(rs.getObject(1));
                            temp = str(rs.getObject(2));
                            sys = str(rs.getObject(3));
                            dia = str(rs.getObject(4));
                            resp = str(rs.getObject(5));
                            weight = str(rs.getObject(6));
                            height = str(rs.getObject(7));
                            bmi = str(rs.getObject(8));
                            spo2 = str(rs.getObject(9));
                        }
                    }
                }
            }
        } catch (SQLException error) {
            throw new IllegalStateException("Không thể tải thông tin tiếp đón.", error);
        }
        return new ThongTin(patName, phone, cccd, issued, place, bhyt, famName, famPhone, authStatus,
                authNote, recNote, priority, pulse, temp, sys, dia, resp, weight, height, bmi, spo2);
    }

    public static void saveVitalSigns(int vid, String pulse, String temp, String sys, String dia, String resp,
                                      String weight, String height, String bmi, String spo2) throws SQLException {
        try (Connection conn = SqlConnection.getConnection()) {
            Integer existingId = null;
            try (PreparedStatement chk = conn.prepareStatement("SELECT TOP 1 id FROM dbo.SinhHieu WHERE maLuotKham = ? AND isDeleted = 0 ORDER BY id DESC")) {
                chk.setInt(1, vid);
                try (ResultSet rs = chk.executeQuery()) {
                    if (rs.next()) existingId = rs.getInt(1);
                }
            }
            String sql = existingId != null
                    ? "UPDATE dbo.SinhHieu SET mach=?, nhietDo=?, huyetApTamThu=?, huyetApTamTruong=?, nhipTho=?, canNang=?, chieuCao=?, bmi=?, spo2=?, updatedAt=GETDATE() WHERE id=?"
                    : "INSERT INTO dbo.SinhHieu (mach, nhietDo, huyetApTamThu, huyetApTamTruong, nhipTho, canNang, chieuCao, bmi, spo2, maLuotKham) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                setInt(ps, 1, pulse);
                setDec(ps, 2, temp);
                setInt(ps, 3, sys);
                setInt(ps, 4, dia);
                setInt(ps, 5, resp);
                setDec(ps, 6, weight);
                setDec(ps, 7, height);
                setDec(ps, 8, bmi);
                setDec(ps, 9, spo2);
                ps.setInt(10, existingId != null ? existingId : vid);
                ps.executeUpdate();
            }
        }
    }

    public static void saveFamily(int pid, String name, String phone) throws SQLException {
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE dbo.BenhNhan SET nguoiLienHeTen = ?, nguoiLienHeDienThoai = ?, updatedAt = GETDATE() WHERE id = ? AND isDeleted = 0")) {
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.setInt(3, pid);
            ps.executeUpdate();
        }
    }

    public static void saveVerification(int vid, String status, String note) throws SQLException {
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE dbo.LuotKham SET xacThucTrangThai = ?, xacThucGhiChu = ?, updatedAt = GETDATE() WHERE id = ? AND isDeleted = 0")) {
            ps.setString(1, status);
            ps.setString(2, note);
            ps.setInt(3, vid);
            ps.executeUpdate();
        }
    }

    public static void saveNotes(int vid, String note, boolean priority) throws SQLException {
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE dbo.LuotKham SET ghiChuTiepDon = ?, uuTienTiepDon = ?, updatedAt = GETDATE() WHERE id = ? AND isDeleted = 0")) {
            ps.setString(1, note);
            ps.setBoolean(2, priority);
            ps.setInt(3, vid);
            ps.executeUpdate();
        }
    }

    private static String str(Object o) { return o == null ? "" : o.toString(); }

    private static void setInt(PreparedStatement ps, int idx, String raw) throws SQLException {
        String s = raw == null ? "" : raw.trim();
        if (s.isEmpty()) ps.setNull(idx, Types.INTEGER);
        else ps.setInt(idx, Integer.parseInt(s));
    }

    private static void setDec(PreparedStatement ps, int idx, String raw) throws SQLException {
        String s = raw == null ? "" : raw.trim().replace(',', '.');
        if (s.isEmpty()) ps.setNull(idx, Types.DECIMAL);
        else ps.setBigDecimal(idx, new BigDecimal(s));
    }
}
