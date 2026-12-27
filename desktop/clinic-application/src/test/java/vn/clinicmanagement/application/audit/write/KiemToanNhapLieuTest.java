package vn.clinicmanagement.application.audit.write;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class KiemToanNhapLieuTest {
    private static final Instant THOI_DIEM_XAY_RA = Instant.parse("2026-01-02T03:04:05Z");
    private static final UUID MA_LIEN_KET = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

    @Test
    void acceptsOnlyWhitelistedTypedMetadataAndPreservesUtcInstant() {
        HeThongKiemToanNhapLieu banGhi = new HeThongKiemToanNhapLieu(
                null, null, null, null, null, KiemToanHanhDongMa.AUTH_LOGIN_FAILED,
                null, null, KiemToanKetQua.FAILURE, KiemToanLyDoMa.AUTH_INVALID,
                THOI_DIEM_XAY_RA, "station-01", MA_LIEN_KET);

        assertEquals(KiemToanHanhDongMa.AUTH_LOGIN_FAILED, banGhi.maHanhDong());
        assertEquals(KiemToanKetQua.FAILURE, banGhi.ketQua());
        assertEquals(THOI_DIEM_XAY_RA, banGhi.thoiDiemPhatSinhUTC());
        assertEquals(MA_LIEN_KET, banGhi.maTuongQuan());
    }

    @Test
    void rejectsUnpairedRoleAndResourceMetadata() {
        assertThrows(IllegalArgumentException.class, () -> new HeThongKiemToanNhapLieu(
                null, 2, null, null, null, KiemToanHanhDongMa.AUTH_LOGIN_SUCCESS,
                null, null, KiemToanKetQua.SUCCESS, null, THOI_DIEM_XAY_RA, null, MA_LIEN_KET));
        assertThrows(IllegalArgumentException.class, () -> new HeThongKiemToanNhapLieu(
                null, null, null, null, null, KiemToanHanhDongMa.PATIENT_VIEW,
                KiemToanTaiNguyenLoai.PATIENT, null, KiemToanKetQua.SUCCESS, null,
                THOI_DIEM_XAY_RA, null, MA_LIEN_KET));
    }

    @Test
    void rejectsFreeTextLikeRoleAndWorkstationValues() {
        assertThrows(IllegalArgumentException.class, () -> new HeThongKiemToanNhapLieu(
                null, 2, "Doctor account", null, null, KiemToanHanhDongMa.AUTH_LOGIN_SUCCESS,
                null, null, KiemToanKetQua.SUCCESS, null, THOI_DIEM_XAY_RA, null, MA_LIEN_KET));
        assertThrows(IllegalArgumentException.class, () -> new HeThongKiemToanNhapLieu(
                null, null, null, null, null, KiemToanHanhDongMa.AUTH_LOGIN_SUCCESS,
                null, null, KiemToanKetQua.SUCCESS, null, THOI_DIEM_XAY_RA, "station 01", MA_LIEN_KET));
    }

    @Test
    void requiresAnAuthenticatedActorAndVisitForMedicalRecordEntries() {
        assertThrows(IllegalArgumentException.class, () -> new YTeRecordKiemToanNhapLieu(
                17, 0, null, null, null, null, KiemToanHanhDongMa.EMR_VIEW,
                KiemToanKetQua.SUCCESS, null, THOI_DIEM_XAY_RA, null, MA_LIEN_KET));
        assertThrows(IllegalArgumentException.class, () -> new YTeRecordKiemToanNhapLieu(
                0, 7, null, null, null, null, KiemToanHanhDongMa.EMR_VIEW,
                KiemToanKetQua.SUCCESS, null, THOI_DIEM_XAY_RA, null, MA_LIEN_KET));

        YTeRecordKiemToanNhapLieu banGhi = new YTeRecordKiemToanNhapLieu(
                17, 7, 2, "DOCTOR", 3, 5, KiemToanHanhDongMa.EMR_VIEW,
                KiemToanKetQua.SUCCESS, null, THOI_DIEM_XAY_RA, "room-02", MA_LIEN_KET);

        assertEquals(KiemToanTaiNguyenLoai.VISIT, banGhi.resourceType());
        assertEquals(17, banGhi.resourceId());
        assertEquals(7, banGhi.idNhanVienTacDong());
    }
}
