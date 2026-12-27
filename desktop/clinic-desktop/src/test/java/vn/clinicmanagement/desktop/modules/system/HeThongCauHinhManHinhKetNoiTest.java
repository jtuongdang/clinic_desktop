package vn.clinicmanagement.desktop.modules.system;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;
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
@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class HeThongCauHinhManHinhKetNoiTest {

    @BeforeEach
    void setUp() {
        NguoiDungPhien.getInstance().clearSession();
        ThongTinCoSoIn.setOverrideForTests(new ThongTinCoSoIn.FacilityInfo(
                "Sở Y Tế Test", "Phòng Khám Test", "Địa chỉ Test", "0123456789", ""));
    }

    @AfterEach
    void tearDown() {
        ThongTinCoSoIn.setOverrideForTests(null);
        NguoiDungPhien.getInstance().clearSession();
    }

    private void waitForWorkers(QuanLyHeThongManHinh panel) throws InterruptedException {
        long hanChot = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(3);
        while (panel.getInFlightWorkersCount() > 0 && System.currentTimeMillis() < hanChot) {
            Thread.sleep(20);
        }
    }

    @Test
    @DisplayName("Panel initializes cleanly in headless environment with default management items")
    void initializesCleanlyInHeadlessEnvironment() {
        QuanLyHeThongManHinh bangDieuKhien = new QuanLyHeThongManHinh();
        assertNotNull(bangDieuKhien, "Panel instance must not be null");
        assertNotNull(bangDieuKhien.getCategoryList(), "Category list must not be null");
        assertNotNull(bangDieuKhien.getTable(), "Table must not be null");
        assertNotNull(bangDieuKhien.getSearchField(), "Search field must not be null");

        assertEquals(1, bangDieuKhien.getCategoryList().getSelectedIndex(), "Default selected category should be Quản Lý Hệ Thống");
        Set<String> cacMucQuanLy = new HashSet<>();
        for (int dong = 0; dong < bangDieuKhien.getTable().getRowCount(); dong++) {
            assertTrue(cacMucQuanLy.add(bangDieuKhien.getTable().getValueAt(dong, 0).toString()));
        }
        assertEquals(Set.of("Danh Sách Người Dùng", "Danh Sách Phiếu, Báo Cáo", "Danh Sách Cơ Sở Y Tế Phân Tán",
                "Danh Sách Khoa", "Danh Sách Phòng", "Danh Sách Phòng Lưu Thuốc",
                "Danh Sách Dịch Vụ Kỹ Thuật", "Danh Sách Thuốc", "Danh Sách Thuốc Bán Lẻ",
                "Danh Sách Vật Tư", "Danh Sách Hàng Hóa", "Quy Đổi Đơn Vị Tính"), cacMucQuanLy);
    }

    @Test
    @DisplayName("Loads system parameters asynchronously from repository into table")
    void loadsSystemParametersFromRepository() throws InterruptedException {
        QuanLyHeThongManHinh.InMemorySystemRepository khoLuuTru = new QuanLyHeThongManHinh.InMemorySystemRepository();
        QuanLyHeThongManHinh bangDieuKhien = new QuanLyHeThongManHinh(khoLuuTru);

        // Switch to Cấu Hình Hệ Thống (Index 0)
        bangDieuKhien.getCategoryList().setSelectedIndex(0);
        waitForWorkers(bangDieuKhien);

        DefaultTableModel moHinh = bangDieuKhien.getTableModel();
        assertNotNull(moHinh);
        assertEquals(4, moHinh.getColumnCount(), "Must have 4 columns");
        assertEquals("Mã Tham Số", moHinh.getColumnName(0));
        assertEquals("Tên Tham Số", moHinh.getColumnName(1));
        assertEquals("Giá Trị Cấu Hình", moHinh.getColumnName(2));
        assertEquals("Mô Tả", moHinh.getColumnName(3));

        assertTrue(moHinh.getRowCount() >= 5, "Should have loaded at least 5 default parameters");

        boolean tenTimThayPhongKham = false;
        for (int r = 0; r < moHinh.getRowCount(); r++) {
            if ("CLINIC_NAME".equals(moHinh.getValueAt(r, 0))) {
                tenTimThayPhongKham = true;
                break;
            }
        }
        assertTrue(tenTimThayPhongKham, "CLINIC_NAME parameter must be present");
    }

    @Test
    @DisplayName("Updates and saves system parameter successfully to repository and UI")
    void updatesAndSavesSystemParameter() throws InterruptedException {
        QuanLyHeThongManHinh.InMemorySystemRepository khoLuuTru = new QuanLyHeThongManHinh.InMemorySystemRepository();
        QuanLyHeThongManHinh bangDieuKhien = new QuanLyHeThongManHinh(khoLuuTru);

        bangDieuKhien.getCategoryList().setSelectedIndex(0);
        waitForWorkers(bangDieuKhien);

        assertDoesNotThrow(() -> bangDieuKhien.saveHeThongThamSoDangChon("MAX_QUEUE_PER_DAY", "250"));

        assertEquals("250", khoLuuTru.getGiaTriThamSoHeThong("MAX_QUEUE_PER_DAY").orElse(""));

        DefaultTableModel moHinh = bangDieuKhien.getTableModel();
        boolean updatedInUi = false;
        for (int r = 0; r < moHinh.getRowCount(); r++) {
            if ("MAX_QUEUE_PER_DAY".equals(moHinh.getValueAt(r, 0))) {
                assertEquals("250", moHinh.getValueAt(r, 2));
                updatedInUi = true;
                break;
            }
        }
        assertTrue(updatedInUi, "Parameter value must be updated in table UI");
    }

    @Test
    @DisplayName("Switches category to permission matrix view with correct columns and roles")
    void switchesCategoryToPermissionMatrix() throws InterruptedException {
        QuanLyHeThongManHinh.InMemorySystemRepository khoLuuTru = new QuanLyHeThongManHinh.InMemorySystemRepository();
        QuanLyHeThongManHinh bangDieuKhien = new QuanLyHeThongManHinh(khoLuuTru);

        // Switch to Công Cụ Quản Trị Hệ Thống (Index 2)
        bangDieuKhien.getCategoryList().setSelectedIndex(2);
        waitForWorkers(bangDieuKhien);

        DefaultTableModel moHinh = bangDieuKhien.getTableModel();
        assertNotNull(moHinh);
        assertEquals(4, moHinh.getColumnCount(), "Must have 4 columns");
        assertEquals("Phân Hệ", moHinh.getColumnName(0));
        assertEquals("Hành Động", moHinh.getColumnName(1));
        assertEquals("Phạm Vi Dữ Liệu", moHinh.getColumnName(2));
        assertEquals("Được Phép", moHinh.getColumnName(3));

        assertTrue(moHinh.getRowCount() >= 5, "Permission matrix must contain role permissions");
    }

    @Test
    @DisplayName("Filters table data realtime via search field")
    void filtersDataRealtimeWithSearchField() {
        QuanLyHeThongManHinh.InMemorySystemRepository khoLuuTru = new QuanLyHeThongManHinh.InMemorySystemRepository();
        QuanLyHeThongManHinh bangDieuKhien = new QuanLyHeThongManHinh(khoLuuTru);

        bangDieuKhien.getCategoryList().setSelectedIndex(1);
        int soDongChuaLoc = bangDieuKhien.getTable().getRowCount();

        // Search for "Thuốc"
        bangDieuKhien.getSearchField().setText("Thuốc");
        int soDongDaLoc = bangDieuKhien.getTable().getRowCount();
        assertTrue(soDongDaLoc > 0 && soDongDaLoc < soDongChuaLoc, "Should filter down to matching items");

        for (int i = 0; i < soDongDaLoc; i++) {
            String giaTri = bangDieuKhien.getTable().getValueAt(i, 0).toString();
            assertTrue(giaTri.contains("Thuốc"), "Filtered row must match keyword: " + giaTri);
        }

        // Clear search
        bangDieuKhien.getSearchField().setText("");
        assertEquals(soDongChuaLoc, bangDieuKhien.getTable().getRowCount(), "Should restore all management items");
    }

    @Test
    @DisplayName("Switches to login, action, and work session monitoring sub-cards cleanly")
    void switchesToSessionMonitoringSubCards() throws InterruptedException {
        QuanLyHeThongManHinh.InMemorySystemRepository khoLuuTru = new QuanLyHeThongManHinh.InMemorySystemRepository();
        QuanLyHeThongManHinh bangDieuKhien = new QuanLyHeThongManHinh(khoLuuTru);

        bangDieuKhien.getCategoryList().setSelectedIndex(3);
        waitForWorkers(bangDieuKhien);
        assertEquals("Mã Hành Động", bangDieuKhien.getTableModel().getColumnName(4));

        bangDieuKhien.getCategoryList().setSelectedIndex(4);
        waitForWorkers(bangDieuKhien);
        assertEquals("Loại Tài Nguyên", bangDieuKhien.getTableModel().getColumnName(5));

        bangDieuKhien.getCategoryList().setSelectedIndex(5);
        waitForWorkers(bangDieuKhien);
        assertEquals("Loại Phiên", bangDieuKhien.getTableModel().getColumnName(0));
    }

    @Test
    @DisplayName("Switches to payroll policy config sub-card with 10 columns matching parameter table layout")
    void switchesToPayrollPolicyConfigSubCard() throws InterruptedException {
        QuanLyHeThongManHinh.InMemorySystemRepository khoLuuTru = new QuanLyHeThongManHinh.InMemorySystemRepository();
        QuanLyHeThongManHinh bangDieuKhien = new QuanLyHeThongManHinh(khoLuuTru);

        bangDieuKhien.getCategoryList().setSelectedIndex(6);
        waitForWorkers(bangDieuKhien);
        DefaultTableModel moHinh = bangDieuKhien.getTableModel();
        assertEquals(10, moHinh.getColumnCount());
        assertEquals("Vai Trò", moHinh.getColumnName(0));
        assertEquals("Khoa", moHinh.getColumnName(1));
        assertEquals("Đơn Giá Khám (đ)", moHinh.getColumnName(2));
        assertEquals("BHXH (%)", moHinh.getColumnName(8));
    }
}
