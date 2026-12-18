package vn.clinicmanagement.desktop.modules.print.khambenh.benhan;

import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.PhieuKhamVaoVienXemTruocKhung.AdmissionFormData;

import javax.swing.*;
import java.awt.*;

/**
 * Hộp thoại xem trước và in phiếu khám bệnh vào viện.
 * khi xử trí Nhập viện.
 */
public class PhieuKhamVaoVienInHopThoai extends JDialog {
    public static final String TEN_PHIEU = "Phiếu Khám Bệnh Vào Viện";

    private final PhieuKhamVaoVienXemTruocKhung cmpInKhamBenhPhieuKhamVaoVienXemTruoc;

    public PhieuKhamVaoVienInHopThoai(Window owner, AdmissionFormData data) {
        super(owner, "In — " + TEN_PHIEU, ModalityType.APPLICATION_MODAL);
        this.cmpInKhamBenhPhieuKhamVaoVienXemTruoc = new PhieuKhamVaoVienXemTruocKhung(data);
        setContentPane(cmpInKhamBenhPhieuKhamVaoVienXemTruoc);
        setSize(1020, 740);
        setLocationRelativeTo(owner);
    }

    // Lấy xem trước khung
    public PhieuKhamVaoVienXemTruocKhung getPreviewPanel() {
        return cmpInKhamBenhPhieuKhamVaoVienXemTruoc;
    }
}
