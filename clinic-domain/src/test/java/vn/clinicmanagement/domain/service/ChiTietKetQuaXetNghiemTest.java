package vn.clinicmanagement.domain.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import vn.clinicmanagement.domain.common.events.TruuTuongMienNghiepVuSuKien;
import vn.clinicmanagement.domain.common.events.IMienNghiepVuSuKien;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChiTietKetQuaXetNghiemTest {

    @Test
    @DisplayName("Should initialize lab test detail item with valid defaults and audit fields")
    void initializesWithSensibleDefaults() {
        ChiTietKetQuaXetNghiem phanTu = new ChiTietKetQuaXetNghiem();

        assertNull(phanTu.getId());
        assertEquals(0L, phanTu.getVersion());
        assertNotNull(phanTu.getCreatedAt());
        assertNull(phanTu.getCreatedBy());
        assertNull(phanTu.getUpdatedAt());
        assertNull(phanTu.getUpdatedBy());
        assertFalse(phanTu.isDeleted());
        assertNull(phanTu.getDeletedAt());
        assertNull(phanTu.getDeletedBy());
        assertTrue(phanTu.getDomainEvents().isEmpty());

        assertEquals(0, phanTu.getMaChiDinhDichVu());
        assertEquals("", phanTu.getTenChiSo());
        assertEquals("", phanTu.getGiaTri());
        assertNull(phanTu.getDonViDo());
        assertNull(phanTu.getKhoangThamChieu());
        assertNull(phanTu.getDanhGia());
    }

    @Test
    @DisplayName("Should mutate and retrieve all lab test item attributes")
    void exposesAndMutatesAllLabItemFields() {
        ChiTietKetQuaXetNghiem phanTu = new ChiTietKetQuaXetNghiem();

        phanTu.setId(55);
        phanTu.setMaChiDinhDichVu(120);
        phanTu.setTenChiSo("Glucose máu lúc đói");
        phanTu.setGiaTri("7.2");
        phanTu.setDonViDo("mmol/L");
        phanTu.setKhoangThamChieu("3.9 - 6.4");
        phanTu.setDanhGia("Tăng cao");

        assertEquals(55, phanTu.getId());
        assertEquals(120, phanTu.getMaChiDinhDichVu());
        assertEquals("Glucose máu lúc đói", phanTu.getTenChiSo());
        assertEquals("7.2", phanTu.getGiaTri());
        assertEquals("mmol/L", phanTu.getDonViDo());
        assertEquals("3.9 - 6.4", phanTu.getKhoangThamChieu());
        assertEquals("Tăng cao", phanTu.getDanhGia());

        phanTu.setDonViDo(null);
        phanTu.setKhoangThamChieu(null);
        phanTu.setDanhGia(null);
        assertNull(phanTu.getDonViDo());
        assertNull(phanTu.getKhoangThamChieu());
        assertNull(phanTu.getDanhGia());
    }

    @ParameterizedTest(name = "Clinical evaluation \"{0}\" should be retained accurately")
    @ValueSource(strings = {
            "Bình thường",
            "Cao",
            "Thấp",
            "Nguy hiểm",
            "Dương tính (+)",
            "Âm tính (-)"
    })
    @DisplayName("Should support various clinical qualitative evaluation strings")
    void supportsClinicalEvaluationValues(String evaluation) {
        ChiTietKetQuaXetNghiem phanTu = new ChiTietKetQuaXetNghiem();
        phanTu.setDanhGia(evaluation);

        assertEquals(evaluation, phanTu.getDanhGia());
    }

    @Test
    @DisplayName("Should handle BaseEntity auditing, soft delete, and restore lifecycles")
    void supportsBaseEntityLifecycleAndActorValidation() {
        ChiTietKetQuaXetNghiem phanTu = new ChiTietKetQuaXetNghiem();

        phanTu.setVersion(2L);
        assertEquals(2L, phanTu.getVersion());

        phanTu.setCreatedBy(8);
        assertEquals(8, phanTu.getCreatedBy());
        assertThrows(IllegalArgumentException.class, () -> phanTu.setCreatedBy(0));
        assertThrows(IllegalArgumentException.class, () -> phanTu.setCreatedBy(-1));

        phanTu.markAsUpdated(14);
        assertEquals(14, phanTu.getUpdatedBy());
        assertNotNull(phanTu.getUpdatedAt());
        assertThrows(IllegalArgumentException.class, () -> phanTu.markAsUpdated(0));
        assertThrows(IllegalArgumentException.class, () -> phanTu.markAsUpdated(-4));

        phanTu.softDelete(18);
        assertTrue(phanTu.isDeleted());
        assertEquals(18, phanTu.getDeletedBy());
        assertNotNull(phanTu.getDeletedAt());
        assertThrows(IllegalArgumentException.class, () -> phanTu.softDelete(0));
        assertThrows(IllegalArgumentException.class, () -> phanTu.softDelete(-2));

        // Xóa mềm thực thể đã bị xóa không làm thay đổi thêm trạng thái.
        phanTu.softDelete(99);
        assertEquals(18, phanTu.getDeletedBy());

        phanTu.restore();
        assertFalse(phanTu.isDeleted());
        assertNull(phanTu.getDeletedAt());
        assertNull(phanTu.getDeletedBy());
    }

    @Test
    @DisplayName("Should manage domain events through the BaseEntity domain event hub")
    void managesDomainEventsHub() {
        ChiTietKetQuaXetNghiem phanTu = new ChiTietKetQuaXetNghiem();
        IMienNghiepVuSuKien suKien = new TestDomainEvent();

        phanTu.registerDomainEvent(suKien);
        List<IMienNghiepVuSuKien> cacSuKien = phanTu.getDomainEvents();
        assertEquals(1, cacSuKien.size());

        List<IMienNghiepVuSuKien> pulled = phanTu.pullDomainEvents();
        assertEquals(1, pulled.size());
        assertTrue(phanTu.getDomainEvents().isEmpty());
    }

    private static class TestDomainEvent extends TruuTuongMienNghiepVuSuKien {}

    @Test
    @DisplayName("Should respect identity-based equality and hash code contracts")
    void respectsEqualsAndHashCodeContracts() {
        ChiTietKetQuaXetNghiem phanTu1 = new ChiTietKetQuaXetNghiem();
        ChiTietKetQuaXetNghiem phanTu2 = new ChiTietKetQuaXetNghiem();

        // Các ID `null` không được xem là bằng nhau.
        assertNotEquals(phanTu1, phanTu2);

        phanTu1.setId(30);
        phanTu2.setId(30);
        assertEquals(phanTu1, phanTu2);
        assertEquals(phanTu1.hashCode(), phanTu2.hashCode());

        phanTu2.setId(40);
        assertNotEquals(phanTu1, phanTu2);

        assertEquals(phanTu1, phanTu1);
        assertNotEquals(phanTu1, null);
        assertNotEquals(phanTu1, "some other object");
    }
}
