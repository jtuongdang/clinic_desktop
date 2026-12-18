package vn.clinicmanagement.desktop.modules.reception.giaodien;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import javax.swing.*;
import java.awt.*;

/** Kiểu chữ, viền vuông và biểu tượng dùng riêng cho màn hình theo tk.png. */
public final class TiepDonKieuMau {
    private TiepDonKieuMau() { }
    // Áp dụng
    public static void apply(Component component) {
        if (component.getFont() != null) component.setFont(component.getFont().isBold()
                ? UngDungPhongChu.TIEP_DON_DAM : UngDungPhongChu.TIEP_DON);
        if (component instanceof JComponent cmpTiepDonKieuMauDieuKhien) {
            cmpTiepDonKieuMauDieuKhien.putClientProperty("JComponent.roundRect", false);
            cmpTiepDonKieuMauDieuKhien.putClientProperty("JComponent.minimumWidth", 0);
            if (cmpTiepDonKieuMauDieuKhien instanceof JComboBox<?>) cmpTiepDonKieuMauDieuKhien.putClientProperty("FlatLaf.style", "arc: 0; minimumWidth: 0");
            if (cmpTiepDonKieuMauDieuKhien instanceof JButton) cmpTiepDonKieuMauDieuKhien.putClientProperty("FlatLaf.style", "arc: 0; minimumWidth: 0");
        }
        if (component instanceof JCheckBox chkTiepDonKieuMauOChon) {
            chkTiepDonKieuMauOChon.setIcon(new Icon() {
                @Override public int getIconWidth() { return 11; }
                @Override public int getIconHeight() { return 11; }
                @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                    g.setColor(Color.WHITE); g.fillRect(x, y, 10, 10);
                    g.setColor(c.isEnabled() ? Color.GRAY : Color.LIGHT_GRAY); g.drawRect(x, y, 10, 10);
                    if (((AbstractButton)c).isSelected()) {
                        g.drawLine(x + 2, y + 5, x + 4, y + 8);
                        g.drawLine(x + 4, y + 8, x + 9, y + 2);
                    }
                }
            });
            chkTiepDonKieuMauOChon.setIconTextGap(3);
            chkTiepDonKieuMauOChon.setMargin(new Insets(0, 0, 0, 0));
        }
        if (component instanceof Container khungChua)
            for (Component con : khungChua.getComponents()) apply(con);
    }
    /** Giữ nguyên cỡ chữ dọc, thu nhẹ chiều ngang khi nhãn dài vượt ô ở màn hình nhỏ. */
    public static void fitLabel(JLabel lblTiepDonKieuMauThongTin) {
        Font banGoc = (Font) lblTiepDonKieuMauThongTin.getClientProperty("reception.originalFont");
        if (banGoc == null) { banGoc = lblTiepDonKieuMauThongTin.getFont(); lblTiepDonKieuMauThongTin.putClientProperty("reception.originalFont", banGoc); }
        int khaDung = lblTiepDonKieuMauThongTin.getWidth() - lblTiepDonKieuMauThongTin.getInsets().left - lblTiepDonKieuMauThongTin.getInsets().right;
        int needed = lblTiepDonKieuMauThongTin.getFontMetrics(banGoc).stringWidth(lblTiepDonKieuMauThongTin.getText() == null ? "" : lblTiepDonKieuMauThongTin.getText());
        if (khaDung > 6 && needed > khaDung - 4) {
            java.awt.geom.AffineTransform bienDoi = banGoc.getTransform();
            bienDoi.scale((khaDung - 6.0) / needed, 1);
            lblTiepDonKieuMauThongTin.setFont(banGoc.deriveFont(bienDoi));
        } else lblTiepDonKieuMauThongTin.setFont(banGoc);
    }
    // Xử lý biểu tượng
    public static Icon icon(Icon source, int width, int height) {
        return new Icon() {
            @Override public int getIconWidth() { return width; }
            @Override public int getIconHeight() { return height; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D banSao = (Graphics2D) g.create();
                banSao.translate(x, y);
                banSao.scale(width / (double) source.getIconWidth(), height / (double) source.getIconHeight());
                source.paintIcon(c, banSao, 0, 0);
                banSao.dispose();
            }
        };
    }
}
