package vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon;

import vn.clinicmanagement.infrastructure.persistence.dicu.SqlKichBanKiemThu;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import org.junit.jupiter.api.*;
import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.HoaDonRepository;
import vn.clinicmanagement.domain.billing.*;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import vn.clinicmanagement.application.billing.sync.ClsVienPhiDongBo;
import vn.clinicmanagement.domain.common.enums.*;
import java.sql.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

/** Kiểm tra SQL thật; migration và mọi chứng từ thử nghiệm đều rollback. */
class BillingLedgerSQLTest {
    @Test void migrationLedgerIdentityConcurrencyAndImmutableReceipts() throws Exception {
        Assumptions.assumeTrue(Boolean.getBoolean("clinic.billing.sql"));
        try (Connection ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            var quanLyGiaoDich = new JdbcGiaoDichQuanLy();
            var truong = JdbcGiaoDichQuanLy.class.getDeclaredField("hienTaiKetNoi"); truong.setAccessible(true);
            @SuppressWarnings("unchecked") ThreadLocal<Connection> hienTai = (ThreadLocal<Connection>) truong.get(quanLyGiaoDich);
            hienTai.set(ketNoi);
            try {
                try (var dauVao = getClass().getClassLoader().getResourceAsStream("migrations/V14__Enforce_Visit_Billing_Ledger.sql")) {
                    try (var lenhTruyVan = ketNoi.prepareStatement("SELECT COL_LENGTH('dbo.PhieuThu','requestId')"); var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        ketQuaTruyVan.next();
                        if (ketQuaTruyVan.getObject(1) == null) SqlKichBanKiemThu.chay(ketNoi, new String(dauVao.readAllBytes(), StandardCharsets.UTF_8));
                    }
                }
                int coSo, khoa, phong, nhanVien;
                try (var s = ketNoi.createStatement(); var ketQuaTruyVan = s.executeQuery("SELECT TOP 1 p.id,p.maKhoa,k.maCoSo,(SELECT TOP 1 id FROM NhanVien WHERE isDeleted=0) AS employee FROM PhongKham p JOIN Khoa k ON k.id=p.maKhoa WHERE p.isDeleted=0 AND p.hoatDong=1 AND k.isDeleted=0")) {
                    assertTrue(ketQuaTruyVan.next()); phong=ketQuaTruyVan.getInt(1); khoa=ketQuaTruyVan.getInt(2); coSo=ketQuaTruyVan.getInt(3); nhanVien=ketQuaTruyVan.getInt(4);
                }
                String duyNhat=UUID.randomUUID().toString().substring(0,8);
                int benhNhan=insert(ketNoi,"INSERT INTO BenhNhan(maBenhNhanFormat,ho,ten,ngaySinh,gioiTinh) OUTPUT INSERTED.id VALUES('BILL-"+duyNhat+"',N'Test',N'Billing','1999-01-01','M')");
                var nhaCungCap=new JdbcConnectionProvider(quanLyGiaoDich);
                var cacLuotKham=new vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi.TiepDonHangDoiRepository(nhaCungCap);
                var luotKham=cacLuotKham.dangKyLuotKham(benhNhan,coSo,khoa,phong,"Khám bệnh","",DoiTuongKham.THU_PHI,false,nhanVien);
                var manHinh=new vn.clinicmanagement.infrastructure.persistence.vienphi.thanhtoan.ThongTinVienPhiTheoLuotKhamRepository(nhaCungCap);
                assertEquals("BILL-"+duyNhat,manHinh.getHoaDonTheoLuotKham(luotKham.getId(),coSo).orElseThrow().maBenhNhan());
                assertTrue(manHinh.getHoaDonTheoLuotKham(luotKham.getId(),coSo+10000).isEmpty());
                var khoLuuTru=new HoaDonRepository(nhaCungCap);
                var vienPhi=new ClsVienPhiDongBo(khoLuuTru);
                var hoaDon=new HoaDon(); hoaDon.setSoHoaDon("TEST-BILL-"+duyNhat); hoaDon.setMaLuotKham(luotKham.getId());
                hoaDon.setMaBenhNhan(benhNhan);hoaDon.setMaCoSo(coSo);
                var dongChiTiet=new ChiTietHoaDon();dongChiTiet.setLoaiDoiTuong("DICH_VU_KHAM");dongChiTiet.setMaDoiTuong(luotKham.getId());dongChiTiet.setMoTa("Test");dongChiTiet.setSoLuong(BigDecimal.ONE);dongChiTiet.setDonGia(new BigDecimal("120000"));
                hoaDon.addChiTiet(dongChiTiet);hoaDon.recalculateCharges();khoLuuTru.luu(hoaDon);
                int banGocDongChiTiet=dongChiTiet.getId();
                hoaDon.recordPayment(new BigDecimal("120000"),PhuongThucThanhToan.TIEN_MAT,nhanVien,"");
                khoLuuTru.luu(hoaDon); var phieuThu=hoaDon.getPhieuThus().get(0);phieuThu.setRequestId(UUID.randomUUID());khoLuuTru.savePhieuThu(phieuThu);
                assertEquals(banGocDongChiTiet,khoLuuTru.findTheoId(hoaDon.getId()).orElseThrow().getChiTietHoaDons().get(0).getId());
                var daCu=khoLuuTru.findTheoId(hoaDon.getId()).orElseThrow();
                var chiDinh=new ChiDinhDichVu();chiDinh.setId(991234);chiDinh.setMaLuotKham(luotKham.getId());chiDinh.setSoLuong(BigDecimal.ONE);chiDinh.setDonGia(new BigDecimal("85000"));
                vienPhi.addKhoanThuDichVu(chiDinh,"Test CLS",nhanVien,coSo).valueOrThrow();
                var daTai=khoLuuTru.findTheoId(hoaDon.getId()).orElseThrow();
                assertEquals(0,new BigDecimal("205000").compareTo(daTai.getTongTien()));
                assertEquals(TrangThaiHoaDon.THANH_TOAN_MOT_PHAN,daTai.getTrangThai());
                assertThrows(IllegalStateException.class,()->khoLuuTru.luu(daCu));
                vienPhi.cancelPhiChiDinhDichVu(chiDinh,nhanVien,coSo).valueOrThrow();
                assertEquals(TrangThaiHoaDon.DA_THANH_TOAN,khoLuuTru.findTheoId(hoaDon.getId()).orElseThrow().getTrangThai());
                assertEquals(1,khoLuuTru.getPhieuThuTheoHoaDon(hoaDon.getId()).size());
                assertThrows(IllegalArgumentException.class,()->khoLuuTru.savePhieuThu(phieuThu));
                try(var s=ketNoi.createStatement()) {
                    assertThrows(SQLException.class,()->s.executeUpdate("UPDATE PhieuThu SET soTien=1 WHERE id="+phieuThu.getId()));
                }
            } finally { ketNoi.rollback();hienTai.remove(); }
        }
    }
    private static int insert(Connection connection,String sql) throws SQLException {
        try(var s=connection.createStatement();var ketQuaTruyVan=s.executeQuery(sql)){assertTrue(ketQuaTruyVan.next());return ketQuaTruyVan.getInt(1);}
    }
}
