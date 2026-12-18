package vn.clinicmanagement.infrastructure.persistence.reception;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class LichHenTiepDonRepositoryTest {
    @Test
    void requiresARealBirthDateBeforeCreatingAPatientForAnAppointment() {
        LocalDate homNay = LocalDate.of(2026, 12, 12);
        assertThrows(IllegalStateException.class, () -> LichHenTiepDonRepository.requireBirthDateForNewPatient(null, homNay));
        assertThrows(IllegalStateException.class, () -> LichHenTiepDonRepository.requireBirthDateForNewPatient(homNay.plusDays(1), homNay));
        assertEquals(homNay, LichHenTiepDonRepository.requireBirthDateForNewPatient(homNay, homNay));
        LocalDate thucTeNgaySinh = LocalDate.of(1988, 6, 14);
        assertEquals(thucTeNgaySinh, LichHenTiepDonRepository.requireBirthDateForNewPatient(thucTeNgaySinh, homNay));
    }
}
