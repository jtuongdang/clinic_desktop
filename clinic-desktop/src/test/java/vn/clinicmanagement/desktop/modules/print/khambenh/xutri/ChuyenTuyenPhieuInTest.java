package vn.clinicmanagement.desktop.modules.print.khambenh.xutri;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ChuyenTuyenPhieuInTest {
    @TempDir Path tamThanhVien2;

    @Test void longReferralReasonsProduceMultiplePrintableA4Pages() throws Exception {
        var cacTrang = PhieuChiDinhChuyenTuyenInHoTro.pages("QA-01", "Người bệnh QA", "Chẩn đoán QA",
                "Cơ sở nhận QA", "Lý do chuyển tuyến QA\n".repeat(90), "Lời dặn QA");
        assertTrue(cacTrang.size() > 1);
        assertTrue(cacTrang.stream().allMatch(page -> page.getWidth() == 750 && page.getHeight() == 1061));
        Path pdf = tamThanhVien2.resolve("chi-dinh-chuyen-tuyen.pdf");
        PhieuInKhungHoTro.writePagesPdf(cacTrang, false, false, pdf);
        assertTrue(Files.size(pdf) > 1000);
        byte[] bytes = Files.readAllBytes(pdf);
        assertEquals("%PDF", new String(bytes, 0, 4, java.nio.charset.StandardCharsets.US_ASCII));
    }
}
