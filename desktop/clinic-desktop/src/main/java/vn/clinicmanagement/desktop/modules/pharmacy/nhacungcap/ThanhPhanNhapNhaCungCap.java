package vn.clinicmanagement.desktop.modules.pharmacy.nhacungcap;

import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocBieuTuong;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.Objects;

/** Tiện ích dựng điều khiển, định dạng số và bố cục co giãn dùng chung cho màn hình kho/nhà thuốc. */
public final class ThanhPhanNhapNhaCungCap {
    static final Font CHU = new Font("Arial", Font.PLAIN, 13);
    static final Color VIEN = new Color(160, 160, 160);
    static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    static final NumberFormat TIEN_DINH_DANG = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));

    private ThanhPhanNhapNhaCungCap() {}

    // Phân tích decimal
    static BigDecimal parseDecimal(String raw) {
        String daLamSach = Objects.toString(raw, "").trim().replace(",", "");
        if (daLamSach.isEmpty()) return BigDecimal.ZERO;
        return new BigDecimal(daLamSach);
    }

    // Định dạng decimal
    static String formatDecimal(BigDecimal v) {
        return v == null ? "0" : v.stripTrailingZeros().toPlainString();
    }

    // Xử lý doc bộ lắng nghe sự kiện
    static DocumentListener readListener(Runnable r) {
        return new DocumentListener() {
            // Cập nhật giao diện khi thêm chữ vào ô nhập
            public void insertUpdate(DocumentEvent e) { r.run(); }
            // Cập nhật giao diện khi xóa chữ trong ô nhập
            public void removeUpdate(DocumentEvent e) { r.run(); }
            // Cập nhật giao diện khi nội dung ô nhập thay đổi
            public void changedUpdate(DocumentEvent e) { r.run(); }
        };
    }

    // Tạo nhãn
    static JLabel label(String title) {
        JLabel lblNhaThuocNhapNhaCungCapThongTin = new JLabel(title);
        lblNhaThuocNhapNhaCungCapThongTin.setFont(CHU);
        lblNhaThuocNhapNhaCungCapThongTin.setForeground(Color.BLACK);
        return lblNhaThuocNhapNhaCungCapThongTin;
    }

    // Xử lý số tiền
    static JLabel amount(Color color) {
        JLabel lblNhaThuocNhapNhaCungCap0D = label("0đ");
        lblNhaThuocNhapNhaCungCap0D.setFont(CHU.deriveFont(16f));
        lblNhaThuocNhapNhaCungCap0D.setForeground(color);
        lblNhaThuocNhapNhaCungCap0D.setHorizontalAlignment(SwingConstants.RIGHT);
        lblNhaThuocNhapNhaCungCap0D.setPreferredSize(new Dimension(101, 25));
        return lblNhaThuocNhapNhaCungCap0D;
    }

    // Xử lý hôm nay
    static String today() {
        return LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    // Xử lý chuỗi hiển thị
    static JTextField text(String value) {
        JTextField txtNhaThuocNhapNhaCungCapNoiDung = new JTextField(value);
        txtNhaThuocNhapNhaCungCapNoiDung.setFont(CHU);
        txtNhaThuocNhapNhaCungCapNoiDung.setBackground(Color.WHITE);
        txtNhaThuocNhapNhaCungCapNoiDung.setBorder(new CompoundBorder(new LineBorder(VIEN), new EmptyBorder(0, 4, 0, 3)));
        return txtNhaThuocNhapNhaCungCapNoiDung;
    }

    // Xử lý số
    static JTextField number() {
        JTextField txtNhaThuocNhapNhaCungCapNoiDung2 = text("0");
        txtNhaThuocNhapNhaCungCapNoiDung2.setHorizontalAlignment(SwingConstants.CENTER);
        return txtNhaThuocNhapNhaCungCapNoiDung2;
    }

    /** Ô ngày giữ đủ ngày/tháng/năm trong chiều rộng của bản thiết kế. */
    static JPanel dateBox(JTextField txtNhaThuocNhapNhaCungCapGiaTri) {
        JPanel pnlNhaThuocNhapNhaCungCapKhung = new JPanel(new BorderLayout());
        pnlNhaThuocNhapNhaCungCapKhung.setBackground(Color.WHITE);
        pnlNhaThuocNhapNhaCungCapKhung.setBorder(new LineBorder(VIEN));
        txtNhaThuocNhapNhaCungCapGiaTri.setBorder(new EmptyBorder(0, 2, 0, 0));
        pnlNhaThuocNhapNhaCungCapKhung.add(txtNhaThuocNhapNhaCungCapGiaTri, BorderLayout.CENTER);
        JLabel lblNhaThuocNhapNhaCungCapMuiTen = new JLabel(NhaThuocBieuTuong.createSmallArrowDownIcon());
        lblNhaThuocNhapNhaCungCapMuiTen.setPreferredSize(new Dimension(14, 20));
        lblNhaThuocNhapNhaCungCapMuiTen.setBorder(new MatteBorder(0, 1, 0, 0, VIEN));
        pnlNhaThuocNhapNhaCungCapKhung.add(lblNhaThuocNhapNhaCungCapMuiTen, BorderLayout.EAST);
        return pnlNhaThuocNhapNhaCungCapKhung;
    }

    // Xử lý hộp chọn
    static JComboBox<Object> combo(String value) {
        JComboBox<Object> cmpNhaThuocNhapNhaCungCapDieuKhien = new JComboBox<>(value.isEmpty() ? new Object[]{} : new Object[]{value});
        cmpNhaThuocNhapNhaCungCapDieuKhien.setFont(CHU);
        cmpNhaThuocNhapNhaCungCapDieuKhien.setBackground(Color.WHITE);
        cmpNhaThuocNhapNhaCungCapDieuKhien.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton btnNhaThuocNhapNhaCungCapThaoTac = new javax.swing.plaf.basic.BasicArrowButton(SwingConstants.SOUTH, Color.WHITE, VIEN, Color.GRAY, Color.WHITE);
                btnNhaThuocNhapNhaCungCapThaoTac.setPreferredSize(new Dimension(14, 18));
                return btnNhaThuocNhapNhaCungCapThaoTac;
            }
        });
        DefaultListCellRenderer rdrNhaThuocNhapNhaCungCapBoVe = new DefaultListCellRenderer();
        rdrNhaThuocNhapNhaCungCapBoVe.setBorder(new EmptyBorder(0, 2, 0, 0));
        cmpNhaThuocNhapNhaCungCapDieuKhien.setRenderer(rdrNhaThuocNhapNhaCungCapBoVe);
        if (value.matches("\\d{2}/\\d{2}/\\d{4}")) cmpNhaThuocNhapNhaCungCapDieuKhien.setFont(CHU.deriveFont(12f));
        cmpNhaThuocNhapNhaCungCapDieuKhien.setBorder(new LineBorder(VIEN));
        return cmpNhaThuocNhapNhaCungCapDieuKhien;
    }

    // Xử lý bảng
    static JTable table(String[] columns, int[] widths) {
        JTable tblNhaThuocNhapNhaCungCapDanhSach = new JTable(new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        });
        tblNhaThuocNhapNhaCungCapDanhSach.setFont(CHU);
        tblNhaThuocNhapNhaCungCapDanhSach.setRowHeight(27);
        tblNhaThuocNhapNhaCungCapDanhSach.setBackground(Color.WHITE);
        tblNhaThuocNhapNhaCungCapDanhSach.setGridColor(new Color(230, 230, 230));
        tblNhaThuocNhapNhaCungCapDanhSach.setFillsViewportHeight(true);
        tblNhaThuocNhapNhaCungCapDanhSach.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        tblNhaThuocNhapNhaCungCapDanhSach.getTableHeader().setFont(CHU.deriveFont(12f));
        tblNhaThuocNhapNhaCungCapDanhSach.getTableHeader().setPreferredSize(new Dimension(100, 27));
        tblNhaThuocNhapNhaCungCapDanhSach.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer rdrNhaThuocNhapNhaCungCapTieuDe = new DefaultTableCellRenderer();
        rdrNhaThuocNhapNhaCungCapTieuDe.setFont(CHU);
        rdrNhaThuocNhapNhaCungCapTieuDe.setBackground(Color.WHITE);
        rdrNhaThuocNhapNhaCungCapTieuDe.setHorizontalAlignment(SwingConstants.CENTER);
        rdrNhaThuocNhapNhaCungCapTieuDe.setBorder(new MatteBorder(0, 0, 1, 1, new Color(232, 232, 232)));
        tblNhaThuocNhapNhaCungCapDanhSach.getTableHeader().setDefaultRenderer(rdrNhaThuocNhapNhaCungCapTieuDe);
        for (int i = 0; i < widths.length; i++) tblNhaThuocNhapNhaCungCapDanhSach.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        if (columns.length > 3) {
            DefaultTableCellRenderer rdrNhaThuocNhapNhaCungCapTieuDeTen = new DefaultTableCellRenderer();
            rdrNhaThuocNhapNhaCungCapTieuDeTen.setHorizontalAlignment(SwingConstants.LEFT);
            rdrNhaThuocNhapNhaCungCapTieuDeTen.setBackground(Color.WHITE);
            rdrNhaThuocNhapNhaCungCapTieuDeTen.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 1, new Color(232, 232, 232)), new EmptyBorder(0, 4, 0, 0)));
            tblNhaThuocNhapNhaCungCapDanhSach.getColumnModel().getColumn(2).setHeaderRenderer(rdrNhaThuocNhapNhaCungCapTieuDeTen);
        }
        return tblNhaThuocNhapNhaCungCapDanhSach;
    }

    // Cuộn tới
    static JScrollPane scroll(JTable tblNhaThuocNhapNhaCungCapDanhSach2, boolean horizontal) {
        JScrollPane scrNhaThuocNhapNhaCungCapVungCuon = new JScrollPane(tblNhaThuocNhapNhaCungCapDanhSach2, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                horizontal ? JScrollPane.HORIZONTAL_SCROLLBAR_ALWAYS : JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrNhaThuocNhapNhaCungCapVungCuon.setColumnHeaderView(tblNhaThuocNhapNhaCungCapDanhSach2.getTableHeader());
        scrNhaThuocNhapNhaCungCapVungCuon.setBorder(new LineBorder(VIEN));
        scrNhaThuocNhapNhaCungCapVungCuon.getViewport().setBackground(Color.WHITE);
        scrNhaThuocNhapNhaCungCapVungCuon.getHorizontalScrollBar().setPreferredSize(new Dimension(100, 17));
        return scrNhaThuocNhapNhaCungCapVungCuon;
    }

    // Tạo nút
    public static JButton button(String title, String icon) {
        JButton btnNhaThuocNhapNhaCungCapThaoTac3 = new JButton(title, new PhieuBieuTuong(icon));
        btnNhaThuocNhapNhaCungCapThaoTac3.setFont(CHU);
        btnNhaThuocNhapNhaCungCapThaoTac3.setFocusPainted(false);
        btnNhaThuocNhapNhaCungCapThaoTac3.setContentAreaFilled(false);
        btnNhaThuocNhapNhaCungCapThaoTac3.setBorder(new EmptyBorder(0, 0, 0, 0));
        btnNhaThuocNhapNhaCungCapThaoTac3.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btnNhaThuocNhapNhaCungCapThaoTac3;
    }

    // Xử lý thanh toán nút bấm
    static JButton paymentButton(String title, String type) {
        JButton btnNhaThuocNhapNhaCungCapThaoTac2 = button(title, type);
        btnNhaThuocNhapNhaCungCapThaoTac2.setFont(CHU.deriveFont(12f));
        Icon banGoc = btnNhaThuocNhapNhaCungCapThaoTac2.getIcon();
        btnNhaThuocNhapNhaCungCapThaoTac2.setIcon(new Icon() {
            // Trả về chiều rộng biểu tượng
            public int getIconWidth() { return 15; }
            // Trả về chiều cao biểu tượng
            public int getIconHeight() { return 16; }
            // Vẽ biểu tượng trên giao diện
            public void paintIcon(Component c, Graphics graphics, int x, int y) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.translate(x, y);
                g.scale(.56, .56);
                banGoc.paintIcon(c, g, 0, 0);
                g.dispose();
            }
        });
        return btnNhaThuocNhapNhaCungCapThaoTac2;
    }

    /** Mỗi vùng giữ tọa độ thiết kế riêng, tránh chồng ô khi đổi kích thước cửa sổ. */
    public static final class MauPanel extends JPanel {
        private final int chieuRongThamChieu;
        public MauPanel(int height) { this(height, 1580); }
        public MauPanel(int height, int width) {
            super(null);
            chieuRongThamChieu = width;
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(Math.min(width, 1240), height));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        }

        // Đặt vị trí
        public void place(JComponent cmpNhaThuocNhapNhaCungCapThanhPhan, int x, int y, int w, int h) {
            cmpNhaThuocNhapNhaCungCapThanhPhan.putClientProperty("khungMau", new Rectangle(x, y, w, h));
            add(cmpNhaThuocNhapNhaCungCapThanhPhan);
        }

        @Override public void doLayout() {
            double tyLe = getWidth() / (double) chieuRongThamChieu;
            for (Component c : getComponents()) {
                Rectangle r = (Rectangle) ((JComponent) c).getClientProperty("khungMau");
                c.setBounds((int) Math.round(r.x * tyLe), r.y, (int) Math.round(r.width * tyLe), r.height);
            }
        }
    }

    private record PhieuBieuTuong(String type) implements Icon {
        // Trả về chiều rộng biểu tượng
        public int getIconWidth() { return type.equals("menu") ? 30 : 26; }
        // Trả về chiều cao biểu tượng
        public int getIconHeight() { return 27; }
        // Vẽ biểu tượng trên giao diện
        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setStroke(new BasicStroke(3));
            g.setColor(new Color(0, 137, 218));
            switch (type) {
                case "menu" -> { for (int yy : new int[]{5, 13, 21}) g.drawLine(2, yy, 28, yy); }
                case "check" -> { g.setColor(new Color(20, 25, 220)); g.drawPolyline(new int[]{2, 10, 24}, new int[]{13, 21, 5}, 3); }
                case "save" -> { g.setColor(new Color(130, 125, 170)); g.drawRect(2, 2, 22, 23); g.drawRect(8, 3, 10, 7); g.drawRect(6, 16, 14, 8); }
                case "plus" -> { g.setStroke(new BasicStroke(2)); g.drawLine(7, 6, 7, 20); g.drawLine(0, 13, 14, 13); }
                default -> { g.setColor(Color.GRAY); g.setStroke(new BasicStroke(2)); g.drawLine(5, 7, 17, 19); g.drawLine(17, 7, 5, 19); }
            }
            g.dispose();
        }
    }
}
