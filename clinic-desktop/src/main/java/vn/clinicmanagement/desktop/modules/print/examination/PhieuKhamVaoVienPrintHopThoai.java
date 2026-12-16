package vn.clinicmanagement.desktop.modules.print.examination;


import vn.clinicmanagement.desktop.modules.print.billing.*;
import vn.clinicmanagement.desktop.modules.print.examination.PhieuKhamVaoVienPrintDesktop.AdmissionFormData;

import javax.swing.*;
import java.awt.*;

/**
 * Hộp thoại modal hiển thị "JTuongTech - Bệnh Án Điện Tử: Phiếu khám bệnh vào viện"
 * khi xử trí Nhập viện.
 */
public class PhieuKhamVaoVienPrintHopThoai extends JDialog {

    private final PhieuKhamVaoVienPrintDesktop previewPanel;

    public PhieuKhamVaoVienPrintHopThoai(Window owner, AdmissionFormData data) {
        super(owner, "JTuongTech - Bệnh Án Điện Tử --- Phiếu khám bệnh vào viện", ModalityType.APPLICATION_MODAL);
        this.previewPanel = new PhieuKhamVaoVienPrintDesktop(data);
        setContentPane(previewPanel);
        setSize(1020, 740);
        setLocationRelativeTo(owner);
    }

    // Lấy xem trước khung
    public PhieuKhamVaoVienPrintDesktop getPreviewPanel() {
        return previewPanel;
    }
}
