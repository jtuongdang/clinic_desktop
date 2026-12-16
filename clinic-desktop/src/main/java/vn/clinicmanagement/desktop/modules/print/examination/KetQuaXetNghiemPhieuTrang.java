package vn.clinicmanagement.desktop.modules.print.examination;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;

import javax.swing.*;
import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static vn.clinicmanagement.desktop.modules.print.examination.LamSangYeuCauPrintPreviewDesktop.safeStr;

/**
 * Trang in A4 cho Phiếu Kết Quả Xét Nghiệm — đồng bộ khung, phông chữ và mã vạch
 * với {@link LamSangPhieuTrang}, chừa khoảng trống ký tay trực tiếp sau khi in.
 */
public final class KetQuaXetNghiemPhieuTrang extends JPanel implements Printable {
    public static final int WIDTH = 858, HEIGHT = 1214, GAP = 18;
    private static final int X = 43, TABLE_WIDTH = 767, LINE = 24, MAX_BOTTOM = 980;
    private static final int[] COL = {275, 125, 82, 140, 145};
    private static final Font TEXT = UngDungPhongChu.CLS_TEXT,
            BOLD = UngDungPhongChu.CLS_BOLD,
            ITALIC = UngDungPhongChu.CLS_ITALIC;
    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);
    private static final Color ABNORMAL_COLOR = new Color(185, 25, 25);

    public record LabResultRow(
            String groupName,
            String indicatorName,
            String resultValue,
            String unit,
            String referenceRange,
            String evaluation,
            boolean abnormal) {}

    public record LabResultSlipData(
            String orderCode,
            String barcode,
            String patientCode,
            String patientName,
            String birthYear,
            String age,
            String gender,
            String bhytNumber,
            String subjectBadge,
            String address,
            String departmentName,
            String doctorName,
            String diagnosis,
            String medicalRecordCode,
            String invoiceCode,
            String orderedDateTime,
            String returnedDateTime,
            String performerName,
            String conclusion,
            List<LabResultRow> rows) {}

    private record Row(int kind, List<List<String>> cells, int height, boolean abnormal) {}
    private record Page(List<Row> rows) {}

    private final LabResultSlipData data;
    private final List<Page> pages = new ArrayList<>();
    private final List<String> patientLines = new ArrayList<>();
    private final int tableTop, patientTop;
    private double displayScale = 1;

    public KetQuaXetNghiemPhieuTrang(LabResultSlipData data) {
        this.data = data;
        setOpaque(false);
        setName("labResult.paper");
        if (data != null) {
            patientLines.addAll(wrap("- Địa chỉ: " + safeStr(data.address()), TEXT, TABLE_WIDTH));
            String subjectLine = "- Đối tượng: " + subject();
            if (!safeStr(data.bhytNumber()).isEmpty()) {
                subjectLine += "          Số thẻ BHYT: " + safeStr(data.bhytNumber());
            }
            patientLines.addAll(wrap(subjectLine, TEXT, TABLE_WIDTH));
            String deptLine = "- Nơi chỉ định: " + safeStr(data.departmentName());
            if (!safeStr(data.doctorName()).isEmpty()) {
                deptLine += "          Người chỉ định: " + safeStr(data.doctorName());
            }
            patientLines.addAll(wrap(deptLine, TEXT, TABLE_WIDTH));
            patientLines.addAll(wrap("- Chẩn đoán: " + safeStr(data.diagnosis()), TEXT, TABLE_WIDTH));
            String slipLine = "- Mã phiếu: " + safeStr(data.orderCode());
            if (!safeStr(data.orderedDateTime()).isEmpty()) {
                slipLine += "          Ngày chỉ định: " + safeStr(data.orderedDateTime());
            }
            patientLines.addAll(wrap(slipLine, TEXT, TABLE_WIDTH));
        }
        int firstLines = data == null ? 1 : Math.max(
                wrap("- Họ tên người bệnh: " + safeStr(data.patientName()), BOLD, 310).size(),
                Math.max(
                        wrap("NS: " + safeStr(data.birthYear()) + " (" + safeStr(data.age()) + " tuổi)", TEXT, 175).size(),
                        wrap("Giới tính: " + safeStr(data.gender()), TEXT, 205).size()));
        patientTop = 239 + Math.max(0, firstLines - 1) * LINE;
        tableTop = patientTop + patientLines.size() * LINE;
        paginate();
    }

    // Xử lý subject
    public String subject() {
        if (data == null) return "";
        String badge = safeStr(data.subjectBadge());
        if (badge.toUpperCase(Locale.ROOT).contains("BHYT") || badge.equalsIgnoreCase("Viện phí")) {
            return badge;
        }
        return safeStr(data.bhytNumber()).isEmpty() ? "Viện phí" : "BHYT";
    }

    // Xử lý trang số lượng
    public int pageCount() { return pages.size(); }

    // Gán display scale
    public void setDisplayScale(double value) {
        if (displayScale != value) {
            displayScale = value;
            revalidate();
        }
    }

    // Trả về kích thước hiển thị mặc định
    @Override
    public Dimension getPreferredSize() {
        return new Dimension(
                (int) Math.round(WIDTH * displayScale),
                (int) Math.round((HEIGHT * pages.size() + GAP * (pages.size() - 1)) * displayScale));
    }

    // Xử lý paginate
    private void paginate() {
        List<Row> rows = new ArrayList<>();
        if (data != null && data.rows() != null) {
            Map<String, List<LabResultRow>> grouped = new LinkedHashMap<>();
            for (LabResultRow item : data.rows()) {
                String grp = safeStr(item.groupName()).isEmpty() ? "XÉT NGHIỆM" : safeStr(item.groupName());
                grouped.computeIfAbsent(grp, k -> new ArrayList<>()).add(item);
            }
            int grpIdx = 0;
            for (var entry : grouped.entrySet()) {
                String title = roman(++grpIdx) + ". " + entry.getKey();
                rows.add(merged(0, title));
                int i = 0;
                for (LabResultRow item : entry.getValue()) {
                    String[] text = {
                            (++i) + ". " + safeStr(item.indicatorName()),
                            safeStr(item.resultValue()),
                            safeStr(item.unit()),
                            safeStr(item.referenceRange()),
                            safeStr(item.evaluation())
                    };
                    List<List<String>> cells = new ArrayList<>();
                    int lines = 1;
                    for (int c = 0; c < 5; c++) {
                        Font f = c == 1 ? BOLD : TEXT;
                        List<String> wrapped = wrap(text[c], f, COL[c] - 12);
                        cells.add(wrapped);
                        lines = Math.max(lines, wrapped.size());
                    }
                    for (int offset = 0; offset < lines; offset += 12) {
                        List<List<String>> fragment = new ArrayList<>();
                        int count = Math.min(12, lines - offset);
                        for (List<String> cell : cells) {
                            fragment.add(offset >= cell.size() ? List.of() : List.copyOf(cell.subList(offset, Math.min(cell.size(), offset + count))));
                        }
                        rows.add(new Row(2, fragment, count * LINE + 6, item.abnormal()));
                    }
                }
            }
        }

        List<Row> current = new ArrayList<>();
        int y = tableTop + 56;
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int required = row.height();
            if (row.kind() < 2) {
                for (int j = i + 1; j < rows.size(); j++) {
                    required += rows.get(j).height();
                    if (rows.get(j).kind() == 2) break;
                }
            }
            if (y + required > MAX_BOTTOM && !current.isEmpty()) {
                pages.add(new Page(List.copyOf(current)));
                current.clear();
                y = tableTop + 56;
            }
            current.add(row);
            y += row.height();
        }
        pages.add(new Page(List.copyOf(current)));
    }

    // Xử lý merged
    private static Row merged(int kind, String text) {
        List<String> lines = wrap(text, BOLD, TABLE_WIDTH - 14);
        return new Row(kind, List.of(lines), lines.size() * LINE + 6, false);
    }

    // Bọc giao diện
    static List<String> wrap(String text, Font font, int width) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : safeStr(text).split("\\R", -1)) {
            if (paragraph.isEmpty()) {
                lines.add("");
                continue;
            }
            AttributedString attributed = new AttributedString(paragraph);
            attributed.addAttribute(TextAttribute.FONT, font);
            LineBreakMeasurer breaker = new LineBreakMeasurer(attributed.getIterator(), FRC);
            int end = paragraph.length();
            while (breaker.getPosition() < end) {
                int start = breaker.getPosition();
                breaker.nextLayout(Math.max(1, width));
                lines.add(paragraph.substring(start, breaker.getPosition()).stripTrailing());
            }
        }
        return lines;
    }

    // Vẽ giao diện thành phần
    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.scale(displayScale, displayScale);
        for (int i = 0; i < pages.size(); i++) {
            Graphics2D page = (Graphics2D) g.create();
            page.translate(0, i * (HEIGHT + GAP));
            render(page, i, true);
            page.dispose();
        }
        g.dispose();
    }

    // Hiển thị
    private void render(Graphics2D g, int page, boolean preview) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, WIDTH, HEIGHT);
        g.setColor(Color.BLACK);

        if (data == null) {
            center(g, "Chưa chọn phiếu kết quả xét nghiệm", BOLD, 0, WIDTH, 220);
            return;
        }

        var facility = ThongTinCoSoIn.current();
        center(g, facility.upperFacilityName(), BOLD, 210, 340, 84);
        center(g, facility.address(), TEXT, 210, 340, 107);
        String barcodeValue = !safeStr(data.barcode()).isEmpty() ? safeStr(data.barcode()) : safeStr(data.patientCode());
        center(g, "PID: " + safeStr(data.patientCode()), TEXT, 625, 185, 40);
        ClsMaVach.draw(g, barcodeValue, 638, 51, 158, 33);
        String rightSub = !safeStr(data.medicalRecordCode()).isEmpty()
                ? "Số BA: " + safeStr(data.medicalRecordCode())
                : "Mã phiếu: " + safeStr(data.orderCode());
        center(g, rightSub, TEXT, 610, 210, 112);

        center(g, "PHIẾU KẾT QUẢ XÉT NGHIỆM", UngDungPhongChu.CLS_TITLE, 0, WIDTH, 172);

        List<String> name = wrap("- Họ tên người bệnh: " + safeStr(data.patientName()), BOLD, 310);
        drawLines(g, name, BOLD, X, 204);
        drawLines(g, wrap("NS: " + safeStr(data.birthYear()) + " (" + safeStr(data.age()) + " tuổi)", TEXT, 175), TEXT, 368, 204);
        drawLines(g, wrap("Giới tính: " + safeStr(data.gender()), TEXT, 205), TEXT, 547, 204);
        drawLines(g, patientLines, TEXT, X, patientTop);

        int y = tableTop;
        g.setStroke(new BasicStroke(1.3f));
        int x = X;
        String[] headings = {"Tên xét nghiệm / Chỉ số", "Kết quả", "Đơn vị", "Khoảng\ntham chiếu", "Đánh giá /\nGhi chú"};
        for (int c = 0; c < 5; c++) {
            g.drawRect(x, y, COL[c], 56);
            List<String> lines = List.of(headings[c].split("\n"));
            for (int line = 0; line < lines.size(); line++) {
                center(g, lines.get(line), BOLD, x, COL[c], y + (56 - lines.size() * LINE) / 2 + 20 + line * LINE);
            }
            x += COL[c];
        }
        y += 56;

        for (Row row : pages.get(page).rows()) {
            if (row.kind() < 2) {
                g.setColor(new Color(243, 246, 250));
                g.fillRect(X, y, TABLE_WIDTH, row.height());
                g.setColor(Color.BLACK);
                g.drawRect(X, y, TABLE_WIDTH, row.height());
                drawLines(g, row.cells().get(0), BOLD, X + 7, y + 3);
            } else {
                x = X;
                for (int c = 0; c < 5; c++) {
                    g.setColor(Color.BLACK);
                    g.drawRect(x, y, COL[c], row.height());
                    List<String> lines = row.cells().get(c);
                    if (c == 1) {
                        g.setColor(row.abnormal() ? ABNORMAL_COLOR : Color.BLACK);
                        for (int i = 0; i < lines.size(); i++) {
                            center(g, lines.get(i), BOLD, x, COL[c], y + (row.height() - lines.size() * LINE) / 2 + 20 + i * LINE);
                        }
                    } else if (c == 2 || c == 3) {
                        for (int i = 0; i < lines.size(); i++) {
                            center(g, lines.get(i), TEXT, x, COL[c], y + (row.height() - lines.size() * LINE) / 2 + 20 + i * LINE);
                        }
                    } else {
                        if (c == 4 && row.abnormal()) g.setColor(ABNORMAL_COLOR);
                        drawLines(g, lines, TEXT, x + 6, y + 3);
                    }
                    x += COL[c];
                }
                g.setColor(Color.BLACK);
            }
            y += row.height();
        }

        if (page == pages.size() - 1) {
            if (!safeStr(data.conclusion()).isEmpty()) {
                List<String> concLines = wrap("Kết luận: " + safeStr(data.conclusion()), BOLD, TABLE_WIDTH);
                drawLines(g, concLines, BOLD, X, y + 12);
                y += concLines.size() * LINE + 16;
            }
            String signTime = !safeStr(data.returnedDateTime()).isEmpty()
                    ? safeStr(data.returnedDateTime())
                    : safeStr(data.orderedDateTime());
            center(g, "NGƯỜI THỰC HIỆN", BOLD, X, 320, y + 72);
            center(g, "(Ký, ghi rõ họ tên)", ITALIC, X, 320, y + 96);
            if (!safeStr(data.performerName()).isEmpty()) {
                center(g, safeStr(data.performerName()), TEXT, X, 320, y + 172);
            }
            center(g, signTime, ITALIC, 444, 357, y + 44);
            center(g, "TRƯỞNG KHOA XÉT NGHIỆM", BOLD, 444, 357, y + 72);
            center(g, "(Ký, ghi rõ họ tên)", ITALIC, 444, 357, y + 96);
        }

        if (pages.size() > 1) {
            g.setColor(Color.BLACK);
            center(g, "Trang " + (page + 1) + " / " + pages.size(), TEXT, 0, WIDTH, HEIGHT - 24);
        }
    }

    // Vẽ các dòng
    private static void drawLines(Graphics2D g, List<String> lines, Font font, int x, int y) {
        g.setFont(font);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(lines.get(i), x, y + 20 + i * LINE);
        }
    }

    // Căn giữa
    private static void center(Graphics2D g, String text, Font font, int x, int width, int baseline) {
        g.setFont(font);
        g.drawString(text, x + (width - g.getFontMetrics().stringWidth(text)) / 2, baseline);
    }

    // Xử lý roman
    private static String roman(int n) {
        return n < 11 ? new String[]{"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"}[n] : String.valueOf(n);
    }

    // Xử lý trang format
    public PageFormat pageFormat() {
        Paper paper = new Paper();
        paper.setSize(595.28, 841.89);
        paper.setImageableArea(0, 0, 595.28, 841.89);
        PageFormat format = new PageFormat();
        format.setPaper(paper);
        return format;
    }

    // Vẽ nội dung trang khi thực hiện in
    @Override
    public int print(Graphics graphics, PageFormat format, int index) {
        if (index < 0 || index >= pages.size()) return NO_SUCH_PAGE;
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(format.getImageableX(), format.getImageableY());
        double fit = Math.min(format.getImageableWidth() / WIDTH, format.getImageableHeight() / HEIGHT);
        g.scale(fit, fit);
        render(g, index, false);
        g.dispose();
        return PAGE_EXISTS;
    }
}
