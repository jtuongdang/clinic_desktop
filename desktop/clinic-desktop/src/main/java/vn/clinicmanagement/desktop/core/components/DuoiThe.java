package vn.clinicmanagement.desktop.core.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/**
 * Thẻ tab phía dưới (MDI Tab) chuẩn EHC:
 * - Tab đang chọn: nền xanh đậm (#1C66B4), chữ trắng, có mũi tên tam giác trắng nhỏ ở cạnh trên
 * - Tab không chọn: nền xám xanh nhạt (#E9EFF7), chữ đen, nút đóng '×'
 */
public class DuoiThe extends JPanel {
    private final String khoaKhungHienThi;
    private boolean laDaChonThanhVien;
    private boolean dangReChuot = false;

    private final JLabel lblDungChungDuoiNoiDung;
    private final JLabel lblDungChungDuoiDong;

    public DuoiThe(String title, String viewKey, boolean selected, Consumer<String> onSelect, Consumer<String> onClose) {
        this.khoaKhungHienThi = viewKey;
        this.laDaChonThanhVien = selected;

        setLayout(new FlowLayout(FlowLayout.CENTER, 8, 4));
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setOpaque(false);

        lblDungChungDuoiNoiDung = new JLabel(title);
        lblDungChungDuoiNoiDung.setFont(UngDungPhongChu.NHO);

        lblDungChungDuoiDong = new JLabel("×");
        lblDungChungDuoiDong.setFont(UngDungPhongChu.THAN_DAM);

        add(lblDungChungDuoiNoiDung);
        add(lblDungChungDuoiDong);

        updateStyles();

        MouseAdapter ma = new MouseAdapter() {
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                dangReChuot = true;
                repaint();
            }

            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                dangReChuot = false;
                repaint();
            }

            // Xử lý khi người dùng giữ chuột
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.getSource() == lblDungChungDuoiDong) {
                    if (onClose != null) onClose.accept(viewKey);
                } else {
                    if (onSelect != null) onSelect.accept(viewKey);
                }
            }
        };

        addMouseListener(ma);
        lblDungChungDuoiNoiDung.addMouseListener(ma);
        lblDungChungDuoiDong.addMouseListener(ma);
    }

    // Lấy khung hiển thị khóa
    public String getViewKey() { return khoaKhungHienThi; }

    // Gán đang chọn
    public void setSelected(boolean b) {
        if (laDaChonThanhVien == b) return;
        this.laDaChonThanhVien = b;
        updateStyles();
        repaint();
    }

    // Cập nhật styles
    private void updateStyles() {
        lblDungChungDuoiNoiDung.setFont(UngDungPhongChu.NHO);
        if (laDaChonThanhVien) {
            lblDungChungDuoiNoiDung.setForeground(Color.WHITE);
            lblDungChungDuoiDong.setForeground(new Color(235, 242, 255));
        } else {
            lblDungChungDuoiNoiDung.setForeground(new Color(25, 25, 25));
            lblDungChungDuoiDong.setForeground(new Color(70, 70, 70));
        }
    }

    // Vẽ giao diện thành phần
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        if (laDaChonThanhVien) {
            // Nền xanh đậm chuẩn EHC
            g2.setColor(new Color(28, 102, 180));
            g2.fillRect(0, 0, w, h);

            // Mũi tên tam giác trắng nhỏ ở chính giữa cạnh trên của tab đang active
            int giuaX = w / 2 - 4;
            int[] xs = {giuaX - 5, giuaX + 5, giuaX};
            int[] ys = {0, 0, 5};
            g2.setColor(Color.WHITE);
            g2.fillPolygon(xs, ys, 3);
        } else {
            g2.setColor(dangReChuot ? new Color(242, 246, 252) : new Color(233, 239, 247));
            g2.fillRect(0, 0, w, h);
            g2.setColor(new Color(195, 206, 220));
            g2.drawLine(w - 1, 0, w - 1, h);
        }

        g2.dispose();
        super.paintComponent(g);
    }
}
