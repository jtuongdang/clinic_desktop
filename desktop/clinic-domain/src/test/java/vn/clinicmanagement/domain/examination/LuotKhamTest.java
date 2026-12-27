package vn.clinicmanagement.domain.examination;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.common.events.EMRDaKhoaSuKien;
import vn.clinicmanagement.domain.common.events.LuotKhamDaHoanTatSuKien;
import vn.clinicmanagement.domain.common.events.LuotKhamDaBatDauSuKien;
import vn.clinicmanagement.domain.common.exceptions.EMRDaKhoaNgoaiLe;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LuotKhamTest {

    @Test
    void startExamTransitionsWaitingVisitAndRegistersStartEvent() {
        LuotKham luotKham = visitInState(TrangThaiLuotKham.CHO_KHAM);

        luotKham.startExam();

        assertEquals(TrangThaiLuotKham.DANG_KHAM, luotKham.getTrangThai());
        assertNotNull(luotKham.getThoiGianBatDauKham());
        assertEquals(1, luotKham.getDomainEvents().size());
        LuotKhamDaBatDauSuKien suKien = assertInstanceOf(
                LuotKhamDaBatDauSuKien.class, luotKham.getDomainEvents().get(0));
        assertEquals(42, suKien.getVisitId());
        assertEquals(7, suKien.getPatientId());
        assertEquals(11, suKien.getDoctorId());
    }

    @ParameterizedTest
    @EnumSource(value = TrangThaiLuotKham.class, mode = EnumSource.Mode.EXCLUDE, names = "CHO_KHAM")
    void startExamRejectsNonWaitingStateWithoutChangingVisitOrEvents(TrangThaiLuotKham initialState) {
        LuotKham luotKham = visitInState(initialState);
        LocalDateTime gioBatDau = LocalDateTime.of(2026, 10, 20, 9, 15);
        luotKham.setThoiGianBatDauKham(gioBatDau);
        luotKham.registerDomainEvent(new LuotKhamDaBatDauSuKien(42, 7, 11));
        List<?> cacSuKienTruoc = luotKham.getDomainEvents();

        assertThrows(IllegalStateException.class, luotKham::startExam);

        assertEquals(initialState, luotKham.getTrangThai());
        assertEquals(gioBatDau, luotKham.getThoiGianBatDauKham());
        assertEquals(cacSuKienTruoc, luotKham.getDomainEvents());
    }

    @Test
    void completeExamTransitionsActiveVisitAndRegistersCompletionEvent() {
        LuotKham luotKham = visitInState(TrangThaiLuotKham.DANG_KHAM);

        luotKham.completeExam();

        assertEquals(TrangThaiLuotKham.HOAN_THANH, luotKham.getTrangThai());
        assertNotNull(luotKham.getThoiGianKetThucKham());
        assertEquals(1, luotKham.getDomainEvents().size());
        LuotKhamDaHoanTatSuKien suKien = assertInstanceOf(
                LuotKhamDaHoanTatSuKien.class, luotKham.getDomainEvents().get(0));
        assertEquals(42, suKien.getVisitId());
        assertEquals(7, suKien.getPatientId());
        assertEquals(11, suKien.getDoctorId());
    }

    @ParameterizedTest
    @EnumSource(value = TrangThaiLuotKham.class, mode = EnumSource.Mode.EXCLUDE,
            names = {"DANG_KHAM", "HOAN_THANH"})
    void completeExamRejectsNonActiveStateWithoutChangingVisit(TrangThaiLuotKham initialState) {
        LuotKham luotKham = visitInState(initialState);
        LocalDateTime thoiGianHoanTat = LocalDateTime.of(2026, 10, 20, 9, 15);
        luotKham.setThoiGianKetThucKham(thoiGianHoanTat);
        luotKham.registerDomainEvent(new LuotKhamDaBatDauSuKien(42, 7, 11));
        List<?> cacSuKienTruoc = luotKham.getDomainEvents();

        assertThrows(IllegalStateException.class, luotKham::completeExam);

        assertEquals(initialState, luotKham.getTrangThai());
        assertEquals(thoiGianHoanTat, luotKham.getThoiGianKetThucKham());
        assertEquals(cacSuKienTruoc, luotKham.getDomainEvents());
    }

    @Test
    void completeExamUpdatesUnlockedCompletedVisitWithoutPublishingAnotherCompletionEvent() {
        LuotKham luotKham = visitInState(TrangThaiLuotKham.DANG_KHAM);
        LocalDateTime dauTienHoanTat = LocalDateTime.now().minusMinutes(10);
        luotKham.completeExam(dauTienHoanTat);
        List<?> cacSuKienTruoc = List.copyOf(luotKham.getDomainEvents());
        LocalDateTime daCapNhatHoanTat = dauTienHoanTat.plusMinutes(5);

        luotKham.completeExam(daCapNhatHoanTat);

        assertEquals(TrangThaiLuotKham.HOAN_THANH, luotKham.getTrangThai());
        assertEquals(daCapNhatHoanTat, luotKham.getThoiGianKetThucKham());
        assertEquals(cacSuKienTruoc, luotKham.getDomainEvents());
    }

    @ParameterizedTest
    @EnumSource(value = TrangThaiLuotKham.class, names = {"DANG_KHAM", "HOAN_THANH"})
    void completeExamRejectsLockedEmrWithoutChangingVisitOrEvents(TrangThaiLuotKham initialState) {
        LuotKham luotKham = visitInState(initialState);
        LocalDateTime thoiGianHoanTat = LocalDateTime.of(2026, 10, 20, 9, 15);
        luotKham.setThoiGianKetThucKham(thoiGianHoanTat);
        luotKham.lockEmr("synthetic-signature", 11);
        List<?> cacSuKienTruoc = luotKham.getDomainEvents();

        assertThrows(EMRDaKhoaNgoaiLe.class, luotKham::completeExam);

        assertEquals(initialState, luotKham.getTrangThai());
        assertEquals(thoiGianHoanTat, luotKham.getThoiGianKetThucKham());
        assertEquals(cacSuKienTruoc, luotKham.getDomainEvents());
    }

    @Test
    void lockEmrAcceptsValidSignatureAndDoctorAndRegistersOneEvent() {
        LuotKham luotKham = visitInState(TrangThaiLuotKham.DANG_KHAM);
        String chuKy = "  synthetic-signature  ";

        luotKham.lockEmr(chuKy, 11);

        assertTrue(luotKham.isEmrLocked());
        assertEquals(chuKy, luotKham.getEmrSignature());
        assertNotNull(luotKham.getEmrLockedAt());
        assertEquals(11, luotKham.getEmrLockedBy());
        assertEquals(1, luotKham.getDomainEvents().size());
        EMRDaKhoaSuKien suKien = assertInstanceOf(EMRDaKhoaSuKien.class, luotKham.getDomainEvents().get(0));
        assertEquals(42, suKien.getVisitId());
        assertEquals(11, suKien.getDoctorId());
        assertEquals(chuKy, suKien.getSignature());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "\t\n"})
    void lockEmrRejectsNullOrBlankSignatureWithoutChangingLockFieldsOrEvents(String signature) {
        assertInvalidLockArgumentsLeaveVisitUnchanged(signature, 11);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void lockEmrRejectsNonpositiveDoctorIdWithoutChangingLockFieldsOrEvents(int doctorId) {
        assertInvalidLockArgumentsLeaveVisitUnchanged("synthetic-signature", doctorId);
    }

    @Test
    void lockEmrRejectsRepeatedLockWithoutChangingFieldsOrEvents() {
        LuotKham luotKham = visitInState(TrangThaiLuotKham.DANG_KHAM);
        luotKham.lockEmr("synthetic-signature", 11);
        boolean daKhoaTruoc = luotKham.isEmrLocked();
        String chuKyTruoc = luotKham.getEmrSignature();
        LocalDateTime daKhoaTaiTruoc = luotKham.getEmrLockedAt();
        Integer daKhoaTheoTruoc = luotKham.getEmrLockedBy();
        List<?> cacSuKienTruoc = List.copyOf(luotKham.getDomainEvents());

        assertThrows(EMRDaKhoaNgoaiLe.class, () -> luotKham.lockEmr("replacement-signature", 12));

        assertEquals(daKhoaTruoc, luotKham.isEmrLocked());
        assertEquals(chuKyTruoc, luotKham.getEmrSignature());
        assertEquals(daKhoaTaiTruoc, luotKham.getEmrLockedAt());
        assertEquals(daKhoaTheoTruoc, luotKham.getEmrLockedBy());
        assertEquals(cacSuKienTruoc, luotKham.getDomainEvents());
    }

    private static void assertInvalidLockArgumentsLeaveVisitUnchanged(String signature, int doctorId) {
        LuotKham luotKham = visitInState(TrangThaiLuotKham.DANG_KHAM);
        luotKham.registerDomainEvent(new LuotKhamDaBatDauSuKien(42, 7, 11));
        List<?> cacSuKienTruoc = List.copyOf(luotKham.getDomainEvents());

        assertThrows(IllegalArgumentException.class, () -> luotKham.lockEmr(signature, doctorId));

        assertFalse(luotKham.isEmrLocked());
        assertNull(luotKham.getEmrSignature());
        assertNull(luotKham.getEmrLockedAt());
        assertNull(luotKham.getEmrLockedBy());
        assertEquals(cacSuKienTruoc, luotKham.getDomainEvents());
    }

    @Test
    void reopenEmr_acceptsValidApproverAndReason_andResetsLock() {
        LuotKham luotKham = visitInState(TrangThaiLuotKham.DANG_KHAM);
        luotKham.completeExam();
        luotKham.lockEmr("synthetic-sig", 11);
        assertTrue(luotKham.isEmrLocked());
        assertEquals(TrangThaiLuotKham.HOAN_THANH, luotKham.getTrangThai());

        luotKham.reopenEmr(99, "Bo sung ket qua can lam sang theo hoi chan");

        assertFalse(luotKham.isEmrLocked());
        assertNull(luotKham.getEmrSignature());
        assertNull(luotKham.getEmrLockedAt());
        assertNull(luotKham.getEmrLockedBy());
        assertEquals(TrangThaiLuotKham.DANG_KHAM, luotKham.getTrangThai());

        boolean coSuKienMoLai = luotKham.getDomainEvents().stream()
                .anyMatch(e -> e instanceof vn.clinicmanagement.domain.common.events.EMRDaMoLaiSuKien);
        assertTrue(coSuKienMoLai);
    }

    @Test
    void reopenEmr_rejectsWhenNotLocked() {
        LuotKham luotKham = visitInState(TrangThaiLuotKham.HOAN_THANH);
        assertThrows(IllegalStateException.class, () -> luotKham.reopenEmr(99, "Reason"));
    }

    @Test
    void reopenEmr_rejectsBlankReasonOrNonpositiveApprover() {
        LuotKham luotKham = visitInState(TrangThaiLuotKham.DANG_KHAM);
        luotKham.completeExam();
        luotKham.lockEmr("synthetic-sig", 11);

        assertThrows(IllegalArgumentException.class, () -> luotKham.reopenEmr(0, "Reason"));
        assertThrows(IllegalArgumentException.class, () -> luotKham.reopenEmr(99, ""));
        assertThrows(IllegalArgumentException.class, () -> luotKham.reopenEmr(99, "   "));
        assertThrows(IllegalArgumentException.class, () -> luotKham.reopenEmr(99, null));
    }

    private static LuotKham visitInState(TrangThaiLuotKham state) {
        LuotKham luotKham = new LuotKham();
        luotKham.setId(42);
        luotKham.setMaBenhNhan(7);
        luotKham.setMaBacSi(11);
        luotKham.setTrangThai(state);
        return luotKham;
    }
}
