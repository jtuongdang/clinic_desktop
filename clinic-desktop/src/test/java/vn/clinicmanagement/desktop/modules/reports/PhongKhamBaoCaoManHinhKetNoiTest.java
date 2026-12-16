package vn.clinicmanagement.desktop.modules.reports;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.reports.get.GetKhoBaoCaoHandler;
import vn.clinicmanagement.application.reports.get.GetDoanhThuBaoCaoHandler;
import vn.clinicmanagement.application.reports.get.GetLuotKhamThongKeHandler;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;

import javax.swing.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ClinicReportPanel Wiring Tests")
class PhongKhamBaoCaoManHinhKetNoiTest {
    @org.junit.jupiter.api.BeforeEach void login(){vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu.login("ADMIN");}
    @org.junit.jupiter.api.AfterEach void logout(){vn.clinicmanagement.desktop.core.session.NguoiDungPhien.getInstance().clearSession();}

    @Test
    @DisplayName("ReportCompositionRoot builds services cleanly")
    void reportCompositionRootAssemblesCleanly() {
        BaoCaoCompositionRoot.Services services = BaoCaoCompositionRoot.createDefault();
        assertNotNull(services);
        assertNotNull(services.getVisitStatisticsHandler());
        assertNotNull(services.getRevenueReportHandler());
        assertNotNull(services.getInventoryReportHandler());
    }

    @Test
    @DisplayName("Zero occurrences of static hardcoded string 1,240 in ClinicReportPanel")
    void verifyZeroHardcodedSampleData() {
        PhongKhamBaoCaoDesktop panel = new PhongKhamBaoCaoDesktop();
        assertEquals(0, panel.getTableModel().getRowCount());

        for (int r = 0; r < panel.getTableModel().getRowCount(); r++) {
            for (int c = 0; c < panel.getTableModel().getColumnCount(); c++) {
                Object val = panel.getTableModel().getValueAt(r, c);
                if (val != null) {
                    assertFalse(val.toString().contains("1,240"), "Should not contain hardcoded sample data 1,240");
                }
            }
        }
    }

    @Test
    @DisplayName("ClinicReportPanel loads visit statistics dynamically into table")
    void panelLoadsVisitStatisticsDynamically() throws Exception {
        LuotKham lk = new LuotKham();
        lk.setId(1);
        lk.setMaBenhNhan(101);
        lk.setMaCoSo(1);
        lk.setMaKhoa(1);
        lk.setNgayKham(LocalDate.of(2026, 10, 15));
        lk.setThoiGianTiepNhan(LocalDateTime.of(2026, 10, 15, 9, 0));
        lk.setTrangThai(TrangThaiLuotKham.HOAN_THANH);

        GetLuotKhamThongKeHandler visitHandler = new GetLuotKhamThongKeHandler((f, t, fa, d) -> List.of(lk));
        GetDoanhThuBaoCaoHandler revenueHandler = new GetDoanhThuBaoCaoHandler((f, t, fa, d) -> List.of());
        GetKhoBaoCaoHandler inventoryHandler = new GetKhoBaoCaoHandler(new vn.clinicmanagement.application.reports.IKhoBaoCaoDuLieuNguon() {
            @Override public List<vn.clinicmanagement.domain.inventory.TonKho> getBatches(Integer warehouseId) { return List.of(); }
            @Override public vn.clinicmanagement.domain.inventory.MatHang getItemById(int itemId) { return null; }
            @Override public List<vn.clinicmanagement.domain.inventory.MatHang> getAllItems() { return List.of(); }
        });

        BaoCaoCompositionRoot.Services services = BaoCaoCompositionRoot.create(visitHandler, revenueHandler, inventoryHandler);

        PhongKhamBaoCaoDesktop[] panelHolder = new PhongKhamBaoCaoDesktop[1];
        SwingUtilities.invokeAndWait(() -> {
            panelHolder[0] = new PhongKhamBaoCaoDesktop(services);
            panelHolder[0].getCboReportType().setSelectedIndex(0);
            panelHolder[0].getTxtFromDate().setText("01/10/2026");
            panelHolder[0].getTxtToDate().setText("30/10/2026");
        });

        CountDownLatch latch = new CountDownLatch(1);
        SwingUtilities.invokeLater(() -> {
            panelHolder[0].executeReportQuery();
            Timer timer = new Timer(300, e -> latch.countDown());
            timer.setRepeats(false);
            timer.start();
        });

        assertTrue(latch.await(3, TimeUnit.SECONDS));
        assertTrue(panelHolder[0].getTableModel().getRowCount() >= 1);
        assertEquals("1", panelHolder[0].getTableModel().getValueAt(0, 0));
        assertEquals("Lượt", panelHolder[0].getTableModel().getValueAt(0, 2));
    }

    @Test
    @DisplayName("ClinicReportPanel loads revenue statistics dynamically into table")
    void panelLoadsRevenueStatisticsDynamically() throws Exception {
        HoaDon hd = new HoaDon();
        hd.setId(1);
        hd.setMaLuotKham(1);
        hd.setMaCoSo(1);
        hd.setTongTien(new BigDecimal("5000000"));
        hd.setSoTienBaoHiemChiTra(BigDecimal.ZERO);
        hd.setSoTienBenhNhanChiTra(new BigDecimal("5000000"));
        hd.setDaThanhToan(new BigDecimal("5000000"));
        hd.setTrangThai(TrangThaiHoaDon.DA_THANH_TOAN);
        hd.setNgayLap(LocalDateTime.of(2026, 10, 15, 10, 0));

        GetLuotKhamThongKeHandler visitHandler = new GetLuotKhamThongKeHandler((f, t, fa, d) -> List.of());
        GetDoanhThuBaoCaoHandler revenueHandler = new GetDoanhThuBaoCaoHandler((f, t, fa, d) -> List.of(hd));
        GetKhoBaoCaoHandler inventoryHandler = new GetKhoBaoCaoHandler(new vn.clinicmanagement.application.reports.IKhoBaoCaoDuLieuNguon() {
            @Override public List<vn.clinicmanagement.domain.inventory.TonKho> getBatches(Integer warehouseId) { return List.of(); }
            @Override public vn.clinicmanagement.domain.inventory.MatHang getItemById(int itemId) { return null; }
            @Override public List<vn.clinicmanagement.domain.inventory.MatHang> getAllItems() { return List.of(); }
        });

        BaoCaoCompositionRoot.Services services = BaoCaoCompositionRoot.create(visitHandler, revenueHandler, inventoryHandler);

        PhongKhamBaoCaoDesktop[] panelHolder = new PhongKhamBaoCaoDesktop[1];
        SwingUtilities.invokeAndWait(() -> {
            panelHolder[0] = new PhongKhamBaoCaoDesktop(services);
            panelHolder[0].getCboReportType().setSelectedIndex(1);
            panelHolder[0].getTxtFromDate().setText("01/10/2026");
            panelHolder[0].getTxtToDate().setText("30/10/2026");
        });

        CountDownLatch latch = new CountDownLatch(1);
        SwingUtilities.invokeLater(() -> {
            panelHolder[0].executeReportQuery();
            Timer timer = new Timer(300, e -> latch.countDown());
            timer.setRepeats(false);
            timer.start();
        });

        assertTrue(latch.await(3, TimeUnit.SECONDS));
        assertTrue(panelHolder[0].getTableModel().getRowCount() >= 1);
        assertEquals("1", panelHolder[0].getTableModel().getValueAt(0, 0));
        assertEquals("VNĐ", panelHolder[0].getTableModel().getValueAt(0, 2));
    }

    @Test
    @DisplayName("CSV follows the filtered and sorted view and uses the shared escaping")
    void exportReportToCsvWritesCorrectData() throws Exception {
        var directory = java.nio.file.Files.createTempDirectory("clinic_report_test_");
        var file = directory.resolve("report.csv");
        try {
            SwingUtilities.invokeAndWait(() -> {
                var panel = new PhongKhamBaoCaoDesktop();
                var model = panel.getTableModel();
                model.addRow(new Object[]{"1", "Ca khám B", "Lượt", "10", "15", "+50.0%", "Ghi chú B"});
                model.addRow(new Object[]{"2", "Ca khám A", "Lượt", "5", "5", "0%", "Ghi chú A"});
                model.addRow(new Object[]{"3", "Doanh thu", "VNĐ", "0", "0", "0%", ""});
                panel.getReportUi().keyword.setText("Ca khám");
                panel.getReportTable().getRowSorter().toggleSortOrder(1);
                assertDoesNotThrow(() -> panel.exportReportToCsv(file.toFile()));
            });
            String csv = java.nio.file.Files.readString(file);
            assertTrue(csv.startsWith("\ufeff\"STT\",\"Chỉ Tiêu / Hạng Mục\""));
            assertTrue(csv.indexOf("Ca khám A") >= 0 && csv.indexOf("Ca khám A") < csv.indexOf("Ca khám B"));
            assertTrue(csv.contains("\"'+50.0%\""));
            assertFalse(csv.contains("Doanh thu"));
        } finally {
            java.nio.file.Files.deleteIfExists(file);
            java.nio.file.Files.delete(directory);
        }
    }

    @Test
    @DisplayName("Export and Print buttons invoke safely in headless mode")
    void exportAndPrintButtonsInvokeSafely() {
        PhongKhamBaoCaoDesktop panel = new PhongKhamBaoCaoDesktop();
        assertNotNull(panel.getBtnExport());
        assertNotNull(panel.getBtnPrint());

        assertDoesNotThrow(() -> panel.getBtnExport().doClick());
        assertDoesNotThrow(() -> panel.getBtnPrint().doClick());
        assertDoesNotThrow(panel::exportReport);
        assertDoesNotThrow(panel::printReport);
    }
}
