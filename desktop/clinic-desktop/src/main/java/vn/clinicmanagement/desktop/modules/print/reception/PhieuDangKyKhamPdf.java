package vn.clinicmanagement.desktop.modules.print.reception;

import vn.clinicmanagement.desktop.core.print.XuatPdfDichVu;

import java.io.IOException;
import java.nio.file.Path;

/** PDF trang ảnh 300 dpi: dùng đúng bộ vẽ của bản xem trước và giữ nguyên dấu tiếng Việt. */
public final class PhieuDangKyKhamPdf {
    private PhieuDangKyKhamPdf() { }
    // Ghi
    public static void write(PhieuDangKyKhamTrangIn document, Path destination, int[] pages,
                             double paperWidth, double paperHeight) throws IOException {
        java.awt.print.Paper giay = new java.awt.print.Paper();
        giay.setSize(paperWidth, paperHeight); giay.setImageableArea(0, 0, paperWidth, paperHeight);
        java.awt.print.PageFormat dinhDang = new java.awt.print.PageFormat(); dinhDang.setPaper(giay);
        write(document, destination, pages, dinhDang);
    }
    // Ghi
    public static void write(PhieuDangKyKhamTrangIn document, Path destination, int[] pages,
                             java.awt.print.PageFormat format) throws IOException {
        write(document, document.pageCount(), destination, pages, format);
    }
    // Ghi
    public static void write(java.awt.print.Printable document, int pageCount, Path destination, int[] pages,
                             java.awt.print.PageFormat format) throws IOException {
        XuatPdfDichVu.recordTrangIn(document, pageCount, destination, pages, format);
    }
}
