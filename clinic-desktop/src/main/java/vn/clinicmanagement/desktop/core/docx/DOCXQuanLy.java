package vn.clinicmanagement.desktop.core.docx;

import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.prescription.DonThuoc;

import java.awt.Component;
import javax.swing.*;
import java.io.File;
import java.io.IOException;

/**
 * Quản lý tập trung toàn bộ tác vụ xuất, lưu và tương tác với tài liệu Word DOCX trên Desktop UI.
 */
public class DOCXQuanLy {

    private static final DOCXExportDichVu exportService = new DOCXExportDichVu();

    private DOCXQuanLy() {}

    // Lấy xuất dịch vụ
    public static DOCXExportDichVu getExportService() {
        return exportService;
    }

    // Chuyển sang người dùng facing lưu failure thông báo
    static String toUserFacingSaveFailureMessage(IOException ignored) {
        return "Không thể lưu tài liệu DOCX. Vui lòng chọn thư mục khác hoặc kiểm tra quyền truy cập và dung lượng lưu trữ, rồi thử lại.";
    }

    /**
     * Mở hộp thoại chọn nơi lưu và xuất bất kỳ tài liệu DOCXTaiLieu nào ra file Word (.docx).
     */
    public static boolean promptAndExportDocument(Component parent, String defaultFileName, DOCXTaiLieu doc) {
        if (doc == null) return false;
        String normalizedName = normalizeDocxFileName(defaultFileName);
        File file = chooseSaveFile(parent, normalizedName);
        if (file == null) return false;

        try {
            doc.saveToFile(file);
            JOptionPane.showMessageDialog(parent,
                    "Đã xuất tài liệu thành công ra file Word (.docx):\n" + file.getAbsolutePath(),
                    "Xuất Tài Liệu Thành Công",
                    JOptionPane.INFORMATION_MESSAGE);
            return true;
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(parent,
                    toUserFacingSaveFailureMessage(ex),
                    "Lỗi Xuất File",
                    JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    // Chuẩn hóa file Word tệp tin tên
    static String normalizeDocxFileName(String rawName) {
        String base = (rawName == null || rawName.isBlank()) ? "TaiLieu" : rawName.trim().replaceAll("[\\\\/:*?\"<>|\\s]+", "_");
        if (!base.toLowerCase().endsWith(".docx")) {
            base += ".docx";
        }
        return base;
    }

    /**
     * Mở hộp thoại chọn nơi lưu và xuất file DOCX Đơn thuốc
     */
    public static boolean promptAndExportPrescription(Component parent, BenhNhan patient, LuotKham visit, DonThuoc prescription, String clinicName, String doctorName) {
        String patientPart = (patient != null && patient.getHoTen() != null && !patient.getHoTen().isBlank()) ? patient.getHoTen() : "BenhNhan";
        DOCXTaiLieu doc = exportService.buildPrescriptionDocx(patient, visit, prescription, clinicName, doctorName);
        return promptAndExportDocument(parent, "DonThuoc_" + patientPart + ".docx", doc);
    }

    /**
     * Mở hộp thoại chọn nơi lưu và xuất file DOCX Bệnh án ngoại trú
     */
    public static boolean promptAndExportMedicalRecord(Component parent, BenhNhan patient, LuotKham visit, String clinicName, String doctorName) {
        String patientPart = (patient != null && patient.getHoTen() != null && !patient.getHoTen().isBlank()) ? patient.getHoTen() : "BenhNhan";
        DOCXTaiLieu doc = exportService.buildOutpatientMedicalRecordDocx(patient, visit, clinicName, doctorName);
        return promptAndExportDocument(parent, "BenhAnNgoaiTru_" + patientPart + ".docx", doc);
    }

    // Chọn lưu tệp tin
    private static File chooseSaveFile(Component parent, String defaultFileName) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Chọn nơi lưu tài liệu DOCX");
        fileChooser.setSelectedFile(new File(defaultFileName));
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Microsoft Word Document (*.docx)", "docx"));

        int result = fileChooser.showSaveDialog(parent);
        if (result == JFileChooser.APPROVE_OPTION) {
            File f = fileChooser.getSelectedFile();
            if (!f.getName().toLowerCase().endsWith(".docx")) {
                f = new File(f.getParentFile(), f.getName() + ".docx");
            }
            return f;
        }
        return null;
    }
}
