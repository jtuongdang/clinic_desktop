package vn.clinicmanagement.desktop.modules.print.hr;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.hr.NhanSuLuongPort.PayrollRow;

import javax.swing.JTable;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PhieuLuongDocxLayoutTest {

    @Test
    void salaryExportsUseLandscapeAndKeepPreviewTableGrid() throws IOException {
        PayrollRow row = new PayrollRow(1, "NV-001", "Nguyễn Văn A", "Bác sĩ",
                BigDecimal.valueOf(12_000_000), BigDecimal.valueOf(1.1),
                BigDecimal.valueOf(1_100_000), BigDecimal.valueOf(250_000),
                BigDecimal.valueOf(50_000), BigDecimal.valueOf(14_500_000), false, false);

        assertLandscapeAndGrid(PhieuLuongInHopThoai.buildPayslipDocx(
                row, "Kỳ lương 12/2026", 22, BigDecimal.valueOf(176)));
        assertLandscapeAndGrid(PhieuLuongInHopThoai.buildPeriodSummaryDocx("Kỳ lương 12/2026", List.of(row)));
        assertLandscapeAndGrid(PhieuLuongInHopThoai.buildGenericTableDocx(
                "BẢNG CHẤM CÔNG", "Tháng 12/2026", new JTable(new Object[][]{{"NV-001"}}, new Object[]{"Mã NV"})));
    }

    private static void assertLandscapeAndGrid(vn.clinicmanagement.desktop.core.docx.DOCXTaiLieu doc) throws IOException {
        String xml;
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(doc.toByteArray()))) {
            xml = "";
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if ("word/document.xml".equals(entry.getName())) {
                    xml = new String(zis.readAllBytes(), StandardCharsets.UTF_8);
                    break;
                }
            }
        }
        assertTrue(xml.contains("<w:pgSz w:w=\"16838\" w:h=\"11906\" w:orient=\"landscape\"/>"));
        assertTrue(xml.contains("<w:top w:val=\"single\""));
    }
}
