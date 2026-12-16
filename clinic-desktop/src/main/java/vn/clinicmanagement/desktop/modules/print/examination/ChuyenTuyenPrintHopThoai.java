package vn.clinicmanagement.desktop.modules.print.examination;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro;
import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;
import javax.swing.*;
import java.awt.*;
import java.awt.font.*;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;

/** Phiếu ghi nhận chỉ định chuyển tuyến; dữ liệu được lấy từ xử trí đã lưu. */
public final class ChuyenTuyenPrintHopThoai {
    private ChuyenTuyenPrintHopThoai() {}

    public static void open(Window owner, String code, String name, String diagnosis,
            String destination, String reason, String instructions) {
        if (GraphicsEnvironment.isHeadless()) return;
        var pages = pages(code, name, diagnosis, destination, reason, instructions);
        var dialog = new JDialog(owner, "Phiếu chỉ định chuyển tuyến", Dialog.ModalityType.MODELESS);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        var content = new JPanel(new BorderLayout());
        var toolbar = PhieuInKhungHoTro.createPreviewToolbar("Phiếu chỉ định chuyển tuyến", "In",
                () -> PhieuInKhungHoTro.printPages(dialog, pages, "ChuyenTuyen_" + code, dialog::isDisplayable), dialog::dispose);
        var pdf = new JButton("Xuất PDF");
        pdf.addActionListener(e -> PhieuInKhungHoTro.exportPagesAsPdf(dialog, pages, "ChuyenTuyen_" + code + ".pdf"));
        var actions = (JPanel) ((BorderLayout) toolbar.getLayout()).getLayoutComponent(BorderLayout.EAST);
        actions.add(pdf, 1);
        content.add(toolbar, BorderLayout.NORTH);
        var stack = new JPanel();
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.setBackground(new Color(115, 120, 128));
        for (JComponent page : pages) { stack.add(page); stack.add(Box.createVerticalStrut(12)); }
        content.add(new JScrollPane(stack), BorderLayout.CENTER);
        dialog.setContentPane(content);
        dialog.setSize(850, 820);
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    static List<JComponent> pages(String code, String name, String diagnosis,
            String destination, String reason, String instructions) {
        String text = ThongTinCoSoIn.current().upperFacilityName() + "\n\nPHIẾU CHỈ ĐỊNH CHUYỂN TUYẾN\n\n"
                + "Mã người bệnh: " + safe(code) + "\nHọ tên: " + safe(name)
                + "\n\nCơ sở tiếp nhận: " + safe(destination) + "\n\nChẩn đoán: " + safe(diagnosis)
                + "\n\nLý do chuyển tuyến: " + safe(reason) + "\n\nLời dặn: " + safe(instructions)
                + "\n\nBÁC SĨ CHỈ ĐỊNH\n(Ký, ghi rõ họ tên)";
        Font font = UngDungPhongChu.printFont(Font.PLAIN, 15);
        var metrics = new FontRenderContext(null, true, true);
        List<TextLayout> lines = new ArrayList<>();
        for (String paragraph : text.split("\\R", -1)) {
            var styled = new AttributedString(paragraph.isEmpty() ? " " : paragraph);
            styled.addAttribute(java.awt.font.TextAttribute.FONT, font);
            var measurer = new LineBreakMeasurer(styled.getIterator(), metrics);
            while (measurer.getPosition() < styled.getIterator().getEndIndex()) lines.add(measurer.nextLayout(662));
        }
        List<JComponent> pages = new ArrayList<>();
        for (int offset = 0; offset < lines.size(); offset += 43) {
            var pageLines = List.copyOf(lines.subList(offset, Math.min(lines.size(), offset + 43)));
            int pageNumber = pages.size() + 1;
            JComponent page = new JPanel() {
                @Override protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    var g2 = (Graphics2D) g.create();
                    g2.setColor(Color.BLACK);
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    float baseline = 64;
                    for (TextLayout line : pageLines) { line.draw(g2, 44, baseline); baseline += 22; }
                    g2.setFont(font.deriveFont(11f));
                    g2.drawString("Trang " + pageNumber, 650, 1020);
                    g2.dispose();
                }
            };
            page.setBackground(Color.WHITE);
            page.setPreferredSize(new Dimension(750, 1061));
            page.setSize(page.getPreferredSize());
            page.setMinimumSize(page.getPreferredSize());
            page.setMaximumSize(page.getPreferredSize());
            pages.add(page);
        }
        return pages;
    }
    private static String safe(String value) { return value == null ? "" : value; }
}
