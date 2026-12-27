package vn.clinicmanagement.infrastructure.persistence.baocao;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.*;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class PhieuBaoCaoRepositoryTest {
    @Test void everyQueryIsReadOnlyScopedAndUsesTheRealTicketDate(){
        for(Loai loai:Loai.values()){String sql=PhieuBaoCaoRepository.sql(loai,true);assertTrue(sql.startsWith("SELECT "));assertTrue(sql.contains("t.isDeleted=0"));assertTrue(sql.contains("maCoSo=?"));assertTrue(sql.contains("maKhoa=?"));assertTrue(sql.contains(">=?"));assertTrue(sql.contains("<?"));assertFalse(sql.contains("DELETE "));assertFalse(sql.contains("INSERT "));assertFalse(sql.contains("UPDATE "));}
        assertTrue(PhieuBaoCaoRepository.sql(Loai.LICH_HEN,false).contains("thoiGianBatDau"));assertFalse(PhieuBaoCaoRepository.sql(Loai.LICH_HEN,false).contains("ngayHen"));assertFalse(PhieuBaoCaoRepository.sql(Loai.DON_THUOC,false).contains("ChiTietDonThuoc"));
    }
    @Test void bindsRangeFacilityDepartmentAndPreservesDistinctDocumentIdentities(){
        AtomicInteger cacTruyVan=new AtomicInteger(),daDong=new AtomicInteger();List<Map<Integer,Object>> cacThamSo=new ArrayList<>();
        Connection ketNoi=proxy(Connection.class,(p,m,args)->{
            if(m.getName().equals("close")){daDong.incrementAndGet();return null;}
            if(m.getName().equals("prepareStatement")){int truyVan=cacTruyVan.incrementAndGet();Map<Integer,Object> gioiHan=new HashMap<>();cacThamSo.add(gioiHan);AtomicInteger conTro=new AtomicInteger();
                ResultSet cacDong=proxy(ResultSet.class,(rp,rm,ra)->switch(rm.getName()){
                    case "next"->conTro.incrementAndGet()==1;case "close"->null;case "getInt"->1;
                    case "getTimestamp"->Timestamp.valueOf(LocalDateTime.of(2026,11,20,9,truyVan));
                    case "getBigDecimal"->new BigDecimal("120000");
                    case "getString"->switch(ra[0].toString()){case "status"->"HOAN_THANH";case "extra2"->"true";case "patientName"->"Bệnh nhân kiểm thử";default->"TEST";};
                    default->throw new UnsupportedOperationException(rm.getName());});
                return proxy(PreparedStatement.class,(sp,sm,sa)->{if(sm.getName().startsWith("set")&&sa.length==2){gioiHan.put((Integer)sa[0],sa[1]);return null;}return switch(sm.getName()){case "executeQuery"->cacDong;case "close","setQueryTimeout"->null;default->throw new UnsupportedOperationException(sm.getName());};});
            }throw new UnsupportedOperationException(m.getName());});
        var tu=LocalDateTime.of(2026,11,20,0,0);var to=tu.plusDays(1);var ketQua=new PhieuBaoCaoRepository(()->ketNoi).loadDuLieuBaoCao(new TruyVan(tu,to,7,11));
        int soLuongMongDoi=Loai.values().length;
        assertEquals(soLuongMongDoi,cacTruyVan.get());assertEquals(1,daDong.get());assertEquals(soLuongMongDoi,ketQua.size());assertEquals(soLuongMongDoi,ketQua.stream().map(Phieu::key).distinct().count());
        for(Map<Integer,Object> gioiHan:cacThamSo){assertEquals(Timestamp.valueOf(tu),gioiHan.get(1));assertEquals(Timestamp.valueOf(to),gioiHan.get(2));assertEquals(7,gioiHan.get(3));assertEquals(11,gioiHan.get(4));}
        assertEquals("Đã khóa",ketQua.stream().filter(r->r.loai()==Loai.KHAM_BENH).findFirst().orElseThrow().chiTiet().get("Đã khóa bệnh án"));
        var daChon=new PhieuBaoCaoRepository(()->ketNoi).loadDuLieuBaoCao(new TruyVan(tu,to,7,11),Loai.DON_THUOC);
        assertEquals(soLuongMongDoi+1,cacTruyVan.get());assertEquals(2,daDong.get());assertEquals(1,daChon.size());assertEquals(Loai.DON_THUOC,daChon.get(0).loai());
    }
    @SuppressWarnings("unchecked") static <T>T proxy(Class<T> type,java.lang.reflect.InvocationHandler handler){return (T)Proxy.newProxyInstance(type.getClassLoader(),new Class[]{type},handler);}
}
