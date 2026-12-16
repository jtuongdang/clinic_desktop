package vn.clinicmanagement.desktop.modules.print;

import vn.clinicmanagement.application.reports.PhieuInLamSangDuLieu.PrescriptionItem;

import vn.clinicmanagement.application.reports.PhieuInLamSangDuLieu.PrescriptionData;

import vn.clinicmanagement.application.reports.PhieuInLamSangDuLieu.MedicalRecordData;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vn.clinicmanagement.desktop.core.docx.DOCXTaiLieu;
import vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro;
import vn.clinicmanagement.desktop.modules.print.examination.DonThuocPrintPreviewDesktop;
import vn.clinicmanagement.desktop.modules.print.examination.TheoTiepLichHenPrintDesktop;
import vn.clinicmanagement.desktop.modules.print.examination.TransferPhieuPrintPreviewHopThoai;
import vn.clinicmanagement.desktop.modules.print.examination.YTeRecordPrintPreviewDesktop;
import vn.clinicmanagement.desktop.modules.print.pharmacy.PhieuNhapNhaCungCapInDesktop;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhieuInDocxIntegrationTest {

    @Test
    void printScreensBuildValidDocxPayloads() throws IOException {
        DOCXTaiLieu prescriptionDoc = DonThuocPrintPreviewDesktop.buildPrescriptionDocx(
                new PrescriptionData(
                        "Trần Văn B", "BN-009", "1990", "Nam", "", "Viêm họng",
                        List.of(new PrescriptionItem("Paracetamol 500mg", "10", "Viên", "Uống sáng chiều")),
                        "BS. Lê C"));
        String prescriptionXml = readDocumentXml(prescriptionDoc);
        assertTrue(prescriptionXml.contains("Paracetamol 500mg"));
        assertTrue(prescriptionXml.contains("Mã BN: BN-009"));
        assertTrue(prescriptionXml.contains("Viện phí"));
        assertTrue(prescriptionXml.contains("Lời dặn:"));
        assertTrue(prescriptionXml.contains("<w:tab/>"), "Prescription quantity and unit should align without a grid table");
        assertFalse(prescriptionXml.contains("<w:top w:val=\"single\""), "The prescription preview has no medicine table borders");
        assertTrue(prescriptionXml.contains("w:top=\"737\""), "Prescription DOCX should match the preview's top spacing");

        DOCXTaiLieu recordDoc = YTeRecordPrintPreviewDesktop.buildMedicalRecordDocx(
                new MedicalRecordData(
                        "Trần Văn B", "BN-009", "1990", "Nam", "DN401", "Hà Nội", "HS-01",
                        "Ho sốt", "2 ngày", "Không", "Không", "Họng đỏ", "Viêm họng cấp", "Uống thuốc"),
                "BỆNH ÁN NGOẠI TRÚ");
        String recordXml = readDocumentXml(recordDoc);
        assertTrue(recordXml.contains("KHÁM BỆNH"));
        assertFalse(recordXml.contains("<w:top w:val=\"single\""), "The medical record preview is text based");

        DOCXTaiLieu appointmentDoc = new TheoTiepLichHenPrintDesktop().buildAppointmentDocx();
        String appointmentXml = readDocumentXml(appointmentDoc);
        assertTrue(appointmentXml.contains("PHIẾU HẸN TÁI KHÁM"));
        assertFalse(appointmentXml.contains("<w:top w:val=\"single\""), "The appointment preview is text based");
        assertTrue(appointmentXml.contains("<w:pgSz w:w=\"16838\" w:h=\"11906\" w:orient=\"landscape\"/>"), "The wide appointment preview should export in landscape");

        DOCXTaiLieu transferDoc = TransferPhieuPrintPreviewHopThoai.buildTransferDocx("Nguyễn Đình Phong", "22000306", "Tầng 2 - A223");
        String transferXml = readDocumentXml(transferDoc);
        assertTrue(transferXml.contains("Tầng 2 - A223"));
        assertFalse(transferXml.contains("<w:top w:val=\"single\""), "The transfer preview uses separators rather than a data grid");

        PhieuNhapNhaCungCapInDesktop.ReceiptPrintData receipt = new PhieuNhapNhaCungCapInDesktop.ReceiptPrintData(
                "Kho Chẵn", "PN001", LocalDate.of(2026, 11, 25), "Dược Hà Tây", "HD-99",
                LocalDate.of(2026, 11, 25), "Nguyễn Văn D",
                List.of(new PhieuNhapNhaCungCapInDesktop.LineData("Amoxicillin", "Hộp", "VN", "L01", LocalDate.of(2028, 1, 1),
                        BigDecimal.TEN, BigDecimal.valueOf(50000), BigDecimal.valueOf(500000))),
                BigDecimal.valueOf(500000));
        DOCXTaiLieu receiptDoc = PhieuNhapNhaCungCapInDesktop.buildDocxDocument(receipt, "PHIẾU NHẬP", "Nhà cung cấp:");
        String receiptXml = readDocumentXml(receiptDoc);
        assertTrue(receiptXml.contains("Amoxicillin"));
        assertTrue(receiptXml.contains("500,000"));
        assertTrue(receiptXml.contains("<w:top w:val=\"single\""), "The receipt preview uses a visible item grid");
    }

    @Test
    void sharedPdfHelperWritesValidPdfFile(@TempDir Path tempDir) throws IOException {
        javax.swing.JPanel paper = new javax.swing.JPanel();
        paper.setPreferredSize(new java.awt.Dimension(400, 300));
        paper.add(new javax.swing.JLabel("PHIẾU KIỂM TRA PDF"));

        Path outPdf = tempDir.resolve("test_print.pdf");
        PhieuInKhungHoTro.writeComponentPdf(paper, outPdf);

        byte[] bytes = Files.readAllBytes(outPdf);
        String header = new String(bytes, 0, Math.min(8, bytes.length), StandardCharsets.US_ASCII);
        assertTrue(header.startsWith("%PDF-1.4"));
    }

    private static String readDocumentXml(DOCXTaiLieu doc) throws IOException {
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(doc.toByteArray()))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if ("word/document.xml".equals(entry.getName())) {
                    return new String(zis.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        }
        return assertNotNullAndFail();
    }

    private static String assertNotNullAndFail() {
        assertNotNull(null, "word/document.xml missing");
        return "";
    }
}
