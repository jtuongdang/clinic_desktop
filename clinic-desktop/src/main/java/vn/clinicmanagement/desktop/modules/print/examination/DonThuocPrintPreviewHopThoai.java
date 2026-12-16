package vn.clinicmanagement.desktop.modules.print.examination;

import vn.clinicmanagement.application.reports.PhieuInLamSangDuLieu.PrescriptionData;


import vn.clinicmanagement.desktop.modules.print.billing.*;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Cửa sổ Dialog Xem và In Đơn Thuốc (EHC EMR Print Station).
 * Tiêu đề: "JTuongTech - Bệnh Án Điện Tử  --- Người đăng nhập: henvv --  --- Version: 2022.8.11.1 ---  -- BC505 DONTHUOC2614 - Đơn Thuốc"
 * Kích hoạt khi bác sĩ nhấn [🖨 Đơn Thuốc (F3)] trên tab Thuốc.
 * Khớp 100% media_1793381314310_56e47612.jpg.
 */
public class DonThuocPrintPreviewHopThoai extends JDialog {

    private final DonThuocPrintPreviewDesktop previewPanel;

    public DonThuocPrintPreviewHopThoai(Window owner) {
        this(owner, null);
    }

    public DonThuocPrintPreviewHopThoai(Window owner, PrescriptionData data) {
        super(owner, "JTuongTech - Bệnh Án Điện Tử  ---  BC305-DONTHUOCN16 - Đơn Thuốc", ModalityType.MODELESS);

        setIconImage(createCrossIconImage());
        setMinimumSize(new Dimension(900, 620));
        openMaximizedOnOwnerScreen(owner);

        previewPanel = new DonThuocPrintPreviewDesktop(data);
        setContentPane(previewPanel);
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

    // Gắn kết dữ liệu
    public void bindData(PrescriptionData data) {
        previewPanel.bindData(data);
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
