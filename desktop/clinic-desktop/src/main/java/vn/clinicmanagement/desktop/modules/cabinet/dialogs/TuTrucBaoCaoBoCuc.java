package vn.clinicmanagement.desktop.modules.cabinet.dialogs;

import javax.swing.*;
import java.awt.*;

/** Kích thước và vị trí thống nhất cho các hộp thoại tùy chọn báo cáo. */
final class TuTrucBaoCaoBoCuc {
    private static final int CHIEU_RONG_THANH_VIEN = 920;

    private TuTrucBaoCaoBoCuc() {}

    static void prepare(JDialog dialog, Window owner, JPanel pnlTuTrucBaoCaoCoThe) {
        for (Component con : pnlTuTrucBaoCaoCoThe.getComponents()) {
            if (con instanceof JComponent cmpTuTrucBaoCaoPhan) cmpTuTrucBaoCaoPhan.setAlignmentX(Component.LEFT_ALIGNMENT);
            if (con instanceof JPanel pnlTuTrucBaoCaoMuc) {
                pnlTuTrucBaoCaoMuc.setMaximumSize(new Dimension(Integer.MAX_VALUE, pnlTuTrucBaoCaoMuc.getPreferredSize().height));
            }
        }
        pnlTuTrucBaoCaoCoThe.setPreferredSize(new Dimension(CHIEU_RONG_THANH_VIEN - 24, pnlTuTrucBaoCaoCoThe.getPreferredSize().height));
        dialog.remove(pnlTuTrucBaoCaoCoThe);
        JScrollPane scrTuTrucBaoCaoCuon = new JScrollPane(pnlTuTrucBaoCaoCoThe);
        scrTuTrucBaoCaoCuon.setBorder(BorderFactory.createEmptyBorder());
        scrTuTrucBaoCaoCuon.getVerticalScrollBar().setUnitIncrement(20);
        dialog.add(scrTuTrucBaoCaoCuon, BorderLayout.CENTER);
        dialog.setResizable(false);
        dialog.pack();

        GraphicsConfiguration cauHinh = owner == null ? dialog.getGraphicsConfiguration()
                : owner.getGraphicsConfiguration();
        Rectangle khaDung = new Rectangle(cauHinh.getBounds());
        Insets le = Toolkit.getDefaultToolkit().getScreenInsets(cauHinh);
        khaDung.x += le.left;
        khaDung.y += le.top;
        khaDung.width -= le.left + le.right;
        khaDung.height -= le.top + le.bottom;
        dialog.setSize(Math.min(CHIEU_RONG_THANH_VIEN, khaDung.width - 32),
                Math.min(dialog.getHeight(), khaDung.height - 32));
        dialog.setLocationRelativeTo(owner);
        Point viTri = dialog.getLocation();
        dialog.setLocation(Math.max(khaDung.x, Math.min(viTri.x, khaDung.x + khaDung.width - dialog.getWidth())),
                Math.max(khaDung.y, Math.min(viTri.y, khaDung.y + khaDung.height - dialog.getHeight())));
        dialog.validate();
    }
}
