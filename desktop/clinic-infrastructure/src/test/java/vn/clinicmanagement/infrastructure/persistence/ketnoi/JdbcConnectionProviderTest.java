package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcConnectionProviderTest {
    @Test
    void reportsWhetherTransactionIsActive() {
        SyntheticConnection tongHop = new SyntheticConnection();
        JdbcGiaoDichQuanLy quanLyGiaoDich = new JdbcGiaoDichQuanLy(() -> tongHop.ketNoiThanhVien);
        JdbcConnectionProvider nhaCungCap = new JdbcConnectionProvider(quanLyGiaoDich);

        assertFalse(nhaCungCap.isTransactionActive());

        KetQua<String> ketQua = quanLyGiaoDich.inTransaction(() -> {
            assertTrue(nhaCungCap.isTransactionActive());
            return KetQua.success("synthetic-success");
        });

        assertTrue(ketQua.isSuccess());
        assertFalse(nhaCungCap.isTransactionActive());
        assertEquals(1, tongHop.soLanDong.get());
    }

    @Test
    void acquiredLeaseDoesNotCloseActiveTransactionConnection() {
        SyntheticConnection tongHop = new SyntheticConnection();
        JdbcGiaoDichQuanLy quanLyGiaoDich = new JdbcGiaoDichQuanLy(() -> tongHop.ketNoiThanhVien);
        JdbcConnectionProvider nhaCungCap = new JdbcConnectionProvider(quanLyGiaoDich);

        KetQua<String> ketQua = quanLyGiaoDich.inTransaction(() -> {
            try (JdbcConnectionProvider.Lease phienMuonKetNoi = nhaCungCap.acquire()) {
                assertSame(tongHop.ketNoiThanhVien, phienMuonKetNoi.connection());
            } catch (SQLException exception) {
                throw new AssertionError(exception);
            }
            assertEquals(0, tongHop.soLanDong.get());
            return KetQua.success("synthetic-success");
        });

        assertTrue(ketQua.isSuccess());
        assertEquals(1, tongHop.soLanDong.get());
    }

    private static final class SyntheticConnection {
        private final AtomicInteger soLanDong = new AtomicInteger();
        private final Connection ketNoiThanhVien = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "setAutoCommit", "commit", "rollback" -> null;
                    case "close" -> {
                        soLanDong.incrementAndGet();
                        yield null;
                    }
                    case "isClosed" -> soLanDong.get() > 0;
                    case "toString" -> "SyntheticConnection";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}
