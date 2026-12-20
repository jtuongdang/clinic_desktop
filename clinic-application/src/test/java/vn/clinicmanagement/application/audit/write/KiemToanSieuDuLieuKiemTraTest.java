package vn.clinicmanagement.application.audit.write;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KiemToanSieuDuLieuKiemTraTest {

    private static final Integer HOP_LE_MA_NGUOI_THUC_HIEN = 1;
    private static final Integer HOP_LE_MA_VAI_TRO = 10;
    private static final String HOP_LE_MA_VAI_TRO_THANH_VIEN = "DOCTOR";
    private static final Integer HOP_LE_MA_CO_SO = 2;
    private static final Integer HOP_LE_MA_KHOA = 3;
    private static final KiemToanHanhDongMa HOP_LE_HANH_DONG = KiemToanHanhDongMa.PATIENT_VIEW;
    private static final KiemToanTaiNguyenLoai LOAI_HOP_LE_TAI_NGUYEN = KiemToanTaiNguyenLoai.PATIENT;
    private static final Integer MA_HOP_LE_TAI_NGUYEN = 100;
    private static final KiemToanKetQua HOP_LE_KET_QUA = KiemToanKetQua.SUCCESS;
    private static final Instant THOI_DIEM_XAY_RA_HOP_LE = Instant.now();
    private static final String MA_HOP_LE_MAY_TRAM = "WS-01";
    private static final UUID HOP_LE_MA_LIEN_KET = UUID.randomUUID();

    @Test
    @DisplayName("Private constructor should be private and instantiable via reflection")
    void constructor_isPrivate() throws Exception {
        Constructor<KiemToanSieuDuLieuKiemTra> hamKhoiTao = KiemToanSieuDuLieuKiemTra.class.getDeclaredConstructor();
        assertTrue(Modifier.isPrivate(hamKhoiTao.getModifiers()));
        hamKhoiTao.setAccessible(true);
        KiemToanSieuDuLieuKiemTra theHien = hamKhoiTao.newInstance();
        assertNotNull(theHien);
    }

    @Test
    @DisplayName("Valid complete metadata passes validation")
    void validate_completeValidMetadata_succeeds() {
        assertDoesNotThrow(() -> KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                HOP_LE_MA_NGUOI_THUC_HIEN,
                HOP_LE_MA_VAI_TRO,
                HOP_LE_MA_VAI_TRO_THANH_VIEN,
                HOP_LE_MA_CO_SO,
                HOP_LE_MA_KHOA,
                HOP_LE_HANH_DONG,
                LOAI_HOP_LE_TAI_NGUYEN,
                MA_HOP_LE_TAI_NGUYEN,
                HOP_LE_KET_QUA,
                THOI_DIEM_XAY_RA_HOP_LE,
                MA_HOP_LE_MAY_TRAM,
                HOP_LE_MA_LIEN_KET));
    }

    @Test
    @DisplayName("Valid anonymous metadata with null actor, role, and resource passes validation")
    void validate_anonymousMetadataWithNullActorRoleAndResource_succeeds() {
        assertDoesNotThrow(() -> KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                null, // actorEmployeeId
                null, // roleId
                null, // roleCode
                null, // facilityId
                null, // departmentId
                KiemToanHanhDongMa.AUTH_LOGIN_FAILED,
                null, // resourceType
                null, // resourceId
                KiemToanKetQua.FAILURE,
                THOI_DIEM_XAY_RA_HOP_LE,
                null, // workstationId
                HOP_LE_MA_LIEN_KET));
    }

    @Test
    @DisplayName("Valid anonymous metadata with facility and workstation passes validation")
    void validate_anonymousMetadataWithFacilityAndWorkstation_succeeds() {
        assertDoesNotThrow(() -> KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                null,
                null,
                null,
                HOP_LE_MA_CO_SO,
                HOP_LE_MA_KHOA,
                KiemToanHanhDongMa.AUTH_ACCESS_DENIED,
                null,
                null,
                KiemToanKetQua.DENIED,
                THOI_DIEM_XAY_RA_HOP_LE,
                MA_HOP_LE_MAY_TRAM,
                HOP_LE_MA_LIEN_KET));
    }

    @Test
    @DisplayName("Non-positive actorEmployeeId is rejected with IllegalArgumentException")
    void validate_nonPositiveActorEmployeeId_throwsException() {
        IllegalArgumentException ex0 = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        0, HOP_LE_MA_VAI_TRO, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
        assertEquals("actorEmployeeId must be positive when present.", ex0.getMessage());

        IllegalArgumentException exNeg = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        -1, HOP_LE_MA_VAI_TRO, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
        assertEquals("actorEmployeeId must be positive when present.", exNeg.getMessage());
    }

    @Test
    @DisplayName("Non-positive roleId is rejected with IllegalArgumentException")
    void validate_nonPositiveRoleId_throwsException() {
        IllegalArgumentException ex0 = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, 0, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
        assertEquals("roleId must be positive when present.", ex0.getMessage());

        IllegalArgumentException exNeg = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, -1, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
        assertEquals("roleId must be positive when present.", exNeg.getMessage());
    }

    @Test
    @DisplayName("Non-positive facilityId is rejected with IllegalArgumentException")
    void validate_nonPositiveFacilityId_throwsException() {
        IllegalArgumentException ex0 = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, HOP_LE_MA_VAI_TRO_THANH_VIEN, 0, HOP_LE_MA_KHOA,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
        assertEquals("facilityId must be positive when present.", ex0.getMessage());

        IllegalArgumentException exNeg = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, HOP_LE_MA_VAI_TRO_THANH_VIEN, -5, HOP_LE_MA_KHOA,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
        assertEquals("facilityId must be positive when present.", exNeg.getMessage());
    }

    @Test
    @DisplayName("Non-positive departmentId is rejected with IllegalArgumentException")
    void validate_nonPositiveDepartmentId_throwsException() {
        IllegalArgumentException ex0 = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, 0,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
        assertEquals("departmentId must be positive when present.", ex0.getMessage());

        IllegalArgumentException exNeg = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, -10,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
        assertEquals("departmentId must be positive when present.", exNeg.getMessage());
    }

    @Test
    @DisplayName("Non-positive resourceId is rejected with IllegalArgumentException")
    void validate_nonPositiveResourceId_throwsException() {
        IllegalArgumentException ex0 = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, 0, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
        assertEquals("resourceId must be positive when present.", ex0.getMessage());

        IllegalArgumentException exNeg = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, -1, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
        assertEquals("resourceId must be positive when present.", exNeg.getMessage());
    }

    @Test
    @DisplayName("Mismatched roleId and roleCode presence is rejected with IllegalArgumentException")
    void validate_mismatchedRoleIdAndRoleCode_throwsException() {
        // Có `roleId` nhưng thiếu `roleCode`.
        IllegalArgumentException ex1 = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, null, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
        assertEquals("Role ID and role code must both be present or both be absent.", ex1.getMessage());

        // Có `roleCode` nhưng thiếu `roleId`.
        IllegalArgumentException ex2 = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, null, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
        assertEquals("Role ID and role code must both be present or both be absent.", ex2.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "doctor",
            "_DOCTOR",
            "1DOCTOR",
            "DOCTOR-ROLE",
            "DOC TOR",
            "DOCTOR@HOSPITAL",
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" // 51 chars
    })
    @DisplayName("Invalid roleCode pattern is rejected with IllegalArgumentException")
    void validate_invalidRoleCodePattern_throwsException(String invalidRoleCode) {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, invalidRoleCode, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
        assertEquals("roleCode must be a normalized role code.", ex.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "D",
            "DOCTOR",
            "ROLE_123",
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" // Đúng 50 ký tự.
    })
    @DisplayName("Valid roleCode pattern passes validation")
    void validate_validRoleCodePattern_succeeds(String validRoleCode) {
        assertDoesNotThrow(() -> KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, validRoleCode, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
    }

    @Test
    @DisplayName("Mismatched resourceType and resourceId presence is rejected with IllegalArgumentException")
    void validate_mismatchedResourceTypeAndResourceId_throwsException() {
        // Có `resourceType` nhưng thiếu `resourceId`.
        IllegalArgumentException ex1 = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, null, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
        assertEquals("Resource type and resource ID must both be present or absent.", ex1.getMessage());

        // Có `resourceId` nhưng thiếu `resourceType`.
        IllegalArgumentException ex2 = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                        HOP_LE_HANH_DONG, null, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
        assertEquals("Resource type and resource ID must both be present or absent.", ex2.getMessage());
    }

    @Test
    @DisplayName("Missing actionCode is rejected with IllegalArgumentException")
    void validate_missingActionCode_throwsException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                        null, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
        assertEquals("actionCode is required.", ex.getMessage());
    }

    @Test
    @DisplayName("Missing outcome is rejected with IllegalArgumentException")
    void validate_missingOutcome_throwsException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, null,
                        THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
        assertEquals("outcome is required.", ex.getMessage());
    }

    @Test
    @DisplayName("Missing occurredAtUtc is rejected with IllegalArgumentException")
    void validate_missingOccurredAtUtc_throwsException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                        null, MA_HOP_LE_MAY_TRAM, HOP_LE_MA_LIEN_KET));
        assertEquals("occurredAtUtc is required.", ex.getMessage());
    }

    @Test
    @DisplayName("Missing correlationId is rejected with IllegalArgumentException")
    void validate_missingCorrelationId_throwsException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, MA_HOP_LE_MAY_TRAM, null));
        assertEquals("correlationId is required.", ex.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "-WS01",
            ".WS01",
            ":WS01",
            "_WS01",
            "WS 01",
            "WS#01",
            "WS/01",
            "WS@01"
    })
    @DisplayName("Invalid workstationId pattern is rejected with IllegalArgumentException")
    void validate_invalidWorkstationIdPattern_throwsException(String invalidWorkstationId) {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, invalidWorkstationId, HOP_LE_MA_LIEN_KET));
        assertEquals("workstationId must be a bounded identifier.", ex.getMessage());
    }

    @Test
    @DisplayName("WorkstationId exceeding 100 characters is rejected with IllegalArgumentException")
    void validate_workstationIdExceedsMaxLength_throwsException() {
        String maMayTramQuaDai = "W" + "x".repeat(100); // 101 characters
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                        HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                        HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                        THOI_DIEM_XAY_RA_HOP_LE, maMayTramQuaDai, HOP_LE_MA_LIEN_KET));
        assertEquals("workstationId must be a bounded identifier.", ex.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "A",
            "WS-01",
            "PC_ROOM_101",
            "192.168.1.1:8080",
            "workstation.clinic.internal"
    })
    @DisplayName("Valid workstationId pattern passes validation")
    void validate_validWorkstationIdPattern_succeeds(String validWorkstationId) {
        assertDoesNotThrow(() -> KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                THOI_DIEM_XAY_RA_HOP_LE, validWorkstationId, HOP_LE_MA_LIEN_KET));
    }

    @Test
    @DisplayName("WorkstationId of exactly 100 characters passes validation")
    void validate_workstationIdExactlyMaxLength_succeeds() {
        String maToiDaMayTram = "W" + "x".repeat(99); // 100 characters
        assertDoesNotThrow(() -> KiemToanSieuDuLieuKiemTra.checkSieuDuLieuKiemToan(
                HOP_LE_MA_NGUOI_THUC_HIEN, HOP_LE_MA_VAI_TRO, HOP_LE_MA_VAI_TRO_THANH_VIEN, HOP_LE_MA_CO_SO, HOP_LE_MA_KHOA,
                HOP_LE_HANH_DONG, LOAI_HOP_LE_TAI_NGUYEN, MA_HOP_LE_TAI_NGUYEN, HOP_LE_KET_QUA,
                THOI_DIEM_XAY_RA_HOP_LE, maToiDaMayTram, HOP_LE_MA_LIEN_KET));
    }
}
