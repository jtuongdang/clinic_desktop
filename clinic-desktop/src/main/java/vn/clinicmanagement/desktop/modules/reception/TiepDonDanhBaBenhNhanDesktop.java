package vn.clinicmanagement.desktop.modules.reception;

import vn.clinicmanagement.infrastructure.persistence.reception.TiepDonThongTinRepository;

import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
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
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Màn hình Danh Sách Bệnh Nhân (Danh bạ hồ sơ bệnh nhân dùng chung tại quầy tiếp đón).
 */
public final class TiepDonDanhBaBenhNhanDesktop extends CoSoManHinhDesktop {

    private static final Color TOOLBAR_BG = new Color(235, 241, 247);
    private static final Color HEADER_BG = new Color(234, 239, 245);
    private static final Color GRID = new Color(221, 227, 234);

    private final JTextField txtSearch = new JTextField();
    private final DefaultTableModel model;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTable table;
    private final JLabel lblStatus = new JLabel("Đang tải danh sách bệnh nhân...");

    public TiepDonDanhBaBenhNhanDesktop() {
        super("reception-patients", "Danh Sách Bệnh Nhân", "👥");
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setBackground(TOOLBAR_BG);
        toolbar.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(189, 202, 215)),
                new EmptyBorder(8, 10, 8, 10)));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton btnRefresh = new JButton("Làm Mới");
        btnRefresh.setFont(UngDungPhongChu.BODY_BOLD);
        btnRefresh.addActionListener(e -> loadPatientsAsync());

        JButton btnEdit = new JButton("Cập Nhật Liên Hệ");
        btnEdit.setFont(UngDungPhongChu.BODY);
        btnEdit.addActionListener(e -> editSelectedPatient());

        actions.add(btnRefresh);
        actions.add(btnEdit);

        JLabel lblTitle = new JLabel("DANH SÁCH BỆNH NHÂN", SwingConstants.RIGHT);
        lblTitle.setFont(UngDungPhongChu.SECTION);
        lblTitle.setForeground(new Color(139, 20, 20));
        toolbar.add(actions, BorderLayout.WEST);
        toolbar.add(lblTitle, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(Color.WHITE);

        JPanel searchBar = new JPanel(new BorderLayout());
        searchBar.setBackground(new Color(255, 255, 204));
        searchBar.setBorder(new MatteBorder(0, 0, 1, 0, GRID));
        searchBar.setPreferredSize(new Dimension(0, 28));
        txtSearch.setFont(UngDungPhongChu.BODY);
        txtSearch.setBackground(new Color(255, 255, 204));
        txtSearch.setBorder(new EmptyBorder(0, 10, 0, 8));
        txtSearch.putClientProperty("JTextField.placeholderText", "Tìm theo Mã BN, Họ tên, CCCD, SĐT, Thẻ BHYT...");
        searchBar.add(txtSearch, BorderLayout.CENTER);
        center.add(searchBar, BorderLayout.NORTH);

        String[] cols = {"ID", "Mã BN", "Họ Tên", "Ngày Sinh", "Giới Tính", "CCCD", "Điện Thoại", "Số Thẻ BHYT", "Địa Chỉ", "Người Liên Hệ", "SĐT Liên Hệ", "Lượt Khám"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setFont(UngDungPhongChu.BODY);
        table.setRowHeight(26);
        table.setShowGrid(true);
        table.setGridColor(GRID);
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(new Color(0, 142, 255));
        table.setSelectionForeground(Color.WHITE);
        table.getTableHeader().setPreferredSize(new Dimension(0, 26));
        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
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
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) editSelectedPatient();
            }
        });

        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(null);
        center.add(scroll, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(new Color(246, 248, 251));
        footer.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(211, 219, 228)),
                new EmptyBorder(4, 10, 4, 10)));
        lblStatus.setFont(UngDungPhongChu.SMALL);
        footer.add(lblStatus, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);

        loadPatientsAsync();
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        loadPatientsAsync();
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void applyFilter() {
        String text = txtSearch.getText();
        if (text == null || text.trim().isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(text.trim())));
        }
    }

    // Tải danh sách bệnh nhân bất đồng bộ
    private void loadPatientsAsync() {
        lblStatus.setText("Đang tải danh bạ bệnh nhân...");
        new SwingWorker<List<Object[]>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<Object[]> doInBackground() throws Exception {
                return TiepDonThongTinRepository.loadPatients();
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    List<Object[]> rows = get();
                    model.setRowCount(0);
                    for (Object[] r : rows) model.addRow(r);
                    lblStatus.setText("Hiển thị " + rows.size() + " hồ sơ bệnh nhân gần nhất. Nhấp đúp dòng để cập nhật liên hệ.");
                } catch (Exception ex) {
                    lblStatus.setText("Không tải được danh sách bệnh nhân: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Sửa đang chọn bệnh nhân
    private void editSelectedPatient() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0 || GraphicsEnvironment.isHeadless()) return;
        int row = table.convertRowIndexToModel(viewRow);
        int patientId = (int) model.getValueAt(row, 0);
        String name = Objects.toString(model.getValueAt(row, 2), "");
        JTextField txtPhone = new JTextField(Objects.toString(model.getValueAt(row, 6), ""));
        JTextField txtAddr = new JTextField(Objects.toString(model.getValueAt(row, 8), ""));
        JTextField txtRelName = new JTextField(Objects.toString(model.getValueAt(row, 9), ""));
        JTextField txtRelPhone = new JTextField(Objects.toString(model.getValueAt(row, 10), ""));

        JPanel form = new JPanel(new GridLayout(4, 2, 8, 8));
        form.add(new JLabel("Điện thoại BN:")); form.add(txtPhone);
        form.add(new JLabel("Địa chỉ:")); form.add(txtAddr);
        form.add(new JLabel("Người liên hệ:")); form.add(txtRelName);
        form.add(new JLabel("SĐT người liên hệ:")); form.add(txtRelPhone);

        if (JOptionPane.showConfirmDialog(this, form, "Cập nhật liên hệ - " + name, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        new SwingWorker<Void, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected Void doInBackground() throws Exception {
                TiepDonThongTinRepository.saveContact(patientId, txtPhone.getText().trim(), txtAddr.getText().trim(),
                        txtRelName.getText().trim(), txtRelPhone.getText().trim());
                return null;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                loadPatientsAsync();
            }
        }.execute();
    }
}
