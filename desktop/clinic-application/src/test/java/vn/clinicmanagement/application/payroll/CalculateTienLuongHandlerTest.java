package vn.clinicmanagement.application.payroll;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.payroll.calculate.CalculateTienLuongBienNhan;
import vn.clinicmanagement.application.payroll.calculate.CalculateTienLuongCommand;
import vn.clinicmanagement.application.payroll.calculate.CalculateTienLuongHandler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalculateTienLuongHandlerTest {
    private TienLuongHandlerTestHoTro.InMemoryPayrollRepository khoLuuTruThanhVien;
    private CalculateTienLuongHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        khoLuuTruThanhVien = new TienLuongHandlerTestHoTro.InMemoryPayrollRepository();
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new CalculateTienLuongHandler(khoLuuTruThanhVien));
        khoLuuTruThanhVien.cacKyThanhVien.put(8, TienLuongHandlerTestHoTro.period(8, 10, 2026, false));
    }

    @Test
    void calculatesAndStoresNetSalary() {
        CalculateTienLuongCommand lenh = PhanQuyenTestFixture.coPhien(new CalculateTienLuongCommand(
                8, 41,
                new BigDecimal("1000000"),
                new BigDecimal("1.5"),
                new BigDecimal("200000"),
                new BigDecimal("50000"),
                new BigDecimal("100000")));

        KetQua<CalculateTienLuongBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess());
        CalculateTienLuongBienNhan phieuThu = ketQua.valueOrThrow();
        assertEquals(new BigDecimal("1650000.0"), phieuThu.luongThucLanh());
        assertEquals(1, khoLuuTruThanhVien.cacBangLuongThanhVien.size());
        assertEquals(phieuThu.luongThucLanh(), khoLuuTruThanhVien.cacBangLuongThanhVien.get(0).getThucLinh());
        assertEquals(41, phieuThu.idNhanVien());
    }

    @Test
    void rejectsCalculationWhenPeriodIsLocked() {
        khoLuuTruThanhVien.cacKyThanhVien.put(8, TienLuongHandlerTestHoTro.period(8, 10, 2026, true));

        KetQua<CalculateTienLuongBienNhan> ketQua = boXuLyThanhVien.handle(PhanQuyenTestFixture.coPhien(new CalculateTienLuongCommand(
                8, 41, BigDecimal.ONE, BigDecimal.ONE,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO)));

        assertTrue(ketQua.isFailure());
        assertEquals("PAYROLL_PERIOD_LOCKED", ketQua.getErrorCode().orElseThrow());
        assertTrue(khoLuuTruThanhVien.cacBangLuongThanhVien.isEmpty());
    }

    @Test
    void rejectsMissingOrNegativeAmounts() {
        KetQua<CalculateTienLuongBienNhan> conThieu = boXuLyThanhVien.handle(PhanQuyenTestFixture.coPhien(new CalculateTienLuongCommand(
                8, 41, null, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO)));
        KetQua<CalculateTienLuongBienNhan> am = boXuLyThanhVien.handle(PhanQuyenTestFixture.coPhien(new CalculateTienLuongCommand(
                8, 41, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("-1"))));

        assertFalse(conThieu.isSuccess());
        assertEquals("INVALID_PAYROLL_AMOUNT", conThieu.getErrorCode().orElseThrow());
        assertEquals("INVALID_PAYROLL_AMOUNT", am.getErrorCode().orElseThrow());
        assertTrue(khoLuuTruThanhVien.cacBangLuongThanhVien.isEmpty());
    }
}
