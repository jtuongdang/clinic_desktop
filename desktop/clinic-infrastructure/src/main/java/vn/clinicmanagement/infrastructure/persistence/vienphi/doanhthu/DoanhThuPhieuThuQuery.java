package vn.clinicmanagement.infrastructure.persistence.vienphi.doanhthu;

import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.ReceiptReportRow;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.RevenueVisitRow;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.JdbcExecutor;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Truy vấn lượt khám doanh thu và báo cáo phiếu thu. */
final class DoanhThuPhieuThuQuery {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    DoanhThuPhieuThuQuery(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = connections;
    }

    List<RevenueVisitRow> getDanhSachLuotKham(int facilityId, boolean filterByDischarge, LocalDateTime from, LocalDateTime to) {
        String ngayCot = filterByDischarge ? "COALESCE(l.thoiGianKetThucKham, l.thoiGianTiepNhan)" : "l.thoiGianTiepNhan";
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
                + "WHERE l.isDeleted = 0 AND l.maCoSo = ? AND " + ngayCot + " >= ? AND " + ngayCot + " <= ? "
                + "ORDER BY l.thoiGianTiepNhan DESC, l.id DESC";
        List<RevenueVisitRow> cacDong = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId);
            lenhTruyVan.setTimestamp(2, Timestamp.valueOf(from));
            lenhTruyVan.setTimestamp(3, Timestamp.valueOf(to));
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    var nhapVien = ketQuaTruyVan.getTimestamp(2);
                    var disch = ketQuaTruyVan.getTimestamp(3);
                    var ngaySinh2 = ketQuaTruyVan.getDate(6);
                    cacDong.add(new RevenueVisitRow(
                            ketQuaTruyVan.getInt(1),
                            nhapVien == null ? null : nhapVien.toLocalDateTime(),
                            disch == null ? null : disch.toLocalDateTime(),
                            ketQuaTruyVan.getString(4), ketQuaTruyVan.getString(5),
                            ngaySinh2 == null ? null : ngaySinh2.toLocalDate(),
                            ketQuaTruyVan.getString(7), ketQuaTruyVan.getString(8), ketQuaTruyVan.getString(9),
                            ketQuaTruyVan.getString(10), ketQuaTruyVan.getString(11), ketQuaTruyVan.getString(12),
                            nz(ketQuaTruyVan.getBigDecimal(13)), nz(ketQuaTruyVan.getBigDecimal(14))));
                }
            }
            return List.copyOf(cacDong);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu Quản Lý Doanh Thu: " + ex.getMessage(), ex);
        }
    }

    List<ReceiptReportRow> getDuLieuBaoCaoPhieuThu(int facilityId, boolean filterByDate, int timeModeIndex,
                                             LocalDateTime from, LocalDateTime to, int sortModeIndex) {
        String ngayCot2 = timeModeIndex == 2 ? "h.ngayLap" : "pt.ngayThu";
        String chiDinhTheo = sortModeIndex == 1 ? "pt.phuongThuc, pt.ngayThu DESC"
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
                + "ISNULL(pt.loaiPhieu, N'THU_TIEN') AS loaiPhieu, CAST(CASE WHEN pt.daChotSo = 1 OR EXISTS (SELECT 1 FROM dbo.ChotCaPhieuThu k WHERE k.maPhieuThu = pt.id) THEN 1 ELSE 0 END AS BIT) AS daChotSo, "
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
                + (filterByDate ? "AND " + ngayCot2 + " >= ? AND " + ngayCot2 + " <= ? " : "")
                + "ORDER BY " + chiDinhTheo;

        List<ReceiptReportRow> cacDong = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId);
            if (filterByDate) {
                lenhTruyVan.setTimestamp(2, Timestamp.valueOf(from));
                lenhTruyVan.setTimestamp(3, Timestamp.valueOf(to));
            }
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    Timestamp ts = ketQuaTruyVan.getTimestamp("ngayThu");
                    Timestamp thoiDiemKham = ketQuaTruyVan.getTimestamp("thoiGianTiepNhan");
                    var ngaySinh2 = ketQuaTruyVan.getDate("ngaySinh");
                    cacDong.add(new ReceiptReportRow(
                            ketQuaTruyVan.getInt("id"), ketQuaTruyVan.getInt("maVienPhi"), ketQuaTruyVan.getString("soHoaDon"),
                            ts == null ? null : ts.toLocalDateTime(),
                            thoiDiemKham == null ? null : thoiDiemKham.toLocalDateTime(),
                            ketQuaTruyVan.getString("bn"), ngaySinh2 == null ? null : ngaySinh2.toLocalDate(),
                            ketQuaTruyVan.getString("gioiTinh"), ketQuaTruyVan.getString("diaChi"), ketQuaTruyVan.getString("thuNgan"),
                            ketQuaTruyVan.getString("hinhThuc"), ketQuaTruyVan.getString("doiTuong"), ketQuaTruyVan.getString("hinhThucDieuTri"),
                            ketQuaTruyVan.getString("loaiDangKyKham"), ketQuaTruyVan.getString("tenKhoa"), ketQuaTruyVan.getString("tenPhong"),
                            ketQuaTruyVan.getInt("bhytCount"), ketQuaTruyVan.getInt("serviceCount"), ketQuaTruyVan.getInt("feeCount"), ketQuaTruyVan.getInt("lineCount"),
                            nz(ketQuaTruyVan.getBigDecimal("soTien")), nz(ketQuaTruyVan.getBigDecimal("totalSoTienHoanTra")),
                            nz(ketQuaTruyVan.getBigDecimal("totalSoTienTamUng")), nz(ketQuaTruyVan.getBigDecimal("soTienHoanTra")),
                            nz(ketQuaTruyVan.getBigDecimal("soTienTamUng")), nz(ketQuaTruyVan.getBigDecimal("soTienGiamGia")),
                            ketQuaTruyVan.getString("lyDoGiamGia"), ketQuaTruyVan.getString("ghiChu"), ketQuaTruyVan.getString("moTaDichVu"),
                            ketQuaTruyVan.getString("soThu"), ketQuaTruyVan.getBoolean("laSoTruc"), ketQuaTruyVan.getString("loaiPhieu"),
                            ketQuaTruyVan.getBoolean("daChotSo"), ketQuaTruyVan.getString("trangThai")));
                }
            }
            return List.copyOf(cacDong);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu báo cáo phiếu thu: " + ex.getMessage(), ex);
        }
    }

    List<String> getGiaTriLocBaoCaoPhieuThu(int facilityId, String filterKey) {
        String sqlGiaTri = switch (filterKey) {
            case "account", "detailAccount" -> "SELECT DISTINCT ISNULL(l.doiTuongKham, N'THU_PHI') value ";
            case "payment", "detailPayment" -> "SELECT DISTINCT ISNULL(pt.phuongThuc, N'TIEN_MAT') value ";
            case "cashier" -> "SELECT DISTINCT ISNULL(nv.ho + N' ' + nv.ten, N'Thu ngân') value ";
            case "department" -> "SELECT DISTINCT ISNULL(k.tenKhoa, N'') value ";
            case "room" -> "SELECT DISTINCT ISNULL(r.tenPhong, N'') value ";
            case "examType" -> "SELECT DISTINCT ISNULL(l.loaiDangKyKham, N'') value ";
            case "book" -> "SELECT DISTINCT ISNULL(pt.soThu, N'') value ";
            default -> null;
        };
        if (sqlGiaTri == null) return List.of();
        String cacPhepKet = "FROM dbo.PhieuThu pt JOIN dbo.HoaDon h ON h.id=pt.maHoaDon "
                + "JOIN dbo.LuotKham l ON l.id=h.maLuotKham LEFT JOIN dbo.NhanVien nv ON nv.id=pt.nguoiThu "
                + "LEFT JOIN dbo.Khoa k ON k.id=l.maKhoa LEFT JOIN dbo.PhongKham r ON r.id=l.maPhongKham ";
        String sql = sqlGiaTri + cacPhepKet + "WHERE h.maCoSo=? AND pt.isDeleted=0 AND h.isDeleted=0 ORDER BY value";
        return List.copyOf(JdbcExecutor.queryList(nguonKetNoiThanhVien, sql, ps -> ps.setInt(1, facilityId),
                rs -> ResultSetReader.text(rs, "value"), "Không tải được danh sách lọc.")
                .stream().filter(v -> !v.isEmpty()).toList());
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
