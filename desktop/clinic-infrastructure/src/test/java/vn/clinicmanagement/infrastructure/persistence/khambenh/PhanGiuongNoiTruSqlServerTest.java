package vn.clinicmanagement.infrastructure.persistence.khambenh;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.khambenh.hangdoi.KhamBenhThaoTacHangDoiRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/** All fixtures live in a newly created QA database, removed after this class. */
@EnabledIfSystemProperty(named = "clinic.qa.beds.sql", matches = "true")
class PhanGiuongNoiTruSqlServerTest {
    private static final String CSDL_THANH_VIEN = "clinic_qa_beds_" + UUID.randomUUID().toString().replace("-", "");
    private static String urlBanGoc, tenNguoiDungThanhVien, matKhauThanhVien;
    private static int coSoThanhVien, khoaThanhVien, khacCoSoThanhVien, khacKhoaThanhVien, benhNhanThanhVien, nguoiThucHienThanhVien;
    private static boolean daTao;
    private KhamBenhThaoTacHangDoiRepository khoLuuTruThanhVien;

    @BeforeAll static void createDatabase() throws Exception {
        var cacThuocTinh = new Properties();
        try (var dauVao = SqlConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
            assertNotNull(dauVao);
            cacThuocTinh.load(dauVao);
        }
        urlBanGoc = System.getenv().getOrDefault("DB_URL", cacThuocTinh.getProperty("db.url"));
        tenNguoiDungThanhVien = System.getenv().getOrDefault("DB_USERNAME", cacThuocTinh.getProperty("db.username"));
        matKhauThanhVien = System.getenv().getOrDefault("DB_PASSWORD", cacThuocTinh.getProperty("db.password"));
        try (var c = SqlConnection.getConnection(); var cauLenh = c.createStatement()) {
            cauLenh.execute("CREATE DATABASE [" + CSDL_THANH_VIEN + "]");
            daTao = true;
        }
        String qaUrl = urlBanGoc.replaceAll("(?i)databaseName=[^;]*", "databaseName=" + CSDL_THANH_VIEN);
        assertNotEquals(urlBanGoc, qaUrl);
        SqlConnection.configure(qaUrl, tenNguoiDungThanhVien, matKhauThanhVien);
        try (var c = SqlConnection.getConnection()) {
            assertEquals(CSDL_THANH_VIEN, c.getCatalog());
            executeScript(c, resource("migrations/V1__Initial_Clinic_Schema.sql"));
            executeScript(c, resource("migrations/V47__Separate_Inpatient_Bed_Assignments.sql"));
            coSoThanhVien = insert(c, "INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES(N'QA giường A')");
            khacCoSoThanhVien = insert(c, "INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES(N'QA giường B')");
            khoaThanhVien = insert(c, "INSERT Khoa(maCoSo,tenKhoa) OUTPUT inserted.id VALUES(?,N'QA Nội')", coSoThanhVien);
            khacKhoaThanhVien = insert(c, "INSERT Khoa(maCoSo,tenKhoa) OUTPUT inserted.id VALUES(?,N'QA Nội B')", khacCoSoThanhVien);
            benhNhanThanhVien = insert(c, "INSERT BenhNhan(ho,ten,ngaySinh,gioiTinh) OUTPUT inserted.id VALUES(N'QA',N'Giường','1990-01-01','M')");
            nguoiThucHienThanhVien = insert(c, "INSERT NhanVien(maNhanVien,ho,ten,username) OUTPUT inserted.id VALUES('QA-BED',N'QA',N'Admin','qa.bed')");
            int vaiTro = insert(c, "INSERT VaiTro(tenVaiTro) OUTPUT inserted.id VALUES('ADMIN')");
            execute(c, "INSERT NhanVienVaiTro(maNhanVien,maVaiTro) VALUES(?,?)", nguoiThucHienThanhVien, vaiTro);
            execute(c, "INSERT PhanQuyenCoSo(maNhanVien,maCoSo) VALUES(?,?)", nguoiThucHienThanhVien, coSoThanhVien);
        }
    }

    @AfterAll static void dropDatabase() throws Exception {
        SqlConnection.configure(urlBanGoc, tenNguoiDungThanhVien, matKhauThanhVien);
        if (daTao) {
            try (var c = SqlConnection.getConnection(); var cauLenh = c.createStatement()) {
                cauLenh.execute("ALTER DATABASE [" + CSDL_THANH_VIEN + "] SET SINGLE_USER WITH ROLLBACK IMMEDIATE");
                cauLenh.execute("DROP DATABASE [" + CSDL_THANH_VIEN + "]");
            }
        }
    }

    @BeforeEach void reset() throws Exception {
        try (var c = SqlConnection.getConnection()) {
            assertEquals(CSDL_THANH_VIEN, c.getCatalog());
            execute(c, "DELETE PhanGiuongNoiTru");
            execute(c, "DELETE LuotKham");
        }
        khoLuuTruThanhVien = new KhamBenhThaoTacHangDoiRepository(new JdbcConnectionProvider(new JdbcGiaoDichQuanLy()));
    }

    @Test void assignmentPersistsSeparatelyAndKeepsClinicalSummary() throws Exception {
        int luotKham = visit(coSoThanhVien, khoaThanhVien, "NOI_TRU");
        khoLuuTruThanhVien.setGiuongNoiTru(luotKham, coSoThanhVien, "Buồng 101", "g01", "Theo dõi", nguoiThucHienThanhVien);
        khoLuuTruThanhVien.setGiuongNoiTru(luotKham, "Buồng 101", "G01", "Theo dõi", nguoiThucHienThanhVien);
        var dong = khoLuuTruThanhVien.getDanhSachLuotNhapVien(coSoThanhVien).get(0);
        assertEquals(String.valueOf(luotKham), dong.maLuotKham());
        assertEquals("Buồng: Buồng 101 | Giường: G01 (Theo dõi)", dong.phanCongGiuong());
        try (var c = SqlConnection.getConnection()) {
            assertEquals("Tóm tắt lâm sàng QA", text(c, "SELECT tomTatBenhAn FROM LuotKham WHERE id=?", luotKham));
            assertEquals("1", text(c, "SELECT COUNT(*) FROM PhanGiuongNoiTru WHERE maLuotKham=?", luotKham));
        }
    }

    @Test void occupiedBedIsRejectedUntilReleaseIncludingCompletedConsultation() throws Exception {
        int dauTien = visit(coSoThanhVien, khoaThanhVien, "NOI_TRU"), thuHai = visit(coSoThanhVien, khoaThanhVien, "NOI_TRU");
        khoLuuTruThanhVien.setGiuongNoiTru(dauTien, coSoThanhVien, "Buồng 101", "G01", "", nguoiThucHienThanhVien);
        try (var c = SqlConnection.getConnection()) {
            execute(c, "UPDATE LuotKham SET trangThai='HOAN_THANH' WHERE id=?", dauTien);
        }
        assertThrows(IllegalStateException.class, () -> khoLuuTruThanhVien.setGiuongNoiTru(thuHai, coSoThanhVien, " Buồng   101 ", "g01", "", nguoiThucHienThanhVien));
        khoLuuTruThanhVien.releaseGiuongNoiTru(dauTien, coSoThanhVien, nguoiThucHienThanhVien);
        khoLuuTruThanhVien.setGiuongNoiTru(thuHai, coSoThanhVien, "Buồng 101", "G01", "", nguoiThucHienThanhVien);
        assertTrue(khoLuuTruThanhVien.getDanhSachLuotNhapVien(coSoThanhVien).stream().filter(r -> r.idLuotKham()==dauTien).findFirst().orElseThrow().phanCongGiuong().isEmpty());
    }

    @Test void movingPatientFreesPreviousBedAndFailedMovePreservesAssignment() throws Exception {
        int dauTien = visit(coSoThanhVien, khoaThanhVien, "NOI_TRU"), thuHai = visit(coSoThanhVien, khoaThanhVien, "NOI_TRU");
        khoLuuTruThanhVien.setGiuongNoiTru(dauTien, coSoThanhVien, "A", "1", "", nguoiThucHienThanhVien);
        khoLuuTruThanhVien.setGiuongNoiTru(dauTien, coSoThanhVien, "A", "2", "", nguoiThucHienThanhVien);
        khoLuuTruThanhVien.setGiuongNoiTru(thuHai, coSoThanhVien, "A", "1", "", nguoiThucHienThanhVien);
        assertThrows(IllegalStateException.class, () -> khoLuuTruThanhVien.setGiuongNoiTru(dauTien, coSoThanhVien, "A", "1", "", nguoiThucHienThanhVien));
        assertTrue(khoLuuTruThanhVien.getDanhSachLuotNhapVien(coSoThanhVien).stream().filter(r -> r.idLuotKham()==dauTien).findFirst().orElseThrow().phanCongGiuong().endsWith("Giường: 2"));
    }

    @Test void rejectsWrongFacilityOutpatientInactiveActorAndInvalidInput() throws Exception {
        int benNgoai = visit(khacCoSoThanhVien, khacKhoaThanhVien, "NOI_TRU");
        int ngoaiTru = visit(coSoThanhVien, khoaThanhVien, "NGOAI_TRU");
        int noiTru = visit(coSoThanhVien, khoaThanhVien, "NOI_TRU");
        assertThrows(IllegalStateException.class, () -> khoLuuTruThanhVien.setGiuongNoiTru(benNgoai, coSoThanhVien, "A", "1", "", nguoiThucHienThanhVien));
        assertThrows(IllegalStateException.class, () -> khoLuuTruThanhVien.setGiuongNoiTru(benNgoai, khacCoSoThanhVien, "A", "1", "", nguoiThucHienThanhVien));
        assertThrows(IllegalStateException.class, () -> khoLuuTruThanhVien.setGiuongNoiTru(ngoaiTru, coSoThanhVien, "A", "1", "", nguoiThucHienThanhVien));
        assertThrows(IllegalArgumentException.class, () -> khoLuuTruThanhVien.setGiuongNoiTru(noiTru, coSoThanhVien, " ", "1", "", nguoiThucHienThanhVien));
        try (var c = SqlConnection.getConnection()) {
            execute(c, "UPDATE NhanVien SET hoatDong=0 WHERE id=?", nguoiThucHienThanhVien);
            try {
                assertThrows(IllegalStateException.class, () -> khoLuuTruThanhVien.setGiuongNoiTru(noiTru, coSoThanhVien, "A", "1", "", nguoiThucHienThanhVien));
            } finally { execute(c, "UPDATE NhanVien SET hoatDong=1 WHERE id=?", nguoiThucHienThanhVien); }
        }
    }

    @Test void concurrentClaimsAllowExactlyOnePatient() throws Exception {
        int dauTien = visit(coSoThanhVien, khoaThanhVien, "NOI_TRU"), thuHai = visit(coSoThanhVien, khoaThanhVien, "NOI_TRU");
        var boThucThi = Executors.newFixedThreadPool(2);
        var batDau = new CountDownLatch(1);
        try {
            var cacLanThu = new ArrayList<Future<Boolean>>();
            for (int id : List.of(dauTien, thuHai)) {
                cacLanThu.add(boThucThi.submit(() -> {
                    batDau.await();
                    try { khoLuuTruThanhVien.setGiuongNoiTru(id, coSoThanhVien, "A", "1", "", nguoiThucHienThanhVien); return true; }
                    catch (IllegalStateException ex) { return false; }
                }));
            }
            batDau.countDown();
            int successes = 0;
            for (var lanThu : cacLanThu) if (lanThu.get(20, TimeUnit.SECONDS)) successes++;
            assertEquals(1, successes);
        } finally { boThucThi.shutdownNow(); }
    }

    @Test void legacyAssignmentIsCopiedWithoutChangingSummary() throws Exception {
        int luotKham = visit(coSoThanhVien, khoaThanhVien, "NOI_TRU");
        String cu = "Buồng: Buồng 101 | Giường: G01 (Theo dõi)";
        try (var c = SqlConnection.getConnection()) {
            execute(c, "UPDATE LuotKham SET tomTatBenhAn=? WHERE id=?", cu, luotKham);
            executeScript(c, resource("migrations/V47__Separate_Inpatient_Bed_Assignments.sql").split("(?m)^GO\\s*$", 2)[1]);
            assertEquals(cu, text(c, "SELECT tomTatBenhAn FROM LuotKham WHERE id=?", luotKham));
        }
        assertEquals(cu, khoLuuTruThanhVien.getDanhSachLuotNhapVien(coSoThanhVien).get(0).phanCongGiuong());
    }

    @Test void assignmentInsideAnExistingTransactionCanBeRolledBack() throws Exception {
        int luotKham = visit(coSoThanhVien, khoaThanhVien, "NOI_TRU");
        var quanLyGiaoDich = new JdbcGiaoDichQuanLy();
        var truong = JdbcGiaoDichQuanLy.class.getDeclaredField("hienTaiKetNoi");
        truong.setAccessible(true);
        @SuppressWarnings("unchecked") var hienTai = (ThreadLocal<Connection>) truong.get(quanLyGiaoDich);
        var khoLuuTruLong = new KhamBenhThaoTacHangDoiRepository(new JdbcConnectionProvider(quanLyGiaoDich));
        try (var c = SqlConnection.getConnection()) {
            c.setAutoCommit(false);
            hienTai.set(c);
            try {
                khoLuuTruLong.setGiuongNoiTru(luotKham, coSoThanhVien, "A", "1", "", nguoiThucHienThanhVien);
                assertEquals("1", text(c, "SELECT COUNT(*) FROM PhanGiuongNoiTru"));
                c.rollback();
            } finally { hienTai.remove(); }
        }
        try (var c = SqlConnection.getConnection()) {
            assertEquals("0", text(c, "SELECT COUNT(*) FROM PhanGiuongNoiTru"));
        }
    }

    private static int visit(int f, int d, String type) throws Exception {
        try (var c = SqlConnection.getConnection()) {
            return insert(c, "INSERT LuotKham(maBenhNhan,maCoSo,maKhoa,hinhThucDieuTri,trangThai,tomTatBenhAn) OUTPUT inserted.id VALUES(?,?,?,?,'DANG_KHAM',N'Tóm tắt lâm sàng QA')", benhNhanThanhVien, f, d, type);
        }
    }

    private static String resource(String path) throws Exception {
        try (var luong = SqlConnection.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(luong);
            return new String(luong.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void executeScript(Connection c, String script) throws Exception {
        try (var lenhTruyVan = c.createStatement()) {
            for (String lo : script.split("(?m)^GO\\s*$")) if (!lo.isBlank()) lenhTruyVan.execute(lo);
        }
    }

    private static PreparedStatement statement(Connection c, String sql, Object... args) throws Exception {
        var lenhTruyVan = c.prepareStatement(sql);
        for (int i=0; i<args.length; i++) lenhTruyVan.setObject(i+1,args[i]);
        return lenhTruyVan;
    }

    private static int insert(Connection c, String sql, Object... args) throws Exception {
        try (var lenhTruyVan = statement(c, sql, args); var cacDong = lenhTruyVan.executeQuery()) { assertTrue(cacDong.next()); return cacDong.getInt(1); }
    }

    private static void execute(Connection c, String sql, Object... args) throws Exception {
        try (var lenhTruyVan = statement(c, sql, args)) { lenhTruyVan.executeUpdate(); }
    }

    private static String text(Connection c, String sql, Object... args) throws Exception {
        try (var lenhTruyVan = statement(c, sql, args); var cacDong = lenhTruyVan.executeQuery()) { assertTrue(cacDong.next()); return cacDong.getString(1); }
    }
}
