package vn.clinicmanagement.domain.system;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NhatKyHoSoBenhAnTest {

    @Test
    void initializesDefaultsAndBaseEntityMetadata() {
        NhatKyHoSoBenhAn nhatKy = new NhatKyHoSoBenhAn();

        assertNull(nhatKy.getId());
        assertEquals(0L, nhatKy.getVersion());
        assertEquals(0, nhatKy.getMaLuotKham());
        assertEquals(0, nhatKy.getMaNhanVien());
        assertEquals("", nhatKy.getHanhDong());
        assertNull(nhatKy.getLyDo());
        assertNotNull(nhatKy.getThoiGian());
        assertFalse(nhatKy.getThoiGian().isAfter(LocalDateTime.now().plusSeconds(1)));
        assertFalse(nhatKy.isDeleted());
        assertNotNull(nhatKy.getCreatedAt());
        assertNull(nhatKy.getCreatedBy());
        assertNull(nhatKy.getUpdatedAt());
        assertNull(nhatKy.getUpdatedBy());
        assertNull(nhatKy.getDeletedAt());
        assertNull(nhatKy.getDeletedBy());
        assertNotNull(nhatKy.getDomainEvents());
        assertTrue(nhatKy.getDomainEvents().isEmpty());
    }

    @Test
    void exposesPropertiesThroughGettersAndSetters() {
        NhatKyHoSoBenhAn nhatKy = new NhatKyHoSoBenhAn();
        LocalDateTime thoiGianSuKien = LocalDateTime.of(2026, 11, 7, 11, 15, 0);
        LocalDateTime thoiGianDaTao = LocalDateTime.of(2026, 11, 7, 11, 0, 0);

        nhatKy.setId(205);
        nhatKy.setVersion(2L);
        nhatKy.setMaLuotKham(501);
        nhatKy.setMaNhanVien(88);
        nhatKy.setHanhDong("XEM_HO_SO");
        nhatKy.setLyDo("Hội chẩn chuyên khoa Nội tim mạch");
        nhatKy.setThoiGian(thoiGianSuKien);
        nhatKy.setCreatedBy(88);
        nhatKy.setCreatedAt(thoiGianDaTao);

        assertEquals(205, nhatKy.getId());
        assertEquals(2L, nhatKy.getVersion());
        assertEquals(501, nhatKy.getMaLuotKham());
        assertEquals(88, nhatKy.getMaNhanVien());
        assertEquals("XEM_HO_SO", nhatKy.getHanhDong());
        assertEquals("Hội chẩn chuyên khoa Nội tim mạch", nhatKy.getLyDo());
        assertEquals(thoiGianSuKien, nhatKy.getThoiGian());
        assertEquals(88, nhatKy.getCreatedBy());
        assertEquals(thoiGianDaTao, nhatKy.getCreatedAt());

        nhatKy.setLyDo(null);
        nhatKy.setHanhDong(null);

        assertNull(nhatKy.getLyDo());
        assertNull(nhatKy.getHanhDong());
    }

    @Test
    void enforcesEmrAuditImmutabilityInvariants() {
        NhatKyHoSoBenhAn nhatKy = new NhatKyHoSoBenhAn();

        UnsupportedOperationException capNhatLoi = assertThrows(
                UnsupportedOperationException.class,
                () -> nhatKy.markAsUpdated(1));
        assertEquals("Nhật ký hồ sơ bệnh án không thể cập nhật vòng đời.", capNhatLoi.getMessage());

        UnsupportedOperationException memXoaLoi = assertThrows(
                UnsupportedOperationException.class,
                () -> nhatKy.softDelete(1));
        assertEquals("Nhật ký hồ sơ bệnh án không thể xóa mềm.", memXoaLoi.getMessage());

        UnsupportedOperationException khoiPhucLoi = assertThrows(
                UnsupportedOperationException.class,
                nhatKy::restore);
        assertEquals("Nhật ký hồ sơ bệnh án không thể khôi phục.", khoiPhucLoi.getMessage());

        UnsupportedOperationException loiKhiDanhDauDaXoa = assertThrows(
                UnsupportedOperationException.class,
                () -> nhatKy.setDeleted(true));
        assertEquals("Không thể thay đổi trạng thái xóa của nhật ký hồ sơ bệnh án.", loiKhiDanhDauDaXoa.getMessage());

        UnsupportedOperationException loiKhiBoDanhDauDaXoa = assertThrows(
                UnsupportedOperationException.class,
                () -> nhatKy.setDeleted(false));
        assertEquals("Không thể thay đổi trạng thái xóa của nhật ký hồ sơ bệnh án.", loiKhiBoDanhDauDaXoa.getMessage());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -50})
    void rejectsInvalidCreatorId(int invalidCreatorId) {
        NhatKyHoSoBenhAn nhatKy = new NhatKyHoSoBenhAn();

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> nhatKy.setCreatedBy(invalidCreatorId));
        assertEquals("Người tạo bản ghi phải là người dùng hợp lệ.", ex.getMessage());
    }

    @Test
    void allowsValidOrNullCreatorId() {
        NhatKyHoSoBenhAn nhatKy = new NhatKyHoSoBenhAn();

        nhatKy.setCreatedBy(35);
        assertEquals(35, nhatKy.getCreatedBy());

        nhatKy.setCreatedBy(null);
        assertNull(nhatKy.getCreatedBy());
    }

    @Test
    void verifiesEntityIdentityAndEquality() {
        NhatKyHoSoBenhAn nhatKy1 = new NhatKyHoSoBenhAn();
        nhatKy1.setId(301);

        NhatKyHoSoBenhAn nhatKy2 = new NhatKyHoSoBenhAn();
        nhatKy2.setId(301);

        NhatKyHoSoBenhAn nhatKy3 = new NhatKyHoSoBenhAn();
        nhatKy3.setId(401);

        NhatKyHoSoBenhAn nhatKyRongId1 = new NhatKyHoSoBenhAn();
        NhatKyHoSoBenhAn nhatKyRongId2 = new NhatKyHoSoBenhAn();

        assertEquals(nhatKy1, nhatKy1);
        assertEquals(nhatKy1, nhatKy2);
        assertEquals(nhatKy1.hashCode(), nhatKy2.hashCode());

        assertNotEquals(nhatKy1, nhatKy3);
        assertNotEquals(nhatKy1, nhatKyRongId1);
        assertNotEquals(nhatKyRongId1, nhatKyRongId2);
        assertNotEquals(nhatKy1, null);
        assertNotEquals(nhatKy1, "different-type");
    }
}
