package vn.clinicmanagement.desktop.modules.print.examination;

import vn.clinicmanagement.application.reports.DocBenhAnDienTuHandler.RecordData;
import vn.clinicmanagement.application.reports.PhieuInLamSangDuLieu.MedicalRecordData;
import vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro;
import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;


import vn.clinicmanagement.desktop.modules.print.billing.*;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.docx.DOCXQuanLy;
import vn.clinicmanagement.desktop.core.docx.DOCXTaiLieu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Objects;
import java.util.List;

/**
 * Giao diện xem và in bệnh án ngoại trú.
 */
public class NgoaiTruYTeRecordPrintDesktop extends JPanel {

    private MedicalRecordData data;
    private List<JComponent> pages = List.of();

    public NgoaiTruYTeRecordPrintDesktop() {
        rebuildUi();
    }

    public NgoaiTruYTeRecordPrintDesktop(MedicalRecordData data) {
        this.data = data;
        rebuildUi();
    }

    // Gắn kết dữ liệu
    public void bindData(MedicalRecordData data) {
        this.data = data;
        rebuildUi();
    }

    // Lấy bound dữ liệu
    public MedicalRecordData getBoundData() {
        return data;
    }

    // Xuất file Word
    private void exportWord() {
        if (!hasRecordData()) {
            JOptionPane.showMessageDialog(this, "Chưa có dữ liệu bệnh án để xuất Word.", "Xuất Word (.docx)", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String code = (data != null && data.patientCode() != null && !data.patientCode().isBlank()) ? data.patientCode() : "BenhAnNgoaiTru";
        if (DOCXQuanLy.promptAndExportDocument(
                this,
                "BenhAnNgoaiTru_" + code + ".docx",
                YTeRecordPrintPreviewDesktop.buildMedicalRecordDocx(data, "BỆNH ÁN NGOẠI TRÚ"))) {
            vn.clinicmanagement.desktop.core.session.KiemToanHoTro.logAction(
                    vn.clinicmanagement.application.audit.KiemToanHanhDongMa.EMR_EXPORT_DOCX,
                    vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai.VISIT,
                    null);
        }
    }

    // Dựng lại giao diện
    private void rebuildUi() {
        removeAll();
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        // 1. THANH CÔNG CỤ ĐỈNH KÈM BANNER BỆNH NHÂN GÓC PHẢI
        add(buildTopToolBar(), BorderLayout.NORTH);

        // 2. KHUNG TRUNG TÂM: CỘT BÊN TRÁI + VÙNG XEM TÀI LIỆU
        JPanel centerContainer = new JPanel(new BorderLayout());
        centerContainer.setBackground(new Color(90, 98, 110));

        // Cột bên trái: Các nút Ký, Duyệt, Lưu, Hủy, Xuất PDF
        centerContainer.add(buildLeftSidebar(), BorderLayout.WEST);

        // Vùng xem trước trang giấy in A4 Bệnh án ngoại trú
        var paperStack = new JPanel();
        paperStack.setLayout(new BoxLayout(paperStack, BoxLayout.Y_AXIS));
        paperStack.setBackground(PhieuInKhungHoTro.PREVIEW_BG);
        paperStack.setBorder(new EmptyBorder(12, 16, 12, 16));
        pages = hasRecordData() ? BenhAnNgoaiTruTrangIn.pages(
                new RecordData(data, "", false, true, ThongTinCoSoIn.current().upperFacilityName())) : List.of();
        for (JComponent page : pages) {
            if (paperStack.getComponentCount() > 0) paperStack.add(Box.createVerticalStrut(12));
            page.setAlignmentX(Component.CENTER_ALIGNMENT);
            paperStack.add(page);
        }
        if (pages.isEmpty()) paperStack.add(new JLabel("Chưa có dữ liệu bệnh án."));
        JScrollPane scrollPane = new JScrollPane(paperStack);
        scrollPane.getViewport().setBackground(new Color(105, 115, 128));
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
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
        bar.setPreferredSize(new Dimension(1000, 48));

        // Cụm trái: In tài liệu, Loại chữ ký, Hiển thị, Kiểm tra
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        left.setOpaque(false);

        JButton btnPrint = new JButton(" In Tài Liệu", vn.clinicmanagement.desktop.core.print.PhieuInBieuTuong.printer(18, 18));
        btnPrint.setFont(UngDungPhongChu.SMALL_BOLD);
        btnPrint.setBackground(Color.WHITE);
        btnPrint.setFocusPainted(false);
        btnPrint.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnPrint.setPreferredSize(new Dimension(105, 34));
        btnPrint.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(2, 6, 2, 6)
        ));
        btnPrint.addActionListener(e -> {
            if (!hasRecordData()) {
                JOptionPane.showMessageDialog(this, "Chưa có dữ liệu bệnh án để in.", "In Tài Liệu", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            vn.clinicmanagement.desktop.core.session.KiemToanHoTro.logAction(
                    vn.clinicmanagement.application.audit.KiemToanHanhDongMa.EMR_PRINT,
                    vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai.VISIT,
                    null);
            PhieuInKhungHoTro.printPages(this, pages, "BenhAnNgoaiTru", this::isShowing);
        });

        left.add(btnPrint);

        // Cụm phải: Banner thông tin bệnh nhân góc phải khớp 100% media_1793381212647_7bcb9750.jpg
        JPanel right = new JPanel(new BorderLayout(0, 0));
        right.setOpaque(false);
        right.setBorder(new EmptyBorder(2, 6, 2, 8));

        JPanel line1 = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        line1.setOpaque(false);
        JLabel lblPtName = new JLabel(patientBannerText());
        lblPtName.setFont(UngDungPhongChu.SMALL_BOLD);
        lblPtName.setForeground(new Color(140, 20, 20));

        JLabel lblBhyt = new JLabel(value(data == null ? null : data.bhyt()));
        lblBhyt.setFont(UngDungPhongChu.SMALL_BOLD);
        lblBhyt.setForeground(new Color(180, 20, 20));

        line1.add(lblPtName);
        line1.add(lblBhyt);

        JLabel lblLine2 = new JLabel(value(data == null ? null : data.recordNumber()), SwingConstants.RIGHT);
        lblLine2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        lblLine2.setForeground(new Color(60, 65, 75));

        JLabel lblLine3 = new JLabel(value(data == null ? null : data.address()), SwingConstants.RIGHT);
        lblLine3.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        lblLine3.setForeground(new Color(60, 65, 75));

        JPanel pnlRightLines = new JPanel();
        pnlRightLines.setLayout(new BoxLayout(pnlRightLines, BoxLayout.Y_AXIS));
        pnlRightLines.setOpaque(false);
        line1.setAlignmentX(Component.RIGHT_ALIGNMENT);
        lblLine2.setAlignmentX(Component.RIGHT_ALIGNMENT);
        lblLine3.setAlignmentX(Component.RIGHT_ALIGNMENT);
        pnlRightLines.add(line1);
        pnlRightLines.add(lblLine2);
        pnlRightLines.add(lblLine3);

        right.add(pnlRightLines, BorderLayout.CENTER);

        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    // Dựng bên trái thanh bên
    private JPanel buildLeftSidebar() {
        JPanel bar = new JPanel();
        bar.setLayout(new BoxLayout(bar, BoxLayout.Y_AXIS));
        bar.setPreferredSize(new Dimension(110, 600));
        bar.setBackground(new Color(240, 243, 248));
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(205, 215, 226)));

        bar.add(Box.createVerticalStrut(10));

        // Nhãn "Xuất file..."
        JLabel lblExport = new JLabel("Xuất file...");
        lblExport.setFont(UngDungPhongChu.SMALL);
        lblExport.setForeground(new Color(50, 60, 70));
        lblExport.setAlignmentX(Component.CENTER_ALIGNMENT);
        bar.add(lblExport);
        bar.add(Box.createVerticalStrut(4));

        // Cụm nút Xuất file: [PDF] và [☰ ▾]
        JPanel exportGroup = new JPanel(new FlowLayout(FlowLayout.CENTER, 3, 0));
        exportGroup.setOpaque(false);
        exportGroup.setMaximumSize(new Dimension(100, 32));

        JButton btnPdf = new JButton("PDF", vn.clinicmanagement.desktop.core.print.PhieuInBieuTuong.pdf(18, 18));
        btnPdf.setFont(new Font(UngDungPhongChu.FAMILY, Font.BOLD, 10));
        btnPdf.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnPdf.setHorizontalTextPosition(SwingConstants.CENTER);
        btnPdf.setPreferredSize(new Dimension(54, 34));
        btnPdf.setBackground(Color.WHITE);
        btnPdf.setFocusPainted(false);
        btnPdf.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnPdf.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        btnPdf.addActionListener(e -> {
            if (!hasRecordData()) {
                JOptionPane.showMessageDialog(this, "Chưa có dữ liệu bệnh án để xuất PDF.", "Xuất PDF", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            String code = (data != null && data.patientCode() != null && !data.patientCode().isBlank()) ? data.patientCode() : "BenhAnNgoaiTru";
            PhieuInKhungHoTro.exportPagesAsPdf(this, pages, "BenhAnNgoaiTru_" + code + ".pdf");
        });

        JButton btnMore = new JButton("☰ ▾");
        btnMore.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        btnMore.setPreferredSize(new Dimension(36, 34));
        btnMore.setBackground(Color.WHITE);
        btnMore.setFocusPainted(false);
        btnMore.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnMore.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        JPopupMenu exportMenu = new JPopupMenu();
        JMenuItem miWord = new JMenuItem("Xuất Word (.docx)");
        miWord.addActionListener(e -> exportWord());
        exportMenu.add(miWord);
        btnMore.addActionListener(e -> exportMenu.show(btnMore, 0, btnMore.getHeight()));

        exportGroup.add(btnPdf);
        exportGroup.add(btnMore);
        bar.add(exportGroup);

        bar.add(Box.createVerticalGlue());

        return bar;
    }

    // Tạo thanh bên nút bấm
    private JButton createSidebarButton(String text, Icon icon, boolean isEnabled) {
        JButton btn = new JButton(text, icon);
        btn.setFont(UngDungPhongChu.SMALL_BOLD);
        btn.setVerticalTextPosition(SwingConstants.BOTTOM);
        btn.setHorizontalTextPosition(SwingConstants.CENTER);
        btn.setIconTextGap(3);
        btn.setPreferredSize(new Dimension(98, 44));
        btn.setMaximumSize(new Dimension(98, 44));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setFocusPainted(false);
        btn.setEnabled(isEnabled);
        btn.setCursor(new Cursor(isEnabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));

        if (isEnabled) {
            btn.setBackground(Color.WHITE);
            btn.setForeground(new Color(30, 35, 45));
            btn.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(new Color(185, 195, 210), 1),
                    new EmptyBorder(2, 4, 2, 4)
            ));
        } else {
            btn.setBackground(new Color(245, 247, 250));
            btn.setForeground(new Color(155, 165, 175));
            btn.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(new Color(215, 222, 230), 1),
                    new EmptyBorder(2, 4, 2, 4)
            ));
        }
        return btn;
    }

    // Kiểm tra có tồn tại hồ sơ dữ liệu
    private boolean hasRecordData() {
        return data != null && (!value(data.patientName()).isEmpty()
                || !value(data.patientCode()).isEmpty()
                || !value(data.illnessHistory()).isEmpty()
                || !value(data.diagnosis()).isEmpty()
                || !value(data.treatmentPlan()).isEmpty());
    }

    // Xử lý bệnh nhân dải tiêu đề nội dung chữ
    private String patientBannerText() {
        if (data == null) return "";
        return String.join(" | ", java.util.stream.Stream.of(
                value(data.patientName()), value(data.patientCode()), value(data.birthYear()), value(data.gender())
        ).filter(text -> !text.isEmpty()).toList());
    }

    // =========================================================================
    private static String value(String text) {
        return Objects.requireNonNullElse(text, "");
    }

    // ICONS CHO SIDEBAR & TOOLBAR
    // =========================================================================

    private static class PrinterVectorIcon implements Icon {
        private final int width, height;
        public PrinterVectorIcon(int w, int h) { this.width = w; this.height = h; }
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return width; }
        @Override public int getIconHeight() { return height; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(60, 65, 75));
            g2.fillRect(x + 3, y + 1, 12, 4);
            g2.fillRoundRect(x + 1, y + 5, 16, 8, 2, 2);
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 3, y + 9, 12, 6);
            g2.setColor(new Color(90, 95, 105));
            g2.drawRect(x + 3, y + 9, 12, 6);
            g2.dispose();
        }
    }

    private static class CheckmarkMiniIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 14; }
        @Override public int getIconHeight() { return 14; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(40, 160, 75));
            g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 2, y + 7, x + 5, y + 11);
            g2.drawLine(x + 5, y + 11, x + 12, y + 3);
            g2.dispose();
        }
    }

    private static class PenSignatureIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(235, 180, 50));
            g2.fillRect(x + 2, y + 2, 10, 14);
            g2.setColor(new Color(60, 70, 85));
            g2.drawRect(x + 2, y + 2, 10, 14);
            g2.setColor(new Color(65, 115, 215));
            g2.setStroke(new BasicStroke(2.2f));
            g2.drawLine(x + 15, y + 3, x + 8, y + 13);
            g2.dispose();
        }
    }

    private static class ApproveCheckIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(175, 185, 195));
            g2.drawRect(x + 2, y + 2, 14, 14);
            g2.drawLine(x + 4, y + 9, x + 8, y + 13);
            g2.drawLine(x + 8, y + 13, x + 14, y + 5);
            g2.dispose();
        }
    }

    private static class FloppyDiskMiniIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(125, 45, 140));
            g2.fillRoundRect(x + 2, y + 2, 14, 14, 2, 2);
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 5, y + 3, 8, 5);
            g2.fillRect(x + 4, y + 10, 10, 5);
            g2.dispose();
        }
    }

    private static class GreyCrossIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(170, 180, 190));
            g2.setStroke(new BasicStroke(2.0f));
            g2.drawLine(x + 4, y + 4, x + 14, y + 14);
            g2.drawLine(x + 14, y + 4, x + 4, y + 14);
            g2.dispose();
        }
    }
}
