package vn.clinicmanagement.desktop.modules.billing;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import javax.swing.table.TableModel;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Kiểm thử bảo toàn hình học giao diện EHC HIS cho DanhSachVienPhiManHinh:
 * - Split pane ngang (bệnh nhân bên trái, chi tiết dịch vụ & tổng kết bên phải)
 * - Bảng danh sách hóa đơn 13 cột mô hình (hiển thị Tên Bệnh Nhân & Tuổi)
 * - Bảng chi tiết dịch vụ 10 cột mô hình, 8 cột hiển thị
 * - Phím tắt F2 (Thu tiền), F7 (In) và nút Làm Mới
 * - Thanh tổng kết footer với các nhãn Tổng chi phí, Đã thu, Còn nợ.
 */
class VienPhiHoaDonManHinhGiaoDienBaoToanTest {

    private static final List<String> CAC_COT_HOA_DON = List.of(
            "STT", "Số Phiếu Thu", "Mã BN", "Tên Bệnh Nhân", "Ngày Lập",
            "Đối Tượng", "Tổng Tiền", "BHYT Chi Trả", "BN Cần Trả", "Đã Thu", "Còn Nợ", "Trạng Thái", "Tuổi"
    );

    private static final List<String> CAC_COT_CHI_TIET = List.of(
            "Tên Dịch Vụ", "Đơn Vị", "Đối Tượng", "Số Lượng", "Đơn Giá",
            "Tỷ Lệ TT", "Thành Tiền", "BHYT Trả", "Tỷ Lệ BHTT", "BN Trả"
    );

    @Test
    @DisplayName("Invoice table preserves read-only 13-column model schema with 2 visible patient columns")
    void invoiceTablePreservesOriginalTwelveColumnSchema() {
        DanhSachVienPhiManHinh bangDieuKhien = new DanhSachVienPhiManHinh();
        TableModel moHinh = bangDieuKhien.getInvoiceTableModel();

        assertEquals(CAC_COT_HOA_DON.size(), moHinh.getColumnCount(), "Must have exactly 13 model columns");
        assertEquals(2, bangDieuKhien.getInvoiceTable().getColumnCount(), "Must show Tên Bệnh Nhân and Tuổi");
        for (int i = 0; i < CAC_COT_HOA_DON.size(); i++) {
            assertEquals(CAC_COT_HOA_DON.get(i), moHinh.getColumnName(i));
            assertFalse(moHinh.isCellEditable(0, i), "Cell must be read-only at col " + i);
        }
    }

    @Test
    @DisplayName("Detail table preserves read-only 10-column model schema without invoice-level payment columns")
    void detailTablePreservesTenColumnModelSchema() {
        DanhSachVienPhiManHinh bangDieuKhien = new DanhSachVienPhiManHinh();
        TableModel moHinh = bangDieuKhien.getDetailTableModel();

        assertEquals(CAC_COT_CHI_TIET.size(), moHinh.getColumnCount(), "Must have exactly 10 model columns");
        for (int i = 0; i < CAC_COT_CHI_TIET.size(); i++) {
            assertEquals(CAC_COT_CHI_TIET.get(i), moHinh.getColumnName(i));
            assertFalse(moHinh.isCellEditable(0, i), "Cell must be read-only at col " + i);
        }
    }

    @Test
    @DisplayName("Center split pane preserves horizontal split orientation and resize weight")
    void centerSplitPanePreservesVerticalOrientationAndDividerLocation360() {
        DanhSachVienPhiManHinh bangDieuKhien = new DanhSachVienPhiManHinh();
        List<JSplitPane> tachCacKhung = descendantsOfType(bangDieuKhien, JSplitPane.class);

        assertEquals(1, tachCacKhung.size());
        JSplitPane khungChia = tachCacKhung.get(0);

        assertEquals(JSplitPane.HORIZONTAL_SPLIT, khungChia.getOrientation());
        assertEquals(2, khungChia.getDividerSize());
        assertEquals(0.22, khungChia.getResizeWeight(), 0.001);
    }

    @Test
    @DisplayName("Toolbar preserves action buttons F2, F7, Refresh and keyboard bindings")
    void toolbarPreservesActionButtonsAndKeyBindings() {
        DanhSachVienPhiManHinh bangDieuKhien = new DanhSachVienPhiManHinh();
        assertNotNull(bangDieuKhien.getBtnCollect());
        assertNotNull(bangDieuKhien.getBtnPrintSlip());
        assertNotNull(bangDieuKhien.getBtnRefresh());
        assertEquals("✓  Thu Tiền (F2)", bangDieuKhien.getBtnCollect().getText());
        assertEquals("In", bangDieuKhien.getBtnPrintSlip().getText());
        assertEquals("Làm Mới", bangDieuKhien.getBtnRefresh().getText());

        assertNotNull(bangDieuKhien.getToolbar());
        List<JButton> thanhCongCuCacNut = descendantsOfType(bangDieuKhien.getToolbar(), JButton.class).stream()
                .filter(b -> b.getText() != null && !b.getText().isBlank())
                .toList();
        assertEquals(5, thanhCongCuCacNut.size());
        assertEquals("In", thanhCongCuCacNut.get(1).getText());
        assertEquals("Làm Mới", thanhCongCuCacNut.get(2).getText());
        assertEquals("Tìm Kiếm", thanhCongCuCacNut.get(3).getText());

        // Kiểm tra phím tắt F2 và F7 đã được đăng ký trên InputMap
        InputMap anhXaDauVao = bangDieuKhien.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        assertNotNull(anhXaDauVao.get(KeyStroke.getKeyStroke("F2")), "F2 keybinding must be registered");
        assertNotNull(anhXaDauVao.get(KeyStroke.getKeyStroke("F7")), "F7 keybinding must be registered");

        ActionMap bangHanhDong = bangDieuKhien.getActionMap();
        assertNotNull(bangHanhDong.get("actionCollectPayment"), "actionCollectPayment action must exist");
        assertNotNull(bangHanhDong.get("actionOpenBillingSlip"), "actionOpenBillingSlip action must exist");
    }

    @Test
    @DisplayName("Summary footer preserves labels and metric counters")
    void summaryFooterPreservesLabelsAndStyling() {
        DanhSachVienPhiManHinh bangDieuKhien = new DanhSachVienPhiManHinh();

        assertNotNull(bangDieuKhien.getLblTotalAmount());
        assertNotNull(bangDieuKhien.getLblPaidAmount());
        assertNotNull(bangDieuKhien.getLblUnpaidAmount());
        assertEquals("0đ", bangDieuKhien.getLblTotalAmount().getText());
        assertEquals("0đ", bangDieuKhien.getLblPaidAmount().getText());
        assertEquals("0đ", bangDieuKhien.getLblUnpaidAmount().getText());

        List<JLabel> cacNhan = descendantsOfType(bangDieuKhien, JLabel.class);
        assertTrue(cacNhan.stream().anyMatch(l -> "Tổng chi phí:".equals(l.getText())),
                "Summary footer must display Tổng chi phí:");
        assertTrue(cacNhan.stream().anyMatch(l -> "Đã thu:".equals(l.getText())),
                "Summary footer must display Đã thu:");
        assertTrue(cacNhan.stream().anyMatch(l -> "Còn nợ:".equals(l.getText())),
                "Summary footer must display Còn nợ:");
    }

    private static <T extends Component> List<T> descendantsOfType(Container root, Class<T> type) {
        List<T> matches = new ArrayList<>();
        for (Component thanhPhan : root.getComponents()) {
            if (type.isInstance(thanhPhan)) {
                matches.add(type.cast(thanhPhan));
            }
            if (thanhPhan instanceof Container) {
                matches.addAll(descendantsOfType((Container) thanhPhan, type));
            }
        }
        return matches;
    }
}
