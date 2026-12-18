package vn.clinicmanagement.infrastructure.persistence.inventory;
import org.junit.jupiter.api.*;
import vn.clinicmanagement.infrastructure.persistence.*;
import vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection.DanhSach;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
class NhaThuocDanhSachSQLTest {
 @Test void listsUseRealSchemaAndRespectFacility()throws Exception{
  Assumptions.assumeTrue(Boolean.getBoolean("clinic.pharmacy.sql"));
  var khoLuuTru=new NhaThuocDanhSachRepository(new JdbcConnectionProvider(new JdbcGiaoDichQuanLy()));
  int coSo;try(var c=SqlConnection.getConnection();var lenhTruyVan=c.prepareStatement("SELECT TOP 1 maCoSo FROM Kho WHERE isDeleted=0");var ketQuaTruyVan=lenhTruyVan.executeQuery()){assertTrue(ketQuaTruyVan.next());coSo=ketQuaTruyVan.getInt(1);}
  var tu=LocalDate.of(2000,1,1).atStartOfDay();var to=LocalDate.of(2100,1,1).atStartOfDay();
  assertNotNull(khoLuuTru.getTickets(coSo,tu,to));assertTrue(khoLuuTru.getTickets(99999999,tu,to).isEmpty());
  for(var cheDo:vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection.NgayLoc.values()){
   assertNotNull(khoLuuTru.getTickets(coSo,tu,to,cheDo));
   var danhSachDonThuoc=khoLuuTru.getPrescriptions(coSo,tu,to,cheDo);
   assertNotNull(danhSachDonThuoc);
   if(!danhSachDonThuoc.isEmpty()){
    assertTrue(khoLuuTru.getTicketFullDetail("DON_THUOC",danhSachDonThuoc.get(0).id(),coSo).isPresent());
   }
  }
  for(var loai:DanhSach.values()){assertNotNull(khoLuuTru.getList(loai,coSo,null,tu,to));assertTrue(khoLuuTru.getList(loai,99999999,null,tu,to).rows().isEmpty());}
 }
}
