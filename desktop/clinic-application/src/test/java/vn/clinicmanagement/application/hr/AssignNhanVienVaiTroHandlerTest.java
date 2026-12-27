package vn.clinicmanagement.application.hr;

import vn.clinicmanagement.application.hr.audit.NhanSuKiemToanHanhDong;

import vn.clinicmanagement.application.hr.assign.AssignNhanVienVaiTroCommand;
import vn.clinicmanagement.application.hr.assign.AssignNhanVienVaiTroHandler;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.identity.NhanVien;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AssignNhanVienVaiTroHandlerTest extends NhanSuHandlerTestHoTro {
    @Test
    void replacesRolesAndAuditsAssignment() {
        cacNhanVienThanhVien.them(employee(1, "NV-1", "user", true));
        List<Integer> daPhanCong = new ArrayList<>();
        AssignNhanVienVaiTroHandler boXuLy = new AssignNhanVienVaiTroHandler(cacNhanVienThanhVien,
                (employeeId, roleIds) -> daPhanCong.addAll(roleIds), phanQuyenThanhVien, kiemToanNhatKy, quanLyGiaoDichThanhVien);

        var ketQua = boXuLy.handle(new AssignNhanVienVaiTroCommand(7, 1, List.of(2, 4)));

        assertTrue(ketQua.isSuccess());
        assertEquals(List.of(2, 4), daPhanCong);
        assertEquals(NhanSuKiemToanHanhDong.ROLE_ASSIGNMENT_CHANGED, cacKiemToan.get(0).hanhDong());
        assertEquals(1, cacKiemToan.get(0).idNhanVien());
    }

    @Test
    void rejectsInvalidRoleIdsBeforeChangingAssignments() {
        cacNhanVienThanhVien.them(employee(1, "NV-1", "user", true));
        List<Integer> daPhanCong = new ArrayList<>();
        AssignNhanVienVaiTroHandler boXuLy = new AssignNhanVienVaiTroHandler(cacNhanVienThanhVien,
                (employeeId, roleIds) -> daPhanCong.addAll(roleIds), phanQuyenThanhVien, kiemToanNhatKy, quanLyGiaoDichThanhVien);

        assertEquals("HR_INVALID", boXuLy.handle(
                new AssignNhanVienVaiTroCommand(7, 1, List.of(2, 2))).getError().orElseThrow().ma());
        assertTrue(daPhanCong.isEmpty());
        assertTrue(cacKiemToan.isEmpty());
    }

    @Test
    void rejectsNullRoleIdsBeforeChangingAssignments() {
        cacNhanVienThanhVien.them(employee(1, "NV-1", "user", true));
        List<Integer> vaiTroCacMa = new ArrayList<>();
        vaiTroCacMa.add(null);
        List<Integer> daPhanCong = new ArrayList<>();
        AssignNhanVienVaiTroHandler boXuLy = new AssignNhanVienVaiTroHandler(cacNhanVienThanhVien,
                (employeeId, assignedRoleIds) -> daPhanCong.addAll(assignedRoleIds),
                phanQuyenThanhVien, kiemToanNhatKy, quanLyGiaoDichThanhVien);

        assertEquals("HR_INVALID", boXuLy.handle(
                new AssignNhanVienVaiTroCommand(7, 1, vaiTroCacMa)).getError().orElseThrow().ma());
        assertTrue(daPhanCong.isEmpty());
        assertTrue(cacKiemToan.isEmpty());
    }

    @Test
    void rejectsUnauthorisedRoleAssignment() {
        cacNhanVienThanhVien.them(employee(1, "NV-1", "user", true));
        daCapQuyenThanhVien = false;
        AssignNhanVienVaiTroHandler boXuLy = new AssignNhanVienVaiTroHandler(cacNhanVienThanhVien,
                (employeeId, roleIds) -> fail("Should not assign roles"), phanQuyenThanhVien, kiemToanNhatKy, quanLyGiaoDichThanhVien);

        assertEquals("HR_FORBIDDEN", boXuLy.handle(
                new AssignNhanVienVaiTroCommand(7, 1, List.of(2))).getError().orElseThrow().ma());
        assertTrue(cacKiemToan.isEmpty());
    }
}
