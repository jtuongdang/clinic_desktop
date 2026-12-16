package vn.clinicmanagement.desktop.modules.system;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("SystemConfigPanel Wiring & Integration Tests (HD-INTEG-04)")
class HeThongCauHinhManHinhKetNoiTest {

    @BeforeEach
    void setUp() {
        NguoiDungPhien.getInstance().clearSession();
    }

    @AfterEach
    void tearDown() {
        NguoiDungPhien.getInstance().clearSession();
    }

    private void waitForWorkers(HeThongCauHinhDesktop panel) throws InterruptedException {
        long deadline = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(3);
        while (panel.getInFlightWorkersCount() > 0 && System.currentTimeMillis() < deadline) {
            Thread.sleep(20);
        }
    }

    @Test
    @DisplayName("Panel initializes cleanly in headless environment with default management items")
    void initializesCleanlyInHeadlessEnvironment() {
        HeThongCauHinhDesktop panel = new HeThongCauHinhDesktop();
        assertNotNull(panel, "Panel instance must not be null");
        assertNotNull(panel.getCategoryList(), "Category list must not be null");
        assertNotNull(panel.getTable(), "Table must not be null");
        assertNotNull(panel.getSearchField(), "Search field must not be null");

        assertEquals(1, panel.getCategoryList().getSelectedIndex(), "Default selected category should be Quản Lý Hệ Thống");
        Set<String> managementItems = new HashSet<>();
        for (int row = 0; row < panel.getTable().getRowCount(); row++) {
            assertTrue(managementItems.add(panel.getTable().getValueAt(row, 0).toString()));
        }
        assertEquals(Set.of("Danh Sách Người Dùng", "Danh Sách Phiếu, Báo Cáo", "Danh Sách Cơ Sở Y Tế Phân Tán",
                "Danh Sách Khoa", "Danh Sách Phòng", "Danh Sách Phòng Lưu Thuốc",
                "Danh Sách Dịch Vụ Kỹ Thuật", "Danh Sách Thuốc", "Danh Sách Thuốc Bán Lẻ",
                "Danh Sách Vật Tư", "Danh Sách Hàng Hóa", "Quy Đổi Đơn Vị Tính"), managementItems);
    }

    @Test
    @DisplayName("Loads system parameters asynchronously from repository into table")
    void loadsSystemParametersFromRepository() throws InterruptedException {
        HeThongCauHinhDesktop.InMemorySystemRepository repo = new HeThongCauHinhDesktop.InMemorySystemRepository();
        HeThongCauHinhDesktop panel = new HeThongCauHinhDesktop(repo);

        // Switch to Cấu Hình Hệ Thống (Index 0)
        panel.getCategoryList().setSelectedIndex(0);
        waitForWorkers(panel);

        DefaultTableModel model = panel.getTableModel();
        assertNotNull(model);
        assertEquals(4, model.getColumnCount(), "Must have 4 columns");
        assertEquals("Mã Tham Số", model.getColumnName(0));
        assertEquals("Tên Tham Số", model.getColumnName(1));
        assertEquals("Giá Trị Cấu Hình", model.getColumnName(2));
        assertEquals("Mô Tả", model.getColumnName(3));

        assertTrue(model.getRowCount() >= 5, "Should have loaded at least 5 default parameters");

        boolean foundClinicName = false;
        for (int r = 0; r < model.getRowCount(); r++) {
            if ("CLINIC_NAME".equals(model.getValueAt(r, 0))) {
                foundClinicName = true;
                break;
            }
        }
        assertTrue(foundClinicName, "CLINIC_NAME parameter must be present");
    }

    @Test
    @DisplayName("Updates and saves system parameter successfully to repository and UI")
    void updatesAndSavesSystemParameter() throws InterruptedException {
        HeThongCauHinhDesktop.InMemorySystemRepository repo = new HeThongCauHinhDesktop.InMemorySystemRepository();
        HeThongCauHinhDesktop panel = new HeThongCauHinhDesktop(repo);

        panel.getCategoryList().setSelectedIndex(0);
        waitForWorkers(panel);

        assertDoesNotThrow(() -> panel.saveParameter("MAX_QUEUE_PER_DAY", "250"));

        assertEquals("250", repo.getSystemParameterValue("MAX_QUEUE_PER_DAY").orElse(""));

        DefaultTableModel model = panel.getTableModel();
        boolean updatedInUi = false;
        for (int r = 0; r < model.getRowCount(); r++) {
            if ("MAX_QUEUE_PER_DAY".equals(model.getValueAt(r, 0))) {
                assertEquals("250", model.getValueAt(r, 2));
                updatedInUi = true;
                break;
            }
        }
        assertTrue(updatedInUi, "Parameter value must be updated in table UI");
    }

    @Test
    @DisplayName("Switches category to permission matrix view with correct columns and roles")
    void switchesCategoryToPermissionMatrix() throws InterruptedException {
        HeThongCauHinhDesktop.InMemorySystemRepository repo = new HeThongCauHinhDesktop.InMemorySystemRepository();
        HeThongCauHinhDesktop panel = new HeThongCauHinhDesktop(repo);

        // Switch to Công Cụ Quản Trị Hệ Thống (Index 2)
        panel.getCategoryList().setSelectedIndex(2);
        waitForWorkers(panel);

        DefaultTableModel model = panel.getTableModel();
        assertNotNull(model);
        assertEquals(4, model.getColumnCount(), "Must have 4 columns");
        assertEquals("Phân Hệ", model.getColumnName(0));
        assertEquals("Hành Động", model.getColumnName(1));
        assertEquals("Phạm Vi Dữ Liệu", model.getColumnName(2));
        assertEquals("Được Phép", model.getColumnName(3));

        assertTrue(model.getRowCount() >= 5, "Permission matrix must contain role permissions");
    }

    @Test
    @DisplayName("Filters table data realtime via search field")
    void filtersDataRealtimeWithSearchField() {
        HeThongCauHinhDesktop.InMemorySystemRepository repo = new HeThongCauHinhDesktop.InMemorySystemRepository();
        HeThongCauHinhDesktop panel = new HeThongCauHinhDesktop(repo);

        panel.getCategoryList().setSelectedIndex(1);
        int unfilteredCount = panel.getTable().getRowCount();

        // Search for "Thuốc"
        panel.getSearchField().setText("Thuốc");
        int filteredCount = panel.getTable().getRowCount();
        assertTrue(filteredCount > 0 && filteredCount < unfilteredCount, "Should filter down to matching items");

        for (int i = 0; i < filteredCount; i++) {
            String value = panel.getTable().getValueAt(i, 0).toString();
            assertTrue(value.contains("Thuốc"), "Filtered row must match keyword: " + value);
        }

        // Clear search
        panel.getSearchField().setText("");
        assertEquals(unfilteredCount, panel.getTable().getRowCount(), "Should restore all management items");
    }

    @Test
    @DisplayName("Switches to login, action, and work session monitoring sub-cards cleanly")
    void switchesToSessionMonitoringSubCards() throws InterruptedException {
        HeThongCauHinhDesktop.InMemorySystemRepository repo = new HeThongCauHinhDesktop.InMemorySystemRepository();
        HeThongCauHinhDesktop panel = new HeThongCauHinhDesktop(repo);

        panel.getCategoryList().setSelectedIndex(3);
        waitForWorkers(panel);
        assertEquals("Mã Hành Động", panel.getTableModel().getColumnName(4));

        panel.getCategoryList().setSelectedIndex(4);
        waitForWorkers(panel);
        assertEquals("Loại Tài Nguyên", panel.getTableModel().getColumnName(5));

        panel.getCategoryList().setSelectedIndex(5);
        waitForWorkers(panel);
        assertEquals("Loại Phiên", panel.getTableModel().getColumnName(0));
    }

    @Test
    @DisplayName("Switches to payroll policy config sub-card with 10 columns matching parameter table layout")
    void switchesToPayrollPolicyConfigSubCard() throws InterruptedException {
        HeThongCauHinhDesktop.InMemorySystemRepository repo = new HeThongCauHinhDesktop.InMemorySystemRepository();
        HeThongCauHinhDesktop panel = new HeThongCauHinhDesktop(repo);

        panel.getCategoryList().setSelectedIndex(6);
        waitForWorkers(panel);
        DefaultTableModel model = panel.getTableModel();
        assertEquals(10, model.getColumnCount());
        assertEquals("Vai Trò", model.getColumnName(0));
        assertEquals("Khoa", model.getColumnName(1));
        assertEquals("Đơn Giá Khám (đ)", model.getColumnName(2));
        assertEquals("BHXH (%)", model.getColumnName(8));
    }
}
