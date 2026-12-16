package vn.clinicmanagement.infrastructure.persistence.billing;

import vn.clinicmanagement.application.billing.QuanLyDoanhThuReadPort.ClinicSummaryStats;
import vn.clinicmanagement.application.billing.QuanLyDoanhThuReadPort.RoomOption;
import vn.clinicmanagement.application.billing.QuanLyDoanhThuReadPort.RoomServiceLine;
import vn.clinicmanagement.application.billing.QuanLyDoanhThuReadPort.RoomVisitDetail;
import vn.clinicmanagement.application.billing.QuanLyDoanhThuReadPort.Service019RawRow;
import vn.clinicmanagement.application.billing.QuanLyDoanhThuReadPort.ServiceTypeReportRow;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.support.ResultSetDocHoTro;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;

/** Truy vấn báo cáo loại hình dịch vụ, phòng khám, dịch vụ 019 và tổng hợp phòng khám. */
final class DoanhThuDichVuPhongQuery {
    private final JdbcConnectionProvider connections;

    DoanhThuDichVuPhongQuery(JdbcConnectionProvider connections) {
        this.connections = connections;
    }

    List<ServiceTypeReportRow> listServiceTypeReport(int facilityId, LocalDateTime from, LocalDateTime to,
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
        if (groupType != null) sql.append("AND ct.loaiDoiTuong = ? ");
        if (serviceName != null) sql.append("AND ct.moTa = ? ");
        sql.append("ORDER BY ").append(groupByDate ? "l.thoiGianTiepNhan DESC, " : "")
                .append(groupByRoom ? "tenPhong, " : "")
                .append("loaiDichVu, tenDichVu, ct.id");

        List<ServiceTypeReportRow> rows = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql.toString())) {
            int idx = 1;
            ps.setInt(idx++, facilityId);
            ps.setTimestamp(idx++, Timestamp.valueOf(from));
            ps.setTimestamp(idx++, Timestamp.valueOf(to));
            if (roomId != null) ps.setInt(idx++, roomId);
            if (groupType != null) ps.setString(idx++, groupType);
            if (serviceName != null) ps.setString(idx++, serviceName);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new ServiceTypeReportRow(
                            rs.getString("ngay"), rs.getString("tenPhong"),
                            formatServiceGroup(rs.getString("loaiDichVu")), rs.getString("tenDichVu"),
                            rs.getString("tenBenhNhan"), rs.getInt("soLuong"),
                            nz(rs.getBigDecimal("donGia")), nz(rs.getBigDecimal("thanhTien")),
                            nz(rs.getBigDecimal("mienGiam")), nz(rs.getBigDecimal("thuCuaBn")),
                            nz(rs.getBigDecimal("daThu"))));
                }
            }
            return List.copyOf(rows);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được báo cáo loại hình dịch vụ: " + ex.getMessage(), ex);
        }
    }

    List<String> listServiceNames() {
        List<String> services = new ArrayList<>();
        String sql = "SELECT DISTINCT TOP 100 moTa FROM dbo.ChiTietHoaDon WHERE isDeleted = 0 AND moTa IS NOT NULL AND moTa <> N'' ORDER BY moTa";
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql);
             var rs = ps.executeQuery()) {
            while (rs.next()) services.add(rs.getString(1));
            return List.copyOf(services);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh sách dịch vụ.", ex);
        }
    }

    List<RoomOption> listClinicRooms(int facilityId) {
        List<RoomOption> options = new ArrayList<>();
        String sql = "SELECT p.id, p.tenPhong FROM dbo.PhongKham p JOIN dbo.Khoa k ON k.id=p.maKhoa AND k.isDeleted=0 WHERE p.isDeleted=0 AND k.maCoSo=? ORDER BY p.tenPhong";
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) options.add(new RoomOption(rs.getInt(1), rs.getString(2)));
            }
            return List.copyOf(options);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh sách phòng khám.", ex);
        }
    }

    List<RoomVisitDetail> listRoomReport(int facilityId, LocalDateTime from, LocalDateTime to,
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

        Map<Integer, List<RoomServiceLine>> servicesByVisit = new HashMap<>();
        List<RoomVisitDetail> visits = new ArrayList<>();
        try (var lease = connections.acquire()) {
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
                try (var sps = lease.connection().prepareStatement(svcSql)) {
                    int sidx = 1;
                    sps.setInt(sidx++, facilityId);
                    sps.setTimestamp(sidx++, Timestamp.valueOf(from));
                    sps.setTimestamp(sidx++, Timestamp.valueOf(to));
                    if (roomId != null) sps.setInt(sidx, roomId);
                    try (var srs = sps.executeQuery()) {
                        while (srs.next()) {
                            servicesByVisit.computeIfAbsent(srs.getInt("maLuotKham"), k -> new ArrayList<>())
                                    .add(new RoomServiceLine(
                                            srs.getString("moTa"), srs.getInt("sl"),
                                            nz(srs.getBigDecimal("thanhTien")), nz(srs.getBigDecimal("mienGiam")),
                                            nz(srs.getBigDecimal("thuBn"))));
                        }
                    }
                }
            }

            try (var ps = lease.connection().prepareStatement(sql.toString())) {
                int idx = 1;
                ps.setInt(idx++, facilityId);
                ps.setTimestamp(idx++, Timestamp.valueOf(from));
                ps.setTimestamp(idx++, Timestamp.valueOf(to));
                if (roomId != null) ps.setInt(idx, roomId);
                try (var rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int visitId = rs.getInt("visitId");
                        var dob = rs.getDate("ngaySinh");
                        String yr = dob == null ? "" : String.valueOf(dob.toLocalDate().getYear());
                        String g = rs.getString("gioiTinh");
                        boolean fem = "F".equalsIgnoreCase(g) || "NU".equalsIgnoreCase(g) || "NỮ".equalsIgnoreCase(g);
                        visits.add(new RoomVisitDetail(
                                visitId, rs.getString("ngay"), rs.getString("tenPhong"), rs.getString("tenBenhNhan"),
                                fem ? "" : yr, fem ? yr : "", rs.getString("diaChi"),
                                nz(rs.getBigDecimal("thanhTien")), nz(rs.getBigDecimal("mienGiam")),
                                nz(rs.getBigDecimal("thuCuaBn")), nz(rs.getBigDecimal("daThu")),
                                servicesByVisit.getOrDefault(visitId, List.of())));
                    }
                }
            }
            return List.copyOf(visits);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được báo cáo theo phòng khám: " + ex.getMessage(), ex);
        }
    }

    List<String> listService019FilterValues(int facilityId, String filterKey) {
        String sql = switch (filterKey) {
            case "ORDER_ROOM", "EXEC_ROOM" -> "SELECT DISTINCT p.tenPhong FROM dbo.PhongKham p JOIN dbo.Khoa k ON k.id=p.maKhoa AND k.isDeleted=0 WHERE p.isDeleted=0 AND k.maCoSo=? ORDER BY p.tenPhong";
            case "SVC_GROUP" -> "SELECT DISTINCT loaiDoiTuong FROM dbo.ChiTietHoaDon WHERE isDeleted = 0 AND loaiDoiTuong IS NOT NULL ORDER BY loaiDoiTuong";
            case "SERVICE" -> "SELECT DISTINCT TOP 100 moTa FROM dbo.ChiTietHoaDon WHERE isDeleted = 0 AND loaiDoiTuong <> 'DON_THUOC' AND moTa IS NOT NULL ORDER BY moTa";
            case "DRUG_SUPPLY" -> "SELECT DISTINCT TOP 100 moTa FROM dbo.ChiTietHoaDon WHERE isDeleted = 0 AND loaiDoiTuong = 'DON_THUOC' AND moTa IS NOT NULL ORDER BY moTa";
            case "ACCT_GROUP", "SVC_SUBJECT" -> "SELECT DISTINCT doiTuongThanhToan FROM dbo.ChiTietHoaDon WHERE isDeleted = 0 AND doiTuongThanhToan IS NOT NULL ORDER BY doiTuongThanhToan";
            case "RECEIPT_BOOK" -> "SELECT DISTINCT soThu FROM dbo.PhieuThu WHERE isDeleted = 0 AND soThu IS NOT NULL AND soThu <> N'' ORDER BY soThu";
            case "CASHIER", "ORDER_DOCTOR" -> "SELECT DISTINCT ho + N' ' + ten FROM dbo.NhanVien WHERE isDeleted = 0 ORDER BY 1";
            default -> null;
        };
        if (sql == null) return List.of();
        List<String> options = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            if ("ORDER_ROOM".equals(filterKey) || "EXEC_ROOM".equals(filterKey)) ps.setInt(1, facilityId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    String v = rs.getString(1);
                    if (v != null && !v.isBlank()) options.add(v);
                }
            }
            return List.copyOf(options);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh sách lọc.", ex);
        }
    }

    List<Service019RawRow> listService019Report(int facilityId, int searchByIndex, LocalDateTime from, LocalDateTime to) {
        String dateCol = switch (searchByIndex) {
            case 1 -> "l.thoiGianTiepNhan";
            case 2 -> "h.ngayLap";
            default -> "COALESCE(pt.ngayThu, h.ngayLap, l.thoiGianTiepNhan)";
        };
        String sql = "SELECT CONVERT(VARCHAR(10), " + dateCol + ", 103) AS ngay, "
                + "ISNULL(r.tenPhong, N'(Chưa phân phòng)') AS tenPhong, "
                + "ISNULL(ct.loaiDoiTuong, N'KHAC') AS loaiDichVu, "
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
                + "WHERE ct.isDeleted = 0 AND l.maCoSo = ? AND " + dateCol + " >= ? AND " + dateCol + " <= ? "
                + "ORDER BY " + dateCol + " DESC, tenPhong, loaiDichVu, tenDichVu";

        List<Service019RawRow> rows = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            ps.setTimestamp(2, Timestamp.valueOf(from));
            ps.setTimestamp(3, Timestamp.valueOf(to));
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Service019RawRow(
                            rs.getString("ngay"), rs.getString("tenPhong"), rs.getString("loaiDichVu"),
                            rs.getString("tenDichVu"), rs.getString("maBN"), rs.getString("tenBenhNhan"),
                            rs.getString("hinhThucDieuTri"), rs.getString("loaiDangKyKham"),
                            rs.getString("doiTuongKham"), rs.getString("doiTuongThanhToan"),
                            rs.getString("soThu"), rs.getString("thuNgan"), rs.getString("nguoiThucHien"),
                            rs.getInt("soLuong"), nz(rs.getBigDecimal("donGia")),
                            nz(rs.getBigDecimal("thanhTien")), nz(rs.getBigDecimal("mienGiam")),
                            nz(rs.getBigDecimal("thuCuaBn")), nz(rs.getBigDecimal("daThu"))));
                }
            }
            return List.copyOf(rows);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được báo cáo dịch vụ (019): " + ex.getMessage(), ex);
        }
    }

    ClinicSummaryStats getClinicSummary(int facilityId, LocalDateTime from, LocalDateTime to) {
        String visitSql = "SELECT COUNT(*) FROM dbo.LuotKham WHERE isDeleted = 0 AND trangThai <> 'DA_HUY' AND maCoSo = ? AND thoiGianTiepNhan >= ? AND thoiGianTiepNhan <= ?";
        String invSql = "SELECT ISNULL(SUM(h.tongTien), 0), ISNULL(SUM(h.daThanhToan), 0), ISNULL(SUM(h.soTienGiamGia), 0) "
                + "FROM dbo.HoaDon h JOIN dbo.LuotKham l ON l.id = h.maLuotKham AND l.isDeleted = 0 AND l.trangThai <> 'DA_HUY' AND l.maCoSo=h.maCoSo AND l.maBenhNhan=h.maBenhNhan "
                + "WHERE h.isDeleted = 0 AND h.trangThai <> 'DA_HUY' AND h.maCoSo = ? AND l.thoiGianTiepNhan >= ? AND l.thoiGianTiepNhan <= ?";
        String lineSql = "SELECT "
                + "ISNULL(SUM(CASE WHEN ct.loaiDoiTuong = 'KHAM_BENH' THEN ct.soLuong * ct.donGia ELSE 0 END), 0), "
                + "ISNULL(SUM(CASE WHEN ct.loaiDoiTuong = 'DICH_VU_CLS' AND (UPPER(ISNULL(ct.moTa, N'')) LIKE N'%XÉT NGHIỆM%' OR UPPER(ISNULL(ct.moTa, N'')) LIKE N'%XET NGHIEM%' OR UPPER(ISNULL(ct.moTa, N'')) LIKE N'%SINH HÓA%' OR UPPER(ISNULL(ct.moTa, N'')) LIKE N'%HUYẾT HỌC%') THEN ct.soLuong * ct.donGia ELSE 0 END), 0), "
                + "ISNULL(SUM(CASE WHEN ct.loaiDoiTuong = 'DICH_VU_CLS' AND NOT (UPPER(ISNULL(ct.moTa, N'')) LIKE N'%XÉT NGHIỆM%' OR UPPER(ISNULL(ct.moTa, N'')) LIKE N'%XET NGHIEM%' OR UPPER(ISNULL(ct.moTa, N'')) LIKE N'%SINH HÓA%' OR UPPER(ISNULL(ct.moTa, N'')) LIKE N'%HUYẾT HỌC%') THEN ct.soLuong * ct.donGia ELSE 0 END), 0), "
                + "ISNULL(SUM(CASE WHEN ct.loaiDoiTuong = 'DON_THUOC' THEN ct.soLuong * ct.donGia ELSE 0 END), 0), "
                + "ISNULL(SUM(ct.soTienMienGiam), 0) "
                + "FROM dbo.ChiTietHoaDon ct "
                + "JOIN dbo.HoaDon h ON h.id = ct.maHoaDon AND h.isDeleted = 0 AND h.trangThai <> 'DA_HUY' "
                + "JOIN dbo.LuotKham l ON l.id = h.maLuotKham AND l.isDeleted = 0 AND l.trangThai <> 'DA_HUY' AND l.maCoSo=h.maCoSo AND l.maBenhNhan=h.maBenhNhan "
                + "WHERE ct.isDeleted = 0 AND h.maCoSo = ? AND l.thoiGianTiepNhan >= ? AND l.thoiGianTiepNhan <= ?";

        int visits = 0;
        BigDecimal totalRev = BigDecimal.ZERO, collected = BigDecimal.ZERO, invDisc = BigDecimal.ZERO;
        BigDecimal examRev = BigDecimal.ZERO, labRev = BigDecimal.ZERO, imgRev = BigDecimal.ZERO,
                drugRev = BigDecimal.ZERO, svcDisc = BigDecimal.ZERO;

        try (var lease = connections.acquire()) {
            try (var ps = lease.connection().prepareStatement(visitSql)) {
                ps.setInt(1, facilityId);
                ps.setTimestamp(2, Timestamp.valueOf(from));
                ps.setTimestamp(3, Timestamp.valueOf(to));
                try (var rs = ps.executeQuery()) { if (rs.next()) visits = rs.getInt(1); }
            }
            try (var ps = lease.connection().prepareStatement(invSql)) {
                ps.setInt(1, facilityId);
                ps.setTimestamp(2, Timestamp.valueOf(from));
                ps.setTimestamp(3, Timestamp.valueOf(to));
                try (var rs = ps.executeQuery()) {
                    if (rs.next()) {
                        totalRev = nz(rs.getBigDecimal(1));
                        collected = nz(rs.getBigDecimal(2));
                        invDisc = nz(rs.getBigDecimal(3));
                    }
                }
            }
            try (var ps = lease.connection().prepareStatement(lineSql)) {
                ps.setInt(1, facilityId);
                ps.setTimestamp(2, Timestamp.valueOf(from));
                ps.setTimestamp(3, Timestamp.valueOf(to));
                try (var rs = ps.executeQuery()) {
                    if (rs.next()) {
                        examRev = ResultSetDocHoTro.money(rs, 1);
                        labRev = ResultSetDocHoTro.money(rs, 2);
                        imgRev = ResultSetDocHoTro.money(rs, 3);
                        drugRev = ResultSetDocHoTro.money(rs, 4);
                        svcDisc = ResultSetDocHoTro.money(rs, 5);
                    }
                }
            }
            return new ClinicSummaryStats(visits, totalRev, examRev, labRev, imgRev, drugRev, collected, svcDisc, invDisc);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được thống kê Quản Lý Phòng Khám.", ex);
        }
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private static String formatServiceGroup(String code) {
        if (code == null) return "Khác";
        return switch (code.toUpperCase(Locale.ROOT)) {
            case "DICH_VU_CLS" -> "Cận lâm sàng (CLS)";
            case "KHAM_BENH" -> "Khám bệnh";
            case "DON_THUOC" -> "Thuốc / Vật tư";
            default -> code;
        };
    }
}
