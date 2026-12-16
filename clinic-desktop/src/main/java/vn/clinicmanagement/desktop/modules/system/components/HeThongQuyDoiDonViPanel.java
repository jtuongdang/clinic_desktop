package vn.clinicmanagement.desktop.modules.system.components;

import vn.clinicmanagement.infrastructure.persistence.inventory.QuyDoiDonViRepository;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Khung quản lý Quy Đổi Đơn Vị Tính (dbo.DonViTinhQuyDoi) hiển thị nội tuyến trong Quản Lý Hệ Thống,
 * đồng bộ 100% phong cách giao diện với HeThongDanhMucDuLieuPanel.
 */
public final class HeThongQuyDoiDonViPanel extends JPanel {

    private static final Color GRID = new Color(221, 227, 234);
    private static final Color HEADER_BG = new Color(234, 239, 245);
    private static final Color BLUE = new Color(0, 142, 255);
    private static final DecimalFormat NUM_FMT = new DecimalFormat("#,##0.##");

    private final DefaultTableModel model;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTable table;
    private final JTextField txtSearch = new JTextField(18);
    private final JLabel lblStatus = new JLabel("Đang tải quy đổi đơn vị tính...");
    private final List<Integer> rowIds = new ArrayList<>();

    private record ItemOption(int id, String label) { @Override public String toString() { return label; } }

    public HeThongQuyDoiDonViPanel(Runnable onClose) {
        super(new BorderLayout());
        setBackground(Color.WHITE);

        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setBackground(new Color(235, 241, 247));
        top.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(189, 202, 215)),
                new EmptyBorder(4, 10, 4, 8)));

        JLabel lblTitle = new JLabel("Quy Đổi Đơn Vị Tính (Thuốc & Vật Tư)");
        lblTitle.setFont(UngDungPhongChu.BODY_BOLD);
        lblTitle.setForeground(new Color(35, 43, 53));

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        rightActions.setOpaque(false);
        txtSearch.setFont(UngDungPhongChu.SMALL);
        txtSearch.putClientProperty("JTextField.placeholderText", "Lọc theo tên thuốc / đơn vị...");

        JButton btnAdd = new JButton("+ Thêm Quy Đổi");
        btnAdd.setFont(UngDungPhongChu.SMALL);
        btnAdd.addActionListener(e -> addConversionDialog());

        JButton btnDelete = new JButton("Xóa");
        btnDelete.setFont(UngDungPhongChu.SMALL);
        btnDelete.setForeground(new Color(175, 30, 20));
        btnDelete.addActionListener(e -> deleteSelected());

        JButton btnRefresh = new JButton("Làm mới");
        btnRefresh.setFont(UngDungPhongChu.SMALL);
        btnRefresh.addActionListener(e -> loadDataAsync());

        JButton btnClose = new JButton("✕ Đóng");
        btnClose.setFont(UngDungPhongChu.SMALL);
        btnClose.addActionListener(e -> onClose.run());

        rightActions.add(new JLabel("Tìm:"));
        rightActions.add(txtSearch);
        rightActions.add(btnAdd);
        rightActions.add(btnDelete);
        rightActions.add(btnRefresh);
        rightActions.add(btnClose);
        top.add(lblTitle, BorderLayout.WEST);
        top.add(rightActions, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        String[] cols = {"STT", "Mã Hàng", "Tên Thuốc / Vật Tư", "ĐV Cơ Bản", "ĐV Quy Đổi", "Tỷ Lệ Quy Đổi", "Giá Bán Quy Đổi (VNĐ)"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setFont(UngDungPhongChu.BODY);
        table.setRowHeight(24);
        table.setShowGrid(true);
        table.setGridColor(GRID);
        table.setSelectionBackground(BLUE);
        table.setSelectionForeground(Color.WHITE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 26));
        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, false, false, r, c);
                setFont(UngDungPhongChu.BODY_BOLD);
                setHorizontalAlignment(SwingConstants.CENTER);
                setBackground(HEADER_BG);
                setBorder(new MatteBorder(0, 0, 1, 1, GRID));
                return this;
            }
        });
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, s, false, r, c);
                setFont(UngDungPhongChu.BODY);
                setBorder(new EmptyBorder(0, 6, 0, 6));
                setHorizontalAlignment(c == 0 ? SwingConstants.CENTER : (c >= 5 ? SwingConstants.RIGHT : SwingConstants.LEFT));
                if (!s) {
                    setBackground(r % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                    setForeground(Color.BLACK);
                }
                return this;
            }
        });

        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filter(); }
            @Override public void removeUpdate(DocumentEvent e) { filter(); }
            @Override public void changedUpdate(DocumentEvent e) { filter(); }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(null);
        add(scroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(new Color(246, 248, 251));
        footer.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(211, 219, 228)),
                new EmptyBorder(3, 10, 3, 10)));
        lblStatus.setFont(UngDungPhongChu.SMALL);
        lblStatus.setForeground(new Color(35, 70, 110));
        footer.add(lblStatus, BorderLayout.WEST);
        add(footer, BorderLayout.SOUTH);

        loadDataAsync();
    }

    // Lọc
    private void filter() {
        String kw = txtSearch.getText() == null ? "" : txtSearch.getText().trim();
        sorter.setRowFilter(kw.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(kw)));
    }

    // Tải dữ liệu bất đồng bộ
    private void loadDataAsync() {
        lblStatus.setText("Đang tải quy đổi đơn vị tính...");
        new SwingWorker<List<Object[]>, Void>() {
            final List<Integer> loadedIds = new ArrayList<>();
            @Override protected List<Object[]> doInBackground() throws Exception {
                List<Object[]> rows = new ArrayList<>();
                int stt = 1;
                for (var row : QuyDoiDonViRepository.load()) {
                    loadedIds.add(row.id());
                    rows.add(new Object[]{stt++, row.code(), row.name(), row.baseUnit(), row.unit(),
                            row.ratio() != null ? NUM_FMT.format(row.ratio()) : "1",
                            row.price() != null ? NUM_FMT.format(row.price()) : "0"});
                }
                return rows;
            }
            @Override protected void done() {
                try {
                    List<Object[]> rows = get();
                    rowIds.clear();
                    rowIds.addAll(loadedIds);
                    model.setRowCount(0);
                    for (Object[] r : rows) model.addRow(r);
                    lblStatus.setText("Tổng số cấu hình quy đổi: " + rows.size());
                } catch (Exception ex) {
                    lblStatus.setText("Lỗi tải dữ liệu quy đổi: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Thêm quy đổi đơn vị hộp thoại
    private void addConversionDialog() {
        List<ItemOption> items;
        try {
            items = QuyDoiDonViRepository.loadItems().stream()
                    .map(item -> new ItemOption(item.id(), item.code() + " - " + item.name() + " (" + item.baseUnit() + ")"))
                    .toList();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Không tải được danh mục thuốc/vật tư: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (items.isEmpty()) return;

        JComboBox<ItemOption> cboItem = new JComboBox<>(items.toArray(new ItemOption[0]));
        JTextField txtUnit = new JTextField("Hộp");
        JTextField txtRatio = new JTextField("10");
        JTextField txtPrice = new JTextField("0");

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 6));
        form.add(new JLabel("Thuốc / Vật tư (*):")); form.add(cboItem);
        form.add(new JLabel("Tên đơn vị quy đổi (*):")); form.add(txtUnit);
        form.add(new JLabel("Tỷ lệ (= ? ĐV cơ bản):")); form.add(txtRatio);
        form.add(new JLabel("Giá bán theo ĐV quy đổi:")); form.add(txtPrice);

        if (JOptionPane.showConfirmDialog(this, form, "Thêm Quy Đổi Đơn Vị Tính", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION)
            return;

        try {
            ItemOption opt = (ItemOption) cboItem.getSelectedItem();
            String unit = txtUnit.getText().trim();
            BigDecimal ratio = new BigDecimal(txtRatio.getText().trim().replace(",", ""));
            BigDecimal price = new BigDecimal(txtPrice.getText().trim().replace(",", ""));
            if (unit.isEmpty() || ratio.signum() <= 0) throw new IllegalArgumentException("Đơn vị hoặc tỷ lệ quy đổi không hợp lệ.");
            var auth = KhamBenhPhienNguCanh.current();
            int empId = auth != null ? auth.employeeId() : 1;

            QuyDoiDonViRepository.add(opt.id(), unit, ratio, price, empId);
            loadDataAsync();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Không thêm được quy đổi: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Xóa đang chọn
    private void deleteSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) { JOptionPane.showMessageDialog(this, "Chọn một dòng quy đổi để xóa."); return; }
        int id = rowIds.get(table.convertRowIndexToModel(viewRow));
        if (JOptionPane.showConfirmDialog(this, "Xác nhận xóa cấu hình quy đổi này?", "Xóa Quy Đổi", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION)
            return;
        try {
            QuyDoiDonViRepository.delete(id);
            loadDataAsync();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Không xóa được quy đổi: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }
}
