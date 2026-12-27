package vn.clinicmanagement.desktop.core.print;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PhieuInPdfIntegrationTest {
    @Test
    void preservesPreviewPositionsAndPaperOrientation(@TempDir Path tempDir) throws Exception {
        JPanel giay = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(Color.BLACK);
                g.fillRect(10, 10, 40, 40);
            }
        };
        giay.setPreferredSize(new Dimension(400, 300));

        Path pdfPath = tempDir.resolve("preview.pdf");
        SwingUtilities.invokeAndWait(() -> assertDoesNotThrow(
                () -> PhieuInUi.writePagesPdf(java.util.List.of(giay), true, true, pdfPath)));

        try (var pdf = Loader.loadPDF(pdfPath.toFile())) {
            assertEquals(1, pdf.getNumberOfPages());
            assertEquals(595.28f, pdf.getPage(0).getMediaBox().getWidth(), 0.1f);
            assertEquals(419.53f, pdf.getPage(0).getMediaBox().getHeight(), 0.1f);
            var anh = new PDFRenderer(pdf).renderImage(0);
            assertEquals(Color.BLACK.getRGB(), anh.getRGB(70, 50));
            assertEquals(Color.WHITE.getRGB(), anh.getRGB(anh.getWidth() - 70, 50));
            assertEquals(Color.WHITE.getRGB(), anh.getRGB(70, anh.getHeight() - 50));
        }
    }

    @Test
    void exportsSelectedPagesInOrderAndKeepsExistingFileIfRenderingFails(@TempDir Path tempDir) throws Exception {
        Path pdfPath = tempDir.resolve("selected.pdf");
        Paper giay = new Paper();
        giay.setSize(144, 100);
        giay.setImageableArea(0, 0, 144, 100);
        PageFormat dinhDang = new PageFormat();
        dinhDang.setPaper(giay);
        Printable taiLieu = (matVe, format, pageIndex) -> {
            matVe.setColor(pageIndex == 2 ? Color.BLUE : Color.RED);
            matVe.fillRect(10, 10, 30, 30);
            return Printable.PAGE_EXISTS;
        };
        XuatPdfDichVu.recordTrangIn(taiLieu, 3, pdfPath, new int[]{2, 0}, dinhDang);

        try (var pdf = Loader.loadPDF(pdfPath.toFile())) {
            assertEquals(2, pdf.getNumberOfPages());
            var vePdf = new PDFRenderer(pdf);
            assertEquals(Color.BLUE.getRGB(), vePdf.renderImage(0).getRGB(20, 20));
            assertEquals(Color.RED.getRGB(), vePdf.renderImage(1).getRGB(20, 20));
        }

        byte[] banGoc = Files.readAllBytes(pdfPath);
        Printable trangHong = (matVe, format, pageIndex) -> Printable.NO_SUCH_PAGE;
        assertThrows(IOException.class, () -> XuatPdfDichVu.recordTrangIn(trangHong, 1, pdfPath, new int[]{0}, dinhDang));
        assertArrayEquals(banGoc, Files.readAllBytes(pdfPath));
    }

    @Test
    void paginatesReportRowsWithSameHeaderAndFooter(@TempDir Path tempDir) throws Exception {
        Path pdfPath = tempDir.resolve("report.pdf");
        SwingUtilities.invokeAndWait(() -> {
            JPanel sheet = new JPanel(new BorderLayout());
            sheet.setPreferredSize(new Dimension(400, 250));
            JPanel header = new JPanel();
            header.setBackground(Color.BLUE);
            header.setPreferredSize(new Dimension(400, 30));
            JPanel footer = new JPanel();
            footer.setBackground(Color.RED);
            footer.setPreferredSize(new Dimension(400, 30));
            JTable table = new JTable(80, 4);
            JScrollPane scroll = new JScrollPane(table);
            sheet.add(header, BorderLayout.NORTH);
            sheet.add(scroll, BorderLayout.CENTER);
            sheet.add(footer, BorderLayout.SOUTH);

            assertDoesNotThrow(() -> XuatPdfDichVu.recordBaoCaoCoBang(sheet, scroll, table, true, false, pdfPath));
        });

        try (var pdf = Loader.loadPDF(pdfPath.toFile())) {
            assertTrue(pdf.getNumberOfPages() > 1);
            var renderer = new PDFRenderer(pdf);
            for (int i = 0; i < pdf.getNumberOfPages(); i++) {
                var page = renderer.renderImage(i);
                int x = page.getWidth() / 2;
                assertEquals(Color.BLUE.getRGB(), page.getRGB(x, 75));
                assertEquals(Color.RED.getRGB(), page.getRGB(x, page.getHeight() - 75));
            }
        }
    }
}
