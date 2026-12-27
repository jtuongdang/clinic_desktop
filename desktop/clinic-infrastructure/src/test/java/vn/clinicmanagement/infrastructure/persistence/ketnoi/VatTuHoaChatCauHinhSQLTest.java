package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.NhaThuocDanhMucVatTuRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.VatTuHoaChatCauHinhRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.tonkho.KhoRepository;
import org.junit.jupiter.api.*;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.config.VatTuHoaChatCauHinh;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import java.util.function.Supplier;
import static org.junit.jupiter.api.Assertions.*;

/** Tất cả ghi thử, kể cả nhật ký và mặt hàng tạo mới, đều rollback trong giao dịch ngoài. */
class VatTuHoaChatCauHinhSQLTest {
    @Test void materialsAndChemicalsRoundTripWithoutTypeChangesOrInventoryWrites()throws Exception{
        Assumptions.assumeTrue(Boolean.getBoolean("clinic.pharmacy.sql"));
        try(Connection thuc=SqlConnection.getConnection()){
            thuc.setAutoCommit(false);
            try{
                Savepoint[] diem={null};
                Connection borrowed=(Connection)Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,a)->{
                    if(Set.of("commit","close").contains(m.getName()))return null;
                    if(m.getName().equals("rollback")&&(a==null||a.length==0)){thuc.rollback(diem[0]);return null;}
                    try{return m.invoke(thuc,a);}catch(InvocationTargetException ex){throw ex.getCause();}
                });
                var giaoDich=new JdbcGiaoDichQuanLy(()->{diem[0]=thuc.setSavepoint();return borrowed;});var nhaCungCap=new JdbcConnectionProvider(giaoDich);
                var kiemToan=new KiemToanWriteRepository(nhaCungCap,()->{throw new SQLException("Unexpected independent audit");});
                var khoLuuTru=new VatTuHoaChatCauHinhRepository(nhaCungCap,giaoDich,kiemToan);
                int nhanVien,vaiTro,coSo,khoa2;
                try(var p=thuc.prepareStatement("SELECT TOP 1 k.maCoSo,k.id,(SELECT MIN(id) FROM dbo.NhanVien WHERE isDeleted=0),(SELECT MIN(id) FROM dbo.VaiTro WHERE isDeleted=0) FROM dbo.Khoa k WHERE k.isDeleted=0");var r=p.executeQuery()){
                    assertTrue(r.next());coSo=r.getInt(1);khoa2=r.getInt(2);nhanVien=r.getInt(3);vaiTro=r.getInt(4);
                }
                var nguoiThucHien=new PhanQuyenNguCanh(nhanVien,vaiTro,"ADMIN",coSo,khoa2,UUID.randomUUID());
                for(String loai:List.of("VAT_TU","HOA_CHAT")){
                    var cacTruong=values(loai);var created=khoLuuTru.luu(null,cacTruong,nguoiThucHien);assertTrue(created.isSuccess(),()->created.getError().toString());int id=created.valueOrThrow().idMatHang();
                    var daTai=read(giaoDich,()->khoLuuTru.getBieuMauVatTuHoaChat(id,nguoiThucHien));
                    for(var banGhi:cacTruong.entrySet())assertEquals(banGhi.getValue(),daTai.get(banGhi.getKey()),banGhi.getKey());
                    assertEquals(loai,storedType(thuc,id));assertEquals("0",daTai.get(VatTuHoaChatCauHinh.PHIEN_BAN));
                    assertEquals(loai,read(giaoDich,()->new KhoRepository(nhaCungCap).findMatHangTheoId(id)).orElseThrow().getLoaiItem().name());
                    var props=properties(thuc,id);props.setProperty("keDon","true");props.setProperty("giaYeuCau","777");props.setProperty("unseen","Giữ nguyên dữ liệu cũ");
                    try(var bytes=new ByteArrayOutputStream()){
                        props.storeToXML(bytes,"Old metadata",StandardCharsets.UTF_8);
                        try(var p=thuc.prepareStatement("UPDATE dbo.Item SET thongTinThuoc=? WHERE id=?")){p.setString(1,bytes.toString(StandardCharsets.UTF_8));p.setInt(2,id);assertEquals(1,p.executeUpdate());}
                    }
                    daTai=read(giaoDich,()->khoLuuTru.getBieuMauVatTuHoaChat(id,nguoiThucHien));var edited=new LinkedHashMap<>(daTai);
                    edited.put("tenThuoc","Tên đã sửa – "+loai);edited.put("giaBan","789.25");edited.put("khoa","true");
                    edited.put("keDon","false");edited.put("giaYeuCau","999");edited.put("unseen","Không được ghi đè");
                    var daLuu=khoLuuTru.luu(id,edited,nguoiThucHien);assertTrue(daLuu.isSuccess(),()->daLuu.getError().toString());
                    var restored=read(giaoDich,()->khoLuuTru.getBieuMauVatTuHoaChat(id,nguoiThucHien));
                    assertEquals("Tên đã sửa – "+loai,restored.get("tenThuoc"));assertEquals("789.25",restored.get("giaBan"));assertEquals("true",restored.get("khoa"));
                    assertEquals("true",restored.get("keDon"));assertEquals("777",restored.get("giaYeuCau"));assertEquals("Giữ nguyên dữ liệu cũ",restored.get("unseen"));
                    assertEquals(loai,storedType(thuc,id));assertEquals("1",restored.get(VatTuHoaChatCauHinh.PHIEN_BAN));
                    assertEquals("CONFLICT",khoLuuTru.luu(id,daTai,nguoiThucHien).getErrorCode().orElseThrow());
                    var loaiSai=new LinkedHashMap<>(restored);loaiSai.put("loaiItem",loai.equals("VAT_TU")?"HOA_CHAT":"VAT_TU");
                    assertEquals("ITEM_TYPE_CHANGED",khoLuuTru.luu(id,loaiSai,nguoiThucHien).getErrorCode().orElseThrow());assertEquals(loai,storedType(thuc,id));
                    assertTrue(read(giaoDich,()->NhaThuocDanhMucVatTuRepository.getDanhMucVatTuNhaThuoc(nhaCungCap)).stream().anyMatch(row->row.id()==id),"Locked catalog item must remain visible");
                    var phamViKhac=new PhanQuyenNguCanh(nhanVien,vaiTro,"ADMIN",999999,999999,UUID.randomUUID());
                    assertEquals(restored,read(giaoDich,()->khoLuuTru.getBieuMauVatTuHoaChat(id,phamViKhac)));
                    IKiemToanWriteRepository biLoiKiemToan=(IKiemToanWriteRepository)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{IKiemToanWriteRepository.class},(p,m,a)->{throw new IllegalStateException("Synthetic audit failure");});
                    var biLoi=new VatTuHoaChatCauHinhRepository(nhaCungCap,giaoDich,biLoiKiemToan);var failed=new LinkedHashMap<>(restored);failed.put("giaBan","99999");
                    assertTrue(biLoi.luu(id,failed,nguoiThucHien).isFailure());assertEquals(restored,read(giaoDich,()->khoLuuTru.getBieuMauVatTuHoaChat(id,nguoiThucHien)));
                    try(var p=thuc.prepareStatement("SELECT COUNT(*) FROM dbo.TonKho WHERE maItem=?")){p.setInt(1,id);try(var r=p.executeQuery()){r.next();assertEquals(0,r.getInt(1));}}
                    assertFalse(properties(thuc,id).containsKey(VatTuHoaChatCauHinh.PHIEN_BAN));
                }
                // Dữ liệu hóa chất cũ dùng VAT_TU + mã HC phải được nhận biết và giữ đúng kiểu lưu cũ.
                var cu=values("VAT_TU");cu.put("maThuoc","HC-QA-"+UUID.randomUUID().toString().substring(0,8));
                int maCu=khoLuuTru.luu(null,cu,nguoiThucHien).valueOrThrow().idMatHang();var cu2=read(giaoDich,()->khoLuuTru.getBieuMauVatTuHoaChat(maCu,nguoiThucHien));
                assertEquals("HOA_CHAT",VatTuHoaChatCauHinh.catalogType(cu2));assertEquals("VAT_TU",storedType(thuc,maCu));
                assertEquals("HOA_CHAT",read(giaoDich,()->NhaThuocDanhMucVatTuRepository.getDanhMucVatTuNhaThuoc(nhaCungCap)).stream().filter(row->row.id()==maCu).findFirst().orElseThrow().itemType());
                assertTrue(khoLuuTru.luu(maCu,cu2,nguoiThucHien).isSuccess());assertEquals("VAT_TU",storedType(thuc,maCu));
            }finally{thuc.rollback();}
        }
    }
    static Map<String,String> values(String type){
        return new LinkedHashMap<>(Map.ofEntries(Map.entry("loaiItem",type),Map.entry("maThuoc","QA-"+type+"-"+UUID.randomUUID().toString().substring(0,8)),
                Map.entry("tenThuoc","Danh mục thử "+type),Map.entry("donViTinh","ml"),Map.entry("tenHoatChat","Thành phần thử"),Map.entry("hamLuong","20 mg"),
                Map.entry("quyCach","Hộp 10 lọ"),Map.entry("nuocSanXuat","Việt Nam"),Map.entry("hangSanXuat","Hãng thử"),Map.entry("soDangKy","SDK-QA"),
                Map.entry("maTuongDuong","TD-QA"),Map.entry("loaiDichVu","Nhóm thử"),Map.entry("nongDo","10 mg/ml"),Map.entry("theTich","20 ml"),
                Map.entry("giaMua","123.5"),Map.entry("giaBan","456.75"),Map.entry("canhBaoTon","25"),Map.entry("nhomBHYT","Chưa xác định"),Map.entry("khoa","false")));
    }
    static <T>T read(JdbcGiaoDichQuanLy tx,Supplier<T> supplier){return tx.inTransaction(()->KetQua.success(supplier.get())).valueOrThrow();}
    static String storedType(Connection c,int id)throws SQLException{try(var p=c.prepareStatement("SELECT loaiItem FROM dbo.Item WHERE id=?")){p.setInt(1,id);try(var r=p.executeQuery()){assertTrue(r.next());return r.getString(1);}}}
    static Properties properties(Connection c,int id)throws Exception{
        try(var p=c.prepareStatement("SELECT thongTinThuoc FROM dbo.Item WHERE id=?")){p.setInt(1,id);try(var r=p.executeQuery()){
            assertTrue(r.next());var props=new Properties();try(var dauVao=new ByteArrayInputStream(r.getString(1).getBytes(StandardCharsets.UTF_8))){props.loadFromXML(dauVao);}return props;
        }}
    }
}
