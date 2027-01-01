package vn.clinicmanagement.desktop.core.print;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.reception.giaodien.TiepDonBieuTuong;

import javax.print.*;
import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;
import javax.print.attribute.standard.Copies;
import javax.print.attribute.standard.MediaTray;
import javax.print.attribute.standard.Sides;
import javax.swing.*;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.print.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

/**
 * Khung xem trước & in chuẩn dùng chung cho toàn bộ mẫu phiếu thu, phiếu hoàn tiền,
 * phiếu thanh toán thuốc và bảng kê chi phí.
 * Thanh bên trái: In, Bản in, Máy in, Tùy chọn, Chiều giấy, Khổ giấy, Xuất PDF.
 * Giữa: tờ giấy trắng có bóng đổ render trực tiếp từ Printable của từng loại phiếu.
 * Thanh đáy: điều hướng trang và thanh trượt thu phóng 40% - 200%.
 */
public final class KhungXemTruocInChuan extends JPanel {
    @FunctionalInterface
    public interface PrePrintHook {
        /** Chạy trước khi gửi máy in; gọi onReady.run() nếu hợp lệ để tiếp tục in. */
        void verify(Runnable onReady, Consumer<String> onStatus);
    }

    private static final double MM_TO_PT = 72.0 / 25.4;

    private final Printable printable;
    private final int pageCount;
    private final String jobName;
    private final String defaultPdfName;
    private final PrePrintHook prePrintHook;

    private final JComboBox<PrintService> cboMayIn = new JComboBox<>();
    private final JComboBox<MediaTray> cboKhay = new JComboBox<>();
    private final JSpinner spnBanSao = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
    private final JCheckBox chkInTuDong = new JCheckBox("In tự động");
    private final JCheckBox chkInTiep = new JCheckBox("In tiếp");
    private final JCheckBox chkIn2Mat = new JCheckBox("In 2 mặt");
    private final JCheckBox chkA5VaoA4 = new JCheckBox("In A5 vào khay giấy A4");
    private final JComboBox<String> cboPhamVi = new JComboBox<>(new String[]{"In tất cả các trang", "Trang hiện tại", "Các trang chỉ định"});
    private final JTextField txtKhoangTrang = new JTextField();
    private final JComboBox<String> cboHuongGiay = new JComboBox<>(new String[]{"Chiều dọc", "Chiều ngang"});
    private final JComboBox<String> cboKhoGiay = new JComboBox<>(new String[]{"A4 (210mm x 297mm)", "A5 (148mm x 210mm)"});
    private final JSpinner spnTrang;
    private final JSlider sldThuPhong = new JSlider(40, 200, 100);
    private final JLabel lblThuPhong = new JLabel("100%");
    private final JLabel lblTrangThai = new JLabel(" ");
    private final PaperCanvas canvas = new PaperCanvas();
    private final JButton btnIn = new JButton("In", new PhieuInBieuTuong(false));
    private final JButton btnPdf = new JButton("Pdf", new PhieuInBieuTuong(true));
    private final JButton btnExcel = new JButton("Excel", new PhieuInBieuTuong(true));

    private PageFormat customPageFormat;
    private boolean busy;
    private static boolean prefAutoPrint;
    private static boolean prefKeepOpen;

    public KhungXemTruocInChuan(Printable printable, int pageCount, String jobName, String defaultPdfName) {
        this(printable, pageCount, jobName, defaultPdfName, false, null);
    }

    public KhungXemTruocInChuan(
            Printable printable,
            int pageCount,
            String jobName,
            String defaultPdfName,
            boolean defaultA5,
            PrePrintHook prePrintHook) {
        this.printable = Objects.requireNonNull(printable, "printable");
        this.pageCount = Math.max(1, pageCount);
        this.jobName = jobName != null && !jobName.isBlank() ? jobName : "PhieuThu";
        this.defaultPdfName = defaultPdfName != null && !defaultPdfName.isBlank() ? defaultPdfName : (this.jobName + ".pdf");
        this.prePrintHook = prePrintHook;
        this.spnTrang = new JSpinner(new SpinnerNumberModel(1, 1, this.pageCount, 1));
        if (defaultA5) {
            cboKhoGiay.setSelectedIndex(1);
        }

        setLayout(new BorderLayout());
        setBackground(new Color(240, 240, 240));
        add(buildSidebar(), BorderLayout.WEST);

        JScrollPane scroll = new JScrollPane(canvas);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(22);
        add(scroll, BorderLayout.CENTER);
        add(buildBottomBar(), BorderLayout.SOUTH);

        btnIn.addActionListener(e -> requestPrint());
        btnPdf.addActionListener(e -> exportPdf());
        sldThuPhong.addChangeListener(e -> refreshPreview());
        spnTrang.addChangeListener(e -> refreshPreview());
        cboKhoGiay.addActionListener(e -> { customPageFormat = null; refreshPreview(); });
        cboHuongGiay.addActionListener(e -> { customPageFormat = null; refreshPreview(); });
        cboPhamVi.addActionListener(e -> txtKhoangTrang.setEnabled(cboPhamVi.getSelectedIndex() == 2));
        cboMayIn.addActionListener(e -> loadTrays());

        chkInTuDong.setSelected(prefAutoPrint);
        chkInTiep.setSelected(prefKeepOpen);
        chkInTuDong.addActionListener(e -> prefAutoPrint = chkInTuDong.isSelected());
        chkInTiep.addActionListener(e -> prefKeepOpen = chkInTiep.isSelected());
        txtKhoangTrang.setEnabled(false);

        loadPrinters();
        refreshPreview();
        bindShortcuts();
    }

    /** Mở cửa sổ xem trước in chuẩn full-screen làm việc cho bất kỳ Printable nào. */
    public static JDialog openDialog(
            Component parent,
            String windowTitle,
            Printable printable,
            int pageCount,
            String jobName,
            String defaultPdfName,
            boolean defaultA5) {
        if (GraphicsEnvironment.isHeadless()) return null;
        Window owner = parent != null ? SwingUtilities.getWindowAncestor(parent) : null;
        KhungXemTruocInChuan panel = new KhungXemTruocInChuan(printable, pageCount, jobName, defaultPdfName, defaultA5, null);
        JDialog dialog = new JDialog(owner, windowTitle, Dialog.ModalityType.MODELESS);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setContentPane(panel);
        dialog.setBounds(usableBounds(owner));
        dialog.setVisible(true);
        SwingUtilities.invokeLater(panel::refreshPreview);
        return dialog;
    }

    public static Rectangle usableBounds(Window owner) {
        GraphicsConfiguration gc = owner != null ? owner.getGraphicsConfiguration() : null;
        if (gc != null) {
            Rectangle b = gc.getBounds();
            Insets ins = Toolkit.getDefaultToolkit().getScreenInsets(gc);
            return new Rectangle(b.x + ins.left, b.y + ins.top,
                    b.width - ins.left - ins.right, b.height - ins.top - ins.bottom);
        }
        return GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
    }

    /** Chỉ các phiếu dạng bảng số liệu mới có nút Excel. */
    public void setExcelExport(Runnable xuat) {
        for (var cu : btnExcel.getActionListeners()) btnExcel.removeActionListener(cu);
        btnExcel.setVisible(xuat != null);
        if (xuat != null) btnExcel.addActionListener(e -> xuat.run());
    }

    public void setStatusText(String text) {
        lblTrangThai.setText(text == null || text.isBlank() ? " " : text);
    }

    private JPanel buildSidebar() {
        JPanel side = new JPanel(null);
        side.setPreferredSize(new Dimension(270, 680));
        side.setBackground(new Color(248, 248, 248));
        side.setBorder(new MatteBorder(0, 0, 0, 1, Color.GRAY));

        btnIn.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnIn.setHorizontalTextPosition(SwingConstants.CENTER);
        btnIn.setFont(UngDungPhongChu.PHIEU_IN_NUT);
        btnIn.setBorder(new LineBorder(new Color(95, 85, 185)));
        place(side, btnIn, 10, 8, 130, 108);

        place(side, new JLabel("Bản in"), 149, 9, 54, 22);
        place(side, spnBanSao, 204, 7, 52, 26);
        place(side, chkInTuDong, 149, 42, 110, 26);
        place(side, chkInTiep, 149, 72, 110, 26);

        addLabel(side, "Máy In", 8, 136, true);
        place(side, cboMayIn, 8, 159, 248, 30);
        place(side, cboKhay, 8, 192, 248, 28);

        JButton btnConfig = new JButton("<html><u>Cấu hình máy in</u></html>");
        btnConfig.setForeground(new Color(55, 50, 180));
        btnConfig.setBorderPainted(false);
        btnConfig.setContentAreaFilled(false);
        btnConfig.setMargin(new Insets(0, 0, 0, 0));
        btnConfig.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnConfig.addActionListener(e -> openPrinterSettings());
        place(side, btnConfig, 134, 224, 122, 24);

        addLabel(side, "Tùy Chọn", 8, 258, true);
        place(side, cboPhamVi, 8, 282, 248, 30);
        addLabel(side, "Trang in :", 8, 316, false);
        place(side, txtKhoangTrang, 94, 313, 162, 28);
        place(side, chkIn2Mat, 94, 345, 162, 26);

        addLabel(side, "Chiều giấy", 8, 379, false);
        place(side, cboHuongGiay, 8, 402, 248, 30);
        addLabel(side, "Khổ giấy", 8, 436, false);
        place(side, cboKhoGiay, 8, 459, 248, 30);
        place(side, chkA5VaoA4, 8, 492, 250, 27);

        addLabel(side, "Xuất File...", 8, 528, true);
        btnPdf.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnPdf.setHorizontalTextPosition(SwingConstants.CENTER);
        btnPdf.setFont(UngDungPhongChu.PHIEU_IN_NUT);
        btnPdf.setBorder(new LineBorder(new Color(95, 85, 185)));
        place(side, btnPdf, 8, 554, 120, 82);
        btnExcel.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnExcel.setHorizontalTextPosition(SwingConstants.CENTER);
        btnExcel.setFont(UngDungPhongChu.PHIEU_IN_NUT);
        btnExcel.setBorder(new LineBorder(new Color(95, 85, 185)));
        btnExcel.setVisible(false);
        place(side, btnExcel, 136, 554, 120, 82);

        for (Component c : side.getComponents()) {
            if (c != btnIn && c != btnPdf && c != btnExcel) {
                c.setFont(c instanceof JLabel && c.getFont().isBold() ? UngDungPhongChu.THAN_DAM : UngDungPhongChu.THAN);
            }
            if (c instanceof JComponent jc) {
                jc.setOpaque(!(c instanceof JCheckBox) && jc.isOpaque());
            }
        }
        btnConfig.setFont(UngDungPhongChu.NHO);
        return side;
    }

    private JPanel buildBottomBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setPreferredSize(new Dimension(1000, 54));
        bar.setBackground(new Color(246, 246, 246));
        bar.setBorder(new MatteBorder(1, 0, 0, 0, Color.GRAY));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        left.setOpaque(false);
        JButton btnMenu = new JButton(TiepDonBieuTuong.createMenuIcon());
        btnMenu.setPreferredSize(new Dimension(34, 34));
        btnMenu.setContentAreaFilled(false);
        btnMenu.setBorderPainted(false);
        btnMenu.setToolTipText("Đóng cửa sổ xem trước");
        btnMenu.addActionListener(e -> closeWindow());
        left.add(btnMenu);
        lblTrangThai.setFont(UngDungPhongChu.NHO);
        lblTrangThai.setForeground(new Color(70, 80, 95));
        left.add(lblTrangThai);
        bar.add(left, BorderLayout.WEST);

        JPanel center = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 10));
        center.setOpaque(false);
        JButton btnPrev = new JButton("◄");
        JButton btnNext = new JButton("►");
        btnPrev.addActionListener(e -> {
            int p = (int) spnTrang.getValue();
            if (p > 1) spnTrang.setValue(p - 1);
        });
        btnNext.addActionListener(e -> {
            int p = (int) spnTrang.getValue();
            if (p < pageCount) spnTrang.setValue(p + 1);
        });
        spnTrang.setPreferredSize(new Dimension(56, 28));
        center.add(btnPrev);
        center.add(spnTrang);
        center.add(new JLabel("/ " + pageCount));
        center.add(btnNext);
        bar.add(center, BorderLayout.CENTER);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 12));
        right.setOpaque(false);
        JButton btnMinus = new JButton("-");
        JButton btnPlus = new JButton("+");
        btnMinus.addActionListener(e -> sldThuPhong.setValue(Math.max(40, sldThuPhong.getValue() - 10)));
        btnPlus.addActionListener(e -> sldThuPhong.setValue(Math.min(200, sldThuPhong.getValue() + 10)));
        sldThuPhong.setPreferredSize(new Dimension(160, 24));
        sldThuPhong.setOpaque(false);
        lblThuPhong.setFont(UngDungPhongChu.THAN);
        right.add(lblThuPhong);
        right.add(btnMinus);
        right.add(sldThuPhong);
        right.add(btnPlus);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private void loadPrinters() {
        cboMayIn.removeAllItems();
        cboMayIn.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean sel, boolean focus) {
                return super.getListCellRendererComponent(list,
                        value instanceof PrintService ps ? ps.getName() : value, index, sel, focus);
            }
        });
        PrintService[] services = PrintServiceLookup.lookupPrintServices(null, null);
        PrintService def = PrintServiceLookup.lookupDefaultPrintService();
        for (PrintService s : services) cboMayIn.addItem(s);
        if (def != null) cboMayIn.setSelectedItem(def);
        loadTrays();
    }

    private void loadTrays() {
        cboKhay.removeAllItems();
        PrintService svc = (PrintService) cboMayIn.getSelectedItem();
        if (svc == null) return;
        Object vals = svc.getSupportedAttributeValues(javax.print.attribute.standard.Media.class, null, null);
        if (vals instanceof javax.print.attribute.standard.Media[] medias) {
            for (var m : medias) {
                if (m instanceof MediaTray tray) cboKhay.addItem(tray);
            }
        }
    }

    private void openPrinterSettings() {
        PrinterJob job = PrinterJob.getPrinterJob();
        PageFormat updated = job.pageDialog(currentPageFormat());
        if (updated != null) {
            customPageFormat = updated;
            refreshPreview();
        }
    }

    private PageFormat currentPageFormat() {
        if (customPageFormat != null) return (PageFormat) customPageFormat.clone();
        boolean isA5 = cboKhoGiay.getSelectedIndex() == 1;
        double wMm = isA5 ? 148.0 : 210.0;
        double hMm = isA5 ? 210.0 : 297.0;
        Paper paper = new Paper();
        paper.setSize(wMm * MM_TO_PT, hMm * MM_TO_PT);
        double margin = 24.0;
        paper.setImageableArea(margin, margin, paper.getWidth() - 2 * margin, paper.getHeight() - 2 * margin);
        PageFormat pf = new PageFormat();
        pf.setPaper(paper);
        pf.setOrientation(cboHuongGiay.getSelectedIndex() == 1 ? PageFormat.LANDSCAPE : PageFormat.PORTRAIT);
        return pf;
    }

    public void refreshPreview() {
        lblThuPhong.setText(sldThuPhong.getValue() + "%");
        canvas.revalidate();
        canvas.repaint();
    }

    private void requestPrint() {
        if (busy) return;
        if (prePrintHook != null) {
            prePrintHook.verify(this::executePrint, this::setStatusText);
        } else {
            executePrint();
        }
    }

    private void executePrint() {
        if (busy) return;
        PrintService svc = (PrintService) cboMayIn.getSelectedItem();
        if (svc == null) {
            JOptionPane.showMessageDialog(this, "Không tìm thấy máy in khả dụng.", "In phiếu", JOptionPane.WARNING_MESSAGE);
            return;
        }
        busy = true;
        btnIn.setEnabled(false);
        setStatusText("Đang gửi phiếu đến máy in…");
        PageFormat fmt = currentPageFormat();
        PrintRequestAttributeSet attrs = new HashPrintRequestAttributeSet();
        attrs.add(new Copies((int) spnBanSao.getValue()));
        if (chkIn2Mat.isSelected()) attrs.add(Sides.DUPLEX);
        if (cboKhay.getSelectedItem() instanceof MediaTray tray) attrs.add(tray);

        List<Integer> pagesToPrint = resolvePagesToPrint();

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                PrinterJob job = PrinterJob.getPrinterJob();
                job.setPrintService(svc);
                job.setJobName(jobName);
                Book book = new Book();
                for (int pageIdx : pagesToPrint) {
                    final int target = pageIdx;
                    book.append((g, pf, idx) -> printable.print(g, pf, target), fmt, 1);
                }
                job.setPageable(book);
                job.print(attrs);
                return null;
            }

            @Override
            protected void done() {
                busy = false;
                btnIn.setEnabled(cboMayIn.getItemCount() > 0);
                try {
                    get();
                    setStatusText("Đã gửi phiếu đến máy in.");
                    if (!chkInTiep.isSelected()) closeWindow();
                } catch (Exception ex) {
                    setStatusText("Không thể in phiếu.");
                    JOptionPane.showMessageDialog(KhungXemTruocInChuan.this,
                            "Không thể in phiếu: " + ex.getMessage(), "Lỗi in", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void exportPdf() {
        if (busy) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File(defaultPdfName));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path dest = chooser.getSelectedFile().toPath();
        if (!dest.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            dest = dest.resolveSibling(dest.getFileName() + ".pdf");
        }
        final Path outPath = dest;
        final PageFormat fmt = currentPageFormat();
        busy = true;
        btnPdf.setEnabled(false);
        setStatusText("Đang xuất tệp PDF…");

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                writePdf(outPath, fmt);
                return null;
            }

            @Override
            protected void done() {
                busy = false;
                btnPdf.setEnabled(true);
                try {
                    get();
                    setStatusText("Đã xuất PDF: " + outPath.getFileName());
                    JOptionPane.showMessageDialog(KhungXemTruocInChuan.this,
                            "Đã xuất PDF thành công:\n" + outPath.toAbsolutePath(),
                            "Xuất PDF", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    setStatusText("Lỗi xuất PDF.");
                    JOptionPane.showMessageDialog(KhungXemTruocInChuan.this,
                            "Không thể xuất PDF: " + ex.getMessage(), "Lỗi xuất PDF", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void writePdf(Path dest, PageFormat fmt) throws IOException {
        XuatPdfDichVu.recordToanBoTrangIn(printable, fmt, dest);
    }

    private List<Integer> resolvePagesToPrint() {
        int scope = cboPhamVi.getSelectedIndex();
        if (scope == 1) {
            return List.of(Math.max(0, Math.min(pageCount - 1, ((int) spnTrang.getValue()) - 1)));
        }
        if (scope == 2) {
            List<Integer> list = new ArrayList<>();
            for (String part : txtKhoangTrang.getText().split(",")) {
                String t = part.trim();
                if (t.isEmpty()) continue;
                try {
                    if (t.contains("-")) {
                        String[] bounds = t.split("-");
                        int a = Integer.parseInt(bounds[0].trim());
                        int b = Integer.parseInt(bounds[1].trim());
                        for (int p = Math.max(1, a); p <= Math.min(pageCount, b); p++) list.add(p - 1);
                    } else {
                        int p = Integer.parseInt(t);
                        if (p >= 1 && p <= pageCount) list.add(p - 1);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
            if (!list.isEmpty()) return list;
        }
        List<Integer> all = new ArrayList<>(pageCount);
        for (int i = 0; i < pageCount; i++) all.add(i);
        return all;
    }

    private void bindShortcuts() {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "closePreview");
        getActionMap().put("closePreview", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                closeWindow();
            }
        });
    }

    private void closeWindow() {
        Window w = SwingUtilities.getWindowAncestor(this);
        if (w != null) w.dispose();
    }

    private static void addLabel(JPanel p, String text, int x, int y, boolean bold) {
        JLabel l = new JLabel(text);
        l.setFont(bold ? UngDungPhongChu.THAN_DAM : UngDungPhongChu.THAN);
        place(p, l, x, y, 240, 22);
    }

    private static void place(JPanel p, JComponent c, int x, int y, int w, int h) {
        c.setBounds(x, y, w, h);
        p.add(c);
    }

    private final class PaperCanvas extends JPanel {
        PaperCanvas() {
            setBackground(new Color(240, 240, 240));
        }

        private static final double SCREEN_DPI_SCALE = 1.25;

        @Override
        public Dimension getPreferredSize() {
            PageFormat pf = currentPageFormat();
            double scale = (sldThuPhong.getValue() / 100.0) * SCREEN_DPI_SCALE;
            int w = (int) Math.ceil(pf.getWidth() * scale) + 64;
            int h = (int) Math.ceil(pf.getHeight() * scale) + 64;
            return new Dimension(w, h);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            PageFormat pf = currentPageFormat();
            double scale = (sldThuPhong.getValue() / 100.0) * SCREEN_DPI_SCALE;
            int pw = (int) Math.ceil(pf.getWidth() * scale);
            int ph = (int) Math.ceil(pf.getHeight() * scale);
            int x = Math.max(24, (getWidth() - pw) / 2);
            int y = 24;

            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2.setColor(new Color(0, 0, 0, 28));
                g2.fillRect(x + 4, y + 4, pw, ph);
                g2.setColor(Color.WHITE);
                g2.fillRect(x, y, pw, ph);
                g2.setColor(new Color(175, 180, 188));
                g2.drawRect(x, y, pw, ph);

                g2.clipRect(x + 1, y + 1, pw - 2, ph - 2);
                g2.translate(x, y);
                g2.scale(scale, scale);
                int pageIndex = Math.max(0, Math.min(pageCount - 1, ((int) spnTrang.getValue()) - 1));
                printable.print(g2, pf, pageIndex);
            } catch (PrinterException ignored) {
            } finally {
                g2.dispose();
            }
        }
    }

    /** Chuyển danh sách trang Swing JComponent thành Printable chuẩn dùng cho KhungXemTruocInChuan. */
    public static Printable componentsPrintable(java.util.List<? extends JComponent> pages) {
        java.util.List<? extends JComponent> safePages = pages == null ? java.util.List.of() : pages;
        return (graphics, format, pageIndex) -> {
            if (pageIndex < 0 || pageIndex >= safePages.size()) return Printable.NO_SUCH_PAGE;
            JComponent page = safePages.get(pageIndex);
            Dimension pref = page.getPreferredSize();
            int w = Math.max(1, pref.width > 0 ? pref.width : page.getWidth());
            int h = Math.max(1, pref.height > 0 ? pref.height : page.getHeight());
            if (page.getWidth() != w || page.getHeight() != h) {
                page.setSize(w, h);
                layoutTree(page);
            }
            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
                double scale = Math.min(format.getImageableWidth() / w, format.getImageableHeight() / h);
                double ox = format.getImageableX() + (format.getImageableWidth() - w * scale) / 2.0;
                double oy = format.getImageableY();
                g2.translate(ox, oy);
                g2.scale(scale, scale);
                page.printAll(g2);
            } finally {
                g2.dispose();
            }
            return Printable.PAGE_EXISTS;
        };
    }

    private static void layoutTree(Container c) {
        c.doLayout();
        for (Component child : c.getComponents()) {
            if (child instanceof Container nested) layoutTree(nested);
        }
    }
}
