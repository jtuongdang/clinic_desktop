package vn.clinicmanagement.infrastructure.persistence.catalog;

import vn.clinicmanagement.application.catalog.DanhMucConnection;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Repository JDBC cho phân hệ Quản Lý Danh Mục Dùng Chung.
 */
public final class DanhMucRepository implements DanhMucConnection {

    private final JdbcConnectionProvider connections;
    private final DecimalFormat currencyFormatter = new DecimalFormat("#,###");

    public DanhMucRepository(JdbcConnectionProvider connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    /** Đọc danh sách dòng hiển thị theo nhóm danh mục và từ khóa tìm kiếm. */
    @Override
    public List<Object[]> fetchRows(int categoryIndex, String keyword) {
        String kw = keyword == null ? "" : keyword.trim().toLowerCase();
        List<Object[]> result = new ArrayList<>();
        try (var lease = connections.acquire()) {
            Connection conn = lease.connection();
            switch (categoryIndex) {
                case 0 -> {
                    String sql = "SELECT maICD, tenBenh, moTa, hoatDong FROM ICD WHERE isDeleted = 0"
                            + (kw.isBlank() ? "" : " AND (LOWER(maICD) LIKE ? OR LOWER(tenBenh) LIKE ? OR LOWER(moTa) LIKE ?)")
                            + " ORDER BY maICD";
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        if (!kw.isBlank()) {
                            String p = "%" + kw + "%";
                            ps.setString(1, p);
                            ps.setString(2, p);
                            ps.setString(3, p);
                        }
                        try (ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                result.add(new Object[]{
                                        rs.getString("maICD"),
                                        rs.getString("tenBenh"),
                                        rs.getString("moTa") != null ? rs.getString("moTa") : "",
                                        rs.getBoolean("hoatDong") ? "Hoạt động" : "Đã khóa"
                                });
                            }
                        }
                    }
                }
                case 1 -> {
                    String sql = "SELECT maDichVu, tenDichVu, loaiDichVu, donGia, giaBHYT, hoatDong FROM DanhMucDichVu WHERE isDeleted = 0"
                            + (kw.isBlank() ? "" : " AND (LOWER(maDichVu) LIKE ? OR LOWER(tenDichVu) LIKE ?)")
                            + " ORDER BY maDichVu";
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        if (!kw.isBlank()) {
                            String p = "%" + kw + "%";
                            ps.setString(1, p);
                            ps.setString(2, p);
                        }
                        try (ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                BigDecimal donGia = rs.getBigDecimal("donGia");
                                BigDecimal giaBHYT = rs.getBigDecimal("giaBHYT");
                                result.add(new Object[]{
                                        rs.getString("maDichVu"),
                                        rs.getString("tenDichVu"),
                                        rs.getString("loaiDichVu"),
                                        donGia != null ? currencyFormatter.format(donGia) : "0",
                                        giaBHYT != null ? currencyFormatter.format(giaBHYT) : "0",
                                        rs.getBoolean("hoatDong") ? "Hoạt động" : "Đã khóa"
                                });
                            }
                        }
                    }
                }
                case 2 -> {
                    String sql = "SELECT maItem, tenItem, hoatChat, hamLuong, donViCoBan, giaBanMacDinh, hoatDong FROM Item WHERE isDeleted = 0"
                            + (kw.isBlank() ? "" : " AND (LOWER(maItem) LIKE ? OR LOWER(tenItem) LIKE ? OR LOWER(hoatChat) LIKE ?)")
                            + " ORDER BY maItem";
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        if (!kw.isBlank()) {
                            String p = "%" + kw + "%";
                            ps.setString(1, p);
                            ps.setString(2, p);
                            ps.setString(3, p);
                        }
                        try (ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                BigDecimal giaBan = rs.getBigDecimal("giaBanMacDinh");
                                result.add(new Object[]{
                                        rs.getString("maItem"),
                                        rs.getString("tenItem"),
                                        rs.getString("hoatChat") != null ? rs.getString("hoatChat") : "",
                                        rs.getString("hamLuong") != null ? rs.getString("hamLuong") : "",
                                        rs.getString("donViCoBan") != null ? rs.getString("donViCoBan") : "",
                                        giaBan != null ? currencyFormatter.format(giaBan) : "0",
                                        rs.getBoolean("hoatDong") ? "Hoạt động" : "Đã khóa"
                                });
                            }
                        }
                    }
                }
                case 3 -> {
                    String sql = "SELECT p.id, p.tenPhong, ISNULL(k.tenKhoa, N'Khoa ' + CAST(p.maKhoa AS NVARCHAR(20))) AS tenKhoa, p.viTri, p.hoatDong "
                            + "FROM PhongKham p LEFT JOIN dbo.Khoa k ON k.id = p.maKhoa AND k.isDeleted = 0 "
                            + "WHERE p.isDeleted = 0"
                            + (kw.isBlank() ? "" : " AND (LOWER(p.tenPhong) LIKE ? OR LOWER(k.tenKhoa) LIKE ? OR CAST(p.id AS VARCHAR(20)) LIKE ?)")
                            + " ORDER BY p.id";
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        if (!kw.isBlank()) {
                            String p = "%" + kw + "%";
                            ps.setString(1, p);
                            ps.setString(2, p);
                            ps.setString(3, p);
                        }
                        try (ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                int id = rs.getInt("id");
                                result.add(new Object[]{
                                        "PK-" + String.format("%03d", id),
                                        rs.getString("tenPhong"),
                                        rs.getString("tenKhoa"),
                                        rs.getString("viTri") != null ? rs.getString("viTri") : "",
                                        rs.getBoolean("hoatDong") ? "Hoạt động" : "Đã khóa"
                                });
                            }
                        }
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu danh mục từ cơ sở dữ liệu.", ex);
        }
        return List.copyOf(result);
    }

    /** Thêm mới bản ghi ICD-10 vào cơ sở dữ liệu. */
    @Override
    public void insertIcd(String code, String name, String description) {
        try (var lease = connections.acquire();
             PreparedStatement ps = lease.connection().prepareStatement(
                     "INSERT INTO ICD (maICD, tenBenh, moTa, hoatDong) VALUES (?, ?, ?, 1)")) {
            ps.setString(1, code);
            ps.setString(2, name);
            ps.setString(3, description);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không lưu được mã ICD-10.", ex);
        }
    }

    /** Thêm mới dịch vụ kỹ thuật vào cơ sở dữ liệu. */
    @Override
    public void insertService(String code, String name, String serviceType, BigDecimal price, BigDecimal insurancePrice) {
        try (var lease = connections.acquire();
             PreparedStatement ps = lease.connection().prepareStatement(
                     "INSERT INTO DanhMucDichVu (maDichVu, tenDichVu, loaiDichVu, donGia, giaBHYT, hoatDong) VALUES (?, ?, ?, ?, ?, 1)")) {
            ps.setString(1, code);
            ps.setString(2, name);
            ps.setString(3, serviceType);
            ps.setBigDecimal(4, price);
            ps.setBigDecimal(5, insurancePrice);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không lưu được dịch vụ kỹ thuật.", ex);
        }
    }

    /** Thêm mới thuốc hoặc vật tư vào cơ sở dữ liệu. */
    @Override
    public void insertItem(String code, String name, String itemType, String activeIngredient,
                           String concentration, String unit, BigDecimal retailPrice) {
        try (var lease = connections.acquire();
             PreparedStatement ps = lease.connection().prepareStatement(
                     "INSERT INTO Item (maItem, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, giaBanMacDinh, hoatDong) VALUES (?, ?, ?, ?, ?, ?, ?, 1)")) {
            ps.setString(1, code);
            ps.setString(2, name);
            ps.setString(3, itemType);
            ps.setString(4, activeIngredient);
            ps.setString(5, concentration);
            ps.setString(6, unit);
            ps.setBigDecimal(7, retailPrice);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không lưu được mặt hàng.", ex);
        }
    }

    /** Thêm mới phòng khám chuyên khoa vào cơ sở dữ liệu. */
    @Override
    public void insertRoom(String name, int departmentId, String location) {
        try (var lease = connections.acquire();
             PreparedStatement ps = lease.connection().prepareStatement(
                     "INSERT INTO PhongKham (tenPhong, maKhoa, viTri, hoatDong) VALUES (?, ?, ?, 1)")) {
            ps.setString(1, name);
            ps.setInt(2, departmentId);
            ps.setString(3, location);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không lưu được phòng khám.", ex);
        }
    }

    /** Cập nhật trạng thái hoạt động hoặc khóa cho bản ghi danh mục. */
    @Override
    public void updateStatus(int categoryIndex, String code, boolean active) {
        try (var lease = connections.acquire()) {
            Connection conn = lease.connection();
            switch (categoryIndex) {
                case 0 -> {
                    try (PreparedStatement ps = conn.prepareStatement("UPDATE ICD SET hoatDong = ? WHERE maICD = ?")) {
                        ps.setBoolean(1, active);
                        ps.setString(2, code);
                        ps.executeUpdate();
                    }
                }
                case 1 -> {
                    try (PreparedStatement ps = conn.prepareStatement("UPDATE DanhMucDichVu SET hoatDong = ? WHERE maDichVu = ?")) {
                        ps.setBoolean(1, active);
                        ps.setString(2, code);
                        ps.executeUpdate();
                    }
                }
                case 2 -> {
                    try (PreparedStatement ps = conn.prepareStatement("UPDATE Item SET hoatDong = ? WHERE maItem = ?")) {
                        ps.setBoolean(1, active);
                        ps.setString(2, code);
                        ps.executeUpdate();
                    }
                }
                case 3 -> {
                    String cleanId = code.replace("PK-", "").trim();
                    int roomId = 0;
                    try { roomId = Integer.parseInt(cleanId); } catch (Exception ignored) {}
                    try (PreparedStatement ps = conn.prepareStatement("UPDATE PhongKham SET hoatDong = ? WHERE id = ? OR tenPhong = ?")) {
                        ps.setBoolean(1, active);
                        ps.setInt(2, roomId);
                        ps.setString(3, code);
                        ps.executeUpdate();
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không cập nhật được trạng thái danh mục.", ex);
        }
    }
}
