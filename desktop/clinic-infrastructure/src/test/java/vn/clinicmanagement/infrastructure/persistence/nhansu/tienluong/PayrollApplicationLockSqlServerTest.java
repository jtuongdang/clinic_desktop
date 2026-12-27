package vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.*;

/** Read-only regression on the prepared demo; all managed transactions roll back. */
@EnabledIfSystemProperty(named = "clinic.qa.payroll.sql", matches = "true")
final class PayrollApplicationLockSqlServerTest {
    @Test
    void firstOperationOnFreshJdbcTransactionCanLockExistingPayrollMonth() throws Exception {
        try (var connection = SqlConnection.getConnection()) {
            assertEquals("clinicDb_Demo", connection.getCatalog(), "Requires the isolated prepared demo database.");
            try (var command = connection.createStatement();
                 var rows = command.executeQuery("SELECT COUNT(*) FROM dbo.KyLuong WHERE nam=2026 AND thang=12 AND daChot=0")) {
                assertTrue(rows.next());
                assertEquals(1, rows.getInt(1));
            }
        }
        // No SQL may run on this new managed connection before the repository call:
        // a prior table read would hide SQL Server's lazy transaction-start behavior.
        var transactions = new JdbcGiaoDichQuanLy();
        var provider = new JdbcConnectionProvider(transactions);
        var repository = new QuanLyKyLuongRepository(provider);
        var result = transactions.inTransaction(() -> {
            var existing = repository.createKyLuong(YearMonth.of(2026, 12), 1);
            try (var lease = provider.acquire(); var command = lease.connection().createStatement();
                 var rows = command.executeQuery("SELECT @@TRANCOUNT")) {
                assertTrue(rows.next());
                assertEquals(1, rows.getInt(1), "The anchor must not create a nested transaction.");
            } catch (Exception error) {
                throw new IllegalStateException(error);
            }
            return existing;
        });
        assertEquals("PAYROLL_PERIOD_EXISTS", result.getErrorCode().orElseThrow());
        assertFalse(provider.isTransactionActive());
    }
}
