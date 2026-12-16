package vn.clinicmanagement.infrastructure.persistence.reception;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class LichHenTiepDonRepositoryTest {
    @Test
    void requiresARealBirthDateBeforeCreatingAPatientForAnAppointment() {
        LocalDate today = LocalDate.of(2026, 12, 12);
        assertThrows(IllegalStateException.class, () -> LichHenTiepDonRepository.requireBirthDateForNewPatient(null, today));
        assertThrows(IllegalStateException.class, () -> LichHenTiepDonRepository.requireBirthDateForNewPatient(today.plusDays(1), today));
        assertEquals(today, LichHenTiepDonRepository.requireBirthDateForNewPatient(today, today));
        LocalDate actualBirthDate = LocalDate.of(1988, 6, 14);
        assertEquals(actualBirthDate, LichHenTiepDonRepository.requireBirthDateForNewPatient(actualBirthDate, today));
    }
}
