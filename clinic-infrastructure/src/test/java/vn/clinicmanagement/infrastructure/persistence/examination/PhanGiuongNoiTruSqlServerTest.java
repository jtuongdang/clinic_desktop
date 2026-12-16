package vn.clinicmanagement.infrastructure.persistence.examination;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.infrastructure.persistence.*;

import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/** All fixtures live in a newly created QA database, removed after this class. */
@EnabledIfSystemProperty(named = "clinic.qa.beds.sql", matches = "true")
class PhanGiuongNoiTruSqlServerTest {
    private static final String DATABASE = "clinic_qa_beds_" + UUID.randomUUID().toString().replace("-", "");
    private static String originalUrl, username, password;
    private static int facility, department, otherFacility, otherDepartment, patient, actor;
    private static boolean created;
    private KhamBenhQueueActionsRepository repository;

    @BeforeAll static void createDatabase() throws Exception {
        var properties = new Properties();
        try (var input = SqlConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
            assertNotNull(input);
            properties.load(input);
        }
        originalUrl = System.getenv().getOrDefault("DB_URL", properties.getProperty("db.url"));
        username = System.getenv().getOrDefault("DB_USERNAME", properties.getProperty("db.username"));
        password = System.getenv().getOrDefault("DB_PASSWORD", properties.getProperty("db.password"));
        try (var c = SqlConnection.getConnection(); var statement = c.createStatement()) {
            statement.execute("CREATE DATABASE [" + DATABASE + "]");
            created = true;
        }
        String qaUrl = originalUrl.replaceAll("(?i)databaseName=[^;]*", "databaseName=" + DATABASE);
        assertNotEquals(originalUrl, qaUrl);
        SqlConnection.configure(qaUrl, username, password);
        try (var c = SqlConnection.getConnection()) {
            assertEquals(DATABASE, c.getCatalog());
            executeScript(c, resource("migrations/V1__Initial_Clinic_Schema.sql"));
            executeScript(c, resource("migrations/V47__Separate_Inpatient_Bed_Assignments.sql"));
            facility = insert(c, "INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES(N'QA giường A')");
            otherFacility = insert(c, "INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES(N'QA giường B')");
            department = insert(c, "INSERT Khoa(maCoSo,tenKhoa) OUTPUT inserted.id VALUES(?,N'QA Nội')", facility);
            otherDepartment = insert(c, "INSERT Khoa(maCoSo,tenKhoa) OUTPUT inserted.id VALUES(?,N'QA Nội B')", otherFacility);
            patient = insert(c, "INSERT BenhNhan(ho,ten,ngaySinh,gioiTinh) OUTPUT inserted.id VALUES(N'QA',N'Giường','1990-01-01','M')");
            actor = insert(c, "INSERT NhanVien(maNhanVien,ho,ten,username) OUTPUT inserted.id VALUES('QA-BED',N'QA',N'Admin','qa.bed')");
            int role = insert(c, "INSERT VaiTro(tenVaiTro) OUTPUT inserted.id VALUES('ADMIN')");
            execute(c, "INSERT NhanVienVaiTro(maNhanVien,maVaiTro) VALUES(?,?)", actor, role);
            execute(c, "INSERT PhanQuyenCoSo(maNhanVien,maCoSo) VALUES(?,?)", actor, facility);
        }
    }

    @AfterAll static void dropDatabase() throws Exception {
        SqlConnection.configure(originalUrl, username, password);
        if (created) {
            try (var c = SqlConnection.getConnection(); var statement = c.createStatement()) {
                statement.execute("ALTER DATABASE [" + DATABASE + "] SET SINGLE_USER WITH ROLLBACK IMMEDIATE");
                statement.execute("DROP DATABASE [" + DATABASE + "]");
            }
        }
    }

    @BeforeEach void reset() throws Exception {
        try (var c = SqlConnection.getConnection()) {
            assertEquals(DATABASE, c.getCatalog());
            execute(c, "DELETE PhanGiuongNoiTru");
            execute(c, "DELETE LuotKham");
        }
        repository = new KhamBenhQueueActionsRepository(new JdbcConnectionProvider(new JdbcGiaoDichQuanLy()));
    }

    @Test void assignmentPersistsSeparatelyAndKeepsClinicalSummary() throws Exception {
        int visit = visit(facility, department, "NOI_TRU");
        repository.assignInpatientBed(visit, facility, "Buồng 101", "g01", "Theo dõi", actor);
        repository.assignInpatientBed(visit, "Buồng 101", "G01", "Theo dõi", actor);
        var row = repository.listInpatientAdmissions(facility).get(0);
        assertEquals(String.valueOf(visit), row.visitCode());
        assertEquals("Buồng: Buồng 101 | Giường: G01 (Theo dõi)", row.bedAssignment());
        try (var c = SqlConnection.getConnection()) {
            assertEquals("Tóm tắt lâm sàng QA", text(c, "SELECT tomTatBenhAn FROM LuotKham WHERE id=?", visit));
            assertEquals("1", text(c, "SELECT COUNT(*) FROM PhanGiuongNoiTru WHERE maLuotKham=?", visit));
        }
    }

    @Test void occupiedBedIsRejectedUntilReleaseIncludingCompletedConsultation() throws Exception {
        int first = visit(facility, department, "NOI_TRU"), second = visit(facility, department, "NOI_TRU");
        repository.assignInpatientBed(first, facility, "Buồng 101", "G01", "", actor);
        try (var c = SqlConnection.getConnection()) {
            execute(c, "UPDATE LuotKham SET trangThai='HOAN_THANH' WHERE id=?", first);
        }
        assertThrows(IllegalStateException.class, () -> repository.assignInpatientBed(second, facility, " Buồng   101 ", "g01", "", actor));
        repository.releaseInpatientBed(first, facility, actor);
        repository.assignInpatientBed(second, facility, "Buồng 101", "G01", "", actor);
        assertTrue(repository.listInpatientAdmissions(facility).stream().filter(r -> r.visitId()==first).findFirst().orElseThrow().bedAssignment().isEmpty());
    }

    @Test void movingPatientFreesPreviousBedAndFailedMovePreservesAssignment() throws Exception {
        int first = visit(facility, department, "NOI_TRU"), second = visit(facility, department, "NOI_TRU");
        repository.assignInpatientBed(first, facility, "A", "1", "", actor);
        repository.assignInpatientBed(first, facility, "A", "2", "", actor);
        repository.assignInpatientBed(second, facility, "A", "1", "", actor);
        assertThrows(IllegalStateException.class, () -> repository.assignInpatientBed(first, facility, "A", "1", "", actor));
        assertTrue(repository.listInpatientAdmissions(facility).stream().filter(r -> r.visitId()==first).findFirst().orElseThrow().bedAssignment().endsWith("Giường: 2"));
    }

    @Test void rejectsWrongFacilityOutpatientInactiveActorAndInvalidInput() throws Exception {
        int outside = visit(otherFacility, otherDepartment, "NOI_TRU");
        int outpatient = visit(facility, department, "NGOAI_TRU");
        int inpatient = visit(facility, department, "NOI_TRU");
        assertThrows(IllegalStateException.class, () -> repository.assignInpatientBed(outside, facility, "A", "1", "", actor));
        assertThrows(IllegalStateException.class, () -> repository.assignInpatientBed(outside, otherFacility, "A", "1", "", actor));
        assertThrows(IllegalStateException.class, () -> repository.assignInpatientBed(outpatient, facility, "A", "1", "", actor));
        assertThrows(IllegalArgumentException.class, () -> repository.assignInpatientBed(inpatient, facility, " ", "1", "", actor));
        try (var c = SqlConnection.getConnection()) {
            execute(c, "UPDATE NhanVien SET hoatDong=0 WHERE id=?", actor);
            try {
                assertThrows(IllegalStateException.class, () -> repository.assignInpatientBed(inpatient, facility, "A", "1", "", actor));
            } finally { execute(c, "UPDATE NhanVien SET hoatDong=1 WHERE id=?", actor); }
        }
    }

    @Test void concurrentClaimsAllowExactlyOnePatient() throws Exception {
        int first = visit(facility, department, "NOI_TRU"), second = visit(facility, department, "NOI_TRU");
        var executor = Executors.newFixedThreadPool(2);
        var start = new CountDownLatch(1);
        try {
            var attempts = new ArrayList<Future<Boolean>>();
            for (int id : List.of(first, second)) {
                attempts.add(executor.submit(() -> {
                    start.await();
                    try { repository.assignInpatientBed(id, facility, "A", "1", "", actor); return true; }
                    catch (IllegalStateException ex) { return false; }
                }));
            }
            start.countDown();
            int successes = 0;
            for (var attempt : attempts) if (attempt.get(20, TimeUnit.SECONDS)) successes++;
            assertEquals(1, successes);
        } finally { executor.shutdownNow(); }
    }

    @Test void legacyAssignmentIsCopiedWithoutChangingSummary() throws Exception {
        int visit = visit(facility, department, "NOI_TRU");
        String legacy = "Buồng: Buồng 101 | Giường: G01 (Theo dõi)";
        try (var c = SqlConnection.getConnection()) {
            execute(c, "UPDATE LuotKham SET tomTatBenhAn=? WHERE id=?", legacy, visit);
            executeScript(c, resource("migrations/V47__Separate_Inpatient_Bed_Assignments.sql").split("(?m)^GO\\s*$", 2)[1]);
            assertEquals(legacy, text(c, "SELECT tomTatBenhAn FROM LuotKham WHERE id=?", visit));
        }
        assertEquals(legacy, repository.listInpatientAdmissions(facility).get(0).bedAssignment());
    }

    @Test void assignmentInsideAnExistingTransactionCanBeRolledBack() throws Exception {
        int visit = visit(facility, department, "NOI_TRU");
        var transactions = new JdbcGiaoDichQuanLy();
        var field = JdbcGiaoDichQuanLy.class.getDeclaredField("currentConnection");
        field.setAccessible(true);
        @SuppressWarnings("unchecked") var current = (ThreadLocal<Connection>) field.get(transactions);
        var nestedRepository = new KhamBenhQueueActionsRepository(new JdbcConnectionProvider(transactions));
        try (var c = SqlConnection.getConnection()) {
            c.setAutoCommit(false);
            current.set(c);
            try {
                nestedRepository.assignInpatientBed(visit, facility, "A", "1", "", actor);
                assertEquals("1", text(c, "SELECT COUNT(*) FROM PhanGiuongNoiTru"));
                c.rollback();
            } finally { current.remove(); }
        }
        try (var c = SqlConnection.getConnection()) {
            assertEquals("0", text(c, "SELECT COUNT(*) FROM PhanGiuongNoiTru"));
        }
    }

    private static int visit(int f, int d, String type) throws Exception {
        try (var c = SqlConnection.getConnection()) {
            return insert(c, "INSERT LuotKham(maBenhNhan,maCoSo,maKhoa,hinhThucDieuTri,trangThai,tomTatBenhAn) OUTPUT inserted.id VALUES(?,?,?,?,'DANG_KHAM',N'Tóm tắt lâm sàng QA')", patient, f, d, type);
        }
    }

    private static String resource(String path) throws Exception {
        try (var stream = SqlConnection.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(stream);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void executeScript(Connection c, String script) throws Exception {
        try (var ps = c.createStatement()) {
            for (String batch : script.split("(?m)^GO\\s*$")) if (!batch.isBlank()) ps.execute(batch);
        }
    }

    private static PreparedStatement statement(Connection c, String sql, Object... args) throws Exception {
        var ps = c.prepareStatement(sql);
        for (int i=0; i<args.length; i++) ps.setObject(i+1,args[i]);
        return ps;
    }

    private static int insert(Connection c, String sql, Object... args) throws Exception {
        try (var ps = statement(c, sql, args); var rows = ps.executeQuery()) { assertTrue(rows.next()); return rows.getInt(1); }
    }

    private static void execute(Connection c, String sql, Object... args) throws Exception {
        try (var ps = statement(c, sql, args)) { ps.executeUpdate(); }
    }

    private static String text(Connection c, String sql, Object... args) throws Exception {
        try (var ps = statement(c, sql, args); var rows = ps.executeQuery()) { assertTrue(rows.next()); return rows.getString(1); }
    }
}
