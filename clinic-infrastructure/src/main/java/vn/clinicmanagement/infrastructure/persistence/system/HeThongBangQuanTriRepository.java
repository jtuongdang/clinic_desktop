package vn.clinicmanagement.infrastructure.persistence.system;

import vn.clinicmanagement.infrastructure.persistence.SqlConnection;

import java.sql.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class HeThongBangQuanTriRepository {
    private HeThongBangQuanTriRepository() {}

    public record OptionItem(int id, String name) {
        @Override public String toString() { return name; }
    }

    public record DepartmentRecord(int id, int facilityId, String name, String description, boolean active) {}

    public record RoomRecord(int id, int departmentId, String name, String location, boolean active) {}

    public record WarehouseRecord(int id, int facilityId, String name, String type, Integer managerId, boolean active) {}

    public static List<OptionItem> listFacilities() throws SQLException {
        List<OptionItem> cacPhanTu = new ArrayList<>();
        String sql = "SELECT id, tenCoSo FROM dbo.CoSo WHERE isDeleted = 0 ORDER BY id";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql);
             ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) {
                cacPhanTu.add(new OptionItem(ketQuaTruyVan.getInt(1), Objects.toString(ketQuaTruyVan.getString(2), "")));
            }
        }
        return cacPhanTu;
    }

    public static List<OptionItem> listDepartments() throws SQLException {
        List<OptionItem> cacPhanTu = new ArrayList<>();
        String sql = "SELECT k.id, k.tenKhoa, ISNULL(c.tenCoSo, '') "
                + "FROM dbo.Khoa k LEFT JOIN dbo.CoSo c ON c.id = k.maCoSo "
                + "WHERE k.isDeleted = 0 ORDER BY c.id, k.tenKhoa";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql);
             ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) {
                String tenKhoa2 = Objects.toString(ketQuaTruyVan.getString(2), "").trim();
                String tenCoSo2 = Objects.toString(ketQuaTruyVan.getString(3), "").trim();
                String nhan = tenCoSo2.isEmpty() ? tenKhoa2 : tenKhoa2 + " — " + tenCoSo2;
                cacPhanTu.add(new OptionItem(ketQuaTruyVan.getInt(1), nhan));
            }
        }
        return cacPhanTu;
    }

    public static DepartmentRecord findDepartment(int id) throws SQLException {
        String sql = "SELECT id, maCoSo, tenKhoa, ISNULL(moTa, ''), hoatDong FROM dbo.Khoa WHERE id = ? AND isDeleted = 0";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, id);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (ketQuaTruyVan.next()) {
                    return new DepartmentRecord(
                            ketQuaTruyVan.getInt(1),
                            ketQuaTruyVan.getInt(2),
                            Objects.toString(ketQuaTruyVan.getString(3), ""),
                            Objects.toString(ketQuaTruyVan.getString(4), ""),
                            ketQuaTruyVan.getBoolean(5));
                }
            }
        }
        return null;
    }

    public static int saveDepartment(Integer id, int facilityId, String name, String description, boolean active, Integer actorId)
            throws SQLException {
        String tenDaLamSach = name == null ? "" : name.trim();
        if (tenDaLamSach.isEmpty()) throw new IllegalArgumentException("Vui lòng nhập Tên Khoa.");
        if (tenDaLamSach.length() > 255) throw new IllegalArgumentException("Tên Khoa tối đa 255 ký tự.");
        if (facilityId <= 0) throw new IllegalArgumentException("Vui lòng chọn Cơ Sở.");
        String daLamSachMoTa = description == null ? "" : description.trim();
        if (daLamSachMoTa.length() > 500) daLamSachMoTa = daLamSachMoTa.substring(0, 500);

        try (Connection ketNoi = SqlConnection.getConnection()) {
            if (id == null || id <= 0) {
                String sql = "INSERT INTO dbo.Khoa (maCoSo, tenKhoa, moTa, hoatDong, createdBy) "
                        + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
                    lenhTruyVan.setInt(1, facilityId);
                    lenhTruyVan.setString(2, tenDaLamSach);
                    lenhTruyVan.setString(3, daLamSachMoTa.isEmpty() ? null : daLamSachMoTa);
                    lenhTruyVan.setBoolean(4, active);
                    if (actorId != null && actorId > 0) lenhTruyVan.setInt(5, actorId);
                    else lenhTruyVan.setNull(5, Types.INTEGER);
                    try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        return ketQuaTruyVan.next() ? ketQuaTruyVan.getInt(1) : 0;
                    }
                }
            } else {
                String sql = "UPDATE dbo.Khoa SET maCoSo = ?, tenKhoa = ?, moTa = ?, hoatDong = ?, "
                        + "updatedAt = SYSDATETIME(), updatedBy = ?, version = version + 1 "
                        + "WHERE id = ? AND isDeleted = 0";
                try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
                    lenhTruyVan.setInt(1, facilityId);
                    lenhTruyVan.setString(2, tenDaLamSach);
                    lenhTruyVan.setString(3, daLamSachMoTa.isEmpty() ? null : daLamSachMoTa);
                    lenhTruyVan.setBoolean(4, active);
                    if (actorId != null && actorId > 0) lenhTruyVan.setInt(5, actorId);
                    else lenhTruyVan.setNull(5, Types.INTEGER);
                    lenhTruyVan.setInt(6, id);
                    if (lenhTruyVan.executeUpdate() != 1) {
                        throw new SQLException("Không tìm thấy Khoa #" + id + " để cập nhật.");
                    }
                    return id;
                }
            }
        }
    }

    public static void setDepartmentActive(int id, boolean active, Integer actorId) throws SQLException {
        String sql = "UPDATE dbo.Khoa SET hoatDong = ?, updatedAt = SYSDATETIME(), updatedBy = ?, version = version + 1 "
                + "WHERE id = ? AND isDeleted = 0";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
            lenhTruyVan.setBoolean(1, active);
            if (actorId != null && actorId > 0) lenhTruyVan.setInt(2, actorId);
            else lenhTruyVan.setNull(2, Types.INTEGER);
            lenhTruyVan.setInt(3, id);
            if (lenhTruyVan.executeUpdate() != 1) {
                throw new SQLException("Không tìm thấy Khoa #" + id + ".");
            }
        }
    }

    public static RoomRecord findRoom(int id) throws SQLException {
        String sql = "SELECT id, maKhoa, tenPhong, ISNULL(viTri, ''), hoatDong FROM dbo.PhongKham WHERE id = ? AND isDeleted = 0";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, id);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (ketQuaTruyVan.next()) {
                    return new RoomRecord(
                            ketQuaTruyVan.getInt(1),
                            ketQuaTruyVan.getInt(2),
                            Objects.toString(ketQuaTruyVan.getString(3), ""),
                            Objects.toString(ketQuaTruyVan.getString(4), ""),
                            ketQuaTruyVan.getBoolean(5));
                }
            }
        }
        return null;
    }

    public static int saveRoom(Integer id, int departmentId, String name, String location, boolean active, Integer actorId)
            throws SQLException {
        String tenDaLamSach = name == null ? "" : name.trim();
        if (tenDaLamSach.isEmpty()) throw new IllegalArgumentException("Vui lòng nhập Tên Phòng.");
        if (tenDaLamSach.length() > 255) throw new IllegalArgumentException("Tên Phòng tối đa 255 ký tự.");
        if (departmentId <= 0) throw new IllegalArgumentException("Vui lòng chọn Khoa.");
        String daLamSachLoc = location == null ? "" : location.trim();
        if (daLamSachLoc.length() > 255) daLamSachLoc = daLamSachLoc.substring(0, 255);

        try (Connection ketNoi = SqlConnection.getConnection()) {
            if (id == null || id <= 0) {
                String sql = "INSERT INTO dbo.PhongKham (maKhoa, tenPhong, viTri, hoatDong, createdBy) "
                        + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
                    lenhTruyVan.setInt(1, departmentId);
                    lenhTruyVan.setString(2, tenDaLamSach);
                    lenhTruyVan.setString(3, daLamSachLoc.isEmpty() ? null : daLamSachLoc);
                    lenhTruyVan.setBoolean(4, active);
                    if (actorId != null && actorId > 0) lenhTruyVan.setInt(5, actorId);
                    else lenhTruyVan.setNull(5, Types.INTEGER);
                    try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        return ketQuaTruyVan.next() ? ketQuaTruyVan.getInt(1) : 0;
                    }
                }
            } else {
                String sql = "UPDATE dbo.PhongKham SET maKhoa = ?, tenPhong = ?, viTri = ?, hoatDong = ?, "
                        + "updatedAt = SYSDATETIME(), updatedBy = ?, version = version + 1 "
                        + "WHERE id = ? AND isDeleted = 0";
                try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
                    lenhTruyVan.setInt(1, departmentId);
                    lenhTruyVan.setString(2, tenDaLamSach);
                    lenhTruyVan.setString(3, daLamSachLoc.isEmpty() ? null : daLamSachLoc);
                    lenhTruyVan.setBoolean(4, active);
                    if (actorId != null && actorId > 0) lenhTruyVan.setInt(5, actorId);
                    else lenhTruyVan.setNull(5, Types.INTEGER);
                    lenhTruyVan.setInt(6, id);
                    if (lenhTruyVan.executeUpdate() != 1) {
                        throw new SQLException("Không tìm thấy Phòng #" + id + " để cập nhật.");
                    }
                    return id;
                }
            }
        }
    }

    public static void setRoomActive(int id, boolean active, Integer actorId) throws SQLException {
        String sql = "UPDATE dbo.PhongKham SET hoatDong = ?, updatedAt = SYSDATETIME(), updatedBy = ?, version = version + 1 "
                + "WHERE id = ? AND isDeleted = 0";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
            lenhTruyVan.setBoolean(1, active);
            if (actorId != null && actorId > 0) lenhTruyVan.setInt(2, actorId);
            else lenhTruyVan.setNull(2, Types.INTEGER);
            lenhTruyVan.setInt(3, id);
            if (lenhTruyVan.executeUpdate() != 1) {
                throw new SQLException("Không tìm thấy Phòng #" + id + ".");
            }
        }
    }

    public static List<OptionItem> listEmployees() throws SQLException {
        List<OptionItem> cacPhanTu = new ArrayList<>();
        cacPhanTu.add(new OptionItem(0, "(Không chỉ định)"));
        String sql = "SELECT id, LTRIM(RTRIM(ISNULL(ho, '') + ' ' + ISNULL(ten, ''))) AS hoTen "
                + "FROM dbo.NhanVien WHERE isDeleted = 0 ORDER BY ho, ten, id";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql);
             ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) {
                String hoTen2 = Objects.toString(ketQuaTruyVan.getString(2), "").trim();
                cacPhanTu.add(new OptionItem(ketQuaTruyVan.getInt(1), hoTen2.isEmpty() ? "NV #" + ketQuaTruyVan.getInt(1) : hoTen2));
            }
        }
        return cacPhanTu;
    }

    public static WarehouseRecord findWarehouse(int id) throws SQLException {
        String sql = "SELECT id, maCoSo, tenKho, ISNULL(loaiKho, 'KHO_LE'), maNguoiPhuTrach, ISNULL(trangThai, 'HOAT_DONG') "
                + "FROM dbo.Kho WHERE id = ? AND isDeleted = 0";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, id);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (ketQuaTruyVan.next()) {
                    Object mgrObj = ketQuaTruyVan.getObject(5);
                    Integer mgrId = mgrObj instanceof Number n ? n.intValue() : null;
                    String trangThai2 = Objects.toString(ketQuaTruyVan.getString(6), "HOAT_DONG");
                    return new WarehouseRecord(
                            ketQuaTruyVan.getInt(1),
                            ketQuaTruyVan.getInt(2),
                            Objects.toString(ketQuaTruyVan.getString(3), ""),
                            Objects.toString(ketQuaTruyVan.getString(4), "KHO_LE"),
                            mgrId,
                            "HOAT_DONG".equalsIgnoreCase(trangThai2));
                }
            }
        }
        return null;
    }

    public static int saveWarehouse(Integer id, int facilityId, String name, String type, Integer managerId, boolean active, Integer actorId)
            throws SQLException {
        String tenDaLamSach = name == null ? "" : name.trim();
        if (tenDaLamSach.isEmpty()) throw new IllegalArgumentException("Vui lòng nhập Tên Kho.");
        if (tenDaLamSach.length() > 255) throw new IllegalArgumentException("Tên Kho tối đa 255 ký tự.");
        if (facilityId <= 0) throw new IllegalArgumentException("Vui lòng chọn Cơ Sở.");
        String loaiDaLamSach = type == null || type.trim().isEmpty() ? "KHO_LE" : type.trim();
        if (loaiDaLamSach.length() > 50) loaiDaLamSach = loaiDaLamSach.substring(0, 50);
        String trangThai2 = active ? "HOAT_DONG" : "NGUNG_HOAT_DONG";

        try (Connection ketNoi = SqlConnection.getConnection()) {
            if (id == null || id <= 0) {
                String sql = "INSERT INTO dbo.Kho (maCoSo, tenKho, loaiKho, trangThai, maNguoiPhuTrach, createdBy) "
                        + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?)";
                try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
                    lenhTruyVan.setInt(1, facilityId);
                    lenhTruyVan.setString(2, tenDaLamSach);
                    lenhTruyVan.setString(3, loaiDaLamSach);
                    lenhTruyVan.setString(4, trangThai2);
                    if (managerId != null && managerId > 0) lenhTruyVan.setInt(5, managerId);
                    else lenhTruyVan.setNull(5, Types.INTEGER);
                    if (actorId != null && actorId > 0) lenhTruyVan.setInt(6, actorId);
                    else lenhTruyVan.setNull(6, Types.INTEGER);
                    try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        return ketQuaTruyVan.next() ? ketQuaTruyVan.getInt(1) : 0;
                    }
                }
            } else {
                String sql = "UPDATE dbo.Kho SET maCoSo = ?, tenKho = ?, loaiKho = ?, trangThai = ?, maNguoiPhuTrach = ?, "
                        + "updatedAt = SYSDATETIME(), updatedBy = ?, version = version + 1 "
                        + "WHERE id = ? AND isDeleted = 0";
                try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
                    lenhTruyVan.setInt(1, facilityId);
                    lenhTruyVan.setString(2, tenDaLamSach);
                    lenhTruyVan.setString(3, loaiDaLamSach);
                    lenhTruyVan.setString(4, trangThai2);
                    if (managerId != null && managerId > 0) lenhTruyVan.setInt(5, managerId);
                    else lenhTruyVan.setNull(5, Types.INTEGER);
                    if (actorId != null && actorId > 0) lenhTruyVan.setInt(6, actorId);
                    else lenhTruyVan.setNull(6, Types.INTEGER);
                    lenhTruyVan.setInt(7, id);
                    if (lenhTruyVan.executeUpdate() != 1) {
                        throw new SQLException("Không tìm thấy Kho #" + id + " để cập nhật.");
                    }
                    return id;
                }
            }
        }
    }

    public static void setWarehouseActive(int id, boolean active, Integer actorId) throws SQLException {
        String trangThai2 = active ? "HOAT_DONG" : "NGUNG_HOAT_DONG";
        String sql = "UPDATE dbo.Kho SET trangThai = ?, updatedAt = SYSDATETIME(), updatedBy = ?, version = version + 1 "
                + "WHERE id = ? AND isDeleted = 0";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
            lenhTruyVan.setString(1, trangThai2);
            if (actorId != null && actorId > 0) lenhTruyVan.setInt(2, actorId);
            else lenhTruyVan.setNull(2, Types.INTEGER);
            lenhTruyVan.setInt(3, id);
            if (lenhTruyVan.executeUpdate() != 1) {
                throw new SQLException("Không tìm thấy Kho #" + id + ".");
            }
        }
    }

    public static List<Object[]> loadCatalog(String itemName) throws SQLException {
        List<Object[]> cacDong = new ArrayList<>();
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(queryFor(itemName));
             ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            int soLuongCot = ketQuaTruyVan.getMetaData().getColumnCount();
            while (ketQuaTruyVan.next()) {
                Object[] dong = new Object[soLuongCot];
                for (int i = 0; i < soLuongCot; i++) {
                    dong[i] = Objects.toString(ketQuaTruyVan.getObject(i + 1), "");
                }
                cacDong.add(dong);
            }
        }
        return cacDong;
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
        List<Object[]> cacDongCaTruc = new ArrayList<>();
        String sql = "SELECT TOP 50 nv.ho + ' ' + nv.ten AS hoTen, ct.tenCa, k.tenKhoa, cc.thoiGianCheckIn, cc.thoiGianCheckOut, cc.trangThai "
                + "FROM dbo.ChamCong cc "
                + "JOIN dbo.LichLamViec llv ON llv.id = cc.maLichLamViec "
                + "JOIN dbo.NhanVien nv ON nv.id = llv.maNhanVien "
                + "JOIN dbo.CaTruc ct ON ct.id = llv.maCaTruc "
                + "LEFT JOIN dbo.Khoa k ON k.id = llv.maKhoa "
                + "WHERE cc.isDeleted = 0 ORDER BY cc.id DESC";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql);
             ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            while (ketQuaTruyVan.next()) {
                Timestamp inTs = ketQuaTruyVan.getTimestamp("thoiGianCheckIn");
                Timestamp thoiDiemRaCa = ketQuaTruyVan.getTimestamp("thoiGianCheckOut");
                cacDongCaTruc.add(new Object[]{
                        "Ca Làm Việc",
                        Objects.toString(ketQuaTruyVan.getString("hoTen"), ""),
                        Objects.toString(ketQuaTruyVan.getString("tenCa"), ""),
                        Objects.toString(ketQuaTruyVan.getString("tenKhoa"), ""),
                        inTs != null ? inTs.toLocalDateTime().format(dtFmt) : "",
                        thoiDiemRaCa != null ? thoiDiemRaCa.toLocalDateTime().format(dtFmt) : "Đang trong ca",
                        Objects.toString(ketQuaTruyVan.getString("trangThai"), "")
                });
            }
        } catch (Exception ignored) {
        }
        return cacDongCaTruc;
    }
}
