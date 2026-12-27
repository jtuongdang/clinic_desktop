package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.catalog.config.DichVuCauHinh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.infrastructure.persistence.dichvu.DichVuCauHinhRepository;
import java.lang.reflect.*;
import java.math.BigDecimal;
import java.sql.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Real repository SQL binding/mapper and transaction boundary, backed by synthetic JDBC rows. */
class DichVuCauHinhJdbcTest {
    static PhanQuyenNguCanh actor(String role){return new PhanQuyenNguCanh(8,2,role,1,2,UUID.randomUUID());}
    static DichVuCauHinh update(){return new DichVuCauHinh(1,7,Map.of("code","XN1","name","Urê mới","category","Xét nghiệm","group","Hóa sinh",
            "insurancePrice","21,500","servicePrice","35,000","hospitalPrice","21,200","consumedMaterials","{\"Tên\":\"Ống & bơm <5ml>\"}","skipTimeOverlapCheck","true","unit","Lần"));}
    @Test void coreAndExtendedFieldsRoundTripInOneCommitWithUpdatedVersion(){
        Db db=new Db();var phanHoi=db.khoLuuTruThanhVien.saveCauHinhDichVu(update(),actor("ADMIN"));assertTrue(phanHoi.isSuccess());var daLuu=phanHoi.valueOrThrow();
        assertEquals(8,daLuu.phienBan());assertEquals("Urê mới",daLuu.value("name"));assertEquals("Lần",daLuu.value("unit"));
        assertEquals("",daLuu.value("consumedMaterials"));assertEquals("true",daLuu.value("skipTimeOverlapCheck"));
        assertEquals("21200",daLuu.value("hospitalPrice"));assertEquals(new BigDecimal("21200"),db.dongThanhVien.get("giaVienPhi"));assertEquals(new BigDecimal("35000"),db.dongThanhVien.get("donGia"));assertEquals(1,db.soLanXacNhan);assertEquals(0,db.soLanHoanTac);assertEquals(1,db.cacKiemToan);
    }
    @Test void staleCatalogVersionLeavesCoreAndSettingsUntouched(){
        Db db=new Db();db.dongThanhVien.put("version",8L);var phanHoi=db.khoLuuTruThanhVien.saveCauHinhDichVu(update(),actor("ADMIN"));
        assertTrue(phanHoi.isFailure());assertEquals("CONFLICT",phanHoi.getError().orElseThrow().ma());assertEquals("Urê cũ",db.dongThanhVien.get("tenDichVu"));assertNull(db.dongThanhVien.get("giaTriXml"));assertEquals(0,db.cacKiemToan);assertEquals(1,db.soLanHoanTac);
    }
    @Test void auditFailureRollsBackBothCatalogPriceAndExtendedSettings(){
        Db db=new Db();db.thatBaiKiemToan=true;assertTrue(db.khoLuuTruThanhVien.saveCauHinhDichVu(update(),actor("ADMIN")).isFailure());
        assertEquals(new BigDecimal("25000"),db.dongThanhVien.get("donGia"));assertEquals(7L,db.dongThanhVien.get("version"));assertNull(db.dongThanhVien.get("giaTriXml"));assertEquals(0,db.soLanXacNhan);assertEquals(1,db.soLanHoanTac);
    }
    @Test void invalidActorOrPriceIsRejectedBeforeOpeningTransaction(){
        Db db=new Db();assertTrue(db.khoLuuTruThanhVien.saveCauHinhDichVu(update(),actor("DOCTOR")).isFailure());assertEquals(0,db.soLanBatDau);
        var cacGiaTri=new HashMap<>(update().cacGiaTri());cacGiaTri.put("servicePrice","21.500");assertTrue(db.khoLuuTruThanhVien.saveCauHinhDichVu(new DichVuCauHinh(1,7,cacGiaTri),actor("ADMIN")).isFailure());assertEquals(0,db.soLanBatDau);
        assertThrows(IllegalArgumentException.class,()->DichVuCauHinh.number("21,50"));assertThrows(IllegalArgumentException.class,()->DichVuCauHinh.number("abc"));
    }
    @Test void failedSettingsWriteCannotLeaveNewPriceCommitted(){Db db=new Db();db.thatBaiCaiDat=true;assertTrue(db.khoLuuTruThanhVien.saveCauHinhDichVu(update(),actor("ADMIN")).isFailure());assertEquals("Urê cũ",db.dongThanhVien.get("tenDichVu"));assertEquals(new BigDecimal("25000"),db.dongThanhVien.get("donGia"));assertEquals(0,db.soLanXacNhan);}
    @Test void repeatedSaveUsesNewCatalogVersionAndReplacesSettings(){
        Db db=new Db();var dauTien=db.khoLuuTruThanhVien.saveCauHinhDichVu(update(),actor("ADMIN")).valueOrThrow();var cacGiaTri=new HashMap<>(dauTien.cacGiaTri());cacGiaTri.put("unit","Mẫu");
        var thuHai=db.khoLuuTruThanhVien.saveCauHinhDichVu(new DichVuCauHinh(1,dauTien.phienBan(),cacGiaTri),actor("ADMIN")).valueOrThrow();assertEquals(9,thuHai.phienBan());assertEquals("Mẫu",thuHai.value("unit"));assertEquals(2,db.soLanXacNhan);
    }
    @Test void unavailableConsumptionWarehouseRejectsSaveBeforePriceChange(){
        Db db=new Db();var cacGiaTri=new HashMap<>(update().cacGiaTri());cacGiaTri.put("consumedMaterialsDefinition",materialDefinition());db.vatTuHopLe=false;
        var phanHoi=db.khoLuuTruThanhVien.saveCauHinhDichVu(new DichVuCauHinh(1,7,cacGiaTri),actor("ADMIN"));assertTrue(phanHoi.isFailure());assertEquals("MATERIAL_UNAVAILABLE",phanHoi.getError().orElseThrow().ma());
        assertEquals("Urê cũ",db.dongThanhVien.get("tenDichVu"));assertEquals(0,db.soLanXacNhan);assertEquals(1,db.soLanHoanTac);
    }
    @Test void consumptionDefinitionSurvivesCatalogSaveWithoutIssuingStock(){
        Db db=new Db();var cacGiaTri=new HashMap<>(update().cacGiaTri());cacGiaTri.put("consumedMaterialsDefinition",materialDefinition());
        var phanHoi=db.khoLuuTruThanhVien.saveCauHinhDichVu(new DichVuCauHinh(1,7,cacGiaTri),actor("ADMIN"));assertTrue(phanHoi.isSuccess());
        assertTrue(db.sql.stream().anyMatch(s->s.startsWith("INSERT INTO dbo.DichVuVatTuHaoPhi(")));
        assertTrue(db.sql.stream().anyMatch(s->s.startsWith("INSERT INTO dbo.DichVuVatTuHaoPhiDong(")));
        assertEquals(1,db.soLanXacNhan);assertTrue(db.sql.stream().noneMatch(s->s.contains("InventoryTransaction")||s.startsWith("UPDATE TonKho")));
    }
    @Test void systemDefinitionIsSharedAcrossDepartmentsAndNeverNeedsAWarehouse(){
        Db db=new Db();var cacGiaTri=new HashMap<>(update().cacGiaTri());
        var dinhNghia=new vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh(
                vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.Stage.RESULT,true,
                List.of(new vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.Line(8,0,"HC8","Hóa chất thử","ml","","",new BigDecimal("0.125"),"HOA_CHAT")));
        cacGiaTri.put("consumedMaterialsDefinition",dinhNghia.chuyenCauHinhSangChuoi());
        var daLuu=db.khoLuuTruThanhVien.saveCauHinhDichVu(new DichVuCauHinh(1,7,cacGiaTri),actor("ADMIN")).valueOrThrow();
        assertEquals(dinhNghia.chuyenCauHinhSangChuoi(),daLuu.value("consumedMaterialsDefinition"));
        var khacKhoa=new PhanQuyenNguCanh(8,2,"ADMIN",9,99,UUID.randomUUID());
        var daTai=db.giaoDichThanhVien.inTransaction(()->vn.clinicmanagement.application.common.KetQua.success(db.khoLuuTruThanhVien.getCauHinhDichVu(1,khacKhoa))).valueOrThrow();
        assertEquals(daLuu.value("consumedMaterialsDefinition"),daTai.value("consumedMaterialsDefinition"));
        assertTrue(db.sql.stream().noneMatch(q->q.contains("Kho")||q.contains("TuTruc")||q.contains("DichVuVatTuHaoPhi")));
        var cleared=new HashMap<>(daTai.cacGiaTri());cleared.put("consumedMaterialsDefinition",vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.empty().chuyenCauHinhSangChuoi());
        var rong=db.khoLuuTruThanhVien.saveCauHinhDichVu(new DichVuCauHinh(1,daTai.phienBan(),cleared),khacKhoa).valueOrThrow();
        assertTrue(vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.readCauHinhVatTuHaoPhi(rong.value("consumedMaterialsDefinition")).cacDong().isEmpty());
    }
    @Test void catalogLoadsEachSystemItemWithoutWarehouseOrDepartmentBindings(){
        Db db=new Db();
        var ketQua=db.giaoDichThanhVien.inTransaction(()->vn.clinicmanagement.application.common.KetQua.success(db.khoLuuTruThanhVien.getDanhSachVatTu(actor("ADMIN")))).valueOrThrow();
        assertEquals(1,ketQua.size());assertEquals(8,ketQua.get(0).id());assertEquals(0,ketQua.get(0).idKho());assertTrue(ketQua.get(0).isChemical());
        assertTrue(db.sql.stream().noneMatch(q->q.contains("Kho")||q.contains("maKhoa")||q.contains("maCoSo")));
    }
    @Test void unavailableSystemItemStillRejectsSaveAtomically(){
        Db db=new Db();db.vatTuHopLe=false;var cacGiaTri=new HashMap<>(update().cacGiaTri());
        var cu=vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.readCauHinhVatTuHaoPhi(materialDefinition());var l=cu.cacDong().get(0);
        cacGiaTri.put("consumedMaterialsDefinition",new vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh(cu.giaiDoan(),cu.lamTron(),List.of(
                new vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.Line(l.idMatHang(),0,l.ma(),l.ten(),l.donVi(),l.quyCachDongGoi(),"",l.soLuong(),l.loaiMatHang()))).chuyenCauHinhSangChuoi());
        var phanHoi=db.khoLuuTruThanhVien.saveCauHinhDichVu(new DichVuCauHinh(1,7,cacGiaTri),actor("ADMIN"));
        assertEquals("MATERIAL_UNAVAILABLE",phanHoi.getError().orElseThrow().ma());assertEquals(0,db.soLanXacNhan);assertEquals("Urê cũ",db.dongThanhVien.get("tenDichVu"));
    }
    @Test void existingReagentAndSupplyDefinitionLoadsForAdminInAnotherDepartment(){
        Db db=new Db();db.cacDongCuThanhVien=List.of(
                new Object[]{"RESULT",false,1L,8,"HC001","Hóa chất pha loãng","Test","",13,"Tủ CLS",BigDecimal.ONE,"HOA_CHAT"},
                new Object[]{"RESULT",false,1L,9,"VT001","Bơm tiêm 5ml","Cái","Hộp",13,"Tủ CLS",BigDecimal.ONE,"VAT_TU"});
        var daTai=db.giaoDichThanhVien.inTransaction(()->vn.clinicmanagement.application.common.KetQua.success(db.khoLuuTruThanhVien.getCauHinhDichVu(1,actor("ADMIN")))).valueOrThrow();
        var dinhNghia=vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.readCauHinhVatTuHaoPhi(daTai.value("consumedMaterialsDefinition"));
        assertEquals(2,dinhNghia.cacDong().size());assertTrue(dinhNghia.isCauHinhCapHeThong());
        assertTrue(dinhNghia.displaySummary().contains("Hóa chất pha loãng (1 Test)"));assertTrue(dinhNghia.displaySummary().contains("Bơm tiêm 5ml (1 Cái)"));
        assertEquals(vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.Stage.RESULT,dinhNghia.giaiDoan());
    }
    static String materialDefinition(){return new vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh(vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.Stage.RESULT,true,
            List.of(new vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.Line(8,3,"VT8","Ống & bơm","ml","Hộp","Kho thử",new BigDecimal("0.125")))).chuyenCauHinhSangChuoi();}
    static final class Db {
        List<Object[]> cacDongCuThanhVien=List.of();
        Map<String,Object> dongThanhVien=new HashMap<>(),truocThanhVien;int soLanBatDau,soLanXacNhan,soLanHoanTac,cacKiemToan;boolean thatBaiKiemToan,thatBaiCaiDat;boolean vatTuHopLe=true;final List<String> sql=new ArrayList<>();
        final Connection ketNoiThanhVien=proxy(Connection.class,(p,m,a)->switch(m.getName()){
            case "setAutoCommit"->{truocThanhVien=new HashMap<>(dongThanhVien);soLanBatDau++;yield null;}
            case "prepareStatement"->statement((String)a[0]);case "commit"->{soLanXacNhan++;yield null;}
            case "rollback"->{dongThanhVien=new HashMap<>(truocThanhVien);soLanHoanTac++;yield null;}case "close"->null;default->throw new UnsupportedOperationException(m.getName());
        });
        final JdbcGiaoDichQuanLy giaoDichThanhVien=new JdbcGiaoDichQuanLy(()->ketNoiThanhVien);
        final DichVuCauHinhRepository khoLuuTruThanhVien=new DichVuCauHinhRepository(new JdbcConnectionProvider(giaoDichThanhVien),giaoDichThanhVien,new IKiemToanWriteRepository(){
            public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu event){assertEquals(KiemToanHanhDongMa.SERVICE_CATALOG_UPDATED,event.maHanhDong());if(thatBaiKiemToan)throw new IllegalStateException("audit failure");cacKiemToan++;}
            public void recordDocLap(HeThongKiemToanNhapLieu e){fail();}public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu e){fail();}public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu e){fail();}
        });
        Db(){dongThanhVien.put("id",1);dongThanhVien.put("version",7L);dongThanhVien.put("maDichVu","XN1");dongThanhVien.put("tenDichVu","Urê cũ");dongThanhVien.put("loaiDichVu","XET_NGHIEM");dongThanhVien.put("nhomDichVu","Hóa sinh");dongThanhVien.put("giaBHYT",new BigDecimal("21500"));dongThanhVien.put("donGia",new BigDecimal("25000"));dongThanhVien.put("hoatDong",true);}
        PreparedStatement statement(String sql){this.sql.add(sql);Map<Integer,Object> args=new HashMap<>();return proxy(PreparedStatement.class,(p,m,a)->{
            if(m.getName().startsWith("set")){args.put((Integer)a[0],a[1]);return null;}
            return switch(m.getName()){
                case "addBatch","clearBatch"->null;
                case "executeBatch"->new int[]{1};
                case "close"->null;
                case "executeUpdate"->{
                    if(sql.startsWith("UPDATE DanhMucDichVu")){
                        assertTrue(sql.contains("id=? AND version=? AND isDeleted=0"));if(!Objects.equals(dongThanhVien.get("id"),args.get(14))||!Objects.equals(dongThanhVien.get("version"),args.get(15)))yield 0;
                        String[] cacKhoa={"maDichVu","tenDichVu","loaiDichVu","nhomDichVu","giaBHYT","donGia","giaVienPhi","giaNuocNgoai","hoatDong","moTa","updatedBy"};
                        for(int i=0;i<cacKhoa.length;i++)dongThanhVien.put(cacKhoa[i],args.get(i+1));
                        if(args.get(12) instanceof String benhPham)dongThanhVien.put("loaiBenhPham",benhPham.isEmpty()?null:benhPham);
                        dongThanhVien.put("version",((Number)dongThanhVien.get("version")).longValue()+1);yield 1;
                    }
                    if(thatBaiCaiDat)throw new SQLException("settings write failed");
                    if(sql.startsWith("UPDATE DichVuCauHinh")){if(dongThanhVien.get("giaTriXml")==null)yield 0;dongThanhVien.put("giaTriXml",args.get(1));yield 1;}
                    if(sql.startsWith("DELETE FROM dbo.DichVuVatTuHaoPhiDong"))yield 1;
                    assertTrue(sql.startsWith("INSERT INTO DichVuCauHinh"));dongThanhVien.put("giaTriXml",args.get(2));yield 1;
                }
                case "executeQuery"->{
                    if(sql.startsWith("SELECT maKhoa FROM dbo.TuTrucKhoKhoa")) {
                        assertEquals(Map.of(1,3,2,1),args);
                        int[] index={0}; yield proxy(ResultSet.class,(r,method,params)->switch(method.getName()) {
                            case "next"->index[0]++==0; case "getInt"->4; case "close"->null;
                            default->throw new UnsupportedOperationException(method.getName());
                        });
                    }
                    if(sql.startsWith("INSERT INTO dbo.DichVuVatTuHaoPhi(")){assertEquals(4,args.get(3));int[] conTro={0};yield proxy(ResultSet.class,(r,method,params)->switch(method.getName()){
                        case "next"->conTro[0]++==0;case "getInt"->51;case "close"->null;default->throw new UnsupportedOperationException(method.getName());});}
                    if(sql.startsWith("SELECT h.stage,h.rounding,h.version")){
                        assertEquals(Map.of(1,1),args);assertFalse(sql.contains("h.maKhoa=?"));assertFalse(sql.contains("h.maCoSo=?"));
                        int[] conTro={-1};yield proxy(ResultSet.class,(r,method,params)->{
                            if(method.getName().equals("next"))return ++conTro[0]<cacDongCuThanhVien.size();
                            if(method.getName().equals("close"))return null;
                            Object giaTri=cacDongCuThanhVien.get(conTro[0])[(Integer)params[0]-1];
                            return switch(method.getName()){
                                case "getInt"->((Number)giaTri).intValue();case "getLong"->((Number)giaTri).longValue();
                                case "getString"->giaTri.toString();case "getBoolean"->giaTri;case "getBigDecimal","getObject"->giaTri;
                                default->throw new UnsupportedOperationException(method.getName());
                            };
                        });
                    }
                    if(sql.startsWith("SELECT id,maKho FROM dbo.DichVuVatTuHaoPhi")){
                        int[] conTro={0};yield proxy(ResultSet.class,(r,method,params)->switch(method.getName()){
                            case "next"->conTro[0]++<0;
                            case "close"->null;
                            default->throw new UnsupportedOperationException(method.getName());
                        });
                    }
                    if(sql.startsWith("SELECT i.id")){
                        assertTrue(args.isEmpty());int[] conTro={0};
                        var phanTu=Map.<String,Object>of("id",8,"maItem","HC8","tenItem","Hóa chất thử","donViCoBan","ml","packing","","itemGroup","Hóa sinh","giaBanMacDinh",BigDecimal.ONE,"itemType","HOA_CHAT");
                        yield proxy(ResultSet.class,(r,method,params)->{
                            if(method.getName().equals("next"))return conTro[0]++==0;
                            if(method.getName().equals("close"))return null;
                            Object giaTri=phanTu.get(params[0]);return switch(method.getName()){
                                case "getInt"->((Number)giaTri).intValue();case "getString"->giaTri.toString();case "getBigDecimal"->giaTri;
                                default->throw new UnsupportedOperationException(method.getName());};
                        });
                    }
                    if(sql.startsWith("SELECT TOP 1 i.id")&&!sql.contains("JOIN Kho")){
                        assertEquals(Map.of(1,8),args);int[] conTro={0};
                        yield proxy(ResultSet.class,(r,method,params)->switch(method.getName()){case "next"->vatTuHopLe&&conTro[0]++==0;case "close"->null;default->throw new UnsupportedOperationException(method.getName());});
                    }
                    if(sql.startsWith("SELECT TOP 1 i.id")){
                        assertEquals(8,args.get(1));assertEquals(3,args.get(2));assertEquals(1,args.get(3));assertTrue(sql.contains("k.maCoSo=?"));assertTrue(sql.contains("'VAT_TU','HOA_CHAT'"));
                        int[] conTro={0};yield proxy(ResultSet.class,(r,method,params)->switch(method.getName()){case "next"->vatTuHopLe&&conTro[0]++==0;case "close"->null;default->throw new UnsupportedOperationException(method.getName());});
                    }
                    assertTrue(sql.startsWith("SELECT d.*"));int[] conTro={0};yield proxy(ResultSet.class,(r,method,params)->{
                    if(method.getName().equals("next"))return conTro[0]++==0;if(method.getName().equals("close"))return null;
                    Object giaTri=dongThanhVien.get(params[0]);return switch(method.getName()){
                        case "getInt"->giaTri==null?0:((Number)giaTri).intValue();case "getLong"->giaTri==null?0L:((Number)giaTri).longValue();case "getString"->giaTri==null?null:giaTri.toString();case "getBoolean"->Boolean.TRUE.equals(giaTri);case "getBigDecimal"->giaTri;default->throw new UnsupportedOperationException(method.getName());};
                });}
                default->throw new UnsupportedOperationException(m.getName());
            };
        });}
    }
    @SuppressWarnings("unchecked") static <T>T proxy(Class<T> type,InvocationHandler handler){return (T)Proxy.newProxyInstance(type.getClassLoader(),new Class[]{type},handler);}
}
