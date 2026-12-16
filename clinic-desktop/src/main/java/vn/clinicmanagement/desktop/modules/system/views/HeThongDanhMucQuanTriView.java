package vn.clinicmanagement.desktop.modules.system.views;
import vn.clinicmanagement.desktop.modules.system.dialogs.HeThongDanhSachVatTuHopThoai;
import vn.clinicmanagement.desktop.modules.system.dialogs.HeThongDanhSachThuocHopThoai;
import vn.clinicmanagement.desktop.modules.system.components.HeThongQuyDoiDonViPanel;
import vn.clinicmanagement.desktop.modules.system.components.HeThongDanhMucDuLieuPanel;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.hr.NhanSuDesktop;
import vn.clinicmanagement.desktop.modules.reports.DanhMucMauBaoCaoDesktop;
import vn.clinicmanagement.desktop.modules.system.services.DichVuDanhMucHopThoai;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Giao diện Danh Mục Quản Lý Hệ Thống (hiển thị bảng chuẩn Báo Cáo + mở chi tiết nội tuyến).
 */
public final class HeThongDanhMucQuanTriView {

    public static final Object[][] RAW_MANAGEMENT_DATA = {
            {"Danh Sách Người Dùng", "Quản lý nhân sự & tài khoản"},
            {"Danh Sách Phiếu, Báo Cáo", "Danh mục mẫu biểu & báo cáo"},
            {"Danh Sách Cơ Sở Y Tế Phân Tán", "Quản lý cơ sở / chi nhánh"},
            {"Danh Sách Khoa", "Danh mục khoa chuyên môn"},
            {"Danh Sách Phòng", "Danh mục phòng khám & thực hiện"},
            {"Danh Sách Phòng Lưu Thuốc", "Danh mục kho thuốc & tủ trực"},
            {"Danh Sách Dịch Vụ Kỹ Thuật", "Cấu hình dịch vụ kỹ thuật & giá"},
            {"Danh Sách Thuốc", "Danh mục thuốc hệ thống"},
            {"Danh Sách Thuốc Bán Lẻ", "Danh mục thuốc nhà thuốc"},
            {"Danh Sách Vật Tư", "Danh mục vật tư y tế"},
            {"Danh Sách Hàng Hóa", "Toàn bộ hàng hóa hệ thống"},
            {"Quy Đổi Đơn Vị Tính", "Cấu hình quy đổi Hộp / Vỉ / Viên (DonViTinhQuyDoi)"}
    };

    private final Component parent;
    private final Runnable serviceListOpener;
    private final JTable configTable;
    private final JTableHeader defaultHeader;
    private final BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> modelConsumer;
    private final BiConsumer<String, JComponent> inlineDetailOpener;
    private final Runnable inlineDetailCloser;

    public HeThongDanhMucQuanTriView(
            Component parent,
            Runnable serviceListOpener,
            JTable configTable,
            JTableHeader defaultHeader,
            BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> modelConsumer,
            BiConsumer<String, JComponent> inlineDetailOpener,
            Runnable inlineDetailCloser) {
        this.parent = parent;
        this.serviceListOpener = serviceListOpener;
        this.configTable = configTable;
        this.defaultHeader = defaultHeader;
        this.modelConsumer = modelConsumer;
        this.inlineDetailOpener = inlineDetailOpener;
        this.inlineDetailCloser = inlineDetailCloser;
    }

    // Tải khung hiển thị
    public void loadView(List<String> activeTreeItemFilter) {
        configTable.setTableHeader(defaultHeader);
        configTable.setShowGrid(true);
        configTable.setGridColor(new Color(221, 227, 234));
        configTable.setIntercellSpacing(new Dimension(1, 1));

        String[] columns = {"Chức Năng Quản Lý", "Mô Tả / Nhóm Dữ Liệu"};
        Object[][] rowsToShow = RAW_MANAGEMENT_DATA;
        if (activeTreeItemFilter != null && !activeTreeItemFilter.isEmpty()) {
            rowsToShow = Arrays.stream(RAW_MANAGEMENT_DATA)
                    .filter(r -> activeTreeItemFilter.contains(Objects.toString(r[0], "")))
                    .toArray(Object[][]::new);
        }
        DefaultTableModel model = new DefaultTableModel(rowsToShow, columns) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        configTable.setModel(model);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
        configTable.setRowSorter(sorter);
        modelConsumer.accept(model, sorter);

        configTable.getColumnModel().getColumn(0).setPreferredWidth(340);
        configTable.getColumnModel().getColumn(1).setPreferredWidth(420);

        configTable.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, false, row, col);
                lbl.setFont(UngDungPhongChu.BODY_BOLD);
                lbl.setBorder(new EmptyBorder(0, 10, 0, 6));
                if (!isSelected) {
                    lbl.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                    lbl.setForeground(new Color(25, 35, 50));
                }
                return lbl;
            }
        });

        configTable.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, false, row, col);
                lbl.setFont(UngDungPhongChu.BODY);
                lbl.setBorder(new EmptyBorder(0, 10, 0, 8));
                if (!isSelected) {
                    lbl.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                    lbl.setForeground(new Color(90, 100, 115));
                }
                return lbl;
            }
        });

        if (configTable.getRowCount() > 0) {
            configTable.setRowSelectionInterval(0, 0);
        }
    }

    // Mở management mục
    public boolean openManagementItem(String name) {
        if ("Danh Sách Người Dùng".equals(name)) {
            if (!GraphicsEnvironment.isHeadless()) {
                JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(parent), "JTuongTech - Danh Sách Người Dùng & Nhân Sự", Dialog.ModalityType.MODELESS);
                dlg.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
                dlg.setContentPane(new NhanSuDesktop());
                dlg.setSize(1180, 680);
                dlg.setLocationRelativeTo(parent);
                dlg.setVisible(true);
            }
            return true;
        }
        if ("Danh Sách Phiếu, Báo Cáo".equals(name)) {
            if (!GraphicsEnvironment.isHeadless()) {
                JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(parent), "JTuongTech - Danh Sách Phiếu, Báo Cáo", Dialog.ModalityType.MODELESS);
                dlg.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
                dlg.setContentPane(new DanhMucMauBaoCaoDesktop());
                dlg.setSize(1120, 660);
                dlg.setLocationRelativeTo(parent);
                dlg.setVisible(true);
            }
            return true;
        }
        if ("Danh Sách Dịch Vụ Kỹ Thuật".equals(name)) {
            if (serviceListOpener != null) serviceListOpener.run();
            else if (!GraphicsEnvironment.isHeadless()) {
                new DichVuDanhMucHopThoai(SwingUtilities.getWindowAncestor(parent)).setVisible(true);
            }
            return true;
        }
        if ("Danh Sách Thuốc".equals(name)) {
            if (!GraphicsEnvironment.isHeadless()) {
                new HeThongDanhSachThuocHopThoai(SwingUtilities.getWindowAncestor(parent)).setVisible(true);
            }
            return true;
        }
        if ("Danh Sách Vật Tư".equals(name)) {
            if (!GraphicsEnvironment.isHeadless()) {
                new HeThongDanhSachVatTuHopThoai(SwingUtilities.getWindowAncestor(parent)).setVisible(true);
            }
            return true;
        }
        if ("Quy Đổi Đơn Vị Tính".equals(name)) {
            if (!GraphicsEnvironment.isHeadless()) {
                inlineDetailOpener.accept(name, new HeThongQuyDoiDonViPanel(inlineDetailCloser));
            }
            return true;
        }
        if ("Danh Sách Cơ Sở Y Tế Phân Tán".equals(name)
                || "Danh Sách Khoa".equals(name)
                || "Danh Sách Phòng".equals(name)
                || "Danh Sách Phòng Lưu Thuốc".equals(name)
                || "Danh Sách Thuốc Bán Lẻ".equals(name)
                || "Danh Sách Hàng Hóa".equals(name)) {
            if (!GraphicsEnvironment.isHeadless()) {
                inlineDetailOpener.accept(name, new HeThongDanhMucDuLieuPanel(name, inlineDetailCloser));
            }
            return true;
        }
        return false;
    }
}
