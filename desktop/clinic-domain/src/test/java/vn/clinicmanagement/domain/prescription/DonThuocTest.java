package vn.clinicmanagement.domain.prescription;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;
import vn.clinicmanagement.domain.common.events.DonThuocDaDuyetSuKien;
import vn.clinicmanagement.domain.common.events.DonThuocDaCapPhatSuKien;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DonThuocTest {

    @Test
    void defaultsToTemporaryPrescriptionWithEmptyDetails() {
        DonThuoc donThuoc = new DonThuoc();

        assertEquals(TrangThaiDonThuoc.TAM, donThuoc.getTrangThai());
        assertNotNull(donThuoc.getNgayKe());
        assertEquals("", donThuoc.getGhiChu());
        assertEquals("", donThuoc.getLoiDanDonThuoc());
        assertNull(donThuoc.getNgayCapThuoc());
        assertNull(donThuoc.getMaNguoiCapThuoc());
        assertNull(donThuoc.getMaKhoXuat());
        assertTrue(donThuoc.getChiTietDonThuocs().isEmpty());
    }

    @Test
    void approvesTemporaryPrescriptionAndRegistersApprovalEvent() {
        DonThuoc donThuoc = prescriptionInState(TrangThaiDonThuoc.TAM);

        donThuoc.approve();

        assertEquals(TrangThaiDonThuoc.DA_DUYET, donThuoc.getTrangThai());
        assertEquals(1, donThuoc.getDomainEvents().size());
        DonThuocDaDuyetSuKien suKien = assertInstanceOf(
                DonThuocDaDuyetSuKien.class, donThuoc.getDomainEvents().get(0));
        assertEquals(42, suKien.getPrescriptionId());
        assertEquals(7, suKien.getVisitId());
        assertEquals(11, suKien.getDoctorId());
    }

    @ParameterizedTest
    @EnumSource(value = TrangThaiDonThuoc.class, mode = EnumSource.Mode.EXCLUDE, names = "TAM")
    void approvalRejectsNonTemporaryPrescriptionWithoutChangingStateOrEvents(TrangThaiDonThuoc initialState) {
        DonThuoc donThuoc = prescriptionInState(initialState);
        List<?> cacSuKienTruoc = List.copyOf(donThuoc.getDomainEvents());

        assertThrows(IllegalStateException.class, donThuoc::approve);

        assertEquals(initialState, donThuoc.getTrangThai());
        assertEquals(cacSuKienTruoc, donThuoc.getDomainEvents());
    }

    @Test
    void completesDispenseAfterApprovalAndRegistersDispenseEvent() {
        DonThuoc donThuoc = prescriptionInState(TrangThaiDonThuoc.DA_DUYET);

        donThuoc.completeDispense(19);

        assertEquals(TrangThaiDonThuoc.DA_XUAT_HET, donThuoc.getTrangThai());
        assertEquals(19, donThuoc.getMaNguoiCapThuoc());
        assertNotNull(donThuoc.getNgayCapThuoc());
        assertEquals(1, donThuoc.getDomainEvents().size());
        DonThuocDaCapPhatSuKien suKien = assertInstanceOf(
                DonThuocDaCapPhatSuKien.class, donThuoc.getDomainEvents().get(0));
        assertEquals(42, suKien.getPrescriptionId());
        assertEquals(19, suKien.getDispenserId());
    }

    @ParameterizedTest
    @EnumSource(value = TrangThaiDonThuoc.class, mode = EnumSource.Mode.EXCLUDE, names = "DA_DUYET")
    void dispensingRejectsUnapprovedPrescriptionWithoutChangingStateOrEvents(TrangThaiDonThuoc initialState) {
        DonThuoc donThuoc = prescriptionInState(initialState);
        LocalDateTime thoiGianTruocDoCapPhat = LocalDateTime.of(2026, 10, 20, 9, 15);
        donThuoc.setNgayCapThuoc(thoiGianTruocDoCapPhat);
        donThuoc.setMaNguoiCapThuoc(18);
        List<?> cacSuKienTruoc = List.copyOf(donThuoc.getDomainEvents());

        assertThrows(IllegalStateException.class, () -> donThuoc.completeDispense(19));

        assertEquals(initialState, donThuoc.getTrangThai());
        assertEquals(thoiGianTruocDoCapPhat, donThuoc.getNgayCapThuoc());
        assertEquals(18, donThuoc.getMaNguoiCapThuoc());
        assertEquals(cacSuKienTruoc, donThuoc.getDomainEvents());
    }

    @Test
    void cancel_cancelsPrescriptionInTam_andRegistersCancelEvent() {
        DonThuoc donThuoc = prescriptionInState(TrangThaiDonThuoc.TAM);

        donThuoc.cancel("Doi phac do khang sinh khac");

        assertEquals(TrangThaiDonThuoc.HUY, donThuoc.getTrangThai());
        assertTrue(donThuoc.getGhiChu().contains("Doi phac do khang sinh khac"));
        assertEquals(1, donThuoc.getDomainEvents().size());
        vn.clinicmanagement.domain.common.events.DonThuocDaHuySuKien suKien = assertInstanceOf(
                vn.clinicmanagement.domain.common.events.DonThuocDaHuySuKien.class, donThuoc.getDomainEvents().get(0));
        assertEquals(42, suKien.getPrescriptionId());
        assertEquals("Doi phac do khang sinh khac", suKien.getReason());
    }

    @Test
    void cancel_rejectsDispensedPrescription() {
        DonThuoc donThuoc = prescriptionInState(TrangThaiDonThuoc.DA_XUAT_HET);
        assertThrows(IllegalStateException.class, () -> donThuoc.cancel("Ly do"));
    }

    @Test
    void cancel_rejectsAlreadyCancelledPrescription() {
        DonThuoc donThuoc = prescriptionInState(TrangThaiDonThuoc.HUY);
        assertThrows(IllegalStateException.class, () -> donThuoc.cancel("Ly do"));
    }

    @Test
    void cancel_rejectsBlankReason() {
        DonThuoc donThuoc = prescriptionInState(TrangThaiDonThuoc.TAM);
        assertThrows(IllegalArgumentException.class, () -> donThuoc.cancel(""));
        assertThrows(IllegalArgumentException.class, () -> donThuoc.cancel("   "));
        assertThrows(IllegalArgumentException.class, () -> donThuoc.cancel(null));
    }

    private static DonThuoc prescriptionInState(TrangThaiDonThuoc state) {
        DonThuoc donThuoc = new DonThuoc();
        donThuoc.setId(42);
        donThuoc.setMaLuotKham(7);
        donThuoc.setMaBacSi(11);
        donThuoc.setTrangThai(state);
        return donThuoc;
    }
}
