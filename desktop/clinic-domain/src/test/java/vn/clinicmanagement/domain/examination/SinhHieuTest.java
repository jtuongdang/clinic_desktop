package vn.clinicmanagement.domain.examination;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SinhHieuTest {

    @Test
    void initializesEmptyMeasurementsAndBaseEntityDefaults() {
        SinhHieu sinhHieu = new SinhHieu();

        assertNull(sinhHieu.getId());
        assertEquals(0, sinhHieu.getMaLuotKham());
        assertNull(sinhHieu.getMach());
        assertNull(sinhHieu.getNhietDo());
        assertNull(sinhHieu.getHuyetApTamThu());
        assertNull(sinhHieu.getHuyetApTamTruong());
        assertNull(sinhHieu.getNhipTho());
        assertNull(sinhHieu.getCanNang());
        assertNull(sinhHieu.getChieuCao());
        assertNull(sinhHieu.getBmi());
        assertNull(sinhHieu.getSpo2());
        assertNull(sinhHieu.getLuotKham());
        assertEquals(0L, sinhHieu.getVersion());
        assertNotNull(sinhHieu.getCreatedAt());
        assertFalse(sinhHieu.isDeleted());
    }

    @Test
    void exposesVisitAndVitalMeasurementsThroughGettersAndSetters() {
        SinhHieu sinhHieu = new SinhHieu();
        LuotKham luotKham = new LuotKham();
        BigDecimal nhietDo = new BigDecimal("36.7");
        BigDecimal trongSo = new BigDecimal("62.5");
        BigDecimal chieuCao = new BigDecimal("168.0");
        BigDecimal bmi = new BigDecimal("22.1");
        BigDecimal doBaoHoaOxy = new BigDecimal("98.0");

        sinhHieu.setId(31);
        sinhHieu.setMaLuotKham(42);
        sinhHieu.setMach(72);
        sinhHieu.setNhietDo(nhietDo);
        sinhHieu.setHuyetApTamThu(118);
        sinhHieu.setHuyetApTamTruong(76);
        sinhHieu.setNhipTho(16);
        sinhHieu.setCanNang(trongSo);
        sinhHieu.setChieuCao(chieuCao);
        sinhHieu.setBmi(bmi);
        sinhHieu.setSpo2(doBaoHoaOxy);
        sinhHieu.setLuotKham(luotKham);

        assertEquals(31, sinhHieu.getId());
        assertEquals(42, sinhHieu.getMaLuotKham());
        assertEquals(72, sinhHieu.getMach());
        assertEquals(nhietDo, sinhHieu.getNhietDo());
        assertEquals(118, sinhHieu.getHuyetApTamThu());
        assertEquals(76, sinhHieu.getHuyetApTamTruong());
        assertEquals(16, sinhHieu.getNhipTho());
        assertEquals(trongSo, sinhHieu.getCanNang());
        assertEquals(chieuCao, sinhHieu.getChieuCao());
        assertEquals(bmi, sinhHieu.getBmi());
        assertEquals(doBaoHoaOxy, sinhHieu.getSpo2());
        assertEquals(luotKham, sinhHieu.getLuotKham());

        sinhHieu.setMach(null);
        sinhHieu.setNhietDo(null);
        sinhHieu.setHuyetApTamThu(null);
        sinhHieu.setHuyetApTamTruong(null);
        sinhHieu.setNhipTho(null);
        sinhHieu.setCanNang(null);
        sinhHieu.setChieuCao(null);
        sinhHieu.setBmi(null);
        sinhHieu.setSpo2(null);
        sinhHieu.setLuotKham(null);
        assertNull(sinhHieu.getMach());
        assertNull(sinhHieu.getNhietDo());
        assertNull(sinhHieu.getHuyetApTamThu());
        assertNull(sinhHieu.getHuyetApTamTruong());
        assertNull(sinhHieu.getNhipTho());
        assertNull(sinhHieu.getCanNang());
        assertNull(sinhHieu.getChieuCao());
        assertNull(sinhHieu.getBmi());
        assertNull(sinhHieu.getSpo2());
        assertNull(sinhHieu.getLuotKham());
    }

    @Test
    void supportsBaseEntityUpdateDeleteAndRestoreLifecycle() {
        SinhHieu sinhHieu = new SinhHieu();
        LocalDateTime truocCapNhat = LocalDateTime.now();

        sinhHieu.markAsUpdated(17);

        assertEquals(17, sinhHieu.getUpdatedBy());
        assertNotNull(sinhHieu.getUpdatedAt());
        assertFalse(sinhHieu.getUpdatedAt().isBefore(truocCapNhat));
        assertThrows(IllegalArgumentException.class, () -> sinhHieu.markAsUpdated(0));

        sinhHieu.softDelete(18);
        LocalDateTime deletedAt = sinhHieu.getDeletedAt();
        assertTrue(sinhHieu.isDeleted());
        assertEquals(18, sinhHieu.getDeletedBy());
        assertNotNull(deletedAt);
        assertThrows(IllegalArgumentException.class, () -> sinhHieu.softDelete(-1));

        sinhHieu.restore();
        assertFalse(sinhHieu.isDeleted());
        assertNull(sinhHieu.getDeletedAt());
        assertNull(sinhHieu.getDeletedBy());
    }
}
