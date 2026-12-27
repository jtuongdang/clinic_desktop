package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.function.Consumer;

/**
 * Khung chuyển loại bệnh án (EHC Medical Record Type Panel).
 * Khớp 100% giao diện trong ảnh chụp thực tế:
 * - Tiêu đề lớn màu đỏ sẫm: BỆNH ÁN
 * - Lưới 4 cột x 5 hàng chứa 17 loại bệnh án:
 *   + Hàng 1: [Khám Bệnh] (nổi bật màu vàng hổ phách #F6C15D), [Ngoại Trú], [Tai - Mũi - Họng], [Răng - Hàm - Mặt]
 *   + Hàng 2: [Đông Y], [Đái Tháo Đường], [Tăng Huyết Áp], [Bàn Chân]
 *   + Hàng 3: [Ung Bướu], [Bỏng], [Mắt], [Viêm Gan B]
 *   + Hàng 4: [Hen], [Phổi / Tắc Nghẽn Mãn T...], [Tử Từng Trước Khi Vào Viện / Cấp Cứu], [Phá Thai]
 *   + Hàng 5: [Thận Nhân Tạo], (3 ô trống)
 */
public class ChonLoaiBenhAnBieuMau extends JPanel {
    static final String TIEU_DE = "Chọn loại bệnh án";

    public static final String[] BAN_GHI_CAC_LOAI = {
            "Khám Bệnh",
            "Ngoại Trú",
            "Tai - Mũi - Họng",
            "Răng - Hàm - Mặt",
            "Đông Y",
            "Đái Tháo Đường",
            "Tăng Huyết Áp",
            "Bàn Chân",
            "Ung Bướu",
            "Bỏng",
            "Mắt",
            "Viêm Gan B",
            "Hen",
            "Phổi\nTắc Nghẽn Mãn T...",
            "Tử Từng Trước Khi Vào Viện\nCấp Cứu",
            "Phá Thai",
            "Thận Nhân Tạo"
    };

    private String loaiDaChon = "Khám Bệnh";
    private final Consumer<String> batChonHamGoiLai;
    private final Runnable batDongHamGoiLai;
    private Point chuotNhapChuotDiem;

    public ChonLoaiBenhAnBieuMau(Consumer<String> onSelectCallback, Runnable onCloseCallback) {
        this.batChonHamGoiLai = onSelectCallback;
        this.batDongHamGoiLai = onCloseCallback;

        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createLineBorder(new Color(130, 145, 165), 1));
        setPreferredSize(new Dimension(640, 440));

        // 1. Thanh tiêu đề cửa sổ phẳng chuẩn EHC
        add(buildTitleBar(), BorderLayout.NORTH);

        // 2. Nội dung thân: Tiêu đề BỆNH ÁN + Lưới 17 nút chọn loại bệnh án
        add(buildBodyContent(), BorderLayout.CENTER);
    }

    // Dựng tiêu đề thanh
    private JPanel buildTitleBar() {
        JPanel pnlKhamBenhChonLoaiBenhAnKhung = new JPanel(new BorderLayout());
        pnlKhamBenhChonLoaiBenhAnKhung.setPreferredSize(new Dimension(640, 26));
        pnlKhamBenhChonLoaiBenhAnKhung.setBackground(new Color(242, 245, 250));
        pnlKhamBenhChonLoaiBenhAnKhung.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(210, 218, 228)));

        // Kéo thả di chuyển cửa sổ (nếu nằm trong Window)
        pnlKhamBenhChonLoaiBenhAnKhung.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng giữ chuột
            @Override
            public void mousePressed(MouseEvent e) {
                chuotNhapChuotDiem = e.getPoint();
            }
        });
        pnlKhamBenhChonLoaiBenhAnKhung.addMouseMotionListener(new MouseMotionAdapter() {
            // Xử lý khi người dùng kéo chuột
            @Override
            public void mouseDragged(MouseEvent e) {
                Window cuaSo = SwingUtilities.getWindowAncestor(ChonLoaiBenhAnBieuMau.this);
                if (cuaSo != null && chuotNhapChuotDiem != null) {
                    Point curr = cuaSo.getLocation();
                    cuaSo.setLocation(curr.x + e.getX() - chuotNhapChuotDiem.x,
                                   curr.y + e.getY() - chuotNhapChuotDiem.y);
                }
            }
        });

        // Tiêu đề trái kèm biểu tượng chữ thập đỏ
        JPanel pnlKhamBenhChonLoaiBenhAnTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        pnlKhamBenhChonLoaiBenhAnTrai.setOpaque(false);

        JLabel lblKhamBenhChonLoaiBenhAnBieuTuong = new JLabel(new RedCrossEmblemIcon());
        JLabel lblKhamBenhChonLoaiBenhAnTieuDe = new JLabel(TIEU_DE);
        lblKhamBenhChonLoaiBenhAnTieuDe.setFont(UngDungPhongChu.NHO);
        lblKhamBenhChonLoaiBenhAnTieuDe.setForeground(new Color(40, 45, 55));

        pnlKhamBenhChonLoaiBenhAnTrai.add(lblKhamBenhChonLoaiBenhAnBieuTuong);
        pnlKhamBenhChonLoaiBenhAnTrai.add(lblKhamBenhChonLoaiBenhAnTieuDe);
        pnlKhamBenhChonLoaiBenhAnKhung.add(pnlKhamBenhChonLoaiBenhAnTrai, BorderLayout.WEST);

        // Nút đóng ✕ bên phải
        JButton btnKhamBenhChonLoaiBenhAnDong = new JButton("✕") {
            private boolean laReChuot = false;
            {
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { laReChuot = true; repaint(); }
                    @Override public void mouseExited(MouseEvent e) { laReChuot = false; repaint(); }
                });
            }
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (laReChuot) {
                    g2.setColor(new Color(232, 17, 35));
                    g2.fillRect(0, 0, getWidth(), getHeight());
                    g2.setColor(Color.WHITE);
                } else {
                    g2.setColor(new Color(100, 110, 125));
                }
                FontMetrics fm = g2.getFontMetrics();
                int giaoDich = (getWidth() - fm.stringWidth("✕")) / 2;
                int ty = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString("✕", giaoDich, ty);
                g2.dispose();
            }
        };
        btnKhamBenhChonLoaiBenhAnDong.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnKhamBenhChonLoaiBenhAnDong.setPreferredSize(new Dimension(32, 25));
        btnKhamBenhChonLoaiBenhAnDong.setFocusPainted(false);
        btnKhamBenhChonLoaiBenhAnDong.setContentAreaFilled(false);
        btnKhamBenhChonLoaiBenhAnDong.setBorderPainted(false);
        btnKhamBenhChonLoaiBenhAnDong.setOpaque(false);
        btnKhamBenhChonLoaiBenhAnDong.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhChonLoaiBenhAnDong.addActionListener(e -> {
            if (batDongHamGoiLai != null) {
                batDongHamGoiLai.run();
            }
        });

        pnlKhamBenhChonLoaiBenhAnKhung.add(btnKhamBenhChonLoaiBenhAnDong, BorderLayout.EAST);
        return pnlKhamBenhChonLoaiBenhAnKhung;
    }

    // Dựng phần nội dung nội dung
    private JPanel buildBodyContent() {
        JPanel pnlKhamBenhChonLoaiBenhAnThan = new JPanel(new BorderLayout(0, 10));
        pnlKhamBenhChonLoaiBenhAnThan.setBackground(Color.WHITE);
        pnlKhamBenhChonLoaiBenhAnThan.setBorder(new EmptyBorder(12, 16, 16, 16));

        // Tiêu đề lớn màu đỏ sẫm: BỆNH ÁN
        JLabel lblKhamBenhChonLoaiBenhAnAn = new JLabel("BỆNH ÁN");
        lblKhamBenhChonLoaiBenhAnAn.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.BOLD, 16));
        lblKhamBenhChonLoaiBenhAnAn.setForeground(new Color(145, 20, 20)); // Màu đỏ sẫm chuẩn EHC
        pnlKhamBenhChonLoaiBenhAnThan.add(lblKhamBenhChonLoaiBenhAnAn, BorderLayout.NORTH);

        // Lưới 5 hàng x 4 cột nút chọn loại bệnh án
        JPanel pnlKhamBenhChonLoaiBenhAnLuoi = new JPanel(new GridLayout(5, 4, 10, 10));
        pnlKhamBenhChonLoaiBenhAnLuoi.setBackground(Color.WHITE);

        for (int i = 0; i < 20; i++) {
            if (i < BAN_GHI_CAC_LOAI.length) {
                String tenLoai = BAN_GHI_CAC_LOAI[i];
                boolean laDaChon = "Khám Bệnh".equalsIgnoreCase(tenLoai);
                JButton btnKhamBenhChonLoaiBenhAnOGach = createTypeTile(tenLoai, laDaChon);
                pnlKhamBenhChonLoaiBenhAnLuoi.add(btnKhamBenhChonLoaiBenhAnOGach);
            } else {
                // Ô trống giữ khung lưới 4 cột hoàn hảo
                JPanel pnlKhamBenhChonLoaiBenhAnRongO = new JPanel();
                pnlKhamBenhChonLoaiBenhAnRongO.setOpaque(false);
                pnlKhamBenhChonLoaiBenhAnLuoi.add(pnlKhamBenhChonLoaiBenhAnRongO);
            }
        }

        pnlKhamBenhChonLoaiBenhAnThan.add(pnlKhamBenhChonLoaiBenhAnLuoi, BorderLayout.CENTER);
        return pnlKhamBenhChonLoaiBenhAnThan;
    }

    // Tạo loại tile
    private JButton createTypeTile(String text, boolean isHighlighted) {
        String vanBanHtml = "<html><center>" + text.replace("\n", "<br>") + "</center></html>";
        JButton btnKhamBenhChonLoaiBenhAnThaoTac = new JButton(vanBanHtml) {
            private boolean laReChuot = false;
            {
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { laReChuot = true; repaint(); }
                    @Override public void mouseExited(MouseEvent e) { laReChuot = false; repaint(); }
                });
            }

            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();

                if (isHighlighted) {
                    // Nổi bật màu vàng hổ phách rực rỡ chuẩn ảnh chụp EHC (#F7BA4C)
                    g2.setColor(laReChuot ? new Color(250, 195, 85) : new Color(247, 186, 76));
                    g2.fillRect(0, 0, w, h);

                    // Viền cam đậm nổi bật
                    g2.setColor(new Color(205, 120, 10));
                    g2.setStroke(new BasicStroke(1.8f));
                    g2.drawRect(0, 0, w - 1, h - 1);
                } else {
                    // Ô xám nhạt tiêu chuẩn (#EDEDED)
                    g2.setColor(laReChuot ? new Color(245, 248, 252) : new Color(236, 239, 244));
                    g2.fillRect(0, 0, w, h);

                    // Viền mảnh
                    g2.setColor(laReChuot ? new Color(165, 185, 215) : new Color(215, 222, 230));
                    g2.setStroke(new BasicStroke(1.0f));
                    g2.drawRect(0, 0, w - 1, h - 1);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };

        btnKhamBenhChonLoaiBenhAnThaoTac.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhChonLoaiBenhAnThaoTac.setForeground(new Color(25, 30, 40));
        btnKhamBenhChonLoaiBenhAnThaoTac.setFocusPainted(false);
        btnKhamBenhChonLoaiBenhAnThaoTac.setContentAreaFilled(false);
        btnKhamBenhChonLoaiBenhAnThaoTac.setBorderPainted(false);
        btnKhamBenhChonLoaiBenhAnThaoTac.setOpaque(false);
        btnKhamBenhChonLoaiBenhAnThaoTac.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhChonLoaiBenhAnThaoTac.setPreferredSize(new Dimension(140, 58));

        btnKhamBenhChonLoaiBenhAnThaoTac.addActionListener(e -> {
            loaiDaChon = text.replace("\n", " ");
            if (batChonHamGoiLai != null) {
                batChonHamGoiLai.accept(loaiDaChon);
            }
            if (batDongHamGoiLai != null) {
                batDongHamGoiLai.run();
            }
        });

        return btnKhamBenhChonLoaiBenhAnThaoTac;
    }

    // Lấy đang chọn loại
    public String getSelectedType() {
        return loaiDaChon;
    }

    // =========================================================================
    // VECTOR ICON: BIỂU TƯỢNG VUÔNG ĐỎ CHỮ THẬP TRẮNG Y TẾ
    // =========================================================================

    private static class RedCrossEmblemIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 14; }
        @Override public int getIconHeight() { return 14; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(new Color(205, 35, 35));
            g2.fillRoundRect(x + 1, y + 1, 12, 12, 2, 2);

            g2.setColor(Color.WHITE);
            // Thanh dọc chữ thập
            g2.fillRect(x + 5, y + 3, 4, 8);
            // Thanh ngang chữ thập
            g2.fillRect(x + 3, y + 5, 8, 4);

            g2.dispose();
        }
    }
}
