package vn.clinicmanagement.infrastructure.persistence.service;

import vn.clinicmanagement.infrastructure.persistence.CoSoDuLieuKetNoi;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class DichVuChiDinhDocRepository {
    private DichVuChiDinhDocRepository() {}

    public record DichVu(int id, String code, String name, String type, String group, BigDecimal price, BigDecimal insurancePrice) {}
    public record ChiDinh(int id, String patient, String service, String doctor, String status, boolean hasInvoice,
                           String invoiceStatus, BigDecimal remaining) {}

    public static List<DichVu> loadCatalog() throws SQLException {
        List<DichVu> catalog = new ArrayList<>();
        try (var connection = CoSoDuLieuKetNoi.getConnection();
             var statement = connection.prepareStatement(
                     "SELECT id, maDichVu, tenDichVu, loaiDichVu, " +
                     "COALESCE(NULLIF(LTRIM(RTRIM(nhomDichVu)), ''), N'Khác') AS nhomDichVu, " +
                     "donGia, giaBHYT, COALESCE(moTa, N'') AS moTa " +
                     "FROM DanhMucDichVu WHERE hoatDong=1 AND isDeleted=0 " +
                     "AND loaiDichVu IN ('XET_NGHIEM','CDHA','CHAN_DOAN_HINH_ANH','DVKHAC','DICH_VU_KY_THUAT') " +
                     "ORDER BY loaiDichVu DESC, nhomDichVu, tenDichVu");
             var rows = statement.executeQuery()) {
            while (rows.next()) {
                BigDecimal price = rows.getBigDecimal("donGia");
                BigDecimal insurancePrice = rows.getBigDecimal("giaBHYT");
                catalog.add(new DichVu(rows.getInt("id"), rows.getString("maDichVu"), rows.getString("tenDichVu"),
                        rows.getString("loaiDichVu"), rows.getString("nhomDichVu"),
                        price == null ? BigDecimal.ZERO : price, insurancePrice == null ? BigDecimal.ZERO : insurancePrice));
            }
        }
        return catalog;
    }

    public static int lookupServiceIdByCode(String serviceCode) {
        if (serviceCode == null || serviceCode.isBlank()) {
            return 0;
        }
        try (var connection = CoSoDuLieuKetNoi.getConnection();
             var ps = connection.prepareStatement(
                     "SELECT id FROM DanhMucDichVu WHERE maDichVu=? AND hoatDong=1 AND isDeleted=0")) {
            ps.setString(1, serviceCode);
            try (var result = ps.executeQuery()) {
                if (result.next()) {
                    return result.getInt(1);
                }
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    public static List<ChiDinh> loadOrders(int facilityId) throws SQLException {
        List<ChiDinh> orders = new ArrayList<>();
        try (Connection conn = CoSoDuLieuKetNoi.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT cd.id, bn.ho + ' ' + bn.ten AS tenBenhNhan, dv.tenDichVu, " +
                     "       ISNULL(nv.ho + ' ' + nv.ten, N'Bác sĩ điều trị') AS bacSiChiDinh, cd.trangThai, " +
                     "       inv.invoiceId, inv.invoiceStatus, inv.remaining " +
                     "FROM ChiDinhDichVu cd " +
                     "JOIN DanhMucDichVu dv ON cd.maDichVu = dv.id " +
                     "JOIN LuotKham lk ON cd.maLuotKham = lk.id " +
                     "JOIN BenhNhan bn ON lk.maBenhNhan = bn.id " +
                     "LEFT JOIN NhanVien nv ON cd.maBacSiChiDinh = nv.id " +
                     "OUTER APPLY (" +
                     "    SELECT MAX(h.id) AS invoiceId, " +
                     "           MAX(h.trangThai) AS invoiceStatus, " +
                     "           SUM(CASE WHEN h.trangThai <> 'DA_HUY' THEN (h.soTienBenhNhanChiTra - h.daThanhToan) ELSE 0 END) AS remaining " +
                     "    FROM HoaDon h " +
                     "    WHERE h.maLuotKham = lk.id AND h.isDeleted = 0 AND h.trangThai <> 'DA_HUY'" +
                     ") inv " +
                     "WHERE cd.isDeleted=0 AND lk.isDeleted=0 AND lk.maCoSo=? " +
                     "AND dv.loaiDichVu IN ('CDHA', 'CHAN_DOAN_HINH_ANH', 'DICH_VU_KY_THUAT') " +
                     "ORDER BY cd.id DESC")) {
            ps.setInt(1, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    orders.add(new ChiDinh(rs.getInt("id"), rs.getString("tenBenhNhan"), rs.getString("tenDichVu"),
                            rs.getString("bacSiChiDinh"), rs.getString("trangThai"), rs.getObject("invoiceId") != null,
                            rs.getString("invoiceStatus"), rs.getBigDecimal("remaining")));
                }
            }
        }
        return orders;
    }
}
