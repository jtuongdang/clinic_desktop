package vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.*;

/** Integration against the prepared four-shift demo. Every write rolls back. */
@EnabledIfSystemProperty(named = "clinic.qa.hr4.sql", matches = "true")
final class PayrollEmploymentDatesSqlServerTest {
    @BeforeAll static void guardDemoDatabase() throws Exception {
        try (var connection = SqlConnection.getConnection()) {
            assertEquals("clinicDb_Demo", connection.getCatalog());
        }
    }

    @Test void augustRecalculationDoesNotAddEmployeeHiredInDecember() throws Exception {
        verifyIneligibleEmployeeIsNotRecreated(8, "jtuong", 8);
    }

    @Test void decemberRecalculationAndClosePreviewExcludeEmployeeWhoLeftInOctober() throws Exception {
        verifyIneligibleEmployeeIsNotRecreated(12, "mailt", 8);
    }

    private void verifyIneligibleEmployeeIsNotRecreated(int month, String username, int expectedEmployees) throws Exception {
        var transactions = new JdbcGiaoDichQuanLy();
        var provider = new JdbcConnectionProvider(transactions);
        var repository = new QuanLyKyLuongRepository(provider);
        var result = transactions.inTransaction(() -> {
            try (var lease = provider.acquire()) {
                var connection = lease.connection();
                try (var command = connection.prepareStatement("UPDATE dbo.KyLuong SET daChot=0 WHERE nam=2026 AND thang=? AND isDeleted=0")) {
                    command.setInt(1, month);
                    assertEquals(1, command.executeUpdate());
                }
                var calculated = repository.calculateKyLuong(YearMonth.of(2026, month), 1);
                assertTrue(calculated.isSuccess());
                int period = calculated.valueOrThrow();
                try (var command = connection.prepareStatement("""
                        SELECT COUNT(*) FROM dbo.BangLuong b JOIN dbo.NhanVien n ON n.id=b.maNhanVien
                        WHERE b.maKyLuong=? AND b.isDeleted=0 AND n.username=?
                        """)) {
                    command.setInt(1, period);
                    command.setString(2, username);
                    try (var rows = command.executeQuery()) {
                        assertTrue(rows.next());
                        assertEquals(0, rows.getInt(1), "Recalculation must not resurrect an ineligible salary line.");
                    }
                }
                var preview = repository.checkDieuKienChotLuong(period).valueOrThrow();
                assertEquals(expectedEmployees, preview.soNhanVien());
                assertEquals(expectedEmployees, preview.soNhanVienDangHoatDong());
                assertTrue(preview.nhanVienConThieu().isEmpty());
                return KetQua.<Integer>failure("QA_ROLLBACK_ONLY", "Restore the original salaries and closed/open status.");
            } catch (Exception error) {
                throw new IllegalStateException(error);
            }
        });
        assertEquals("QA_ROLLBACK_ONLY", result.getErrorCode().orElseThrow());
        try (var connection = SqlConnection.getConnection();
             var command = connection.prepareStatement("SELECT daChot FROM dbo.KyLuong WHERE nam=2026 AND thang=? AND isDeleted=0")) {
            command.setInt(1, month);
            try (var rows = command.executeQuery()) {
                assertTrue(rows.next());
                assertEquals(month < 12, rows.getBoolean(1), "The test must restore the original period status.");
            }
        }
    }
}
