package vn.clinicmanagement.desktop.modules.auth;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.auth.*;
import vn.clinicmanagement.application.auth.authenticate.*;
import vn.clinicmanagement.application.auth.complete.*;
import vn.clinicmanagement.application.authorization.*;
import vn.clinicmanagement.application.audit.*;
import vn.clinicmanagement.application.billing.*;
import vn.clinicmanagement.application.billing.create.*;
import vn.clinicmanagement.application.billing.record.*;
import vn.clinicmanagement.application.cabinet.TuTrucConnection.*;
import vn.clinicmanagement.application.cls.record.*;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.examination.start.*;
import vn.clinicmanagement.application.examination.update.*;
import vn.clinicmanagement.application.reception.register.*;
import vn.clinicmanagement.application.reports.*;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.reception.TiepDonCompositionRoot;
import vn.clinicmanagement.domain.common.enums.*;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.infrastructure.persistence.*;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.system.*;
import vn.clinicmanagement.infrastructure.persistence.examination.*;
import vn.clinicmanagement.infrastructure.persistence.billing.HoaDonRepository;
import vn.clinicmanagement.infrastructure.persistence.cabinet.TuTrucRepository;
import vn.clinicmanagement.infrastructure.persistence.inventory.VatTuHoaChatCauHinhRepository;
import vn.clinicmanagement.infrastructure.persistence.service.*;
import vn.clinicmanagement.infrastructure.persistence.reports.PhieuBaoCaoRepository;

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
    private static final String QA_PASSWORD = "QA-only-user-access-20261216!";
    private static final Path ROOT = Path.of(System.getProperty("user.dir")).getFileName().toString().equals("clinic-desktop")
            ? Path.of("..").toAbsolutePath().normalize() : Path.of(".").toAbsolutePath().normalize();
    private static final Path REPORT = ROOT.resolve("reports/user-access-qa-2026-12-16");
    private static final String TAG="QA-ACCESS-"+System.currentTimeMillis();
    private static final List<User> USERS=List.of(new User(1,"admin",1,"ADMIN",1),new User(2,"tiennv",2,"DOCTOR",1),
            new User(3,"mailt",2,"DOCTOR",3),new User(4,"ductm",2,"DOCTOR",2),new User(5,"hapt",3,"RECEPTIONIST",1),
            new User(6,"baonq",4,"PHARMACIST",5),new User(7,"lanvn",5,"CASHIER",1),new User(8,"huyhg",6,"LAB_TECH",4),
            new User(9,"jtuong",1,"ADMIN",1));
    private record User(int id,String username,int roleId,String role,int department){}
    private static final Map<String,DaXacThucNguoiDung> AUTHENTICATED=new LinkedHashMap<>();
    private static final Map<String,PhanQuyenNguCanh> ACTORS=new LinkedHashMap<>();
    private static final Map<UUID,HoatDongPhienConnection.ActiveSession> SESSIONS=new HashMap<>();
    private static final Map<Integer,Integer> CABINETS=new HashMap<>(), LOTS=new HashMap<>(), ROOMS=new HashMap<>(), VISITS=new HashMap<>();
    private static final List<String> EVIDENCE=new ArrayList<>();
    private static final JdbcGiaoDichQuanLy TX=new JdbcGiaoDichQuanLy();
    private static final JdbcConnectionProvider CONNECTIONS=new JdbcConnectionProvider(TX);
    private static final NhanVienRepository EMPLOYEES=new NhanVienRepository(CONNECTIONS);
    private static final HeThongRepository SYSTEM=new HeThongRepository(CONNECTIONS);
    private static final JdbcKiemToanRepository AUDIT=new JdbcKiemToanRepository(CONNECTIONS,SqlConnection::getConnection);
    private static final HoatDongPhienConnection SESSION_PORT=id->Optional.ofNullable(SESSIONS.get(id));
    private static final PhanQuyenDichVu ACCESS=new PhanQuyenDichVu(SESSION_PORT,EMPLOYEES,SYSTEM);
    private static final TuTrucRepository CABINET=new TuTrucRepository(CONNECTIONS,TX,AUDIT,ACCESS);
    private static int item, externalFacility, externalDepartment, externalVisit, externalVoucher;
    private static String qaDatabase;

    @BeforeAll static void prepare() throws Exception {
        Files.createDirectories(REPORT);
        Properties props=new Properties();
        try(var input=Files.newInputStream(ROOT.resolve("db.properties"))){props.load(input);}
        qaDatabase="clinic_qa_users_20261216_"+System.currentTimeMillis();
        assertTrue(qaDatabase.matches("clinic_qa_users_[a-z0-9_]+"));
        String source;
        try(var c=SqlConnection.getConnection()){
            source=c.getCatalog();
            assertEquals("clinicDb",source,"Only clone the reviewed nonsecret organization configuration");
            assertEquals(9,number(c,"SELECT COUNT(*) FROM NhanVien WHERE isDeleted=0 AND hoatDong=1"));
            execute(c,"CREATE DATABASE ["+qaDatabase+"]");
        }
        String url=System.getenv().getOrDefault("DB_URL",props.getProperty("db.url"));
        assertTrue(url.toLowerCase(Locale.ROOT).contains("databasename="));
        url=url.replaceAll("(?i)databaseName=[^;]+","databaseName="+qaDatabase);
        assertFalse(System.getenv().containsKey("DB_CONNECTION_STRING"),"Do not override QA isolation");
        SqlConnection.configure(url,System.getenv().getOrDefault("DB_USERNAME",props.getProperty("db.username")),
                System.getenv().getOrDefault("DB_PASSWORD",props.getProperty("db.password")));
        try(var c=SqlConnection.getConnection()){assertEquals(qaDatabase,c.getCatalog());}
        if (!CoSoDuLieuDiCuChay.runMigrations()) {
            try(var c=SqlConnection.getConnection()){
                assertEquals(qaDatabase,c.getCatalog());c.setAutoCommit(false);
                try(var input=NguoiDungPhanQuyenSqlServerTest.class.getResourceAsStream("/migrations/V50__Admin_All_Operational_Functions_And_Departments.sql")){
                    try{execute(c,new String(input.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));}finally{c.rollback();}
                }
            }
            fail("Fresh QA schema migrations failed");
        }
        try(var c=SqlConnection.getConnection()){
            assertEquals(qaDatabase,c.getCatalog());c.setAutoCommit(false);
            cloneParent(c,source,"CoSo","tenCoSo,hoatDong,isDeleted");
            cloneParent(c,source,"Khoa","maCoSo,tenKhoa,hoatDong,isDeleted");
            cloneParent(c,source,"ChucVu","tenChucVu,isDeleted");
            cloneParent(c,source,"VaiTro","tenVaiTro,isDeleted");
            cloneParent(c,source,"NhanVien","maNhanVien,ho,ten,username,maChucVu,hoatDong,isDeleted");
            // Password hashes, patient records, payroll and documents from the real database are NEVER copied.
            String hash=qaHash();
            execute(c,"UPDATE NhanVien SET passwordHash=?,dangNhapCuoi=NULL",hash);
            for(String table:List.of("NhanVienVaiTro","NhanVienKhoa","PhanQuyenCoSo","MaTranPhanQuyen"))execute(c,"DELETE FROM "+table);
            cloneLinks(c,source,"NhanVienVaiTro","maNhanVien,maVaiTro,isDeleted");
            cloneLinks(c,source,"NhanVienKhoa","maNhanVien,maKhoa,isDeleted");
            cloneLinks(c,source,"PhanQuyenCoSo","maNhanVien,maCoSo,isDeleted");
            cloneLinks(c,source,"MaTranPhanQuyen","maVaiTro,phanHe,hanhDong,phamViDuLieu,duocPhep,isDeleted");
            try(var migration=NguoiDungPhanQuyenSqlServerTest.class.getResourceAsStream("/migrations/V49__Grant_Director_Departments_In_Assigned_Facilities.sql")){
                assertNotNull(migration);execute(c,new String(migration.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));
            }
            try(var migration=NguoiDungPhanQuyenSqlServerTest.class.getResourceAsStream("/migrations/V50__Admin_All_Operational_Functions_And_Departments.sql")){
                assertNotNull(migration);execute(c,new String(migration.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));
            }
            item=insert(c,"INSERT Item(maItem,tenItem,loaiItem,donViCoBan) OUTPUT inserted.id VALUES(?,N'Vật tư kiểm thử phân quyền','VAT_TU',N'Cái')",TAG);
            for(int dept=1;dept<=5;dept++){
                int room=insert(c,"INSERT PhongKham(maKhoa,tenPhong) OUTPUT inserted.id VALUES(?,?)",dept,TAG+"-Phong-"+dept);ROOMS.put(dept,room);
                int cabinet=insert(c,"INSERT Kho(maCoSo,tenKho,loaiKho,trangThai) OUTPUT inserted.id VALUES(1,?,'TU_TRUC','HOAT_DONG')",TAG+"-Tu-"+dept);CABINETS.put(dept,cabinet);
                execute(c,"INSERT TuTrucKhoKhoa(maCoSo,maKhoa,maKho) VALUES(1,?,?)",dept,cabinet);
                LOTS.put(dept,insert(c,"INSERT TonKho(maKho,maItem,soLo,hanSuDung,soLuongTon,giaNhap,giaBan) OUTPUT inserted.id VALUES(?,?,?,'2030-01-01',100,500,1000)",cabinet,item,TAG));
                int doctor=dept==2?4:dept==3?3:2;
                int visit=newVisit(c,1,dept,room,doctor,"CHO_KHAM");VISITS.put(dept,visit);
                int invoice=insert(c,"INSERT HoaDon(soHoaDon,maLuotKham,maBenhNhan,maCoSo,tongTien,soTienBenhNhanChiTra,daThanhToan) OUTPUT inserted.id SELECT ?,id,maBenhNhan,maCoSo,1000,1000,1000 FROM LuotKham WHERE id=?",TAG+"-HD-"+dept,visit);
                execute(c,"INSERT PhieuThu(maHoaDon,soTien,phuongThuc,ngayThu,nguoiThu,createdBy) VALUES(?,1000,'TIEN_MAT',GETDATE(),7,7)",invoice);
            }
            externalFacility=insert(c,"INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES(N'Cơ sở ngoài phạm vi QA')");
            externalDepartment=insert(c,"INSERT Khoa(maCoSo,tenKhoa) OUTPUT inserted.id VALUES(?,N'Khoa ngoài phạm vi QA')",externalFacility);
            int externalRoom=insert(c,"INSERT PhongKham(maKhoa,tenPhong) OUTPUT inserted.id VALUES(?,N'Phòng ngoài phạm vi QA')",externalDepartment);
            externalVisit=newVisit(c,externalFacility,externalDepartment,externalRoom,2,"CHO_KHAM");
            int externalInvoice=insert(c,"INSERT HoaDon(soHoaDon,maLuotKham,maBenhNhan,maCoSo) OUTPUT inserted.id SELECT ?,id,maBenhNhan,maCoSo FROM LuotKham WHERE id=?",TAG+"-EXTERNAL",externalVisit);
            externalVoucher=insert(c,"INSERT PhieuThu(maHoaDon,soTien,nguoiThu) OUTPUT inserted.id VALUES(?,1000,7)",externalInvoice);
            c.commit();
        }
        Files.writeString(REPORT.resolve("database.txt"),qaDatabase+"\nNo live patient data or live passwords copied.\n");
    }

    @TestFactory @Order(1) Stream<DynamicTest> loginEachUser(){return USERS.stream().map(user->DynamicTest.dynamicTest("login-"+user.username,()->{
        var authenticate=XacThucCompositionRoot.createHandler();
        var wrong=authenticate.handle(new AuthenticateNguoiDungCommand(user.username,"wrong-QA-password".toCharArray()));
        assertFalse(wrong.isSuccess(),"Reject wrong password");
        var result=authenticate.handle(new AuthenticateNguoiDungCommand(user.username,QA_PASSWORD.toCharArray()));
        assertTrue(result.isSuccess(),result.getError().map(Object::toString).orElse("success"));var authenticated=result.valueOrThrow();
        assertEquals(user.id,authenticated.userId());assertEquals(1,authenticated.roles().size());
        assertEquals(user.role,authenticated.roles().get(0).code());
        assertEquals(user.role.equals("ADMIN")?5:1,authenticated.workScopes().size());
        AUTHENTICATED.put(user.username,authenticated);
        var selected=DangNhapBieuMau.chooseWorkScope(authenticated.workScopes(),choices->{fail("One assigned facility must not prompt for department");return null;});
        assertNotNull(selected);assertEquals(1,selected.facilityId());
        var completed=XacThucCompositionRoot.createCompleteLoginSessionHandler().handle(new CompleteDangNhapPhienCommand(authenticated,authenticated.roles().get(0),selected));
        assertTrue(completed.isSuccess(),completed.toString());var done=completed.valueOrThrow();
        var actor=new PhanQuyenNguCanh(user.id,user.roleId,user.role,selected.facilityId(),selected.departmentId(),done.correlationId());
        ACTORS.put(user.username,actor);SESSIONS.put(actor.sessionId(),new HoatDongPhienConnection.ActiveSession(actor.sessionId(),actor.employeeId(),actor.roleId(),actor.roleCode(),actor.facilityId(),actor.departmentId(),true,true,true));
        assertTrue(ACCESS.evaluateActiveAssignment(actor).allowed());
        try(var c=SqlConnection.getConnection()){
            assertEquals(1,number(c,"SELECT COUNT(*) FROM NhatKyHeThong WHERE correlationId=? AND hanhDong='AUTH_LOGIN_SUCCESS'",done.correlationId().toString()));
            assertEquals(1,number(c,"SELECT COUNT(*) FROM NhanVien WHERE id=? AND dangNhapCuoi IS NOT NULL",user.id));
        }
        EVIDENCE.add(user.username+",LOGIN,password-invalid-denied-and-valid-audited,PASS");
    }));}

    @TestFactory @Order(2) Stream<DynamicTest> everyPermissionAndDeniedOperation(){return USERS.stream().map(user->DynamicTest.dynamicTest("matrix-"+user.username,()->{
        var actor=ACTORS.get(user.username);assertNotNull(actor);
        List<String> rows=new ArrayList<>();rows.add("module,action,expected,actual");
        var grants=SYSTEM.getMatrixByRoleId(user.roleId);
        Set<String> approved;
        try(var input=getClass().getResourceAsStream("/qa/user-access-approved-grants-20261216.csv")){
            assertNotNull(input);approved=new HashSet<>(new String(input.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).lines().skip(1).toList());
        }
        var actualGrants=grants.stream().filter(g->!g.isDeleted()&&g.isDuocPhep()).map(g->user.role+","+g.getPhanHe()+","+g.getHanhDong()).collect(java.util.stream.Collectors.toSet());
        assertEquals(approved.stream().filter(g->g.startsWith(user.role+",")).collect(java.util.stream.Collectors.toSet()),actualGrants);
        var checked=TX.inTransaction(()->{
        for(String module:List.of("HOME","PATIENT","RECEPTION","APPOINTMENT","EMR","CLS","PRESCRIPTION","INVENTORY","BILLING","CATALOG","REPORT","SYSTEM")){
            for(HanhDongQuyen action:HanhDongQuyen.values()){
                if(action==HanhDongQuyen.AUDIT_READ)continue; // Audit viewing has its own dedicated authorization handler.
                boolean expected=grants.stream().anyMatch(g->!g.isDeleted()&&g.isDuocPhep()&&module.equals(g.getPhanHe())&&action==g.getHanhDong()&&g.getPhamViDuLieu()==PhamViDuLieu.KHOA_PHONG);
                boolean actual=ACCESS.evaluate(new PhanQuyenYeuCau(actor,module,action,1,actor.departmentId())).allowed();
                rows.add(module+","+action+","+expected+","+actual);assertEquals(expected,actual,user.username+" "+module+" "+action);
                assertFalse(ACCESS.evaluate(new PhanQuyenYeuCau(actor,module,action,externalFacility,externalDepartment)).allowed());
            }
        }
            return KetQua.success(true);
        });
        assertTrue(checked.isSuccess());
        var forged=new PhanQuyenNguCanh(user.id,1,"ADMIN",1,actor.departmentId(),actor.sessionId());
        if(!user.role.equals("ADMIN"))assertFalse(ACCESS.evaluateActiveAssignment(forged).allowed());
        var changed=new PhanQuyenNguCanh(user.id,user.roleId,user.role,1,user.department==1?2:1,actor.sessionId());
        assertFalse(ACCESS.evaluateActiveAssignment(changed).allowed());
        var currentSession=SESSIONS.remove(actor.sessionId());
        assertFalse(ACCESS.evaluateActiveAssignment(actor).allowed(),"Logged-out session denied");
        SESSIONS.put(actor.sessionId(),currentSession);
        Files.write(REPORT.resolve(user.username+"-permissions.csv"),rows);
        EVIDENCE.add(user.username+",MATRIX,all-module-actions-and-forged-scope,PASS");
    }));}

    @Test @Order(3) void directorCanReadEveryDepartmentWithoutChoosingOne() throws Exception {
        var user=AUTHENTICATED.get("jtuong");assertEquals(Set.of(1,2,3,4,5),user.workScopes().stream().map(DaXacThucNguoiDung.WorkScopeChoice::departmentId).collect(java.util.stream.Collectors.toSet()));
        var actor=ACTORS.get("jtuong");
        var queue=new KhamBenhHangDoiRepository(CONNECTIONS);
        assertEquals(Set.of(1,2,3,4,5),queue.getAuthorizedDepartments(1,9).stream().map(k->k.getId()).collect(java.util.stream.Collectors.toSet()));
        for(int dept=1;dept<=5;dept++){int expectedVisit=VISITS.get(dept);assertTrue(queue.getQueue(1,9,"ADMIN",dept,0,LocalDate.now(),LocalDate.now()).stream().anyMatch(v->v.visitId()==expectedVisit));}
        var reports=new BaoCaoPhieuTaiChinhDichVu(new PhieuBaoCaoRepository(),ACCESS::evaluate);
        var vouchers=reports.xem(actor,LocalDateTime.now().minusDays(1),LocalDateTime.now().plusDays(1),PhieuBaoCaoReadConnection.Loai.PHIEU_THU);
        assertEquals(5,vouchers.stream().filter(v->v.patientCode().startsWith(TAG)).count());
        for(var voucher:vouchers)assertEquals(voucher.id(),reports.chuanBiInPhieu(actor,voucher.type(),voucher.id()).phieu().id());
        assertThrows(NoSuchElementException.class,()->reports.chuanBiInPhieu(actor,PhieuBaoCaoReadConnection.Loai.PHIEU_THU,externalVoucher));
        for(int dept=1;dept<=5;dept++)assertTrue(CABINET.getStock(actor,CABINETS.get(dept)).stream().anyMatch(l->l.itemId()==item));
        assertTrue(queue.getQueue(externalFacility,9,"ADMIN",externalDepartment,0,LocalDate.now(),LocalDate.now()).isEmpty());
        EVIDENCE.add("jtuong,READ_ALL,clinical-finance-stock-five-departments,PASS");
    }

    @TestFactory @Order(4) Stream<DynamicTest> clinicalHeadsWriteOnlyTheirDepartment(){return USERS.stream().filter(u->u.role.equals("DOCTOR")).map(user->DynamicTest.dynamicTest("clinical-scope-"+user.username,()->{
        var actor=ACTORS.get(user.username);var services=KhamBenhCompositionRoot.createProduction(SESSION_PORT);
        assertEquals(List.of(user.department),services.examQueue().getAuthorizedDepartments(1,user.id).stream().map(k->k.getId()).toList());
        int own,other;
        try(var c=SqlConnection.getConnection()){
            own=newVisit(c,1,user.department,ROOMS.get(user.department),user.id,"CHO_KHAM");
            int foreignDept=user.department==1?2:1;
            // Same doctor ID on a foreign-department visit deliberately probes ID-based bypasses.
            other=newVisit(c,1,foreignDept,ROOMS.get(foreignDept),user.id,"CHO_KHAM");
        }
        assertTrue(services.startExam().handle(new StartKhamCommand(own,user.id,actor)).isSuccess());
        assertTrue(services.updateEmrClinicalRecord().handle(notes(own,user.id,actor,"QA saved "+user.username)).isSuccess());
        assertEquals("AUTHORIZATION_DENIED",services.startExam().handle(new StartKhamCommand(other,user.id,actor)).getErrorCode().orElse(""),"Do not start a foreign department visit");
        try(var c=SqlConnection.getConnection()){
            execute(c,"UPDATE LuotKham SET trangThai='DANG_KHAM' WHERE id=?",other);
            assertEquals("AUTHORIZATION_DENIED",services.updateEmrClinicalRecord().handle(notes(other,user.id,actor,"QA forbidden")).getErrorCode().orElse(""),"Do not write a foreign department EMR");
            assertEquals(1,number(c,"SELECT COUNT(*) FROM LuotKham WHERE id=? AND quaTrinhBenhLy=?",own,"QA saved "+user.username));
            assertEquals(0,number(c,"SELECT COUNT(*) FROM LuotKham WHERE id=? AND quaTrinhBenhLy='QA forbidden'",other));
        }
        assertEquals("AUTHORIZATION_DENIED",services.startExam().handle(new StartKhamCommand(externalVisit,user.id,actor)).getErrorCode().orElse(""));
        EVIDENCE.add(user.username+",EMR,own-save-and-foreign-department-facility-denied,PASS");
    }));}

    @Test @Order(5) void pharmacyHeadManagesOwnCabinetAndCannotBrowseOtherDepartments() throws Exception {
        var actor=ACTORS.get("baonq");
        assertFalse(CABINET.getStock(actor,CABINETS.get(5)).isEmpty());
        assertTrue(CABINET.getCabinets(actor,1).isEmpty(),"Approval is not permission to browse all departments");
        assertTrue(CABINET.getStock(actor,CABINETS.get(1)).isEmpty());
        assertTrue(CABINET.adjustStock(new DieuChinhTon(actor,LoaiDieuChinh.XUAT_HUY,CABINETS.get(5),LOTS.get(5),null,BigDecimal.ONE,"QA damaged item")).isSuccess());
        assertFalse(CABINET.adjustStock(new DieuChinhTon(actor,LoaiDieuChinh.XUAT_HUY,CABINETS.get(1),LOTS.get(1),null,BigDecimal.ONE,"QA forbidden")).isSuccess());
        try(var c=SqlConnection.getConnection()){
            assertEquals(99,number(c,"SELECT soLuongTon FROM TonKho WHERE id=?",LOTS.get(5)));
            assertEquals(100,number(c,"SELECT soLuongTon FROM TonKho WHERE id=?",LOTS.get(1)));
            assertEquals(1,number(c,"SELECT COUNT(*) FROM InventoryTransaction WHERE maTonKho=?",LOTS.get(5)));
        }
        EVIDENCE.add("baonq,INVENTORY,own-stock-posted-and-foreign-cabinet-denied,PASS");
    }

    @Test @Order(6) void labHeadRecordsOnlyOrdersPerformedByOwnDepartment() throws Exception {
        var actor=ACTORS.get("huyhg");int ownOrder,otherOrder;
        try(var c=SqlConnection.getConnection()){
            int service=number(c,"SELECT TOP 1 id FROM DanhMucDichVu WHERE loaiDichVu='XET_NGHIEM' AND isDeleted=0");
            ownOrder=order(c,VISITS.get(1),service,ROOMS.get(4)); // Originating clinic differs; performing department determines lab scope.
            otherOrder=order(c,VISITS.get(1),service,ROOMS.get(2));
        }
        var scope=new PhamViGhiClsRepository(CONNECTIONS,ACCESS);
        var handler=new RecordDichVuKetQuaHandler(new ChiDinhDichVuRepository(CONNECTIONS),new LuotKhamRepository(CONNECTIONS),TX,AUDIT,null,scope);
        var lab=new XetNghiemRepository(true,CONNECTIONS,TX,scope);
        String barcode="QA-"+UUID.randomUUID().toString().substring(0,20);
        try(var c=SqlConnection.getConnection()){execute(c,"UPDATE ChiDinhDichVu SET trangThai='DA_CHI_DINH',soBarcode=? WHERE id IN (?,?)",barcode,ownOrder,otherOrder);}
        var visible=lab.load(actor,LocalDate.now(),LocalDate.now(),0).stream().flatMap(v->v.tests().stream()).map(v->v.orderId()).toList();
        assertTrue(visible.contains(ownOrder));assertFalse(visible.contains(otherOrder));
        assertTrue(lab.markSampleCollected(VISITS.get(1),barcode,ownOrder,actor));
        assertFalse(lab.markSampleCollected(VISITS.get(1),barcode,otherOrder,actor));
        try(var c=SqlConnection.getConnection()){assertEquals(1,number(c,"SELECT COUNT(*) FROM ChiDinhDichVu WHERE id=? AND trangThai='DA_CHI_DINH'",otherOrder));}
        assertTrue(lab.markExecuting(VISITS.get(1),barcode,ownOrder,actor));
        assertTrue(handler.handle(new RecordDichVuKetQuaCommand(ownOrder,"QA result","QA normal",null,List.of(),actor,auditActor(actor))).isSuccess());
        assertFalse(handler.handle(new RecordDichVuKetQuaCommand(otherOrder,"QA forbidden","QA forbidden",null,List.of(),actor,auditActor(actor))).isSuccess());
        try(var c=SqlConnection.getConnection()){
            assertEquals(1,number(c,"SELECT COUNT(*) FROM ChiDinhDichVu WHERE id=? AND ketQua='QA result'",ownOrder));
            assertEquals(0,number(c,"SELECT COUNT(*) FROM ChiDinhDichVu WHERE id=? AND ketQua='QA forbidden'",otherOrder));
        }
        assertTrue(CABINET.getStock(actor,CABINETS.get(1)).isEmpty());
        EVIDENCE.add("huyhg,CLS,own-performing-department-saved-foreign-denied,PASS");
    }

    @Test @Order(7) void receptionRegistersSyntheticPatientAndCannotWriteClinicalOrStock() throws Exception {
        var actor=ACTORS.get("hapt");var root=new TiepDonCompositionRoot(SESSION_PORT);
        BenhNhan patient=new BenhNhan();patient.setHo("QA phân quyền");patient.setTen("Tiếp đón");patient.setNgaySinh(LocalDate.of(2000,1,1));patient.setMaBenhNhanFormat(TAG+"-REGISTER");patient.setGioiTinh(GioiTinh.M);
        var result=root.getRegisterPatientHandler().handle(new RegisterBenhNhanCommand(patient,null,ROOMS.get(1),numberFrom("SELECT TOP 1 id FROM DanhMucDichVu WHERE loaiDichVu IN ('KHAM','KHAM_BENH') AND hoatDong=1 AND isDeleted=0"),"KHAM_MOI","QA registration",DoiTuongKham.THU_PHI,false,5,actor,auditActor(actor)));
        assertTrue(result.isSuccess(),result.getError().map(Object::toString).orElse("success"));
        assertFalse(KhamBenhCompositionRoot.createProduction(SESSION_PORT).startExam().handle(new StartKhamCommand(VISITS.get(1),5,actor)).isSuccess());
        assertFalse(CABINET.adjustStock(new DieuChinhTon(actor,LoaiDieuChinh.XUAT_HUY,CABINETS.get(1),LOTS.get(1),null,BigDecimal.ONE,"QA forbidden")).isSuccess());
        try(var c=SqlConnection.getConnection()){assertEquals(1,number(c,"SELECT COUNT(*) FROM BenhNhan WHERE maBenhNhanFormat=?",TAG+"-REGISTER"));}
        EVIDENCE.add("hapt,RECEPTION,patient-visit-invoice-created-clinical-stock-denied,PASS");
    }

    @Test @Order(8) void cashierCreatesAndPaysSyntheticInvoiceAndCannotStartExamination() throws Exception {
        var actor=ACTORS.get("lanvn");int visit,patient;
        try(var c=SqlConnection.getConnection()){visit=newVisit(c,1,1,ROOMS.get(1),2,"HOAN_THANH");patient=number(c,"SELECT maBenhNhan FROM LuotKham WHERE id=?",visit);}
        var invoices=new HoaDonRepository(CONNECTIONS);var visits=new LuotKhamRepository(CONNECTIONS);
        var created=new CreateHoaDonHandler(invoices,visits,AUDIT,TX).handle(new CreateHoaDonCommand(visit,patient,1,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,null,"QA invoice",
                List.of(new HoaDonMatHangDauVao("KHAC",0,"QA fee",BigDecimal.ONE,BigDecimal.valueOf(15000))),actor,auditActor(actor)));
        assertTrue(created.isSuccess(),created.getError().map(Object::toString).orElse("success"));int invoice=numberFrom("SELECT id FROM HoaDon WHERE maLuotKham=?",visit);
        var payment=new RecordThanhToanHandler(invoices,AUDIT,TX).handle(new RecordThanhToanCommand(invoice,BigDecimal.valueOf(15000),PhuongThucThanhToan.TIEN_MAT,null,"QA payment",actor,auditActor(actor)));
        assertTrue(payment.isSuccess(),payment.getError().map(Object::toString).orElse("success"));
        try(var c=SqlConnection.getConnection()){assertEquals(15000,number(c,"SELECT daThanhToan FROM HoaDon WHERE id=?",invoice));assertEquals(1,number(c,"SELECT COUNT(*) FROM PhieuThu WHERE maHoaDon=?",invoice));}
        var reports=new BaoCaoPhieuTaiChinhDichVu(new PhieuBaoCaoRepository(),ACCESS::evaluate);
        assertFalse(reports.xem(actor,LocalDateTime.now().minusDays(1),LocalDateTime.now().plusDays(1),PhieuBaoCaoReadConnection.Loai.PHIEU_THU).isEmpty());
        assertDoesNotThrow(()->reports.kiemTraIn(actor));assertDoesNotThrow(()->reports.kiemTraXuat(actor));
        assertFalse(KhamBenhCompositionRoot.createProduction(SESSION_PORT).startExam().handle(new StartKhamCommand(VISITS.get(1),7,actor)).isSuccess());
        EVIDENCE.add("lanvn,BILLING,invoice-payment-persisted-report-print-export-permitted-clinical-denied,PASS");
    }

    @TestFactory @Order(9) Stream<DynamicTest> administrationAndDeniedCatalogueWrites(){return USERS.stream().map(user->DynamicTest.dynamicTest("catalogue-write-"+user.username,()->{
        var actor=ACTORS.get(user.username);var repo=new VatTuHoaChatCauHinhRepository(CONNECTIONS,TX,AUDIT);
        var fields=Map.of("loaiItem","VAT_TU","maThuoc",TAG+"-"+user.username,"tenThuoc","QA catalogue "+user.username,"donViTinh","Cái");
        var result=repo.save(null,fields,actor);boolean allowed=Set.of("ADMIN","PHARMACIST").contains(user.role);
        assertEquals(allowed,result.isSuccess(),result.getError().map(Object::toString).orElse("success"));
        try(var c=SqlConnection.getConnection()){assertEquals(allowed?1:0,number(c,"SELECT COUNT(*) FROM Item WHERE maItem=?",TAG+"-"+user.username));}
        EVIDENCE.add(user.username+",CATALOGUE_WRITE,"+(allowed?"saved-and-reloaded":"denied-no-db-write")+",PASS");
    }));}

    @TestFactory @Order(10) Stream<DynamicTest> navigationForEveryUser(){return USERS.stream().map(user->DynamicTest.dynamicTest("navigation-"+user.username,()->{
        var grants=XacThucCompositionRoot.createNavigationPermissionsHandler().handle(user.roleId,user.role).valueOrThrow();
        var policy=new vn.clinicmanagement.desktop.modules.dashboard.BangDieuKhienDieuHuongChinhSach(grants);
        var keys=List.of("home","reception","examination","billing","lab","pharmacy","cabinet","reports","system","catalog","user");
        Set<String> expected=switch(user.role){
            case "ADMIN"->Set.copyOf(keys);
            case "DOCTOR"->Set.of("home","reception","examination","billing","lab","pharmacy","cabinet","reports","catalog","user");
            case "RECEPTIONIST"->Set.of("home","reception","user");
            case "PHARMACIST"->Set.of("home","pharmacy","cabinet","catalog","user");
            case "CASHIER"->Set.of("home","billing","lab","reports","user");
            case "LAB_TECH"->Set.of("home","lab","pharmacy","cabinet","catalog","user");
            default->Set.of();
        };
        var rows=new ArrayList<String>();rows.add("screen,canOpen");
        for(String key:keys){assertEquals(expected.contains(key),policy.canOpen(key),user.username+" "+key);rows.add(key+","+policy.canOpen(key));}
        Files.write(REPORT.resolve(user.username+"-navigation.csv"),rows);
        if(!Set.of("ADMIN","CASHIER").contains(user.role)){
            var actor=ACTORS.get(user.username);
            var denied=new CreateHoaDonHandler(new HoaDonRepository(CONNECTIONS),new LuotKhamRepository(CONNECTIONS),AUDIT,TX)
                    .handle(new CreateHoaDonCommand(VISITS.get(1),1,1,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,null,"QA denied",List.of(),actor,auditActor(actor)));
            assertEquals("AUTHORIZATION_DENIED",denied.getErrorCode().orElse(""));
        }
        EVIDENCE.add(user.username+",NAVIGATION,allowed-and-hidden-screens-plus-billing-write-denials,PASS");
    }));}

    @Test @Order(11) void adminCanOpenAllModulesAndWritePreviouslyDoctorOnlyFunctionsInEveryDepartment() throws Exception {
        var authenticated=AUTHENTICATED.get("admin");
        assertEquals(5,authenticated.workScopes().size());
        var queue=new KhamBenhHangDoiRepository(CONNECTIONS);
        assertEquals(Set.of(1,2,3,4,5),queue.getAuthorizedDepartments(1,1).stream().map(k->k.getId()).collect(java.util.stream.Collectors.toSet()));
        for(var selected:authenticated.workScopes()){
            var completed=XacThucCompositionRoot.createCompleteLoginSessionHandler().handle(new CompleteDangNhapPhienCommand(authenticated,authenticated.roles().get(0),selected));
            assertTrue(completed.isSuccess());var done=completed.valueOrThrow();
            var actor=new PhanQuyenNguCanh(1,1,"ADMIN",1,selected.departmentId(),done.correlationId());
            SESSIONS.put(actor.sessionId(),new HoatDongPhienConnection.ActiveSession(actor.sessionId(),1,1,"ADMIN",1,selected.departmentId(),true,true,true));
            assertTrue(ACCESS.evaluate(new PhanQuyenYeuCau(actor,"EMR",HanhDongQuyen.MO_KHOA_EMR,1,selected.departmentId())).allowed());
            int visit,patient;
            try(var c=SqlConnection.getConnection()){
                visit=newVisit(c,1,selected.departmentId(),ROOMS.get(selected.departmentId()),2,"DANG_KHAM");
                patient=number(c,"SELECT maBenhNhan FROM LuotKham WHERE id=?",visit);
            }
            var services=KhamBenhCompositionRoot.createProduction(SESSION_PORT);
            var vitals=services.recordVitalSigns().handle(new vn.clinicmanagement.application.examination.record.RecordSinhHieuDauHieuCommand(visit,72,new BigDecimal("37"),120,80,16,new BigDecimal("60"),new BigDecimal("170"),new BigDecimal("98"),actor));
            assertTrue(vitals.isSuccess(),vitals.getError().map(Object::toString).orElse("success"));
            var histories=new vn.clinicmanagement.infrastructure.persistence.patient.TienSuBenhRepository(CONNECTIONS);
            var save=new vn.clinicmanagement.application.patienthistory.save.SaveBenhNhanTienSuHandler(histories,new vn.clinicmanagement.infrastructure.persistence.patient.BenhNhanRepository(CONNECTIONS),ACCESS,TX,AUDIT);
            var saved=save.handle(new vn.clinicmanagement.application.patienthistory.save.SaveBenhNhanTienSuCommand(patient,null,null,LoaiTienSu.DI_UNG,"QA admin allergy",actor,auditActor(actor)));
            assertTrue(saved.isSuccess(),saved.getError().map(Object::toString).orElse("success"));
            var read=new vn.clinicmanagement.application.patienthistory.get.GetBenhNhanTienSuHandler(histories,ACCESS,AUDIT);
            var loaded=read.handle(new vn.clinicmanagement.application.patienthistory.get.GetBenhNhanTienSuQuery(patient,actor,auditActor(actor)));
            assertTrue(loaded.isSuccess());assertEquals("QA admin allergy",loaded.valueOrThrow().get(0).getMoTa());
            try(var c=SqlConnection.getConnection()){
                assertEquals(1,number(c,"SELECT COUNT(*) FROM SinhHieu WHERE maLuotKham=? AND mach=72",visit));
                assertEquals(1,number(c,"SELECT COUNT(*) FROM TienSuBenh WHERE maBenhNhan=? AND maKhoa=? AND createdBy=1",patient,selected.departmentId()));
            }
            SESSIONS.remove(actor.sessionId());
        }
        EVIDENCE.add("admin,ALL_DEPARTMENTS,all-navigation-and-five-department-vitals-history-persisted,PASS");
    }

    @AfterAll static void saveEvidence() throws Exception {
        List<String> rows=new ArrayList<>();rows.add("username,area,scenario,result");rows.addAll(EVIDENCE);Files.write(REPORT.resolve("scenarios.csv"),rows);
        Files.writeString(REPORT.resolve("run.txt"),"database="+qaDatabase+"\ncompletedScenarios="+EVIDENCE.size()+"\n"+Instant.now()+"\n");
    }

    private static UpdateEMRLamSangRecordCommand notes(int visit,int doctor,PhanQuyenNguCanh actor,String text){return new UpdateEMRLamSangRecordCommand(visit,doctor,text,null,null,null,null,null,null,null,actor);}
    private static KiemToanTacNhanNguCanh auditActor(PhanQuyenNguCanh actor){return new KiemToanTacNhanNguCanh(actor.employeeId(),actor.roleId(),actor.roleCode(),actor.facilityId(),actor.departmentId(),"QA-USER-ACCESS",UUID.randomUUID());}
    private static int order(Connection c,int visit,int service,int room)throws SQLException{return insert(c,"INSERT ChiDinhDichVu(maLuotKham,maDichVu,maBacSiChiDinh,maPhongThucHien,trangThai,soLuong,donGia) OUTPUT inserted.id VALUES(?,?,2,?,'DANG_THUC_HIEN',1,1000)",visit,service,room);}
    private static int newVisit(Connection c,int facility,int department,int room,int doctor,String status)throws SQLException{
        int patient=insert(c,"INSERT BenhNhan(maBenhNhanFormat,ho,ten,ngaySinh) OUTPUT inserted.id VALUES(?,N'QA',N'Phân quyền','2000-01-01')",TAG+"-"+UUID.randomUUID().toString().substring(0,8));
        execute(c,"INSERT BenhNhanCoSo(maBenhNhan,maCoSo) VALUES(?,?)",patient,facility);
        return insert(c,"INSERT LuotKham(maBenhNhan,maCoSo,maKhoa,maPhongKham,maBacSi,trangThai,ngayKham) OUTPUT inserted.id VALUES(?,?,?,?,?,?,CAST(GETDATE() AS DATE))",patient,facility,department,room,doctor,status);
    }
    private static void cloneParent(Connection c,String source,String table,String columns)throws SQLException{
        String[] cols=columns.split(",");String updates=String.join(",",Arrays.stream(cols).map(col->"t."+col+"=s."+col).toList());
        execute(c,"SET IDENTITY_INSERT "+table+" ON; MERGE "+table+" AS t USING (SELECT id,"+columns+" FROM ["+source+"].dbo."+table+") AS s ON t.id=s.id WHEN MATCHED THEN UPDATE SET "+updates+" WHEN NOT MATCHED THEN INSERT(id,"+columns+") VALUES(s.id,"+String.join(",",Arrays.stream(cols).map(col->"s."+col).toList())+"); SET IDENTITY_INSERT "+table+" OFF;");
    }
    private static void cloneLinks(Connection c,String source,String table,String columns)throws SQLException{execute(c,"INSERT "+table+"("+columns+") SELECT "+columns+" FROM ["+source+"].dbo."+table);}
    private static String qaHash()throws Exception{
        byte[] salt=new byte[24];new java.security.SecureRandom().nextBytes(salt);var spec=new PBEKeySpec(QA_PASSWORD.toCharArray(),salt,100000,256);
        try{return "pbkdf2_sha256$100000$"+Base64.getEncoder().encodeToString(salt)+"$"+Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded());}finally{spec.clearPassword();}
    }
    private static int numberFrom(String sql,Object... args)throws SQLException{try(var c=SqlConnection.getConnection()){return number(c,sql,args);}}
    private static int number(Connection c,String sql,Object... args)throws SQLException{return insert(c,sql,args);}
    private static int insert(Connection c,String sql,Object... args)throws SQLException{try(var p=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);try(var r=p.executeQuery()){assertTrue(r.next());return r.getInt(1);}}}
    private static void execute(Connection c,String sql,Object... args)throws SQLException{try(var p=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);p.execute();}}
}
