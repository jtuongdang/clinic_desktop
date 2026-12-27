package vn.clinicmanagement.domain.system;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class MaTranPhanQuyenTest {

    @Test
    void defaultsToDepartmentScopeAndDeny() {
        MaTranPhanQuyen quyen = new MaTranPhanQuyen();

        assertEquals(PhamViDuLieu.KHOA_PHONG, quyen.getPhamViDuLieu());
        assertFalse(quyen.isDuocPhep());
    }
}
