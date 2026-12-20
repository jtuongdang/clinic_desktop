package vn.clinicmanagement.infrastructure.persistence.nhansu;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import static org.junit.jupiter.api.Assertions.*;

class NhanSuChamCongGioTest {
    private final LocalDate ngayThanhVien2 = LocalDate.of(2026, 12, 16);

    @Test void nightShiftEndsOnTheNextDayAndDetectsEarlyDeparture() {
        var batDau = LocalTime.of(22, 0);
        var ketThuc = LocalTime.of(6, 0);
        assertEquals(ngayThanhVien2.plusDays(1).atTime(ketThuc), NhanSuLichChamCongQueryRepository.calculateThoiDiemKetThucCa(ngayThanhVien2, batDau, ketThuc));
        var cacLan = NhanSuLichChamCongQueryRepository.calculateKetQuaChamCong(ngayThanhVien2, batDau, ketThuc,
                ngayThanhVien2.atTime(22, 15), ngayThanhVien2.plusDays(1).atTime(5, 30));
        assertEquals(new BigDecimal("0.25"), cacLan.lateHours());
        assertEquals(new BigDecimal("0.50"), cacLan.earlyHours());
        assertEquals("DI_MUON_VE_SOM", cacLan.status());
    }

    @Test void correctingTimesClearsLateAndEarlyHoursAndPreservesFiveMinuteTolerance() {
        var cacLan = NhanSuLichChamCongQueryRepository.calculateKetQuaChamCong(ngayThanhVien2, LocalTime.of(7, 30), LocalTime.of(17, 0),
                ngayThanhVien2.atTime(7, 35), ngayThanhVien2.atTime(16, 55));
        assertEquals(0, BigDecimal.ZERO.compareTo(cacLan.lateHours()));
        assertEquals(0, BigDecimal.ZERO.compareTo(cacLan.earlyHours()));
        assertEquals("DUNG_GIO", cacLan.status());
    }

    @Test void rejectsCheckoutWithoutCheckinAndBackwardsTimesBeforeTouchingTheDatabase() {
        var khoLuuTru = new NhanSuLichChamCongQueryRepository(null);
        assertThrows(IllegalArgumentException.class, () -> khoLuuTru.adjustChamCong(1, null, ngayThanhVien2.atTime(17, 0), "DUNG_GIO", 1));
        assertThrows(IllegalArgumentException.class, () -> khoLuuTru.adjustChamCong(1, ngayThanhVien2.atTime(17, 0), ngayThanhVien2.atTime(7, 30), "DUNG_GIO", 1));
    }
}
