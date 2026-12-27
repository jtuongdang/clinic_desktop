package vn.clinicmanagement.desktop.modules.dashboard;

import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;

import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.components.ThanhBangNut;
import vn.clinicmanagement.desktop.core.session.*;
import vn.clinicmanagement.desktop.modules.home.TrangChuChaoMungManHinh;

import javax.swing.*;
import java.awt.*;
import java.time.*;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.FutureTask;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class BangDieuKhienDieuHuongChinhSachTest {
    static {
        System.setProperty("java.awt.headless", "true");
    }

    @AfterEach void clear() {
        NguoiDungPhien.getInstance().clearSession();
        vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.setOverrideForTests(null);
    }

    @Test void routesAreAuthorizedAccordingToRoleGrantsAndDeniedWithoutGrants() {
        var quanTriChinhSach = new BangDieuKhienDieuHuongChinhSach(Set.of("HOME", "SYSTEM", "CATALOG", "TIEP_DON", "BENH_AN_DIEN_TU", "VIEN_PHI", "CAN_LAM_SANG", "KHO", "BAO_CAO"));
        assertTrue(quanTriChinhSach.canOpen("home"));
        for (String khoa : new String[]{"reception", "treatment", "doctor", "examination", "billing", "paraclinical",
                "specimen", "lab", "pharmacy", "reports", "admin", "system", "catalog", "user", "help", "exit"}) {
            assertTrue(quanTriChinhSach.canOpen(khoa), khoa);
        }
        assertFalse(quanTriChinhSach.canOpen(null));
        assertFalse(quanTriChinhSach.canOpen("unknown_route"));

        var rongChinhSach = new BangDieuKhienDieuHuongChinhSach(Set.of());
        assertFalse(rongChinhSach.canOpen("home"));
        assertFalse(rongChinhSach.canOpen("reception"));
        assertFalse(rongChinhSach.canOpen("treatment"));
        assertFalse(rongChinhSach.canOpen("examination"));
        assertFalse(rongChinhSach.canOpen("billing"));
        assertFalse(rongChinhSach.canOpen("pharmacy"));
        assertTrue(rongChinhSach.canOpen("user"));
        assertTrue(rongChinhSach.canOpen("help"));
        assertTrue(rongChinhSach.canOpen("exit"));

        var tiepDonChinhSach = new BangDieuKhienDieuHuongChinhSach(Set.of("HOME", "RECEPTION", "PATIENT", "CATALOG", "APPOINTMENT"));
        assertTrue(tiepDonChinhSach.canOpen("home"));
        assertTrue(tiepDonChinhSach.canOpen("reception"));
        assertFalse(tiepDonChinhSach.canOpen("hr"));
        assertTrue(tiepDonChinhSach.canOpen("catalog"));
        assertFalse(tiepDonChinhSach.canOpen("examination"));
        assertFalse(tiepDonChinhSach.canOpen("management"));
        assertFalse(tiepDonChinhSach.canOpen("treatment"));
        assertFalse(tiepDonChinhSach.canOpen("billing"));
        assertFalse(tiepDonChinhSach.canOpen("pharmacy"));
        assertFalse(tiepDonChinhSach.canOpen("system"));
    }

    @Test void directOpenRetainedTabAndImpersonatedHomePanelAreGuarded() throws Exception {
        // Tải trước ảnh chào mừng bên ngoài Swing, giống tác vụ đăng nhập thực tế.
        Class.forName(TrangChuChaoMungManHinh.class.getName());
        var vongDoi = lifecycle();
        SwingUtilities.invokeAndWait(() -> {
            CardLayout cacThe = new CardLayout();
            JPanel giua = new JPanel(cacThe);
            JPanel cacThe2 = new JPanel();
            var workspace = new BangDieuKhienChinhManHinh.GuardedWorkspace(giua, cacThe, cacThe2, vongDoi,
                    new BangDieuKhienDieuHuongChinhSach(Set.of("HOME", "EMR", "RECEPTION")));
            workspace.openKhongGianLamViecManHinhTheoMaDieuHuong(new CoSoManHinhDesktop("HOME", "Impersonated", "") {
                @Override public void refreshData() { fail("No foreign panel should activate"); }
            });
            assertEquals(0, giua.getComponentCount());
            TrangChuChaoMungManHinh trangChu = new TrangChuChaoMungManHinh();
            workspace.openKhongGianLamViecManHinhTheoMaDieuHuong(trangChu);
            assertEquals(1, giua.getComponentCount());
            assertEquals(1, cacThe2.getComponentCount());
            workspace.openOrActivate("billing", () -> fail("Không tạo màn hình ngoài phạm vi"));
            vongDoi.clear();
            workspace.openOrActivate("reception", () -> fail("Phiên đã đóng"));
            workspace.openKhongGianLamViecManHinhTheoMaDieuHuong(new TrangChuChaoMungManHinh());
            workspace.activateView("HOME");
            assertEquals(1, giua.getComponentCount());
            workspace.disposeViews();
            assertEquals(0, giua.getComponentCount());
            assertEquals(0, cacThe2.getComponentCount());
            workspace.openKhongGianLamViecManHinhTheoMaDieuHuong(trangChu);
            assertEquals(0, giua.getComponentCount());
        });
    }

    @Test void reuseOpenViewsAndRecreateOnlyAfterClose() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            class View extends CoSoManHinhDesktop {
                int refreshes;
                View(String key) { super(key, key, ""); }
                @Override public void refreshData() { refreshes++; }
            }
            var cards = new CardLayout();
            var content = new JPanel(cards);
            var workspace = new KhongGianLamViecQuanLy(content, cards, new JPanel());
            var registration = new View("reception");
            var patients = new View("reception-patients");
            workspace.openOrActivate("reception", () -> registration);
            workspace.openOrActivate("reception-patients", () -> patients);
            for (int i = 0; i < 10; i++) {
                workspace.openOrActivate("reception", () -> fail("Đã mở đăng ký"));
                workspace.openOrActivate("reception-patients", () -> fail("Đã mở danh sách"));
                workspace.activateView("reception-patients");
            }
            assertSame(patients, workspace.getActiveView());
            assertEquals(11, patients.refreshes);
            assertEquals(2, content.getComponentCount());
            workspace.closeView("reception-patients");
            assertSame(registration, workspace.getActiveView());
            workspace.openOrActivate("reception-patients", () -> new View("reception-patients"));
            assertNotSame(patients, workspace.getActiveView());
            assertEquals(2, content.getComponentCount());
        });
    }

    @Test void dashboardHasNoFabricatedIdentityOrDisplayLabelConstructor() {
        var cacHamKhoiTao = BangDieuKhienChinhManHinh.class.getConstructors();
        assertEquals(1, cacHamKhoiTao.length);
        assertArrayEquals(new Class<?>[]{DaHoanTatDangNhapPhien.class, Set.class, PhienVongDoiDichVu.class},
                cacHamKhoiTao[0].getParameterTypes());
    }

    @Test void userDialogFormattingReadsVerifiedCompletedLoginSessionEvenIfSingletonCleared() {
        var dangNhapPhien = new DaHoanTatDangNhapPhien(701, "synthetic.701", "Synthetic employee",
                new DaXacThucNguoiDung.RoleChoice(42, "DOCTOR", "Bác sĩ"),
                new DaXacThucNguoiDung.WorkScopeChoice(11, "Cơ sở tổng hợp", 21, "Khoa tổng hợp"),
                UUID.randomUUID(), Instant.parse("2026-01-01T00:00:00Z"));
        vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.setOverrideForTests(
                new vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.FacilityInfo(
                        "", "Cơ sở tổng hợp", "", "", ""));
        NguoiDungPhien.getInstance().clearSession();

        assertEquals("Bác sĩ đang khám: Synthetic employee\n" +
                        "Cơ sở: Cơ sở tổng hợp\n" +
                        "Khoa phòng: Khoa tổng hợp\n" +
                        "Vai trò: Bác sĩ",
                BangDieuKhienChinhManHinh.formatDoctorUserInfo(dangNhapPhien));
        assertEquals("Thông tin người dùng: Synthetic employee\n" +
                        "Cơ sở: Cơ sở tổng hợp\n" +
                        "Khoa phòng: Khoa tổng hợp\n" +
                        "Vai trò: Bác sĩ",
                BangDieuKhienChinhManHinh.formatStaffUserInfo(dangNhapPhien));
    }

    @Test void ribbonButtonsDisableOnIdleLockAndReenableOnlyAllowedRoutesAfterReauthentication() throws Exception {
        var dongHo = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        var vaiTro = new DaXacThucNguoiDung.RoleChoice(42, "DOCTOR", "Bác sĩ");
        var phamVi = new DaXacThucNguoiDung.WorkScopeChoice(11, "Cơ sở tổng hợp", 21, "Khoa tổng hợp");
        var vongDoi = new PhienVongDoiDichVu(NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)), dongHo,
                new IKiemToanWriteRepository() {
                    @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) { fail("Unexpected transactional audit"); }
                    @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {}
                    @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) { fail("Unexpected medical audit"); }
                    @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) { fail("Unexpected medical audit"); }
                }, Runnable::run);
        vongDoi.startSession(new DaHoanTatDangNhapPhien(701, "synthetic.701", "Synthetic employee",
                vaiTro, phamVi, UUID.randomUUID(), dongHo.instant()));
        var dieuHuong = new BangDieuKhienDieuHuongChinhSach(Set.of("HOME"));
        Map<String, ThanhBangNut> thanhCongCuCacNut = Map.of(
                "home", new ThanhBangNut("Trang Chủ", "", "home", null),
                "reception", new ThanhBangNut("Đón Tiếp", "", "reception", null),
                "examination", new ThanhBangNut("Khám Bệnh", "", "examination", null),
                "user", new ThanhBangNut("Người Dùng", "", "user", null),
                "exit", new ThanhBangNut("Kết Thúc", "", "exit", null));

        BangDieuKhienChinhManHinh.syncRibbonButtonsForSessionState(vongDoi, dieuHuong, thanhCongCuCacNut);
        assertRibbonButtons(thanhCongCuCacNut, Set.of("home", "user", "exit"));

        dongHo.advance(Duration.ofMinutes(15));
        assertEquals(PhienVongDoiDichVu.State.LOCKED_IDLE, vongDoi.evaluate());
        BangDieuKhienChinhManHinh.syncRibbonButtonsForSessionState(vongDoi, dieuHuong, thanhCongCuCacNut);
        assertRibbonButtons(thanhCongCuCacNut, Set.of("exit"));

        var authenticated = new DaXacThucNguoiDung(701, "synthetic.701", "Synthetic employee",
                java.util.List.of(vaiTro), java.util.List.of(phamVi));
        FutureTask<Boolean> xacThucLai = new FutureTask<>(() -> {
            assertFalse(SwingUtilities.isEventDispatchThread());
            return vongDoi.reauthenticate(authenticated);
        });
        Thread tacVuNen = new Thread(xacThucLai);
        tacVuNen.start();
        assertTrue(xacThucLai.get());
        BangDieuKhienChinhManHinh.syncRibbonButtonsForSessionState(vongDoi, dieuHuong, thanhCongCuCacNut);
        assertRibbonButtons(thanhCongCuCacNut, Set.of("home", "user", "exit"));
    }

    @Test void lockOverlayVisibilityAndInputBlockingTrackSessionLifecycleTransitions() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var khoaLopPhu = new PhienKhoaLopPhu(credentials -> {}, () -> {});

            BangDieuKhienChinhManHinh.syncLockOverlayForSessionState(PhienVongDoiDichVu.State.ACTIVE, khoaLopPhu);
            assertFalse(khoaLopPhu.isVisible());
            assertFalse(khoaLopPhu.isInputBlocked());

            BangDieuKhienChinhManHinh.syncLockOverlayForSessionState(PhienVongDoiDichVu.State.LOCKED_IDLE, khoaLopPhu);
            assertTrue(khoaLopPhu.isVisible());
            assertTrue(khoaLopPhu.isInputBlocked());

            BangDieuKhienChinhManHinh.syncLockOverlayForSessionState(PhienVongDoiDichVu.State.ACTIVE, khoaLopPhu);
            assertFalse(khoaLopPhu.isVisible());
            assertFalse(khoaLopPhu.isInputBlocked());

            BangDieuKhienChinhManHinh.syncLockOverlayForSessionState(PhienVongDoiDichVu.State.LOCKED_ABSOLUTE, khoaLopPhu);
            assertTrue(khoaLopPhu.isVisible());
            assertTrue(khoaLopPhu.isInputBlocked());
        });
    }

    private void assertRibbonButtons(Map<String, ThanhBangNut> ribbonButtons, Set<String> enabledKeys) {
        for (var banGhi : ribbonButtons.entrySet()) {
            assertEquals(enabledKeys.contains(banGhi.getKey()), banGhi.getValue().isEnabled(), banGhi.getKey());
        }
    }

    private PhienVongDoiDichVu lifecycle() {
        Instant hienTai = Instant.parse("2026-01-01T00:00:00Z");
        var vongDoi = new PhienVongDoiDichVu(NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)), Clock.fixed(hienTai, ZoneOffset.UTC),
                new IKiemToanWriteRepository() {
                    @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) { fail("No transactional session audit"); }
                    @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {}
                    @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) { fail("No medical audit"); }
                    @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) { fail("No medical audit"); }
                });
        vongDoi.startSession(new DaHoanTatDangNhapPhien(701, "synthetic.701", "Synthetic employee",
                new DaXacThucNguoiDung.RoleChoice(42, "DOCTOR", "Synthetic doctor"),
                new DaXacThucNguoiDung.WorkScopeChoice(11, "Synthetic facility", 21, "Synthetic department"), UUID.randomUUID(), hienTai));
        return vongDoi;
    }

    private static final class MutableClock extends Clock {
        private Instant thoiDiemThanhVien;
        private MutableClock(Instant instant) { this.thoiDiemThanhVien = instant; }
        void advance(Duration duration) { thoiDiemThanhVien = thoiDiemThanhVien.plus(duration); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return thoiDiemThanhVien; }
    }
}
