package vn.clinicmanagement.desktop.modules.print.examination;

import vn.clinicmanagement.application.reports.DocBenhAnDienTuHandler.RecordData;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Bố cục A4 của Bệnh án ngoại trú cho bản xem theo lượt đã lưu. */
public final class BenhAnNgoaiTruTrangIn {
    private static final int PAGE_WIDTH = 750;
    private static final int PAGE_HEIGHT = 1061;
    private static final int MARGIN = 35;
    private static final int BODY_TOP = 121;
    private static final int BODY_BOTTOM = PAGE_HEIGHT - 52;
    private static final Font BODY = UngDungPhongChu.printFont(Font.PLAIN, 13);
    private static final Font SECTION = UngDungPhongChu.printFont(Font.BOLD, 13);
    private static final Font TITLE = UngDungPhongChu.printFont(Font.BOLD, 19);
    private static final FontRenderContext METRICS = new FontRenderContext(null, true, true);

    private BenhAnNgoaiTruTrangIn() {}

    // Xử lý các trang
    public static List<JComponent> pages(RecordData record) {
        var d = record.document();
        List<Line> lines = new ArrayList<>();
        append(lines, "I. HÀNH CHÍNH", SECTION);
        append(lines, "Họ tên người bệnh: " + d.patientName(), BODY);
        append(lines, "Mã bệnh nhân: " + d.patientCode() + "    Năm sinh: " + d.birthYear()
                + "    Giới tính: " + d.gender(), BODY);
        field(lines, "Địa chỉ", d.address());
        field(lines, "Số thẻ BHYT", d.bhyt());
        append(lines, "II. LÝ DO ĐẾN KHÁM VÀ BỆNH SỬ", SECTION);
        field(lines, "Lý do đến khám", d.reason());
        field(lines, "Quá trình bệnh lý", d.illnessHistory());
        field(lines, "Tiền sử bản thân", d.personalHistory());
        field(lines, "Tiền sử gia đình", d.familyHistory());
        append(lines, "III. KHÁM BỆNH VÀ CHẨN ĐOÁN", SECTION);
        field(lines, "Khám lâm sàng", d.examination());
        field(lines, "Chẩn đoán", d.diagnosis());
        field(lines, "Tóm tắt bệnh án", d.summary());
        field(lines, "Hướng điều trị và lời dặn", d.treatmentPlan());

        List<List<Line>> content = new ArrayList<>();
        List<Line> page = new ArrayList<>();
        float y = BODY_TOP;
        for (Line line : lines) {
            if (y + line.height() > BODY_BOTTOM && !page.isEmpty()) {
                content.add(List.copyOf(page));
                page.clear();
                y = BODY_TOP;
            }
            page.add(line);
            y += line.height();
        }
        content.add(List.copyOf(page));

        List<JComponent> pages = new ArrayList<>();
        for (int i = 0; i < content.size(); i++) {
            pages.add(new Paper(record, content.get(i), i + 1, content.size()));
        }
        return List.copyOf(pages);
    }

    // Tạo ô nhập
    private static void field(List<Line> lines, String label, String value) {
        append(lines, label + ": " + (value == null || value.isBlank() ? "—" : value), BODY);
    }

    // Thêm
    private static void append(List<Line> lines, String text, Font font) {
        for (String paragraph : text.split("\\R", -1)) {
            String rendered = paragraph.isEmpty() ? " " : paragraph;
            var attributed = new AttributedString(rendered);
            attributed.addAttribute(TextAttribute.FONT, font);
            var measurer = new LineBreakMeasurer(attributed.getIterator(), METRICS);
            while (measurer.getPosition() < rendered.length()) {
                int start = measurer.getPosition();
                TextLayout layout = measurer.nextLayout(PAGE_WIDTH - 2 * MARGIN);
                lines.add(new Line(layout, rendered.substring(start, measurer.getPosition())));
            }
        }
    }

    private record Line(TextLayout layout, String text) {
        // Xử lý chiều cao
        float height() { return layout.getAscent() + layout.getDescent() + layout.getLeading() + 5; }
    }

    private static final class Paper extends JPanel {
        private final RecordData record;
        private final List<Line> lines;
        private final String footer;

        private Paper(RecordData record, List<Line> lines, int page, int count) {
            this.record = record;
            this.lines = lines;
            this.footer = "Trang " + page + "/" + count;
            var size = new Dimension(PAGE_WIDTH, PAGE_HEIGHT);
            setPreferredSize(size);
            setMinimumSize(size);
            setMaximumSize(size);
            setSize(size);
            setBackground(Color.WHITE);
            getAccessibleContext().setAccessibleName(record.document().recordNumber() + " " + footer + " "
                    + String.join("\n", lines.stream().map(Line::text).toList()));
        }

        // Vẽ giao diện thành phần
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setColor(Color.BLACK);
                g.setFont(SECTION);
                g.drawString(record.facilityName().toUpperCase(Locale.ROOT), MARGIN, 32);
                String title = record.outpatient() ? "BỆNH ÁN NGOẠI TRÚ" : "HỒ SƠ KHÁM BỆNH";
                g.setFont(TITLE);
                g.drawString(title, (PAGE_WIDTH - g.getFontMetrics().stringWidth(title)) / 2, 68);
                g.setFont(BODY);
                String number = "Số hồ sơ: " + record.document().recordNumber();
                g.drawString(number, (PAGE_WIDTH - g.getFontMetrics().stringWidth(number)) / 2, 91);
                g.drawLine(MARGIN, 104, PAGE_WIDTH - MARGIN, 104);
                float y = BODY_TOP;
                for (Line line : lines) {
                    line.layout().draw(g, MARGIN, y + line.layout().getAscent());
                    y += line.height();
                }
                g.drawString(footer, PAGE_WIDTH - MARGIN - g.getFontMetrics().stringWidth(footer), PAGE_HEIGHT - 27);
            } finally {
                g.dispose();
            }
        }
    }
}
