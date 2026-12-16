package vn.clinicmanagement.infrastructure.persistence.billing;

import vn.clinicmanagement.application.billing.QuanLyDoanhThuReadPort.ReceiptReportRow;
import vn.clinicmanagement.application.billing.QuanLyDoanhThuReadPort.RevenueVisitRow;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.support.JdbcTemplateHoTro;
import vn.clinicmanagement.infrastructure.persistence.support.ResultSetDocHoTro;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Truy vấn lượt khám doanh thu và báo cáo phiếu thu. */
final class DoanhThuPhieuThuQuery {
    private final JdbcConnectionProvider connections;

    DoanhThuPhieuThuQuery(JdbcConnectionProvider connections) {
        this.connections = connections;
    }

    List<RevenueVisitRow> listVisits(int facilityId, boolean filterByDischarge, LocalDateTime from, LocalDateTime to) {
        String dateCol = filterByDischarge ? "COALESCE(l.thoiGianKetThucKham, l.thoiGianTiepNhan)" : "l.thoiGianTiepNhan";
        String sql = "SELECT l.id, l.thoiGianTiepNhan, l.thoiGianKetThucKham, p.maBenhNhanFormat, "
                + "p.ho + N' ' + p.ten AS patientName, p.ngaySinh, ISNULL(p.gioiTinh, N''), "
                + "ISNULL(k.tenKhoa, N''), ISNULL(r.tenPhong, N''), "
                + "ISNULL(l.doiTuongKham, N'THU_PHI'), ISNULL(l.hinhThucDieuTri, N'NGOAI_TRU'), ISNULL(l.trangThai, N''), "
                + "ISNULL(inv.tongTien, 0) AS tongChiPhi, ISNULL(inv.daThanhToan, 0) AS bnThanhToan "
                + "FROM dbo.LuotKham l "
                + "JOIN dbo.BenhNhan p ON p.id = l.maBenhNhan AND p.isDeleted = 0 "
                + "LEFT JOIN dbo.Khoa k ON k.id = l.maKhoa "
                + "LEFT JOIN dbo.PhongKham r ON r.id = l.maPhongKham "
                + "OUTER APPLY (SELECT SUM(h.tongTien) tongTien, SUM(h.daThanhToan) daThanhToan "
                + "             FROM dbo.HoaDon h WHERE h.maLuotKham = l.id AND h.isDeleted = 0 AND h.trangThai <> 'DA_HUY' AND h.maCoSo = l.maCoSo AND h.maBenhNhan = l.maBenhNhan) inv "
                + "WHERE l.isDeleted = 0 AND l.maCoSo = ? AND " + dateCol + " >= ? AND " + dateCol + " <= ? "
                + "ORDER BY l.thoiGianTiepNhan DESC, l.id DESC";
        List<RevenueVisitRow> rows = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            ps.setTimestamp(2, Timestamp.valueOf(from));
            ps.setTimestamp(3, Timestamp.valueOf(to));
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    var admit = rs.getTimestamp(2);
                    var disch = rs.getTimestamp(3);
                    var dob = rs.getDate(6);
                    rows.add(new RevenueVisitRow(
                            rs.getInt(1),
                            admit == null ? null : admit.toLocalDateTime(),
                            disch == null ? null : disch.toLocalDateTime(),
                            rs.getString(4), rs.getString(5),
                            dob == null ? null : dob.toLocalDate(),
                            rs.getString(7), rs.getString(8), rs.getString(9),
                            rs.getString(10), rs.getString(11), rs.getString(12),
                            nz(rs.getBigDecimal(13)), nz(rs.getBigDecimal(14))));
                }
            }
            return List.copyOf(rows);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu Quản Lý Doanh Thu: " + ex.getMessage(), ex);
        }
    }

    List<ReceiptReportRow> listReceiptReport(int facilityId, boolean filterByDate, int timeModeIndex,
                                             LocalDateTime from, LocalDateTime to, int sortModeIndex) {
        String dateColumn = timeModeIndex == 2 ? "h.ngayLap" : "pt.ngayThu";
        String orderBy = sortModeIndex == 1 ? "pt.phuongThuc, pt.ngayThu DESC"
                : sortModeIndex == 2 ? "h.soHoaDon, pt.ngayThu DESC"
                : "thuNgan, pt.ngayThu DESC, pt.id DESC";

        String sql = "SELECT pt.id, h.id AS maVienPhi, h.soHoaDon, pt.ngayThu, l.thoiGianTiepNhan, "
                + "p.ho + N' ' + p.ten AS bn, p.ngaySinh, ISNULL(p.gioiTinh, N'') AS gioiTinh, ISNULL(p.diaChi, N'') AS diaChi, "
                + "ISNULL(nv.ho + N' ' + nv.ten, N'Thu ngân') AS thuNgan, "
                + "ISNULL(pt.phuongThuc, N'TIEN_MAT') AS hinhThuc, "
                + "ISNULL(l.doiTuongKham, N'THU_PHI') AS doiTuong, ISNULL(l.hinhThucDieuTri, N'NGOAI_TRU') AS hinhThucDieuTri, "
                + "ISNULL(l.loaiDangKyKham, N'') AS loaiDangKyKham, ISNULL(k.tenKhoa, N'') AS tenKhoa, "
                + "ISNULL(r.tenPhong, N'') AS tenPhong, "
                + "ISNULL(svc.bhytCount, 0) AS bhytCount, ISNULL(svc.serviceCount, 0) AS serviceCount, "
                + "ISNULL(svc.feeCount, 0) AS feeCount, ISNULL(svc.lineCount, 0) AS lineCount, "
                + "pt.soTien, ISNULL(h.soTienHoanTra, 0) AS totalSoTienHoanTra, "
                + "ISNULL(h.soTienTamUng, 0) AS totalSoTienTamUng, "
                + "CASE WHEN ROW_NUMBER() OVER(PARTITION BY h.id ORDER BY pt.ngayThu, pt.id) = 1 "
                + "THEN ISNULL(h.soTienHoanTra, 0) ELSE 0 END AS soTienHoanTra, "
                + "CASE WHEN ROW_NUMBER() OVER(PARTITION BY h.id ORDER BY pt.ngayThu, pt.id) = 1 "
                + "THEN ISNULL(h.soTienTamUng, 0) ELSE 0 END AS soTienTamUng, "
                + "CASE WHEN ROW_NUMBER() OVER(PARTITION BY h.id ORDER BY pt.ngayThu, pt.id) = 1 "
                + "THEN ISNULL(h.soTienGiamGia, 0) ELSE 0 END AS soTienGiamGia, "
                + "ISNULL(h.lyDoGiamGia, N'') AS lyDoGiamGia, ISNULL(pt.ghiChu, N'') AS ghiChu, "
                + "ISNULL(pt.soThu, N'') AS soThu, ISNULL(pt.laSoTruc, 0) AS laSoTruc, "
                + "ISNULL(pt.loaiPhieu, N'THU_TIEN') AS loaiPhieu, ISNULL(pt.daChotSo, 0) AS daChotSo, "
                + "ISNULL(h.trangThai, N'') AS trangThai, "
                + "ISNULL(svcMeta.moTaDichVu, N'') AS moTaDichVu "
                + "FROM dbo.PhieuThu pt "
                + "JOIN dbo.HoaDon h ON h.id = pt.maHoaDon AND h.isDeleted = 0 "
                + "JOIN dbo.LuotKham l ON l.id = h.maLuotKham AND l.isDeleted = 0 AND l.maCoSo = h.maCoSo AND l.maBenhNhan = h.maBenhNhan "
                + "JOIN dbo.BenhNhan p ON p.id = l.maBenhNhan AND p.isDeleted = 0 "
                + "LEFT JOIN dbo.NhanVien nv ON nv.id = pt.nguoiThu "
                + "LEFT JOIN dbo.Khoa k ON k.id = l.maKhoa "
                + "LEFT JOIN dbo.PhongKham r ON r.id = l.maPhongKham "
                + "OUTER APPLY (SELECT COUNT(*) lineCount, "
                + "SUM(CASE WHEN UPPER(ISNULL(ct.doiTuongThanhToan, N'')) IN (N'BHYT', N'BHYT_DICH_VU') THEN 1 ELSE 0 END) bhytCount, "
                + "SUM(CASE WHEN UPPER(ISNULL(ct.doiTuongThanhToan, N'')) = N'BHYT_DICH_VU' THEN 1 ELSE 0 END) serviceCount, "
                + "SUM(CASE WHEN UPPER(ISNULL(ct.doiTuongThanhToan, N'')) IN (N'THU_PHI', N'MIEN_PHI') THEN 1 ELSE 0 END) feeCount "
                + "FROM dbo.ChiTietHoaDon ct WHERE ct.maHoaDon = h.id AND ct.isDeleted = 0) svc "
                + "OUTER APPLY (SELECT STUFF((SELECT N'; ' + ct2.moTa + N': ' "
                + "+ CAST(CAST(ct2.soLuong * ct2.donGia AS BIGINT) AS NVARCHAR(30)) + N'đ' "
                + "FROM dbo.ChiTietHoaDon ct2 WHERE ct2.maHoaDon = h.id AND ct2.isDeleted = 0 "
                + "ORDER BY ct2.id FOR XML PATH(''), TYPE).value('.', 'NVARCHAR(MAX)'), 1, 2, N'') AS moTaDichVu) svcMeta "
                + "WHERE h.maCoSo = ? AND pt.isDeleted = 0 AND h.isDeleted = 0 "
                + (filterByDate ? "AND " + dateColumn + " >= ? AND " + dateColumn + " <= ? " : "")
                + "ORDER BY " + orderBy;

        List<ReceiptReportRow> rows = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            if (filterByDate) {
                ps.setTimestamp(2, Timestamp.valueOf(from));
                ps.setTimestamp(3, Timestamp.valueOf(to));
            }
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("ngayThu");
                    Timestamp visitTs = rs.getTimestamp("thoiGianTiepNhan");
                    var dob = rs.getDate("ngaySinh");
                    rows.add(new ReceiptReportRow(
                            rs.getInt("id"), rs.getInt("maVienPhi"), rs.getString("soHoaDon"),
                            ts == null ? null : ts.toLocalDateTime(),
                            visitTs == null ? null : visitTs.toLocalDateTime(),
                            rs.getString("bn"), dob == null ? null : dob.toLocalDate(),
                            rs.getString("gioiTinh"), rs.getString("diaChi"), rs.getString("thuNgan"),
                            rs.getString("hinhThuc"), rs.getString("doiTuong"), rs.getString("hinhThucDieuTri"),
                            rs.getString("loaiDangKyKham"), rs.getString("tenKhoa"), rs.getString("tenPhong"),
                            rs.getInt("bhytCount"), rs.getInt("serviceCount"), rs.getInt("feeCount"), rs.getInt("lineCount"),
                            nz(rs.getBigDecimal("soTien")), nz(rs.getBigDecimal("totalSoTienHoanTra")),
                            nz(rs.getBigDecimal("totalSoTienTamUng")), nz(rs.getBigDecimal("soTienHoanTra")),
                            nz(rs.getBigDecimal("soTienTamUng")), nz(rs.getBigDecimal("soTienGiamGia")),
                            rs.getString("lyDoGiamGia"), rs.getString("ghiChu"), rs.getString("moTaDichVu"),
                            rs.getString("soThu"), rs.getBoolean("laSoTruc"), rs.getString("loaiPhieu"),
                            rs.getBoolean("daChotSo"), rs.getString("trangThai")));
                }
            }
            return List.copyOf(rows);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu báo cáo phiếu thu: " + ex.getMessage(), ex);
        }
    }

    List<String> listReceiptFilterValues(int facilityId, String filterKey) {
        String valueSql = switch (filterKey) {
            case "account", "detailAccount" -> "SELECT DISTINCT ISNULL(l.doiTuongKham, N'THU_PHI') value ";
            case "payment", "detailPayment" -> "SELECT DISTINCT ISNULL(pt.phuongThuc, N'TIEN_MAT') value ";
            case "cashier" -> "SELECT DISTINCT ISNULL(nv.ho + N' ' + nv.ten, N'Thu ngân') value ";
            case "department" -> "SELECT DISTINCT ISNULL(k.tenKhoa, N'') value ";
            case "room" -> "SELECT DISTINCT ISNULL(r.tenPhong, N'') value ";
            case "examType" -> "SELECT DISTINCT ISNULL(l.loaiDangKyKham, N'') value ";
            case "book" -> "SELECT DISTINCT ISNULL(pt.soThu, N'') value ";
            default -> null;
        };
        if (valueSql == null) return List.of();
        String joins = "FROM dbo.PhieuThu pt JOIN dbo.HoaDon h ON h.id=pt.maHoaDon "
                + "JOIN dbo.LuotKham l ON l.id=h.maLuotKham LEFT JOIN dbo.NhanVien nv ON nv.id=pt.nguoiThu "
                + "LEFT JOIN dbo.Khoa k ON k.id=l.maKhoa LEFT JOIN dbo.PhongKham r ON r.id=l.maPhongKham ";
        String sql = valueSql + joins + "WHERE h.maCoSo=? AND pt.isDeleted=0 AND h.isDeleted=0 ORDER BY value";
        return List.copyOf(JdbcTemplateHoTro.queryList(connections, sql, ps -> ps.setInt(1, facilityId),
                rs -> ResultSetDocHoTro.text(rs, "value"), "Không tải được danh sách lọc.")
                .stream().filter(v -> !v.isEmpty()).toList());
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
