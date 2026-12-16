package vn.clinicmanagement.desktop.modules.print.examination;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.docx.DOCXBang;
import vn.clinicmanagement.desktop.core.docx.DOCXQuanLy;
import vn.clinicmanagement.desktop.core.docx.DOCXTaiLieu;
import vn.clinicmanagement.desktop.core.print.PhieuInBieuTuong;
import vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro;
import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;
import vn.clinicmanagement.desktop.modules.print.reception.PhieuDangKyKhamPdf;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Giao diện Xem trước & In: "PHIẾU CHỈ ĐỊNH VẬT TƯ Y TẾ" — đồng bộ mẫu với {@link DonThuocPrintPreviewDesktop},
 * chừa phần ký tay trực tiếp (không ký điện tử), hỗ trợ In, Xuất PDF và Xuất Word (.docx).
 */
public class VatTuPrintPreviewDesktop extends JPanel {

    public record SupplyItem(
            String code,
            String name,
            String unit,
            String quantity,
            String note) {}

    public record SupplySlipData(
            String ticketCode,
            String patientCode,
            String patientName,
            String birthYear,
            String age,
            String gender,
            String subject,
            String bhytNumber,
            String address,
            String departmentName,
            String clinicRoomName,
            String doctorName,
            String diagnosis,
            String orderedAtText,
            List<SupplyItem> items) {}

    private SupplySlipData data;
    private SupplySheet sheetPanel;

    public VatTuPrintPreviewDesktop(SupplySlipData data) {
        this.data = data;
        rebuildUi();
    }

    // Gắn kết dữ liệu
    public void bindData(SupplySlipData data) {
        this.data = data;
        rebuildUi();
    }

    // Lấy bound dữ liệu
    public SupplySlipData getBoundData() {
        return data;
    }

    // Lấy sheet khung
    public SupplySheet getSheetPanel() {
        return sheetPanel;
    }

    // Kiểm tra có tồn tại vật tư dữ liệu
    public boolean hasSupplyData() {
        return data != null && data.items() != null && !data.items().isEmpty();
    }

    // Dựng vật tư file Word
    public static DOCXTaiLieu buildSupplyDocx(SupplySlipData d) {
        var facility = ThongTinCoSoIn.current();
        DOCXTaiLieu doc = new DOCXTaiLieu();
        String place = joinNonEmpty(d == null ? null : d.departmentName(), d == null ? null : d.clinicRoomName(), " - ");
        doc.addTwoColumnHeader(
                facility.upperFacilityName(),
                place.isEmpty() ? "Khoa Khám bệnh" : place,
                "Mã BN: " + (d == null ? "" : value(d.patientCode())),
                "Mã phiếu: " + (d == null ? "" : value(d.ticketCode())));
        doc.addTitle("PHIẾU CHỈ ĐỊNH VẬT TƯ Y TẾ");
        if (d != null) {
            doc.addKeyValueParagraph("Họ tên", value(d.patientName())
                    + "    |    Tuổi: " + resolveAge(d)
                    + "    |    Giới tính: " + value(d.gender()));
            doc.addKeyValueParagraph("Đối tượng", value(d.subject()).isEmpty() ? "Viện phí" : value(d.subject()));
            if (!value(d.bhytNumber()).isEmpty()) {
                doc.addKeyValueParagraph("Số thẻ BHYT", value(d.bhytNumber()));
            }
            doc.addKeyValueParagraph("Địa chỉ", value(d.address()).isEmpty() ? "-" : value(d.address()));
            doc.addKeyValueParagraph("Chẩn đoán", value(d.diagnosis()));
            if (!value(d.orderedAtText()).isEmpty()) {
                doc.addKeyValueParagraph("Ngày chỉ định", value(d.orderedAtText()));
            }

            DOCXBang table = new DOCXBang(true);
            table.setColumnWidthsPercent(8, 16, 46, 15, 15);
            table.setColumnAlignments("center", "center", "left", "center", "right");
            table.addRow("STT", "Mã VT", "Tên vật tư y tế", "ĐVT", "Số lượng");
            List<SupplyItem> items = d.items() != null ? d.items() : List.of();
            for (int i = 0; i < items.size(); i++) {
                SupplyItem item = items.get(i);
                table.addRow(
                        String.valueOf(i + 1),
                        value(item.code()),
                        value(item.name()),
                        value(item.unit()),
                        value(item.quantity()));
            }
            doc.addTable(table);
            doc.addParagraph("* Tổng số khoản vật tư: " + String.format("%02d", items.size()), false, false, "left", 26, 120, 100);
            String printedAt = java.time.LocalDateTime.now().format(
                    java.time.format.DateTimeFormatter.ofPattern("HH:mm, 'ngày' dd 'tháng' MM 'năm' yyyy"));
            doc.addParagraph(printedAt, false, true, "right", 22, 100, 80);
            doc.addSignatureRow(
                    new String[]{"NGƯỜI LĨNH / NGƯỜI BỆNH", "(Ký, ghi rõ họ tên)", ""},
                    new String[]{"BÁC SĨ CHỈ ĐỊNH", "(Ký, ghi rõ họ tên)", value(d.doctorName())});
        }
        return doc;
    }

    // Dựng lại giao diện
    private void rebuildUi() {
        removeAll();
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        add(buildTopToolBar(), BorderLayout.NORTH);

        JPanel centerContainer = new JPanel(new BorderLayout());
        centerContainer.setBackground(new Color(56, 56, 56));
        centerContainer.add(buildLeftSidebar(), BorderLayout.WEST);

        sheetPanel = new SupplySheet();
        JScrollPane scrollPane = new JScrollPane(sheetPanel);
        scrollPane.getViewport().setBackground(new Color(56, 56, 56));
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_ALWAYS);
        scrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.getHorizontalScrollBar().setUnitIncrement(16);

        centerContainer.add(scrollPane, BorderLayout.CENTER);
        add(centerContainer, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    // Dựng nổi bật tool thanh
    private JPanel buildTopToolBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(242, 246, 252));
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 215, 228)));
        bar.setPreferredSize(new Dimension(1000, 88));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 14));
        left.setOpaque(false);

        JButton btnPrint = toolbarButton(" In Tài Liệu", PhieuInBieuTuong.printer(18, 18), 108);
        btnPrint.setEnabled(hasSupplyData());
        btnPrint.addActionListener(e -> printDocument());
        left.add(btnPrint);

        JButton btnPdf = toolbarButton(" Xuất PDF", new ToDieuTriBieuTuong(ToDieuTriBieuTuong.Kind.PDF, 18), 104);
        btnPdf.setEnabled(hasSupplyData());
        btnPdf.addActionListener(e -> exportPdf());
        left.add(btnPdf);

        JButton btnWord = toolbarButton(" Xuất Word", new ToDieuTriBieuTuong(ToDieuTriBieuTuong.Kind.SAVE, 18), 110);
        btnWord.setEnabled(hasSupplyData());
        btnWord.addActionListener(e -> exportWord());
        left.add(btnWord);

        JPanel right = new JPanel(new BorderLayout(0, 2));
        right.setOpaque(false);
        right.setBorder(new EmptyBorder(6, 6, 6, 12));

        JLabel lblPtName = new JLabel(patientBannerText(), SwingConstants.RIGHT);
        lblPtName.setFont(UngDungPhongChu.SMALL_BOLD);
        lblPtName.setForeground(new Color(140, 20, 20));

        String ticketInfo = data == null ? ""
                : "Mã phiếu: " + value(data.ticketCode()) + " | "
                + (value(data.subject()).isEmpty() ? "Viện phí" : value(data.subject()));
        JLabel lblSub = new JLabel(ticketInfo, SwingConstants.RIGHT);
        lblSub.setFont(UngDungPhongChu.SMALL);
        lblSub.setForeground(new Color(140, 20, 20));

        JLabel lblAddr = new JLabel(data == null ? "" : value(data.address()), SwingConstants.RIGHT);
        lblAddr.setFont(UngDungPhongChu.SMALL);
        lblAddr.setForeground(new Color(90, 90, 90));

        right.add(lblPtName, BorderLayout.NORTH);
        right.add(lblSub, BorderLayout.CENTER);
        right.add(lblAddr, BorderLayout.SOUTH);

        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    // Dựng bên trái thanh bên
    private JPanel buildLeftSidebar() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(new Color(246, 248, 252));
        side.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(205, 215, 228)),
                new EmptyBorder(12, 10, 12, 10)));
        side.setPreferredSize(new Dimension(178, 500));

        JLabel title = new JLabel("In & Xuất phiếu");
        title.setFont(UngDungPhongChu.SMALL_BOLD);
        title.setForeground(new Color(35, 55, 95));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        side.add(title);
        side.add(Box.createVerticalStrut(10));

        JButton btnPrint = sidebarButton("In Phiếu", ToDieuTriBieuTuong.Kind.PRINT);
        btnPrint.setEnabled(hasSupplyData());
        btnPrint.addActionListener(e -> printDocument());
        side.add(btnPrint);
        side.add(Box.createVerticalStrut(8));

        JButton btnPdf = sidebarButton("Xuất PDF", ToDieuTriBieuTuong.Kind.PDF);
        btnPdf.setEnabled(hasSupplyData());
        btnPdf.addActionListener(e -> exportPdf());
        side.add(btnPdf);
        side.add(Box.createVerticalStrut(8));

        JButton btnWord = sidebarButton("Xuất Word (.docx)", ToDieuTriBieuTuong.Kind.SAVE);
        btnWord.setEnabled(hasSupplyData());
        btnWord.addActionListener(e -> exportWord());
        side.add(btnWord);
        side.add(Box.createVerticalStrut(8));

        JButton btnClose = sidebarButton("Đóng", ToDieuTriBieuTuong.Kind.CANCEL);
        btnClose.addActionListener(e -> {
            Window w = SwingUtilities.getWindowAncestor(this);
            if (w instanceof VatTuPrintPreviewHopThoai) w.dispose();
        });
        side.add(btnClose);
        side.add(Box.createVerticalGlue());
        return side;
    }

    // Xử lý thanh công cụ nút bấm
    private static JButton toolbarButton(String text, Icon icon, int width) {
        JButton btn = new JButton(text, icon);
        btn.setFont(UngDungPhongChu.SMALL_BOLD);
        btn.setBackground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(width, 54));
        btn.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(2, 6, 2, 6)));
        return btn;
    }

    // Xử lý thanh bên nút bấm
    private static JButton sidebarButton(String text, ToDieuTriBieuTuong.Kind kind) {
        JButton b = new JButton(text, new ToDieuTriBieuTuong(kind, 28));
        b.setFont(UngDungPhongChu.SMALL_BOLD);
        b.setVerticalTextPosition(SwingConstants.BOTTOM);
        b.setHorizontalTextPosition(SwingConstants.CENTER);
        b.setIconTextGap(4);
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBackground(Color.WHITE);
        b.setBorder(new LineBorder(new Color(175, 190, 215), 1));
        b.setMaximumSize(new Dimension(156, 66));
        b.setPreferredSize(new Dimension(156, 66));
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        return b;
    }

    // In document
    public void printDocument() {
        if (!hasSupplyData()) {
            JOptionPane.showMessageDialog(this, "Chưa có dữ liệu vật tư để in.", "In Phiếu Chỉ Định Vật Tư", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String tag = !value(data.ticketCode()).isEmpty() ? value(data.ticketCode()) : value(data.patientCode());
        PhieuInKhungHoTro.printComponent(this, sheetPanel, "PhieuVatTu_" + tag);
    }

    // Xuất file PDF
    private void exportPdf() {
        if (!hasSupplyData() || GraphicsEnvironment.isHeadless()) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Xuất phiếu chỉ định vật tư ra PDF");
        String tag = (!value(data.ticketCode()).isEmpty() ? value(data.ticketCode()) : value(data.patientCode()))
                .replaceAll("[^a-zA-Z0-9_-]", "_");
        chooser.setSelectedFile(new java.io.File("PhieuVatTu_" + tag + ".pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path chosen = chooser.getSelectedFile().toPath();
        Path destination = chosen.toString().toLowerCase(Locale.ROOT).endsWith(".pdf") ? chosen : Path.of(chosen + ".pdf");
        if (Files.exists(destination)
                && JOptionPane.showConfirmDialog(this, "Thay thế tệp PDF đã tồn tại?", "Lưu PDF", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        SupplySheet snapshot = sheetPanel;
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Void, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected Void doInBackground() throws Exception {
                PhieuDangKyKhamPdf.write(snapshot, 1, destination, new int[]{0}, snapshot.pageFormat());
                return null;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    get();
                    JOptionPane.showMessageDialog(VatTuPrintPreviewDesktop.this,
                            "Đã lưu PDF: " + destination, "Xuất PDF", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(VatTuPrintPreviewDesktop.this,
                            "Không thể lưu PDF. Kiểm tra đường dẫn và thử lại.", "Lỗi xuất PDF", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Xuất file Word
    private void exportWord() {
        if (!hasSupplyData()) {
            JOptionPane.showMessageDialog(this, "Chưa có dữ liệu vật tư để xuất Word.", "Xuất Word (.docx)", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String tag = !value(data.ticketCode()).isEmpty() ? value(data.ticketCode()) : value(data.patientCode());
        DOCXQuanLy.promptAndExportDocument(this, "PhieuVatTu_" + tag + ".docx", buildSupplyDocx(data));
    }

    // Xử lý bệnh nhân dải tiêu đề nội dung chữ
    private String patientBannerText() {
        if (data == null) return "";
        String ageText = !value(data.age()).isEmpty() ? " (" + value(data.age()) + " tuổi)" : "";
        return value(data.patientName()) + " | " + value(data.patientCode())
                + " | " + value(data.birthYear()) + ageText + " | " + value(data.gender());
    }

    // Lấy giá trị
    private static String value(String text) {
        return Objects.requireNonNullElse(text, "").trim();
    }

    // Xử lý join không trống
    private static String joinNonEmpty(String a, String b, String sep) {
        String sa = value(a), sb = value(b);
        if (sa.isEmpty()) return sb;
        if (sb.isEmpty()) return sa;
        return sa.equalsIgnoreCase(sb) ? sa : sa + sep + sb;
    }

    /**
     * Tờ giấy A4 mô phỏng "PHIẾU CHỈ ĐỊNH VẬT TƯ Y TẾ" (đồng bộ kiểu dáng với Đơn Thuốc).
     */
    public class SupplySheet extends JPanel implements Scrollable, Printable {
        public static final int PAGE_W = 614;
        public static final int PAGE_H = 875;

        SupplySheet() {
            setOpaque(true);
            setBackground(new Color(56, 56, 56));
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return new Dimension(PAGE_W * 2, PAGE_H); }
        @Override public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) { return 24; }
        @Override public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) { return 100; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return true; }

        // Vẽ giao diện thành phần
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            double scale = Math.min((double) getWidth() / PAGE_W, (double) getHeight() / PAGE_H);
            int pageW = (int) Math.round(PAGE_W * scale);
            int pageH = (int) Math.round(PAGE_H * scale);
            int x = (getWidth() - pageW) / 2;
            int y = (getHeight() - pageH) / 2;
            g2.setColor(new Color(30, 30, 30, 100));
            g2.fillRect(x + 3, y + 3, pageW, pageH);
            g2.translate(x, y);
            g2.scale(scale, scale);
            renderPage(g2);
            g2.dispose();
        }

        // Hiển thị trang
        private void renderPage(Graphics2D g2) {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, PAGE_W, PAGE_H);
            g2.setColor(new Color(205, 205, 205));
            g2.drawRect(0, 0, PAGE_W - 1, PAGE_H - 1);

            g2.setColor(Color.BLACK);
            if (!hasSupplyData()) {
                g2.setFont(new Font("Times New Roman", Font.PLAIN, 17));
                g2.drawString("Chưa có dữ liệu phiếu chỉ định vật tư.", 24, 54);
                return;
            }

            var facility = ThongTinCoSoIn.current();
            g2.setFont(new Font("Times New Roman", Font.BOLD, 16));
            g2.drawString(facility.upperFacilityName(), 24, 44);
            drawRight(g2, "Mã BN: " + value(data.patientCode()), PAGE_W - 24, 44);
            g2.setFont(new Font("Times New Roman", Font.PLAIN, 15));
            String place = joinNonEmpty(data.departmentName(), data.clinicRoomName(), " - ");
            g2.drawString(place.isEmpty() ? "Khoa Khám bệnh" : place, 24, 66);
            drawRight(g2, "Mã phiếu: " + value(data.ticketCode()), PAGE_W - 24, 66);

            g2.setFont(new Font("Times New Roman", Font.BOLD, 21));
            drawCentered(g2, "PHIẾU CHỈ ĐỊNH VẬT TƯ Y TẾ", PAGE_W, 114);

            g2.setFont(new Font("Times New Roman", Font.PLAIN, 16));
            int yLine = 150;
            g2.drawString("- Họ tên: " + value(data.patientName()), 24, yLine);
            g2.drawString("Tuổi: " + resolveAge(), 325, yLine);
            g2.drawString("Giới tính: ", 442, yLine);
            g2.setFont(new Font("Times New Roman", Font.BOLD, 16));
            g2.drawString(value(data.gender()), 512, yLine);
            g2.setFont(new Font("Times New Roman", Font.PLAIN, 16));

            yLine += 24;
            String subj = value(data.subject()).isEmpty() ? "Viện phí" : value(data.subject());
            g2.drawString("- Đối tượng: " + subj, 24, yLine);
            if (!value(data.bhytNumber()).isEmpty()) {
                g2.drawString("Số thẻ BHYT: " + value(data.bhytNumber()), 260, yLine);
            }
            yLine += 24;
            drawClipped(g2, "- Địa chỉ: " + (value(data.address()).isEmpty() ? "-" : value(data.address())), 24, yLine, PAGE_W - 48);
            yLine += 24;
            drawClipped(g2, "- Chẩn đoán: " + value(data.diagnosis()), 24, yLine, PAGE_W - 48);
            yLine += 24;
            if (!value(data.orderedAtText()).isEmpty()) {
                g2.drawString("- Ngày chỉ định: " + value(data.orderedAtText()), 24, yLine);
                yLine += 24;
            }

            // Bảng danh sách vật tư y tế
            yLine += 10;
            int tableX = 24, tableW = PAGE_W - 48;
            int[] cols = {40, 86, 304, 68, 68}; // tổng 566
            String[] headers = {"STT", "Mã VT", "Tên vật tư y tế", "ĐVT", "SL"};
            g2.setStroke(new BasicStroke(1.0f));
            g2.setColor(new Color(240, 244, 250));
            g2.fillRect(tableX, yLine, tableW, 28);
            g2.setColor(Color.BLACK);
            int cx = tableX;
            g2.setFont(new Font("Times New Roman", Font.BOLD, 15));
            for (int c = 0; c < cols.length; c++) {
                g2.drawRect(cx, yLine, cols[c], 28);
                drawCenteredIn(g2, headers[c], cx, yLine + 19, cols[c]);
                cx += cols[c];
            }
            yLine += 28;

            List<SupplyItem> items = data.items();
            for (int i = 0; i < items.size(); i++) {
                SupplyItem item = items.get(i);
                int rowH = 26;
                cx = tableX;
                String[] vals = {String.valueOf(i + 1), value(item.code()), value(item.name()), value(item.unit()), value(item.quantity())};
                for (int c = 0; c < cols.length; c++) {
                    g2.drawRect(cx, yLine, cols[c], rowH);
                    g2.setFont(new Font("Times New Roman", c == 2 ? Font.BOLD : Font.PLAIN, 15));
                    if (c == 2) {
                        drawClipped(g2, vals[c], cx + 6, yLine + 18, cols[c] - 10);
                    } else {
                        drawCenteredIn(g2, vals[c], cx, yLine + 18, cols[c]);
                    }
                    cx += cols[c];
                }
                yLine += rowH;
            }

            yLine += 24;
            g2.setFont(new Font("Times New Roman", Font.PLAIN, 16));
            g2.drawString("* Tổng số khoản vật tư: " + String.format("%02d", items.size()), 24, yLine);

            int sigY = Math.max(yLine + 44, 540);
            g2.setFont(new Font("Times New Roman", Font.ITALIC, 15));
            String printedAt = LocalDateTime.now().format(
                    DateTimeFormatter.ofPattern("HH:mm, 'ngày' dd 'tháng' MM 'năm' yyyy"));
            drawCenteredIn(g2, printedAt, 320, sigY, 270);

            g2.setFont(new Font("Times New Roman", Font.BOLD, 16));
            drawCenteredIn(g2, "NGƯỜI LĨNH / NGƯỜI BỆNH", 24, sigY + 26, 260);
            drawCenteredIn(g2, "BÁC SĨ CHỈ ĐỊNH", 320, sigY + 26, 270);

            g2.setFont(new Font("Times New Roman", Font.ITALIC, 15));
            drawCenteredIn(g2, "(Ký, ghi rõ họ tên)", 24, sigY + 48, 260);
            drawCenteredIn(g2, "(Ký, ghi rõ họ tên)", 320, sigY + 48, 270);

            String docName = value(data.doctorName());
            if (!docName.isEmpty() && !"Chưa phân công".equalsIgnoreCase(docName)) {
                g2.setFont(new Font("Times New Roman", Font.BOLD, 15));
                drawCenteredIn(g2, docName, 320, sigY + 128, 270);
            }
        }

        // Xác định tuổi
        private String resolveAge() {
            return VatTuPrintPreviewDesktop.resolveAge(data);
        }

        // Vẽ căn giữa
        private void drawCentered(Graphics2D g, String text, int width, int y) {
            g.drawString(text, (width - g.getFontMetrics().stringWidth(text)) / 2, y);
        }

        // Vẽ căn giữa trong
        private void drawCenteredIn(Graphics2D g, String text, int x, int y, int width) {
            g.drawString(text, x + (width - g.getFontMetrics().stringWidth(text)) / 2, y);
        }

        // Vẽ bên phải
        private void drawRight(Graphics2D g, String text, int x, int y) {
            g.drawString(text, x - g.getFontMetrics().stringWidth(text), y);
        }

        // Vẽ clipped
        private void drawClipped(Graphics2D g, String text, int x, int y, int width) {
            String s = text;
            FontMetrics m = g.getFontMetrics();
            while (!s.isEmpty() && m.stringWidth(s) > width) s = s.substring(0, s.length() - 1);
            g.drawString(s, x, y);
        }

        // Xử lý trang format
        public PageFormat pageFormat() {
            Paper paper = new Paper();
            paper.setSize(595.28, 841.89);
            paper.setImageableArea(0, 0, 595.28, 841.89);
            PageFormat format = new PageFormat();
            format.setPaper(paper);
            return format;
        }

        // Vẽ nội dung trang khi thực hiện in
        @Override
        public int print(Graphics graphics, PageFormat format, int index) {
            if (index != 0) return NO_SUCH_PAGE;
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.translate(format.getImageableX(), format.getImageableY());
            double fit = Math.min(format.getImageableWidth() / PAGE_W, format.getImageableHeight() / PAGE_H);
            g2.scale(fit, fit);
            renderPage(g2);
            g2.dispose();
            return PAGE_EXISTS;
        }
    }

    private static String resolveAge(SupplySlipData data) {
        if (data == null) return "";
        if (!value(data.age()).isEmpty()) return value(data.age());
        try {
            int year = Integer.parseInt(value(data.birthYear()));
            return Integer.toString(year > 1900 ? Year.now().getValue() - year : year);
        } catch (NumberFormatException ignored) {
            return value(data.birthYear());
        }
    }
}
