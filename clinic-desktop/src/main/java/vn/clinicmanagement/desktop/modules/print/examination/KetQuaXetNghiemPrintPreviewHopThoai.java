package vn.clinicmanagement.desktop.modules.print.examination;

import vn.clinicmanagement.desktop.modules.print.examination.KetQuaXetNghiemPhieuTrang.LabResultSlipData;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/** Hộp thoại xem trước & in Phiếu Kết Quả Xét Nghiệm (đồng bộ với {@link LamSangYeuCauPrintPreviewHopThoai}). */
public class KetQuaXetNghiemPrintPreviewHopThoai extends JDialog {

    private final KetQuaXetNghiemPrintPreviewDesktop printPreviewPanel;

    public KetQuaXetNghiemPrintPreviewHopThoai(Window owner, LabResultSlipData data) {
        super(owner, buildWindowTitle(data), ModalityType.MODELESS);

        setIconImage(createCrossIconImage());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        fitToMonitor();
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "closeLabResult");
        getRootPane().getActionMap().put("closeLabResult", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                dispose();
            }
        });

        this.printPreviewPanel = new KetQuaXetNghiemPrintPreviewDesktop(data);
        setContentPane(printPreviewPanel);
    }

    // Căn vừa đến monitor
    private void fitToMonitor() {
        GraphicsConfiguration config = getOwner() != null ? getOwner().getGraphicsConfiguration() : getGraphicsConfiguration();
        if (config == null) {
            config = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
        }
        setBounds(ToDieuTriPrintHopThoai.usableBounds(config.getBounds(), Toolkit.getDefaultToolkit().getScreenInsets(config)));
    }

    // Gán hiển thị
    @Override
    public void setVisible(boolean visible) {
        if (visible) fitToMonitor();
        super.setVisible(visible);
    }

    // Dựng cửa sổ tiêu đề
    private static String buildWindowTitle(LabResultSlipData data) {
        String patientSuffix = data != null && data.patientName() != null && !data.patientName().isBlank()
                ? " - " + data.patientName() + " (" + (data.patientCode() != null ? data.patientCode() : "") + ")"
                : "";
        return "JTuongTech - Bệnh Án Điện Tử -- Phiếu Kết Quả Xét Nghiệm" + patientSuffix;
    }

    // Lấy in xem trước khung
    public KetQuaXetNghiemPrintPreviewDesktop getPrintPreviewPanel() {
        return printPreviewPanel;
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
