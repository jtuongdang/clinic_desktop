package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import vn.clinicmanagement.infrastructure.persistence.dicu.SqlKichBanKiemThu;
import org.junit.jupiter.api.*;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuXuatLeRepository.*;
import vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.PhieuXuatLeRepository;

import java.lang.reflect.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class XuatLeSQLTest {
    @Test void retailTicketAndStockCommitOrRollbackTogether() throws Exception {
        Assumptions.assumeTrue(Boolean.getBoolean("clinic.pharmacy.sql"));
        try(var db=SqlConnection.getConnection()){
            db.setAutoCommit(false);
            try {
                if(scalar(db,"SELECT COUNT(*) FROM sys.columns WHERE object_id=OBJECT_ID('dbo.PhieuXuatKho') AND name='tenKhachLe'")==0)
                    try(var in=getClass().getResourceAsStream("/migrations/V17__Retail_Stock_Issue.sql")){
                        SqlKichBanKiemThu.chay(db,new String(in.readAllBytes(),StandardCharsets.UTF_8));
                    }
                int wh=scalar(db,"SELECT TOP 1 id FROM Kho WHERE isDeleted=0 AND trangThai='HOAT_DONG'");
                int coSo=scalar(db,"SELECT maCoSo FROM Kho WHERE id="+wh);
                String ma="TEST-"+UUID.randomUUID();
                int phanTu=scalar(db,"INSERT INTO Item(maItem,tenItem,donViCoBan) OUTPUT inserted.id VALUES('"+ma+"',N'Test',N'Viên')");
                int dauTien=lot(db,wh,phanTu,"L1"), thuHai=lot(db,wh,phanTu,"L2");
                Savepoint[] batDau={null};
                var scoped=(Connection)Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(o,m,a)->{
                    if(Set.of("close","commit").contains(m.getName()))return null;
                    if(m.getName().equals("rollback") && a==null){db.rollback(batDau[0]);return null;}
                    try{return m.invoke(db,a);}catch(InvocationTargetException ex){throw ex.getCause();}
                });
                var giaoDich=new JdbcGiaoDichQuanLy(()->{batDau[0]=db.setSavepoint();return scoped;});
                var khoLuuTru=new PhieuXuatLeRepository(new JdbcConnectionProvider(giaoDich),giaoDich);
                var auth=new PhanQuyenNguCanh(1,1,"PHARMACIST",coSo,1,UUID.randomUUID());
                var cacDong=giaoDich.inTransaction(()->vn.clinicmanagement.application.common.KetQua.success(khoLuuTru.getDanhSachLoTon(wh,auth))).valueOrThrow();
                Lot a=cacDong.stream().filter(l->l.id()==dauTien).findFirst().orElseThrow();
                Lot b=cacDong.stream().filter(l->l.id()==thuHai).findFirst().orElseThrow();
                var nguoiMua=new Customer("","Khách kiểm thử","30","","","","","Ghi chú","Bác sĩ thử");
                var dongChiTiet=new Line(a,BigDecimal.valueOf(2),BigDecimal.TEN,BigDecimal.TEN,"Hướng dẫn","Chẩn đoán");
                var tot=new Ticket(UUID.randomUUID(),wh,LocalDate.now(),nguoiMua,List.of(dongChiTiet));
                var ketQua=khoLuuTru.savePhieuXuatLe(tot,auth);
                assertTrue(ketQua.isSuccess(),()->ketQua.getError().toString());
                assertEquals(3,scalar(db,"SELECT soLuongTon FROM TonKho WHERE id="+dauTien));
                assertEquals(198,scalar(db,"SELECT tongTien FROM PhieuXuatKho WHERE soPhieuXuat='"+tot.number()+"' AND tenKhachLe=N'Khách kiểm thử' AND trangThaiNoiBo='DA_XUAT'"));
                assertEquals(198,scalar(db,"SELECT thanhTienBanLe FROM ChiTietXuatKho WHERE maTonKho="+dauTien+" AND huongDanBanLe=N'Hướng dẫn'"));
                assertEquals(-2,scalar(db,"SELECT soLuongThayDoi FROM InventoryTransaction WHERE maTonKho="+dauTien));
                assertTrue(khoLuuTru.savePhieuXuatLe(tot,auth).isFailure());
                var quaNhieu=new Line(b,BigDecimal.TEN,BigDecimal.ZERO,BigDecimal.ZERO,"","");
                var khongHopLe=new Ticket(UUID.randomUUID(),wh,LocalDate.now(),nguoiMua,List.of(dongChiTiet,quaNhieu));
                assertEquals("STOCK_CHANGED",khoLuuTru.savePhieuXuatLe(khongHopLe,auth).getErrorCode().orElseThrow());
                assertEquals(0,scalar(db,"SELECT COUNT(*) FROM PhieuXuatKho WHERE soPhieuXuat='"+khongHopLe.number()+"'"));
                assertEquals(3,scalar(db,"SELECT soLuongTon FROM TonKho WHERE id="+dauTien));
                assertEquals(1,scalar(db,"SELECT COUNT(*) FROM InventoryTransaction WHERE maTonKho="+dauTien));
                var benNgoai=new PhanQuyenNguCanh(1,1,"ADMIN",Integer.MAX_VALUE,1,UUID.randomUUID());
                assertEquals("INVALID_WAREHOUSE",khoLuuTru.savePhieuXuatLe(khongHopLe,benNgoai).getErrorCode().orElseThrow());
            } finally {db.rollback();}
        }
    }
    private int lot(Connection c,int warehouse,int item,String batch)throws SQLException {
        return scalar(c,"INSERT INTO TonKho(maKho,maItem,soLo,hanSuDung,soLuongTon,giaBan) OUTPUT inserted.id VALUES("
                +warehouse+","+item+",'"+batch+"',DATEADD(day,5,GETDATE()),5,100)");
    }
    private int scalar(Connection c,String sql)throws SQLException {
        try(var s=c.createStatement();var ketQuaTruyVan=s.executeQuery(sql)){assertTrue(ketQuaTruyVan.next());return ketQuaTruyVan.getInt(1);}
    }
}
