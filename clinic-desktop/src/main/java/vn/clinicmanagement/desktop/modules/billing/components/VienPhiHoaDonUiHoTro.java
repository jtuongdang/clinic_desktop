package vn.clinicmanagement.desktop.modules.billing.components;

import vn.clinicmanagement.desktop.core.components.CoKieuBang;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.text.DecimalFormat;

/**
 * Bộ tiện ích tạo giao diện, bảng dữ liệu và biểu tượng vector cho màn hình Thu Ngân / Viện Phí.
 */
public final class VienPhiHoaDonUiHoTro {
    public static final Font CHU_MAU = UngDungPhongChu.BODY;
    public static final Color MAU_LUOI = new Color(214, 214, 214);

    private VienPhiHoaDonUiHoTro() {}

    // Tạo nhãn
    public static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(CHU_MAU);
        l.setForeground(Color.BLACK);
        return l;
    }

    // Xử lý tiền
    public static JLabel money(Color color) {
        JLabel l = label("0đ");
        l.setForeground(color);
        return l;
    }

    // Xử lý chỉ số
    public static JPanel metric(String title, JLabel value) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(label(title), BorderLayout.CENTER);
        p.add(value, BorderLayout.EAST);
        return p;
    }

    // Xử lý ô nhập ô
    public static JPanel inputCell(String text, JComponent field) {
        JPanel cell = new JPanel(new BorderLayout(6, 0));
        cell.setOpaque(false);
        cell.add(label(text), BorderLayout.WEST);
        cell.add(field, BorderLayout.CENTER);
        return cell;
    }

    // Xử lý hộp chọn
    public static JComboBox<String> combo(String... choices) {
        JComboBox<String> c = new JComboBox<>(choices);
        c.setFont(CHU_MAU);
        c.setBackground(Color.WHITE);
        c.setUI(new javax.swing.plaf.basic.BasicComboBoxUI());
        c.setBorder(new LineBorder(new Color(150, 150, 150)));
        return c;
    }

    // Kiểm tra
    public static JCheckBox check(String title) {
        JCheckBox c = new JCheckBox(title, true);
        c.setFont(CHU_MAU);
        c.setOpaque(false);
        c.setIcon(new ThuNganBieuTuong("unchecked", 16));
        c.setSelectedIcon(new ThuNganBieuTuong("checked", 16));
        return c;
    }

    // Đọc chỉ mô hình dữ liệu
    public static DefaultTableModel readOnlyModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
    }

    // Xử lý design bảng
    public static CoKieuBang designTable(DefaultTableModel model) {
        CoKieuBang table = new CoKieuBang(model) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
            }
        };
        table.setFont(CHU_MAU);
        table.setRowHeight(24);
        table.setGridColor(MAU_LUOI);
        table.setShowHorizontalLines(false);
        table.setShowVerticalLines(false);
        table.setBackground(Color.WHITE);
        table.setFillsViewportHeight(true);
        table.setIntercellSpacing(new Dimension(1, 1));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setPreferredSize(new Dimension(100, 26));
        table.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer firstColumn = new DefaultTableCellRenderer();
        firstColumn.setHorizontalAlignment(SwingConstants.LEFT);
        table.getColumnModel().getColumn(0).setCellRenderer(firstColumn);

        DefaultTableCellRenderer header = new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable owner, Object value,
                                                           boolean selected, boolean focused, int row, int column) {
                super.getTableCellRendererComponent(owner, value, selected, focused, row, column);
                setHorizontalAlignment(column == 0 ? SwingConstants.LEFT : SwingConstants.CENTER);
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 1, MAU_LUOI),
                        new EmptyBorder(0, column == 0 ? 39 : 0, 0, 0)));
                return this;
            }
        };
        header.setHorizontalAlignment(SwingConstants.CENTER);
        header.setFont(UngDungPhongChu.BODY_BOLD);
        header.setForeground(Color.BLACK);
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 1, MAU_LUOI));
        table.getTableHeader().setDefaultRenderer(header);
        return table;
    }

    // Xử lý bảng cuộn
    public static JScrollPane tableScroll(JTable table, boolean horizontal) {
        JScrollPane scroll = new JScrollPane(table, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                horizontal ? JScrollPane.HORIZONTAL_SCROLLBAR_ALWAYS : JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setColumnHeaderView(table.getTableHeader());
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getHorizontalScrollBar().setPreferredSize(new Dimension(100, 14));
        scroll.getHorizontalScrollBar().setUI(new javax.swing.plaf.metal.MetalScrollBarUI());
        return scroll;
    }

    // Xử lý thanh công cụ nút bấm
    public static JButton toolbarButton(String title, String icon) {
        JButton b = new JButton(title, new ThuNganBieuTuong(icon, 24));
        b.setFont(UngDungPhongChu.SMALL);
        b.setVerticalTextPosition(SwingConstants.BOTTOM);
        b.setHorizontalTextPosition(SwingConstants.CENTER);
        b.setMargin(new Insets(0, 0, 0, 0));
        b.setBorder(BorderFactory.createEmptyBorder());
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setIconTextGap(2);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    // Xử lý small tìm kiếm nút bấm
    public static JButton smallSearchButton() {
        JButton b = new JButton(new ThuNganBieuTuong("search", 18));
        b.setPreferredSize(new Dimension(26, 26));
        b.setBackground(new Color(248, 248, 248));
        b.setBorder(new LineBorder(new Color(180, 180, 180)));
        return b;
    }

    // Lấy giá trị an toàn tiền
    public static BigDecimal safeMoney(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }

    // Định dạng design tiền
    public static String formatDesignMoney(BigDecimal amount) {
        return new DecimalFormat("#,##0").format(amount == null ? BigDecimal.ZERO : amount) + "đ";
    }

    // Phân tích tiền tệ
    public static BigDecimal parseCurrency(String str) {
        if (str == null || str.isBlank()) return BigDecimal.ZERO;
        String clean = str.replaceAll("[^0-9.-]", "");
        return clean.isEmpty() ? BigDecimal.ZERO : new BigDecimal(clean);
    }

    /** Biểu tượng vector thu ngân, vẽ rõ ở cả màn hình Retina. */
    public record ThuNganBieuTuong(String type, int size) implements Icon {
        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }

        // Vẽ biểu tượng trên giao diện
        @Override
        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.scale(size / 36.0, size / 36.0);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0, 112, 195));
            g.setStroke(new BasicStroke(3));
            switch (type) {
                case "menu" -> {
                    g.setStroke(new BasicStroke(4));
                    for (int yy : new int[]{8, 18, 28}) g.drawLine(1, yy, 35, yy);
                }
                case "search" -> {
                    g.setColor(new Color(184, 221, 242));
                    g.fillOval(12, 1, 22, 22);
                    g.setColor(new Color(85, 148, 188));
                    g.setStroke(new BasicStroke(1.5f));
                    g.drawOval(12, 1, 22, 22);
                    g.setStroke(new BasicStroke(5));
                    g.drawLine(14, 22, 2, 35);
                }
                case "refresh" -> {
                    g.setColor(new Color(0, 145, 215));
                    g.drawArc(6, 3, 25, 26, 35, 270);
                    g.fillPolygon(new int[]{27, 34, 34}, new int[]{6, 1, 13}, 3);
                    g.fillPolygon(new int[]{9, 2, 2}, new int[]{27, 33, 21}, 3);
                }
                case "print" -> {
                    g.setColor(new Color(115, 125, 130));
                    g.fillRoundRect(2, 12, 32, 16, 3, 3);
                    g.setColor(Color.WHITE);
                    g.fillRect(10, 1, 16, 15);
                    g.fillRect(9, 23, 18, 12);
                    g.setColor(new Color(80, 90, 100));
                    g.setStroke(new BasicStroke(1.5f));
                    g.drawRect(10, 1, 16, 15);
                    g.drawRect(9, 23, 18, 12);
                    g.setColor(new Color(0, 130, 185));
                    g.drawLine(12, 28, 24, 28);
                }
                case "checked", "unchecked" -> {
                    g.setColor(Color.WHITE);
                    g.fillRect(2, 2, 30, 30);
                    g.setColor(Color.GRAY);
                    g.setStroke(new BasicStroke(2));
                    g.drawRect(2, 2, 30, 30);
                    if ("checked".equals(type)) {
                        g.setColor(Color.DARK_GRAY);
                        g.setStroke(new BasicStroke(4));
                        g.drawPolyline(new int[]{7, 14, 28}, new int[]{17, 25, 8}, 3);
                    }
                }
                default -> {}
            }
            g.dispose();
        }
    }
}
