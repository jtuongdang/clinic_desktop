package vn.clinicmanagement.desktop.modules.pharmacy.baocao;


import vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort.LoaiBaoCao;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.util.function.Consumer;

/** Menu Báo Cáo của phân hệ Nhà Thuốc theo bố cục tham chiếu. */
public final class NhaThuocBaoCaoMenu extends JPopupMenu {
    private static final int CHIEU_RONG = 278;
    private static final int CHIEU_CAO_DONG = 22;
    private static final Font CHU_MUC = new Font("Arial", Font.PLAIN, 12);

    public NhaThuocBaoCaoMenu(Consumer<LoaiBaoCao> onSelect) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Color.WHITE);
        setBorder(new LineBorder(new Color(163, 163, 155)));
        setFocusable(true);
        getAccessibleContext().setAccessibleName("Báo cáo nhà thuốc");

        addGroup("Phiếu");
        addGroup("Báo Cáo");
        for (LoaiBaoCao loai : LoaiBaoCao.values()) {
            addItem(loai, onSelect);
        }
    }

    // Thêm nhóm
    private void addGroup(String title) {
        JLabel lblNhaThuocBaoCaoTieuDe = new JLabel(title) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setPaint(new GradientPaint(0, 0, new Color(250, 250, 246),
                        0, getHeight(), new Color(234, 234, 228)));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(new Color(224, 224, 216));
                g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        lblNhaThuocBaoCaoTieuDe.setFont(CHU_MUC.deriveFont(Font.BOLD));
        lblNhaThuocBaoCaoTieuDe.setForeground(Color.BLACK);
        lblNhaThuocBaoCaoTieuDe.setBorder(new EmptyBorder(0, 8, 0, 4));
        sizeRow(lblNhaThuocBaoCaoTieuDe);
        add(lblNhaThuocBaoCaoTieuDe);
    }

    // Thêm mục
    private void addItem(LoaiBaoCao type, Consumer<LoaiBaoCao> callback) {
        JMenuItem mniNhaThuocBaoCaoPhanTu = new JMenuItem(type.title());
        mniNhaThuocBaoCaoPhanTu.setUI(new javax.swing.plaf.basic.BasicMenuItemUI() {
            {
                selectionBackground = new Color(153, 209, 255);
                selectionForeground = Color.BLACK;
            }
        });
        mniNhaThuocBaoCaoPhanTu.setFont(CHU_MUC);
        mniNhaThuocBaoCaoPhanTu.setForeground(Color.BLACK);
        mniNhaThuocBaoCaoPhanTu.setBackground(Color.WHITE);
        mniNhaThuocBaoCaoPhanTu.setOpaque(true);
        mniNhaThuocBaoCaoPhanTu.setBorder(new EmptyBorder(0, 20, 0, 8));
        mniNhaThuocBaoCaoPhanTu.setIconTextGap(0);
        mniNhaThuocBaoCaoPhanTu.addActionListener(e -> {
            if (callback != null) {
                callback.accept(type);
            }
        });
        sizeRow(mniNhaThuocBaoCaoPhanTu);
        add(mniNhaThuocBaoCaoPhanTu);
    }

    // Tính kích thước dòng
    private static void sizeRow(JComponent cmpNhaThuocBaoCaoThanhPhan) {
        cmpNhaThuocBaoCaoThanhPhan.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmpNhaThuocBaoCaoThanhPhan.setPreferredSize(new Dimension(CHIEU_RONG - 2, CHIEU_CAO_DONG));
        cmpNhaThuocBaoCaoThanhPhan.setMinimumSize(new Dimension(CHIEU_RONG - 2, CHIEU_CAO_DONG));
        cmpNhaThuocBaoCaoThanhPhan.setMaximumSize(new Dimension(Integer.MAX_VALUE, CHIEU_CAO_DONG));
    }
}
