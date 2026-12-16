package vn.clinicmanagement.infrastructure.persistence;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.catalog.VatTuHaoPhiCauHinh;
import vn.clinicmanagement.application.catalog.VatTuHaoPhiCauHinh.*;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.infrastructure.persistence.inventory.TieuHaoDichVuRepository;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static vn.clinicmanagement.infrastructure.persistence.DichVuCauHinhJdbcTest.proxy;

/** The shared item definition resolves stock in the execution department, not the settings user's department. */
class TieuHaoDichVuHeThongJdbcTest {
    @Test void sharedDefinitionResolvesCabinetOnlyWhenExecutingTheService()throws Exception{
        Db db=new Db(new VatTuHaoPhiCauHinh(Stage.RESULT,true,List.of(
                new Line(8,0,"HC8","Hóa chất thử","ml","","",new BigDecimal("0.125"),"HOA_CHAT"))));
        var actor=TuTrucJdbcTest.auth("ADMIN");
        var result=db.tx.inTransaction(()->KetQua.success(db.repository.getDefinition(actor,41))).valueOrThrow();
        assertEquals(1,result.size());assertEquals(8,result.get(0).itemId());assertEquals(7,result.get(0).cabinetId());
        assertEquals(new BigDecimal("0.125"),result.get(0).standardQuantity());assertEquals(BigDecimal.ONE,result.get(0).suggestedQuantity());
        assertEquals(Map.of(1,10,2,35,3,8),db.cabinetBindings);
        assertTrue(db.sql.stream().noneMatch(s->s.contains("DichVuVatTuHaoPhi")));
    }

    @Test void explicitEmptySystemDefinitionDoesNotRestoreLegacyDepartmentSettings()throws Exception{
        Db db=new Db(VatTuHaoPhiCauHinh.empty());var actor=TuTrucJdbcTest.auth("ADMIN");
        var result=db.tx.inTransaction(()->KetQua.success(db.repository.getDefinition(actor,41))).valueOrThrow();
        assertTrue(result.isEmpty());assertTrue(db.cabinetBindings.isEmpty());
        assertTrue(db.sql.stream().noneMatch(s->s.contains("DichVuVatTuHaoPhi")));
    }

    @Test void missingExecutionCabinetCannotSilentlyDropConfiguredItems()throws Exception{
        Db db=new Db(new VatTuHaoPhiCauHinh(Stage.RESULT,false,List.of(
                new Line(8,0,"HC8","Hóa chất thử","ml","","",BigDecimal.ONE,"HOA_CHAT"))));
        db.hasCabinet=false;var actor=TuTrucJdbcTest.auth("ADMIN");
        var result=db.tx.inTransaction(()->KetQua.success(db.repository.getDefinition(actor,41)));
        assertTrue(result.isFailure());assertFalse(db.cabinetBindings.isEmpty());
    }

    static final class Db {
        final List<String> sql=new ArrayList<>();final Map<Integer,Object> cabinetBindings=new HashMap<>();
        final String xml;boolean hasCabinet=true;
        final Connection connection=proxy(Connection.class,(p,m,a)->switch(m.getName()){
            case "setAutoCommit","commit","rollback","close"->null;
            case "prepareStatement"->statement((String)a[0]);
            default->throw new UnsupportedOperationException(m.getName());
        });
        final JdbcGiaoDichQuanLy tx=new JdbcGiaoDichQuanLy(()->connection);
        final TieuHaoDichVuRepository repository=new TieuHaoDichVuRepository(new JdbcConnectionProvider(tx),tx,
                TuTrucJdbcTest.authorization(),proxy(KiemToanWriteConnection.class,(p,m,a)->{fail("Reading a definition must not write an audit event");return null;}));
        Db(VatTuHaoPhiCauHinh definition)throws Exception{
            var props=new Properties();props.setProperty("consumedMaterialsDefinition",definition.encode());
            try(var bytes=new ByteArrayOutputStream()){props.storeToXML(bytes,"Cấu hình dịch vụ",StandardCharsets.UTF_8);xml=bytes.toString(StandardCharsets.UTF_8);}
        }
        PreparedStatement statement(String query){
            sql.add(query);Map<Integer,Object> bindings=new HashMap<>();
            return proxy(PreparedStatement.class,(p,m,a)->{
                if(m.getName().startsWith("set")){bindings.put((Integer)a[0],a[1]);return null;}
                if(m.getName().equals("close"))return null;
                assertEquals("executeQuery",m.getName());
                if(query.startsWith("SELECT o.maDichVu"))return rows(List.of(List.of(1,35)));
                if(query.startsWith("SELECT c.giaTriXml")){assertEquals(Map.of(1,1),bindings);return rows(List.of(List.of(xml,12L)));}
                if(query.startsWith("SELECT TOP 1 k.id")){
                    cabinetBindings.putAll(bindings);
                    assertTrue(query.contains("k.isDeleted=0"));assertTrue(query.contains("k.loaiKho LIKE 'TU[_]TRUC%'"));
                    return rows(hasCabinet?List.of(List.of(7)):List.of());
                }
                throw new AssertionError("Unexpected query: "+query);
            });
        }
        ResultSet rows(List<List<Object>> values){
            int[] cursor={-1};return proxy(ResultSet.class,(p,m,a)->{
                if(m.getName().equals("next"))return ++cursor[0]<values.size();
                if(m.getName().equals("close"))return null;
                Object value=values.get(cursor[0]).get((Integer)a[0]-1);
                return switch(m.getName()){
                    case "getInt"->((Number)value).intValue();case "getLong"->((Number)value).longValue();case "getString"->value.toString();
                    default->throw new UnsupportedOperationException(m.getName());
                };
            });
        }
    }
}
