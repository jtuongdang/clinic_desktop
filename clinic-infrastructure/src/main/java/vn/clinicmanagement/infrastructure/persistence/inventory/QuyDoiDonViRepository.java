package vn.clinicmanagement.infrastructure.persistence.inventory;

import vn.clinicmanagement.infrastructure.persistence.CoSoDuLieuKetNoi;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class QuyDoiDonViRepository {
    private QuyDoiDonViRepository() {}

    public record Item(int id, String code, String name, String baseUnit) {}
    public record Conversion(int id, String code, String name, String baseUnit, String unit, BigDecimal ratio, BigDecimal price) {}

    public static List<Conversion> load() throws SQLException {
        String sql = "SELECT q.id, i.maItem, i.tenItem, ISNULL(i.donViCoBan, N''), q.tenDonVi, q.tyLeQuyDoi, q.giaBan "
                + "FROM dbo.DonViTinhQuyDoi q "
                + "JOIN dbo.Item i ON i.id = q.maItem "
                + "WHERE q.isDeleted = 0 AND i.isDeleted = 0 "
                + "ORDER BY i.maItem, q.tyLeQuyDoi";
        List<Conversion> rows = new ArrayList<>();
        try (Connection conn = CoSoDuLieuKetNoi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new Conversion(rs.getInt("id"), rs.getString("maItem"), rs.getString("tenItem"),
                        rs.getString(4), rs.getString("tenDonVi"), rs.getBigDecimal("tyLeQuyDoi"), rs.getBigDecimal("giaBan")));
            }
        }
        return rows;
    }

    public static List<Item> loadItems() throws SQLException {
        List<Item> items = new ArrayList<>();
        try (Connection conn = CoSoDuLieuKetNoi.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT id, maItem, tenItem, ISNULL(donViCoBan, N'') AS dv FROM dbo.Item WHERE isDeleted = 0 AND hoatDong = 1 ORDER BY maItem");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(new Item(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4)));
            }
        }
        return items;
    }

    public static void add(int itemId, String unit, BigDecimal ratio, BigDecimal price, int empId) throws SQLException {
        String sql = "INSERT INTO dbo.DonViTinhQuyDoi (maItem, tenDonVi, tyLeQuyDoi, giaBan, createdAt, createdBy, isDeleted) VALUES (?, ?, ?, ?, SYSDATETIME(), ?, 0)";
        try (Connection conn = CoSoDuLieuKetNoi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, itemId);
            ps.setString(2, unit);
            ps.setBigDecimal(3, ratio);
            ps.setBigDecimal(4, price);
            ps.setInt(5, empId);
            ps.executeUpdate();
        }
    }

    public static void delete(int id) throws SQLException {
        try (Connection conn = CoSoDuLieuKetNoi.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE dbo.DonViTinhQuyDoi SET isDeleted = 1, deletedAt = SYSDATETIME() WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
