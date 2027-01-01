package vn.clinicmanagement.web.examination;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.*;
import vn.clinicmanagement.web.security.*;
import java.lang.reflect.Proxy;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Chỉ chạy trên database tạm clinic_qa_schema_* đã nạp scripts/clinic_database_full.sql. */
@EnabledIfSystemProperty(named="clinic.qa.schema.enabled",matches="true")
class ChuyenPhongHuyTiepDonSqlServerTest {
    private static int chay(String sql) throws Exception {
        try (var c=SqlConnection.getConnection();var q=c.createStatement();var rs=q.executeQuery("SET NOCOUNT ON; "+sql+"; SELECT CAST(SCOPE_IDENTITY() AS int)")) { rs.next();return rs.getInt(1); }
    }
    private static String doc(String cot,int id) throws Exception {
        try (var c=SqlConnection.getConnection();var q=c.createStatement();var rs=q.executeQuery("SELECT "+cot+" FROM dbo.LuotKham WHERE id="+id)) { rs.next();return rs.getString(1); }
    }
    @Test void ghiChuDuocNoiThemVaTrangThaiThayDoi() throws Exception {
        if (!System.getenv().getOrDefault("DB_URL","").matches("jdbc:sqlserver://127\\.0\\.0\\.1:[0-9]+;databaseName=clinic_qa_schema_[a-z0-9_]+;.*")
                || System.getenv().containsKey("DB_CONNECTION_STRING")) throw new IllegalStateException("Cần database QA riêng.");
        int benhNhan=chay("INSERT dbo.BenhNhan(maBenhNhanFormat,ho,ten,ngaySinh) VALUES(LEFT(NEWID(),20),N'Lê',N'An','1990-01-01')");
        int id=chay("INSERT dbo.LuotKham(maBenhNhan,maCoSo,maKhoa,maPhongKham,trangThai,ghiChuTiepDon) VALUES("+benhNhan+",1,1,1,'DANG_KHAM',N'Đi xe lăn')");
        var phien=new HisSessionPrincipal(2,"qa","QA",1,"RECEPTIONIST","QA",1,"QA",1,"QA",UUID.randomUUID().toString(),Long.MAX_VALUE);
        var req=(HttpServletRequest)Proxy.newProxyInstance(getClass().getClassLoader(),new Class<?>[]{HttpServletRequest.class},
                (p,m,a)->m.getName().equals("getAttribute")&&HisAuthFilter.ATTR_PRINCIPAL.equals(a[0])?phien:null);
        var api=new HisExaminationController(null,new JdbcConnectionProvider(new JdbcGiaoDichQuanLy()),null,null,null,null,null,null,null,null,null);

        api.transferRoom(req,id,Map.of("roomId",2,"note","gần thang máy"));
        assertEquals("2",doc("maPhongKham",id));assertEquals("CHO_KHAM",doc("trangThai",id));
        assertEquals("Đi xe lăn | [Chuyển phòng → PK Nhi 2: gần thang máy]",doc("ghiChuTiepDon",id));

        api.cancelReception(req,id,Map.of("reason","x".repeat(600)));
        assertEquals("DA_HUY",doc("trangThai",id));assertEquals(500,doc("ghiChuTiepDon",id).length());assertTrue(doc("ghiChuTiepDon",id).startsWith("[Hủy tiếp đón: x"));
        assertThrows(RuntimeException.class,()->api.cancelReception(req,id,Map.of("reason","lần hai")));
    }
}
