package vn.clinicmanagement.desktop.modules.examination.components.menus;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/**
 * Menu xổ xuống (Dropdown Menu) khi nhấn nút "Thuốc/VT ▾" trên thanh công cụ khám bệnh.
 * Khớp 100% chi tiết trong ảnh chụp mẫu hệ thống:
 * - Nhóm 1: Chỉ Định
 *   + Chỉ Định Thuốc        Ctrl+T
 *   + Chỉ Định Vật Tư
 *   + Chỉ Định Thực Phẩm Chức Năng
 * - Đường kẻ phân cách
 * - Nhóm 2: Hoàn Trả
 *   + Hoàn Trả Thuốc
 *   + Hoàn Trả Vật Tư
 */
public class ThuocVatTuBatLenMenu extends JPopupMenu {

    public ThuocVatTuBatLenMenu(Component parent, Consumer<String> onSelectAction) {
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createLineBorder(new Color(135, 148, 165), 1));

        // --- NHÓM 1: CHỈ ĐỊNH ---
        addSectionHeader("Chỉ Định");
        addMenuItemWithShortcut("Chỉ Định Thuốc", "Ctrl+T", onSelectAction);
        addMenuItemWithShortcut("Chỉ Định Vật Tư", null, onSelectAction);
        addMenuItemWithShortcut("Chỉ Định Thực Phẩm Chức Năng", null, onSelectAction);

        // Đường kẻ phân cách nhóm
        addSeparator();

        // --- NHÓM 2: HOÀN TRẢ ---
        addSectionHeader("Hoàn Trả");
        addMenuItemWithShortcut("Hoàn Trả Thuốc", null, onSelectAction);
        addMenuItemWithShortcut("Hoàn Trả Vật Tư", null, onSelectAction);
    }

    // Thêm mục phần đầu
    private void addSectionHeader(String title) {
        JLabel lblKhamBenhThuocVatTuBatTieuDe = new JLabel(title);
        lblKhamBenhThuocVatTuBatTieuDe.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhThuocVatTuBatTieuDe.setForeground(new Color(35, 45, 60));
        lblKhamBenhThuocVatTuBatTieuDe.setHorizontalAlignment(SwingConstants.LEFT);
        lblKhamBenhThuocVatTuBatTieuDe.setOpaque(true);
        lblKhamBenhThuocVatTuBatTieuDe.setBackground(new Color(236, 241, 248)); // Nền xám xanh nhạt phân nhóm chuẩn EHC
        lblKhamBenhThuocVatTuBatTieuDe.setBorder(new EmptyBorder(3, 12, 3, 10));
        lblKhamBenhThuocVatTuBatTieuDe.setPreferredSize(new Dimension(230, 22));
        lblKhamBenhThuocVatTuBatTieuDe.setMaximumSize(new Dimension(Short.MAX_VALUE, 22));
        lblKhamBenhThuocVatTuBatTieuDe.setAlignmentX(Component.LEFT_ALIGNMENT);

        add(lblKhamBenhThuocVatTuBatTieuDe);
    }

    // Thêm menu mục với phím tắt
    private void addMenuItemWithShortcut(String title, String shortcut, Consumer<String> onSelectAction) {
        JMenuItem mniKhamBenhThuocVatTuBatMucTrinhDon = new JMenuItem();
        mniKhamBenhThuocVatTuBatMucTrinhDon.setLayout(new BorderLayout());
        mniKhamBenhThuocVatTuBatMucTrinhDon.setBackground(Color.WHITE);
        mniKhamBenhThuocVatTuBatMucTrinhDon.setPreferredSize(new Dimension(230, 23));
        mniKhamBenhThuocVatTuBatMucTrinhDon.setMaximumSize(new Dimension(Short.MAX_VALUE, 23));
        mniKhamBenhThuocVatTuBatMucTrinhDon.setBorder(new EmptyBorder(2, 18, 2, 12));
        mniKhamBenhThuocVatTuBatMucTrinhDon.setCursor(new Cursor(Cursor.HAND_CURSOR));
        mniKhamBenhThuocVatTuBatMucTrinhDon.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblKhamBenhThuocVatTuBatTieuDe2 = new JLabel(title);
        lblKhamBenhThuocVatTuBatTieuDe2.setFont(UngDungPhongChu.THAN);
        lblKhamBenhThuocVatTuBatTieuDe2.setForeground(new Color(20, 25, 30));

        mniKhamBenhThuocVatTuBatMucTrinhDon.add(lblKhamBenhThuocVatTuBatTieuDe2, BorderLayout.WEST);

        if (shortcut != null && !shortcut.isEmpty()) {
            JLabel lblKhamBenhThuocVatTuBatShortcut = new JLabel(shortcut);
            lblKhamBenhThuocVatTuBatShortcut.setFont(UngDungPhongChu.NHO);
            lblKhamBenhThuocVatTuBatShortcut.setForeground(new Color(40, 40, 40));
            mniKhamBenhThuocVatTuBatMucTrinhDon.add(lblKhamBenhThuocVatTuBatShortcut, BorderLayout.EAST);
        }

        mniKhamBenhThuocVatTuBatMucTrinhDon.addMouseListener(new MouseAdapter() {
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                mniKhamBenhThuocVatTuBatMucTrinhDon.setBackground(new Color(220, 235, 250)); // Nền xanh nhạt khi rê chuột
            }

            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                mniKhamBenhThuocVatTuBatMucTrinhDon.setBackground(Color.WHITE);
            }
        });

        mniKhamBenhThuocVatTuBatMucTrinhDon.addActionListener(e -> {
            if (onSelectAction != null) {
                onSelectAction.accept(title);
            }
        });

        add(mniKhamBenhThuocVatTuBatMucTrinhDon);
    }

    // Thêm separator
    @Override
    public void addSeparator() {
        JSeparator sepKhamBenhThuocVatTuBatSep = new JSeparator(SwingConstants.HORIZONTAL);
        sepKhamBenhThuocVatTuBatSep.setForeground(new Color(210, 218, 228));
        sepKhamBenhThuocVatTuBatSep.setBackground(Color.WHITE);
        sepKhamBenhThuocVatTuBatSep.setPreferredSize(new Dimension(230, 2));
        sepKhamBenhThuocVatTuBatSep.setMaximumSize(new Dimension(Short.MAX_VALUE, 2));
        sepKhamBenhThuocVatTuBatSep.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(sepKhamBenhThuocVatTuBatSep);
    }
}
