package vn.clinicmanagement.desktop.modules.reception.giaodien;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;

/**
 * Vector icons chuẩn cho phân hệ Tiếp Đón & Đăng Ký Khám Bệnh.
 * Vẽ trực tiếp bằng Graphics2D, không dùng emoji hệ thống.
 */
public final class TiepDonBieuTuong {
    private TiepDonBieuTuong() {}

    /** Icon Hamburger Menu 3 vạch */
    public static Icon createMenuIcon() {
        return new VectorIcon(20, 18, (g2, w, h) -> {
            g2.setColor(new Color(75, 101, 123));
            g2.fillRect(1, 2, 18, 3);
            g2.fillRect(1, 8, 18, 3);
            g2.fillRect(1, 14, 18, 3);
        });
    }

    /** Icon Máy In */
    public static Icon createPrintIcon() {
        return new VectorIcon(20, 18, (g2, w, h) -> {
            g2.setColor(new Color(110, 125, 145));
            g2.fillRect(3, 7, 14, 8);
            g2.setColor(Color.WHITE);
            g2.fillRect(5, 2, 10, 5);
            g2.fillRect(5, 11, 10, 6);
            g2.setColor(new Color(70, 105, 150));
            g2.drawRect(5, 2, 10, 5);
            g2.drawRect(5, 11, 10, 6);
        });
    }

    /** Icon Làm Mới (Vòng cung xoay) */
    public static Icon createRefreshIcon() {
        return new VectorIcon(20, 18, (g2, w, h) -> {
            g2.setColor(new Color(45, 125, 205));
            g2.setStroke(new BasicStroke(2.2f));
            g2.drawArc(3, 2, 14, 14, 40, 275);
            g2.fillPolygon(new int[]{14, 18, 13}, new int[]{2, 6, 7}, 3);
        });
    }

    /** Icon Dấu cộng Xanh (+) - Bệnh Nhân Mới */
    public static Icon createNewPatientIcon() {
        return new VectorIcon(20, 18, (g2, w, h) -> {
            g2.setColor(new Color(75, 109, 140));
            g2.setStroke(new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(10, 2, 10, 16);
            g2.drawLine(3, 9, 17, 9);
        });
    }

    /** Icon Dấu cộng Đỏ (+) - Nhập BH */
    public static Icon createAddInsuranceIcon() {
        return new VectorIcon(20, 18, (g2, w, h) -> {
            g2.setColor(new Color(160, 57, 57));
            g2.setStroke(new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(10, 2, 10, 16);
            g2.drawLine(3, 9, 17, 9);
        });
    }

    /** Icon Tích xanh Kiểm tra Thẻ BH */
    public static Icon createVerifyCardIcon() {
        return new VectorIcon(20, 18, (g2, w, h) -> {
            g2.setColor(new Color(125, 138, 142));
            g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D duongDan = new Path2D.Float();
            duongDan.moveTo(3, 9);
            duongDan.lineTo(8, 14);
            duongDan.lineTo(17, 3);
            g2.draw(duongDan);
        });
    }

    /** Icon Loa phát thanh Gọi Số Tiếp Theo */
    public static Icon createMegaphoneIcon() {
        return new VectorIcon(24, 20, (g2, w, h) -> {
            g2.setColor(new Color(155, 165, 175));
            // Thân loa
            Path2D hinhNon = new Path2D.Float();
            hinhNon.moveTo(4, 8);
            hinhNon.lineTo(12, 4);
            hinhNon.lineTo(12, 16);
            hinhNon.lineTo(4, 12);
            hinhNon.closePath();
            g2.fill(hinhNon);

            // Vành miệng loa
            g2.fillRoundRect(12, 3, 3, 14, 2, 2);

            // Tay cầm
            g2.setStroke(new BasicStroke(2.2f));
            g2.drawLine(6, 12, 4, 17);

            // Sóng âm thanh
            g2.drawArc(15, 6, 5, 8, -45, 90);
            g2.drawArc(18, 4, 5, 12, -45, 90);
        });
    }

    /** Icon Đĩa mềm Lưu Lại (Tím chuẩn EHC) */
    public static Icon createSaveDiskIcon() {
        return new VectorIcon(16, 16, (g2, w, h) -> {
            g2.setColor(new Color(125, 75, 160));
            g2.fillRect(1, 1, 14, 14);
            g2.setColor(Color.WHITE);
            g2.fillRect(4, 1, 8, 5);
            g2.fillRect(3, 8, 10, 6);
            g2.setColor(new Color(100, 55, 135));
            g2.fillRect(6, 2, 2, 3);
        });
    }

    /** Icon Thẻ KCB */
    public static Icon createMedicalCardIcon() {
        return new VectorIcon(16, 16, (g2, w, h) -> {
            g2.setColor(new Color(75, 130, 185));
            g2.fillRoundRect(1, 2, 14, 11, 2, 2);
            g2.setColor(new Color(245, 205, 105));
            g2.fillRect(3, 5, 4, 3);
            g2.setColor(Color.WHITE);
            g2.drawLine(3, 10, 11, 10);
        });
    }

    @FunctionalInterface
    public interface IconPainter {
        void paint(Graphics2D g2, int width, int height);
    }

    private static class VectorIcon implements Icon {
        private final int chieuRongThanhVien;
        private final int chieuCaoThanhVien;
        private final IconPainter boVeThanhVien;

        VectorIcon(int width, int height, IconPainter painter) {
            this.chieuRongThanhVien = width;
            this.chieuCaoThanhVien = height;
            this.boVeThanhVien = painter;
        }

        @Override public int getIconWidth() { return chieuRongThanhVien; }
        @Override public int getIconHeight() { return chieuCaoThanhVien; }

        // Vẽ biểu tượng trên giao diện
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            boVeThanhVien.paint(g2, chieuRongThanhVien, chieuCaoThanhVien);
            g2.dispose();
        }
    }
}
