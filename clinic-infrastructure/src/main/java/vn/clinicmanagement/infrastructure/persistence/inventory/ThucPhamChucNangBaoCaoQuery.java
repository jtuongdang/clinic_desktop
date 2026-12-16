package vn.clinicmanagement.infrastructure.persistence.inventory;

import vn.clinicmanagement.application.inventory.NhaThuocBaoCaoReadPort.BaoCaoKetQua;
import vn.clinicmanagement.application.inventory.NhaThuocBaoCaoReadPort.FunctionalFoodConsultData;
import vn.clinicmanagement.application.inventory.NhaThuocBaoCaoReadPort.FunctionalFoodConsultLine;
import vn.clinicmanagement.application.inventory.NhaThuocBaoCaoReadPort.FunctionalFoodItem;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.support.ResultSetDocHoTro;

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
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final JdbcConnectionProvider connections;

    ThucPhamChucNangBaoCaoQuery(JdbcConnectionProvider connections) {
        this.connections = connections;
    }

    List<FunctionalFoodItem> listFunctionalFoodItems(int facilityId) {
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
        List<FunctionalFoodItem> items = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(new FunctionalFoodItem(
                            rs.getInt("id"), text(rs, "maItem"), text(rs, "tenItem"),
                            text(rs, "donViCoBan"), text(rs, "quyCachDongGoi"),
                            money(rs, "giaBanMacDinh"), money(rs, "stock")));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh mục thực phẩm chức năng.", ex);
        }
        return List.copyOf(items);
    }

    FunctionalFoodConsultData getFunctionalFoodConsultation(int visitId, int facilityId) {
        String headerSql = """
                SELECT TOP 1 l.id, l.maLuotKham, b.maBenhNhan, b.ho + N' ' + b.ten AS patientName,
                       ISNULL(b.gioiTinh, N'') gioiTinh,
                       LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) AS doctorName,
                       d.id AS donId, d.ngayKe, ISNULL(d.loiDanDonThuoc, N'') loiDan
                FROM DonThuoc d
                JOIN LuotKham l ON l.id = d.maLuotKham
                JOIN BenhNhan b ON b.id = l.maBenhNhan
                LEFT JOIN NhanVien nv ON nv.id = d.maBacSi
                WHERE d.maLuotKham = ? AND d.maCoSo = ? AND d.isDeleted = 0
                  AND (d.ghiChu = N'Tư vấn Thực phẩm chức năng'
                       OR EXISTS (SELECT 1 FROM ChiTietDonThuoc ct JOIN Item i ON i.id = ct.maItem
                                  WHERE ct.maDonThuoc = d.id AND ct.isDeleted = 0
                                    AND (i.nhomThuoc = N'Thực phẩm chức năng' OR i.thongTinThuoc LIKE N'%<entry key="thucPhamChucNang">true</entry>%')))
                ORDER BY d.id DESC
                """;
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(headerSql)) {
            ps.setInt(1, visitId);
            ps.setInt(2, facilityId);
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                int donId = rs.getInt("donId");
                String lineSql = """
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
                List<FunctionalFoodConsultLine> lines = new ArrayList<>();
                try (var lps = lease.connection().prepareStatement(lineSql)) {
                    lps.setInt(1, donId);
                    try (var lrs = lps.executeQuery()) {
                        while (lrs.next()) {
                            lines.add(new FunctionalFoodConsultLine(
                                    text(lrs, "maItem"), text(lrs, "tenItem"), text(lrs, "donViCoBan"),
                                    money(lrs, "soLuongKe"), money(lrs, "donGiaKe"), money(lrs, "thanhTien"),
                                    text(lrs, "lieuDung"), text(lrs, "tanSuat"), text(lrs, "huongDan")));
                        }
                    }
                }
                Timestamp ngayKe = rs.getTimestamp("ngayKe");
                return new FunctionalFoodConsultData(
                        rs.getInt("id"), text(rs, "maLuotKham"), text(rs, "maBenhNhan"),
                        text(rs, "patientName"), text(rs, "gioiTinh"), text(rs, "doctorName"),
                        ngayKe == null ? LocalDateTime.now() : ngayKe.toLocalDateTime(),
                        text(rs, "loiDan"), lines);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải phiếu tư vấn thực phẩm chức năng.", ex);
        }
    }

    BaoCaoKetQua getFunctionalFoodReport(int facilityId, LocalDateTime from, LocalDateTime to) {
        String sql = """
                SELECT d.ngayKe, l.maLuotKham, b.ho + N' ' + b.ten AS patientName,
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
        List<List<Object>> rows = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            ps.setTimestamp(2, Timestamp.valueOf(from));
            ps.setTimestamp(3, Timestamp.valueOf(to));
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal amount = money(rs, "thanhTien");
                    total = total.add(amount);
                    Timestamp ts = rs.getTimestamp("ngayKe");
                    rows.add(List.of(
                            ts == null ? "" : ts.toLocalDateTime().format(DT_FMT),
                            text(rs, "maLuotKham"), text(rs, "patientName"), text(rs, "doctorName"),
                            text(rs, "maItem"), text(rs, "tenItem"), text(rs, "donViCoBan"),
                            money(rs, "soLuongKe"), money(rs, "donGiaKe"), amount));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải báo cáo thực phẩm chức năng.", ex);
        }
        return new BaoCaoKetQua("Báo Cáo Thống Kê Thực Phẩm Chức Năng", cols, rows,
                "Tổng giá trị tư vấn TPCN: " + String.format("%,.0f đ (%d dòng)", total, rows.size()));
    }

    private static String text(ResultSet rs, String col) throws SQLException {
        return ResultSetDocHoTro.text(rs, col);
    }

    private static BigDecimal money(ResultSet rs, String col) throws SQLException {
        return ResultSetDocHoTro.money(rs, col);
    }
}
