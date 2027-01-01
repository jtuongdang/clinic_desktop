package vn.clinicmanagement.desktop.core.print;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Ghi một bảng báo cáo ra tệp .xlsx. Mã và số điện thoại giữ dạng chữ để không mất số 0 đứng đầu, tiền là số để cộng được. */
public final class XuatExcel {
    private static final Pattern SO_NGUYEN = Pattern.compile("-?(0|[1-9]\\d{0,8})");
    /** Tiền đã định dạng, ví dụ 1,234,000 hoặc 1.234.000 đ. */
    private static final Pattern SO_TIEN = Pattern.compile("-?[1-9]\\d{0,2}(?:,\\d{3})+|-?[1-9]\\d{0,2}(?:\\.\\d{3})+");
    /** Chỉ cột tiền mới hiểu dấu chấm, dấu phẩy là ngăn cách hàng nghìn; ở cột số lượng "1.125" có thể là số lẻ. */
    private static final Pattern COT_TIEN = Pattern.compile("\\b(tien|gia|phi|thu|tra|giam|luong|cap|lao|linh|tru|no|bhyt|von|doanh)\\b");
    private static final int CHU = 3, SO = 4, SO_LE = 5;

    private XuatExcel() {}

    public static void ghi(String coSo, String tieuDe, String phuDe, List<String> cacCot, List<Object[]> cacDong, Path dich) throws IOException {
        // Ghi xong mới thay tệp cũ, để lỗi giữa chừng không làm hỏng bản đang có.
        Path thuMuc = dich.toAbsolutePath().getParent();
        Path tam = Files.createTempFile(thuMuc, ".xuat-", ".xlsx");
        try {
            try (var zip = new ZipOutputStream(Files.newOutputStream(tam))) {
                them(zip, "[Content_Types].xml", "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                        + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                        + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                        + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                        + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/></Types>");
                them(zip, "_rels/.rels", "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" "
                        + "Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");
                them(zip, "xl/workbook.xml", "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                        + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets><sheet name=\"BaoCao\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>");
                them(zip, "xl/_rels/workbook.xml.rels", "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                        + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                        + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/></Relationships>");
                them(zip, "xl/styles.xml", KIEU);
                them(zip, "xl/worksheets/sheet1.xml", trang(coSo, tieuDe, phuDe, cacCot, cacDong));
            }
            Files.move(tam, dich, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tam);
        }
    }

    private static final String KIEU = "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
            + "<numFmts count=\"1\"><numFmt numFmtId=\"164\" formatCode=\"#,##0.###\"/></numFmts>"
            + "<fonts count=\"3\"><font><sz val=\"11\"/><name val=\"Times New Roman\"/></font><font><b/><sz val=\"11\"/><name val=\"Times New Roman\"/></font>"
            + "<font><b/><sz val=\"15\"/><name val=\"Times New Roman\"/></font></fonts>"
            + "<fills count=\"3\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill>"
            + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFE5E7EB\"/></patternFill></fill></fills>"
            + "<borders count=\"2\"><border><left/><right/><top/><bottom/><diagonal/></border><border><left style=\"thin\"/><right style=\"thin\"/><top style=\"thin\"/><bottom style=\"thin\"/><diagonal/></border></borders>"
            + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
            + "<cellXfs count=\"7\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
            + "<xf numFmtId=\"0\" fontId=\"2\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>"
            + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\" wrapText=\"1\"/></xf>"
            + "<xf numFmtId=\"49\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment vertical=\"top\" wrapText=\"1\"/></xf>"
            + "<xf numFmtId=\"3\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyBorder=\"1\"/>"
            + "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyBorder=\"1\"/>"
            + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/></cellXfs></styleSheet>";

    private static String trang(String coSo, String tieuDe, String phuDe, List<String> cacCot, List<Object[]> cacDong) {
        int soCot = cacCot.size();
        boolean[] cotTien = new boolean[soCot];
        int[] rong = new int[soCot];
        for (int c = 0; c < soCot; c++) {
            String ten = Normalizer.normalize(Objects.toString(cacCot.get(c), ""), Normalizer.Form.NFD).replaceAll("\\p{M}+", "").replace('đ', 'd').replace('Đ', 'D').toLowerCase(java.util.Locale.ROOT);
            cotTien[c] = COT_TIEN.matcher(ten).find();
            rong[c] = Math.min(18, Math.max(6, ten.length() + 2));
        }
        var than = new StringBuilder();
        int dong = 1;
        dong = dongTieuDe(than, dong, coSo, 6);
        dong = dongTieuDe(than, dong, tieuDe, 1);
        dong = dongTieuDe(than, dong, phuDe, 0);
        int dongCot = ++dong;
        than.append("<row r=\"").append(dongCot).append("\">");
        for (int c = 0; c < soCot; c++) oChu(than, c, dongCot, cacCot.get(c), 2);
        than.append("</row>");
        for (Object[] giaTri : cacDong) {
            dong++;
            than.append("<row r=\"").append(dong).append("\">");
            for (int c = 0; c < soCot; c++) {
                Object o = c < giaTri.length ? giaTri[c] : null;
                String chu = Objects.toString(o, "").trim();
                rong[c] = Math.min(45, Math.max(rong[c], chu.length() + 2));
                String so = docSo(o, chu, cotTien[c]);
                if (so == null) oChu(than, c, dong, chu, CHU);
                else than.append("<c r=\"").append(cot(c)).append(dong).append("\" s=\"").append(so.contains(".") ? SO_LE : SO).append("\"><v>").append(so).append("</v></c>");
            }
            than.append("</row>");
        }
        var cacDoRong = new StringBuilder();
        for (int c = 0; c < soCot; c++) cacDoRong.append("<col min=\"").append(c + 1).append("\" max=\"").append(c + 1).append("\" width=\"").append(rong[c]).append("\" customWidth=\"1\"/>");
        return "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetPr><pageSetUpPr fitToPage=\"1\"/></sheetPr>"
                + "<sheetViews><sheetView workbookViewId=\"0\"><pane ySplit=\"" + dongCot + "\" topLeftCell=\"A" + (dongCot + 1) + "\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews>"
                + (soCot > 0 ? "<cols>" + cacDoRong + "</cols>" : "") + "<sheetData>" + than + "</sheetData>"
                + "<pageMargins left=\"0.4\" right=\"0.4\" top=\"0.5\" bottom=\"0.5\" header=\"0.3\" footer=\"0.3\"/>"
                + "<pageSetup paperSize=\"9\" orientation=\"" + (soCot > 7 ? "landscape" : "portrait") + "\" fitToWidth=\"1\" fitToHeight=\"0\"/></worksheet>";
    }

    /** @return số viết theo dạng của Excel, hoặc null khi ô phải giữ nguyên là chữ. */
    static String docSo(Object o, String chu, boolean cotTien) {
        if (o instanceof java.math.BigDecimal bd) {
            return bd.signum() == 0 ? "0" : bd.stripTrailingZeros().toPlainString();
        }
        if (o instanceof Number n) return Double.isFinite(n.doubleValue()) ? new java.math.BigDecimal(n.toString()).toPlainString() : null;
        String s = chu.replaceFirst("\\s*(đ|VNĐ|₫)$", "");
        if (SO_NGUYEN.matcher(s).matches()) return s.equals("-0") ? "0" : s;
        return cotTien && SO_TIEN.matcher(s).matches() ? s.replaceAll("[.,]", "") : null;
    }

    private static int dongTieuDe(StringBuilder than, int dong, String chu, int kieu) {
        if (chu == null || chu.isBlank()) return dong;
        than.append("<row r=\"").append(dong).append("\">");
        oChu(than, 0, dong, chu, kieu);
        than.append("</row>");
        return dong + 1;
    }

    private static void oChu(StringBuilder than, int cot, int dong, String chu, int kieu) {
        than.append("<c r=\"").append(cot(cot)).append(dong).append("\" s=\"").append(kieu).append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                .append(xml(chu)).append("</t></is></c>");
    }

    private static String cot(int c) {
        var s = new StringBuilder();
        for (int i = c + 1; i > 0; i = (i - 1) / 26) s.insert(0, (char) ('A' + (i - 1) % 26));
        return s.toString();
    }

    private static String xml(String s) {
        return Objects.toString(s, "").replaceAll("<html>|</html>|<br ?/?>", " ").replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\uFFFE\\uFFFF]", "")
                .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static void them(ZipOutputStream zip, String ten, String noiDung) throws IOException {
        zip.putNextEntry(new ZipEntry(ten));
        ((OutputStream) zip).write(("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" + noiDung).getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
