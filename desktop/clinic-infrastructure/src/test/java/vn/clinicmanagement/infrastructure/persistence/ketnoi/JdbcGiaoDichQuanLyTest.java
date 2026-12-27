package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcGiaoDichQuanLyTest {
    @Test
    void commitsSuccessfulResultWithoutRollback() {
        SyntheticConnection tongHop = new SyntheticConnection();
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(tongHop);

        KetQua<String> ketQua = quanLyGiaoDich.inTransaction(() -> KetQua.success("synthetic-success"));

        assertTrue(ketQua.isSuccess());
        assertEquals(1, tongHop.soLanXacNhan);
        assertEquals(0, tongHop.soLanHoanTac);
        assertEquals(1, tongHop.soLanDong);
    }

    @Test
    void rollsBackFailedResult() {
        SyntheticConnection tongHop = new SyntheticConnection();
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(tongHop);

        KetQua<String> ketQua = quanLyGiaoDich.inTransaction(
                () -> KetQua.failure("SYNTHETIC_FAILURE", "Synthetic operation failure"));

        assertTrue(ketQua.isFailure());
        assertEquals("SYNTHETIC_FAILURE", ketQua.getError().orElseThrow().ma());
        assertEquals(0, tongHop.soLanXacNhan);
        assertEquals(1, tongHop.soLanHoanTac);
    }

    @Test
    void rollsBackNullResultAndReturnsFailure() {
        SyntheticConnection tongHop = new SyntheticConnection();
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(tongHop);

        KetQua<String> ketQua = quanLyGiaoDich.inTransaction(() -> null);

        assertTrue(ketQua.isFailure());
        assertEquals("TRANSACTION_FAILED", ketQua.getError().orElseThrow().ma());
        assertEquals(0, tongHop.soLanXacNhan);
        assertEquals(1, tongHop.soLanHoanTac);
    }

    @Test
    void rollsBackOuterRuntimeFailureAndReturnsSafeFailure() {
        SyntheticConnection tongHop = new SyntheticConnection();
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(tongHop);
        JdbcConnectionProvider nhaCungCap = new JdbcConnectionProvider(quanLyGiaoDich);

        KetQua<String> ketQua = quanLyGiaoDich.inTransaction(() -> {
            assertTrue(nhaCungCap.isTransactionActive());
            throw new IllegalStateException("Synthetic runtime detail");
        });

        assertTrue(ketQua.isFailure());
        assertEquals("TRANSACTION_FAILED", ketQua.getError().orElseThrow().ma());
        assertFalse(ketQua.getError().orElseThrow().thongDiep().contains("Synthetic runtime detail"));
        assertEquals(1, tongHop.soLanHoanTac);
        assertEquals(0, tongHop.soLanXacNhan);
        assertEquals(1, tongHop.soLanDong);
        assertNull(quanLyGiaoDich.currentConnection());
        assertFalse(nhaCungCap.isTransactionActive());
    }

    @Test
    void returnsSafeFailureAndCleansUpWhenRollbackThrowsSqlException() {
        SyntheticConnection tongHop = new SyntheticConnection(false, true);
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(tongHop);
        JdbcConnectionProvider nhaCungCap = new JdbcConnectionProvider(quanLyGiaoDich);

        KetQua<String> ketQua = quanLyGiaoDich.inTransaction(() -> {
            throw new IllegalStateException("Synthetic runtime detail");
        });

        assertTrue(ketQua.isFailure());
        assertEquals("TRANSACTION_FAILED", ketQua.getError().orElseThrow().ma());
        assertFalse(ketQua.getError().orElseThrow().thongDiep().contains("Synthetic runtime detail"));
        assertFalse(ketQua.getError().orElseThrow().thongDiep().contains("Synthetic rollback detail"));
        assertEquals(1, tongHop.soLanHoanTac);
        assertEquals(0, tongHop.soLanXacNhan);
        assertEquals(1, tongHop.soLanDong);
        assertNull(quanLyGiaoDich.currentConnection());
        assertFalse(nhaCungCap.isTransactionActive());
    }

    @Test
    void rollsBackWhenNestedFailureIsIgnoredBySuccessfulOuterOperation() {
        SyntheticConnection tongHop = new SyntheticConnection();
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(tongHop);

        KetQua<String> ketQua = quanLyGiaoDich.inTransaction(() -> {
            quanLyGiaoDich.inTransaction(
                    () -> KetQua.failure("NESTED_FAILURE", "Synthetic nested operation failure"));
            return KetQua.success("synthetic-outer-success");
        });

        assertTrue(ketQua.isFailure());
        assertEquals("TRANSACTION_ROLLBACK_ONLY", ketQua.getError().orElseThrow().ma());
        assertEquals(0, tongHop.soLanXacNhan);
        assertEquals(1, tongHop.soLanHoanTac);
    }

    @Test
    void marksTransactionRollbackOnlyAfterNestedRuntimeFailure() {
        SyntheticConnection tongHop = new SyntheticConnection();
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(tongHop);

        KetQua<String> ketQua = quanLyGiaoDich.inTransaction(() -> {
            KetQua<String> nested = quanLyGiaoDich.inTransaction(() -> {
                throw new IllegalStateException("Synthetic nested failure");
            });
            assertTrue(nested.isFailure());
            return KetQua.success("synthetic-outer-success");
        });

        assertTrue(ketQua.isFailure());
        assertEquals("TRANSACTION_ROLLBACK_ONLY", ketQua.getError().orElseThrow().ma());
        assertEquals(0, tongHop.soLanXacNhan);
        assertEquals(1, tongHop.soLanHoanTac);
    }

    @Test
    void clearsConnectionAndUnitOfWorkStateBetweenSequentialTransactions() {
        SyntheticConnection dauTien = new SyntheticConnection();
        SyntheticConnection thuHai = new SyntheticConnection();
        AtomicInteger chiSoKetNoi = new AtomicInteger();
        List<SyntheticConnection> nguonKetNoi = List.of(dauTien, thuHai);
        JdbcGiaoDichQuanLy quanLyGiaoDich = new JdbcGiaoDichQuanLy(() -> nguonKetNoi.get(chiSoKetNoi.getAndIncrement()).ketNoiThanhVien);
        JdbcConnectionProvider nhaCungCap = new JdbcConnectionProvider(quanLyGiaoDich);

        KetQua<String> ketQuaDauTien = quanLyGiaoDich.inTransaction(() -> {
            assertTrue(nhaCungCap.isTransactionActive());
            try (JdbcConnectionProvider.Lease phienMuonKetNoi = nhaCungCap.acquire()) {
                assertSame(dauTien.ketNoiThanhVien, phienMuonKetNoi.connection());
            } catch (SQLException exception) {
                throw new AssertionError(exception);
            }
            return KetQua.success("synthetic-first");
        });
        assertTrue(ketQuaDauTien.isSuccess());
        assertFalse(nhaCungCap.isTransactionActive());

        KetQua<String> ketQuaThuHai = quanLyGiaoDich.inTransaction(() -> {
            assertTrue(nhaCungCap.isTransactionActive());
            try (JdbcConnectionProvider.Lease phienMuonKetNoi = nhaCungCap.acquire()) {
                assertSame(thuHai.ketNoiThanhVien, phienMuonKetNoi.connection());
            } catch (SQLException exception) {
                throw new AssertionError(exception);
            }
            return KetQua.success("synthetic-second");
        });

        assertTrue(ketQuaThuHai.isSuccess());
        assertFalse(nhaCungCap.isTransactionActive());
        assertNotSame(dauTien.ketNoiThanhVien, thuHai.ketNoiThanhVien);
        assertEquals(1, dauTien.soLanXacNhan);
        assertEquals(1, thuHai.soLanXacNhan);
    }

    @Test
    void returnsSafeFailureAndCleansUpWhenConnectionSetupThrowsSqlException() {
        SyntheticConnection tongHop = new SyntheticConnection(true);
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(tongHop);

        KetQua<String> ketQua = quanLyGiaoDich.inTransaction(() -> KetQua.success("unused"));

        assertTrue(ketQua.isFailure());
        assertEquals("TRANSACTION_FAILED", ketQua.getError().orElseThrow().ma());
        assertFalse(ketQua.getError().orElseThrow().thongDiep().contains("Synthetic SQL detail"));
        assertEquals(0, tongHop.soLanXacNhan);
        assertEquals(0, tongHop.soLanHoanTac);
        assertEquals(1, tongHop.soLanDong);
        assertNull(quanLyGiaoDich.currentConnection());
    }

    private static JdbcGiaoDichQuanLy transactionManager(
            SyntheticConnection synthetic) {
        return new JdbcGiaoDichQuanLy(() -> synthetic.ketNoiThanhVien);
    }

    private static final class SyntheticConnection {
        private final Connection ketNoiThanhVien;
        private final boolean thatBaiBatTuDongXacNhanGiaoDich;
        private final boolean thatBaiBatHoanTac;
        private int soLanXacNhan;
        private int soLanHoanTac;
        private int soLanDong;

        private SyntheticConnection() {
            this(false, false);
        }

        private SyntheticConnection(boolean failOnAutoCommit) {
            this(failOnAutoCommit, false);
        }

        private SyntheticConnection(boolean failOnAutoCommit, boolean failOnRollback) {
            this.thatBaiBatTuDongXacNhanGiaoDich = failOnAutoCommit;
            this.thatBaiBatHoanTac = failOnRollback;
            ketNoiThanhVien = (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setAutoCommit" -> {
                            if (this.thatBaiBatTuDongXacNhanGiaoDich) {
                                throw new SQLException("Synthetic SQL detail");
                            }
                            yield null;
                        }
                        case "commit" -> {
                            soLanXacNhan++;
                            yield null;
                        }
                        case "rollback" -> {
                            soLanHoanTac++;
                            if (this.thatBaiBatHoanTac) {
                                throw new SQLException("Synthetic rollback detail");
                            }
                            yield null;
                        }
                        case "close" -> {
                            soLanDong++;
                            yield null;
                        }
                        case "isClosed" -> soLanDong > 0;
                        case "toString" -> "SyntheticConnection";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }
    }
}
