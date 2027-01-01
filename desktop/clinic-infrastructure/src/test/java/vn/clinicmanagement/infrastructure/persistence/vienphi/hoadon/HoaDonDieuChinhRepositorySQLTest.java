package vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon;

import org.junit.jupiter.api.*;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.math.BigDecimal;
import java.sql.*;

import static org.junit.jupiter.api.Assertions.*;

/** Kiểm tra SQL thật của phần cộng lại hóa đơn; chạy trong một giao dịch và luôn rollback. */
class HoaDonDieuChinhRepositorySQLTest {
    @Test void mienGiamTheoDongKhongBiGhiThanhMienGiamHoaDon() throws Exception {
        Assumptions.assumeTrue(Boolean.getBoolean("clinic.billing.sql"));
        try (Connection c = SqlConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                int hoaDon, nhanVien, dong;
                try (var s = c.createStatement(); var rs = s.executeQuery("SELECT TOP 1 h.id,(SELECT TOP 1 id FROM dbo.NhanVien WHERE isDeleted=0),"
                        + "(SELECT TOP 1 id FROM dbo.ChiTietHoaDon WHERE maHoaDon=h.id AND isDeleted=0 ORDER BY soLuong*donGia DESC) "
                        + "FROM dbo.HoaDon h WHERE h.isDeleted=0 AND EXISTS(SELECT 1 FROM dbo.ChiTietHoaDon ct WHERE ct.maHoaDon=h.id AND ct.isDeleted=0)")) {
                    Assumptions.assumeTrue(rs.next(), "Database chưa có hóa đơn");
                    hoaDon = rs.getInt(1); nhanVien = rs.getInt(2); dong = rs.getInt(3);
                }
                chay(c, "UPDATE dbo.ChiTietHoaDon SET isDeleted=1 WHERE maHoaDon=" + hoaDon + " AND id<>" + dong);
                chay(c, "UPDATE dbo.ChiTietHoaDon SET soLuong=1,donGia=120000,soTienBHYT=0,soTienMienGiam=12000,soTienBenhNhan=108000 WHERE id=" + dong);
                chay(c, "UPDATE dbo.HoaDon SET soTienGiamGia=5000,soTienTamUng=3000,daThanhToan=0 WHERE id=" + hoaDon);

                chay(c, "UPDATE dbo.HoaDon SET soTienGiamGia=12000,soTienBenhNhanChiTra=108000 WHERE id=" + hoaDon);
                assertThrows(IllegalStateException.class, () -> HoaDonDieuChinhRepository.kiemTraTruocDieuChinh(c, hoaDon));
                // Hai mức giảm bằng nhau nhưng thực sự đã trừ riêng, cộng cả tạm ứng.
                chay(c, "UPDATE dbo.HoaDon SET soTienBenhNhanChiTra=93000 WHERE id=" + hoaDon);
                HoaDonDieuChinhRepository.kiemTraTruocDieuChinh(c, hoaDon);
                chay(c, "UPDATE dbo.HoaDon SET soTienGiamGia=5000 WHERE id=" + hoaDon);

                var tinhLai = HoaDonDieuChinhRepository.class.getDeclaredMethod("recalculateTongTienHoaDon", Connection.class, int.class, int.class);
                tinhLai.setAccessible(true);
                tinhLai.invoke(null, c, hoaDon, nhanVien);
                tinhLai.invoke(null, c, hoaDon, nhanVien);

                try (var s = c.createStatement(); var rs = s.executeQuery("SELECT tongTien,soTienGiamGia,soTienBenhNhanChiTra,trangThai FROM dbo.HoaDon WHERE id=" + hoaDon)) {
                    assertTrue(rs.next());
                    assertTien("120000", rs.getBigDecimal(1));
                    assertTien("5000", rs.getBigDecimal(2));
                    assertTien("100000", rs.getBigDecimal(3));
                    assertEquals("CHO_THANH_TOAN", rs.getString(4));
                }
            } finally { c.rollback(); }
        }
    }

    private static void chay(Connection c, String sql) throws SQLException {
        try (var s = c.createStatement()) { s.executeUpdate(sql); }
    }

    private static void assertTien(String mongDoi, BigDecimal thucTe) {
        assertEquals(0, new BigDecimal(mongDoi).compareTo(thucTe), () -> "mong đợi " + mongDoi + ", thực tế " + thucTe);
    }
}
