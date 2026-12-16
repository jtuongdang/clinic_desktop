package vn.clinicmanagement.infrastructure.persistence.identity;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;

class NhanVienDangNhapKiemToanTinhNguyenTuTest {
    @Test
    void recordSuccessfulLoginRequiresAnActiveSharedTransaction() {
        JdbcGiaoDichQuanLy transactions = new JdbcGiaoDichQuanLy();
        NhanVienRepository employees = new NhanVienRepository(
                new JdbcConnectionProvider(transactions));

        assertThrows(IllegalStateException.class,
                () -> employees.recordSuccessfulLogin(701, LocalDateTime.of(2026, 1, 15, 8, 30)));
    }
}
