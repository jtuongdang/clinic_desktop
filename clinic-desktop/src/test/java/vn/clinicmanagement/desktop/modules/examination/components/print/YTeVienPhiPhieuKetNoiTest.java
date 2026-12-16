package vn.clinicmanagement.desktop.modules.examination.components.print;

import vn.clinicmanagement.application.reports.PhieuInVienPhiDuLieu.BillingSlipData;


import vn.clinicmanagement.desktop.modules.print.billing.YTeVienPhiPhieuDesktop;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("MedicalBillingSlip Wiring Tests (DOC-02)")
class YTeVienPhiPhieuKetNoiTest {

    @Test
    @DisplayName("Binds real dynamic billing slip data cleanly")
    void bindsRealBillingSlipCleanly() {
        BillingSlipData data = new BillingSlipData(
                "Lê Thị Hoa",
                "BN-2026-0002",
                "1998",
                "28",
                "Nữ",
                "VP-9988",
                "GD4790088776655",
                "Còn 180 ngày",
                "Quận Bình Thạnh, TP. HCM",
                "80%",
                BigDecimal.valueOf(1_500_000),
                BigDecimal.valueOf(1_200_000),
                BigDecimal.valueOf(300_000)
        );

        YTeVienPhiPhieuDesktop panel = new YTeVienPhiPhieuDesktop(data);
        assertNotNull(panel.getBoundData());
        assertEquals("Lê Thị Hoa", panel.getBoundData().patientName());
        assertEquals("BN-2026-0002", panel.getBoundData().patientCode());
        assertEquals("VP-9988", panel.getBoundData().feeCode());
    }

    @Test
    @DisplayName("Empty state renders cleanly without exception")
    void emptyStateRendersSafely() {
        YTeVienPhiPhieuDesktop panel = new YTeVienPhiPhieuDesktop();
        assertNull(panel.getBoundData());
        assertDoesNotThrow(() -> panel.bindData(null));
    }

    @Test
    @DisplayName("DOCX preserves the visible cost table and uses print-sized margins")
    void exportsCostTableWithPreviewLayout() throws IOException {
        BillingSlipData data = new BillingSlipData(
                "Lê Thị Hoa", "BN-2026-0002", "1998", "28", "Nữ", "VP-9988", "GD4790088776655",
                "Còn 180 ngày", "Quận Bình Thạnh, TP. HCM", "80%",
                BigDecimal.valueOf(1_500_000), BigDecimal.valueOf(1_200_000), BigDecimal.valueOf(300_000));

        String xml = readDocumentXml(new YTeVienPhiPhieuDesktop(data).buildBillingSlipDocx().toByteArray());
        assertTrue(xml.contains("BẢNG KÊ CHI PHÍ KHÁM BỆNH"));
        assertTrue(xml.contains("<w:top w:val=\"single\""), "The cost preview uses a visible grid");
        assertTrue(xml.contains("w:top=\"567\""), "The document should use the shared 10 mm print margin");
        assertTrue(xml.contains("<w:pgSz w:w=\"16838\" w:h=\"11906\" w:orient=\"landscape\"/>"), "The wide cost preview should export in landscape");
    }

    private static String readDocumentXml(byte[] packageBytes) throws IOException {
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(packageBytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if ("word/document.xml".equals(entry.getName())) {
                    return new String(zis.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        }
        throw new AssertionError("word/document.xml missing");
    }
}
