package vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang;

import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhVatTuYTeXemTruocKhung.SupplySlipData;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Cửa sổ Xem trước & In Phiếu Chỉ Định Vật Tư Y Tế — đồng bộ với {@link DonThuocInHopThoai}.
 */
public class PhieuChiDinhVatTuYTeInHopThoai extends JDialog {

    private final PhieuChiDinhVatTuYTeXemTruocKhung cmpInKhamBenhPhieuChiDinhVatXemTruoc;

    public PhieuChiDinhVatTuYTeInHopThoai(Window owner, SupplySlipData data) {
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

        cmpInKhamBenhPhieuChiDinhVatXemTruoc = new PhieuChiDinhVatTuYTeXemTruocKhung(data);
        setContentPane(cmpInKhamBenhPhieuChiDinhVatXemTruoc);
    }

    // Dựng tiêu đề
    private static String buildTitle(SupplySlipData data) {
        String hauTo = data != null && data.patientName() != null && !data.patientName().isBlank()
                ? " - " + data.patientName() + " (" + (data.patientCode() != null ? data.patientCode() : "") + ")"
                : "";
        return "In — Phiếu chỉ định vật tư y tế" + hauTo;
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

    // Lấy xem trước khung
    public PhieuChiDinhVatTuYTeXemTruocKhung getPreviewPanel() {
        return cmpInKhamBenhPhieuChiDinhVatXemTruoc;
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
