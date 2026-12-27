package vn.clinicmanagement.desktop.modules.reception.dangky;

import vn.clinicmanagement.desktop.modules.reception.giaodien.TiepDonKieuMau;

import java.awt.*;

/** Căn các trường theo tọa độ ngang của tk.png, co giãn theo chiều rộng thực tế. */
final class TiepDonBoCucMau implements LayoutManager {
    private final int chieuRongThamChieu;
    private final int chieuCaoThanhVien;
    private final int[][] cacCotThanhVien;

    TiepDonBoCucMau(int referenceWidth, int height, int[]... columns) {
        this.chieuRongThamChieu = referenceWidth;
        this.chieuCaoThanhVien = height;
        this.cacCotThanhVien = columns;
    }

    @Override public void addLayoutComponent(String name, Component component) { }
    @Override public void removeLayoutComponent(Component component) { }
    @Override public Dimension preferredLayoutSize(Container parent) { return new Dimension(chieuRongThamChieu, chieuCaoThanhVien); }
    @Override public Dimension minimumLayoutSize(Container parent) { return new Dimension(0, chieuCaoThanhVien); }
    @Override public void layoutContainer(Container parent) {
        double tyLe = parent.getWidth() / (double) chieuRongThamChieu;
        Component[] cacPhanTuCon = parent.getComponents();
        for (int i = 0; i < cacPhanTuCon.length && i < cacCotThanhVien.length; i++) {
            int[] cot = cacCotThanhVien[i];
            cacPhanTuCon[i].setBounds((int) Math.round(cot[0] * tyLe), (chieuCaoThanhVien - 20) / 2,
                    Math.max(0, (int) Math.round(cot[1] * tyLe)), 20);
            if (cacPhanTuCon[i] instanceof javax.swing.JLabel lblTiepDonBoCucMauThongTin) TiepDonKieuMau.fitLabel(lblTiepDonBoCucMauThongTin);
        }
    }
}
