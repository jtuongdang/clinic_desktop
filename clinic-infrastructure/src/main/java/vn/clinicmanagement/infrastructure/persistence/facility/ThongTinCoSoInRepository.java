package vn.clinicmanagement.infrastructure.persistence.facility;

import vn.clinicmanagement.infrastructure.persistence.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.support.SqlChuoiHoTro;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

public final class ThongTinCoSoInRepository {
    private ThongTinCoSoInRepository() {}

    public record CoSo(String name, String address, String phone, Map<String, String> parameters) {}

    public static CoSo load(int fid) {
        if (fid <= 0) return new CoSo("", "", "", Map.of());
        String dbFacilityName = "";
        String dbAddress = "";
        String dbPhone = "";
        Map<String, String> params = new HashMap<>();

        try (Connection conn = SqlConnection.getConnection()) {
            String coSoSql = "SELECT TOP 1 tenCoSo, diaChi, dienThoai FROM dbo.CoSo "
                    + "WHERE isDeleted = 0 AND hoatDong = 1 AND (? <= 0 OR id = ?) "
                    + "ORDER BY CASE WHEN id = ? THEN 0 ELSE 1 END, id ASC";
            try (PreparedStatement ps = conn.prepareStatement(coSoSql)) {
                ps.setInt(1, fid);
                ps.setInt(2, fid);
                ps.setInt(3, fid);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        dbFacilityName = safe(rs.getString("tenCoSo"));
                        dbAddress = safe(rs.getString("diaChi"));
                        dbPhone = safe(rs.getString("dienThoai"));
                    }
                }
            }

            String paramSql = "SELECT maThamSo, giaTri FROM dbo.ThamSoHeThong "
                    + "WHERE isDeleted = 0 AND maThamSo IN ('HOTLINE', 'PRINT_HEADER_SUB', 'SO_Y_TE', 'TEN_SO_Y_TE')";
            try (PreparedStatement ps = conn.prepareStatement(paramSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String k = safe(rs.getString("maThamSo"));
                    String v = safe(rs.getString("giaTri"));
                    if (!k.isEmpty() && !v.isEmpty()) {
                        params.put(k, v);
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải thông tin cơ sở từ CSDL.", ex);
        }

        return new CoSo(dbFacilityName, dbAddress, dbPhone, params);
    }

    private static String safe(String value) {
        return SqlChuoiHoTro.safeText(value);
    }
}
