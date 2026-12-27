package vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang;

import vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.KetQuaXetNghiemTrangIn.LabResultSlipData;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/** Hộp thoại xem trước & in Phiếu Kết Quả Xét Nghiệm (dùng chung {@link KhungXemTruocInChuan}). */
public class KetQuaXetNghiemInHopThoai extends JDialog {
    public static final String TEN_PHIEU = "Phiếu Kết Quả Xét Nghiệm";

    private final KetQuaXetNghiemXemTruocKhung cmpInKhamBenhKetQuaXetNghiemInXemTruoc;

    public KetQuaXetNghiemInHopThoai(Window owner, LabResultSlipData data) {
        super(owner, buildWindowTitle(data), ModalityType.MODELESS);

        setIconImage(createCrossIconImage());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(920, 620));
        setBounds(KhungXemTruocInChuan.usableBounds(owner));
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "closeLabResult");
        getRootPane().getActionMap().put("closeLabResult", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                dispose();
            }
        });

        this.cmpInKhamBenhKetQuaXetNghiemInXemTruoc = new KetQuaXetNghiemXemTruocKhung(data);
        KetQuaXetNghiemTrangIn trangIn = new KetQuaXetNghiemTrangIn(data);
        String code = data != null && data.patientCode() != null && !data.patientCode().isBlank()
                ? data.patientCode().replaceAll("[^a-zA-Z0-9_-]", "_")
                : "KQXN";
        KhungXemTruocInChuan khung = new KhungXemTruocInChuan(
                trangIn,
                Math.max(1, trangIn.pageCount()),
                "PhieuKetQuaXetNghiem_" + code,
                "PhieuKetQuaXetNghiem_" + code + ".pdf");
        setContentPane(khung);
    }

    @Override
    public void setVisible(boolean visible) {
        if (visible) setBounds(KhungXemTruocInChuan.usableBounds(getOwner()));
        super.setVisible(visible);
    }

    private static String buildWindowTitle(LabResultSlipData data) {
        String benhNhanHauTo = data != null && data.patientName() != null && !data.patientName().isBlank()
                ? " - " + data.patientName() + " (" + (data.patientCode() != null ? data.patientCode() : "") + ")"
                : "";
        return "In — " + TEN_PHIEU + benhNhanHauTo;
    }

    public KetQuaXetNghiemXemTruocKhung getPrintPreviewPanel() {
        return cmpInKhamBenhKetQuaXetNghiemInXemTruoc;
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
