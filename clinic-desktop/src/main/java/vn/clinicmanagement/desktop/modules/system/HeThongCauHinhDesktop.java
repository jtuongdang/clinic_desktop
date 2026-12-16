package vn.clinicmanagement.desktop.modules.system;
import vn.clinicmanagement.desktop.modules.system.views.HeThongThamSoView;
import vn.clinicmanagement.desktop.modules.system.views.HeThongThamSoLuongView;
import vn.clinicmanagement.desktop.modules.system.views.HeThongPhanQuyenView;
import vn.clinicmanagement.desktop.modules.system.views.HeThongGiamSatPhienView;
import vn.clinicmanagement.desktop.modules.system.views.HeThongDanhMucQuanTriView;
import vn.clinicmanagement.desktop.modules.system.components.HeThongCayDieuHuongPanel;

import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.paraclinical.components.LayMauBieuTuong;
import vn.clinicmanagement.desktop.modules.reports.components.BaoCaoBieuTuong;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongRepository;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/**
 * Phân hệ Quản Lý Hệ Thống & Cấu Hình Tham Số / Ma Trận Phân Quyền (HD-INTEG-04).
 * Đồng bộ bố cục, toolbar 58px, bảng màu, lưới bảng và khung chi tiết nội tuyến với màn hình Báo Cáo.
 */
public class HeThongCauHinhDesktop extends CoSoManHinhDesktop {

    private static final Color TOOLBAR_BG = new Color(235, 241, 247);
    private static final Color TOOLBAR_BORDER = new Color(189, 202, 215);
    private static final Color HEADER_BG = new Color(234, 239, 245);
    private static final Color GRID = new Color(221, 227, 234);
    private static final Color BLUE = new Color(0, 142, 255);

    private final IHeThongRepository systemRepository;
    private final Runnable serviceListOpener;
    private final AtomicInteger inFlightWorkers = new AtomicInteger(0);

    private JTextField txtSearch;
    private JTable configTable;
    private DefaultTableModel tableModel;
    private TableRowSorter<DefaultTableModel> rowSorter;
    private JList<String> categoryList;
    private boolean syncingCategorySelection;
    private JPanel parameterToolbar;
    private JButton btnSaveParameter;
    private JButton btnEditParameter;
    private JButton btnRefreshParameter;
    private JButton btnOpenSelected;
    private JButton btnCollapseDetail;
    private JLabel lblFooterStatus;
    private JTableHeader defaultHeader;

    private final JPanel rightContainer = new JPanel(new BorderLayout());
    private final JPanel mainCatalogArea = new JPanel(new BorderLayout());
    private JSplitPane detailSplit;
    private int lastDetailDivider = -1;

    private List<String> activeTreeItemFilter = List.of();
    private HeThongCayDieuHuongPanel navigationTreePanel;
    private HeThongGiamSatPhienView monitorView;
    private HeThongPhanQuyenView permissionView;
    private HeThongThamSoView parameterView;
    private HeThongThamSoLuongView payrollPolicyView;
    private HeThongDanhMucQuanTriView managementView;

    public HeThongCauHinhDesktop() {
        this(resolveDefaultSystemRepository());
    }

    public HeThongCauHinhDesktop(IHeThongRepository systemRepository) {
        this(systemRepository, null);
    }

    public HeThongCauHinhDesktop(IHeThongRepository systemRepository, Runnable serviceListOpener) {
        super("system", "Quản Lý Hệ Thống", "⚙️");
        this.serviceListOpener = serviceListOpener;
        this.systemRepository = systemRepository != null ? systemRepository : resolveDefaultSystemRepository();
        buildUI();
    }

    // Xác định mặc định hệ thống kho dữ liệu
    private static IHeThongRepository resolveDefaultSystemRepository() {
        try {
            JdbcGiaoDichQuanLy txMgr = new JdbcGiaoDichQuanLy();
            JdbcConnectionProvider provider = new JdbcConnectionProvider(txMgr);
            return new HeThongRepository(provider);
        } catch (Throwable ignored) {
            return new InMemorySystemRepository();
        }
    }

    // Dựng các thành phần hiển thị trên giao diện
    private void buildUI() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        parameterToolbar = buildTopToolbar();
        add(parameterToolbar, BorderLayout.NORTH);

        String[] categories = {
                "Cấu Hình Hệ Thống",
                "Quản Lý Hệ Thống",
                "Công Cụ Quản Trị Hệ Thống",
                "Giám Sát Phiên Đăng Nhập",
                "Giám Sát Phiên Thao Tác",
                "Giám Sát Phiên Làm Việc",
                "Cấu Hình Tham Số Lương"
        };
        categoryList = new JList<>(categories);
        navigationTreePanel = new HeThongCayDieuHuongPanel(
                HeThongDanhMucQuanTriView.RAW_MANAGEMENT_DATA.length,
                this::selectTreeCategory);
        JScrollPane treeWrap = new JScrollPane(navigationTreePanel);
        treeWrap.setBorder(BorderFactory.createEmptyBorder());
        treeWrap.getViewport().setBackground(Color.WHITE);
        treeWrap.setMinimumSize(new Dimension(220, 0));

        tableModel = new DefaultTableModel();
        configTable = new JTable(tableModel) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D canvas = (Graphics2D) graphics.create();
                canvas.setColor(GRID);
                int start = getRowCount() * getRowHeight();
                for (int y = start; y < getHeight(); y += getRowHeight()) {
                    canvas.drawLine(0, y, getWidth(), y);
                }
                int x = 0;
                for (int col = 0; col < getColumnCount(); col++) {
                    x += getColumnModel().getColumn(col).getWidth();
                    canvas.drawLine(x, start, x, getHeight());
                }
                canvas.dispose();
            }
        };
        configTable.setFont(UngDungPhongChu.BODY);
        configTable.setRowHeight(24);
        configTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        configTable.setShowGrid(true);
        configTable.setGridColor(GRID);
        configTable.setIntercellSpacing(new Dimension(1, 1));
        configTable.setFillsViewportHeight(true);
        configTable.setSelectionBackground(BLUE);
        configTable.setSelectionForeground(Color.WHITE);

        defaultHeader = configTable.getTableHeader();
        defaultHeader.setReorderingAllowed(false);
        defaultHeader.setPreferredSize(new Dimension(0, 26));
        defaultHeader.setDefaultRenderer(new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, false, false, r, c);
                setFont(UngDungPhongChu.BODY_BOLD);
                setBackground(HEADER_BG);
                setForeground(new Color(35, 43, 53));
                setBorder(BorderFactory.createCompoundBorder(
                        new MatteBorder(0, 0, 1, 1, GRID),
                        new EmptyBorder(0, 8, 0, 4)));
                return this;
            }
        });

        rowSorter = new TableRowSorter<>(tableModel);
        configTable.setRowSorter(rowSorter);

        initSubViews();

        JPanel rightNorth = new JPanel(new BorderLayout());
        rightNorth.setBackground(Color.WHITE);
        rightNorth.add(buildSearchBar(), BorderLayout.NORTH);
        rightNorth.add(monitorView.getMonitorBar(), BorderLayout.SOUTH);
        mainCatalogArea.add(rightNorth, BorderLayout.NORTH);

        attachTableInteractions();

        JScrollPane scrollPane = new JScrollPane(configTable);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(Color.WHITE);
        mainCatalogArea.setMinimumSize(new Dimension(0, 120));
        mainCatalogArea.add(scrollPane, BorderLayout.CENTER);

        rightContainer.setMinimumSize(new Dimension());
        rightContainer.add(mainCatalogArea, BorderLayout.CENTER);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, treeWrap, rightContainer);
        splitPane.setDividerLocation(240);
        splitPane.setDividerSize(2);
        splitPane.setBorder(null);
        splitPane.setContinuousLayout(true);
        splitPane.setResizeWeight(0.1875);
        add(splitPane, BorderLayout.CENTER);

        add(buildFooter(), BorderLayout.SOUTH);

        categoryList.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || syncingCategorySelection) return;
            int idx = categoryList.getSelectedIndex();
            String key = switch (idx) {
                case 0 -> "CAT_0";
                case 2 -> "CAT_2";
                case 3 -> "CAT_2_LOGIN";
                case 4 -> "CAT_2_ACTION";
                case 5 -> "CAT_2_WORK";
                default -> "CAT_1_ALL";
            };
            selectTreeCategory(key, idx, List.of());
        });

        categoryList.setSelectedIndex(1);
    }

    // Khởi tạo phụ views
    private void initSubViews() {
        monitorView = new HeThongGiamSatPhienView(
                this, configTable, defaultHeader, txtSearch, inFlightWorkers,
                () -> categoryList != null ? categoryList.getSelectedIndex() : -1,
                this::onSubViewModelReplaced,
                this::showInlineDetail,
                this::hideInlineDetail);
        permissionView = new HeThongPhanQuyenView(
                systemRepository, configTable, defaultHeader, inFlightWorkers, this::onSubViewModelReplaced);
        parameterView = new HeThongThamSoView(
                this, systemRepository, configTable, defaultHeader, inFlightWorkers, this::onSubViewModelReplaced);
        payrollPolicyView = new HeThongThamSoLuongView(
                this, configTable, defaultHeader, inFlightWorkers, this::onSubViewModelReplaced);
        managementView = new HeThongDanhMucQuanTriView(
                this, serviceListOpener, configTable, defaultHeader, this::onSubViewModelReplaced,
                this::showInlineDetail, this::hideInlineDetail);
    }

    // Xử lý sự kiện phụ khung hiển thị mô hình dữ liệu replaced
    private void onSubViewModelReplaced(DefaultTableModel model, TableRowSorter<DefaultTableModel> sorter) {
        this.tableModel = model;
        this.rowSorter = sorter;
    }

    // Dựng nổi bật thanh công cụ
    private JPanel buildTopToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setBackground(TOOLBAR_BG);
        toolbar.setBorder(new MatteBorder(0, 0, 1, 0, TOOLBAR_BORDER));
        toolbar.setPreferredSize(new Dimension(0, 58));

        JPanel leftTools = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 2));
        leftTools.setOpaque(false);

        btnRefreshParameter = toolbarButton(BaoCaoBieuTuong.Kind.REFRESH, "Làm Mới", 74);
        btnRefreshParameter.addActionListener(e -> refreshData());

        btnOpenSelected = toolbarButton(BaoCaoBieuTuong.Kind.LIST, "Mở Chi Tiết", 86);
        btnOpenSelected.addActionListener(e -> openCurrentSelection());

        btnCollapseDetail = toolbarButton(BaoCaoBieuTuong.Kind.UP, "Thu Gọn", 74);
        btnCollapseDetail.setVisible(false);
        btnCollapseDetail.addActionListener(e -> hideInlineDetail());

        leftTools.add(btnRefreshParameter);
        leftTools.add(btnOpenSelected);
        leftTools.add(btnCollapseDetail);

        JPanel rightTools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 6));
        rightTools.setOpaque(false);
        rightTools.setBorder(new EmptyBorder(0, 0, 0, 8));

        btnEditParameter = flatParamButton(LayMauBieuTuong.Kind.FORMULA, "Sửa Giá Trị", false);
        btnEditParameter.addActionListener(e -> {
            if (categoryList != null && categoryList.getSelectedIndex() == 6) {
                payrollPolicyView.onEditClicked();
            } else {
                parameterView.onEditClicked();
            }
        });

        btnSaveParameter = flatParamButton(LayMauBieuTuong.Kind.SAVE, "Lưu Cấu Hình", true);
        btnSaveParameter.addActionListener(e -> {
            if (categoryList != null && categoryList.getSelectedIndex() == 6) {
                payrollPolicyView.onSaveClicked();
            } else {
                parameterView.onSaveClicked();
            }
        });

        JLabel lblModule = new JLabel("QUẢN LÝ HỆ THỐNG");
        lblModule.setFont(UngDungPhongChu.SECTION);
        lblModule.setForeground(new Color(139, 20, 20));
        lblModule.setBorder(new EmptyBorder(0, 10, 0, 4));

        rightTools.add(btnEditParameter);
        rightTools.add(btnSaveParameter);
        rightTools.add(lblModule);

        toolbar.add(leftTools, BorderLayout.WEST);
        toolbar.add(rightTools, BorderLayout.EAST);
        return toolbar;
    }

    // Xử lý thanh công cụ nút bấm
    private static JButton toolbarButton(BaoCaoBieuTuong.Kind kind, String text, int width) {
        JButton b = new JButton(text, new BaoCaoBieuTuong(kind, 22));
        b.setFont(UngDungPhongChu.SMALL);
        b.setForeground(new Color(35, 43, 53));
        b.setHorizontalTextPosition(SwingConstants.CENTER);
        b.setVerticalTextPosition(SwingConstants.BOTTOM);
        b.setIconTextGap(3);
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setBorder(new EmptyBorder(4, 6, 4, 6));
        b.setPreferredSize(new Dimension(width, 52));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { b.setOpaque(true); b.setBackground(new Color(220, 232, 245)); }
            @Override public void mouseExited(MouseEvent e) { b.setOpaque(false); b.setBackground(null); }
        });
        return b;
    }

    // Dựng tìm kiếm thanh
    private JPanel buildSearchBar() {
        JPanel searchBar = new JPanel(new BorderLayout());
        searchBar.setBackground(new Color(255, 255, 204));
        searchBar.setBorder(new MatteBorder(0, 0, 1, 0, GRID));
        searchBar.setPreferredSize(new Dimension(0, 26));

        txtSearch = new JTextField("Tìm kiếm (Ctrl+F)");
        txtSearch.setFont(UngDungPhongChu.BODY);
        txtSearch.setForeground(new Color(120, 120, 120));
        txtSearch.setBackground(new Color(255, 255, 204));
        txtSearch.setBorder(new EmptyBorder(0, 10, 0, 5));
        txtSearch.addFocusListener(new FocusAdapter() {
            // Xử lý khi ô nhập nhận tiêu điểm
            @Override
            public void focusGained(FocusEvent e) {
                if ("Tìm kiếm (Ctrl+F)".equals(txtSearch.getText())) {
                    txtSearch.setText("");
                    txtSearch.setForeground(Color.BLACK);
                }
            }

            // Xử lý khi ô nhập mất tiêu điểm
            @Override
            public void focusLost(FocusEvent e) {
                if (txtSearch.getText().trim().isEmpty()) {
                    txtSearch.setText("Tìm kiếm (Ctrl+F)");
                    txtSearch.setForeground(new Color(120, 120, 120));
                }
            }
        });
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });

        JButton btnSearchIcon = new JButton(new BaoCaoBieuTuong(BaoCaoBieuTuong.Kind.SEARCH, 16));
        btnSearchIcon.setPreferredSize(new Dimension(28, 26));
        btnSearchIcon.setBorder(new MatteBorder(0, 1, 0, 0, new Color(222, 220, 170)));
        btnSearchIcon.setContentAreaFilled(false);
        btnSearchIcon.setFocusPainted(false);
        btnSearchIcon.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnSearchIcon.addActionListener(e -> applyFilter());

        searchBar.add(txtSearch, BorderLayout.CENTER);
        searchBar.add(btnSearchIcon, BorderLayout.EAST);
        return searchBar;
    }

    // Dựng phần chân
    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(new Color(246, 248, 251));
        footer.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(211, 219, 228)),
                new EmptyBorder(0, 8, 0, 8)));
        footer.setPreferredSize(new Dimension(0, 24));
        lblFooterStatus = new JLabel("Sẵn sàng");
        lblFooterStatus.setFont(UngDungPhongChu.SMALL);
        lblFooterStatus.setForeground(new Color(70, 80, 95));
        footer.add(lblFooterStatus, BorderLayout.CENTER);
        return footer;
    }

    // Hiển thị nội tuyến chi tiết
    private void showInlineDetail(String title, JComponent detailPanel) {
        if (detailSplit != null) {
            lastDetailDivider = detailSplit.getDividerLocation();
            detailSplit.setTopComponent(null);
            detailSplit.setBottomComponent(null);
        }
        rightContainer.removeAll();
        detailPanel.setMinimumSize(new Dimension(0, 210));
        detailSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, mainCatalogArea, detailPanel);
        detailSplit.setBorder(null);
        detailSplit.setDividerSize(2);
        detailSplit.setResizeWeight(0.38);
        detailSplit.setContinuousLayout(true);
        int initial = lastDetailDivider >= 0 ? lastDetailDivider
                : Math.max(150, Math.min(250, (int) (rightContainer.getHeight() * 0.38)));
        detailSplit.setDividerLocation(initial);
        rightContainer.add(detailSplit, BorderLayout.CENTER);
        if (btnCollapseDetail != null) btnCollapseDetail.setVisible(true);
        if (lblFooterStatus != null) lblFooterStatus.setText("Đang xem chi tiết: " + title);
        rightContainer.revalidate();
        rightContainer.repaint();
    }

    // Ẩn nội tuyến chi tiết
    private void hideInlineDetail() {
        if (detailSplit == null) return;
        lastDetailDivider = detailSplit.getDividerLocation();
        detailSplit.setTopComponent(null);
        detailSplit.setBottomComponent(null);
        rightContainer.removeAll();
        rightContainer.add(mainCatalogArea, BorderLayout.CENTER);
        detailSplit = null;
        if (btnCollapseDetail != null) btnCollapseDetail.setVisible(false);
        if (lblFooterStatus != null) lblFooterStatus.setText("Sẵn sàng");
        rightContainer.revalidate();
        rightContainer.repaint();
    }

    // Gắn bảng interactions
    private void attachTableInteractions() {
        configTable.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                if (categoryList != null && categoryList.getSelectedIndex() == 2 && permissionView.handleTableClick(e)) {
                    return;
                }
                if (e.getClickCount() == 2) {
                    openCurrentSelection();
                }
            }
        });

        configTable.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "openManagementItem");
        configTable.getActionMap().put("openManagementItem", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            @Override
            public void actionPerformed(ActionEvent e) {
                openCurrentSelection();
            }
        });
    }

    // Mở hiện tại vùng chọn
    private void openCurrentSelection() {
        int selectedRow = configTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= tableModel.getRowCount()) return;
        int catIdx = categoryList != null ? categoryList.getSelectedIndex() : -1;
        if (catIdx == 3 || catIdx == 4 || catIdx == 5) {
            monitorView.showRowDetail(selectedRow);
            return;
        }
        String itemName = Objects.toString(configTable.getValueAt(selectedRow, 0), "");
        if (openManagementItem(itemName)) return;
        if (catIdx == 0) {
            parameterView.onEditClicked();
        } else if (catIdx == 6) {
            payrollPolicyView.onEditClicked();
        }
    }

    // Chọn cây danh mục nhóm danh mục
    private void selectTreeCategory(String treeKey, int categoryIndex, List<String> itemFilter) {
        if (navigationTreePanel != null) navigationTreePanel.highlightKey(treeKey);
        syncingCategorySelection = true;
        try {
            activeTreeItemFilter = itemFilter != null ? itemFilter : List.of();
            if (categoryList != null && categoryList.getSelectedIndex() != categoryIndex) {
                categoryList.setSelectedIndex(categoryIndex);
            }
            loadCategoryView(categoryIndex);
        } finally {
            syncingCategorySelection = false;
        }
    }

    /** Opens the selected management screen using the visible item name, including after filtering. */
    public boolean openManagementItem(String name) {
        if (categoryList.getSelectedIndex() != 1) return false;
        return managementView.openManagementItem(name);
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void applyFilter() {
        int catIdx = categoryList != null ? categoryList.getSelectedIndex() : -1;
        if (catIdx == 3 || catIdx == 4) {
            monitorView.scheduleDebouncedSearch();
            return;
        }
        if (rowSorter == null) return;
        String text = txtSearch.getText();
        if (text == null || text.trim().isEmpty() || "Tìm kiếm (Ctrl+F)".equals(text)) {
            rowSorter.setRowFilter(null);
        } else {
            rowSorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(text.trim())));
        }
    }

    /**
     * Tải giao diện tương ứng theo danh mục được chọn.
     */
    public void loadCategoryView(int index) {
        hideInlineDetail();
        boolean isMonitor = index == 3 || index == 4 || index == 5;
        if (monitorView != null) monitorView.getMonitorBar().setVisible(isMonitor);
        configTable.setRowHeight(isMonitor ? 28 : 24);
        if (index == 0) {
            setParameterButtonsVisible(true, true);
            parameterView.loadView();
            if (lblFooterStatus != null) lblFooterStatus.setText("Tham Số Cấu Hình — Nhấp đúp hoặc chọn Sửa Giá Trị để cập nhật");
        } else if (index == 6) {
            setParameterButtonsVisible(true, true);
            payrollPolicyView.loadView();
            if (lblFooterStatus != null) lblFooterStatus.setText("Cấu Hình Tham Số Lương — Sửa trực tiếp rồi bấm Lưu Cấu Hình, hoặc nhấp đúp / Sửa Giá Trị để thêm, xóa quy tắc theo vai trò & khoa");
        } else if (index == 2) {
            setParameterButtonsVisible(false, true);
            permissionView.loadView();
            if (lblFooterStatus != null) lblFooterStatus.setText("Ma Trận Phân Quyền — Nhấp vào nhóm phân hệ để thu gọn / mở rộng");
        } else if (index == 3) {
            setParameterButtonsVisible(false, true);
            monitorView.resetPage();
            monitorView.loadAuditMonitorView("AUTH_%", "Phiên Đăng Nhập");
            if (lblFooterStatus != null) lblFooterStatus.setText("Giám Sát Phiên Đăng Nhập — Nhấp đúp dòng để xem chi tiết");
        } else if (index == 4) {
            setParameterButtonsVisible(false, true);
            monitorView.resetPage();
            monitorView.loadAuditMonitorView(null, "Phiên Thao Tác");
            if (lblFooterStatus != null) lblFooterStatus.setText("Giám Sát Phiên Thao Tác — Nhấp đúp dòng để xem chi tiết & đối tượng liên quan");
        } else if (index == 5) {
            setParameterButtonsVisible(false, true);
            monitorView.resetPage();
            monitorView.loadWorkSessionMonitorView();
            if (lblFooterStatus != null) lblFooterStatus.setText("Giám Sát Phiên Làm Việc — Nhấp đúp dòng để xem chi tiết");
        } else {
            setParameterButtonsVisible(false, true);
            managementView.loadView(activeTreeItemFilter);
            if (lblFooterStatus != null) lblFooterStatus.setText("Quản Lý Hệ Thống — Nhấp đúp hoặc nhấn Enter để mở danh mục");
        }
    }

    // Gán parameter các nút bấm hiển thị
    private void setParameterButtonsVisible(boolean editableParams, boolean showToolbar) {
        if (btnEditParameter != null) btnEditParameter.setVisible(editableParams);
        if (btnSaveParameter != null) btnSaveParameter.setVisible(editableParams);
        if (btnOpenSelected != null) btnOpenSelected.setVisible(!editableParams);
        if (parameterToolbar != null) parameterToolbar.setVisible(showToolbar);
    }

    // Xử lý flat param nút bấm
    private static JButton flatParamButton(LayMauBieuTuong.Kind kind, String text, boolean bold) {
        JButton button = new JButton(text, new LayMauBieuTuong(kind, 20));
        button.setFont(bold ? UngDungPhongChu.BODY_BOLD : UngDungPhongChu.BODY);
        button.setForeground(new Color(30, 40, 52));
        button.setFocusPainted(false);
        button.setContentAreaFilled(false);
        button.setBorder(new EmptyBorder(4, 10, 4, 10));
        button.setIconTextGap(6);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                button.setOpaque(true);
                button.setBackground(new Color(220, 232, 245));
            }

            @Override public void mouseExited(MouseEvent e) {
                button.setOpaque(false);
                button.setBackground(null);
            }
        });
        return button;
    }

    /**
     * Cập nhật tham số hệ thống qua Clean Architecture repository và cập nhật giao diện.
     */
    public void saveParameter(String key, String newValue) {
        parameterView.saveParameter(key, newValue);
    }

    // Xử lý sự kiện hiện
    @Override
    public void onShow() {
        refreshData();
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        if (categoryList != null) {
            loadCategoryView(categoryList.getSelectedIndex());
        }
    }

    // Getters phục vụ kiểm thử và tương tác ngoại vi
    public JTable getTable() { return configTable; }
    // Lấy bảng mô hình dữ liệu
    public DefaultTableModel getTableModel() { return tableModel; }
    // Lấy nhóm danh mục danh sách
    public JList<String> getCategoryList() { return categoryList; }
    // Lấy tìm kiếm ô nhập
    public JTextField getSearchField() { return txtSearch; }
    // Lấy hệ thống kho dữ liệu
    public IHeThongRepository getSystemRepository() { return systemRepository; }
    // Lấy nút lưu parameter
    public JButton getBtnSaveParameter() { return btnSaveParameter; }
    // Lấy nút sửa parameter
    public JButton getBtnEditParameter() { return btnEditParameter; }
    // Lấy trong flight workers số lượng
    public int getInFlightWorkersCount() { return inFlightWorkers.get(); }

    /**
     * Giữ tương thích với các bài kiểm thử gọi {@code HeThongCauHinhDesktop.InMemorySystemRepository}.
     */
    public static final class InMemorySystemRepository extends HeThongBoNhoRepository {
    }
}
