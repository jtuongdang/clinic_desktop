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
        List<OptionItem> items = new ArrayList<>();
        String sql = "SELECT id, tenCoSo FROM dbo.CoSo WHERE isDeleted = 0 ORDER BY id";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(new OptionItem(rs.getInt(1), Objects.toString(rs.getString(2), "")));
            }
        }
        return items;
    }

    public static List<OptionItem> listDepartments() throws SQLException {
        List<OptionItem> items = new ArrayList<>();
        String sql = "SELECT k.id, k.tenKhoa, ISNULL(c.tenCoSo, '') "
                + "FROM dbo.Khoa k LEFT JOIN dbo.CoSo c ON c.id = k.maCoSo "
                + "WHERE k.isDeleted = 0 ORDER BY c.id, k.tenKhoa";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String deptName = Objects.toString(rs.getString(2), "").trim();
                String facName = Objects.toString(rs.getString(3), "").trim();
                String label = facName.isEmpty() ? deptName : deptName + " — " + facName;
                items.add(new OptionItem(rs.getInt(1), label));
            }
        }
        return items;
    }

    public static DepartmentRecord findDepartment(int id) throws SQLException {
        String sql = "SELECT id, maCoSo, tenKhoa, ISNULL(moTa, ''), hoatDong FROM dbo.Khoa WHERE id = ? AND isDeleted = 0";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new DepartmentRecord(
                            rs.getInt(1),
                            rs.getInt(2),
                            Objects.toString(rs.getString(3), ""),
                            Objects.toString(rs.getString(4), ""),
                            rs.getBoolean(5));
                }
            }
        }
        return null;
    }

    public static int saveDepartment(Integer id, int facilityId, String name, String description, boolean active, Integer actorId)
            throws SQLException {
        String cleanName = name == null ? "" : name.trim();
        if (cleanName.isEmpty()) throw new IllegalArgumentException("Vui lòng nhập Tên Khoa.");
        if (cleanName.length() > 255) throw new IllegalArgumentException("Tên Khoa tối đa 255 ký tự.");
        if (facilityId <= 0) throw new IllegalArgumentException("Vui lòng chọn Cơ Sở.");
        String cleanDesc = description == null ? "" : description.trim();
        if (cleanDesc.length() > 500) cleanDesc = cleanDesc.substring(0, 500);

        try (Connection conn = SqlConnection.getConnection()) {
            if (id == null || id <= 0) {
                String sql = "INSERT INTO dbo.Khoa (maCoSo, tenKhoa, moTa, hoatDong, createdBy) "
                        + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, facilityId);
                    ps.setString(2, cleanName);
                    ps.setString(3, cleanDesc.isEmpty() ? null : cleanDesc);
                    ps.setBoolean(4, active);
                    if (actorId != null && actorId > 0) ps.setInt(5, actorId);
                    else ps.setNull(5, Types.INTEGER);
                    try (ResultSet rs = ps.executeQuery()) {
                        return rs.next() ? rs.getInt(1) : 0;
                    }
                }
            } else {
                String sql = "UPDATE dbo.Khoa SET maCoSo = ?, tenKhoa = ?, moTa = ?, hoatDong = ?, "
                        + "updatedAt = SYSDATETIME(), updatedBy = ?, version = version + 1 "
                        + "WHERE id = ? AND isDeleted = 0";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, facilityId);
                    ps.setString(2, cleanName);
                    ps.setString(3, cleanDesc.isEmpty() ? null : cleanDesc);
                    ps.setBoolean(4, active);
                    if (actorId != null && actorId > 0) ps.setInt(5, actorId);
                    else ps.setNull(5, Types.INTEGER);
                    ps.setInt(6, id);
                    if (ps.executeUpdate() != 1) {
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
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            if (actorId != null && actorId > 0) ps.setInt(2, actorId);
            else ps.setNull(2, Types.INTEGER);
            ps.setInt(3, id);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Không tìm thấy Khoa #" + id + ".");
            }
        }
    }

    public static RoomRecord findRoom(int id) throws SQLException {
        String sql = "SELECT id, maKhoa, tenPhong, ISNULL(viTri, ''), hoatDong FROM dbo.PhongKham WHERE id = ? AND isDeleted = 0";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new RoomRecord(
                            rs.getInt(1),
                            rs.getInt(2),
                            Objects.toString(rs.getString(3), ""),
                            Objects.toString(rs.getString(4), ""),
                            rs.getBoolean(5));
                }
            }
        }
        return null;
    }

    public static int saveRoom(Integer id, int departmentId, String name, String location, boolean active, Integer actorId)
            throws SQLException {
        String cleanName = name == null ? "" : name.trim();
        if (cleanName.isEmpty()) throw new IllegalArgumentException("Vui lòng nhập Tên Phòng.");
        if (cleanName.length() > 255) throw new IllegalArgumentException("Tên Phòng tối đa 255 ký tự.");
        if (departmentId <= 0) throw new IllegalArgumentException("Vui lòng chọn Khoa.");
        String cleanLoc = location == null ? "" : location.trim();
        if (cleanLoc.length() > 255) cleanLoc = cleanLoc.substring(0, 255);

        try (Connection conn = SqlConnection.getConnection()) {
            if (id == null || id <= 0) {
                String sql = "INSERT INTO dbo.PhongKham (maKhoa, tenPhong, viTri, hoatDong, createdBy) "
                        + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, departmentId);
                    ps.setString(2, cleanName);
                    ps.setString(3, cleanLoc.isEmpty() ? null : cleanLoc);
                    ps.setBoolean(4, active);
                    if (actorId != null && actorId > 0) ps.setInt(5, actorId);
                    else ps.setNull(5, Types.INTEGER);
                    try (ResultSet rs = ps.executeQuery()) {
                        return rs.next() ? rs.getInt(1) : 0;
                    }
                }
            } else {
                String sql = "UPDATE dbo.PhongKham SET maKhoa = ?, tenPhong = ?, viTri = ?, hoatDong = ?, "
                        + "updatedAt = SYSDATETIME(), updatedBy = ?, version = version + 1 "
                        + "WHERE id = ? AND isDeleted = 0";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, departmentId);
                    ps.setString(2, cleanName);
                    ps.setString(3, cleanLoc.isEmpty() ? null : cleanLoc);
                    ps.setBoolean(4, active);
                    if (actorId != null && actorId > 0) ps.setInt(5, actorId);
                    else ps.setNull(5, Types.INTEGER);
                    ps.setInt(6, id);
                    if (ps.executeUpdate() != 1) {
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
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            if (actorId != null && actorId > 0) ps.setInt(2, actorId);
            else ps.setNull(2, Types.INTEGER);
            ps.setInt(3, id);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Không tìm thấy Phòng #" + id + ".");
            }
        }
    }

    public static List<OptionItem> listEmployees() throws SQLException {
        List<OptionItem> items = new ArrayList<>();
        items.add(new OptionItem(0, "(Không chỉ định)"));
        String sql = "SELECT id, LTRIM(RTRIM(ISNULL(ho, '') + ' ' + ISNULL(ten, ''))) AS hoTen "
                + "FROM dbo.NhanVien WHERE isDeleted = 0 ORDER BY ho, ten, id";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String fullName = Objects.toString(rs.getString(2), "").trim();
                items.add(new OptionItem(rs.getInt(1), fullName.isEmpty() ? "NV #" + rs.getInt(1) : fullName));
            }
        }
        return items;
    }

    public static WarehouseRecord findWarehouse(int id) throws SQLException {
        String sql = "SELECT id, maCoSo, tenKho, ISNULL(loaiKho, 'KHO_LE'), maNguoiPhuTrach, ISNULL(trangThai, 'HOAT_DONG') "
                + "FROM dbo.Kho WHERE id = ? AND isDeleted = 0";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Object mgrObj = rs.getObject(5);
                    Integer mgrId = mgrObj instanceof Number n ? n.intValue() : null;
                    String status = Objects.toString(rs.getString(6), "HOAT_DONG");
                    return new WarehouseRecord(
                            rs.getInt(1),
                            rs.getInt(2),
                            Objects.toString(rs.getString(3), ""),
                            Objects.toString(rs.getString(4), "KHO_LE"),
                            mgrId,
                            "HOAT_DONG".equalsIgnoreCase(status));
                }
            }
        }
        return null;
    }

    public static int saveWarehouse(Integer id, int facilityId, String name, String type, Integer managerId, boolean active, Integer actorId)
            throws SQLException {
        String cleanName = name == null ? "" : name.trim();
        if (cleanName.isEmpty()) throw new IllegalArgumentException("Vui lòng nhập Tên Kho.");
        if (cleanName.length() > 255) throw new IllegalArgumentException("Tên Kho tối đa 255 ký tự.");
        if (facilityId <= 0) throw new IllegalArgumentException("Vui lòng chọn Cơ Sở.");
        String cleanType = type == null || type.trim().isEmpty() ? "KHO_LE" : type.trim();
        if (cleanType.length() > 50) cleanType = cleanType.substring(0, 50);
        String status = active ? "HOAT_DONG" : "NGUNG_HOAT_DONG";

        try (Connection conn = SqlConnection.getConnection()) {
            if (id == null || id <= 0) {
                String sql = "INSERT INTO dbo.Kho (maCoSo, tenKho, loaiKho, trangThai, maNguoiPhuTrach, createdBy) "
                        + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, facilityId);
                    ps.setString(2, cleanName);
                    ps.setString(3, cleanType);
                    ps.setString(4, status);
                    if (managerId != null && managerId > 0) ps.setInt(5, managerId);
                    else ps.setNull(5, Types.INTEGER);
                    if (actorId != null && actorId > 0) ps.setInt(6, actorId);
                    else ps.setNull(6, Types.INTEGER);
                    try (ResultSet rs = ps.executeQuery()) {
                        return rs.next() ? rs.getInt(1) : 0;
                    }
                }
            } else {
                String sql = "UPDATE dbo.Kho SET maCoSo = ?, tenKho = ?, loaiKho = ?, trangThai = ?, maNguoiPhuTrach = ?, "
                        + "updatedAt = SYSDATETIME(), updatedBy = ?, version = version + 1 "
                        + "WHERE id = ? AND isDeleted = 0";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, facilityId);
                    ps.setString(2, cleanName);
                    ps.setString(3, cleanType);
                    ps.setString(4, status);
                    if (managerId != null && managerId > 0) ps.setInt(5, managerId);
                    else ps.setNull(5, Types.INTEGER);
                    if (actorId != null && actorId > 0) ps.setInt(6, actorId);
                    else ps.setNull(6, Types.INTEGER);
                    ps.setInt(7, id);
                    if (ps.executeUpdate() != 1) {
                        throw new SQLException("Không tìm thấy Kho #" + id + " để cập nhật.");
                    }
                    return id;
                }
            }
        }
    }

    public static void setWarehouseActive(int id, boolean active, Integer actorId) throws SQLException {
        String status = active ? "HOAT_DONG" : "NGUNG_HOAT_DONG";
        String sql = "UPDATE dbo.Kho SET trangThai = ?, updatedAt = SYSDATETIME(), updatedBy = ?, version = version + 1 "
                + "WHERE id = ? AND isDeleted = 0";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            if (actorId != null && actorId > 0) ps.setInt(2, actorId);
            else ps.setNull(2, Types.INTEGER);
            ps.setInt(3, id);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Không tìm thấy Kho #" + id + ".");
            }
        }
    }

    public static List<Object[]> loadCatalog(String itemName) throws SQLException {
        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection();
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
        try (Connection conn = SqlConnection.getConnection();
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
