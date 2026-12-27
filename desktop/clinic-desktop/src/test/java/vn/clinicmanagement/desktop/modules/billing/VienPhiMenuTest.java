package vn.clinicmanagement.desktop.modules.billing;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktopFixture;
import vn.clinicmanagement.desktop.modules.billing.dialogs.DanhSachPhieuThuKhung;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.*;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu;
import vn.clinicmanagement.desktop.modules.billing.VienPhiMenu.MucMenu;

import javax.swing.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class VienPhiMenuTest {
    static {
        System.setProperty("java.awt.headless", "true");
    }

    @AfterEach
    void logout() {
        NguoiDungPhien.getInstance().clearSession();
    }

    @Test
    void menuShowsOnlySupportedActionsAndDispatchesEachItem() {
        var daChon = new AtomicReference<MucMenu>();
        var trinhDon = new VienPhiMenu(daChon::set);

        List<String> expected = List.of("Tổng Hợp Hóa Đơn Đã Tải", "Tùy Chọn", "Danh Sách Phiếu Thu",
                "Lọc Khoa Phòng", "Danh Sách Hóa Đơn Còn Nợ");
        assertEquals(expected.size(), trinhDon.getComponentCount());
        for (int chiSo = 0; chiSo < expected.size(); chiSo++) {
            var phanTu = (JMenuItem) trinhDon.getComponent(chiSo);
            assertEquals(expected.get(chiSo), phanTu.getText());
            phanTu.doClick();
            assertEquals(MucMenu.values()[chiSo], daChon.get());
        }
    }

    @Test
    void receiptListPanelQueriesDatabasePort() throws Exception {
        PhienThuNganKiemThu.login("CASHIER");
        PhanQuyenDesktopFixture.datQuyen("CASHIER","BAO_CAO",vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_BAO_CAO_DOANH_THU,true);
        PhanQuyenDesktopFixture.datQuyen("CASHIER","BAO_CAO",vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_BAO_CAO_TOAN_CO_SO,true);
        IBaoCaoDoanhThuVienPhiRepository congGiaLap = new IBaoCaoDoanhThuVienPhiRepository() {
            @Override public List<RevenueVisitRow> getDanhSachLuotKhamBaoCao(int f, boolean d, LocalDateTime from, LocalDateTime to) { return List.of(); }
            @Override public List<ReceiptReportRow> getBaoCaoPhieuThu(int facilityId, boolean filterByDate, int timeModeIndex, LocalDateTime from, LocalDateTime to, int sortModeIndex) {
                assertEquals(1, facilityId);
                return List.of(new ReceiptReportRow(
                        1, 10, "PT-0001", LocalDateTime.of(2023, 8, 13, 10, 30), LocalDateTime.of(2023, 8, 13, 9, 0),
                        "Nguyễn Văn A", LocalDate.of(1990, 1, 1), "Nam", "TP.HCM",
                        "Phạm Quang Dương", "TIEN_MAT", "BHYT", "NGOAI_TRU", "KHÁM",
                        "Khoa Khám", "Phòng 1", 1, 0, 0, 1,
                        new BigDecimal("250000"), BigDecimal.ZERO, BigDecimal.ZERO,
                        BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("10000"),
                        "", "", "Khám bệnh", "duongpq test", false, "THU_TIEN", true, "DA_THANH_TOAN"
                ));
            }
            @Override public List<String> getGiaTriLocPhieuThu(int f, String k) { return List.of(); }
            @Override public List<ServiceTypeReportRow> getBaoCaoDoanhThuTheoLoaiDichVu(int f, LocalDateTime from, LocalDateTime to, Integer r, String g, String s, boolean gd, boolean gr) { return List.of(); }
            @Override public List<String> getDanhSachTenDichVu() { return List.of(); }
            @Override public List<RoomOption> getDanhSachPhongKham(int f) { return List.of(); }
            @Override public List<RoomVisitDetail> getBaoCaoDoanhThuTheoPhong(int f, LocalDateTime from, LocalDateTime to, Integer r, boolean gd, boolean ws, boolean po) { return List.of(); }
            @Override public List<String> getGiaTriLocDichVu019(int f, String k) { return List.of(); }
            @Override public List<Service019RawRow> getBaoCaoDichVu019(int f, int s, LocalDateTime from, LocalDateTime to) { return List.of(); }
            @Override public ClinicSummaryStats getTongHopKhamBenhVien(int f, LocalDateTime from, LocalDateTime to) {
                return new ClinicSummaryStats(0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
            }
        };

        DanhSachVienPhiManHinh[] manHinh = new DanhSachVienPhiManHinh[1];
        DanhSachPhieuThuKhung[] bangDieuKhienPhieuThu = new DanhSachPhieuThuKhung[1];
        SwingUtilities.invokeAndWait(() -> {
            manHinh[0] = new DanhSachVienPhiManHinh();
            manHinh[0].setReceiptReadPort(congGiaLap);
            bangDieuKhienPhieuThu[0] = manHinh[0].createReceiptListPanel();
        });

        for (int i = 0; i < 100; i++) {
            Thread.sleep(20);
            int[] cacDong = {0};
            SwingUtilities.invokeAndWait(() -> cacDong[0] = bangDieuKhienPhieuThu[0].getTable().getRowCount());
            if (cacDong[0] == 1) break;
        }

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, bangDieuKhienPhieuThu[0].getTable().getRowCount());
            assertEquals("PT-0001", bangDieuKhienPhieuThu[0].getTable().getValueAt(0, 1));
            assertEquals("Nguyễn Văn A", bangDieuKhienPhieuThu[0].getTable().getValueAt(0, 3));
            assertTrue(bangDieuKhienPhieuThu[0].getLblTotals().getText().contains("250,000"));
        });
    }
}
