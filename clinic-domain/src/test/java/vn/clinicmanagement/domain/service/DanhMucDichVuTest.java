package vn.clinicmanagement.domain.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import vn.clinicmanagement.domain.common.IAggregateRoot;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.common.events.TruuTuongMienNghiepVuSuKien;
import vn.clinicmanagement.domain.common.events.IMienNghiepVuSuKien;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DanhMucDichVuTest {

    @Test
    @DisplayName("Should initialize service catalog with valid domain defaults and implement IAggregateRoot")
    void initializesWithSensibleDefaults() {
        DanhMucDichVu dichVu = new DanhMucDichVu();

        assertInstanceOf(IAggregateRoot.class, dichVu);
        assertNull(dichVu.getId());
        assertEquals(0L, dichVu.getVersion());
        assertNotNull(dichVu.getCreatedAt());
        assertNull(dichVu.getCreatedBy());
        assertNull(dichVu.getUpdatedAt());
        assertNull(dichVu.getUpdatedBy());
        assertFalse(dichVu.isDeleted());
        assertNull(dichVu.getDeletedAt());
        assertNull(dichVu.getDeletedBy());
        assertTrue(dichVu.getDomainEvents().isEmpty());

        assertEquals("", dichVu.getMaDichVu());
        assertEquals("", dichVu.getTenDichVu());
        assertEquals(LoaiDichVu.KHAM, dichVu.getLoaiDichVu());
        assertEquals(BigDecimal.ZERO, dichVu.getDonGia());
        assertEquals(BigDecimal.ZERO, dichVu.getGiaBHYT());
        assertTrue(dichVu.isHoatDong());
        assertNull(dichVu.getMoTa());
    }

    @Test
    @DisplayName("Should mutate and retrieve all service catalog attributes")
    void exposesAndMutatesAllServiceCatalogFields() {
        DanhMucDichVu dichVu = new DanhMucDichVu();

        dichVu.setId(42);
        dichVu.setMaDichVu("CLS-XN-001");
        dichVu.setTenDichVu("Tổng phân tích tế bào máu ngoại vi bằng laser (24 thông số)");
        dichVu.setLoaiDichVu(LoaiDichVu.XET_NGHIEM);
        dichVu.setDonGia(new BigDecimal("120000.00"));
        dichVu.setGiaBHYT(new BigDecimal("48600.00"));
        dichVu.setHoatDong(false);
        dichVu.setMoTa("Xét nghiệm huyết học thường quy");

        assertEquals(42, dichVu.getId());
        assertEquals("CLS-XN-001", dichVu.getMaDichVu());
        assertEquals("Tổng phân tích tế bào máu ngoại vi bằng laser (24 thông số)", dichVu.getTenDichVu());
        assertEquals(LoaiDichVu.XET_NGHIEM, dichVu.getLoaiDichVu());
        assertEquals(new BigDecimal("120000.00"), dichVu.getDonGia());
        assertEquals(new BigDecimal("48600.00"), dichVu.getGiaBHYT());
        assertFalse(dichVu.isHoatDong());
        assertEquals("Xét nghiệm huyết học thường quy", dichVu.getMoTa());

        dichVu.setHoatDong(true);
        assertTrue(dichVu.isHoatDong());

        dichVu.setMoTa(null);
        assertNull(dichVu.getMoTa());
    }

    @ParameterizedTest(name = "LoaiDichVu {0} should be set and validated accurately")
    @EnumSource(LoaiDichVu.class)
    @DisplayName("Should accept all defined LoaiDichVu enum classifications")
    void supportsAllServiceTypes(LoaiDichVu serviceType) {
        DanhMucDichVu dichVu = new DanhMucDichVu();
        dichVu.setLoaiDichVu(serviceType);

        assertEquals(serviceType, dichVu.getLoaiDichVu());
        assertTrue(serviceType.getValue() >= 1 && serviceType.getValue() <= 4);
        assertNotNull(serviceType.getDescription());
        assertEquals(serviceType, LoaiDichVu.fromValue(serviceType.getValue()));
    }

    @Test
    @DisplayName("Should handle BaseEntity auditing, soft delete, and restore lifecycles")
    void supportsBaseEntityLifecycleAndActorValidation() {
        DanhMucDichVu dichVu = new DanhMucDichVu();

        dichVu.setVersion(1L);
        assertEquals(1L, dichVu.getVersion());

        dichVu.setCreatedBy(5);
        assertEquals(5, dichVu.getCreatedBy());
        assertThrows(IllegalArgumentException.class, () -> dichVu.setCreatedBy(0));
        assertThrows(IllegalArgumentException.class, () -> dichVu.setCreatedBy(-10));

        dichVu.markAsUpdated(12);
        assertEquals(12, dichVu.getUpdatedBy());
        assertNotNull(dichVu.getUpdatedAt());
        assertThrows(IllegalArgumentException.class, () -> dichVu.markAsUpdated(0));
        assertThrows(IllegalArgumentException.class, () -> dichVu.markAsUpdated(-1));

        dichVu.softDelete(16);
        assertTrue(dichVu.isDeleted());
        assertEquals(16, dichVu.getDeletedBy());
        assertNotNull(dichVu.getDeletedAt());
        assertThrows(IllegalArgumentException.class, () -> dichVu.softDelete(0));
        assertThrows(IllegalArgumentException.class, () -> dichVu.softDelete(-5));

        // Không làm gì khi thực thể đã bị xóa mềm.
        dichVu.softDelete(99);
        assertEquals(16, dichVu.getDeletedBy());

        dichVu.restore();
        assertFalse(dichVu.isDeleted());
        assertNull(dichVu.getDeletedAt());
        assertNull(dichVu.getDeletedBy());
    }

    @Test
    @DisplayName("Should manage domain events through the BaseEntity domain event hub")
    void managesDomainEventsHub() {
        DanhMucDichVu dichVu = new DanhMucDichVu();
        IMienNghiepVuSuKien suKien = new TestDomainEvent();

        dichVu.registerDomainEvent(suKien);
        List<IMienNghiepVuSuKien> cacSuKien = dichVu.getDomainEvents();
        assertEquals(1, cacSuKien.size());

        List<IMienNghiepVuSuKien> pulled = dichVu.pullDomainEvents();
        assertEquals(1, pulled.size());
        assertTrue(dichVu.getDomainEvents().isEmpty());
    }

    private static class TestDomainEvent extends TruuTuongMienNghiepVuSuKien {}

    @Test
    @DisplayName("Should respect identity-based equality and hash code contracts")
    void respectsEqualsAndHashCodeContracts() {
        DanhMucDichVu dichVu1 = new DanhMucDichVu();
        DanhMucDichVu dichVu2 = new DanhMucDichVu();

        // Các ID `null` không được xem là bằng nhau.
        assertNotEquals(dichVu1, dichVu2);

        dichVu1.setId(10);
        dichVu2.setId(10);
        assertEquals(dichVu1, dichVu2);
        assertEquals(dichVu1.hashCode(), dichVu2.hashCode());

        dichVu2.setId(20);
        assertNotEquals(dichVu1, dichVu2);

        assertEquals(dichVu1, dichVu1);
        assertNotEquals(dichVu1, null);
        assertNotEquals(dichVu1, "a string");
    }
}
