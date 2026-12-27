package vn.clinicmanagement.desktop.modules.auth;

import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.ChiDinhDichVuRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.KiemTraPhamViGhiCanLamSang;
import vn.clinicmanagement.infrastructure.persistence.dichvu.xetnghiem.XetNghiemRepository;
import vn.clinicmanagement.infrastructure.persistence.dicu.CoSoDuLieuDiCuChay;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.khambenh.LuotKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.khambenh.hangdoi.KhamBenhHangDoiRepository;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;

import vn.clinicmanagement.application.billing.create.HoaDonMatHangDauVao;

import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository;
import vn.clinicmanagement.application.reports.print.BaoCaoPhieuTaiChinhDichVu;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.auth.authenticate.*;
import vn.clinicmanagement.application.auth.complete.*;
import vn.clinicmanagement.application.billing.create.*;
import vn.clinicmanagement.application.billing.record.*;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.*;
import vn.clinicmanagement.application.cls.record.*;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.examination.start.*;
import vn.clinicmanagement.application.examination.update.*;
import vn.clinicmanagement.application.reception.register.*;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.reception.TiepDonCompositionRoot;
import vn.clinicmanagement.domain.common.enums.*;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.HoaDonRepository;
import vn.clinicmanagement.infrastructure.persistence.tutruc.TuTrucRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.VatTuHoaChatCauHinhRepository;
import vn.clinicmanagement.infrastructure.persistence.baocao.PhieuBaoCaoRepository;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.math.BigDecimal;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** Opt-in acceptance test. Live configuration is read only; every write goes to a NEW QA database. */
@EnabledIfSystemProperty(named="clinic.qa.users.sql", matches="true")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class NguoiDungPhanQuyenSqlServerTest {
    private static final String QA_MAT_KHAU = "QA-only-user-access-20261216!";
    private static final Path GOC = Path.of(System.getProperty("user.dir")).getFileName().toString().equals("clinic-desktop")
            ? Path.of("..").toAbsolutePath().normalize() : Path.of(".").toAbsolutePath().normalize();
    private static final Path BAO_CAO_THANH_VIEN = GOC.resolve("reports/user-access-qa-2026-12-16");
    private static final String NHAN="QA-ACCESS-"+System.currentTimeMillis();
    private static final List<User> CAC_NGUOI_DUNG=List.of(new User(1,"admin",1,"ADMIN",1),new User(2,"tiennv",2,"DOCTOR",1),
            new User(3,"mailt",2,"DOCTOR",3),new User(4,"ductm",2,"DOCTOR",2),new User(5,"hapt",3,"RECEPTIONIST",1),
            new User(6,"baonq",4,"PHARMACIST",5),new User(7,"lanvn",5,"CASHIER",1),new User(8,"huyhg",6,"LAB_TECH",4),
            new User(9,"jtuong",1,"ADMIN",1));
    private record User(int id,String username,int roleId,String role,int department){}
    private static final Map<String,DaXacThucNguoiDung> DA_XAC_THUC=new LinkedHashMap<>();
    private static final Map<String,PhanQuyenNguCanh> CAC_NGUOI_THUC_HIEN=new LinkedHashMap<>();
    private static final Map<UUID,ITraCuuPhienHoatDong.ActiveSession> CAC_PHIEN=new HashMap<>();
    private static final Map<Integer,Integer> CAC_TU_TRUC=new HashMap<>(), CAC_LO=new HashMap<>(), CAC_PHONG=new HashMap<>(), CAC_LUOT_KHAM=new HashMap<>();
    private static final List<String> BANG_CHUNG=new ArrayList<>();
    private static final JdbcGiaoDichQuanLy GIAO_DICH=new JdbcGiaoDichQuanLy();
    private static final JdbcConnectionProvider NGUON_KET_NOI=new JdbcConnectionProvider(GIAO_DICH);
    private static final NhanVienRepository CAC_NHAN_VIEN=new NhanVienRepository(NGUON_KET_NOI);
    private static final HeThongRepository HE_THONG_THANH_VIEN=new HeThongRepository(NGUON_KET_NOI);
    private static final KiemToanWriteRepository KIEM_TOAN=new KiemToanWriteRepository(NGUON_KET_NOI,SqlConnection::getConnection);
    private static final ITraCuuPhienHoatDong CONG_PHIEN=id->Optional.ofNullable(CAC_PHIEN.get(id));
    private static final PhanQuyenDichVu TRUY_CAP=new PhanQuyenDichVu(CONG_PHIEN,CAC_NHAN_VIEN,HE_THONG_THANH_VIEN);
    private static final TuTrucRepository TU_TRUC_THANH_VIEN=new TuTrucRepository(NGUON_KET_NOI,GIAO_DICH,KIEM_TOAN,TRUY_CAP);
    private static int phanTuThanhVien, benNgoaiCoSo, benNgoaiKhoaThanhVien, benNgoaiLuotKham, benNgoaiPhieu;
    private static String csdlKiemThu;

    @BeforeAll static void prepare() throws Exception {
        Files.createDirectories(BAO_CAO_THANH_VIEN);
        Properties props=new Properties();
        try(var dauVao=Files.newInputStream(GOC.resolve("db.properties"))){props.load(dauVao);}
        csdlKiemThu="clinic_qa_users_20261216_"+System.currentTimeMillis();
        assertTrue(csdlKiemThu.matches("clinic_qa_users_[a-z0-9_]+"));
        String nguon;
        try(var c=SqlConnection.getConnection()){
            nguon=c.getCatalog();
            assertEquals("clinicDb",nguon,"Only clone the reviewed nonsecret organization configuration");
            assertEquals(9,number(c,"SELECT COUNT(*) FROM NhanVien WHERE isDeleted=0 AND hoatDong=1"));
            execute(c,"CREATE DATABASE ["+csdlKiemThu+"]");
        }
        String url=System.getenv().getOrDefault("DB_URL",props.getProperty("db.url"));
        assertTrue(url.toLowerCase(Locale.ROOT).contains("databasename="));
        url=url.replaceAll("(?i)databaseName=[^;]+","databaseName="+csdlKiemThu);
        assertFalse(System.getenv().containsKey("DB_CONNECTION_STRING"),"Do not override QA isolation");
        SqlConnection.configure(url,System.getenv().getOrDefault("DB_USERNAME",props.getProperty("db.username")),
                System.getenv().getOrDefault("DB_PASSWORD",props.getProperty("db.password")));
        try(var c=SqlConnection.getConnection()){assertEquals(csdlKiemThu,c.getCatalog());}
        if (!CoSoDuLieuDiCuChay.runMigrations()) {
            try(var c=SqlConnection.getConnection()){
                assertEquals(csdlKiemThu,c.getCatalog());c.setAutoCommit(false);
                try(var dauVao=NguoiDungPhanQuyenSqlServerTest.class.getResourceAsStream("/migrations/V50__Admin_All_Operational_Functions_And_Departments.sql")){
                    try{execute(c,new String(dauVao.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));}finally{c.rollback();}
                }
            }
            fail("Fresh QA schema migrations failed");
        }
        try(var c=SqlConnection.getConnection()){
            assertEquals(csdlKiemThu,c.getCatalog());c.setAutoCommit(false);
            cloneParent(c,nguon,"CoSo","tenCoSo,hoatDong,isDeleted");
            cloneParent(c,nguon,"Khoa","maCoSo,tenKhoa,hoatDong,isDeleted");
            cloneParent(c,nguon,"ChucVu","tenChucVu,isDeleted");
            cloneParent(c,nguon,"VaiTro","tenVaiTro,isDeleted");
            cloneParent(c,nguon,"NhanVien","maNhanVien,ho,ten,username,maChucVu,hoatDong,isDeleted");
            // Password hashes, patient records, payroll and documents from the real database are NEVER copied.
            String maBam=qaHash();
            execute(c,"UPDATE NhanVien SET passwordHash=?,dangNhapCuoi=NULL",maBam);
            for(String bang:List.of("NhanVienVaiTro","NhanVienKhoa","PhanQuyenCoSo","MaTranPhanQuyen"))execute(c,"DELETE FROM "+bang);
            cloneLinks(c,nguon,"NhanVienVaiTro","maNhanVien,maVaiTro,isDeleted");
            cloneLinks(c,nguon,"NhanVienKhoa","maNhanVien,maKhoa,isDeleted");
            cloneLinks(c,nguon,"PhanQuyenCoSo","maNhanVien,maCoSo,isDeleted");
            cloneLinks(c,nguon,"MaTranPhanQuyen","maVaiTro,phanHe,hanhDong,phamViDuLieu,duocPhep,isDeleted");
            try(var diCu=NguoiDungPhanQuyenSqlServerTest.class.getResourceAsStream("/migrations/V49__Grant_Director_Departments_In_Assigned_Facilities.sql")){
                assertNotNull(diCu);execute(c,new String(diCu.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));
            }
            try(var diCu=NguoiDungPhanQuyenSqlServerTest.class.getResourceAsStream("/migrations/V50__Admin_All_Operational_Functions_And_Departments.sql")){
                assertNotNull(diCu);execute(c,new String(diCu.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));
            }
            phanTuThanhVien=insert(c,"INSERT Item(maItem,tenItem,loaiItem,donViCoBan) OUTPUT inserted.id VALUES(?,N'Vật tư kiểm thử phân quyền','VAT_TU',N'Cái')",NHAN);
            for(int dept=1;dept<=5;dept++){
                int phong=insert(c,"INSERT PhongKham(maKhoa,tenPhong) OUTPUT inserted.id VALUES(?,?)",dept,NHAN+"-Phong-"+dept);CAC_PHONG.put(dept,phong);
                int tuTruc=insert(c,"INSERT Kho(maCoSo,tenKho,loaiKho,trangThai) OUTPUT inserted.id VALUES(1,?,'TU_TRUC','HOAT_DONG')",NHAN+"-Tu-"+dept);CAC_TU_TRUC.put(dept,tuTruc);
                execute(c,"INSERT TuTrucKhoKhoa(maCoSo,maKhoa,maKho) VALUES(1,?,?)",dept,tuTruc);
                CAC_LO.put(dept,insert(c,"INSERT TonKho(maKho,maItem,soLo,hanSuDung,soLuongTon,giaNhap,giaBan) OUTPUT inserted.id VALUES(?,?,?,'2030-01-01',100,500,1000)",tuTruc,phanTuThanhVien,NHAN));
                int bacSi=dept==2?4:dept==3?3:2;
                int luotKham=newVisit(c,1,dept,phong,bacSi,"CHO_KHAM");CAC_LUOT_KHAM.put(dept,luotKham);
                int hoaDon=insert(c,"INSERT HoaDon(soHoaDon,maLuotKham,maBenhNhan,maCoSo,tongTien,soTienBenhNhanChiTra,daThanhToan) OUTPUT inserted.id SELECT ?,id,maBenhNhan,maCoSo,1000,1000,1000 FROM LuotKham WHERE id=?",NHAN+"-HD-"+dept,luotKham);
                execute(c,"INSERT PhieuThu(maHoaDon,soTien,phuongThuc,ngayThu,nguoiThu,createdBy) VALUES(?,1000,'TIEN_MAT',GETDATE(),7,7)",hoaDon);
            }
            benNgoaiCoSo=insert(c,"INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES(N'Cơ sở ngoài phạm vi QA')");
            benNgoaiKhoaThanhVien=insert(c,"INSERT Khoa(maCoSo,tenKhoa) OUTPUT inserted.id VALUES(?,N'Khoa ngoài phạm vi QA')",benNgoaiCoSo);
            int benNgoaiPhong=insert(c,"INSERT PhongKham(maKhoa,tenPhong) OUTPUT inserted.id VALUES(?,N'Phòng ngoài phạm vi QA')",benNgoaiKhoaThanhVien);
            benNgoaiLuotKham=newVisit(c,benNgoaiCoSo,benNgoaiKhoaThanhVien,benNgoaiPhong,2,"CHO_KHAM");
            int benNgoaiHoaDon=insert(c,"INSERT HoaDon(soHoaDon,maLuotKham,maBenhNhan,maCoSo) OUTPUT inserted.id SELECT ?,id,maBenhNhan,maCoSo FROM LuotKham WHERE id=?",NHAN+"-EXTERNAL",benNgoaiLuotKham);
            benNgoaiPhieu=insert(c,"INSERT PhieuThu(maHoaDon,soTien,nguoiThu) OUTPUT inserted.id VALUES(?,1000,7)",benNgoaiHoaDon);
            c.commit();
        }
        Files.writeString(BAO_CAO_THANH_VIEN.resolve("database.txt"),csdlKiemThu+"\nNo live patient data or live passwords copied.\n");
    }

    @TestFactory @Order(1) Stream<DynamicTest> loginEachUser(){return CAC_NGUOI_DUNG.stream().map(user->DynamicTest.dynamicTest("login-"+user.username,()->{
        var xacThuc=XacThucCompositionRoot.createHandler();
        var sai=xacThuc.handle(new AuthenticateNguoiDungCommand(user.username,"wrong-QA-password".toCharArray()));
        assertFalse(sai.isSuccess(),"Reject wrong password");
        var ketQua2=xacThuc.handle(new AuthenticateNguoiDungCommand(user.username,QA_MAT_KHAU.toCharArray()));
        assertTrue(ketQua2.isSuccess(),ketQua2.getError().map(Object::toString).orElse("success"));var authenticated=ketQua2.valueOrThrow();
        assertEquals(user.id,authenticated.idNguoiDung());assertEquals(1,authenticated.cacVaiTro().size());
        assertEquals(user.role,authenticated.cacVaiTro().get(0).ma());
        assertEquals(user.role.equals("ADMIN")?5:1,authenticated.cacPhamViLamViec().size());
        DA_XAC_THUC.put(user.username,authenticated);
        var daChon=DangNhapBieuMau.chooseWorkScope(authenticated.cacPhamViLamViec(),choices->{fail("One assigned facility must not prompt for department");return null;});
        assertNotNull(daChon);assertEquals(1,daChon.idCoSo());
        var completed=XacThucCompositionRoot.createCompleteLoginSessionHandler().handle(new CompleteDangNhapPhienCommand(authenticated,authenticated.cacVaiTro().get(0),daChon));
        assertTrue(completed.isSuccess(),completed.toString());var daXong=completed.valueOrThrow();
        var nguoiThucHien=new PhanQuyenNguCanh(user.id,user.roleId,user.role,daChon.idCoSo(),daChon.idKhoa(),daXong.maTuongQuan());
        CAC_NGUOI_THUC_HIEN.put(user.username,nguoiThucHien);CAC_PHIEN.put(nguoiThucHien.idPhien(),new ITraCuuPhienHoatDong.ActiveSession(nguoiThucHien.idPhien(),nguoiThucHien.idNhanVien(),nguoiThucHien.idVaiTro(),nguoiThucHien.maVaiTro(),nguoiThucHien.idCoSo(),nguoiThucHien.idKhoa(),true,true,true));
        assertTrue(TRUY_CAP.evaluateActiveAssignment(nguoiThucHien).duocPhep());
        try(var c=SqlConnection.getConnection()){
            assertEquals(1,number(c,"SELECT COUNT(*) FROM NhatKyHeThong WHERE correlationId=? AND hanhDong='AUTH_LOGIN_SUCCESS'",daXong.maTuongQuan().toString()));
            assertEquals(1,number(c,"SELECT COUNT(*) FROM NhanVien WHERE id=? AND dangNhapCuoi IS NOT NULL",user.id));
        }
        BANG_CHUNG.add(user.username+",LOGIN,password-invalid-denied-and-valid-audited,PASS");
    }));}

    @TestFactory @Order(2) Stream<DynamicTest> everyPermissionAndDeniedOperation(){return CAC_NGUOI_DUNG.stream().map(user->DynamicTest.dynamicTest("matrix-"+user.username,()->{
        var nguoiThucHien=CAC_NGUOI_THUC_HIEN.get(user.username);assertNotNull(nguoiThucHien);
        List<String> cacDong=new ArrayList<>();cacDong.add("module,action,expected,actual");
        var cacQuyenCap=HE_THONG_THANH_VIEN.getMaTranQuyenTheoVaiTro(user.roleId);
        Set<String> approved;
        try(var dauVao=getClass().getResourceAsStream("/qa/user-access-approved-grants-20261216.csv")){
            assertNotNull(dauVao);approved=new HashSet<>(new String(dauVao.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).lines().skip(1).toList());
        }
        var thucTeCacQuyenCap=cacQuyenCap.stream().filter(g->!g.isDeleted()&&g.isDuocPhep()).map(g->user.role+","+g.getPhanHe()+","+g.getHanhDong()).collect(java.util.stream.Collectors.toSet());
        assertEquals(approved.stream().filter(g->g.startsWith(user.role+",")).collect(java.util.stream.Collectors.toSet()),thucTeCacQuyenCap);
        var daKiemTra=GIAO_DICH.inTransaction(()->{
        for(String phanHe2:List.of("TRANG_CHU","BENH_NHAN","TIEP_DON","LICH_HEN","BENH_AN_DIEN_TU","CAN_LAM_SANG","DON_THUOC","KHO","VIEN_PHI","DANH_MUC","BAO_CAO","HE_THONG","TIEN_SU_BENH")){
            for(HanhDongQuyen hanhDong2:HanhDongQuyen.values()){
                if(hanhDong2==HanhDongQuyen.AUDIT_READ)continue; // Audit viewing has its own dedicated authorization handler.
                boolean expected=cacQuyenCap.stream().anyMatch(g->!g.isDeleted()&&g.isDuocPhep()&&phanHe2.equals(g.getPhanHe())&&hanhDong2==g.getHanhDong()&&g.getPhamViDuLieu()==PhamViDuLieu.KHOA_PHONG);
                boolean thucTe=TRUY_CAP.evaluate(new PhanQuyenYeuCau(nguoiThucHien,phanHe2,hanhDong2,1,nguoiThucHien.idKhoa())).duocPhep();
                cacDong.add(phanHe2+","+hanhDong2+","+expected+","+thucTe);assertEquals(expected,thucTe,user.username+" "+phanHe2+" "+hanhDong2);
                assertFalse(TRUY_CAP.evaluate(new PhanQuyenYeuCau(nguoiThucHien,phanHe2,hanhDong2,benNgoaiCoSo,benNgoaiKhoaThanhVien)).duocPhep());
            }
        }
            return KetQua.success(true);
        });
        assertTrue(daKiemTra.isSuccess());
        var giaMao=new PhanQuyenNguCanh(user.id,1,"ADMIN",1,nguoiThucHien.idKhoa(),nguoiThucHien.idPhien());
        if(!user.role.equals("ADMIN"))assertFalse(TRUY_CAP.evaluateActiveAssignment(giaMao).duocPhep());
        var changed=new PhanQuyenNguCanh(user.id,user.roleId,user.role,1,user.department==1?2:1,nguoiThucHien.idPhien());
        assertFalse(TRUY_CAP.evaluateActiveAssignment(changed).duocPhep());
        var hienTaiPhien=CAC_PHIEN.remove(nguoiThucHien.idPhien());
        assertFalse(TRUY_CAP.evaluateActiveAssignment(nguoiThucHien).duocPhep(),"Logged-out session denied");
        CAC_PHIEN.put(nguoiThucHien.idPhien(),hienTaiPhien);
        Files.write(BAO_CAO_THANH_VIEN.resolve(user.username+"-permissions.csv"),cacDong);
        BANG_CHUNG.add(user.username+",MATRIX,all-module-actions-and-forged-scope,PASS");
    }));}

    @Test @Order(3) void directorCanReadEveryDepartmentWithoutChoosingOne() throws Exception {
        var nguoiDung=DA_XAC_THUC.get("jtuong");assertEquals(Set.of(1,2,3,4,5),nguoiDung.cacPhamViLamViec().stream().map(DaXacThucNguoiDung.WorkScopeChoice::idKhoa).collect(java.util.stream.Collectors.toSet()));
        var nguoiThucHien=CAC_NGUOI_THUC_HIEN.get("jtuong");
        var hangDoi=new KhamBenhHangDoiRepository(NGUON_KET_NOI);
        assertEquals(Set.of(1,2,3,4,5),hangDoi.getDanhSachKhoaDuocQuyen(1,9).stream().map(k->k.getId()).collect(java.util.stream.Collectors.toSet()));
        for(int dept=1;dept<=5;dept++){int mongDoiLuotKham=CAC_LUOT_KHAM.get(dept);assertTrue(hangDoi.getHangDoiKhamBenhTheoTieuChi(1,9,"ADMIN",dept,0,LocalDate.now(),LocalDate.now()).stream().anyMatch(v->v.idLuotKham()==mongDoiLuotKham));}
        var cacBaoCao=new BaoCaoPhieuTaiChinhDichVu(new PhieuBaoCaoRepository(),TRUY_CAP::evaluate);
        var cacPhieu=cacBaoCao.xem(nguoiThucHien,LocalDateTime.now().minusDays(1),LocalDateTime.now().plusDays(1),IPhieuBaoCaoRepository.Loai.PHIEU_THU);
        assertEquals(5,cacPhieu.stream().filter(v->v.maBenhNhan().startsWith(NHAN)).count());
        for(var phieu2:cacPhieu)assertEquals(phieu2.id(),cacBaoCao.prepareInPhieu(nguoiThucHien,phieu2.loai(),phieu2.id()).phieu().id());
        assertThrows(NoSuchElementException.class,()->cacBaoCao.prepareInPhieu(nguoiThucHien,IPhieuBaoCaoRepository.Loai.PHIEU_THU,benNgoaiPhieu));
        for(int dept=1;dept<=5;dept++)assertTrue(TU_TRUC_THANH_VIEN.getDanhSachLoTonKho(nguoiThucHien,CAC_TU_TRUC.get(dept)).stream().anyMatch(l->l.idMatHang()==phanTuThanhVien));
        assertTrue(hangDoi.getHangDoiKhamBenhTheoTieuChi(benNgoaiCoSo,9,"ADMIN",benNgoaiKhoaThanhVien,0,LocalDate.now(),LocalDate.now()).isEmpty());
        BANG_CHUNG.add("jtuong,READ_ALL,clinical-finance-stock-five-departments,PASS");
    }

    @TestFactory @Order(4) Stream<DynamicTest> clinicalHeadsWriteOnlyTheirDepartment(){return CAC_NGUOI_DUNG.stream().filter(u->u.role.equals("DOCTOR")).map(user->DynamicTest.dynamicTest("clinical-scope-"+user.username,()->{
        var nguoiThucHien=CAC_NGUOI_THUC_HIEN.get(user.username);var cacDichVu=KhamBenhCompositionRoot.createProduction(CONG_PHIEN);
        assertEquals(List.of(user.department),cacDichVu.examQueue().getDanhSachKhoaDuocQuyen(1,user.id).stream().map(k->k.getId()).toList());
        int caNhan,khac;
        try(var c=SqlConnection.getConnection()){
            caNhan=newVisit(c,1,user.department,CAC_PHONG.get(user.department),user.id,"CHO_KHAM");
            int nuocNgoaiKhoa=user.department==1?2:1;
            // Same doctor ID on a foreign-department visit deliberately probes ID-based bypasses.
            khac=newVisit(c,1,nuocNgoaiKhoa,CAC_PHONG.get(nuocNgoaiKhoa),user.id,"CHO_KHAM");
        }
        assertTrue(cacDichVu.startExam().handle(new StartKhamCommand(caNhan,user.id,nguoiThucHien)).isSuccess());
        assertTrue(cacDichVu.updateEmrClinicalRecord().handle(notes(caNhan,user.id,nguoiThucHien,"QA saved "+user.username)).isSuccess());
        assertEquals("AUTHORIZATION_DENIED",cacDichVu.startExam().handle(new StartKhamCommand(khac,user.id,nguoiThucHien)).getErrorCode().orElse(""),"Do not start a foreign department visit");
        try(var c=SqlConnection.getConnection()){
            execute(c,"UPDATE LuotKham SET trangThai='DANG_KHAM' WHERE id=?",khac);
            assertEquals("AUTHORIZATION_DENIED",cacDichVu.updateEmrClinicalRecord().handle(notes(khac,user.id,nguoiThucHien,"QA forbidden")).getErrorCode().orElse(""),"Do not write a foreign department EMR");
            assertEquals(1,number(c,"SELECT COUNT(*) FROM LuotKham WHERE id=? AND quaTrinhBenhLy=?",caNhan,"QA saved "+user.username));
            assertEquals(0,number(c,"SELECT COUNT(*) FROM LuotKham WHERE id=? AND quaTrinhBenhLy='QA forbidden'",khac));
        }
        assertEquals("AUTHORIZATION_DENIED",cacDichVu.startExam().handle(new StartKhamCommand(benNgoaiLuotKham,user.id,nguoiThucHien)).getErrorCode().orElse(""));
        BANG_CHUNG.add(user.username+",EMR,own-save-and-foreign-department-facility-denied,PASS");
    }));}

    @Test @Order(5) void pharmacyHeadManagesOwnCabinetAndCannotBrowseOtherDepartments() throws Exception {
        var nguoiThucHien=CAC_NGUOI_THUC_HIEN.get("baonq");
        assertFalse(TU_TRUC_THANH_VIEN.getDanhSachLoTonKho(nguoiThucHien,CAC_TU_TRUC.get(5)).isEmpty());
        assertTrue(TU_TRUC_THANH_VIEN.getDanhSachTuTruc(nguoiThucHien,1).isEmpty(),"Approval is not permission to browse all departments");
        assertTrue(TU_TRUC_THANH_VIEN.getDanhSachLoTonKho(nguoiThucHien,CAC_TU_TRUC.get(1)).isEmpty());
        assertTrue(TU_TRUC_THANH_VIEN.adjustTonKhoTuTruc(new DieuChinhTon(nguoiThucHien,LoaiDieuChinh.XUAT_HUY,CAC_TU_TRUC.get(5),CAC_LO.get(5),null,BigDecimal.ONE,"QA damaged item")).isSuccess());
        assertFalse(TU_TRUC_THANH_VIEN.adjustTonKhoTuTruc(new DieuChinhTon(nguoiThucHien,LoaiDieuChinh.XUAT_HUY,CAC_TU_TRUC.get(1),CAC_LO.get(1),null,BigDecimal.ONE,"QA forbidden")).isSuccess());
        try(var c=SqlConnection.getConnection()){
            assertEquals(99,number(c,"SELECT soLuongTon FROM TonKho WHERE id=?",CAC_LO.get(5)));
            assertEquals(100,number(c,"SELECT soLuongTon FROM TonKho WHERE id=?",CAC_LO.get(1)));
            assertEquals(1,number(c,"SELECT COUNT(*) FROM InventoryTransaction WHERE maTonKho=?",CAC_LO.get(5)));
        }
        BANG_CHUNG.add("baonq,INVENTORY,own-stock-posted-and-foreign-cabinet-denied,PASS");
    }

    @Test @Order(6) void labHeadRecordsOnlyOrdersPerformedByOwnDepartment() throws Exception {
        var nguoiThucHien=CAC_NGUOI_THUC_HIEN.get("huyhg");int caNhanChiDinh,khacChiDinh;
        try(var c=SqlConnection.getConnection()){
            int dichVu=number(c,"SELECT TOP 1 id FROM DanhMucDichVu WHERE loaiDichVu='XET_NGHIEM' AND isDeleted=0");
            caNhanChiDinh=order(c,CAC_LUOT_KHAM.get(1),dichVu,CAC_PHONG.get(4)); // Originating clinic differs; performing department determines lab scope.
            khacChiDinh=order(c,CAC_LUOT_KHAM.get(1),dichVu,CAC_PHONG.get(2));
        }
        var phamVi=new KiemTraPhamViGhiCanLamSang(NGUON_KET_NOI,TRUY_CAP);
        var boXuLy=new RecordDichVuKetQuaHandler(new ChiDinhDichVuRepository(NGUON_KET_NOI),new LuotKhamRepository(NGUON_KET_NOI),GIAO_DICH,KIEM_TOAN,null,phamVi);
        var xetNghiem=new XetNghiemRepository(true,NGUON_KET_NOI,GIAO_DICH,phamVi);
        String barcode="QA-"+UUID.randomUUID().toString().substring(0,20);
        try(var c=SqlConnection.getConnection()){execute(c,"UPDATE ChiDinhDichVu SET trangThai='DA_CHI_DINH',soBarcode=? WHERE id IN (?,?)",barcode,caNhanChiDinh,khacChiDinh);}
        var hienThi=xetNghiem.getDanhSachPhieuXetNghiem(nguoiThucHien,LocalDate.now(),LocalDate.now(),0).stream().flatMap(v->v.xetNghiem().stream()).map(v->v.idChiDinh()).toList();
        assertTrue(hienThi.contains(caNhanChiDinh));assertFalse(hienThi.contains(khacChiDinh));
        assertTrue(xetNghiem.markDaLayMau(CAC_LUOT_KHAM.get(1),barcode,caNhanChiDinh,nguoiThucHien));
        assertFalse(xetNghiem.markDaLayMau(CAC_LUOT_KHAM.get(1),barcode,khacChiDinh,nguoiThucHien));
        try(var c=SqlConnection.getConnection()){assertEquals(1,number(c,"SELECT COUNT(*) FROM ChiDinhDichVu WHERE id=? AND trangThai='DA_CHI_DINH'",khacChiDinh));}
        assertTrue(xetNghiem.markDangXetNghiem(CAC_LUOT_KHAM.get(1),barcode,caNhanChiDinh,nguoiThucHien));
        assertTrue(boXuLy.handle(new RecordDichVuKetQuaCommand(caNhanChiDinh,"QA result","QA normal",null,List.of(),nguoiThucHien,auditActor(nguoiThucHien))).isSuccess());
        assertFalse(boXuLy.handle(new RecordDichVuKetQuaCommand(khacChiDinh,"QA forbidden","QA forbidden",null,List.of(),nguoiThucHien,auditActor(nguoiThucHien))).isSuccess());
        try(var c=SqlConnection.getConnection()){
            assertEquals(1,number(c,"SELECT COUNT(*) FROM ChiDinhDichVu WHERE id=? AND ketQua='QA result'",caNhanChiDinh));
            assertEquals(0,number(c,"SELECT COUNT(*) FROM ChiDinhDichVu WHERE id=? AND ketQua='QA forbidden'",khacChiDinh));
        }
        assertTrue(TU_TRUC_THANH_VIEN.getDanhSachLoTonKho(nguoiThucHien,CAC_TU_TRUC.get(1)).isEmpty());
        BANG_CHUNG.add("huyhg,CLS,own-performing-department-saved-foreign-denied,PASS");
    }

    @Test @Order(7) void receptionRegistersSyntheticPatientAndCannotWriteClinicalOrStock() throws Exception {
        var nguoiThucHien=CAC_NGUOI_THUC_HIEN.get("hapt");var goc=new TiepDonCompositionRoot(CONG_PHIEN);
        BenhNhan benhNhan=new BenhNhan();benhNhan.setHo("QA phân quyền");benhNhan.setTen("Tiếp đón");benhNhan.setNgaySinh(LocalDate.of(2000,1,1));benhNhan.setMaBenhNhanFormat(NHAN+"-REGISTER");benhNhan.setGioiTinh(GioiTinh.M);
        var ketQua2=goc.getRegisterPatientHandler().handle(new RegisterBenhNhanCommand(benhNhan,null,CAC_PHONG.get(1),numberFrom("SELECT TOP 1 id FROM DanhMucDichVu WHERE loaiDichVu IN ('KHAM','KHAM_BENH') AND hoatDong=1 AND isDeleted=0"),"KHAM_MOI","QA registration",DoiTuongKham.THU_PHI,false,5,nguoiThucHien,auditActor(nguoiThucHien)));
        assertTrue(ketQua2.isSuccess(),ketQua2.getError().map(Object::toString).orElse("success"));
        assertFalse(KhamBenhCompositionRoot.createProduction(CONG_PHIEN).startExam().handle(new StartKhamCommand(CAC_LUOT_KHAM.get(1),5,nguoiThucHien)).isSuccess());
        assertFalse(TU_TRUC_THANH_VIEN.adjustTonKhoTuTruc(new DieuChinhTon(nguoiThucHien,LoaiDieuChinh.XUAT_HUY,CAC_TU_TRUC.get(1),CAC_LO.get(1),null,BigDecimal.ONE,"QA forbidden")).isSuccess());
        try(var c=SqlConnection.getConnection()){assertEquals(1,number(c,"SELECT COUNT(*) FROM BenhNhan WHERE maBenhNhanFormat=?",NHAN+"-REGISTER"));}
        BANG_CHUNG.add("hapt,RECEPTION,patient-visit-invoice-created-clinical-stock-denied,PASS");
    }

    @Test @Order(8) void cashierCreatesAndPaysSyntheticInvoiceAndCannotStartExamination() throws Exception {
        var nguoiThucHien=CAC_NGUOI_THUC_HIEN.get("lanvn");int luotKham,benhNhan;
        try(var c=SqlConnection.getConnection()){luotKham=newVisit(c,1,1,CAC_PHONG.get(1),2,"HOAN_THANH");benhNhan=number(c,"SELECT maBenhNhan FROM LuotKham WHERE id=?",luotKham);}
        var cacHoaDon=new HoaDonRepository(NGUON_KET_NOI);var cacLuotKham=new LuotKhamRepository(NGUON_KET_NOI);
        var created=new CreateHoaDonHandler(cacHoaDon,cacLuotKham,KIEM_TOAN,GIAO_DICH).handle(new CreateHoaDonCommand(luotKham,benhNhan,1,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,null,"QA invoice",
                List.of(new HoaDonMatHangDauVao("KHAC",0,"QA fee",BigDecimal.ONE,BigDecimal.valueOf(15000))),nguoiThucHien,auditActor(nguoiThucHien)));
        assertTrue(created.isSuccess(),created.getError().map(Object::toString).orElse("success"));int hoaDon=numberFrom("SELECT id FROM HoaDon WHERE maLuotKham=?",luotKham);
        var thanhToan=new RecordThanhToanHandler(cacHoaDon,KIEM_TOAN,GIAO_DICH).handle(new RecordThanhToanCommand(hoaDon,BigDecimal.valueOf(15000),PhuongThucThanhToan.TIEN_MAT,null,"QA payment",nguoiThucHien,auditActor(nguoiThucHien)));
        assertTrue(thanhToan.isSuccess(),thanhToan.getError().map(Object::toString).orElse("success"));
        try(var c=SqlConnection.getConnection()){assertEquals(15000,number(c,"SELECT daThanhToan FROM HoaDon WHERE id=?",hoaDon));assertEquals(1,number(c,"SELECT COUNT(*) FROM PhieuThu WHERE maHoaDon=?",hoaDon));}
        var cacBaoCao=new BaoCaoPhieuTaiChinhDichVu(new PhieuBaoCaoRepository(),TRUY_CAP::evaluate);
        assertFalse(cacBaoCao.xem(nguoiThucHien,LocalDateTime.now().minusDays(1),LocalDateTime.now().plusDays(1),IPhieuBaoCaoRepository.Loai.PHIEU_THU).isEmpty());
        assertDoesNotThrow(()->cacBaoCao.checkIn(nguoiThucHien));assertDoesNotThrow(()->cacBaoCao.checkXuat(nguoiThucHien));
        assertFalse(KhamBenhCompositionRoot.createProduction(CONG_PHIEN).startExam().handle(new StartKhamCommand(CAC_LUOT_KHAM.get(1),7,nguoiThucHien)).isSuccess());
        BANG_CHUNG.add("lanvn,BILLING,invoice-payment-persisted-report-print-export-permitted-clinical-denied,PASS");
    }

    @TestFactory @Order(9) Stream<DynamicTest> administrationAndDeniedCatalogueWrites(){return CAC_NGUOI_DUNG.stream().map(user->DynamicTest.dynamicTest("catalogue-write-"+user.username,()->{
        var nguoiThucHien=CAC_NGUOI_THUC_HIEN.get(user.username);var khoLuuTru=new VatTuHoaChatCauHinhRepository(NGUON_KET_NOI,GIAO_DICH,KIEM_TOAN);
        var cacTruong=Map.of("loaiItem","VAT_TU","maThuoc",NHAN+"-"+user.username,"tenThuoc","QA catalogue "+user.username,"donViTinh","Cái");
        var ketQua2=khoLuuTru.luu(null,cacTruong,nguoiThucHien);boolean allowed=Set.of("ADMIN","PHARMACIST").contains(user.role);
        assertEquals(allowed,ketQua2.isSuccess(),ketQua2.getError().map(Object::toString).orElse("success"));
        try(var c=SqlConnection.getConnection()){assertEquals(allowed?1:0,number(c,"SELECT COUNT(*) FROM Item WHERE maItem=?",NHAN+"-"+user.username));}
        BANG_CHUNG.add(user.username+",CATALOGUE_WRITE,"+(allowed?"saved-and-reloaded":"denied-no-db-write")+",PASS");
    }));}

    @TestFactory @Order(10) Stream<DynamicTest> navigationForEveryUser(){return CAC_NGUOI_DUNG.stream().map(user->DynamicTest.dynamicTest("navigation-"+user.username,()->{
        var cacQuyenCap=XacThucCompositionRoot.createNavigationPermissionsHandler().handle(user.roleId,user.role).valueOrThrow();
        var chinhSach=new vn.clinicmanagement.desktop.modules.dashboard.BangDieuKhienDieuHuongChinhSach(cacQuyenCap);
        var cacKhoa=List.of("home","reception","examination","billing","lab","pharmacy","cabinet","reports","system","catalog","user");
        Set<String> expected=switch(user.role){
            case "ADMIN"->Set.copyOf(cacKhoa);
            case "DOCTOR"->Set.of("home","reception","examination","billing","lab","pharmacy","cabinet","reports","catalog","user");
            case "RECEPTIONIST"->Set.of("home","reception","user");
            case "PHARMACIST"->Set.of("home","pharmacy","cabinet","catalog","user");
            case "CASHIER"->Set.of("home","billing","lab","reports","user");
            case "LAB_TECH"->Set.of("home","lab","pharmacy","cabinet","catalog","user");
            default->Set.of();
        };
        var cacDong=new ArrayList<String>();cacDong.add("screen,canOpen");
        for(String khoa:cacKhoa){assertEquals(expected.contains(khoa),chinhSach.canOpen(khoa),user.username+" "+khoa);cacDong.add(khoa+","+chinhSach.canOpen(khoa));}
        Files.write(BAO_CAO_THANH_VIEN.resolve(user.username+"-navigation.csv"),cacDong);
        if(!Set.of("ADMIN","CASHIER").contains(user.role)){
            var nguoiThucHien=CAC_NGUOI_THUC_HIEN.get(user.username);
            var denied=new CreateHoaDonHandler(new HoaDonRepository(NGUON_KET_NOI),new LuotKhamRepository(NGUON_KET_NOI),KIEM_TOAN,GIAO_DICH)
                    .handle(new CreateHoaDonCommand(CAC_LUOT_KHAM.get(1),1,1,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,null,"QA denied",List.of(),nguoiThucHien,auditActor(nguoiThucHien)));
            assertEquals("AUTHORIZATION_DENIED",denied.getErrorCode().orElse(""));
        }
        BANG_CHUNG.add(user.username+",NAVIGATION,allowed-and-hidden-screens-plus-billing-write-denials,PASS");
    }));}

    @Test @Order(11) void adminCanOpenAllModulesAndWritePreviouslyDoctorOnlyFunctionsInEveryDepartment() throws Exception {
        var authenticated=DA_XAC_THUC.get("admin");
        assertEquals(5,authenticated.cacPhamViLamViec().size());
        var hangDoi=new KhamBenhHangDoiRepository(NGUON_KET_NOI);
        assertEquals(Set.of(1,2,3,4,5),hangDoi.getDanhSachKhoaDuocQuyen(1,1).stream().map(k->k.getId()).collect(java.util.stream.Collectors.toSet()));
        for(var daChon:authenticated.cacPhamViLamViec()){
            var completed=XacThucCompositionRoot.createCompleteLoginSessionHandler().handle(new CompleteDangNhapPhienCommand(authenticated,authenticated.cacVaiTro().get(0),daChon));
            assertTrue(completed.isSuccess());var daXong=completed.valueOrThrow();
            var nguoiThucHien=new PhanQuyenNguCanh(1,1,"ADMIN",1,daChon.idKhoa(),daXong.maTuongQuan());
            CAC_PHIEN.put(nguoiThucHien.idPhien(),new ITraCuuPhienHoatDong.ActiveSession(nguoiThucHien.idPhien(),1,1,"ADMIN",1,daChon.idKhoa(),true,true,true));
            assertTrue(TRUY_CAP.evaluate(new PhanQuyenYeuCau(nguoiThucHien,"EMR",HanhDongQuyen.MO_KHOA_EMR,1,daChon.idKhoa())).duocPhep());
            int luotKham,benhNhan;
            try(var c=SqlConnection.getConnection()){
                luotKham=newVisit(c,1,daChon.idKhoa(),CAC_PHONG.get(daChon.idKhoa()),2,"DANG_KHAM");
                benhNhan=number(c,"SELECT maBenhNhan FROM LuotKham WHERE id=?",luotKham);
            }
            var cacDichVu=KhamBenhCompositionRoot.createProduction(CONG_PHIEN);
            var sinhHieu=cacDichVu.recordVitalSigns().handle(new vn.clinicmanagement.application.examination.record.RecordSinhHieuDauHieuCommand(luotKham,72,new BigDecimal("37"),120,80,16,new BigDecimal("60"),new BigDecimal("170"),new BigDecimal("98"),nguoiThucHien));
            assertTrue(sinhHieu.isSuccess(),sinhHieu.getError().map(Object::toString).orElse("success"));
            var cacLichSu=new vn.clinicmanagement.infrastructure.persistence.benhnhan.TienSuBenhRepository(NGUON_KET_NOI);
            var luu=new vn.clinicmanagement.application.patienthistory.save.SaveBenhNhanTienSuHandler(cacLichSu,new vn.clinicmanagement.infrastructure.persistence.benhnhan.BenhNhanRepository(NGUON_KET_NOI),TRUY_CAP,GIAO_DICH,KIEM_TOAN);
            var daLuu=luu.handle(new vn.clinicmanagement.application.patienthistory.save.SaveBenhNhanTienSuCommand(benhNhan,null,null,LoaiTienSu.DI_UNG,"QA admin allergy",nguoiThucHien,auditActor(nguoiThucHien)));
            assertTrue(daLuu.isSuccess(),daLuu.getError().map(Object::toString).orElse("success"));
            var doc=new vn.clinicmanagement.application.patienthistory.get.GetBenhNhanTienSuHandler(cacLichSu,TRUY_CAP,KIEM_TOAN);
            var daTai=doc.handle(new vn.clinicmanagement.application.patienthistory.get.GetBenhNhanTienSuQuery(benhNhan,nguoiThucHien,auditActor(nguoiThucHien)));
            assertTrue(daTai.isSuccess());assertEquals("QA admin allergy",daTai.valueOrThrow().get(0).getMoTa());
            try(var c=SqlConnection.getConnection()){
                assertEquals(1,number(c,"SELECT COUNT(*) FROM SinhHieu WHERE maLuotKham=? AND mach=72",luotKham));
                assertEquals(1,number(c,"SELECT COUNT(*) FROM TienSuBenh WHERE maBenhNhan=? AND maKhoa=? AND createdBy=1",benhNhan,daChon.idKhoa()));
            }
            CAC_PHIEN.remove(nguoiThucHien.idPhien());
        }
        BANG_CHUNG.add("admin,ALL_DEPARTMENTS,all-navigation-and-five-department-vitals-history-persisted,PASS");
    }

    @AfterAll static void saveEvidence() throws Exception {
        List<String> cacDong=new ArrayList<>();cacDong.add("username,area,scenario,result");cacDong.addAll(BANG_CHUNG);Files.write(BAO_CAO_THANH_VIEN.resolve("scenarios.csv"),cacDong);
        Files.writeString(BAO_CAO_THANH_VIEN.resolve("run.txt"),"database="+csdlKiemThu+"\ncompletedScenarios="+BANG_CHUNG.size()+"\n"+Instant.now()+"\n");
    }

    private static UpdateEMRLamSangRecordCommand notes(int visit,int doctor,PhanQuyenNguCanh actor,String text){return new UpdateEMRLamSangRecordCommand(visit,doctor,text,null,null,null,null,null,null,null,actor);}
    private static KiemToanTacNhanNguCanh auditActor(PhanQuyenNguCanh actor){return new KiemToanTacNhanNguCanh(actor.idNhanVien(),actor.idVaiTro(),actor.maVaiTro(),actor.idCoSo(),actor.idKhoa(),"QA-USER-ACCESS",UUID.randomUUID());}
    private static int order(Connection c,int visit,int service,int room)throws SQLException{return insert(c,"INSERT ChiDinhDichVu(maLuotKham,maDichVu,maBacSiChiDinh,maPhongThucHien,trangThai,soLuong,donGia) OUTPUT inserted.id VALUES(?,?,2,?,'DANG_THUC_HIEN',1,1000)",visit,service,room);}
    private static int newVisit(Connection c,int facility,int department,int room,int doctor,String status)throws SQLException{
        int benhNhan=insert(c,"INSERT BenhNhan(maBenhNhanFormat,ho,ten,ngaySinh) OUTPUT inserted.id VALUES(?,N'QA',N'Phân quyền','2000-01-01')",NHAN+"-"+UUID.randomUUID().toString().substring(0,8));
        execute(c,"INSERT BenhNhanCoSo(maBenhNhan,maCoSo) VALUES(?,?)",benhNhan,facility);
        return insert(c,"INSERT LuotKham(maBenhNhan,maCoSo,maKhoa,maPhongKham,maBacSi,trangThai,ngayKham) OUTPUT inserted.id VALUES(?,?,?,?,?,?,CAST(GETDATE() AS DATE))",benhNhan,facility,department,room,doctor,status);
    }
    private static void cloneParent(Connection c,String source,String table,String columns)throws SQLException{
        String[] cols=columns.split(",");String cacCapNhat=String.join(",",Arrays.stream(cols).map(col->"t."+col+"=s."+col).toList());
        execute(c,"SET IDENTITY_INSERT "+table+" ON; MERGE "+table+" AS t USING (SELECT id,"+columns+" FROM ["+source+"].dbo."+table+") AS s ON t.id=s.id WHEN MATCHED THEN UPDATE SET "+cacCapNhat+" WHEN NOT MATCHED THEN INSERT(id,"+columns+") VALUES(s.id,"+String.join(",",Arrays.stream(cols).map(col->"s."+col).toList())+"); SET IDENTITY_INSERT "+table+" OFF;");
    }
    private static void cloneLinks(Connection c,String source,String table,String columns)throws SQLException{execute(c,"INSERT "+table+"("+columns+") SELECT "+columns+" FROM ["+source+"].dbo."+table);}
    private static String qaHash()throws Exception{
        byte[] muoiBam=new byte[24];new java.security.SecureRandom().nextBytes(muoiBam);var tieuChuan=new PBEKeySpec(QA_MAT_KHAU.toCharArray(),muoiBam,100000,256);
        try{return "pbkdf2_sha256$100000$"+Base64.getEncoder().encodeToString(muoiBam)+"$"+Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(tieuChuan).getEncoded());}finally{tieuChuan.clearPassword();}
    }
    private static int numberFrom(String sql,Object... args)throws SQLException{try(var c=SqlConnection.getConnection()){return number(c,sql,args);}}
    private static int number(Connection c,String sql,Object... args)throws SQLException{return insert(c,sql,args);}
    private static int insert(Connection c,String sql,Object... args)throws SQLException{try(var p=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);try(var r=p.executeQuery()){assertTrue(r.next());return r.getInt(1);}}}
    private static void execute(Connection c,String sql,Object... args)throws SQLException{try(var p=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);p.execute();}}
}
