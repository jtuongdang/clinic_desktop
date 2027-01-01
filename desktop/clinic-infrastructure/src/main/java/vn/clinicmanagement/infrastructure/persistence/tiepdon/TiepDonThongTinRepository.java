package vn.clinicmanagement.infrastructure.persistence.tiepdon;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class TiepDonThongTinRepository {
    private TiepDonThongTinRepository() {}

    public record PagedPatients(List<Object[]> rows, int total) {}

    public static boolean isBenhNhanTrongCoSo(int patientId, int facilityId) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement ps = ketNoi.prepareStatement("SELECT 1 FROM dbo.BenhNhanCoSo WHERE maBenhNhan = ? AND maCoSo = ? AND isDeleted = 0")) {
            ps.setInt(1, patientId);
            ps.setInt(2, facilityId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    /** Chỉ liệt kê bệnh nhân đã đăng ký tại cơ sở đang làm việc. */
    public static PagedPatients getDanhSachBenhNhanPhanTrang(String keyword, int pageIndex, int pageSize, int facilityId) throws SQLException {
        int safePage = Math.max(1, pageIndex);
        int safeSize = Math.max(1, Math.min(500, pageSize));
        int offset = (safePage - 1) * safeSize;
        String kw = keyword == null ? "" : keyword.trim();
        boolean hasKw = !kw.isEmpty();
        String where = "WHERE b.isDeleted = 0 AND EXISTS (SELECT 1 FROM dbo.BenhNhanCoSo cs WHERE cs.maBenhNhan = b.id AND cs.maCoSo = " + facilityId + " AND cs.isDeleted = 0)" + (hasKw
                ? " AND (ISNULL(b.maBenhNhanFormat, CAST(b.id AS VARCHAR(20))) LIKE ? "
                  + "OR ISNULL(b.ho + N' ' + b.ten, N'') LIKE ? "
                  + "OR ISNULL(b.soCCCD, '') LIKE ? "
                  + "OR ISNULL(b.dienThoai, '') LIKE ? "
                  + "OR EXISTS (SELECT 1 FROM dbo.BaoHiem bh WHERE bh.maBenhNhan = b.id AND bh.isDeleted = 0 AND bh.soBaoHiem LIKE ?))"
                : "");
        String countSql = "SELECT COUNT(*) FROM dbo.BenhNhan b " + where;
        String dataSql = "SELECT b.id, ISNULL(b.maBenhNhanFormat, CAST(b.id AS VARCHAR(20))) AS maBN, "
                + "ISNULL(b.ho + N' ' + b.ten, N'') AS hoTen, b.ngaySinh, ISNULL(b.gioiTinh, '') AS gioiTinh, "
                + "ISNULL(b.soCCCD, '') AS cccd, ISNULL(b.dienThoai, '') AS sdt, "
                + "ISNULL((SELECT TOP 1 bh.soBaoHiem FROM dbo.BaoHiem bh WHERE bh.maBenhNhan = b.id AND bh.isDeleted = 0 ORDER BY bh.ngayHetHan DESC, bh.id DESC), '') AS bhyt, "
                + "ISNULL(b.diaChi, N'') AS diaChi, ISNULL(b.nguoiLienHeTen, N'') AS nlTen, ISNULL(b.nguoiLienHeDienThoai, '') AS nlSdt, "
                + "(SELECT COUNT(*) FROM dbo.LuotKham l WHERE l.maBenhNhan = b.id AND l.isDeleted = 0) AS soLuot "
                + "FROM dbo.BenhNhan b " + where + " ORDER BY b.id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
        List<Object[]> cacDong = new ArrayList<>();
        int total = 0;
        String like = "%" + kw + "%";
        try (Connection ketNoi = SqlConnection.getConnection()) {
            try (PreparedStatement psCount = ketNoi.prepareStatement(countSql)) {
                if (hasKw) {
                    for (int i = 1; i <= 5; i++) psCount.setString(i, like);
                }
                try (ResultSet rs = psCount.executeQuery()) {
                    if (rs.next()) total = rs.getInt(1);
                }
            }
            try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(dataSql)) {
                int idx = 1;
                if (hasKw) {
                    for (int i = 0; i < 5; i++) lenhTruyVan.setString(idx++, like);
                }
                lenhTruyVan.setInt(idx++, offset);
                lenhTruyVan.setInt(idx, safeSize);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    while (ketQuaTruyVan.next()) {
                        Date ngaySinh2 = ketQuaTruyVan.getDate("ngaySinh");
                        cacDong.add(new Object[]{
                                ketQuaTruyVan.getInt("id"),
                                ketQuaTruyVan.getString("maBN"),
                                ketQuaTruyVan.getString("hoTen"),
                                ngaySinh2 != null ? ngaySinh2.toString() : "",
                                ketQuaTruyVan.getString("gioiTinh"),
                                ketQuaTruyVan.getString("cccd"),
                                ketQuaTruyVan.getString("sdt"),
                                ketQuaTruyVan.getString("bhyt"),
                                ketQuaTruyVan.getString("diaChi"),
                                ketQuaTruyVan.getString("nlTen"),
                                ketQuaTruyVan.getString("nlSdt"),
                                ketQuaTruyVan.getInt("soLuot")
                        });
                    }
                }
            }
        }
        return new PagedPatients(cacDong, total);
    }

    public static List<Object[]> getDanhSachBenhNhan() throws SQLException {
        List<Object[]> cacDong = new ArrayList<>();
        String sql = "SELECT TOP 300 b.id, ISNULL(b.maBenhNhanFormat, CAST(b.id AS VARCHAR(20))) AS maBN, "
                + "ISNULL(b.ho + N' ' + b.ten, N'') AS hoTen, b.ngaySinh, ISNULL(b.gioiTinh, '') AS gioiTinh, "
                + "ISNULL(b.soCCCD, '') AS cccd, ISNULL(b.dienThoai, '') AS sdt, "
                + "ISNULL((SELECT TOP 1 bh.soBaoHiem FROM dbo.BaoHiem bh WHERE bh.maBenhNhan = b.id AND bh.isDeleted = 0 ORDER BY bh.ngayHetHan DESC, bh.id DESC), '') AS bhyt, "
                + "ISNULL(b.diaChi, N'') AS diaChi, ISNULL(b.nguoiLienHeTen, N'') AS nlTen, ISNULL(b.nguoiLienHeDienThoai, '') AS nlSdt, "
                + "(SELECT COUNT(*) FROM dbo.LuotKham l WHERE l.maBenhNhan = b.id AND l.isDeleted = 0) AS soLuot "
                + "FROM dbo.BenhNhan b WHERE b.isDeleted = 0 ORDER BY b.id DESC";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql);
             ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) {
                Date ngaySinh2 = ketQuaTruyVan.getDate("ngaySinh");
                cacDong.add(new Object[]{
                        ketQuaTruyVan.getInt("id"),
                        ketQuaTruyVan.getString("maBN"),
                        ketQuaTruyVan.getString("hoTen"),
                        ngaySinh2 != null ? ngaySinh2.toString() : "",
                        ketQuaTruyVan.getString("gioiTinh"),
                        ketQuaTruyVan.getString("cccd"),
                        ketQuaTruyVan.getString("sdt"),
                        ketQuaTruyVan.getString("bhyt"),
                        ketQuaTruyVan.getString("diaChi"),
                        ketQuaTruyVan.getString("nlTen"),
                        ketQuaTruyVan.getString("nlSdt"),
                        ketQuaTruyVan.getInt("soLuot")
                });
            }
        }
        return cacDong;
    }

    public static void saveThongTinLienHe(int patientId, String phone, String address, String contactName, String contactPhone) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                     "UPDATE dbo.BenhNhan SET dienThoai=?, diaChi=?, nguoiLienHeTen=?, nguoiLienHeDienThoai=?, updatedAt=GETDATE() WHERE id=? AND isDeleted=0")) {
            lenhTruyVan.setString(1, phone);
            lenhTruyVan.setString(2, address);
            lenhTruyVan.setString(3, contactName);
            lenhTruyVan.setString(4, contactPhone);
            lenhTruyVan.setInt(5, patientId);
            lenhTruyVan.executeUpdate();
        }
    }

    public record ThongTin(
            String patName, String phone, String cccd, String issued, String place, String bhyt,
            String famName, String famPhone, String authStatus, String authNote, String recNote,
            boolean priority, String pulse, String temp, String sys, String dia, String resp,
            String weight, String height, String bmi, String spo2) { }

    // Lay thong tin benh nhan bao hiem ghi chu va sinh hieu cua luot kham
    public static ThongTin getNguCanhTiepDon(Integer pid, Integer vid, String activePatientName) {
        String tenBenhNhan = activePatientName, soDienThoai = "", cccd = "", issued = "", viTri = "", bhyt = "";
        String tenNguoiNha = "", soDienThoaiNguoiNha = "", trangThaiXacThuc = "Chưa xác thực", ghiChuXacThuc = "", ghiChuBanGhi = "";
        boolean uuTien = false;
        String mach2 = "", temp = "", sys = "", dia = "", resp = "", trongSo = "", chieuCao2 = "", bmi = "", spo2 = "";

        try (Connection ketNoi = SqlConnection.getConnection()) {
            if (pid != null && pid > 0) {
                String pSql = "SELECT ISNULL(ho + N' ' + ten, N''), ISNULL(dienThoai, ''), ISNULL(soCCCD, ''), "
                        + "ngayCapCCCD, ISNULL(noiCapCCCD, N''), ISNULL(nguoiLienHeTen, N''), ISNULL(nguoiLienHeDienThoai, ''), "
                        + "ISNULL((SELECT TOP 1 soBaoHiem FROM dbo.BaoHiem WHERE maBenhNhan = b.id AND isDeleted = 0 ORDER BY ngayHetHan DESC, id DESC), '') "
                        + "FROM dbo.BenhNhan b WHERE b.id = ? AND b.isDeleted = 0";
                try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(pSql)) {
                    lenhTruyVan.setInt(1, pid);
                    try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        if (ketQuaTruyVan.next()) {
                            tenBenhNhan = ketQuaTruyVan.getString(1);
                            soDienThoai = ketQuaTruyVan.getString(2);
                            cccd = ketQuaTruyVan.getString(3);
                            Date d = ketQuaTruyVan.getDate(4);
                            issued = d != null ? d.toString() : "";
                            viTri = ketQuaTruyVan.getString(5);
                            tenNguoiNha = ketQuaTruyVan.getString(6);
                            soDienThoaiNguoiNha = ketQuaTruyVan.getString(7);
                            bhyt = ketQuaTruyVan.getString(8);
                        }
                    }
                }
            }
            if (vid != null && vid > 0) {
                String vSql = "SELECT ISNULL(ghiChuTiepDon, N''), ISNULL(uuTienTiepDon, 0), "
                        + "ISNULL(xacThucTrangThai, N'Chưa xác thực'), ISNULL(xacThucGhiChu, N'') "
                        + "FROM dbo.LuotKham WHERE id = ? AND isDeleted = 0";
                try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(vSql)) {
                    lenhTruyVan.setInt(1, vid);
                    try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        if (ketQuaTruyVan.next()) {
                            ghiChuBanGhi = ketQuaTruyVan.getString(1);
                            uuTien = ketQuaTruyVan.getBoolean(2);
                            String st = ketQuaTruyVan.getString(3);
                            if (!st.isBlank()) trangThaiXacThuc = st;
                            ghiChuXacThuc = ketQuaTruyVan.getString(4);
                        }
                    }
                }
                String sSql = "SELECT TOP 1 mach, nhietDo, huyetApTamThu, huyetApTamTruong, nhipTho, canNang, chieuCao, bmi, spo2 "
                        + "FROM dbo.SinhHieu WHERE maLuotKham = ? AND isDeleted = 0 ORDER BY id DESC";
                try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sSql)) {
                    lenhTruyVan.setInt(1, vid);
                    try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        if (ketQuaTruyVan.next()) {
                            mach2 = str(ketQuaTruyVan.getObject(1));
                            temp = str(ketQuaTruyVan.getObject(2));
                            sys = str(ketQuaTruyVan.getObject(3));
                            dia = str(ketQuaTruyVan.getObject(4));
                            resp = str(ketQuaTruyVan.getObject(5));
                            trongSo = str(ketQuaTruyVan.getObject(6));
                            chieuCao2 = str(ketQuaTruyVan.getObject(7));
                            bmi = str(ketQuaTruyVan.getObject(8));
                            spo2 = str(ketQuaTruyVan.getObject(9));
                        }
                    }
                }
            }
        } catch (SQLException error) {
            throw new IllegalStateException("Không thể tải thông tin tiếp đón.", error);
        }
        return new ThongTin(tenBenhNhan, soDienThoai, cccd, issued, viTri, bhyt, tenNguoiNha, soDienThoaiNguoiNha, trangThaiXacThuc,
                ghiChuXacThuc, ghiChuBanGhi, uuTien, mach2, temp, sys, dia, resp, trongSo, chieuCao2, bmi, spo2);
    }

    public static void saveSinhHieu(int vid, String pulse, String temp, String sys, String dia, String resp,
                                      String weight, String height, String bmi, String spo2) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection()) {
            Integer existingId = null;
            try (PreparedStatement chk = ketNoi.prepareStatement("SELECT TOP 1 id FROM dbo.SinhHieu WHERE maLuotKham = ? AND isDeleted = 0 ORDER BY id DESC")) {
                chk.setInt(1, vid);
                try (ResultSet ketQuaTruyVan = chk.executeQuery()) {
                    if (ketQuaTruyVan.next()) existingId = ketQuaTruyVan.getInt(1);
                }
            }
            String sql = existingId != null
                    ? "UPDATE dbo.SinhHieu SET mach=?, nhietDo=?, huyetApTamThu=?, huyetApTamTruong=?, nhipTho=?, canNang=?, chieuCao=?, bmi=?, spo2=?, updatedAt=GETDATE() WHERE id=?"
                    : "INSERT INTO dbo.SinhHieu (mach, nhietDo, huyetApTamThu, huyetApTamTruong, nhipTho, canNang, chieuCao, bmi, spo2, maLuotKham) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
                setInt(lenhTruyVan, 1, pulse);
                setDec(lenhTruyVan, 2, temp);
                setInt(lenhTruyVan, 3, sys);
                setInt(lenhTruyVan, 4, dia);
                setInt(lenhTruyVan, 5, resp);
                setDec(lenhTruyVan, 6, weight);
                setDec(lenhTruyVan, 7, height);
                setDec(lenhTruyVan, 8, bmi);
                setDec(lenhTruyVan, 9, spo2);
                lenhTruyVan.setInt(10, existingId != null ? existingId : vid);
                lenhTruyVan.executeUpdate();
            }
        }
    }

    public static void saveThongTinNguoiThan(int pid, String name, String phone) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                     "UPDATE dbo.BenhNhan SET nguoiLienHeTen = ?, nguoiLienHeDienThoai = ?, updatedAt = GETDATE() WHERE id = ? AND isDeleted = 0")) {
            lenhTruyVan.setString(1, name);
            lenhTruyVan.setString(2, phone);
            lenhTruyVan.setInt(3, pid);
            lenhTruyVan.executeUpdate();
        }
    }

    public static void saveTrangThaiXacThucLuotKham(int vid, String status, String note) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                     "UPDATE dbo.LuotKham SET xacThucTrangThai = ?, xacThucGhiChu = ?, updatedAt = GETDATE() WHERE id = ? AND isDeleted = 0")) {
            lenhTruyVan.setString(1, status);
            lenhTruyVan.setString(2, note);
            lenhTruyVan.setInt(3, vid);
            lenhTruyVan.executeUpdate();
        }
    }

    public static void saveGhiChuVaUuTienTiepDon(int vid, String note, boolean priority) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                     "UPDATE dbo.LuotKham SET ghiChuTiepDon = ?, uuTienTiepDon = ?, updatedAt = GETDATE() WHERE id = ? AND isDeleted = 0")) {
            lenhTruyVan.setString(1, note);
            lenhTruyVan.setBoolean(2, priority);
            lenhTruyVan.setInt(3, vid);
            lenhTruyVan.executeUpdate();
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
