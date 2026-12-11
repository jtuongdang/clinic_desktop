package vn.clinicmanagement.desktop.modules.print.examination;

import vn.clinicmanagement.application.reports.PhieuInLamSangDuLieu.MedicalRecordData;


import vn.clinicmanagement.desktop.modules.print.billing.*;
import javax.swing.*;
import java.awt.*;

/**
 * Cửa sổ xem và in bệnh án khám bệnh.
 */
public class YTeRecordPrintPreviewHopThoai extends JDialog {

    private final YTeRecordPrintPreviewManHinh previewPanel;

    public YTeRecordPrintPreviewHopThoai(Window owner) {
        this(owner, null);
    }

    public YTeRecordPrintPreviewHopThoai(Window owner, MedicalRecordData data) {
        super(owner, "Bệnh án khám bệnh - Bản xem trước", ModalityType.MODELESS);
        setSize(1200, 840);
        setMinimumSize(new Dimension(1000, 700));
        setLocationRelativeTo(owner);
        previewPanel = new YTeRecordPrintPreviewManHinh(data);
        setContentPane(previewPanel);
    }

    public void bindData(MedicalRecordData data) {
        previewPanel.bindData(data);
    }
}
