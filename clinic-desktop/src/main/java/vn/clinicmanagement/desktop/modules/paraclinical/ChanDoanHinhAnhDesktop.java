package vn.clinicmanagement.desktop.modules.paraclinical;
import vn.clinicmanagement.desktop.modules.paraclinical.dialogs.CanLamSangKetQuaNhapLieuHopThoai;

import vn.clinicmanagement.infrastructure.persistence.service.DichVuChiDinhDocRepository;

import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.components.CoKieuBang;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.config.GiaoDienHangSo;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Phân hệ Cận Lâm Sàng & Chẩn Đoán Hình Ảnh (HD-INTEG-03).
 * Nâng cấp từ bảng tĩnh sang phân hệ điều hành cận lâm sàng hoàn chỉnh:
 * - Tiếp nhận chỉ định cận lâm sàng theo y lệnh bác sĩ.
 * - Bộ lọc nâng cao: Tìm kiếm bệnh nhân / mã chỉ định, lọc theo trạng thái phiếu.
 * - Mở hộp thoại nhập kết quả CLS (ParaclinicalResultEntryDialog) cập nhật vào CSDL.
 * - Đấu nối Clean Architecture qua ParaclinicalCompositionRoot.Services.
 */
public class ChanDoanHinhAnhDesktop extends CoSoManHinhDesktop {

    public static class ParaclinicalOrderRow {
        public final int id;
        public final String patientName;
        public final String serviceName;
        public final String doctorName;
        public final String status;
        public final String statusDisplay;
        public final String paymentStatus;

        public ParaclinicalOrderRow(int id, String patientName, String serviceName,
                                   String doctorName, String status, String statusDisplay) {
            this(id, patientName, serviceName, doctorName, status, statusDisplay, "Chưa có thông tin");
        }

        public ParaclinicalOrderRow(int id, String patientName, String serviceName,
                String doctorName, String status, String statusDisplay, String paymentStatus) {
            this.paymentStatus = paymentStatus;
            this.id = id;
            this.patientName = patientName;
            this.serviceName = serviceName;
            this.doctorName = doctorName;
            this.status = status;
            this.statusDisplay = statusDisplay;
        }
    }

    private final CanLamSangCompositionRoot.Services services;
    private final List<ParaclinicalOrderRow> allOrders = new ArrayList<>();
    private final List<ParaclinicalOrderRow> displayedOrders = new ArrayList<>();

    private DefaultTableModel tableModel;
    private CoKieuBang table;
    private JTextField txtSearch;
    private JComboBox<String> cboStatusFilter;
    private JButton btnEnterResult;
    private JButton btnRefresh;
    private JLabel queueCount;
    private JLabel patientValue;
    private JLabel serviceValue;
    private JLabel doctorValue;
    private JLabel statusValue;
    private JLabel paymentValue;
    private DefaultTableModel detailModel;
    private java.util.Map<Integer, DichVuChiDinhDocRepository.ImagingInfo> imagingInfo = java.util.Map.of();
    private JLabel patientBanner, diagnosisValue, barcodeValue, performedValue, releasedValue;
    private JTextArea summary;
    private JTextField conclusion;
    private JButton saveDraft, printResult, history;
    private JSplitPane workspace;
    private long loadGeneration;
    private boolean busy;
    private Integer editingOrderId;
    private String loadedSummary = "", loadedConclusion = "";
    private record EditorDraft(String summary, String conclusion) {}
    private final java.util.Map<Integer, EditorDraft> drafts = new java.util.HashMap<>();
    private java.time.LocalDate fromDate = java.time.LocalDate.now().minusDays(29), toDate = java.time.LocalDate.now();
    private JComboBox<String> dateType;
    private JLabel dateRange;
    private static final java.time.format.DateTimeFormatter TIME = java.time.format.DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    public ChanDoanHinhAnhDesktop() {
        this(GraphicsEnvironment.isHeadless() || System.getProperty("surefire.test.class.path") != null
                ? CanLamSangCompositionRoot.createDefault() : CanLamSangCompositionRoot.createProduction());
    }

    public ChanDoanHinhAnhDesktop(CanLamSangCompositionRoot.Services services) {
        super("paraclinical", "Chẩn Đoán Hình Ảnh", "🔬");
        this.services = services != null ? services : CanLamSangCompositionRoot.createDefault();
        initUI();
    }

    // Khởi tạo bố cục các thành phần giao diện
    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(GiaoDienHangSo.BG_PANEL);
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        toolbar.setBackground(new Color(249, 249, 249));
        toolbar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(185, 185, 185)));
        txtSearch = new JTextField(20);
        txtSearch.setFont(UngDungPhongChu.BODY);
        txtSearch.putClientProperty("JTextField.placeholderText", "Mã phiếu, bệnh nhân, dịch vụ");
        txtSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { applyFilter(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { applyFilter(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { applyFilter(); }
        });
        cboStatusFilter = new JComboBox<>(new String[]{"Tất cả phiếu", "Chờ thực hiện", "Đang thực hiện", "Đã có kết quả", "Đã hủy"});
        cboStatusFilter.setFont(UngDungPhongChu.BODY);
        cboStatusFilter.addActionListener(e -> applyFilter());
        btnRefresh = new JButton("Làm Mới");
        btnRefresh.setFont(UngDungPhongChu.BODY);
        btnRefresh.addActionListener(e -> refreshData());
        btnEnterResult = new JButton("Nhập Kết Quả / Trả Kết Quả");
        btnEnterResult.setFont(UngDungPhongChu.BODY_BOLD);
        btnEnterResult.setForeground(new Color(18, 92, 166));
        btnEnterResult.addActionListener(e -> openResultEntryDialogForSelected());
        JButton menu = tool("Menu", "MENU", true);
        JPopupMenu options = new JPopupMenu();
        JMenuItem all = new JMenuItem("Tất cả phiếu");
        all.addActionListener(e -> { txtSearch.setText(""); cboStatusFilter.setSelectedIndex(0); applyFilter(); });
        options.add(all);
        menu.addActionListener(e -> options.show(menu, 0, menu.getHeight()));
        JButton find = tool("Tìm Kiếm", "SEARCH", true);
        find.addActionListener(e -> txtSearch.requestFocusInWindow());
        btnRefresh.setIcon(icon("REFRESH", 30));
        toolbar.add(menu);
        dateType = new JComboBox<>(new String[]{"Ngày y lệnh", "Ngày trả kết quả"});
        dateType.setFont(UngDungPhongChu.BODY);
        dateType.addActionListener(e -> applyFilter());
        JPanel filters = new JPanel(new GridLayout(2, 1, 0, 3)); filters.setOpaque(false);
        filters.add(dateType); filters.add(cboStatusFilter);
        toolbar.add(filters);
        toolbar.add(btnRefresh);
        toolbar.add(find);
        patientBanner = new JLabel(" ", SwingConstants.RIGHT);
        patientBanner.setFont(UngDungPhongChu.BODY_BOLD);
        patientBanner.setForeground(new Color(128, 0, 0));
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(new Color(249, 249, 249));
        top.add(toolbar, BorderLayout.WEST);
        top.add(patientBanner, BorderLayout.CENTER);
        top.setBorder(new EmptyBorder(0, 0, 0, 12));
        toolbar.setName("imaging.toolbar");
        add(top, BorderLayout.NORTH);

        // Hàng đợi bên trái, thông tin và dịch vụ của phiếu đang chọn bên phải.
        String[] cols = {"Mã phiếu", "Bệnh nhân", "Dịch vụ", "Trạng thái"};
        tableModel = new DefaultTableModel(cols, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new CoKieuBang(tableModel);
        table.setRowHeight(28);
        table.setFont(UngDungPhongChu.BODY);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setShowGrid(true);
        table.setGridColor(new Color(220, 222, 226));

        // Renderer cho cột Trạng Thái với badge màu
        table.getColumnModel().getColumn(3).setCellRenderer(new ParaclinicalStatusCellRenderer());
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) showSelectedOrder();
        });

        // Xử lý Double Click và Context Menu
        table.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    openResultEntryDialogForSelected();
                }
            }

            // Xử lý khi người dùng giữ chuột
            @Override
            public void mousePressed(MouseEvent e) {
                maybeShowContextMenu(e);
            }

            // Xử lý khi người dùng thả chuột
            @Override
            public void mouseReleased(MouseEvent e) {
                maybeShowContextMenu(e);
            }
        });

        JPanel left = new JPanel(new BorderLayout());
        left.setMinimumSize(new Dimension(280, 0));
        queueCount = new JLabel("Tất cả phiếu (0)", SwingConstants.CENTER);
        queueCount.setFont(UngDungPhongChu.BODY_BOLD);
        queueCount.setOpaque(true);
        queueCount.setBackground(new Color(252, 244, 214));
        queueCount.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(195, 206, 220)));
        JPanel queueHeader = new JPanel(new BorderLayout());
        queueHeader.add(queueCount, BorderLayout.NORTH);
        txtSearch.setBackground(new Color(255, 255, 216));
        dateRange = new JLabel(); updateDateRange();
        dateRange.setOpaque(true); dateRange.setBackground(new Color(255, 255, 207));
        dateRange.setFont(UngDungPhongChu.BODY);
        dateRange.setBorder(new EmptyBorder(5, 6, 5, 6));
        dateRange.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        dateRange.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { chooseDateRange(); }
        });
        queueHeader.add(dateRange, BorderLayout.CENTER);
        queueHeader.add(txtSearch, BorderLayout.SOUTH);
        left.add(queueHeader, BorderLayout.NORTH);
        left.setPreferredSize(new Dimension(350, 600));
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        tableScroll.getViewport().setBackground(Color.WHITE);
        left.add(tableScroll, BorderLayout.CENTER);

        JPanel right = buildOrderDetailPanel();
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setBorder(null);
        split.setDividerSize(3);
        split.setResizeWeight(0.245);
        split.setDividerLocation(350);
        workspace = split;
        add(split, BorderLayout.CENTER);

        refreshData();
    }

    private JPanel buildOrderDetailPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(195, 206, 220)));

        JPanel metadata = new JPanel(new GridBagLayout());
        metadata.setBackground(Color.WHITE);
        metadata.setBorder(new EmptyBorder(10, 12, 10, 12));
        serviceValue = addMetadataPair(metadata, "Mã phiếu chỉ định:");
        barcodeValue = addMetadataPair(metadata, "Barcode:");
        diagnosisValue = addMetadataPair(metadata, "Chẩn đoán:");
        doctorValue = addMetadataPair(metadata, "Thông tin chỉ định:");
        performedValue = addMetadataPair(metadata, "Thông tin thực hiện:");
        releasedValue = addMetadataPair(metadata, "Thông tin trả kết quả:");
        statusValue = addMetadataPair(metadata, "Trạng thái:");
        paymentValue = addMetadataPair(metadata, "Viện phí:");
        patientValue = patientBanner;
        panel.add(metadata, BorderLayout.NORTH);

        detailModel = new DefaultTableModel(new String[]{"Tên dịch vụ CĐHA", "SL", "Mô tả / Kết quả", "Người thực hiện", "Trạng thái"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable detailTable = new CoKieuBang(detailModel);
        detailTable.setRowHeight(32);
        detailTable.setFont(UngDungPhongChu.BODY);
        detailTable.setFillsViewportHeight(true);
        detailTable.setShowGrid(false);
        JScrollPane detailScroll = new JScrollPane(detailTable);
        detailScroll.getViewport().setBackground(Color.WHITE);
        summary = new JTextArea(5, 30);
        summary.setFont(UngDungPhongChu.BODY);
        summary.setLineWrap(true); summary.setWrapStyleWord(true);
        JPanel description = new JPanel(new BorderLayout());
        description.setBackground(Color.WHITE);
        description.add(new JLabel("Mô tả hình ảnh:"), BorderLayout.NORTH);
        description.add(new JScrollPane(summary));
        JPanel content = new JPanel(new BorderLayout());
        content.add(detailScroll);
        content.add(description, BorderLayout.SOUTH);
        panel.add(content);

        conclusion = new JTextField(); conclusion.setFont(UngDungPhongChu.BODY);
        JPanel footer = new JPanel(new BorderLayout(4, 4));
        footer.setBackground(new Color(249, 249, 249));
        footer.setBorder(new EmptyBorder(6, 8, 6, 8));
        JPanel conclusionRow = new JPanel(new BorderLayout(8, 0));
        conclusionRow.setOpaque(false);
        conclusionRow.add(new JLabel("Kết luận:"), BorderLayout.WEST);
        conclusionRow.add(conclusion);
        footer.add(conclusionRow, BorderLayout.NORTH);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 2));
        actions.setOpaque(false);
        history = tool("Lịch Sử", "HISTORY", false);
        history.addActionListener(e -> showHistory());
        JButton expand = tool("Phóng To", "EXPAND", false);
        expand.addActionListener(e -> {
            boolean visible = workspace.getLeftComponent().isVisible();
            workspace.getLeftComponent().setVisible(!visible);
            if (!visible) workspace.setDividerLocation(350);
            expand.setText(visible ? "Thu Nhỏ" : "Phóng To");
            revalidate();
        });
        saveDraft = tool("Lưu", "SAVE", false);
        saveDraft.addActionListener(e -> saveDraft());
        btnEnterResult.setIcon(icon("COLLECT", 28));
        printResult = tool("In Kết Quả (F3)", "PRINT", false);
        printResult.addActionListener(e -> printSelected());
        for (JButton button : List.of(history, expand, saveDraft, btnEnterResult, printResult)) actions.add(button);
        footer.add(actions, BorderLayout.SOUTH);
        panel.add(footer, BorderLayout.SOUTH);
        shortcut("F5", this::refreshData);
        shortcut("F2", this::saveDraft);
        shortcut("F3", this::printSelected);
        clearSelectedOrder();
        return panel;
    }

    private JLabel addMetadataPair(JPanel panel, String title) {
        JLabel label = new JLabel(" ");
        label.setFont(UngDungPhongChu.BODY_BOLD);
        label.setForeground(new Color(0, 68, 170));
        JLabel heading = new JLabel(title); heading.setFont(UngDungPhongChu.BODY);
        int row = panel.getComponentCount() / 2;
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row; c.gridx = 0; c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 0, 4, 12);
        panel.add(heading, c);
        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        label.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(220, 222, 226)));
        panel.add(label, c);
        return label;
    }

    private void showSelectedOrder() {
        if (busy) return;
        rememberDraft();
        int row = table.getSelectedRow();
        if (row < 0 || row >= displayedOrders.size()) {
            clearSelectedOrder();
            return;
        }
        ParaclinicalOrderRow order = displayedOrders.get(table.convertRowIndexToModel(row));
        var info = imagingInfo.get(order.id);
        patientValue.setText(order.patientName + (info == null ? "" : " | " + text(info.patientCode())
                + " | " + text(info.gender()) + " | " + (info.birthDate() == null ? "" : info.birthDate())
                + " | " + text(info.subject()) + " | " + text(info.address())));
        serviceValue.setText(info == null || text(info.orderCode()).isBlank() ? "CLS-" + order.id : info.orderCode());
        barcodeValue.setText(info == null ? "—" : text(info.barcode()));
        diagnosisValue.setText(info == null ? "—" : text(info.diagnosis()));
        doctorValue.setText(order.doctorName + (info == null ? "" : " lúc " + time(info.orderedAt()) + " tại " + text(info.department())));
        performedValue.setText(info == null || info.performedAt() == null ? "Chưa thực hiện" : text(info.performer()) + " lúc " + time(info.performedAt()) + " tại " + text(info.room()));
        releasedValue.setText(info == null || info.releasedAt() == null ? "Chưa trả kết quả" : text(info.performer()) + " lúc " + time(info.releasedAt()));
        statusValue.setText(order.statusDisplay);
        paymentValue.setText(order.paymentStatus);
        editingOrderId = order.id;
        loadedSummary = info == null ? "" : text(info.summary());
        loadedConclusion = info == null ? "" : text(info.conclusion());
        if ("Đã có kết quả".equals(order.statusDisplay) || "DA_HUY".equalsIgnoreCase(order.status)) drafts.remove(order.id);
        EditorDraft draft = drafts.get(order.id);
        summary.setText(draft == null ? loadedSummary : draft.summary());
        conclusion.setText(draft == null ? loadedConclusion : draft.conclusion());
        detailModel.setRowCount(0);
        detailModel.addRow(new Object[]{order.serviceName, info == null ? "" : info.quantity(),
                info == null ? "" : text(info.summary()), info == null ? "" : text(info.performer()), order.statusDisplay});
        boolean completed = "Đã có kết quả".equals(order.statusDisplay);
        boolean editable = !busy && !completed && !"DA_HUY".equalsIgnoreCase(order.status);
        summary.setEditable(editable); conclusion.setEditable(editable);
        saveDraft.setEnabled(editable);
        btnEnterResult.setEnabled(!busy && !"DA_HUY".equalsIgnoreCase(order.status));
        btnEnterResult.setText(completed ? "Xem Kết Quả" : "Trả Kết Quả");
        printResult.setEnabled(completed); history.setEnabled(true);
    }

    private void rememberDraft() {
        if (editingOrderId == null || summary == null || !summary.isEditable()) return;
        if (!summary.getText().equals(loadedSummary) || !conclusion.getText().equals(loadedConclusion))
            drafts.put(editingOrderId, new EditorDraft(summary.getText(), conclusion.getText()));
        else drafts.remove(editingOrderId);
    }
    private void clearSelectedOrder() {
        if (patientValue == null) return;
        rememberDraft(); editingOrderId = null;
        for (JLabel label : List.of(patientValue, serviceValue, doctorValue, statusValue, paymentValue,
                barcodeValue, diagnosisValue, performedValue, releasedValue)) label.setText(" ");
        if (detailModel != null) detailModel.setRowCount(0);
        summary.setText(""); conclusion.setText("");
        summary.setEditable(false); conclusion.setEditable(false);
        for (JButton b : List.of(btnEnterResult, saveDraft, history, printResult)) b.setEnabled(false);
    }

    private static String text(String value) { return value == null ? "" : value; }
    private static String time(java.time.LocalDateTime value) { return value == null ? "—" : TIME.format(value); }
    private static Icon icon(String name, int size) {
        return new vn.clinicmanagement.desktop.modules.paraclinical.components.LayMauBieuTuong(
                vn.clinicmanagement.desktop.modules.paraclinical.components.LayMauBieuTuong.Kind.valueOf(name), size);
    }
    private JButton tool(String title, String kind, boolean vertical) {
        JButton button = new JButton(title, icon(kind, vertical ? 30 : 26));
        button.setFont(UngDungPhongChu.BODY);
        button.setFocusPainted(false); button.setContentAreaFilled(false); button.setBorderPainted(false);
        if (vertical) { button.setHorizontalTextPosition(SwingConstants.CENTER); button.setVerticalTextPosition(SwingConstants.BOTTOM); }
        return button;
    }
    private void shortcut(String stroke, Runnable action) {
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(stroke), stroke);
        getActionMap().put(stroke, new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { action.run(); }
        });
    }
    private ParaclinicalOrderRow selectedOrder() {
        int index = table.getSelectedRow();
        return index < 0 ? null : displayedOrders.get(table.convertRowIndexToModel(index));
    }
    private void updateDateRange() {
        var format = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yy");
        dateRange.setText(fromDate.format(format) + " >> " + toDate.format(format) + "  ▾");
    }
    private void chooseDateRange() {
        var zone = java.time.ZoneId.systemDefault();
        JSpinner from = new JSpinner(new SpinnerDateModel(java.util.Date.from(fromDate.atStartOfDay(zone).toInstant()), null, null, java.util.Calendar.DAY_OF_MONTH));
        JSpinner to = new JSpinner(new SpinnerDateModel(java.util.Date.from(toDate.atStartOfDay(zone).toInstant()), null, null, java.util.Calendar.DAY_OF_MONTH));
        from.setEditor(new JSpinner.DateEditor(from, "dd/MM/yyyy"));
        to.setEditor(new JSpinner.DateEditor(to, "dd/MM/yyyy"));
        JPanel form = new JPanel(new GridLayout(2, 2, 8, 8));
        form.add(new JLabel("Từ ngày")); form.add(from); form.add(new JLabel("Đến ngày")); form.add(to);
        if (JOptionPane.showConfirmDialog(this, form, "Khoảng ngày CĐHA", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try { from.commitEdit(); to.commitEdit(); } catch (java.text.ParseException ex) {
            JOptionPane.showMessageDialog(this, "Ngày không hợp lệ."); return;
        }
        var start = ((java.util.Date) from.getValue()).toInstant().atZone(zone).toLocalDate();
        var end = ((java.util.Date) to.getValue()).toInstant().atZone(zone).toLocalDate();
        if (start.isAfter(end)) { JOptionPane.showMessageDialog(this, "Từ ngày phải trước hoặc bằng đến ngày."); return; }
        fromDate = start; toDate = end; updateDateRange(); applyFilter();
    }
    private void showHistory() {
        var selected = selectedOrder();
        if (selected == null) return;
        String code = imagingInfo.containsKey(selected.id) ? imagingInfo.get(selected.id).patientCode() : null;
        DefaultTableModel model = new DefaultTableModel(new String[]{"Mã phiếu", "Dịch vụ", "Ngày chỉ định", "Kết luận", "Trạng thái"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (var order : allOrders) {
            var info = imagingInfo.get(order.id);
            if (info != null && code != null && code.equals(info.patientCode()))
                model.addRow(new Object[]{info.orderCode(), order.serviceName, time(info.orderedAt()), info.conclusion(), order.statusDisplay});
        }
        JOptionPane.showMessageDialog(this, new JScrollPane(new JTable(model)), "Lịch sử CĐHA — " + selected.patientName, JOptionPane.PLAIN_MESSAGE);
    }
    private void printSelected() {
        var order = selectedOrder();
        if (order == null || !printResult.isEnabled()) return;
        JTextArea report = new JTextArea("KẾT QUẢ CHẨN ĐOÁN HÌNH ẢNH\n\n" + patientBanner.getText()
                + "\nMã phiếu: " + serviceValue.getText() + "\nChẩn đoán: " + diagnosisValue.getText()
                + "\nDịch vụ: " + order.serviceName + "\n\nMô tả:\n" + summary.getText()
                + "\n\nKết luận: " + conclusion.getText() + "\n" + releasedValue.getText());
        report.setLineWrap(true); report.setWrapStyleWord(true);
        try { report.print(); } catch (java.awt.print.PrinterException ex) { JOptionPane.showMessageDialog(this, "Không in được kết quả: " + ex.getMessage()); }
    }
    private void saveDraft() { saveDraft(null); }
    private void saveDraft(Runnable afterSaved) {
        var order = selectedOrder();
        var auth = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        if (order == null || auth == null || !saveDraft.isEnabled()) return;
        String description = summary.getText().trim(), resultText = conclusion.getText().trim();
        busy = true; saveDraft.setEnabled(false); btnEnterResult.setEnabled(false);
        table.setEnabled(false); summary.setEditable(false); conclusion.setEditable(false);
        var actor = new vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh(auth.employeeId(), auth.roleId(), auth.roleCode(), auth.facilityId(), auth.departmentId(), "DESKTOP", java.util.UUID.randomUUID());
        new SwingWorker<vn.clinicmanagement.application.common.KetQua<vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaBienNhan>, Void>() {
            @Override protected vn.clinicmanagement.application.common.KetQua<vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaBienNhan> doInBackground() {
                var previous = services.serviceRepository().getById(order.id).orElseThrow();
                return services.recordResult().handle(new vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaCommand(order.id, description, resultText,
                        previous.getDanhSachHinhAnhUrl(), List.of(), auth, actor, List.of(), java.util.UUID.randomUUID(), false));
            }
            @Override protected void done() {
                busy = false;
                table.setEnabled(true);
                if (!auth.equals(vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current())) return;
                try {
                    var result = get();
                    if (result.isFailure()) throw new IllegalStateException(result.getError().orElseThrow().message());
                    drafts.remove(order.id);
                    if (Objects.equals(editingOrderId, order.id)) {
                        loadedSummary = description; loadedConclusion = resultText;
                    }
                    refreshData();
                    if (afterSaved != null) afterSaved.run();
                } catch (Exception ex) {
                    summary.setEditable(true); conclusion.setEditable(true);
                    saveDraft.setEnabled(true); btnEnterResult.setEnabled(true);
                    paymentValue.setToolTipText("Không lưu được: " + ex.getMessage());
                    if (isModalDialogAllowed()) JOptionPane.showMessageDialog(ChanDoanHinhAnhDesktop.this, "Không lưu được: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Lấy các dịch vụ
    public CanLamSangCompositionRoot.Services getServices() {
        return services;
    }

    // Lấy bảng
    public CoKieuBang getTable() {
        return table;
    }

    // Lấy bảng mô hình dữ liệu
    public DefaultTableModel getTableModel() {
        return tableModel;
    }

    // Lấy txt tìm kiếm
    public JTextField getTxtSearch() {
        return txtSearch;
    }

    // Lấy cbo trạng thái bộ lọc
    public JComboBox<String> getCboStatusFilter() {
        return cboStatusFilter;
    }

    // Lấy nút enter kết quả
    public JButton getBtnEnterResult() {
        return btnEnterResult;
    }

    // Lấy nút làm mới
    public JButton getBtnRefresh() {
        return btnRefresh;
    }

    // Lấy tất cả các chỉ định
    public List<ParaclinicalOrderRow> getAllOrders() {
        return allOrders;
    }

    // Lấy displayed các chỉ định
    public List<ParaclinicalOrderRow> getDisplayedOrders() {
        return displayedOrders;
    }

    // Kiểm tra xem có phải hộp thoại allowed
    private boolean isModalDialogAllowed() {
        if (GraphicsEnvironment.isHeadless()) return false;
        String surefire = System.getProperty("surefire.test.class.path");
        return surefire == null || surefire.isBlank();
    }

    // Kiểm tra xem có phải database allowed
    private boolean isDatabaseAllowed() {
        if (GraphicsEnvironment.isHeadless()) return false;
        String surefire = System.getProperty("surefire.test.class.path");
        return surefire == null || surefire.isBlank();
    }

    // Mở kết quả entry hộp thoại cho đang chọn
    public void openResultEntryDialogForSelected() {
        int selected = table.getSelectedRow();
        if (selected >= 0) selected = table.convertRowIndexToModel(selected);
        if (selected < 0 || selected >= displayedOrders.size()) {
            if (isModalDialogAllowed()) {
                JOptionPane.showMessageDialog(this,
                        "Vui lòng chọn một phiếu chỉ định để nhập kết quả.",
                        "Thông báo",
                        JOptionPane.WARNING_MESSAGE);
            }
            return;
        }

        ParaclinicalOrderRow row = displayedOrders.get(selected);
        if ("DA_HUY".equalsIgnoreCase(row.status)) {
            if (isModalDialogAllowed()) {
                JOptionPane.showMessageDialog(this,
                        "Chỉ định CLS-" + row.id + " đã bị hủy, không thể nhập kết quả.",
                        "Thông báo",
                        JOptionPane.WARNING_MESSAGE);
            }
            return;
        }
        var info = imagingInfo.get(row.id);
        if (saveDraft.isEnabled() && (!summary.getText().equals(info == null ? "" : text(info.summary()))
                || !conclusion.getText().equals(info == null ? "" : text(info.conclusion())))) {
            saveDraft(() -> openResultDialog(row));
            return;
        }
        openResultDialog(row);
    }

    private void openResultDialog(ParaclinicalOrderRow row) {
        if (!isModalDialogAllowed()) return;
        Window owner = SwingUtilities.getWindowAncestor(this);
        CanLamSangKetQuaNhapLieuHopThoai dialog = new CanLamSangKetQuaNhapLieuHopThoai(
                owner,
                row.id,
                row.patientName,
                row.serviceName,
                services,
                this::refreshData,
                true
        );
        if (isModalDialogAllowed()) {
            dialog.setVisible(true);
        }
    }

    // Thực hiện nếu đủ điều kiện hiện ngữ cảnh menu
    private void maybeShowContextMenu(MouseEvent e) {
        if (!e.isPopupTrigger()) return;
        int row = table.rowAtPoint(e.getPoint());
        if (row >= 0 && row < displayedOrders.size()) {
            table.setRowSelectionInterval(row, row);
            ParaclinicalOrderRow order = displayedOrders.get(row);

            JPopupMenu menu = new JPopupMenu();
            boolean isCompleted = "DA_CO_KET_QUA".equalsIgnoreCase(order.status) || "HOAN_THANH".equalsIgnoreCase(order.status);
            boolean isCancelled = "DA_HUY".equalsIgnoreCase(order.status);
            JMenuItem miResult = new JMenuItem((isCompleted ? "🔍 Xem Kết Quả (CLS-" : "🔬 Nhập Kết Quả (CLS-") + order.id + ")");
            miResult.setEnabled(!isCancelled);
            miResult.addActionListener(ev -> openResultEntryDialogForSelected());
            menu.add(miResult);

            JMenuItem miDetail = new JMenuItem("📄 Xem Thông Tin");
            miDetail.addActionListener(ev -> {
                if (!GraphicsEnvironment.isHeadless()) {
                    JOptionPane.showMessageDialog(this,
                            "Mã chỉ định: CLS-" + order.id + "\nBệnh nhân: " + order.patientName +
                                    "\nDịch vụ: " + order.serviceName + "\nTrạng thái: " + order.statusDisplay,
                            "Thông Tin Chỉ Định",
                            JOptionPane.INFORMATION_MESSAGE);
                }
            });
            menu.add(miDetail);

            menu.show(e.getComponent(), e.getX(), e.getY());
        }
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void applyFilter() {
        if (busy) return;
        var previous = selectedOrder();
        tableModel.setRowCount(0);
        displayedOrders.clear();

        String kw = txtSearch != null ? txtSearch.getText().trim().toLowerCase() : "";
        String statusFilter = cboStatusFilter != null ? (String) cboStatusFilter.getSelectedItem() : "Tất cả phiếu";

        for (ParaclinicalOrderRow r : allOrders) {
            var metadata = imagingInfo.get(r.id);
            if (metadata != null) {
                var timestamp = dateType.getSelectedIndex() == 1 ? metadata.releasedAt() : metadata.orderedAt();
                if (timestamp == null && dateType.getSelectedIndex() == 1) continue;
                if (timestamp != null && (timestamp.toLocalDate().isBefore(fromDate) || timestamp.toLocalDate().isAfter(toDate))) continue;
            }
            // Lọc theo trạng thái
            if (statusFilter != null && !"Tất cả phiếu".equals(statusFilter)) {
                if (!statusFilter.equalsIgnoreCase(r.statusDisplay) && !statusFilter.equalsIgnoreCase(r.status)) {
                    continue;
                }
            }

            // Lọc theo từ khóa
            if (!kw.isEmpty()) {
                String idStr = "cls-" + r.id;
                boolean match = idStr.contains(kw)
                        || metadata != null && (text(metadata.patientCode()).toLowerCase(java.util.Locale.ROOT).contains(kw)
                        || text(metadata.barcode()).toLowerCase(java.util.Locale.ROOT).contains(kw)
                        || text(metadata.orderCode()).toLowerCase(java.util.Locale.ROOT).contains(kw))
                        || (r.patientName != null && r.patientName.toLowerCase().contains(kw))
                        || (r.serviceName != null && r.serviceName.toLowerCase().contains(kw))
                        || (r.doctorName != null && r.doctorName.toLowerCase().contains(kw));
                if (!match) continue;
            }

            displayedOrders.add(r);
            tableModel.addRow(new Object[]{
                    "CLS-" + r.id,
                    r.patientName,
                    r.serviceName,
                    r.statusDisplay
            });
        }
        if (queueCount != null) queueCount.setText(statusFilter + " (" + displayedOrders.size() + ")");
        if (!displayedOrders.isEmpty()) {
            int index = 0;
            for (int i = 0; i < displayedOrders.size(); i++) if (previous != null && displayedOrders.get(i).id == previous.id) index = i;
            table.setRowSelectionInterval(index, index);
        }
        else clearSelectedOrder();
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        if (busy) return;
        long generation = ++loadGeneration;
        var session = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        SwingWorker<List<ParaclinicalOrderRow>, Void> worker = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            private java.util.Map<Integer, DichVuChiDinhDocRepository.ImagingInfo> loadedInfo = java.util.Map.of();
            protected List<ParaclinicalOrderRow> doInBackground() {
                List<ParaclinicalOrderRow> list = new ArrayList<>();

                if (isDatabaseAllowed()) {
                    var context = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
                    if (context == null) return list;
                    try {
                        loadedInfo = DichVuChiDinhDocRepository.loadImagingInfo(context.facilityId());
                        for (var row : DichVuChiDinhDocRepository.loadOrders(context.facilityId())) {
                            String rawStatus = row.status();
                            list.add(new ParaclinicalOrderRow(row.id(), row.patient(), row.service(), row.doctor(),
                                    rawStatus != null ? rawStatus : "CHO_THUC_HIEN", formatStatus(rawStatus),
                                    formatPaymentStatus(row.hasInvoice(), row.invoiceStatus(), row.remaining())));
                        }
                        return list;
                    } catch (Exception ex) {
                        throw new IllegalStateException("Không thể tải danh sách CLS từ cơ sở dữ liệu.", ex);
                    }
                }

                // Chỉ nạp dữ liệu từ repository nếu đang chạy test/in-memory (không tạo bệnh nhân ảo)
                if (list.isEmpty() && services != null && services.serviceRepository() != null) {
                    List<ChiDinhDichVu> orders = services.serviceRepository().getAll();
                    loadedInfo = new java.util.HashMap<>();
                    for (ChiDinhDichVu cd : orders) {
                        String rawSt = cd.getTrangThai() != null ? cd.getTrangThai().name() : "CHO_THUC_HIEN";
                        loadedInfo.put(cd.getId(), new DichVuChiDinhDocRepository.ImagingInfo(null, null, null,
                                null, null, null, null, null, cd.getThoiGianChiDinh(), cd.getThoiGianThucHien(),
                                cd.getThoiGianTraKetQua(), null, null, cd.getBacSiThucHien() == null ? "" : cd.getBacSiThucHien().toString(),
                                cd.getSoLuong(), cd.getKetQua(), cd.getKetLuan()));
                        list.add(new ParaclinicalOrderRow(
                                cd.getId() != null ? cd.getId() : 1,
                                "Lượt khám #" + cd.getMaLuotKham(),
                                "Dịch vụ #" + cd.getMaDichVu(),
                                "Bác sĩ #" + cd.getMaBacSiChiDinh(),
                                rawSt,
                                formatStatus(rawSt)
                        ));
                    }
                }
                return list;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                if (generation != loadGeneration || !Objects.equals(session, vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current())) return;
                try {
                    imagingInfo = loadedInfo;
                    List<ParaclinicalOrderRow> res = get();
                    allOrders.clear();
                    allOrders.addAll(res);
                    applyFilter();
                } catch (Exception ex) {
                    allOrders.clear();
                    applyFilter();
                    if (isModalDialogAllowed()) JOptionPane.showMessageDialog(ChanDoanHinhAnhDesktop.this,
                            "Không thể tải danh sách CLS. Vui lòng thử Làm mới.", "Lỗi tải dữ liệu", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    // Định dạng thanh toán trạng thái
    static String formatPaymentStatus(boolean hasInvoice, String status, java.math.BigDecimal remaining) {
        if (!hasInvoice) return "Chưa có hóa đơn";
        if ("DA_HUY".equals(status)) return "Hóa đơn đã hủy";
        if (remaining == null) return "Chưa có thông tin";
        if (remaining.signum() <= 0) return "Đã thu đủ";
        return "Còn nợ " + new java.text.DecimalFormat("#,##0.##").format(remaining) + " VNĐ";
    }

    // Định dạng trạng thái
    private static String formatStatus(String raw) {
        if (raw == null || raw.isBlank()) return "Chờ thực hiện";
        if ("HOAN_THANH".equalsIgnoreCase(raw.trim())) return "Đã có kết quả";
        TrangThaiChiDinhDichVu st = TrangThaiChiDinhDichVu.fromCode(raw);
        if (st.isResultReleased()) return "Đã có kết quả";
        if (st.isExecuting() || st.isApproved() || st == TrangThaiChiDinhDichVu.DA_LAY_MAU) return "Đang thực hiện";
        if (st.isCancelled()) return TrangThaiChiDinhDichVu.DA_HUY.getDescription();
        return "Chờ thực hiện";
    }

    /**
     * CellRenderer đặc biệt cho cột Trạng Thái Chỉ Định CLS.
     */
    private static class ParaclinicalStatusCellRenderer extends DefaultTableCellRenderer {
        // Hiển thị nội dung từng ô trong bảng
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setFont(UngDungPhongChu.BODY_BOLD);

            String text = value != null ? value.toString() : "";
            if (!isSelected) {
                if ("Đã có kết quả".equalsIgnoreCase(text)) {
                    lbl.setForeground(new Color(25, 120, 50));
                } else if ("Đang thực hiện".equalsIgnoreCase(text)) {
                    lbl.setForeground(new Color(16, 104, 188));
                } else if ("Chờ thực hiện".equalsIgnoreCase(text)) {
                    lbl.setForeground(new Color(185, 110, 0));
                } else if ("Đã hủy".equalsIgnoreCase(text)) {
                    lbl.setForeground(new Color(120, 120, 120));
                }
            }
            return lbl;
        }
    }
}
