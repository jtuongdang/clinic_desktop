package vn.clinicmanagement.infrastructure.persistence.dicu;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoSoDuLieuDiCuChayTest {

    @Test
    void cliMapsMigrationSuccessToZeroAndFailureToNonZero() {
        assertEquals(0, CoSoDuLieuDiCuChay.runMigrationsForCli(() -> true, System.err));
        assertEquals(1, CoSoDuLieuDiCuChay.runMigrationsForCli(() -> false, System.err));
    }

    @Test
    void cliExceptionReturnsNonZeroAndPrintsOnlySafeDiagnostic() {
        ByteArrayOutputStream daGiuLoi = new ByteArrayOutputStream();
        String urlBiMat = "jdbc:sqlserver://synthetic-host;databaseName=synthetic-db";
        String biMatTenNguoiDung = "synthetic-user";
        String biMatMatKhau = "synthetic-password";
        RuntimeException thatBai = new RuntimeException(
                "synthetic SQLException: " + urlBiMat + " " + biMatTenNguoiDung + " " + biMatMatKhau);

        int trangThai;
        try (PrintStream loiDauRa = new PrintStream(daGiuLoi, true, StandardCharsets.UTF_8)) {
            trangThai = CoSoDuLieuDiCuChay.runMigrationsForCli(() -> {
                throw thatBai;
            }, loiDauRa);
        }

        String chanDoan = daGiuLoi.toString(StandardCharsets.UTF_8);
        assertEquals(1, trangThai);
        assertEquals(" LỖI MIGRATION: Không thể hoàn tất quá trình migration." + System.lineSeparator(), chanDoan);
        assertFalse(chanDoan.contains(urlBiMat));
        assertFalse(chanDoan.contains(biMatTenNguoiDung));
        assertFalse(chanDoan.contains(biMatMatKhau));
        assertFalse(chanDoan.contains("SQLException"));
        assertFalse(chanDoan.contains("RuntimeException"));
        assertFalse(chanDoan.contains("at "));
    }

    @Test
    void executesV7BatchesThroughFakeJdbcWithoutOpeningDatabaseConnection() throws IOException, SQLException {
        String duongDanKichBan = "migrations/V7__Harden_Permission_Matrix_Defaults.sql";
        String sql;
        try (InputStream dauVao = getClass().getClassLoader().getResourceAsStream(duongDanKichBan)) {
            if (dauVao == null) throw new AssertionError("Missing migration script: " + duongDanKichBan);
            sql = new String(dauVao.readAllBytes(), StandardCharsets.UTF_8);
        }

        List<String> daThucThiCacLo = new ArrayList<>();
        Statement giaLapCauLenh = (Statement) Proxy.newProxyInstance(
                Statement.class.getClassLoader(), new Class<?>[]{Statement.class}, (proxy, method, args) -> {
                    if ("execute".equals(method.getName())) {
                        daThucThiCacLo.add((String) args[0]);
                        return false;
                    }
                    if ("close".equals(method.getName())) return null;
                    throw new UnsupportedOperationException("Unexpected Statement method: " + method.getName());
                });
        Connection giaLapKetNoi = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(), new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    if ("createStatement".equals(method.getName())) return giaLapCauLenh;
                    throw new UnsupportedOperationException("Unexpected Connection method: " + method.getName());
                });

        CoSoDuLieuDiCuChay.executeSqlScript(giaLapKetNoi, sql);

        assertEquals(2, daThucThiCacLo.size());
        assertTrue(daThucThiCacLo.get(0).contains("THROW 51070"));
        assertTrue(daThucThiCacLo.get(0).contains("THROW 51071"));
        assertTrue(daThucThiCacLo.get(1).contains("CREATE UNIQUE INDEX"));
    }

    @Test
    void failedBatchAfterEarlierBatchRollsBackWithoutTrackingOrCommit() {
        SQLException diCuThatBai = new SQLException("synthetic batch failure");
        MigrationJdbcFake jdbc = new MigrationJdbcFake(diCuThatBai, null, null);

        SQLException biNem = assertThrows(SQLException.class, () -> CoSoDuLieuDiCuChay.executeMigration(
                jdbc.connection(), "V-test__synthetic.sql",
                "CREATE TABLE SyntheticRoom (id INT);\nGO\nINSERT INTO SyntheticRoom VALUES (1);", 12L));

        assertSame(diCuThatBai, biNem);
        assertEquals(List.of("CREATE TABLE SyntheticRoom (id INT);"), jdbc.daThucThiCacLoThanhVien);
        assertEquals(0, jdbc.theoDoiCacLanGhi);
        assertEquals(0, jdbc.soLanXacNhan);
        assertEquals(1, jdbc.soLanHoanTac);
    }

    @Test
    void trackingWriteFailureRollsBackAndDoesNotCommit() {
        SQLException theoDoiThatBai = new SQLException("synthetic tracking write failure");
        MigrationJdbcFake jdbc = new MigrationJdbcFake(null, theoDoiThatBai, null);

        SQLException biNem = assertThrows(SQLException.class, () -> CoSoDuLieuDiCuChay.executeMigration(
                jdbc.connection(), "V-test__synthetic.sql", "CREATE TABLE SyntheticRoom (id INT);", 12L));

        assertSame(theoDoiThatBai, biNem);
        assertEquals(1, jdbc.theoDoiCacLanGhi);
        assertEquals(0, jdbc.soLanXacNhan);
        assertEquals(1, jdbc.soLanHoanTac);
    }

    @Test
    void rollbackFailureIsSuppressedOnOriginalMigrationFailure() {
        SQLException diCuThatBai = new SQLException("synthetic batch failure");
        SQLException hoanTacThatBai = new SQLException("synthetic rollback failure");
        MigrationJdbcFake jdbc = new MigrationJdbcFake(diCuThatBai, null, hoanTacThatBai);

        SQLException biNem = assertThrows(SQLException.class, () -> CoSoDuLieuDiCuChay.executeMigration(
                jdbc.connection(), "V-test__synthetic.sql",
                "CREATE TABLE SyntheticRoom (id INT);\nGO\nINSERT INTO SyntheticRoom VALUES (1);", 12L));

        assertSame(diCuThatBai, biNem);
        assertEquals(1, biNem.getSuppressed().length);
        assertSame(hoanTacThatBai, biNem.getSuppressed()[0]);
        assertEquals(0, jdbc.soLanXacNhan);
        assertEquals(1, jdbc.soLanHoanTac);
    }

    @Test
    void executeSqlScriptExecutesSplitNonEmptyBatchesInOrderWithoutDatabaseConnection() throws SQLException {
        List<String> daThucThiCacLo = new ArrayList<>();
        AtomicBoolean cauLenhDaDong = new AtomicBoolean(false);

        Statement giaLapCauLenh = (Statement) Proxy.newProxyInstance(
                Statement.class.getClassLoader(),
                new Class<?>[]{Statement.class},
                (proxy, method, args) -> {
                    String ten = method.getName();
                    if ("execute".equals(ten) && args != null && args.length == 1 && args[0] instanceof String sql) {
                        daThucThiCacLo.add(sql);
                        return false;
                    }
                    if ("close".equals(ten)) {
                        cauLenhDaDong.set(true);
                        return null;
                    }
                    throw new UnsupportedOperationException("Unexpected Statement method: " + ten);
                }
        );

        Connection giaLapKetNoi = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    String ten = method.getName();
                    if ("createStatement".equals(ten)) {
                        return giaLapCauLenh;
                    }
                    throw new UnsupportedOperationException("Unexpected Connection method: " + ten);
                }
        );

        String tongHopKichBan = "\n"
                + "GO\n"
                + "CREATE TABLE SyntheticRoom (id INT PRIMARY KEY);\n"
                + "  go \r\n"
                + "\n"
                + "  Go\n"
                + "INSERT INTO SyntheticRoom (id) VALUES (101);\n"
                + "   gO   \n"
                + "UPDATE SyntheticRoom SET id = 102 WHERE id = 101;\n"
                + "GO\n";

        CoSoDuLieuDiCuChay.executeSqlScript(giaLapKetNoi, tongHopKichBan);

        assertEquals(
                List.of(
                        "CREATE TABLE SyntheticRoom (id INT PRIMARY KEY);",
                        "INSERT INTO SyntheticRoom (id) VALUES (101);",
                        "UPDATE SyntheticRoom SET id = 102 WHERE id = 101;"
                ),
                daThucThiCacLo
        );
        assertTrue(cauLenhDaDong.get());
    }

    private static final class MigrationJdbcFake {
        private final SQLException loThatBai;
        private final SQLException theoDoiThatBaiThanhVien;
        private final SQLException hoanTacThatBaiThanhVien;
        private final List<String> daThucThiCacLoThanhVien = new ArrayList<>();
        private int theoDoiCacLanGhi;
        private int soLanXacNhan;
        private int soLanHoanTac;

        private MigrationJdbcFake(SQLException batchFailure, SQLException trackingFailure,
                                  SQLException rollbackFailure) {
            this.loThatBai = batchFailure;
            this.theoDoiThatBaiThanhVien = trackingFailure;
            this.hoanTacThatBaiThanhVien = rollbackFailure;
        }

        private Connection connection() {
            Statement cauLenh = (Statement) Proxy.newProxyInstance(
                    Statement.class.getClassLoader(), new Class<?>[]{Statement.class}, (proxy, method, args) -> {
                        if ("execute".equals(method.getName())) {
                            String sql = (String) args[0];
                            if (loThatBai != null && daThucThiCacLoThanhVien.size() == 1) {
                                throw loThatBai;
                            }
                            daThucThiCacLoThanhVien.add(sql);
                            return false;
                        }
                        if ("close".equals(method.getName())) return null;
                        throw new UnsupportedOperationException("Unexpected Statement method: " + method.getName());
                    });
            PreparedStatement theoDoiCauLenh = (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(), new Class<?>[]{PreparedStatement.class},
                    (proxy, method, args) -> {
                        if ("executeUpdate".equals(method.getName())) {
                            theoDoiCacLanGhi++;
                            if (theoDoiThatBaiThanhVien != null) throw theoDoiThatBaiThanhVien;
                            return 1;
                        }
                        if ("setString".equals(method.getName()) || "setLong".equals(method.getName())
                                || "close".equals(method.getName())) return null;
                        throw new UnsupportedOperationException(
                                "Unexpected PreparedStatement method: " + method.getName());
                    });
            return (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(), new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "createStatement": return cauLenh;
                            case "prepareStatement": return theoDoiCauLenh;
                            case "commit": soLanXacNhan++; return null;
                            case "rollback":
                                soLanHoanTac++;
                                if (hoanTacThatBaiThanhVien != null) throw hoanTacThatBaiThanhVien;
                                return null;
                            default: throw new UnsupportedOperationException(
                                    "Unexpected Connection method: " + method.getName());
                        }
                    });
        }
    }
}
