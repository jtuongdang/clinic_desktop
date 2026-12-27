package vn.clinicmanagement.desktop.core.print;

import org.apache.pdfbox.pdfwriter.compress.CompressParameters;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import javax.imageio.ImageIO;
import javax.print.attribute.standard.MediaSizeName;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/** Ghi các trang đã vẽ bằng Swing hoặc Printable thành một tệp PDF. */
public final class XuatPdfDichVu {
    private static final double TY_LE_IN = 300.0 / 72;
    private static final double TY_LE_SWING = 2.0;
    private static final float LE_SWING = 12;

    private XuatPdfDichVu() {}

    public static void recordTrangSwing(List<? extends JComponent> cacTrang, boolean namNgang, boolean a5, Path dich)
            throws IOException {
        recordTrangSwing(cacTrang, namNgang, a5 ? MediaSizeName.ISO_A5 : MediaSizeName.ISO_A4, dich);
    }

    static void recordTrangSwing(List<? extends JComponent> cacTrang, boolean namNgang, MediaSizeName khoGiay, Path dich)
            throws IOException {
        if (cacTrang == null || cacTrang.isEmpty()) return;
        float rong = 595.28f;
        float cao = 841.89f;
        if (MediaSizeName.ISO_A5.equals(khoGiay)) {
            rong = 419.53f;
            cao = 595.28f;
        } else if (MediaSizeName.NA_LETTER.equals(khoGiay)) {
            rong = 612;
            cao = 792;
        }
        PDRectangle khungGiay = namNgang ? new PDRectangle(cao, rong) : new PDRectangle(rong, cao);
        try (PDDocument pdf = new PDDocument()) {
            for (JComponent trang : cacTrang) {
                Dimension kichThuoc = trang.getPreferredSize();
                int rongTrang = Math.max(1, trang.getWidth() > 0 ? trang.getWidth() : kichThuoc.width);
                int caoTrang = Math.max(1, trang.getHeight() > 0 ? trang.getHeight() : kichThuoc.height);
                trang.setSize(rongTrang, caoTrang);
                boTri(trang);

                BufferedImage anh = createAnh(rongTrang, caoTrang, TY_LE_SWING);
                Graphics2D matVe = createMatVe(anh, TY_LE_SWING);
                try {
                    matVe.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    matVe.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    trang.printAll(matVe);
                } finally {
                    matVe.dispose();
                }

                ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
                if (!ImageIO.write(anh, "jpg", jpeg)) throw new IOException("Không thể mã hóa ảnh JPEG.");
                float tyLeVuaTrang = Math.min((khungGiay.getWidth() - 2 * LE_SWING) / rongTrang,
                        (khungGiay.getHeight() - 2 * LE_SWING) / caoTrang);
                float rongAnh = rongTrang * tyLeVuaTrang;
                float caoAnh = caoTrang * tyLeVuaTrang;
                addTrang(pdf, khungGiay, JPEGFactory.createFromByteArray(pdf, jpeg.toByteArray()),
                        (khungGiay.getWidth() - rongAnh) / 2, (khungGiay.getHeight() - caoAnh) / 2, rongAnh, caoAnh);
            }
            luu(pdf, dich);
        }
    }

    public static void recordTrangIn(Printable taiLieu, int tongTrang, Path dich, int[] cacTrang, PageFormat dinhDang)
            throws IOException {
        if (cacTrang.length == 0) throw new IllegalArgumentException("Chưa chọn trang để xuất.");
        for (int trang : cacTrang) {
            if (trang < 0 || trang >= tongTrang) throw new IllegalArgumentException("Trang in không hợp lệ.");
        }

        PDRectangle khungGiay = khungGiay(dinhDang);
        try (PDDocument pdf = new PDDocument()) {
            for (int trang : cacTrang) {
                if (!addTrangIn(pdf, taiLieu, trang, dinhDang, khungGiay)) {
                    throw new IOException("Trang in không tồn tại: " + (trang + 1));
                }
            }
            luu(pdf, dich);
        }
    }

    /** Dùng cho bảng tự phân trang, kết thúc khi bộ vẽ trả về NO_SUCH_PAGE. */
    static void recordToanBoTrangIn(Printable taiLieu, PageFormat dinhDang, Path dich) throws IOException {
        PDRectangle khungGiay = khungGiay(dinhDang);
        try (PDDocument pdf = new PDDocument()) {
            for (int trang = 0; addTrangIn(pdf, taiLieu, trang, dinhDang, khungGiay); trang++) {
                // Bộ vẽ có trạng thái cần được gọi theo thứ tự trang.
            }
            if (pdf.getNumberOfPages() == 0) throw new IOException("Không có trang để xuất.");
            luu(pdf, dich);
        }
    }

    /** Vẽ lại khung báo cáo hiện tại và phân trang riêng nội dung bảng trong vùng cuộn. */
    static void recordBaoCaoCoBang(JComponent sheet, JScrollPane scroll, JTable table, boolean landscape,
                                boolean a5, Path target) throws IOException {
        if (sheet.getWidth() <= 0 || sheet.getHeight() <= 0) {
            sheet.setSize(sheet.getPreferredSize());
        }
        boTri(sheet);
        Dimension vungHienThi = scroll.getViewport().getExtentSize();
        Dimension kichThuocBang = table.getPreferredSize();
        if (kichThuocBang.width <= vungHienThi.width && kichThuocBang.height <= vungHienThi.height) {
            recordTrangSwing(List.of(sheet), landscape, a5, target);
            return;
        }

        Rectangle tableArea = SwingUtilities.convertRectangle(scroll.getParent(), scroll.getBounds(), sheet);
        if (tableArea.width <= 2 || tableArea.height <= 2) throw new IOException("Vùng bảng in chưa sẵn sàng.");

        Paper sourcePaper = new Paper();
        sourcePaper.setSize(sheet.getWidth(), sheet.getHeight());
        sourcePaper.setImageableArea(tableArea.x + 1, tableArea.y + 1, tableArea.width - 2, tableArea.height - 2);
        PageFormat sourceFormat = new PageFormat();
        sourceFormat.setPaper(sourcePaper);
        Printable pagedTable = table.getPrintable(JTable.PrintMode.FIT_WIDTH, null, null);

        Paper pdfPaper = new Paper();
        pdfPaper.setSize(a5 ? 419.53 : 595.28, a5 ? 595.28 : 841.89);
        PageFormat pdfFormat = new PageFormat();
        pdfFormat.setPaper(pdfPaper);
        pdfFormat.setOrientation(landscape ? PageFormat.LANDSCAPE : PageFormat.PORTRAIT);

        recordToanBoTrangIn((graphics, format, pageIndex) -> {
            if (table.getRowCount() == 0 && pageIndex > 0) return Printable.NO_SUCH_PAGE;
            Graphics2D canvas = (Graphics2D) graphics.create();
            try {
                double scale = Math.min((format.getWidth() - 24) / sheet.getWidth(),
                        (format.getHeight() - 24) / sheet.getHeight());
                canvas.translate((format.getWidth() - sheet.getWidth() * scale) / 2,
                        (format.getHeight() - sheet.getHeight() * scale) / 2);
                canvas.scale(scale, scale);
                canvas.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                sheet.printAll(canvas);
                if (table.getRowCount() == 0) return Printable.PAGE_EXISTS;

                int x = tableArea.x + 1;
                int y = tableArea.y + 1;
                int rong = tableArea.width - 2;
                int cao = tableArea.height - 2;
                canvas.clipRect(x, y, rong, cao);
                canvas.setColor(Color.WHITE);
                canvas.fillRect(x, y, rong, cao);
                return pagedTable.print(canvas, sourceFormat, pageIndex);
            } finally {
                canvas.dispose();
            }
        }, pdfFormat, target);
    }

    private static PDRectangle khungGiay(PageFormat dinhDang) {
        return new PDRectangle((float) dinhDang.getWidth(), (float) dinhDang.getHeight());
    }

    private static boolean addTrangIn(PDDocument pdf, Printable taiLieu, int trang, PageFormat dinhDang,
                                      PDRectangle khungGiay) throws IOException {
        BufferedImage anh = createAnh(dinhDang.getWidth(), dinhDang.getHeight(), TY_LE_IN);
        Graphics2D matVe = createMatVe(anh, TY_LE_IN);
        try {
            if (taiLieu.print(matVe, dinhDang, trang) == Printable.NO_SUCH_PAGE) return false;
        } catch (PrinterException loi) {
            throw new IOException("Không thể vẽ trang PDF.", loi);
        } finally {
            matVe.dispose();
        }
        addTrang(pdf, khungGiay, LosslessFactory.createFromImage(pdf, anh),
                0, 0, khungGiay.getWidth(), khungGiay.getHeight());
        return true;
    }

    private static void boTri(Container khung) {
        khung.doLayout();
        for (Component thanhPhan : khung.getComponents()) {
            if (thanhPhan instanceof Container khungCon) boTri(khungCon);
        }
    }

    private static BufferedImage createAnh(double rong, double cao, double tyLe) {
        return new BufferedImage((int) Math.ceil(rong * tyLe), (int) Math.ceil(cao * tyLe), BufferedImage.TYPE_INT_RGB);
    }

    private static Graphics2D createMatVe(BufferedImage anh, double tyLe) {
        Graphics2D matVe = anh.createGraphics();
        matVe.setColor(Color.WHITE);
        matVe.fillRect(0, 0, anh.getWidth(), anh.getHeight());
        matVe.scale(tyLe, tyLe);
        return matVe;
    }

    private static void addTrang(PDDocument pdf, PDRectangle khungGiay, PDImageXObject anh,
                                 float x, float y, float rong, float cao) throws IOException {
        PDPage trang = new PDPage(khungGiay);
        pdf.addPage(trang);
        try (PDPageContentStream noiDung = new PDPageContentStream(pdf, trang)) {
            noiDung.drawImage(anh, x, y, rong, cao);
        }
    }

    private static void luu(PDDocument pdf, Path dich) throws IOException {
        Path tepDich = dich.toAbsolutePath();
        Path thuMuc = Files.createDirectories(tepDich.getParent());
        Path tepTam = Files.createTempFile(thuMuc, ".xuat-phieu-", ".pdf");
        try {
            pdf.getDocument().setVersion(1.4f);
            pdf.save(tepTam.toFile(), CompressParameters.NO_COMPRESSION);
            try {
                Files.move(tepTam, tepDich, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException loi) {
                Files.move(tepTam, tepDich, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tepTam);
        }
    }
}
