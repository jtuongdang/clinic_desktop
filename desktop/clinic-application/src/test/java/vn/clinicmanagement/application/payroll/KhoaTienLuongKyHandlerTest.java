package vn.clinicmanagement.application.payroll;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.payroll.lock.KhoaTienLuongKyBienNhan;
import vn.clinicmanagement.application.payroll.lock.KhoaTienLuongKyCommand;
import vn.clinicmanagement.application.payroll.lock.KhoaTienLuongKyHandler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KhoaTienLuongKyHandlerTest {
    private TienLuongHandlerTestHoTro.InMemoryPayrollRepository khoLuuTruThanhVien;
    private TienLuongHandlerTestHoTro.RecordingPayrollAuditPort congKiemToanThanhVien;
    private KhoaTienLuongKyHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        khoLuuTruThanhVien = new TienLuongHandlerTestHoTro.InMemoryPayrollRepository();
        congKiemToanThanhVien = new TienLuongHandlerTestHoTro.RecordingPayrollAuditPort();
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new KhoaTienLuongKyHandler(khoLuuTruThanhVien, congKiemToanThanhVien));
        khoLuuTruThanhVien.cacKyThanhVien.put(8, TienLuongHandlerTestHoTro.period(8, 10, 2026, false));
    }

    @Test
    void adminLocksPeriodAndWritesAudit() {
        KetQua<KhoaTienLuongKyBienNhan> ketQua = boXuLyThanhVien.handle(new KhoaTienLuongKyCommand(
                8,
                TienLuongHandlerTestHoTro.authorization("ADMIN"),
                TienLuongHandlerTestHoTro.actor("ADMIN")));

        assertTrue(ketQua.isSuccess());
        assertTrue(khoLuuTruThanhVien.cacKyThanhVien.get(8).isDaChot());
        assertEquals(1, congKiemToanThanhVien.cacBanGhiThanhVien.size());
        assertEquals(8, congKiemToanThanhVien.cacBanGhiThanhVien.get(0).idKyLuong());
        assertEquals("PAYROLL_PERIOD_LOCKED", congKiemToanThanhVien.cacBanGhiThanhVien.get(0).maHanhDong());
    }

    @Test
    void hrAdminCanLockButOtherRolesAreDenied() {
        KetQua<KhoaTienLuongKyBienNhan> allowed = boXuLyThanhVien.handle(new KhoaTienLuongKyCommand(
                8,
                TienLuongHandlerTestHoTro.authorization("HR_ADMIN"),
                TienLuongHandlerTestHoTro.actor("HR_ADMIN")));
        assertTrue(allowed.isSuccess());

        khoLuuTruThanhVien.cacKyThanhVien.put(9, TienLuongHandlerTestHoTro.period(9, 11, 2026, false));
        KetQua<KhoaTienLuongKyBienNhan> denied = boXuLyThanhVien.handle(new KhoaTienLuongKyCommand(
                9,
                TienLuongHandlerTestHoTro.authorization("DOCTOR"),
                TienLuongHandlerTestHoTro.actor("DOCTOR")));

        assertTrue(denied.isFailure());
        assertEquals("AUTHORIZATION_DENIED", denied.getErrorCode().orElseThrow());
        assertFalse(khoLuuTruThanhVien.cacKyThanhVien.get(9).isDaChot());
        assertEquals(1, congKiemToanThanhVien.cacBanGhiThanhVien.size());
    }
}
