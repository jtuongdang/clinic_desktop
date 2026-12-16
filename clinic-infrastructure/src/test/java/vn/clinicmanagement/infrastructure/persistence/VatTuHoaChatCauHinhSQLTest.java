package vn.clinicmanagement.infrastructure.persistence;

import org.junit.jupiter.api.*;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.VatTuHoaChatCauHinh;
import vn.clinicmanagement.infrastructure.persistence.inventory.*;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository;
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
        try(Connection real=SqlConnection.getConnection()){
            real.setAutoCommit(false);
            try{
                Savepoint[] point={null};
                Connection borrowed=(Connection)Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,a)->{
                    if(Set.of("commit","close").contains(m.getName()))return null;
                    if(m.getName().equals("rollback")&&(a==null||a.length==0)){real.rollback(point[0]);return null;}
                    try{return m.invoke(real,a);}catch(InvocationTargetException ex){throw ex.getCause();}
                });
                var tx=new JdbcGiaoDichQuanLy(()->{point[0]=real.setSavepoint();return borrowed;});var provider=new JdbcConnectionProvider(tx);
                var audit=new JdbcKiemToanRepository(provider,()->{throw new SQLException("Unexpected independent audit");});
                var repository=new VatTuHoaChatCauHinhRepository(provider,tx,audit);
                int employee,role,facility,department;
                try(var p=real.prepareStatement("SELECT TOP 1 k.maCoSo,k.id,(SELECT MIN(id) FROM dbo.NhanVien WHERE isDeleted=0),(SELECT MIN(id) FROM dbo.VaiTro WHERE isDeleted=0) FROM dbo.Khoa k WHERE k.isDeleted=0");var r=p.executeQuery()){
                    assertTrue(r.next());facility=r.getInt(1);department=r.getInt(2);employee=r.getInt(3);role=r.getInt(4);
                }
                var actor=new PhanQuyenNguCanh(employee,role,"ADMIN",facility,department,UUID.randomUUID());
                for(String type:List.of("VAT_TU","HOA_CHAT")){
                    var fields=values(type);var created=repository.save(null,fields,actor);assertTrue(created.isSuccess(),()->created.getError().toString());int id=created.valueOrThrow().itemId();
                    var loaded=read(tx,()->repository.loadForm(id,actor));
                    for(var entry:fields.entrySet())assertEquals(entry.getValue(),loaded.get(entry.getKey()),entry.getKey());
                    assertEquals(type,storedType(real,id));assertEquals("0",loaded.get(VatTuHoaChatCauHinh.VERSION));
                    assertEquals(type,read(tx,()->new KhoRepository(provider).getItemById(id)).orElseThrow().getLoaiItem().name());
                    var props=properties(real,id);props.setProperty("keDon","true");props.setProperty("giaYeuCau","777");props.setProperty("unseen","Giữ nguyên dữ liệu cũ");
                    try(var bytes=new ByteArrayOutputStream()){
                        props.storeToXML(bytes,"Old metadata",StandardCharsets.UTF_8);
                        try(var p=real.prepareStatement("UPDATE dbo.Item SET thongTinThuoc=? WHERE id=?")){p.setString(1,bytes.toString(StandardCharsets.UTF_8));p.setInt(2,id);assertEquals(1,p.executeUpdate());}
                    }
                    loaded=read(tx,()->repository.loadForm(id,actor));var edited=new LinkedHashMap<>(loaded);
                    edited.put("tenThuoc","Tên đã sửa – "+type);edited.put("giaBan","789.25");edited.put("khoa","true");
                    edited.put("keDon","false");edited.put("giaYeuCau","999");edited.put("unseen","Không được ghi đè");
                    var saved=repository.save(id,edited,actor);assertTrue(saved.isSuccess(),()->saved.getError().toString());
                    var restored=read(tx,()->repository.loadForm(id,actor));
                    assertEquals("Tên đã sửa – "+type,restored.get("tenThuoc"));assertEquals("789.25",restored.get("giaBan"));assertEquals("true",restored.get("khoa"));
                    assertEquals("true",restored.get("keDon"));assertEquals("777",restored.get("giaYeuCau"));assertEquals("Giữ nguyên dữ liệu cũ",restored.get("unseen"));
                    assertEquals(type,storedType(real,id));assertEquals("1",restored.get(VatTuHoaChatCauHinh.VERSION));
                    assertEquals("CONFLICT",repository.save(id,loaded,actor).getErrorCode().orElseThrow());
                    var wrongType=new LinkedHashMap<>(restored);wrongType.put("loaiItem",type.equals("VAT_TU")?"HOA_CHAT":"VAT_TU");
                    assertEquals("ITEM_TYPE_CHANGED",repository.save(id,wrongType,actor).getErrorCode().orElseThrow());assertEquals(type,storedType(real,id));
                    assertTrue(read(tx,()->NhaThuocVatTuDanhMucRepository.load(provider)).stream().anyMatch(row->row.id()==id),"Locked catalog item must remain visible");
                    var anotherScope=new PhanQuyenNguCanh(employee,role,"ADMIN",999999,999999,UUID.randomUUID());
                    assertEquals(restored,read(tx,()->repository.loadForm(id,anotherScope)));
                    KiemToanWriteConnection brokenAudit=(KiemToanWriteConnection)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{KiemToanWriteConnection.class},(p,m,a)->{throw new IllegalStateException("Synthetic audit failure");});
                    var broken=new VatTuHoaChatCauHinhRepository(provider,tx,brokenAudit);var failed=new LinkedHashMap<>(restored);failed.put("giaBan","99999");
                    assertTrue(broken.save(id,failed,actor).isFailure());assertEquals(restored,read(tx,()->repository.loadForm(id,actor)));
                    try(var p=real.prepareStatement("SELECT COUNT(*) FROM dbo.TonKho WHERE maItem=?")){p.setInt(1,id);try(var r=p.executeQuery()){r.next();assertEquals(0,r.getInt(1));}}
                    assertFalse(properties(real,id).containsKey(VatTuHoaChatCauHinh.VERSION));
                }
                // Dữ liệu hóa chất cũ dùng VAT_TU + mã HC phải được nhận biết và giữ đúng kiểu lưu cũ.
                var legacy=values("VAT_TU");legacy.put("maThuoc","HC-QA-"+UUID.randomUUID().toString().substring(0,8));
                int legacyId=repository.save(null,legacy,actor).valueOrThrow().itemId();var old=read(tx,()->repository.loadForm(legacyId,actor));
                assertEquals("HOA_CHAT",VatTuHoaChatCauHinh.catalogType(old));assertEquals("VAT_TU",storedType(real,legacyId));
                assertEquals("HOA_CHAT",read(tx,()->NhaThuocVatTuDanhMucRepository.load(provider)).stream().filter(row->row.id()==legacyId).findFirst().orElseThrow().itemType());
                assertTrue(repository.save(legacyId,old,actor).isSuccess());assertEquals("VAT_TU",storedType(real,legacyId));
            }finally{real.rollback();}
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
            assertTrue(r.next());var props=new Properties();try(var input=new ByteArrayInputStream(r.getString(1).getBytes(StandardCharsets.UTF_8))){props.loadFromXML(input);}return props;
        }}
    }
}
