package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqlConnectionTest {
    private static final String URL_TONG_HOP = "jdbc:synthetic:diagnostics-test";

    @Test
    void fullConnectionStringUsesSingleArgumentConnectionOverload() throws SQLException {
        FakeConnectionFactory boTao = new FakeConnectionFactory();
        CoSoDuLieuCauHinh.ConnectionTarget dich = new CoSoDuLieuCauHinh.ConnectionTarget(
                CoSoDuLieuCauHinh.ConnectionMode.FULL_CONNECTION_STRING,
                "jdbc:synthetic:full",
                null,
                null);

        SqlConnection.openConnection(dich, boTao);

        assertEquals("jdbc:synthetic:full", boTao.doiSoDuyNhat);
        assertEquals(1, boTao.soLanGoiMotDoiSo);
        assertEquals(0, boTao.thongTinXacThucCacLanGoi);
    }

    @Test
    void splitConfigurationWithUsernameUsesCredentialOverload() throws SQLException {
        FakeConnectionFactory boTao = new FakeConnectionFactory();
        CoSoDuLieuCauHinh.ConnectionTarget dich = new CoSoDuLieuCauHinh.ConnectionTarget(
                CoSoDuLieuCauHinh.ConnectionMode.URL_WITH_CREDENTIALS,
                "jdbc:synthetic:split",
                "synthetic-user",
                null);

        SqlConnection.openConnection(dich, boTao);

        assertEquals("jdbc:synthetic:split", boTao.url);
        assertEquals("synthetic-user", boTao.tenNguoiDungThanhVien);
        assertNull(boTao.matKhauThanhVien);
        assertEquals(0, boTao.soLanGoiMotDoiSo);
        assertEquals(1, boTao.thongTinXacThucCacLanGoi);
    }

    @Test
    void splitConfigurationWithoutUsernameUsesSingleArgumentOverload() throws SQLException {
        FakeConnectionFactory boTao = new FakeConnectionFactory();
        CoSoDuLieuCauHinh.ConnectionTarget dich = new CoSoDuLieuCauHinh.ConnectionTarget(
                CoSoDuLieuCauHinh.ConnectionMode.URL_ONLY,
                "jdbc:synthetic:url-only",
                null,
                null);

        SqlConnection.openConnection(dich, boTao);

        assertEquals("jdbc:synthetic:url-only", boTao.doiSoDuyNhat);
        assertEquals(1, boTao.soLanGoiMotDoiSo);
        assertEquals(0, boTao.thongTinXacThucCacLanGoi);
    }

    @Test
    void testConnectionPrintsOnlyGenericSuccessDiagnostics() throws SQLException {
        SyntheticDriver trinhDieuKhien = new SyntheticDriver(URL_TONG_HOP, false);
        DriverManager.registerDriver(trinhDieuKhien);
        try {
            CapturedOutput dauRa = captureOutput(() -> SqlConnection.testConnection(
                    () -> DriverManager.getConnection(URL_TONG_HOP)));

            assertTrue(dauRa.result());
            assertTrue(dauRa.stdout().contains("KẾT NỐI THÀNH CÔNG!"));
            assertFalse(dauRa.stdout().contains("Synthetic Database"));
            assertFalse(dauRa.stdout().contains("synthetic-version-secret"));
            assertFalse(dauRa.stdout().contains("synthetic-user-secret"));
            assertTrue(dauRa.stderr().isEmpty());
            assertEquals(1, trinhDieuKhien.soLuongDongThanhVien.get());
            assertEquals(0, trinhDieuKhien.soLuongSieuDuLieuTruyCap.get());
        } finally {
            DriverManager.deregisterDriver(trinhDieuKhien);
        }
    }

    @Test
    void testConnectionHidesJdbcFailureDetails() throws SQLException {
        SyntheticDriver trinhDieuKhien = new SyntheticDriver(URL_TONG_HOP, true);
        DriverManager.registerDriver(trinhDieuKhien);
        try {
            CapturedOutput dauRa = captureOutput(() -> SqlConnection.testConnection(
                    () -> DriverManager.getConnection(URL_TONG_HOP)));

            assertFalse(dauRa.result());
            assertTrue(dauRa.stderr().contains("KẾT NỐI THẤT BẠI!"));
            assertFalse(dauRa.stdout().contains("synthetic-error-secret"));
            assertFalse(dauRa.stdout().contains("synthetic-state-secret"));
            assertFalse(dauRa.stderr().contains("synthetic-error-secret"));
            assertFalse(dauRa.stderr().contains("synthetic-state-secret"));
            assertFalse(dauRa.stderr().contains("9876"));
        } finally {
            DriverManager.deregisterDriver(trinhDieuKhien);
        }
    }

    private static CapturedOutput captureOutput(BooleanSupplier action) {
        ByteArrayOutputStream stdout = new ByteArrayOutputStream();
        ByteArrayOutputStream stderr = new ByteArrayOutputStream();
        PrintStream dauRaGoc = System.out;
        PrintStream banGocLoi = System.err;
        try (PrintStream daGiuDauRa = new PrintStream(stdout, true, StandardCharsets.UTF_8);
             PrintStream capturedErr = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            System.setOut(daGiuDauRa);
            System.setErr(capturedErr);
            boolean ketQua = action.getAsBoolean();
            return new CapturedOutput(ketQua, stdout.toString(StandardCharsets.UTF_8),
                    stderr.toString(StandardCharsets.UTF_8));
        } finally {
            System.setOut(dauRaGoc);
            System.setErr(banGocLoi);
        }
    }

    @FunctionalInterface
    private interface BooleanSupplier {
        boolean getAsBoolean();
    }

    private record CapturedOutput(boolean result, String stdout, String stderr) {}

    private static final class FakeConnectionFactory implements SqlConnection.ConnectionFactory {
        private String doiSoDuyNhat;
        private int soLanGoiMotDoiSo;
        private String url;
        private String tenNguoiDungThanhVien;
        private String matKhauThanhVien;
        private int thongTinXacThucCacLanGoi;

        @Override
        public Connection getConnection(String connectionString) {
            doiSoDuyNhat = connectionString;
            soLanGoiMotDoiSo++;
            return null;
        }

        @Override
        public Connection getConnection(String url, String username, String password) {
            this.url = url;
            this.tenNguoiDungThanhVien = username;
            this.matKhauThanhVien = password;
            thongTinXacThucCacLanGoi++;
            return null;
        }
    }

    private static final class SyntheticDriver implements Driver {
        private final String url;
        private final boolean gayLoiKhiKetNoi;
        private final AtomicInteger soLuongDongThanhVien = new AtomicInteger();
        private final AtomicInteger soLuongSieuDuLieuTruyCap = new AtomicInteger();
        private final Connection ketNoiThanhVien;

        private SyntheticDriver(String url, boolean failOnConnect) {
            this.url = url;
            this.gayLoiKhiKetNoi = failOnConnect;
            DatabaseMetaData sieuDuLieu = (DatabaseMetaData) java.lang.reflect.Proxy.newProxyInstance(
                    DatabaseMetaData.class.getClassLoader(), new Class<?>[]{DatabaseMetaData.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getDatabaseProductName" -> "Synthetic Database";
                        case "getDatabaseProductVersion" -> "synthetic-version-secret";
                        case "getUserName" -> "synthetic-user-secret";
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
            this.ketNoiThanhVien = (Connection) java.lang.reflect.Proxy.newProxyInstance(
                    Connection.class.getClassLoader(), new Class<?>[]{Connection.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "isClosed" -> false;
                        case "close" -> {
                            soLuongDongThanhVien.incrementAndGet();
                            yield null;
                        }
                        case "getMetaData" -> {
                            soLuongSieuDuLieuTruyCap.incrementAndGet();
                            yield sieuDuLieu;
                        }
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        @Override
        public Connection connect(String url, Properties info) throws SQLException {
            if (!acceptsURL(url)) return null;
            if (gayLoiKhiKetNoi) {
                throw new SQLException("synthetic-error-secret", "synthetic-state-secret", 9876);
            }
            return ketNoiThanhVien;
        }

        @Override
        public boolean acceptsURL(String url) {
            return this.url.equals(url);
        }

        @Override
        public DriverPropertyInfo[] getPropertyInfo(String url, Properties info) {
            return new DriverPropertyInfo[0];
        }

        @Override
        public int getMajorVersion() {
            return 1;
        }

        @Override
        public int getMinorVersion() {
            return 0;
        }

        @Override
        public boolean jdbcCompliant() {
            return false;
        }

        @Override
        public java.util.logging.Logger getParentLogger() {
            return java.util.logging.Logger.getGlobal();
        }
    }
}
