package vn.clinicmanagement.infrastructure.persistence.kho;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.NhaThuocDanhSachRepository;
import org.junit.jupiter.api.*;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.Thuoc;
import java.sql.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class DanhMucThuocSQLTest {
 @Test void metadataMigrationScopeAndVersionAreVerifiedWithRollback()throws Exception{
  Assumptions.assumeTrue(Boolean.getBoolean("clinic.pharmacy.sql"));
  try(var c=SqlConnection.getConnection()){
   c.setAutoCommit(false);var giaoDich=new JdbcGiaoDichQuanLy();
   var truong=JdbcGiaoDichQuanLy.class.getDeclaredField("hienTaiKetNoi");truong.setAccessible(true);
   @SuppressWarnings("unchecked") ThreadLocal<Connection> hienTai=(ThreadLocal<Connection>)truong.get(giaoDich);hienTai.set(c);
   try{
    try(var lenhTruyVan=c.prepareStatement("SELECT COL_LENGTH('dbo.Item','maTuongDuong')");var ketQuaTruyVan=lenhTruyVan.executeQuery()){
     ketQuaTruyVan.next();if(ketQuaTruyVan.getObject(1)==null)try(var dauVao=getClass().getClassLoader().getResourceAsStream("migrations/V15__Add_Drug_Directory_Metadata.sql");var stmt=c.createStatement()){stmt.execute(new String(dauVao.readAllBytes(),StandardCharsets.UTF_8));}
    }
    int coSo,kho,nhanVien;try(var stmt=c.createStatement();var ketQuaTruyVan=stmt.executeQuery("SELECT TOP 1 id,maCoSo,(SELECT TOP 1 id FROM NhanVien WHERE isDeleted=0) employee FROM Kho WHERE isDeleted=0")){assertTrue(ketQuaTruyVan.next());kho=ketQuaTruyVan.getInt(1);coSo=ketQuaTruyVan.getInt(2);nhanVien=ketQuaTruyVan.getInt(3);}
    String ma="DIR-"+UUID.randomUUID().toString().substring(0,8);int id;
    try(var lenhTruyVan=c.prepareStatement("INSERT INTO Item(maItem,tenItem,loaiItem,donViCoBan,nhomThuoc,thuocBHYT) OUTPUT INSERTED.id VALUES (?,N'Thuốc kiểm thử','THUOC',N'Viên',N'Thuốc Hô Hấp',NULL)")){lenhTruyVan.setString(1,ma);try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){assertTrue(ketQuaTruyVan.next());id=ketQuaTruyVan.getInt(1);}}
    var khoLuuTru=new NhaThuocDanhSachRepository(new JdbcConnectionProvider(giaoDich));
    var thuoc=khoLuuTru.readDanhMucThuocKemTonKho(coSo,kho).stream().filter(d->d.id()==id).findFirst().orElseThrow();
    assertNull(thuoc.duocBaoHiem());assertEquals("Thuốc Hô Hấp",thuoc.nhom());
    assertTrue(khoLuuTru.readDanhMucThuocKemTonKho(99999999,null).isEmpty());assertTrue(khoLuuTru.readDanhMucThuocKemTonKho(coSo,99999999).isEmpty());
    var changed=new Thuoc(thuoc.id(),thuoc.phienBan(),thuoc.ma(),"EQUIV-TEST",thuoc.ten(),thuoc.hoatChat(),thuoc.hamLuong(),"10 mg/ml","20 ml",thuoc.donVi(),"Thuốc Kháng Sinh",true,"YHCT-TEST",thuoc.kho(),thuoc.lo(),thuoc.hanSuDung(),thuoc.soLuongTon());
    khoLuuTru.updateThongTinDanhMucThuoc(changed,coSo,kho,nhanVien);
    var daLuu=khoLuuTru.readDanhMucThuocKemTonKho(coSo,kho).stream().filter(d->d.id()==id).findFirst().orElseThrow();
    assertEquals("EQUIV-TEST",daLuu.maTuongDuong());assertTrue(daLuu.duocBaoHiem());assertEquals(thuoc.phienBan()+1,daLuu.phienBan());
    assertThrows(IllegalStateException.class,()->khoLuuTru.updateThongTinDanhMucThuoc(changed,coSo,kho,nhanVien));
    assertThrows(IllegalStateException.class,()->khoLuuTru.updateThongTinDanhMucThuoc(daLuu,99999999,null,nhanVien));
   }finally{c.rollback();hienTai.remove();}
  }
 }
}
