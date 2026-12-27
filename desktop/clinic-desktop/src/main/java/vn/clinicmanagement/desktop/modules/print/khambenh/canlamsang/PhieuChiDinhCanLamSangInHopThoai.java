package vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.ClinicalOrderData;
import vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/** Phiếu chỉ định CLS sử dụng chung {@link KhungXemTruocInChuan}. */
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
        setMinimumSize(new Dimension(920, 620));
        setBounds(KhungXemTruocInChuan.usableBounds(owner));
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "closeCls");
        getRootPane().getActionMap().put("closeCls", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                dispose();
            }
        });

        this.cmpInKhamBenhPhieuChiDinhCanInXemTruoc = new PhieuChiDinhCanLamSangXemTruocKhung(data);
        PhieuChiDinhCanLamSangTrangIn trangIn = new PhieuChiDinhCanLamSangTrangIn(data);
        String code = data != null && data.maBenhNhan() != null && !data.maBenhNhan().isBlank()
                ? data.maBenhNhan().replaceAll("[^a-zA-Z0-9_-]", "_")
                : "CLS";
        KhungXemTruocInChuan khung = new KhungXemTruocInChuan(
                trangIn,
                Math.max(1, trangIn.pageCount()),
                "PhieuChiDinhCLS_" + code,
                "PhieuChiDinhCLS_" + code + ".pdf");
        setContentPane(khung);
    }

    @Override
    public void setVisible(boolean visible) {
        if (visible) setBounds(KhungXemTruocInChuan.usableBounds(getOwner()));
        super.setVisible(visible);
    }

    private static String buildWindowTitle(ClinicalOrderData data) {
        String benhNhanHauTo = data != null && data.tenBenhNhan() != null && !data.tenBenhNhan().isBlank()
                ? " - " + data.tenBenhNhan() + " (" + (data.maBenhNhan() != null ? data.maBenhNhan() : "") + ")"
                : "";
        return "In — " + TEN_PHIEU + benhNhanHauTo;
    }

    public PhieuChiDinhCanLamSangXemTruocKhung getPrintPreviewPanel() {
        return cmpInKhamBenhPhieuChiDinhCanInXemTruoc;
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
