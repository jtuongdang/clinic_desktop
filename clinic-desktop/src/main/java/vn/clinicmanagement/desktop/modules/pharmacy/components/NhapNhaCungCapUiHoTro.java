package vn.clinicmanagement.desktop.modules.pharmacy.components;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.Objects;

/** Tiện ích dựng điều khiển, định dạng số và bố cục co giãn dùng chung cho màn hình kho/nhà thuốc. */
final class NhapNhaCungCapUiHoTro {
    static final Font CHU = new Font("Arial", Font.PLAIN, 13);
    static final Color VIEN = new Color(160, 160, 160);
    static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    static final NumberFormat MONEY_FMT = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));

    private NhapNhaCungCapUiHoTro() {}

    // Phân tích decimal
    static BigDecimal parseDecimal(String raw) {
        String clean = Objects.toString(raw, "").trim().replace(",", "");
        if (clean.isEmpty()) return BigDecimal.ZERO;
        return new BigDecimal(clean);
    }

    // Định dạng decimal
    static String formatDecimal(BigDecimal v) {
        return v == null ? "0" : v.stripTrailingZeros().toPlainString();
    }

    // Xử lý doc bộ lắng nghe sự kiện
    static DocumentListener docListener(Runnable r) {
        return new DocumentListener() {
            // Cập nhật giao diện khi thêm chữ vào ô nhập
            public void insertUpdate(DocumentEvent e) { r.run(); }
            // Cập nhật giao diện khi xóa chữ trong ô nhập
            public void removeUpdate(DocumentEvent e) { r.run(); }
            // Cập nhật giao diện khi nội dung ô nhập thay đổi
            public void changedUpdate(DocumentEvent e) { r.run(); }
        };
    }

    // Tạo nhãn
    static JLabel label(String title) {
        JLabel l = new JLabel(title);
        l.setFont(CHU);
        l.setForeground(Color.BLACK);
        return l;
    }

    // Xử lý số tiền
    static JLabel amount(Color color) {
        JLabel l = label("0đ");
        l.setFont(CHU.deriveFont(16f));
        l.setForeground(color);
        l.setHorizontalAlignment(SwingConstants.RIGHT);
        l.setPreferredSize(new Dimension(101, 25));
        return l;
    }

    // Xử lý hôm nay
    static String today() {
        return LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    // Xử lý chuỗi hiển thị
    static JTextField text(String value) {
        JTextField t = new JTextField(value);
        t.setFont(CHU);
        t.setBackground(Color.WHITE);
        t.setBorder(new CompoundBorder(new LineBorder(VIEN), new EmptyBorder(0, 4, 0, 3)));
        return t;
    }

    // Xử lý số
    static JTextField number() {
        JTextField t = text("0");
        t.setHorizontalAlignment(SwingConstants.CENTER);
        return t;
    }

    /** Ô ngày giữ đủ ngày/tháng/năm trong chiều rộng của bản thiết kế. */
    static JPanel dateBox(JTextField value) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(new LineBorder(VIEN));
        value.setBorder(new EmptyBorder(0, 2, 0, 0));
        p.add(value, BorderLayout.CENTER);
        JLabel arrow = new JLabel(NhaThuocBieuTuong.createSmallArrowDownIcon());
        arrow.setPreferredSize(new Dimension(14, 20));
        arrow.setBorder(new MatteBorder(0, 1, 0, 0, VIEN));
        p.add(arrow, BorderLayout.EAST);
        return p;
    }

    // Xử lý hộp chọn
    static JComboBox<Object> combo(String value) {
        JComboBox<Object> c = new JComboBox<>(value.isEmpty() ? new Object[]{} : new Object[]{value});
        c.setFont(CHU);
        c.setBackground(Color.WHITE);
        c.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton b = new javax.swing.plaf.basic.BasicArrowButton(SwingConstants.SOUTH, Color.WHITE, VIEN, Color.GRAY, Color.WHITE);
                b.setPreferredSize(new Dimension(14, 18));
                return b;
            }
        });
        DefaultListCellRenderer renderer = new DefaultListCellRenderer();
        renderer.setBorder(new EmptyBorder(0, 2, 0, 0));
        c.setRenderer(renderer);
        if (value.matches("\\d{2}/\\d{2}/\\d{4}")) c.setFont(CHU.deriveFont(12f));
        c.setBorder(new LineBorder(VIEN));
        return c;
    }

    // Xử lý bảng
    static JTable table(String[] columns, int[] widths) {
        JTable t = new JTable(new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        });
        t.setFont(CHU);
        t.setRowHeight(27);
        t.setBackground(Color.WHITE);
        t.setGridColor(new Color(230, 230, 230));
        t.setFillsViewportHeight(true);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        t.getTableHeader().setFont(CHU.deriveFont(12f));
        t.getTableHeader().setPreferredSize(new Dimension(100, 27));
        t.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer header = new DefaultTableCellRenderer();
        header.setFont(CHU);
        header.setBackground(Color.WHITE);
        header.setHorizontalAlignment(SwingConstants.CENTER);
        header.setBorder(new MatteBorder(0, 0, 1, 1, new Color(232, 232, 232)));
        t.getTableHeader().setDefaultRenderer(header);
        for (int i = 0; i < widths.length; i++) t.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        if (columns.length > 3) {
            DefaultTableCellRenderer nameHeader = new DefaultTableCellRenderer();
            nameHeader.setHorizontalAlignment(SwingConstants.LEFT);
            nameHeader.setBackground(Color.WHITE);
            nameHeader.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 1, new Color(232, 232, 232)), new EmptyBorder(0, 4, 0, 0)));
            t.getColumnModel().getColumn(2).setHeaderRenderer(nameHeader);
        }
        return t;
    }

    // Cuộn tới
    static JScrollPane scroll(JTable t, boolean horizontal) {
        JScrollPane s = new JScrollPane(t, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                horizontal ? JScrollPane.HORIZONTAL_SCROLLBAR_ALWAYS : JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        s.setColumnHeaderView(t.getTableHeader());
        s.setBorder(new LineBorder(VIEN));
        s.getViewport().setBackground(Color.WHITE);
        s.getHorizontalScrollBar().setPreferredSize(new Dimension(100, 17));
        return s;
    }

    // Tạo nút
    static JButton button(String title, String icon) {
        JButton b = new JButton(title, new PhieuBieuTuong(icon));
        b.setFont(CHU);
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setBorder(new EmptyBorder(0, 0, 0, 0));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    // Xử lý thanh toán nút bấm
    static JButton paymentButton(String title, String type) {
        JButton b = button(title, type);
        b.setFont(CHU.deriveFont(12f));
        Icon original = b.getIcon();
        b.setIcon(new Icon() {
            // Trả về chiều rộng biểu tượng
            public int getIconWidth() { return 15; }
            // Trả về chiều cao biểu tượng
            public int getIconHeight() { return 16; }
            // Vẽ biểu tượng trên giao diện
            public void paintIcon(Component c, Graphics graphics, int x, int y) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.translate(x, y);
                g.scale(.56, .56);
                original.paintIcon(c, g, 0, 0);
                g.dispose();
            }
        });
        return b;
    }

    /** Mỗi vùng giữ tọa độ thiết kế riêng, tránh chồng ô khi đổi kích thước cửa sổ. */
    static final class MauPanel extends JPanel {
        private final int referenceWidth;
        MauPanel(int height) { this(height, 1580); }
        MauPanel(int height, int width) {
            super(null);
            referenceWidth = width;
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(Math.min(width, 1240), height));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        }

        // Đặt vị trí
        void place(JComponent c, int x, int y, int w, int h) {
            c.putClientProperty("khungMau", new Rectangle(x, y, w, h));
            add(c);
        }

        @Override public void doLayout() {
            double scale = getWidth() / (double) referenceWidth;
            for (Component c : getComponents()) {
                Rectangle r = (Rectangle) ((JComponent) c).getClientProperty("khungMau");
                c.setBounds((int) Math.round(r.x * scale), r.y, (int) Math.round(r.width * scale), r.height);
            }
        }
    }

    private record PhieuBieuTuong(String type) implements Icon {
        // Trả về chiều rộng biểu tượng
        public int getIconWidth() { return type.equals("menu") ? 30 : 26; }
        // Trả về chiều cao biểu tượng
        public int getIconHeight() { return 27; }
        // Vẽ biểu tượng trên giao diện
        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setStroke(new BasicStroke(3));
            g.setColor(new Color(0, 137, 218));
            switch (type) {
                case "menu" -> { for (int yy : new int[]{5, 13, 21}) g.drawLine(2, yy, 28, yy); }
                case "check" -> { g.setColor(new Color(20, 25, 220)); g.drawPolyline(new int[]{2, 10, 24}, new int[]{13, 21, 5}, 3); }
                case "save" -> { g.setColor(new Color(130, 125, 170)); g.drawRect(2, 2, 22, 23); g.drawRect(8, 3, 10, 7); g.drawRect(6, 16, 14, 8); }
                case "plus" -> { g.setStroke(new BasicStroke(2)); g.drawLine(7, 6, 7, 20); g.drawLine(0, 13, 14, 13); }
                default -> { g.setColor(Color.GRAY); g.setStroke(new BasicStroke(2)); g.drawLine(5, 7, 17, 19); g.drawLine(17, 7, 5, 19); }
            }
            g.dispose();
        }
    }
}
