package vn.clinicmanagement.infrastructure.persistence.coso;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.jdbc.SqlStringUtils;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

public final class ThongTinCoSoInRepository {
    private ThongTinCoSoInRepository() {}

    public record CoSo(String name, String address, String phone, Map<String, String> parameters) {}

    public static CoSo getThongTinCoSoIn(int fid) {
        if (fid <= 0) return new CoSo("", "", "", Map.of());
        String dbTenCoSo = "";
        String dbDiaChi = "";
        String dbSoDienThoai = "";
        Map<String, String> params = new HashMap<>();

        try (Connection ketNoi = SqlConnection.getConnection()) {
            String coSoSql = "SELECT TOP 1 tenCoSo, diaChi, dienThoai FROM dbo.CoSo "
                    + "WHERE isDeleted = 0 AND hoatDong = 1 AND (? <= 0 OR id = ?) "
                    + "ORDER BY CASE WHEN id = ? THEN 0 ELSE 1 END, id ASC";
            try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(coSoSql)) {
                lenhTruyVan.setInt(1, fid);
                lenhTruyVan.setInt(2, fid);
                lenhTruyVan.setInt(3, fid);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (ketQuaTruyVan.next()) {
                        dbTenCoSo = safe(ketQuaTruyVan.getString("tenCoSo"));
                        dbDiaChi = safe(ketQuaTruyVan.getString("diaChi"));
                        dbSoDienThoai = safe(ketQuaTruyVan.getString("dienThoai"));
                    }
                }
            }

            String paramSql = "SELECT maThamSo, giaTri FROM dbo.ThamSoHeThong "
                    + "WHERE isDeleted = 0 AND maThamSo IN ('HOTLINE', 'PRINT_HEADER_SUB', 'SO_Y_TE', 'TEN_SO_Y_TE')";
            try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(paramSql);
                 ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    String k = safe(ketQuaTruyVan.getString("maThamSo"));
                    String v = safe(ketQuaTruyVan.getString("giaTri"));
                    if (!k.isEmpty() && !v.isEmpty()) {
                        params.put(k, v);
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải thông tin cơ sở từ CSDL.", ex);
        }

        return new CoSo(dbTenCoSo, dbDiaChi, dbSoDienThoai, params);
    }

    private static String safe(String value) {
        return SqlStringUtils.safeText(value);
    }
}
