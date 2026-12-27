package vn.clinicmanagement.desktop.modules.cabinet.dialogs;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.TonTheoLo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TuTrucBaoCaoTuyChonTest {
    @Test void customRangeIncludesTheSelectedEndMinute() {
        var batDau = LocalDateTime.of(2026, 12, 15, 0, 0);
        var ketThuc = LocalDateTime.of(2026, 12, 16, 23, 59);
        assertArrayEquals(new LocalDateTime[]{batDau, ketThuc.plusMinutes(1)},
                TuTrucBaoCaoTuyChon.period(0, batDau, ketThuc, 2026, 1));
        assertThrows(IllegalArgumentException.class,
                () -> TuTrucBaoCaoTuyChon.period(0, ketThuc, batDau, 2026, 1));
    }

    @Test void selectedMonthAndQuarterOverrideCustomDatesAtCalendarBoundaries() {
        var ignored = LocalDateTime.of(2026, 12, 16, 8, 0);
        assertArrayEquals(new LocalDateTime[]{LocalDateTime.of(2024, 2, 1, 0, 0),
                        LocalDateTime.of(2024, 3, 1, 0, 0)},
                TuTrucBaoCaoTuyChon.period(1, ignored, ignored, 2024, 2));
        assertArrayEquals(new LocalDateTime[]{LocalDateTime.of(2026, 10, 1, 0, 0),
                        LocalDateTime.of(2027, 1, 1, 0, 0)},
                TuTrucBaoCaoTuyChon.period(2, ignored, ignored, 2026, 4));
    }

    @Test void mergesLotsByItemAndPreservesStockTotalsBeforeFiltering() {
        var nguon = List.of(lot(1, "A", 2, 3, 1), lot(1, "B", 4, 0, 2), lot(2, "C", 1, 0, 0));
        var batDau = LocalDateTime.of(2026, 12, 15, 0, 0);
        var tuyChon = new TuTrucBaoCaoTuyChon(batDau, batDau.plusDays(1), true, 1, false);
        var cacDong = tuyChon.balances(nguon);
        assertEquals(1, cacDong.size());
        var merged = cacDong.get(0);
        assertEquals(BigDecimal.valueOf(6), merged.tonDauKy());
        assertEquals(BigDecimal.valueOf(3), merged.daNhan());
        assertEquals(BigDecimal.valueOf(3), merged.daXuat());
        assertEquals(BigDecimal.valueOf(6), merged.ketThuc());
        assertEquals("", merged.lo());
        assertNull(merged.hanSuDung());
        assertEquals(3, new TuTrucBaoCaoTuyChon(batDau, batDau.plusDays(1), false, 0, false).balances(nguon).size());
    }

    private TonTheoLo lot(int item, String batch, int opening, int received, int issued) {
        return new TonTheoLo(item, "VT" + item, "Vật tư " + item, "Cái", batch, LocalDate.of(2027, 12, 31),
                BigDecimal.valueOf(opening), BigDecimal.valueOf(received), BigDecimal.valueOf(issued),
                BigDecimal.valueOf(opening + received - issued));
    }
}
