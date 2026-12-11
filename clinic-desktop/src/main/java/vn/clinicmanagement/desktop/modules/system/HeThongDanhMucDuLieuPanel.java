package vn.clinicmanagement.desktop.modules.system;

import vn.clinicmanagement.infrastructure.persistence.system.HeThongBangQuanTriRepository;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Khung dữ liệu nội tuyến (hiển thị ngay bên dưới bảng chính, đồng bộ phong cách Báo Cáo)
 * cho các danh mục có bảng CSDL tương ứng.
 */
final class HeThongDanhMucDuLieuPanel extends JPanel {

    private static final Color GRID = new Color(221, 227, 234);
    private static final Color HEADER_BG = new Color(234, 239, 245);
    private static final Color BLUE = new Color(0, 142, 255);

    private final String itemName;
    private final DefaultTableModel model;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTextField txtSearch;
    private final JLabel lblStatus;

    HeThongDanhMucDuLieuPanel(String itemName, Runnable onClose) {
        super(new BorderLayout());
        this.itemName = itemName;
        setBackground(Color.WHITE);

        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setBackground(new Color(235, 241, 247));
        top.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(189, 202, 215)),
                new EmptyBorder(4, 10, 4, 8)));

        JLabel lblTitle = new JLabel(itemName);
        lblTitle.setFont(UngDungPhongChu.BODY_BOLD);
        lblTitle.setForeground(new Color(35, 43, 53));

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        rightActions.setOpaque(false);
        txtSearch = new JTextField(20);
        txtSearch.setFont(UngDungPhongChu.SMALL);
        txtSearch.putClientProperty("JTextField.placeholderText", "Lọc nhanh...");

        JButton btnRefresh = new JButton("Làm mới");
        btnRefresh.setFont(UngDungPhongChu.SMALL);
        btnRefresh.setFocusPainted(false);
        btnRefresh.addActionListener(e -> loadDataAsync());

        JButton btnClose = new JButton("✕ Đóng");
        btnClose.setFont(UngDungPhongChu.SMALL);
        btnClose.setFocusPainted(false);
        btnClose.addActionListener(e -> onClose.run());

        rightActions.add(new JLabel("Tìm:"));
        rightActions.add(txtSearch);
        rightActions.add(btnRefresh);
        rightActions.add(btnClose);
        top.add(lblTitle, BorderLayout.WEST);
        top.add(rightActions, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        model = new DefaultTableModel(columnsFor(itemName), 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        table.setFont(UngDungPhongChu.BODY);
        table.setRowHeight(24);
        table.setShowGrid(true);
        table.setGridColor(GRID);
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(BLUE);
        table.setSelectionForeground(Color.WHITE);
        table.getTableHeader().setPreferredSize(new Dimension(0, 26));
        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, false, false, r, c);
                setFont(UngDungPhongChu.BODY_BOLD);
                setBackground(HEADER_BG);
                setForeground(new Color(35, 43, 53));
                setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 1, GRID), new EmptyBorder(0, 8, 0, 4)));
                return this;
            }
        });
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Color.WHITE);
        add(scroll, BorderLayout.CENTER);

        lblStatus = new JLabel("Đang tải dữ liệu...");
        lblStatus.setFont(UngDungPhongChu.SMALL);
        lblStatus.setBorder(new EmptyBorder(3, 10, 3, 10));
        add(lblStatus, BorderLayout.SOUTH);

        loadDataAsync();
    }

    private void applyFilter() {
        String text = txtSearch.getText();
        if (text == null || text.trim().isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(text.trim())));
        }
    }

    private void loadDataAsync() {
        lblStatus.setText("Đang tải dữ liệu...");
        new SwingWorker<List<Object[]>, Void>() {
            @Override
            protected List<Object[]> doInBackground() throws Exception {
                return HeThongBangQuanTriRepository.loadCatalog(itemName);
            }

            @Override
            protected void done() {
                try {
                    List<Object[]> rows = get();
                    model.setRowCount(0);
                    for (Object[] r : rows) model.addRow(r);
                    lblStatus.setText("Tổng số dòng: " + rows.size());
                } catch (Exception ex) {
                    lblStatus.setText("Không thể tải dữ liệu: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private static String[] columnsFor(String name) {
        return switch (name) {
            case "Danh Sách Cơ Sở Y Tế Phân Tán" ->
                    new String[]{"ID", "Tên Cơ Sở", "Loại Cơ Sở", "Địa Chỉ", "Điện Thoại", "Trạng Thái"};
            case "Danh Sách Khoa" ->
                    new String[]{"ID", "Tên Khoa", "Cơ Sở", "Trạng Thái"};
            case "Danh Sách Phòng" ->
                    new String[]{"ID", "Tên Phòng", "Khoa", "Vị Trí", "Trạng Thái"};
            case "Danh Sách Phòng Lưu Thuốc" ->
                    new String[]{"ID", "Tên Kho / Tủ Trực", "Loại Kho", "Cơ Sở", "Trạng Thái"};
            case "Danh Sách Thuốc Bán Lẻ" ->
                    new String[]{"ID", "Mã Thuốc", "Tên Thuốc", "Đơn Vị", "Giá Bán Mặc Định", "Trạng Thái"};
            default ->
                    new String[]{"ID", "Mã Hàng Hóa", "Tên Hàng Hóa", "Loại", "Đơn Vị", "Giá Bán Mặc Định", "Trạng Thái"};
        };
    }


}
