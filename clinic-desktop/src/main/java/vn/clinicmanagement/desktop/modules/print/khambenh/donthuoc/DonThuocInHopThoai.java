package vn.clinicmanagement.desktop.modules.print.khambenh.donthuoc;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.PrescriptionData;


import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Cửa sổ Dialog Xem và In Đơn Thuốc (EHC EMR Print Station).
 * Kích hoạt khi bác sĩ nhấn [🖨 Đơn Thuốc (F3)] trên tab Thuốc.
 * Khớp 100% media_1793381314310_56e47612.jpg.
 */
public class DonThuocInHopThoai extends JDialog {

    private final DonThuocXemTruocKhung cmpInKhamBenhDonThuocInXemTruoc;

    public DonThuocInHopThoai(Window owner) {
        this(owner, null);
    }

    public DonThuocInHopThoai(Window owner, PrescriptionData data) {
        super(owner, "In — Đơn thuốc", ModalityType.MODELESS);

        setIconImage(createCrossIconImage());
        setMinimumSize(new Dimension(900, 620));
        openMaximizedOnOwnerScreen(owner);

        cmpInKhamBenhDonThuocInXemTruoc = new DonThuocXemTruocKhung(data);
        setContentPane(cmpInKhamBenhDonThuocInXemTruoc);
    }

    // Mở maximized khi chủ sở hữu màn hình
    private void openMaximizedOnOwnerScreen(Window owner) {
        GraphicsConfiguration cauHinh = owner != null
                ? owner.getGraphicsConfiguration()
                : GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
        Rectangle gioiHan = new Rectangle(cauHinh.getBounds());
        Insets le = Toolkit.getDefaultToolkit().getScreenInsets(cauHinh);
        gioiHan.x += le.left;
        gioiHan.y += le.top;
        gioiHan.width -= le.left + le.right;
        gioiHan.height -= le.top + le.bottom;
        setBounds(gioiHan);
    }

    // Gắn kết dữ liệu
    public void bindData(PrescriptionData data) {
        cmpInKhamBenhDonThuocInXemTruoc.bindData(data);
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
