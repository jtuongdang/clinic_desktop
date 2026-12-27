package vn.clinicmanagement.domain.common.valueobjects;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NgayKhoangTest {

    @Test
    void rejectsEndDateBeforeKnownStartDate() {
        LocalDate batDau = LocalDate.of(2025, 1, 10);

        assertThrows(IllegalArgumentException.class,
                () -> new NgayKhoang(batDau, LocalDate.of(2025, 1, 9)));
    }

    @Test
    void acceptsUnknownStartDateWithoutClaimingDateMembership() {
        LocalDate ketThuc = LocalDate.of(2025, 1, 12);
        NgayKhoang khoang = new NgayKhoang(null, ketThuc);

        assertFalse(khoang.contains(LocalDate.of(2025, 1, 11)));
        assertFalse(khoang.contains(null));
        assertTrue(khoang.toString().startsWith("Chưa rõ -> "));
    }

    @Test
    void containsBothInclusiveEndpointsAndRejectsDatesOutsideRange() {
        LocalDate batDau = LocalDate.of(2025, 1, 10);
        LocalDate ketThuc = LocalDate.of(2025, 1, 12);
        NgayKhoang khoang = new NgayKhoang(batDau, ketThuc);

        assertTrue(khoang.contains(batDau));
        assertTrue(khoang.contains(ketThuc));
        assertTrue(khoang.contains(LocalDate.of(2025, 1, 11)));
        assertFalse(khoang.contains(LocalDate.of(2025, 1, 9)));
        assertFalse(khoang.contains(LocalDate.of(2025, 1, 13)));
        assertFalse(khoang.contains(null));
    }

    @Test
    void openEndedRangeContainsDatesFromStartOnward() {
        LocalDate batDau = LocalDate.of(2025, 1, 10);
        NgayKhoang khoang = new NgayKhoang(batDau, null);

        assertTrue(khoang.contains(batDau));
        assertTrue(khoang.contains(LocalDate.of(2025, 1, 11)));
        assertFalse(khoang.contains(LocalDate.of(2025, 1, 9)));
    }

    @Test
    void overlapIncludesSharedBoundaryAndRejectsDisjointRanges() {
        NgayKhoang dauTien = new NgayKhoang(
                LocalDate.of(2025, 1, 10), LocalDate.of(2025, 1, 12));
        NgayKhoang tiepGiap = new NgayKhoang(
                LocalDate.of(2025, 1, 12), LocalDate.of(2025, 1, 15));
        NgayKhoang roiNhau = new NgayKhoang(
                LocalDate.of(2025, 1, 13), LocalDate.of(2025, 1, 15));

        assertTrue(dauTien.overlaps(tiepGiap));
        assertTrue(tiepGiap.overlaps(dauTien));
        assertFalse(dauTien.overlaps(roiNhau));
        assertFalse(roiNhau.overlaps(dauTien));
        assertFalse(dauTien.overlaps(null));
    }

    @Test
    void openEndedRangesOverlapLaterRangesButNotEarlierDisjointRanges() {
        NgayKhoang khongGioiHanKetThuc = new NgayKhoang(
                LocalDate.of(2025, 1, 10), null);
        NgayKhoang sau = new NgayKhoang(
                LocalDate.of(2025, 1, 20), LocalDate.of(2025, 1, 25));
        NgayKhoang earlier = new NgayKhoang(
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 9));

        assertTrue(khongGioiHanKetThuc.overlaps(sau));
        assertTrue(sau.overlaps(khongGioiHanKetThuc));
        assertFalse(khongGioiHanKetThuc.overlaps(earlier));
        assertFalse(earlier.overlaps(khongGioiHanKetThuc));
    }

    @Test
    void unknownStartRangeConservativelyOverlapsEarlierAndTouchingRanges() {
        NgayKhoang chuaRoBatDau = new NgayKhoang(null, LocalDate.of(2025, 1, 12));
        NgayKhoang earlier = new NgayKhoang(LocalDate.of(2020, 1, 1), LocalDate.of(2020, 1, 2));
        NgayKhoang tiepGiap = new NgayKhoang(LocalDate.of(2025, 1, 12), LocalDate.of(2025, 1, 15));
        NgayKhoang sau = new NgayKhoang(LocalDate.of(2025, 1, 13), LocalDate.of(2025, 1, 15));

        assertTrue(chuaRoBatDau.overlaps(earlier));
        assertTrue(earlier.overlaps(chuaRoBatDau));
        assertTrue(chuaRoBatDau.overlaps(tiepGiap));
        assertTrue(tiepGiap.overlaps(chuaRoBatDau));
        assertFalse(chuaRoBatDau.overlaps(sau));
        assertFalse(sau.overlaps(chuaRoBatDau));
    }
}
