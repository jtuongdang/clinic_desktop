package vn.clinicmanagement.domain.billing;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.common.enums.TrangThaiCongNo;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CongNoBenhNhanTest {

    @Test
    void defaultsToOutstandingDebtWithZeroBalance() {
        CongNoBenhNhan congNo = new CongNoBenhNhan();

        assertEquals(0, congNo.getMaHoaDon());
        assertEquals(0, congNo.getMaBenhNhan());
        assertEquals(BigDecimal.ZERO, congNo.getSoTienNo());
        assertEquals(BigDecimal.ZERO, congNo.getSoTienDaTra());
        assertEquals(BigDecimal.ZERO, congNo.getSoTienConLai());
        assertNull(congNo.getHanThanhToan());
        assertEquals(TrangThaiCongNo.DANG_NO, congNo.getTrangThai());
        assertNull(congNo.getHoaDon());
    }

    @Test
    void calculatesRemainingDebtAsAmountOwedMinusAmountPaid() {
        CongNoBenhNhan congNo = new CongNoBenhNhan();
        congNo.setSoTienNo(new BigDecimal("850.75"));
        congNo.setSoTienDaTra(new BigDecimal("300.25"));

        assertEquals(new BigDecimal("550.50"), congNo.getSoTienConLai());

        congNo.setSoTienDaTra(new BigDecimal("850.75"));

        assertEquals(new BigDecimal("0.00"), congNo.getSoTienConLai());
    }

    @Test
    void storesDebtPropertiesAndInvoiceAssociation() {
        CongNoBenhNhan congNo = new CongNoBenhNhan();
        HoaDon hoaDon = new HoaDon();
        LocalDate ngayDenHan = LocalDate.of(2026, 12, 7);

        congNo.setMaHoaDon(42);
        congNo.setMaBenhNhan(34);
        congNo.setSoTienNo(new BigDecimal("1000.00"));
        congNo.setSoTienDaTra(new BigDecimal("250.00"));
        congNo.setHanThanhToan(ngayDenHan);
        congNo.setTrangThai(TrangThaiCongNo.QUA_HAN);
        congNo.setHoaDon(hoaDon);

        assertEquals(42, congNo.getMaHoaDon());
        assertEquals(34, congNo.getMaBenhNhan());
        assertEquals(new BigDecimal("1000.00"), congNo.getSoTienNo());
        assertEquals(new BigDecimal("250.00"), congNo.getSoTienDaTra());
        assertEquals(ngayDenHan, congNo.getHanThanhToan());
        assertEquals(TrangThaiCongNo.QUA_HAN, congNo.getTrangThai());
        assertEquals(hoaDon, congNo.getHoaDon());
        assertEquals(new BigDecimal("750.00"), congNo.getSoTienConLai());
    }
}
