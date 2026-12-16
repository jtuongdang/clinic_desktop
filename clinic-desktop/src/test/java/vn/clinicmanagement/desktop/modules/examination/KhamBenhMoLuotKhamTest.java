package vn.clinicmanagement.desktop.modules.examination;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.auth.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.DaXacThucNguoiDung;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.examination.KhamBenhHangDoiMatHang;
import vn.clinicmanagement.application.examination.KhamBenhHangDoiMatHang.ThongTinXacThuc;
import vn.clinicmanagement.application.reception.PhieuDangKyKhamDuLieu;
import vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamQuery;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhDesktop.MucLuotKham;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

class KhamBenhMoLuotKhamTest {

    @AfterEach
    void clearSession() {
        NguoiDungPhien.getInstance().clearSession();
    }

    @Test
    void opensExactVisitAndShowsConfirmedFeeWithoutFallingBackToAnotherVisit() throws Exception {
        var date = LocalDate.of(2026, 12, 12);
        var clock = Clock.systemUTC();
        var lifecycle = new PhienVongDoiDichVu(NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)), clock,
                new KiemToanWriteConnection() {
                    @Override public void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry) {}
                    @Override public void appendIndependently(HeThongKiemToanNhapLieu entry) {}
                    @Override public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry) {}
                    @Override public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry) {}
                }, Runnable::run);
        lifecycle.startSession(new DaHoanTatDangNhapPhien(51, "qa", "Bác sĩ QA",
                new DaXacThucNguoiDung.RoleChoice(3, "DOCTOR", "Bác sĩ"),
                new DaXacThucNguoiDung.WorkScopeChoice(9, "Cơ sở QA", 14, "Khoa QA"),
                UUID.randomUUID(), clock.instant()));
        var actor = KhamBenhPhienNguCanh.current();

        var services = KhamBenhCompositionRoot.createDefault();
        ((KhamBenhCompositionRoot.InMemoryExamQueuePort) services.examQueue()).setQueueItems(List.of(
                visit(41, date), visit(42, date)));
        AtomicReference<GetPhieuDangKyKhamQuery> seen = new AtomicReference<>();
        var panel = onEdt(() -> new KhamBenhDesktop(services, query -> {
            assertFalse(SwingUtilities.isEventDispatchThread());
            seen.set(query);
            if (query.visitId() != 42) return KetQua.failure("DENIED", "Ngoài phạm vi công khám.");
            return KetQua.success(new PhieuDangKyKhamDuLieu(42, "QA-101", "Cơ sở QA",
                    "", "", "Bệnh nhân QA", null, "", "", "Phòng QA", date.atTime(8, 30),
                    null, "", List.of(new PhieuDangKyKhamDuLieu.DongDichVu(
                            "Khám nội QA", BigDecimal.valueOf(2), BigDecimal.valueOf(124500)))));
        }));
        JTable prices = onEdt(() -> (JTable) find(panel, "examination.consultation.price"));
        JLabel status = onEdt(() -> (JLabel) find(panel, "examination.consultation.status"));
        JTextField verificationState = onEdt(() -> (JTextField) find(panel, "examination.verification.status"));
        JTextField verificationCccd = onEdt(() -> (JTextField) find(panel, "examination.verification.cccd"));
        JTextArea verificationNote = onEdt(() -> (JTextArea) find(panel, "examination.verification.note"));
        SwingUtilities.invokeAndWait(() -> panel.openVisit(42, date, MucLuotKham.CONG_KHAM));
        awaitEdt(() -> prices.getRowCount() == 1);
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(42, panel.getTreatmentResolutionTabPanel().getCurrentVisitId());
            assertEquals("Khám nội QA", prices.getValueAt(0, 0));
            assertEquals("2", prices.getValueAt(0, 1));
            assertEquals("124,500", prices.getValueAt(0, 2));
            assertEquals("249,000", prices.getValueAt(0, 3));
            assertFalse(prices.isCellEditable(0, 2));
            assertTrue(status.getText().contains("249,000"));
            assertEquals(42, seen.get().visitId());
            assertEquals(actor, seen.get().authorizationContext());
            assertEquals(HanhDongQuyen.XEM, seen.get().action());
            assertEquals("Đã đối chiếu CCCD / VNeID", verificationState.getText());
            assertEquals("QA-CCCD", verificationCccd.getText());
            assertEquals("Đã đối chiếu lượt 42", verificationNote.getText());
            assertFalse(verificationState.isEditable());
            assertFalse(verificationNote.isEditable());
            panel.openVisit(41, date, MucLuotKham.CONG_KHAM);
            assertEquals(0, prices.getRowCount());
        });

        awaitEdt(() -> status.getText().contains("Ngoài phạm vi"));
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(41, seen.get().visitId());
            assertEquals(0, prices.getRowCount());
            assertEquals("Chưa xác thực", verificationState.getText());
            assertTrue(verificationNote.getText().isEmpty());
            panel.openVisit(42, date, MucLuotKham.XU_TRI);
        });
        awaitEdt(() -> panel.getClinicalTabs().getSelectedComponent() == panel.getTreatmentResolutionTabPanel());
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(42, panel.getTreatmentResolutionTabPanel().getCurrentVisitId());
            panel.openVisit(41, date, MucLuotKham.THUOC);
        });
        awaitEdt(() -> {
            var tabs = panel.getClinicalTabs();
            return tabs.getTitleAt(tabs.getSelectedIndex()).startsWith("Thuốc(");
        });
        SwingUtilities.invokeAndWait(() -> panel.openVisit(41, date, MucLuotKham.KHAM_LAM_SANG));
        awaitEdt(() -> {
            var tabs = panel.getClinicalTabs();
            return panel.getTreatmentResolutionTabPanel().getCurrentVisitId() == 41
                    && "Khám Bệnh".equals(tabs.getTitleAt(tabs.getSelectedIndex()));
        });
        ((KhamBenhCompositionRoot.InMemoryExamQueuePort) services.examQueue()).setHistory(101, List.of(
                new vn.clinicmanagement.application.examination.KhamBenhLichSuMatHang(41, "DANG_KHAM",
                        date.atTime(9, 0), null, "Khám bệnh", "THU_PHI", "Khoa QA", "Phòng QA", ""),
                new vn.clinicmanagement.application.examination.KhamBenhLichSuMatHang(42, "HOAN_THANH",
                        date.minusDays(1).atTime(8, 0), date.minusDays(1).atTime(9, 0),
                        "Khám bệnh", "THU_PHI", "Khoa QA", "Phòng QA", "")));
        SwingUtilities.invokeAndWait(panel::refreshData);
        JTable history = onEdt(() -> (JTable) find(panel, "examination.history"));
        awaitEdt(() -> history.getRowCount() == 2);
        SwingUtilities.invokeAndWait(() -> {
            panel.getClinicalTabs().setSelectedIndex(0);
            history.setRowSelectionInterval(1, 1);
        });
        JLabel historyStatus = onEdt(() -> (JLabel) find(panel, "examination.history.status"));
        awaitEdt(() -> panel.getTreatmentResolutionTabPanel().getCurrentVisitId() == 42
                && historyStatus.getText().contains("Đang xem lượt cũ"));
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(42, getField(panel.getLabOrderTabPanel(), "currentVisitId"));
            assertEquals(42, getField(panel.getPrescriptionTabPanel(), "currentVisitId"));
            assertEquals(42, getField(panel.getSuppliesTabPanel(), "currentVisitId"));
            JButton back = (JButton) find(panel, "examination.history.return");
            assertTrue(back.isVisible());
            back.doClick(0);
            assertEquals(41, panel.getTreatmentResolutionTabPanel().getCurrentVisitId());
            assertFalse(back.isVisible());
        });
        JButton createImaging = onEdt(() -> (JButton) find(panel, "examination.imaging.create"));
        awaitEdt(createImaging::isEnabled);
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(41, panel.getTreatmentResolutionTabPanel().getCurrentVisitId());
            var tabs = panel.getClinicalTabs();
            int imagingIndex = tabs.indexOfTab("CĐHA(0)");
            assertTrue(tabs.isEnabledAt(imagingIndex));
            tabs.setSelectedIndex(imagingIndex);
            createImaging.doClick(0);
            assertTrue(panel.getServiceOrderPanel().isVisible());
            JButton back = findButton(panel.getServiceOrderPanel(), "Quay lại");
            assertNotNull(back);
            back.doClick(0);
            assertFalse(panel.getServiceOrderPanel().isVisible());
            assertEquals(imagingIndex, tabs.getSelectedIndex());
            panel.openVisit(99, date, MucLuotKham.THUOC);
        });
        awaitEdt(() -> panel.getTabPatientsTextForTest().contains("(2)"));
        SwingUtilities.invokeAndWait(() -> {
            assertFalse(panel.getClinicalTabs().isVisible());
            assertEquals(0, panel.getTreatmentResolutionTabPanel().getCurrentVisitId());
            assertTrue(verificationCccd.getText().isEmpty());
            assertTrue(verificationState.getText().isEmpty());
            panel.onHide();
        });
    }

    private static Object getField(Object instance, String name) {
        try {
            var field = instance.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(instance);
        } catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }

    private static KhamBenhHangDoiMatHang visit(int id, LocalDate date) {
        return new KhamBenhHangDoiMatHang(101, "QA-101", "Bệnh nhân QA", "M", LocalDate.of(1990, 1, 1),
                "", "", "", "", "", "", id, Integer.toString(id), "CHO_KHAM", "Khám bệnh",
                "THU_PHI", "Khoa QA", "Phòng QA", "Bác sĩ QA", date.atTime(8, 0), null, "", "", 0,
                new ThongTinXacThuc("QA-CCCD", date.minusYears(1), "Nơi cấp QA", "QA-BHYT",
                        id == 42 ? "Đã đối chiếu CCCD / VNeID" : "", id == 42 ? "Đã đối chiếu lượt 42" : ""));
    }

    private static void awaitEdt(BooleanSupplier ready) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (System.nanoTime() < deadline) {
            if (onEdt(ready::getAsBoolean)) return;
            Thread.sleep(15);
        }
        assertTrue(onEdt(ready::getAsBoolean), "Màn Khám Bệnh chưa cập nhật sau khi tải nền");
    }

    private static <T> T onEdt(Callable<T> operation) throws Exception {
        FutureTask<T> task = new FutureTask<>(operation);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }

    private static JButton findButton(Container root, String text) {
        for (Component child : root.getComponents()) {
            if (child instanceof JButton button && text.equals(button.getText())) return button;
            if (child instanceof Container container) {
                JButton found = findButton(container, text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static Component find(Container root, String name) {
        for (Component child : root.getComponents()) {
            if (name.equals(child.getName())) return child;
            if (child instanceof Container container) {
                Component found = find(container, name);
                if (found != null) return found;
            }
        }
        return null;
    }
}
