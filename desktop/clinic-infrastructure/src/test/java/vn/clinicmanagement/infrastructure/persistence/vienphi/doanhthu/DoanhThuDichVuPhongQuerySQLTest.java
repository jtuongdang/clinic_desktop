package vn.clinicmanagement.infrastructure.persistence.vienphi.doanhthu;

import org.junit.jupiter.api.*;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.Service019RawRow;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.ServiceTypeReportRow;
import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi.TiepDonHangDoiRepository;
import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.HoaDonRepository;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Kiểm tra SQL thật phân nhóm doanh thu; mọi dữ liệu thử nghiệm đều rollback. */
class DoanhThuDichVuPhongQuerySQLTest {
    private static final LocalDateTime TIEP_NHAN = LocalDateTime.of(1990, 3, 5, 8, 0);

    @Test void phanNhomDoanhThuTheoMaPhiKhamVaDanhMucDichVu() throws Exception {
        Assumptions.assumeTrue(Boolean.getBoolean("clinic.billing.sql"));
        try (Connection ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            var quanLyGiaoDich = new JdbcGiaoDichQuanLy();
            var truong = JdbcGiaoDichQuanLy.class.getDeclaredField("hienTaiKetNoi"); truong.setAccessible(true);
            @SuppressWarnings("unchecked") ThreadLocal<Connection> hienTai = (ThreadLocal<Connection>) truong.get(quanLyGiaoDich);
            hienTai.set(ketNoi);
            try {
                int coSo, khoa, phong, nhanVien;
                try (var s = ketNoi.createStatement(); var rs = s.executeQuery("SELECT TOP 1 p.id,p.maKhoa,k.maCoSo,(SELECT TOP 1 id FROM NhanVien WHERE isDeleted=0) FROM PhongKham p JOIN Khoa k ON k.id=p.maKhoa WHERE p.isDeleted=0 AND p.hoatDong=1 AND k.isDeleted=0")) {
                    assertTrue(rs.next()); phong = rs.getInt(1); khoa = rs.getInt(2); coSo = rs.getInt(3); nhanVien = rs.getInt(4);
                }
                String duyNhat = UUID.randomUUID().toString().substring(0, 8);
                int benhNhan = insert(ketNoi, "INSERT INTO BenhNhan(maBenhNhanFormat,ho,ten,ngaySinh,gioiTinh) OUTPUT INSERTED.id VALUES('DT-" + duyNhat + "',N'Test',N'DoanhThu','1999-01-01','M')");
                var nhaCungCap = new JdbcConnectionProvider(quanLyGiaoDich);
                int luotKham = new TiepDonHangDoiRepository(nhaCungCap)
                        .dangKyLuotKham(benhNhan, coSo, khoa, phong, "Khám bệnh", "", DoiTuongKham.THU_PHI, false, nhanVien).getId();
                try (var s = ketNoi.prepareStatement("UPDATE LuotKham SET thoiGianTiepNhan=? WHERE id=?")) {
                    s.setTimestamp(1, Timestamp.valueOf(TIEP_NHAN)); s.setInt(2, luotKham); s.executeUpdate();
                }

                // Tên dịch vụ cố ý không gợi ý loại: chỉ danh mục mới cho biết xét nghiệm hay hình ảnh.
                int xetNghiem = chiDinh(ketNoi, luotKham, nhanVien, "XN-" + duyNhat, "Tổng phân tích tế bào máu", "XET_NGHIEM");
                int hinhAnh = chiDinh(ketNoi, luotKham, nhanVien, "HA-" + duyNhat, "Siêu âm đánh giá sinh hóa gan", "CDHA");

                var hoaDon = new HoaDon(); hoaDon.setSoHoaDon("TEST-DT-" + duyNhat); hoaDon.setMaLuotKham(luotKham);
                hoaDon.setMaBenhNhan(benhNhan); hoaDon.setMaCoSo(coSo);
                hoaDon.addChiTiet(dong("DICH_VU_KHAM", 1, "Khám nội tổng quát", "150000"));
                hoaDon.addChiTiet(dong("KHAM_BENH", 2, "Khám chuyên khoa", "20000"));
                hoaDon.addChiTiet(dong("DICH_VU_CLS", xetNghiem, "Tổng phân tích tế bào máu", "90000"));
                hoaDon.addChiTiet(dong("DICH_VU_CLS", hinhAnh, "Siêu âm đánh giá sinh hóa gan", "200000"));
                hoaDon.addChiTiet(dong("DON_THUOC", 3, "Paracetamol (Viên)", "5000"));
                hoaDon.recalculateCharges();
                new HoaDonRepository(nhaCungCap).luu(hoaDon);

                var truyVan = new DoanhThuDichVuPhongQuery(nhaCungCap);
                LocalDateTime tu = TIEP_NHAN.toLocalDate().atStartOfDay(), den = tu.plusDays(1).minusSeconds(1);

                var tongHop = truyVan.getTongHopPhongKham(coSo, tu, den);
                assertTien("170000", tongHop.doanhThuKham());
                assertTien("90000", tongHop.doanhThuXetNghiem());
                assertTien("200000", tongHop.doanhThuCDHA());
                assertTien("5000", tongHop.doanhThuBanLeThuoc());

                var phiKham = truyVan.getDuLieuBaoCaoTheoLoaiDichVu(coSo, tu, den, null, "KHAM_BENH", null, false, false);
                assertEquals(2, phiKham.size(), "Lọc nhóm Khám bệnh phải gồm cả hai mã phí khám");
                assertTrue(phiKham.stream().map(ServiceTypeReportRow::loaiNhom).allMatch("Khám bệnh"::equals));

                var dong019 = truyVan.getDuLieuBaoCaoDichVu019(coSo, 1, tu, den);
                assertEquals(2, dong019.stream().map(Service019RawRow::loaiNhom).filter("KHAM_BENH"::equals).count());
                var nhomLoc = truyVan.getGiaTriLocBaoCaoDichVu019(coSo, "SVC_GROUP");
                assertTrue(nhomLoc.contains("KHAM_BENH"));
                assertFalse(nhomLoc.contains("DICH_VU_KHAM"), "Giá trị lọc phải khớp mã nhóm trên dòng báo cáo");
            } finally { ketNoi.rollback(); hienTai.remove(); }
        }
    }

    private static int chiDinh(Connection ketNoi, int luotKham, int bacSi, String ma, String ten, String loai) throws SQLException {
        int dichVu = insert(ketNoi, "INSERT INTO DanhMucDichVu(maDichVu,tenDichVu,loaiDichVu) OUTPUT INSERTED.id VALUES('" + ma + "',N'" + ten + "','" + loai + "')");
        return insert(ketNoi, "INSERT INTO ChiDinhDichVu(maLuotKham,maDichVu,maBacSiChiDinh) OUTPUT INSERTED.id VALUES(" + luotKham + "," + dichVu + "," + bacSi + ")");
    }

    private static ChiTietHoaDon dong(String loai, int maDoiTuong, String moTa, String donGia) {
        var dong = new ChiTietHoaDon();
        dong.setLoaiDoiTuong(loai); dong.setMaDoiTuong(maDoiTuong); dong.setMoTa(moTa);
        dong.setSoLuong(BigDecimal.ONE); dong.setDonGia(new BigDecimal(donGia));
        return dong;
    }

    private static void assertTien(String mongDoi, BigDecimal thucTe) {
        assertEquals(0, new BigDecimal(mongDoi).compareTo(thucTe), () -> "mong đợi " + mongDoi + ", thực tế " + thucTe);
    }

    private static int insert(Connection ketNoi, String sql) throws SQLException {
        try (var s = ketNoi.createStatement(); var rs = s.executeQuery(sql)) { assertTrue(rs.next()); return rs.getInt(1); }
    }
}
