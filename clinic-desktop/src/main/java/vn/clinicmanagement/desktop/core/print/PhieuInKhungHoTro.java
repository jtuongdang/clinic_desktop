package vn.clinicmanagement.desktop.core.print;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Khung tiện ích dùng chung cho các cửa sổ xem trước và in phiếu (khổ giấy đổ bóng, thanh công cụ chuẩn, PrinterJob).
 */
public final class PhieuInKhungHoTro {
    public static final Color PREVIEW_BG = new Color(105, 110, 115);
    public static final Color TOOLBAR_BG = new Color(238, 241, 245);
    public static final Color TOOLBAR_BORDER = new Color(195, 205, 218);

    private static final Font SERIF_TITLE = UngDungPhongChu.printFont(Font.BOLD, 18);
    private static final Font SERIF_SUB = UngDungPhongChu.printFont(Font.BOLD, 12);
    private static final Font SERIF_BODY = UngDungPhongChu.printFont(Font.PLAIN, 12);
    private static final Font SERIF_BOLD = UngDungPhongChu.printFont(Font.BOLD, 12);

    private PhieuInKhungHoTro() {}

    // Tạo báo cáo chữ ký khung
    public static JPanel createReportSignaturePanel(String leftRole, String centerRole, String rightRole) {
        JPanel signPanel = new JPanel(new GridLayout(1, 3, 24, 0));
        signPanel.setOpaque(false);
        signPanel.setBorder(new EmptyBorder(16, 16, 8, 16));

        String userFull = vn.clinicmanagement.desktop.core.session.NguoiDungPhien.getInstance().getFullName();
        if (userFull == null || userFull.isBlank()) {
            userFull = vn.clinicmanagement.desktop.core.session.NguoiDungPhien.getInstance().getUsername();
        }
        LocalDate now = LocalDate.now();
        String dateLine = String.format("Ngày %02d tháng %02d năm %d", now.getDayOfMonth(), now.getMonthValue(), now.getYear());

        signPanel.add(createReportSignColumn(" ", leftRole, "(Ký, ghi rõ họ tên)", userFull));
        signPanel.add(createReportSignColumn(" ", centerRole, "(Ký, ghi rõ họ tên)", ""));
        signPanel.add(createReportSignColumn(dateLine, rightRole, "(Ký, đóng dấu)", ""));
        return signPanel;
    }

    // Tạo báo cáo ký tên cột
    private static JPanel createReportSignColumn(String topLine, String role, String hint, String signerName) {
        JPanel col = new JPanel(new GridLayout(0, 1, 0, 3));
        col.setOpaque(false);
        JLabel lTop = new JLabel(topLine, SwingConstants.CENTER);
        lTop.setFont(SERIF_BODY);
        JLabel lRole = new JLabel(role, SwingConstants.CENTER);
        lRole.setFont(SERIF_BOLD);
        JLabel lHint = new JLabel(hint, SwingConstants.CENTER);
        lHint.setFont(SERIF_BODY);
        JLabel lSpace = new JLabel(" ", SwingConstants.CENTER);
        lSpace.setPreferredSize(new Dimension(10, 40));
        JLabel lName = new JLabel(signerName == null ? "" : signerName, SwingConstants.CENTER);
        lName.setFont(SERIF_BOLD);
        col.add(lTop);
        col.add(lRole);
        col.add(lHint);
        col.add(lSpace);
        col.add(lName);
        return col;
    }

    // Xử lý phóng to đến màn hình
    public static void maximizeToScreen(Window window, Window owner) {
        if (!GraphicsEnvironment.isHeadless()) {
            window.setBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
        } else {
            window.setLocationRelativeTo(owner);
        }
    }

    // Tạo xem trước thanh công cụ
    public static JPanel createPreviewToolbar(String hintText, String printButtonText, Runnable onPrint, Runnable onClose) {
        return createPreviewToolbar(hintText, printButtonText, onPrint, null, onClose);
    }

    // Tạo xem trước thanh công cụ
    public static JPanel createPreviewToolbar(
            String hintText,
            String printButtonText,
            Runnable onPrint,
            Runnable onExportWord,
            Runnable onClose) {
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setBackground(TOOLBAR_BG);
        toolbar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, TOOLBAR_BORDER));
        toolbar.setPreferredSize(new Dimension(100, 42));

        JLabel lblHint = new JLabel(hintText);
        lblHint.setFont(new Font("Tahoma", Font.BOLD, 12));
        lblHint.setForeground(new Color(40, 55, 75));
        toolbar.add(lblHint, BorderLayout.WEST);

        JPanel btnGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        btnGroup.setOpaque(false);

        JButton btnPrint = new JButton(printButtonText);
        btnPrint.setFont(new Font("Tahoma", Font.BOLD, 12));
        btnPrint.setForeground(new Color(18, 92, 166));
        btnPrint.setFocusPainted(false);
        btnPrint.addActionListener(e -> { if (onPrint != null) onPrint.run(); });
        btnGroup.add(btnPrint);

        if (onExportWord != null) {
            JButton btnWord = new JButton("Xuất Word (.docx)");
            btnWord.setFont(new Font("Tahoma", Font.BOLD, 12));
            btnWord.setForeground(new Color(21, 101, 61));
            btnWord.setFocusPainted(false);
            btnWord.addActionListener(e -> onExportWord.run());
            btnGroup.add(btnWord);
        }

        JButton btnClose = new JButton("Đóng");
        btnClose.setFont(new Font("Tahoma", Font.PLAIN, 12));
        btnClose.setFocusPainted(false);
        btnClose.addActionListener(e -> { if (onClose != null) onClose.run(); });

        btnGroup.add(btnClose);
        toolbar.add(btnGroup, BorderLayout.EAST);
        return toolbar;
    }

    // Bọc giao diện paper viewport
    public static JScrollPane wrapPaperViewport(JComponent paper) {
        JPanel sheetHost = new JPanel(new FlowLayout(FlowLayout.CENTER, 24, 24));
        sheetHost.setBackground(PREVIEW_BG);
        sheetHost.add(paper);

        JScrollPane scroll = new JScrollPane(sheetHost);
        scroll.getViewport().setBackground(PREVIEW_BG);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setBorder(null);
        return scroll;
    }

    // Tạo shadow paper
    public static JPanel createShadowPaper(int width, int height, Insets padding) {
        JPanel sheet = new JPanel(new BorderLayout(0, 12)) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(new Color(30, 30, 30, 90));
                g2.fillRect(4, 4, getWidth() - 4, getHeight() - 4);
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, getWidth() - 4, getHeight() - 4);
                g2.setColor(new Color(195, 195, 195));
                g2.drawRect(0, 0, getWidth() - 5, getHeight() - 5);
                g2.dispose();
            }
        };
        sheet.setOpaque(false);
        sheet.setPreferredSize(new Dimension(width, height));
        sheet.setBorder(new EmptyBorder(padding));
        return sheet;
    }

    // Tạo hospital phần đầu
    public static JPanel createHospitalHeader(String titleText, String subtitleText, String deptSubline) {
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);

        JPanel orgRow = new JPanel(new GridLayout(1, 2, 16, 0));
        orgRow.setOpaque(false);

        JPanel orgLeft = new JPanel();
        orgLeft.setLayout(new BoxLayout(orgLeft, BoxLayout.Y_AXIS));
        orgLeft.setOpaque(false);
        ThongTinCoSoIn.FacilityInfo facility = ThongTinCoSoIn.current();
        JLabel lDept = new JLabel(facility.upperGoverningBody());
        lDept.setFont(SERIF_BODY);
        JLabel lHosp = new JLabel(facility.upperFacilityName());
        lHosp.setFont(SERIF_SUB);
        orgLeft.add(lDept);
        orgLeft.add(lHosp);
        String effectiveSubline = (deptSubline != null && !deptSubline.isBlank()) ? deptSubline : facility.subHeader();
        if (effectiveSubline != null && !effectiveSubline.isBlank()) {
            JLabel lAddr = new JLabel(effectiveSubline);
            lAddr.setFont(SERIF_BODY.deriveFont(Font.ITALIC, 11f));
            orgLeft.add(lAddr);
        }

        JPanel orgRight = new JPanel();
        orgRight.setLayout(new BoxLayout(orgRight, BoxLayout.Y_AXIS));
        orgRight.setOpaque(false);
        JLabel lRep = new JLabel("CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM");
        lRep.setFont(SERIF_SUB);
        lRep.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel lMot = new JLabel("Độc lập - Tự do - Hạnh phúc");
        lMot.setFont(SERIF_BODY.deriveFont(Font.BOLD | Font.ITALIC, 12f));
        lMot.setAlignmentX(Component.RIGHT_ALIGNMENT);
        orgRight.add(lRep);
        orgRight.add(lMot);

        orgRow.add(orgLeft);
        orgRow.add(orgRight);
        top.add(orgRow, BorderLayout.NORTH);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);
        titleBox.setBorder(new EmptyBorder(4, 0, 2, 0));
        JLabel lTitle = new JLabel(titleText);
        lTitle.setFont(SERIF_TITLE);
        lTitle.setForeground(new Color(125, 20, 20));
        lTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel lSub = new JLabel(subtitleText);
        lSub.setFont(SERIF_BOLD.deriveFont(12.5f));
        lSub.setAlignmentX(Component.CENTER_ALIGNMENT);
        titleBox.add(lTitle);
        titleBox.add(Box.createVerticalStrut(3));
        titleBox.add(lSub);
        top.add(titleBox, BorderLayout.CENTER);
        return top;
    }

    // Tạo chữ ký phần chân
    public static JPanel createSignatureFooter(String leftTitle, String leftSub, String midTitle, String midSub, String rightTitle, String rightSub) {
        LocalDate now = LocalDate.now();
        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setOpaque(false);
        JLabel lDate = new JLabel("Ngày " + now.getDayOfMonth() + " tháng " + now.getMonthValue() + " năm " + now.getYear(), SwingConstants.RIGHT);
        lDate.setFont(SERIF_BODY.deriveFont(Font.ITALIC));
        footer.add(lDate, BorderLayout.NORTH);

        JPanel signs = new JPanel(new GridLayout(1, 3, 12, 0));
        signs.setOpaque(false);
        signs.add(signBox(leftTitle, leftSub));
        signs.add(signBox(midTitle, midSub));
        signs.add(signBox(rightTitle, rightSub));
        footer.add(signs, BorderLayout.CENTER);
        return footer;
    }

    // Tạo vùng ký tên hộp
    private static JPanel signBox(String title, String sub) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(SERIF_BOLD);
        t.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel s = new JLabel(sub);
        s.setFont(SERIF_BODY.deriveFont(Font.ITALIC, 11f));
        s.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(t);
        p.add(s);
        p.add(Box.createVerticalStrut(48));
        return p;
    }

    // In thành phần giao diện
    public static void printComponent(Component parent, JComponent paper, String jobName) {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName(jobName);
        job.setPrintable((graphics, pageFormat, pageIndex) -> {
            if (pageIndex > 0) return Printable.NO_SUCH_PAGE;
            Graphics2D g2 = (Graphics2D) graphics;
            g2.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            double scaleX = pageFormat.getImageableWidth() / paper.getWidth();
            double scaleY = pageFormat.getImageableHeight() / paper.getHeight();
            double scale = Math.min(1.0, Math.min(scaleX, scaleY));
            g2.scale(scale, scale);
            paper.printAll(g2);
            return Printable.PAGE_EXISTS;
        });
        if (job.printDialog()) {
            try {
                job.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(parent, "Lỗi khi in: " + ex.getMessage(), "Lỗi in", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // In các trang
    public static void printPages(Component parent, List<? extends JComponent> pages, String jobName,
                                  java.util.function.BooleanSupplier stillCurrent) {
        if (GraphicsEnvironment.isHeadless() || pages.isEmpty() || !stillCurrent.getAsBoolean()) return;
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName(jobName);
        job.setPrintable((graphics, format, pageIndex) -> {
            if (pageIndex >= pages.size()) return Printable.NO_SUCH_PAGE;
            JComponent paper = pages.get(pageIndex);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.translate(format.getImageableX(), format.getImageableY());
                double scale = Math.min(format.getImageableWidth() / paper.getWidth(),
                        format.getImageableHeight() / paper.getHeight());
                g.scale(scale, scale);
                paper.printAll(g);
                return Printable.PAGE_EXISTS;
            } finally {
                g.dispose();
            }
        });
        if (job.printDialog() && stillCurrent.getAsBoolean()) {
            try {
                job.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(parent, "Không thể in bệnh án. Kiểm tra máy in và thử lại.",
                        "Lỗi in", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // Xuất thành phần giao diện dạng file PDF
    public static boolean exportComponentAsPdf(Component parent, JComponent paper, String defaultFileName) {
        return paper != null && choosePdfTarget(parent, defaultFileName, target -> writeComponentPdf(paper, target));
    }

    // Xuất các trang dạng file PDF
    public static boolean exportPagesAsPdf(Component parent, List<? extends JComponent> pages, String defaultFileName) {
        return !pages.isEmpty() && choosePdfTarget(parent, defaultFileName,
                target -> writePagesPdf(pages, false, false, target));
    }

    @FunctionalInterface
    private interface PdfWriter {
        void write(Path file) throws IOException;
    }

    // Chọn file PDF đích
    private static boolean choosePdfTarget(Component parent, String defaultFileName, PdfWriter writer) {
        String base = (defaultFileName == null || defaultFileName.isBlank()) ? "PhieuIn" : defaultFileName.trim();
        if (!base.toLowerCase().endsWith(".pdf")) {
            base += ".pdf";
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Chọn nơi lưu tệp PDF");
        chooser.setSelectedFile(new java.io.File(base));
        chooser.setFileFilter(new FileNameExtensionFilter("PDF Document (*.pdf)", "pdf"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return false;

        Path target = chooser.getSelectedFile().toPath();
        if (!target.getFileName().toString().toLowerCase().endsWith(".pdf")) {
            target = target.resolveSibling(target.getFileName() + ".pdf");
        }
        try {
            writer.write(target);
            JOptionPane.showMessageDialog(parent,
                    "Đã xuất tệp PDF thành công:\n" + target.toAbsolutePath(),
                    "Xuất PDF", JOptionPane.INFORMATION_MESSAGE);
            return true;
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(parent,
                    "Không thể xuất tệp PDF. Vui lòng kiểm tra quyền ghi thư mục và thử lại.",
                    "Lỗi xuất PDF", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    // Ghi thành phần giao diện file PDF
    public static void writeComponentPdf(JComponent paper, Path target) throws IOException {
        Dimension size = paper.getPreferredSize();
        int w = Math.max(1, paper.getWidth() > 0 ? paper.getWidth() : size.width);
        int h = Math.max(1, paper.getHeight() > 0 ? paper.getHeight() : size.height);
        paper.setSize(w, h);
        paper.doLayout();

        double scale = 2.0;
        int imgW = (int) Math.round(w * scale);
        int imgH = (int) Math.round(h * scale);
        BufferedImage img = new BufferedImage(imgW, imgH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, imgW, imgH);
        g2.scale(scale, scale);
        paper.printAll(g2);
        g2.dispose();

        ByteArrayOutputStream jpgOut = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", jpgOut);
        byte[] jpgBytes = jpgOut.toByteArray();

        double pageW = 595.28;
        double pageH = 841.89;
        double drawScale = Math.min((pageW - 24) / w, (pageH - 24) / h);
        double drawW = w * drawScale;
        double drawH = h * drawScale;
        double drawX = (pageW - drawW) / 2.0;
        double drawY = (pageH - drawH) / 2.0;
        String contentStream = String.format(java.util.Locale.US,
                "q %.2f 0 0 %.2f %.2f %.2f cm /Im0 Do Q%n", drawW, drawH, drawX, drawY);
        byte[] contentBytes = contentStream.getBytes(StandardCharsets.US_ASCII);

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        pdf.write("%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII));

        offsets.add(pdf.size());
        pdf.write("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n".getBytes(StandardCharsets.US_ASCII));

        offsets.add(pdf.size());
        pdf.write("2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n".getBytes(StandardCharsets.US_ASCII));

        offsets.add(pdf.size());
        pdf.write(String.format(java.util.Locale.US,
                "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 %.2f %.2f] /Resources << /XObject << /Im0 4 0 R >> >> /Contents 5 0 R >>\nendobj\n",
                pageW, pageH).getBytes(StandardCharsets.US_ASCII));

        offsets.add(pdf.size());
        pdf.write(String.format(java.util.Locale.US,
                "4 0 obj\n<< /Type /XObject /Subtype /Image /Width %d /Height %d /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length %d >>\nstream\n",
                imgW, imgH, jpgBytes.length).getBytes(StandardCharsets.US_ASCII));
        pdf.write(jpgBytes);
        pdf.write("\nendstream\nendobj\n".getBytes(StandardCharsets.US_ASCII));

        offsets.add(pdf.size());
        pdf.write(String.format(java.util.Locale.US,
                "5 0 obj\n<< /Length %d >>\nstream\n", contentBytes.length).getBytes(StandardCharsets.US_ASCII));
        pdf.write(contentBytes);
        pdf.write("endstream\nendobj\n".getBytes(StandardCharsets.US_ASCII));

        int xrefPos = pdf.size();
        pdf.write(String.format(java.util.Locale.US, "xref\n0 %d\n0000000000 65535 f \n", offsets.size() + 1).getBytes(StandardCharsets.US_ASCII));
        for (int off : offsets) {
            pdf.write(String.format(java.util.Locale.US, "%010d 00000 n \n", off).getBytes(StandardCharsets.US_ASCII));
        }
        pdf.write(String.format(java.util.Locale.US, "trailer\n<< /Size %d /Root 1 0 R >>\nstartxref\n%d\n%%%%EOF%n",
                offsets.size() + 1, xrefPos).getBytes(StandardCharsets.US_ASCII));

        if (target.getParent() != null) {
            Files.createDirectories(target.getParent());
        }
        Files.write(target, pdf.toByteArray());
    }

    /** Xuất danh sách nhiều trang JComponent thành 1 tệp PDF nhiều trang (A4/A5, dọc/ngang). */
    public static void writePagesPdf(List<? extends JComponent> pages, boolean landscape, boolean a5, Path target) throws IOException {
        if (pages == null || pages.isEmpty()) return;
        double baseW = a5 ? 419.53 : 595.28;
        double baseH = a5 ? 595.28 : 841.89;
        double pageW = landscape ? baseH : baseW;
        double pageH = landscape ? baseW : baseH;

        int n = pages.size();
        // Object layout: 1=Catalog, 2=Pages, per page i (0..n-1): Page=3+i*3, Image=4+i*3, Content=5+i*3
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        pdf.write("%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII));

        offsets.add(pdf.size());
        pdf.write("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n".getBytes(StandardCharsets.US_ASCII));

        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) kids.append(' ');
            kids.append(3 + i * 3).append(" 0 R");
        }
        offsets.add(pdf.size());
        pdf.write(String.format(java.util.Locale.US,
                "2 0 obj\n<< /Type /Pages /Kids [%s] /Count %d >>\nendobj\n", kids, n).getBytes(StandardCharsets.US_ASCII));

        for (int i = 0; i < n; i++) {
            JComponent paper = pages.get(i);
            Dimension size = paper.getPreferredSize();
            int w = Math.max(1, paper.getWidth() > 0 ? paper.getWidth() : size.width);
            int h = Math.max(1, paper.getHeight() > 0 ? paper.getHeight() : size.height);
            paper.setSize(w, h);
            paper.doLayout();

            double scale = 2.0;
            int imgW = (int) Math.round(w * scale);
            int imgH = (int) Math.round(h * scale);
            BufferedImage img = new BufferedImage(imgW, imgH, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = img.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, imgW, imgH);
            g2.scale(scale, scale);
            paper.printAll(g2);
            g2.dispose();

            ByteArrayOutputStream jpgOut = new ByteArrayOutputStream();
            ImageIO.write(img, "jpg", jpgOut);
            byte[] jpgBytes = jpgOut.toByteArray();

            double drawScale = Math.min((pageW - 24) / w, (pageH - 24) / h);
            double drawW = w * drawScale;
            double drawH = h * drawScale;
            double drawX = (pageW - drawW) / 2.0;
            double drawY = (pageH - drawH) / 2.0;
            String contentStream = String.format(java.util.Locale.US,
                    "q %.2f 0 0 %.2f %.2f %.2f cm /Im0 Do Q%n", drawW, drawH, drawX, drawY);
            byte[] contentBytes = contentStream.getBytes(StandardCharsets.US_ASCII);

            int pageObj = 3 + i * 3;
            int imgObj = 4 + i * 3;
            int contentObj = 5 + i * 3;

            offsets.add(pdf.size());
            pdf.write(String.format(java.util.Locale.US,
                    "%d 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 %.2f %.2f] /Resources << /XObject << /Im0 %d 0 R >> >> /Contents %d 0 R >>\nendobj\n",
                    pageObj, pageW, pageH, imgObj, contentObj).getBytes(StandardCharsets.US_ASCII));

            offsets.add(pdf.size());
            pdf.write(String.format(java.util.Locale.US,
                    "%d 0 obj\n<< /Type /XObject /Subtype /Image /Width %d /Height %d /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length %d >>\nstream\n",
                    imgObj, imgW, imgH, jpgBytes.length).getBytes(StandardCharsets.US_ASCII));
            pdf.write(jpgBytes);
            pdf.write("\nendstream\nendobj\n".getBytes(StandardCharsets.US_ASCII));

            offsets.add(pdf.size());
            pdf.write(String.format(java.util.Locale.US,
                    "%d 0 obj\n<< /Length %d >>\nstream\n", contentObj, contentBytes.length).getBytes(StandardCharsets.US_ASCII));
            pdf.write(contentBytes);
            pdf.write("endstream\nendobj\n".getBytes(StandardCharsets.US_ASCII));
        }

        int xrefPos = pdf.size();
        pdf.write(String.format(java.util.Locale.US, "xref\n0 %d\n0000000000 65535 f \n", offsets.size() + 1).getBytes(StandardCharsets.US_ASCII));
        for (int off : offsets) {
            pdf.write(String.format(java.util.Locale.US, "%010d 00000 n \n", off).getBytes(StandardCharsets.US_ASCII));
        }
        pdf.write(String.format(java.util.Locale.US, "trailer\n<< /Size %d /Root 1 0 R >>\nstartxref\n%d\n%%%%EOF%n",
                offsets.size() + 1, xrefPos).getBytes(StandardCharsets.US_ASCII));

        if (target.getParent() != null) {
            Files.createDirectories(target.getParent());
        }
        Files.write(target, pdf.toByteArray());
    }
}
