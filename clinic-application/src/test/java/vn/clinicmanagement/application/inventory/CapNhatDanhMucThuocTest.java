package vn.clinicmanagement.application.inventory;

import vn.clinicmanagement.application.inventory.config.CapNhatDanhMucThuocDichVu;
import vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class CapNhatDanhMucThuocTest {
 @Test void authorizationValidationAndConflictsDoNotSilentlySucceed(){
  int[] cacLanGoi={0};
  var cong=new NhaThuocDanhSachReadConnection(){
   public List<Phieu> getTickets(int f,LocalDateTime a,LocalDateTime b){return List.of();}
   public Bang getList(DanhSach type,int f,Integer w,LocalDateTime a,LocalDateTime b){return new Bang(List.of(),List.of());}
   public void saveDrugMetadata(Thuoc d,int f,Integer w,int employee){cacLanGoi[0]++;assertEquals(1,f);assertEquals(10,employee);throw new IllegalStateException("Thuốc đã thay đổi.");}
  };
  var dichVu=new CapNhatDanhMucThuocDichVu(cong);
  var bacSi=new PhanQuyenNguCanh(10,1,"DOCTOR",1,1,UUID.randomUUID());
  var duocSi=new PhanQuyenNguCanh(10,1,"PHARMACIST",1,1,UUID.randomUUID());
  assertEquals("AUTH_ACCESS_DENIED",dichVu.save(drug("ABC"),null,bacSi).getErrorCode().orElseThrow());assertEquals(0,cacLanGoi[0]);
  assertEquals("INVALID_FIELD",dichVu.save(drug("X".repeat(101)),null,duocSi).getErrorCode().orElseThrow());assertEquals(0,cacLanGoi[0]);
  assertEquals("SAVE_FAILED",dichVu.save(drug("ABC"),null,duocSi).getErrorCode().orElseThrow());assertEquals(1,cacLanGoi[0]);
 }
 private NhaThuocDanhSachReadConnection.Thuoc drug(String equivalent){return new NhaThuocDanhSachReadConnection.Thuoc(1,1,"T1",equivalent,"Test","","","","","Viên","",null,"","","",null,BigDecimal.ZERO);}
}
