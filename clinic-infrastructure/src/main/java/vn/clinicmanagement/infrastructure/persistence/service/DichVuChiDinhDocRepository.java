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
        var ketQua2 = new java.util.HashMap<Integer, ImagingInfo>();
        try (var c = SqlConnection.getConnection(); var lenhTruyVan = c.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    var sinh = ketQuaTruyVan.getDate("ngaySinh");
                    var daChiDinh = ketQuaTruyVan.getTimestamp("thoiGianChiDinh");
                    var performed = ketQuaTruyVan.getTimestamp("thoiGianThucHien");
                    var released = ketQuaTruyVan.getTimestamp("thoiGianTraKetQua");
                    ketQua2.put(ketQuaTruyVan.getInt("id"), new ImagingInfo(ketQuaTruyVan.getString("maBenhNhanFormat"),
                            ketQuaTruyVan.getString("gioiTinh"), sinh == null ? null : sinh.toLocalDate(),
                            ketQuaTruyVan.getString("diaChi"), ketQuaTruyVan.getString("doiTuongKham"), ketQuaTruyVan.getString("diagnosis"),
                            ketQuaTruyVan.getString("maPhieuChiDinh"), ketQuaTruyVan.getString("soBarcode"),
                            daChiDinh == null ? null : daChiDinh.toLocalDateTime(),
                            performed == null ? null : performed.toLocalDateTime(),
                            released == null ? null : released.toLocalDateTime(), ketQuaTruyVan.getString("tenKhoa"),
                            ketQuaTruyVan.getString("tenPhong"), ketQuaTruyVan.getString("performer"), ketQuaTruyVan.getBigDecimal("soLuong"),
                            ketQuaTruyVan.getString("ketQua"), ketQuaTruyVan.getString("ketLuan")));
                }
            }
        }
        return ketQua2;
    }

    public static List<DichVu> loadCatalog() throws SQLException {
        List<DichVu> catalog = new ArrayList<>();
        try (var ketNoi = SqlConnection.getConnection();
             var cauLenh = ketNoi.prepareStatement(
                     "SELECT id, maDichVu, tenDichVu, loaiDichVu, " +
                     "COALESCE(NULLIF(LTRIM(RTRIM(nhomDichVu)), ''), N'Khác') AS nhomDichVu, " +
                     "donGia, giaBHYT, COALESCE(moTa, N'') AS moTa " +
                     "FROM DanhMucDichVu WHERE hoatDong=1 AND isDeleted=0 " +
                     "AND loaiDichVu IN ('XET_NGHIEM','CDHA','CHAN_DOAN_HINH_ANH','DVKHAC','DICH_VU_KY_THUAT') " +
                     "ORDER BY loaiDichVu DESC, nhomDichVu, tenDichVu");
             var cacDong = cauLenh.executeQuery()) {
            while (cacDong.next()) {
                BigDecimal gia = cacDong.getBigDecimal("donGia");
                BigDecimal giaBaoHiem = cacDong.getBigDecimal("giaBHYT");
                catalog.add(new DichVu(cacDong.getInt("id"), cacDong.getString("maDichVu"), cacDong.getString("tenDichVu"),
                        cacDong.getString("loaiDichVu"), cacDong.getString("nhomDichVu"),
                        gia == null ? BigDecimal.ZERO : gia, giaBaoHiem == null ? BigDecimal.ZERO : giaBaoHiem));
            }
        }
        return catalog;
    }

    public static int lookupServiceIdByCode(String serviceCode) {
        if (serviceCode == null || serviceCode.isBlank()) {
            return 0;
        }
        try (var ketNoi = SqlConnection.getConnection();
             var lenhTruyVan = ketNoi.prepareStatement(
                     "SELECT id FROM DanhMucDichVu WHERE maDichVu=? AND hoatDong=1 AND isDeleted=0")) {
            lenhTruyVan.setString(1, serviceCode);
            try (var ketQua2 = lenhTruyVan.executeQuery()) {
                if (ketQua2.next()) {
                    return ketQua2.getInt(1);
                }
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    public static List<ChiDinh> loadOrders(int facilityId) throws SQLException {
        List<ChiDinh> cacChiDinh = new ArrayList<>();
        try (Connection ketNoi2 = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi2.prepareStatement(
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
            lenhTruyVan.setInt(1, facilityId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    cacChiDinh.add(new ChiDinh(ketQuaTruyVan.getInt("id"), ketQuaTruyVan.getString("tenBenhNhan"), ketQuaTruyVan.getString("tenDichVu"),
                            ketQuaTruyVan.getString("bacSiChiDinh"), ketQuaTruyVan.getString("trangThai"), ketQuaTruyVan.getObject("invoiceId") != null,
                            ketQuaTruyVan.getString("invoiceStatus"), ketQuaTruyVan.getBigDecimal("remaining")));
                }
            }
        }
        return cacChiDinh;
    }
}
