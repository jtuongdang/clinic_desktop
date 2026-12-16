package vn.clinicmanagement.desktop.modules.system.services;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.text.JTextComponent;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

/** Chuẩn kích thước, màu nền và kiểu chữ dùng chung cho tất cả các tab của Cập Nhật Dịch Vụ. */
final class DichVuCauHinhGiaoDien {
    static final Color BACKGROUND = new Color(249, 249, 249);
    static final Color BORDER_COLOR = new Color(130, 133, 136);
    static final Color SECTION_BORDER_COLOR = new Color(205, 210, 216);
    static final int INPUT_HEIGHT = 28;
    static final int PICKER_WIDTH = 26;
    static final Insets TAB_PADDING = new Insets(10, 14, 10, 14);

    private DichVuCauHinhGiaoDien() {}

    // Xử lý ô nhập đường viền
    static Border inputBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR),
                new EmptyBorder(0, 5, 0, 5));
    }

    // Tạo mục đường viền
    static Border sectionBorder(String title) {
        var titled = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(SECTION_BORDER_COLOR),
                " " + title + " ",
                TitledBorder.LEADING,
                TitledBorder.TOP,
                UngDungPhongChu.BODY_BOLD,
                new Color(35, 45, 60));
        return BorderFactory.createCompoundBorder(titled, new EmptyBorder(6, 10, 10, 10));
    }

    // Xử lý caption
    static JLabel caption(String text) {
        var label = new JLabel(text);
        label.setForeground(Color.BLACK);
        label.setFont(UngDungPhongChu.BODY);
        return label;
    }

    // Định kiểu giao diện nội dung chữ ô nhập
    static void styleTextField(JTextField input) {
        input.setForeground(Color.BLACK);
        input.setFont(UngDungPhongChu.BODY_BOLD);
        input.setBorder(inputBorder());
        fixInputHeight(input);
    }

    // Định kiểu giao diện hộp chọn hộp
    static void styleComboBox(JComboBox<?> combo) {
        combo.setFont(UngDungPhongChu.BODY);
        combo.setBackground(Color.WHITE);
        fixInputHeight(combo);
    }

    // Định kiểu giao diện nội dung chữ area
    static void styleTextArea(JTextArea area) {
        area.setForeground(Color.BLACK);
        area.setFont(UngDungPhongChu.BODY);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setMargin(new Insets(4, 5, 4, 5));
    }

    // Định kiểu giao diện kiểm tra hộp
    static void styleCheckBox(JCheckBox check) {
        check.setForeground(Color.BLACK);
        check.setFont(UngDungPhongChu.BODY);
        check.setOpaque(false);
        check.setMargin(new Insets(0, 0, 0, 0));
    }

    // Định kiểu giao diện nút bấm
    static void styleButton(JButton button) {
        button.setFont(UngDungPhongChu.BODY);
        button.setPreferredSize(new Dimension(button.getPreferredSize().width, INPUT_HEIGHT));
    }

    // Xử lý fix ô nhập chiều cao
    static void fixInputHeight(JComponent component) {
        Dimension pref = component.getPreferredSize();
        component.setPreferredSize(new Dimension(Math.max(40, pref.width), INPUT_HEIGHT));
        component.setMinimumSize(new Dimension(36, INPUT_HEIGHT));
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, INPUT_HEIGHT));
    }

    // Xử lý labeled
    static JPanel labeled(String title, JTextComponent input, JComponent editor) {
        var caption = caption(title);
        if (input != null) caption.setLabelFor(input);
        var panel = new JPanel(new BorderLayout(0, 3));
        panel.setOpaque(false);
        panel.add(caption, BorderLayout.NORTH);
        panel.add(editor, BorderLayout.CENTER);
        return panel;
    }

    // Cuộn tới khung
    static JScrollPane scrollPane(JComponent view) {
        var scroll = new JScrollPane(view, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        return scroll;
    }

    /** Panel theo sát chiều rộng viewport để các form không bị cuộn ngang và không kéo giãn dọc. */
    static class ScrollableColumn extends JPanel implements Scrollable {
        ScrollableColumn() {
            setLayout(new GridBagLayout());
            setBackground(BACKGROUND);
            setBorder(new EmptyBorder(TAB_PADDING));
        }

        // Thêm mục
        void addSection(JComponent section, int row, double weighty) {
            var gbc = new GridBagConstraints();
            gbc.gridx = 0;
            gbc.gridy = row;
            gbc.weightx = 1.0;
            gbc.weighty = weighty;
            gbc.fill = weighty > 0 ? GridBagConstraints.BOTH : GridBagConstraints.HORIZONTAL;
            gbc.anchor = GridBagConstraints.NORTH;
            gbc.insets = new Insets(row == 0 ? 0 : 10, 0, 0, 0);
            add(section, gbc);
        }

        // Thêm phía dưới glue
        void addBottomGlue(int row) {
            var gbc = new GridBagConstraints();
            gbc.gridx = 0;
            gbc.gridy = row;
            gbc.weightx = 1.0;
            gbc.weighty = 1.0;
            gbc.fill = GridBagConstraints.BOTH;
            add(Box.createGlue(), gbc);
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) { return 24; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) { return Math.max(24, r.height - 24); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
