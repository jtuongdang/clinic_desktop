package vn.clinicmanagement.infrastructure.persistence.service;

import vn.clinicmanagement.infrastructure.persistence.SqlConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class DichVuChiDinhDocRepository {
    private DichVuChiDinhDocRepository() {}

    public record DichVu(int id, String code, String name, String type, String group, BigDecimal price, BigDecimal insurancePrice) {}
    public record ChiDinh(int id, String patient, String service, String doctor, String status, boolean hasInvoice,
                           String invoiceStatus, BigDecimal remaining) {}

    public record ImagingInfo(String patientCode, String gender, java.time.LocalDate birthDate,
            String address, String subject, String diagnosis, String orderCode, String barcode,
            java.time.LocalDateTime orderedAt, java.time.LocalDateTime performedAt,
            java.time.LocalDateTime releasedAt, String department, String room, String performer,
            BigDecimal quantity, String summary, String conclusion) {}

    public static java.util.Map<Integer, ImagingInfo> loadImagingInfo(int facilityId) throws SQLException {
        String sql = """
                SELECT cd.id, bn.maBenhNhanFormat, bn.gioiTinh, bn.ngaySinh, bn.diaChi,
                       lk.doiTuongKham, COALESCE(diag.chanDoanText, lk.lyDoKham) AS diagnosis,
                       cd.maPhieuChiDinh, cd.soBarcode, cd.thoiGianChiDinh,
                       cd.thoiGianThucHien, cd.thoiGianTraKetQua, k.tenKhoa,
                       p.tenPhong, CONCAT(nv.ho, N' ', nv.ten) AS performer,
                       cd.soLuong, cd.ketQua, cd.ketLuan
                FROM dbo.ChiDinhDichVu cd
                JOIN dbo.DanhMucDichVu dv ON dv.id=cd.maDichVu
                JOIN dbo.LuotKham lk ON lk.id=cd.maLuotKham
                JOIN dbo.BenhNhan bn ON bn.id=lk.maBenhNhan AND bn.isDeleted=0
                LEFT JOIN dbo.Khoa k ON k.id=lk.maKhoa
                LEFT JOIN dbo.PhongKham p ON p.id=cd.maPhongThucHien
                LEFT JOIN dbo.NhanVien nv ON nv.id=cd.bacSiThucHien
                OUTER APPLY (SELECT TOP 1 d.chanDoanText FROM dbo.ChanDoan d
                             WHERE d.maLuotKham=lk.id AND d.isDeleted=0
                             ORDER BY d.laChinh DESC, d.id DESC) diag
                WHERE cd.isDeleted=0 AND lk.isDeleted=0 AND lk.maCoSo=?
                  AND dv.loaiDichVu IN ('CDHA','CHAN_DOAN_HINH_ANH','DICH_VU_KY_THUAT')
                """;
        var result = new java.util.HashMap<Integer, ImagingInfo>();
        try (var c = SqlConnection.getConnection(); var ps = c.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    var birth = rs.getDate("ngaySinh");
                    var ordered = rs.getTimestamp("thoiGianChiDinh");
                    var performed = rs.getTimestamp("thoiGianThucHien");
                    var released = rs.getTimestamp("thoiGianTraKetQua");
                    result.put(rs.getInt("id"), new ImagingInfo(rs.getString("maBenhNhanFormat"),
                            rs.getString("gioiTinh"), birth == null ? null : birth.toLocalDate(),
                            rs.getString("diaChi"), rs.getString("doiTuongKham"), rs.getString("diagnosis"),
                            rs.getString("maPhieuChiDinh"), rs.getString("soBarcode"),
                            ordered == null ? null : ordered.toLocalDateTime(),
                            performed == null ? null : performed.toLocalDateTime(),
                            released == null ? null : released.toLocalDateTime(), rs.getString("tenKhoa"),
                            rs.getString("tenPhong"), rs.getString("performer"), rs.getBigDecimal("soLuong"),
                            rs.getString("ketQua"), rs.getString("ketLuan")));
                }
            }
        }
        return result;
    }

    public static List<DichVu> loadCatalog() throws SQLException {
        List<DichVu> catalog = new ArrayList<>();
        try (var connection = SqlConnection.getConnection();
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
        try (var connection = SqlConnection.getConnection();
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
        try (Connection conn = SqlConnection.getConnection();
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
