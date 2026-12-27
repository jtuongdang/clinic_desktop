package vn.clinicmanagement.infrastructure.persistence.tiepdon;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi.TiepDonHangDoiRepository;
import org.junit.jupiter.api.*;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import java.sql.*;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

/** Kiểm tra bằng dữ liệu tổng hợp; mọi thay đổi thử nghiệm đều rollback. */
class PhieuDangKyKhamSQLMayChuTest {
    @Test void giaChotKhongDoiKhiSuaDanhMucVaGioiHanPhamVi() throws Exception {
        Assumptions.assumeTrue(Boolean.getBoolean("clinic.print.sql"));
        try(Connection ketNoi=SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            var quanLyGiaoDich=new JdbcGiaoDichQuanLy();
            Field truong=JdbcGiaoDichQuanLy.class.getDeclaredField("hienTaiKetNoi");truong.setAccessible(true);
            @SuppressWarnings("unchecked") ThreadLocal<Connection> hienTai=(ThreadLocal<Connection>)truong.get(quanLyGiaoDich);
            hienTai.set(ketNoi);
            try {
                int phong,dept,coSo;
                try(Statement s=ketNoi.createStatement();ResultSet ketQuaTruyVan=s.executeQuery("SELECT TOP 1 r.id,r.maKhoa,k.maCoSo FROM PhongKham r JOIN Khoa k ON k.id=r.maKhoa WHERE r.isDeleted=0 AND r.hoatDong=1 AND k.isDeleted=0")){
                    assertTrue(ketQuaTruyVan.next());phong=ketQuaTruyVan.getInt(1);dept=ketQuaTruyVan.getInt(2);coSo=ketQuaTruyVan.getInt(3);
                }
                String duyNhat=UUID.randomUUID().toString().substring(0,8);
                int benhNhan=insert(ketNoi,"INSERT INTO BenhNhan (maBenhNhanFormat,ho,ten,ngaySinh,gioiTinh) OUTPUT INSERTED.id VALUES ('TEST-PRINT-"+duyNhat+"',N'Kiểm thử',N'Phiếu','1999-01-01','M')");
                int dichVu=insert(ketNoi,"INSERT INTO DanhMucDichVu (maDichVu,tenDichVu,loaiDichVu,donGia) OUTPUT INSERTED.id VALUES ('PRINT-"+duyNhat+"',N'Dịch vụ thử nghiệm','KHAM',80000)");
                var nhaCungCap=new JdbcConnectionProvider(quanLyGiaoDich);
                var cacLuotKham=new TiepDonHangDoiRepository(nhaCungCap);
                var luotKham=cacLuotKham.dangKyLuotKham(benhNhan,coSo,dept,phong,dichVu,"Khám bệnh","Kiểm thử",DoiTuongKham.THU_PHI,false,1);
                try(PreparedStatement lenhTruyVan=ketNoi.prepareStatement("UPDATE DanhMucDichVu SET donGia=120000,tenDichVu=N'Đã đổi tên thử nghiệm' WHERE id=?")){lenhTruyVan.setInt(1,dichVu);lenhTruyVan.executeUpdate();}
                var khoLuuTru=new PhieuDangKyKhamRepository(nhaCungCap);
                var phieu=khoLuuTru.getPhieuDangKyKhamTheoLuotKham(luotKham.getId(),coSo,dept).orElseThrow();
                assertEquals(0,new BigDecimal("80000").compareTo(phieu.total()));
                assertEquals("Dịch vụ thử nghiệm",phieu.cacDichVu().get(0).ten());
                assertNull(phieu.tenNguoiThuMau()); assertNull(phieu.thoiDiemThuMau());
                assertTrue(khoLuuTru.getPhieuDangKyKhamTheoLuotKham(luotKham.getId(),coSo+10000,dept).isEmpty());
                assertTrue(khoLuuTru.getPhieuDangKyKhamTheoLuotKham(luotKham.getId(),coSo,dept+10000).isEmpty());
                var cuLuotKham=cacLuotKham.dangKyLuotKham(benhNhan,coSo,dept,phong,"Khám bệnh","",DoiTuongKham.THU_PHI,false,1);
                assertNull(khoLuuTru.getPhieuDangKyKhamTheoLuotKham(cuLuotKham.getId(),coSo,dept).orElseThrow().total());
            } finally {ketNoi.rollback();hienTai.remove();}
        }
    }
    private static int insert(Connection c,String sql)throws SQLException {try(Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){r.next();return r.getInt(1);}}
}
