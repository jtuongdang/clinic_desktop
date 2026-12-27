package vn.clinicmanagement.web.examination;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.common.enums.HuongXuTri;
import vn.clinicmanagement.web.common.ApiException;

import static org.junit.jupiter.api.Assertions.*;

class HuongXuTriCompatibilityTest {
    @Test
    void legacyWebChoicesProduceCodesTheDesktopCanRead() {
        assertEquals(HuongXuTri.CHO_VE_TOA, HuongXuTri.valueOf(HisExaminationController.parseDisposition(" cho_ve ")));
        assertEquals(HuongXuTri.NHAP_VIEN_NOI_TRU, HuongXuTri.valueOf(HisExaminationController.parseDisposition("NHAP_VIEN")));
        assertEquals(HuongXuTri.CHUYEN_TUYEN_TREN, HuongXuTri.valueOf(HisExaminationController.parseDisposition("CHUYEN_TUYEN")));
        assertEquals(HuongXuTri.THEO_DOI, HuongXuTri.valueOf(HisExaminationController.parseDisposition("THEO_DOI")));
    }

    @Test
    void allCurrentChoicesRoundTripAndUnknownValuesAreRejected() {
        for (HuongXuTri value : HuongXuTri.values()) {
            assertEquals(value.name(), HisExaminationController.parseDisposition(value.name()));
        }
        assertNull(HisExaminationController.parseDisposition(null));
        assertNull(HisExaminationController.parseDisposition(" "));
        assertThrows(ApiException.class, () -> HisExaminationController.parseDisposition("NOT_A_DISPOSITION"));
    }
}
