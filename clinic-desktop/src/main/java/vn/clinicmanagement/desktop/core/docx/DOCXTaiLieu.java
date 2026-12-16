package vn.clinicmanagement.desktop.core.docx;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Bộ tạo tài liệu Word DOCX thuần Java (Zero-dependency WordprocessingML Generator).
 * Tuân thủ tiêu chuẩn ISO/IEC 29500 (OpenXML), mở tốt trên Microsoft Word, LibreOffice, WPS, Google Docs.
 */
public class DOCXTaiLieu {

    private final StringBuilder bodyXml = new StringBuilder();
    private String defaultFont = "Times New Roman";
    // Preview sheets in the desktop application reserve about 10 mm around A4.
    private int pageWidthTwips = 11906;
    private int pageHeightTwips = 16838;
    private boolean pageLandscape;
    private int marginTopTwips = 567;
    private int marginRightTwips = 567;
    private int marginBottomTwips = 567;
    private int marginLeftTwips = 567;

    public DOCXTaiLieu() {}

    public DOCXTaiLieu(String defaultFont) {
        if (defaultFont != null && !defaultFont.isBlank()) {
            this.defaultFont = defaultFont;
        }
    }

    /** Sets the physical page size used by Word, in millimetres. */
    public DOCXTaiLieu setPageSizeMm(double widthMm, double heightMm) {
        if (widthMm <= 0 || heightMm <= 0) {
            throw new IllegalArgumentException("Page dimensions must be positive");
        }
        pageWidthTwips = mmToTwips(widthMm);
        pageHeightTwips = mmToTwips(heightMm);
        pageLandscape = widthMm > heightMm;
        return this;
    }

    /** Sets page margins in millimetres, in top/right/bottom/left order. */
    public DOCXTaiLieu setPageMarginsMm(double topMm, double rightMm, double bottomMm, double leftMm) {
        if (topMm < 0 || rightMm < 0 || bottomMm < 0 || leftMm < 0) {
            throw new IllegalArgumentException("Page margins cannot be negative");
        }
        marginTopTwips = mmToTwips(topMm);
        marginRightTwips = mmToTwips(rightMm);
        marginBottomTwips = mmToTwips(bottomMm);
        marginLeftTwips = mmToTwips(leftMm);
        return this;
    }

    private static int mmToTwips(double millimetres) {
        return (int) Math.round(millimetres * 1440.0 / 25.4);
    }

    /**
     * Thêm tiêu đề lớn ở giữa trang (Title)
     */
    public DOCXTaiLieu addTitle(String text) {
        return addParagraph(text, true, false, "center", 32, 240, 120); // Cỡ chữ 16 pt, khoảng cách trước/sau.
    }

    /**
     * Thêm tiêu đề mục cấp 1 (Heading 1)
     */
    public DOCXTaiLieu addHeading1(String text) {
        return addParagraph(text, true, false, "left", 26, 180, 80); // 13pt bold
    }

    /**
     * Thêm đoạn văn bản chuẩn (13pt Times New Roman)
     */
    public DOCXTaiLieu addParagraph(String text) {
        return addParagraph(text, false, false, "left", 26, 0, 80);
    }

    /**
     * Thêm đoạn văn bản căn lề và định dạng tùy chỉnh
     */
    public DOCXTaiLieu addParagraph(String text, boolean bold, boolean italic, String align, int sizeHalfPt) {
        return addParagraph(text, bold, italic, align, sizeHalfPt, 0, 60);
    }

    /**
     * Thêm đoạn văn bản đầy đủ tham số
     */
    public DOCXTaiLieu addParagraph(String text, boolean bold, boolean italic, String align, int sizeHalfPt, int spaceBefore, int spaceAfter) {
        bodyXml.append("<w:p>");
        bodyXml.append("<w:pPr>");
        if (align != null && !align.isBlank()) {
            bodyXml.append("<w:jc w:val=\"").append(escapeXml(align)).append("\"/>");
        }
        if (spaceBefore > 0 || spaceAfter > 0) {
            bodyXml.append("<w:spacing w:before=\"").append(spaceBefore).append("\" w:after=\"").append(spaceAfter).append("\"/>");
        }
        bodyXml.append("</w:pPr>");

        bodyXml.append("<w:r>");
        bodyXml.append("<w:rPr>");
        bodyXml.append("<w:rFonts w:ascii=\"").append(escapeXml(defaultFont)).append("\" w:hAnsi=\"").append(escapeXml(defaultFont)).append("\" w:cs=\"").append(escapeXml(defaultFont)).append("\"/>");
        if (bold) bodyXml.append("<w:b/>");
        if (italic) bodyXml.append("<w:i/>");
        if (sizeHalfPt > 0) bodyXml.append("<w:sz w:val=\"").append(sizeHalfPt).append("\"/>");
        bodyXml.append("</w:rPr>");
        bodyXml.append("<w:t xml:space=\"preserve\">").append(escapeXml(text)).append("</w:t>");
        bodyXml.append("</w:r>");
        bodyXml.append("</w:p>");
        return this;
    }

    /**
     * Thêm một dòng Thông tin theo dạng: [Nhãn đậm]: [Giá trị thường]
     */
    public DOCXTaiLieu addKeyValueParagraph(String label, String value) {
        bodyXml.append("<w:p>");
        bodyXml.append("<w:pPr><w:spacing w:after=\"60\"/></w:pPr>");
        
        // Label Run (Bold)
        bodyXml.append("<w:r><w:rPr>");
        bodyXml.append("<w:rFonts w:ascii=\"").append(escapeXml(defaultFont)).append("\" w:hAnsi=\"").append(escapeXml(defaultFont)).append("\" w:cs=\"").append(escapeXml(defaultFont)).append("\"/>");
        bodyXml.append("<w:b/><w:sz w:val=\"26\"/>");
        bodyXml.append("</w:rPr><w:t xml:space=\"preserve\">").append(escapeXml(label)).append(": </w:t></w:r>");

        // Run giá trị (bình thường).
        bodyXml.append("<w:r><w:rPr>");
        bodyXml.append("<w:rFonts w:ascii=\"").append(escapeXml(defaultFont)).append("\" w:hAnsi=\"").append(escapeXml(defaultFont)).append("\" w:cs=\"").append(escapeXml(defaultFont)).append("\"/>");
        bodyXml.append("<w:sz w:val=\"26\"/>");
        bodyXml.append("</w:rPr><w:t xml:space=\"preserve\">").append(escapeXml(value != null ? value : "")).append("</w:t></w:r>");

        bodyXml.append("</w:p>");
        return this;
    }

    /**
     * Thêm bảng dữ liệu biểu mẫu
     */
    public DOCXTaiLieu addTable(DOCXBang table) {
        if (table == null || table.getRows().isEmpty()) return this;

        bodyXml.append("<w:tbl>");
        // Table properties
        bodyXml.append("<w:tblPr>");
        bodyXml.append("<w:tblW w:w=\"5000\" w:type=\"pct\"/>");
        appendTableBorders(table.isShowBorders());
        bodyXml.append("</w:tblPr>");

        List<List<String>> rows = table.getRows();
        List<Integer> colWidths = table.getColumnWidthsPercent();
        List<String> colAligns = table.getColumnAlignments();
        int numCols = rows.get(0).size();

        for (int r = 0; r < rows.size(); r++) {
            boolean isHeader = (r == 0 && table.isHasHeader());
            List<String> rowData = rows.get(r);

            bodyXml.append("<w:tr>");
            for (int c = 0; c < rowData.size(); c++) {
                int pct = (colWidths.size() > c) ? (colWidths.get(c) * 50) : (5000 / Math.max(1, numCols));
                String cellText = rowData.get(c);
                String cellAlign = isHeader ? "center" : (colAligns.size() > c ? colAligns.get(c) : "left");

                bodyXml.append("<w:tc>");
                bodyXml.append("<w:tcPr>");
                bodyXml.append("<w:tcW w:w=\"").append(pct).append("\" w:type=\"pct\"/>");
                if (isHeader) {
                    bodyXml.append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"F2F4F7\"/>");
                }
                bodyXml.append("</w:tcPr>");

                // Đoạn văn bên trong ô.
                bodyXml.append("<w:p>");
                bodyXml.append("<w:pPr>");
                if (cellAlign != null && !cellAlign.isBlank() && !"left".equals(cellAlign)) {
                    bodyXml.append("<w:jc w:val=\"").append(escapeXml(cellAlign)).append("\"/>");
                }
                bodyXml.append("<w:spacing w:after=\"40\" w:before=\"40\"/>");
                bodyXml.append("</w:pPr>");
                bodyXml.append("<w:r><w:rPr>");
                bodyXml.append("<w:rFonts w:ascii=\"").append(escapeXml(defaultFont)).append("\" w:hAnsi=\"").append(escapeXml(defaultFont)).append("\" w:cs=\"").append(escapeXml(defaultFont)).append("\"/>");
                if (isHeader) {
                    bodyXml.append("<w:b/>");
                }
                bodyXml.append("<w:sz w:val=\"24\"/>"); // 12pt
                bodyXml.append("</w:rPr><w:t xml:space=\"preserve\">").append(escapeXml(cellText)).append("</w:t></w:r>");
                bodyXml.append("</w:p>");

                bodyXml.append("</w:tc>");
            }
            bodyXml.append("</w:tr>");
        }

        bodyXml.append("</w:tbl>");
        return this;
    }

    private void appendTableBorders(boolean showBorders) {
        bodyXml.append("<w:tblBorders>");
        if (showBorders) {
            bodyXml.append("<w:top w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"CCCCCC\"/>");
            bodyXml.append("<w:left w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"CCCCCC\"/>");
            bodyXml.append("<w:bottom w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"CCCCCC\"/>");
            bodyXml.append("<w:right w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"CCCCCC\"/>");
            bodyXml.append("<w:insideH w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"EEEEEE\"/>");
            bodyXml.append("<w:insideV w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"EEEEEE\"/>");
        } else {
            bodyXml.append("<w:top w:val=\"nil\"/><w:left w:val=\"nil\"/><w:bottom w:val=\"nil\"/>");
            bodyXml.append("<w:right w:val=\"nil\"/><w:insideH w:val=\"nil\"/><w:insideV w:val=\"nil\"/>");
        }
        bodyXml.append("</w:tblBorders>");
    }

    /** Adds a prescription medicine as a bold line and an indented italic instruction line. */
    public DOCXTaiLieu addPrescriptionMedicineItem(int number, String name, String quantity, String unit, String instructions) {
        bodyXml.append("<w:p><w:pPr><w:tabs>")
                .append("<w:tab w:val=\"right\" w:pos=\"9700\"/><w:tab w:val=\"right\" w:pos=\"10950\"/>")
                .append("</w:tabs><w:spacing w:before=\"80\" w:after=\"0\"/></w:pPr>");
        appendRun(String.format("%d.    %s", number, nullToEmpty(name)), true, false, 26);
        appendTabRun();
        appendRun(nullToEmpty(quantity), true, false, 26);
        appendTabRun();
        appendRun(nullToEmpty(unit), true, false, 26);
        bodyXml.append("</w:p>");

        bodyXml.append("<w:p><w:pPr><w:ind w:left=\"640\"/><w:spacing w:before=\"0\" w:after=\"180\"/></w:pPr>");
        appendRun(nullToEmpty(instructions), false, true, 24);
        bodyXml.append("</w:p>");
        return this;
    }

    private void appendTabRun() {
        bodyXml.append("<w:r><w:rPr><w:rFonts w:ascii=\"").append(escapeXml(defaultFont))
                .append("\" w:hAnsi=\"").append(escapeXml(defaultFont)).append("\" w:cs=\"")
                .append(escapeXml(defaultFont)).append("\"/></w:rPr><w:tab/></w:r>");
    }

    private void appendRun(String text, boolean bold, boolean italic, int sizeHalfPt) {
        bodyXml.append("<w:r><w:rPr><w:rFonts w:ascii=\"").append(escapeXml(defaultFont))
                .append("\" w:hAnsi=\"").append(escapeXml(defaultFont)).append("\" w:cs=\"")
                .append(escapeXml(defaultFont)).append("\"/>");
        if (bold) bodyXml.append("<w:b/>");
        if (italic) bodyXml.append("<w:i/>");
        if (sizeHalfPt > 0) bodyXml.append("<w:sz w:val=\"").append(sizeHalfPt).append("\"/>");
        bodyXml.append("</w:rPr><w:t xml:space=\"preserve\">").append(escapeXml(text)).append("</w:t></w:r>");
    }

    private static String nullToEmpty(String text) {
        return text == null ? "" : text;
    }

    /**
     * Thêm khối tiêu đề hành chính 2 cột không viền (trái: đơn vị, phải: quốc hiệu hoặc mã phiếu).
     */
    public DOCXTaiLieu addTwoColumnHeader(String leftTop, String leftSub, String rightTop, String rightSub) {
        bodyXml.append("<w:tbl>");
        bodyXml.append("<w:tblPr><w:tblW w:w=\"5000\" w:type=\"pct\"/>");
        bodyXml.append("<w:tblBorders>");
        bodyXml.append("<w:top w:val=\"none\"/><w:left w:val=\"none\"/><w:bottom w:val=\"none\"/>");
        bodyXml.append("<w:right w:val=\"none\"/><w:insideH w:val=\"none\"/><w:insideV w:val=\"none\"/>");
        bodyXml.append("</w:tblBorders></w:tblPr>");
        bodyXml.append("<w:tr>");
        appendBorderlessHeaderCell(leftTop, leftSub, "left");
        appendBorderlessHeaderCell(rightTop, rightSub, "right");
        bodyXml.append("</w:tr></w:tbl>");
        return this;
    }

    // Thêm borderless phần đầu ô
    private void appendBorderlessHeaderCell(String topLine, String subLine, String align) {
        bodyXml.append("<w:tc><w:tcPr><w:tcW w:w=\"2500\" w:type=\"pct\"/></w:tcPr>");
        appendCellParagraph(topLine != null ? topLine : "", true, false, align, 22);
        if (subLine != null && !subLine.isBlank()) {
            appendCellParagraph(subLine, false, true, align, 20);
        }
        bodyXml.append("</w:tc>");
    }

    /**
     * Thêm khối chữ ký nhiều cột không viền ở cuối phiếu in.
     * Mỗi cặp phần tử trong columns là {chức danh, ghi chú ký tên}.
     */
    public DOCXTaiLieu addSignatureRow(String[]... columns) {
        if (columns == null || columns.length == 0) return this;
        int colPct = 5000 / columns.length;
        bodyXml.append("<w:tbl>");
        bodyXml.append("<w:tblPr><w:tblW w:w=\"5000\" w:type=\"pct\"/>");
        bodyXml.append("<w:tblBorders>");
        bodyXml.append("<w:top w:val=\"none\"/><w:left w:val=\"none\"/><w:bottom w:val=\"none\"/>");
        bodyXml.append("<w:right w:val=\"none\"/><w:insideH w:val=\"none\"/><w:insideV w:val=\"none\"/>");
        bodyXml.append("</w:tblBorders></w:tblPr>");
        bodyXml.append("<w:tr>");
        for (String[] col : columns) {
            String title = (col != null && col.length > 0 && col[0] != null) ? col[0] : "";
            String sub = (col != null && col.length > 1 && col[1] != null) ? col[1] : "";
            String signer = (col != null && col.length > 2 && col[2] != null) ? col[2] : "";
            bodyXml.append("<w:tc><w:tcPr><w:tcW w:w=\"").append(colPct).append("\" w:type=\"pct\"/></w:tcPr>");
            appendCellParagraph(title, true, false, "center", 22);
            if (!sub.isBlank()) {
                appendCellParagraph(sub, false, true, "center", 20);
            }
            appendCellParagraph("", false, false, "center", 20);
            appendCellParagraph("", false, false, "center", 20);
            if (!signer.isBlank()) {
                appendCellParagraph(signer, true, false, "center", 22);
            }
            bodyXml.append("</w:tc>");
        }
        bodyXml.append("</w:tr></w:tbl>");
        return this;
    }

    // Thêm ô paragraph
    private void appendCellParagraph(String text, boolean bold, boolean italic, String align, int sizeHalfPt) {
        bodyXml.append("<w:p><w:pPr>");
        if (align != null && !align.isBlank()) {
            bodyXml.append("<w:jc w:val=\"").append(escapeXml(align)).append("\"/>");
        }
        bodyXml.append("<w:spacing w:before=\"20\" w:after=\"20\"/>");
        bodyXml.append("</w:pPr><w:r><w:rPr>");
        bodyXml.append("<w:rFonts w:ascii=\"").append(escapeXml(defaultFont)).append("\" w:hAnsi=\"").append(escapeXml(defaultFont)).append("\" w:cs=\"").append(escapeXml(defaultFont)).append("\"/>");
        if (bold) bodyXml.append("<w:b/>");
        if (italic) bodyXml.append("<w:i/>");
        if (sizeHalfPt > 0) bodyXml.append("<w:sz w:val=\"").append(sizeHalfPt).append("\"/>");
        bodyXml.append("</w:rPr><w:t xml:space=\"preserve\">").append(escapeXml(text)).append("</w:t></w:r></w:p>");
    }

    /**
     * Thêm đường phân cách trang
     */
    public DOCXTaiLieu addPageBreak() {
        bodyXml.append("<w:p><w:r><w:br w:type=\"page\"/></w:r></w:p>");
        return this;
    }

    /**
     * Xuất toàn bộ file ra mảng byte (OpenXML ZIP container)
     */
    public byte[] toByteArray() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos, StandardCharsets.UTF_8)) {
            // 1. [Content_Types].xml
            writeZipEntry(zos, "[Content_Types].xml", getContentTypesXml());

            // 2. _rels/.rels
            writeZipEntry(zos, "_rels/.rels", getRelsXml());

            // 3. word/_rels/document.xml.rels
            writeZipEntry(zos, "word/_rels/document.xml.rels", getDocumentRelsXml());

            // 4. word/styles.xml
            writeZipEntry(zos, "word/styles.xml", getStylesXml());

            // 5. word/document.xml
            writeZipEntry(zos, "word/document.xml", getDocumentXml());
        }
        return baos.toByteArray();
    }

    /**
     * Lưu tài liệu ra File vật lý
     */
    public void saveToFile(File file) throws IOException {
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(toByteArray());
        }
    }

    // Ghi zip entry
    private void writeZipEntry(ZipOutputStream zos, String entryName, String content) throws IOException {
        ZipEntry entry = new ZipEntry(entryName);
        zos.putNextEntry(entry);
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        zos.write(bytes);
        zos.closeEntry();
    }

    // Lấy document dữ liệu XML
    private String getDocumentXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">\n"
                + "  <w:body>\n"
                + bodyXml
                + "    <w:sectPr>\n"
                + "      <w:pgSz w:w=\"" + pageWidthTwips + "\" w:h=\"" + pageHeightTwips + "\""
                + (pageLandscape ? " w:orient=\"landscape\"" : "") + "/>\n"
                + "      <w:pgMar w:top=\"" + marginTopTwips + "\" w:right=\"" + marginRightTwips
                + "\" w:bottom=\"" + marginBottomTwips + "\" w:left=\"" + marginLeftTwips + "\"/>\n"
                + "    </w:sectPr>\n"
                + "  </w:body>\n"
                + "</w:document>";
    }

    // Lấy nội dung types dữ liệu XML
    private String getContentTypesXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">\n"
                + "  <Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>\n"
                + "  <Default Extension=\"xml\" ContentType=\"application/xml\"/>\n"
                + "  <Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>\n"
                + "  <Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/>\n"
                + "</Types>";
    }

    // Lấy rels dữ liệu XML
    private String getRelsXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">\n"
                + "  <Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/>\n"
                + "</Relationships>";
    }

    // Lấy document rels dữ liệu XML
    private String getDocumentRelsXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">\n"
                + "  <Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>\n"
                + "</Relationships>";
    }

    // Lấy styles dữ liệu XML
    private String getStylesXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<w:styles xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">\n"
                + "  <w:docDefaults>\n"
                + "    <w:rPrDefault>\n"
                + "      <w:rPr>\n"
                + "        <w:rFonts w:ascii=\"" + escapeXml(defaultFont) + "\" w:hAnsi=\"" + escapeXml(defaultFont) + "\" w:cs=\"" + escapeXml(defaultFont) + "\"/>\n"
                + "        <w:sz w:val=\"26\"/>\n"
                + "      </w:rPr>\n"
                + "    </w:rPrDefault>\n"
                + "  </w:docDefaults>\n"
                + "</w:styles>";
    }

    // Xử lý ký tự dữ liệu XML
    private String escapeXml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
