package vn.clinicmanagement.desktop.modules.billing;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.util.function.Consumer;

/** Các chức năng đã kết nối trên màn hình Viện Phí. */
public final class VienPhiMenu extends JPopupMenu {

    public enum MucMenu {
        TONG_HOP_HOA_DON("Tổng Hợp Hóa Đơn Đã Tải"),
        TUY_CHON("Tùy Chọn"),
        DANH_SACH_PHIEU_THU("Danh Sách Phiếu Thu"),
        LOC_KHOA_PHONG("Lọc Khoa Phòng"),
        HOA_DON_CON_NO("Danh Sách Hóa Đơn Còn Nợ");

        private final String nhanThanhVien;

        MucMenu(String label) {
            this.nhanThanhVien = label;
        }

        // Tạo nhãn
        public String label() {
            return nhanThanhVien;
        }
    }

    private static final int CHIEU_RONG = 270;
    private static final int CHIEU_CAO_DONG = 24;
    private static final Font CHU_MUC = new Font("Arial", Font.PLAIN, 12);

    public VienPhiMenu(Consumer<MucMenu> onSelect) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Color.WHITE);
        setBorder(new LineBorder(new Color(163, 163, 155)));
        setFocusable(true);
        getAccessibleContext().setAccessibleName("Menu Viện Phí");

        addItem(MucMenu.TONG_HOP_HOA_DON, null, onSelect);
        addItem(MucMenu.TUY_CHON, createGearIcon(), onSelect);
        addItem(MucMenu.DANH_SACH_PHIEU_THU, null, onSelect);
        addItem(MucMenu.LOC_KHOA_PHONG, null, onSelect);
        addItem(MucMenu.HOA_DON_CON_NO, null, onSelect);
    }

    // Thêm mục
    private void addItem(MucMenu itemType, Icon icon, Consumer<MucMenu> callback) {
        JMenuItem mniThuNganVienPhiPhanTu = new JMenuItem(itemType.label(), icon);
        mniThuNganVienPhiPhanTu.setUI(new javax.swing.plaf.basic.BasicMenuItemUI() {
            {
                selectionBackground = new Color(153, 209, 255);
                selectionForeground = Color.BLACK;
            }
        });
        mniThuNganVienPhiPhanTu.setFont(CHU_MUC);
        mniThuNganVienPhiPhanTu.setForeground(Color.BLACK);
        mniThuNganVienPhiPhanTu.setBackground(Color.WHITE);
        mniThuNganVienPhiPhanTu.setOpaque(true);
        mniThuNganVienPhiPhanTu.setBorder(new EmptyBorder(0, icon != null ? 8 : 32, 0, 8));
        mniThuNganVienPhiPhanTu.setIconTextGap(8);
        mniThuNganVienPhiPhanTu.addActionListener(e -> {
            if (callback != null) {
                callback.accept(itemType);
            }
        });
        sizeRow(mniThuNganVienPhiPhanTu);
        add(mniThuNganVienPhiPhanTu);
    }

    // Tính kích thước dòng
    private static void sizeRow(JComponent cmpThuNganVienPhiThanhPhan) {
        cmpThuNganVienPhiThanhPhan.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmpThuNganVienPhiThanhPhan.setPreferredSize(new Dimension(CHIEU_RONG - 2, CHIEU_CAO_DONG));
        cmpThuNganVienPhiThanhPhan.setMinimumSize(new Dimension(CHIEU_RONG - 2, CHIEU_CAO_DONG));
        cmpThuNganVienPhiThanhPhan.setMaximumSize(new Dimension(Integer.MAX_VALUE, CHIEU_CAO_DONG));
    }

    // Tạo gear biểu tượng
    private static Icon createGearIcon() {
        return new Icon() {
            @Override public int getIconWidth() { return 16; }
            @Override public int getIconHeight() { return 16; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int cx = x + 8, cy = y + 8;
                g2.setColor(new Color(38, 128, 198));
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4.0;
                    int x1 = (int) Math.round(cx + Math.cos(a) * 5.0);
                    int y1 = (int) Math.round(cy + Math.sin(a) * 5.0);
                    int x2 = (int) Math.round(cx + Math.cos(a) * 7.0);
                    int y2 = (int) Math.round(cy + Math.sin(a) * 7.0);
                    g2.setStroke(new BasicStroke(2.2f));
                    g2.drawLine(x1, y1, x2, y2);
                }
                g2.fillOval(cx - 5, cy - 5, 10, 10);
                g2.setColor(Color.WHITE);
                g2.fillOval(cx - 2, cy - 2, 4, 4);
                g2.dispose();
            }
        };
    }
}
