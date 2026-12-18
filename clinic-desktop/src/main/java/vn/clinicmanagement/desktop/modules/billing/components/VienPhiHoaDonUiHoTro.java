package vn.clinicmanagement.desktop.modules.billing.components;

import vn.clinicmanagement.desktop.core.components.CoKieuBang;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.text.DecimalFormat;

/**
 * Bộ tiện ích tạo giao diện, bảng dữ liệu và biểu tượng vector cho màn hình Thu Ngân / Viện Phí.
 */
public final class VienPhiHoaDonUiHoTro {
    public static final Font CHU_MAU = UngDungPhongChu.THAN;
    public static final Color MAU_LUOI = new Color(214, 214, 214);

    private VienPhiHoaDonUiHoTro() {}

    // Tạo nhãn
    public static JLabel label(String text) {
        JLabel lblThuNganVienPhiHoaDonThongTin = new JLabel(text);
        lblThuNganVienPhiHoaDonThongTin.setFont(CHU_MAU);
        lblThuNganVienPhiHoaDonThongTin.setForeground(Color.BLACK);
        return lblThuNganVienPhiHoaDonThongTin;
    }

    // Xử lý tiền
    public static JLabel money(Color color) {
        JLabel lblThuNganVienPhiHoaDon0D = label("0đ");
        lblThuNganVienPhiHoaDon0D.setForeground(color);
        return lblThuNganVienPhiHoaDon0D;
    }

    // Xử lý chỉ số
    public static JPanel metric(String title, JLabel lblThuNganVienPhiHoaDonGiaTri) {
        JPanel pnlThuNganVienPhiHoaDonKhung = new JPanel(new BorderLayout());
        pnlThuNganVienPhiHoaDonKhung.setOpaque(false);
        pnlThuNganVienPhiHoaDonKhung.add(label(title), BorderLayout.CENTER);
        pnlThuNganVienPhiHoaDonKhung.add(lblThuNganVienPhiHoaDonGiaTri, BorderLayout.EAST);
        return pnlThuNganVienPhiHoaDonKhung;
    }

    // Xử lý ô nhập ô
    public static JPanel inputCell(String text, JComponent cmpThuNganVienPhiHoaDonTruong) {
        JPanel pnlThuNganVienPhiHoaDonKhung2 = new JPanel(new BorderLayout(6, 0));
        pnlThuNganVienPhiHoaDonKhung2.setOpaque(false);
        pnlThuNganVienPhiHoaDonKhung2.add(label(text), BorderLayout.WEST);
        pnlThuNganVienPhiHoaDonKhung2.add(cmpThuNganVienPhiHoaDonTruong, BorderLayout.CENTER);
        return pnlThuNganVienPhiHoaDonKhung2;
    }

    // Xử lý hộp chọn
    public static JComboBox<String> combo(String... choices) {
        JComboBox<String> cmpThuNganVienPhiHoaDonDieuKhien = new JComboBox<>(choices);
        cmpThuNganVienPhiHoaDonDieuKhien.setFont(CHU_MAU);
        cmpThuNganVienPhiHoaDonDieuKhien.setBackground(Color.WHITE);
        cmpThuNganVienPhiHoaDonDieuKhien.setUI(new javax.swing.plaf.basic.BasicComboBoxUI());
        cmpThuNganVienPhiHoaDonDieuKhien.setBorder(new LineBorder(new Color(150, 150, 150)));
        return cmpThuNganVienPhiHoaDonDieuKhien;
    }

    // Kiểm tra
    public static JCheckBox check(String title) {
        JCheckBox chkThuNganVienPhiHoaDonTuyChon = new JCheckBox(title, true);
        chkThuNganVienPhiHoaDonTuyChon.setFont(CHU_MAU);
        chkThuNganVienPhiHoaDonTuyChon.setOpaque(false);
        chkThuNganVienPhiHoaDonTuyChon.setIcon(new ThuNganBieuTuong("unchecked", 16));
        chkThuNganVienPhiHoaDonTuyChon.setSelectedIcon(new ThuNganBieuTuong("checked", 16));
        return chkThuNganVienPhiHoaDonTuyChon;
    }

    // Đọc chỉ mô hình dữ liệu
    public static DefaultTableModel readOnlyModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
    }

    // Xử lý design bảng
    public static CoKieuBang designTable(DefaultTableModel model) {
        CoKieuBang cmpThuNganVienPhiHoaDonBang = new CoKieuBang(model) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
            }
        };
        cmpThuNganVienPhiHoaDonBang.setFont(CHU_MAU);
        cmpThuNganVienPhiHoaDonBang.setRowHeight(24);
        cmpThuNganVienPhiHoaDonBang.setGridColor(MAU_LUOI);
        cmpThuNganVienPhiHoaDonBang.setShowHorizontalLines(false);
        cmpThuNganVienPhiHoaDonBang.setShowVerticalLines(false);
        cmpThuNganVienPhiHoaDonBang.setBackground(Color.WHITE);
        cmpThuNganVienPhiHoaDonBang.setFillsViewportHeight(true);
        cmpThuNganVienPhiHoaDonBang.setIntercellSpacing(new Dimension(1, 1));
        cmpThuNganVienPhiHoaDonBang.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        cmpThuNganVienPhiHoaDonBang.getTableHeader().setPreferredSize(new Dimension(100, 26));
        cmpThuNganVienPhiHoaDonBang.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer rdrThuNganVienPhiHoaDonDauTienCot = new DefaultTableCellRenderer();
        rdrThuNganVienPhiHoaDonDauTienCot.setHorizontalAlignment(SwingConstants.LEFT);
        cmpThuNganVienPhiHoaDonBang.getColumnModel().getColumn(0).setCellRenderer(rdrThuNganVienPhiHoaDonDauTienCot);

        DefaultTableCellRenderer rdrThuNganVienPhiHoaDonTieuDe = new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblThuNganVienPhiHoaDonNguoiPhuTrach, Object value,
                                                           boolean selected, boolean focused, int row, int column) {
                super.getTableCellRendererComponent(tblThuNganVienPhiHoaDonNguoiPhuTrach, value, selected, focused, row, column);
                setHorizontalAlignment(column == 0 ? SwingConstants.LEFT : SwingConstants.CENTER);
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 1, MAU_LUOI),
                        new EmptyBorder(0, column == 0 ? 39 : 0, 0, 0)));
                return this;
            }
        };
        rdrThuNganVienPhiHoaDonTieuDe.setHorizontalAlignment(SwingConstants.CENTER);
        rdrThuNganVienPhiHoaDonTieuDe.setFont(UngDungPhongChu.THAN_DAM);
        rdrThuNganVienPhiHoaDonTieuDe.setForeground(Color.BLACK);
        rdrThuNganVienPhiHoaDonTieuDe.setBackground(Color.WHITE);
        rdrThuNganVienPhiHoaDonTieuDe.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 1, MAU_LUOI));
        cmpThuNganVienPhiHoaDonBang.getTableHeader().setDefaultRenderer(rdrThuNganVienPhiHoaDonTieuDe);
        return cmpThuNganVienPhiHoaDonBang;
    }

    // Xử lý bảng cuộn
    public static JScrollPane tableScroll(JTable tblThuNganVienPhiHoaDonLe, boolean horizontal) {
        JScrollPane scrThuNganVienPhiHoaDonCuon = new JScrollPane(tblThuNganVienPhiHoaDonLe, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                horizontal ? JScrollPane.HORIZONTAL_SCROLLBAR_ALWAYS : JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrThuNganVienPhiHoaDonCuon.setColumnHeaderView(tblThuNganVienPhiHoaDonLe.getTableHeader());
        scrThuNganVienPhiHoaDonCuon.setBorder(BorderFactory.createEmptyBorder());
        scrThuNganVienPhiHoaDonCuon.getViewport().setBackground(Color.WHITE);
        scrThuNganVienPhiHoaDonCuon.getHorizontalScrollBar().setPreferredSize(new Dimension(100, 14));
        scrThuNganVienPhiHoaDonCuon.getHorizontalScrollBar().setUI(new javax.swing.plaf.metal.MetalScrollBarUI());
        return scrThuNganVienPhiHoaDonCuon;
    }

    // Xử lý thanh công cụ nút bấm
    public static JButton toolbarButton(String title, String icon) {
        JButton btnThuNganVienPhiHoaDonThaoTac = new JButton(title, new ThuNganBieuTuong(icon, 24));
        btnThuNganVienPhiHoaDonThaoTac.setFont(UngDungPhongChu.NHO);
        btnThuNganVienPhiHoaDonThaoTac.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnThuNganVienPhiHoaDonThaoTac.setHorizontalTextPosition(SwingConstants.CENTER);
        btnThuNganVienPhiHoaDonThaoTac.setMargin(new Insets(0, 0, 0, 0));
        btnThuNganVienPhiHoaDonThaoTac.setBorder(BorderFactory.createEmptyBorder());
        btnThuNganVienPhiHoaDonThaoTac.setFocusPainted(false);
        btnThuNganVienPhiHoaDonThaoTac.setContentAreaFilled(false);
        btnThuNganVienPhiHoaDonThaoTac.setIconTextGap(2);
        btnThuNganVienPhiHoaDonThaoTac.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btnThuNganVienPhiHoaDonThaoTac;
    }

    // Xử lý small tìm kiếm nút bấm
    public static JButton smallSearchButton() {
        JButton btnThuNganVienPhiHoaDonTimKiem = new JButton(new ThuNganBieuTuong("search", 18));
        btnThuNganVienPhiHoaDonTimKiem.setPreferredSize(new Dimension(26, 26));
        btnThuNganVienPhiHoaDonTimKiem.setBackground(new Color(248, 248, 248));
        btnThuNganVienPhiHoaDonTimKiem.setBorder(new LineBorder(new Color(180, 180, 180)));
        return btnThuNganVienPhiHoaDonTimKiem;
    }

    // Lấy giá trị an toàn tiền
    public static BigDecimal safeMoney(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }

    // Định dạng design tiền
    public static String formatDesignMoney(BigDecimal amount) {
        return new DecimalFormat("#,##0").format(amount == null ? BigDecimal.ZERO : amount) + "đ";
    }

    // Phân tích tiền tệ
    public static BigDecimal parseCurrency(String str) {
        if (str == null || str.isBlank()) return BigDecimal.ZERO;
        String daLamSach = str.replaceAll("[^0-9.-]", "");
        return daLamSach.isEmpty() ? BigDecimal.ZERO : new BigDecimal(daLamSach);
    }

    /** Biểu tượng vector thu ngân, vẽ rõ ở cả màn hình Retina. */
    public record ThuNganBieuTuong(String type, int size) implements Icon {
        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }

        // Vẽ biểu tượng trên giao diện
        @Override
        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.scale(size / 36.0, size / 36.0);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0, 112, 195));
            g.setStroke(new BasicStroke(3));
            switch (type) {
                case "menu" -> {
                    g.setStroke(new BasicStroke(4));
                    for (int yy : new int[]{8, 18, 28}) g.drawLine(1, yy, 35, yy);
                }
                case "search" -> {
                    g.setColor(new Color(184, 221, 242));
                    g.fillOval(12, 1, 22, 22);
                    g.setColor(new Color(85, 148, 188));
                    g.setStroke(new BasicStroke(1.5f));
                    g.drawOval(12, 1, 22, 22);
                    g.setStroke(new BasicStroke(5));
                    g.drawLine(14, 22, 2, 35);
                }
                case "refresh" -> {
                    g.setColor(new Color(0, 145, 215));
                    g.drawArc(6, 3, 25, 26, 35, 270);
                    g.fillPolygon(new int[]{27, 34, 34}, new int[]{6, 1, 13}, 3);
                    g.fillPolygon(new int[]{9, 2, 2}, new int[]{27, 33, 21}, 3);
                }
                case "print" -> {
                    g.setColor(new Color(115, 125, 130));
                    g.fillRoundRect(2, 12, 32, 16, 3, 3);
                    g.setColor(Color.WHITE);
                    g.fillRect(10, 1, 16, 15);
                    g.fillRect(9, 23, 18, 12);
                    g.setColor(new Color(80, 90, 100));
                    g.setStroke(new BasicStroke(1.5f));
                    g.drawRect(10, 1, 16, 15);
                    g.drawRect(9, 23, 18, 12);
                    g.setColor(new Color(0, 130, 185));
                    g.drawLine(12, 28, 24, 28);
                }
                case "checked", "unchecked" -> {
                    g.setColor(Color.WHITE);
                    g.fillRect(2, 2, 30, 30);
                    g.setColor(Color.GRAY);
                    g.setStroke(new BasicStroke(2));
                    g.drawRect(2, 2, 30, 30);
                    if ("checked".equals(type)) {
                        g.setColor(Color.DARK_GRAY);
                        g.setStroke(new BasicStroke(4));
                        g.drawPolyline(new int[]{7, 14, 28}, new int[]{17, 25, 8}, 3);
                    }
                }
                default -> {}
            }
            g.dispose();
        }
    }
}
