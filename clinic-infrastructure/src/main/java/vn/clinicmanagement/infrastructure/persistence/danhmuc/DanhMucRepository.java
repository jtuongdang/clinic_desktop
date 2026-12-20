package vn.clinicmanagement.infrastructure.persistence.danhmuc;

import vn.clinicmanagement.application.catalog.interfaces.IDanhMucRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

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
public final class DanhMucRepository implements IDanhMucRepository {

    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final DecimalFormat tienTeBoDinhDang = new DecimalFormat("#,###");

    public DanhMucRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections, "connections");
    }

    /** Đọc danh sách dòng hiển thị theo nhóm danh mục và từ khóa tìm kiếm. */
    @Override
    public List<Object[]> getDongDanhMucTuCoSoDuLieu(int categoryIndex, String keyword) {
        String kw = keyword == null ? "" : keyword.trim().toLowerCase();
        List<Object[]> ketQua = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            Connection ketNoi = phienMuonKetNoi.connection();
            switch (categoryIndex) {
                case 0 -> {
                    String sql = "SELECT maICD, tenBenh, moTa, hoatDong FROM ICD WHERE isDeleted = 0"
                            + (kw.isBlank() ? "" : " AND (LOWER(maICD) LIKE ? OR LOWER(tenBenh) LIKE ? OR LOWER(moTa) LIKE ?)")
                            + " ORDER BY maICD";
                    try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
                        if (!kw.isBlank()) {
                            String p = "%" + kw + "%";
                            lenhTruyVan.setString(1, p);
                            lenhTruyVan.setString(2, p);
                            lenhTruyVan.setString(3, p);
                        }
                        try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                            while (ketQuaTruyVan.next()) {
                                ketQua.add(new Object[]{
                                        ketQuaTruyVan.getString("maICD"),
                                        ketQuaTruyVan.getString("tenBenh"),
                                        ketQuaTruyVan.getString("moTa") != null ? ketQuaTruyVan.getString("moTa") : "",
                                        ketQuaTruyVan.getBoolean("hoatDong") ? "Hoạt động" : "Đã khóa"
                                });
                            }
                        }
                    }
                }
                case 1 -> {
                    String sql = "SELECT maDichVu, tenDichVu, loaiDichVu, donGia, giaBHYT, hoatDong FROM DanhMucDichVu WHERE isDeleted = 0"
                            + (kw.isBlank() ? "" : " AND (LOWER(maDichVu) LIKE ? OR LOWER(tenDichVu) LIKE ?)")
                            + " ORDER BY maDichVu";
                    try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
                        if (!kw.isBlank()) {
                            String p = "%" + kw + "%";
                            lenhTruyVan.setString(1, p);
                            lenhTruyVan.setString(2, p);
                        }
                        try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                            while (ketQuaTruyVan.next()) {
                                BigDecimal donGia = ketQuaTruyVan.getBigDecimal("donGia");
                                BigDecimal giaBHYT = ketQuaTruyVan.getBigDecimal("giaBHYT");
                                ketQua.add(new Object[]{
                                        ketQuaTruyVan.getString("maDichVu"),
                                        ketQuaTruyVan.getString("tenDichVu"),
                                        ketQuaTruyVan.getString("loaiDichVu"),
                                        donGia != null ? tienTeBoDinhDang.format(donGia) : "0",
                                        giaBHYT != null ? tienTeBoDinhDang.format(giaBHYT) : "0",
                                        ketQuaTruyVan.getBoolean("hoatDong") ? "Hoạt động" : "Đã khóa"
                                });
                            }
                        }
                    }
                }
                case 2 -> {
                    String sql = "SELECT maItem, tenItem, hoatChat, hamLuong, donViCoBan, giaBanMacDinh, hoatDong FROM Item WHERE isDeleted = 0"
                            + (kw.isBlank() ? "" : " AND (LOWER(maItem) LIKE ? OR LOWER(tenItem) LIKE ? OR LOWER(hoatChat) LIKE ?)")
                            + " ORDER BY maItem";
                    try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
                        if (!kw.isBlank()) {
                            String p = "%" + kw + "%";
                            lenhTruyVan.setString(1, p);
                            lenhTruyVan.setString(2, p);
                            lenhTruyVan.setString(3, p);
                        }
                        try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                            while (ketQuaTruyVan.next()) {
                                BigDecimal giaBan = ketQuaTruyVan.getBigDecimal("giaBanMacDinh");
                                ketQua.add(new Object[]{
                                        ketQuaTruyVan.getString("maItem"),
                                        ketQuaTruyVan.getString("tenItem"),
                                        ketQuaTruyVan.getString("hoatChat") != null ? ketQuaTruyVan.getString("hoatChat") : "",
                                        ketQuaTruyVan.getString("hamLuong") != null ? ketQuaTruyVan.getString("hamLuong") : "",
                                        ketQuaTruyVan.getString("donViCoBan") != null ? ketQuaTruyVan.getString("donViCoBan") : "",
                                        giaBan != null ? tienTeBoDinhDang.format(giaBan) : "0",
                                        ketQuaTruyVan.getBoolean("hoatDong") ? "Hoạt động" : "Đã khóa"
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
                    try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
                        if (!kw.isBlank()) {
                            String p = "%" + kw + "%";
                            lenhTruyVan.setString(1, p);
                            lenhTruyVan.setString(2, p);
                            lenhTruyVan.setString(3, p);
                        }
                        try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                            while (ketQuaTruyVan.next()) {
                                int id = ketQuaTruyVan.getInt("id");
                                ketQua.add(new Object[]{
                                        "PK-" + String.format("%03d", id),
                                        ketQuaTruyVan.getString("tenPhong"),
                                        ketQuaTruyVan.getString("tenKhoa"),
                                        ketQuaTruyVan.getString("viTri") != null ? ketQuaTruyVan.getString("viTri") : "",
                                        ketQuaTruyVan.getBoolean("hoatDong") ? "Hoạt động" : "Đã khóa"
                                });
                            }
                        }
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu danh mục từ cơ sở dữ liệu.", ex);
        }
        return List.copyOf(ketQua);
    }

    /** Thêm mới bản ghi ICD-10 vào cơ sở dữ liệu. */
    @Override
    public void addMaChanDoanIcd(String code, String name, String description) {
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(
                     "INSERT INTO ICD (maICD, tenBenh, moTa, hoatDong) VALUES (?, ?, ?, 1)")) {
            lenhTruyVan.setString(1, code);
            lenhTruyVan.setString(2, name);
            lenhTruyVan.setString(3, description);
            lenhTruyVan.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không lưu được mã ICD-10.", ex);
        }
    }

    /** Thêm mới dịch vụ kỹ thuật vào cơ sở dữ liệu. */
    @Override
    public void addDichVuKyThuat(String code, String name, String serviceType, BigDecimal price, BigDecimal insurancePrice) {
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(
                     "INSERT INTO DanhMucDichVu (maDichVu, tenDichVu, loaiDichVu, donGia, giaBHYT, hoatDong) VALUES (?, ?, ?, ?, ?, 1)")) {
            lenhTruyVan.setString(1, code);
            lenhTruyVan.setString(2, name);
            lenhTruyVan.setString(3, serviceType);
            lenhTruyVan.setBigDecimal(4, price);
            lenhTruyVan.setBigDecimal(5, insurancePrice);
            lenhTruyVan.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không lưu được dịch vụ kỹ thuật.", ex);
        }
    }

    /** Thêm mới thuốc hoặc vật tư vào cơ sở dữ liệu. */
    @Override
    public void addThuocHoacVatTuYTe(String code, String name, String itemType, String activeIngredient,
                           String concentration, String unit, BigDecimal retailPrice) {
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(
                     "INSERT INTO Item (maItem, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, giaBanMacDinh, hoatDong) VALUES (?, ?, ?, ?, ?, ?, ?, 1)")) {
            lenhTruyVan.setString(1, code);
            lenhTruyVan.setString(2, name);
            lenhTruyVan.setString(3, itemType);
            lenhTruyVan.setString(4, activeIngredient);
            lenhTruyVan.setString(5, concentration);
            lenhTruyVan.setString(6, unit);
            lenhTruyVan.setBigDecimal(7, retailPrice);
            lenhTruyVan.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không lưu được mặt hàng.", ex);
        }
    }

    /** Thêm mới phòng khám chuyên khoa vào cơ sở dữ liệu. */
    @Override
    public void addPhongKhamChuyenKhoa(String name, int departmentId, String location) {
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(
                     "INSERT INTO PhongKham (tenPhong, maKhoa, viTri, hoatDong) VALUES (?, ?, ?, 1)")) {
            lenhTruyVan.setString(1, name);
            lenhTruyVan.setInt(2, departmentId);
            lenhTruyVan.setString(3, location);
            lenhTruyVan.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không lưu được phòng khám.", ex);
        }
    }

    /** Cập nhật trạng thái hoạt động hoặc khóa cho bản ghi danh mục. */
    @Override
    public void updateTrangThaiBanGhiDanhMucTuCoSoDuLieu(int categoryIndex, String code, boolean active) {
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            Connection ketNoi = phienMuonKetNoi.connection();
            switch (categoryIndex) {
                case 0 -> {
                    try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement("UPDATE ICD SET hoatDong = ? WHERE maICD = ?")) {
                        lenhTruyVan.setBoolean(1, active);
                        lenhTruyVan.setString(2, code);
                        lenhTruyVan.executeUpdate();
                    }
                }
                case 1 -> {
                    try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement("UPDATE DanhMucDichVu SET hoatDong = ? WHERE maDichVu = ?")) {
                        lenhTruyVan.setBoolean(1, active);
                        lenhTruyVan.setString(2, code);
                        lenhTruyVan.executeUpdate();
                    }
                }
                case 2 -> {
                    try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement("UPDATE Item SET hoatDong = ? WHERE maItem = ?")) {
                        lenhTruyVan.setBoolean(1, active);
                        lenhTruyVan.setString(2, code);
                        lenhTruyVan.executeUpdate();
                    }
                }
                case 3 -> {
                    String maDaLamSach = code.replace("PK-", "").trim();
                    int maPhong = 0;
                    try { maPhong = Integer.parseInt(maDaLamSach); } catch (Exception ignored) {}
                    try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement("UPDATE PhongKham SET hoatDong = ? WHERE id = ? OR tenPhong = ?")) {
                        lenhTruyVan.setBoolean(1, active);
                        lenhTruyVan.setInt(2, maPhong);
                        lenhTruyVan.setString(3, code);
                        lenhTruyVan.executeUpdate();
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không cập nhật được trạng thái danh mục.", ex);
        }
    }
}
