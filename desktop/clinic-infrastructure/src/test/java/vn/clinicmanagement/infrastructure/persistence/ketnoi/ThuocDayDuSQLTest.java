package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import vn.clinicmanagement.infrastructure.persistence.dicu.SqlKichBanKiemThu;
import vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.NhaThuocDanhSachRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.tonkho.KhoRepository;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository;
import org.junit.jupiter.api.*;
import vn.clinicmanagement.application.inventory.create.*;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong.ActiveSession;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import java.lang.reflect.*;
import java.sql.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
/** Dữ liệu, audit và thay đổi schema thử nghiệm đều rollback; commit của transaction được giữ trong giao dịch ngoài. */
class ThuocDayDuSQLTest {
 @Test void fullDrugAndExtensionPersistTogetherAndFailuresRollback()throws Exception{
  Assumptions.assumeTrue(Boolean.getBoolean("clinic.pharmacy.sql"));
  try(Connection thuc=SqlConnection.getConnection()){
   thuc.setAutoCommit(false);
   try{
    try(var lenhTruyVan=thuc.prepareStatement("SELECT COL_LENGTH('dbo.Item','thongTinThuoc')");var ketQuaTruyVan=lenhTruyVan.executeQuery()){
     ketQuaTruyVan.next();if(ketQuaTruyVan.getObject(1)==null)try(var dauVao=getClass().getClassLoader().getResourceAsStream("migrations/V16__Add_Drug_Full_Form.sql")){SqlKichBanKiemThu.chay(thuc,new String(dauVao.readAllBytes(),StandardCharsets.UTF_8));}
    }
    int coSo,khoa2,nhanVien,vaiTro;
    try(var s=thuc.createStatement();var ketQuaTruyVan=s.executeQuery("""
        SELECT TOP (1) d.maCoSo, d.id, nv.id, r.id
        FROM NhanVien nv
        JOIN NhanVienVaiTro nvt ON nvt.maNhanVien=nv.id AND nvt.isDeleted=0
        JOIN VaiTro r ON r.id=nvt.maVaiTro AND r.tenVaiTro='ADMIN' AND r.isDeleted=0
        JOIN NhanVienKhoa nk ON nk.maNhanVien=nv.id AND nk.isDeleted=0
        JOIN Khoa d ON d.id=nk.maKhoa AND d.isDeleted=0 AND d.hoatDong=1
        JOIN PhanQuyenCoSo pq ON pq.maNhanVien=nv.id AND pq.maCoSo=d.maCoSo AND pq.isDeleted=0
        WHERE nv.isDeleted=0 AND nv.hoatDong=1
          AND EXISTS (SELECT 1 FROM Kho k WHERE k.maCoSo=d.maCoSo AND k.isDeleted=0)
        ORDER BY nv.id, d.id
        """)){
     assertTrue(ketQuaTruyVan.next());coSo=ketQuaTruyVan.getInt(1);khoa2=ketQuaTruyVan.getInt(2);nhanVien=ketQuaTruyVan.getInt(3);vaiTro=ketQuaTruyVan.getInt(4);
    }
    Savepoint[] diem={null};
    Connection doiTuongDaiDien=(Connection)Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(object,method,args)->{
     if(Set.of("commit","close").contains(method.getName()))return null;
     if(method.getName().equals("rollback")&&(args==null||args.length==0)){thuc.rollback(diem[0]);return null;}
     try{return method.invoke(thuc,args);}catch(InvocationTargetException ex){throw ex.getCause();}
    });
    var giaoDich=new JdbcGiaoDichQuanLy(()->{diem[0]=thuc.setSavepoint();return doiTuongDaiDien;});var nhaCungCap=new JdbcConnectionProvider(giaoDich);
    var tonKho=new KhoRepository(nhaCungCap);var cacChiTiet=new NhaThuocDanhSachRepository(nhaCungCap);
    var kiemToan=new KiemToanWriteRepository(nhaCungCap,()->{throw new SQLException("Independent audit must not be used.");});
    var auth=new PhanQuyenNguCanh(nhanVien,vaiTro,"ADMIN",coSo,khoa2,UUID.randomUUID());
    var authorization = new PhanQuyenDichVu(session -> auth.idPhien().equals(session)
            ? Optional.of(new ActiveSession(session, nhanVien, vaiTro, "ADMIN", coSo, khoa2, true, true, true))
            : Optional.empty(), new NhanVienRepository(nhaCungCap), new HeThongRepository(nhaCungCap));
    String ma="FULL-"+UUID.randomUUID().toString().substring(0,8);
    Map<String,String> cacGiaTri=new LinkedHashMap<>(Map.of("maThuoc",ma,"tenThuoc","Thuốc kiểm thử đầy đủ","donViTinh","Viên","giaMua","10000","giaBan","25000","maThuocBHYT","BHYT-FULL","nhomBHYT","Trong danh mục BHYT","loaiDichVu","Thuốc viên","keDon","true","huongDan","Thông tin kiểm thử"));
    cacGiaTri.put("soLoNhap","REF-TEST");cacGiaTri.put("hanSuDung","01/01/2030");cacGiaTri.put("nhomDuocLy","Nhóm thử");
    var boXuLy=new CreateThuocDayDuHandler(tonKho,cacChiTiet,giaoDich,kiemToan);
    boXuLy.ganPhanQuyen(authorization);
    var ketQua=boXuLy.handle(cacGiaTri,auth);assertTrue(ketQua.isSuccess(),ketQua.getError().map(Object::toString).orElse(""));int id=ketQua.valueOrThrow().idMatHang();
    var stored=giaoDich.inTransaction(()->KetQua.success(cacChiTiet.getBieuMauThuoc(id,coSo))).valueOrThrow();assertEquals(cacGiaTri,stored);
    var matHang=giaoDich.inTransaction(()->KetQua.success(tonKho.findMatHangTheoMa(ma))).valueOrThrow().orElseThrow();assertEquals(0,new java.math.BigDecimal("25000").compareTo(matHang.getGiaBanMacDinh()));
    var dayDuCacGiaTri=giaoDich.inTransaction(()->KetQua.success(cacChiTiet.getDuLieuThuocDayDu(id,coSo))).valueOrThrow();assertEquals(ma,dayDuCacGiaTri.get("maThuoc"));
    Map<String,String> edited=new LinkedHashMap<>(dayDuCacGiaTri);edited.put("tenThuoc","Thuốc kiểm thử đã sửa");edited.put("giaBan","30000");
    assertTrue(boXuLy.handleUpdate(id,edited,auth).isSuccess());
    assertEquals("Thuốc kiểm thử đã sửa",giaoDich.inTransaction(()->KetQua.success(cacChiTiet.getDuLieuThuocDayDu(id,coSo))).valueOrThrow().get("tenThuoc"));
    var chuaXacDinh=new LinkedHashMap<>(edited);chuaXacDinh.put("maThuoc",ma+"-UNKNOWN");chuaXacDinh.put("nhomBHYT","Chưa xác định");
    var ketQuaChuaRo=boXuLy.handle(chuaXacDinh,auth);assertTrue(ketQuaChuaRo.isSuccess(),ketQuaChuaRo.getError().map(Object::toString).orElse(""));
    assertEquals("Chưa xác định",giaoDich.inTransaction(()->KetQua.success(cacChiTiet.getDuLieuThuocDayDu(ketQuaChuaRo.valueOrThrow().idMatHang(),coSo))).valueOrThrow().get("nhomBHYT"));
    giaoDich.inTransaction(()->{cacChiTiet.updateTrangThaiThuoc(id,false,coSo,nhanVien);return KetQua.success(null);});
    assertEquals("true",giaoDich.inTransaction(()->KetQua.success(cacChiTiet.getDuLieuThuocDayDu(id,coSo))).valueOrThrow().get("khoa"));
    assertNotNull(giaoDich.inTransaction(()->KetQua.success(cacChiTiet.getTheKho(id,coSo,null))).valueOrThrow());
    assertTrue(giaoDich.inTransaction(()->KetQua.success(cacChiTiet.getBieuMauThuoc(id,99999999))).valueOrThrow().isEmpty());
    assertEquals("DUPLICATE_CODE",boXuLy.handle(cacGiaTri,auth).getErrorCode().orElseThrow());
    INhaThuocDanhSachRepository biLoi=new INhaThuocDanhSachRepository(){
     public List<Phieu> getDanhSachPhieu(int f,LocalDateTime a,LocalDateTime b){return List.of();}public Bang getDanhSachGiaoDichThuocVatTu(DanhSach t,int f,Integer w,LocalDateTime a,LocalDateTime b){return new Bang(List.of(),List.of());}
     public void saveBieuMauThuoc(Thuoc drug,Map<String,String> fields,int f,int e){throw new IllegalStateException("Failure after core item insert");}
    };
    String maThatBai=ma+"-FAIL";cacGiaTri.put("maThuoc",maThatBai);
    var boXuLyLoi = new CreateThuocDayDuHandler(tonKho,biLoi,giaoDich,kiemToan);
    boXuLyLoi.ganPhanQuyen(authorization);
    assertEquals("TRANSACTION_FAILED", boXuLyLoi.handle(cacGiaTri,auth).getErrorCode().orElseThrow());
    assertTrue(giaoDich.inTransaction(()->KetQua.success(tonKho.findMatHangTheoMa(maThatBai))).valueOrThrow().isEmpty());
    try(var lenhTruyVan=thuc.prepareStatement("SELECT COUNT(*) FROM TonKho WHERE maItem=?")){lenhTruyVan.setInt(1,id);try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){ketQuaTruyVan.next();assertEquals(0,ketQuaTruyVan.getInt(1));}}
   }finally{thuc.rollback();}
  }
 }
}
