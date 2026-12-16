package vn.clinicmanagement.desktop.modules.print.examination;

import vn.clinicmanagement.desktop.modules.print.examination.VatTuPrintPreviewDesktop.SupplySlipData;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Cửa sổ Xem trước & In Phiếu Chỉ Định Vật Tư Y Tế — đồng bộ với {@link DonThuocPrintPreviewHopThoai}.
 */
public class VatTuPrintPreviewHopThoai extends JDialog {

    private final VatTuPrintPreviewDesktop previewPanel;

    public VatTuPrintPreviewHopThoai(Window owner, SupplySlipData data) {
        super(owner, buildTitle(data), ModalityType.MODELESS);

        setIconImage(createCrossIconImage());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(900, 620));
        openMaximizedOnOwnerScreen(owner);

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "closeSupplyPrint");
        getRootPane().getActionMap().put("closeSupplyPrint", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                dispose();
            }
        });

        previewPanel = new VatTuPrintPreviewDesktop(data);
        setContentPane(previewPanel);
    }

    // Dựng tiêu đề
    private static String buildTitle(SupplySlipData data) {
        String suffix = data != null && data.patientName() != null && !data.patientName().isBlank()
                ? " - " + data.patientName() + " (" + (data.patientCode() != null ? data.patientCode() : "") + ")"
                : "";
        return "JTuongTech - Bệnh Án Điện Tử  ---  Phiếu Chỉ Định Vật Tư Y Tế" + suffix;
    }

    // Mở maximized khi chủ sở hữu màn hình
    private void openMaximizedOnOwnerScreen(Window owner) {
        GraphicsConfiguration configuration = owner != null
                ? owner.getGraphicsConfiguration()
                : GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
        Rectangle bounds = new Rectangle(configuration.getBounds());
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(configuration);
        bounds.x += insets.left;
        bounds.y += insets.top;
        bounds.width -= insets.left + insets.right;
        bounds.height -= insets.top + insets.bottom;
        setBounds(bounds);
    }

    // Lấy xem trước khung
    public VatTuPrintPreviewDesktop getPreviewPanel() {
        return previewPanel;
    }

    // Tạo cross biểu tượng hình ảnh
    private static Image createCrossIconImage() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(215, 45, 45));
        g2.fillRect(6, 2, 4, 12);
        g2.fillRect(2, 6, 12, 4);
        g2.dispose();
        return img;
    }
}
