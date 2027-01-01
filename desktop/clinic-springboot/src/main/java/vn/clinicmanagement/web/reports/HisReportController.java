package vn.clinicmanagement.web.reports;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.web.security.HisAuthFilter;
import vn.clinicmanagement.web.security.HisSessionPrincipal;
import vn.clinicmanagement.web.security.QuyenWeb;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/his/reports")
public class HisReportController {
    private final QuyenWeb quyen;

    public HisReportController(QuyenWeb quyen) { this.quyen = quyen; }

    @GetMapping("/overview")
    public Map<String, Object> overview(
            HttpServletRequest req,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to) throws SQLException {
        quyen.yeuCau("BAO_CAO", HanhDongQuyen.XEM_BAO_CAO_DOANH_THU);
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        LocalDate fromDate = parseDateOr(from, LocalDate.now().minusDays(29));
        LocalDate toDate = parseDateOr(to, LocalDate.now());
        Timestamp fTs = Timestamp.valueOf(fromDate.atStartOfDay());
        Timestamp tTs = Timestamp.valueOf(toDate.plusDays(1).atStartOfDay());

        int totalVisits = 0;
        int completedVisits = 0;
        int completedCls = 0;
        int dispensedRx = 0;
        BigDecimal grossCollected = BigDecimal.ZERO;
        BigDecimal totalRefunded = BigDecimal.ZERO;
        List<Map<String, Object>> byMethod = new ArrayList<>();
        List<Map<String, Object>> byDay = new ArrayList<>();

        try (Connection conn = SqlConnection.getConnection()) {
            // Visits KPI
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*) AS total, SUM(CASE WHEN trangThai = 'HOAN_THANH' THEN 1 ELSE 0 END) AS done "
                            + "FROM dbo.LuotKham WHERE maCoSo = ? AND isDeleted = 0 AND thoiGianTiepNhan >= ? AND thoiGianTiepNhan < ?")) {
                ps.setInt(1, p.facilityId());
                ps.setTimestamp(2, fTs);
                ps.setTimestamp(3, tTs);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        totalVisits = rs.getInt(1);
                        completedVisits = rs.getInt(2);
                    }
                }
            }

            // CLS KPI
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*) FROM dbo.ChiDinhDichVu cd JOIN dbo.LuotKham lk ON lk.id = cd.maLuotKham "
                            + "WHERE lk.maCoSo = ? AND cd.isDeleted = 0 AND cd.trangThai = 'DA_CO_KET_QUA' "
                            + "AND cd.thoiGianTraKetQua >= ? AND cd.thoiGianTraKetQua < ?")) {
                ps.setInt(1, p.facilityId());
                ps.setTimestamp(2, fTs);
                ps.setTimestamp(3, tTs);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) completedCls = rs.getInt(1);
                }
            }

            // Prescriptions KPI
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*) FROM dbo.DonThuoc WHERE maCoSo = ? AND isDeleted = 0 AND trangThai = 'DA_XUAT_HET' "
                            + "AND ngayCapThuoc >= ? AND ngayCapThuoc < ?")) {
                ps.setInt(1, p.facilityId());
                ps.setTimestamp(2, fTs);
                ps.setTimestamp(3, tTs);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) dispensedRx = rs.getInt(1);
                }
            }

            // Revenue KPI + by payment method
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT ISNULL(pt.phuongThuc, 'TIEN_MAT') AS method, "
                            + "SUM(CASE WHEN pt.loaiPhieu = 'HOAN_TRA' THEN 0 ELSE pt.soTien END) AS collected, "
                            + "SUM(CASE WHEN pt.loaiPhieu = 'HOAN_TRA' THEN pt.soTien ELSE 0 END) AS refunded, "
                            + "COUNT(*) AS txCount "
                            + "FROM dbo.PhieuThu pt JOIN dbo.HoaDon h ON h.id = pt.maHoaDon JOIN dbo.LuotKham lk ON lk.id = h.maLuotKham "
                            + "WHERE lk.maCoSo = ? AND pt.isDeleted = 0 AND pt.ngayThu >= ? AND pt.ngayThu < ? "
                            + "GROUP BY ISNULL(pt.phuongThuc, 'TIEN_MAT')")) {
                ps.setInt(1, p.facilityId());
                ps.setTimestamp(2, fTs);
                ps.setTimestamp(3, tTs);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        BigDecimal col = nz(rs.getBigDecimal("collected"));
                        BigDecimal ref = nz(rs.getBigDecimal("refunded"));
                        grossCollected = grossCollected.add(col);
                        totalRefunded = totalRefunded.add(ref);
                        byMethod.add(Map.of(
                                "method", safe(rs.getString("method")),
                                "collected", col,
                                "refunded", ref,
                                "net", col.subtract(ref),
                                "txCount", rs.getInt("txCount")
                        ));
                    }
                }
            }

            // Daily revenue
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT CAST(pt.ngayThu AS DATE) AS d, "
                            + "SUM(CASE WHEN pt.loaiPhieu = 'HOAN_TRA' THEN -pt.soTien ELSE pt.soTien END) AS netAmount, "
                            + "COUNT(*) AS txCount "
                            + "FROM dbo.PhieuThu pt JOIN dbo.HoaDon h ON h.id = pt.maHoaDon JOIN dbo.LuotKham lk ON lk.id = h.maLuotKham "
                            + "WHERE lk.maCoSo = ? AND pt.isDeleted = 0 AND pt.ngayThu >= ? AND pt.ngayThu < ? "
                            + "GROUP BY CAST(pt.ngayThu AS DATE) ORDER BY d ASC")) {
                ps.setInt(1, p.facilityId());
                ps.setTimestamp(2, fTs);
                ps.setTimestamp(3, tTs);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        byDay.add(Map.of(
                                "date", rs.getDate(1).toString(),
                                "netAmount", nz(rs.getBigDecimal(2)),
                                "txCount", rs.getInt(3)
                        ));
                    }
                }
            }
        }

        Map<String, Object> kpi = new LinkedHashMap<>();
        kpi.put("totalVisits", totalVisits);
        kpi.put("completedVisits", completedVisits);
        kpi.put("completedCls", completedCls);
        kpi.put("dispensedRx", dispensedRx);
        kpi.put("grossCollected", grossCollected);
        kpi.put("totalRefunded", totalRefunded);
        kpi.put("netRevenue", grossCollected.subtract(totalRefunded));

        return Map.of("from", fromDate.toString(), "to", toDate.toString(), "kpi", kpi, "byMethod", byMethod, "byDay", byDay);
    }

    @GetMapping("/revenue-by-department")
    public List<Map<String, Object>> byDepartment(
            HttpServletRequest req,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to) throws SQLException {
        quyen.yeuCau("BAO_CAO", HanhDongQuyen.XEM_BAO_CAO_DOANH_THU);
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        LocalDate fromDate = parseDateOr(from, LocalDate.now().minusDays(29));
        LocalDate toDate = parseDateOr(to, LocalDate.now());
        Timestamp fTs = Timestamp.valueOf(fromDate.atStartOfDay());
        Timestamp tTs = Timestamp.valueOf(toDate.plusDays(1).atStartOfDay());

        List<Map<String, Object>> rows = new ArrayList<>();
        String sql = "SELECT ISNULL(k.tenKhoa, N'Khác') AS tenKhoa, COUNT(DISTINCT lk.id) AS visitCount, "
                + "ISNULL(SUM(h.tongTien), 0) AS totalBilled, ISNULL(SUM(h.daThanhToan), 0) AS totalPaid "
                + "FROM dbo.LuotKham lk "
                + "LEFT JOIN dbo.Khoa k ON k.id = lk.maKhoa "
                + "LEFT JOIN dbo.HoaDon h ON h.maLuotKham = lk.id AND h.isDeleted = 0 AND h.trangThai <> 'DA_HUY' "
                + "WHERE lk.maCoSo = ? AND lk.isDeleted = 0 AND lk.thoiGianTiepNhan >= ? AND lk.thoiGianTiepNhan < ? "
                + "GROUP BY ISNULL(k.tenKhoa, N'Khác') ORDER BY totalPaid DESC, visitCount DESC";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, p.facilityId());
            ps.setTimestamp(2, fTs);
            ps.setTimestamp(3, tTs);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(Map.of(
                            "tenKhoa", safe(rs.getString("tenKhoa")),
                            "visitCount", rs.getInt("visitCount"),
                            "totalBilled", nz(rs.getBigDecimal("totalBilled")),
                            "totalPaid", nz(rs.getBigDecimal("totalPaid"))
                    ));
                }
            }
        }
        return rows;
    }

    @GetMapping("/inventory-summary")
    public Map<String, Object> inventorySummary(
            HttpServletRequest req,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) throws SQLException {
        quyen.yeuCau("BAO_CAO", HanhDongQuyen.XEM_BAO_CAO_KHO);
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        LocalDate fromDate = parseDateOr(from, LocalDate.now().minusDays(29));
        LocalDate toDate = parseDateOr(to, LocalDate.now());
        Timestamp fTs = Timestamp.valueOf(fromDate.atStartOfDay());
        Timestamp tTs = Timestamp.valueOf(toDate.plusDays(1).atStartOfDay());

        int safePage = Math.max(1, page);
        int safeSize = Math.min(200, Math.max(10, pageSize));
        int offset = (safePage - 1) * safeSize;
        String kw = keyword.trim();

        String where = "FROM dbo.Item i WHERE i.isDeleted = 0 "
                + (kw.isEmpty() ? "" : "AND (ISNULL(i.maItem,'') LIKE ? OR ISNULL(i.tenItem,N'') LIKE ?) ");

        long total = 0;
        List<Map<String, Object>> rows = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection()) {
            try (PreparedStatement cnt = conn.prepareStatement("SELECT COUNT(*) " + where)) {
                if (!kw.isEmpty()) {
                    String like = "%" + kw + "%";
                    cnt.setString(1, like);
                    cnt.setString(2, like);
                }
                try (ResultSet rs = cnt.executeQuery()) {
                    if (rs.next()) total = rs.getLong(1);
                }
            }

            String sql = "SELECT i.maItem, i.tenItem, i.donViCoBan, i.loaiItem, "
                    + "ISNULL((SELECT SUM(CASE WHEN tx.soLuongThayDoi > 0 THEN tx.soLuongThayDoi ELSE 0 END) "
                    + "        FROM dbo.InventoryTransaction tx JOIN dbo.Kho k ON k.id = tx.maKho "
                    + "        WHERE tx.maItem = i.id AND k.maCoSo = ? AND tx.isDeleted = 0 AND tx.thoiGian >= ? AND tx.thoiGian < ?), 0) AS qtyIn, "
                    + "ISNULL((SELECT SUM(CASE WHEN tx.soLuongThayDoi < 0 THEN -tx.soLuongThayDoi ELSE 0 END) "
                    + "        FROM dbo.InventoryTransaction tx JOIN dbo.Kho k ON k.id = tx.maKho "
                    + "        WHERE tx.maItem = i.id AND k.maCoSo = ? AND tx.isDeleted = 0 AND tx.thoiGian >= ? AND tx.thoiGian < ?), 0) AS qtyOut, "
                    + "ISNULL((SELECT SUM(t.soLuongTon) FROM dbo.TonKho t JOIN dbo.Kho k ON k.id = t.maKho "
                    + "        WHERE t.maItem = i.id AND k.maCoSo = ? AND t.isDeleted = 0 AND k.isDeleted = 0), 0) AS currentStock, "
                    + "ISNULL((SELECT SUM(t.soLuongTon * ISNULL(t.giaNhap, 0)) FROM dbo.TonKho t JOIN dbo.Kho k ON k.id = t.maKho "
                    + "        WHERE t.maItem = i.id AND k.maCoSo = ? AND t.isDeleted = 0 AND k.isDeleted = 0), 0) AS stockValue "
                    + where
                    + "ORDER BY i.tenItem ASC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                int idx = 1;
                ps.setInt(idx++, p.facilityId());
                ps.setTimestamp(idx++, fTs);
                ps.setTimestamp(idx++, tTs);
                ps.setInt(idx++, p.facilityId());
                ps.setTimestamp(idx++, fTs);
                ps.setTimestamp(idx++, tTs);
                ps.setInt(idx++, p.facilityId());
                ps.setInt(idx++, p.facilityId());
                if (!kw.isEmpty()) {
                    String like = "%" + kw + "%";
                    ps.setString(idx++, like);
                    ps.setString(idx++, like);
                }
                ps.setInt(idx++, offset);
                ps.setInt(idx, safeSize);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        rows.add(Map.of(
                                "maItem", safe(rs.getString("maItem")),
                                "tenItem", safe(rs.getString("tenItem")),
                                "donVi", safe(rs.getString("donViCoBan")),
                                "loaiItem", safe(rs.getString("loaiItem")),
                                "qtyIn", nz(rs.getBigDecimal("qtyIn")),
                                "qtyOut", nz(rs.getBigDecimal("qtyOut")),
                                "currentStock", nz(rs.getBigDecimal("currentStock")),
                                "stockValue", nz(rs.getBigDecimal("stockValue"))
                        ));
                    }
                }
            }
        }
        return Map.of("items", rows, "total", total, "page", safePage, "pageSize", safeSize);
    }

    @GetMapping("/print-data")
    public Map<String, Object> printData(
            HttpServletRequest req,
            @RequestParam String type,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(defaultValue = "ALL") String paymentMethod,
            @RequestParam(defaultValue = "ALL") String subjectType,
            @RequestParam(defaultValue = "ALL") String serviceGroup,
            @RequestParam(defaultValue = "false") boolean paidOnly,
            @RequestParam(defaultValue = "false") boolean withPatient) throws SQLException {
        quyen.yeuCau("BAO_CAO", HanhDongQuyen.XEM_BAO_CAO_DOANH_THU);
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        LocalDate fromDate = parseDateOr(from, LocalDate.now().minusDays(29));
        LocalDate toDate = parseDateOr(to, LocalDate.now());
        Timestamp fTs = Timestamp.valueOf(fromDate.atStartOfDay());
        Timestamp tTs = Timestamp.valueOf(toDate.plusDays(1).atStartOfDay());
        String reportType = type == null ? "PHIEU_THU" : type.trim().toUpperCase(Locale.ROOT);

        List<Map<String, Object>> rows = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection()) {
            if ("PHIEU_THU".equals(reportType)) {
                StringBuilder sql = new StringBuilder(
                        "SELECT ISNULL(pt.soThu, CONCAT('PT-', pt.id)) AS soThu, pt.ngayThu, lk.thoiGianTiepNhan, "
                                + "LTRIM(RTRIM(CONCAT(ISNULL(b.ho, N''), N' ', ISNULL(b.ten, N'')))) AS tenBN, "
                                + "b.ngaySinh, ISNULL(b.gioiTinh, '') AS gioiTinh, ISNULL(b.diaChi, N'') AS diaChi, "
                                + "ISNULL(pt.loaiPhieu, 'THU_TIEN') AS loaiPhieu, "
                                + "ISNULL(h.soHoaDon, CONCAT('HD-', h.id)) AS maVienPhi, "
                                + "ISNULL(pt.phuongThuc, 'TIEN_MAT') AS phuongThuc, "
                                + "CASE WHEN pt.loaiPhieu = 'HOAN_TRA' THEN 0 ELSE ISNULL(pt.soTien, 0) END AS soTienThu, "
                                + "CASE WHEN pt.loaiPhieu = 'HOAN_TRA' THEN ISNULL(pt.soTien, 0) ELSE 0 END AS soTienHoan, "
                                + "ISNULL(pt.ghiChu, N'') AS ghiChu "
                                + "FROM dbo.PhieuThu pt "
                                + "JOIN dbo.HoaDon h ON h.id = pt.maHoaDon "
                                + "JOIN dbo.LuotKham lk ON lk.id = h.maLuotKham "
                                + "JOIN dbo.BenhNhan b ON b.id = lk.maBenhNhan "
                                + "WHERE lk.maCoSo = ? AND pt.isDeleted = 0 AND pt.ngayThu >= ? AND pt.ngayThu < ? ");
                List<Object> params = new ArrayList<>(List.of(p.facilityId(), fTs, tTs));
                if (!"ALL".equalsIgnoreCase(paymentMethod)) {
                    sql.append("AND ISNULL(pt.phuongThuc, 'TIEN_MAT') = ? ");
                    params.add(paymentMethod);
                }
                if (!"ALL".equalsIgnoreCase(subjectType)) {
                    sql.append("AND ISNULL(lk.doiTuongKham, 'THU_PHI') = ? ");
                    params.add(subjectType);
                }
                sql.append("ORDER BY pt.ngayThu DESC, pt.id DESC");
                try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                    for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            java.sql.Date ns = rs.getDate("ngaySinh");
                            String yr = ns != null ? String.valueOf(ns.toLocalDate().getYear()) : "";
                            String gt = safe(rs.getString("gioiTinh"));
                            boolean isMale = "M".equalsIgnoreCase(gt) || "NAM".equalsIgnoreCase(gt);
                            Map<String, Object> m = new LinkedHashMap<>();
                            m.put("soThu", safe(rs.getString("soThu")));
                            m.put("ngayThu", fmtTs(rs.getTimestamp("ngayThu")));
                            m.put("ngayDenKham", fmtTs(rs.getTimestamp("thoiGianTiepNhan")));
                            m.put("tenBenhNhan", safe(rs.getString("tenBN")));
                            m.put("namSinhNam", isMale ? yr : "");
                            m.put("namSinhNu", !isMale ? yr : "");
                            m.put("diaChi", safe(rs.getString("diaChi")));
                            m.put("loaiPhieu", safe(rs.getString("loaiPhieu")));
                            m.put("maVienPhi", safe(rs.getString("maVienPhi")));
                            m.put("phuongThuc", safe(rs.getString("phuongThuc")));
                            m.put("soTienThu", nz(rs.getBigDecimal("soTienThu")));
                            m.put("soTienHoan", nz(rs.getBigDecimal("soTienHoan")));
                            m.put("ghiChu", safe(rs.getString("ghiChu")));
                            rows.add(m);
                        }
                    }
                }
            } else if ("PHONG_KHAM".equals(reportType)) {
                StringBuilder sql = new StringBuilder(
                        "SELECT ISNULL(k.tenKhoa, N'Khoa Khám Bệnh') AS tenKhoa, ISNULL(pk.tenPhong, N'Chưa phân phòng') AS tenPhong, "
                                + "COUNT(DISTINCT lk.id) AS soLuotKham, "
                                + "ISNULL(SUM(h.tongTien), 0) AS tongChiPhi, "
                                + "ISNULL(SUM(h.soTienBaoHiemChiTra), 0) AS bhytChiTra, "
                                + "ISNULL(SUM(h.soTienGiamGia), 0) AS mienGiam, "
                                + "ISNULL(SUM(h.soTienBenhNhanChiTra), 0) AS bnCanThu, "
                                + "ISNULL(SUM(h.daThanhToan), 0) AS daThu "
                                + "FROM dbo.LuotKham lk "
                                + "LEFT JOIN dbo.Khoa k ON k.id = lk.maKhoa "
                                + "LEFT JOIN dbo.PhongKham pk ON pk.id = lk.maPhongKham "
                                + "LEFT JOIN dbo.HoaDon h ON h.maLuotKham = lk.id AND h.isDeleted = 0 AND h.trangThai <> 'DA_HUY' "
                                + "WHERE lk.maCoSo = ? AND lk.isDeleted = 0 AND lk.thoiGianTiepNhan >= ? AND lk.thoiGianTiepNhan < ? ");
                List<Object> params = new ArrayList<>(List.of(p.facilityId(), fTs, tTs));
                if (paidOnly) sql.append("AND ISNULL(h.daThanhToan, 0) > 0 ");
                if (!"ALL".equalsIgnoreCase(subjectType)) {
                    sql.append("AND ISNULL(lk.doiTuongKham, 'THU_PHI') = ? ");
                    params.add(subjectType);
                }
                sql.append("GROUP BY ISNULL(k.tenKhoa, N'Khoa Khám Bệnh'), ISNULL(pk.tenPhong, N'Chưa phân phòng') "
                        + "ORDER BY daThu DESC, soLuotKham DESC");
                try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                    for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            Map<String, Object> m = new LinkedHashMap<>();
                            m.put("tenKhoa", safe(rs.getString("tenKhoa")));
                            m.put("tenPhong", safe(rs.getString("tenPhong")));
                            m.put("soLuotKham", rs.getInt("soLuotKham"));
                            m.put("tongChiPhi", nz(rs.getBigDecimal("tongChiPhi")));
                            m.put("bhytChiTra", nz(rs.getBigDecimal("bhytChiTra")));
                            m.put("mienGiam", nz(rs.getBigDecimal("mienGiam")));
                            m.put("bnCanThu", nz(rs.getBigDecimal("bnCanThu")));
                            m.put("daThu", nz(rs.getBigDecimal("daThu")));
                            rows.add(m);
                        }
                    }
                }
            } else if ("LOAI_HINH_DV".equals(reportType) || "DICH_VU_019".equals(reportType)) {
                StringBuilder sql = new StringBuilder(
                        "SELECT ISNULL(ct.loaiDoiTuong, 'DICH_VU') AS nhom, ISNULL(ct.moTa, N'Dịch vụ khác') AS noiDung, "
                                + "SUM(ISNULL(ct.soLuong, 1)) AS soLuong, "
                                + "AVG(ISNULL(ct.donGia, 0)) AS donGia, "
                                + "SUM(ISNULL(ct.soLuong, 1) * ISNULL(ct.donGia, 0)) AS thanhTien, "
                                + "SUM(ISNULL(ct.soTienMienGiam, 0)) AS mienGiam, "
                                + "SUM(ISNULL(ct.soTienBenhNhan, 0)) AS canThu, "
                                + "SUM(CASE WHEN h.trangThai = 'DA_THANH_TOAN' THEN ISNULL(ct.soTienBenhNhan, 0) "
                                + "         WHEN h.tongTien > 0 THEN ROUND(ISNULL(ct.soTienBenhNhan, 0) * ISNULL(h.daThanhToan, 0) / h.tongTien, 0) ELSE 0 END) AS daThu "
                                + "FROM dbo.ChiTietHoaDon ct "
                                + "JOIN dbo.HoaDon h ON h.id = ct.maHoaDon "
                                + "JOIN dbo.LuotKham lk ON lk.id = h.maLuotKham "
                                + "WHERE lk.maCoSo = ? AND ct.isDeleted = 0 AND h.isDeleted = 0 AND h.trangThai <> 'DA_HUY' "
                                + "AND h.ngayLap >= ? AND h.ngayLap < ? ");
                List<Object> params = new ArrayList<>(List.of(p.facilityId(), fTs, tTs));
                if (paidOnly) sql.append("AND ISNULL(h.daThanhToan, 0) > 0 ");
                if (!"ALL".equalsIgnoreCase(subjectType)) {
                    sql.append("AND ISNULL(lk.doiTuongKham, 'THU_PHI') = ? ");
                    params.add(subjectType);
                }
                if (!"ALL".equalsIgnoreCase(serviceGroup)) {
                    sql.append("AND UPPER(ISNULL(ct.loaiDoiTuong, '')) LIKE ? ");
                    params.add("%" + serviceGroup.toUpperCase(Locale.ROOT) + "%");
                }
                sql.append("GROUP BY ISNULL(ct.loaiDoiTuong, 'DICH_VU'), ISNULL(ct.moTa, N'Dịch vụ khác') "
                        + "ORDER BY nhom, thanhTien DESC");
                try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                    for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            Map<String, Object> m = new LinkedHashMap<>();
                            m.put("nhom", safe(rs.getString("nhom")));
                            m.put("noiDung", safe(rs.getString("noiDung")));
                            m.put("soLuong", nz(rs.getBigDecimal("soLuong")));
                            m.put("donGia", nz(rs.getBigDecimal("donGia")));
                            m.put("thanhTien", nz(rs.getBigDecimal("thanhTien")));
                            m.put("mienGiam", nz(rs.getBigDecimal("mienGiam")));
                            m.put("canThu", nz(rs.getBigDecimal("canThu")));
                            m.put("daThu", nz(rs.getBigDecimal("daThu")));
                            rows.add(m);
                        }
                    }
                }
            } else {
                // DICH_VU_CHI_TIET_019
                StringBuilder sql = new StringBuilder(
                        "SELECT TOP 500 ISNULL(ct.loaiDoiTuong, 'DICH_VU') AS nhom, ISNULL(ct.moTa, N'Dịch vụ') AS noiDung, "
                                + "ISNULL(b.maBenhNhanFormat, CAST(b.id AS VARCHAR(20))) AS maBN, "
                                + "LTRIM(RTRIM(CONCAT(ISNULL(b.ho, N''), N' ', ISNULL(b.ten, N'')))) AS tenBN, "
                                + "ISNULL(pk.tenPhong, N'') AS tenPhong, "
                                + "LTRIM(RTRIM(CONCAT(ISNULL(bs.ho, N''), N' ', ISNULL(bs.ten, N'')))) AS nguoiThucHien, "
                                + "ISNULL(ct.soLuong, 1) AS soLuong, ISNULL(ct.donGia, 0) AS donGia, "
                                + "(ISNULL(ct.soLuong, 1) * ISNULL(ct.donGia, 0)) AS thanhTien, "
                                + "ISNULL(ct.soTienMienGiam, 0) AS mienGiam, ISNULL(ct.soTienBenhNhan, 0) AS bnPhaiTra, "
                                + "CASE WHEN h.trangThai = 'DA_THANH_TOAN' THEN ISNULL(ct.soTienBenhNhan, 0) "
                                + "     WHEN h.tongTien > 0 THEN ROUND(ISNULL(ct.soTienBenhNhan, 0) * ISNULL(h.daThanhToan, 0) / h.tongTien, 0) ELSE 0 END AS daThu "
                                + "FROM dbo.ChiTietHoaDon ct "
                                + "JOIN dbo.HoaDon h ON h.id = ct.maHoaDon "
                                + "JOIN dbo.LuotKham lk ON lk.id = h.maLuotKham "
                                + "JOIN dbo.BenhNhan b ON b.id = lk.maBenhNhan "
                                + "LEFT JOIN dbo.PhongKham pk ON pk.id = lk.maPhongKham "
                                + "LEFT JOIN dbo.NhanVien bs ON bs.id = lk.maBacSi "
                                + "WHERE lk.maCoSo = ? AND ct.isDeleted = 0 AND h.isDeleted = 0 AND h.trangThai <> 'DA_HUY' "
                                + "AND h.ngayLap >= ? AND h.ngayLap < ? ");
                List<Object> params = new ArrayList<>(List.of(p.facilityId(), fTs, tTs));
                if (paidOnly) sql.append("AND ISNULL(h.daThanhToan, 0) > 0 ");
                if (!"ALL".equalsIgnoreCase(subjectType)) {
                    sql.append("AND ISNULL(lk.doiTuongKham, 'THU_PHI') = ? ");
                    params.add(subjectType);
                }
                if (!"ALL".equalsIgnoreCase(serviceGroup)) {
                    sql.append("AND UPPER(ISNULL(ct.loaiDoiTuong, '')) LIKE ? ");
                    params.add("%" + serviceGroup.toUpperCase(Locale.ROOT) + "%");
                }
                sql.append("ORDER BY h.ngayLap DESC, ct.id DESC");
                try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                    for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            Map<String, Object> m = new LinkedHashMap<>();
                            m.put("nhom", safe(rs.getString("nhom")));
                            m.put("noiDung", safe(rs.getString("noiDung")));
                            m.put("maBN", safe(rs.getString("maBN")));
                            m.put("tenBN", safe(rs.getString("tenBN")));
                            m.put("tenPhong", safe(rs.getString("tenPhong")));
                            m.put("nguoiThucHien", safe(rs.getString("nguoiThucHien")));
                            m.put("soLuong", nz(rs.getBigDecimal("soLuong")));
                            m.put("donGia", nz(rs.getBigDecimal("donGia")));
                            m.put("thanhTien", nz(rs.getBigDecimal("thanhTien")));
                            m.put("mienGiam", nz(rs.getBigDecimal("mienGiam")));
                            m.put("bnPhaiTra", nz(rs.getBigDecimal("bnPhaiTra")));
                            m.put("daThu", nz(rs.getBigDecimal("daThu")));
                            rows.add(m);
                        }
                    }
                }
            }
        }

        return Map.of(
                "type", reportType,
                "from", fromDate.toString(),
                "to", toDate.toString(),
                "withPatient", withPatient,
                "paidOnly", paidOnly,
                "count", rows.size(),
                "rows", rows);
    }

    private static String fmtTs(Timestamp ts) {
        if (ts == null) return "";
        String s = ts.toLocalDateTime().toString().replace('T', ' ');
        return s.length() >= 16 ? s.substring(0, 16) : s;
    }

    private static LocalDate parseDateOr(String raw, LocalDate fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try { return LocalDate.parse(raw.trim()); } catch (Exception e) { return fallback; }
    }
    private static BigDecimal nz(BigDecimal b) { return b == null ? BigDecimal.ZERO : b; }
    private static String safe(String s) { return s == null ? "" : s.trim(); }
}
