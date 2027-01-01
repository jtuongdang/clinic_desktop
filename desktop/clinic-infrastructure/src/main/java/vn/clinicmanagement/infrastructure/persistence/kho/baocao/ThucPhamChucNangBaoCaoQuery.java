package vn.clinicmanagement.infrastructure.persistence.kho.baocao;

import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.BaoCaoKetQua;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.FunctionalFoodConsultData;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.FunctionalFoodConsultLine;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.FunctionalFoodItem;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Truy vấn danh mục, phiếu tư vấn và báo cáo thống kê Thực phẩm chức năng (TPCN). */
final class ThucPhamChucNangBaoCaoQuery {
    private static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    ThucPhamChucNangBaoCaoQuery(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = connections;
    }

    List<FunctionalFoodItem> getMatHangThucPhamChucNang(int facilityId) {
        String sql = """
                SELECT i.id, i.maItem, i.tenItem, ISNULL(i.donViCoBan, N'') donViCoBan,
                       ISNULL(i.quyCachDongGoi, N'') quyCachDongGoi,
                       ISNULL(i.giaBanMacDinh, 0) giaBanMacDinh,
                       ISNULL((SELECT SUM(t.soLuongTon)
                               FROM TonKho t
                               JOIN Kho k ON k.id = t.maKho
                               WHERE t.maItem = i.id AND k.maCoSo = ? AND k.isDeleted = 0
                                 AND t.isDeleted = 0 AND t.hanSuDung >= CAST(GETDATE() AS DATE)), 0) stock
                FROM Item i
                WHERE i.isDeleted = 0 AND i.hoatDong = 1
                  AND (i.nhomThuoc = N'Thực phẩm chức năng' OR i.thongTinThuoc LIKE N'%<entry key="thucPhamChucNang">true</entry>%')
                ORDER BY i.tenItem
                """;
        List<FunctionalFoodItem> cacPhanTu = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    cacPhanTu.add(new FunctionalFoodItem(
                            ketQuaTruyVan.getInt("id"), text(ketQuaTruyVan, "maItem"), text(ketQuaTruyVan, "tenItem"),
                            text(ketQuaTruyVan, "donViCoBan"), text(ketQuaTruyVan, "quyCachDongGoi"),
                            money(ketQuaTruyVan, "giaBanMacDinh"), money(ketQuaTruyVan, "stock")));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh mục thực phẩm chức năng.", ex);
        }
        return List.copyOf(cacPhanTu);
    }

    FunctionalFoodConsultData readTuVanThucPhamChucNang(int visitId, int facilityId) {
        throw new SecurityException("Cần xác định khoa làm việc.");
    }

    FunctionalFoodConsultData readTuVanThucPhamChucNang(int visitId, int facilityId, int departmentId) {
        String sqlTieuDe = """
                SELECT TOP 1 l.id, CONCAT('LK-', l.id) AS maLuotKham, b.maBenhNhanFormat AS maBenhNhan, b.ho + N' ' + b.ten AS patientName,
                       ISNULL(b.gioiTinh, N'') gioiTinh,
                       LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) AS doctorName,
                       d.id AS donId, d.ngayKe, ISNULL(d.loiDanDonThuoc, N'') loiDan
                FROM DonThuoc d
                JOIN LuotKham l ON l.id = d.maLuotKham
                JOIN BenhNhan b ON b.id = l.maBenhNhan
                LEFT JOIN NhanVien nv ON nv.id = d.maBacSi
                WHERE d.maLuotKham = ? AND d.maCoSo = ? AND (?=0 OR l.maKhoa = ?) AND l.maCoSo=d.maCoSo AND l.isDeleted=0 AND d.isDeleted = 0
                  AND (d.ghiChu = N'Tư vấn Thực phẩm chức năng'
                       OR EXISTS (SELECT 1 FROM ChiTietDonThuoc ct JOIN Item i ON i.id = ct.maItem
                                  WHERE ct.maDonThuoc = d.id AND ct.isDeleted = 0
                                    AND (i.nhomThuoc = N'Thực phẩm chức năng' OR i.thongTinThuoc LIKE N'%<entry key="thucPhamChucNang">true</entry>%')))
                ORDER BY d.id DESC
                """;
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sqlTieuDe)) {
            lenhTruyVan.setInt(1, visitId);
            lenhTruyVan.setInt(2, facilityId);
            lenhTruyVan.setInt(3, departmentId);
            lenhTruyVan.setInt(4, departmentId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) return null;
                int donId = ketQuaTruyVan.getInt("donId");
                String sqlDongChiTiet = """
                        SELECT i.maItem, i.tenItem, ISNULL(i.donViCoBan, N'') donViCoBan,
                               ct.soLuongKe, ISNULL(ct.donGiaKe, 0) donGiaKe,
                               (ct.soLuongKe * ISNULL(ct.donGiaKe, 0)) thanhTien,
                               ISNULL(ct.lieuDung, N'') lieuDung,
                               ISNULL(ct.tanSuat, N'') tanSuat,
                               ISNULL(ct.huongDan, N'') huongDan
                        FROM ChiTietDonThuoc ct
                        JOIN Item i ON i.id = ct.maItem
                        WHERE ct.maDonThuoc = ? AND ct.isDeleted = 0
                          AND (i.nhomThuoc = N'Thực phẩm chức năng' OR i.thongTinThuoc LIKE N'%<entry key="thucPhamChucNang">true</entry>%')
                        ORDER BY ct.id
                        """;
                List<FunctionalFoodConsultLine> cacDongChiTiet = new ArrayList<>();
                try (var lps = phienMuonKetNoi.connection().prepareStatement(sqlDongChiTiet)) {
                    lps.setInt(1, donId);
                    try (var lrs = lps.executeQuery()) {
                        while (lrs.next()) {
                            cacDongChiTiet.add(new FunctionalFoodConsultLine(
                                    text(lrs, "maItem"), text(lrs, "tenItem"), text(lrs, "donViCoBan"),
                                    money(lrs, "soLuongKe"), money(lrs, "donGiaKe"), money(lrs, "thanhTien"),
                                    text(lrs, "lieuDung"), text(lrs, "tanSuat"), text(lrs, "huongDan")));
                        }
                    }
                }
                Timestamp ngayKe = ketQuaTruyVan.getTimestamp("ngayKe");
                return new FunctionalFoodConsultData(
                        ketQuaTruyVan.getInt("id"), text(ketQuaTruyVan, "maLuotKham"), text(ketQuaTruyVan, "maBenhNhan"),
                        text(ketQuaTruyVan, "patientName"), text(ketQuaTruyVan, "gioiTinh"), text(ketQuaTruyVan, "doctorName"),
                        ngayKe == null ? LocalDateTime.now() : ngayKe.toLocalDateTime(),
                        text(ketQuaTruyVan, "loiDan"), cacDongChiTiet);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải phiếu tư vấn thực phẩm chức năng.", ex);
        }
    }

    BaoCaoKetQua readBaoCaoThucPhamChucNang(int facilityId, LocalDateTime from, LocalDateTime to) {
        String sql = """
                SELECT d.ngayKe, CONCAT('LK-', l.id) AS maLuotKham, b.ho + N' ' + b.ten AS patientName,
                       LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) AS doctorName,
                       i.maItem, i.tenItem, ISNULL(i.donViCoBan, N'') donViCoBan,
                       ct.soLuongKe, ISNULL(ct.donGiaKe, 0) donGiaKe,
                       (ct.soLuongKe * ISNULL(ct.donGiaKe, 0)) thanhTien
                FROM ChiTietDonThuoc ct
                JOIN DonThuoc d ON d.id = ct.maDonThuoc
                JOIN Item i ON i.id = ct.maItem
                JOIN LuotKham l ON l.id = d.maLuotKham
                JOIN BenhNhan b ON b.id = l.maBenhNhan
                LEFT JOIN NhanVien nv ON nv.id = d.maBacSi
                WHERE d.maCoSo = ? AND d.isDeleted = 0 AND ct.isDeleted = 0
                  AND d.ngayKe >= ? AND d.ngayKe < ?
                  AND (i.nhomThuoc = N'Thực phẩm chức năng' OR i.thongTinThuoc LIKE N'%<entry key="thucPhamChucNang">true</entry>%')
                ORDER BY d.ngayKe DESC, ct.id DESC
                """;
        List<String> cols = List.of("Ngày kê", "Mã lượt khám", "Bệnh nhân", "Bác sĩ tư vấn",
                "Mã TPCN", "Tên thực phẩm chức năng", "ĐVT", "Số lượng", "Đơn giá", "Thành tiền");
        List<List<Object>> cacDong = new ArrayList<>();
        BigDecimal tong = BigDecimal.ZERO;
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId);
            lenhTruyVan.setTimestamp(2, Timestamp.valueOf(from));
            lenhTruyVan.setTimestamp(3, Timestamp.valueOf(to));
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    BigDecimal soTien = money(ketQuaTruyVan, "thanhTien");
                    tong = tong.add(soTien);
                    Timestamp ts = ketQuaTruyVan.getTimestamp("ngayKe");
                    cacDong.add(List.of(
                            ts == null ? "" : ts.toLocalDateTime().format(DINH_DANG_NGAY_GIO),
                            text(ketQuaTruyVan, "maLuotKham"), text(ketQuaTruyVan, "patientName"), text(ketQuaTruyVan, "doctorName"),
                            text(ketQuaTruyVan, "maItem"), text(ketQuaTruyVan, "tenItem"), text(ketQuaTruyVan, "donViCoBan"),
                            money(ketQuaTruyVan, "soLuongKe"), money(ketQuaTruyVan, "donGiaKe"), soTien));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải báo cáo thực phẩm chức năng.", ex);
        }
        return new BaoCaoKetQua("Báo Cáo Thống Kê Thực Phẩm Chức Năng", cols, cacDong,
                "Tổng giá trị tư vấn TPCN: " + String.format("%,.0f đ (%d dòng)", tong, cacDong.size()));
    }

    private static String text(ResultSet rs, String col) throws SQLException {
        return ResultSetReader.text(rs, col);
    }

    private static BigDecimal money(ResultSet rs, String col) throws SQLException {
        return ResultSetReader.money(rs, col);
    }
}
