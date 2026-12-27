package vn.clinicmanagement.desktop.modules.examination.components.menus;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.util.function.Consumer;

/**
 * Menu ngữ cảnh chuột phải trên Danh sách hàng đợi bệnh nhân (Queue Table).
 * Tự động chuyển đổi giao diện chính xác theo trạng thái bệnh nhân:
 * - BỆNH NHÂN ĐÃ KHÁM XONG (khớp ảnh chụp thực tế):
 *   1. Bệnh Án
 *   2. Gọi Bệnh Nhân (MỜ ẨN / DISABLED)
 *   3. Lịch Sử Khám Bệnh (Được bôi nền vàng nhạt)
 *   4. Lịch Sử Sự Kiện Của Bệnh Án (Icon 'i' xanh)
 *   5. Đặt Hẹn (Icon lịch hẹn)
 *   6. Sửa Thông Tin Bố, Mẹ, NND (Người Nuôi Dưỡng)
 *   7. Thông Tin Ghi Chú
 *   8. MỞ LẠI BỆNH ÁN (Thao tác then chốt cho bệnh nhân đã khám xong)
 *   9. Chức Năng Khác ▶
 * - BỆNH NHÂN ĐANG CHỜ KHÁM:
 *   - Gọi Bệnh Nhân (Active)
 *   - Chuyển Bệnh Nhân Sang Phòng Khác (Highlight xanh)
 */
public class BenhNhanHangDoiNguCanhMenu extends JPopupMenu {

    private final String tenBenhNhanThanhVien;
    private final String maBenhNhanThanhVien;
    private final boolean daKham;
    private final Consumer<String> batHanhDongDaChon;

    public BenhNhanHangDoiNguCanhMenu(String patientName, String patientCode, Consumer<String> onActionSelected) {
        this(patientName, patientCode, false, onActionSelected);
    }

    public BenhNhanHangDoiNguCanhMenu(String patientName, String patientCode, boolean isExamined, Consumer<String> onActionSelected) {
        this.tenBenhNhanThanhVien = patientName != null ? patientName : "Bệnh nhân";
        this.maBenhNhanThanhVien = patientCode != null ? patientCode : "";
        this.daKham = isExamined;
        this.batHanhDongDaChon = onActionSelected;

        setBackground(Color.WHITE);
        setBorder(BorderFactory.createLineBorder(new Color(170, 180, 195), 1));

        // 1. Bệnh Án
        add(createMenuItem("Bệnh Án", new MedicalRecordIcon(), false, false));

        // 2. Gọi Bệnh Nhân (Nếu đã khám xong thì MỜ ẨN / DISABLED)
        JMenuItem mniKhamBenhBenhNhanHangDoiGoiBenhNhan = createMenuItem("Gọi Bệnh Nhân", new CallPatientIcon(!isExamined), false, false);
        if (isExamined) {
            mniKhamBenhBenhNhanHangDoiGoiBenhNhan.setEnabled(false);
            mniKhamBenhBenhNhanHangDoiGoiBenhNhan.setForeground(new Color(160, 165, 175));
            mniKhamBenhBenhNhanHangDoiGoiBenhNhan.setToolTipText("Bệnh nhân đã hoàn thành khám, không thể gọi vào phòng");
        }
        add(mniKhamBenhBenhNhanHangDoiGoiBenhNhan);

        // 3. Lịch Sử Khám Bệnh (mở bảng lịch sử các lần khám từ CSDL)
        JMenuItem mniKhamBenhBenhNhanHangDoiLichSuKhamBenh = createMenuItem("Lịch Sử Khám Bệnh", new HistoryClockIcon(), isExamined, true);
        add(mniKhamBenhBenhNhanHangDoiLichSuKhamBenh);

        // Nếu CHƯA KHÁM XONG: Hiện mục "Chuyển Bệnh Nhân Sang Phòng Khác" và "Chuyển Lượt Khám Sang Hôm Nay"
        if (!isExamined) {
            JMenuItem mniKhamBenhBenhNhanHangDoiChuyenBenhNhanSangPhong = createMenuItem("Chuyển Bệnh Nhân Sang Phòng Khác", new TransferRoomIcon(), true, false);
            add(mniKhamBenhBenhNhanHangDoiChuyenBenhNhanSangPhong);
            JMenuItem mniKhamBenhBenhNhanHangDoiChuyenLuotKhamSangHom = createMenuItem("Chuyển Lượt Khám Sang Hôm Nay", new MoveTodayIcon(), false, false);
            add(mniKhamBenhBenhNhanHangDoiChuyenLuotKhamSangHom);
        }

        // 4. Đặt Hẹn
        add(createMenuItem("Đặt Hẹn", new SendAppointmentIcon(), false, false));

        // 5. Sửa Thông Tin Bố, Mẹ, NND
        add(createMenuItem("Sửa Thông Tin Bố, Mẹ, NND", new EditGuardianIcon(), false, false));

        // 6. Thông Tin Ghi Chú
        add(createMenuItem("Thông Tin Ghi Chú", new StickyNoteIcon(), false, false));

        // 7. MỞ LẠI BỆNH ÁN (Thao tác đặc biệt khi bệnh nhân đã khám xong)
        if (isExamined) {
            JMenuItem mniKhamBenhBenhNhanHangDoiPhanTuMoLai = createReopenMenuItem();
            add(mniKhamBenhBenhNhanHangDoiPhanTuMoLai);
        }

        addSeparator();

        // 9. Chức Năng Khác ▶
        add(buildOtherFunctionsMenu());
    }

    // Tạo menu mục
    private JMenuItem createMenuItem(String text, Icon icon, boolean isHighlighted, boolean isYellowTheme) {
        JMenuItem mniKhamBenhBenhNhanHangDoiPhanTu = new JMenuItem(text, icon);
        mniKhamBenhBenhNhanHangDoiPhanTu.setFont(UngDungPhongChu.NHO);
        mniKhamBenhBenhNhanHangDoiPhanTu.setIconTextGap(8);
        mniKhamBenhBenhNhanHangDoiPhanTu.setPreferredSize(new Dimension(245, 25));
        mniKhamBenhBenhNhanHangDoiPhanTu.setBorder(new EmptyBorder(2, 6, 2, 6));

        if (isHighlighted && isYellowTheme) {
            // Nền vàng nhạt khớp 100% dòng "Lịch Sử Khám Bệnh" trong ảnh chụp thực tế
            mniKhamBenhBenhNhanHangDoiPhanTu.setBackground(new Color(254, 246, 222));
            mniKhamBenhBenhNhanHangDoiPhanTu.setForeground(new Color(30, 30, 30));
            mniKhamBenhBenhNhanHangDoiPhanTu.setOpaque(true);
        } else if (isHighlighted) {
            mniKhamBenhBenhNhanHangDoiPhanTu.setBackground(new Color(0, 120, 215)); // Royal blue
            mniKhamBenhBenhNhanHangDoiPhanTu.setForeground(Color.WHITE);
            mniKhamBenhBenhNhanHangDoiPhanTu.setOpaque(true);
        } else {
            mniKhamBenhBenhNhanHangDoiPhanTu.setBackground(Color.WHITE);
            mniKhamBenhBenhNhanHangDoiPhanTu.setForeground(new Color(25, 30, 40));
            mniKhamBenhBenhNhanHangDoiPhanTu.setOpaque(true);
        }

        mniKhamBenhBenhNhanHangDoiPhanTu.addMouseListener(new MouseAdapter() {
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                if (mniKhamBenhBenhNhanHangDoiPhanTu.isEnabled()) {
                    mniKhamBenhBenhNhanHangDoiPhanTu.setBackground(new Color(0, 120, 215));
                    mniKhamBenhBenhNhanHangDoiPhanTu.setForeground(Color.WHITE);
                }
            }

            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                if (!mniKhamBenhBenhNhanHangDoiPhanTu.isEnabled()) return;
                if (isHighlighted && isYellowTheme) {
                    mniKhamBenhBenhNhanHangDoiPhanTu.setBackground(new Color(254, 246, 222));
                    mniKhamBenhBenhNhanHangDoiPhanTu.setForeground(new Color(30, 30, 30));
                } else if (isHighlighted) {
                    mniKhamBenhBenhNhanHangDoiPhanTu.setBackground(new Color(0, 120, 215));
                    mniKhamBenhBenhNhanHangDoiPhanTu.setForeground(Color.WHITE);
                } else {
                    mniKhamBenhBenhNhanHangDoiPhanTu.setBackground(Color.WHITE);
                    mniKhamBenhBenhNhanHangDoiPhanTu.setForeground(new Color(25, 30, 40));
                }
            }
        });

        mniKhamBenhBenhNhanHangDoiPhanTu.addActionListener(e -> triggerAction(text));
        return mniKhamBenhBenhNhanHangDoiPhanTu;
    }

    /** Tạo mục "Mở Lại Bệnh Án" với style vector nổi bật */
    private JMenuItem createReopenMenuItem() {
        JMenuItem mniKhamBenhBenhNhanHangDoiMoLaiBenhAn = new JMenuItem("Mở Lại Bệnh Án", new ReopenMedicalRecordIcon());
        mniKhamBenhBenhNhanHangDoiMoLaiBenhAn.setFont(UngDungPhongChu.NHO_DAM);
        mniKhamBenhBenhNhanHangDoiMoLaiBenhAn.setIconTextGap(8);
        mniKhamBenhBenhNhanHangDoiMoLaiBenhAn.setPreferredSize(new Dimension(245, 26));
        mniKhamBenhBenhNhanHangDoiMoLaiBenhAn.setBackground(Color.WHITE);
        mniKhamBenhBenhNhanHangDoiMoLaiBenhAn.setForeground(new Color(15, 110, 45)); // Xanh lá cây đậm y tế
        mniKhamBenhBenhNhanHangDoiMoLaiBenhAn.setOpaque(true);
        mniKhamBenhBenhNhanHangDoiMoLaiBenhAn.setBorder(new EmptyBorder(3, 6, 3, 6));

        mniKhamBenhBenhNhanHangDoiMoLaiBenhAn.addMouseListener(new MouseAdapter() {
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                mniKhamBenhBenhNhanHangDoiMoLaiBenhAn.setBackground(new Color(230, 248, 235));
                mniKhamBenhBenhNhanHangDoiMoLaiBenhAn.setForeground(new Color(10, 95, 35));
                mniKhamBenhBenhNhanHangDoiMoLaiBenhAn.setBorder(new CompoundBorder(
                        new LineBorder(new Color(160, 220, 180), 1),
                        new EmptyBorder(2, 5, 2, 5)
                ));
            }

            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                mniKhamBenhBenhNhanHangDoiMoLaiBenhAn.setBackground(Color.WHITE);
                mniKhamBenhBenhNhanHangDoiMoLaiBenhAn.setForeground(new Color(15, 110, 45));
                mniKhamBenhBenhNhanHangDoiMoLaiBenhAn.setBorder(new EmptyBorder(3, 6, 3, 6));
            }
        });

        mniKhamBenhBenhNhanHangDoiMoLaiBenhAn.addActionListener(e -> triggerAction("Mở Lại Bệnh Án"));
        return mniKhamBenhBenhNhanHangDoiMoLaiBenhAn;
    }

    // Dựng khác functions menu
    private JMenu buildOtherFunctionsMenu() {
        JMenu mnuKhamBenhBenhNhanHangDoiChucNangKhac = new JMenu("Chức Năng Khác");
        mnuKhamBenhBenhNhanHangDoiChucNangKhac.setIcon(new MoreFunctionsIcon());
        mnuKhamBenhBenhNhanHangDoiChucNangKhac.setFont(UngDungPhongChu.NHO);
        mnuKhamBenhBenhNhanHangDoiChucNangKhac.setBackground(Color.WHITE);
        mnuKhamBenhBenhNhanHangDoiChucNangKhac.setOpaque(true);
        mnuKhamBenhBenhNhanHangDoiChucNangKhac.setBorder(new EmptyBorder(3, 6, 3, 6));

        JMenuItem mniKhamBenhBenhNhanHangDoiHuyTiepDon = new JMenuItem("Hủy tiếp đón");
        mniKhamBenhBenhNhanHangDoiHuyTiepDon.setFont(UngDungPhongChu.NHO);
        mniKhamBenhBenhNhanHangDoiHuyTiepDon.addActionListener(e -> triggerAction("Hủy tiếp đón"));

        JMenuItem mniKhamBenhBenhNhanHangDoiTrongTheKhamBenh = new JMenuItem("In thẻ khám bệnh");
        mniKhamBenhBenhNhanHangDoiTrongTheKhamBenh.setFont(UngDungPhongChu.NHO);
        mniKhamBenhBenhNhanHangDoiTrongTheKhamBenh.addActionListener(e -> triggerAction("In thẻ khám bệnh"));

        JMenuItem mniKhamBenhBenhNhanHangDoiDoiDoiTuongKham = new JMenuItem("Đổi đối tượng khám (BHYT / Viện phí)");
        mniKhamBenhBenhNhanHangDoiDoiDoiTuongKham.setFont(UngDungPhongChu.NHO);
        mniKhamBenhBenhNhanHangDoiDoiDoiTuongKham.addActionListener(e -> triggerAction("Đổi đối tượng khám"));

        mnuKhamBenhBenhNhanHangDoiChucNangKhac.add(mniKhamBenhBenhNhanHangDoiHuyTiepDon);
        mnuKhamBenhBenhNhanHangDoiChucNangKhac.add(mniKhamBenhBenhNhanHangDoiTrongTheKhamBenh);
        mnuKhamBenhBenhNhanHangDoiChucNangKhac.add(mniKhamBenhBenhNhanHangDoiDoiDoiTuongKham);
        return mnuKhamBenhBenhNhanHangDoiChucNangKhac;
    }

    // Kích hoạt thao tác
    private void triggerAction(String actionName) {
        if (batHanhDongDaChon != null) {
            batHanhDongDaChon.accept(actionName);
        } else {
            JOptionPane.showMessageDialog(this,
                    "Đã chọn thao tác: " + actionName + "\n▶ Bệnh nhân: " + tenBenhNhanThanhVien + " (" + maBenhNhanThanhVien + ")",
                    "Thao Tác Bệnh Nhân", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    // =========================================================================
    // VECTOR ICONS SẮC NÉT (GRAPHICS2D KHỚP 100% ẢNH MẪU EHC HIS)
    // =========================================================================

    // 1. Icon Bệnh Án (Sổ bệnh án xanh)
    private static class MedicalRecordIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(45, 120, 205));
            g2.fillRoundRect(x + 2, y + 1, 12, 14, 2, 2);
            g2.setColor(Color.WHITE);
            g2.drawLine(x + 5, y + 5, x + 11, y + 5);
            g2.drawLine(x + 5, y + 8, x + 11, y + 8);
            g2.drawLine(x + 5, y + 11, x + 9, y + 11);
            g2.dispose();
        }
    }

    // 2. Icon Gọi Bệnh Nhân (Loa phát thanh / Megaphone)
    private static class CallPatientIcon implements Icon {
        private final boolean kichHoat;

        public CallPatientIcon(boolean enabled) {
            this.kichHoat = enabled;
        }

        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color mauCoSo = kichHoat ? new Color(30, 140, 60) : new Color(175, 180, 190);
            g2.setColor(mauCoSo);

            // Vẽ loa phát thanh (Megaphone shape)
            Path2D.Double hinhNon = new Path2D.Double();
            hinhNon.moveTo(x + 3, y + 6);
            hinhNon.lineTo(x + 9, y + 3);
            hinhNon.lineTo(x + 9, y + 13);
            hinhNon.lineTo(x + 3, y + 10);
            hinhNon.closePath();
            g2.fill(hinhNon);

            g2.fillRect(x + 2, y + 6, 2, 4);

            // Tay cầm loa
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawLine(x + 5, y + 10, x + 5, y + 14);

            // Sóng âm
            if (kichHoat) {
                g2.drawArc(x + 10, y + 4, 4, 8, -60, 120);
            }
            g2.dispose();
        }
    }

    // 3. Icon Lịch Sử Khám Bệnh (Đồng hồ xoay xanh)
    private static class HistoryClockIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(65, 135, 210));
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawOval(x + 2, y + 2, 12, 12);
            g2.drawLine(x + 8, y + 4, x + 8, y + 8);
            g2.drawLine(x + 8, y + 8, x + 11, y + 8);
            g2.dispose();
        }
    }

    // 4. Icon Nhật Ký Sự Kiện Của Bệnh Án (Chữ 'i' thông tin tròn xanh)
    private static class EventLogInfoIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(25, 115, 215));
            g2.fillOval(x + 2, y + 2, 12, 12);
            g2.setColor(Color.WHITE);
            g2.fillOval(x + 7, y + 4, 2, 2);
            g2.fillRect(x + 7, y + 7, 2, 5);
            g2.dispose();
        }
    }

    // 5. Icon Đặt Hẹn (Lịch hẹn 📅)
    private static class SendAppointmentIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(235, 80, 70));
            g2.fillRect(x + 2, y + 2, 12, 4);
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 2, y + 6, 12, 8);
            g2.setColor(new Color(110, 120, 135));
            g2.drawRect(x + 2, y + 2, 12, 12);
            g2.fillRect(x + 5, y + 8, 2, 2);
            g2.fillRect(x + 9, y + 8, 2, 2);
            g2.dispose();
        }
    }

    // 6. Icon Sửa Thông Tin Bố, Mẹ, NND (Thẻ thông tin + bút vẽ)
    private static class EditGuardianIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(230, 165, 45));
            g2.fillRect(x + 2, y + 3, 9, 11);
            g2.setColor(new Color(60, 70, 85));
            g2.drawRect(x + 2, y + 3, 9, 11);
            // Cây bút chéo
            g2.setColor(new Color(65, 115, 215));
            g2.setStroke(new BasicStroke(1.8f));
            g2.drawLine(x + 14, y + 2, x + 8, y + 10);
            g2.dispose();
        }
    }

    // 7. Icon Thông Tin Ghi Chú (Giấy note vàng)
    private static class StickyNoteIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(250, 215, 75));
            g2.fillRect(x + 2, y + 2, 12, 12);
            g2.setColor(new Color(210, 175, 40));
            g2.drawRect(x + 2, y + 2, 12, 12);
            // Dòng ghi chú
            g2.setColor(new Color(145, 115, 25));
            g2.drawLine(x + 4, y + 6, x + 11, y + 6);
            g2.drawLine(x + 4, y + 9, x + 9, y + 9);
            g2.dispose();
        }
    }

    // 8. Icon MỞ LẠI BỆNH ÁN (Thư mục hồ sơ xanh lá với mũi tên xoay lại)
    private static class ReopenMedicalRecordIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Bìa hồ sơ bệnh án vàng
            g2.setColor(new Color(245, 195, 75));
            g2.fillRect(x + 2, y + 3, 12, 10);
            g2.setColor(new Color(215, 165, 45));
            g2.drawRect(x + 2, y + 3, 12, 10);

            // Giấy tờ kẹp bên trong
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 4, y + 1, 8, 4);

            // Dấu cộng xanh lá hoặc mũi tên mở lại bệnh án ở góc
            g2.setColor(new Color(40, 165, 75));
            g2.fillOval(x + 8, y + 7, 7, 7);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawLine(x + 10, y + 10, x + 13, y + 10);
            g2.drawLine(x + 11, y + 8, x + 11, y + 12);

            g2.dispose();
        }
    }

    // 9. Icon Chuyển Phòng Khám (Dành cho bệnh nhân chưa khám xong)
    private static class TransferRoomIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(120, 135, 155));
            g2.drawRect(x + 2, y + 2, 7, 12);
            g2.fillRect(x + 3, y + 3, 5, 10);
            g2.setColor(new Color(35, 160, 230));
            g2.setStroke(new BasicStroke(1.8f));
            g2.drawLine(x + 7, y + 8, x + 14, y + 8);
            g2.drawLine(x + 11, y + 5, x + 14, y + 8);
            g2.drawLine(x + 11, y + 11, x + 14, y + 8);
            g2.dispose();
        }
    }

    // 10. Icon Lịch sử khám lại
    private static class ReExamHistoryIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(105, 120, 140));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawOval(x + 2, y + 2, 12, 12);
            g2.drawLine(x + 8, y + 5, x + 8, y + 8);
            g2.drawLine(x + 8, y + 8, x + 6, y + 10);
            g2.dispose();
        }
    }

    // 11. Icon Chức Năng Khác
    private static class MoreFunctionsIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(90, 100, 115));
            g2.fillOval(x + 4, y + 4, 8, 8);
            g2.setColor(Color.WHITE);
            g2.fillOval(x + 6, y + 6, 4, 4);
            g2.dispose();
        }
    }

    // 12. Icon Chuyển Lượt Khám Sang Hôm Nay (Lịch + mũi tên chuyển ngày)
    private static class MoveTodayIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(20, 120, 75));
            g2.drawRoundRect(x + 2, y + 3, 10, 10, 2, 2);
            g2.fillRect(x + 2, y + 3, 10, 3);
            g2.setColor(new Color(0, 115, 200));
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawLine(x + 7, y + 10, x + 14, y + 10);
            g2.drawLine(x + 11, y + 7, x + 14, y + 10);
            g2.drawLine(x + 11, y + 13, x + 14, y + 10);
            g2.dispose();
        }
    }
}
