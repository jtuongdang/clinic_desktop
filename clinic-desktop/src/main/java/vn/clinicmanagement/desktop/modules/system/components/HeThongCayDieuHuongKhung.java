package vn.clinicmanagement.desktop.modules.system.components;

import vn.clinicmanagement.desktop.modules.system.HeThongTieuDe;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Cây điều hướng bên trái cho màn hình Quản Lý Hệ Thống (đồng bộ phong cách màn hình Báo Cáo).
 */
public final class HeThongCayDieuHuongKhung extends JPanel {

    @FunctionalInterface
    public interface CategorySelectionListener {
        void onSelect(String treeKey, int categoryIndex, List<String> itemFilter);
    }

    public static final Color CAY_XANH_DUONG = new Color(0, 142, 255);
    public static final Color CAY_RE_CHUOT = new Color(235, 245, 255);
    public static final Color CAY_DONG_CHI_TIET = new Color(119, 133, 187);

    private static final List<String> NHOM_NHAN_SU_HE_THONG = List.of(
            "Danh Sách Người Dùng",
            "Danh Sách Phiếu, Báo Cáo"
    );
    private static final List<String> NHOM_CO_SO_KHOA_PHONG = List.of(
            "Danh Sách Cơ Sở Y Tế Phân Tán",
            "Danh Sách Khoa",
            "Danh Sách Phòng",
            "Danh Sách Phòng Lưu Thuốc"
    );
    private static final List<String> NHOM_DICH_VU_THUOC_VAT_TU = List.of(
            HeThongTieuDe.DICH_VU_KY_THUAT,
            HeThongTieuDe.THUOC,
            "Danh Sách Thuốc Bán Lẻ",
            HeThongTieuDe.VAT_TU,
            "Danh Sách Hàng Hóa",
            "Quy Đổi Đơn Vị Tính"
    );

    private final List<TreeBranchRow> cacDongCay = new ArrayList<>();
    private String khoaDaChonCay = "CAT_1_ALL";

    public HeThongCayDieuHuongKhung(int totalManagementItems, CategorySelectionListener listener) {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setMinimumSize(new Dimension(220, 0));

        JPanel pnlHeThongCayDieuHuongMayChu = new JPanel();
        pnlHeThongCayDieuHuongMayChu.setLayout(new BoxLayout(pnlHeThongCayDieuHuongMayChu, BoxLayout.Y_AXIS));
        pnlHeThongCayDieuHuongMayChu.setBackground(Color.WHITE);
        pnlHeThongCayDieuHuongMayChu.setBorder(new EmptyBorder(4, 0, 4, 0));

        pnlHeThongCayDieuHuongMayChu.add(new TreeBranchRow("ALL", "Tất Cả Cấu Hình (" + (totalManagementItems + 6) + ")", false, true,
                () -> listener.onSelect("ALL", 1, List.of())));

        SystemTreeGroup cmpHeThongCayDieuHuongGrpCauHinh = new SystemTreeGroup("Cấu Hình Hệ Thống");
        cmpHeThongCayDieuHuongGrpCauHinh.pnlHeThongCayDieuHuongPhanTuCon.add(new TreeBranchRow("CAT_0", HeThongTieuDe.THAM_SO, false, false,
                () -> listener.onSelect("CAT_0", 0, List.of())));
        cmpHeThongCayDieuHuongGrpCauHinh.pnlHeThongCayDieuHuongPhanTuCon.add(new TreeBranchRow("CAT_6", HeThongTieuDe.THAM_SO_LUONG, true, false,
                () -> listener.onSelect("CAT_6", 6, List.of())));
        pnlHeThongCayDieuHuongMayChu.add(cmpHeThongCayDieuHuongGrpCauHinh);

        SystemTreeGroup cmpHeThongCayDieuHuongGrpMgmt = new SystemTreeGroup(HeThongTieuDe.DANH_MUC);
        cmpHeThongCayDieuHuongGrpMgmt.pnlHeThongCayDieuHuongPhanTuCon.add(new TreeBranchRow("CAT_1_ALL", "Tất Cả Danh Mục (" + totalManagementItems + ")", false, false,
                () -> listener.onSelect("CAT_1_ALL", 1, List.of())));
        cmpHeThongCayDieuHuongGrpMgmt.pnlHeThongCayDieuHuongPhanTuCon.add(new TreeBranchRow("CAT_1_HR", "Nhân Sự & Hệ Thống (" + NHOM_NHAN_SU_HE_THONG.size() + ")", false, false,
                () -> listener.onSelect("CAT_1_HR", 1, NHOM_NHAN_SU_HE_THONG)));
        cmpHeThongCayDieuHuongGrpMgmt.pnlHeThongCayDieuHuongPhanTuCon.add(new TreeBranchRow("CAT_1_FACILITY", "Cơ Sở, Khoa & Phòng (" + NHOM_CO_SO_KHOA_PHONG.size() + ")", false, false,
                () -> listener.onSelect("CAT_1_FACILITY", 1, NHOM_CO_SO_KHOA_PHONG)));
        cmpHeThongCayDieuHuongGrpMgmt.pnlHeThongCayDieuHuongPhanTuCon.add(new TreeBranchRow("CAT_1_SERVICE", "Dịch Vụ, Thuốc & Vật Tư (" + NHOM_DICH_VU_THUOC_VAT_TU.size() + ")", true, false,
                () -> listener.onSelect("CAT_1_SERVICE", 1, NHOM_DICH_VU_THUOC_VAT_TU)));
        pnlHeThongCayDieuHuongMayChu.add(cmpHeThongCayDieuHuongGrpMgmt);

        SystemTreeGroup cmpHeThongCayDieuHuongNhomCongCu = new SystemTreeGroup("Công Cụ Quản Trị Hệ Thống");
        cmpHeThongCayDieuHuongNhomCongCu.pnlHeThongCayDieuHuongPhanTuCon.add(new TreeBranchRow("CAT_2", HeThongTieuDe.MA_TRAN_QUYEN, false, false,
                () -> listener.onSelect("CAT_2", 2, List.of())));
        cmpHeThongCayDieuHuongNhomCongCu.pnlHeThongCayDieuHuongPhanTuCon.add(new TreeBranchRow("CAT_2_LOGIN", HeThongTieuDe.PHIEN_DANG_NHAP, false, false,
                () -> listener.onSelect("CAT_2_LOGIN", 3, List.of())));
        cmpHeThongCayDieuHuongNhomCongCu.pnlHeThongCayDieuHuongPhanTuCon.add(new TreeBranchRow("CAT_2_ACTION", HeThongTieuDe.PHIEN_THAO_TAC, false, false,
                () -> listener.onSelect("CAT_2_ACTION", 4, List.of())));
        cmpHeThongCayDieuHuongNhomCongCu.pnlHeThongCayDieuHuongPhanTuCon.add(new TreeBranchRow("CAT_2_WORK", HeThongTieuDe.PHIEN_LAM_VIEC, true, false,
                () -> listener.onSelect("CAT_2_WORK", 5, List.of())));
        pnlHeThongCayDieuHuongMayChu.add(cmpHeThongCayDieuHuongNhomCongCu);

        JPanel pnlHeThongCayDieuHuongTren = new JPanel(new BorderLayout());
        pnlHeThongCayDieuHuongTren.setBackground(Color.WHITE);
        pnlHeThongCayDieuHuongTren.add(pnlHeThongCayDieuHuongMayChu, BorderLayout.NORTH);
        JScrollPane scrHeThongCayDieuHuongCay = new JScrollPane(pnlHeThongCayDieuHuongTren);
        scrHeThongCayDieuHuongCay.setBorder(null);
        scrHeThongCayDieuHuongCay.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrHeThongCayDieuHuongCay.getVerticalScrollBar().setUnitIncrement(24);
        add(scrHeThongCayDieuHuongCay, BorderLayout.CENTER);
    }

    // Đánh dấu nổi bật khóa
    public void highlightKey(String treeKey) {
        khoaDaChonCay = treeKey;
        for (TreeBranchRow cmpHeThongCayDieuHuongDong : cacDongCay) {
            cmpHeThongCayDieuHuongDong.lblHeThongCayDieuHuong.setForeground(cmpHeThongCayDieuHuongDong.khoaThanhVien3.equals(treeKey) ? Color.WHITE : Color.BLACK);
            cmpHeThongCayDieuHuongDong.repaint();
        }
    }

    private final class TreeBranchRow extends JPanel {
        final String khoaThanhVien3;
        final JLabel lblHeThongCayDieuHuong;
        final boolean cuoiThanhVien;
        final boolean gocThanhVien;
        private boolean daReChuot;

        TreeBranchRow(String key, String text, boolean last, boolean root, Runnable clicked) {
            super(new BorderLayout());
            this.khoaThanhVien3 = key;
            this.lblHeThongCayDieuHuong = new JLabel(text);
            this.cuoiThanhVien = last;
            this.gocThanhVien = root;
            cacDongCay.add(this);
            setOpaque(false);
            setAlignmentX(LEFT_ALIGNMENT);
            int chieuCao = root ? 26 : 24;
            setPreferredSize(new Dimension(230, chieuCao));
            setMinimumSize(new Dimension(0, chieuCao));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, chieuCao));
            lblHeThongCayDieuHuong.setFont(root ? UngDungPhongChu.THAN_DAM : UngDungPhongChu.THAN);
            lblHeThongCayDieuHuong.setForeground(key.equals(khoaDaChonCay) ? Color.WHITE : Color.BLACK);
            lblHeThongCayDieuHuong.setBorder(new EmptyBorder(0, root ? 30 : 54, 0, 6));
            add(lblHeThongCayDieuHuong, BorderLayout.CENTER);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            MouseAdapter chuot = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { clicked.run(); }
                @Override public void mouseEntered(MouseEvent e) { daReChuot = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { daReChuot = false; repaint(); }
            };
            addMouseListener(chuot);
            lblHeThongCayDieuHuong.addMouseListener(chuot);
        }

        // Vẽ giao diện thành phần
        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            boolean daChon = khoaThanhVien3.equals(khoaDaChonCay);
            g.setColor(daChon ? CAY_XANH_DUONG : (daReChuot ? CAY_RE_CHUOT : Color.WHITE));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(CAY_DONG_CHI_TIET);
            if (gocThanhVien) {
                g.setStroke(new BasicStroke(1));
                g.drawLine(16, getHeight() / 2, 26, getHeight() / 2);
                g.drawLine(16, getHeight() / 2, 16, getHeight());
            } else {
                g.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{1, 2}, 0));
                g.drawLine(16, 0, 16, getHeight());
                g.drawLine(38, 0, 38, cuoiThanhVien ? getHeight() / 2 : getHeight());
                g.drawLine(38, getHeight() / 2, 50, getHeight() / 2);
            }
            g.dispose();
        }
    }

    private static final class SystemTreeGroup extends JPanel {
        final JPanel pnlHeThongCayDieuHuongPhanTuCon = new JPanel();
        final JButton btnHeThongCayDieuHuongTieuDeVien2;
        boolean daMoRong = true;

        SystemTreeGroup(String name) {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(false);
            setAlignmentX(LEFT_ALIGNMENT);
            pnlHeThongCayDieuHuongPhanTuCon.setLayout(new BoxLayout(pnlHeThongCayDieuHuongPhanTuCon, BoxLayout.Y_AXIS));
            pnlHeThongCayDieuHuongPhanTuCon.setOpaque(false);
            pnlHeThongCayDieuHuongPhanTuCon.setAlignmentX(LEFT_ALIGNMENT);
            btnHeThongCayDieuHuongTieuDeVien2 = new JButton(name) {
                // Vẽ giao diện thành phần
                @Override
                protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setColor(Color.WHITE);
                    g.fillRect(0, 0, getWidth(), getHeight());
                    g.setColor(CAY_DONG_CHI_TIET);
                    g.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{1, 2}, 0));
                    g.drawLine(16, 0, 16, getHeight());
                    super.paintComponent(graphics);
                    g.setStroke(new BasicStroke(1));
                    int kichThuoc = 10, x = 11, y = (getHeight() - kichThuoc) / 2;
                    g.setColor(Color.WHITE);
                    g.fillRect(x, y, kichThuoc, kichThuoc);
                    g.setColor(Color.GRAY);
                    g.drawRect(x, y, kichThuoc, kichThuoc);
                    g.setColor(new Color(70, 70, 70));
                    g.drawLine(x + 2, y + kichThuoc / 2, x + kichThuoc - 2, y + kichThuoc / 2);
                    if (!daMoRong) g.drawLine(x + kichThuoc / 2, y + 2, x + kichThuoc / 2, y + kichThuoc - 2);
                    g.dispose();
                }
            };
            btnHeThongCayDieuHuongTieuDeVien2.setFont(UngDungPhongChu.THAN_DAM);
            btnHeThongCayDieuHuongTieuDeVien2.setForeground(Color.BLACK);
            btnHeThongCayDieuHuongTieuDeVien2.setHorizontalAlignment(SwingConstants.LEFT);
            btnHeThongCayDieuHuongTieuDeVien2.setBorder(new EmptyBorder(0, 30, 0, 4));
            btnHeThongCayDieuHuongTieuDeVien2.setFocusPainted(false);
            btnHeThongCayDieuHuongTieuDeVien2.setContentAreaFilled(false);
            btnHeThongCayDieuHuongTieuDeVien2.setAlignmentX(LEFT_ALIGNMENT);
            btnHeThongCayDieuHuongTieuDeVien2.setPreferredSize(new Dimension(230, 26));
            btnHeThongCayDieuHuongTieuDeVien2.setMinimumSize(new Dimension(0, 26));
            btnHeThongCayDieuHuongTieuDeVien2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
            btnHeThongCayDieuHuongTieuDeVien2.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btnHeThongCayDieuHuongTieuDeVien2.addActionListener(e -> {
                daMoRong = !daMoRong;
                pnlHeThongCayDieuHuongPhanTuCon.setVisible(daMoRong);
                btnHeThongCayDieuHuongTieuDeVien2.repaint();
                revalidate();
                repaint();
            });
            add(btnHeThongCayDieuHuongTieuDeVien2);
            add(pnlHeThongCayDieuHuongPhanTuCon);
        }

        // Trả về kích thước hiển thị tối đa
        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }
}
