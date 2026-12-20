package vn.clinicmanagement.infrastructure.persistence.tiepdon.lichhen;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class LichHenTiepDonRepositoryTest {
    @Test
    void requiresARealBirthDateBeforeCreatingAPatientForAnAppointment() {
        LocalDate homNay = LocalDate.of(2026, 12, 12);
        assertThrows(IllegalStateException.class, () -> LichHenTiepDonRepository.checkNgaySinhBenhNhanMoi(null, homNay));
        assertThrows(IllegalStateException.class, () -> LichHenTiepDonRepository.checkNgaySinhBenhNhanMoi(homNay.plusDays(1), homNay));
        assertEquals(homNay, LichHenTiepDonRepository.checkNgaySinhBenhNhanMoi(homNay, homNay));
        LocalDate thucTeNgaySinh = LocalDate.of(1988, 6, 14);
        assertEquals(thucTeNgaySinh, LichHenTiepDonRepository.checkNgaySinhBenhNhanMoi(thucTeNgaySinh, homNay));
    }
}
