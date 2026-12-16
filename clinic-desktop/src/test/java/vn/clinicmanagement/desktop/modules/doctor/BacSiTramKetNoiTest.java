package vn.clinicmanagement.desktop.modules.doctor;

import vn.clinicmanagement.desktop.modules.doctor.model.BenhNhanKhamDuLieu;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.auth.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.DaXacThucNguoiDung;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhDesktop.MucLuotKham;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.patienthistory.get.GetBenhNhanTienSuHandler;
import vn.clinicmanagement.application.reception.BacSiHangDoiConnection;
import vn.clinicmanagement.application.reception.get.GetBacSiHangDoiHandler;
import vn.clinicmanagement.application.reception.TiepDonHangDoiMatHang;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.domain.repositories.ITienSuBenhRepository;

import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.InvocationTargetException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BacSiTramKetNoiTest {

    @AfterEach
    void tearDown() {
        NguoiDungPhien.getInstance().clearSession();
    }

    @Test
    @DisplayName("DoctorStationPanel initializes cleanly without hardcoded TEST BN 060 / TEST BN 033 sample data")
    void initializesWithoutHardcodedSampleData() {
        BacSiTramDesktop panel = new BacSiTramDesktop();
        assertNotNull(panel);

        List<JLabel> labels = descendantsOfType(panel, JLabel.class);
        for (JLabel lbl : labels) {
            String text = lbl.getText();
            if (text != null) {
                assertFalse(text.contains("TEST BN 060"), "Must not contain TEST BN 060: " + text);
                assertFalse(text.contains("TEST BN 033"), "Must not contain TEST BN 033: " + text);
            }
        }
    }

    @Test
    @DisplayName("Loads real doctor queue data and updates UI components dynamically")
    void loadsRealDoctorQueueAndUpdatesComponents() throws Exception {
        List<TiepDonHangDoiMatHang> syntheticQueue = List.of(
                new TiepDonHangDoiMatHang(10, 101, "BN-2026-001", "Nguyễn Văn Thực",
                        1, "Phòng Khám Nội 1", 1, "01", "Chờ khám", LocalDateTime.of(2026, 11, 7, 8, 30)),
                new TiepDonHangDoiMatHang(11, 102, "BN-2026-002", "Trần Thị Thật",
                        1, "Phòng Khám Nội 1", 2, "02", "Chờ khám", LocalDateTime.of(2026, 11, 7, 8, 45))
        );

        BacSiHangDoiConnection mockPort = (date, facilityId, departmentId) -> syntheticQueue;
        PhanQuyenDichVu mockAuth = createMockAuthzService();
        RecordingAuditPort auditPort = new RecordingAuditPort();

        GetBacSiHangDoiHandler queueHandler = new GetBacSiHangDoiHandler(mockPort, mockAuth, auditPort);
        ITienSuBenhRepository historyRepo = createMockHistoryRepo();
        GetBenhNhanTienSuHandler historyHandler = new GetBenhNhanTienSuHandler(historyRepo, mockAuth, auditPort);

        BacSiCompositionRoot.Services services = new BacSiCompositionRoot.Services(queueHandler, historyHandler);
        BacSiTramDesktop panel = new BacSiTramDesktop(services);

        runOnEdtAndWait(panel::refreshData);
        // Chờ ngắn để `SwingWorker` chạy nền và EDT cập nhật giao diện.
        Thread.sleep(200);

        List<BenhNhanKhamDuLieu> loadedPatients = panel.getQueueSidebar().getPatients();
        assertEquals(2, loadedPatients.size());
        assertEquals("Nguyễn Văn Thực", loadedPatients.get(0).getName());
        assertEquals("BN-2026-001", loadedPatients.get(0).getCode());
        assertEquals("Trần Thị Thật", loadedPatients.get(1).getName());
        assertEquals("BN-2026-002", loadedPatients.get(1).getCode());

        // Kiểm tra nhãn giao diện đã cập nhật theo bệnh nhân được chọn.
        List<JLabel> labels = descendantsOfType(panel, JLabel.class);
        boolean foundRealPatient = false;
        for (JLabel lbl : labels) {
            String text = lbl.getText();
            if (text != null && text.contains("Nguyễn Văn Thực")) {
                foundRealPatient = true;
            }
            if (text != null) {
                assertFalse(text.contains("TEST BN 060"));
                assertFalse(text.contains("TEST BN 033"));
            }
        }
        assertTrue(foundRealPatient, "Doctor station UI must display real patient name");
    }

    @Test
    @DisplayName("Handles empty queue gracefully without crashing or showing dummy data")
    void handlesEmptyQueueGracefully() throws Exception {
        BacSiHangDoiConnection emptyPort = (date, facilityId, departmentId) -> List.of();
        PhanQuyenDichVu mockAuth = createMockAuthzService();
        RecordingAuditPort auditPort = new RecordingAuditPort();

        GetBacSiHangDoiHandler queueHandler = new GetBacSiHangDoiHandler(emptyPort, mockAuth, auditPort);
        ITienSuBenhRepository historyRepo = createMockHistoryRepo();
        GetBenhNhanTienSuHandler historyHandler = new GetBenhNhanTienSuHandler(historyRepo, mockAuth, auditPort);

        BacSiCompositionRoot.Services services = new BacSiCompositionRoot.Services(queueHandler, historyHandler);
        BacSiTramDesktop panel = new BacSiTramDesktop(services);

        runOnEdtAndWait(panel::refreshData);
        Thread.sleep(150);

        assertEquals(0, panel.getQueueSidebar().getPatients().size());
        assertEquals(0, panel.getInFlightWorkersCount());
    }

    @Test
    void actionBarDoesNotOpenUnrelatedOrUnwiredTabs() throws Exception {
        runOnEdtAndWait(() -> {
            BacSiTramDesktop panel = new BacSiTramDesktop();
            var bar = panel.getActionBar();
            JTabbedPane tabs = panel.getClinicalTabs();

            for (JButton unavailable : List.of(bar.getBtnService(), bar.getBtnMedicine(),
                    bar.getBtnRegimen(), bar.getBtnPayment())) {
                if (unavailable != bar.getBtnMedicine()) assertFalse(unavailable.isEnabled());
                unavailable.doClick(0);
                assertEquals(0, tabs.getSelectedIndex());
            }
            bar.getBtnMedicalRecord().doClick(0);
            bar.getBtnPrint().doClick(0);
            bar.getBtnMenu().doClick(0);
            assertEquals(0, tabs.getSelectedIndex());
        });
    }

    @Test
    void opensExistingSectionsForSelectedVisitAndStopsRoutingWhenScopeChanges() throws Exception {
        var priorRegistration = LocalDateTime.of(2026, 12, 10, 8, 30);
        var scheduledDate = LocalDate.of(2026, 12, 12);
        var queue = List.of(
                new TiepDonHangDoiMatHang(41, 101, "QA-101", "Bệnh nhân QA",
                        1, "Phòng QA", 1, "01", "CHO_KHAM", priorRegistration, scheduledDate),
                new TiepDonHangDoiMatHang(42, 101, "QA-101", "Bệnh nhân QA",
                        1, "Phòng QA", 2, "02", "DANG_KHAM", priorRegistration, scheduledDate));
        var auth = createMockAuthzService();
        var audit = new RecordingAuditPort();
        var services = new BacSiCompositionRoot.Services(
                new GetBacSiHangDoiHandler((date, facility, department) -> {
                    assertEquals(1, facility);
                    assertEquals(1, department);
                    return queue;
                }, auth, audit),
                new GetBenhNhanTienSuHandler(createMockHistoryRepo(), auth, audit));

        var clock = Clock.systemUTC();
        var lifecycle = new PhienVongDoiDichVu(NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)), clock, audit, Runnable::run);
        lifecycle.startSession(new DaHoanTatDangNhapPhien(1, "qa", "Bác sĩ QA",
                new DaXacThucNguoiDung.RoleChoice(1, "DOCTOR", "Bác sĩ"),
                new DaXacThucNguoiDung.WorkScopeChoice(1, "Cơ sở QA", 1, "Khoa QA"),
                UUID.randomUUID(), clock.instant()));

        List<MucLuotKham> opened = new ArrayList<>();
        BacSiTramDesktop[] holder = new BacSiTramDesktop[1];
        runOnEdtAndWait(() -> {
            holder[0] = new BacSiTramDesktop(services, lifecycle, (patient, section) -> {
                assertEquals(42, patient.getVisitId());
                assertEquals(scheduledDate, patient.getVisitDate());
                opened.add(section);
            });
            holder[0].onShow();
            assertFalse(findVisitButton(holder[0], MucLuotKham.CONG_KHAM).isEnabled());
        });

        BacSiTramDesktop panel = holder[0];
        long deadline = System.nanoTime() + Duration.ofSeconds(3).toNanos();
        while (panel.getInFlightWorkersCount() != 0 && System.nanoTime() < deadline) {
            Thread.sleep(15);
        }
        runOnEdtAndWait(() -> {
            assertEquals(2, panel.getQueueSidebar().getPatients().size());
            panel.getQueueSidebar().selectPatient(1);
            panel.getActionBar().getBtnMedicine().doClick(0);
            assertEquals("Thuốc", panel.getClinicalTabs().getTitleAt(panel.getClinicalTabs().getSelectedIndex()));
            for (MucLuotKham section : List.of(MucLuotKham.CONG_KHAM, MucLuotKham.THUOC, MucLuotKham.XU_TRI)) {
                JButton open = findVisitButton(panel, section);
                assertTrue(open.isEnabled());
                open.doClick(0);
            }
            assertEquals(List.of(MucLuotKham.CONG_KHAM, MucLuotKham.THUOC, MucLuotKham.XU_TRI), opened);
            lifecycle.clear();
            findVisitButton(panel, MucLuotKham.CONG_KHAM).doClick(0);
            assertEquals(3, opened.size());
            panel.onHide();
            assertFalse(findVisitButton(panel, MucLuotKham.CONG_KHAM).isEnabled());
            assertTrue(panel.getQueueSidebar().getPatients().isEmpty());
        });
    }

    private static JButton findVisitButton(BacSiTramDesktop panel, MucLuotKham section) {
        return descendantsOfType(panel, JButton.class).stream()
                .filter(button -> ("doctor.open." + section.name()).equals(button.getName()))
                .findFirst().orElseThrow();
    }

    private static void runOnEdtAndWait(Runnable action) throws InterruptedException, InvocationTargetException {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeAndWait(action);
        }
    }

    private static PhanQuyenDichVu createMockAuthzService() {
        vn.clinicmanagement.domain.identity.NhanVien employee = new vn.clinicmanagement.domain.identity.NhanVien();
        employee.setId(1);
        vn.clinicmanagement.domain.identity.VaiTro role = new vn.clinicmanagement.domain.identity.VaiTro();
        role.setId(1);
        role.setTenVaiTro("DOCTOR");
        vn.clinicmanagement.domain.repositories.INhanVienRepository employees = (vn.clinicmanagement.domain.repositories.INhanVienRepository) java.lang.reflect.Proxy.newProxyInstance(
                vn.clinicmanagement.domain.repositories.INhanVienRepository.class.getClassLoader(),
                new Class<?>[]{vn.clinicmanagement.domain.repositories.INhanVienRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getById" -> Optional.of(employee);
                    case "getAssignedRoles" -> List.of(role);
                    case "getAssignedWorkScopes" -> List.of(new vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi(
                            1, "Synthetic facility", 1, "Synthetic department"));
                    default -> null;
                });
        vn.clinicmanagement.domain.system.MaTranPhanQuyen perm = new vn.clinicmanagement.domain.system.MaTranPhanQuyen();
        perm.setMaVaiTro(1);
        perm.setPhanHe("RECEPTION");
        perm.setHanhDong(vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM);
        perm.setDuocPhep(true);
        perm.setPhamViDuLieu(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.KHOA_PHONG);
        vn.clinicmanagement.domain.repositories.IHeThongRepository system = new vn.clinicmanagement.domain.repositories.IHeThongRepository() {
            @Override public List<vn.clinicmanagement.domain.system.MaTranPhanQuyen> getMatrixByRoleId(int roleId) { return List.of(perm); }
            @Override public Optional<String> getSystemParameterValue(String key) { return Optional.empty(); }
        };
        return new PhanQuyenDichVu(
                sessionId -> Optional.of(new vn.clinicmanagement.application.authorization.HoatDongPhienConnection.ActiveSession(
                        sessionId, 1, 1, "DOCTOR", 1, 1, true, true, true)),
                employees, system);
    }

    private static <T extends Component> List<T> descendantsOfType(Container root, Class<T> type) {
        List<T> matches = new ArrayList<>();
        for (Component component : root.getComponents()) {
            if (type.isInstance(component)) {
                matches.add(type.cast(component));
            }
            if (component instanceof Container) {
                matches.addAll(descendantsOfType((Container) component, type));
            }
        }
        return matches;
    }

    private static ITienSuBenhRepository createMockHistoryRepo() {
        return (ITienSuBenhRepository) java.lang.reflect.Proxy.newProxyInstance(
                ITienSuBenhRepository.class.getClassLoader(),
                new Class<?>[]{ITienSuBenhRepository.class},
                (proxy, method, args) -> {
                    if ("getHistoryByPatientAndScope".equals(method.getName())) return List.of();
                    return null;
                });
    }

    static class RecordingAuditPort implements KiemToanWriteConnection {
        @Override public void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry) {}
        @Override public void appendIndependently(HeThongKiemToanNhapLieu entry) {}
        @Override public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry) {}
    }
}
