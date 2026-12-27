package vn.clinicmanagement.domain.examination;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("TransferReasonCode domain taxonomy and role eligibility tests")
class TransferLyDoMaTest {

    private static final String VAI_TRO_TIEP_DON = "RECEPTIONIST";
    private static final String VAI_TRO_BAC_SI = "DOCTOR";

    @Test
    @DisplayName("Taxonomy defines exactly six approved transfer reason codes")
    void taxonomyContainsExactlySixApprovedCodes() {
        TransferLyDoMa[] cacGiaTri = TransferLyDoMa.values();
        assertEquals(6, cacGiaTri.length, "Must define exactly 6 approved transfer reason codes");

        List<String> cacTen = Arrays.stream(cacGiaTri).map(Enum::name).toList();
        assertTrue(cacTen.contains("RECEPTION_TRIAGE_CORRECTION"));
        assertTrue(cacTen.contains("PATIENT_SPECIALTY_PREFERENCE"));
        assertTrue(cacTen.contains("CLINIC_LOAD_BALANCING"));
        assertTrue(cacTen.contains("CLINICAL_SPECIALTY_REFERRAL"));
        assertTrue(cacTen.contains("DIAGNOSTIC_EQUIPMENT_NEED"));
        assertTrue(cacTen.contains("CLINICIAN_EMERGENCY_HANDOFF"));
    }

    @Test
    @DisplayName("RECEPTION_TRIAGE_CORRECTION is eligible for RECEPTIONIST only")
    void receptionTriageCorrectionAllowedOnlyForReceptionist() {
        TransferLyDoMa ma = TransferLyDoMa.RECEPTION_TRIAGE_CORRECTION;

        assertEquals(Set.of(VAI_TRO_TIEP_DON), ma.getAllowedRoleCodes());
        assertTrue(ma.isEligibleRole(VAI_TRO_TIEP_DON));
        assertTrue(ma.isAllowedForRole(VAI_TRO_TIEP_DON));
        assertTrue(ma.isAllowedRole(VAI_TRO_TIEP_DON));
        assertTrue(ma.allowsRole(VAI_TRO_TIEP_DON));

        assertFalse(ma.isEligibleRole(VAI_TRO_BAC_SI));
        assertFalse(ma.isAllowedForRole(VAI_TRO_BAC_SI));
        assertFalse(ma.isAllowedRole(VAI_TRO_BAC_SI));
        assertFalse(ma.allowsRole(VAI_TRO_BAC_SI));
    }

    @Test
    @DisplayName("PATIENT_SPECIALTY_PREFERENCE is eligible for RECEPTIONIST and DOCTOR")
    void patientSpecialtyPreferenceAllowedForReceptionistAndDoctor() {
        TransferLyDoMa ma = TransferLyDoMa.PATIENT_SPECIALTY_PREFERENCE;

        assertEquals(Set.of(VAI_TRO_TIEP_DON, VAI_TRO_BAC_SI), ma.getAllowedRoleCodes());
        assertTrue(ma.isEligibleRole(VAI_TRO_TIEP_DON));
        assertTrue(ma.isEligibleRole(VAI_TRO_BAC_SI));
        assertTrue(ma.isAllowedForRole(VAI_TRO_TIEP_DON));
        assertTrue(ma.isAllowedForRole(VAI_TRO_BAC_SI));
    }

    @Test
    @DisplayName("CLINIC_LOAD_BALANCING is eligible for RECEPTIONIST and DOCTOR")
    void clinicLoadBalancingAllowedForReceptionistAndDoctor() {
        TransferLyDoMa ma = TransferLyDoMa.CLINIC_LOAD_BALANCING;

        assertEquals(Set.of(VAI_TRO_TIEP_DON, VAI_TRO_BAC_SI), ma.getAllowedRoleCodes());
        assertTrue(ma.isEligibleRole(VAI_TRO_TIEP_DON));
        assertTrue(ma.isEligibleRole(VAI_TRO_BAC_SI));
        assertTrue(ma.isAllowedForRole(VAI_TRO_TIEP_DON));
        assertTrue(ma.isAllowedForRole(VAI_TRO_BAC_SI));
    }

    @Test
    @DisplayName("CLINICAL_SPECIALTY_REFERRAL is eligible for DOCTOR only")
    void clinicalSpecialtyReferralAllowedOnlyForDoctor() {
        TransferLyDoMa ma = TransferLyDoMa.CLINICAL_SPECIALTY_REFERRAL;

        assertEquals(Set.of(VAI_TRO_BAC_SI), ma.getAllowedRoleCodes());
        assertTrue(ma.isEligibleRole(VAI_TRO_BAC_SI));
        assertTrue(ma.isAllowedForRole(VAI_TRO_BAC_SI));

        assertFalse(ma.isEligibleRole(VAI_TRO_TIEP_DON));
        assertFalse(ma.isAllowedForRole(VAI_TRO_TIEP_DON));
    }

    @Test
    @DisplayName("DIAGNOSTIC_EQUIPMENT_NEED is eligible for DOCTOR only")
    void diagnosticEquipmentNeedAllowedOnlyForDoctor() {
        TransferLyDoMa ma = TransferLyDoMa.DIAGNOSTIC_EQUIPMENT_NEED;

        assertEquals(Set.of(VAI_TRO_BAC_SI), ma.getAllowedRoleCodes());
        assertTrue(ma.isEligibleRole(VAI_TRO_BAC_SI));
        assertTrue(ma.isAllowedForRole(VAI_TRO_BAC_SI));

        assertFalse(ma.isEligibleRole(VAI_TRO_TIEP_DON));
        assertFalse(ma.isAllowedForRole(VAI_TRO_TIEP_DON));
    }

    @Test
    @DisplayName("CLINICIAN_EMERGENCY_HANDOFF is eligible for DOCTOR only")
    void clinicianEmergencyHandoffAllowedOnlyForDoctor() {
        TransferLyDoMa ma = TransferLyDoMa.CLINICIAN_EMERGENCY_HANDOFF;

        assertEquals(Set.of(VAI_TRO_BAC_SI), ma.getAllowedRoleCodes());
        assertTrue(ma.isEligibleRole(VAI_TRO_BAC_SI));
        assertTrue(ma.isAllowedForRole(VAI_TRO_BAC_SI));

        assertFalse(ma.isEligibleRole(VAI_TRO_TIEP_DON));
        assertFalse(ma.isAllowedForRole(VAI_TRO_TIEP_DON));
    }

    @ParameterizedTest
    @EnumSource(TransferLyDoMa.class)
    @DisplayName("Null role code is safely denied across all query methods")
    void nullRoleCodeIsDeniedNullSafely(TransferLyDoMa code) {
        assertFalse(code.isEligibleRole(null));
        assertFalse(code.isAllowedForRole(null));
        assertFalse(code.isAllowedRole(null));
        assertFalse(code.allowsRole(null));
    }

    @ParameterizedTest
    @EnumSource(TransferLyDoMa.class)
    @DisplayName("Allowed role codes set is unmodifiable and prevents mutation")
    void allowedRoleCodesSetIsImmutable(TransferLyDoMa code) {
        Set<String> tapHop1 = code.getAllowedRoleCodes();
        Set<String> tapHop2 = code.allowedRoleCodes();

        assertEquals(tapHop1, tapHop2);
        assertThrows(UnsupportedOperationException.class, () -> tapHop1.add("ADMIN"));
        assertThrows(UnsupportedOperationException.class, () -> tapHop1.remove(VAI_TRO_BAC_SI));
        assertThrows(UnsupportedOperationException.class, () -> tapHop1.remove(VAI_TRO_TIEP_DON));
        assertThrows(UnsupportedOperationException.class, tapHop1::clear);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "ADMIN", "PHARMACIST", "CASHIER", "LAB_TECH", "NURSE", "HEAD_DOCTOR",
            "ACCOUNTANT", "UNKNOWN", "SUPERUSER", "", "   "
    })
    @DisplayName("Non-eligible and unknown roles are denied for all transfer reason codes")
    void nonEligibleAndUnknownRolesAreDenied(String unknownRole) {
        for (TransferLyDoMa ma : TransferLyDoMa.values()) {
            assertFalse(ma.isEligibleRole(unknownRole),
                    () -> ma + " must deny unknown role: " + unknownRole);
            assertFalse(ma.isAllowedForRole(unknownRole));
            assertFalse(ma.isAllowedRole(unknownRole));
            assertFalse(ma.allowsRole(unknownRole));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "receptionist", "doctor", "RECEPTIONIST ", " DOCTOR ", "Doctor", "Receptionist"
    })
    @DisplayName("Exact role code matching is enforced (no trimming or case folding)")
    void exactRoleCodeMatchingIsEnforced(String inexactRole) {
        for (TransferLyDoMa ma : TransferLyDoMa.values()) {
            assertFalse(ma.isEligibleRole(inexactRole),
                    () -> ma + " must deny inexact role: '" + inexactRole + "'");
            assertFalse(ma.isAllowedForRole(inexactRole));
        }
    }
}
