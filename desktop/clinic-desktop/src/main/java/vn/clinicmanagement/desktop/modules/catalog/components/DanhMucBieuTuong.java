package vn.clinicmanagement.desktop.modules.catalog.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Tập hợp icon vector và nút ribbon cho màn hình Quản Lý Danh Mục. */
public final class DanhMucBieuTuong {
    private DanhMucBieuTuong() {}

    // Tạo ribbon nút bấm
    public static JButton createRibbonButton(String title, Icon icon, int width) {
        JButton btnDanhMucBieuTuongThaoTac = new JButton(title, icon) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                if (getModel().isRollover()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(new Color(225, 241, 255));
                    g2.fillRect(1, 1, getWidth() - 2, getHeight() - 2);
                    g2.setColor(new Color(140, 185, 225));
                    g2.drawRect(1, 1, getWidth() - 3, getHeight() - 3);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        btnDanhMucBieuTuongThaoTac.setFont(UngDungPhongChu.TU_TRUC);
        btnDanhMucBieuTuongThaoTac.setHorizontalTextPosition(SwingConstants.CENTER);
        btnDanhMucBieuTuongThaoTac.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnDanhMucBieuTuongThaoTac.setPreferredSize(new Dimension(width, 60));
        btnDanhMucBieuTuongThaoTac.setFocusPainted(false);
        btnDanhMucBieuTuongThaoTac.setContentAreaFilled(false);
        btnDanhMucBieuTuongThaoTac.setBorder(new EmptyBorder(3, 4, 3, 4));
        btnDanhMucBieuTuongThaoTac.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btnDanhMucBieuTuongThaoTac;
    }

    // Tạo sửa biểu tượng
    public static Icon createEditIcon() {
        return new Icon() {
            // Trả về chiều rộng biểu tượng
            public int getIconWidth() { return 28; }
            // Trả về chiều cao biểu tượng
            public int getIconHeight() { return 28; }
            // Vẽ biểu tượng trên giao diện
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.translate(x, y);
                g2.setColor(new Color(30, 120, 200));
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(6, 22, 20, 8);
                g2.drawLine(17, 5, 23, 11);
                g2.drawLine(5, 23, 9, 22);
                g2.drawLine(5, 23, 6, 19);
                g2.dispose();
            }
        };
    }

    // Tạo khóa biểu tượng
    public static Icon createLockIcon() {
        return new Icon() {
            // Trả về chiều rộng biểu tượng
            public int getIconWidth() { return 28; }
            // Trả về chiều cao biểu tượng
            public int getIconHeight() { return 28; }
            // Vẽ biểu tượng trên giao diện
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.translate(x, y);
                g2.setColor(new Color(205, 65, 55));
                g2.setStroke(new BasicStroke(2.0f));
                g2.drawRoundRect(6, 12, 16, 12, 3, 3);
                g2.drawArc(9, 4, 10, 11, 0, 180);
                g2.dispose();
            }
        };
    }

    // Tạo in biểu tượng
    public static Icon createPrintIcon() {
        return new Icon() {
            // Trả về chiều rộng biểu tượng
            public int getIconWidth() { return 32; }
            // Trả về chiều cao biểu tượng
            public int getIconHeight() { return 32; }
            // Vẽ biểu tượng trên giao diện
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.translate(x, y);
                g2.setColor(new Color(135, 145, 150));
                g2.fillRoundRect(2, 11, 28, 15, 3, 3);
                g2.setColor(Color.WHITE);
                g2.fillRect(9, 1, 14, 13);
                g2.fillRect(9, 20, 14, 11);
                g2.setColor(new Color(75, 105, 125));
                g2.drawRect(9, 1, 14, 13);
                g2.drawRect(9, 20, 14, 11);
                g2.drawLine(12, 24, 20, 24);
                g2.drawLine(12, 27, 20, 27);
                g2.setColor(new Color(30, 135, 210));
                g2.fillRect(24, 15, 3, 2);
                g2.dispose();
            }
        };
    }

    // Tạo làm mới biểu tượng
    public static Icon createRefreshIcon() {
        return new Icon() {
            // Trả về chiều rộng biểu tượng
            public int getIconWidth() { return 28; }
            // Trả về chiều cao biểu tượng
            public int getIconHeight() { return 28; }
            // Vẽ biểu tượng trên giao diện
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.translate(x, y);
                g2.setColor(new Color(45, 135, 95));
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawArc(5, 5, 18, 18, 35, 285);
                g2.fillPolygon(new int[]{21, 25, 18}, new int[]{5, 11, 11}, 3);
                g2.dispose();
            }
        };
    }
}
