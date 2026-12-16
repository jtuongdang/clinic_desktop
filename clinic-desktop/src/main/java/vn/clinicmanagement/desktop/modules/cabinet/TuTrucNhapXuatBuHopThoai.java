package vn.clinicmanagement.desktop.modules.cabinet;

import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cabinet.DeXuatNhapBuTuTruc;
import vn.clinicmanagement.application.cabinet.TuTrucConnection;
import vn.clinicmanagement.application.cabinet.TuTrucConnection.*;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.util.*;
import java.util.List;

/**
 * Màn hình bước 2: "NHẬP XUẤT BÙ TỦ TRỰC : <Tủ trực> => <Kho cấp>"
 * - Trái: danh sách bệnh nhân phát sinh nhu cầu tiêu hao cần bù (lấy thật từ CSDL) kèm checkbox, tìm kiếm, chọn theo phòng.
 * - Phải: tổng hợp vật tư / hóa chất dạng cha–con (dòng cha cho sửa SL Yêu Cầu, hiển thị SL Tồn kho cấp; dòng con là từng bệnh nhân).
 * - Khi không có nhu cầu bệnh nhân hoặc người dùng muốn nhập bù trực tiếp theo cơ số, có thể dùng nút "Nhập bù theo cơ số".
 */
final class TuTrucNhapXuatBuHopThoai extends JDialog {

    private static final Color TITLE_RED = new Color(150, 22, 22);
    private static final Color ROW_RED = new Color(155, 28, 28);
    private static final Color SEARCH_YELLOW = new Color(255, 250, 204);
    private static final Color SAVE_YELLOW = new Color(255, 241, 180);
    private static final Color BORDER_GRAY = new Color(195, 203, 214);
    private static final Color HEADER_BG = new Color(242, 245, 249);
    private static final DecimalFormat QTY_FMT = new DecimalFormat("#,##0.####");

    private final TuTrucConnection data;
    private final Kho cabinet;
    private final Kho sourceWarehouse;
    private final int departmentId;
    private final Runnable onSaved;
    private final UUID operationKey = UUID.randomUUID();
    private final String session;

    private final JTextField txtSearchLeft = new JTextField();
    private final JTextField txtSearchRight = new JTextField();
    private final JLabel lblStatus = new JLabel("Đang tải dữ liệu nhu cầu bù và tồn kho cấp...");
    private final JButton btnPreviewSum = new JButton("Tổng Hợp Thử");
    private final JButton btnManualPar = new JButton("Nhập bù cơ số");
    private final JButton btnSelectAll = new JButton("✓ Chọn Tất Cả");
    private final JButton btnUnselectAll = new JButton("✕ Bỏ Chọn Tất Cả");
    private final JButton btnSelectByRoom = new JButton("☰ Chọn Theo Phòng Chỉ Định");
    private final JButton btnSave = new JButton("Lưu");

    private final DefaultTableModel patientModel = new DefaultTableModel(
            new String[]{"", "Mã BN", "Tên Bệnh Nhân", "Phòng Chỉ Định", "Giới Tính", "Tuổi", "Số Thẻ BHYT"}, 0) {
        @Override public Class<?> getColumnClass(int col) { return col == 0 ? Boolean.class : String.class; }
        @Override public boolean isCellEditable(int row, int col) { return col == 0; }
    };
    private final JTable patientTable = new JTable(patientModel);

    private final DefaultTableModel summaryModel = new DefaultTableModel(
            new String[]{"Mã Thuốc", "Tên Thuốc", "SL Yêu Cầu", "SL Tồn"}, 0) {
        @Override public boolean isCellEditable(int row, int col) {
            return col == 2 && row >= 0 && row < displayedSummaryRows.size() && displayedSummaryRows.get(row).isParent();
        }
    };
    private final JTable summaryTable = new JTable(summaryModel);

    private List<PatientGroup> allPatientGroups = List.of();
    private List<PatientGroup> visiblePatientGroups = List.of();
    private List<SummaryRow> displayedSummaryRows = List.of();
    private List<Lo> sourceBatches = List.of();
    private Map<Integer, BigDecimal> sourceStockByItem = Map.of();
    private Map<Integer, Lo> itemMetaById = Map.of();
    private final Map<Integer, BigDecimal> customQuantityOverrides = new LinkedHashMap<>();

    private boolean manualMode = false;
    private boolean updatingTables = false;
    private boolean saving = false;
    private boolean disposed = false;

    static void open(Window owner, TuTrucConnection data, Kho cabinet, Kho sourceWarehouse,
                     int departmentId, Runnable onSaved) {
        if (GraphicsEnvironment.isHeadless()) return;
        TuTrucNhapXuatBuHopThoai dialog = new TuTrucNhapXuatBuHopThoai(owner, data, cabinet, sourceWarehouse,
                departmentId, onSaved);
        dialog.setVisible(true);
    }

    private TuTrucNhapXuatBuHopThoai(Window owner, TuTrucConnection data, Kho cabinet, Kho sourceWarehouse,
                                   int departmentId, Runnable onSaved) {
        super(owner, buildWindowTitle(), ModalityType.DOCUMENT_MODAL);
        this.data = data;
        this.cabinet = cabinet;
        this.sourceWarehouse = sourceWarehouse;
        this.departmentId = departmentId;
        this.onSaved = onSaved;
        PhanQuyenNguCanh ctx = KhamBenhPhienNguCanh.current();
        this.session = ctx == null ? "" : ctx.sessionId().toString();

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { if (!saving) dispose(); }
            @Override public void windowClosed(WindowEvent e) { disposed = true; }
        });

        setContentPane(buildUi());
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1340, screen.width - 20), Math.min(760, screen.height - 30));
        setLocationRelativeTo(owner);

        wireEvents();
        loadDataFromDatabase();
    }

    private static String buildWindowTitle() {
        String user = NguoiDungPhien.getInstance().getFullName();
        if (user == null || user.isBlank()) user = "Quản Trị Hệ Thống";
        return "JTuongTech - Nhập Xuất Bù Cơ Số Tủ Trực   ----- Người đăng nhập : " + user + " -----";
    }

    private JPanel buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);

        // Top toolbar
        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setBackground(new Color(248, 250, 252));
        top.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, BORDER_GRAY),
                new EmptyBorder(6, 12, 6, 14)));

        JPanel topLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        topLeft.setOpaque(false);
        topLeft.add(new JLabel(new MenuBarsIcon()));

        styleFlatAction(btnPreviewSum, new Color(40, 128, 70));
        btnPreviewSum.setText("✓ Tổng Hợp Thử");
        topLeft.add(btnPreviewSum);

        styleFlatAction(btnManualPar, new Color(35, 95, 165));
        btnManualPar.setToolTipText("Hiển thị toàn bộ vật tư/hóa chất còn tồn ở kho cấp để nhập bù thủ công");
        topLeft.add(btnManualPar);

        top.add(topLeft, BorderLayout.WEST);

        JLabel title = new JLabel("NHẬP XUẤT BÙ TỦ TRỰC : " + cabinet.name() + " => " + sourceWarehouse.name());
        title.setFont(UngDungPhongChu.HEADER.deriveFont(Font.BOLD, 15.5f));
        title.setForeground(TITLE_RED);
        top.add(title, BorderLayout.EAST);
        root.add(top, BorderLayout.NORTH);

        // Split pane: Left (patients) | Right (aggregated items)
        JPanel leftPane = buildLeftPatientPane();
        JPanel rightPane = buildRightSummaryPane();

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPane, rightPane);
        split.setResizeWeight(0.52);
        split.setDividerSize(5);
        split.setBorder(null);
        split.setContinuousLayout(true);
        root.add(split, BorderLayout.CENTER);

        // Bottom footer
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setBackground(new Color(248, 250, 252));
        footer.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, BORDER_GRAY),
                new EmptyBorder(6, 10, 6, 10)));

        JPanel footerLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        footerLeft.setOpaque(false);
        styleFlatAction(btnSelectAll, new Color(35, 95, 175));
        styleFlatAction(btnUnselectAll, new Color(185, 45, 45));
        styleFlatAction(btnSelectByRoom, new Color(55, 65, 80));
        footerLeft.add(btnSelectAll);
        footerLeft.add(btnUnselectAll);
        footerLeft.add(btnSelectByRoom);
        footer.add(footerLeft, BorderLayout.WEST);

        lblStatus.setFont(UngDungPhongChu.SMALL);
        lblStatus.setForeground(new Color(70, 82, 98));
        lblStatus.setHorizontalAlignment(SwingConstants.CENTER);
        footer.add(lblStatus, BorderLayout.CENTER);

        btnSave.setFont(UngDungPhongChu.BODY_BOLD);
        btnSave.setIcon(new SaveIcon());
        btnSave.setIconTextGap(8);
        btnSave.setBackground(SAVE_YELLOW);
        btnSave.setOpaque(true);
        btnSave.setBorder(new LineBorder(new Color(195, 168, 90)));
        btnSave.setPreferredSize(new Dimension(118, 32));
        btnSave.setFocusPainted(false);
        btnSave.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnSave.setEnabled(false);
        footer.add(btnSave, BorderLayout.EAST);

        root.add(footer, BorderLayout.SOUTH);
        return root;
    }

    private JPanel buildLeftPatientPane() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.add(buildSearchBar(txtSearchLeft, "Tìm kiếm (Ctrl+F)"), BorderLayout.NORTH);

        configureTable(patientTable);
        patientTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] widths = {30, 96, 165, 155, 68, 72, 130};
        for (int i = 0; i < widths.length; i++) {
            patientTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        DefaultTableCellRenderer redTextRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, v, sel, false, r, c);
                lbl.setFont(UngDungPhongChu.SMALL);
                lbl.setBorder(new EmptyBorder(0, 5, 0, 5));
                if (!sel) {
                    lbl.setBackground(r % 2 == 0 ? Color.WHITE : new Color(250, 251, 253));
                    lbl.setForeground(ROW_RED);
                }
                return lbl;
            }
        };
        for (int i = 1; i < patientTable.getColumnCount(); i++) {
            patientTable.getColumnModel().getColumn(i).setCellRenderer(redTextRenderer);
        }

        JScrollPane scroll = new JScrollPane(patientTable);
        scroll.setBorder(new MatteBorder(1, 0, 0, 0, BORDER_GRAY));
        scroll.getViewport().setBackground(Color.WHITE);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildRightSummaryPane() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.add(buildSearchBar(txtSearchRight, "Tìm kiếm (Ctrl+F)"), BorderLayout.NORTH);

        configureTable(summaryTable);
        summaryTable.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        summaryTable.getColumnModel().getColumn(0).setPreferredWidth(115);
        summaryTable.getColumnModel().getColumn(1).setPreferredWidth(295);
        summaryTable.getColumnModel().getColumn(2).setPreferredWidth(92);
        summaryTable.getColumnModel().getColumn(3).setPreferredWidth(92);

        DefaultTableCellRenderer summaryRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, v, sel, false, r, c);
                boolean parent = r >= 0 && r < displayedSummaryRows.size() && displayedSummaryRows.get(r).isParent();
                lbl.setFont(parent ? UngDungPhongChu.SMALL_BOLD : UngDungPhongChu.SMALL);
                lbl.setHorizontalAlignment(c >= 2 ? SwingConstants.RIGHT : SwingConstants.LEFT);
                lbl.setBorder(new EmptyBorder(0, 6, 0, 6));
                if (!sel) {
                    lbl.setBackground(parent ? new Color(249, 251, 255) : Color.WHITE);
                    lbl.setForeground(parent ? new Color(20, 28, 38) : new Color(65, 74, 88));
                }
                return lbl;
            }
        };
        for (int i = 0; i < summaryTable.getColumnCount(); i++) {
            summaryTable.getColumnModel().getColumn(i).setCellRenderer(summaryRenderer);
        }

        JScrollPane scroll = new JScrollPane(summaryTable);
        scroll.setBorder(new MatteBorder(1, 0, 0, 0, BORDER_GRAY));
        scroll.getViewport().setBackground(Color.WHITE);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildSearchBar(JTextField field, String placeholder) {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(SEARCH_YELLOW);
        bar.setBorder(new MatteBorder(0, 0, 1, 0, BORDER_GRAY));

        field.setFont(UngDungPhongChu.BODY);
        field.setBackground(SEARCH_YELLOW);
        field.setBorder(new EmptyBorder(4, 8, 4, 6));
        field.putClientProperty("JTextField.placeholderText", placeholder);
        bar.add(field, BorderLayout.CENTER);

        JButton btnFind = new JButton("🔍");
        btnFind.setFont(UngDungPhongChu.SMALL);
        btnFind.setFocusable(false);
        btnFind.setBorder(new MatteBorder(0, 1, 0, 0, BORDER_GRAY));
        btnFind.setPreferredSize(new Dimension(30, 26));
        btnFind.setBackground(new Color(245, 247, 250));
        btnFind.addActionListener(e -> field.requestFocusInWindow());
        bar.add(btnFind, BorderLayout.EAST);
        return bar;
    }

    private void configureTable(JTable table) {
        table.setFont(UngDungPhongChu.SMALL);
        table.setRowHeight(24);
        table.setShowGrid(true);
        table.setGridColor(new Color(228, 233, 240));
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(new Color(214, 233, 252));
        table.setSelectionForeground(new Color(20, 25, 35));
        table.getTableHeader().setPreferredSize(new Dimension(0, 25));
        table.getTableHeader().setBackground(HEADER_BG);
        table.getTableHeader().setFont(UngDungPhongChu.SMALL_BOLD);
    }

    private void styleFlatAction(JButton btn, Color fg) {
        btn.setFont(UngDungPhongChu.SMALL_BOLD);
        btn.setForeground(fg);
        btn.setContentAreaFilled(false);
        btn.setBorder(new EmptyBorder(4, 6, 4, 6));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private void wireEvents() {
        // Ctrl+F focuses left search
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ctrl F"), "focusSearch");
        getRootPane().getActionMap().put("focusSearch", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                txtSearchLeft.requestFocusInWindow();
                txtSearchLeft.selectAll();
            }
        });

        DocumentListener leftFilter = simpleDocListener(this::refreshPatientTable);
        txtSearchLeft.getDocument().addDocumentListener(leftFilter);
        DocumentListener rightFilter = simpleDocListener(this::rebuildSummaryTable);
        txtSearchRight.getDocument().addDocumentListener(rightFilter);

        patientModel.addTableModelListener(e -> {
            if (updatingTables || e.getColumn() != 0) return;
            int row = e.getFirstRow();
            if (row >= 0 && row < visiblePatientGroups.size()) {
                boolean checked = Boolean.TRUE.equals(patientModel.getValueAt(row, 0));
                visiblePatientGroups.get(row).selected = checked;
                customQuantityOverrides.clear();
                rebuildSummaryTable();
            }
        });

        summaryModel.addTableModelListener(e -> {
            if (updatingTables || e.getColumn() != 2) return;
            int row = e.getFirstRow();
            if (row >= 0 && row < displayedSummaryRows.size() && displayedSummaryRows.get(row).isParent()) {
                SummaryRow sr = displayedSummaryRows.get(row);
                try {
                    BigDecimal val = parseQty(summaryModel.getValueAt(row, 2));
                    if (val.signum() < 0) throw new NumberFormatException();
                    customQuantityOverrides.put(sr.itemId, val);
                    lblStatus.setText("Đã điều chỉnh SL yêu cầu cho " + sr.code + ".");
                } catch (NumberFormatException ex) {
                    lblStatus.setText("SL Yêu Cầu phải là số hợp lệ >= 0.");
                }
            }
        });

        btnSelectAll.addActionListener(e -> {
            for (PatientGroup g : visiblePatientGroups) g.selected = true;
            customQuantityOverrides.clear();
            refreshPatientTable();
            rebuildSummaryTable();
        });
        btnUnselectAll.addActionListener(e -> {
            for (PatientGroup g : visiblePatientGroups) g.selected = false;
            customQuantityOverrides.clear();
            refreshPatientTable();
            rebuildSummaryTable();
        });
        btnSelectByRoom.addActionListener(e -> selectByOrderingRoom());
        btnPreviewSum.addActionListener(e -> {
            rebuildSummaryTable();
            lblStatus.setText("Đã tổng hợp thử " + countRequestedItems() + " mặt hàng cần bù.");
        });
        btnManualPar.addActionListener(e -> {
            manualMode = !manualMode;
            btnManualPar.setText(manualMode ? "✓ Đang hiện tất cả VT kho cấp" : "Nhập bù cơ số");
            rebuildSummaryTable();
        });
        btnSave.addActionListener(e -> submitReplenishment());
    }

    private void loadDataFromDatabase() {
        PhanQuyenNguCanh ctx = KhamBenhPhienNguCanh.current();
        if (ctx == null) {
            lblStatus.setText("Vui lòng đăng nhập lại.");
            return;
        }
        lblStatus.setText("Đang tải nhu cầu hao phí bệnh nhân và tồn kho cấp...");
        TuTrucVatTuDesktop.async(() -> new Object[]{
                data.getAvailableDemand(ctx, cabinet.id(), departmentId),
                data.getStock(ctx, sourceWarehouse.id())
        }, loaded -> {
            if (disposed || !TuTrucVatTuDesktop.current(session)) return;
            @SuppressWarnings("unchecked")
            List<NhuCauBu> demands = (List<NhuCauBu>) loaded[0];
            @SuppressWarnings("unchecked")
            List<Lo> stock = (List<Lo>) loaded[1];

            LocalDate today = LocalDate.now();
            sourceBatches = stock.stream()
                    .filter(b -> b.replenishmentCategory() != null && b.expiry() != null && !b.expiry().isBefore(today))
                    .toList();

            Map<Integer, BigDecimal> stockTotals = new LinkedHashMap<>();
            Map<Integer, Lo> meta = new LinkedHashMap<>();
            for (Lo b : sourceBatches) {
                stockTotals.merge(b.itemId(), b.quantity(), BigDecimal::add);
                meta.putIfAbsent(b.itemId(), b);
            }
            sourceStockByItem = stockTotals;
            itemMetaById = meta;

            // Group demands by patient + orderingRoom
            Map<String, PatientGroup> byPatient = new LinkedHashMap<>();
            for (NhuCauBu d : demands) {
                String pCode = safe(d.patientCode()).isEmpty() ? ("HAOPHI-" + d.id()) : d.patientCode().trim();
                String pName = safe(d.patientName()).isEmpty() ? "Hao phí tủ trực (không gắn BN)" : d.patientName().trim();
                String room = safe(d.orderingRoom());
                String key = pCode + "|" + room;
                PatientGroup grp = byPatient.computeIfAbsent(key, k -> new PatientGroup(
                        pCode, pName, room, safe(d.gender()), safe(d.ageText()), safe(d.bhytNumber()), true));
                grp.demands.add(d);
            }
            allPatientGroups = new ArrayList<>(byPatient.values());

            if (allPatientGroups.isEmpty() && !sourceStockByItem.isEmpty()) {
                manualMode = true;
                btnManualPar.setText("✓ Đang hiện tất cả VT kho cấp");
            }

            refreshPatientTable();
            rebuildSummaryTable();
            btnSave.setEnabled(!sourceStockByItem.isEmpty());

            if (allPatientGroups.isEmpty()) {
                lblStatus.setText(sourceStockByItem.isEmpty()
                        ? "Kho cấp chưa có vật tư / hóa chất còn hạn."
                        : "Chưa có hao phí bệnh nhân chờ bù — đang hiện danh sách VT kho cấp để nhập SL Yêu Cầu.");
            } else {
                lblStatus.setText("Tìm thấy " + allPatientGroups.size() + " bệnh nhân cần bù hao phí. Kiểm tra và bấm Lưu.");
            }
        }, err -> {
            if (!disposed) {
                lblStatus.setText("Không tải được dữ liệu: " + Objects.toString(err.getMessage(), ""));
            }
        });
    }

    private void refreshPatientTable() {
        String q = safe(txtSearchLeft.getText()).toLowerCase(Locale.ROOT);
        List<PatientGroup> filtered = new ArrayList<>();
        for (PatientGroup g : allPatientGroups) {
            if (q.isEmpty()
                    || g.patientCode.toLowerCase(Locale.ROOT).contains(q)
                    || g.patientName.toLowerCase(Locale.ROOT).contains(q)
                    || g.orderingRoom.toLowerCase(Locale.ROOT).contains(q)
                    || g.bhytNumber.toLowerCase(Locale.ROOT).contains(q)) {
                filtered.add(g);
            }
        }
        visiblePatientGroups = filtered;
        updatingTables = true;
        try {
            patientModel.setRowCount(0);
            for (PatientGroup g : visiblePatientGroups) {
                patientModel.addRow(new Object[]{
                        g.selected, g.patientCode, g.patientName, g.orderingRoom, g.gender, g.ageText, g.bhytNumber
                });
            }
        } finally {
            updatingTables = false;
        }
    }

    private void rebuildSummaryTable() {
        if (summaryTable.isEditing()) summaryTable.getCellEditor().stopCellEditing();
        String q = safe(txtSearchRight.getText()).toLowerCase(Locale.ROOT);

        // Aggregate selected patient demands by itemId
        Map<Integer, List<PatientDemandLine>> childrenByItem = new LinkedHashMap<>();
        Map<Integer, String> codeByItem = new LinkedHashMap<>();
        Map<Integer, String> nameByItem = new LinkedHashMap<>();

        for (PatientGroup g : allPatientGroups) {
            if (!g.selected) continue;
            for (NhuCauBu d : g.demands) {
                codeByItem.putIfAbsent(d.itemId(), safe(d.code()));
                nameByItem.putIfAbsent(d.itemId(), safe(d.name()));
                childrenByItem.computeIfAbsent(d.itemId(), k -> new ArrayList<>())
                        .add(new PatientDemandLine(g, d));
            }
        }

        // If manualMode is active, include all items available in source warehouse
        if (manualMode) {
            for (Map.Entry<Integer, Lo> entry : itemMetaById.entrySet()) {
                int itemId = entry.getKey();
                Lo meta = entry.getValue();
                codeByItem.putIfAbsent(itemId, safe(meta.code()));
                nameByItem.putIfAbsent(itemId, safe(meta.name()));
                childrenByItem.computeIfAbsent(itemId, k -> new ArrayList<>());
            }
        }

        List<SummaryRow> rows = new ArrayList<>();
        for (Integer itemId : codeByItem.keySet()) {
            String code = codeByItem.get(itemId);
            String name = nameByItem.get(itemId);
            if (!q.isEmpty()
                    && !code.toLowerCase(Locale.ROOT).contains(q)
                    && !name.toLowerCase(Locale.ROOT).contains(q)) {
                continue;
            }
            List<PatientDemandLine> children = childrenByItem.getOrDefault(itemId, List.of());
            BigDecimal demandSum = children.stream()
                    .map(c -> c.demand.quantityAvailable())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal reqQty = customQuantityOverrides.getOrDefault(itemId, demandSum);
            BigDecimal availStock = sourceStockByItem.getOrDefault(itemId, BigDecimal.ZERO);

            rows.add(SummaryRow.parent(itemId, code, name, reqQty, availStock));
            for (PatientDemandLine ch : children) {
                String info = ch.group.patientName
                        + (ch.group.ageText.isEmpty() ? "" : " ( " + ch.group.ageText + " )")
                        + (ch.group.gender.isEmpty() ? "" : " - " + ch.group.gender);
                rows.add(SummaryRow.child(itemId, ch.group.patientCode, info, ch.demand.quantityAvailable()));
            }
        }

        displayedSummaryRows = rows;
        updatingTables = true;
        try {
            summaryModel.setRowCount(0);
            for (SummaryRow r : displayedSummaryRows) {
                if (r.isParent()) {
                    summaryModel.addRow(new Object[]{
                            "⊟ " + r.code, r.name, formatQty(r.requestedQty), formatQty(r.availableStock)
                    });
                } else {
                    summaryModel.addRow(new Object[]{
                            "   └─ " + r.code, r.name, formatQty(r.requestedQty), ""
                    });
                }
            }
        } finally {
            updatingTables = false;
        }
    }

    private void selectByOrderingRoom() {
        Set<String> rooms = new LinkedHashSet<>();
        for (PatientGroup g : allPatientGroups) {
            rooms.add(g.orderingRoom.isEmpty() ? "(Không rõ phòng)" : g.orderingRoom);
        }
        if (rooms.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Chưa có bệnh nhân nào trong danh sách.",
                    "Chọn Theo Phòng Chỉ Định", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String[] roomArr = rooms.toArray(String[]::new);
        String chosen = (String) JOptionPane.showInputDialog(
                this, "Chọn Phòng Chỉ Định muốn lấy:", "Chọn Theo Phòng Chỉ Định",
                JOptionPane.QUESTION_MESSAGE, null, roomArr, roomArr[0]);
        if (chosen == null) return;
        for (PatientGroup g : allPatientGroups) {
            String r = g.orderingRoom.isEmpty() ? "(Không rõ phòng)" : g.orderingRoom;
            g.selected = r.equals(chosen);
        }
        customQuantityOverrides.clear();
        refreshPatientTable();
        rebuildSummaryTable();
        lblStatus.setText("Đã chọn bệnh nhân thuộc phòng: " + chosen);
    }

    private int countRequestedItems() {
        int count = 0;
        for (SummaryRow r : displayedSummaryRows) {
            if (r.isParent() && r.requestedQty != null && r.requestedQty.signum() > 0) count++;
        }
        return count;
    }

    private void submitReplenishment() {
        if (saving || disposed) return;
        if (summaryTable.isEditing() && !summaryTable.getCellEditor().stopCellEditing()) return;

        Map<Integer, BigDecimal> requestedByItem = new LinkedHashMap<>();
        Map<Integer, List<NhuCauBu>> selectedDemandsByItem = new LinkedHashMap<>();
        for (PatientGroup g : allPatientGroups) {
            if (!g.selected) continue;
            for (NhuCauBu d : g.demands) {
                selectedDemandsByItem.computeIfAbsent(d.itemId(), k -> new ArrayList<>()).add(d);
            }
        }

        for (int i = 0; i < displayedSummaryRows.size(); i++) {
            SummaryRow sr = displayedSummaryRows.get(i);
            if (!sr.isParent()) continue;
            BigDecimal qty;
            try {
                qty = parseQty(summaryModel.getValueAt(i, 2));
                if (qty.signum() < 0 || qty.scale() > 4) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                lblStatus.setText("SL Yêu Cầu không hợp lệ tại mã " + sr.code + ".");
                JOptionPane.showMessageDialog(this, "SL Yêu Cầu không hợp lệ tại mã " + sr.code + ".",
                        "Nhập Xuất Bù Tủ Trực", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (qty.signum() > 0) {
                BigDecimal avail = sourceStockByItem.getOrDefault(sr.itemId, BigDecimal.ZERO);
                if (qty.compareTo(avail) > 0) {
                    String msg = "SL Yêu Cầu của " + sr.code + " (" + formatQty(qty) + ") vượt tồn kho cấp (" + formatQty(avail) + ").";
                    lblStatus.setText(msg);
                    JOptionPane.showMessageDialog(this, msg, "Nhập Xuất Bù Tủ Trực", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                requestedByItem.put(sr.itemId, qty);
            }
        }

        if (requestedByItem.isEmpty()) {
            lblStatus.setText("Chưa có vật tư nào có SL Yêu Cầu > 0 để lưu.");
            JOptionPane.showMessageDialog(this, "Vui lòng chọn ít nhất một bệnh nhân hoặc nhập SL Yêu Cầu > 0.",
                    "Nhập Xuất Bù Tủ Trực", JOptionPane.WARNING_MESSAGE);
            return;
        }

        PhanQuyenNguCanh ctx = KhamBenhPhienNguCanh.current();
        if (ctx == null) {
            lblStatus.setText("Phiên đăng nhập không hợp lệ.");
            return;
        }

        List<DongYeuCau> lines = DeXuatNhapBuTuTruc.allocate(requestedByItem, selectedDemandsByItem);
        String note = "Nhập xuất bù tủ trực: " + cabinet.name() + " <= " + sourceWarehouse.name();
        YeuCau request = new YeuCau(cabinet.id(), sourceWarehouse.id(), note, lines, ctx, operationKey, departmentId);

        saving = true;
        btnSave.setEnabled(false);
        lblStatus.setText("Đang lưu phiếu yêu cầu nhập bù vào CSDL...");
        TuTrucVatTuDesktop.async(() -> data.requestReplenishment(request), result -> {
            if (disposed || !TuTrucVatTuDesktop.current(session)) return;
            if (result != null && result.isSuccess()) {
                dispose();
                if (onSaved != null) onSaved.run();
                return;
            }
            saving = false;
            btnSave.setEnabled(true);
            String err = result == null ? "Không lưu được yêu cầu nhập bù."
                    : result.getError().map(e -> e.message()).orElse("Không lưu được yêu cầu nhập bù.");
            lblStatus.setText(err);
            JOptionPane.showMessageDialog(this, err, "Nhập Xuất Bù Tủ Trực", JOptionPane.ERROR_MESSAGE);
        }, err -> {
            if (!disposed) {
                saving = false;
                btnSave.setEnabled(true);
                lblStatus.setText("Lỗi kết nối khi lưu yêu cầu.");
                JOptionPane.showMessageDialog(this, "Không xác nhận được kết quả lưu: " + err.getMessage(),
                        "Nhập Xuất Bù Tủ Trực", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private static BigDecimal parseQty(Object value) {
        String s = Objects.toString(value, "0").trim().replace(",", "");
        if (s.isEmpty()) return BigDecimal.ZERO;
        return new BigDecimal(s);
    }

    private static String formatQty(BigDecimal value) {
        if (value == null) return "0";
        return QTY_FMT.format(value);
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private static DocumentListener simpleDocListener(Runnable action) {
        return new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { action.run(); }
            @Override public void removeUpdate(DocumentEvent e) { action.run(); }
            @Override public void changedUpdate(DocumentEvent e) { action.run(); }
        };
    }

    private static final class PatientGroup {
        final String patientCode;
        final String patientName;
        final String orderingRoom;
        final String gender;
        final String ageText;
        final String bhytNumber;
        final List<NhuCauBu> demands = new ArrayList<>();
        boolean selected;

        PatientGroup(String patientCode, String patientName, String orderingRoom,
                     String gender, String ageText, String bhytNumber, boolean selected) {
            this.patientCode = patientCode;
            this.patientName = patientName;
            this.orderingRoom = orderingRoom;
            this.gender = gender;
            this.ageText = ageText;
            this.bhytNumber = bhytNumber;
            this.selected = selected;
        }
    }

    private record PatientDemandLine(PatientGroup group, NhuCauBu demand) {}

    private static final class SummaryRow {
        final boolean parent;
        final int itemId;
        final String code;
        final String name;
        final BigDecimal requestedQty;
        final BigDecimal availableStock;

        private SummaryRow(boolean parent, int itemId, String code, String name, BigDecimal requestedQty, BigDecimal availableStock) {
            this.parent = parent;
            this.itemId = itemId;
            this.code = code;
            this.name = name;
            this.requestedQty = requestedQty;
            this.availableStock = availableStock;
        }

        static SummaryRow parent(int itemId, String code, String name, BigDecimal req, BigDecimal stock) {
            return new SummaryRow(true, itemId, code, name, req, stock);
        }

        static SummaryRow child(int itemId, String code, String name, BigDecimal qty) {
            return new SummaryRow(false, itemId, code, name, qty, null);
        }

        boolean isParent() { return parent; }
    }

    private static final class MenuBarsIcon implements Icon {
        @Override public int getIconWidth() { return 20; }
        @Override public int getIconHeight() { return 16; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            g.setColor(new Color(72, 118, 175));
            g.fillRect(x, y + 1, 20, 3);
            g.fillRect(x, y + 6, 20, 3);
            g.fillRect(x, y + 11, 20, 3);
        }
    }

    private static final class SaveIcon implements Icon {
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(122, 108, 175));
            g2.fillRoundRect(x + 1, y + 1, 16, 16, 3, 3);
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 4, y + 2, 10, 5);
            g2.fillRect(x + 4, y + 10, 10, 6);
            g2.dispose();
        }
    }
}
