package vn.clinicmanagement.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.web.security.*;
import java.net.URI;
import java.net.http.*;
import java.util.*;

/** Chạy API thật trên database tạm clinic_qa_schema_* đã nạp scripts/clinic_database_full.sql, không dùng database đang sử dụng. */
final class ApiTam {
    record KetQua(int ma, JsonNode noiDung) { String loi() { return noiDung.path("code").asText(); } }
    private static final ObjectMapper JSON=new ObjectMapper();
    private final ConfigurableApplicationContext app;private final HttpClient http=HttpClient.newHttpClient();

    private static ApiTam dungChung;
    /** Mọi lớp test dùng chung một API: các handler tĩnh chỉ nhận dịch vụ phân quyền một lần trong mỗi tiến trình. */
    static synchronized ApiTam dung() { if (dungChung==null) dungChung=new ApiTam();return dungChung; }

    private ApiTam() {
        if (!System.getenv().getOrDefault("DB_URL","").matches("jdbc:sqlserver://127\\.0\\.0\\.1:[0-9]+;databaseName=clinic_qa_schema_[a-z0-9_]+;.*")
                || System.getenv().containsKey("DB_CONNECTION_STRING")) throw new IllegalStateException("Cần database QA riêng.");
        app=new SpringApplicationBuilder(ClinicSpringBootApplication.class).logStartupInfo(false)
                .run("--server.port=0","--clinic.jwt.secret="+"qa".repeat(32),"--spring.main.banner-mode=off");
    }

    static int chay(String sql) {
        try (var c=SqlConnection.getConnection();var q=c.createStatement();var rs=q.executeQuery("SET NOCOUNT ON; "+sql+"; SELECT CAST(SCOPE_IDENTITY() AS int)")) { rs.next();return rs.getInt(1); }
        catch (java.sql.SQLException ex) { throw new IllegalStateException(sql,ex); }
    }
    static String doc(String sql) {
        try (var c=SqlConnection.getConnection();var q=c.createStatement();var rs=q.executeQuery(sql)) { return rs.next()?rs.getString(1):null; }
        catch (java.sql.SQLException ex) { throw new IllegalStateException(sql,ex); }
    }
    /** Nhân viên mới với đúng một vai trò, làm việc ở khoa 1 của cơ sở 1. */
    static int nhanVien(String vaiTro) {
        int id=chay("INSERT dbo.NhanVien(maNhanVien,ho,ten,username,passwordHash,hoatDong) VALUES(LEFT(NEWID(),18),N'QA',N'"+vaiTro+"',LEFT(NEWID(),18),'x',1)");
        chay("INSERT dbo.NhanVienVaiTro(maNhanVien,maVaiTro) SELECT "+id+",id FROM dbo.VaiTro WHERE tenVaiTro='"+vaiTro+"'");
        chay("INSERT dbo.PhanQuyenCoSo(maNhanVien,maCoSo) VALUES("+id+",1)");
        chay("INSERT dbo.NhanVienKhoa(maNhanVien,maKhoa) VALUES("+id+",1)");
        return id;
    }
    static int benhNhan() { 
        int id=chay("INSERT dbo.BenhNhan(maBenhNhanFormat,ho,ten,ngaySinh) VALUES(LEFT(NEWID(),20),N'Lê',N'An','1990-01-01')");
        chay("INSERT dbo.BenhNhanCoSo(maBenhNhan,maCoSo) VALUES("+id+",1)");return id;
    }
    static int luotKham(int benhNhan,String cot,String giaTri) {
        return chay("INSERT dbo.LuotKham(maBenhNhan,maCoSo,maKhoa,maPhongKham"+(cot.isEmpty()?"":","+cot)+") VALUES("+benhNhan+",1,1,1"+(giaTri.isEmpty()?"":","+giaTri)+")");
    }
    KetQua goi(int nhanVien,String phuongThuc,String duongDan,Object noiDung) {
        String vaiTro=doc("SELECT v.tenVaiTro FROM dbo.NhanVienVaiTro n JOIN dbo.VaiTro v ON v.id=n.maVaiTro WHERE n.maNhanVien="+nhanVien);
        int maVaiTro=Integer.parseInt(doc("SELECT maVaiTro FROM dbo.NhanVienVaiTro WHERE maNhanVien="+nhanVien));
        int maKhoa=Integer.parseInt(doc("SELECT MIN(maKhoa) FROM dbo.NhanVienKhoa WHERE isDeleted=0 AND maNhanVien="+nhanVien));
        String the=app.getBean(HisJwtService.class).issue(new HisSessionPrincipal(nhanVien,"qa","QA",maVaiTro,vaiTro,vaiTro,1,"QA",maKhoa,"QA",
                UUID.randomUUID().toString(),System.currentTimeMillis()/1000+600));
        try {
            var than=noiDung==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(noiDung));
            var yeuCau=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+app.getEnvironment().getProperty("local.server.port")+"/api/his"+duongDan))
                    .header("Authorization","Bearer "+the).header("Content-Type","application/json").method(phuongThuc,than).build();
            var tra=http.send(yeuCau,HttpResponse.BodyHandlers.ofString());
            return new KetQua(tra.statusCode(),JSON.readTree(tra.body().isBlank()?"{}":tra.body()));
        } catch (Exception ex) { throw new IllegalStateException(ex); }
    }
}
