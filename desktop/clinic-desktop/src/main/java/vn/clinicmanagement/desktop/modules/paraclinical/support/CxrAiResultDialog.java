package vn.clinicmanagement.desktop.modules.paraclinical.support;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.image.BufferedImage;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Hộp thoại hiển thị kết quả phân tích AI X-quang ngực (U-Net++ & YOLOv11m) trên Swing desktop.
 */
public final class CxrAiResultDialog extends JDialog {

    private final CxrAiDesktopClient.AnalysisResult result;
    private final JLabel lblPreview = new JLabel("", SwingConstants.CENTER);
    private final JToggleButton btnComposite = new JToggleButton("Tổng hợp", true);
    private final JToggleButton btnSeg = new JToggleButton("U-Net++ (Tràn khí)");
    private final JToggleButton btnDet = new JToggleButton("YOLO11 (Tổn thương)");
    private final JToggleButton btnRaw = new JToggleButton("Ảnh gốc");

    public CxrAiResultDialog(Window owner, CxrAiDesktopClient.AnalysisResult result) {
        this(owner, result, null);
    }

    /** @param onApplyToOrder trả về nội dung báo thành công, hoặc null khi không áp dụng được và lỗi đã được báo. */
    public CxrAiResultDialog(Window owner, CxrAiDesktopClient.AnalysisResult result, Supplier<String> onApplyToOrder) {
        super(owner, "Kết quả AI X-quang ngực — " + result.examId(), ModalityType.APPLICATION_MODAL);
        this.result = result;

        setSize(980, 660);
        setMinimumSize(new Dimension(820, 560));
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(8, 8));
        getContentPane().setBackground(new Color(245, 247, 250));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(195, 205, 218)),
                new EmptyBorder(8, 12, 8, 12)));
        JLabel title = new JLabel("Phân tích AI X-quang ngực — U-Net++ & YOLOv11m");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        title.setForeground(new Color(91, 33, 182));
        JLabel meta = new JLabel(String.format(Locale.US, "Ảnh: %s  |  %s  |  %.0f ms",
                result.sourceFilename(), result.dimensions(), result.totalMs()));
        meta.setFont(UngDungPhongChu.NHO);
        meta.setForeground(new Color(51, 65, 85));
        header.add(title, BorderLayout.WEST);
        header.add(meta, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Center split: Left image viewer, Right metrics & summary
        JPanel center = new JPanel(new BorderLayout(10, 0));
        center.setOpaque(false);
        center.setBorder(new EmptyBorder(4, 12, 4, 12));

        // Left: image & layer toggle buttons
        JPanel left = new JPanel(new BorderLayout(0, 6));
        left.setOpaque(false);
        left.setPreferredSize(new Dimension(540, 500));

        JPanel tabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        tabs.setOpaque(false);
        ButtonGroup bg = new ButtonGroup();
        for (JToggleButton tb : new JToggleButton[]{btnComposite, btnSeg, btnDet, btnRaw}) {
            tb.setFont(UngDungPhongChu.NHO);
            tb.setFocusPainted(false);
            bg.add(tb);
            tabs.add(tb);
        }
        btnComposite.addActionListener(e -> showImage(result.compositeImage()));
        btnSeg.addActionListener(e -> showImage(result.segImage()));
        btnDet.addActionListener(e -> showImage(result.detImage()));
        btnRaw.addActionListener(e -> showImage(result.rawImage()));
        left.add(tabs, BorderLayout.NORTH);

        lblPreview.setOpaque(true);
        lblPreview.setBackground(new Color(15, 23, 42));
        lblPreview.setBorder(new LineBorder(new Color(71, 85, 105), 1));
        left.add(lblPreview, BorderLayout.CENTER);
        center.add(left, BorderLayout.CENTER);

        // Right: biomarkers + lesions + copyable summary
        JPanel right = new JPanel(new BorderLayout(0, 8));
        right.setOpaque(false);
        right.setPreferredSize(new Dimension(380, 500));

        JPanel metrics = new JPanel(new GridLayout(1, 3, 6, 0));
        metrics.setOpaque(false);
        metrics.add(metricCard("CTR", result.ctrValue() == null ? "—" : String.format(Locale.US, "%.3f", result.ctrValue())));
        metrics.add(metricCard("Xẹp phổi", result.ptxDetected() ? String.format(Locale.US, "%.1f%%", result.collapsePercent()) : "Không"));
        int totalFindings = result.lesions().size() + (result.ptxDetected() ? 1 : 0);
        metrics.add(metricCard("Phát hiện", String.valueOf(totalFindings)));
        right.add(metrics, BorderLayout.NORTH);

        JTextArea txaSummary = new JTextArea(result.summaryText());
        txaSummary.setEditable(false);
        txaSummary.setLineWrap(true);
        txaSummary.setWrapStyleWord(true);
        txaSummary.setFont(UngDungPhongChu.THAN);
        txaSummary.setBorder(new EmptyBorder(8, 8, 8, 8));
        JScrollPane sp = new JScrollPane(txaSummary);
        sp.setBorder(BorderFactory.createTitledBorder("Tóm tắt gợi ý cho bác sĩ"));
        right.add(sp, BorderLayout.CENTER);

        JLabel disclaimer = new JLabel("<html><i>Lưu ý: Kết quả AI chỉ mang tính hỗ trợ tham khảo đo đạc, không thay thế chẩn đoán và quyết định lâm sàng của bác sĩ.</i></html>");
        disclaimer.setFont(UngDungPhongChu.NHO);
        disclaimer.setForeground(new Color(146, 64, 14));
        disclaimer.setOpaque(true);
        disclaimer.setBackground(new Color(254, 243, 199));
        disclaimer.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(217, 119, 6), 1),
                new EmptyBorder(6, 8, 6, 8)));
        right.add(disclaimer, BorderLayout.SOUTH);

        center.add(right, BorderLayout.EAST);
        add(center, BorderLayout.CENTER);

        // Footer
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(200, 210, 222)));

        JButton btnCopy = new JButton("Sao chép tóm tắt AI");
        btnCopy.setFont(UngDungPhongChu.THAN_DAM);
        btnCopy.setBackground(new Color(29, 110, 194));
        btnCopy.setForeground(Color.WHITE);
        btnCopy.setFocusPainted(false);
        btnCopy.addActionListener(e -> {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(result.summaryText()), null);
            JOptionPane.showMessageDialog(this, "Đã sao chép tóm tắt AI vào clipboard.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
        });

        JButton btnClose = new JButton("Đóng");
        btnClose.setFont(UngDungPhongChu.THAN);
        btnClose.addActionListener(e -> dispose());

        if (onApplyToOrder != null) {
            JButton btnApply = new JButton("Áp dụng kết quả & Đính kèm ảnh AI");
            btnApply.setFont(UngDungPhongChu.THAN_DAM);
            btnApply.setBackground(new Color(21, 128, 61));
            btnApply.setForeground(Color.WHITE);
            btnApply.setFocusPainted(false);
            btnApply.addActionListener(e -> {
                String thongBao = onApplyToOrder.get();
                if (thongBao == null) return;
                JOptionPane.showMessageDialog(this, thongBao, "Đã áp dụng kết quả AI", JOptionPane.INFORMATION_MESSAGE);
                dispose();
            });
            footer.add(btnApply);
        }
        footer.add(btnCopy);
        footer.add(btnClose);
        add(footer, BorderLayout.SOUTH);

        showImage(result.compositeImage() != null ? result.compositeImage() : result.rawImage());
    }

    private JPanel metricCard(String label, String value) {
        JPanel card = new JPanel(new BorderLayout(0, 2));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(180, 190, 204), 1),
                new EmptyBorder(6, 8, 6, 8)));
        JLabel l = new JLabel(label);
        l.setFont(UngDungPhongChu.NHO);
        l.setForeground(new Color(71, 85, 105));
        JLabel v = new JLabel(value);
        v.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        v.setForeground(new Color(15, 23, 42));
        card.add(l, BorderLayout.NORTH);
        card.add(v, BorderLayout.CENTER);
        return card;
    }

    private void showImage(BufferedImage img) {
        if (img == null) {
            lblPreview.setIcon(null);
            lblPreview.setText("Không có ảnh lớp này");
            lblPreview.setForeground(Color.LIGHT_GRAY);
            return;
        }
        int maxW = Math.max(420, lblPreview.getWidth() > 0 ? lblPreview.getWidth() - 12 : 520);
        int maxH = Math.max(360, lblPreview.getHeight() > 0 ? lblPreview.getHeight() - 12 : 470);
        double ratio = Math.min((double) maxW / img.getWidth(), (double) maxH / img.getHeight());
        ratio = Math.min(ratio, 1.0);
        int w = Math.max(1, (int) Math.round(img.getWidth() * ratio));
        int h = Math.max(1, (int) Math.round(img.getHeight() * ratio));
        lblPreview.setText("");
        lblPreview.setIcon(new ImageIcon(img.getScaledInstance(w, h, Image.SCALE_SMOOTH)));
    }
}
