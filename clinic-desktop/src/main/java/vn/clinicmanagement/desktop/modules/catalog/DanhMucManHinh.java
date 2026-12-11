package vn.clinicmanagement.desktop.modules.catalog;

import vn.clinicmanagement.application.catalog.DanhMucCongKetNoi;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhManHinh;
import vn.clinicmanagement.desktop.core.components.CoKieuBang;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.inventory.TuTrucThanhCongCu;
import vn.clinicmanagement.desktop.modules.catalog.components.DanhMucBieuTuong;
import vn.clinicmanagement.desktop.modules.catalog.components.DanhMucCayPanel;
import vn.clinicmanagement.application.catalog.DanhMucDuLieuDichVu;
import vn.clinicmanagement.desktop.modules.pharmacy.components.NhaThuocBieuTuong;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/** Phân hệ Quản Lý Danh Mục Dùng Chung. */
public class DanhMucManHinh extends CoSoManHinhManHinh {

    public static final String[] CATEGORY_NAMES = {
            "ICD-10 (Bệnh tật BYT)",
            "Dịch vụ Kỹ thuật & Viện phí",
            "Thuốc & Dược phẩm",
            "Phòng khám & Khoa phòng"
    };

    public static final String[][] COLUMN_HEADERS = {
            {"Mã ICD-10", "Tên Bệnh Theo BYT", "Chương Bệnh / Mô Tả", "Trạng Thái"},
            {"Mã Dịch Vụ", "Tên Dịch Vụ", "Loại Dịch Vụ", "Đơn Giá (VNĐ)", "Giá BHYT (VNĐ)", "Trạng Thái"},
            {"Mã Thuốc", "Tên Thuốc / Mặt Hàng", "Hoạt Chất", "Hàm Lượng", "Đơn Vị", "Giá Bán (VNĐ)", "Trạng Thái"},
            {"Mã Phòng", "Tên Phòng Khám", "Tên Khoa", "Vị Trí", "Trạng Thái"}
    };

    private final DanhMucDuLieuDichVu dataService;
    private final AtomicInteger inFlightWorkers = new AtomicInteger(0);
    private final AtomicLong viewSessionEpoch = new AtomicLong(0);

    private DanhMucCayPanel treePanel;
    private JComboBox<String> categorySwitcher;
    private JTextField searchField;
    private DefaultTableModel tableModel;
    private CoKieuBang table;
    private JLabel lblStatus;
    private JButton btnAdd;
    private JButton btnEdit;
    private JButton btnLock;
    private JButton btnRefresh;
    private JSplitPane splitPane;

    private int currentCategoryIndex = 0;
    private boolean useDatabase = false;
    private boolean suppressDialogs = false;
    private boolean isSwitchingCategory = false;

    public DanhMucManHinh() {
        this(DanhMucGhepNoiGoc.getInstance(), !GraphicsEnvironment.isHeadless());
    }

    public DanhMucManHinh(DanhMucGhepNoiGoc.Services services) {
        this(services, !GraphicsEnvironment.isHeadless());
    }

    public DanhMucManHinh(DanhMucGhepNoiGoc.Services services, boolean useDatabase) {
        this(services, useDatabase ? DanhMucGhepNoiGoc.createDefaultCatalogPort() : null, useDatabase);
    }

    public DanhMucManHinh(DanhMucGhepNoiGoc.Services services, DanhMucCongKetNoi catalogPort, boolean useDatabase) {
        super("catalog", "Quản Lý Danh Mục", "📑");
        Objects.requireNonNull(services, "services");
        this.useDatabase = useDatabase && !GraphicsEnvironment.isHeadless() && catalogPort != null;
        this.dataService = DanhMucGhepNoiGoc.createDataService(services, catalogPort);
        initUI();
        selectCategory(0);
    }

    public void setUseDatabase(boolean useDatabase) {
        this.useDatabase = useDatabase && !GraphicsEnvironment.isHeadless();
    }

    public boolean isUseDatabase() { return useDatabase; }
    public void setSuppressDialogs(boolean suppressDialogs) { this.suppressDialogs = suppressDialogs; }
    public boolean isSuppressDialogs() { return suppressDialogs; }

    private boolean isModalDialogAllowed() {
        if (suppressDialogs || GraphicsEnvironment.isHeadless()) return false;
        String surefire = System.getProperty("surefire.test.class.path");
        return surefire == null || surefire.isBlank();
    }

    private boolean isDatabaseAllowed() {
        if (!useDatabase || GraphicsEnvironment.isHeadless()) return false;
        String surefire = System.getProperty("surefire.test.class.path");
        return surefire == null || surefire.isBlank();
    }

    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setPreferredSize(new Dimension(0, 58));
        toolbar.setBackground(new Color(235, 241, 247));
        toolbar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(189, 202, 215)));

        JPanel leftTools = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 2));
        leftTools.setOpaque(false);

        JButton btnMenu = DanhMucBieuTuong.createRibbonButton("Menu", NhaThuocBieuTuong.createMenuIcon(), 54);
        btnMenu.addActionListener(e -> {
            if (treePanel != null && splitPane != null) {
                boolean nextVisible = treePanel.toggleTreeVisibility();
                splitPane.setDividerLocation(nextVisible ? 260 : 0);
            }
        });

        btnRefresh = DanhMucBieuTuong.createRibbonButton("Làm Mới", DanhMucBieuTuong.createRefreshIcon(), 68);
        btnAdd = DanhMucBieuTuong.createRibbonButton("Thêm Mới", NhaThuocBieuTuong.createPlusIcon(), 76);
        btnEdit = DanhMucBieuTuong.createRibbonButton("Sửa", DanhMucBieuTuong.createEditIcon(), 56);
        btnLock = DanhMucBieuTuong.createRibbonButton("Khóa", DanhMucBieuTuong.createLockIcon(), 58);

        btnRefresh.addActionListener(e -> refreshData());
        btnAdd.addActionListener(e -> onAddNewClicked());
        btnEdit.addActionListener(e -> onEditClicked());
        btnLock.addActionListener(e -> onLockClicked());

        leftTools.add(btnMenu);
        leftTools.add(btnRefresh);
        leftTools.add(btnAdd);
        leftTools.add(btnEdit);
        leftTools.add(btnLock);
        toolbar.add(leftTools, BorderLayout.WEST);
        add(toolbar, BorderLayout.NORTH);

        treePanel = new DanhMucCayPanel(CATEGORY_NAMES, this::selectCategory);
        categorySwitcher = new JComboBox<>(CATEGORY_NAMES);
        categorySwitcher.addActionListener(e -> {
            if (isSwitchingCategory) return;
            int selected = categorySwitcher.getSelectedIndex();
            if (selected >= 0 && selected != currentCategoryIndex) selectCategory(selected);
        });

        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBackground(Color.WHITE);
        rightPanel.add(buildSearchBar(), BorderLayout.NORTH);

        tableModel = new DefaultTableModel(COLUMN_HEADERS[0], 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new CoKieuBang(tableModel);
        table.setFillsViewportHeight(true);
        installTableContextMenu();

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(null);
        tableScroll.getViewport().setBackground(Color.WHITE);
        rightPanel.add(tableScroll, BorderLayout.CENTER);

        splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, treePanel, rightPanel);
        splitPane.setDividerSize(2);
        splitPane.setDividerLocation(260);
        splitPane.setBorder(null);
        splitPane.setContinuousLayout(true);
        splitPane.setResizeWeight(0.1875);
        add(splitPane, BorderLayout.CENTER);

        add(buildFooter(), BorderLayout.SOUTH);

        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control F"), "focusSearch");
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("meta F"), "focusSearch");
        getActionMap().put("focusSearch", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                searchField.requestFocusInWindow();
                searchField.selectAll();
            }
        });
    }

    private JPanel buildSearchBar() {
        JPanel searchBar = new JPanel(new BorderLayout());
        searchBar.setBackground(new Color(255, 255, 204));
        searchBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(221, 227, 234)));
        searchBar.setPreferredSize(new Dimension(0, 26));

        searchField = new JTextField();
        searchField.setFont(UngDungPhongChu.BODY);
        searchField.setBackground(new Color(255, 255, 204));
        searchField.setBorder(new EmptyBorder(0, 10, 0, 5));
        searchField.putClientProperty("JTextField.placeholderText", "Tìm kiếm (Ctrl+F)");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { triggerSearch(); }
            @Override public void removeUpdate(DocumentEvent e) { triggerSearch(); }
            @Override public void changedUpdate(DocumentEvent e) { triggerSearch(); }
        });

        JButton btnFind = new JButton(TuTrucThanhCongCu.scaled(NhaThuocBieuTuong.createSearchIcon(), 18));
        btnFind.setPreferredSize(new Dimension(28, 26));
        btnFind.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(222, 220, 170)));
        btnFind.setContentAreaFilled(false);
        btnFind.setFocusPainted(false);
        btnFind.addActionListener(e -> triggerSearch());

        searchBar.add(searchField, BorderLayout.CENTER);
        searchBar.add(btnFind, BorderLayout.EAST);
        return searchBar;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(new Color(246, 248, 251));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(211, 219, 228)),
                new EmptyBorder(0, 8, 0, 8)));
        footer.setPreferredSize(new Dimension(0, 24));
        lblStatus = new JLabel("Đang tải dữ liệu...");
        lblStatus.setFont(UngDungPhongChu.SMALL);
        lblStatus.setForeground(new Color(71, 85, 105));
        footer.add(lblStatus, BorderLayout.CENTER);
        return footer;
    }

    private void installTableContextMenu() {
        JPopupMenu contextMenu = new JPopupMenu();
        JMenuItem miAdd = new JMenuItem("Thêm Mới");
        JMenuItem miEdit = new JMenuItem("Sửa");
        JMenuItem miLock = new JMenuItem("Khóa / Mở khóa");
        JMenuItem miRefresh = new JMenuItem("Làm Mới");

        miAdd.addActionListener(e -> onAddNewClicked());
        miEdit.addActionListener(e -> onEditClicked());
        miLock.addActionListener(e -> onLockClicked());
        miRefresh.addActionListener(e -> refreshData());

        contextMenu.add(miAdd);
        contextMenu.add(miEdit);
        contextMenu.add(miLock);
        contextMenu.addSeparator();
        contextMenu.add(miRefresh);

        table.addMouseListener(new MouseAdapter() {
            private void maybeShowPopup(MouseEvent e) {
                if (!e.isPopupTrigger()) return;
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0 && row < table.getRowCount()) {
                    table.setRowSelectionInterval(row, row);
                    String status = String.valueOf(tableModel.getValueAt(row, tableModel.getColumnCount() - 1));
                    miLock.setText("Hoạt động".equalsIgnoreCase(status) ? "Khóa mục này" : "Mở khóa mục này");
                    miEdit.setEnabled(true);
                    miLock.setEnabled(true);
                } else {
                    miLock.setText("Khóa / Mở khóa");
                    miEdit.setEnabled(false);
                    miLock.setEnabled(false);
                }
                contextMenu.show(e.getComponent(), e.getX(), e.getY());
            }
            @Override public void mousePressed(MouseEvent e) { maybeShowPopup(e); }
            @Override public void mouseReleased(MouseEvent e) { maybeShowPopup(e); }
        });
    }

    private void triggerSearch() {
        loadDataAsync(searchField != null ? searchField.getText().trim() : "");
    }

    public void selectCategory(int index) {
        if (index < 0 || index >= CATEGORY_NAMES.length || isSwitchingCategory) return;
        isSwitchingCategory = true;
        try {
            this.currentCategoryIndex = index;
            if (treePanel != null) treePanel.setSelectedCategory(index);
            if (categorySwitcher != null && categorySwitcher.getSelectedIndex() != index) {
                categorySwitcher.setSelectedIndex(index);
            }
            tableModel.setDataVector(new Object[0][0], COLUMN_HEADERS[index]);
            if (btnAdd != null) {
                btnAdd.setText(switch (index) {
                    case 0 -> "➕ Thêm Mã Bệnh";
                    case 1 -> "➕ Thêm Dịch Vụ";
                    case 2 -> "➕ Thêm Thuốc Mới";
                    default -> "➕ Thêm Phòng Mới";
                });
            }
            if (searchField != null) searchField.setText("");
            loadDataAsync("");
        } finally {
            isSwitchingCategory = false;
        }
    }

    @Override
    public void refreshData() {
        triggerSearch();
    }

    public void loadDataAsync(String keyword) {
        final long epoch = viewSessionEpoch.incrementAndGet();
        inFlightWorkers.incrementAndGet();
        final int category = this.currentCategoryIndex;
        if (lblStatus != null) {
            lblStatus.setText("Đang tra cứu dữ liệu " + CATEGORY_NAMES[category] + "...");
        }

        if (!isDatabaseAllowed()) {
            try {
                applyRows(dataService.fetchRows(category, keyword, false), category);
            } finally {
                inFlightWorkers.decrementAndGet();
            }
            return;
        }

        new SwingWorker<List<Object[]>, Void>() {
            @Override protected List<Object[]> doInBackground() { return dataService.fetchRows(category, keyword, true); }
            @Override protected void done() {
                inFlightWorkers.decrementAndGet();
                if (epoch != viewSessionEpoch.get()) return;
                try {
                    applyRows(get(), category);
                } catch (Exception ex) {
                    if (lblStatus != null) lblStatus.setText("Lỗi khi tải dữ liệu: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void applyRows(List<Object[]> rows, int category) {
        tableModel.setRowCount(0);
        for (Object[] row : rows) tableModel.addRow(row);
        if (lblStatus != null) {
            lblStatus.setText("Tổng số: " + rows.size() + " bản ghi | Danh mục: " + CATEGORY_NAMES[category]);
        }
    }

    public boolean addNewRecord(String... params) {
        boolean ok = dataService.addRecord(currentCategoryIndex, useDatabase, params);
        if (ok) refreshData();
        return ok;
    }

    public boolean updateSelectedStatus(boolean active) {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) return false;
        String code = String.valueOf(tableModel.getValueAt(selectedRow, 0));
        dataService.updateStatus(currentCategoryIndex, code, active, useDatabase);
        refreshData();
        return true;
    }

    private void onAddNewClicked() {
        if (!isModalDialogAllowed()) return;
        switch (currentCategoryIndex) {
            case 0 -> {
                String maICD = JOptionPane.showInputDialog(this, "Nhập Mã ICD-10 (VD: A00):", "Thêm Mã Bệnh ICD-10", JOptionPane.PLAIN_MESSAGE);
                if (maICD != null && !maICD.isBlank()) {
                    String tenBenh = JOptionPane.showInputDialog(this, "Nhập Tên Bệnh:", "Tên Bệnh BYT", JOptionPane.PLAIN_MESSAGE);
                    if (tenBenh != null && !tenBenh.isBlank()) addNewRecord(maICD, tenBenh, "");
                }
            }
            case 1 -> {
                String maDV = JOptionPane.showInputDialog(this, "Nhập Mã Dịch Vụ:", "Thêm Dịch Vụ Kỹ Thuật", JOptionPane.PLAIN_MESSAGE);
                if (maDV != null && !maDV.isBlank()) {
                    String tenDV = JOptionPane.showInputDialog(this, "Nhập Tên Dịch Vụ:", "Tên Dịch Vụ", JOptionPane.PLAIN_MESSAGE);
                    String donGia = JOptionPane.showInputDialog(this, "Nhập Đơn Giá (VNĐ):", "100000");
                    if (tenDV != null && !tenDV.isBlank()) {
                        addNewRecord(maDV, tenDV, "DICH_VU_KY_THUAT", donGia != null ? donGia : "0", "0");
                    }
                }
            }
            case 2 -> {
                String maThuoc = JOptionPane.showInputDialog(this, "Nhập Mã Thuốc (VD: MED-01):", "Thêm Thuốc Mới", JOptionPane.PLAIN_MESSAGE);
                if (maThuoc != null && !maThuoc.isBlank()) {
                    String tenThuoc = JOptionPane.showInputDialog(this, "Nhập Tên Biệt Dược / Thuốc:", "Tên Thuốc", JOptionPane.PLAIN_MESSAGE);
                    String hoatChat = JOptionPane.showInputDialog(this, "Nhập Hoạt Chất:", "Hoạt Chất", JOptionPane.PLAIN_MESSAGE);
                    String giaBan = JOptionPane.showInputDialog(this, "Nhập Giá Bán (VNĐ):", "5000");
                    if (tenThuoc != null && !tenThuoc.isBlank()) {
                        addNewRecord(maThuoc, tenThuoc, hoatChat != null ? hoatChat : "", "", "Viên", giaBan != null ? giaBan : "0");
                    }
                }
            }
            case 3 -> {
                String maPhong = JOptionPane.showInputDialog(this, "Nhập Mã Phòng (VD: PK-301):", "Thêm Phòng Khám", JOptionPane.PLAIN_MESSAGE);
                if (maPhong != null && !maPhong.isBlank()) {
                    String tenPhong = JOptionPane.showInputDialog(this, "Nhập Tên Phòng Khám:", "Tên Phòng", JOptionPane.PLAIN_MESSAGE);
                    String viTri = JOptionPane.showInputDialog(this, "Vị trí / Tầng:", "Tầng 1");
                    if (tenPhong != null && !tenPhong.isBlank()) {
                        addNewRecord(maPhong, tenPhong, "1", viTri != null ? viTri : "Tầng 1");
                    }
                }
            }
        }
    }

    private void onEditClicked() {
        if (!isModalDialogAllowed()) return;
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn dòng cần sửa trên bảng.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(this, "Tính năng chỉnh sửa chi tiết đang mở cho quản trị viên.", "Cập nhật", JOptionPane.INFORMATION_MESSAGE);
    }

    private void onLockClicked() {
        if (!isModalDialogAllowed()) return;
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn dòng cần khóa / mở khóa.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String status = String.valueOf(tableModel.getValueAt(row, tableModel.getColumnCount() - 1));
        updateSelectedStatus(!"Hoạt động".equalsIgnoreCase(status));
    }

    public CoKieuBang getTable() { return table; }
    public DefaultTableModel getTableModel() { return tableModel; }
    public String getCurrentCategory() { return CATEGORY_NAMES[currentCategoryIndex]; }
    public int getCurrentCategoryIndex() { return currentCategoryIndex; }
    public JTextField getSearchField() { return searchField; }
    public JComboBox<String> getCategorySwitcher() { return categorySwitcher; }
    public JButton getBtnAdd() { return btnAdd; }
    public JButton getBtnEdit() { return btnEdit; }
    public JButton getBtnLock() { return btnLock; }
    public JButton getBtnRefresh() { return btnRefresh; }
    public int getInFlightWorkersCount() { return inFlightWorkers.get(); }

    public void search(String text) {
        if (searchField != null) searchField.setText(text);
        loadDataAsync(text);
    }
}
