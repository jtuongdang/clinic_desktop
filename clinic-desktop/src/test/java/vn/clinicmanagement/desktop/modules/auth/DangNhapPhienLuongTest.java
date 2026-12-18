package vn.clinicmanagement.desktop.modules.auth;

import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;

import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import vn.clinicmanagement.application.auth.complete.CompleteDangNhapPhienCommand;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.RoleChoice;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.WorkScopeChoice;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.session.*;

import javax.swing.SwingUtilities;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class DangNhapPhienLuongTest {
    private final NguoiDungPhien phienThanhVien = NguoiDungPhien.getInstance();
    private final Instant hienTaiThanhVien = Instant.parse("2026-01-01T00:00:00Z");
    private final RoleChoice vaiTroThanhVien = new RoleChoice(42, "DOCTOR", "Synthetic role");
    private final WorkScopeChoice phamViThanhVien = new WorkScopeChoice(11, "Synthetic facility", 21, "Synthetic department");
    private final DaXacThucNguoiDung nguoiDungThanhVien = new DaXacThucNguoiDung(701, "synthetic.701", "Synthetic employee", List.of(vaiTroThanhVien), List.of(phamViThanhVien));
    private final CompleteDangNhapPhienCommand lenhThanhVien = new CompleteDangNhapPhienCommand(nguoiDungThanhVien, vaiTroThanhVien, phamViThanhVien);
    private final DaHoanTatDangNhapPhien daHoanTat = new DaHoanTatDangNhapPhien(701, nguoiDungThanhVien.tenTaiKhoan(), nguoiDungThanhVien.hoTen(), vaiTroThanhVien, phamViThanhVien, UUID.randomUUID(), hienTaiThanhVien);

    @AfterEach void clear() { phienThanhVien.clearSession(); }

    @Test void validateAndScrubIfInvalidRejectsBlankUsernameOrEmptyPasswordAndZerosSecret() {
        char[] trongTenNguoiDungMatKhau = "secret".toCharArray();
        assertFalse(DangNhapBieuMau.validateAndScrubIfInvalid(" \t ", trongTenNguoiDungMatKhau));
        assertArrayEquals(new char[trongTenNguoiDungMatKhau.length], trongTenNguoiDungMatKhau);

        char[] rongTenNguoiDungMatKhau = "secret".toCharArray();
        assertFalse(DangNhapBieuMau.validateAndScrubIfInvalid(null, rongTenNguoiDungMatKhau));
        assertArrayEquals(new char[rongTenNguoiDungMatKhau.length], rongTenNguoiDungMatKhau);

        assertFalse(DangNhapBieuMau.validateAndScrubIfInvalid("synthetic.user", new char[0]));
        assertFalse(DangNhapBieuMau.validateAndScrubIfInvalid("synthetic.user", null));

        char[] hopLeMatKhau = "secret".toCharArray();
        assertTrue(DangNhapBieuMau.validateAndScrubIfInvalid(" synthetic.user ", hopLeMatKhau));
        assertArrayEquals("secret".toCharArray(), hopLeMatKhau);
    }

    @Test void toLoginFailureMessageUsesApplicationErrorMessageOrFallback() {
        assertEquals("Custom message",
                DangNhapBieuMau.toLoginFailureMessage(KetQua.failure("AUTH_FAILED", "Custom message"), "Fallback"));
        assertEquals("Fallback", DangNhapBieuMau.toLoginFailureMessage(null, "Fallback"));
        assertEquals("Fallback", DangNhapBieuMau.toLoginFailureMessage(KetQua.success("synthetic"), "Fallback"));
    }

    @Test void onlySingletonChoicesAreAutomaticAndMultipleChoicesRequireAnAssignedObject() {
        assertSame(vaiTroThanhVien, DangNhapBieuMau.chooseAssigned(List.of(vaiTroThanhVien), ignored -> { fail("No singleton prompt"); return null; }));
        RoleChoice thuHai = new RoleChoice(43, "RECEPTION", "Synthetic second role");
        assertSame(thuHai, DangNhapBieuMau.chooseAssigned(List.of(vaiTroThanhVien, thuHai), choices -> choices[1]));
        assertNull(DangNhapBieuMau.chooseAssigned(List.of(vaiTroThanhVien, thuHai), choices -> null));
        assertNull(DangNhapBieuMau.chooseAssigned(List.of(vaiTroThanhVien, thuHai), choices -> new RoleChoice(vaiTroThanhVien.id(), vaiTroThanhVien.ma(), vaiTroThanhVien.ten())));
        WorkScopeChoice phamViThuHai = new WorkScopeChoice(12, "Other facility", 22, "Other department");
        assertSame(phamViThuHai, DangNhapBieuMau.chooseAssigned(List.of(phamViThanhVien, phamViThuHai), choices -> choices[1]));
        assertNull(DangNhapBieuMau.chooseAssigned(List.of(phamViThanhVien, phamViThuHai), choices -> null));
        assertNull(DangNhapBieuMau.chooseAssigned(List.of(phamViThanhVien, phamViThuHai), choices -> new WorkScopeChoice(11, "Synthetic facility", 22, "Other department")));
        assertFalse(phienThanhVien.isLoggedOn());
    }

    @Test void oneFacilityUsesAnAssignedDepartmentWithoutPrompting() {
        var khacKhoa = new WorkScopeChoice(phamViThanhVien.idCoSo(), phamViThanhVien.tenCoSo(), 42, "Other department");
        assertSame(phamViThanhVien, DangNhapBieuMau.chooseWorkScope(List.of(khacKhoa, phamViThanhVien),
                ignored -> fail("One facility requires no prompt")));
        assertNull(DangNhapBieuMau.chooseWorkScope(List.of(), ignored -> fail("No assigned facilities")));
    }

    @Test void listsEachAssignedFacilityOnceAndReturnsItsOwnDepartment() {
        var khacCoSo = new WorkScopeChoice(12, "Other facility", 20, "Other facility department");
        var khacKhoa = new WorkScopeChoice(phamViThanhVien.idCoSo(), phamViThanhVien.tenCoSo(), 42, "Other department");
        var daPhanCong = List.of(khacKhoa, khacCoSo, phamViThanhVien);
        assertSame(khacCoSo, DangNhapBieuMau.chooseWorkScope(daPhanCong, choices -> {
            assertEquals(2, choices.length);
            assertEquals(phamViThanhVien.tenCoSo(), choices[0].toString());
            assertEquals(khacCoSo.tenCoSo(), choices[1].toString());
            return choices[1];
        }));
        assertSame(phamViThanhVien, DangNhapBieuMau.chooseWorkScope(daPhanCong, choices -> choices[0]));
        assertNull(DangNhapBieuMau.chooseWorkScope(daPhanCong, choices -> null));
    }

    @Test void failedCompletionNeverLoadsGrantsOrCreatesLifecycle() throws Exception {
        var lanThu = DangNhapBieuMau.prepareSession(lenhThanhVien, ignored -> KetQua.failure("AUDIT_UNAVAILABLE", "Synthetic denial"),
                ignored -> { fail("No grants before completion"); return null; },
                () -> { fail("No lifecycle after failure"); return null; });
        SwingUtilities.invokeAndWait(() -> assertFalse(lanThu.activateIfCurrent(() -> true)));
        assertFalse(phienThanhVien.isLoggedOn());
    }

    @Test void grantFailureAfterCompletionCannotActivate() throws Exception {
        var lanThu = DangNhapBieuMau.prepareSession(lenhThanhVien, ignored -> KetQua.success(daHoanTat),
                ignored -> KetQua.failure("NAVIGATION_PERMISSIONS_UNAVAILABLE", "Synthetic denial"),
                () -> { fail("No lifecycle after grant failure"); return null; });
        SwingUtilities.invokeAndWait(() -> assertFalse(lanThu.activateIfCurrent(() -> true)));
        assertFalse(phienThanhVien.isLoggedOn());
    }

    @Test void preparationIsOffEdtAndPublicationWaitsForCurrentEdtAttempt() throws Exception {
        List<String> chiDinh = new ArrayList<>();
        var lanThu = DangNhapBieuMau.prepareSession(lenhThanhVien, selected -> {
            assertSame(lenhThanhVien, selected);
            assertFalse(SwingUtilities.isEventDispatchThread());
            chiDinh.add("complete");
            return KetQua.success(daHoanTat);
        }, context -> {
            assertSame(daHoanTat, context);
            chiDinh.add("grants");
            return KetQua.success(Set.of("HOME"));
        }, () -> { chiDinh.add("lifecycle"); return lifecycle(); });
        assertEquals(List.of("complete", "grants", "lifecycle"), chiDinh);
        assertFalse(phienThanhVien.isLoggedOn());
        SwingUtilities.invokeAndWait(() -> assertFalse(lanThu.activateIfCurrent(() -> false)));
        assertFalse(phienThanhVien.isLoggedOn(), "A disposed/replaced login cannot publish a worker result");
        SwingUtilities.invokeAndWait(() -> assertTrue(lanThu.activateIfCurrent(() -> true)));
        assertEquals(daHoanTat.maTuongQuan().toString(), phienThanhVien.getSessionId());
        assertEquals(vaiTroThanhVien.id(), phienThanhVien.getRoleId());
        assertEquals(phamViThanhVien.idCoSo(), phienThanhVien.getFacilityId());
        assertEquals(phamViThanhVien.idKhoa(), phienThanhVien.getDepartmentId());
    }

    @Test void grantOrPolicyExceptionLeavesNoPublishedSession() {
        assertThrows(IllegalStateException.class, () -> DangNhapBieuMau.prepareSession(lenhThanhVien,
                ignored -> KetQua.success(daHoanTat), ignored -> { throw new IllegalStateException("Synthetic unavailable"); }, this::lifecycle));
        assertThrows(IllegalStateException.class, () -> DangNhapBieuMau.prepareSession(lenhThanhVien,
                ignored -> KetQua.success(daHoanTat), ignored -> KetQua.success(Set.of("HOME")),
                () -> { throw new IllegalStateException("Synthetic unavailable"); }));
        assertFalse(phienThanhVien.isLoggedOn());
    }

    @Test void ioStageRejectsEdtBeforeInvokingAnyPort() throws Exception {
        AtomicBoolean invoked = new AtomicBoolean();
        SwingUtilities.invokeAndWait(() -> assertThrows(IllegalStateException.class, () -> DangNhapBieuMau.prepareSession(lenhThanhVien,
                ignored -> { invoked.set(true); return KetQua.success(daHoanTat); },
                ignored -> KetQua.success(Set.of("HOME")), this::lifecycle)));
        assertFalse(invoked.get());
    }

    private PhienVongDoiDichVu lifecycle() {
        return new PhienVongDoiDichVu(phienThanhVien, new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)),
                Clock.fixed(hienTaiThanhVien, ZoneOffset.UTC), new KiemToanWriteConnection() {
            @Override public void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry) { fail("No write on preparation"); }
            @Override public void appendIndependently(HeThongKiemToanNhapLieu entry) { fail("No write on preparation"); }
            @Override public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry) { fail("No medical audit"); }
            @Override public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry) { fail("No medical audit"); }
        });
    }
}
