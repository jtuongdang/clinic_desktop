package vn.clinicmanagement.desktop.core.print;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PhieuInBangNhieuTrangBoCucTest {

    @TempDir Path tempDir;

    @Test
    void paginatesLongTableIntoMultiplePagesAndExportsMultiPagePdf() throws Exception {
        List<Object[]> rows = new ArrayList<>();
        for (int i = 1; i <= 120; i++) {
            rows.add(new Object[]{i, "ICD-" + i, "Tên bệnh kiểm thử số " + i, "Hoạt động"});
        }
        var spec = new PhieuInBangNhieuTrangBoCuc.TablePrintSpec(
                "DANH MỤC KIỂM THỬ",
                "Tổng số: 120",
                "Mẫu: TEST",
                "ICD-10",
                "Người lập",
                "Trưởng khoa",
                new String[]{"STT", "Mã", "Tên", "Trạng thái"},
                new int[]{45, 90, 320, 90},
                new int[]{SwingConstants.CENTER, SwingConstants.CENTER, SwingConstants.LEFT, SwingConstants.CENTER},
                rows,
                "test-catalog");

        PhieuInBangNhieuTrangBoCuc[] holder = new PhieuInBangNhieuTrangBoCuc[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new PhieuInBangNhieuTrangBoCuc(spec, () -> {});
            assertEquals(120, holder[0].getRowCount());
            assertTrue(holder[0].getPageCount() >= 3, "120 dòng phải được chia thành nhiều trang");
        });

        Path pdf = tempDir.resolve("multi-page.pdf");
        PhieuInKhungHoTro.writePagesPdf(
                List.of(new JLabel("Trang 1"), new JLabel("Trang 2")),
                false, false, pdf);
        assertTrue(Files.exists(pdf));
        String header = new String(Files.readAllBytes(pdf), 0, 160, StandardCharsets.US_ASCII);
        assertTrue(header.startsWith("%PDF-1.4"));
        assertTrue(header.contains("/Count 2"));
    }
}
