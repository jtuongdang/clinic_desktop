package vn.clinicmanagement.application.hr;

import vn.clinicmanagement.application.hr.authorization.KhoDuLieuNhanSuPhanQuyen;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class KhoDuLieuNhanSuPhanQuyenTest extends NhanSuHandlerTestHoTro {
    @Test
    void allowsOnlyActiveAdminAndHrAdminAssignments() {
        cacNhanVienThanhVien.add(employee(1, "NV-1", "admin", true));
        cacNhanVienThanhVien.add(employee(2, "NV-2", "hr", true));
        cacNhanVienThanhVien.add(employee(3, "NV-3", "staff", true));
        cacNhanVienThanhVien.add(employee(4, "NV-4", "inactive", false));
        cacNhanVienThanhVien.setRoleNames(1, List.of("admin"));
        cacNhanVienThanhVien.setRoleNames(2, List.of("HR_ADMIN"));
        cacNhanVienThanhVien.setRoleNames(3, List.of("DOCTOR"));
        cacNhanVienThanhVien.setRoleNames(4, List.of("ADMIN"));
        KhoDuLieuNhanSuPhanQuyen phanQuyen = new KhoDuLieuNhanSuPhanQuyen(cacNhanVienThanhVien);

        assertTrue(phanQuyen.canManageEmployees(1));
        assertTrue(phanQuyen.canManageEmployees(2));
        assertFalse(phanQuyen.canManageEmployees(3));
        assertFalse(phanQuyen.canManageEmployees(4));
        assertFalse(phanQuyen.canManageEmployees(0));
    }
}
