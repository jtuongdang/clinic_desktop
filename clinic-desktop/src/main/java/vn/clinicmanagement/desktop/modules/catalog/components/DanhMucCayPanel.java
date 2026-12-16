package vn.clinicmanagement.desktop.modules.catalog.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Cây danh mục bên trái cho màn hình Quản Lý Danh Mục. */
public final class DanhMucCayPanel extends JPanel {
    private static final Color SELECTED = new Color(0, 142, 255);
    private static final Color LINE = new Color(119, 133, 187);

    private final List<BranchRow> rows = new ArrayList<>();
    private final JScrollPane scroll;
    private int selectedIndex = 0;

    public DanhMucCayPanel(String[] categoryNames, IntConsumer onCategorySelected) {
        super(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(192, 192, 192)));

        JPanel treeBody = new JPanel();
        treeBody.setLayout(new BoxLayout(treeBody, BoxLayout.Y_AXIS));
        treeBody.setBackground(Color.WHITE);

        treeBody.add(new BranchRow(-1, "Tất Cả Danh Mục (" + categoryNames.length + ")", false, true, () -> onCategorySelected.accept(0)));

        TreeGroup clinicalGroup = new TreeGroup("Danh Mục Y Tế");
        clinicalGroup.children.add(new BranchRow(0, categoryNames[0], false, false, () -> onCategorySelected.accept(0)));
        clinicalGroup.children.add(new BranchRow(1, categoryNames[1], false, false, () -> onCategorySelected.accept(1)));
        clinicalGroup.children.add(new BranchRow(2, categoryNames[2], true, false, () -> onCategorySelected.accept(2)));
        treeBody.add(clinicalGroup);

        TreeGroup facilityGroup = new TreeGroup("Cơ Sở Vật Chất");
        facilityGroup.children.add(new BranchRow(3, categoryNames[3], true, false, () -> onCategorySelected.accept(3)));
        treeBody.add(facilityGroup);

        JPanel treeTop = new JPanel(new BorderLayout());
        treeTop.setBackground(Color.WHITE);
        treeTop.add(treeBody, BorderLayout.NORTH);

        scroll = new JScrollPane(treeTop);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(32);
        scroll.setMinimumSize(new Dimension(220, 0));
        add(scroll, BorderLayout.CENTER);
    }

    // Gán đang chọn nhóm danh mục
    public void setSelectedCategory(int index) {
        this.selectedIndex = index;
        for (BranchRow row : rows) {
            boolean selected = row.categoryIndex == index;
            row.label.setForeground(selected ? Color.WHITE : Color.BLACK);
            row.repaint();
        }
    }

    // Bật tắt cây danh mục visibility
    public boolean toggleTreeVisibility() {
        boolean nextVisible = !scroll.isVisible();
        scroll.setVisible(nextVisible);
        return nextVisible;
    }

    private final class BranchRow extends JPanel {
        final int categoryIndex;
        final JLabel label;
        final boolean last;
        final boolean root;

        BranchRow(int categoryIndex, String title, boolean last, boolean root, Runnable clicked) {
            super(new BorderLayout());
            this.categoryIndex = categoryIndex;
            this.last = last;
            this.root = root;
            this.label = new JLabel(title);
            rows.add(this);
            setOpaque(false);
            setAlignmentX(LEFT_ALIGNMENT);
            int height = root ? 34 : 32;
            setPreferredSize(new Dimension(260, height));
            setMinimumSize(new Dimension(0, height));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
            label.setFont(root ? UngDungPhongChu.BODY_BOLD : UngDungPhongChu.BODY);
            label.setBorder(new EmptyBorder(0, root ? 32 : 64, 0, 4));
            add(label, BorderLayout.CENTER);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            MouseAdapter mouse = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { clicked.run(); }
            };
            addMouseListener(mouse);
            label.addMouseListener(mouse);
        }

        // Vẽ giao diện thành phần
        @Override
        protected void paintComponent(Graphics g) {
            boolean selected = categoryIndex == selectedIndex;
            g.setColor(selected ? SELECTED : Color.WHITE);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(LINE);
            if (root) {
                g.drawLine(18, getHeight() / 2, 28, getHeight() / 2);
                g.drawLine(18, getHeight() / 2, 18, getHeight());
            } else {
                g.drawLine(18, 0, 18, getHeight());
                g.drawLine(44, 0, 44, last ? getHeight() / 2 : getHeight());
                g.drawLine(44, getHeight() / 2, 58, getHeight() / 2);
            }
        }
    }

    private static final class TreeGroup extends JPanel {
        final JPanel children = new JPanel();
        final JButton heading;
        boolean expanded = true;

        TreeGroup(String name) {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(false);
            setAlignmentX(LEFT_ALIGNMENT);
            children.setLayout(new BoxLayout(children, BoxLayout.Y_AXIS));
            children.setOpaque(false);
            children.setAlignmentX(LEFT_ALIGNMENT);
            heading = new JButton(name) {
                // Vẽ giao diện thành phần
                @Override
                protected void paintComponent(Graphics g) {
                    g.setColor(Color.WHITE);
                    g.fillRect(0, 0, getWidth(), getHeight());
                    g.setColor(LINE);
                    g.drawLine(18, 0, 18, getHeight());
                    super.paintComponent(g);
                    g.setColor(Color.WHITE);
                    g.fillRect(11, 9, 14, 14);
                    g.setColor(Color.GRAY);
                    g.drawRect(11, 9, 13, 13);
                    g.setColor(new Color(70, 70, 70));
                    g.drawLine(14, 15, 21, 15);
                    if (!expanded) g.drawLine(18, 12, 18, 19);
                }
            };
            heading.setFont(UngDungPhongChu.BODY_BOLD);
            heading.setForeground(Color.BLACK);
            heading.setHorizontalAlignment(SwingConstants.LEFT);
            heading.setBorder(new EmptyBorder(0, 36, 0, 0));
            heading.setFocusPainted(false);
            heading.setContentAreaFilled(false);
            heading.setAlignmentX(LEFT_ALIGNMENT);
            heading.setPreferredSize(new Dimension(260, 32));
            heading.setMinimumSize(new Dimension(0, 32));
            heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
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
