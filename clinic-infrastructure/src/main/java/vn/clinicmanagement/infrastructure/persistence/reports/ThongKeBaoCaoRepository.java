package vn.clinicmanagement.infrastructure.persistence.reports;

import vn.clinicmanagement.application.reports.IDoanhThuBaoCaoDuLieuNguon;
import vn.clinicmanagement.application.reports.IKhoBaoCaoDuLieuNguon;
import vn.clinicmanagement.application.reports.ILuotKhamThongKeDuLieuNguon;
import vn.clinicmanagement.application.reports.IThongKeMoRongDuLieuNguon;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JDBC Repository cung cấp dữ liệu thật từ SQL Server cho toàn bộ 5 nhóm Báo Cáo Thống Kê:
 * 1. Tổng hợp lượt khám theo ngày
 * 2. Doanh thu viện phí theo khoa/phòng
 * 3. Xuất nhập tồn kho dược & vật tư
 * 4. Tỷ lệ bệnh tật theo nhóm ICD-10
 * 5. Hiệu suất phục vụ theo bác sĩ
 */
public class ThongKeBaoCaoRepository implements
        ILuotKhamThongKeDuLieuNguon,
        IDoanhThuBaoCaoDuLieuNguon,
        IKhoBaoCaoDuLieuNguon,
        IThongKeMoRongDuLieuNguon {

    private static final ThreadLocal<DecimalFormat> NUM_FMT = ThreadLocal.withInitial(() -> new DecimalFormat("#,###"));

    @Override
    public List<LuotKham> getVisits(LocalDate fromDate, LocalDate toDate, Integer facilityId, Integer deptId) {
        String sql = "SELECT id, maBenhNhan, maBacSi, maCoSo, maKhoa, maPhongKham, trangThai, ngayKham, "
                + "thoiGianTiepNhan, thoiGianBatDauKham, thoiGianKetThucKham, doiTuongKham "
                + "FROM dbo.LuotKham WHERE isDeleted = 0 AND ngayKham BETWEEN ? AND ? "
                + (facilityId != null && facilityId > 0 ? "AND maCoSo = ? " : "")
                + (deptId != null && deptId > 0 ? "AND maKhoa = ? " : "")
                + "ORDER BY ngayKham, id";
        List<LuotKham> list = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            ps.setDate(idx++, Date.valueOf(fromDate));
            ps.setDate(idx++, Date.valueOf(toDate));
            if (facilityId != null && facilityId > 0) ps.setInt(idx++, facilityId);
            if (deptId != null && deptId > 0) ps.setInt(idx, deptId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LuotKham lk = new LuotKham();
                    lk.setId(rs.getInt("id"));
                    lk.setMaBenhNhan(rs.getInt("maBenhNhan"));
                    int bs = rs.getInt("maBacSi");
                    if (!rs.wasNull()) lk.setMaBacSi(bs);
                    lk.setMaCoSo(rs.getInt("maCoSo"));
                    lk.setMaKhoa(rs.getInt("maKhoa"));
                    int pk = rs.getInt("maPhongKham");
                    if (!rs.wasNull()) lk.setMaPhongKham(pk);
                    lk.setTrangThai(parseVisitStatus(rs.getString("trangThai")));
                    Date nk = rs.getDate("ngayKham");
                    if (nk != null) lk.setNgayKham(nk.toLocalDate());
                    Timestamp tn = rs.getTimestamp("thoiGianTiepNhan");
                    if (tn != null) lk.setThoiGianTiepNhan(tn.toLocalDateTime());
                    Timestamp bd = rs.getTimestamp("thoiGianBatDauKham");
                    if (bd != null) lk.setThoiGianBatDauKham(bd.toLocalDateTime());
                    Timestamp kt = rs.getTimestamp("thoiGianKetThucKham");
                    if (kt != null) lk.setThoiGianKetThucKham(kt.toLocalDateTime());
                    lk.setDoiTuongKham(parseDoiTuong(rs.getString("doiTuongKham")));
                    list.add(lk);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu lượt khám: " + ex.getMessage(), ex);
        }
        return list;
    }

    @Override
    public List<HoaDon> getInvoices(LocalDate fromDate, LocalDate toDate, Integer facilityId, Integer deptId) {
        String scope = """
                FROM dbo.HoaDon h
                JOIN dbo.LuotKham l ON l.id = h.maLuotKham AND l.maCoSo = h.maCoSo
                                   AND l.maBenhNhan = h.maBenhNhan AND l.isDeleted = 0
                JOIN dbo.BenhNhan p ON p.id = l.maBenhNhan AND p.isDeleted = 0
                """;
        String where = """
                WHERE h.isDeleted = 0 AND h.trangThai <> 'DA_HUY' AND l.trangThai <> 'DA_HUY'
                  AND h.ngayLap >= ? AND h.ngayLap < ?
                """ + (facilityId != null && facilityId > 0 ? " AND h.maCoSo = ?" : "")
                    + (deptId != null && deptId > 0 ? " AND l.maKhoa = ?" : "");
        Map<Integer, HoaDon> invoices = new LinkedHashMap<>();
        try (Connection conn = SqlConnection.getConnection()) {
            try (var ps = conn.prepareStatement("SELECT h.* " + scope + where + " ORDER BY h.ngayLap, h.id")) {
                bindInvoiceScope(ps, fromDate, toDate, facilityId, deptId);
                try (var rs = ps.executeQuery()) {
                    while (rs.next()) {
                        HoaDon hd = new HoaDon();
                        hd.setId(rs.getInt("id"));
                        hd.setSoHoaDon(rs.getString("soHoaDon"));
                        hd.setMaLuotKham(rs.getInt("maLuotKham"));
                        hd.setMaBenhNhan(rs.getInt("maBenhNhan"));
                        hd.setMaCoSo(rs.getInt("maCoSo"));
                        hd.setNgayLap(rs.getTimestamp("ngayLap").toLocalDateTime());
                        hd.setTongTien(nonNull(rs.getBigDecimal("tongTien")));
                        hd.setSoTienBaoHiemChiTra(nonNull(rs.getBigDecimal("soTienBaoHiemChiTra")));
                        hd.setSoTienBenhNhanChiTra(nonNull(rs.getBigDecimal("soTienBenhNhanChiTra")));
                        hd.setDaThanhToan(nonNull(rs.getBigDecimal("daThanhToan")));
                        hd.setSoTienGiamGia(nonNull(rs.getBigDecimal("soTienGiamGia")));
                        hd.setSoTienTamUng(nonNull(rs.getBigDecimal("soTienTamUng")));
                        hd.setTrangThai(parseInvoiceStatus(rs.getString("trangThai")));
                        invoices.put(hd.getId(), hd);
                    }
                }
            }
            if (invoices.isEmpty()) return List.of();
            try (var ps = conn.prepareStatement("SELECT d.* " + scope
                    + " JOIN dbo.ChiTietHoaDon d ON d.maHoaDon = h.id AND d.isDeleted = 0 " + where + " ORDER BY d.id")) {
                bindInvoiceScope(ps, fromDate, toDate, facilityId, deptId);
                try (var rs = ps.executeQuery()) {
                    while (rs.next()) {
                        var header = invoices.get(rs.getInt("maHoaDon"));
                        if (header == null) continue;
                        var line = new ChiTietHoaDon();
                        line.setLoaiDoiTuong(rs.getString("loaiDoiTuong"));
                        line.setMoTa(rs.getString("moTa"));
                        line.setSoLuong(rs.getBigDecimal("soLuong"));
                        line.setDonGia(rs.getBigDecimal("donGia"));
                        header.getChiTietHoaDons().add(line);
                    }
                }
            }
            try (var ps = conn.prepareStatement("SELECT r.maHoaDon, r.soTien, r.phuongThuc " + scope
                    + " JOIN dbo.PhieuThu r ON r.maHoaDon = h.id AND r.isDeleted = 0 " + where)) {
                bindInvoiceScope(ps, fromDate, toDate, facilityId, deptId);
                try (var rs = ps.executeQuery()) {
                    while (rs.next()) {
                        var header = invoices.get(rs.getInt("maHoaDon"));
                        if (header == null) continue;
                        var receipt = new PhieuThu();
                        receipt.setSoTien(rs.getBigDecimal("soTien"));
                        String method = rs.getString("phuongThuc");
                        if (method != null) {
                            try {
                                receipt.setPhuongThuc(PhuongThucThanhToan.valueOf(method.trim().toUpperCase(java.util.Locale.ROOT)));
                            } catch (IllegalArgumentException ex) {
                                receipt.setPhuongThuc(null);
                            }
                        } else {
                            receipt.setPhuongThuc(null);
                        }
                        header.getPhieuThus().add(receipt);
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu doanh thu hóa đơn.", ex);
        }
        return List.copyOf(invoices.values());
    }

    private static void bindInvoiceScope(PreparedStatement ps, LocalDate from, LocalDate to,
                                         Integer facility, Integer department) throws SQLException {
        int idx = 1;
        ps.setDate(idx++, Date.valueOf(from));
        ps.setDate(idx++, Date.valueOf(to.plusDays(1)));
        if (facility != null && facility > 0) ps.setInt(idx++, facility);
        if (department != null && department > 0) ps.setInt(idx, department);
    }

    @Override
    public List<TonKho> getBatches(Integer warehouseId) {
        return getBatches(warehouseId, null);
    }

    @Override
    public List<TonKho> getBatches(Integer warehouseId, Integer facilityId) {
        String sql = """
                SELECT t.id, t.maKho, t.maItem, t.soLo, t.hanSuDung, t.soLuongTon, t.giaNhap, t.giaBan
                FROM dbo.TonKho t JOIN dbo.Kho k ON k.id=t.maKho AND k.isDeleted=0
                JOIN dbo.Item i ON i.id=t.maItem AND i.isDeleted=0
                WHERE t.isDeleted=0
                """ + (facilityId != null && facilityId > 0 ? " AND k.maCoSo=?" : "")
                    + (warehouseId != null && warehouseId > 0 ? " AND t.maKho=?" : "")
                    + " ORDER BY t.hanSuDung, t.id";
        List<TonKho> list = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            if (facilityId != null && facilityId > 0) ps.setInt(idx++, facilityId);
            if (warehouseId != null && warehouseId > 0) ps.setInt(idx, warehouseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TonKho tk = new TonKho();
                    tk.setId(rs.getInt("id"));
                    tk.setMaKho(rs.getInt("maKho"));
                    tk.setMaItem(rs.getInt("maItem"));
                    tk.setSoLo(rs.getString("soLo"));
                    Date hsd = rs.getDate("hanSuDung");
                    if (hsd != null) tk.setHanSuDung(hsd.toLocalDate());
                    tk.setSoLuongTon(nonNull(rs.getBigDecimal("soLuongTon")));
                    tk.setGiaNhap(nonNull(rs.getBigDecimal("giaNhap")));
                    tk.setGiaBan(nonNull(rs.getBigDecimal("giaBan")));
                    list.add(tk);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu tồn kho: " + ex.getMessage(), ex);
        }
        return list;
    }

    @Override
    public MatHang getItemById(int itemId) {
        String sql = "SELECT id, maItem, tenItem, donViCoBan, giaNhapMacDinh, giaBanMacDinh, tonToiThieu FROM dbo.Item WHERE id = ? AND isDeleted = 0";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapItem(rs);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được mặt hàng #" + itemId, ex);
        }
        return null;
    }

    @Override
    public List<MatHang> getAllItems() {
        String sql = "SELECT id, maItem, tenItem, donViCoBan, giaNhapMacDinh, giaBanMacDinh, tonToiThieu FROM dbo.Item WHERE isDeleted = 0 ORDER BY id";
        List<MatHang> list = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapItem(rs));
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh mục mặt hàng: " + ex.getMessage(), ex);
        }
        return list;
    }

    @Override
    public List<Object[]> getIcd10Statistics(LocalDate fromDate, LocalDate toDate, int facilityId, Integer deptId) {
        long days = ChronoUnit.DAYS.between(fromDate, toDate) + 1;
        LocalDate prevTo = fromDate.minusDays(1);
        LocalDate prevFrom = prevTo.minusDays(days - 1);

        String sql = "SELECT i.maICD, i.tenBenh, "
                + "SUM(CASE WHEN lk.ngayKham BETWEEN ? AND ? THEN 1 ELSE 0 END) AS curCnt, "
                + "SUM(CASE WHEN lk.ngayKham BETWEEN ? AND ? THEN 1 ELSE 0 END) AS prevCnt "
                + "FROM dbo.ChanDoan cd "
                + "JOIN dbo.ICD i ON i.id = cd.maICD AND i.isDeleted = 0 "
                + "JOIN dbo.LuotKham lk ON lk.id = cd.maLuotKham AND lk.isDeleted = 0 "
                + "WHERE cd.isDeleted = 0 AND lk.trangThai <> 'DA_HUY' "
                + "  AND lk.ngayKham BETWEEN ? AND ? "
                + (facilityId > 0 ? "AND lk.maCoSo = ? " : "")
                + (deptId != null && deptId > 0 ? "AND lk.maKhoa = ? " : "")
                + "GROUP BY i.maICD, i.tenBenh "
                + "ORDER BY curCnt DESC, prevCnt DESC, i.maICD";

        List<Object[]> rows = new ArrayList<>();
        long totalCur = 0;
        List<Object[]> raw = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            ps.setDate(idx++, Date.valueOf(fromDate));
            ps.setDate(idx++, Date.valueOf(toDate));
            ps.setDate(idx++, Date.valueOf(prevFrom));
            ps.setDate(idx++, Date.valueOf(prevTo));
            ps.setDate(idx++, Date.valueOf(prevFrom));
            ps.setDate(idx++, Date.valueOf(toDate));
            if (facilityId > 0) ps.setInt(idx++, facilityId);
            if (deptId != null && deptId > 0) ps.setInt(idx, deptId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long cur = rs.getLong("curCnt");
                    long prev = rs.getLong("prevCnt");
                    totalCur += cur;
                    raw.add(new Object[]{rs.getString("maICD"), rs.getString("tenBenh"), prev, cur});
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được báo cáo bệnh tật ICD-10: " + ex.getMessage(), ex);
        }

        int stt = 1;
        for (Object[] r : raw) {
            String code = (String) r[0];
            String name = (String) r[1];
            long prev = (Long) r[2];
            long cur = (Long) r[3];
            double share = totalCur > 0 ? (cur * 100.0 / totalCur) : 0.0;
            rows.add(new Object[]{
                    String.valueOf(stt++),
                    code + " - " + name,
                    "Ca bệnh",
                    NUM_FMT.get().format(prev),
                    NUM_FMT.get().format(cur),
                    formatGrowth(prev, cur),
                    String.format("Chiếm %.1f%% tổng ca chẩn đoán trong kỳ", share)
            });
        }
        return rows;
    }

    @Override
    public List<Object[]> getDoctorPerformanceStatistics(LocalDate fromDate, LocalDate toDate, int facilityId, Integer deptId) {
        long days = ChronoUnit.DAYS.between(fromDate, toDate) + 1;
        LocalDate prevTo = fromDate.minusDays(1);
        LocalDate prevFrom = prevTo.minusDays(days - 1);

        String sql = "SELECT nv.maNhanVien, LTRIM(RTRIM(ISNULL(nv.ho, N'') + N' ' + ISNULL(nv.ten, N''))) AS hoTen, "
                + "SUM(CASE WHEN lk.ngayKham BETWEEN ? AND ? THEN 1 ELSE 0 END) AS curVisits, "
                + "SUM(CASE WHEN lk.ngayKham BETWEEN ? AND ? THEN 1 ELSE 0 END) AS prevVisits, "
                + "AVG(CASE WHEN lk.ngayKham BETWEEN ? AND ? AND lk.thoiGianBatDauKham IS NOT NULL AND lk.thoiGianKetThucKham >= lk.thoiGianBatDauKham "
                + "         THEN CAST(DATEDIFF(MINUTE, lk.thoiGianBatDauKham, lk.thoiGianKetThucKham) AS FLOAT) END) AS avgMinutes, "
                + "SUM(CASE WHEN lk.ngayKham BETWEEN ? AND ? THEN ISNULL(hd.tongTien, 0) ELSE 0 END) AS curRevenue "
                + "FROM dbo.LuotKham lk "
                + "JOIN dbo.NhanVien nv ON nv.id = lk.maBacSi "
                + "LEFT JOIN dbo.HoaDon hd ON hd.maLuotKham = lk.id AND hd.isDeleted = 0 AND hd.trangThai <> 'DA_HUY' "
                + "AND hd.maCoSo = lk.maCoSo AND hd.maBenhNhan = lk.maBenhNhan "
                + "WHERE lk.isDeleted = 0 AND lk.trangThai <> 'DA_HUY' "
                + "  AND lk.ngayKham BETWEEN ? AND ? "
                + (facilityId > 0 ? "AND lk.maCoSo = ? " : "")
                + (deptId != null && deptId > 0 ? "AND lk.maKhoa = ? " : "")
                + "GROUP BY nv.maNhanVien, nv.ho, nv.ten "
                + "ORDER BY curVisits DESC, curRevenue DESC, nv.maNhanVien";

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            ps.setDate(idx++, Date.valueOf(fromDate));
            ps.setDate(idx++, Date.valueOf(toDate));
            ps.setDate(idx++, Date.valueOf(prevFrom));
            ps.setDate(idx++, Date.valueOf(prevTo));
            ps.setDate(idx++, Date.valueOf(fromDate));
            ps.setDate(idx++, Date.valueOf(toDate));
            ps.setDate(idx++, Date.valueOf(fromDate));
            ps.setDate(idx++, Date.valueOf(toDate));
            ps.setDate(idx++, Date.valueOf(prevFrom));
            ps.setDate(idx++, Date.valueOf(toDate));
            if (facilityId > 0) ps.setInt(idx++, facilityId);
            if (deptId != null && deptId > 0) ps.setInt(idx, deptId);

            int stt = 1;
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String ma = rs.getString("maNhanVien");
                    String ten = rs.getString("hoTen");
                    long cur = rs.getLong("curVisits");
                    long prev = rs.getLong("prevVisits");
                    double avgMin = rs.getDouble("avgMinutes");
                    boolean hasAvg = !rs.wasNull();
                    BigDecimal rev = nonNull(rs.getBigDecimal("curRevenue"));
                    String note = String.format("Doanh thu: %s đ%s",
                            NUM_FMT.get().format(rev),
                            hasAvg ? String.format(" | TB %.0f phút/ca", avgMin) : "");
                    rows.add(new Object[]{
                            String.valueOf(stt++),
                            ma + " - " + ten,
                            "Lượt khám",
                            NUM_FMT.get().format(prev),
                            NUM_FMT.get().format(cur),
                            formatGrowth(prev, cur),
                            note
                    });
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được báo cáo hiệu suất bác sĩ: " + ex.getMessage(), ex);
        }
        return rows;
    }

    private static String formatGrowth(long prev, long cur) {
        if (prev == 0) return cur == 0 ? "0.0%" : "+100.0%";
        double pct = ((cur - prev) * 100.0) / prev;
        return String.format("%+.1f%%", pct);
    }

    private static MatHang mapItem(ResultSet rs) throws SQLException {
        MatHang mh = new MatHang();
        mh.setId(rs.getInt("id"));
        mh.setMaItem(rs.getString("maItem"));
        mh.setTenItem(rs.getString("tenItem"));
        mh.setDonViCoBan(rs.getString("donViCoBan"));
        mh.setGiaNhapMacDinh(nonNull(rs.getBigDecimal("giaNhapMacDinh")));
        mh.setGiaBanMacDinh(nonNull(rs.getBigDecimal("giaBanMacDinh")));
        mh.setTonToiThieu(nonNull(rs.getBigDecimal("tonToiThieu")));
        return mh;
    }

    private static BigDecimal nonNull(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private static TrangThaiLuotKham parseVisitStatus(String status) {
        if (status == null || status.isBlank()) return TrangThaiLuotKham.CHO_KHAM;
        if ("HOAN_TAT".equalsIgnoreCase(status)) return TrangThaiLuotKham.HOAN_THANH;
        try {
            return TrangThaiLuotKham.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return TrangThaiLuotKham.HOAN_THANH;
        }
    }

    private static DoiTuongKham parseDoiTuong(String raw) {
        if (raw == null || raw.isBlank()) return DoiTuongKham.THU_PHI;
        try {
            return DoiTuongKham.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return DoiTuongKham.THU_PHI;
        }
    }

    private static TrangThaiHoaDon parseInvoiceStatus(String status) {
        if (status == null || status.isBlank()) return TrangThaiHoaDon.CHO_THANH_TOAN;
        try {
            return TrangThaiHoaDon.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return TrangThaiHoaDon.DA_THANH_TOAN;
        }
    }
}
