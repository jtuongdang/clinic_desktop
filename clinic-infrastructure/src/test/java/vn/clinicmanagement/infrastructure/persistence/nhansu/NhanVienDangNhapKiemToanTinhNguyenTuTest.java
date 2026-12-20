package vn.clinicmanagement.infrastructure.persistence.nhansu;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;

class NhanVienDangNhapKiemToanTinhNguyenTuTest {
    @Test
    void recordSuccessfulLoginRequiresAnActiveSharedTransaction() {
        JdbcGiaoDichQuanLy quanLyGiaoDich = new JdbcGiaoDichQuanLy();
        NhanVienRepository cacNhanVien = new NhanVienRepository(
                new JdbcConnectionProvider(quanLyGiaoDich));

        assertThrows(IllegalStateException.class,
                () -> cacNhanVien.recordDangNhapThanhCong(701, LocalDateTime.of(2026, 1, 15, 8, 30)));
    }
}
