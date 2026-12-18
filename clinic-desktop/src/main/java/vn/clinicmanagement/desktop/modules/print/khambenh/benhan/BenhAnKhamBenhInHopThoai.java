package vn.clinicmanagement.desktop.modules.print.khambenh.benhan;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.MedicalRecordData;


import javax.swing.*;
import java.awt.*;

/**
 * Cửa sổ xem và in bệnh án khám bệnh.
 */
public class BenhAnKhamBenhInHopThoai extends JDialog {
    public static final String TEN_PHIEU = "Bệnh Án Khám Bệnh";

    private final BenhAnKhamBenhXemTruocKhung cmpInKhamBenhBenhAnKhamBenhXemTruoc;

    public BenhAnKhamBenhInHopThoai(Window owner) {
        this(owner, null);
    }

    public BenhAnKhamBenhInHopThoai(Window owner, MedicalRecordData data) {
        super(owner, "In — " + TEN_PHIEU, ModalityType.MODELESS);
        setSize(1200, 840);
        setMinimumSize(new Dimension(1000, 700));
        setLocationRelativeTo(owner);
        cmpInKhamBenhBenhAnKhamBenhXemTruoc = new BenhAnKhamBenhXemTruocKhung(data);
        setContentPane(cmpInKhamBenhBenhAnKhamBenhXemTruoc);
    }

    // Gắn kết dữ liệu
    public void bindData(MedicalRecordData data) {
        cmpInKhamBenhBenhAnKhamBenhXemTruoc.bindData(data);
    }
}
