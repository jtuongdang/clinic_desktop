package vn.clinicmanagement.infrastructure.persistence.khambenh.hangdoi;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

/** Chỉ chạy trên database tạm clinic_qa_queue_*, không sửa database đang sử dụng. */
@EnabledIfSystemProperty(named="clinic.qa.queue.enabled",matches="true")
class GoiLuotKhamSQLServerTest {
    private static final LocalDateTime NOW=LocalDateTime.of(2026,12,19,8,40);
    private static final Clock CLOCK=Clock.fixed(NOW.atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant(),ZoneId.of("Asia/Ho_Chi_Minh"));
    private static PhanQuyenNguCanh auth(int doctor) { return new PhanQuyenNguCanh(doctor,1,"DOCTOR",1,10,UUID.randomUUID()); }
    private static GoiLuotKhamJdbc queue() { return new GoiLuotKhamJdbc(new JdbcConnectionProvider(new JdbcGiaoDichQuanLy()),CLOCK); }
    private static void sql(String text) throws SQLException {
        try (var c=SqlConnection.getConnection();var q=c.createStatement()) { q.execute(text); }
    }
    @BeforeAll static void schema() throws Exception {
        if (!System.getenv().getOrDefault("DB_URL","").matches("jdbc:sqlserver://127\\.0\\.0\\.1:[0-9]+;databaseName=clinic_qa_queue_[a-z0-9_]+;.*")
                || System.getenv().containsKey("DB_CONNECTION_STRING")) throw new IllegalStateException("Cần database QA riêng.");
        try (var c=SqlConnection.getConnection();var q=c.createStatement();var rs=q.executeQuery("SELECT DB_NAME()")) {
            assertTrue(rs.next()); assertTrue(rs.getString(1).startsWith("clinic_qa_queue_"));
        }
        sql("""
                CREATE TABLE dbo.NhanVien(id int PRIMARY KEY,ho nvarchar(100),ten nvarchar(100),isDeleted bit DEFAULT 0,hoatDong bit DEFAULT 1);
                CREATE TABLE dbo.VaiTro(id int PRIMARY KEY,tenVaiTro varchar(50),isDeleted bit DEFAULT 0);
                CREATE TABLE dbo.NhanVienVaiTro(maNhanVien int,maVaiTro int,isDeleted bit DEFAULT 0);
                CREATE TABLE dbo.PhanQuyenCoSo(maNhanVien int,maCoSo int,isDeleted bit DEFAULT 0);
                CREATE TABLE dbo.NhanVienKhoa(maNhanVien int,maKhoa int,isDeleted bit DEFAULT 0);
                CREATE TABLE dbo.Khoa(id int PRIMARY KEY,maCoSo int,isDeleted bit DEFAULT 0,hoatDong bit DEFAULT 1);
                CREATE TABLE dbo.PhongKham(id int PRIMARY KEY,maKhoa int,isDeleted bit DEFAULT 0,hoatDong bit DEFAULT 1);
                CREATE TABLE dbo.BenhNhan(id int PRIMARY KEY,ho nvarchar(100),ten nvarchar(100),isDeleted bit DEFAULT 0);
                CREATE TABLE dbo.LichHen(id int PRIMARY KEY,thoiGianBatDau datetime2,isDeleted bit DEFAULT 0);
                CREATE TABLE dbo.LuotKham(id int PRIMARY KEY,maBenhNhan int DEFAULT 1,maCoSo int DEFAULT 1,maKhoa int DEFAULT 10,
                    maPhongKham int DEFAULT 100,maBacSi int NULL,maLichHen int NULL,ngayKham date,thoiGianTiepNhan datetime2,
                    soThuTu int,soThuTuDisplay varchar(20),trangThai varchar(50) DEFAULT 'CHO_KHAM',version bigint DEFAULT 0,
                    thoiGianBatDauKham datetime2,updatedAt datetime2,updatedBy int,isDeleted bit DEFAULT 0);
                CREATE TABLE dbo.NhatKyHeThong(id int IDENTITY PRIMARY KEY,maNhanVien int,hanhDong varchar(100),chiTiet nvarchar(max),
                    ipAddress varchar(50),version bigint,createdBy int,updatedAt datetime2,updatedBy int,isDeleted bit,deletedAt datetime2,
                    deletedBy int,maVaiTro int,maVaiTroCode varchar(50),maCoSo int,maKhoa int,loaiDoiTuong varchar(100),
                    maDoiTuong varchar(100),ketQua varchar(50),maLyDo varchar(100),workstationId varchar(100),correlationId varchar(100),occurredAtUtc datetime2);
                INSERT dbo.NhanVien(id,ho,ten) VALUES(2,N'Bác sĩ',N'A'),(3,N'Bác sĩ',N'B');
                INSERT dbo.VaiTro(id,tenVaiTro) VALUES(1,'DOCTOR');
                INSERT dbo.NhanVienVaiTro(maNhanVien,maVaiTro) VALUES(2,1),(3,1);
                INSERT dbo.PhanQuyenCoSo(maNhanVien,maCoSo) VALUES(2,1),(3,1);
                INSERT dbo.NhanVienKhoa(maNhanVien,maKhoa) VALUES(2,10),(3,10);
                INSERT dbo.Khoa(id,maCoSo) VALUES(10,1),(20,2);
                INSERT dbo.PhongKham(id,maKhoa) VALUES(100,10),(200,20);
                INSERT dbo.BenhNhan(id,ho,ten) VALUES(1,N'Người',N'Bệnh');
                """);
        // Xác nhận migration chỉ mục hợp lệ và chạy lại an toàn.
        String migration=new String(Objects.requireNonNull(GoiLuotKhamSQLServerTest.class.getResourceAsStream(
                "/migrations/V63__Appointment_Queue_Priority_Indexes.sql")).readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
        for (int run=0;run<2;run++) for (String batch:migration.split("(?im)^GO\\s*$")) if (!batch.isBlank()) sql(batch);
    }
    @BeforeEach void clean() throws SQLException {
        sql("DELETE dbo.NhatKyHeThong; DELETE dbo.LuotKham; DELETE dbo.LichHen;");
    }
    private static void visit(int id,int ticket,String arrival,String appointment,Integer doctor) throws SQLException {
        try (var c=SqlConnection.getConnection()) {
            if (appointment!=null) try (var q=c.prepareStatement("INSERT dbo.LichHen(id,thoiGianBatDau) VALUES(?,?)")) {
                q.setInt(1,id);q.setObject(2,NOW.toLocalDate().atTime(LocalTime.parse(appointment)));q.executeUpdate();
            }
            try (var q=c.prepareStatement("INSERT dbo.LuotKham(id,soThuTu,soThuTuDisplay,thoiGianTiepNhan,maLichHen,maBacSi,ngayKham) VALUES(?,?,?,?,?,?,?)")) {
                q.setInt(1,id);q.setInt(2,ticket);q.setString(3,String.format("%02d",ticket));
                q.setObject(4,NOW.toLocalDate().atTime(LocalTime.parse(arrival)));q.setObject(5,appointment==null?null:id,Types.INTEGER);
                q.setObject(6,doctor,Types.INTEGER);q.setObject(7,NOW.toLocalDate());q.executeUpdate();
            }
        }
    }
    private static int count(String where) throws SQLException {
        try (var c=SqlConnection.getConnection();var q=c.createStatement();var rs=q.executeQuery("SELECT COUNT(*) FROM dbo.LuotKham WHERE "+where)) {
            rs.next();return rs.getInt(1);
        }
    }
    @Test void appointmentWinsAndAuditAndTicketArePreserved() throws Exception {
        visit(1,6,"08:00",null,2);visit(2,9,"08:25","08:30",2);
        var result=queue().tiepTheo(auth(2),100,2,true,10).orElseThrow();
        assertEquals(2,result.idLuotKham());assertEquals("09",result.soThuTu());assertEquals("Lịch hẹn đúng giờ",result.lyDoUuTien());
        assertEquals(1,count("id=2 AND trangThai='DANG_KHAM' AND soThuTu=9 AND version=1"));
        try (var c=SqlConnection.getConnection();var q=c.createStatement();var rs=q.executeQuery("SELECT COUNT(*) FROM dbo.NhatKyHeThong WHERE maDoiTuong='2' AND hanhDong='EMR_STARTED'")) {
            rs.next();assertEquals(1,rs.getInt(1));
        }
    }
    @Test void longWaitingWalkInWinsOverDueAppointment() throws Exception {
        visit(1,6,"07:30",null,2);visit(2,9,"08:25","08:30",2);
        assertEquals(1,queue().tiepTheo(auth(2),100,2,true,10).orElseThrow().idLuotKham());
    }
    @Test void futureAppointmentsAndOtherDoctorAreExcluded() throws Exception {
        visit(1,6,"08:00","09:00",2);visit(2,7,"07:00",null,3);
        assertTrue(queue().tiepTheo(auth(2),100,2,true,10).isEmpty());
        assertEquals(0,count("trangThai='DANG_KHAM'"));
    }
    @Test void twoMachinesCallOnlyOnePatient() throws Exception {
        visit(1,6,"08:00",null,2);visit(2,7,"08:05",null,2);
        var ready=new CountDownLatch(2);var go=new CountDownLatch(1);var pool=Executors.newFixedThreadPool(2);
        try {
            Callable<Boolean> task=()-> { ready.countDown();go.await();try { return queue().tiepTheo(auth(2),100,2,true,10).isPresent(); }
                catch (IllegalStateException busy) { assertTrue(busy.getMessage().contains("đang khám"),busy.getMessage());return false; } };
            var a=pool.submit(task);var b=pool.submit(task);assertTrue(ready.await(5,TimeUnit.SECONDS));go.countDown();
            assertNotEquals(a.get(15,TimeUnit.SECONDS),b.get(15,TimeUnit.SECONDS));
            assertEquals(1,count("trangThai='DANG_KHAM'"));
        } finally { pool.shutdownNow(); }
    }
    @Test void manualCallCannotInterruptActiveVisit() throws Exception {
        visit(1,6,"08:00",null,2);visit(2,7,"08:05",null,2);
        queue().tiepTheo(auth(2),100,2,true,10).orElseThrow();
        assertThrows(IllegalStateException.class,()->queue().daChon(2,1,2,auth(2)));
        assertEquals(1,count("id=2 AND trangThai='CHO_KHAM'"));
    }
    @Test void sameRoomCannotBeClaimedByDifferentDoctors() throws Exception {
        visit(1,6,"08:00",null,2);visit(2,7,"08:05",null,3);
        queue().tiepTheo(auth(2),100,2,true,10).orElseThrow();
        assertThrows(IllegalStateException.class,()->queue().tiepTheo(auth(3),100,3,true,10));
    }
    @Test void manualAndNextCallShareTheSameLock() throws Exception {
        visit(1,6,"08:00",null,2);visit(2,7,"08:05",null,2);
        var ready=new CountDownLatch(2);var go=new CountDownLatch(1);var pool=Executors.newFixedThreadPool(2);
        try {
            var a=pool.submit(()-> { ready.countDown();go.await();
                try { return queue().tiepTheo(auth(2),100,2,true,10).isPresent(); }
                catch (IllegalStateException busy) { return false; } });
            var b=pool.submit(()-> { ready.countDown();go.await();
                try { queue().daChon(2,1,2,auth(2));return true; }
                catch (IllegalStateException busy) { return false; } });
            assertTrue(ready.await(5,TimeUnit.SECONDS));go.countDown();
            assertNotEquals(a.get(15,TimeUnit.SECONDS),b.get(15,TimeUnit.SECONDS));
            assertEquals(1,count("trangThai='DANG_KHAM'"));
        } finally { pool.shutdownNow(); }
    }
    @Test void automaticStartThroughVisitRepositoryCannotBypassBusyRoom() throws Exception {
        visit(1,6,"08:00",null,2);visit(2,7,"08:05",null,2);
        queue().tiepTheo(auth(2),100,2,true,10).orElseThrow();
        var manager=new JdbcGiaoDichQuanLy();
        var repo=new vn.clinicmanagement.infrastructure.persistence.khambenh.LuotKhamRepository(new JdbcConnectionProvider(manager));
        var visit=new vn.clinicmanagement.domain.examination.LuotKham();
        visit.setId(2);visit.setMaCoSo(1);visit.setMaKhoa(10);visit.setMaPhongKham(100);visit.setMaBacSi(2);
        visit.setTrangThai(vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham.DANG_KHAM);
        var result=manager.inTransaction(()-> {
            var ex=assertThrows(IllegalStateException.class,()->repo.capNhat(visit));
            assertTrue(ex.getMessage().contains("đang khám"));
            return vn.clinicmanagement.application.common.KetQua.success(true);
        });
        assertTrue(result.isSuccess());assertEquals(1,count("id=2 AND trangThai='CHO_KHAM'"));
    }
    @Test void wrongFacilityRoomIsRejected() {
        assertThrows(SecurityException.class,()->queue().tiepTheo(auth(2),200,2,true,10));
    }
    @Test void auditFailureRollsBackClaimAndReleasesLock() throws Exception {
        visit(1,6,"08:00",null,2);
        sql("CREATE TRIGGER dbo.QueueTestRejectAudit ON dbo.NhatKyHeThong INSTEAD OF INSERT AS THROW 51000, 'Test audit unavailable', 1;");
        try { assertThrows(IllegalStateException.class,()->queue().tiepTheo(auth(2),100,2,true,10)); }
        finally { sql("DROP TRIGGER dbo.QueueTestRejectAudit;"); }
        assertEquals(1,count("id=1 AND trangThai='CHO_KHAM' AND version=0"));
        assertTrue(queue().tiepTheo(auth(2),100,2,true,10).isPresent());
    }
}
