package vn.clinicmanagement.desktop.modules.print.khambenh.benhan;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.MedicalRecordData;
import vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan;

import javax.swing.*;
import java.awt.*;

/**
 * Cửa sổ xem và in bệnh án khám bệnh — dùng chung {@link KhungXemTruocInChuan}.
 */
public class BenhAnKhamBenhInHopThoai extends JDialog {
    public static final String TEN_PHIEU = "Bệnh Án Khám Bệnh";

    private final BenhAnKhamBenhXemTruocKhung cmpInKhamBenhBenhAnKhamBenhXemTruoc;

    public BenhAnKhamBenhInHopThoai(Window owner) {
        this(owner, null);
    }

    public BenhAnKhamBenhInHopThoai(Window owner, MedicalRecordData data) {
        super(owner, "In — " + TEN_PHIEU, ModalityType.MODELESS);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(920, 620));
        setBounds(KhungXemTruocInChuan.usableBounds(owner));
        cmpInKhamBenhBenhAnKhamBenhXemTruoc = new BenhAnKhamBenhXemTruocKhung(data);
        mountPreview(data);
    }

    private void mountPreview(MedicalRecordData data) {
        String code = data != null && data.maBenhNhan() != null && !data.maBenhNhan().isBlank()
                ? data.maBenhNhan().replaceAll("[^a-zA-Z0-9_-]", "_")
                : "BenhAnKhamBenh";
        KhungXemTruocInChuan khung = new KhungXemTruocInChuan(
                cmpInKhamBenhBenhAnKhamBenhXemTruoc.toPrintable(),
                1,
                "BenhAnKhamBenh_" + code,
                "BenhAnKhamBenh_" + code + ".pdf");
        setContentPane(khung);
        revalidate();
        repaint();
    }

    public void bindData(MedicalRecordData data) {
        cmpInKhamBenhBenhAnKhamBenhXemTruoc.bindData(data);
        mountPreview(data);
    }
}
