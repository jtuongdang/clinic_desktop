package vn.clinicmanagement.domain.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.common.events.TruuTuongMienNghiepVuSuKien;
import vn.clinicmanagement.domain.common.events.IMienNghiepVuSuKien;
import vn.clinicmanagement.domain.examination.LuotKham;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChiDinhDichVuTest {

    @Test
    @DisplayName("Should initialize service order with valid business defaults and audit fields")
    void initializesWithSensibleDefaults() {
        ChiDinhDichVu chiDinh = new ChiDinhDichVu();

        assertNull(chiDinh.getId());
        assertEquals(0L, chiDinh.getVersion());
        assertNotNull(chiDinh.getCreatedAt());
        assertNull(chiDinh.getCreatedBy());
        assertNull(chiDinh.getUpdatedAt());
        assertNull(chiDinh.getUpdatedBy());
        assertFalse(chiDinh.isDeleted());
        assertNull(chiDinh.getDeletedAt());
        assertNull(chiDinh.getDeletedBy());
        assertTrue(chiDinh.getDomainEvents().isEmpty());

        assertEquals(0, chiDinh.getMaLuotKham());
        assertEquals(0, chiDinh.getMaDichVu());
        assertEquals(0, chiDinh.getMaBacSiChiDinh());
        assertEquals(BigDecimal.ONE, chiDinh.getSoLuong());
        assertEquals(BigDecimal.ZERO, chiDinh.getDonGia());
        assertEquals(TrangThaiChiDinhDichVu.DA_CHI_DINH, chiDinh.getTrangThai());
        assertNull(chiDinh.getKetQua());
        assertNull(chiDinh.getKetLuan());
        assertNotNull(chiDinh.getThoiGianChiDinh());
        assertNull(chiDinh.getThoiGianThucHien());

        assertNull(chiDinh.getMaPhongThucHien());
        assertNull(chiDinh.getBacSiThucHien());
        assertEquals("", chiDinh.getDanhSachHinhAnhUrl());
        assertNull(chiDinh.getThoiGianTraKetQua());

        assertNull(chiDinh.getLuotKham());
        assertNull(chiDinh.getDanhMucDichVu());
    }

    @Test
    @DisplayName("Should mutate and expose all service order fields through getters and setters")
    void exposesAndMutatesAllServiceOrderFields() {
        ChiDinhDichVu chiDinh = new ChiDinhDichVu();
        LocalDateTime thoiGianChiDinh = LocalDateTime.of(2026, 11, 7, 8, 15, 0);
        LocalDateTime thoiDiemThucHien = LocalDateTime.of(2026, 11, 7, 9, 30, 0);
        LocalDateTime thoiGianTraVe = LocalDateTime.of(2026, 11, 7, 10, 0, 0);

        chiDinh.setId(101);
        chiDinh.setMaLuotKham(202);
        chiDinh.setMaDichVu(303);
        chiDinh.setMaBacSiChiDinh(404);
        chiDinh.setSoLuong(new BigDecimal("2.00"));
        chiDinh.setDonGia(new BigDecimal("250000.00"));
        chiDinh.setTrangThai(TrangThaiChiDinhDichVu.DA_CO_KET_QUA);
        chiDinh.setKetQua("Chụp X-quang tim phổi thẳng: Không thấy thâm nhiễm phế trường");
        chiDinh.setKetLuan("Tim phổi bình thường");
        chiDinh.setThoiGianChiDinh(thoiGianChiDinh);
        chiDinh.setThoiGianThucHien(thoiDiemThucHien);

        chiDinh.setMaPhongThucHien(14);
        chiDinh.setBacSiThucHien(88);
        chiDinh.setDanhSachHinhAnhUrl("https://pacs.clinic.local/dicom/study-998877");
        chiDinh.setThoiGianTraKetQua(thoiGianTraVe);

        assertEquals(101, chiDinh.getId());
        assertEquals(202, chiDinh.getMaLuotKham());
        assertEquals(303, chiDinh.getMaDichVu());
        assertEquals(404, chiDinh.getMaBacSiChiDinh());
        assertEquals(new BigDecimal("2.00"), chiDinh.getSoLuong());
        assertEquals(new BigDecimal("250000.00"), chiDinh.getDonGia());
        assertEquals(TrangThaiChiDinhDichVu.DA_CO_KET_QUA, chiDinh.getTrangThai());
        assertEquals("Chụp X-quang tim phổi thẳng: Không thấy thâm nhiễm phế trường", chiDinh.getKetQua());
        assertEquals("Tim phổi bình thường", chiDinh.getKetLuan());
        assertEquals(thoiGianChiDinh, chiDinh.getThoiGianChiDinh());
        assertEquals(thoiDiemThucHien, chiDinh.getThoiGianThucHien());

        assertEquals(14, chiDinh.getMaPhongThucHien());
        assertEquals(88, chiDinh.getBacSiThucHien());
        assertEquals("https://pacs.clinic.local/dicom/study-998877", chiDinh.getDanhSachHinhAnhUrl());
        assertEquals(thoiGianTraVe, chiDinh.getThoiGianTraKetQua());
    }

    @Test
    @DisplayName("Should accept nullable values for optional diagnostic reporting fields")
    void allowsNullableOptionalFields() {
        ChiDinhDichVu chiDinh = new ChiDinhDichVu();

        chiDinh.setKetQua(null);
        chiDinh.setKetLuan(null);
        chiDinh.setThoiGianThucHien(null);
        chiDinh.setMaPhongThucHien(null);
        chiDinh.setBacSiThucHien(null);
        chiDinh.setDanhSachHinhAnhUrl(null);
        chiDinh.setThoiGianTraKetQua(null);

        assertNull(chiDinh.getKetQua());
        assertNull(chiDinh.getKetLuan());
        assertNull(chiDinh.getThoiGianThucHien());
        assertNull(chiDinh.getMaPhongThucHien());
        assertNull(chiDinh.getBacSiThucHien());
        assertNull(chiDinh.getDanhSachHinhAnhUrl());
        assertNull(chiDinh.getThoiGianTraKetQua());
    }

    @Test
    @DisplayName("Should maintain navigation references to LuotKham and DanhMucDichVu")
    void associatesWithVisitAndServiceCatalogEntities() {
        ChiDinhDichVu chiDinh = new ChiDinhDichVu();
        LuotKham luotKham = new LuotKham();
        DanhMucDichVu dichVuDanhMuc = new DanhMucDichVu();

        chiDinh.setLuotKham(luotKham);
        chiDinh.setDanhMucDichVu(dichVuDanhMuc);

        assertSame(luotKham, chiDinh.getLuotKham());
        assertSame(dichVuDanhMuc, chiDinh.getDanhMucDichVu());

        chiDinh.setLuotKham(null);
        chiDinh.setDanhMucDichVu(null);
        assertNull(chiDinh.getLuotKham());
        assertNull(chiDinh.getDanhMucDichVu());
    }

    @ParameterizedTest(name = "TrangThaiChiDinhDichVu {0} should be set and retrieved accurately")
    @EnumSource(TrangThaiChiDinhDichVu.class)
    @DisplayName("Should transition cleanly between all allowed order lifecycle states")
    void supportsAllStateTransitions(TrangThaiChiDinhDichVu targetState) {
        ChiDinhDichVu chiDinh = new ChiDinhDichVu();
        chiDinh.setTrangThai(targetState);

        assertEquals(targetState, chiDinh.getTrangThai());
        assertTrue(targetState.getValue() >= 1 && targetState.getValue() <= TrangThaiChiDinhDichVu.values().length);
        assertNotNull(targetState.getDescription());
        assertEquals(targetState, TrangThaiChiDinhDichVu.fromValue(targetState.getValue()));
    }

    @Test
    @DisplayName("Should support BaseEntity update, soft delete, and restore lifecycles with validation")
    void supportsBaseEntityLifecycleAndActorValidation() {
        ChiDinhDichVu chiDinh = new ChiDinhDichVu();

        chiDinh.setVersion(3L);
        assertEquals(3L, chiDinh.getVersion());

        chiDinh.setCreatedBy(10);
        assertEquals(10, chiDinh.getCreatedBy());
        assertThrows(IllegalArgumentException.class, () -> chiDinh.setCreatedBy(0));
        assertThrows(IllegalArgumentException.class, () -> chiDinh.setCreatedBy(-5));

        chiDinh.markAsUpdated(15);
        assertEquals(15, chiDinh.getUpdatedBy());
        assertNotNull(chiDinh.getUpdatedAt());
        assertThrows(IllegalArgumentException.class, () -> chiDinh.markAsUpdated(0));
        assertThrows(IllegalArgumentException.class, () -> chiDinh.markAsUpdated(-1));

        chiDinh.setUpdatedBy(20);
        assertEquals(20, chiDinh.getUpdatedBy());
        assertThrows(IllegalArgumentException.class, () -> chiDinh.setUpdatedBy(-3));

        chiDinh.softDelete(25);
        assertTrue(chiDinh.isDeleted());
        assertEquals(25, chiDinh.getDeletedBy());
        assertNotNull(chiDinh.getDeletedAt());
        assertThrows(IllegalArgumentException.class, () -> chiDinh.softDelete(0));
        assertThrows(IllegalArgumentException.class, () -> chiDinh.softDelete(-2));

        // Xóa mềm thực thể đã bị xóa không làm thay đổi thêm trạng thái.
        chiDinh.softDelete(99);
        assertEquals(25, chiDinh.getDeletedBy());

        chiDinh.restore();
        assertFalse(chiDinh.isDeleted());
        assertNull(chiDinh.getDeletedAt());
        assertNull(chiDinh.getDeletedBy());

        // Khôi phục thực thể chưa bị xóa không làm thay đổi trạng thái.
        chiDinh.restore();
        assertFalse(chiDinh.isDeleted());
    }

    @Test
    @DisplayName("Should manage domain events lifecycle correctly")
    void managesDomainEventsHub() {
        ChiDinhDichVu chiDinh = new ChiDinhDichVu();
        IMienNghiepVuSuKien suKien1 = new TestDomainEvent();
        IMienNghiepVuSuKien suKien2 = new TestDomainEvent();

        assertThrows(NullPointerException.class, () -> chiDinh.registerDomainEvent(null));

        chiDinh.registerDomainEvent(suKien1);
        chiDinh.registerDomainEvent(suKien2);

        List<IMienNghiepVuSuKien> cacSuKien = chiDinh.getDomainEvents();
        assertEquals(2, cacSuKien.size());
        assertThrows(UnsupportedOperationException.class, () -> cacSuKien.add(new TestDomainEvent()));

        List<IMienNghiepVuSuKien> pulled = chiDinh.pullDomainEvents();
        assertEquals(2, pulled.size());
        assertTrue(chiDinh.getDomainEvents().isEmpty());

        chiDinh.registerDomainEvent(suKien1);
        chiDinh.clearDomainEvents();
        assertTrue(chiDinh.getDomainEvents().isEmpty());
    }

    private static class TestDomainEvent extends TruuTuongMienNghiepVuSuKien {}

    @Test
    @DisplayName("Should satisfy identity-based equality and hash code semantics")
    void respectsEqualsAndHashCodeContracts() {
        ChiDinhDichVu chiDinh1 = new ChiDinhDichVu();
        ChiDinhDichVu chiDinh2 = new ChiDinhDichVu();

        // Các ID `null` không bằng nhau.
        assertNotEquals(chiDinh1, chiDinh2);

        chiDinh1.setId(500);
        chiDinh2.setId(500);
        assertEquals(chiDinh1, chiDinh2);
        assertEquals(chiDinh1.hashCode(), chiDinh2.hashCode());

        chiDinh2.setId(600);
        assertNotEquals(chiDinh1, chiDinh2);

        assertEquals(chiDinh1, chiDinh1);
        assertNotEquals(chiDinh1, null);
        assertNotEquals(chiDinh1, new Object());
    }
}
