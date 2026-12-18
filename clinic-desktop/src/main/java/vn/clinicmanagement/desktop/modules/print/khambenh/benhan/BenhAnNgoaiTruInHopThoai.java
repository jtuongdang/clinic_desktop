package vn.clinicmanagement.desktop.modules.print.khambenh.benhan;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.MedicalRecordData;


import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Cửa sổ Dialog Xem và In Bệnh Án Ngoại Trú (EHC EMR Print Station).
 * Kích hoạt khi bác sĩ nhấn [🖨 In Bệnh Án] trên tab Bệnh Án.
 * Khớp 100% media_1793381212647_7bcb9750.jpg.
 */
public class BenhAnNgoaiTruInHopThoai extends JDialog {

    private final BenhAnNgoaiTruXemTruocKhung cmpInKhamBenhBenhAnNgoaiTruXemTruoc;

    public BenhAnNgoaiTruInHopThoai(Window owner) {
        this(owner, null);
    }

    public BenhAnNgoaiTruInHopThoai(
            Window owner,
            MedicalRecordData data) {
        super(owner, "In — Bệnh án ngoại trú", ModalityType.MODELESS);

        setIconImage(createCrossIconImage());
        setSize(1200, 840);
        setMinimumSize(new Dimension(1000, 700));
        setLocationRelativeTo(owner);

        cmpInKhamBenhBenhAnNgoaiTruXemTruoc = new BenhAnNgoaiTruXemTruocKhung(data);
        setContentPane(cmpInKhamBenhBenhAnNgoaiTruXemTruoc);
    }

    // Gắn kết dữ liệu
    public void bindData(MedicalRecordData data) {
        cmpInKhamBenhBenhAnNgoaiTruXemTruoc.bindData(data);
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
