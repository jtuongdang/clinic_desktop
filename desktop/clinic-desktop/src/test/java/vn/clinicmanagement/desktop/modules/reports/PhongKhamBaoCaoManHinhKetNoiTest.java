package vn.clinicmanagement.desktop.modules.reports;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktopFixture;

import vn.clinicmanagement.application.reports.interfaces.IThongKeBaoCaoKhoRepository;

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
@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class PhongKhamBaoCaoManHinhKetNoiTest {
    @org.junit.jupiter.api.BeforeEach void login(){vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu.login("ADMIN");}
    @org.junit.jupiter.api.AfterEach void logout(){vn.clinicmanagement.desktop.core.session.NguoiDungPhien.getInstance().clearSession();}

    @Test
    @DisplayName("ReportCompositionRoot builds services cleanly")
    void reportCompositionRootAssemblesCleanly() {
        BaoCaoCompositionRoot.Services cacDichVu = BaoCaoCompositionRoot.createDefault();
        assertNotNull(cacDichVu);
        assertNotNull(cacDichVu.getVisitStatisticsHandler());
        assertNotNull(cacDichVu.getRevenueReportHandler());
        assertNotNull(cacDichVu.getInventoryReportHandler());
    }

    @Test
    @DisplayName("Zero occurrences of static hardcoded string 1,240 in ClinicReportPanel")
    void verifyZeroHardcodedSampleData() {
        BaoCaoThongKeManHinh bangDieuKhien = new BaoCaoThongKeManHinh();
        assertEquals(0, bangDieuKhien.getTableModel().getRowCount());

        for (int r = 0; r < bangDieuKhien.getTableModel().getRowCount(); r++) {
            for (int c = 0; c < bangDieuKhien.getTableModel().getColumnCount(); c++) {
                Object val = bangDieuKhien.getTableModel().getValueAt(r, c);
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
        lk.setMaCoSo(1);
        lk.setId(1);
        lk.setMaBenhNhan(101);
        lk.setMaCoSo(1);
        lk.setMaKhoa(1);
        lk.setNgayKham(LocalDate.of(2026, 10, 15));
        lk.setThoiGianTiepNhan(LocalDateTime.of(2026, 10, 15, 9, 0));
        lk.setTrangThai(TrangThaiLuotKham.HOAN_THANH);

        GetLuotKhamThongKeHandler boXuLyLuotKham = PhanQuyenDesktopFixture.gan(new GetLuotKhamThongKeHandler((f, t, fa, d) -> List.of(lk)));
        GetDoanhThuBaoCaoHandler boXuLyDoanhThu = PhanQuyenDesktopFixture.gan(new GetDoanhThuBaoCaoHandler((f, t, fa, d) -> List.of()));
        GetKhoBaoCaoHandler boXuLyTonKho = PhanQuyenDesktopFixture.gan(new GetKhoBaoCaoHandler(new IThongKeBaoCaoKhoRepository() {
            @Override public List<vn.clinicmanagement.domain.inventory.TonKho> getLoTonKhoBaoCao(Integer warehouseId) { return List.of(); }
            @Override public vn.clinicmanagement.domain.inventory.MatHang getMatHangTheoMa(int itemId) { return null; }
            @Override public List<vn.clinicmanagement.domain.inventory.MatHang> getDanhSachMatHangBaoCao() { return List.of(); }
        }));

        BaoCaoCompositionRoot.Services cacDichVu = BaoCaoCompositionRoot.create(boXuLyLuotKham, boXuLyDoanhThu, boXuLyTonKho);

        BaoCaoThongKeManHinh[] bangDieuKhienBoChua = new BaoCaoThongKeManHinh[1];
        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhienBoChua[0] = new BaoCaoThongKeManHinh(cacDichVu);
            bangDieuKhienBoChua[0].getCboReportType().setSelectedIndex(0);
            bangDieuKhienBoChua[0].getTxtFromDate().setText("01/10/2026");
            bangDieuKhienBoChua[0].getTxtToDate().setText("30/10/2026");
        });

        CountDownLatch chotDongBo = new CountDownLatch(1);
        SwingUtilities.invokeLater(() -> {
            bangDieuKhienBoChua[0].loadBaoCaoThongKeTheoDieuKien();
            Timer boDemGio = new Timer(300, e -> chotDongBo.countDown());
            boDemGio.setRepeats(false);
            boDemGio.start();
        });

        assertTrue(chotDongBo.await(3, TimeUnit.SECONDS));
        assertTrue(bangDieuKhienBoChua[0].getTableModel().getRowCount() >= 1);
        assertEquals("1", bangDieuKhienBoChua[0].getTableModel().getValueAt(0, 0));
        assertEquals("Lượt", bangDieuKhienBoChua[0].getTableModel().getValueAt(0, 2));
    }

    @Test
    @DisplayName("ClinicReportPanel loads revenue statistics dynamically into table")
    void panelLoadsRevenueStatisticsDynamically() throws Exception {
        HoaDon hd = new HoaDon();
        hd.setMaCoSo(1);
        hd.setId(1);
        hd.setMaLuotKham(1);
        hd.setMaCoSo(1);
        hd.setTongTien(new BigDecimal("5000000"));
        hd.setSoTienBaoHiemChiTra(BigDecimal.ZERO);
        hd.setSoTienBenhNhanChiTra(new BigDecimal("5000000"));
        hd.setDaThanhToan(new BigDecimal("5000000"));
        hd.setTrangThai(TrangThaiHoaDon.DA_THANH_TOAN);
        hd.setNgayLap(LocalDateTime.of(2026, 10, 15, 10, 0));

        GetLuotKhamThongKeHandler boXuLyLuotKham = PhanQuyenDesktopFixture.gan(new GetLuotKhamThongKeHandler((f, t, fa, d) -> List.of()));
        GetDoanhThuBaoCaoHandler boXuLyDoanhThu = PhanQuyenDesktopFixture.gan(new GetDoanhThuBaoCaoHandler((f, t, fa, d) -> List.of(hd)));
        GetKhoBaoCaoHandler boXuLyTonKho = PhanQuyenDesktopFixture.gan(new GetKhoBaoCaoHandler(new IThongKeBaoCaoKhoRepository() {
            @Override public List<vn.clinicmanagement.domain.inventory.TonKho> getLoTonKhoBaoCao(Integer warehouseId) { return List.of(); }
            @Override public vn.clinicmanagement.domain.inventory.MatHang getMatHangTheoMa(int itemId) { return null; }
            @Override public List<vn.clinicmanagement.domain.inventory.MatHang> getDanhSachMatHangBaoCao() { return List.of(); }
        }));

        BaoCaoCompositionRoot.Services cacDichVu = BaoCaoCompositionRoot.create(boXuLyLuotKham, boXuLyDoanhThu, boXuLyTonKho);

        BaoCaoThongKeManHinh[] bangDieuKhienBoChua = new BaoCaoThongKeManHinh[1];
        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhienBoChua[0] = new BaoCaoThongKeManHinh(cacDichVu);
            bangDieuKhienBoChua[0].getCboReportType().setSelectedIndex(1);
            bangDieuKhienBoChua[0].getTxtFromDate().setText("01/10/2026");
            bangDieuKhienBoChua[0].getTxtToDate().setText("30/10/2026");
        });

        CountDownLatch chotDongBo = new CountDownLatch(1);
        SwingUtilities.invokeLater(() -> {
            bangDieuKhienBoChua[0].loadBaoCaoThongKeTheoDieuKien();
            Timer boDemGio = new Timer(300, e -> chotDongBo.countDown());
            boDemGio.setRepeats(false);
            boDemGio.start();
        });

        assertTrue(chotDongBo.await(3, TimeUnit.SECONDS));
        assertTrue(bangDieuKhienBoChua[0].getTableModel().getRowCount() >= 1);
        assertEquals("1", bangDieuKhienBoChua[0].getTableModel().getValueAt(0, 0));
        assertEquals("VNĐ", bangDieuKhienBoChua[0].getTableModel().getValueAt(0, 2));
    }

    @Test
    @DisplayName("CSV follows the filtered and sorted view and uses the shared escaping")
    void exportReportToCsvWritesCorrectData() throws Exception {
        var thuMuc = java.nio.file.Files.createTempDirectory("clinic_report_test_");
        var tep = thuMuc.resolve("report.csv");
        try {
            SwingUtilities.invokeAndWait(() -> {
                var bangDieuKhien = new BaoCaoThongKeManHinh();
                var moHinh = bangDieuKhien.getTableModel();
                moHinh.addRow(new Object[]{"1", "Ca khám B", "Lượt", "10", "15", "+50.0%", "Ghi chú B"});
                moHinh.addRow(new Object[]{"2", "Ca khám A", "Lượt", "5", "5", "0%", "Ghi chú A"});
                moHinh.addRow(new Object[]{"3", "Doanh thu", "VNĐ", "0", "0", "0%", ""});
                bangDieuKhien.getReportUi().txtBaoCaoThongKeTuKhoa.setText("Ca khám");
                bangDieuKhien.getReportTable().getRowSorter().toggleSortOrder(1);
                assertDoesNotThrow(() -> bangDieuKhien.exportReportToCsv(tep.toFile()));
            });
            String csv = java.nio.file.Files.readString(tep);
            assertTrue(csv.startsWith("\ufeff\"STT\",\"Chỉ Tiêu / Hạng Mục\""));
            assertTrue(csv.indexOf("Ca khám A") >= 0 && csv.indexOf("Ca khám A") < csv.indexOf("Ca khám B"));
            assertTrue(csv.contains("\"'+50.0%\""));
            assertFalse(csv.contains("Doanh thu"));
        } finally {
            java.nio.file.Files.deleteIfExists(tep);
            java.nio.file.Files.delete(thuMuc);
        }
    }

    @Test
    @DisplayName("Export and Print buttons invoke safely in headless mode")
    void exportAndPrintButtonsInvokeSafely() {
        BaoCaoThongKeManHinh bangDieuKhien = new BaoCaoThongKeManHinh();
        assertNotNull(bangDieuKhien.getBtnExport());
        assertNotNull(bangDieuKhien.getBtnPrint());

        assertDoesNotThrow(() -> bangDieuKhien.getBtnExport().doClick());
        assertDoesNotThrow(() -> bangDieuKhien.getBtnPrint().doClick());
        assertDoesNotThrow(bangDieuKhien::issueBaoCaoThongKeRaTep);
        assertDoesNotThrow(bangDieuKhien::printBaoCaoThongKe);
    }
}
