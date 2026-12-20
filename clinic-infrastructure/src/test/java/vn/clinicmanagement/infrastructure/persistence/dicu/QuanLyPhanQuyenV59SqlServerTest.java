package vn.clinicmanagement.infrastructure.persistence.dicu;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.MatrixChange;
import vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.PermissionRow;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.*;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanSuRepository;
import static org.junit.jupiter.api.Assertions.*;

/** Chỉ chạy trên database mới có tên ngẫu nhiên. */
@EnabledIfSystemProperty(named = "clinic.sqlserver.v59.enabled", matches = "true")
class QuanLyPhanQuyenV59SqlServerTest {
    private static int number(Connection c, String sql) throws Exception {
        try (var s = c.createStatement(); var r = s.executeQuery(sql)) {
            assertTrue(r.next());
            return r.getInt(1);
        }
    }
    private static int insert(Connection c, String sql) throws Exception { return number(c, sql); }

    @Test void auditAndFacilityIsolation() throws Exception {
        Properties p = new Properties();
        try (var in = Files.newInputStream(Path.of("..", "db.properties"))) { p.load(in); }
        String url = System.getenv().getOrDefault("DB_URL", p.getProperty("db.url"));
        String user = System.getenv().getOrDefault("DB_USERNAME", p.getProperty("db.username"));
        String password = System.getenv().getOrDefault("DB_PASSWORD", p.getProperty("db.password"));
        assertFalse(System.getenv().containsKey("DB_CONNECTION_STRING"));
        assertTrue(url.matches("(?is).*;databaseName=[^;]+.*"));
        String name = "clinic_test_v59_" + UUID.randomUUID().toString().replace("-", "");
        String master = url.replaceAll("(?i)databaseName=[^;]+", "databaseName=master");
        String target = url.replaceAll("(?i)databaseName=[^;]+", "databaseName=" + name);
        try (var admin = DriverManager.getConnection(master, user, password); var ddl = admin.createStatement()) {
            ddl.execute("CREATE DATABASE [" + name + "]");
            try {
                SqlConnection.configure(target, user, password);
                assertTrue(CoSoDuLieuDiCuChay.runMigrations());
                var repo = new NhanSuRepository(new JdbcConnectionProvider(new JdbcGiaoDichQuanLy()));
                int role, facility, employee, foreignDept, localDept;
                try (var c = SqlConnection.getConnection()) {
                    assertEquals(name, c.getCatalog());
                    role = number(c, "SELECT id FROM dbo.VaiTro WHERE tenVaiTro='ADMIN' AND isDeleted=0");
                    employee = number(c, "SELECT TOP 1 maNhanVien FROM dbo.NhanVienVaiTro WHERE maVaiTro=" + role + " AND isDeleted=0");
                    facility = number(c, "SELECT TOP 1 maCoSo FROM dbo.PhanQuyenCoSo WHERE maNhanVien=" + employee + " AND isDeleted=0");
                    int second = insert(c, "INSERT dbo.CoSo(tenCoSo) OUTPUT INSERTED.id VALUES(N'Cơ sở thử thứ hai')");
                    foreignDept = insert(c, "INSERT dbo.Khoa(maCoSo,tenKhoa) OUTPUT INSERTED.id VALUES(" + second + ",N'Khoa ngoài')");
                    localDept = insert(c, "INSERT dbo.Khoa(maCoSo,tenKhoa) OUTPUT INSERTED.id VALUES(" + facility + ",N'Khoa trong')");
                    try (var s = c.createStatement()) {
                        s.executeUpdate("INSERT dbo.NhanVienKhoa(maNhanVien,maKhoa) VALUES(" + employee + "," + foreignDept + ")");
                    }
                }
                var before = repo.getChiTietHoSoNhanVien(employee);
                var local = repo.getDanhSachKhoaPhong(facility).stream().map(k -> k.id()).toList();
                var oldDept = before.dsIdKhoa().stream().filter(local::contains).toList();
                var newDept = new ArrayList<>(oldDept);
                newDept.add(localDept);
                repo.savePhanCong(employee, facility, employee, before.dsIdVaiTro(), oldDept,
                        before.dsIdVaiTro(), newDept, "Kiểm thử phân công");
                assertTrue(repo.getChiTietHoSoNhanVien(employee).dsIdKhoa().contains(foreignDept));
                assertThrows(IllegalStateException.class, () -> repo.savePhanCong(employee, facility, employee,
                        before.dsIdVaiTro(), oldDept, before.dsIdVaiTro(), newDept, "Dữ liệu cũ"));
                assertThrows(SecurityException.class, () -> repo.savePhanCong(employee, facility, employee,
                        before.dsIdVaiTro(), newDept, before.dsIdVaiTro(), List.of(foreignDept), "Ngoài cơ sở"));
                assertEquals(1, repo.getLichSuPhanQuyen(facility, "PHAN_CONG", 0, 100).size());

                PermissionRow original = repo.getDanhSachQuyenVaiTro(role).stream()
                        .filter(r -> r.phanHe().equals("TRANG_CHU") && r.hanhDong().equals("XEM")).findFirst().orElseThrow();
                var changed = new PermissionRow(original.id(), role, original.phanHe(), original.hanhDong(),
                        original.phamViDuLieu(), !original.duocPhep());
                var change = List.of(new MatrixChange(original, changed));
                assertThrows(IllegalArgumentException.class, () -> repo.saveMaTranCoLichSu(role, change, facility, employee, null));
                assertEquals(original, repo.getDanhSachQuyenVaiTro(role).stream().filter(r -> r.id() == original.id()).findFirst().orElseThrow());
                repo.saveMaTranCoLichSu(role, change, facility, employee, "Kiểm thử ma trận");
                assertThrows(IllegalStateException.class, () -> repo.saveMaTranCoLichSu(role, change, facility, employee, "Dữ liệu cũ"));
                var history = repo.getLichSuPhanQuyen(facility, "MA_TRAN", 0, 100);
                assertEquals(1, history.size());
                assertEquals("Kiểm thử ma trận", history.get(0).reason());
                assertNotEquals(history.get(0).before(), history.get(0).after());
                var pending = repo.getChoChotPhanQuyen(role).stream()
                        .filter(item -> item.key().equals("BENH_AN_DIEN_TU::XEM")).findFirst().orElseThrow();
                var denied = repo.getDanhSachQuyenVaiTro(role).stream()
                        .filter(r -> r.phanHe().equals(pending.module()) && r.hanhDong().equals(pending.action()))
                        .findFirst().orElseThrow();
                assertFalse(denied.duocPhep());
                assertFalse(pending.note().isBlank());
                var grant = new PermissionRow(denied.id(), role, denied.phanHe(), denied.hanhDong(), "PHAN_CONG", true);
                assertThrows(IllegalStateException.class, () -> repo.saveMaTranCoLichSu(role,
                        List.of(new MatrixChange(denied, grant)), facility, employee, "Chưa chốt"));
                var keepDenied = List.of(new MatrixChange(denied, denied));
                assertThrows(IllegalArgumentException.class, () -> repo.saveMaTranCoLichSu(role,
                        keepDenied, List.of(pending.key()), facility, employee, null));
                assertTrue(repo.getChoChotPhanQuyen(role).contains(pending));
                repo.saveMaTranCoLichSu(role, keepDenied, List.of(pending.key()), facility, employee, "Chốt chưa cấp");
                assertFalse(repo.getChoChotPhanQuyen(role).contains(pending));
                assertEquals(denied, repo.getDanhSachQuyenVaiTro(role).stream()
                        .filter(r -> r.id() == denied.id()).findFirst().orElseThrow());
                assertTrue(repo.getLichSuPhanQuyen(facility, "MA_TRAN", 0, 100).get(0).before().contains("Cần chốt"));
                try (var c = SqlConnection.getConnection(); var s = c.createStatement()) {
                    assertThrows(java.sql.SQLException.class, () -> s.executeUpdate("DELETE dbo.LichSuQuanLyPhanQuyen"));
                }
            } finally {
                SqlConnection.configure(null, null, null);
                ddl.execute("ALTER DATABASE [" + name + "] SET SINGLE_USER WITH ROLLBACK IMMEDIATE");
                ddl.execute("DROP DATABASE [" + name + "]");
            }
        }
    }
}
