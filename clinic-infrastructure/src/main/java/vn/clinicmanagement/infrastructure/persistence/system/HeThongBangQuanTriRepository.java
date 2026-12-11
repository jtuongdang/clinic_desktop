package vn.clinicmanagement.infrastructure.persistence.system;

import vn.clinicmanagement.infrastructure.persistence.CoSoDuLieuKetNoi;

import java.sql.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class HeThongBangQuanTriRepository {
    private HeThongBangQuanTriRepository() {}

    public static List<Object[]> loadCatalog(String itemName) throws SQLException {
        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = CoSoDuLieuKetNoi.getConnection();
             PreparedStatement ps = conn.prepareStatement(queryFor(itemName));
             ResultSet rs = ps.executeQuery()) {
            int colCount = rs.getMetaData().getColumnCount();
            while (rs.next()) {
                Object[] row = new Object[colCount];
                for (int i = 0; i < colCount; i++) {
                    row[i] = Objects.toString(rs.getObject(i + 1), "");
                }
                rows.add(row);
            }
        }
        return rows;
    }

    private static String queryFor(String name) {
        return switch (name) {
            case "Danh Sách Cơ Sở Y Tế Phân Tán" ->
                    "SELECT id, tenCoSo, ISNULL(loaiCoSo,''), ISNULL(diaChi,''), ISNULL(dienThoai,''), "
                    + "CASE WHEN hoatDong = 1 THEN N'Hoạt động' ELSE N'Ngừng' END FROM dbo.CoSo WHERE isDeleted = 0 ORDER BY id";
            case "Danh Sách Khoa" ->
                    "SELECT k.id, k.tenKhoa, ISNULL(c.tenCoSo,''), "
                    + "CASE WHEN k.hoatDong = 1 THEN N'Hoạt động' ELSE N'Ngừng' END "
                    + "FROM dbo.Khoa k LEFT JOIN dbo.CoSo c ON c.id = k.maCoSo WHERE k.isDeleted = 0 ORDER BY c.id, k.tenKhoa";
            case "Danh Sách Phòng" ->
                    "SELECT p.id, p.tenPhong, ISNULL(k.tenKhoa,''), ISNULL(p.viTri,''), "
                    + "CASE WHEN p.hoatDong = 1 THEN N'Hoạt động' ELSE N'Ngừng' END "
                    + "FROM dbo.PhongKham p LEFT JOIN dbo.Khoa k ON k.id = p.maKhoa WHERE p.isDeleted = 0 ORDER BY k.tenKhoa, p.tenPhong";
            case "Danh Sách Phòng Lưu Thuốc" ->
                    "SELECT k.id, k.tenKho, ISNULL(k.loaiKho,''), ISNULL(c.tenCoSo,''), ISNULL(k.trangThai,'') "
                    + "FROM dbo.Kho k LEFT JOIN dbo.CoSo c ON c.id = k.maCoSo WHERE k.isDeleted = 0 ORDER BY c.id, k.tenKho";
            case "Danh Sách Thuốc Bán Lẻ" ->
                    "SELECT id, maItem, tenItem, ISNULL(donViCoBan,''), ISNULL(giaBanMacDinh,0), "
                    + "CASE WHEN hoatDong = 1 THEN N'Hoạt động' ELSE N'Ngừng' END "
                    + "FROM dbo.Item WHERE isDeleted = 0 AND loaiItem = 'THUOC' ORDER BY tenItem";
            default ->
                    "SELECT id, maItem, tenItem, ISNULL(loaiItem,''), ISNULL(donViCoBan,''), ISNULL(giaBanMacDinh,0), "
                    + "CASE WHEN hoatDong = 1 THEN N'Hoạt động' ELSE N'Ngừng' END "
                    + "FROM dbo.Item WHERE isDeleted = 0 ORDER BY loaiItem, tenItem";
        };
    }

    public static List<Object[]> loadAttendance() {
        List<Object[]> shiftRows = new ArrayList<>();
        String sql = "SELECT TOP 50 nv.ho + ' ' + nv.ten AS hoTen, ct.tenCa, k.tenKhoa, cc.thoiGianCheckIn, cc.thoiGianCheckOut, cc.trangThai "
                + "FROM dbo.ChamCong cc "
                + "JOIN dbo.LichLamViec llv ON llv.id = cc.maLichLamViec "
                + "JOIN dbo.NhanVien nv ON nv.id = llv.maNhanVien "
                + "JOIN dbo.CaTruc ct ON ct.id = llv.maCaTruc "
                + "LEFT JOIN dbo.Khoa k ON k.id = llv.maKhoa "
                + "WHERE cc.isDeleted = 0 ORDER BY cc.id DESC";
        try (Connection conn = CoSoDuLieuKetNoi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            while (rs.next()) {
                Timestamp inTs = rs.getTimestamp("thoiGianCheckIn");
                Timestamp outTs = rs.getTimestamp("thoiGianCheckOut");
                shiftRows.add(new Object[]{
                        "Ca Làm Việc",
                        Objects.toString(rs.getString("hoTen"), ""),
                        Objects.toString(rs.getString("tenCa"), ""),
                        Objects.toString(rs.getString("tenKhoa"), ""),
                        inTs != null ? inTs.toLocalDateTime().format(dtFmt) : "",
                        outTs != null ? outTs.toLocalDateTime().format(dtFmt) : "Đang trong ca",
                        Objects.toString(rs.getString("trangThai"), "")
                });
            }
        } catch (Exception ignored) {
        }
        return shiftRows;
    }
}
