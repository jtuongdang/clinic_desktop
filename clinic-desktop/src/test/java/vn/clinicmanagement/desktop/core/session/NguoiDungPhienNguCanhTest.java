package vn.clinicmanagement.desktop.core.session;

import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.RoleChoice;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.WorkScopeChoice;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.*;

class NguoiDungPhienNguCanhTest {
    static {
        System.setProperty("java.awt.headless", "true");
    }

    private final NguoiDungPhien phienThanhVien = NguoiDungPhien.getInstance();

    @AfterEach
    void clearSessionAfterEachTest() { phienThanhVien.clearSession(); }

    @Test
    void storesExactlyTheSelectedRoleAndWorkScopeIdsAndNames() {
        RoleChoice vaiTroDaChon = new RoleChoice(42, "DOCTOR", "Bác sĩ điều trị");
        WorkScopeChoice phamViDaChon = new WorkScopeChoice(11, "Cơ sở mẫu", 21, "Khoa mẫu");

        phienThanhVien.setSession(701, "synth.user.701", "Nhân viên mẫu", vaiTroDaChon, phamViDaChon);

        assertTrue(phienThanhVien.isLoggedOn());
        assertEquals(701, phienThanhVien.getUserId());
        assertEquals("synth.user.701", phienThanhVien.getUsername());
        assertEquals("Nhân viên mẫu", phienThanhVien.getFullName());
        assertEquals(42, phienThanhVien.getRoleId());
        assertEquals("DOCTOR", phienThanhVien.getRoleCode());
        assertEquals("Bác sĩ điều trị", phienThanhVien.getRoleName());
        assertEquals(11, phienThanhVien.getFacilityId());
        assertEquals("Cơ sở mẫu", phienThanhVien.getFacilityName());
        assertEquals(21, phienThanhVien.getDepartmentId());
        assertEquals("Khoa mẫu", phienThanhVien.getDepartmentName());
        assertEquals("", phienThanhVien.getStationId());
        assertEquals("", phienThanhVien.getWorkstationId());
    }

    @Test
    void stationAndWorkstationRemainIndependentFromSelectedScope() {
        phienThanhVien.setSession(701, "synth.user.701", "Nhân viên mẫu",
                new RoleChoice(42, "DOCTOR", "Bác sĩ"),
                new WorkScopeChoice(11, "Cơ sở mẫu", 21, "Khoa mẫu"));
        phienThanhVien.setStationId("station-A");
        phienThanhVien.setWorkstationId("workstation-7");

        assertEquals("station-A", phienThanhVien.getStationId());
        assertEquals("workstation-7", phienThanhVien.getWorkstationId());
        assertEquals(11, phienThanhVien.getFacilityId());
        assertEquals(21, phienThanhVien.getDepartmentId());
    }

    @Test
    void logoutClearsIdentityRoleScopeStationAndWorkstationContext() {
        phienThanhVien.setSession(701, "synth.user.701", "Nhân viên mẫu",
                new RoleChoice(42, "DOCTOR", "Bác sĩ"),
                new WorkScopeChoice(11, "Cơ sở mẫu", 21, "Khoa mẫu"));
        phienThanhVien.setStationId("station-A");
        phienThanhVien.setWorkstationId("workstation-7");

        phienThanhVien.clearSession();

        assertFalse(phienThanhVien.isLoggedOn());
        assertEquals(0, phienThanhVien.getUserId());
        assertEquals("", phienThanhVien.getUsername());
        assertEquals("", phienThanhVien.getFullName());
        assertEquals(0, phienThanhVien.getRoleId());
        assertEquals("", phienThanhVien.getRoleCode());
        assertEquals("", phienThanhVien.getRoleName());
        assertEquals(0, phienThanhVien.getFacilityId());
        assertEquals("", phienThanhVien.getFacilityName());
        assertEquals(0, phienThanhVien.getDepartmentId());
        assertEquals("", phienThanhVien.getDepartmentName());
        assertEquals("", phienThanhVien.getStationId());
        assertEquals("", phienThanhVien.getWorkstationId());
    }

    @Test
    void startingANewSessionClearsStationAndWorkstationFromPreviousSession() {
        phienThanhVien.setSession(701, "synth.user.701", "Nhân viên mẫu",
                new RoleChoice(42, "DOCTOR", "Bác sĩ"),
                new WorkScopeChoice(11, "Cơ sở mẫu", 21, "Khoa mẫu"));
        phienThanhVien.setStationId("station-A");
        phienThanhVien.setWorkstationId("workstation-7");

        phienThanhVien.setSession(702, "synth.user.702", "Nhân viên khác",
                new RoleChoice(43, "RECEPTION", "Tiếp đón"),
                new WorkScopeChoice(12, "Cơ sở khác", 22, "Khoa khác"));

        assertTrue(phienThanhVien.isLoggedOn());
        assertEquals(702, phienThanhVien.getUserId());
        assertEquals(12, phienThanhVien.getFacilityId());
        assertEquals(22, phienThanhVien.getDepartmentId());
        assertEquals("", phienThanhVien.getStationId());
        assertEquals("", phienThanhVien.getWorkstationId());
    }

    @Test
    void choiceLabelsShowNamesAndRoleCodeWithoutInternalIds() {
        RoleChoice vaiTro = new RoleChoice(42, "DOCTOR", "Bác sĩ điều trị");
        WorkScopeChoice phamVi = new WorkScopeChoice(11, "Cơ sở mẫu", 21, "Khoa mẫu");

        assertEquals("Bác sĩ điều trị (DOCTOR)", vaiTro.toString());
        assertEquals("Cơ sở mẫu — Khoa mẫu", phamVi.toString());
        assertFalse(vaiTro.toString().contains("42"));
        assertFalse(phamVi.toString().contains("11"));
        assertFalse(phamVi.toString().contains("21"));
    }

    @Test
    void refusesToCreateSessionWithoutBothSelectedChoices() {
        assertThrows(IllegalArgumentException.class,
                () -> phienThanhVien.setSession(701, "synth.user.701", "Nhân viên mẫu", null,
                        new WorkScopeChoice(11, "Cơ sở mẫu", 21, "Khoa mẫu")));
        assertFalse(phienThanhVien.isLoggedOn());
    }
    @Test void authorityCanOnlyBeChangedThroughTypedLifecycleAndNotPublicSetters() {
        java.util.Set<String> biCam = java.util.Set.of("setSession", "setUserId", "setUsername", "setFullName",
                "setLoggedOn", "setRole", "setRoleId", "setRoleCode", "setFacilityId", "setFacilityName",
                "setDepartmentId", "setDepartmentName", "setStationId", "setWorkstationId");
        for (var phuongThuc : NguoiDungPhien.class.getMethods()) assertFalse(biCam.contains(phuongThuc.getName()), phuongThuc.getName());
        for (var phuongThuc : PhienVongDoiDichVu.class.getMethods()) {
            if (phuongThuc.getName().equals("startSession")) assertArrayEquals(
                    new Class<?>[]{vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien.class}, phuongThuc.getParameterTypes());
        }
        for (var hamKhoiTao : PhienVongDoiDichVu.class.getConstructors()) assertTrue(
                java.util.List.of(hamKhoiTao.getParameterTypes()).contains(IKiemToanWriteRepository.class));
    }

    @Test
    void stationAndWorkstationSettersArePackagePrivate() throws Exception {
        for (String tenPhuongThuc : java.util.List.of("setStationId", "setWorkstationId")) {
            Method m = NguoiDungPhien.class.getDeclaredMethod(tenPhuongThuc, String.class);
            assertTrue(!Modifier.isPublic(m.getModifiers()), tenPhuongThuc + " must not be public");
            assertFalse(Modifier.isPublic(m.getModifiers()), tenPhuongThuc + " must not be public");
            assertFalse(Modifier.isProtected(m.getModifiers()), tenPhuongThuc + " must not be protected");
            assertFalse(Modifier.isPrivate(m.getModifiers()), tenPhuongThuc + " must not be private");
        }
    }

}
