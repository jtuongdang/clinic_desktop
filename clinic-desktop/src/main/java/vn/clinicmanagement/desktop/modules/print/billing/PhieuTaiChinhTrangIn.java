package vn.clinicmanagement.desktop.modules.print.billing;

import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.Loai;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.PhieuTaiChinhIn;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.print.reception.SoTienBangChu;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.text.AttributedString;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Một bố cục dùng chung cho bản xem trước và dữ liệu gửi máy in. */
public final class PhieuTaiChinhTrangIn implements Printable {
    private static final int PAPER_WIDTH = 420;
    private static final int PAPER_HEIGHT = 595;
    private static final int MARGIN = 27;
    private static final int WIDTH = PAPER_WIDTH - 2 * MARGIN;
    private static final Color TABLE_HEADER = new Color(216, 216, 216);
    private static final Font BODY = UngDungPhongChu.printFont(Font.PLAIN, 12);
    private static final Font LABEL = BODY.deriveFont(Font.BOLD);
    private static final Font TITLE = LABEL.deriveFont(18f);
    private static final Font DATE_FONT = BODY.deriveFont(Font.ITALIC, 11f);
    private static final Locale VIETNAMESE = Locale.forLanguageTag("vi-VN");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern(
            "HH:mm:ss, 'ngày' dd 'tháng' MM 'năm' uuuu", VIETNAMESE);

    record Field(String label, String value) {}
    private final String title;
    private final String code;
    private final String date;
    private final String facility;
    private final String department;
    private final List<Field> fields;
    private final Field note;
    private final Field amount;
    private final String amountInWords;
    private final String payerRole;
    private final String staffRole;
    private final String staff;

    public PhieuTaiChinhTrangIn(PhieuTaiChinhIn data) {
        var slip = data.phieu();
        boolean receipt = slip.type() == Loai.PHIEU_THU;
        if (!receipt && slip.type() != Loai.PHIEU_HOAN_TRA) {
            throw new IllegalArgumentException("Loại phiếu tài chính không hợp lệ.");
        }
        title = receipt ? "PHIẾU THU TIỀN" : "PHIẾU HOÀN TIỀN";
        code = "Mã phiếu: " + slip.code();
        date = slip.date().format(DATE);
        facility = display(data.tenCoSo()).toUpperCase(VIETNAMESE);
        department = display(slip.department());
        staffRole = receipt ? "Người thu tiền" : "Người hoàn tiền";
        payerRole = receipt ? "Người nộp tiền" : "Người nhận tiền";
        staff = display(slip.author());
        note = new Field(receipt ? "Ghi chú" : "Lý do hoàn",
                display(slip.details().get(receipt ? "Ghi chú" : "Lý do")));
        fields = List.of(
                new Field("Họ và tên", display(slip.patientName())),
                new Field("Mã người bệnh", display(slip.patientCode())),
                new Field("Số hóa đơn", display(slip.details().get("Số hóa đơn"))),
                new Field("Mã lượt khám", Integer.toString(slip.visitId())),
                new Field("Hình thức", method(slip.status())),
                new Field(staffRole, staff));
        NumberFormat money = NumberFormat.getNumberInstance(VIETNAMESE);
        money.setMinimumFractionDigits(2);
        money.setMaximumFractionDigits(2);
        amount = new Field(receipt ? "Số tiền thu" : "Số tiền hoàn", money.format(slip.paid()) + " ₫");
        amountInWords = SoTienBangChu.read(slip.paid());
    }

    // Xử lý tiêu đề
    String title() { return title; }
    // Xử lý mã
    String code() { return code; }
    // Xử lý ngày
    String date() { return date; }
    // Xử lý các ô nhập
    List<Field> fields() { return fields; }
    // Xử lý ghi chú
    Field note() { return note; }
    // Xử lý số tiền
    Field amount() { return amount; }
    // Xử lý số tiền trong words
    String amountInWords() { return amountInWords; }

    // Xử lý trang format
    static PageFormat pageFormat() {
        Paper paper = new Paper();
        paper.setSize(PAPER_WIDTH, PAPER_HEIGHT);
        paper.setImageableArea(MARGIN, MARGIN, WIDTH, PAPER_HEIGHT - 2 * MARGIN);
        PageFormat format = new PageFormat();
        format.setPaper(paper);
        return format;
    }

    // Vẽ nội dung trang khi thực hiện in
    @Override
    public int print(Graphics graphics, PageFormat format, int pageIndex) {
        if (pageIndex != 0 || format.getImageableWidth() <= 0 || format.getImageableHeight() <= 0) {
            return NO_SUCH_PAGE;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            double height = layout(g, false);
            double scale = Math.min(1, Math.min(format.getImageableWidth() / WIDTH, format.getImageableHeight() / height));
            g.translate(format.getImageableX() + (format.getImageableWidth() - WIDTH * scale) / 2,
                    format.getImageableY());
            g.scale(scale, scale);
            layout(g, true);
        } finally {
            g.dispose();
        }
        return PAGE_EXISTS;
    }

    // Xem trước
    BufferedImage preview(double scale) {
        var image = new BufferedImage((int) Math.ceil(PAPER_WIDTH * scale),
                (int) Math.ceil(PAPER_HEIGHT * scale), BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
            graphics.scale(scale, scale);
            print(graphics, pageFormat(), 0);
        } finally {
            graphics.dispose();
        }
        return image;
    }

    // Sắp xếp bố cục
    private float layout(Graphics2D g, boolean paint) {
        int codeWidth = 128;
        float header = text(g, facility, LABEL, 0, 6, WIDTH - codeWidth - 10, Align.LEFT, paint);
        header = text(g, department, BODY, 0, header, WIDTH - codeWidth - 10, Align.LEFT, paint);
        float codeBottom = text(g, code, LABEL, WIDTH - codeWidth, 6, codeWidth, Align.RIGHT, paint);
        float y = text(g, title, TITLE, 0, Math.max(header, codeBottom) + 10, WIDTH, Align.CENTER, paint) + 13;

        for (int index = 0; index < fields.size(); index++) {
            Field field = fields.get(index);
            float labelBottom = text(g, field.label() + ":", BODY, 0, y, 96, Align.LEFT, paint);
            Font valueFont = index == 0 ? LABEL : BODY;
            float valueBottom = text(g, field.value(), valueFont, 100, y, WIDTH - 100, Align.LEFT, paint);
            y = Math.max(labelBottom, valueBottom) + 3;
        }

        y = drawAmountTable(g, y + 7, paint);
        y = text(g, "Bằng chữ: " + amountInWords, BODY, 0, y + 9, WIDTH, Align.LEFT, paint) + 15;

        int column = WIDTH / 2;
        float dateBottom = text(g, date, DATE_FONT, column - 30, y, column + 30, Align.CENTER, paint);
        float left = text(g, payerRole, LABEL, 0, dateBottom + 1, column, Align.CENTER, paint);
        float right = text(g, staffRole, LABEL, column, dateBottom + 1, column, Align.CENTER, paint);
        y = Math.max(left, right);
        text(g, "(Ký, ghi rõ họ tên)", DATE_FONT, 0, y, column, Align.CENTER, paint);
        y = text(g, "(Ký, ghi rõ họ tên)", DATE_FONT, column, y, column, Align.CENTER, paint) + 33;
        return text(g, staff, BODY, column, y, column, Align.CENTER, paint) + 2;
    }

    // Vẽ số tiền bảng
    private float drawAmountTable(Graphics2D g, float top, boolean paint) {
        int divider = 244;
        float headerBottom = top + 25;
        if (paint) {
            g.setColor(TABLE_HEADER);
            g.fill(new Rectangle2D.Float(0, top, WIDTH, headerBottom - top));
        }
        text(g, "Nội dung", LABEL, 0, top + 4, divider, Align.CENTER, paint);
        text(g, amount.label(), LABEL, divider, top + 4, WIDTH - divider, Align.CENTER, paint);
        float noteBottom = text(g, note.label() + ": " + note.value(), BODY, 7, headerBottom + 5,
                divider - 14, Align.LEFT, paint);
        int amountWidth = WIDTH - divider - 14;
        double advance = LABEL.getStringBounds(amount.value(), g.getFontRenderContext()).getWidth();
        Font amountFont = LABEL.deriveFont((float) (LABEL.getSize2D() * Math.min(1, (amountWidth - 1) / advance)));
        float amountBottom = text(g, amount.value(), amountFont, divider + 7, headerBottom + 5,
                amountWidth, Align.RIGHT, paint);
        float bottom = Math.max(noteBottom, amountBottom) + 5;
        if (paint) {
            g.setColor(Color.BLACK);
            g.draw(new Rectangle2D.Float(0, top, WIDTH, bottom - top));
            g.draw(new Line2D.Float(0, headerBottom, WIDTH, headerBottom));
            g.draw(new Line2D.Float(divider, top, divider, bottom));
        }
        return bottom;
    }

    private enum Align { LEFT, CENTER, RIGHT }

    // Xử lý chuỗi hiển thị
    private static float text(Graphics2D g, String text, Font font, int x, float y, int width,
                              Align align, boolean paint) {
        g.setColor(Color.BLACK);
        for (String paragraph : text.split("\\R", -1)) {
            if (paragraph.isBlank()) {
                y += font.getSize2D();
                continue;
            }
            var attributed = new AttributedString(paragraph);
            attributed.addAttribute(TextAttribute.FONT, font);
            var lines = new LineBreakMeasurer(attributed.getIterator(), g.getFontRenderContext());
            while (lines.getPosition() < paragraph.length()) {
                var line = lines.nextLayout(width);
                y += line.getAscent();
                if (paint) {
                    float offset = switch (align) {
                        case LEFT -> 0;
                        case CENTER -> (width - line.getAdvance()) / 2;
                        case RIGHT -> width - line.getAdvance();
                    };
                    line.draw(g, x + offset, y);
                }
                y += line.getDescent() + line.getLeading() + 2;
            }
        }
        return y;
    }

    // Xử lý method
    private static String method(String code) {
        if (code == null || code.isBlank()) return "—";
        try {
            return PhuongThucThanhToan.valueOf(code).getDescription();
        } catch (IllegalArgumentException ex) {
            return code;
        }
    }

    // Hiển thị
    private static String display(String value) {
        return value == null || value.isBlank() ? "—" : value.strip();
    }
}
