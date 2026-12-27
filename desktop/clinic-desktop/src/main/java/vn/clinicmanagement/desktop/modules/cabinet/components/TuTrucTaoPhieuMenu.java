package vn.clinicmanagement.desktop.modules.cabinet.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicMenuItemUI;
import java.awt.*;
import java.util.function.Consumer;

/** Chỉ hiển thị loại chứng từ đang có luồng lưu và đọc lại hoàn chỉnh. */
public final class TuTrucTaoPhieuMenu extends JPopupMenu {
    private static final int CHIEU_RONG_THANH_VIEN = 246;
    private static final Color VIEN_THANH_VIEN = new Color(160, 160, 155);
    private static final Color LE_BEN = new Color(226, 226, 226);

    public TuTrucTaoPhieuMenu(Consumer<String> selected) {
        setName("tuTrucTaoPhieuMenu");
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Color.WHITE);
        setBorder(new LineBorder(VIEN_THANH_VIEN));
        getAccessibleContext().setAccessibleName("Tạo phiếu tủ trực vật tư");

        group("Cấp cơ số tủ trực");
        item("Nhập Bù Cơ Số Tủ Trực", false, selected);
        group("Điều chỉnh & hoàn trả tủ trực");
        item("Trả Vật Tư Về Kho Tổng", false, selected);
        item("Xuất Hủy / Hỏng Tủ Trực", true, selected);
    }

    // Gán các thao tác cho phép thao tác
    public void setActionsEnabled(boolean enabled) {
        for (Component con : getComponents()) {
            if (con instanceof JMenuItem mniTuTrucTaoPhieuPhanTu2) mniTuTrucTaoPhieuPhanTu2.setEnabled(enabled);
        }
    }

    // Nhóm
    private void group(String text) {
        JLabel lblTuTrucTaoPhieuTieuDe = new JLabel(text) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setPaint(new GradientPaint(0, 0, new Color(244, 244, 241),
                        0, getHeight(), new Color(218, 218, 216)));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        lblTuTrucTaoPhieuTieuDe.setFont(UngDungPhongChu.TU_TRUC_TRINH_DON_NHOM);
        lblTuTrucTaoPhieuTieuDe.setForeground(Color.BLACK);
        lblTuTrucTaoPhieuTieuDe.setBorder(new EmptyBorder(0, 10, 0, 4));
        size(lblTuTrucTaoPhieuTieuDe, 21);
        add(lblTuTrucTaoPhieuTieuDe);
    }

    // Xử lý mục
    private void item(String text, boolean separatorAbove, Consumer<String> selected) {
        JMenuItem mniTuTrucTaoPhieuPhanTu = new JMenuItem(text) {
            @Override protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                graphics.setColor(LE_BEN);
                graphics.drawLine(24, 0, 24, getHeight() - 1);
                if (separatorAbove) graphics.drawLine(32, 0, getWidth() - 3, 0);
            }
        };
        mniTuTrucTaoPhieuPhanTu.setUI(new BasicMenuItemUI() {
            @Override protected void installDefaults() {
                super.installDefaults();
                selectionBackground = new Color(216, 234, 251);
                selectionForeground = Color.BLACK;
            }
        });
        mniTuTrucTaoPhieuPhanTu.setFont(UngDungPhongChu.TRINH_DON_TU_TRUC);
        mniTuTrucTaoPhieuPhanTu.setForeground(Color.BLACK);
        mniTuTrucTaoPhieuPhanTu.setBackground(Color.WHITE);
        mniTuTrucTaoPhieuPhanTu.setOpaque(true);
        mniTuTrucTaoPhieuPhanTu.setBorder(new EmptyBorder(0, 32, 0, 3));
        mniTuTrucTaoPhieuPhanTu.setIconTextGap(0);
        mniTuTrucTaoPhieuPhanTu.setActionCommand(text);
        mniTuTrucTaoPhieuPhanTu.addActionListener(e -> { if (selected != null) selected.accept(e.getActionCommand()); });
        size(mniTuTrucTaoPhieuPhanTu, 22);
        add(mniTuTrucTaoPhieuPhanTu);
    }

    // Tính kích thước
    private static void size(JComponent cmpTuTrucTaoPhieuThanhPhan, int height) {
        cmpTuTrucTaoPhieuThanhPhan.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmpTuTrucTaoPhieuThanhPhan.setPreferredSize(new Dimension(CHIEU_RONG_THANH_VIEN - 2, height));
        cmpTuTrucTaoPhieuThanhPhan.setMinimumSize(new Dimension(CHIEU_RONG_THANH_VIEN - 2, height));
        cmpTuTrucTaoPhieuThanhPhan.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
    }
}
