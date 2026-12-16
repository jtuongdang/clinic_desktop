package vn.clinicmanagement.desktop.modules.system.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Cây điều hướng bên trái cho màn hình Quản Lý Hệ Thống (đồng bộ phong cách màn hình Báo Cáo).
 */
public final class HeThongCayDieuHuongPanel extends JPanel {

    @FunctionalInterface
    public interface CategorySelectionListener {
        void onSelect(String treeKey, int categoryIndex, List<String> itemFilter);
    }

    public static final Color TREE_BLUE = new Color(0, 142, 255);
    public static final Color TREE_HOVER = new Color(235, 245, 255);
    public static final Color TREE_LINE = new Color(119, 133, 187);

    private static final List<String> GROUP_NHAN_SU_HE_THONG = List.of(
            "Danh Sách Người Dùng",
            "Danh Sách Phiếu, Báo Cáo"
    );
    private static final List<String> GROUP_CO_SO_KHOA_PHONG = List.of(
            "Danh Sách Cơ Sở Y Tế Phân Tán",
            "Danh Sách Khoa",
            "Danh Sách Phòng",
            "Danh Sách Phòng Lưu Thuốc"
    );
    private static final List<String> GROUP_DICH_VU_THUOC_VAT_TU = List.of(
            "Danh Sách Dịch Vụ Kỹ Thuật",
            "Danh Sách Thuốc",
            "Danh Sách Thuốc Bán Lẻ",
            "Danh Sách Vật Tư",
            "Danh Sách Hàng Hóa",
            "Quy Đổi Đơn Vị Tính"
    );

    private final List<TreeBranchRow> treeRows = new ArrayList<>();
    private String selectedTreeKey = "CAT_1_ALL";

    public HeThongCayDieuHuongPanel(int totalManagementItems, CategorySelectionListener listener) {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setMinimumSize(new Dimension(220, 0));

        JPanel treeHost = new JPanel();
        treeHost.setLayout(new BoxLayout(treeHost, BoxLayout.Y_AXIS));
        treeHost.setBackground(Color.WHITE);
        treeHost.setBorder(new EmptyBorder(4, 0, 4, 0));

        treeHost.add(new TreeBranchRow("ALL", "Tất Cả Cấu Hình (" + (totalManagementItems + 6) + ")", false, true,
                () -> listener.onSelect("ALL", 1, List.of())));

        SystemTreeGroup grpConfig = new SystemTreeGroup("Cấu Hình Hệ Thống");
        grpConfig.children.add(new TreeBranchRow("CAT_0", "Tham Số Cấu Hình", false, false,
                () -> listener.onSelect("CAT_0", 0, List.of())));
        grpConfig.children.add(new TreeBranchRow("CAT_6", "Cấu Hình Tham Số Lương", true, false,
                () -> listener.onSelect("CAT_6", 6, List.of())));
        treeHost.add(grpConfig);

        SystemTreeGroup grpMgmt = new SystemTreeGroup("Quản Lý Hệ Thống");
        grpMgmt.children.add(new TreeBranchRow("CAT_1_ALL", "Tất Cả Danh Mục (" + totalManagementItems + ")", false, false,
                () -> listener.onSelect("CAT_1_ALL", 1, List.of())));
        grpMgmt.children.add(new TreeBranchRow("CAT_1_HR", "Nhân Sự & Hệ Thống (" + GROUP_NHAN_SU_HE_THONG.size() + ")", false, false,
                () -> listener.onSelect("CAT_1_HR", 1, GROUP_NHAN_SU_HE_THONG)));
        grpMgmt.children.add(new TreeBranchRow("CAT_1_FACILITY", "Cơ Sở, Khoa & Phòng (" + GROUP_CO_SO_KHOA_PHONG.size() + ")", false, false,
                () -> listener.onSelect("CAT_1_FACILITY", 1, GROUP_CO_SO_KHOA_PHONG)));
        grpMgmt.children.add(new TreeBranchRow("CAT_1_SERVICE", "Dịch Vụ, Thuốc & Vật Tư (" + GROUP_DICH_VU_THUOC_VAT_TU.size() + ")", true, false,
                () -> listener.onSelect("CAT_1_SERVICE", 1, GROUP_DICH_VU_THUOC_VAT_TU)));
        treeHost.add(grpMgmt);

        SystemTreeGroup grpTools = new SystemTreeGroup("Công Cụ Quản Trị Hệ Thống");
        grpTools.children.add(new TreeBranchRow("CAT_2", "Ma Trận Phân Quyền", false, false,
                () -> listener.onSelect("CAT_2", 2, List.of())));
        grpTools.children.add(new TreeBranchRow("CAT_2_LOGIN", "Giám Sát Phiên Đăng Nhập", false, false,
                () -> listener.onSelect("CAT_2_LOGIN", 3, List.of())));
        grpTools.children.add(new TreeBranchRow("CAT_2_ACTION", "Giám Sát Phiên Thao Tác", false, false,
                () -> listener.onSelect("CAT_2_ACTION", 4, List.of())));
        grpTools.children.add(new TreeBranchRow("CAT_2_WORK", "Giám Sát Phiên Làm Việc", true, false,
                () -> listener.onSelect("CAT_2_WORK", 5, List.of())));
        treeHost.add(grpTools);

        JPanel treeTop = new JPanel(new BorderLayout());
        treeTop.setBackground(Color.WHITE);
        treeTop.add(treeHost, BorderLayout.NORTH);
        JScrollPane treeScroll = new JScrollPane(treeTop);
        treeScroll.setBorder(null);
        treeScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        treeScroll.getVerticalScrollBar().setUnitIncrement(24);
        add(treeScroll, BorderLayout.CENTER);
    }

    // Đánh dấu nổi bật khóa
    public void highlightKey(String treeKey) {
        selectedTreeKey = treeKey;
        for (TreeBranchRow row : treeRows) {
            row.label.setForeground(row.key.equals(treeKey) ? Color.WHITE : Color.BLACK);
            row.repaint();
        }
    }

    private final class TreeBranchRow extends JPanel {
        final String key;
        final JLabel label;
        final boolean last;
        final boolean root;
        private boolean hovered;

        TreeBranchRow(String key, String text, boolean last, boolean root, Runnable clicked) {
            super(new BorderLayout());
            this.key = key;
            this.label = new JLabel(text);
            this.last = last;
            this.root = root;
            treeRows.add(this);
            setOpaque(false);
            setAlignmentX(LEFT_ALIGNMENT);
            int height = root ? 26 : 24;
            setPreferredSize(new Dimension(230, height));
            setMinimumSize(new Dimension(0, height));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
            label.setFont(root ? UngDungPhongChu.BODY_BOLD : UngDungPhongChu.BODY);
            label.setForeground(key.equals(selectedTreeKey) ? Color.WHITE : Color.BLACK);
            label.setBorder(new EmptyBorder(0, root ? 30 : 54, 0, 6));
            add(label, BorderLayout.CENTER);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            MouseAdapter mouse = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { clicked.run(); }
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            };
            addMouseListener(mouse);
            label.addMouseListener(mouse);
        }

        // Vẽ giao diện thành phần
        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            boolean selected = key.equals(selectedTreeKey);
            g.setColor(selected ? TREE_BLUE : (hovered ? TREE_HOVER : Color.WHITE));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(TREE_LINE);
            if (root) {
                g.setStroke(new BasicStroke(1));
                g.drawLine(16, getHeight() / 2, 26, getHeight() / 2);
                g.drawLine(16, getHeight() / 2, 16, getHeight());
            } else {
                g.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{1, 2}, 0));
                g.drawLine(16, 0, 16, getHeight());
                g.drawLine(38, 0, 38, last ? getHeight() / 2 : getHeight());
                g.drawLine(38, getHeight() / 2, 50, getHeight() / 2);
            }
            g.dispose();
        }
    }

    private static final class SystemTreeGroup extends JPanel {
        final JPanel children = new JPanel();
        final JButton heading;
        boolean expanded = true;

        SystemTreeGroup(String name) {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(false);
            setAlignmentX(LEFT_ALIGNMENT);
            children.setLayout(new BoxLayout(children, BoxLayout.Y_AXIS));
            children.setOpaque(false);
            children.setAlignmentX(LEFT_ALIGNMENT);
            heading = new JButton(name) {
                // Vẽ giao diện thành phần
                @Override
                protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setColor(Color.WHITE);
                    g.fillRect(0, 0, getWidth(), getHeight());
                    g.setColor(TREE_LINE);
                    g.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{1, 2}, 0));
                    g.drawLine(16, 0, 16, getHeight());
                    super.paintComponent(graphics);
                    g.setStroke(new BasicStroke(1));
                    int size = 10, x = 11, y = (getHeight() - size) / 2;
                    g.setColor(Color.WHITE);
                    g.fillRect(x, y, size, size);
                    g.setColor(Color.GRAY);
                    g.drawRect(x, y, size, size);
                    g.setColor(new Color(70, 70, 70));
                    g.drawLine(x + 2, y + size / 2, x + size - 2, y + size / 2);
                    if (!expanded) g.drawLine(x + size / 2, y + 2, x + size / 2, y + size - 2);
                    g.dispose();
                }
            };
            heading.setFont(UngDungPhongChu.BODY_BOLD);
            heading.setForeground(Color.BLACK);
            heading.setHorizontalAlignment(SwingConstants.LEFT);
            heading.setBorder(new EmptyBorder(0, 30, 0, 4));
            heading.setFocusPainted(false);
            heading.setContentAreaFilled(false);
            heading.setAlignmentX(LEFT_ALIGNMENT);
            heading.setPreferredSize(new Dimension(230, 26));
            heading.setMinimumSize(new Dimension(0, 26));
            heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
            heading.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            heading.addActionListener(e -> {
                expanded = !expanded;
                children.setVisible(expanded);
                heading.repaint();
                revalidate();
                repaint();
            });
            add(heading);
            add(children);
        }

        // Trả về kích thước hiển thị tối đa
        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }
}
