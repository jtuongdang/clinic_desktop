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

class NhatKyHeThongTest {

    @Test
    void initializesDefaultsAndBaseEntityMetadata() {
        NhatKyHeThong nhatKy = new NhatKyHeThong();

        assertNull(nhatKy.getId());
        assertEquals(0L, nhatKy.getVersion());
        assertNull(nhatKy.getMaNhanVien());
        assertEquals("", nhatKy.getHanhDong());
        assertEquals("", nhatKy.getChiTiet());
        assertNull(nhatKy.getIpAddress());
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
        NhatKyHeThong nhatKy = new NhatKyHeThong();
        LocalDateTime thoiGianSuKien = LocalDateTime.of(2026, 11, 7, 10, 30, 0);
        LocalDateTime thoiGianDaTao = LocalDateTime.of(2026, 11, 7, 10, 0, 0);

        nhatKy.setId(101);
        nhatKy.setVersion(5L);
        nhatKy.setMaNhanVien(15);
        nhatKy.setHanhDong("LOGIN_SUCCESS");
        nhatKy.setChiTiet("Người dùng đăng nhập thành công từ máy trạm");
        nhatKy.setIpAddress("192.168.1.100");
        nhatKy.setThoiGian(thoiGianSuKien);
        nhatKy.setCreatedBy(15);
        nhatKy.setCreatedAt(thoiGianDaTao);

        assertEquals(101, nhatKy.getId());
        assertEquals(5L, nhatKy.getVersion());
        assertEquals(15, nhatKy.getMaNhanVien());
        assertEquals("LOGIN_SUCCESS", nhatKy.getHanhDong());
        assertEquals("Người dùng đăng nhập thành công từ máy trạm", nhatKy.getChiTiet());
        assertEquals("192.168.1.100", nhatKy.getIpAddress());
        assertEquals(thoiGianSuKien, nhatKy.getThoiGian());
        assertEquals(15, nhatKy.getCreatedBy());
        assertEquals(thoiGianDaTao, nhatKy.getCreatedAt());

        nhatKy.setMaNhanVien(null);
        nhatKy.setIpAddress(null);
        nhatKy.setHanhDong(null);
        nhatKy.setChiTiet(null);

        assertNull(nhatKy.getMaNhanVien());
        assertNull(nhatKy.getIpAddress());
        assertNull(nhatKy.getHanhDong());
        assertNull(nhatKy.getChiTiet());
    }

    @Test
    void enforcesAuditImmutabilityInvariantsForLifecycleMethods() {
        NhatKyHeThong nhatKy = new NhatKyHeThong();

        UnsupportedOperationException capNhatLoi = assertThrows(
                UnsupportedOperationException.class,
                () -> nhatKy.markAsUpdated(1));
        assertEquals("Nhật ký hệ thống không thể cập nhật vòng đời.", capNhatLoi.getMessage());

        UnsupportedOperationException memXoaLoi = assertThrows(
                UnsupportedOperationException.class,
                () -> nhatKy.softDelete(1));
        assertEquals("Nhật ký hệ thống không thể xóa mềm.", memXoaLoi.getMessage());

        UnsupportedOperationException khoiPhucLoi = assertThrows(
                UnsupportedOperationException.class,
                nhatKy::restore);
        assertEquals("Nhật ký hệ thống không thể khôi phục.", khoiPhucLoi.getMessage());

        UnsupportedOperationException loiKhiDanhDauDaXoa = assertThrows(
                UnsupportedOperationException.class,
                () -> nhatKy.setDeleted(true));
        assertEquals("Không thể thay đổi trạng thái xóa của nhật ký hệ thống.", loiKhiDanhDauDaXoa.getMessage());

        UnsupportedOperationException loiKhiBoDanhDauDaXoa = assertThrows(
                UnsupportedOperationException.class,
                () -> nhatKy.setDeleted(false));
        assertEquals("Không thể thay đổi trạng thái xóa của nhật ký hệ thống.", loiKhiBoDanhDauDaXoa.getMessage());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -99})
    void rejectsInvalidCreatorId(int invalidCreatorId) {
        NhatKyHeThong nhatKy = new NhatKyHeThong();

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> nhatKy.setCreatedBy(invalidCreatorId));
        assertEquals("Người tạo bản ghi phải là người dùng hợp lệ.", ex.getMessage());
    }

    @Test
    void allowsValidOrNullCreatorId() {
        NhatKyHeThong nhatKy = new NhatKyHeThong();

        nhatKy.setCreatedBy(12);
        assertEquals(12, nhatKy.getCreatedBy());

        nhatKy.setCreatedBy(null);
        assertNull(nhatKy.getCreatedBy());
    }

    @Test
    void verifiesEntityIdentityAndEquality() {
        NhatKyHeThong nhatKy1 = new NhatKyHeThong();
        nhatKy1.setId(100);

        NhatKyHeThong nhatKy2 = new NhatKyHeThong();
        nhatKy2.setId(100);

        NhatKyHeThong nhatKy3 = new NhatKyHeThong();
        nhatKy3.setId(200);

        NhatKyHeThong nhatKyRongId1 = new NhatKyHeThong();
        NhatKyHeThong nhatKyRongId2 = new NhatKyHeThong();

        assertEquals(nhatKy1, nhatKy1);
        assertEquals(nhatKy1, nhatKy2);
        assertEquals(nhatKy1.hashCode(), nhatKy2.hashCode());

        assertNotEquals(nhatKy1, nhatKy3);
        assertNotEquals(nhatKy1, nhatKyRongId1);
        assertNotEquals(nhatKyRongId1, nhatKyRongId2);
        assertNotEquals(nhatKy1, null);
        assertNotEquals(nhatKy1, "not-an-entity");
    }
}
