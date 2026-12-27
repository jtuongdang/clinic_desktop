package vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Proxy;
import java.sql.*;
import java.time.YearMonth;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class TaoKyLuongMoiJdbcTest {
    @Test @SuppressWarnings("unchecked") void creatingAnExistingMonthDoesNotRecalculateOrWriteAnything() throws Exception {
        List<String> cacTruyVan=new ArrayList<>();
        Connection c=(Connection)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{Connection.class},(p,m,a)->{
            if(m.getName().equals("prepareStatement")){
                String sql=(String)a[0];cacTruyVan.add(sql);
                boolean khoa=sql.contains("sp_getapplock");
                assertTrue(khoa || sql.contains("FROM dbo.KyLuong"));
                return statement(khoa);
            }
            throw new UnsupportedOperationException(m.getName());
        });
        var giaoDich=new JdbcGiaoDichQuanLy();var truong=JdbcGiaoDichQuanLy.class.getDeclaredField("hienTaiKetNoi");truong.setAccessible(true);((ThreadLocal<Connection>)truong.get(giaoDich)).set(c);
        var khoLuuTru=new QuanLyKyLuongRepository(new JdbcConnectionProvider(giaoDich));
        var ketQua=khoLuuTru.createKyLuong(YearMonth.of(2026,12),1);
        assertTrue(ketQua.isFailure());assertEquals("PAYROLL_PERIOD_EXISTS",ketQua.getError().orElseThrow().ma());
        assertEquals(2,cacTruyVan.size());
    }
    private PreparedStatement statement(boolean lock){
        return (PreparedStatement)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{PreparedStatement.class},(p,m,a)->{
            if(m.getName().startsWith("set")||m.getName().equals("close"))return null;
            if(m.getName().equals("executeQuery")){
                boolean[] dauTien={true};
                return Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{ResultSet.class},(rp,rm,ra)->switch(rm.getName()){
                    case "next" -> {boolean giaTri=dauTien[0];dauTien[0]=false;yield giaTri;}
                    case "getInt" -> lock ? 0 : switch(String.valueOf(ra[0])){case "id","thang"->12;case "nam"->2026;default->0;};
                    case "getBoolean" -> false;
                    case "close" -> null;
                    default -> throw new UnsupportedOperationException(rm.getName());
                });
            }
            throw new AssertionError("Unexpected write during create-existing: "+m.getName());
        });
    }
}
