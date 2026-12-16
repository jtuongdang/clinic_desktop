package vn.clinicmanagement.desktop.modules.cabinet.dialogs;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.cabinet.TuTrucConnection.TonTheoLo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TuTrucBaoCaoTuyChonTest {
    @Test void customRangeIncludesTheSelectedEndMinute() {
        var start = LocalDateTime.of(2026, 12, 15, 0, 0);
        var end = LocalDateTime.of(2026, 12, 16, 23, 59);
        assertArrayEquals(new LocalDateTime[]{start, end.plusMinutes(1)},
                TuTrucBaoCaoTuyChon.period(0, start, end, 2026, 1));
        assertThrows(IllegalArgumentException.class,
                () -> TuTrucBaoCaoTuyChon.period(0, end, start, 2026, 1));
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
        var source = List.of(lot(1, "A", 2, 3, 1), lot(1, "B", 4, 0, 2), lot(2, "C", 1, 0, 0));
        var start = LocalDateTime.of(2026, 12, 15, 0, 0);
        var options = new TuTrucBaoCaoTuyChon(start, start.plusDays(1), true, 1, false);
        var rows = options.balances(source);
        assertEquals(1, rows.size());
        var merged = rows.get(0);
        assertEquals(BigDecimal.valueOf(6), merged.opening());
        assertEquals(BigDecimal.valueOf(3), merged.received());
        assertEquals(BigDecimal.valueOf(3), merged.issued());
        assertEquals(BigDecimal.valueOf(6), merged.ending());
        assertEquals("", merged.batch());
        assertNull(merged.expiry());
        assertEquals(3, new TuTrucBaoCaoTuyChon(start, start.plusDays(1), false, 0, false).balances(source).size());
    }

    private TonTheoLo lot(int item, String batch, int opening, int received, int issued) {
        return new TonTheoLo(item, "VT" + item, "Vật tư " + item, "Cái", batch, LocalDate.of(2027, 12, 31),
                BigDecimal.valueOf(opening), BigDecimal.valueOf(received), BigDecimal.valueOf(issued),
                BigDecimal.valueOf(opening + received - issued));
    }
}
