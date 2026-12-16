package vn.clinicmanagement.desktop.modules.pharmacy;

import vn.clinicmanagement.desktop.modules.pharmacy.components.NhaThuocDanhMucCayDesktop.CategoryFilter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import javax.swing.JMenuItem;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import vn.clinicmanagement.desktop.modules.pharmacy.components.NhaThuocTaoPhieuMenu;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

@DisplayName("PharmacyDispensePanel Main Wiring Test (HD-INTEG-02)")
class NhaThuocDispenseKetNoiTest {

    @Test
    void createTicketMenuOnlyOffersReceiptAndRetailForOneWarehouse() {
        var selected = new ArrayList<String>();
        var menu = new NhaThuocTaoPhieuMenu(selected::add);
        Arrays.stream(menu.getComponents())
                .filter(JMenuItem.class::isInstance)
                .map(JMenuItem.class::cast)
                .forEach(JMenuItem::doClick);
        assertEquals(List.of("Nhập Thuốc Từ Nhà Cung Cấp", "Xuất Thuốc Cho Khách Hàng"), selected);
    }

    @Test
    @DisplayName("PharmacyDispensePanel initializes cleanly with default and injected services")
    void dispensePanelInitializesCleanly() {
        NhaThuocDispenseDesktop defaultPanel = new NhaThuocDispenseDesktop();
        assertNotNull(defaultPanel, "Default PharmacyDispensePanel must not be null");
        assertNotNull(defaultPanel.getServices(), "Services must be initialized via fallback");
        assertNotNull(defaultPanel.getSubToolbar(), "SubToolbar must not be null");
        assertNotNull(defaultPanel.getTreePanel(), "TreePanel must not be null");
        assertNotNull(defaultPanel.getTablePanel(), "TablePanel must not be null");

        NhaThuocCompositionRoot.Services customServices = NhaThuocCompositionRoot.createDefault();
        NhaThuocDispenseDesktop customPanel = new NhaThuocDispenseDesktop(customServices);
        assertSame(customServices, customPanel.getServices(), "Services must match injected instance");

        assertDoesNotThrow(customPanel::onShow);
        assertDoesNotThrow(customPanel::refreshData);
    }

    @Test
    @DisplayName("Category selection in TreePanel propagates filter to TablePanel")
    void categorySelectionPropagatesFilter() {
        NhaThuocDispenseDesktop panel = new NhaThuocDispenseDesktop();

        // Select Import row (index 1)
        panel.getTreePanel().selectRow(1);
        assertEquals(CategoryFilter.NHAP_KHO, panel.getTablePanel().getCurrentFilter().ticketType(),
                "TablePanel filter should update to NHAP_KHO");

        // Select Prescription row (index 3)
        panel.getTreePanel().selectRow(3);
        assertEquals(CategoryFilter.XUAT_BENH_NHAN, panel.getTablePanel().getCurrentFilter().ticketType(),
                "TablePanel filter should update to DON_THUOC");

        // Select All row (index 0)
        panel.getTreePanel().selectRow(0);
        assertEquals(CategoryFilter.ALL, panel.getTablePanel().getCurrentFilter().ticketType(),
                "TablePanel filter should update to ALL");
    }

    @Test
    @DisplayName("SubToolbar search filters ticket table and buttons trigger actions")
    void subToolbarSearchAndButtonsTriggerActions() {
        NhaThuocDispenseDesktop panel = new NhaThuocDispenseDesktop();
        var subToolbar = panel.getSubToolbar();
        var tablePanel = panel.getTablePanel();

        // Nhập mã phiếu vào thanh công cụ phụ rồi kích hoạt tìm kiếm bằng bộ lắng nghe thao tác.
        subToolbar.getTxtTicketCode().setText("PNK0001");
        assertDoesNotThrow(() -> subToolbar.getBtnSearch().doClick());
        assertEquals("PNK0001", tablePanel.getTxtSearch().getText());

        // Nhấn nút Danh sách -> đặt lại bộ lọc tìm kiếm.
        assertDoesNotThrow(() -> subToolbar.getBtnList().doClick());
        assertEquals("", tablePanel.getTxtSearch().getText());

        // Nhấn nút Báo cáo -> tải lại dữ liệu mà không phát sinh ngoại lệ.
        assertDoesNotThrow(() -> subToolbar.getBtnReport().doClick());

        // Chọn mốc thời gian nhanh trong menu Tìm Kiếm ▾ -> cập nhật Từ ngày / Đến ngày và tìm kiếm.
        assertNotNull(subToolbar.getCboSearchMode());
        assertNotNull(subToolbar.getSearchPresetMenu());
        var today = java.time.LocalDate.now();
        var fmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
        subToolbar.applyDatePreset("7 Ngày Gần Đây");
        assertEquals("00:00 " + today.minusDays(6).format(fmt), subToolbar.getTxtFromDate().getText());
        assertEquals("23:59 " + today.format(fmt), subToolbar.getTxtToDate().getText());
    }
}
