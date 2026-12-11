package vn.clinicmanagement.infrastructure.persistence.service;

import vn.clinicmanagement.infrastructure.persistence.CoSoDuLieuKetNoi;

import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

/**
 * Lưu trữ thứ tự hiển thị danh mục dịch vụ kỹ thuật:
 * - Trong phiên ứng dụng thật: đồng bộ cột `thuTuHienThi` trên bảng `dbo.DanhMucDichVu`.
 * - Khi truyền `Path` cụ thể (hoặc chạy test): lưu/đọc file XML cục bộ.
 */
public final class DichVuThuTuRepository {
    private final Path path;
    private final boolean databaseBacked;

    public DichVuThuTuRepository(Path path, boolean databaseBacked) {
        this.path = path;
        this.databaseBacked = databaseBacked;
    }

    public Map<Integer, Integer> load() throws IOException {
        if (databaseBacked) {
            try {
                Map<Integer, Integer> orderMap = loadOrderFromDb();
                if (!orderMap.isEmpty()) return orderMap;
            } catch (SQLException ignored) {
                // Fallback sang XML nếu mất kết nối tạm thời
            }
        }
        if (!Files.exists(path)) return Map.of();
        Properties p = new Properties();
        try (var input = Files.newInputStream(path)) {
            p.loadFromXML(input);
        }
        Map<Integer, Integer> orderMap = new HashMap<>();
        for (String key : p.stringPropertyNames()) {
            try {
                int id = Integer.parseInt(key);
                if (key.equals(String.valueOf(id))) orderMap.put(id, Integer.parseInt(p.getProperty(key)));
            } catch (NumberFormatException ignored) {
                // Invalid keys and order values do not affect display order.
            }
        }
        return orderMap;
    }

    public void save(List<Integer> ids) throws IOException {
        if (databaseBacked) {
            try {
                saveOrderToDb(ids);
                return;
            } catch (SQLException ignored) {
                // Fallback sang XML nếu DB chưa có cột
            }
        }
        Properties p = new Properties();
        for (int i = 0; i < ids.size(); i++) p.setProperty(String.valueOf(ids.get(i)), String.valueOf(i));
        Path parent = path.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path temp = Files.createTempFile(parent, "service-order-", ".xml");
        try {
            try (var output = Files.newOutputStream(temp)) {
                p.storeToXML(output, "Thứ tự hiển thị danh mục dịch vụ", "UTF-8");
            }
            try {
                Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private Map<Integer, Integer> loadOrderFromDb() throws SQLException {
        Map<Integer, Integer> map = new HashMap<>();
        String sql = "SELECT id, thuTuHienThi FROM dbo.DanhMucDichVu WHERE isDeleted = 0 AND thuTuHienThi IS NOT NULL";
        try (Connection conn = CoSoDuLieuKetNoi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getInt("id"), rs.getInt("thuTuHienThi"));
            }
        }
        return map;
    }

    private void saveOrderToDb(List<Integer> ids) throws SQLException {
        String sql = "UPDATE dbo.DanhMucDichVu SET thuTuHienThi = ?, updatedAt = SYSDATETIME() WHERE id = ? AND isDeleted = 0";
        try (Connection conn = CoSoDuLieuKetNoi.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (int i = 0; i < ids.size(); i++) {
                    if (ids.get(i) > 0) {
                        ps.setInt(1, i + 1);
                        ps.setInt(2, ids.get(i));
                        ps.addBatch();
                    }
                }
                ps.executeBatch();
            }
            conn.commit();
        }
    }
}
