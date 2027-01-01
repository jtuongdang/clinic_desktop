package vn.clinicmanagement.infrastructure.persistence.vienphi.doanhthu;

import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.ClinicSummaryStats;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.RoomOption;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.RoomServiceLine;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.RoomVisitDetail;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.Service019RawRow;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.ServiceTypeReportRow;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;

/** Truy vấn báo cáo loại hình dịch vụ, phòng khám, dịch vụ 019 và tổng hợp phòng khám. */
final class DoanhThuDichVuPhongQuery {
    // Đăng ký khám ghi 'DICH_VU_KHAM'; 'KHAM_BENH' là mã nhóm của bộ lọc báo cáo. Cả hai là phí khám.
    private static final String MA_PHI_KHAM = "('KHAM_BENH', 'DICH_VU_KHAM')";

    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    DoanhThuDichVuPhongQuery(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = connections;
    }

    List<ServiceTypeReportRow> getDuLieuBaoCaoTheoLoaiDichVu(int facilityId, LocalDateTime from, LocalDateTime to,
                                                     Integer roomId, String groupType, String serviceName,
                                                     boolean groupByDate, boolean groupByRoom) {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT CONVERT(VARCHAR(10), l.thoiGianTiepNhan, 103) AS ngay, ")
                .append("ISNULL(r.tenPhong, N'(Chưa phân phòng)') AS tenPhong, ")
                .append("ISNULL(ct.loaiDoiTuong, N'KHAC') AS loaiDichVu, ")
                .append("ISNULL(ct.moTa, N'') AS tenDichVu, ")
                .append("p.ho + N' ' + p.ten AS tenBenhNhan, ")
                .append("ISNULL(ct.soLuong, 1) AS soLuong, ")
                .append("ISNULL(ct.donGia, 0) AS donGia, ")
                .append("ISNULL(ct.soLuong * ct.donGia, 0) AS thanhTien, ")
                .append("ISNULL(ct.soTienMienGiam, 0) AS mienGiam, ")
                .append("ISNULL(ct.soTienBenhNhan, 0) AS thuCuaBn, ")
                .append("CASE WHEN ISNULL(h.soTienBenhNhanChiTra, 0) > 0 AND ISNULL(h.daThanhToan, 0) >= h.soTienBenhNhanChiTra ")
                .append("     THEN ISNULL(ct.soTienBenhNhan, 0) ")
                .append("     WHEN ISNULL(h.soTienBenhNhanChiTra, 0) > 0 ")
                .append("     THEN ROUND(ISNULL(ct.soTienBenhNhan, 0) * ISNULL(h.daThanhToan, 0) / h.soTienBenhNhanChiTra, 0) ")
                .append("     ELSE 0 END AS daThu ")
                .append("FROM dbo.ChiTietHoaDon ct ")
                .append("JOIN dbo.HoaDon h ON h.id = ct.maHoaDon AND h.isDeleted = 0 AND h.trangThai <> 'DA_HUY' ")
                .append("JOIN dbo.LuotKham l ON l.id = h.maLuotKham AND l.isDeleted = 0 AND l.trangThai <> 'DA_HUY' AND l.maCoSo=h.maCoSo AND l.maBenhNhan=h.maBenhNhan ")
                .append("JOIN dbo.BenhNhan p ON p.id = l.maBenhNhan AND p.isDeleted = 0 ")
                .append("LEFT JOIN dbo.PhongKham r ON r.id = l.maPhongKham ")
                .append("WHERE ct.isDeleted = 0 AND l.maCoSo = ? AND l.thoiGianTiepNhan >= ? AND l.thoiGianTiepNhan <= ? ");
        if (roomId != null) sql.append("AND l.maPhongKham = ? ");
        boolean locPhiKham = "KHAM_BENH".equals(groupType);
        if (locPhiKham) sql.append("AND ct.loaiDoiTuong IN ").append(MA_PHI_KHAM).append(' ');
        else if (groupType != null) sql.append("AND ct.loaiDoiTuong = ? ");
        if (serviceName != null) sql.append("AND ct.moTa = ? ");
        sql.append("ORDER BY ").append(groupByDate ? "l.thoiGianTiepNhan DESC, " : "")
                .append(groupByRoom ? "tenPhong, " : "")
                .append("loaiDichVu, tenDichVu, ct.id");

        List<ServiceTypeReportRow> cacDong = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql.toString())) {
            int idx = 1;
            lenhTruyVan.setInt(idx++, facilityId);
            lenhTruyVan.setTimestamp(idx++, Timestamp.valueOf(from));
            lenhTruyVan.setTimestamp(idx++, Timestamp.valueOf(to));
            if (roomId != null) lenhTruyVan.setInt(idx++, roomId);
            if (groupType != null && !locPhiKham) lenhTruyVan.setString(idx++, groupType);
            if (serviceName != null) lenhTruyVan.setString(idx++, serviceName);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    cacDong.add(new ServiceTypeReportRow(
                            ketQuaTruyVan.getString("ngay"), ketQuaTruyVan.getString("tenPhong"),
                            formatNhomDichVu(ketQuaTruyVan.getString("loaiDichVu")), ketQuaTruyVan.getString("tenDichVu"),
                            ketQuaTruyVan.getString("tenBenhNhan"), ketQuaTruyVan.getInt("soLuong"),
                            nz(ketQuaTruyVan.getBigDecimal("donGia")), nz(ketQuaTruyVan.getBigDecimal("thanhTien")),
                            nz(ketQuaTruyVan.getBigDecimal("mienGiam")), nz(ketQuaTruyVan.getBigDecimal("thuCuaBn")),
                            nz(ketQuaTruyVan.getBigDecimal("daThu"))));
                }
            }
            return List.copyOf(cacDong);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được báo cáo loại hình dịch vụ: " + ex.getMessage(), ex);
        }
    }

    List<String> getDanhSachTenDichVu() {
        List<String> cacDichVu = new ArrayList<>();
        String sql = "SELECT DISTINCT TOP 100 moTa FROM dbo.ChiTietHoaDon WHERE isDeleted = 0 AND moTa IS NOT NULL AND moTa <> N'' ORDER BY moTa";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql);
             var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) cacDichVu.add(ketQuaTruyVan.getString(1));
            return List.copyOf(cacDichVu);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh sách dịch vụ.", ex);
        }
    }

    List<RoomOption> getDanhSachPhongKham(int facilityId) {
        List<RoomOption> tuyChon = new ArrayList<>();
        String sql = "SELECT p.id, p.tenPhong FROM dbo.PhongKham p JOIN dbo.Khoa k ON k.id=p.maKhoa AND k.isDeleted=0 WHERE p.isDeleted=0 AND k.maCoSo=? ORDER BY p.tenPhong";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) tuyChon.add(new RoomOption(ketQuaTruyVan.getInt(1), ketQuaTruyVan.getString(2)));
            }
            return List.copyOf(tuyChon);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh sách phòng khám.", ex);
        }
    }

    List<RoomVisitDetail> getDuLieuBaoCaoTheoPhong(int facilityId, LocalDateTime from, LocalDateTime to,
                                         Integer roomId, boolean groupByDate, boolean withService, boolean paidOnly) {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT l.id AS visitId, CONVERT(VARCHAR(10), l.thoiGianTiepNhan, 103) AS ngay, ")
                .append("ISNULL(r.tenPhong, N'(Chưa phân phòng)') AS tenPhong, ")
                .append("p.ho + N' ' + p.ten AS tenBenhNhan, p.ngaySinh, ISNULL(p.gioiTinh, N'') AS gioiTinh, ")
                .append("ISNULL(p.diaChi, N'') AS diaChi, ")
                .append("ISNULL(inv.tongTien, 0) AS thanhTien, ")
                .append("ISNULL(inv.giamGia, 0) AS mienGiam, ")
                .append("ISNULL(inv.thuBn, 0) AS thuCuaBn, ")
                .append("ISNULL(inv.daThu, 0) AS daThu ")
                .append("FROM dbo.LuotKham l ")
                .append("JOIN dbo.BenhNhan p ON p.id = l.maBenhNhan AND p.isDeleted = 0 ")
                .append("LEFT JOIN dbo.PhongKham r ON r.id = l.maPhongKham ")
                .append("OUTER APPLY (SELECT SUM(h.tongTien) tongTien, SUM(h.soTienGiamGia) giamGia, ")
                .append("             SUM(h.soTienBenhNhanChiTra) thuBn, SUM(h.daThanhToan) daThu ")
                .append("             FROM dbo.HoaDon h WHERE h.maLuotKham = l.id AND h.isDeleted = 0 AND h.maCoSo=l.maCoSo AND h.maBenhNhan=l.maBenhNhan AND h.trangThai <> 'DA_HUY') inv ")
                .append("WHERE l.isDeleted = 0 AND l.trangThai <> 'DA_HUY' AND l.maCoSo = ? AND l.thoiGianTiepNhan >= ? AND l.thoiGianTiepNhan <= ? ");
        if (roomId != null) sql.append("AND l.maPhongKham = ? ");
        if (paidOnly) sql.append("AND ISNULL(inv.daThu, 0) > 0 ");
        sql.append("ORDER BY ").append(groupByDate ? "l.thoiGianTiepNhan DESC, " : "").append("tenPhong, l.id DESC");

        Map<Integer, List<RoomServiceLine>> cacDichVuTheoLuotKham = new HashMap<>();
        List<RoomVisitDetail> cacLuotKham = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            if (withService) {
                String svcSql = "SELECT h.maLuotKham, ISNULL(ct.moTa, N'') AS moTa, ISNULL(ct.soLuong, 1) AS sl, "
                        + "ISNULL(ct.soLuong * ct.donGia, 0) AS thanhTien, "
                        + "ISNULL(ct.soTienMienGiam, 0) AS mienGiam, "
                        + "ISNULL(ct.soTienBenhNhan, 0) AS thuBn "
                        + "FROM dbo.ChiTietHoaDon ct "
                        + "JOIN dbo.HoaDon h ON h.id = ct.maHoaDon AND h.isDeleted = 0 AND h.trangThai <> 'DA_HUY' "
                        + "JOIN dbo.LuotKham l ON l.id = h.maLuotKham AND l.isDeleted = 0 AND l.trangThai <> 'DA_HUY' AND l.maCoSo=h.maCoSo AND l.maBenhNhan=h.maBenhNhan "
                        + "WHERE ct.isDeleted = 0 AND l.maCoSo = ? AND l.thoiGianTiepNhan >= ? AND l.thoiGianTiepNhan <= ?"
                        + (roomId != null ? " AND l.maPhongKham = ?" : "")
                        + (paidOnly ? " AND ISNULL(h.daThanhToan, 0) > 0" : "")
                        + " ORDER BY ct.id";
                try (var sps = phienMuonKetNoi.connection().prepareStatement(svcSql)) {
                    int sidx = 1;
                    sps.setInt(sidx++, facilityId);
                    sps.setTimestamp(sidx++, Timestamp.valueOf(from));
                    sps.setTimestamp(sidx++, Timestamp.valueOf(to));
                    if (roomId != null) sps.setInt(sidx, roomId);
                    try (var srs = sps.executeQuery()) {
                        while (srs.next()) {
                            cacDichVuTheoLuotKham.computeIfAbsent(srs.getInt("maLuotKham"), k -> new ArrayList<>())
                                    .add(new RoomServiceLine(
                                            srs.getString("moTa"), srs.getInt("sl"),
                                            nz(srs.getBigDecimal("thanhTien")), nz(srs.getBigDecimal("mienGiam")),
                                            nz(srs.getBigDecimal("thuBn"))));
                        }
                    }
                }
            }

            try (var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql.toString())) {
                int idx = 1;
                lenhTruyVan.setInt(idx++, facilityId);
                lenhTruyVan.setTimestamp(idx++, Timestamp.valueOf(from));
                lenhTruyVan.setTimestamp(idx++, Timestamp.valueOf(to));
                if (roomId != null) lenhTruyVan.setInt(idx, roomId);
                try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    while (ketQuaTruyVan.next()) {
                        int maLuotKham2 = ketQuaTruyVan.getInt("visitId");
                        var ngaySinh2 = ketQuaTruyVan.getDate("ngaySinh");
                        String yr = ngaySinh2 == null ? "" : String.valueOf(ngaySinh2.toLocalDate().getYear());
                        String g = ketQuaTruyVan.getString("gioiTinh");
                        boolean fem = "F".equalsIgnoreCase(g) || "NU".equalsIgnoreCase(g) || "NỮ".equalsIgnoreCase(g);
                        cacLuotKham.add(new RoomVisitDetail(
                                maLuotKham2, ketQuaTruyVan.getString("ngay"), ketQuaTruyVan.getString("tenPhong"), ketQuaTruyVan.getString("tenBenhNhan"),
                                fem ? "" : yr, fem ? yr : "", ketQuaTruyVan.getString("diaChi"),
                                nz(ketQuaTruyVan.getBigDecimal("thanhTien")), nz(ketQuaTruyVan.getBigDecimal("mienGiam")),
                                nz(ketQuaTruyVan.getBigDecimal("thuCuaBn")), nz(ketQuaTruyVan.getBigDecimal("daThu")),
                                cacDichVuTheoLuotKham.getOrDefault(maLuotKham2, List.of())));
                    }
                }
            }
            return List.copyOf(cacLuotKham);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được báo cáo theo phòng khám: " + ex.getMessage(), ex);
        }
    }

    List<String> getGiaTriLocBaoCaoDichVu019(int facilityId, String filterKey) {
        String sql = switch (filterKey) {
            case "ORDER_ROOM", "EXEC_ROOM" -> "SELECT DISTINCT p.tenPhong FROM dbo.PhongKham p JOIN dbo.Khoa k ON k.id=p.maKhoa AND k.isDeleted=0 WHERE p.isDeleted=0 AND k.maCoSo=? ORDER BY p.tenPhong";
            case "SVC_GROUP" -> "SELECT DISTINCT " + nhomPhi("loaiDoiTuong") + " FROM dbo.ChiTietHoaDon WHERE isDeleted = 0 AND loaiDoiTuong IS NOT NULL ORDER BY 1";
            case "SERVICE" -> "SELECT DISTINCT TOP 100 moTa FROM dbo.ChiTietHoaDon WHERE isDeleted = 0 AND loaiDoiTuong <> 'DON_THUOC' AND moTa IS NOT NULL ORDER BY moTa";
            case "DRUG_SUPPLY" -> "SELECT DISTINCT TOP 100 moTa FROM dbo.ChiTietHoaDon WHERE isDeleted = 0 AND loaiDoiTuong = 'DON_THUOC' AND moTa IS NOT NULL ORDER BY moTa";
            case "ACCT_GROUP", "SVC_SUBJECT" -> "SELECT DISTINCT doiTuongThanhToan FROM dbo.ChiTietHoaDon WHERE isDeleted = 0 AND doiTuongThanhToan IS NOT NULL ORDER BY doiTuongThanhToan";
            case "RECEIPT_BOOK" -> "SELECT DISTINCT soThu FROM dbo.PhieuThu WHERE isDeleted = 0 AND soThu IS NOT NULL AND soThu <> N'' ORDER BY soThu";
            case "CASHIER", "ORDER_DOCTOR" -> "SELECT DISTINCT ho + N' ' + ten FROM dbo.NhanVien WHERE isDeleted = 0 ORDER BY 1";
            default -> null;
        };
        if (sql == null) return List.of();
        List<String> tuyChon = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            if ("ORDER_ROOM".equals(filterKey) || "EXEC_ROOM".equals(filterKey)) lenhTruyVan.setInt(1, facilityId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    String v = ketQuaTruyVan.getString(1);
                    if (v != null && !v.isBlank()) tuyChon.add(v);
                }
            }
            return List.copyOf(tuyChon);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh sách lọc.", ex);
        }
    }

    List<Service019RawRow> getDuLieuBaoCaoDichVu019(int facilityId, int searchByIndex, LocalDateTime from, LocalDateTime to) {
        String ngayCot = switch (searchByIndex) {
            case 1 -> "l.thoiGianTiepNhan";
            case 2 -> "h.ngayLap";
            default -> "COALESCE(pt.ngayThu, h.ngayLap, l.thoiGianTiepNhan)";
        };
        String sql = "SELECT CONVERT(VARCHAR(10), " + ngayCot + ", 103) AS ngay, "
                + "ISNULL(r.tenPhong, N'(Chưa phân phòng)') AS tenPhong, "
                + "ISNULL(" + nhomPhi("ct.loaiDoiTuong") + ", N'KHAC') AS loaiDichVu, "
                + "ISNULL(ct.moTa, N'') AS tenDichVu, "
                + "ISNULL(p.maBenhNhanFormat, N'') AS maBN, "
                + "p.ho + N' ' + p.ten AS tenBenhNhan, "
                + "ISNULL(l.hinhThucDieuTri, N'') AS hinhThucDieuTri, "
                + "ISNULL(l.loaiDangKyKham, N'') AS loaiDangKyKham, "
                + "ISNULL(l.doiTuongKham, N'THU_PHI') AS doiTuongKham, "
                + "ISNULL(ct.doiTuongThanhToan, N'THU_PHI') AS doiTuongThanhToan, "
                + "ISNULL(pt.soThu, N'') AS soThu, "
                + "ISNULL(nv.ho + N' ' + nv.ten, N'') AS thuNgan, "
                + "ISNULL(bs.ho + N' ' + bs.ten, N'') AS nguoiThucHien, "
                + "ISNULL(ct.soLuong, 1) AS soLuong, "
                + "ISNULL(ct.donGia, 0) AS donGia, "
                + "ISNULL(ct.soLuong * ct.donGia, 0) AS thanhTien, "
                + "ISNULL(ct.soTienMienGiam, 0) AS mienGiam, "
                + "ISNULL(ct.soTienBenhNhan, 0) AS thuCuaBn, "
                + "CASE WHEN ISNULL(h.soTienBenhNhanChiTra, 0) > 0 AND ISNULL(h.daThanhToan, 0) >= h.soTienBenhNhanChiTra "
                + "     THEN ISNULL(ct.soTienBenhNhan, 0) ELSE 0 END AS daThu "
                + "FROM dbo.ChiTietHoaDon ct "
                + "JOIN dbo.HoaDon h ON h.id = ct.maHoaDon AND h.isDeleted = 0 AND h.trangThai <> 'DA_HUY' "
                + "JOIN dbo.LuotKham l ON l.id = h.maLuotKham AND l.isDeleted = 0 AND l.trangThai <> 'DA_HUY' AND l.maCoSo=h.maCoSo AND l.maBenhNhan=h.maBenhNhan "
                + "JOIN dbo.BenhNhan p ON p.id = l.maBenhNhan AND p.isDeleted = 0 "
                + "LEFT JOIN dbo.PhongKham r ON r.id = l.maPhongKham "
                + "OUTER APPLY (SELECT TOP 1 p2.ngayThu, p2.nguoiThu, p2.soThu FROM dbo.PhieuThu p2 WHERE p2.maHoaDon = h.id AND p2.isDeleted = 0 ORDER BY p2.id DESC) pt "
                + "LEFT JOIN dbo.NhanVien nv ON nv.id = pt.nguoiThu "
                + "LEFT JOIN dbo.NhanVien bs ON bs.id = l.maBacSi "
                + "WHERE ct.isDeleted = 0 AND l.maCoSo = ? AND " + ngayCot + " >= ? AND " + ngayCot + " <= ? "
                + "ORDER BY " + ngayCot + " DESC, tenPhong, loaiDichVu, tenDichVu";

        List<Service019RawRow> cacDong = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId);
            lenhTruyVan.setTimestamp(2, Timestamp.valueOf(from));
            lenhTruyVan.setTimestamp(3, Timestamp.valueOf(to));
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    cacDong.add(new Service019RawRow(
                            ketQuaTruyVan.getString("ngay"), ketQuaTruyVan.getString("tenPhong"), ketQuaTruyVan.getString("loaiDichVu"),
                            ketQuaTruyVan.getString("tenDichVu"), ketQuaTruyVan.getString("maBN"), ketQuaTruyVan.getString("tenBenhNhan"),
                            ketQuaTruyVan.getString("hinhThucDieuTri"), ketQuaTruyVan.getString("loaiDangKyKham"),
                            ketQuaTruyVan.getString("doiTuongKham"), ketQuaTruyVan.getString("doiTuongThanhToan"),
                            ketQuaTruyVan.getString("soThu"), ketQuaTruyVan.getString("thuNgan"), ketQuaTruyVan.getString("nguoiThucHien"),
                            ketQuaTruyVan.getInt("soLuong"), nz(ketQuaTruyVan.getBigDecimal("donGia")),
                            nz(ketQuaTruyVan.getBigDecimal("thanhTien")), nz(ketQuaTruyVan.getBigDecimal("mienGiam")),
                            nz(ketQuaTruyVan.getBigDecimal("thuCuaBn")), nz(ketQuaTruyVan.getBigDecimal("daThu"))));
                }
            }
            return List.copyOf(cacDong);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được báo cáo dịch vụ (019): " + ex.getMessage(), ex);
        }
    }

    ClinicSummaryStats getTongHopPhongKham(int facilityId, LocalDateTime from, LocalDateTime to) {
        String sqlLuotKham = "SELECT COUNT(*) FROM dbo.LuotKham WHERE isDeleted = 0 AND trangThai <> 'DA_HUY' AND maCoSo = ? AND thoiGianTiepNhan >= ? AND thoiGianTiepNhan <= ?";
        String invSql = "SELECT ISNULL(SUM(h.tongTien), 0), ISNULL(SUM(h.daThanhToan), 0), ISNULL(SUM(h.soTienGiamGia), 0) "
                + "FROM dbo.HoaDon h JOIN dbo.LuotKham l ON l.id = h.maLuotKham AND l.isDeleted = 0 AND l.trangThai <> 'DA_HUY' AND l.maCoSo=h.maCoSo AND l.maBenhNhan=h.maBenhNhan "
                + "WHERE h.isDeleted = 0 AND h.trangThai <> 'DA_HUY' AND h.maCoSo = ? AND l.thoiGianTiepNhan >= ? AND l.thoiGianTiepNhan <= ?";
        String sqlDongChiTiet = "SELECT "
                + "ISNULL(SUM(CASE WHEN ct.loaiDoiTuong IN " + MA_PHI_KHAM + " THEN ct.soLuong * ct.donGia ELSE 0 END), 0), "
                + "ISNULL(SUM(CASE WHEN ct.loaiDoiTuong = 'DICH_VU_CLS' AND dv.loaiDichVu = 'XET_NGHIEM' THEN ct.soLuong * ct.donGia ELSE 0 END), 0), "
                + "ISNULL(SUM(CASE WHEN ct.loaiDoiTuong = 'DICH_VU_CLS' AND ISNULL(dv.loaiDichVu, '') <> 'XET_NGHIEM' THEN ct.soLuong * ct.donGia ELSE 0 END), 0), "
                + "ISNULL(SUM(CASE WHEN ct.loaiDoiTuong = 'DON_THUOC' THEN ct.soLuong * ct.donGia ELSE 0 END), 0), "
                + "ISNULL(SUM(ct.soTienMienGiam), 0) "
                + "FROM dbo.ChiTietHoaDon ct "
                + "JOIN dbo.HoaDon h ON h.id = ct.maHoaDon AND h.isDeleted = 0 AND h.trangThai <> 'DA_HUY' "
                + "JOIN dbo.LuotKham l ON l.id = h.maLuotKham AND l.isDeleted = 0 AND l.trangThai <> 'DA_HUY' AND l.maCoSo=h.maCoSo AND l.maBenhNhan=h.maBenhNhan "
                // Dòng CLS trỏ tới ChiDinhDichVu.id; loại dịch vụ lấy từ danh mục, không đoán theo tên.
                + "LEFT JOIN dbo.ChiDinhDichVu cd ON ct.loaiDoiTuong = 'DICH_VU_CLS' AND cd.id = ct.maDoiTuong AND cd.maLuotKham = l.id "
                + "LEFT JOIN dbo.DanhMucDichVu dv ON dv.id = cd.maDichVu "
                + "WHERE ct.isDeleted = 0 AND h.maCoSo = ? AND l.thoiGianTiepNhan >= ? AND l.thoiGianTiepNhan <= ?";

        int cacLuotKham = 0;
        BigDecimal tongPhienBan = BigDecimal.ZERO, daThu2 = BigDecimal.ZERO, hoaDonGiamGia = BigDecimal.ZERO;
        BigDecimal khamPhienBan = BigDecimal.ZERO, xetNghiemPhienBan = BigDecimal.ZERO, hinhAnhPhienBan = BigDecimal.ZERO,
                thuocPhienBan = BigDecimal.ZERO, dichVuGiamGia = BigDecimal.ZERO;

        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            try (var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sqlLuotKham)) {
                lenhTruyVan.setInt(1, facilityId);
                lenhTruyVan.setTimestamp(2, Timestamp.valueOf(from));
                lenhTruyVan.setTimestamp(3, Timestamp.valueOf(to));
                try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { if (ketQuaTruyVan.next()) cacLuotKham = ketQuaTruyVan.getInt(1); }
            }
            try (var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(invSql)) {
                lenhTruyVan.setInt(1, facilityId);
                lenhTruyVan.setTimestamp(2, Timestamp.valueOf(from));
                lenhTruyVan.setTimestamp(3, Timestamp.valueOf(to));
                try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (ketQuaTruyVan.next()) {
                        tongPhienBan = nz(ketQuaTruyVan.getBigDecimal(1));
                        daThu2 = nz(ketQuaTruyVan.getBigDecimal(2));
                        hoaDonGiamGia = nz(ketQuaTruyVan.getBigDecimal(3));
                    }
                }
            }
            try (var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sqlDongChiTiet)) {
                lenhTruyVan.setInt(1, facilityId);
                lenhTruyVan.setTimestamp(2, Timestamp.valueOf(from));
                lenhTruyVan.setTimestamp(3, Timestamp.valueOf(to));
                try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (ketQuaTruyVan.next()) {
                        khamPhienBan = ResultSetReader.money(ketQuaTruyVan, 1);
                        xetNghiemPhienBan = ResultSetReader.money(ketQuaTruyVan, 2);
                        hinhAnhPhienBan = ResultSetReader.money(ketQuaTruyVan, 3);
                        thuocPhienBan = ResultSetReader.money(ketQuaTruyVan, 4);
                        dichVuGiamGia = ResultSetReader.money(ketQuaTruyVan, 5);
                    }
                }
            }
            return new ClinicSummaryStats(cacLuotKham, tongPhienBan, khamPhienBan, xetNghiemPhienBan, hinhAnhPhienBan, thuocPhienBan, daThu2, dichVuGiamGia, hoaDonGiamGia);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được thống kê Quản Lý Phòng Khám.", ex);
        }
    }

    private static String nhomPhi(String cot) {
        return "CASE WHEN " + cot + " = 'DICH_VU_KHAM' THEN 'KHAM_BENH' ELSE " + cot + " END";
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private static String formatNhomDichVu(String code) {
        if (code == null) return "Khác";
        return switch (code.toUpperCase(Locale.ROOT)) {
            case "DICH_VU_CLS" -> "Cận lâm sàng (CLS)";
            case "KHAM_BENH", "DICH_VU_KHAM" -> "Khám bệnh";
            case "DON_THUOC" -> "Thuốc / Vật tư";
            default -> code;
        };
    }
}
