package vn.clinicmanagement.domain.identity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NhanVienWorkPhamViTest {

    @Test
    void constructsValidWorkScopeAndExposesRecordComponents() {
        NhanVienWorkPhamVi phamVi = new NhanVienWorkPhamVi(3, "Synthetic facility", 8, "Synthetic department");

        assertEquals(3, phamVi.maCoSo());
        assertEquals("Synthetic facility", phamVi.tenCoSo());
        assertEquals(8, phamVi.maKhoa());
        assertEquals("Synthetic department", phamVi.tenKhoa());
        assertEquals(
                new NhanVienWorkPhamVi(3, "Synthetic facility", 8, "Synthetic department"),
                phamVi);
    }

    @Test
    void rejectsNonPositiveFacilityOrDepartmentIds() {
        assertThrows(IllegalArgumentException.class,
                () -> new NhanVienWorkPhamVi(0, "Facility", 8, "Department"));
        assertThrows(IllegalArgumentException.class,
                () -> new NhanVienWorkPhamVi(-1, "Facility", 8, "Department"));
        assertThrows(IllegalArgumentException.class,
                () -> new NhanVienWorkPhamVi(3, "Facility", 0, "Department"));
        assertThrows(IllegalArgumentException.class,
                () -> new NhanVienWorkPhamVi(3, "Facility", -1, "Department"));
    }

    @Test
    void rejectsNullOrBlankFacilityAndDepartmentNames() {
        assertThrows(IllegalArgumentException.class,
                () -> new NhanVienWorkPhamVi(3, null, 8, "Department"));
        assertThrows(IllegalArgumentException.class,
                () -> new NhanVienWorkPhamVi(3, " ", 8, "Department"));
        assertThrows(IllegalArgumentException.class,
                () -> new NhanVienWorkPhamVi(3, "Facility", 8, null));
        assertThrows(IllegalArgumentException.class,
                () -> new NhanVienWorkPhamVi(3, "Facility", 8, "\t"));
    }
}
