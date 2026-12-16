package vn.clinicmanagement.desktop.modules.cabinet.dialogs;

import javax.swing.*;
import java.awt.*;

/** Kích thước và vị trí thống nhất cho các hộp thoại tùy chọn báo cáo. */
final class TuTrucBaoCaoBoCuc {
    private static final int WIDTH = 920;

    private TuTrucBaoCaoBoCuc() {}

    static void prepare(JDialog dialog, Window owner, JPanel body) {
        for (Component child : body.getComponents()) {
            if (child instanceof JComponent component) component.setAlignmentX(Component.LEFT_ALIGNMENT);
            if (child instanceof JPanel section) {
                section.setMaximumSize(new Dimension(Integer.MAX_VALUE, section.getPreferredSize().height));
            }
        }
        body.setPreferredSize(new Dimension(WIDTH - 24, body.getPreferredSize().height));
        dialog.remove(body);
        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        dialog.add(scroll, BorderLayout.CENTER);
        dialog.setResizable(false);
        dialog.pack();

        GraphicsConfiguration configuration = owner == null ? dialog.getGraphicsConfiguration()
                : owner.getGraphicsConfiguration();
        Rectangle available = new Rectangle(configuration.getBounds());
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(configuration);
        available.x += insets.left;
        available.y += insets.top;
        available.width -= insets.left + insets.right;
        available.height -= insets.top + insets.bottom;
        dialog.setSize(Math.min(WIDTH, available.width - 32),
                Math.min(dialog.getHeight(), available.height - 32));
        dialog.setLocationRelativeTo(owner);
        Point location = dialog.getLocation();
        dialog.setLocation(Math.max(available.x, Math.min(location.x, available.x + available.width - dialog.getWidth())),
                Math.max(available.y, Math.min(location.y, available.y + available.height - dialog.getHeight())));
        dialog.validate();
    }
}
