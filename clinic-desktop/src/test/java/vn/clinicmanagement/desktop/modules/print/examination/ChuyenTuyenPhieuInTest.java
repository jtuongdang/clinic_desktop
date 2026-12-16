package vn.clinicmanagement.desktop.modules.print.examination;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ChuyenTuyenPhieuInTest {
    @TempDir Path temporary;

    @Test void longReferralReasonsProduceMultiplePrintableA4Pages() throws Exception {
        var pages = ChuyenTuyenPrintHopThoai.pages("QA-01", "Người bệnh QA", "Chẩn đoán QA",
                "Cơ sở nhận QA", "Lý do chuyển tuyến QA\n".repeat(90), "Lời dặn QA");
        assertTrue(pages.size() > 1);
        assertTrue(pages.stream().allMatch(page -> page.getWidth() == 750 && page.getHeight() == 1061));
        Path pdf = temporary.resolve("chi-dinh-chuyen-tuyen.pdf");
        PhieuInKhungHoTro.writePagesPdf(pages, false, false, pdf);
        assertTrue(Files.size(pdf) > 1000);
        byte[] bytes = Files.readAllBytes(pdf);
        assertEquals("%PDF", new String(bytes, 0, 4, java.nio.charset.StandardCharsets.US_ASCII));
    }
}
