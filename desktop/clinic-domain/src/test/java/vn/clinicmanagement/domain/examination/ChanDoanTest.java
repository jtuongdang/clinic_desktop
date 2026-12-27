package vn.clinicmanagement.domain.examination;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChanDoanTest {

    @Test
    void initializesDiagnosisDefaultsAndBaseEntityDefaults() {
        ChanDoan chanDoan = new ChanDoan();

        assertNull(chanDoan.getId());
        assertEquals(0, chanDoan.getMaLuotKham());
        assertNull(chanDoan.getMaICD());
        assertEquals("", chanDoan.getChanDoanText());
        assertFalse(chanDoan.isLaChinh());
        assertEquals("XAC_DINH", chanDoan.getLoaiChanDoan());
        assertNull(chanDoan.getLuotKham());
        assertNull(chanDoan.getIcd());
        assertEquals(0L, chanDoan.getVersion());
        assertNotNull(chanDoan.getCreatedAt());
        assertFalse(chanDoan.isDeleted());
    }

    @Test
    void exposesDiagnosisFieldsAndRelatedEntitiesThroughGettersAndSetters() {
        ChanDoan chanDoan = new ChanDoan();
        LuotKham luotKham = new LuotKham();
        ICD icd = new ICD();

        chanDoan.setId(24);
        chanDoan.setMaLuotKham(42);
        chanDoan.setMaICD(81);
        chanDoan.setChanDoanText("Synthetic clinical finding");
        chanDoan.setLaChinh(true);
        chanDoan.setLoaiChanDoan("SO_BO");
        chanDoan.setLuotKham(luotKham);
        chanDoan.setIcd(icd);

        assertEquals(24, chanDoan.getId());
        assertEquals(42, chanDoan.getMaLuotKham());
        assertEquals(81, chanDoan.getMaICD());
        assertEquals("Synthetic clinical finding", chanDoan.getChanDoanText());
        assertTrue(chanDoan.isLaChinh());
        assertEquals("SO_BO", chanDoan.getLoaiChanDoan());
        assertEquals(luotKham, chanDoan.getLuotKham());
        assertEquals(icd, chanDoan.getIcd());

        chanDoan.setMaICD(null);
        chanDoan.setChanDoanText(null);
        chanDoan.setLoaiChanDoan(null);
        chanDoan.setLuotKham(null);
        chanDoan.setIcd(null);
        assertNull(chanDoan.getMaICD());
        assertNull(chanDoan.getChanDoanText());
        assertNull(chanDoan.getLoaiChanDoan());
        assertNull(chanDoan.getLuotKham());
        assertNull(chanDoan.getIcd());
    }

    @Test
    void supportsBaseEntityUpdateDeleteAndRestoreLifecycle() {
        ChanDoan chanDoan = new ChanDoan();

        chanDoan.markAsUpdated(27);

        assertEquals(27, chanDoan.getUpdatedBy());
        assertNotNull(chanDoan.getUpdatedAt());
        assertThrows(IllegalArgumentException.class, () -> chanDoan.markAsUpdated(-1));

        chanDoan.softDelete(28);
        assertTrue(chanDoan.isDeleted());
        assertEquals(28, chanDoan.getDeletedBy());
        assertNotNull(chanDoan.getDeletedAt());
        assertThrows(IllegalArgumentException.class, () -> chanDoan.softDelete(0));

        chanDoan.restore();
        assertFalse(chanDoan.isDeleted());
        assertNull(chanDoan.getDeletedAt());
        assertNull(chanDoan.getDeletedBy());
    }
}
