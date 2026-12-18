package vn.clinicmanagement.infrastructure.persistence.reports;

import vn.clinicmanagement.application.reports.ports.IDoanhThuBaoCaoDuLieuNguon;
import vn.clinicmanagement.application.reports.ports.IKhoBaoCaoDuLieuNguon;
import vn.clinicmanagement.application.reports.ports.ILuotKhamThongKeDuLieuNguon;
import vn.clinicmanagement.application.reports.ports.IThongKeMoRongDuLieuNguon;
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

    private static final ThreadLocal<DecimalFormat> DINH_DANG_SO = ThreadLocal.withInitial(() -> new DecimalFormat("#,###"));

    @Override
    public List<LuotKham> layLuotKhamTheoKhoangNgay(LocalDate fromDate, LocalDate toDate, Integer facilityId, Integer deptId) {
        String sql = "SELECT id, maBenhNhan, maBacSi, maCoSo, maKhoa, maPhongKham, trangThai, ngayKham, "
                + "thoiGianTiepNhan, thoiGianBatDauKham, thoiGianKetThucKham, doiTuongKham "
                + "FROM dbo.LuotKham WHERE isDeleted = 0 AND ngayKham BETWEEN ? AND ? "
                + (facilityId != null && facilityId > 0 ? "AND maCoSo = ? " : "")
                + (deptId != null && deptId > 0 ? "AND maKhoa = ? " : "")
                + "ORDER BY ngayKham, id";
        List<LuotKham> danhSach = new ArrayList<>();
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
            int idx = 1;
            lenhTruyVan.setDate(idx++, Date.valueOf(fromDate));
            lenhTruyVan.setDate(idx++, Date.valueOf(toDate));
            if (facilityId != null && facilityId > 0) lenhTruyVan.setInt(idx++, facilityId);
            if (deptId != null && deptId > 0) lenhTruyVan.setInt(idx, deptId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    LuotKham lk = new LuotKham();
                    lk.setId(ketQuaTruyVan.getInt("id"));
                    lk.setMaBenhNhan(ketQuaTruyVan.getInt("maBenhNhan"));
                    int bs = ketQuaTruyVan.getInt("maBacSi");
                    if (!ketQuaTruyVan.wasNull()) lk.setMaBacSi(bs);
                    lk.setMaCoSo(ketQuaTruyVan.getInt("maCoSo"));
                    lk.setMaKhoa(ketQuaTruyVan.getInt("maKhoa"));
                    int pk = ketQuaTruyVan.getInt("maPhongKham");
                    if (!ketQuaTruyVan.wasNull()) lk.setMaPhongKham(pk);
                    lk.setTrangThai(parseVisitStatus(ketQuaTruyVan.getString("trangThai")));
                    Date nk = ketQuaTruyVan.getDate("ngayKham");
                    if (nk != null) lk.setNgayKham(nk.toLocalDate());
                    Timestamp tn = ketQuaTruyVan.getTimestamp("thoiGianTiepNhan");
                    if (tn != null) lk.setThoiGianTiepNhan(tn.toLocalDateTime());
                    Timestamp bd = ketQuaTruyVan.getTimestamp("thoiGianBatDauKham");
                    if (bd != null) lk.setThoiGianBatDauKham(bd.toLocalDateTime());
                    Timestamp kt = ketQuaTruyVan.getTimestamp("thoiGianKetThucKham");
                    if (kt != null) lk.setThoiGianKetThucKham(kt.toLocalDateTime());
                    lk.setDoiTuongKham(parseDoiTuong(ketQuaTruyVan.getString("doiTuongKham")));
                    danhSach.add(lk);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu lượt khám: " + ex.getMessage(), ex);
        }
        return danhSach;
    }

    @Override
    public List<HoaDon> layHoaDonTheoKhoangNgay(LocalDate fromDate, LocalDate toDate, Integer facilityId, Integer deptId) {
        String phamVi = """
                FROM dbo.HoaDon h
                JOIN dbo.LuotKham l ON l.id = h.maLuotKham AND l.maCoSo = h.maCoSo
                                   AND l.maBenhNhan = h.maBenhNhan AND l.isDeleted = 0
                JOIN dbo.BenhNhan p ON p.id = l.maBenhNhan AND p.isDeleted = 0
                """;
        String dieuKienLoc = """
                WHERE h.isDeleted = 0 AND h.trangThai <> 'DA_HUY' AND l.trangThai <> 'DA_HUY'
                  AND h.ngayLap >= ? AND h.ngayLap < ?
                """ + (facilityId != null && facilityId > 0 ? " AND h.maCoSo = ?" : "")
                    + (deptId != null && deptId > 0 ? " AND l.maKhoa = ?" : "");
        Map<Integer, HoaDon> cacHoaDon = new LinkedHashMap<>();
        try (Connection ketNoi = SqlConnection.getConnection()) {
            try (var lenhTruyVan = ketNoi.prepareStatement("SELECT h.* " + phamVi + dieuKienLoc + " ORDER BY h.ngayLap, h.id")) {
                bindInvoiceScope(lenhTruyVan, fromDate, toDate, facilityId, deptId);
                try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    while (ketQuaTruyVan.next()) {
                        HoaDon hd = new HoaDon();
                        hd.setId(ketQuaTruyVan.getInt("id"));
                        hd.setSoHoaDon(ketQuaTruyVan.getString("soHoaDon"));
                        hd.setMaLuotKham(ketQuaTruyVan.getInt("maLuotKham"));
                        hd.setMaBenhNhan(ketQuaTruyVan.getInt("maBenhNhan"));
                        hd.setMaCoSo(ketQuaTruyVan.getInt("maCoSo"));
                        hd.setNgayLap(ketQuaTruyVan.getTimestamp("ngayLap").toLocalDateTime());
                        hd.setTongTien(nonNull(ketQuaTruyVan.getBigDecimal("tongTien")));
                        hd.setSoTienBaoHiemChiTra(nonNull(ketQuaTruyVan.getBigDecimal("soTienBaoHiemChiTra")));
                        hd.setSoTienBenhNhanChiTra(nonNull(ketQuaTruyVan.getBigDecimal("soTienBenhNhanChiTra")));
                        hd.setDaThanhToan(nonNull(ketQuaTruyVan.getBigDecimal("daThanhToan")));
                        hd.setSoTienGiamGia(nonNull(ketQuaTruyVan.getBigDecimal("soTienGiamGia")));
                        hd.setSoTienTamUng(nonNull(ketQuaTruyVan.getBigDecimal("soTienTamUng")));
                        hd.setTrangThai(parseInvoiceStatus(ketQuaTruyVan.getString("trangThai")));
                        cacHoaDon.put(hd.getId(), hd);
                    }
                }
            }
            if (cacHoaDon.isEmpty()) return List.of();
            try (var lenhTruyVan = ketNoi.prepareStatement("SELECT d.* " + phamVi
                    + " JOIN dbo.ChiTietHoaDon d ON d.maHoaDon = h.id AND d.isDeleted = 0 " + dieuKienLoc + " ORDER BY d.id")) {
                bindInvoiceScope(lenhTruyVan, fromDate, toDate, facilityId, deptId);
                try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    while (ketQuaTruyVan.next()) {
                        var tieuDe = cacHoaDon.get(ketQuaTruyVan.getInt("maHoaDon"));
                        if (tieuDe == null) continue;
                        var dongChiTiet = new ChiTietHoaDon();
                        dongChiTiet.setLoaiDoiTuong(ketQuaTruyVan.getString("loaiDoiTuong"));
                        dongChiTiet.setMoTa(ketQuaTruyVan.getString("moTa"));
                        dongChiTiet.setSoLuong(ketQuaTruyVan.getBigDecimal("soLuong"));
                        dongChiTiet.setDonGia(ketQuaTruyVan.getBigDecimal("donGia"));
                        tieuDe.getChiTietHoaDons().add(dongChiTiet);
                    }
                }
            }
            try (var lenhTruyVan = ketNoi.prepareStatement("SELECT r.maHoaDon, r.soTien, r.phuongThuc " + phamVi
                    + " JOIN dbo.PhieuThu r ON r.maHoaDon = h.id AND r.isDeleted = 0 " + dieuKienLoc)) {
                bindInvoiceScope(lenhTruyVan, fromDate, toDate, facilityId, deptId);
                try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    while (ketQuaTruyVan.next()) {
                        var tieuDe = cacHoaDon.get(ketQuaTruyVan.getInt("maHoaDon"));
                        if (tieuDe == null) continue;
                        var phieuThu = new PhieuThu();
                        phieuThu.setSoTien(ketQuaTruyVan.getBigDecimal("soTien"));
                        String phuongThuc2 = ketQuaTruyVan.getString("phuongThuc");
                        if (phuongThuc2 != null) {
                            try {
                                phieuThu.setPhuongThuc(PhuongThucThanhToan.valueOf(phuongThuc2.trim().toUpperCase(java.util.Locale.ROOT)));
                            } catch (IllegalArgumentException ex) {
                                phieuThu.setPhuongThuc(null);
                            }
                        } else {
                            phieuThu.setPhuongThuc(null);
                        }
                        tieuDe.getPhieuThus().add(phieuThu);
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu doanh thu hóa đơn.", ex);
        }
        return List.copyOf(cacHoaDon.values());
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
    public List<TonKho> layLoTonKhoBaoCao(Integer warehouseId) {
        return layLoTonKhoBaoCao(warehouseId, null);
    }

    @Override
    public List<TonKho> layLoTonKhoBaoCao(Integer warehouseId, Integer facilityId) {
        String sql = """
                SELECT t.id, t.maKho, t.maItem, t.soLo, t.hanSuDung, t.soLuongTon, t.giaNhap, t.giaBan
                FROM dbo.TonKho t JOIN dbo.Kho k ON k.id=t.maKho AND k.isDeleted=0
                JOIN dbo.Item i ON i.id=t.maItem AND i.isDeleted=0
                WHERE t.isDeleted=0
                """ + (facilityId != null && facilityId > 0 ? " AND k.maCoSo=?" : "")
                    + (warehouseId != null && warehouseId > 0 ? " AND t.maKho=?" : "")
                    + " ORDER BY t.hanSuDung, t.id";
        List<TonKho> danhSach = new ArrayList<>();
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
            int idx = 1;
            if (facilityId != null && facilityId > 0) lenhTruyVan.setInt(idx++, facilityId);
            if (warehouseId != null && warehouseId > 0) lenhTruyVan.setInt(idx, warehouseId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    TonKho tk = new TonKho();
                    tk.setId(ketQuaTruyVan.getInt("id"));
                    tk.setMaKho(ketQuaTruyVan.getInt("maKho"));
                    tk.setMaItem(ketQuaTruyVan.getInt("maItem"));
                    tk.setSoLo(ketQuaTruyVan.getString("soLo"));
                    Date hsd = ketQuaTruyVan.getDate("hanSuDung");
                    if (hsd != null) tk.setHanSuDung(hsd.toLocalDate());
                    tk.setSoLuongTon(nonNull(ketQuaTruyVan.getBigDecimal("soLuongTon")));
                    tk.setGiaNhap(nonNull(ketQuaTruyVan.getBigDecimal("giaNhap")));
                    tk.setGiaBan(nonNull(ketQuaTruyVan.getBigDecimal("giaBan")));
                    danhSach.add(tk);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu tồn kho: " + ex.getMessage(), ex);
        }
        return danhSach;
    }

    @Override
    public MatHang layMatHangTheoMa(int itemId) {
        String sql = "SELECT id, maItem, tenItem, donViCoBan, giaNhapMacDinh, giaBanMacDinh, tonToiThieu FROM dbo.Item WHERE id = ? AND isDeleted = 0";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, itemId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (ketQuaTruyVan.next()) return mapItem(ketQuaTruyVan);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được mặt hàng #" + itemId, ex);
        }
        return null;
    }

    @Override
    public List<MatHang> layDanhSachMatHangBaoCao() {
        String sql = "SELECT id, maItem, tenItem, donViCoBan, giaNhapMacDinh, giaBanMacDinh, tonToiThieu FROM dbo.Item WHERE isDeleted = 0 ORDER BY id";
        List<MatHang> danhSach = new ArrayList<>();
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql);
             ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) danhSach.add(mapItem(ketQuaTruyVan));
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh mục mặt hàng: " + ex.getMessage(), ex);
        }
        return danhSach;
    }

    @Override
    public List<Object[]> layThongKeChanDoanIcd10(LocalDate fromDate, LocalDate toDate, int facilityId, Integer deptId) {
        long soNgay = ChronoUnit.DAYS.between(fromDate, toDate) + 1;
        LocalDate prevTo = fromDate.minusDays(1);
        LocalDate truocTu = prevTo.minusDays(soNgay - 1);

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

        List<Object[]> cacDong = new ArrayList<>();
        long tongHienTai = 0;
        List<Object[]> tho = new ArrayList<>();
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
            int idx = 1;
            lenhTruyVan.setDate(idx++, Date.valueOf(fromDate));
            lenhTruyVan.setDate(idx++, Date.valueOf(toDate));
            lenhTruyVan.setDate(idx++, Date.valueOf(truocTu));
            lenhTruyVan.setDate(idx++, Date.valueOf(prevTo));
            lenhTruyVan.setDate(idx++, Date.valueOf(truocTu));
            lenhTruyVan.setDate(idx++, Date.valueOf(toDate));
            if (facilityId > 0) lenhTruyVan.setInt(idx++, facilityId);
            if (deptId != null && deptId > 0) lenhTruyVan.setInt(idx, deptId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    long hienTai = ketQuaTruyVan.getLong("curCnt");
                    long prev = ketQuaTruyVan.getLong("prevCnt");
                    tongHienTai += hienTai;
                    tho.add(new Object[]{ketQuaTruyVan.getString("maICD"), ketQuaTruyVan.getString("tenBenh"), prev, hienTai});
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được báo cáo bệnh tật ICD-10: " + ex.getMessage(), ex);
        }

        int stt = 1;
        for (Object[] r : tho) {
            String ma2 = (String) r[0];
            String ten2 = (String) r[1];
            long prev = (Long) r[2];
            long hienTai = (Long) r[3];
            double chiaSe = tongHienTai > 0 ? (hienTai * 100.0 / tongHienTai) : 0.0;
            cacDong.add(new Object[]{
                    String.valueOf(stt++),
                    ma2 + " - " + ten2,
                    "Ca bệnh",
                    DINH_DANG_SO.get().format(prev),
                    DINH_DANG_SO.get().format(hienTai),
                    formatGrowth(prev, hienTai),
                    String.format("Chiếm %.1f%% tổng ca chẩn đoán trong kỳ", chiaSe)
            });
        }
        return cacDong;
    }

    @Override
    public List<Object[]> layThongKeNangSuatBacSi(LocalDate fromDate, LocalDate toDate, int facilityId, Integer deptId) {
        long soNgay = ChronoUnit.DAYS.between(fromDate, toDate) + 1;
        LocalDate prevTo = fromDate.minusDays(1);
        LocalDate truocTu = prevTo.minusDays(soNgay - 1);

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

        List<Object[]> cacDong = new ArrayList<>();
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
            int idx = 1;
            lenhTruyVan.setDate(idx++, Date.valueOf(fromDate));
            lenhTruyVan.setDate(idx++, Date.valueOf(toDate));
            lenhTruyVan.setDate(idx++, Date.valueOf(truocTu));
            lenhTruyVan.setDate(idx++, Date.valueOf(prevTo));
            lenhTruyVan.setDate(idx++, Date.valueOf(fromDate));
            lenhTruyVan.setDate(idx++, Date.valueOf(toDate));
            lenhTruyVan.setDate(idx++, Date.valueOf(fromDate));
            lenhTruyVan.setDate(idx++, Date.valueOf(toDate));
            lenhTruyVan.setDate(idx++, Date.valueOf(truocTu));
            lenhTruyVan.setDate(idx++, Date.valueOf(toDate));
            if (facilityId > 0) lenhTruyVan.setInt(idx++, facilityId);
            if (deptId != null && deptId > 0) lenhTruyVan.setInt(idx, deptId);

            int stt = 1;
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    String ma = ketQuaTruyVan.getString("maNhanVien");
                    String ten = ketQuaTruyVan.getString("hoTen");
                    long hienTai = ketQuaTruyVan.getLong("curVisits");
                    long prev = ketQuaTruyVan.getLong("prevVisits");
                    double avgMin = ketQuaTruyVan.getDouble("avgMinutes");
                    boolean coTrungBinh = !ketQuaTruyVan.wasNull();
                    BigDecimal phienBan = nonNull(ketQuaTruyVan.getBigDecimal("curRevenue"));
                    String ghiChu = String.format("Doanh thu: %s đ%s",
                            DINH_DANG_SO.get().format(phienBan),
                            coTrungBinh ? String.format(" | TB %.0f phút/ca", avgMin) : "");
                    cacDong.add(new Object[]{
                            String.valueOf(stt++),
                            ma + " - " + ten,
                            "Lượt khám",
                            DINH_DANG_SO.get().format(prev),
                            DINH_DANG_SO.get().format(hienTai),
                            formatGrowth(prev, hienTai),
                            ghiChu
                    });
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được báo cáo hiệu suất bác sĩ: " + ex.getMessage(), ex);
        }
        return cacDong;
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
