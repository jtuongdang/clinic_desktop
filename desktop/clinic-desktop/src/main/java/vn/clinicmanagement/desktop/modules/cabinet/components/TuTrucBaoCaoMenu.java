package vn.clinicmanagement.desktop.modules.cabinet.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicMenuItemUI;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

/** Menu báo cáo Tủ Trực / Kho Vật Tư với các luồng dữ liệu đã được kết nối. */
public final class TuTrucBaoCaoMenu extends JPopupMenu {
    private static final int CHIEU_RONG_THANH_VIEN = 315;
    private static final Color VIEN_THANH_VIEN = new Color(160, 160, 155);
    private static final Color LE_BEN = new Color(226, 226, 226);

    private static final List<String> CAC_BAO_CAO = List.of(
            "Báo Cáo Xuất Nhập Tồn",
            "Báo Cáo Xuất Vật Tư Theo Pk",
            "Báo Cáo Xuất Hao Phí Phòng Khám",
            "Báo Cáo Xuất Hao Phí Khoa Phòng",
            "Thống Kê Tồn Vật Tư Toàn Viện"
    );

    public TuTrucBaoCaoMenu(Consumer<String> onSelect) {
        setName("tuTrucBaoCaoMenu");
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Color.WHITE);
        setBorder(new LineBorder(VIEN_THANH_VIEN));
        getAccessibleContext().setAccessibleName("Danh sách báo cáo vật tư");

        for (String tieuDe : CAC_BAO_CAO) {
            addReportItem(tieuDe, onSelect);
        }
    }

    // Thêm báo cáo mục
    private void addReportItem(String text, Consumer<String> onSelect) {
        JMenuItem mniTuTrucBaoCaoPhanTu = new JMenuItem(text) {
            @Override protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                graphics.setColor(LE_BEN);
                graphics.drawLine(24, 0, 24, getHeight() - 1);
            }
        };
        mniTuTrucBaoCaoPhanTu.setUI(new BasicMenuItemUI() {
            @Override protected void installDefaults() {
                super.installDefaults();
                selectionBackground = new Color(255, 232, 166);
                selectionForeground = Color.BLACK;
            }
        });
        mniTuTrucBaoCaoPhanTu.setFont(UngDungPhongChu.TRINH_DON_TU_TRUC);
        mniTuTrucBaoCaoPhanTu.setForeground(Color.BLACK);
        mniTuTrucBaoCaoPhanTu.setBackground(Color.WHITE);
        mniTuTrucBaoCaoPhanTu.setOpaque(true);
        mniTuTrucBaoCaoPhanTu.setBorder(new EmptyBorder(0, 32, 0, 8));
        mniTuTrucBaoCaoPhanTu.setIconTextGap(0);
        mniTuTrucBaoCaoPhanTu.setActionCommand(text);
        mniTuTrucBaoCaoPhanTu.addActionListener(e -> {
            if (onSelect != null) onSelect.accept(e.getActionCommand());
        });
        mniTuTrucBaoCaoPhanTu.setAlignmentX(Component.LEFT_ALIGNMENT);
        mniTuTrucBaoCaoPhanTu.setPreferredSize(new Dimension(CHIEU_RONG_THANH_VIEN - 2, 22));
        mniTuTrucBaoCaoPhanTu.setMinimumSize(new Dimension(CHIEU_RONG_THANH_VIEN - 2, 22));
        mniTuTrucBaoCaoPhanTu.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        add(mniTuTrucBaoCaoPhanTu);
    }
}
