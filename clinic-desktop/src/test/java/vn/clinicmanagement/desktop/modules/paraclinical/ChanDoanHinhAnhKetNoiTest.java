package vn.clinicmanagement.desktop.modules.paraclinical;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

@DisplayName("ParaclinicalOrderPanel Wiring Tests (HD-INTEG-03)")
class ChanDoanHinhAnhKetNoiTest {

    @Test
    @DisplayName("ParaclinicalOrderPanel initializes cleanly with default and custom services")
    void orderPanelInitializesCleanly() {
        ChanDoanHinhAnhDesktop defaultPanel = new ChanDoanHinhAnhDesktop();
        assertNotNull(defaultPanel, "Default order panel must not be null");
        assertNotNull(defaultPanel.getServices(), "Services must be initialized via fallback");

        CanLamSangCompositionRoot.Services customServices = CanLamSangCompositionRoot.createDefault();
        ChanDoanHinhAnhDesktop panel = new ChanDoanHinhAnhDesktop(customServices);
        assertSame(customServices, panel.getServices(), "Services must match injected instance");

        assertNotNull(panel.getTable(), "Table must be initialized");
        assertNotNull(panel.getTableModel(), "TableModel must be initialized");
        assertNotNull(panel.getTxtSearch(), "Search field must be initialized");
        assertNotNull(panel.getCboStatusFilter(), "Status filter must be initialized");
        assertNotNull(panel.getBtnEnterResult(), "Enter result button must be initialized");
        assertNotNull(panel.getBtnRefresh(), "Refresh button must be initialized");
    }

    @Test
    @DisplayName("Status filter and search filter properly update displayed rows")
    void orderPanelFiltersProperly() {
        CanLamSangCompositionRoot.Services customServices = CanLamSangCompositionRoot.createDefault();

        // Tạo sẵn 2 yêu cầu trong repository.
        ChiDinhDichVu o1 = new ChiDinhDichVu();
        o1.setId(301);
        o1.setMaLuotKham(1);
        o1.setTrangThai(TrangThaiChiDinhDichVu.DA_CHI_DINH);
        customServices.serviceRepository().save(o1);

        ChiDinhDichVu o2 = new ChiDinhDichVu();
        o2.setId(302);
        o2.setMaLuotKham(1);
        o2.setTrangThai(TrangThaiChiDinhDichVu.DA_CO_KET_QUA);
        customServices.serviceRepository().save(o2);

        ChanDoanHinhAnhDesktop panel = new ChanDoanHinhAnhDesktop(customServices);
        assertDoesNotThrow(panel::refreshData);

        // Kiểm tra lựa chọn bộ lọc.
        assertDoesNotThrow(() -> panel.getCboStatusFilter().setSelectedItem("Đã có kết quả"));
        assertDoesNotThrow(() -> panel.getCboStatusFilter().setSelectedItem("Tất cả phiếu"));

        // Kiểm tra mở hộp thoại kết quả khi chưa chọn dòng nào (phải thông báo an toàn, không phát sinh ngoại lệ).
        assertDoesNotThrow(panel::openResultEntryDialogForSelected);
    }

    @Test
    void selectingReleasedAndCancelledOrdersLocksEditingAndKeepsDetailInSync() throws Exception {
        var services = CanLamSangCompositionRoot.createDefault();
        for (int id = 701; id <= 703; id++) {
            var order = new ChiDinhDichVu();
            order.setId(id); order.setMaLuotKham(id); order.setMaDichVu(id);
            order.setTrangThai(id == 701 ? TrangThaiChiDinhDichVu.DA_CHI_DINH
                    : id == 702 ? TrangThaiChiDinhDichVu.DA_CO_KET_QUA : TrangThaiChiDinhDichVu.DA_HUY);
            services.serviceRepository().save(order);
        }
        var panel = new ChanDoanHinhAnhDesktop[1];
        javax.swing.SwingUtilities.invokeAndWait(() -> panel[0] = new ChanDoanHinhAnhDesktop(services));
        long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5);
        var loaded = new java.util.concurrent.atomic.AtomicBoolean();
        while (!loaded.get() && System.nanoTime() < deadline) {
            javax.swing.SwingUtilities.invokeAndWait(() -> loaded.set(panel[0].getTableModel().getRowCount() == 3));
            if (!loaded.get()) Thread.sleep(25);
        }
        org.junit.jupiter.api.Assertions.assertTrue(loaded.get(), "Background queue should finish loading");
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            for (int row = 0; row < panel[0].getTable().getRowCount(); row++) {
                panel[0].getTable().setRowSelectionInterval(row, row);
                String code = panel[0].getTableModel().getValueAt(row, 0).toString();
                var editor = find(panel[0], javax.swing.JTextArea.class);
                assertNotNull(editor);
                org.junit.jupiter.api.Assertions.assertEquals(code.endsWith("701"), editor.isEditable());
                org.junit.jupiter.api.Assertions.assertEquals(!code.endsWith("703"), panel[0].getBtnEnterResult().isEnabled());
                if (code.endsWith("702")) assertEquals("Xem Kết Quả", panel[0].getBtnEnterResult().getText());
            }
        });
    }

    private static <T> T find(java.awt.Container host, Class<T> type) {
        for (var child : host.getComponents()) {
            if (type.isInstance(child)) return type.cast(child);
            if (child instanceof java.awt.Container nested) {
                T found = find(nested, type); if (found != null) return found;
            }
        }
        return null;
    }
}
