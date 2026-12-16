package vn.clinicmanagement.desktop.core.print;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;
import javax.print.attribute.standard.Copies;
import javax.print.attribute.standard.OrientationRequested;
import javax.print.attribute.standard.Sides;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Khung xem trước và in bảng nhiều trang dùng chung cho mọi mẫu biểu / danh mục / báo cáo:
 * - Tự động phân trang theo khổ giấy (A4/A5) và chiều giấy (Dọc/Ngang), lặp lại tiêu đề bảng ở mỗi trang.
 * - Thanh điều khiển trái đồng bộ với Phiếu Thu (chọn máy in, số bản, tùy chọn trang, 2 mặt, khổ/chiều giấy, PDF, CSV).
 * - Hỗ trợ tab Bản In (xem nhiều trang rời) và tab Dữ Liệu (bảng cuộn toàn bộ), kèm thanh Zoom dưới đáy.
 */
public final class PhieuInBangNhieuTrangBoCuc extends JPanel {

    public record TablePrintSpec(
            String reportTitle,
            String subtitle,
            String formCode,
            String categoryLabel,
            String leftSigner,
            String rightSigner,
            String[] columns,
            int[] widths,
            int[] alignments,
            List<Object[]> rows,
            String defaultExportName) {
        public TablePrintSpec {
            columns = columns != null ? columns : new String[0];
            widths = widths != null ? widths : new int[0];
            alignments = alignments != null ? alignments : new int[0];
            rows = rows != null ? List.copyOf(rows) : List.of();
        }
    }

    private static final Color SIDE_BG = new Color(243, 245, 248);
    private static final Color BORDER = new Color(195, 200, 208);
    private static final Color HEADER_BG = new Color(234, 239, 245);
    private static final int ROW_HEIGHT = 23;

    private final TablePrintSpec spec;
    private final Runnable onClose;
    private final DefaultTableModel fullModel;
    private final JComboBox<PrintService> printerCombo = new JComboBox<>();
    private final JSpinner copiesSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
    private final JCheckBox chkAutoPrint = new JCheckBox("In tự động");
    private final JCheckBox chkKeepOpen = new JCheckBox("In tiếp");
    private final JComboBox<String> scopeCombo = new JComboBox<>(new String[]{"In tất cả các trang", "Trang hiện tại", "Các trang chỉ định"});
    private final JTextField pageRangeField = new JTextField();
    private final JCheckBox chkDuplex = new JCheckBox("In 2 mặt");
    private final JComboBox<String> orientationCombo = new JComboBox<>(new String[]{"Chiều dọc", "Chiều ngang"});
    private final JComboBox<String> paperCombo = new JComboBox<>(new String[]{"A4 (210mm x 297mm)", "A5 (148mm x 210mm)"});
    private final JPanel pagesCanvas = new JPanel();
    private final JSlider zoomSlider = new JSlider(50, 150, 100);
    private final JLabel zoomLabel = new JLabel("100%");
    private final JLabel pageInfoLabel = new JLabel("Trang 1 / 1");
    private final JLabel bottomStatusLabel = new JLabel();

    private final List<JPanel> pagePanels = new ArrayList<>();
    private int currentPageIndex = 0;

    public PhieuInBangNhieuTrangBoCuc(TablePrintSpec spec, Runnable onClose) {
        super(new BorderLayout());
        this.spec = Objects.requireNonNull(spec, "spec");
        this.onClose = onClose;

        this.fullModel = new DefaultTableModel(spec.columns(), 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Object[] row : spec.rows()) {
            fullModel.addRow(row);
        }

        setBackground(Color.WHITE);
        loadPrinters();
        add(buildLeftSidebar(), BorderLayout.WEST);
        add(buildCenterTabs(), BorderLayout.CENTER);
        add(buildBottomBar(), BorderLayout.SOUTH);

        registerShortcuts();
        rebuildPages();
    }

    // Cài đặt hộp thoại các phím tắt
    public static void installDialogShortcuts(JDialog dialog, PhieuInBangNhieuTrangBoCuc panel) {
        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.getRootPane().registerKeyboardAction(
                e -> panel.printDocument(),
                KeyStroke.getKeyStroke(KeyEvent.VK_P, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    // Đăng ký các phím tắt
    private void registerShortcuts() {
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control P"), "print");
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("meta P"), "print");
        getActionMap().put("print", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { printDocument(); }
        });
    }

    // Tải danh sách máy in
    private void loadPrinters() {
        PrintService[] services = PrintServiceLookup.lookupPrintServices(null, null);
        PrintService def = PrintServiceLookup.lookupDefaultPrintService();
        printerCombo.setRenderer(new DefaultListCellRenderer() {
            // Hiển thị từng dòng trong danh sách
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean sel, boolean foc) {
                super.getListCellRendererComponent(list, value, index, sel, foc);
                setText(value instanceof PrintService ps ? ps.getName() : Objects.toString(value, "(Mặc định)"));
                return this;
            }
        });
        for (PrintService s : services) printerCombo.addItem(s);
        if (def != null) printerCombo.setSelectedItem(def);
    }

    // Dựng bên trái thanh bên
    private JPanel buildLeftSidebar() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setPreferredSize(new Dimension(214, 0));
        side.setBackground(SIDE_BG);
        side.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 0, 1, BORDER),
                new EmptyBorder(10, 10, 10, 10)));

        // Hàng nút In + Số bản
        JPanel printRow = new JPanel(new BorderLayout(8, 0));
        printRow.setOpaque(false);
        printRow.setMaximumSize(new Dimension(194, 70));
        printRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnPrint = new JButton("<html><center>In<br>(Ctrl+P)</center></html>", new PhieuInBieuTuong(false));
        btnPrint.setFont(UngDungPhongChu.SMALL_BOLD);
        btnPrint.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnPrint.setHorizontalTextPosition(SwingConstants.CENTER);
        btnPrint.setPreferredSize(new Dimension(80, 66));
        btnPrint.setFocusPainted(false);
        btnPrint.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnPrint.addActionListener(e -> printDocument());
        printRow.add(btnPrint, BorderLayout.WEST);

        JPanel copyPanel = new JPanel();
        copyPanel.setLayout(new BoxLayout(copyPanel, BoxLayout.Y_AXIS));
        copyPanel.setOpaque(false);
        JPanel spinRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        spinRow.setOpaque(false);
        JLabel lblCopy = new JLabel("Bản in");
        lblCopy.setFont(UngDungPhongChu.SMALL);
        copiesSpinner.setPreferredSize(new Dimension(44, 22));
        spinRow.add(lblCopy);
        spinRow.add(copiesSpinner);
        chkAutoPrint.setOpaque(false);
        chkAutoPrint.setFont(UngDungPhongChu.SMALL);
        chkKeepOpen.setOpaque(false);
        chkKeepOpen.setFont(UngDungPhongChu.SMALL);
        copyPanel.add(spinRow);
        copyPanel.add(chkAutoPrint);
        copyPanel.add(chkKeepOpen);
        printRow.add(copyPanel, BorderLayout.CENTER);
        side.add(printRow);
        side.add(Box.createVerticalStrut(10));

        // Máy In
        side.add(sectionTitle("Máy In"));
        styleCombo(printerCombo);
        side.add(printerCombo);
        side.add(Box.createVerticalStrut(8));

        // Tùy Chọn
        side.add(sectionTitle("Tùy Chọn"));
        styleCombo(scopeCombo);
        scopeCombo.addActionListener(e -> pageRangeField.setEnabled(scopeCombo.getSelectedIndex() == 2));
        side.add(scopeCombo);
        side.add(Box.createVerticalStrut(4));

        JPanel pageRow = new JPanel(new BorderLayout(4, 0));
        pageRow.setOpaque(false);
        pageRow.setMaximumSize(new Dimension(194, 24));
        pageRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lblRange = new JLabel("Trang in:");
        lblRange.setFont(UngDungPhongChu.SMALL);
        pageRangeField.setFont(UngDungPhongChu.SMALL);
        pageRangeField.setEnabled(false);
        pageRangeField.setToolTipText("Ví dụ: 1-3,5");
        pageRow.add(lblRange, BorderLayout.WEST);
        pageRow.add(pageRangeField, BorderLayout.CENTER);
        side.add(pageRow);

        chkDuplex.setOpaque(false);
        chkDuplex.setFont(UngDungPhongChu.SMALL);
        chkDuplex.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(chkDuplex);
        side.add(Box.createVerticalStrut(8));

        // Chiều giấy & Khổ giấy
        side.add(sectionTitle("Chiều giấy"));
        styleCombo(orientationCombo);
        orientationCombo.addActionListener(e -> rebuildPages());
        side.add(orientationCombo);
        side.add(Box.createVerticalStrut(6));

        side.add(sectionTitle("Khổ giấy"));
        styleCombo(paperCombo);
        paperCombo.addActionListener(e -> rebuildPages());
        side.add(paperCombo);
        side.add(Box.createVerticalStrut(12));

        // Xuất file & Đóng
        side.add(sectionTitle("Xuất file"));
        JButton btnPdf = sideButton("Xuất PDF", new PhieuInBieuTuong(true));
        btnPdf.addActionListener(e -> exportMultiPagePdf());
        JButton btnCsv = sideButton("Xuất CSV / Excel", null);
        btnCsv.addActionListener(e -> exportCsv());
        JButton btnClose = sideButton("Đóng (Esc)", null);
        btnClose.addActionListener(e -> { if (onClose != null) onClose.run(); });

        side.add(btnPdf);
        side.add(Box.createVerticalStrut(4));
        side.add(btnCsv);
        side.add(Box.createVerticalStrut(8));
        side.add(btnClose);
        side.add(Box.createVerticalGlue());
        return side;
    }

    // Dựng ở giữa các thẻ
    private JComponent buildCenterTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UngDungPhongChu.BODY);

        pagesCanvas.setLayout(new BoxLayout(pagesCanvas, BoxLayout.Y_AXIS));
        pagesCanvas.setBackground(PhieuInKhungHoTro.PREVIEW_BG);
        pagesCanvas.setBorder(new EmptyBorder(18, 24, 18, 24));

        JScrollPane previewScroll = new JScrollPane(pagesCanvas,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        previewScroll.setBorder(null);
        previewScroll.getViewport().setBackground(PhieuInKhungHoTro.PREVIEW_BG);
        previewScroll.getVerticalScrollBar().setUnitIncrement(28);
        tabs.addTab("Bản In", previewScroll);

        JTable dataTable = createStyledTable(fullModel, false);
        JScrollPane dataScroll = new JScrollPane(dataTable);
        dataScroll.setBorder(null);
        dataScroll.getViewport().setBackground(Color.WHITE);
        tabs.addTab("Dữ Liệu (" + fullModel.getRowCount() + ")", dataScroll);

        return tabs;
    }

    // Dựng phía dưới thanh
    private JPanel buildBottomBar() {
        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setBackground(new Color(246, 248, 251));
        bar.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(1, 0, 0, 0, BORDER),
                new EmptyBorder(3, 10, 3, 10)));
        bar.setPreferredSize(new Dimension(0, 28));

        bottomStatusLabel.setFont(UngDungPhongChu.SMALL);
        bar.add(bottomStatusLabel, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);

        JButton prevBtn = new JButton("◀");
        prevBtn.setMargin(new Insets(1, 6, 1, 6));
        prevBtn.setFocusPainted(false);
        prevBtn.addActionListener(e -> scrollToPage(currentPageIndex - 1));

        JButton nextBtn = new JButton("▶");
        nextBtn.setMargin(new Insets(1, 6, 1, 6));
        nextBtn.setFocusPainted(false);
        nextBtn.addActionListener(e -> scrollToPage(currentPageIndex + 1));

        pageInfoLabel.setFont(UngDungPhongChu.SMALL_BOLD);
        zoomSlider.setOpaque(false);
        zoomSlider.setPreferredSize(new Dimension(120, 20));
        zoomSlider.addChangeListener(e -> {
            zoomLabel.setText(zoomSlider.getValue() + "%");
            if (!zoomSlider.getValueIsAdjusting()) rebuildPages();
        });
        zoomLabel.setFont(UngDungPhongChu.SMALL_BOLD);

        right.add(prevBtn);
        right.add(pageInfoLabel);
        right.add(nextBtn);
        right.add(new JSeparator(SwingConstants.VERTICAL));
        right.add(new JLabel("Thu phóng:"));
        right.add(zoomSlider);
        right.add(zoomLabel);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    // Dựng lại các trang
    private void rebuildPages() {
        pagePanels.clear();
        pagesCanvas.removeAll();

        boolean landscape = orientationCombo.getSelectedIndex() == 1;
        boolean a5 = paperCombo.getSelectedIndex() == 1;
        double zoom = zoomSlider.getValue() / 100.0;

        int baseW = a5 ? (landscape ? 794 : 560) : (landscape ? 1122 : 794);
        int baseH = a5 ? (landscape ? 560 : 794) : (landscape ? 794 : 1122);
        int totalColW = 0;
        for (int w : spec.widths()) totalColW += w;
        int pageW = Math.max(baseW, totalColW + 64);
        int pageH = (int) Math.round(pageW * ((double) baseH / baseW));

        int headerH = 148;
        int tableHeaderH = 26;
        int signatureH = 115;
        int footerH = 26;
        int margins = 52;

        int totalRows = fullModel.getRowCount();
        List<int[]> pageRanges = new ArrayList<>();
        int idx = 0;
        if (totalRows == 0) {
            pageRanges.add(new int[]{0, 0});
        } else {
            while (idx < totalRows) {
                boolean isFirst = pageRanges.isEmpty();
                int avail = pageH - margins - (isFirst ? headerH : 28) - tableHeaderH - footerH;
                int maxRowsNoSign = Math.max(1, avail / ROW_HEIGHT);
                int maxRowsWithSign = Math.max(1, (avail - signatureH) / ROW_HEIGHT);
                int remaining = totalRows - idx;
                if (remaining <= maxRowsWithSign) {
                    pageRanges.add(new int[]{idx, totalRows});
                    idx = totalRows;
                } else {
                    int take = Math.min(remaining, maxRowsNoSign);
                    pageRanges.add(new int[]{idx, idx + take});
                    idx += take;
                    if (idx == totalRows) {
                        // Phần chữ ký không vừa trang cuối -> tạo trang cuối riêng chỉ chứa chữ ký nếu cần,
                        // nhưng nếu take > maxRowsWithSign thì tách bớt 4 dòng sang trang sau để chữ ký luôn kèm bảng.
                        int prevStart = pageRanges.get(pageRanges.size() - 1)[0];
                        if (take > 4) {
                            int split = prevStart + Math.max(1, take - 5);
                            pageRanges.set(pageRanges.size() - 1, new int[]{prevStart, split});
                            pageRanges.add(new int[]{split, totalRows});
                        }
                    }
                }
            }
        }

        int totalPages = pageRanges.size();
        for (int p = 0; p < totalPages; p++) {
            int[] range = pageRanges.get(p);
            JPanel paper = buildSinglePage(p, totalPages, range[0], range[1], pageW, pageH);
            pagePanels.add(paper);

            JPanel wrapper = wrapZoomed(paper, pageW, pageH, zoom);
            wrapper.setAlignmentX(Component.CENTER_ALIGNMENT);
            pagesCanvas.add(wrapper);
            if (p < totalPages - 1) pagesCanvas.add(Box.createVerticalStrut(18));
        }

        currentPageIndex = Math.min(currentPageIndex, Math.max(0, totalPages - 1));
        pageInfoLabel.setText("Trang " + (currentPageIndex + 1) + " / " + totalPages);
        bottomStatusLabel.setText(String.format("Tổng số: %d dòng | %d trang | %s",
                totalRows, totalPages, Objects.toString(spec.categoryLabel(), spec.formCode())));
        pagesCanvas.revalidate();
        pagesCanvas.repaint();
    }

    // Dựng đơn lẻ trang
    private JPanel buildSinglePage(int pageIdx, int totalPages, int startRow, int endRow, int pageW, int pageH) {
        JPanel paper = new JPanel(new BorderLayout(0, 8));
        paper.setBackground(Color.WHITE);
        paper.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(145, 150, 158), 1),
                new EmptyBorder(24, 28, 22, 28)));
        paper.setPreferredSize(new Dimension(pageW, pageH));

        if (pageIdx == 0) {
            paper.add(buildFirstPageNorth(), BorderLayout.NORTH);
        } else {
            JLabel cont = new JLabel(spec.reportTitle() + " (tiếp theo)", SwingConstants.CENTER);
            cont.setFont(UngDungPhongChu.SMALL_BOLD);
            cont.setForeground(new Color(71, 85, 105));
            cont.setBorder(new EmptyBorder(0, 0, 4, 0));
            paper.add(cont, BorderLayout.NORTH);
        }

        DefaultTableModel slice = new DefaultTableModel(spec.columns(), 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (int r = startRow; r < endRow; r++) {
            Object[] row = new Object[fullModel.getColumnCount()];
            for (int c = 0; c < row.length; c++) row[c] = fullModel.getValueAt(r, c);
            slice.addRow(row);
        }

        JTable pageTable = createStyledTable(slice, true);
        JPanel tableBox = new JPanel(new BorderLayout());
        tableBox.setOpaque(false);
        tableBox.add(pageTable.getTableHeader(), BorderLayout.NORTH);
        tableBox.add(pageTable, BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.add(tableBox, BorderLayout.NORTH);
        paper.add(center, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(0, 6));
        south.setOpaque(false);
        if (pageIdx == totalPages - 1) {
            south.add(buildSignatureBlock(), BorderLayout.CENTER);
        }
        JLabel pageNum = new JLabel("Trang " + (pageIdx + 1) + " / " + totalPages, SwingConstants.RIGHT);
        pageNum.setFont(UngDungPhongChu.SMALL);
        pageNum.setForeground(new Color(90, 98, 110));
        south.add(pageNum, BorderLayout.SOUTH);
        paper.add(south, BorderLayout.SOUTH);

        paper.setSize(pageW, pageH);
        paper.doLayout();
        return paper;
    }

    // Dựng đầu tiên trang phía trên
    private JPanel buildFirstPageNorth() {
        ThongTinCoSoIn.FacilityInfo info = ThongTinCoSoIn.current();
        JPanel topHeader = new JPanel(new BorderLayout(16, 4));
        topHeader.setOpaque(false);

        JPanel facilityBox = new JPanel(new GridLayout(0, 1, 0, 2));
        facilityBox.setOpaque(false);
        JLabel lblGov = new JLabel(info.upperGoverningBody());
        lblGov.setFont(UngDungPhongChu.SMALL);
        JLabel lblFac = new JLabel(info.upperFacilityName());
        lblFac.setFont(UngDungPhongChu.BODY_BOLD);
        String addrLine = info.address() + (info.phone().isBlank() ? "" : (info.address().isBlank() ? "ĐT: " : " - ĐT: ") + info.phone());
        JLabel lblAddr = new JLabel(addrLine);
        lblAddr.setFont(UngDungPhongChu.SMALL);
        if (!info.upperGoverningBody().isBlank()) facilityBox.add(lblGov);
        if (!info.upperFacilityName().isBlank()) facilityBox.add(lblFac);
        if (!addrLine.isBlank()) facilityBox.add(lblAddr);

        JPanel metaBox = new JPanel(new GridLayout(0, 1, 0, 2));
        metaBox.setOpaque(false);
        JLabel lblForm = new JLabel(Objects.toString(spec.formCode(), ""), SwingConstants.RIGHT);
        lblForm.setFont(UngDungPhongChu.BODY_BOLD);
        JLabel lblTime = new JLabel("Ngày in: " + DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy").format(LocalDateTime.now()), SwingConstants.RIGHT);
        lblTime.setFont(UngDungPhongChu.SMALL);
        metaBox.add(lblForm);
        metaBox.add(lblTime);

        topHeader.add(facilityBox, BorderLayout.WEST);
        topHeader.add(metaBox, BorderLayout.EAST);

        JPanel titleBox = new JPanel(new GridLayout(0, 1, 0, 4));
        titleBox.setOpaque(false);
        titleBox.setBorder(new EmptyBorder(8, 0, 4, 0));
        JLabel lblTitle = new JLabel(spec.reportTitle(), SwingConstants.CENTER);
        lblTitle.setFont(new Font(UngDungPhongChu.FAMILY, Font.BOLD, 16));
        lblTitle.setForeground(new Color(15, 23, 42));
        titleBox.add(lblTitle);

        if (spec.subtitle() != null && !spec.subtitle().isBlank()) {
            JLabel lblSub = new JLabel(spec.subtitle(), SwingConstants.CENTER);
            lblSub.setFont(UngDungPhongChu.SMALL);
            lblSub.setForeground(new Color(71, 85, 105));
            titleBox.add(lblSub);
        }

        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.add(topHeader, BorderLayout.NORTH);
        north.add(titleBox, BorderLayout.CENTER);
        return north;
    }

    // Dựng chữ ký khối
    private JPanel buildSignatureBlock() {
        JPanel signPanel = new JPanel(new GridLayout(1, 2, 40, 0));
        signPanel.setOpaque(false);
        signPanel.setBorder(new EmptyBorder(12, 20, 4, 20));

        String userFull = NguoiDungPhien.getInstance().getFullName();
        if (userFull == null || userFull.isBlank()) userFull = NguoiDungPhien.getInstance().getUsername();
        String today = DateTimeFormatter.ofPattern("'Ngày' dd 'tháng' MM 'năm' yyyy").format(LocalDateTime.now());

        signPanel.add(signColumn(spec.leftSigner(), "(Ký, ghi rõ họ tên)", userFull));
        signPanel.add(signColumn(spec.rightSigner(), today, "(Ký, đóng dấu)"));
        return signPanel;
    }

    // Tạo vùng ký tên cột
    private static JPanel signColumn(String title, String sub, String name) {
        JPanel p = new JPanel(new GridLayout(0, 1, 0, 3));
        p.setOpaque(false);
        JLabel lSub = new JLabel(sub, SwingConstants.CENTER);
        lSub.setFont(UngDungPhongChu.SMALL);
        JLabel lTitle = new JLabel(title, SwingConstants.CENTER);
        lTitle.setFont(UngDungPhongChu.BODY_BOLD);
        JLabel lSpace = new JLabel(" ", SwingConstants.CENTER);
        lSpace.setPreferredSize(new Dimension(10, 36));
        JLabel lName = new JLabel(name == null ? "" : name, SwingConstants.CENTER);
        lName.setFont(UngDungPhongChu.BODY_BOLD);
        p.add(lSub);
        p.add(lTitle);
        p.add(lSpace);
        p.add(lName);
        return p;
    }

    // Bọc giao diện thu phóng
    private static JPanel wrapZoomed(JPanel paper, int pageW, int pageH, double zoom) {
        if (Math.abs(zoom - 1.0) < 0.01) return paper;
        int zw = (int) Math.round(pageW * zoom);
        int zh = (int) Math.round(pageH * zoom);
        JPanel zoomed = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.scale(zoom, zoom);
                paper.printAll(g2);
                g2.dispose();
            }
        };
        zoomed.setBackground(Color.WHITE);
        zoomed.setPreferredSize(new Dimension(zw, zh));
        zoomed.setMaximumSize(new Dimension(zw, zh));
        return zoomed;
    }

    // Tạo styled bảng
    private JTable createStyledTable(DefaultTableModel model, boolean forPrint) {
        JTable t = new JTable(model);
        t.setFont(UngDungPhongChu.BODY);
        t.setRowHeight(ROW_HEIGHT);
        t.setGridColor(BORDER);
        t.setShowGrid(true);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        t.getTableHeader().setFont(UngDungPhongChu.BODY_BOLD);
        t.getTableHeader().setBackground(HEADER_BG);
        t.getTableHeader().setPreferredSize(new Dimension(0, 26));
        t.getTableHeader().setReorderingAllowed(false);

        for (int i = 0; i < spec.widths().length && i < t.getColumnModel().getColumnCount(); i++) {
            var col = t.getColumnModel().getColumn(i);
            col.setPreferredWidth(spec.widths()[i]);
            final int align = i < spec.alignments().length ? spec.alignments()[i] : SwingConstants.LEFT;
            col.setCellRenderer(new DefaultTableCellRenderer() {
                // Hiển thị nội dung từng ô trong bảng
                @Override
                public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean foc, int r, int c) {
                    super.getTableCellRendererComponent(tbl, val, !forPrint && sel, false, r, c);
                    setHorizontalAlignment(align);
                    setBorder(new EmptyBorder(0, 6, 0, 6));
                    if (forPrint) {
                        setBackground(Color.WHITE);
                        setForeground(Color.BLACK);
                    }
                    return this;
                }
            });
        }
        return t;
    }

    // Cuộn tới đến trang
    private void scrollToPage(int index) {
        if (pagePanels.isEmpty()) return;
        currentPageIndex = Math.max(0, Math.min(pagePanels.size() - 1, index));
        pageInfoLabel.setText("Trang " + (currentPageIndex + 1) + " / " + pagePanels.size());
        Component target = pagesCanvas.getComponent(currentPageIndex * 2);
        if (target instanceof JComponent jc) {
            pagesCanvas.scrollRectToVisible(jc.getBounds());
        }
    }

    // In document
    public void printDocument() {
        if (pagePanels.isEmpty()) return;
        List<JPanel> targetPages = resolvePagesToPrint();
        if (targetPages.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Khoảng trang in không hợp lệ.", "In Tài Liệu", JOptionPane.WARNING_MESSAGE);
            return;
        }

        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName(spec.reportTitle());
        if (printerCombo.getSelectedItem() instanceof PrintService ps) {
            try { job.setPrintService(ps); } catch (PrinterException ignored) {}
        }

        PageFormat pf = job.defaultPage();
        boolean landscape = orientationCombo.getSelectedIndex() == 1;
        boolean a5 = paperCombo.getSelectedIndex() == 1;
        Paper p = pf.getPaper();
        double wPt = a5 ? 419.53 : 595.28;
        double hPt = a5 ? 595.28 : 841.89;
        p.setSize(wPt, hPt);
        p.setImageableArea(18, 18, wPt - 36, hPt - 36);
        pf.setPaper(p);
        pf.setOrientation(landscape ? PageFormat.LANDSCAPE : PageFormat.PORTRAIT);

        job.setPrintable((Graphics g, PageFormat pageFormat, int pageIndex) -> {
            if (pageIndex < 0 || pageIndex >= targetPages.size()) return Printable.NO_SUCH_PAGE;
            JPanel paper = targetPages.get(pageIndex);
            Graphics2D g2 = (Graphics2D) g;
            g2.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            double scaleX = pageFormat.getImageableWidth() / Math.max(1, paper.getWidth());
            double scaleY = pageFormat.getImageableHeight() / Math.max(1, paper.getHeight());
            double scale = Math.min(1.0, Math.min(scaleX, scaleY));
            g2.scale(scale, scale);
            paper.printAll(g2);
            return Printable.PAGE_EXISTS;
        }, pf);

        PrintRequestAttributeSet attrs = new HashPrintRequestAttributeSet();
        attrs.add(new Copies((Integer) copiesSpinner.getValue()));
        attrs.add(landscape ? OrientationRequested.LANDSCAPE : OrientationRequested.PORTRAIT);
        if (chkDuplex.isSelected()) attrs.add(Sides.DUPLEX);

        boolean proceed = chkAutoPrint.isSelected() || job.printDialog(attrs);
        if (!proceed) return;
        try {
            job.print(attrs);
            if (!chkKeepOpen.isSelected() && onClose != null) onClose.run();
        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(this, "Không thể in tài liệu: " + ex.getMessage(), "Lỗi In", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Xác định các trang đến in
    private List<JPanel> resolvePagesToPrint() {
        int mode = scopeCombo.getSelectedIndex();
        if (mode == 1) {
            return List.of(pagePanels.get(Math.min(currentPageIndex, pagePanels.size() - 1)));
        }
        if (mode == 2) {
            Set<Integer> indices = new LinkedHashSet<>();
            String raw = pageRangeField.getText().trim();
            if (raw.isEmpty()) return List.of();
            for (String token : raw.split(",")) {
                String t = token.trim();
                if (t.isEmpty()) continue;
                try {
                    if (t.contains("-")) {
                        String[] parts = t.split("-", 2);
                        int start = Integer.parseInt(parts[0].trim());
                        int end = Integer.parseInt(parts[1].trim());
                        for (int i = Math.min(start, end); i <= Math.max(start, end); i++) {
                            if (i >= 1 && i <= pagePanels.size()) indices.add(i - 1);
                        }
                    } else {
                        int p = Integer.parseInt(t);
                        if (p >= 1 && p <= pagePanels.size()) indices.add(p - 1);
                    }
                } catch (NumberFormatException ex) {
                    return List.of();
                }
            }
            List<JPanel> out = new ArrayList<>();
            for (int i : indices) out.add(pagePanels.get(i));
            return out;
        }
        return pagePanels;
    }

    // Xuất nhiều trang file PDF
    private void exportMultiPagePdf() {
        if (pagePanels.isEmpty()) return;
        String base = (spec.defaultExportName() == null || spec.defaultExportName().isBlank()) ? "PhieuIn" : spec.defaultExportName();
        if (!base.toLowerCase().endsWith(".pdf")) base += ".pdf";

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Chọn nơi lưu tệp PDF");
        chooser.setSelectedFile(new File(base));
        chooser.setFileFilter(new FileNameExtensionFilter("PDF Document (*.pdf)", "pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        Path target = chooser.getSelectedFile().toPath();
        if (!target.getFileName().toString().toLowerCase().endsWith(".pdf")) {
            target = target.resolveSibling(target.getFileName() + ".pdf");
        }
        boolean landscape = orientationCombo.getSelectedIndex() == 1;
        boolean a5 = paperCombo.getSelectedIndex() == 1;
        try {
            PhieuInKhungHoTro.writePagesPdf(pagePanels, landscape, a5, target);
            JOptionPane.showMessageDialog(this, "Đã xuất " + pagePanels.size() + " trang PDF:\n" + target.toAbsolutePath(),
                    "Xuất PDF", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Không thể xuất PDF: " + ex.getMessage(), "Lỗi Xuất PDF", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Xuất file CSV
    private void exportCsv() {
        String base = (spec.defaultExportName() == null || spec.defaultExportName().isBlank()) ? "du-lieu" : spec.defaultExportName();
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(base + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();
        try (var out = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            out.write('\ufeff');
            for (int c = 0; c < fullModel.getColumnCount(); c++) {
                if (c > 0) out.write(',');
                out.write('"' + fullModel.getColumnName(c).replace("\"", "\"\"") + '"');
            }
            out.write("\r\n");
            for (int r = 0; r < fullModel.getRowCount(); r++) {
                for (int c = 0; c < fullModel.getColumnCount(); c++) {
                    if (c > 0) out.write(',');
                    String val = Objects.toString(fullModel.getValueAt(r, c), "");
                    out.write('"' + val.replace("\"", "\"\"") + '"');
                }
                out.write("\r\n");
            }
            JOptionPane.showMessageDialog(this, "Đã xuất " + fullModel.getRowCount() + " dòng thành công.", "Xuất CSV", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Không ghi được tệp CSV.", "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Lấy trang số lượng
    public int getPageCount() { return pagePanels.size(); }
    // Lấy dòng số lượng
    public int getRowCount() { return fullModel.getRowCount(); }

    // Tạo mục tiêu đề
    private static JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UngDungPhongChu.SMALL_BOLD);
        l.setForeground(new Color(45, 55, 72));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setBorder(new EmptyBorder(0, 0, 3, 0));
        return l;
    }

    // Định kiểu giao diện hộp chọn
    private static void styleCombo(JComboBox<?> combo) {
        combo.setFont(UngDungPhongChu.SMALL);
        combo.setMaximumSize(new Dimension(194, 24));
        combo.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    // Xử lý side nút bấm
    private static JButton sideButton(String text, Icon icon) {
        JButton b = icon != null ? new JButton(text, icon) : new JButton(text);
        b.setFont(UngDungPhongChu.SMALL_BOLD);
        b.setFocusPainted(false);
        b.setMaximumSize(new Dimension(194, 30));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
}
