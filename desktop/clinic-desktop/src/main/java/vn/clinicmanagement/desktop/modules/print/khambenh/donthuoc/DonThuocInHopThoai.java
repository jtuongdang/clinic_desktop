package vn.clinicmanagement.desktop.modules.print.khambenh.donthuoc;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.PrescriptionData;
import vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Cửa sổ Dialog Xem và In Đơn Thuốc — dùng chung {@link KhungXemTruocInChuan}.
 */
public class DonThuocInHopThoai extends JDialog {

    private final DonThuocXemTruocKhung cmpInKhamBenhDonThuocInXemTruoc;

    public DonThuocInHopThoai(Window owner) {
        this(owner, null);
    }

    public DonThuocInHopThoai(Window owner, PrescriptionData data) {
        super(owner, "In — Đơn thuốc", ModalityType.MODELESS);

        setIconImage(createCrossIconImage());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(920, 620));
        setBounds(KhungXemTruocInChuan.usableBounds(owner));
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "closePrescription");
        getRootPane().getActionMap().put("closePrescription", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                dispose();
            }
        });

        cmpInKhamBenhDonThuocInXemTruoc = new DonThuocXemTruocKhung(data);
        mountPreview(data);
    }

    private void mountPreview(PrescriptionData data) {
        String code = data != null && data.maBenhNhan() != null && !data.maBenhNhan().isBlank()
                ? data.maBenhNhan().replaceAll("[^a-zA-Z0-9_-]", "_")
                : "DonThuoc";
        KhungXemTruocInChuan khung = new KhungXemTruocInChuan(
                cmpInKhamBenhDonThuocInXemTruoc.toPrintable(),
                1,
                "DonThuoc_" + code,
                "DonThuoc_" + code + ".pdf");
        setContentPane(khung);
        revalidate();
        repaint();
    }

    public void bindData(PrescriptionData data) {
        cmpInKhamBenhDonThuocInXemTruoc.bindData(data);
        mountPreview(data);
    }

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
