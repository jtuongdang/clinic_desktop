package vn.clinicmanagement.infrastructure.persistence.kho;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class QuyDoiDonViRepository {
    private QuyDoiDonViRepository() {}

    public record Item(int id, String code, String name, String baseUnit) {}
    public record Conversion(int id, String code, String name, String baseUnit, String unit, BigDecimal ratio, BigDecimal price) {}

    public static List<Conversion> getDanhSachQuyDoiDonVi() throws SQLException {
        String sql = "SELECT q.id, i.maItem, i.tenItem, ISNULL(i.donViCoBan, N''), q.tenDonVi, q.tyLeQuyDoi, q.giaBan "
                + "FROM dbo.DonViTinhQuyDoi q "
                + "JOIN dbo.Item i ON i.id = q.maItem "
                + "WHERE q.isDeleted = 0 AND i.isDeleted = 0 "
                + "ORDER BY i.maItem, q.tyLeQuyDoi";
        List<Conversion> cacDong = new ArrayList<>();
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql);
             ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) {
                cacDong.add(new Conversion(ketQuaTruyVan.getInt("id"), ketQuaTruyVan.getString("maItem"), ketQuaTruyVan.getString("tenItem"),
                        ketQuaTruyVan.getString(4), ketQuaTruyVan.getString("tenDonVi"), ketQuaTruyVan.getBigDecimal("tyLeQuyDoi"), ketQuaTruyVan.getBigDecimal("giaBan")));
            }
        }
        return cacDong;
    }

    public static List<Item> getDanhSachMatHang() throws SQLException {
        List<Item> cacPhanTu = new ArrayList<>();
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement("SELECT id, maItem, tenItem, ISNULL(donViCoBan, N'') AS dv FROM dbo.Item WHERE isDeleted = 0 AND hoatDong = 1 ORDER BY maItem");
             ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) {
                cacPhanTu.add(new Item(ketQuaTruyVan.getInt(1), ketQuaTruyVan.getString(2), ketQuaTruyVan.getString(3), ketQuaTruyVan.getString(4)));
            }
        }
        return cacPhanTu;
    }

    public static void them(int itemId, String unit, BigDecimal ratio, BigDecimal price, int empId) throws SQLException {
        String sql = "INSERT INTO dbo.DonViTinhQuyDoi (maItem, tenDonVi, tyLeQuyDoi, giaBan, createdAt, createdBy, isDeleted) VALUES (?, ?, ?, ?, SYSDATETIME(), ?, 0)";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, itemId);
            lenhTruyVan.setString(2, unit);
            lenhTruyVan.setBigDecimal(3, ratio);
            lenhTruyVan.setBigDecimal(4, price);
            lenhTruyVan.setInt(5, empId);
            lenhTruyVan.executeUpdate();
        }
    }

    public static void xoa(int id) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement("UPDATE dbo.DonViTinhQuyDoi SET isDeleted = 1, deletedAt = SYSDATETIME() WHERE id = ?")) {
            lenhTruyVan.setInt(1, id);
            lenhTruyVan.executeUpdate();
        }
    }
}
