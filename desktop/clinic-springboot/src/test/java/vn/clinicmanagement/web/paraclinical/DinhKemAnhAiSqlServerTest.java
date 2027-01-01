package vn.clinicmanagement.web.paraclinical;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.web.common.ApiException;
import vn.clinicmanagement.web.security.*;
import java.lang.reflect.Proxy;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Chỉ chạy trên database tạm clinic_qa_schema_* đã nạp scripts/clinic_database_full.sql. */
@EnabledIfSystemProperty(named="clinic.qa.schema.enabled",matches="true")
class DinhKemAnhAiSqlServerTest {
    private static final Path THU_MUC=Path.of(System.getProperty("user.dir"),"uploads","cdha");
    private final List<Path> tep=new ArrayList<>();
    private static int chay(String sql) throws Exception {
        try (var c=SqlConnection.getConnection();var q=c.createStatement();var rs=q.executeQuery("SET NOCOUNT ON; "+sql+"; SELECT CAST(SCOPE_IDENTITY() AS int)")) { rs.next();return rs.getInt(1); }
    }
    private static String anh(int id) throws Exception {
        try (var c=SqlConnection.getConnection();var q=c.createStatement();var rs=q.executeQuery("SELECT danhSachHinhAnhUrl FROM dbo.ChiDinhDichVu WHERE id="+id)) { rs.next();return rs.getString(1); }
    }
    private void tao(String ten) throws Exception { Path p=THU_MUC.resolve("ai").resolve(ten);Files.createDirectories(p.getParent());Files.writeString(p,ten);tep.add(p); }
    private static String maLoi(org.junit.jupiter.api.function.Executable viec) { return assertThrows(ApiException.class,viec).code(); }
    @AfterEach void don() throws Exception { for (Path p:tep) Files.deleteIfExists(p); }
    private static HisParaclinicalController api(boolean duocGhi) {
        var quyen=(IKiemTraPhamViGhiCanLamSang)Proxy.newProxyInstance(DinhKemAnhAiSqlServerTest.class.getClassLoader(),new Class<?>[]{IKiemTraPhamViGhiCanLamSang.class},(p,m,a)->duocGhi);
        return new HisParaclinicalController(null,null,null,quyen);
    }
    @Test void thayAnhAiCuKiemTraQuyenVaTrangThaiPhieu() throws Exception {
        if (!System.getenv().getOrDefault("DB_URL","").matches("jdbc:sqlserver://127\\.0\\.0\\.1:[0-9]+;databaseName=clinic_qa_schema_[a-z0-9_]+;.*")
                || System.getenv().containsKey("DB_CONNECTION_STRING")) throw new IllegalStateException("Cần database QA riêng.");
        int benhNhan=chay("INSERT dbo.BenhNhan(maBenhNhanFormat,ho,ten,ngaySinh) VALUES(LEFT(NEWID(),20),N'Lê',N'An','1990-01-01')");
        int luot=chay("INSERT dbo.LuotKham(maBenhNhan,maCoSo,maKhoa) VALUES("+benhNhan+",1,1)");
        int phieu=chay("INSERT dbo.ChiDinhDichVu(maLuotKham,maDichVu,maBacSiChiDinh,trangThai) SELECT "+luot+",MIN(id),2,'DANG_THUC_HIEN' FROM dbo.DanhMucDichVu");
        String goc="uploads/cdha/order_"+phieu+"_1767200000000_bn_ai_truoc.png";
        chay("UPDATE dbo.ChiDinhDichVu SET danhSachHinhAnhUrl='"+goc+";uploads/cdha/order_"+phieu+"_ai_composite.png' WHERE id="+phieu);
        tao("order_"+phieu+"_EX-1_composite.png");tao("order_"+phieu+"_EX-2_det.png");tao("order_"+phieu+"_EX-3_raw.png");
        tep.add(THU_MUC.resolve("order_"+phieu+"_ai_EX-1.png"));tep.add(THU_MUC.resolve("order_"+phieu+"_ai_EX-2.png"));
        var phien=new HisSessionPrincipal(2,"qa","QA",1,"TECHNICIAN","QA",1,"QA",1,"QA",UUID.randomUUID().toString(),Long.MAX_VALUE);
        var req=(HttpServletRequest)Proxy.newProxyInstance(getClass().getClassLoader(),new Class<?>[]{HttpServletRequest.class},
                (p,m,a)->m.getName().equals("getAttribute")&&HisAuthFilter.ATTR_PRINCIPAL.equals(a[0])?phien:null);
        var ma=(java.util.function.Function<String,HisParaclinicalController.AttachAiImageRequest>)HisParaclinicalController.AttachAiImageRequest::new;

        assertEquals("AUTH_ACCESS_DENIED",maLoi(()->api(false).attachImagingAiArtifact(req,phieu,ma.apply("EX-1"))));
        var ketQua=api(true).attachImagingAiArtifact(req,phieu,ma.apply("EX-1"));
        assertEquals(goc+";uploads/cdha/order_"+phieu+"_ai_EX-1.png",anh(phieu));
        assertEquals(List.of("/api/his/paraclinical/images/"+goc.substring(13),"/api/his/paraclinical/images/order_"+phieu+"_ai_EX-1.png"),ketQua.get("imageUrls"));
        api(true).attachImagingAiArtifact(req,phieu,ma.apply("EX-2"));
        assertEquals(goc+";uploads/cdha/order_"+phieu+"_ai_EX-2.png",anh(phieu));
        for (String sai:new String[]{"EX-3","khong-co","../../EX-1"}) assertEquals("AI_IMAGE_NOT_FOUND",maLoi(()->api(true).attachImagingAiArtifact(req,phieu,ma.apply(sai))),sai);
        assertEquals("AI_IMAGE_SOURCE",maLoi(()->api(true).analyzeImagingWithAi(req,phieu,new HisParaclinicalController.AnalyzeImagingAiRequest("order_"+phieu+"_ai_EX-2.png"))));
        chay("UPDATE dbo.ChiDinhDichVu SET trangThai='DA_CO_KET_QUA' WHERE id="+phieu);
        assertEquals("ORDER_CLOSED",maLoi(()->api(true).attachImagingAiArtifact(req,phieu,ma.apply("EX-1"))));
        assertTrue(anh(phieu).endsWith("_ai_EX-2.png"));
    }
}
