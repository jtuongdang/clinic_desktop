package vn.clinicmanagement.infrastructure.persistence.identity;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import java.lang.reflect.Proxy;
import java.sql.*;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class NhanSuChamCongJdbcTest {
    @Test void checksOutThePreviousNightShiftAndUsesItsWorkDate() throws Exception {
        LocalDate day=LocalDate.of(2026,12,16);
        List<Map<Integer,Object>> cacCapNhat=new ArrayList<>();
        Connection c=connection((sql,params)->{
            if(sql.startsWith("SELECT TOP 1 llv.id")) {
                assertTrue(sql.contains("llv.ngayLamViec = ? AND ct.gioKetThuc < ct.gioBatDau"));
                assertTrue(sql.contains("cc.thoiGianCheckOut IS NULL"));
                assertEquals(java.sql.Date.valueOf(day),params.get(5));assertEquals(1,params.get(4));
                return Map.of("id",7,"ngayLamViec",java.sql.Date.valueOf(day),"gioBatDau",Time.valueOf("22:00:00"),"gioKetThuc",Time.valueOf("06:00:00"));
            }
            if(sql.startsWith("SELECT TOP 1 id, thoiGianCheckIn")) return Map.of("id",17,"thoiGianCheckIn",Timestamp.valueOf(day.atTime(22,15)),"trangThai","DI_MUON");
            fail("Unexpected SQL: "+sql);return Map.of();
        },cacCapNhat);
        var khoLuuTru=repository(c,Clock.fixed(day.plusDays(1).atTime(5,30).atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant(),ZoneId.of("Asia/Ho_Chi_Minh")));
        khoLuuTru.recordCheckInOrOut(2,1,true,2);
        assertEquals(1,cacCapNhat.size());var capNhat=cacCapNhat.get(0);
        assertEquals(new BigDecimal("7.25"),capNhat.get(2));assertEquals(new BigDecimal("0.50"),capNhat.get(3));assertEquals("DI_MUON_VE_SOM",capNhat.get(4));assertEquals(17,capNhat.get(6));
    }

    @Test void adjustmentPersistsRecomputedHoursAndClearsPreviousPenalties() throws Exception {
        LocalDate day=LocalDate.of(2026,12,16);List<Map<Integer,Object>> cacCapNhat=new ArrayList<>();
        Connection c=connection((sql,params)->Map.of("ngayLamViec",java.sql.Date.valueOf(day),"gioBatDau",Time.valueOf("07:30:00"),"gioKetThuc",Time.valueOf("17:00:00")),cacCapNhat);
        repository(c,Clock.systemUTC()).adjustAttendance(17,day.atTime(7,30),day.atTime(17,0),"DI_MUON",1);
        var capNhat=cacCapNhat.get(0);assertEquals(new BigDecimal("9.50"),capNhat.get(3));assertEquals("DUNG_GIO",capNhat.get(4));assertEquals(BigDecimal.ZERO,capNhat.get(5));assertEquals(BigDecimal.ZERO,capNhat.get(6));assertEquals(17,capNhat.get(8));
    }

    @SuppressWarnings("unchecked")
    private NhanSuLichChamCongQueryRepository repository(Connection c,Clock clock) throws Exception {
        var giaoDich=new JdbcGiaoDichQuanLy();var truong=JdbcGiaoDichQuanLy.class.getDeclaredField("hienTaiKetNoi");truong.setAccessible(true);
        ((ThreadLocal<Connection>)truong.get(giaoDich)).set(c);
        return new NhanSuLichChamCongQueryRepository(new JdbcConnectionProvider(giaoDich),clock);
    }
    private interface Read { Map<String,Object> run(String sql,Map<Integer,Object> params); }
    private Connection connection(Read read,List<Map<Integer,Object>> updates) {
        return (Connection)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{Connection.class},(p,m,a)->{
            if(m.getName().equals("prepareStatement"))return statement((String)a[0],read,updates);
            if(m.getName().equals("close"))return null;
            throw new UnsupportedOperationException(m.getName());
        });
    }
    private PreparedStatement statement(String sql,Read read,List<Map<Integer,Object>> updates) {
        Map<Integer,Object> params=new HashMap<>();
        return (PreparedStatement)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{PreparedStatement.class},(p,m,a)->{
            if(m.getName().startsWith("set")){params.put((Integer)a[0],a[1]);return null;}
            if(m.getName().equals("executeQuery"))return result(read.run(sql,params));
            if(m.getName().equals("executeUpdate")){updates.add(new HashMap<>(params));return 1;}
            if(m.getName().equals("close"))return null;
            throw new UnsupportedOperationException(m.getName());
        });
    }
    private ResultSet result(Map<String,Object> row) {
        boolean[] daDung={false};
        return (ResultSet)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{ResultSet.class},(p,m,a)->{
            if(m.getName().equals("next")){if(daDung[0])return false;daDung[0]=true;return !row.isEmpty();}
            if(m.getName().startsWith("get"))return row.get(String.valueOf(a[0]));
            if(m.getName().equals("close"))return null;
            throw new UnsupportedOperationException(m.getName());
        });
    }
}
