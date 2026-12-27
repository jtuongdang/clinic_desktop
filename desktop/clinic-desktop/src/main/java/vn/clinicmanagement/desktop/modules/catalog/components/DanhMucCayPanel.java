package vn.clinicmanagement.desktop.modules.catalog.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Cây danh mục bên trái cho màn hình Quản Lý Danh Mục. */
public final class DanhMucCayPanel extends JPanel {
    private static final Color DA_CHON = new Color(0, 142, 255);
    private static final Color DONG_CHI_TIET = new Color(119, 133, 187);

    private final List<BranchRow> cacDongThanhVien = new ArrayList<>();
    private final JScrollPane scrDanhMucCay;
    private int chiSoDangChonThanhVien = 0;

    public DanhMucCayPanel(String[] categoryNames, IntConsumer onCategorySelected) {
        super(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(192, 192, 192)));

        JPanel pnlDanhMucCayThan = new JPanel();
        pnlDanhMucCayThan.setLayout(new BoxLayout(pnlDanhMucCayThan, BoxLayout.Y_AXIS));
        pnlDanhMucCayThan.setBackground(Color.WHITE);

        pnlDanhMucCayThan.add(new BranchRow(-1, "Tất Cả Danh Mục (" + categoryNames.length + ")", false, true, () -> onCategorySelected.accept(0)));

        TreeGroup cmpDanhMucCayNhomLamSang = new TreeGroup("Danh Mục Y Tế");
        cmpDanhMucCayNhomLamSang.pnlDanhMucCayPhanTuCon.add(new BranchRow(0, categoryNames[0], false, false, () -> onCategorySelected.accept(0)));
        cmpDanhMucCayNhomLamSang.pnlDanhMucCayPhanTuCon.add(new BranchRow(1, categoryNames[1], false, false, () -> onCategorySelected.accept(1)));
        cmpDanhMucCayNhomLamSang.pnlDanhMucCayPhanTuCon.add(new BranchRow(2, categoryNames[2], true, false, () -> onCategorySelected.accept(2)));
        pnlDanhMucCayThan.add(cmpDanhMucCayNhomLamSang);

        TreeGroup cmpDanhMucCayNhomCoSo = new TreeGroup("Cơ Sở Vật Chất");
        cmpDanhMucCayNhomCoSo.pnlDanhMucCayPhanTuCon.add(new BranchRow(3, categoryNames[3], true, false, () -> onCategorySelected.accept(3)));
        pnlDanhMucCayThan.add(cmpDanhMucCayNhomCoSo);

        JPanel pnlDanhMucCayTren = new JPanel(new BorderLayout());
        pnlDanhMucCayTren.setBackground(Color.WHITE);
        pnlDanhMucCayTren.add(pnlDanhMucCayThan, BorderLayout.NORTH);

        scrDanhMucCay = new JScrollPane(pnlDanhMucCayTren);
        scrDanhMucCay.setBorder(null);
        scrDanhMucCay.getViewport().setBackground(Color.WHITE);
        scrDanhMucCay.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrDanhMucCay.getVerticalScrollBar().setUnitIncrement(32);
        scrDanhMucCay.setMinimumSize(new Dimension(220, 0));
        add(scrDanhMucCay, BorderLayout.CENTER);
    }

    // Gán đang chọn nhóm danh mục
    public void setSelectedCategory(int index) {
        this.chiSoDangChonThanhVien = index;
        for (BranchRow cmpDanhMucCayDong : cacDongThanhVien) {
            boolean daChon = cmpDanhMucCayDong.chiSoDanhMuc == index;
            cmpDanhMucCayDong.lblDanhMucCay.setForeground(daChon ? Color.WHITE : Color.BLACK);
            cmpDanhMucCayDong.repaint();
        }
    }

    // Bật tắt cây danh mục visibility
    public boolean toggleTreeVisibility() {
        boolean keTiepHienThi = !scrDanhMucCay.isVisible();
        scrDanhMucCay.setVisible(keTiepHienThi);
        return keTiepHienThi;
    }

    private final class BranchRow extends JPanel {
        final int chiSoDanhMuc;
        final JLabel lblDanhMucCay;
        final boolean cuoiThanhVien;
        final boolean gocThanhVien;

        BranchRow(int categoryIndex, String title, boolean last, boolean root, Runnable clicked) {
            super(new BorderLayout());
            this.chiSoDanhMuc = categoryIndex;
            this.cuoiThanhVien = last;
            this.gocThanhVien = root;
            this.lblDanhMucCay = new JLabel(title);
            cacDongThanhVien.add(this);
            setOpaque(false);
            setAlignmentX(LEFT_ALIGNMENT);
            int chieuCao = root ? 34 : 32;
            setPreferredSize(new Dimension(260, chieuCao));
            setMinimumSize(new Dimension(0, chieuCao));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, chieuCao));
            lblDanhMucCay.setFont(root ? UngDungPhongChu.THAN_DAM : UngDungPhongChu.THAN);
            lblDanhMucCay.setBorder(new EmptyBorder(0, root ? 32 : 64, 0, 4));
            add(lblDanhMucCay, BorderLayout.CENTER);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            MouseAdapter chuot = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { clicked.run(); }
            };
            addMouseListener(chuot);
            lblDanhMucCay.addMouseListener(chuot);
        }

        // Vẽ giao diện thành phần
        @Override
        protected void paintComponent(Graphics g) {
            boolean daChon = chiSoDanhMuc == chiSoDangChonThanhVien;
            g.setColor(daChon ? DA_CHON : Color.WHITE);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(DONG_CHI_TIET);
            if (gocThanhVien) {
                g.drawLine(18, getHeight() / 2, 28, getHeight() / 2);
                g.drawLine(18, getHeight() / 2, 18, getHeight());
            } else {
                g.drawLine(18, 0, 18, getHeight());
                g.drawLine(44, 0, 44, cuoiThanhVien ? getHeight() / 2 : getHeight());
                g.drawLine(44, getHeight() / 2, 58, getHeight() / 2);
            }
        }
    }

    private static final class TreeGroup extends JPanel {
        final JPanel pnlDanhMucCayPhanTuCon = new JPanel();
        final JButton btnDanhMucCayTieuDeVien2;
        boolean daMoRong = true;

        TreeGroup(String name) {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(false);
            setAlignmentX(LEFT_ALIGNMENT);
            pnlDanhMucCayPhanTuCon.setLayout(new BoxLayout(pnlDanhMucCayPhanTuCon, BoxLayout.Y_AXIS));
            pnlDanhMucCayPhanTuCon.setOpaque(false);
            pnlDanhMucCayPhanTuCon.setAlignmentX(LEFT_ALIGNMENT);
            btnDanhMucCayTieuDeVien2 = new JButton(name) {
                // Vẽ giao diện thành phần
                @Override
                protected void paintComponent(Graphics g) {
                    g.setColor(Color.WHITE);
                    g.fillRect(0, 0, getWidth(), getHeight());
                    g.setColor(DONG_CHI_TIET);
                    g.drawLine(18, 0, 18, getHeight());
                    super.paintComponent(g);
                    g.setColor(Color.WHITE);
                    g.fillRect(11, 9, 14, 14);
                    g.setColor(Color.GRAY);
                    g.drawRect(11, 9, 13, 13);
                    g.setColor(new Color(70, 70, 70));
                    g.drawLine(14, 15, 21, 15);
                    if (!daMoRong) g.drawLine(18, 12, 18, 19);
                }
            };
            btnDanhMucCayTieuDeVien2.setFont(UngDungPhongChu.THAN_DAM);
            btnDanhMucCayTieuDeVien2.setForeground(Color.BLACK);
            btnDanhMucCayTieuDeVien2.setHorizontalAlignment(SwingConstants.LEFT);
            btnDanhMucCayTieuDeVien2.setBorder(new EmptyBorder(0, 36, 0, 0));
            btnDanhMucCayTieuDeVien2.setFocusPainted(false);
            btnDanhMucCayTieuDeVien2.setContentAreaFilled(false);
            btnDanhMucCayTieuDeVien2.setAlignmentX(LEFT_ALIGNMENT);
            btnDanhMucCayTieuDeVien2.setPreferredSize(new Dimension(260, 32));
            btnDanhMucCayTieuDeVien2.setMinimumSize(new Dimension(0, 32));
            btnDanhMucCayTieuDeVien2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
            btnDanhMucCayTieuDeVien2.addActionListener(e -> {
                daMoRong = !daMoRong;
                pnlDanhMucCayPhanTuCon.setVisible(daMoRong);
                btnDanhMucCayTieuDeVien2.repaint();
                revalidate();
                repaint();
            });
            add(btnDanhMucCayTieuDeVien2);
            add(pnlDanhMucCayPhanTuCon);
        }

        // Trả về kích thước hiển thị tối đa
        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }
}
