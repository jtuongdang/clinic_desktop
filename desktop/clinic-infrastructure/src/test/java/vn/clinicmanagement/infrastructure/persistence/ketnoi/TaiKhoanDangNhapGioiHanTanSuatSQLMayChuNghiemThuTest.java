package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import vn.clinicmanagement.infrastructure.persistence.dicu.CoSoDuLieuDiCuChay;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;

import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.auth.authenticate.AuthenticateNguoiDungCommand;
import vn.clinicmanagement.application.auth.authenticate.AuthenticateNguoiDungHandler;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;
import vn.clinicmanagement.application.auth.interfaces.IXacMinhMatKhau;
import vn.clinicmanagement.application.common.KetQua;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaiKhoanDangNhapGioiHanTanSuatSQLMayChuNghiemThuTest {
    private static final Pattern TEN_CSDL = Pattern.compile("clinic_test_[A-Za-z0-9_]+");
    private static final Pattern CSDL_TUY_CHON = Pattern.compile("(?i);\\s*(?:databaseName|database)\\s*=[^;]*");
    private static final Pattern NHUNG_THONG_TIN_XAC_THUC = Pattern.compile("(?i);\\s*(?:user|password)\\s*=");
    private static final String THONG_BAO_KHONG_HOP_LE = "Tên đăng nhập hoặc mật khẩu không đúng.";

    @Test
    void serializesConcurrentAttemptsAndRollsBackThrottleWhenAuditFails() throws Exception {
        Assumptions.assumeTrue("true".equals(System.getProperty("clinic.sqlserver.lockout.enabled")),
                "Set clinic.sqlserver.lockout.enabled=true to opt in");
        String tenCsdl = System.getProperty("clinic.sqlserver.test.database");
        if (tenCsdl == null || !TEN_CSDL.matcher(tenCsdl).matches()) {
            throw new IllegalArgumentException(
                    "clinic.sqlserver.test.database must match clinic_test_[A-Za-z0-9_]+");
        }

        Properties cacThuocTinh = loadLocalProperties();
        String urlCoSo = requiredProperty(cacThuocTinh, "db.url").trim();
        String tenNguoiDung = requiredProperty(cacThuocTinh, "db.username").trim();
        String thongTinXacThuc = requiredProperty(cacThuocTinh, "db.password");
        SqlConnection.setConnectionString("");
        SqlConnection.configure(selectDatabase(urlCoSo, tenCsdl), tenNguoiDung, thongTinXacThuc);

        try (Connection ketNoi = SqlConnection.getConnection()) {
            assertEquals(tenCsdl, queryString(ketNoi, "SELECT DB_NAME()"),
                    "Refusing to connect unless the exact clinic_test_* database is selected");
        }
        assertTrue(CoSoDuLieuDiCuChay.runMigrations(),
                "Apply only forward migrations to the explicitly selected synthetic database");
        try (Connection ketNoi = SqlConnection.getConnection()) {
            assertEquals(1, queryInt(ketNoi,
                    "SELECT COUNT(*) FROM __schema_migrations WHERE script_name = "
                            + "'V11__Add_Account_Login_Throttle.sql' AND success = 1"),
                    "Apply migrations through V11 to the explicitly selected synthetic test database first");
        }

        String hauTo = UUID.randomUUID().toString().replace("-", "");
        int maNhanVien2 = 0;
        int hoanTacMaNhanVien = 0;
        try {
            String tenDangNhapKiemThu = "throttle_" + hauTo;
            maNhanVien2 = insertSyntheticEmployee(tenDangNhapKiemThu);
            runConcurrentWrongPasswords(tenDangNhapKiemThu);
            ThrottleRow sauDongThoiCacThatBai = readThrottle(maNhanVien2);
            assertEquals(5, sauDongThoiCacThatBai.failureCount());
            assertEquals(30, sauDongThoiCacThatBai.delaySeconds());
            assertTrue(sauDongThoiCacThatBai.nextAllowedAt() != null);

            KetQua<DaXacThucNguoiDung> ketQuaHoatDongCho = createHandler(false).handle(
                    new AuthenticateNguoiDungCommand(tenDangNhapKiemThu, "synthetic-wrong".toCharArray()));
            assertGenericFailure(ketQuaHoatDongCho);
            assertEquals(sauDongThoiCacThatBai, readThrottle(maNhanVien2),
                    "An active wait must not mutate persisted throttle timestamps or levels");
            assertEquals(8, countAuditReason(maNhanVien2, KiemToanHanhDongMa.AUTH_LOGIN_FAILED.name(),
                            KiemToanLyDoMa.AUTH_THROTTLED.name()),
                    "Seven concurrent delayed attempts plus one active-wait request must be audited");
            assertEquals(5, countAuditReason(maNhanVien2, KiemToanHanhDongMa.AUTH_LOGIN_FAILED.name(),
                            KiemToanLyDoMa.AUTH_INVALID.name()),
                    "Exactly the first five concurrent wrong-password verifications may advance state");

            String hoanTacTenNguoiDung = "rollback_" + hauTo;
            hoanTacMaNhanVien = insertSyntheticEmployee(hoanTacTenNguoiDung);
            KetQua<DaXacThucNguoiDung> ketQuaThatBaiKiemToan = createHandler(true).handle(
                    new AuthenticateNguoiDungCommand(hoanTacTenNguoiDung, "synthetic-wrong".toCharArray()));
            assertTrue(ketQuaThatBaiKiemToan.isFailure());
            assertEquals("AUTH_UNAVAILABLE", ketQuaThatBaiKiemToan.getError().orElseThrow().ma());
            ThrottleRow hoanTacTrangThai = readThrottle(hoanTacMaNhanVien);
            assertEquals(0, hoanTacTrangThai.failureCount(),
                    "A failed required audit must roll back the throttle increment");
            assertEquals(0, hoanTacTrangThai.delaySeconds());
            assertEquals(0, countAudit(hoanTacMaNhanVien, KiemToanHanhDongMa.AUTH_LOGIN_FAILED.name()));
        } finally {
            if (maNhanVien2 > 0) softDeleteSyntheticEmployee(maNhanVien2);
            if (hoanTacMaNhanVien > 0) softDeleteSyntheticEmployee(hoanTacMaNhanVien);
        }
    }

    private static void runConcurrentWrongPasswords(String username) throws Exception {
        int soLuongMayKhach = 12;
        ExecutorService cacMayKhach = Executors.newFixedThreadPool(soLuongMayKhach);
        CountDownLatch sanSang = new CountDownLatch(soLuongMayKhach);
        CountDownLatch batDau = new CountDownLatch(1);
        List<Future<KetQua<DaXacThucNguoiDung>>> cacKetQua = new ArrayList<>();
        try {
            for (int i = 0; i < soLuongMayKhach; i++) {
                cacKetQua.add(cacMayKhach.submit(() -> {
                    sanSang.countDown();
                    if (!batDau.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Start latch timed out.");
                    return createHandler(false).handle(
                            new AuthenticateNguoiDungCommand(username, "synthetic-wrong".toCharArray()));
                }));
            }
            assertTrue(sanSang.await(10, TimeUnit.SECONDS), "All synthetic clients must be ready");
            batDau.countDown();
            for (Future<KetQua<DaXacThucNguoiDung>> ketQua : cacKetQua) {
                assertGenericFailure(ketQua.get(30, TimeUnit.SECONDS));
            }
        } finally {
            batDau.countDown();
            cacMayKhach.shutdownNow();
            assertTrue(cacMayKhach.awaitTermination(10, TimeUnit.SECONDS), "Synthetic clients must terminate");
        }
    }

    private static AuthenticateNguoiDungHandler createHandler(boolean failAudit) {
        JdbcGiaoDichQuanLy quanLyGiaoDich = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        NhanVienRepository cacNhanVien = new NhanVienRepository(nguonKetNoi);
        IXacMinhMatKhau luonSai = (password, passwordHash) -> false;
        IKiemToanWriteRepository congKiemToan = failAudit ? new FailingAuditPort()
                : new KiemToanWriteRepository(nguonKetNoi, SqlConnection::getConnection);
        return new AuthenticateNguoiDungHandler(
                cacNhanVien, cacNhanVien, luonSai, quanLyGiaoDich, congKiemToan, Clock.systemUTC());
    }

    private static int insertSyntheticEmployee(String username) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement cauLenh = ketNoi.prepareStatement(
                     "INSERT INTO dbo.NhanVien (maNhanVien, ho, ten, username, passwordHash, hoatDong) "
                             + "OUTPUT INSERTED.id VALUES (?, 'Synthetic', 'Throttle Test', ?, 'synthetic-only-hash', 1)")) {
            cauLenh.setString(1, "THR-" + username);
            cauLenh.setString(2, username);
            try (ResultSet ketQua = cauLenh.executeQuery()) {
                if (!ketQua.next()) throw new SQLException("Synthetic employee insert returned no ID.");
                return ketQua.getInt(1);
            }
        }
    }

    private static ThrottleRow readThrottle(int employeeId) throws SQLException {
        String sql = "SELECT loginFailureWindowStartedAt, loginFailureCount, loginLastFailureAt, "
                + "loginDelaySeconds, loginNextAllowedAt FROM dbo.NhanVien WHERE id=?";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement cauLenh = ketNoi.prepareStatement(sql)) {
            cauLenh.setInt(1, employeeId);
            try (ResultSet ketQua = cauLenh.executeQuery()) {
                if (!ketQua.next()) throw new SQLException("Synthetic employee row was not preserved.");
                return new ThrottleRow(
                        ketQua.getTimestamp(1),
                        ketQua.getInt(2),
                        ketQua.getTimestamp(3),
                        ketQua.getInt(4),
                        ketQua.getTimestamp(5));
            }
        }
    }

    private static int countAudit(int employeeId, String action) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement cauLenh = ketNoi.prepareStatement(
                     "SELECT COUNT(*) FROM dbo.NhatKyHeThong WHERE maNhanVien=? AND hanhDong=?")) {
            cauLenh.setInt(1, employeeId);
            cauLenh.setString(2, action);
            try (ResultSet ketQua = cauLenh.executeQuery()) {
                if (!ketQua.next()) throw new SQLException("Audit count returned no result.");
                return ketQua.getInt(1);
            }
        }
    }

    private static int countAuditReason(int employeeId, String action, String reason) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement cauLenh = ketNoi.prepareStatement(
                     "SELECT COUNT(*) FROM dbo.NhatKyHeThong WHERE maNhanVien=? AND hanhDong=? AND maLyDo=?")) {
            cauLenh.setInt(1, employeeId);
            cauLenh.setString(2, action);
            cauLenh.setString(3, reason);
            try (ResultSet ketQua = cauLenh.executeQuery()) {
                if (!ketQua.next()) throw new SQLException("Audit reason count returned no result.");
                return ketQua.getInt(1);
            }
        }
    }

    private static void softDeleteSyntheticEmployee(int employeeId) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement cauLenh = ketNoi.prepareStatement(
                     "UPDATE dbo.NhanVien SET isDeleted=1, deletedAt=SYSUTCDATETIME() "
                             + "WHERE id=? AND maNhanVien LIKE 'THR-%' AND isDeleted=0")) {
            cauLenh.setInt(1, employeeId);
            cauLenh.executeUpdate();
        }
    }

    private static int queryInt(Connection connection, String sql) throws SQLException {
        try (PreparedStatement cauLenh = connection.prepareStatement(sql);
             ResultSet ketQua = cauLenh.executeQuery()) {
            if (!ketQua.next()) throw new SQLException("Synthetic SQL query returned no result.");
            return ketQua.getInt(1);
        }
    }

    private static String queryString(Connection connection, String sql) throws SQLException {
        try (PreparedStatement cauLenh = connection.prepareStatement(sql);
             ResultSet ketQua = cauLenh.executeQuery()) {
            if (!ketQua.next()) throw new SQLException("Synthetic SQL query returned no result.");
            return ketQua.getString(1);
        }
    }

    private static void assertGenericFailure(KetQua<DaXacThucNguoiDung> result) {
        assertTrue(result.isFailure());
        assertEquals("AUTH_INVALID", result.getError().orElseThrow().ma());
        assertEquals(THONG_BAO_KHONG_HOP_LE, result.getError().orElseThrow().thongDiep());
        assertFalse(result.getError().orElseThrow().thongDiep().contains("throttle"));
    }

    private static Properties loadLocalProperties() {
        Path duongDanCauHinh = Path.of("src", "main", "resources", "db.properties");
        Properties cacThuocTinh = new Properties();
        try (var dauVao = Files.newInputStream(duongDanCauHinh)) {
            cacThuocTinh.load(dauVao);
            return cacThuocTinh;
        } catch (IOException exception) {
            throw new AssertionError(
                    "Configure clinic-infrastructure/src/main/resources/db.properties for the opt-in clinic_test_* database");
        }
    }

    private static String requiredProperty(Properties properties, String name) {
        String giaTri = properties.getProperty(name);
        if (giaTri == null || giaTri.isBlank()) {
            throw new IllegalStateException("The ignored local SQL Server configuration is incomplete");
        }
        return giaTri;
    }

    private static String selectDatabase(String baseUrl, String databaseName) {
        if (!baseUrl.toLowerCase(java.util.Locale.ROOT).startsWith("jdbc:sqlserver:")
                || NHUNG_THONG_TIN_XAC_THUC.matcher(baseUrl).find()) {
            throw new IllegalArgumentException("db.url must be a SQL Server URL without embedded credentials");
        }
        return CSDL_TUY_CHON.matcher(baseUrl).replaceAll("").replaceFirst(";+$", "")
                + ";databaseName=" + databaseName;
    }

    private record ThrottleRow(
            Timestamp windowStartedAt,
            int failureCount,
            Timestamp lastFailureAt,
            int delaySeconds,
            Timestamp nextAllowedAt) {}

    private static final class FailingAuditPort implements IKiemToanWriteRepository {
        @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {
            throw new IllegalStateException("Synthetic required-audit failure.");
        }
        @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {
            throw new IllegalStateException("Synthetic required-audit failure.");
        }
        @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {
            throw new UnsupportedOperationException();
        }
        @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {
            throw new UnsupportedOperationException();
        }
    }
}
