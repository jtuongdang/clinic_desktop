package vn.clinicmanagement.desktop.modules.pharmacy.giaodien;


import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.util.function.Consumer;

/** Các loại phiếu có luồng xử lý tại kho nhà thuốc. */
public final class NhaThuocTaoPhieuMenu extends JPopupMenu {
    public static final String NHAP_NCC = "Nhập Thuốc Từ Nhà Cung Cấp";
    public static final String XUAT_LE = "Xuất Thuốc Cho Khách Hàng";
    private static final int CHIEU_RONG = 246;
    private static final int CHIEU_CAO_DONG = 19;
    private static final Font CHU_MUC = new Font("Arial", Font.PLAIN, 12);

    public NhaThuocTaoPhieuMenu(Consumer<String> khiChonLoaiPhieu) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Color.WHITE);
        setBorder(new LineBorder(new Color(163, 163, 155)));
        setFocusable(true);
        getAccessibleContext().setAccessibleName("Tạo phiếu nhà thuốc");
        addGroup("Nhà Cung Cấp");
        addItem(NHAP_NCC, khiChonLoaiPhieu);
        addGroup("Khách Hàng");
        addItem(XUAT_LE, khiChonLoaiPhieu);
    }

    /** Tiêu đề nhóm là nhãn, không thể chọn như một loại phiếu. */
    private void addGroup(String title) {
        JLabel lblNhaThuocTaoPhieuTieuDe = new JLabel(title) {
            @Override protected void paintComponent(Graphics graphics) {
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
        lblNhaThuocTaoPhieuTieuDe.setFont(CHU_MUC.deriveFont(Font.BOLD));
        lblNhaThuocTaoPhieuTieuDe.setForeground(Color.BLACK);
        lblNhaThuocTaoPhieuTieuDe.setBorder(new EmptyBorder(0, 8, 0, 4));
        sizeRow(lblNhaThuocTaoPhieuTieuDe);
        add(lblNhaThuocTaoPhieuTieuDe);
    }

    /** Mỗi mục phát lại tên loại phiếu để màn hình nối xử lý nghiệp vụ sau. */
    private void addItem(String title, Consumer<String> callback) {
        JMenuItem mniNhaThuocTaoPhieuPhanTu = new JMenuItem(title);
        mniNhaThuocTaoPhieuPhanTu.setUI(new javax.swing.plaf.basic.BasicMenuItemUI());
        mniNhaThuocTaoPhieuPhanTu.setFont(CHU_MUC);
        mniNhaThuocTaoPhieuPhanTu.setForeground(Color.BLACK);
        mniNhaThuocTaoPhieuPhanTu.setBackground(Color.WHITE);
        mniNhaThuocTaoPhieuPhanTu.setOpaque(true);
        mniNhaThuocTaoPhieuPhanTu.setBorder(new EmptyBorder(0, 28, 0, 4));
        mniNhaThuocTaoPhieuPhanTu.setIconTextGap(0);
        mniNhaThuocTaoPhieuPhanTu.addActionListener(e -> { if (callback != null) callback.accept(title); });
        sizeRow(mniNhaThuocTaoPhieuPhanTu);
        add(mniNhaThuocTaoPhieuPhanTu);
    }

    // Tính kích thước dòng
    private static void sizeRow(JComponent cmpNhaThuocTaoPhieuThanhPhan) {
        cmpNhaThuocTaoPhieuThanhPhan.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmpNhaThuocTaoPhieuThanhPhan.setPreferredSize(new Dimension(CHIEU_RONG - 2, CHIEU_CAO_DONG));
        cmpNhaThuocTaoPhieuThanhPhan.setMinimumSize(new Dimension(CHIEU_RONG - 2, CHIEU_CAO_DONG));
        cmpNhaThuocTaoPhieuThanhPhan.setMaximumSize(new Dimension(Integer.MAX_VALUE, CHIEU_CAO_DONG));
    }
}
