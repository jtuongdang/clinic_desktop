package vn.clinicmanagement.infrastructure.persistence.dichvu;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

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
    private final Path duongDanThanhVien;
    private final boolean coCsdl;

    public DichVuThuTuRepository(Path path, boolean databaseBacked) {
        this.duongDanThanhVien = path;
        this.coCsdl = databaseBacked;
    }

    public Map<Integer, Integer> getThuTuDichVu() throws IOException {
        if (coCsdl) {
            try {
                Map<Integer, Integer> anhXaChiDinh = readThuTuDichVuTrongCoSoDuLieu();
                if (!anhXaChiDinh.isEmpty()) return anhXaChiDinh;
            } catch (SQLException ignored) {
                // Fallback sang XML nếu mất kết nối tạm thời
            }
        }
        if (!Files.exists(duongDanThanhVien)) return Map.of();
        Properties p = new Properties();
        try (var dauVao = Files.newInputStream(duongDanThanhVien)) {
            p.loadFromXML(dauVao);
        }
        Map<Integer, Integer> anhXaChiDinh = new HashMap<>();
        for (String khoa : p.stringPropertyNames()) {
            try {
                int id = Integer.parseInt(khoa);
                if (khoa.equals(String.valueOf(id))) anhXaChiDinh.put(id, Integer.parseInt(p.getProperty(khoa)));
            } catch (NumberFormatException ignored) {
                // Invalid keys and order values do not affect display order.
            }
        }
        return anhXaChiDinh;
    }

    public void saveThuTuDichVu(List<Integer> ids) throws IOException {
        if (coCsdl) {
            try {
                saveThuTuDichVuVaoCoSoDuLieu(ids);
                return;
            } catch (SQLException ignored) {
                // Fallback sang XML nếu DB chưa có cột
            }
        }
        Properties p = new Properties();
        for (int i = 0; i < ids.size(); i++) p.setProperty(String.valueOf(ids.get(i)), String.valueOf(i));
        Path cha = duongDanThanhVien.toAbsolutePath().getParent();
        Files.createDirectories(cha);
        Path temp = Files.createTempFile(cha, "service-order-", ".xml");
        try {
            try (var dauRa = Files.newOutputStream(temp)) {
                p.storeToXML(dauRa, "Thứ tự hiển thị danh mục dịch vụ", "UTF-8");
            }
            try {
                Files.move(temp, duongDanThanhVien, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, duongDanThanhVien, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private Map<Integer, Integer> readThuTuDichVuTrongCoSoDuLieu() throws SQLException {
        Map<Integer, Integer> anhXa = new HashMap<>();
        String sql = "SELECT id, thuTuHienThi FROM dbo.DanhMucDichVu WHERE isDeleted = 0 AND thuTuHienThi IS NOT NULL";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql);
             ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) {
                anhXa.put(ketQuaTruyVan.getInt("id"), ketQuaTruyVan.getInt("thuTuHienThi"));
            }
        }
        return anhXa;
    }

    private void saveThuTuDichVuVaoCoSoDuLieu(List<Integer> ids) throws SQLException {
        String sql = "UPDATE dbo.DanhMucDichVu SET thuTuHienThi = ?, updatedAt = SYSDATETIME() WHERE id = ? AND isDeleted = 0";
        try (Connection ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
                for (int i = 0; i < ids.size(); i++) {
                    if (ids.get(i) > 0) {
                        lenhTruyVan.setInt(1, i + 1);
                        lenhTruyVan.setInt(2, ids.get(i));
                        lenhTruyVan.addBatch();
                    }
                }
                lenhTruyVan.executeBatch();
            }
            ketNoi.commit();
        }
    }
}
