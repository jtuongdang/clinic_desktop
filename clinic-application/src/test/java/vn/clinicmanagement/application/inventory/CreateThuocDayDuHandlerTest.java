package vn.clinicmanagement.application.inventory;

import vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.inventory.create.*;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.*;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.repositories.IKhoRepository;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class CreateThuocDayDuHandlerTest {
 @Test void fullFormMapsCoreMetadataFlagsAndAudit(){
  Fixture duLieuKiemThu=new Fixture();var cacGiaTri=values();var ketQua=duLieuKiemThu.boXuLyThanhVien.handle(cacGiaTri,duLieuKiemThu.auth("PHARMACIST"));
  assertTrue(ketQua.isSuccess());assertEquals(42,ketQua.valueOrThrow().idMatHang());
  assertEquals(new BigDecimal("25000.00"),duLieuKiemThu.phanTuThanhVien.getGiaBanMacDinh());assertEquals("Hoạt chất thử",duLieuKiemThu.phanTuThanhVien.getHoatChat());assertFalse(duLieuKiemThu.phanTuThanhVien.isHoatDong());
  assertEquals(cacGiaTri,duLieuKiemThu.cacTruongThanhVien);assertEquals("",duLieuKiemThu.sieuDuLieuThanhVien.maTuongDuong());assertEquals("Thuốc viên",duLieuKiemThu.sieuDuLieuThanhVien.nhom());assertTrue(duLieuKiemThu.sieuDuLieuThanhVien.duocBaoHiem());assertEquals(1,duLieuKiemThu.cacKiemToan);
 }
 @Test void unspecifiedInsuranceCanBeSavedWithoutNullUnboxing(){
  for(String nhom:List.of("Chưa xác định","")){
   Fixture duLieuKiemThu=new Fixture();var cacTruong=values();cacTruong.put("nhomBHYT",nhom);
   var ketQua=duLieuKiemThu.boXuLyThanhVien.handle(cacTruong,duLieuKiemThu.auth("ADMIN"));assertTrue(ketQua.isSuccess());assertNull(duLieuKiemThu.sieuDuLieuThanhVien.duocBaoHiem());assertEquals(1,duLieuKiemThu.cacKiemToan);
  }
 }
 @Test void drugEditorCannotConvertMaterialsOrChemicalsToDrugs(){
  for(var loai:List.of(vn.clinicmanagement.domain.common.enums.LoaiMatHang.VAT_TU,vn.clinicmanagement.domain.common.enums.LoaiMatHang.HOA_CHAT)){
   Fixture duLieuKiemThu=new Fixture();duLieuKiemThu.phanTuThanhVien=new MatHang();duLieuKiemThu.phanTuThanhVien.setId(42);duLieuKiemThu.phanTuThanhVien.setLoaiItem(loai);
   var ketQua=duLieuKiemThu.boXuLyThanhVien.handleUpdate(42,values(),duLieuKiemThu.auth("ADMIN"));
   assertEquals("INVALID_ITEM_TYPE",ketQua.getErrorCode().orElseThrow());assertEquals(loai,duLieuKiemThu.phanTuThanhVien.getLoaiItem());assertNull(duLieuKiemThu.cacTruongThanhVien);assertEquals(0,duLieuKiemThu.cacKiemToan);
  }
 }
 @Test void invalidInputAndDeniedRolesNeverSave(){
  Fixture duLieuKiemThu=new Fixture();
  assertEquals("AUTH_ACCESS_DENIED",duLieuKiemThu.boXuLyThanhVien.handle(values(),duLieuKiemThu.auth("DOCTOR")).getErrorCode().orElseThrow());
  for(var banGhi:Map.of("vatMua","101","giaBan","-1","canhBaoTon","1.5","hanSuDung","31/02/2030","donViTinh","").entrySet()){
   var khongHopLe=values();khongHopLe.put(banGhi.getKey(),banGhi.getValue());assertEquals("VALIDATION_ERROR",duLieuKiemThu.boXuLyThanhVien.handle(khongHopLe,duLieuKiemThu.auth("ADMIN")).getErrorCode().orElseThrow());
  }
  assertNull(duLieuKiemThu.phanTuThanhVien);assertNull(duLieuKiemThu.cacTruongThanhVien);assertEquals(0,duLieuKiemThu.cacKiemToan);
 }
 static Map<String,String> values(){Map<String,String> cacGiaTri=new LinkedHashMap<>();cacGiaTri.put("maThuoc","TEST-THU");cacGiaTri.put("tenThuoc","Thuốc thử");cacGiaTri.put("donViTinh","Viên");cacGiaTri.put("tenHoatChat","Hoạt chất thử");cacGiaTri.put("giaMua","10000");cacGiaTri.put("giaBan","25000.00");cacGiaTri.put("canhBaoTon","10");cacGiaTri.put("loaiDichVu","Thuốc viên");cacGiaTri.put("nhomBHYT","Trong danh mục BHYT");cacGiaTri.put("maThuocBHYT","BHYT-TEST");cacGiaTri.put("nongDo","10 mg/ml");cacGiaTri.put("theTich","20 ml");cacGiaTri.put("khoa","true");cacGiaTri.put("keDon","true");cacGiaTri.put("nhomDuocLy","Nhóm thử");cacGiaTri.put("huongDan","Thông tin thử nghiệm");return cacGiaTri;}
 static final class Fixture {
  MatHang phanTuThanhVien;Map<String,String> cacTruongThanhVien;NhaThuocDanhSachReadConnection.Thuoc sieuDuLieuThanhVien;int cacKiemToan;
  final IKhoRepository tonKhoThanhVien=(IKhoRepository)Proxy.newProxyInstance(IKhoRepository.class.getClassLoader(),new Class[]{IKhoRepository.class},(proxy,method,args)->switch(method.getName()){
   case "getItemById"->Optional.ofNullable(phanTuThanhVien);case "getItemByCode"->Optional.empty();case "saveItem"->{phanTuThanhVien=(MatHang)args[0];phanTuThanhVien.setId(42);yield phanTuThanhVien;}default->throw new UnsupportedOperationException(method.getName());});
  final NhaThuocDanhSachReadConnection docThanhVien=new NhaThuocDanhSachReadConnection(){
   public List<Phieu> getTickets(int f,LocalDateTime a,LocalDateTime b){return List.of();}public Bang getList(DanhSach d,int f,Integer w,LocalDateTime a,LocalDateTime b){return new Bang(List.of(),List.of());}
   public void saveDrugForm(Thuoc drug,Map<String,String> data,int facility,int employee){sieuDuLieuThanhVien=drug;cacTruongThanhVien=Map.copyOf(data);assertEquals(1,facility);assertEquals(10,employee);}
  };
  final TransactionBoundary giaoDichThanhVien=new TransactionBoundary(){public <T>KetQua<T> inTransaction(java.util.function.Supplier<KetQua<T>> operation){return operation.get();}};
  final KiemToanWriteConnection kiemToanThanhVien=new KiemToanWriteConnection(){
   public void appendInCurrentTransaction(HeThongKiemToanNhapLieu e){cacKiemToan++;assertEquals(KiemToanHanhDongMa.INV_ITEM_CREATED,e.maHanhDong());}
   public void appendIndependently(HeThongKiemToanNhapLieu e){fail("Audit must share transaction");}
   public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu e){}public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu e){}
  };
  final CreateThuocDayDuHandler boXuLyThanhVien=new CreateThuocDayDuHandler(tonKhoThanhVien,docThanhVien,giaoDichThanhVien,kiemToanThanhVien);
  PhanQuyenNguCanh auth(String role){return new PhanQuyenNguCanh(10,1,role,1,1,UUID.randomUUID());}
 }
}
