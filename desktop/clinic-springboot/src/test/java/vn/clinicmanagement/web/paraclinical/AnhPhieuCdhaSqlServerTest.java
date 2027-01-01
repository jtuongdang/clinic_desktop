package vn.clinicmanagement.web.paraclinical;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.web.multipart.MultipartFile;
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
class AnhPhieuCdhaSqlServerTest {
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
        var quyen=(IKiemTraPhamViGhiCanLamSang)Proxy.newProxyInstance(AnhPhieuCdhaSqlServerTest.class.getClassLoader(),new Class<?>[]{IKiemTraPhamViGhiCanLamSang.class},(p,m,a)->duocGhi);
        return new HisParaclinicalController(null,null,null,quyen);
    }
    private static void canDatabaseTam() {
        if (!System.getenv().getOrDefault("DB_URL","").matches("jdbc:sqlserver://127\\.0\\.0\\.1:[0-9]+;databaseName=clinic_qa_schema_[a-z0-9_]+;.*")
                || System.getenv().containsKey("DB_CONNECTION_STRING")) throw new IllegalStateException("Cần database QA riêng.");
    }
    private static int taoPhieu() throws Exception {
        canDatabaseTam();
        int benhNhan=chay("INSERT dbo.BenhNhan(maBenhNhanFormat,ho,ten,ngaySinh) VALUES(LEFT(NEWID(),20),N'Lê',N'An','1990-01-01')");
        int luot=chay("INSERT dbo.LuotKham(maBenhNhan,maCoSo,maKhoa) VALUES("+benhNhan+",1,1)");
        return chay("INSERT dbo.ChiDinhDichVu(maLuotKham,maDichVu,maBacSiChiDinh,trangThai) SELECT "+luot+",MIN(id),2,'DANG_THUC_HIEN' FROM dbo.DanhMucDichVu");
    }
    private static HttpServletRequest phien(int coSo) {
        var nguoi=new HisSessionPrincipal(2,"qa","QA",1,"TECHNICIAN","QA",coSo,"QA",1,"QA",UUID.randomUUID().toString(),Long.MAX_VALUE);
        return (HttpServletRequest)Proxy.newProxyInstance(AnhPhieuCdhaSqlServerTest.class.getClassLoader(),new Class<?>[]{HttpServletRequest.class},
                (p,m,a)->m.getName().equals("getAttribute")&&HisAuthFilter.ATTR_PRINCIPAL.equals(a[0])?nguoi:null);
    }
    private static MultipartFile phim(String ten,String noiDung) {
        return (MultipartFile)Proxy.newProxyInstance(AnhPhieuCdhaSqlServerTest.class.getClassLoader(),new Class<?>[]{MultipartFile.class},(p,m,a)->switch(m.getName()) {
            case "getOriginalFilename"->ten; case "isEmpty"->noiDung.isEmpty(); case "getInputStream"->new java.io.ByteArrayInputStream(noiDung.getBytes()); default->null; });
    }
    private List<Path> tepCua(int phieu) throws Exception {
        Files.createDirectories(THU_MUC);
        try (var ds=Files.list(THU_MUC)) { var kq=ds.filter(p->p.getFileName().toString().startsWith("order_"+phieu+"_")).toList();tep.addAll(kq);return kq; }
    }
    @Test void taiLenVaXoaCanQuyenVaPhieuConMo() throws Exception {
        int phieu=taoPhieu();var req=phien(1);var hai=new MultipartFile[]{phim("phim.png","mot"),phim("phim.png","hai"),phim("rong.png","")};
        assertEquals("AUTH_ACCESS_DENIED",maLoi(()->api(false).uploadImagingFiles(req,phieu,hai)));
        assertEquals("ORDER_NOT_FOUND",maLoi(()->api(true).uploadImagingFiles(phien(99),phieu,hai)));
        assertEquals("NO_FILES",maLoi(()->api(true).uploadImagingFiles(req,phieu,new MultipartFile[]{phim("rong.png","")})));
        assertNull(anh(phieu));assertEquals(List.of(),tepCua(phieu),"bị từ chối thì không ghi tệp nào");

        api(true).uploadImagingFiles(req,phieu,hai);
        var luu=anh(phieu).split(";");assertEquals(2,luu.length);assertEquals(2,tepCua(phieu).size(),"hai tệp trùng tên không đè nhau");
        String dau=Path.of(luu[0]).getFileName().toString();
        assertEquals("AUTH_ACCESS_DENIED",maLoi(()->api(false).deleteImagingFile(req,phieu,dau)));
        assertEquals("ORDER_NOT_FOUND",maLoi(()->api(true).deleteImagingFile(phien(99),phieu,dau)));
        api(true).deleteImagingFile(req,phieu,dau);assertEquals(luu[1],anh(phieu));

        for (String dong:new String[]{"DA_CO_KET_QUA","DA_DUYET_KET_QUA","DA_HUY"}) {
            chay("UPDATE dbo.ChiDinhDichVu SET trangThai='"+dong+"' WHERE id="+phieu);
            assertEquals("ORDER_CLOSED",maLoi(()->api(true).uploadImagingFiles(req,phieu,hai)),dong);
            assertEquals("ORDER_CLOSED",maLoi(()->api(true).deleteImagingFile(req,phieu,Path.of(luu[1]).getFileName().toString())),dong);
        }
        assertEquals(luu[1],anh(phieu));assertEquals(2,tepCua(phieu).size());
    }
    @Test void thayAnhAiCuKiemTraQuyenVaTrangThaiPhieu() throws Exception {
        int phieu=taoPhieu();
        String goc="uploads/cdha/order_"+phieu+"_1767200000000_bn_ai_truoc.png";
        chay("UPDATE dbo.ChiDinhDichVu SET danhSachHinhAnhUrl='"+goc+";uploads/cdha/order_"+phieu+"_ai_composite.png' WHERE id="+phieu);
        tao("order_"+phieu+"_EX-1_composite.png");tao("order_"+phieu+"_EX-2_det.png");tao("order_"+phieu+"_EX-3_raw.png");
        tep.add(THU_MUC.resolve("order_"+phieu+"_ai_EX-1.png"));tep.add(THU_MUC.resolve("order_"+phieu+"_ai_EX-2.png"));
        var req=phien(1);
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
