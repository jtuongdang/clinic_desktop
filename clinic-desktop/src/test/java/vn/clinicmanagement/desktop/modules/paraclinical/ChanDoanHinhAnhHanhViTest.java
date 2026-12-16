package vn.clinicmanagement.desktop.modules.paraclinical;

import org.junit.jupiter.api.*;
import vn.clinicmanagement.application.audit.*;
import vn.clinicmanagement.application.auth.*;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.session.*;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import javax.swing.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import static org.junit.jupiter.api.Assertions.*;

class ChanDoanHinhAnhHanhViTest {
    private CanLamSangCompositionRoot.Services services;
    private ChanDoanHinhAnhDesktop panel;
    private PhienVongDoiDichVu lifecycle;
    @BeforeEach void setup() throws Exception {
        var audit = new KiemToanWriteConnection() {
            public void appendInCurrentTransaction(HeThongKiemToanNhapLieu e) {}
            public void appendIndependently(HeThongKiemToanNhapLieu e) {}
            public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu e) {}
            public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu e) {}
        };
        lifecycle = new PhienVongDoiDichVu(NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)), Clock.systemUTC(), audit, Runnable::run);
        lifecycle.startSession(new DaHoanTatDangNhapPhien(90, "qa-cdha", "Nhân viên QA",
                new DaXacThucNguoiDung.RoleChoice(6, "LAB_TECH", "LAB_TECH"),
                new DaXacThucNguoiDung.WorkScopeChoice(1, "QA", 1, "CĐHA QA"), UUID.randomUUID(), Instant.now()));
        services = CanLamSangCompositionRoot.createDefault();
        seed(801, TrangThaiChiDinhDichVu.DA_CHI_DINH);
        seed(802, TrangThaiChiDinhDichVu.DA_CO_KET_QUA);
        seed(803, TrangThaiChiDinhDichVu.DA_HUY);
        edt(() -> panel = new ChanDoanHinhAnhDesktop(services));
        await(() -> panel.getTableModel().getRowCount() == 3);
        select(801);
    }
    @AfterEach void cleanup() { lifecycle.clear(); }
    private void seed(int id, TrangThaiChiDinhDichVu status) {
        var order = new ChiDinhDichVu();
        order.setId(id); order.setMaLuotKham(id); order.setMaDichVu(id); order.setTrangThai(status);
        order.setDanhSachHinhAnhUrl("qa/image-" + id + ".png");
        services.serviceRepository().save(order);
    }
    @Test void pastedSearchFiltersImmediatelyAndEmptyResultsClearActions() throws Exception {
        edt(() -> panel.getTxtSearch().setText("cls-802"));
        edt(() -> {
            assertEquals(1, panel.getTableModel().getRowCount());
            assertEquals("CLS-802", panel.getTableModel().getValueAt(0, 0));
        });
        edt(() -> panel.getTxtSearch().setText("khong-co-phieu"));
        edt(() -> { assertEquals(0, panel.getTableModel().getRowCount()); assertFalse(panel.getBtnEnterResult().isEnabled()); });
    }
    @Test void savingDraftPersistsAndReloadsWithoutReleasingOrDroppingAttachments() throws Exception {
        edt(() -> {
            field("summary", JTextArea.class).setText("Gan kích thước bình thường");
            field("conclusion", JTextField.class).setText("Chưa phát hiện bất thường");
            field("saveDraft", JButton.class).doClick();
        });
        await(() -> !field("busy", Boolean.class) && field("saveDraft", JButton.class).isEnabled()
                && "Gan kích thước bình thường".equals(field("summary", JTextArea.class).getText()));
        var saved = services.serviceRepository().getById(801).orElseThrow();
        assertEquals("Gan kích thước bình thường", saved.getKetQua());
        assertEquals("Chưa phát hiện bất thường", saved.getKetLuan());
        assertNotEquals(TrangThaiChiDinhDichVu.DA_CO_KET_QUA, saved.getTrangThai());
        assertNull(saved.getThoiGianTraKetQua());
        assertEquals("qa/image-801.png", saved.getDanhSachHinhAnhUrl());
        select(802); select(801);
        edt(() -> assertEquals(saved.getKetQua(), field("summary", JTextArea.class).getText()));
    }
    @Test void refreshKeepsSelectionAndUnsavedDescription() throws Exception {
        edt(() -> field("summary", JTextArea.class).setText("Nội dung đang nhập"));
        var reloaded = new java.util.concurrent.CountDownLatch(1);
        edt(() -> {
            panel.getTableModel().addTableModelListener(e -> reloaded.countDown());
            panel.refreshData();
        });
        assertTrue(reloaded.await(4, java.util.concurrent.TimeUnit.SECONDS), "Queue should reload");
        edt(() -> assertEquals("Nội dung đang nhập", field("summary", JTextArea.class).getText()));
    }
    @Test void releasedAndCancelledOrdersDisableSaveAndPrintOnlyReleased() throws Exception {
        select(802);
        edt(() -> { assertFalse(field("saveDraft", JButton.class).isEnabled()); assertTrue(field("printResult", JButton.class).isEnabled()); });
        select(803);
        edt(() -> { assertFalse(field("saveDraft", JButton.class).isEnabled()); assertFalse(field("printResult", JButton.class).isEnabled()); assertFalse(panel.getBtnEnterResult().isEnabled()); });
    }

    @Test void unsavedDescriptionsStayWithTheirOwnOrdersWhenSwitching() throws Exception {
        edt(() -> field("summary", JTextArea.class).setText("Nháp phiếu 801"));
        select(802);
        edt(() -> assertNotEquals("Nháp phiếu 801", field("summary", JTextArea.class).getText()));
        select(801);
        edt(() -> assertEquals("Nháp phiếu 801", field("summary", JTextArea.class).getText()));
    }
    @Test void rejectsConcurrentCancellationWithoutLosingTypedResult() throws Exception {
        services.serviceRepository().getById(801).orElseThrow().setTrangThai(TrangThaiChiDinhDichVu.DA_HUY);
        edt(() -> { field("summary", JTextArea.class).setText("Nội dung cần giữ khi lỗi"); field("saveDraft", JButton.class).doClick(); });
        await(() -> !field("busy", Boolean.class) && field("saveDraft", JButton.class).isEnabled());
        edt(() -> assertEquals("Nội dung cần giữ khi lỗi", field("summary", JTextArea.class).getText()));
        assertNull(services.serviceRepository().getById(801).orElseThrow().getKetQua());
        assertEquals(TrangThaiChiDinhDichVu.DA_HUY, services.serviceRepository().getById(801).orElseThrow().getTrangThai());
    }
    @Test void blankDraftIsRejectedAndOrderStaysPending() throws Exception {
        edt(() -> field("saveDraft", JButton.class).doClick());
        await(() -> !field("busy", Boolean.class) && field("saveDraft", JButton.class).isEnabled());
        assertNull(services.serviceRepository().getById(801).orElseThrow().getThoiGianTraKetQua());
        assertEquals(TrangThaiChiDinhDichVu.DA_CHI_DINH, services.serviceRepository().getById(801).orElseThrow().getTrangThai());
    }
    @Test void releasedImagingResultIsReadableOnlyOnItsOwnVisitAndCannotBeReleasedTwice() throws Exception {
        var auth = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        var command = new vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaCommand(
                801, "Mô tả siêu âm QA", "Kết luận QA", "qa/image-801.png", List.of(), auth, null);
        assertTrue(services.recordResult().handle(command).isSuccess());
        var query = new vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamQuery(801, auth, null);
        var records = services.getServices().handle(query).valueOrThrow();
        assertEquals(1, records.size());
        assertEquals(801, records.get(0).orderId());
        assertEquals("Mô tả siêu âm QA", records.get(0).resultSummary());
        assertEquals("ORDER_ALREADY_COMPLETED", services.recordResult().handle(command).getErrorCode().orElseThrow());
        edt(panel::refreshData);
        await(() -> "Xem Kết Quả".equals(panel.getBtnEnterResult().getText()));
        edt(() -> { assertFalse(field("summary", JTextArea.class).isEditable()); assertFalse(field("saveDraft", JButton.class).isEnabled()); });
    }
    @Test void dateFiltersIncludeBoundariesAndExcludeUnreleasedOrders() throws Exception {
        edt(() -> {
            var today = LocalDate.now();
            var map = new HashMap<>(field("imagingInfo", Map.class));
            map.put(801, info(today.atTime(23, 59), null));
            map.put(802, info(today.minusDays(40).atStartOfDay(), today.atStartOfDay()));
            map.put(803, info(today.minusDays(29).atStartOfDay(), null));
            setField("imagingInfo", map);
            panel.getCboStatusFilter().setSelectedIndex(1);
            panel.getCboStatusFilter().setSelectedIndex(0);
            assertEquals(2, panel.getTableModel().getRowCount());
            field("dateType", JComboBox.class).setSelectedIndex(1);
            assertEquals(1, panel.getTableModel().getRowCount());
            assertEquals("CLS-802", panel.getTableModel().getValueAt(0, 0));
        });
    }
    private static vn.clinicmanagement.infrastructure.persistence.service.DichVuChiDinhDocRepository.ImagingInfo info(LocalDateTime ordered, LocalDateTime released) {
        return new vn.clinicmanagement.infrastructure.persistence.service.DichVuChiDinhDocRepository.ImagingInfo(
                "BN-QA", "F", LocalDate.of(1990,1,1), "Địa chỉ QA", "VP", "Chẩn đoán QA", "CDHA-QA", "BC-QA",
                ordered, null, released, "Khoa QA", "Phòng QA", "KTV QA", java.math.BigDecimal.ONE, "", "");
    }
    private void setField(String name, Object value) {
        try { var f = ChanDoanHinhAnhDesktop.class.getDeclaredField(name); f.setAccessible(true); f.set(panel, value); }
        catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    private void select(int id) throws Exception {
        edt(() -> {
            for (int i = 0; i < panel.getTableModel().getRowCount(); i++)
                if (("CLS-" + id).equals(panel.getTableModel().getValueAt(i, 0))) { panel.getTable().setRowSelectionInterval(i, i); return; }
            fail("Missing test order " + id);
        });
    }
    private <T> T field(String name, Class<T> type) {
        try { var f = ChanDoanHinhAnhDesktop.class.getDeclaredField(name); f.setAccessible(true); return type.cast(f.get(panel)); }
        catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    private static void edt(Runnable r) throws Exception { SwingUtilities.invokeAndWait(r); }
    private static void await(BooleanSupplier condition) throws Exception {
        long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(4);
        while (System.nanoTime() < deadline) {
            var passed = new AtomicReference<Boolean>(); edt(() -> passed.set(condition.getAsBoolean()));
            if (passed.get()) return; Thread.sleep(25);
        }
        fail("Timed out waiting for CĐHA background operation");
    }
}
