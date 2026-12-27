package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

/**
 * Hộp thoại thông báo xác nhận chuyển phòng khám:
 * "Xác nhận chuyển phòng khám"
 * Khớp 100% media_1793381484099_6087d085.jpg:
 * - Icon hỏi chấm (?) tròn màu xanh dương
 * - Nội dung:
 *   "Thao tác này sẽ xóa bệnh nhân khỏi phòng khám hiện tại và chuyển bệnh nhân sang phòng khám mới.
 *    Bạn có chắc chắn muốn chuyển phòng khám không ?"
 * - 2 nút hành động:
 *   + "Có" (icon check xanh lá)
 *   + "Không" (icon chữ X đỏ)
 */
public class XacNhanChuyenPhongKhamHopThoai extends JDialog {

    private boolean daXacNhanThanhVien = false;

    public XacNhanChuyenPhongKhamHopThoai(Window owner) {
        super(owner, "Xác nhận chuyển phòng khám", ModalityType.APPLICATION_MODAL);
        initComponents();
    }

    // Hiển thị xác nhận
    public static boolean showConfirm(Component parent) {
        Window cuaSo = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        XacNhanChuyenPhongKhamHopThoai dlg = new XacNhanChuyenPhongKhamHopThoai(cuaSo);
        dlg.setVisible(true);
        return dlg.isConfirmed();
    }

    // Kiểm tra xem có phải confirmed
    public boolean isConfirmed() {
        return daXacNhanThanhVien;
    }

    // Khởi tạo các thành phần giao diện
    private void initComponents() {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel pnlKhamBenhXacNhanChuyenPhongChinh = createDialogPanel(() -> {
            daXacNhanThanhVien = true;
            dispose();
        }, () -> {
            daXacNhanThanhVien = false;
            dispose();
        });

        setContentPane(pnlKhamBenhXacNhanChuyenPhongChinh);
        pack();
        setLocationRelativeTo(getOwner());

        // Phím Esc để đóng (Không), phím Enter để chọn Có
        addKeyListener(new KeyAdapter() {
            // Xử lý khi người dùng nhấn phím
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    daXacNhanThanhVien = false;
                    dispose();
                } else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    daXacNhanThanhVien = true;
                    dispose();
                }
            }
        });
    }

    /**
     * Tạo panel nội dung của dialog (dùng chung cho cả Dialog thực tế và Offscreen Preview)
     */
    public static JPanel createDialogPanel(Runnable onConfirm, Runnable onCancel) {
        JPanel pnlKhamBenhXacNhanChuyenPhongNoiDung = new JPanel(new BorderLayout());
        pnlKhamBenhXacNhanChuyenPhongNoiDung.setPreferredSize(new Dimension(480, 145));
        pnlKhamBenhXacNhanChuyenPhongNoiDung.setBackground(new Color(240, 240, 240));
        pnlKhamBenhXacNhanChuyenPhongNoiDung.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(160, 160, 160), 1),
                new EmptyBorder(16, 20, 14, 20)
        ));

        // Ở giữa: biểu tượng và thông báo.
        JPanel pnlKhamBenhXacNhanChuyenPhongGiua = new JPanel(new BorderLayout(16, 0));
        pnlKhamBenhXacNhanChuyenPhongGiua.setOpaque(false);

        // Icon tròn hỏi chấm (?) màu xanh dương
        JLabel lblKhamBenhXacNhanChuyenPhongBieuTuong = new JLabel(new QuestionCircleIcon());
        lblKhamBenhXacNhanChuyenPhongBieuTuong.setVerticalAlignment(SwingConstants.TOP);
        pnlKhamBenhXacNhanChuyenPhongGiua.add(lblKhamBenhXacNhanChuyenPhongBieuTuong, BorderLayout.WEST);

        // Nội dung thông báo 2 dòng
        String htmlMsg = "<html><body style='font-family: Segoe UI, Tahoma, sans-serif; font-size: 11px; color: #1E2024; line-height: 1.4;'>"
                + "Thao tác này sẽ xóa bệnh nhân khỏi phòng khám hiện tại và chuyển bệnh nhân sang phòng khám mới.<br>"
                + "Bạn có chắc chắn muốn chuyển phòng khám không ?"
                + "</body></html>";
        JLabel lblKhamBenhXacNhanChuyenPhongThongBao = new JLabel(htmlMsg);
        lblKhamBenhXacNhanChuyenPhongThongBao.setVerticalAlignment(SwingConstants.CENTER);
        pnlKhamBenhXacNhanChuyenPhongGiua.add(lblKhamBenhXacNhanChuyenPhongThongBao, BorderLayout.CENTER);

        pnlKhamBenhXacNhanChuyenPhongNoiDung.add(pnlKhamBenhXacNhanChuyenPhongGiua, BorderLayout.CENTER);

        // Bottom: Button panel bên phải
        JPanel pnlKhamBenhXacNhanChuyenPhongDuoi = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlKhamBenhXacNhanChuyenPhongDuoi.setOpaque(false);
        pnlKhamBenhXacNhanChuyenPhongDuoi.setBorder(new EmptyBorder(10, 0, 0, 0));

        // Nút "Có" (Check xanh)
        JButton btnKhamBenhXacNhanChuyenPhongCo = new JButton("Có", new GreenCheckIcon());
        btnKhamBenhXacNhanChuyenPhongCo.setFont(UngDungPhongChu.NHO);
        btnKhamBenhXacNhanChuyenPhongCo.setPreferredSize(new Dimension(84, 26));
        btnKhamBenhXacNhanChuyenPhongCo.setBackground(Color.WHITE);
        btnKhamBenhXacNhanChuyenPhongCo.setForeground(new Color(25, 25, 25));
        btnKhamBenhXacNhanChuyenPhongCo.setFocusPainted(false);
        btnKhamBenhXacNhanChuyenPhongCo.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(175, 185, 200), 1),
                new EmptyBorder(2, 6, 2, 6)
        ));
        btnKhamBenhXacNhanChuyenPhongCo.addActionListener(e -> {
            if (onConfirm != null) onConfirm.run();
        });

        // Nút "Không" (X đỏ)
        JButton btnKhamBenhXacNhanChuyenPhongKhong = new JButton("Không", new RedCrossMiniIcon());
        btnKhamBenhXacNhanChuyenPhongKhong.setFont(UngDungPhongChu.NHO);
        btnKhamBenhXacNhanChuyenPhongKhong.setPreferredSize(new Dimension(84, 26));
        btnKhamBenhXacNhanChuyenPhongKhong.setBackground(Color.WHITE);
        btnKhamBenhXacNhanChuyenPhongKhong.setForeground(new Color(25, 25, 25));
        btnKhamBenhXacNhanChuyenPhongKhong.setFocusPainted(false);
        btnKhamBenhXacNhanChuyenPhongKhong.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(175, 185, 200), 1),
                new EmptyBorder(2, 6, 2, 6)
        ));
        btnKhamBenhXacNhanChuyenPhongKhong.addActionListener(e -> {
            if (onCancel != null) onCancel.run();
        });

        pnlKhamBenhXacNhanChuyenPhongDuoi.add(btnKhamBenhXacNhanChuyenPhongCo);
        pnlKhamBenhXacNhanChuyenPhongDuoi.add(btnKhamBenhXacNhanChuyenPhongKhong);

        pnlKhamBenhXacNhanChuyenPhongNoiDung.add(pnlKhamBenhXacNhanChuyenPhongDuoi, BorderLayout.SOUTH);

        return pnlKhamBenhXacNhanChuyenPhongNoiDung;
    }

    // =========================================================================
    // VECTOR ICONS
    // =========================================================================

    /**
     * Icon vòng tròn màu xanh dương chứa dấu hỏi trắng (?)
     */
    public static class QuestionCircleIcon implements Icon {
        private final int kichThuocThanhVien = 32;

        @Override public int getIconWidth() { return kichThuocThanhVien; }
        @Override public int getIconHeight() { return kichThuocThanhVien; }

        // Vẽ biểu tượng trên giao diện
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Nền vòng tròn màu xanh dương gradient nhẹ
            GradientPaint gp = new GradientPaint(
                    x, y, new Color(28, 92, 175),
                    x + kichThuocThanhVien, y + kichThuocThanhVien, new Color(14, 60, 130)
            );
            g2.setPaint(gp);
            g2.fillOval(x, y, kichThuocThanhVien, kichThuocThanhVien);

            // Viền ngoài nhẹ
            g2.setColor(new Color(60, 130, 215, 120));
            g2.drawOval(x, y, kichThuocThanhVien - 1, kichThuocThanhVien - 1);

            // Dấu hỏi (?) màu trắng
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 20));
            FontMetrics fm = g2.getFontMetrics();
            int giaoDich = x + (kichThuocThanhVien - fm.stringWidth("?")) / 2;
            int ty = y + ((kichThuocThanhVien - fm.getHeight()) / 2) + fm.getAscent() - 1;
            g2.drawString("?", giaoDich, ty);

            g2.dispose();
        }
    }

    /**
     * Icon dấu tick xanh lá ✔
     */
    public static class GreenCheckIcon implements Icon {
        @Override public int getIconWidth() { return 14; }
        @Override public int getIconHeight() { return 14; }

        // Vẽ biểu tượng trên giao diện
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(35, 155, 75));
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 2, y + 7, x + 5, y + 11);
            g2.drawLine(x + 5, y + 11, x + 12, y + 3);
            g2.dispose();
        }
    }

    /**
     * Icon dấu X đỏ ❌
     */
    public static class RedCrossMiniIcon implements Icon {
        @Override public int getIconWidth() { return 14; }
        @Override public int getIconHeight() { return 14; }

        // Vẽ biểu tượng trên giao diện
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(205, 45, 45));
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 3, y + 3, x + 11, y + 11);
            g2.drawLine(x + 11, y + 3, x + 3, y + 11);
            g2.dispose();
        }
    }
}
