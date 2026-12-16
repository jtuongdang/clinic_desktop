package vn.clinicmanagement.desktop.modules.print.examination;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.desktop.modules.print.examination.VatTuPrintPreviewDesktop.SupplyItem;
import vn.clinicmanagement.desktop.modules.print.examination.VatTuPrintPreviewDesktop.SupplySlipData;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.print.Printable;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.*;

class VatTuPrintPreviewTest {

    @Test
    void rendersSupplySlipAndBuildsDocxCleanly() throws Exception {
        SupplySlipData data = new SupplySlipData(
                "VT-1003",
                "BN-20261214-6B386577",
                "NGUYEN THI TEST1",
                "2005",
                "21",
                "Nữ",
                "Viện phí",
                "",
                "Cần Thơ",
                "Khoa Khám Bệnh",
                "PK Nội tổng quát",
                "BS. Lê Nội Khoa",
                "Ho đau đầu chóng mặt",
                "11:00 14/12/2026",
                List.of(new SupplyItem("VT006", "Gạc vô khuẩn 10x10cm (8 lớp)", "Gói", "1", ""))
        );

        VatTuPrintPreviewDesktop preview = new VatTuPrintPreviewDesktop(data);
        assertTrue(preview.hasSupplyData());

        var sheet = preview.getSheetPanel();
        BufferedImage img = new BufferedImage(
                VatTuPrintPreviewDesktop.SupplySheet.PAGE_W,
                VatTuPrintPreviewDesktop.SupplySheet.PAGE_H,
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        assertEquals(Printable.PAGE_EXISTS, sheet.print(g2, sheet.pageFormat(), 0));
        assertEquals(Printable.NO_SUCH_PAGE, sheet.print(g2, sheet.pageFormat(), 1));
        g2.dispose();

        String xml;
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(
                VatTuPrintPreviewDesktop.buildSupplyDocx(data).toByteArray()))) {
            xml = "";
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if ("word/document.xml".equals(entry.getName())) {
                    xml = new String(zis.readAllBytes(), StandardCharsets.UTF_8);
                    break;
                }
            }
        }
        assertTrue(xml.contains("PHIẾU CHỈ ĐỊNH VẬT TƯ Y TẾ"));
        assertTrue(xml.contains("Mã BN: BN-20261214-6B386577"));
        assertFalse(xml.contains("CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM"), "The DOCX header should follow the supply preview header");
        assertTrue(xml.contains("<w:top w:val=\"single\""), "The supply preview shows a visible grid");
    }
}
