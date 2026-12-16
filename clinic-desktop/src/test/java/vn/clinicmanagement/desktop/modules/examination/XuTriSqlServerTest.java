package vn.clinicmanagement.desktop.modules.examination;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.HoatDongPhienConnection.ActiveSession;
import vn.clinicmanagement.infrastructure.persistence.examination.MoLaiBenhAnRepository;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import vn.clinicmanagement.application.examination.add.AddChanDoanCommand;
import vn.clinicmanagement.application.examination.complete.CompleteKhamCommand;
import vn.clinicmanagement.application.examination.start.StartKhamCommand;
import vn.clinicmanagement.application.examination.transfer.TransferLuotKhamCommand;
import vn.clinicmanagement.domain.common.enums.*;
import vn.clinicmanagement.domain.examination.TransferLyDoMa;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "clinic.qa.disposition.sql", matches = "true")
class XuTriSqlServerTest {
    private static final String DATABASE = "clinic_qa_disposition_" + UUID.randomUUID().toString().replace("-", "");
    private static String originalUrl, username, password;
    private static boolean created;
    private static int facility, source, target, outside, roomA, roomB, doctorA, doctorB, patient;
    private static PhanQuyenNguCanh auth, receiver;
    private static KhamBenhCompositionRoot.Services services;

    @BeforeAll static void createDatabase() throws Exception {
        var p = new Properties();
        try (var input = SqlConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
            assertNotNull(input);
            p.load(input);
        }
        originalUrl = System.getenv().getOrDefault("DB_URL", p.getProperty("db.url"));
        username = System.getenv().getOrDefault("DB_USERNAME", p.getProperty("db.username"));
        password = System.getenv().getOrDefault("DB_PASSWORD", p.getProperty("db.password"));
        String qaUrl = originalUrl.replaceAll("(?i)databaseName=[^;]*", "databaseName=" + DATABASE);
        assertNotEquals(originalUrl, qaUrl);
        try (var c = SqlConnection.getConnection(); var statement = c.createStatement()) {
            statement.execute("CREATE DATABASE [" + DATABASE + "]");
            created = true;
        }
        SqlConnection.configure(qaUrl, username, password);
        try (var c = qaConnection()) {
            applySchema(c, "V1__Initial_Clinic_Schema.sql");
            applySchema(c, "V6__Enhance_Audit_Tables_Append_Only.sql");
            applySchema(c, "V35__Add_Reception_Extra_Fields.sql");
            applySchema(c, "V48__Add_Department_Treatment_Intake.sql");
            applySchema(c, "V48__Add_Department_Treatment_Intake.sql");
            facility = insert(c, "INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES(N'QA hiện tại')");
            int otherFacility = insert(c, "INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES(N'QA khác')");
            source = insert(c, "INSERT Khoa(maCoSo,tenKhoa) OUTPUT inserted.id VALUES(?,N'Khoa nguồn QA')", facility);
            target = insert(c, "INSERT Khoa(maCoSo,tenKhoa) OUTPUT inserted.id VALUES(?,N'Khoa nhận QA')", facility);
            outside = insert(c, "INSERT Khoa(maCoSo,tenKhoa) OUTPUT inserted.id VALUES(?,N'Khoa khác cơ sở')", otherFacility);
            roomA = insert(c, "INSERT PhongKham(maKhoa,tenPhong) OUTPUT inserted.id VALUES(?,N'Phòng A')", source);
            roomB = insert(c, "INSERT PhongKham(maKhoa,tenPhong) OUTPUT inserted.id VALUES(?,N'Phòng B')", target);
            doctorA = doctor(c, "A", source);
            doctorB = doctor(c, "B", target);
            patient = insert(c, "INSERT BenhNhan(ho,ten,ngaySinh,gioiTinh) OUTPUT inserted.id VALUES(N'Bệnh nhân',N'QA','1990-01-01','M')");
            int role = insert(c, "INSERT VaiTro(tenVaiTro) OUTPUT inserted.id VALUES('DOCTOR')");
            execute(c, "INSERT NhanVienVaiTro(maNhanVien,maVaiTro) VALUES(?,?),(?,?)", doctorA, role, doctorB, role);
            auth = new PhanQuyenNguCanh(doctorA, role, "DOCTOR", facility, source, UUID.randomUUID());
            receiver = new PhanQuyenNguCanh(doctorB, role, "DOCTOR", facility, target, UUID.randomUUID());
        }
        services = KhamBenhCompositionRoot.createProduction(sessionId -> {
            var scope = auth.sessionId().equals(sessionId) ? auth : receiver.sessionId().equals(sessionId) ? receiver : null;
            return scope == null ? Optional.empty() : Optional.of(new ActiveSession(scope.sessionId(), scope.employeeId(),
                    scope.roleId(), scope.roleCode(), scope.facilityId(), scope.departmentId(), true, true, true));
        });
    }

    @AfterAll static void dropDatabase() throws Exception {
        if (originalUrl != null) SqlConnection.configure(originalUrl, username, password);
        if (created) {
            try (var c = SqlConnection.getConnection(); var statement = c.createStatement()) {
                statement.execute("ALTER DATABASE [" + DATABASE + "] SET SINGLE_USER WITH ROLLBACK IMMEDIATE");
                statement.execute("DROP DATABASE [" + DATABASE + "]");
            }
        }
    }

    @Test void dischargeKeepsSelectedDateAndClearsOldFieldsWhenBlank() throws Exception {
        for (LocalDate date : new LocalDate[]{null, LocalDate.now().plusDays(10)}) {
            int id = visit("CHO_KHAM");
            assertNull(save(id, complete(id, HuongXuTri.CHO_VE_TOA, date, null, null, null), null));
            var row = services.examQueue().getVisitDetail(id).orElseThrow();
            assertEquals(TrangThaiLuotKham.HOAN_THANH, row.getTrangThai());
            assertTrue(row.isEmrLocked());
            assertEquals(date, row.getNgayHenTaiKham());
            assertNull(row.getHuongDieuTri());
            assertNull(row.getSoNgayNghiHuongBHXH());
        }
    }

    @Test void reopeningForDispositionAllowsClearingThePreviouslySavedFollowUp() throws Exception {
        int id = visit("DANG_KHAM");
        assertNull(save(id, complete(id, HuongXuTri.CHO_VE_TOA, LocalDate.now().plusDays(2), null, null, null), null));
        var reopened = vn.clinicmanagement.infrastructure.persistence.examination.MoLaiBenhAnRepository.reopen(
                id, auth, vn.clinicmanagement.infrastructure.persistence.examination.MoLaiBenhAnRepository.CheDo.XU_TRI_LAI);
        assertEquals(vn.clinicmanagement.infrastructure.persistence.examination.MoLaiBenhAnRepository.KetQuaMoLai.DA_MO, reopened);
        assertNull(save(id, complete(id, HuongXuTri.CHO_VE_TOA, null, null, null, null), null));
        var row = services.examQueue().getVisitDetail(id).orElseThrow();
        assertNull(row.getNgayHenTaiKham());
        assertTrue(row.isEmrLocked());
    }

    @Test void transferReturnsVisitToWaitingAndDoctorAtDestinationCanAcceptIt() throws Exception {
        int id = visit("DANG_KHAM");
        assertNull(save(id, null, new TransferLuotKhamCommand(id, roomB,
                TransferLyDoMa.CLINICAL_SPECIALTY_REFERRAL, "Lý do nội bộ", auth)));
        var row = services.examQueue().getVisitDetail(id).orElseThrow();
        assertEquals(TrangThaiLuotKham.CHO_KHAM, row.getTrangThai());
        assertEquals(roomB, row.getMaPhongKham());
        assertEquals(target, row.getMaKhoa());
        assertNull(row.getMaBacSi());
        assertFalse(row.isEmrLocked());
        assertEquals(HuongXuTri.CHUYEN_CHUYEN_KHOA, row.getHuongXuTri());
        assertTrue(services.examQueue().getTodayQueue(facility, doctorB, "DOCTOR", target, roomB)
                .stream().anyMatch(item -> item.visitId() == id));
        var receiver = new PhanQuyenNguCanh(doctorB, auth.roleId(), "DOCTOR", facility, target, UUID.randomUUID());
        assertTrue(services.startExam().handle(new StartKhamCommand(id, doctorB, receiver)).isSuccess());
        assertEquals(doctorB, services.examQueue().getVisitDetail(id).orElseThrow().getMaBacSi());
    }

    @Test void treatmentOrdersUseRealDepartmentAndLeaveSourceVisitInItsOwnDepartment() throws Exception {
        for (var direction : List.of(HuongXuTri.CHO_VE_TOA, HuongXuTri.NHAP_VIEN_NOI_TRU)) {
            int id = visit("DANG_KHAM");
            assertNull(save(id, complete(id, direction, null, target, null, null), null));
            var row = services.examQueue().getVisitDetail(id).orElseThrow();
            assertEquals(source, row.getMaKhoa());
            assertEquals((direction == HuongXuTri.NHAP_VIEN_NOI_TRU ? "Nhập viện" : "Điều trị ngoại trú")
                    + " - Khoa nhận QA", row.getHuongDieuTri());
            assertEquals(HinhThucDieuTri.NGOAI_TRU, row.getHinhThucDieuTri());
            var intake = services.treatmentIntake();
            var order = intake.list(receiver).valueOrThrow().stream().filter(item -> item.sourceVisitId() == id)
                    .findFirst().orElseThrow();
            boolean inpatient = direction == HuongXuTri.NHAP_VIEN_NOI_TRU;
            var expectedType = inpatient ? HinhThucDieuTri.NOI_TRU : HinhThucDieuTri.NGOAI_TRU;
            assertEquals(expectedType, order.treatmentType());
            assertNull(order.destinationVisitId());
            assertTrue(intake.list(auth).valueOrThrow().stream().noneMatch(item -> item.sourceVisitId() == id));
            Integer chosenRoom = inpatient ? null : roomB;
            var accepted = intake.accept(id, chosenRoom, receiver).valueOrThrow();
            var child = services.examQueue().getVisitDetail(accepted.visitId()).orElseThrow();
            assertEquals(target, child.getMaKhoa());
            assertEquals(patient, child.getMaBenhNhan());
            assertEquals(expectedType, child.getHinhThucDieuTri());
            assertEquals(TrangThaiLuotKham.CHO_KHAM, child.getTrangThai());
            assertEquals(chosenRoom, child.getMaPhongKham());
            assertEquals("Chẩn đoán QA", child.getChanDoans().get(0).getChanDoanText());
            assertEquals("SO_BO", child.getChanDoans().get(0).getLoaiChanDoan());
            assertTrue(services.examQueue().getTodayQueue(facility, doctorB, "DOCTOR", target, 0).stream()
                    .anyMatch(item -> item.visitId() == accepted.visitId()));
            assertTrue(services.startExam().handle(new StartKhamCommand(accepted.visitId(), doctorB, receiver)).isSuccess());
            var sourceRow = services.examQueue().getVisitDetail(id).orElseThrow();
            assertTrue(sourceRow.isEmrLocked());
            assertEquals(source, sourceRow.getMaKhoa());
            assertNoDoubleCharge(accepted.visitId());
        }
    }

    @Test void concurrentConfirmationOnlyCreatesOneDestinationVisitAndBlocksSourceRedisposition() throws Exception {
        int id = visit("DANG_KHAM");
        assertNull(save(id, complete(id, HuongXuTri.NHAP_VIEN_NOI_TRU, null, target, null, null), null));
        var intake = services.treatmentIntake();
        var pool = Executors.newFixedThreadPool(2);
        try {
            var first = pool.submit(() -> intake.accept(id, null, receiver).valueOrThrow());
            var second = pool.submit(() -> intake.accept(id, null, receiver).valueOrThrow());
            var a = first.get(15, TimeUnit.SECONDS);
            var b = second.get(15, TimeUnit.SECONDS);
            assertEquals(a, b);
            assertEquals(a.visitId(), intake.list(receiver).valueOrThrow().stream()
                    .filter(item -> item.sourceVisitId() == id).findFirst().orElseThrow().destinationVisitId());
            try (var c = qaConnection(); var ps = c.prepareStatement("SELECT COUNT(*) FROM LuotKham WHERE lyDoKham=?")) {
                ps.setString(1, "Tiếp nhận chỉ định từ lượt khám #" + id);
                try (var rows = ps.executeQuery()) {
                    assertTrue(rows.next());
                    assertEquals(1, rows.getInt(1));
                }
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(MoLaiBenhAnRepository.KetQuaMoLai.DA_TIEP_NHAN_DIEU_TRI,
                MoLaiBenhAnRepository.reopen(id, auth, MoLaiBenhAnRepository.CheDo.XU_TRI_LAI));
    }

    @Test void rejectsWrongRoomWrongDepartmentAndExpiredSessionThenWithdrawsPendingOrderOnReopen() throws Exception {
        int id = visit("DANG_KHAM");
        var intake = services.treatmentIntake();
        assertNull(save(id, complete(id, HuongXuTri.CHO_VE_TOA, null, target, null, null), null));
        assertEquals("ROOM_UNAVAILABLE", intake.accept(id, roomA, receiver).getErrorCode().orElseThrow());
        assertEquals("INTAKE_UNAVAILABLE", intake.accept(id, null, auth).getErrorCode().orElseThrow());
        var invalidSession = new PhanQuyenNguCanh(doctorB, auth.roleId(), "DOCTOR", facility, target, UUID.randomUUID());
        assertEquals("AUTHORIZATION_DENIED", intake.accept(id, null, invalidSession).getErrorCode().orElseThrow());
        assertEquals(MoLaiBenhAnRepository.KetQuaMoLai.DA_MO,
                MoLaiBenhAnRepository.reopen(id, auth, MoLaiBenhAnRepository.CheDo.XU_TRI_LAI));
        assertTrue(intake.list(receiver).valueOrThrow().stream().noneMatch(item -> item.sourceVisitId() == id));
        assertEquals("INTAKE_UNAVAILABLE", intake.accept(id, null, receiver).getErrorCode().orElseThrow());
        assertNull(save(id, complete(id, HuongXuTri.NHAP_VIEN_NOI_TRU, null, target, null, null), null));
        assertEquals(HinhThucDieuTri.NOI_TRU, intake.list(receiver).valueOrThrow().stream()
                .filter(item -> item.sourceVisitId() == id).findFirst().orElseThrow().treatmentType());
    }

    private static void assertNoDoubleCharge(int id) throws Exception {
        try (var c = qaConnection(); var ps = c.prepareStatement("""
                SELECT l.maDichVuKham, (SELECT COUNT(*) FROM HoaDon h WHERE h.maLuotKham=l.id) AS invoiceCount
                FROM LuotKham l WHERE l.id=?
                """)) {
            ps.setInt(1, id);
            try (var rows = ps.executeQuery()) {
                assertTrue(rows.next());
                assertNull(rows.getObject(1));
                assertEquals(0, rows.getInt(2));
            }
        }
    }

    @Test void dropoutDeathAndExternalReferralSaveTheirOwnOutcome() throws Exception {
        for (var direction : List.of(HuongXuTri.BO_KHAM, HuongXuTri.TU_VONG, HuongXuTri.CHUYEN_TUYEN_TREN)) {
            int id = visit("DANG_KHAM");
            assertNull(save(id, complete(id, direction, null, null, "Cơ sở nhận QA", "Lý do QA"), null));
            var row = services.examQueue().getVisitDetail(id).orElseThrow();
            assertEquals(direction, row.getHuongXuTri());
            assertEquals(direction == HuongXuTri.BO_KHAM ? TrangThaiLuotKham.DA_HUY : TrangThaiLuotKham.HOAN_THANH,
                    row.getTrangThai());
            assertEquals(direction != HuongXuTri.BO_KHAM, row.isEmrLocked());
            assertNull(row.getNgayHenTaiKham());
            if (direction == HuongXuTri.TU_VONG) assertEquals(KetQuaDieuTri.TU_VONG, row.getKetQuaDieuTri());
            if (direction == HuongXuTri.CHUYEN_TUYEN_TREN) {
                assertEquals("Chuyển tuyến - Cơ sở nhận QA", row.getHuongDieuTri());
                assertEquals("Lý do QA", row.getLyDoChuyenTuyen());
            }
        }
    }

    @Test void rejectedDispositionRollsBackStartAndDiagnosis() throws Exception {
        int id = visit("CHO_KHAM");
        assertEquals("Vui lòng chọn khoa điều trị đang hoạt động trong cơ sở.",
                save(id, complete(id, HuongXuTri.NHAP_VIEN_NOI_TRU, null, outside, null, null), null));
        var row = services.examQueue().getVisitDetail(id).orElseThrow();
        assertEquals(TrangThaiLuotKham.CHO_KHAM, row.getTrangThai());
        assertNull(row.getThoiGianBatDauKham());
        assertTrue(row.getChanDoans().isEmpty());
        assertNotNull(save(id, complete(id, HuongXuTri.CHUYEN_TUYEN_TREN, null, null, "", ""), null));
        assertNotNull(save(id, complete(id, HuongXuTri.CAP_GIAY_TO, null, null, "", ""), null));
        assertTrue(services.examQueue().getVisitDetail(id).orElseThrow().getChanDoans().isEmpty());
    }

    @Test void waitingForLabBlocksCompletionAndRoomTransferWithoutChangingTheVisit() throws Exception {
        int id = visit("CHO_CLS");
        assertTrue(save(id, complete(id, HuongXuTri.CHO_VE_TOA, null, null, null, null), null)
                .contains("đang chờ cận lâm sàng"));
        assertTrue(save(id, null, new TransferLuotKhamCommand(id, roomB, TransferLyDoMa.CLINICAL_SPECIALTY_REFERRAL,
                "Lý do QA", auth)).contains("đang chờ cận lâm sàng"));
        var row = services.examQueue().getVisitDetail(id).orElseThrow();
        assertEquals(TrangThaiLuotKham.CHO_CLS, row.getTrangThai());
        assertEquals(roomA, row.getMaPhongKham());
        assertTrue(row.getChanDoans().isEmpty());
    }

    @Test void historicalLookupChecksExactPatientAndScopeAndReadsOlderCompletedVisits() throws Exception {
        int id = visit("HOAN_THANH");
        try (var c = qaConnection()) {
            execute(c, "UPDATE LuotKham SET ngayKham=?,maBacSi=? WHERE id=?", LocalDate.now().minusYears(1), doctorB, id);
        }
        var row = services.examQueue().getHistoricalVisit(patient, id, auth).orElseThrow();
        assertEquals(id, row.visitId());
        assertEquals(patient, row.patientId());
        assertTrue(services.examQueue().getHistoricalVisit(patient + 999, id, auth).isEmpty());
        assertTrue(services.examQueue().getHistoricalVisit(patient, id, receiver).isEmpty());
    }

    private static String save(int id, CompleteKhamCommand command, TransferLuotKhamCommand transfer) {
        var diagnosis = new AddChanDoanCommand(id, doctorA, null, "Chẩn đoán QA", true, "XAC_DINH", auth);
        return KhamBenhCompositionRoot.completeDispositionWithAutoStart(
                services, diagnosis, List.of(), null, command, transfer, command != null);
    }

    private static CompleteKhamCommand complete(int id, HuongXuTri direction, LocalDate date,
            Integer department, String destination, String reason) {
        boolean admission = direction == HuongXuTri.NHAP_VIEN_NOI_TRU;
        String indication = department != null && !admission ? "Điều trị ngoại trú" : null;
        return new CompleteKhamCommand(id, doctorA, KetQuaDieuTri.DO_GIAM, direction, "Lời dặn QA", date, null,
                admission ? HinhThucDieuTri.NOI_TRU : HinhThucDieuTri.NGOAI_TRU, indication, null, auth)
                .withDestination(department, destination, reason);
    }

    private static int visit(String status) throws Exception {
        try (var c = qaConnection()) {
            return insert(c, """
                    INSERT LuotKham(maBenhNhan,maCoSo,maKhoa,maPhongKham,maBacSi,trangThai,ngayHenTaiKham,huongDieuTri,soNgayNghiHuongBHXH)
                    OUTPUT inserted.id VALUES(?,?,?,?,?,?,CAST(GETDATE()+14 AS DATE),N'Chỉ định cũ',5)
                    """, patient, facility, source, roomA, doctorA, status);
        }
    }

    private static int doctor(Connection c, String suffix, int department) throws Exception {
        int id = insert(c, "INSERT NhanVien(maNhanVien,ho,ten,username) OUTPUT inserted.id VALUES(?,N'Bác sĩ',?,?)",
                "QA-" + suffix, suffix, "qa." + suffix);
        execute(c, "INSERT PhanQuyenCoSo(maNhanVien,maCoSo) VALUES(?,?)", id, facility);
        execute(c, "INSERT NhanVienKhoa(maNhanVien,maKhoa) VALUES(?,?)", id, department);
        return id;
    }

    private static Connection qaConnection() throws Exception {
        var c = SqlConnection.getConnection();
        if (DATABASE.equals(c.getCatalog())) return c;
        c.close();
        throw new IllegalStateException("Chỉ ghi dữ liệu trong CSDL QA.");
    }

    private static void applySchema(Connection c, String resource) throws Exception {
        try (var stream = SqlConnection.class.getClassLoader().getResourceAsStream("migrations/" + resource);
             var statement = c.createStatement()) {
            assertNotNull(stream);
            for (String batch : new String(stream.readAllBytes(), StandardCharsets.UTF_8).split("(?m)^GO\\s*$")) {
                if (!batch.isBlank()) statement.execute(batch);
            }
        }
    }

    private static int insert(Connection c, String sql, Object... values) throws Exception {
        try (var statement = c.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
            try (var rows = statement.executeQuery()) {
                assertTrue(rows.next());
                return rows.getInt(1);
            }
        }
    }

    private static void execute(Connection c, String sql, Object... values) throws Exception {
        try (var statement = c.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
            statement.executeUpdate();
        }
    }
}
