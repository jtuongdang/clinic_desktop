package vn.clinicmanagement.desktop.modules.print.examination;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;
import vn.clinicmanagement.desktop.modules.print.examination.PhieuKhamVaoVienPrintDesktop.AdmissionFormData;

import javax.swing.*;
import java.awt.*;
import java.awt.font.*;
import java.text.AttributedString;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Các trang A4 dùng chung cho xem trước, in và xuất PDF của phiếu vào viện. */
final class PhieuKhamVaoVienTrangIn {
    static final int PAGE_WIDTH = 750, PAGE_HEIGHT = 1061;
    private static final int MARGIN = 32, CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2;
    private static final Font BODY = UngDungPhongChu.printFont(Font.PLAIN, 13);
    private static final Font BOLD = UngDungPhongChu.printFont(Font.BOLD, 13);
    private static final Font TITLE = UngDungPhongChu.printFont(Font.BOLD, 18);
    private static final Font ITALIC = UngDungPhongChu.printFont(Font.ITALIC, 13);
    private static final FontRenderContext METRICS = new FontRenderContext(null, true, true);

    private record Text(TextLayout layout, String content, float x, float baseline) {}
    private record Block(List<Text> text, float height, Rectangle frame) {}
    private record Positioned(Block block, float y) {}

    private PhieuKhamVaoVienTrangIn() {}

    static List<JComponent> pages(AdmissionFormData d) {
        List<Block> blocks = new ArrayList<>();
        var facility = ThongTinCoSoIn.current();
        var left = wrap(safe(facility.upperGoverningBody()) + "\n" + safe(facility.upperFacilityName()), BOLD, 420);
        var right = wrap("Mã BN: " + safe(d.patientCode()) + "\nMS: 43BV-01\nSố vào viện: " + safe(d.visitId()), BODY, 245);
        addColumns(blocks, left, right, CONTENT_WIDTH - 245);
        addText(blocks, "PHIẾU KHÁM BỆNH VÀO VIỆN", TITLE, true);
        addText(blocks, "BUỒNG KHÁM BỆNH: " + safe(d.clinicRoom()), BOLD, true);
        space(blocks, 10);

        addText(blocks, "I. HÀNH CHÍNH", BOLD, false);
        field(blocks, "1. Họ và tên (rõ hoa): ", d.patientName(), BOLD);
        field(blocks, "2. Sinh ngày: ", birthDate(d.birthDateDigits()) + "     Tuổi: " + safe(d.ageText()), BODY);
        boolean male = "Nam".equalsIgnoreCase(d.gender());
        boolean female = "Nữ".equalsIgnoreCase(d.gender());
        pair(blocks, "3. Giới:  1. Nam [" + (male ? "X" : " ") + "]   2. Nữ [" + (female ? "X" : " ") + "]",
                "4. Nghề nghiệp: " + safe(d.occupation()));
        pair(blocks, "5. Dân tộc: " + safe(d.ethnicity()), "6. Ngoại kiều: " + safe(d.nationality()));
        field(blocks, "7. Địa chỉ: ", d.address(), BODY);
        field(blocks, "8. Nơi làm việc: ", d.workplace(), BODY);
        boolean insurance = safe(d.subjectType()).toUpperCase(Locale.ROOT).contains("BH");
        boolean free = safe(d.subjectType()).toUpperCase(Locale.ROOT).contains("MIỄN");
        boolean fee = !insurance && !free && (safe(d.subjectType()).toUpperCase(Locale.ROOT).contains("PHÍ")
                || safe(d.subjectType()).equalsIgnoreCase("THU_PHI"));
        addText(blocks, "9. Đối tượng:  1. BHYT [" + mark(insurance) + "]   2. Thu phí [" + mark(fee)
                + "]   3. Miễn [" + mark(free) + "]   4. Khác [" + mark(!insurance && !free && !fee) + "]", BODY, false);
        pair(blocks, "10. BHYT giá trị đến: " + safe(d.bhytExpiry()), "Số thẻ BHYT: " + safe(d.bhytNumber()));
        field(blocks, "11. Họ tên, địa chỉ người nhà khi cần báo tin: ", d.relativeInfo(), BODY);
        field(blocks, "12. Đến khám bệnh lúc ", d.arrivalTimeText(), BODY);
        field(blocks, "13. Chẩn đoán của nơi giới thiệu: ", d.referralDiagnosis(), BODY);
        space(blocks, 8);
        field(blocks, "II. LÝ DO VÀO VIỆN: ", d.admissionReason(), BOLD);
        space(blocks, 6);
        addText(blocks, "III. HỎI BỆNH", BOLD, false);
        field(blocks, "1. Quá trình bệnh lý: ", d.diseaseProgress(), BODY);
        addText(blocks, "2. Tiền sử bệnh:", BODY, false);
        field(blocks, "    • Bản thân: ", d.personalHistory(), BODY);
        field(blocks, "    • Gia đình: ", d.familyHistory(), BODY);
        space(blocks, 8);
        addText(blocks, "IV. KHÁM XÉT", BOLD, false);
        examination(blocks, d);
        space(blocks, 6);
        field(blocks, "3. Tóm tắt kết quả cận lâm sàng: ", d.clsSummary(), BODY);
        field(blocks, "4. Chẩn đoán ban đầu: ", d.initialDiagnosis(), BOLD);
        field(blocks, "5. Đã xử lý (thuốc, chăm sóc...): ", d.treatedSummary(), BODY);
        field(blocks, "6. Cho vào điều trị tại khoa: ", d.targetDepartment(), BOLD);
        space(blocks, 20);

        var now = LocalDate.now();
        var signature = new ArrayList<Text>();
        signature.addAll(offset(wrap(String.format("Ngày %02d tháng %02d năm %d", now.getDayOfMonth(), now.getMonthValue(), now.getYear()),
                ITALIC, 280), CONTENT_WIDTH - 280, 0));
        signature.addAll(offset(wrap("BÁC SĨ KHÁM BỆNH", BOLD, 280), CONTENT_WIDTH - 280, 23));
        blocks.add(new Block(signature, 100, null));

        var pageContent = new ArrayList<List<Positioned>>();
        var current = new ArrayList<Positioned>();
        float y = MARGIN;
        for (var block : blocks) {
            if (y + block.height() > PAGE_HEIGHT - 40 && !current.isEmpty()) {
                pageContent.add(List.copyOf(current));
                current.clear();
                y = 65;
            }
            current.add(new Positioned(block, y));
            y += block.height();
        }
        pageContent.add(List.copyOf(current));
        var pages = new ArrayList<JComponent>();
        for (int index = 0; index < pageContent.size(); index++) {
            pages.add(new Paper(d, pageContent.get(index), index + 1, pageContent.size()));
        }
        return List.copyOf(pages);
    }

    private static String mark(boolean value) { return value ? "X" : " "; }
    private static String safe(String text) { return text == null ? "" : text.strip(); }

    private static String birthDate(String digits) {
        String value = safe(digits);
        if (!value.matches("\\d{8}")) return "…… / …… / …………";
        return value.substring(0, 2) + "/" + value.substring(2, 4) + "/" + value.substring(4);
    }

    private static List<Text> wrap(String text, Font font, int width) {
        var result = new ArrayList<Text>();
        float y = 0;
        for (String paragraph : text.split("\\R", -1)) {
            String content = paragraph.isEmpty() ? " " : paragraph;
            var attributed = new AttributedString(content);
            attributed.addAttribute(TextAttribute.FONT, font);
            var measurer = new LineBreakMeasurer(attributed.getIterator(), METRICS);
            while (measurer.getPosition() < content.length()) {
                int start = measurer.getPosition();
                var layout = measurer.nextLayout(width);
                result.add(new Text(layout, content.substring(start, measurer.getPosition()), 0, y + layout.getAscent()));
                y += lineHeight(layout);
            }
        }
        return result;
    }

    private static float lineHeight(TextLayout layout) {
        return layout.getAscent() + layout.getDescent() + layout.getLeading() + 5;
    }

    private static float height(List<Text> lines) {
        if (lines.isEmpty()) return 0;
        var last = lines.get(lines.size() - 1);
        return last.baseline() + last.layout().getDescent() + last.layout().getLeading() + 5;
    }

    private static List<Text> offset(List<Text> lines, float x, float y) {
        return lines.stream().map(line -> new Text(line.layout(), line.content(), line.x() + x, line.baseline() + y)).toList();
    }

    private static void space(List<Block> blocks, int height) { blocks.add(new Block(List.of(), height, null)); }

    private static void addText(List<Block> blocks, String text, Font font, boolean centered) {
        for (var line : wrap(text, font, CONTENT_WIDTH)) {
            float x = centered ? (CONTENT_WIDTH - line.layout().getAdvance()) / 2 : 0;
            blocks.add(new Block(List.of(new Text(line.layout(), line.content(), x, line.layout().getAscent())), lineHeight(line.layout()), null));
        }
    }

    private static void field(List<Block> blocks, String prefix, String value, Font font) {
        addText(blocks, prefix + safe(value), font, false);
    }

    private static void pair(List<Block> blocks, String left, String right) {
        addColumns(blocks, wrap(left, BODY, 330), wrap(right, BODY, CONTENT_WIDTH - 350), 350);
    }

    private static void addColumns(List<Block> blocks, List<Text> left, List<Text> right, int rightX) {
        int count = Math.max(left.size(), right.size());
        for (int index = 0; index < count; index++) {
            var row = new ArrayList<Text>();
            float rowHeight = 0;
            if (index < left.size()) {
                var line = left.get(index);
                row.add(new Text(line.layout(), line.content(), 0, line.layout().getAscent()));
                rowHeight = lineHeight(line.layout());
            }
            if (index < right.size()) {
                var line = right.get(index);
                row.add(new Text(line.layout(), line.content(), rightX, line.layout().getAscent()));
                rowHeight = Math.max(rowHeight, lineHeight(line.layout()));
            }
            blocks.add(new Block(row, rowHeight, null));
        }
    }

    private static void examination(List<Block> blocks, AdmissionFormData d) {
        var left = new ArrayList<Text>(wrap("1. Toàn thân: " + safe(d.fullBodyExam()), BODY, 410));
        left.addAll(offset(wrap("2. Các bộ phận: " + safe(d.organExam()), BODY, 410), 0, height(left) + 6));
        var text = new ArrayList<Text>();
        String[] labels = {"Mạch:", "Nhiệt độ:", "Huyết áp:", "Nhịp thở:", "Cân nặng:", "Chỉ số BMI:"};
        String[] values = {safe(d.mach()) + " lần/ph", safe(d.nhietDo()) + " °C", safe(d.huyetAp()) + " mmHg",
                safe(d.nhipTho()) + " lần/ph", safe(d.canNang()) + " kg", safe(d.bmi())};
        float vitalY = 8;
        for (int row = 0; row < labels.length; row++) {
            var label = wrap(labels[row], ITALIC, 94);
            var value = wrap(values[row], BODY, 135);
            text.addAll(offset(label, 442, vitalY));
            text.addAll(offset(value, 540, vitalY));
            vitalY += Math.max(height(label), height(value)) + 2;
        }
        float boxHeight = vitalY + 8;
        int firstLines = 0;
        for (var line : left) {
            if (line.baseline() + line.layout().getDescent() > boxHeight) break;
            text.add(line);
            firstLines++;
        }
        blocks.add(new Block(text, boxHeight, new Rectangle(432, 0, CONTENT_WIDTH - 432, (int) Math.ceil(boxHeight))));
        for (int index = firstLines; index < left.size(); index++) {
            var line = left.get(index);
            blocks.add(new Block(List.of(new Text(line.layout(), line.content(), 0, line.layout().getAscent())), lineHeight(line.layout()), null));
        }
    }

    private static final class Paper extends JPanel {
        private final List<Positioned> blocks;
        private final String patient;
        private final int page, count;

        Paper(AdmissionFormData data, List<Positioned> blocks, int page, int count) {
            this.blocks = blocks;
            this.patient = "Mã bệnh nhân: " + safe(data.patientCode());
            this.page = page;
            this.count = count;
            var size = new Dimension(PAGE_WIDTH, PAGE_HEIGHT);
            setPreferredSize(size); setMinimumSize(size); setMaximumSize(size); setSize(size);
            setBackground(Color.WHITE);
            getAccessibleContext().setAccessibleName("Phiếu khám bệnh vào viện - Trang " + page + "/" + count);
            getAccessibleContext().setAccessibleDescription(blocks.stream().flatMap(b -> b.block().text().stream()).map(Text::content)
                    .collect(java.util.stream.Collectors.joining("\n")));
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setColor(Color.BLACK);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                if (page > 1) {
                    for (var line : wrap(patient, BODY, CONTENT_WIDTH)) line.layout().draw(g, MARGIN, 20 + line.baseline());
                }
                for (var positioned : blocks) {
                    var block = positioned.block();
                    if (block.frame() != null) {
                        var r = block.frame();
                        g.drawRect(MARGIN + r.x, (int) positioned.y() + r.y, r.width, r.height);
                    }
                    for (var line : block.text()) line.layout().draw(g, MARGIN + line.x(), positioned.y() + line.baseline());
                }
                g.setFont(BODY);
                String footer = "Trang " + page + "/" + count;
                g.drawString(footer, PAGE_WIDTH - MARGIN - g.getFontMetrics().stringWidth(footer), PAGE_HEIGHT - 18);
            } finally { g.dispose(); }
        }
    }
}
