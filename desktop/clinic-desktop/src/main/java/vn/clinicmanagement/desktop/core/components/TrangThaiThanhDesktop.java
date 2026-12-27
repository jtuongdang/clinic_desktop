package vn.clinicmanagement.desktop.core.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import javax.swing.*;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * [Đã đăng ký] | [Icon EHC] [EHC] - Phần mềm... | PHÒNG KHÁM TAI MŨI HỌNG SHIHAN >>Ho... |
 * [Số thu: duongng test] | [DB: SHIHh VN] | [VN] | [Thứ ..., dd/MM/yyyy HH:mm:ss] |
 * [Nền vàng: Icon + Thông báo (0)] | [Icon mic + Trợ giúp]
 */
public class TrangThaiThanhDesktop extends JPanel {

    private static final Color MAU_NEN_THANH = new Color(240, 242, 246);
    private static final Color MAU_NEN_THONG_BAO = new Color(255, 251, 214); // Nền vàng nhạt của ô Thông báo (0)
    private static final Color VIEN_TREN = new Color(185, 195, 210);
    private static final Color DAU_PHAN_CACH = new Color(188, 196, 208);

    private static final Color VAN_BAN_MAU_XANH_DUONG = new Color(22, 55, 145);
    private static final Color MAU_CHU_DAM = new Color(25, 25, 25);

    private static final int CHIEU_CAO_THANH = 25;
    private static final DateTimeFormatter NGAY_GIO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final JLabel lblDungChungTrangThaiThanhDesktopDongHo = new JLabel("", SwingConstants.CENTER);

    public TrangThaiThanhDesktop() {
        setLayout(new GridBagLayout());
        setBackground(MAU_NEN_THANH);
        setPreferredSize(new Dimension(100, CHIEU_CAO_THANH));
        setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, VIEN_TREN));

        NguoiDungPhien s = NguoiDungPhien.getInstance();
        String tenCoSo = vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current().upperFacilityName();
        String vanBanCoSo = tenCoSo;
        String vanBanTram = s.getStationId() != null ? s.getStationId() : "";

        int x = 0;

        // 1. Đã đăng ký (Chữ xanh đậm căn giữa)
        addCell(x++, createFixedTextCell("Đã đăng ký", VAN_BAN_MAU_XANH_DUONG, 96, null), 0);

        // 2. [EHC] - Phần mềm... (Có icon EHC vuông xanh-cam bên trái)
        addCell(x++, createFixedIconCell(new EhcMiniIcon(), "[JTuongTech] - Phần mềm...", MAU_CHU_DAM, 148, null, true), 0);

        // 3. Tên phòng khám / cơ sở (Ô duy nhất co giãn linh hoạt theo chiều ngang màn hình)
        JLabel lblDungChungTrangThaiThanhDesktopCoSo = new JLabel(vanBanCoSo, SwingConstants.CENTER);
        lblDungChungTrangThaiThanhDesktopCoSo.setFont(UngDungPhongChu.NHO);
        lblDungChungTrangThaiThanhDesktopCoSo.setForeground(MAU_CHU_DAM);
        lblDungChungTrangThaiThanhDesktopCoSo.setToolTipText(vanBanCoSo);
        JComponent cmpDungChungTrangThaiThanhDesktopCoSoO = wrapCell(lblDungChungTrangThaiThanhDesktopCoSo, 220, 80, null, true);
        addCell(x++, cmpDungChungTrangThaiThanhDesktopCoSoO, 1.0);

        // 4. Số thu: duongng test (Chữ xanh đậm)
        addCell(x++, createFixedTextCell("Số thu: " + vanBanTram, VAN_BAN_MAU_XANH_DUONG, 142, null), 0);

        // 5. DB: SHIHh VN (Chữ xanh đậm)
        addCell(x++, createFixedTextCell("DB: SHIHh VN", VAN_BAN_MAU_XANH_DUONG, 108, null), 0);

        // 6. VN (Chữ xanh đậm)
        addCell(x++, createFixedTextCell("VN", VAN_BAN_MAU_XANH_DUONG, 32, null), 0);

        // 7. Đồng hồ thời gian thực (Chữ đen)
        lblDungChungTrangThaiThanhDesktopDongHo.setFont(UngDungPhongChu.NHO);
        lblDungChungTrangThaiThanhDesktopDongHo.setForeground(MAU_CHU_DAM);
        updateClock();
        addCell(x++, wrapCell(lblDungChungTrangThaiThanhDesktopDongHo, 162, 162, null, true), 0);

        // 8. Thông báo (0) (Nền vàng nhạt, icon xanh, chữ xanh)
        addCell(x++, createFixedIconCell(new NotifyMiniIcon(), "Thông báo (0)", VAN_BAN_MAU_XANH_DUONG, 118, MAU_NEN_THONG_BAO, true), 0);

        // 9. Trợ giúp (Icon mic xám + chữ đen, không có vạch ngăn phải cùng)
        addCell(x, createFixedIconCell(new MicMiniIcon(), "Trợ giúp", MAU_CHU_DAM, 80, null, false), 0);

        new Timer(1000, e -> updateClock()).start();
    }

    // Thêm ô
    private void addCell(int x, JComponent cmpDungChungTrangThaiThanhDesktopThanhPhan, double weightX) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x;
        c.gridy = 0;
        c.weightx = weightX;
        c.weighty = 1.0;
        c.fill = GridBagConstraints.BOTH;
        add(cmpDungChungTrangThaiThanhDesktopThanhPhan, c);
    }

    // Tạo fixed nội dung chữ ô
    private JComponent createFixedTextCell(String text, Color textColor, int width, Color bgColor) {
        JLabel lblDungChungTrangThaiThanhDesktopThongTin = new JLabel(text, SwingConstants.CENTER);
        lblDungChungTrangThaiThanhDesktopThongTin.setFont(UngDungPhongChu.NHO);
        lblDungChungTrangThaiThanhDesktopThongTin.setForeground(textColor);
        lblDungChungTrangThaiThanhDesktopThongTin.setToolTipText(text);
        return wrapCell(lblDungChungTrangThaiThanhDesktopThongTin, width, width, bgColor, true);
    }

    // Tạo fixed biểu tượng ô
    private JComponent createFixedIconCell(Icon icon, String text, Color textColor, int width, Color bgColor, boolean rightBorder) {
        JLabel lblDungChungTrangThaiThanhDesktopThongTin2 = new JLabel(text, icon, SwingConstants.CENTER);
        lblDungChungTrangThaiThanhDesktopThongTin2.setIconTextGap(5);
        lblDungChungTrangThaiThanhDesktopThongTin2.setFont(UngDungPhongChu.NHO);
        lblDungChungTrangThaiThanhDesktopThongTin2.setForeground(textColor);
        lblDungChungTrangThaiThanhDesktopThongTin2.setToolTipText(text);
        return wrapCell(lblDungChungTrangThaiThanhDesktopThongTin2, width, width, bgColor, rightBorder);
    }

    // Bọc giao diện ô
    private JComponent wrapCell(JComponent cmpDungChungTrangThaiThanhDesktopNoiDung, int prefWidth, int minWidth, Color bgColor, boolean rightBorder) {
        JPanel pnlDungChungTrangThaiThanhDesktopKhung = new JPanel(new BorderLayout());
        if (bgColor != null) {
            pnlDungChungTrangThaiThanhDesktopKhung.setOpaque(true);
            pnlDungChungTrangThaiThanhDesktopKhung.setBackground(bgColor);
        } else {
            pnlDungChungTrangThaiThanhDesktopKhung.setOpaque(false);
        }

        if (rightBorder) {
            pnlDungChungTrangThaiThanhDesktopKhung.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 0, 1, DAU_PHAN_CACH),
                    BorderFactory.createEmptyBorder(0, 5, 0, 5)
            ));
        } else {
            pnlDungChungTrangThaiThanhDesktopKhung.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));
        }

        pnlDungChungTrangThaiThanhDesktopKhung.add(cmpDungChungTrangThaiThanhDesktopNoiDung, BorderLayout.CENTER);
        int chieuRongTuNhien = cmpDungChungTrangThaiThanhDesktopNoiDung.getPreferredSize().width + 16;
        int w = prefWidth == minWidth ? Math.max(prefWidth, chieuRongTuNhien) : prefWidth;
        int mw = prefWidth == minWidth ? w : minWidth;
        pnlDungChungTrangThaiThanhDesktopKhung.setPreferredSize(new Dimension(w, CHIEU_CAO_THANH));
        pnlDungChungTrangThaiThanhDesktopKhung.setMinimumSize(new Dimension(mw, CHIEU_CAO_THANH));
        return pnlDungChungTrangThaiThanhDesktopKhung;
    }

    // Cập nhật đồng hồ
    private void updateClock() {
        LocalDateTime hienTai = LocalDateTime.now();
        String thu = hienTai.getDayOfWeek() == DayOfWeek.SUNDAY
                ? "CN"
                : "Thứ " + (hienTai.getDayOfWeek().getValue() + 1);
        lblDungChungTrangThaiThanhDesktopDongHo.setText(thu + ", " + hienTai.format(NGAY_GIO));
    }

    /** Icon vuông xanh-cam của EHC ở ô thứ 2 */
    private static class EhcMiniIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(45, 135, 210));
            g2.fillRoundRect(x, y, 13, 13, 3, 3);
            g2.setColor(new Color(245, 145, 30));
            g2.fillOval(x + 2, y + 5, 7, 7);
            g2.setColor(Color.WHITE);
            g2.drawRoundRect(x, y, 12, 12, 3, 3);
            g2.dispose();
        }
        @Override public int getIconWidth() { return 14; }
        @Override public int getIconHeight() { return 14; }
    }

    /** Icon hộp thư/tin nhắn màu xanh ở ô Thông báo (0) */
    private static class NotifyMiniIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(55, 125, 200));
            g2.fillRoundRect(x, y + 1, 14, 10, 2, 2);
            g2.setColor(Color.WHITE);
            g2.fillOval(x + 2, y + 5, 2, 2);
            g2.fillOval(x + 6, y + 5, 2, 2);
            g2.fillOval(x + 10, y + 5, 2, 2);
            g2.dispose();
        }
        @Override public int getIconWidth() { return 15; }
        @Override public int getIconHeight() { return 13; }
    }

    /** Icon micro xám ở ô Trợ giúp */
    private static class MicMiniIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(120, 125, 135));
            g2.fillRoundRect(x + 4, y + 1, 5, 8, 4, 4);
            g2.drawArc(x + 2, y + 3, 9, 8, 180, 180);
            g2.drawLine(x + 6, y + 11, x + 6, y + 13);
            g2.drawLine(x + 4, y + 13, x + 8, y + 13);
            g2.dispose();
        }
        @Override public int getIconWidth() { return 13; }
        @Override public int getIconHeight() { return 14; }
    }
}
