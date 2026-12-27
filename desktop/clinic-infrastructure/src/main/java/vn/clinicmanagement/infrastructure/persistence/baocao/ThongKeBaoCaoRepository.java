package vn.clinicmanagement.infrastructure.persistence.baocao;



import vn.clinicmanagement.infrastructure.persistence.baocao.map.ThongKeBaoCaoMap;
import vn.clinicmanagement.infrastructure.persistence.baocao.map.MatHangThongKeMap;
import vn.clinicmanagement.application.reports.interfaces.IThongKeBaoCaoDoanhThuRepository;
import vn.clinicmanagement.application.reports.interfaces.IThongKeBaoCaoKhoRepository;
import vn.clinicmanagement.application.reports.interfaces.IThongKeBaoCaoLuotKhamRepository;
import vn.clinicmanagement.application.reports.interfaces.IThongKeBaoCaoMoRongRepository;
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
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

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
        IThongKeBaoCaoLuotKhamRepository,
        IThongKeBaoCaoDoanhThuRepository,
        IThongKeBaoCaoKhoRepository,
        IThongKeBaoCaoMoRongRepository {

    private static final ThreadLocal<DecimalFormat> DINH_DANG_SO = ThreadLocal.withInitial(() -> new DecimalFormat("#,###"));

    @Override
    public List<LuotKham> getLuotKhamTheoKhoangNgay(LocalDate fromDate, LocalDate toDate, Integer facilityId, Integer deptId) {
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
                    danhSach.add(ThongKeBaoCaoMap.readDongLuotKham(ketQuaTruyVan));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu lượt khám: " + ex.getMessage(), ex);
        }
        return danhSach;
    }

    @Override
    public List<HoaDon> getHoaDonTheoKhoangNgay(LocalDate fromDate, LocalDate toDate, Integer facilityId, Integer deptId) {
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
                        HoaDon hoaDon = ThongKeBaoCaoMap.readDongHoaDon(ketQuaTruyVan);
                        cacHoaDon.put(hoaDon.getId(), hoaDon);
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
                        tieuDe.getChiTietHoaDons().add(ThongKeBaoCaoMap.readDongChiTietHoaDon(ketQuaTruyVan));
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
                        tieuDe.getPhieuThus().add(ThongKeBaoCaoMap.readDongPhieuThu(ketQuaTruyVan));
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
    public List<TonKho> getLoTonKhoBaoCao(Integer warehouseId) {
        return getLoTonKhoBaoCao(warehouseId, null);
    }

    @Override
    public List<TonKho> getLoTonKhoBaoCao(Integer warehouseId, Integer facilityId) {
        return getLoTonKho(warehouseId, facilityId, null, null);
    }

    @Override
    public List<TonKho> getLoTonKhoDuocGiao(Integer warehouseId, int facilityId, int departmentId, int employeeId) {
        if (facilityId <= 0 || departmentId <= 0 || employeeId <= 0) {
            throw new SecurityException("Thiếu phạm vi kho.");
        }
        return getLoTonKho(warehouseId, facilityId, departmentId, employeeId);
    }

    private List<TonKho> getLoTonKho(Integer warehouseId, Integer facilityId, Integer departmentId, Integer employeeId) {
        String sql = """
                SELECT t.id, t.maKho, t.maItem, t.soLo, t.hanSuDung, t.soLuongTon, t.giaNhap, t.giaBan
                FROM dbo.TonKho t JOIN dbo.Kho k ON k.id=t.maKho AND k.isDeleted=0
                JOIN dbo.Item i ON i.id=t.maItem AND i.isDeleted=0
                WHERE t.isDeleted=0
                """ + (facilityId != null && facilityId > 0 ? " AND k.maCoSo=?" : "")
                    + (warehouseId != null && warehouseId > 0 ? " AND t.maKho=?" : "")
                    + (employeeId != null ? """
                        AND k.trangThai='HOAT_DONG' AND (k.maNguoiPhuTrach=? OR EXISTS (
                            SELECT 1 FROM dbo.TuTrucKhoKhoa a
                            WHERE a.maKho=k.id AND a.maCoSo=k.maCoSo AND a.maKhoa=?))
                        """ : "")
                    + " ORDER BY t.hanSuDung, t.id";
        List<TonKho> danhSach = new ArrayList<>();
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
            int idx = 1;
            if (facilityId != null && facilityId > 0) lenhTruyVan.setInt(idx++, facilityId);
            if (warehouseId != null && warehouseId > 0) lenhTruyVan.setInt(idx++, warehouseId);
            if (employeeId != null) {
                lenhTruyVan.setInt(idx++, employeeId);
                lenhTruyVan.setInt(idx, departmentId);
            }
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    danhSach.add(ThongKeBaoCaoMap.readDongTonKho(ketQuaTruyVan));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu tồn kho: " + ex.getMessage(), ex);
        }
        return danhSach;
    }

    @Override
    public MatHang getMatHangTheoMa(int itemId) {
        String sql = "SELECT id, maItem, tenItem, donViCoBan, giaNhapMacDinh, giaBanMacDinh, tonToiThieu FROM dbo.Item WHERE id = ? AND isDeleted = 0";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, itemId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (ketQuaTruyVan.next()) return MatHangThongKeMap.readDongMatHang(ketQuaTruyVan);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được mặt hàng #" + itemId, ex);
        }
        return null;
    }

    @Override
    public List<MatHang> getDanhSachMatHangBaoCao() {
        String sql = "SELECT id, maItem, tenItem, donViCoBan, giaNhapMacDinh, giaBanMacDinh, tonToiThieu FROM dbo.Item WHERE isDeleted = 0 ORDER BY id";
        List<MatHang> danhSach = new ArrayList<>();
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql);
             ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) danhSach.add(MatHangThongKeMap.readDongMatHang(ketQuaTruyVan));
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh mục mặt hàng: " + ex.getMessage(), ex);
        }
        return danhSach;
    }

    @Override
    public List<Object[]> getThongKeChanDoanIcd10(LocalDate fromDate, LocalDate toDate, int facilityId, Integer deptId) {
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
                    formatTangTruong(prev, hienTai),
                    String.format("Chiếm %.1f%% tổng ca chẩn đoán trong kỳ", chiaSe)
            });
        }
        return cacDong;
    }

    @Override
    public List<Object[]> getThongKeNangSuatBacSi(LocalDate fromDate, LocalDate toDate, int facilityId, Integer deptId) {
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
                            formatTangTruong(prev, hienTai),
                            ghiChu
                    });
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được báo cáo hiệu suất bác sĩ: " + ex.getMessage(), ex);
        }
        return cacDong;
    }

    private static String formatTangTruong(long prev, long cur) {
        if (prev == 0) return cur == 0 ? "0.0%" : "+100.0%";
        double pct = ((cur - prev) * 100.0) / prev;
        return String.format("%+.1f%%", pct);
    }

    



    private static BigDecimal nonNull(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

}
