package vn.clinicmanagement.infrastructure.persistence.dicu;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;
import vn.clinicmanagement.application.billing.get.GetHoaDonTheoLuotKhamHandler;
import vn.clinicmanagement.application.billing.get.GetHoaDonTheoLuotKhamQuery;
import vn.clinicmanagement.infrastructure.persistence.khambenh.LuotKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.HoaDonRepository;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.MaPhanHeQuyen;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Runs against a newly created database. Never migrates the configured application database. */
@EnabledIfSystemProperty(named = "clinic.sqlserver.v56.enabled", matches = "true")
class MaTranPhanQuyenV56SqlServerTest {
    private static final String V55 = "migrations/V55__Dong_Bo_Phan_Quyen_Theo_Ma_Tran.sql";
    private static final String V57 = "migrations/V57__Phan_Quyen_Lich_Hen_Va_Doc_Vien_Phi.sql";
    private static final String V56 = "migrations/V56__Grant_Admin_HR_Profile_View.sql";

    @Test
    void migratesFreshDatabasePreservesDenialsAndCanRunAgain() throws Exception {
        Properties props = new Properties();
        try (var input = Files.newInputStream(Path.of("..", "db.properties"))) {
            props.load(input);
        }
        String base = System.getenv().getOrDefault("DB_URL", props.getProperty("db.url"));
        assertFalse(System.getenv().containsKey("DB_CONNECTION_STRING"));
        assertTrue(base.matches("(?is).*;databaseName=[^;]+.*"));
        String user = System.getenv().getOrDefault("DB_USERNAME", props.getProperty("db.username"));
        String password = System.getenv().getOrDefault("DB_PASSWORD", props.getProperty("db.password"));
        String database = "clinic_test_v56_" + UUID.randomUUID().toString().replace("-", "");
        String master = base.replaceAll("(?i)databaseName=[^;]+", "databaseName=master");
        String target = base.replaceAll("(?i)databaseName=[^;]+", "databaseName=" + database);
        try (var admin = DriverManager.getConnection(master, user, password); var statement = admin.createStatement()) {
            statement.execute("CREATE DATABASE [" + database + "]");
            try {
                SqlConnection.configure(target, user, password);
                var field = CoSoDuLieuDiCuChay.class.getDeclaredField("DI_CU_CAC_TEP");
                field.setAccessible(true);
                try (var connection = SqlConnection.getConnection(); var sql = connection.createStatement()) {
                    assertEquals(database, connection.getCatalog());
                    connection.setAutoCommit(false);
                    sql.execute("CREATE TABLE dbo.__schema_migrations (id INT IDENTITY PRIMARY KEY, "
                            + "script_name NVARCHAR(255) UNIQUE, installed_on DATETIME2 DEFAULT GETDATE(), "
                            + "execution_time_ms BIGINT, success BIT)");
                    connection.commit();
                    for (String script : (String[]) field.get(null)) {
                        if (script.equals(V55)) break;
                        CoSoDuLieuDiCuChay.executeMigration(connection, script.substring("migrations/".length()), read(script), 0);
                    }
                    sql.executeUpdate("INSERT dbo.MaTranPhanQuyen(maVaiTro,phanHe,hanhDong,phamViDuLieu,duocPhep) "
                            + "SELECT id,'TIEP_DON','TIEP_DON_TOAN_CO_SO','KHOA_PHONG',0 FROM dbo.VaiTro "
                            + "WHERE tenVaiTro='RECEPTIONIST' AND isDeleted=0");
                    connection.commit();
                }
                Map<Integer, String> before;
                try (var connection = SqlConnection.getConnection()) { before = snapshot(connection); }
                try (var connection = SqlConnection.getConnection()) {
                    connection.setAutoCommit(false);
                    for (String script : java.util.List.of(V55, V56)) {
                        CoSoDuLieuDiCuChay.executeMigration(connection, script.substring("migrations/".length()), read(script), 0);
                    }
                }
                try (var connection = SqlConnection.getConnection(); var sql = connection.createStatement()) {
                    Map<Integer, String> after = snapshot(connection);
                    assertTrue(after.size() > before.size(), "V56 must add explicit grants");
                    before.forEach((id, value) -> assertEquals(value, after.get(id), "Existing grant " + id));
                    try (var rows = sql.executeQuery("SELECT m.duocPhep FROM dbo.MaTranPhanQuyen m JOIN dbo.VaiTro v ON v.id=m.maVaiTro "
                            + "WHERE v.tenVaiTro='RECEPTIONIST' AND m.phanHe='TIEP_DON' AND m.hanhDong='TIEP_DON_TOAN_CO_SO' AND m.isDeleted=0")) {
                        assertTrue(rows.next());
                        assertFalse(rows.getBoolean(1), "Existing denial must be preserved");
                        assertFalse(rows.next());
                    }
                    try (var rows = sql.executeQuery("SELECT m.duocPhep FROM dbo.MaTranPhanQuyen m JOIN dbo.VaiTro v ON v.id=m.maVaiTro "
                            + "WHERE v.tenVaiTro='ADMIN' AND m.phanHe='NHAN_SU' AND m.hanhDong='XEM' AND m.isDeleted=0")) {
                        assertTrue(rows.next(), "ADMIN must receive the HR view grant required to open personnel management");
                        assertTrue(rows.getBoolean(1));
                        assertFalse(rows.next(), "ADMIN must have exactly one active HR view grant");
                    }
                    try (var rows = sql.executeQuery("SELECT m.phanHe,m.hanhDong,m.id FROM dbo.MaTranPhanQuyen m WHERE m.isDeleted=0")) {
                        while (rows.next()) {
                            String module = rows.getString(1);
                            assertTrue(MaPhanHeQuyen.isMaChuan(module), module);
                            if (!before.containsKey(rows.getInt(3))) {
                                assertTrue(HanhDongQuyen.tuMa(rows.getString(2)).apDungCho(module), module + "/" + rows.getString(2));
                            }
                        }
                    }
                    sql.execute(read(V56));
                    assertEquals(after, snapshot(connection), "Repeating V56 must not change the permission matrix");
                }
                assertTrue(CoSoDuLieuDiCuChay.runMigrations(), "V57 must run on a database at V56");
                try (var connection = SqlConnection.getConnection(); var sql = connection.createStatement()) {
                    verifyMatrixV58(connection);
                    var matrixBefore = snapshot(connection);
                    CoSoDuLieuDiCuChay.executeSqlScript(connection, read("migrations/V58__Dong_Bo_Ma_Tran_52_Dong.sql"));
                    assertEquals(matrixBefore, snapshot(connection), "V58 must be idempotent");
                    sql.executeUpdate("INSERT dbo.NhanVienVaiTro(maNhanVien,maVaiTro) VALUES (1,3),(1,5)");
                    sql.executeUpdate("""
                            INSERT dbo.BenhNhan(maBenhNhanFormat,ho,ten,ngaySinh,gioiTinh)
                            VALUES ('BN-V57-TEST',N'Kiểm',N'Thử','2000-01-01','M')
                            """);
                    sql.executeUpdate("""
                            INSERT dbo.LichHen(maBenhNhan,maBacSi,maCoSo,maKhoa,thoiGianBatDau,thoiGianKetThuc)
                            SELECT id,2,1,2,'2030-01-01T08:00:00','2030-01-01T08:30:00'
                            FROM dbo.BenhNhan WHERE maBenhNhanFormat='BN-V57-TEST'
                            UNION ALL
                            SELECT id,1,1,1,'2030-01-01T09:00:00','2030-01-01T09:30:00'
                            FROM dbo.BenhNhan WHERE maBenhNhanFormat='BN-V57-TEST'
                            """);
                    verifyFlows(connection);
                }
                assertTrue(CoSoDuLieuDiCuChay.runMigrations(), "Migration runner must also be repeatable");
            } finally {
                SqlConnection.configure(null, null, null);
                statement.execute("ALTER DATABASE [" + database + "] SET SINGLE_USER WITH ROLLBACK IMMEDIATE");
                statement.execute("DROP DATABASE [" + database + "]");
            }
        }
    }

    private static void verifyFlows(Connection connection) throws Exception {
        var receptionist = new PhanQuyenNguCanh(1, 3, "RECEPTIONIST", 1, 1, UUID.randomUUID());
        var doctor = new PhanQuyenNguCanh(2, 2, "DOCTOR", 1, 2, UUID.randomUUID());
        var cashier = new PhanQuyenNguCanh(1, 5, "CASHIER", 1, 1, UUID.randomUUID());
        var admin = new PhanQuyenNguCanh(1, 1, "ADMIN", 1, 1, UUID.randomUUID());
        var contexts = java.util.List.of(receptionist, doctor, cashier, admin);
        var jdbc = new JdbcConnectionProvider(new JdbcGiaoDichQuanLy());
        var quyen = new PhanQuyenDichVu(id -> contexts.stream().filter(c -> c.idPhien().equals(id))
                .findFirst().map(c -> new ITraCuuPhienHoatDong.ActiveSession(c.idPhien(), c.idNhanVien(), c.idVaiTro(),
                        c.maVaiTro(), c.idCoSo(), c.idKhoa(), true, true, true)),
                new NhanVienRepository(jdbc), new HeThongRepository(jdbc));
        var lichHen = UngDungHandlerFactory.getLichHenTiepDonHandler();
        lichHen.ganPhanQuyen(quyen);
        var ngay = java.time.LocalDate.of(2030, 1, 1);
        lichHen.ganNguCanhHienTai(() -> doctor);
        var cuaBacSi = lichHen.getDanhSachLichHen(ngay, ngay, null, 1);
        assertEquals(1, cuaBacSi.size());
        var id = cuaBacSi.get(0).id();
        assertThrows(SecurityException.class, () -> lichHen.confirmLichHen(id, 1, 2));
        lichHen.ganNguCanhHienTai(() -> receptionist);
        assertEquals(2, lichHen.getDanhSachLichHen(ngay, ngay, null, 1).size());
        assertThrows(SecurityException.class, () -> lichHen.confirmLichHen(id, 2, 1));
        lichHen.confirmLichHen(id, 1, 1);
        lichHen.cancelLichHen(id, 1, 1, "Kiểm thử V57");
        try (var sql = connection.prepareStatement("SELECT trangThai, ghiChuHuy, isDeleted FROM dbo.LichHen WHERE id=?")) {
            sql.setInt(1, id);
            try (var rows = sql.executeQuery()) {
                assertTrue(rows.next());
                assertEquals("DA_HUY", rows.getString(1));
                assertEquals("Kiểm thử V57", rows.getString(2));
                assertFalse(rows.getBoolean(3));
            }
        }
        assertEquals(PhamViDuLieu.CO_SO, quyen.getPhamViDuLieu(cashier, "VIEN_PHI", HanhDongQuyen.XEM_HANG_DOI).orElseThrow());
        assertEquals(PhamViDuLieu.PHAN_CONG, quyen.getPhamViDuLieu(doctor, "VIEN_PHI", HanhDongQuyen.XEM_HOA_DON).orElseThrow());
        assertTrue(quyen.getPhamViDuLieu(doctor, "VIEN_PHI", HanhDongQuyen.XEM_CONG_NO).isEmpty());
        assertTrue(quyen.getPhamViDuLieu(cashier, "VIEN_PHI", HanhDongQuyen.DAO_GIAO_DICH).isEmpty());
        assertTrue(quyen.getPhamViDuLieu(admin, "NHAN_SU", HanhDongQuyen.XEM).isPresent());
        var report = new vn.clinicmanagement.application.reports.handler.DuLieuPhieuBaoCaoHandler(
                new vn.clinicmanagement.infrastructure.persistence.baocao.PhieuBaoCaoRepository());
        report.ganPhanQuyen(quyen);
        var range = new vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.TruyVan(
                java.time.LocalDateTime.of(2030,1,1,0,0), java.time.LocalDateTime.of(2030,1,2,0,0), 1, null);
        var appointment = vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.Loai.LICH_HEN;
        report.ganNguCanhHienTai(() -> doctor);
        assertEquals(1, report.loadDuLieuBaoCao(range, appointment).size());
        report.ganNguCanhHienTai(() -> receptionist);
        assertEquals(2, report.loadDuLieuBaoCao(range, appointment).size());
        report.ganNguCanhHienTai(() -> cashier);
        assertThrows(SecurityException.class, () -> report.loadDuLieuBaoCao(range, appointment));
        kiemTraHoaDonTheoPhanCong(connection, jdbc, quyen, doctor, cashier);
        if (Boolean.getBoolean("clinic.sqlserver.v58.enabled")) {
            kiemTraPhamViMoi(connection, jdbc, quyen, doctor, cashier, admin);
        }
    }

    private static void kiemTraHoaDonTheoPhanCong(Connection connection, JdbcConnectionProvider jdbc,
            PhanQuyenDichVu quyen, PhanQuyenNguCanh doctor, PhanQuyenNguCanh cashier) throws Exception {
        try (var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    INSERT dbo.LuotKham(maBenhNhan,maBacSi,maCoSo,maKhoa)
                    SELECT id,2,1,2 FROM dbo.BenhNhan WHERE maBenhNhanFormat='BN-V57-TEST'
                    UNION ALL
                    SELECT id,1,1,1 FROM dbo.BenhNhan WHERE maBenhNhanFormat='BN-V57-TEST'
                    """);
            statement.executeUpdate("""
                    INSERT dbo.HoaDon(soHoaDon,maLuotKham,maBenhNhan,maCoSo)
                    SELECT CONCAT('VP-V57-',lk.id),lk.id,lk.maBenhNhan,lk.maCoSo
                    FROM dbo.LuotKham lk JOIN dbo.BenhNhan bn ON bn.id=lk.maBenhNhan WHERE bn.maBenhNhanFormat='BN-V57-TEST'
                    """);
        }
        var doc = new GetHoaDonTheoLuotKhamHandler(new HoaDonRepository(jdbc), new LuotKhamRepository(jdbc),
                new KiemToanWriteRepository(jdbc, SqlConnection::getConnection));
        doc.ganPhanQuyen(quyen);
        int soLuot = 0;
        try (var sql = connection.createStatement(); var rows = sql.executeQuery("""
                SELECT lk.id,lk.maBacSi FROM dbo.LuotKham lk
                JOIN dbo.BenhNhan bn ON bn.id=lk.maBenhNhan WHERE bn.maBenhNhanFormat='BN-V57-TEST'
                """)) {
            while (rows.next()) {
                soLuot++;
                int id = rows.getInt(1);
                var ketQuaBacSi = doc.handle(new GetHoaDonTheoLuotKhamQuery(id, doctor, null));
                if (rows.getInt(2) == doctor.idNhanVien()) assertTrue(ketQuaBacSi.isSuccess());
                else assertEquals("AUTHORIZATION_DENIED", ketQuaBacSi.getErrorCode().orElseThrow());
                assertTrue(doc.handle(new GetHoaDonTheoLuotKhamQuery(id, cashier, null)).isSuccess());
            }
        }
        assertEquals(2, soLuot);
    }

    private static void verifyMatrixV58(Connection connection) throws Exception {
        var pattern = java.util.regex.Pattern.compile("\\('([^']+)','([^']+)','([^']+)','([^']+)',([01])\\)");
        var matcher = pattern.matcher(read("migrations/V58__Dong_Bo_Ma_Tran_52_Dong.sql"));
        int count = 0;
        try (var ps = connection.prepareStatement("""
                SELECT m.phamViDuLieu,m.duocPhep FROM dbo.MaTranPhanQuyen m
                JOIN dbo.VaiTro v ON v.id=m.maVaiTro AND v.isDeleted=0
                WHERE v.tenVaiTro=? AND m.phanHe=? AND m.hanhDong=? AND m.isDeleted=0
                """)) {
            while (matcher.find()) {
                count++;
                String role=matcher.group(1), module=matcher.group(2), action=matcher.group(3), scope=matcher.group(4);
                boolean allowed=matcher.group(5).equals("1");
                if (allowed) assertTrue(HanhDongQuyen.tuMa(action).hoTroPhamVi(module, PhamViDuLieu.valueOf(scope)),
                        "Unsupported scope " + role + "/" + module + "/" + action + "/" + scope);
                ps.setString(1,role); ps.setString(2,module); ps.setString(3,action);
                try (var rs=ps.executeQuery()) {
                    assertTrue(rs.next(), "Missing " + role + "/" + module + "/" + action);
                    assertEquals(scope,rs.getString(1)); assertEquals(allowed,rs.getBoolean(2));
                    assertFalse(rs.next(), "Duplicate permission");
                }
            }
        }
        assertEquals(480,count);
    }

    private static void kiemTraPhamViMoi(Connection connection, JdbcConnectionProvider jdbc,
            PhanQuyenDichVu quyen, PhanQuyenNguCanh doctor, PhanQuyenNguCanh cashier,
            PhanQuyenNguCanh admin) throws Exception {
        assertTrue(connection.getCatalog().startsWith("clinic_test_v56_"));
        var audit = new KiemToanWriteRepository(jdbc, SqlConnection::getConnection);
        var visits = new LuotKhamRepository(jdbc);
        var clinical = new vn.clinicmanagement.application.examination.get.GetLuotKhamChiTietHandler(visits, audit);
        clinical.ganPhanQuyen(quyen);
        int soLuot = 0;
        try (var sql = connection.createStatement(); var rows = sql.executeQuery("""
                SELECT lk.id,lk.maBacSi FROM dbo.LuotKham lk
                JOIN dbo.BenhNhan bn ON bn.id=lk.maBenhNhan WHERE bn.maBenhNhanFormat='BN-V57-TEST'
                """)) {
            while (rows.next()) {
                soLuot++;
                var result = clinical.handle(new vn.clinicmanagement.application.examination.get.GetLuotKhamChiTietQuery(rows.getInt(1), doctor));
                if (rows.getInt(2) == doctor.idNhanVien()) assertTrue(result.isSuccess());
                else assertEquals("AUTH_ACCESS_DENIED", result.getErrorCode().orElseThrow());
            }
        }
        assertEquals(2, soLuot);
        int khoDuocGiao;
        try (var sql = connection.createStatement(); var rows = sql.executeQuery("""
                INSERT dbo.Kho(maCoSo,tenKho,loaiKho,trangThai,maNguoiPhuTrach)
                OUTPUT inserted.id VALUES (1,N'Kho V58 kiểm thử','KHO_LE','HOAT_DONG',1)
                """)) {
            assertTrue(rows.next());
            khoDuocGiao = rows.getInt(1);
        }
        var kho = new vn.clinicmanagement.infrastructure.persistence.kho.tonkho.KhoRepository(jdbc);
        assertTrue(kho.isKhoDuocGiao(khoDuocGiao,1,1,1));
        assertFalse(kho.isKhoDuocGiao(khoDuocGiao,1,2,2));
        assertFalse(kho.isKhoDuocGiao(khoDuocGiao,999,1,1));
        try (var sql = connection.prepareStatement("UPDATE dbo.Kho SET trangThai='NGUNG_HOAT_DONG' WHERE id=?")) {
            sql.setInt(1,khoDuocGiao);
            sql.executeUpdate();
        }
        assertFalse(kho.isKhoDuocGiao(khoDuocGiao,1,1,1));
        var baoCao = new vn.clinicmanagement.application.reports.get.GetLuotKhamThongKeHandler(
                new vn.clinicmanagement.infrastructure.persistence.baocao.ThongKeBaoCaoRepository());
        baoCao.ganPhanQuyen(quyen);
        var today = java.time.LocalDate.now();
        var khoa = baoCao.handle(new vn.clinicmanagement.application.reports.get.GetLuotKhamThongKeQuery(
                "DOCTOR",today,today,null,null,doctor,null));
        assertEquals(1, khoa.valueOrThrow().getTotalVisits());
        var coSo = baoCao.handle(new vn.clinicmanagement.application.reports.get.GetLuotKhamThongKeQuery(
                "ADMIN",today,today,null,null,admin,null));
        assertEquals(2, coSo.valueOrThrow().getTotalVisits());
        var saiCoSo = baoCao.handle(new vn.clinicmanagement.application.reports.get.GetLuotKhamThongKeQuery(
                "ADMIN",today,today,999,null,admin,null));
        assertEquals("AUTHZ_DENIED", saiCoSo.getErrorCode().orElseThrow());
        assertTrue(quyen.getPhamViDuLieu(cashier, "NHAN_SU", HanhDongQuyen.XEM).isEmpty());
        assertEquals(PhamViDuLieu.CA_NHAN,
                quyen.getPhamViDuLieu(cashier,"NHAN_SU",HanhDongQuyen.XEM_DU_LIEU_CA_NHAN).orElseThrow());
        try (var sql = connection.createStatement()) {
            sql.executeUpdate("""
                    UPDATE dbo.MaTranPhanQuyen SET duocPhep=0 WHERE maVaiTro=2
                    AND phanHe='BENH_AN_DIEN_TU' AND hanhDong='XEM' AND isDeleted=0
                    """);
        }
        assertTrue(quyen.getPhamViDuLieu(doctor, "BENH_AN_DIEN_TU", HanhDongQuyen.XEM).isEmpty());
    }

    private static String read(String path) throws Exception {
        try (var input = MaTranPhanQuyenV56SqlServerTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(input, path);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Map<Integer, String> snapshot(Connection connection) throws Exception {
        Map<Integer, String> result = new LinkedHashMap<>();
        try (var sql = connection.createStatement(); var rows = sql.executeQuery(
                "SELECT id,maVaiTro,phanHe,hanhDong,phamViDuLieu,duocPhep,isDeleted FROM dbo.MaTranPhanQuyen ORDER BY id")) {
            while (rows.next()) {
                result.put(rows.getInt(1), rows.getInt(2) + "|" + rows.getString(3) + "|" + rows.getString(4)
                        + "|" + rows.getString(5) + "|" + rows.getBoolean(6) + "|" + rows.getBoolean(7));
            }
        }
        return result;
    }
}
