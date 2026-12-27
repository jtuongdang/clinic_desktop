package vn.clinicmanagement.desktop.modules.print.khambenh.benhan;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.MedicalRecordData;
import vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Cửa sổ Dialog Xem và In Bệnh Án Ngoại Trú — dùng chung {@link KhungXemTruocInChuan}.
 */
public class BenhAnNgoaiTruInHopThoai extends JDialog {

    private final BenhAnNgoaiTruXemTruocKhung cmpInKhamBenhBenhAnNgoaiTruXemTruoc;

    public BenhAnNgoaiTruInHopThoai(Window owner) {
        this(owner, null);
    }

    public BenhAnNgoaiTruInHopThoai(Window owner, MedicalRecordData data) {
        super(owner, "In — Bệnh án ngoại trú", ModalityType.MODELESS);

        setIconImage(createCrossIconImage());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(920, 620));
        setBounds(KhungXemTruocInChuan.usableBounds(owner));

        cmpInKhamBenhBenhAnNgoaiTruXemTruoc = new BenhAnNgoaiTruXemTruocKhung(data);
        mountPreview(data);
    }

    private void mountPreview(MedicalRecordData data) {
        var pages = cmpInKhamBenhBenhAnNgoaiTruXemTruoc.getPrintablePages();
        String code = data != null && data.maBenhNhan() != null && !data.maBenhNhan().isBlank()
                ? data.maBenhNhan().replaceAll("[^a-zA-Z0-9_-]", "_")
                : "BenhAnNgoaiTru";
        KhungXemTruocInChuan khung = new KhungXemTruocInChuan(
                KhungXemTruocInChuan.componentsPrintable(pages),
                Math.max(1, pages.size()),
                "BenhAnNgoaiTru_" + code,
                "BenhAnNgoaiTru_" + code + ".pdf");
        setContentPane(khung);
        revalidate();
        repaint();
    }

    public void bindData(MedicalRecordData data) {
        cmpInKhamBenhBenhAnNgoaiTruXemTruoc.bindData(data);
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
