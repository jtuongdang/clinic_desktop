package vn.clinicmanagement.desktop.modules.print.khambenh.benhan;

import vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.PhieuKhamVaoVienXemTruocKhung.AdmissionFormData;

import javax.swing.*;
import java.awt.*;

/**
 * Hộp thoại xem trước và in phiếu khám bệnh vào viện — dùng chung {@link KhungXemTruocInChuan}.
 */
public class PhieuKhamVaoVienInHopThoai extends JDialog {
    public static final String TEN_PHIEU = "Phiếu Khám Bệnh Vào Viện";

    private final PhieuKhamVaoVienXemTruocKhung cmpInKhamBenhPhieuKhamVaoVienXemTruoc;

    public PhieuKhamVaoVienInHopThoai(Window owner, AdmissionFormData data) {
        super(owner, "In — " + TEN_PHIEU, ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(920, 620));
        setBounds(KhungXemTruocInChuan.usableBounds(owner));
        this.cmpInKhamBenhPhieuKhamVaoVienXemTruoc = new PhieuKhamVaoVienXemTruocKhung(data);
        var pages = cmpInKhamBenhPhieuKhamVaoVienXemTruoc.getPrintablePages();
        String code = data != null && data.patientCode() != null && !data.patientCode().isBlank()
                ? data.patientCode().replaceAll("[^a-zA-Z0-9_-]", "_")
                : "KhamVaoVien";
        KhungXemTruocInChuan khung = new KhungXemTruocInChuan(
                KhungXemTruocInChuan.componentsPrintable(pages),
                Math.max(1, pages.size()),
                "PhieuKhamVaoVien_" + code,
                "PhieuKhamVaoVien_" + code + ".pdf");
        setContentPane(khung);
    }

    public PhieuKhamVaoVienXemTruocKhung getPreviewPanel() {
        return cmpInKhamBenhPhieuKhamVaoVienXemTruoc;
    }
}
