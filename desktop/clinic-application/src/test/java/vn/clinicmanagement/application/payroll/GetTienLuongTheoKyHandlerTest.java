package vn.clinicmanagement.application.payroll;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.payroll.dto.TienLuongTongHopDTO;

import vn.clinicmanagement.application.payroll.get.GetTienLuongTheoKyHandler;
import vn.clinicmanagement.application.payroll.get.GetTienLuongTheoKyQuery;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.payroll.BangLuong;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GetTienLuongTheoKyHandlerTest {
    private TienLuongHandlerTestHoTro.InMemoryPayrollRepository khoLuuTruThanhVien;
    private GetTienLuongTheoKyHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        khoLuuTruThanhVien = new TienLuongHandlerTestHoTro.InMemoryPayrollRepository();
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new GetTienLuongTheoKyHandler(khoLuuTruThanhVien));
        khoLuuTruThanhVien.cacKyThanhVien.put(8, TienLuongHandlerTestHoTro.period(8, 10, 2026, true));
        addPayroll(8, 41, "1650000");
        addPayroll(8, 42, "2000000");
        addPayroll(9, 43, "800000");
        khoLuuTruThanhVien.cacKyThanhVien.put(9, TienLuongHandlerTestHoTro.period(9, 11, 2026, false));
    }

    @Test
    void queriesSummaryByPeriodId() {
        KetQua<TienLuongTongHopDTO> ketQua = boXuLyThanhVien.handle(PhanQuyenTestFixture.coPhien(new GetTienLuongTheoKyQuery(8, null, null)));

        assertTrue(ketQua.isSuccess());
        TienLuongTongHopDTO tongHop = ketQua.valueOrThrow();
        assertEquals(8, tongHop.idKyLuong());
        assertEquals(10, tongHop.thang());
        assertEquals(2026, tongHop.nam());
        assertTrue(tongHop.daKhoa());
        assertEquals(2, tongHop.cacDongLuong().size());
        assertEquals(new BigDecimal("3650000"), tongHop.tongLuongThucLanh());
    }

    @Test
    void queriesSummaryByMonthAndYear() {
        KetQua<TienLuongTongHopDTO> ketQua = boXuLyThanhVien.handle(PhanQuyenTestFixture.coPhien(new GetTienLuongTheoKyQuery(null, 11, 2026)));

        assertTrue(ketQua.isSuccess());
        assertEquals(9, ketQua.valueOrThrow().idKyLuong());
        assertEquals(1, ketQua.valueOrThrow().cacDongLuong().size());
        assertEquals(new BigDecimal("800000"), ketQua.valueOrThrow().tongLuongThucLanh());
    }

    @Test
    void rejectsAmbiguousPeriodSelector() {
        KetQua<TienLuongTongHopDTO> ketQua = boXuLyThanhVien.handle(PhanQuyenTestFixture.coPhien(new GetTienLuongTheoKyQuery(8, 10, 2026)));

        assertTrue(ketQua.isFailure());
        assertEquals("INVALID_PAYROLL_PERIOD_QUERY", ketQua.getErrorCode().orElseThrow());
    }

    private void addPayroll(int periodId, int employeeId, String netSalary) {
        BangLuong bangLuong = new BangLuong();
        bangLuong.setId(khoLuuTruThanhVien.cacBangLuongThanhVien.size() + 1);
        bangLuong.setMaKyLuong(periodId);
        bangLuong.setMaNhanVien(employeeId);
        bangLuong.setLuongCoBan(BigDecimal.ZERO);
        bangLuong.setHeSoLuong(BigDecimal.ONE);
        bangLuong.setTongPhuCap(BigDecimal.ZERO);
        bangLuong.setTongThuLaoKham(BigDecimal.ZERO);
        bangLuong.setTongKhauTru(BigDecimal.ZERO);
        bangLuong.setThucLinh(new BigDecimal(netSalary));
        khoLuuTruThanhVien.cacBangLuongThanhVien.add(bangLuong);
    }
}
