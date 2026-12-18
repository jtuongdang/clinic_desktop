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

    @TempDir Path thuMucTam;

    @Test
    void paginatesLongTableIntoMultiplePagesAndExportsMultiPagePdf() throws Exception {
        List<Object[]> cacDong = new ArrayList<>();
        for (int i = 1; i <= 120; i++) {
            cacDong.add(new Object[]{i, "ICD-" + i, "Tên bệnh kiểm thử số " + i, "Hoạt động"});
        }
        var tieuChuan = new PhieuInBangNhieuTrangBoCuc.TablePrintSpec(
                "DANH MỤC KIỂM THỬ",
                "Tổng số: 120",
                "Mẫu: TEST",
                "ICD-10",
                "Người lập",
                "Trưởng khoa",
                new String[]{"STT", "Mã", "Tên", "Trạng thái"},
                new int[]{45, 90, 320, 90},
                new int[]{SwingConstants.CENTER, SwingConstants.CENTER, SwingConstants.LEFT, SwingConstants.CENTER},
                cacDong,
                "test-catalog");

        PhieuInBangNhieuTrangBoCuc[] boChua = new PhieuInBangNhieuTrangBoCuc[1];
        SwingUtilities.invokeAndWait(() -> {
            boChua[0] = new PhieuInBangNhieuTrangBoCuc(tieuChuan, () -> {});
            assertEquals(120, boChua[0].getRowCount());
            assertTrue(boChua[0].getPageCount() >= 3, "120 dòng phải được chia thành nhiều trang");
        });

        Path pdf = thuMucTam.resolve("multi-page.pdf");
        PhieuInKhungHoTro.writePagesPdf(
                List.of(new JLabel("Trang 1"), new JLabel("Trang 2")),
                false, false, pdf);
        assertTrue(Files.exists(pdf));
        String tieuDe = new String(Files.readAllBytes(pdf), 0, 160, StandardCharsets.US_ASCII);
        assertTrue(tieuDe.startsWith("%PDF-1.4"));
        assertTrue(tieuDe.contains("/Count 2"));
    }
}
