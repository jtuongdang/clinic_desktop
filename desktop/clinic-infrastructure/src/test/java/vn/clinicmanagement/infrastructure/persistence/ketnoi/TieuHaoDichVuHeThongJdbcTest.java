package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh;
import vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.*;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.infrastructure.persistence.kho.TieuHaoDichVuRepository;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static vn.clinicmanagement.infrastructure.persistence.ketnoi.DichVuCauHinhJdbcTest.proxy;

/** The shared item definition resolves stock in the execution department, not the settings user's department. */
class TieuHaoDichVuHeThongJdbcTest {
    @Test void sharedDefinitionResolvesCabinetOnlyWhenExecutingTheService()throws Exception{
        Db db=new Db(new VatTuHaoPhiCauHinh(Stage.RESULT,true,List.of(
                new Line(8,0,"HC8","Hóa chất thử","ml","","",new BigDecimal("0.125"),"HOA_CHAT"))));
        var nguoiThucHien=TuTrucJdbcTest.auth("ADMIN");
        var ketQua=db.giaoDichThanhVien.inTransaction(()->KetQua.success(db.khoLuuTruThanhVien.getDinhMucVatTuDichVu(nguoiThucHien,41))).valueOrThrow();
        assertEquals(1,ketQua.size());assertEquals(8,ketQua.get(0).idMatHang());assertEquals(7,ketQua.get(0).idTuTruc());
        assertEquals(new BigDecimal("0.125"),ketQua.get(0).soLuongChuan());assertEquals(BigDecimal.ONE,ketQua.get(0).suggestedQuantity());
        assertEquals(Map.of(1,10,2,35,3,8),db.tuTrucCacLienKet);
        assertTrue(db.sql.stream().noneMatch(s->s.contains("DichVuVatTuHaoPhi")));
    }

    @Test void explicitEmptySystemDefinitionDoesNotRestoreLegacyDepartmentSettings()throws Exception{
        Db db=new Db(VatTuHaoPhiCauHinh.empty());var nguoiThucHien=TuTrucJdbcTest.auth("ADMIN");
        var ketQua=db.giaoDichThanhVien.inTransaction(()->KetQua.success(db.khoLuuTruThanhVien.getDinhMucVatTuDichVu(nguoiThucHien,41))).valueOrThrow();
        assertTrue(ketQua.isEmpty());assertTrue(db.tuTrucCacLienKet.isEmpty());
        assertTrue(db.sql.stream().noneMatch(s->s.contains("DichVuVatTuHaoPhi")));
    }

    @Test void missingExecutionCabinetCannotSilentlyDropConfiguredItems()throws Exception{
        Db db=new Db(new VatTuHaoPhiCauHinh(Stage.RESULT,false,List.of(
                new Line(8,0,"HC8","Hóa chất thử","ml","","",BigDecimal.ONE,"HOA_CHAT"))));
        db.coTuTruc=false;var nguoiThucHien=TuTrucJdbcTest.auth("ADMIN");
        var ketQua=db.giaoDichThanhVien.inTransaction(()->KetQua.success(db.khoLuuTruThanhVien.getDinhMucVatTuDichVu(nguoiThucHien,41)));
        assertTrue(ketQua.isFailure());assertFalse(db.tuTrucCacLienKet.isEmpty());
    }

    static final class Db {
        final List<String> sql=new ArrayList<>();final Map<Integer,Object> tuTrucCacLienKet=new HashMap<>();
        final String xml;boolean coTuTruc=true;
        final Connection ketNoiThanhVien=proxy(Connection.class,(p,m,a)->switch(m.getName()){
            case "setAutoCommit","commit","rollback","close"->null;
            case "prepareStatement"->statement((String)a[0]);
            default->throw new UnsupportedOperationException(m.getName());
        });
        final JdbcGiaoDichQuanLy giaoDichThanhVien=new JdbcGiaoDichQuanLy(()->ketNoiThanhVien);
        final TieuHaoDichVuRepository khoLuuTruThanhVien=new TieuHaoDichVuRepository(new JdbcConnectionProvider(giaoDichThanhVien),giaoDichThanhVien,
                TuTrucJdbcTest.authorization(),proxy(IKiemToanWriteRepository.class,(p,m,a)->{fail("Reading a definition must not write an audit event");return null;}));
        Db(VatTuHaoPhiCauHinh definition)throws Exception{
            var props=new Properties();props.setProperty("consumedMaterialsDefinition",definition.chuyenCauHinhSangChuoi());
            try(var bytes=new ByteArrayOutputStream()){props.storeToXML(bytes,"Cấu hình dịch vụ",StandardCharsets.UTF_8);xml=bytes.toString(StandardCharsets.UTF_8);}
        }
        PreparedStatement statement(String query){
            sql.add(query);Map<Integer,Object> cacLienKet=new HashMap<>();
            return proxy(PreparedStatement.class,(p,m,a)->{
                if(m.getName().startsWith("set")){cacLienKet.put((Integer)a[0],a[1]);return null;}
                if(m.getName().equals("close"))return null;
                assertEquals("executeQuery",m.getName());
                if(query.startsWith("SELECT o.maDichVu"))return rows(List.of(List.of(1,35)));
                if(query.startsWith("SELECT c.giaTriXml")){assertEquals(Map.of(1,1),cacLienKet);return rows(List.of(List.of(xml,12L)));}
                if(query.startsWith("SELECT TOP 1 k.id")){
                    tuTrucCacLienKet.putAll(cacLienKet);
                    assertTrue(query.contains("k.isDeleted=0"));assertTrue(query.contains("k.loaiKho LIKE 'TU[_]TRUC%'"));
                    return rows(coTuTruc?List.of(List.of(7)):List.of());
                }
                throw new AssertionError("Unexpected query: "+query);
            });
        }
        ResultSet rows(List<List<Object>> values){
            int[] conTro={-1};return proxy(ResultSet.class,(p,m,a)->{
                if(m.getName().equals("next"))return ++conTro[0]<values.size();
                if(m.getName().equals("close"))return null;
                Object giaTri=values.get(conTro[0]).get((Integer)a[0]-1);
                return switch(m.getName()){
                    case "getInt"->((Number)giaTri).intValue();case "getLong"->((Number)giaTri).longValue();case "getString"->giaTri.toString();
                    default->throw new UnsupportedOperationException(m.getName());
                };
            });
        }
    }
}
