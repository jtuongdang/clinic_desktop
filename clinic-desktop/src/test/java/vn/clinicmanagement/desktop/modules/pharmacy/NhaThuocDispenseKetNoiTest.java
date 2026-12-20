package vn.clinicmanagement.desktop.modules.pharmacy;

import vn.clinicmanagement.desktop.modules.pharmacy.thuoc.CayDanhMucKhoThuoc;

import vn.clinicmanagement.desktop.modules.pharmacy.thuoc.CayDanhMucKhoThuoc.CategoryFilter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import javax.swing.JMenuItem;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocTaoPhieuMenu;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

@DisplayName("PharmacyDispensePanel Main Wiring Test (HD-INTEG-02)")
class NhaThuocDispenseKetNoiTest {

    @Test
    void createTicketMenuOnlyOffersReceiptAndRetailForOneWarehouse() {
        var daChon = new ArrayList<String>();
        var trinhDon = new NhaThuocTaoPhieuMenu(daChon::add);
        Arrays.stream(trinhDon.getComponents())
                .filter(JMenuItem.class::isInstance)
                .map(JMenuItem.class::cast)
                .forEach(JMenuItem::doClick);
        assertEquals(List.of("Nhập Thuốc Từ Nhà Cung Cấp", "Xuất Thuốc Cho Khách Hàng"), daChon);
    }

    @Test
    @DisplayName("PharmacyDispensePanel initializes cleanly with default and injected services")
    void dispensePanelInitializesCleanly() {
        KhoNhaThuocManHinh bangDieuKhienMacDinh = new KhoNhaThuocManHinh();
        assertNotNull(bangDieuKhienMacDinh, "Default PharmacyDispensePanel must not be null");
        assertNotNull(bangDieuKhienMacDinh.getServices(), "Services must be initialized via fallback");
        assertNotNull(bangDieuKhienMacDinh.getSubToolbar(), "SubToolbar must not be null");
        assertNotNull(bangDieuKhienMacDinh.getTreePanel(), "TreePanel must not be null");
        assertNotNull(bangDieuKhienMacDinh.getTablePanel(), "TablePanel must not be null");

        NhaThuocCompositionRoot.Services cacDichVuTuyChinh = NhaThuocCompositionRoot.createDefault();
        KhoNhaThuocManHinh bangDieuKhienTuyChinh = new KhoNhaThuocManHinh(cacDichVuTuyChinh);
        assertSame(cacDichVuTuyChinh, bangDieuKhienTuyChinh.getServices(), "Services must match injected instance");

        assertDoesNotThrow(bangDieuKhienTuyChinh::onShow);
        assertDoesNotThrow(bangDieuKhienTuyChinh::refreshData);
    }

    @Test
    @DisplayName("Category selection in TreePanel propagates filter to TablePanel")
    void categorySelectionPropagatesFilter() {
        KhoNhaThuocManHinh bangDieuKhien = new KhoNhaThuocManHinh();

        // Select Import row (index 1)
        bangDieuKhien.getTreePanel().selectRow(1);
        assertEquals(CategoryFilter.NHAP_KHO, bangDieuKhien.getTablePanel().getCurrentFilter().ticketType(),
                "TablePanel filter should update to NHAP_KHO");

        // Select Prescription row (index 3)
        bangDieuKhien.getTreePanel().selectRow(3);
        assertEquals(CategoryFilter.XUAT_BENH_NHAN, bangDieuKhien.getTablePanel().getCurrentFilter().ticketType(),
                "TablePanel filter should update to DON_THUOC");

        // Select All row (index 0)
        bangDieuKhien.getTreePanel().selectRow(0);
        assertEquals(CategoryFilter.TAT_CA_THANH_VIEN, bangDieuKhien.getTablePanel().getCurrentFilter().ticketType(),
                "TablePanel filter should update to ALL");
    }

    @Test
    @DisplayName("SubToolbar search filters ticket table and buttons trigger actions")
    void subToolbarSearchAndButtonsTriggerActions() {
        KhoNhaThuocManHinh bangDieuKhien = new KhoNhaThuocManHinh();
        var phuThanhCongCu = bangDieuKhien.getSubToolbar();
        var bangDieuKhienBang = bangDieuKhien.getTablePanel();

        // Nhập mã phiếu vào thanh công cụ phụ rồi kích hoạt tìm kiếm bằng bộ lắng nghe thao tác.
        phuThanhCongCu.getTxtTicketCode().setText("PNK0001");
        assertDoesNotThrow(() -> phuThanhCongCu.getBtnSearch().doClick());
        assertEquals("PNK0001", bangDieuKhienBang.getTxtSearch().getText());

        // Nhấn nút Danh sách -> đặt lại bộ lọc tìm kiếm.
        assertDoesNotThrow(() -> phuThanhCongCu.getBtnList().doClick());
        assertEquals("", bangDieuKhienBang.getTxtSearch().getText());

        // Nhấn nút Báo cáo -> tải lại dữ liệu mà không phát sinh ngoại lệ.
        assertDoesNotThrow(() -> phuThanhCongCu.getBtnReport().doClick());

        // Chọn mốc thời gian nhanh trong menu Tìm Kiếm ▾ -> cập nhật Từ ngày / Đến ngày và tìm kiếm.
        assertNotNull(phuThanhCongCu.getCboSearchMode());
        assertNotNull(phuThanhCongCu.getSearchPresetMenu());
        var homNay = java.time.LocalDate.now();
        var fmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
        phuThanhCongCu.datNhaThuocKhoangNgayTheoMoc("7 Ngày Gần Đây");
        assertEquals("00:00 " + homNay.minusDays(6).format(fmt), phuThanhCongCu.getTxtFromDate().getText());
        assertEquals("23:59 " + homNay.format(fmt), phuThanhCongCu.getTxtToDate().getText());
    }
}
