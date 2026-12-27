package vn.clinicmanagement.desktop.modules.paraclinical.components;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

/** Coordinates measured from the 1586 x 846 specimen workspace reference. */
public final class LayMauBoCuc extends JPanel {
    private final int chieuRongThamChieu;
    private final int chieuCaoThamChieu;
    private final Map<Component, Rectangle> cacViTri = new LinkedHashMap<>();

    public LayMauBoCuc(int width, int height) {
        super(null);
        chieuRongThamChieu = width;
        chieuCaoThamChieu = height;
        setOpaque(false);
    }

    // Đặt vị trí
    public void place(Component component, int x, int y, int width, int height) {
        cacViTri.put(component, new Rectangle(x, y, width, height));
        add(component);
    }

    @Override public void doLayout() {
        double sx = getWidth() / (double) chieuRongThamChieu;
        double sy = getHeight() / (double) chieuCaoThamChieu;
        cacViTri.forEach((component, rect) -> component.setBounds(
                (int) Math.round(rect.x * sx), (int) Math.round(rect.y * sy),
                (int) Math.round((rect.x + rect.width) * sx) - (int) Math.round(rect.x * sx),
                (int) Math.round((rect.y + rect.height) * sy) - (int) Math.round(rect.y * sy)));
    }

    /** Scale typography from a single reference, without accumulating rounding errors. */
    public static void scale(Component component, double factor) {
        if (component instanceof JComponent cmpCanLamSangLayMauJc) {
            Font banGoc = (Font) cmpCanLamSangLayMauJc.getClientProperty("layMau.referenceFont");
            if (banGoc == null && cmpCanLamSangLayMauJc.getFont() != null) {
                banGoc = cmpCanLamSangLayMauJc.getFont();
                cmpCanLamSangLayMauJc.putClientProperty("layMau.referenceFont", banGoc);
            }
            if (banGoc != null) cmpCanLamSangLayMauJc.setFont(banGoc.deriveFont((float) (banGoc.getSize2D() * factor)));
            if (cmpCanLamSangLayMauJc.getBorder() instanceof EmptyBorder vien) {
                Insets le = (Insets) cmpCanLamSangLayMauJc.getClientProperty("layMau.referenceInsets");
                if (le == null) {
                    le = vien.getBorderInsets();
                    cmpCanLamSangLayMauJc.putClientProperty("layMau.referenceInsets", le);
                }
                cmpCanLamSangLayMauJc.setBorder(new EmptyBorder((int)(le.top * factor), (int)(le.left * factor),
                        (int)(le.bottom * factor), (int)(le.right * factor)));
            }
        }
        if (component instanceof Container khungChua) {
            for (Component con : khungChua.getComponents()) scale(con, factor);
        }
    }
}
