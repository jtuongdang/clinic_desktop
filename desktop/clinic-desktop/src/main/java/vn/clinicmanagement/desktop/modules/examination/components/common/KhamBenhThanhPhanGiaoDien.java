package vn.clinicmanagement.desktop.modules.examination.components.common;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Tiện ích dựng UI và định dạng số liệu dùng chung cho các màn hình chỉ định.
 */
public final class KhamBenhThanhPhanGiaoDien {

    private static final DecimalFormat DINH_DANG_TIEN;

    static {
        DecimalFormatSymbols sym = new DecimalFormatSymbols(Locale.US);
        sym.setGroupingSeparator(',');
        DINH_DANG_TIEN = new DecimalFormat("#,##0", sym);
    }

    private KhamBenhThanhPhanGiaoDien() {}

    // Tạo styled chỉ định thẻ khung
    public static JTabbedPane createStyledOrderTabbedPane(boolean roundedStyle) {
        JTabbedPane tabKhamBenhThanhPhanGiaoDienTp = new JTabbedPane();
        tabKhamBenhThanhPhanGiaoDienTp.setFont(UngDungPhongChu.THAN_DAM);
        tabKhamBenhThanhPhanGiaoDienTp.setBackground(roundedStyle ? new Color(214, 228, 245) : new Color(235, 240, 248));
        tabKhamBenhThanhPhanGiaoDienTp.setUI(new BasicTabbedPaneUI() {
            // Cài đặt defaults
            @Override
            protected void installDefaults() {
                super.installDefaults();
                if (roundedStyle) {
                    tabAreaInsets = new Insets(2, 4, 0, 4);
                    contentBorderInsets = new Insets(1, 0, 0, 0);
                    tabInsets = new Insets(4, 12, 4, 12);
                }
            }

            // Vẽ thẻ area
            @Override
            protected void paintTabArea(Graphics g, int tabPlacement, int selectedIndex) {
                if (roundedStyle) {
                    g.setColor(new Color(214, 228, 245));
                    g.fillRect(0, 0, tabPane.getWidth(), calculateTabAreaHeight(tabPlacement, runCount, maxTabHeight));
                }
                super.paintTabArea(g, tabPlacement, selectedIndex);
            }

            // Vẽ thẻ nền
            @Override
            protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex, int x, int y, int w, int h, boolean isSelected) {
                Graphics2D g2 = (Graphics2D) g.create();
                if (roundedStyle) {
                    g2.setColor(isSelected ? new Color(245, 248, 253) : new Color(204, 220, 240));
                    g2.fillRoundRect(x + 1, y + 1, w - 2, h + 2, 4, 4);
                } else {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(isSelected ? Color.WHITE : new Color(212, 226, 243));
                    g2.fillRect(x, y, w, h);
                }
                g2.dispose();
            }

            // Vẽ thẻ đường viền
            @Override
            protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex, int x, int y, int w, int h, boolean isSelected) {
                if (roundedStyle) {
                    g.setColor(isSelected ? new Color(150, 175, 205) : new Color(175, 195, 220));
                    g.drawRoundRect(x + 1, y + 1, w - 3, h + 2, 4, 4);
                } else {
                    g.setColor(new Color(175, 195, 220));
                    g.drawRect(x, y, w, h);
                }
            }

            // Vẽ nội dung đường viền
            @Override
            protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
                if (roundedStyle) {
                    int th = calculateTabAreaHeight(tabPlacement, runCount, maxTabHeight);
                    g.setColor(new Color(165, 185, 212));
                    g.drawLine(0, th, tabPane.getWidth(), th);
                } else {
                    super.paintContentBorder(g, tabPlacement, selectedIndex);
                }
            }

            // Vẽ tiêu điểm chỉ số xét nghiệm
            @Override
            protected void paintFocusIndicator(Graphics g, int tabPlacement, Rectangle[] rects, int tabIndex, Rectangle iconRect, Rectangle textRect, boolean isSelected) {}
        });
        return tabKhamBenhThanhPhanGiaoDienTp;
    }

    // Tạo thanh công cụ nút bấm
    public static JButton createToolbarButton(String text, String iconType, boolean hasDropdownArrow, boolean verticalText) {
        String vanBanNhan = hasDropdownArrow ? text + " ▾" : text;
        JButton btnKhamBenhThanhPhanGiaoDienThaoTac3 = new JButton(vanBanNhan, new ChiDinhKhamBenhBieuTuong.SuppliesToolbarIcon(iconType));
        btnKhamBenhThanhPhanGiaoDienThaoTac3.setFont(verticalText ? UngDungPhongChu.NHO : UngDungPhongChu.THAN);
        btnKhamBenhThanhPhanGiaoDienThaoTac3.setForeground(new Color(20, 25, 35));
        if (verticalText) {
            btnKhamBenhThanhPhanGiaoDienThaoTac3.setVerticalTextPosition(SwingConstants.BOTTOM);
            btnKhamBenhThanhPhanGiaoDienThaoTac3.setHorizontalTextPosition(SwingConstants.CENTER);
            btnKhamBenhThanhPhanGiaoDienThaoTac3.setIconTextGap(2);
            btnKhamBenhThanhPhanGiaoDienThaoTac3.setBorder(new EmptyBorder(2, 6, 2, 6));
        } else {
            btnKhamBenhThanhPhanGiaoDienThaoTac3.setBorder(new EmptyBorder(4, 10, 4, 10));
        }
        btnKhamBenhThanhPhanGiaoDienThaoTac3.setFocusPainted(false);
        btnKhamBenhThanhPhanGiaoDienThaoTac3.setContentAreaFilled(false);
        btnKhamBenhThanhPhanGiaoDienThaoTac3.setOpaque(false);
        btnKhamBenhThanhPhanGiaoDienThaoTac3.setCursor(new Cursor(Cursor.HAND_CURSOR));
        Color mauNenKhiReChuot = verticalText ? new Color(228, 236, 248) : new Color(230, 238, 250);
        btnKhamBenhThanhPhanGiaoDienThaoTac3.addMouseListener(new MouseAdapter() {
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                btnKhamBenhThanhPhanGiaoDienThaoTac3.setBackground(mauNenKhiReChuot);
                btnKhamBenhThanhPhanGiaoDienThaoTac3.setOpaque(true);
            }

            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                btnKhamBenhThanhPhanGiaoDienThaoTac3.setOpaque(false);
            }
        });
        return btnKhamBenhThanhPhanGiaoDienThaoTac3;
    }

    // Tạo phần chân nút bấm
    public static JButton createFooterButton(String text, Icon icon, int width, Color textColor) {
        JButton btnKhamBenhThanhPhanGiaoDienThaoTac2 = new JButton(text, icon);
        btnKhamBenhThanhPhanGiaoDienThaoTac2.setFont(UngDungPhongChu.THAN_DAM);
        if (textColor != null) btnKhamBenhThanhPhanGiaoDienThaoTac2.setForeground(textColor);
        btnKhamBenhThanhPhanGiaoDienThaoTac2.setBackground(Color.WHITE);
        btnKhamBenhThanhPhanGiaoDienThaoTac2.setFocusPainted(false);
        btnKhamBenhThanhPhanGiaoDienThaoTac2.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhThanhPhanGiaoDienThaoTac2.setPreferredSize(new Dimension(width, 28));
        btnKhamBenhThanhPhanGiaoDienThaoTac2.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 208), 1),
                new EmptyBorder(2, 4, 2, 4)));
        return btnKhamBenhThanhPhanGiaoDienThaoTac2;
    }

    // Tạo mini browse nút bấm
    public static JButton createMiniBrowseButton(int width, int height) {
        JButton btnKhamBenhThanhPhanGiaoDienThaoTac = new JButton("...");
        btnKhamBenhThanhPhanGiaoDienThaoTac.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhThanhPhanGiaoDienThaoTac.setPreferredSize(new Dimension(width, height));
        btnKhamBenhThanhPhanGiaoDienThaoTac.setMargin(new Insets(0, 0, 0, 0));
        btnKhamBenhThanhPhanGiaoDienThaoTac.setBackground(new Color(242, 244, 248));
        btnKhamBenhThanhPhanGiaoDienThaoTac.setFocusPainted(false);
        btnKhamBenhThanhPhanGiaoDienThaoTac.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhThanhPhanGiaoDienThaoTac.setBorder(new LineBorder(new Color(185, 195, 208), 1));
        return btnKhamBenhThanhPhanGiaoDienThaoTac;
    }

    // Tạo chỉ số hộp
    public static JPanel createMetricBox(String title, JLabel lblKhamBenhThanhPhanGiaoDienGiaTriNhan) {
        JPanel pnlKhamBenhThanhPhanGiaoDienKhung = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        pnlKhamBenhThanhPhanGiaoDienKhung.setOpaque(false);
        JLabel lblKhamBenhThanhPhanGiaoDienTieuDe = new JLabel(title);
        lblKhamBenhThanhPhanGiaoDienTieuDe.setFont(UngDungPhongChu.NHO);
        lblKhamBenhThanhPhanGiaoDienTieuDe.setForeground(new Color(45, 50, 60));
        pnlKhamBenhThanhPhanGiaoDienKhung.add(lblKhamBenhThanhPhanGiaoDienTieuDe);
        pnlKhamBenhThanhPhanGiaoDienKhung.add(lblKhamBenhThanhPhanGiaoDienGiaTriNhan);
        return pnlKhamBenhThanhPhanGiaoDienKhung;
    }

    // Tạo chỉ số nhãn
    public static JPanel createMetricLabel(String title, String val, Color valColor) {
        JLabel lblKhamBenhThanhPhanGiaoDienGiaTri = new JLabel(val);
        lblKhamBenhThanhPhanGiaoDienGiaTri.setFont(UngDungPhongChu.THAN_DAM);
        lblKhamBenhThanhPhanGiaoDienGiaTri.setForeground(valColor);
        return createMetricBox(title, lblKhamBenhThanhPhanGiaoDienGiaTri);
    }

    // Xử lý mở rộng tất cả nodes
    public static void expandAllNodes(JTree treKhamBenhThanhPhanGiaoDienDanhMuc, int startingIndex, int rowCount) {
        for (int i = startingIndex; i < rowCount; ++i) {
            treKhamBenhThanhPhanGiaoDienDanhMuc.expandRow(i);
        }
        if (treKhamBenhThanhPhanGiaoDienDanhMuc.getRowCount() != rowCount) {
            expandAllNodes(treKhamBenhThanhPhanGiaoDienDanhMuc, rowCount, treKhamBenhThanhPhanGiaoDienDanhMuc.getRowCount());
        }
    }

    // Định dạng tiền
    public static synchronized String formatMoney(BigDecimal value) {
        return DINH_DANG_TIEN.format(value != null ? value : BigDecimal.ZERO);
    }

    // Phân tích decimal safe
    public static BigDecimal parseDecimalSafe(String raw) {
        if (raw == null || raw.isBlank()) return BigDecimal.ZERO;
        try {
            return new BigDecimal(raw.replace(",", "").trim());
        } catch (NumberFormatException ex) {
            return BigDecimal.ZERO;
        }
    }

    // Lấy giá trị an toàn nội dung chữ
    public static String safeText(String val, String fallback) {
        return val != null && !val.isBlank() ? val.trim() : fallback;
    }
}
