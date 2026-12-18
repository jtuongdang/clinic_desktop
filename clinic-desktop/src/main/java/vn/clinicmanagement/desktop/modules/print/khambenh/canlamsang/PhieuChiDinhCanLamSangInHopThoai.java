package vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang;

import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.ToDieuTriInHopThoai;


import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.ClinicalOrderData;


import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/** Phiếu chỉ định CLS mở trên toàn bộ vùng màn hình khả dụng. */
public class PhieuChiDinhCanLamSangInHopThoai extends JDialog {
    public static final String TEN_PHIEU = "Phiếu Chỉ Định Cận Lâm Sàng";

    private final PhieuChiDinhCanLamSangXemTruocKhung cmpInKhamBenhPhieuChiDinhCanInXemTruoc;

    public PhieuChiDinhCanLamSangInHopThoai(Window owner) {
        this(owner, null);
    }

    public PhieuChiDinhCanLamSangInHopThoai(Window owner, ClinicalOrderData data) {
        super(owner, buildWindowTitle(data), ModalityType.MODELESS);

        setIconImage(createCrossIconImage());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        fitToMonitor();
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"),"closeCls");
        getRootPane().getActionMap().put("closeCls",new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e){dispose();}
        });

        this.cmpInKhamBenhPhieuChiDinhCanInXemTruoc = new PhieuChiDinhCanLamSangXemTruocKhung(data);
        setContentPane(cmpInKhamBenhPhieuChiDinhCanInXemTruoc);
    }

    // Căn vừa đến monitor
    private void fitToMonitor() {
        GraphicsConfiguration config=getOwner()!=null?getOwner().getGraphicsConfiguration():getGraphicsConfiguration();
        if(config==null)config=GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
        setBounds(ToDieuTriInHopThoai.usableBounds(config.getBounds(),Toolkit.getDefaultToolkit().getScreenInsets(config)));
    }
    @Override public void setVisible(boolean visible){if(visible)fitToMonitor();super.setVisible(visible);}

    // Dựng cửa sổ tiêu đề
    private static String buildWindowTitle(ClinicalOrderData data) {
        String benhNhanHauTo = data != null && data.tenBenhNhan() != null && !data.tenBenhNhan().isBlank()
                ? " - " + data.tenBenhNhan() + " (" + (data.maBenhNhan() != null ? data.maBenhNhan() : "") + ")"
                : "";
        return "In — " + TEN_PHIEU + benhNhanHauTo;
    }

    // Lấy in xem trước khung
    public PhieuChiDinhCanLamSangXemTruocKhung getPrintPreviewPanel() {
        return cmpInKhamBenhPhieuChiDinhCanInXemTruoc;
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
