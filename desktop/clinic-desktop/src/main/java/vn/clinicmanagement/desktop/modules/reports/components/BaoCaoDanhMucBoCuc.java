package vn.clinicmanagement.desktop.modules.reports.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.reports.catalog.BaoCaoDanhMucMoHinh;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.*;
import javax.swing.table.*;
import javax.swing.tree.*;
import java.awt.*;
import java.util.*;
import java.util.List;
import static vn.clinicmanagement.desktop.modules.reports.components.BaoCaoBieuTuong.Kind.*;

/** Chuẩn hóa đồng bộ mật độ, font 13pt, toolbar 58px và bảng màu với toàn hệ thống. */
public final class BaoCaoDanhMucBoCuc {
    private static final Color THANH_CONG_CU_MAU_NEN = new Color(235, 241, 247);
    private static final Color THANH_CONG_CU_VIEN = new Color(189, 202, 215);
    private static final Color TIEU_DE_MAU_NEN = new Color(234, 239, 245);
    private static final Color LUOI = new Color(221, 227, 234);
    private static final Color XANH_DUONG = new Color(0, 142, 255);
    private static final Color DONG_CHI_TIET = new Color(119, 133, 187);

    public final JButton btnBaoCaoDanhMucTrinhDon = tool("Menu", MENU, 54),
            btnBaoCaoDanhMucLamMoi = tool("Làm Mới", REFRESH, 68),
            btnBaoCaoDanhMucThem = tool("Thêm", ADD, 56),
            btnBaoCaoDanhMucLayDanhSachBaoCao = tool("Lấy Danh Sách Báo Cáo", FETCH, 150),
            btnBaoCaoDanhMucBaoCaoMo = tool("Danh Mục Báo Cáo Mở Rộng", LIST, 174),
            btnBaoCaoDanhMucLen = inline("Lên", UP, 64),
            btnBaoCaoDanhMucXuong = inline("Xuống", DOWN, 74),
            btnBaoCaoDanhMucLuuThuTuSapXep = inline("Lưu Thứ Tự Sắp Xếp", SAVE, 160),
            btnBaoCaoDanhMucTimKiem = new JButton(new BaoCaoBieuTuong(SEARCH, 18));
    public final JTextField txtBaoCaoDanhMucTuKhoa = new JTextField();
    private int dongDaReChuotCay = -1;
    public final JTree treBaoCaoDanhMuc = new JTree(new DefaultMutableTreeNode("Tất Cả Báo Cáo (0)")) {
        {
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
                // Xử lý khi người dùng di chuyển chuột
                @Override
                public void mouseMoved(java.awt.event.MouseEvent e) {
                    int dong = getRowForLocation(e.getX(), e.getY());
                    if (dong != dongDaReChuotCay) {
                        dongDaReChuotCay = dong;
                        repaint();
                    }
                }
            });
            addMouseListener(new java.awt.event.MouseAdapter() {
                // Xử lý khi chuột rời khỏi vùng giao diện
                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    if (dongDaReChuotCay != -1) {
                        dongDaReChuotCay = -1;
                        repaint();
                    }
                }
            });
        }

        // Vẽ giao diện thành phần
        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D bg = (Graphics2D) graphics.create();
            bg.setColor(Color.WHITE);
            bg.fillRect(0, 0, getWidth(), getHeight());
            Rectangle hienThi = getVisibleRect();
            if (dongDaReChuotCay >= 0 && dongDaReChuotCay < getRowCount() && !isRowSelected(dongDaReChuotCay)) {
                Rectangle hr = getRowBounds(dongDaReChuotCay);
                if (hr != null && hr.intersects(hienThi)) {
                    bg.setColor(new Color(235, 245, 255));
                    bg.fillRect(0, hr.y, getWidth(), hr.height);
                }
            }
            int[] sel = getSelectionRows();
            if (sel != null) {
                bg.setColor(XANH_DUONG);
                for (int dong : sel) {
                    Rectangle sr = getRowBounds(dong);
                    if (sr != null && sr.intersects(hienThi)) {
                        bg.fillRect(0, sr.y, getWidth(), sr.height);
                    }
                }
            }
            bg.dispose();

            super.paintComponent(graphics);

            Graphics2D g = (Graphics2D) graphics.create();
            g.setColor(DONG_CHI_TIET);
            if (getRowCount() > 0) {
                Rectangle r0 = getRowBounds(0);
                if (r0 != null) {
                    g.setStroke(new BasicStroke(1));
                    g.drawLine(10, r0.y + r0.height / 2, 20, r0.y + r0.height / 2);
                }
            }
            g.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{1, 2}, 0));
            for (int dong = 1; dong < getRowCount(); dong++) {
                Rectangle r = getRowBounds(dong);
                if (r == null || !r.intersects(hienThi)) continue;
                TreePath duongDan = getPathForRow(dong);
                if (duongDan.getPathCount() == 3) {
                    int x = r.x - 16, giua = r.y + r.height / 2;
                    var nutCay = (DefaultMutableTreeNode) duongDan.getLastPathComponent();
                    g.drawLine(x, r.y, x, nutCay.getNextSibling() == null ? giua : r.y + r.height);
                    g.drawLine(x, giua, r.x - 3, giua);
                }
            }
            g.dispose();
        }
    };
    public final JTable tblBaoCaoDanhMuc;
    public final JSplitPane splBaoCaoDanhMucTach;
    public final JLabel lblBaoCaoDanhMucTrangThaiVien2 = new JLabel(" ");
    public final JPanel pnlBaoCaoDanhMucChanTrang = new JPanel(new BorderLayout());
    public final JPanel pnlBaoCaoDanhMucCongCu = new JPanel(new BorderLayout());
    public final JPanel pnlBaoCaoDanhMucTimKiem = new JPanel(new BorderLayout());
    private final JScrollPane scrBaoCaoDanhMucCay, scrBaoCaoDanhMucBang;
    private final JPanel pnlBaoCaoDanhMucPhai = new JPanel(new BorderLayout()), pnlBaoCaoDanhMucDanhMucVung = new JPanel(new BorderLayout());
    private JSplitPane splBaoCaoDanhMucChiTietTach;
    private JComponent cmpBaoCaoDanhMucChiTiet;
    private int cuoiChiTietVachNgan = -1;
    private final BaoCaoDanhMucMoHinh moHinhThanhVien;

    public BaoCaoDanhMucBoCuc(JPanel pnlBaoCaoDanhMucKhungChua, BaoCaoDanhMucMoHinh model) {
        this.moHinhThanhVien = model;
        pnlBaoCaoDanhMucKhungChua.setLayout(new BorderLayout());
        pnlBaoCaoDanhMucKhungChua.setBackground(Color.WHITE);
        pnlBaoCaoDanhMucKhungChua.setPreferredSize(new Dimension(1440, 760));

        JPanel pnlBaoCaoDanhMucCongCuTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 2));
        pnlBaoCaoDanhMucCongCuTrai.setOpaque(false);
        for (JButton btnBaoCaoDanhMucThaoTac : List.of(btnBaoCaoDanhMucTrinhDon, btnBaoCaoDanhMucLamMoi, btnBaoCaoDanhMucThem, btnBaoCaoDanhMucLayDanhSachBaoCao, btnBaoCaoDanhMucBaoCaoMo)) pnlBaoCaoDanhMucCongCuTrai.add(btnBaoCaoDanhMucThaoTac);

        JPanel pnlBaoCaoDanhMucCongCuPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 3));
        pnlBaoCaoDanhMucCongCuPhai.setOpaque(false);
        pnlBaoCaoDanhMucCongCuPhai.setBorder(new EmptyBorder(0, 0, 0, 6));
        for (JButton btnBaoCaoDanhMucThaoTac4 : List.of(btnBaoCaoDanhMucLen, btnBaoCaoDanhMucXuong, btnBaoCaoDanhMucLuuThuTuSapXep)) pnlBaoCaoDanhMucCongCuPhai.add(btnBaoCaoDanhMucThaoTac4);

        pnlBaoCaoDanhMucCongCu.setBackground(THANH_CONG_CU_MAU_NEN);
        pnlBaoCaoDanhMucCongCu.setBorder(new MatteBorder(0, 0, 1, 0, THANH_CONG_CU_VIEN));
        pnlBaoCaoDanhMucCongCu.setPreferredSize(new Dimension(0, 58));
        pnlBaoCaoDanhMucCongCu.add(pnlBaoCaoDanhMucCongCuTrai, BorderLayout.WEST);
        pnlBaoCaoDanhMucCongCu.add(pnlBaoCaoDanhMucCongCuPhai, BorderLayout.EAST);
        pnlBaoCaoDanhMucKhungChua.add(pnlBaoCaoDanhMucCongCu, BorderLayout.NORTH);

        treBaoCaoDanhMuc.setRootVisible(true);
        treBaoCaoDanhMuc.setShowsRootHandles(true);
        treBaoCaoDanhMuc.setRowHeight(24);
        treBaoCaoDanhMuc.setFont(UngDungPhongChu.THAN);
        treBaoCaoDanhMuc.setBorder(new EmptyBorder(4, 2, 4, 2));
        treBaoCaoDanhMuc.putClientProperty("JTree.lineStyle", "Angled");
        treBaoCaoDanhMuc.setUI(new BasicTreeUI() {
            // Lấy dòng x
            @Override
            protected int getRowX(int row, int depth) {
                return 10 + depth * 22;
            }

            // Vẽ mở rộng control
            @Override
            protected void paintExpandControl(Graphics g, Rectangle clip, Insets insets, Rectangle bounds, TreePath path, int row, boolean expanded, boolean visited, boolean leaf) {
                if (leaf) return;
                int kichThuoc = 10, x = bounds.x - 23, y = bounds.y + (bounds.height - kichThuoc) / 2;
                g.setColor(Color.WHITE);
                g.fillRect(x, y, kichThuoc, kichThuoc);
                g.setColor(Color.GRAY);
                g.drawRect(x, y, kichThuoc, kichThuoc);
                g.drawLine(x + 2, y + kichThuoc / 2, x + kichThuoc - 2, y + kichThuoc / 2);
                if (!expanded) g.drawLine(x + kichThuoc / 2, y + 2, x + kichThuoc / 2, y + kichThuoc - 2);
            }
        });
        treBaoCaoDanhMuc.setCellRenderer(new DefaultTreeCellRenderer() {
            // Hiển thị từng mục trên cây danh mục
            @Override
            public Component getTreeCellRendererComponent(JTree treBaoCaoDanhMucDanhMuc, Object value, boolean selected, boolean expanded, boolean leaf, int row, boolean focus) {
                super.getTreeCellRendererComponent(treBaoCaoDanhMucDanhMuc, value, selected, expanded, leaf, row, false);
                setOpaque(false);
                setLeafIcon(null);
                setOpenIcon(null);
                setClosedIcon(null);
                setIcon(null);
                setFont(row == 0 || !leaf ? UngDungPhongChu.THAN_DAM : UngDungPhongChu.THAN);
                setForeground(selected ? Color.WHITE : Color.BLACK);
                Color trongSuot = new Color(0, 0, 0, 0);
                setBackgroundNonSelectionColor(trongSuot);
                setBackgroundSelectionColor(trongSuot);
                setTextSelectionColor(Color.WHITE);
                setTextNonSelectionColor(Color.BLACK);
                setBorderSelectionColor(null);
                return this;
            }
        });
        scrBaoCaoDanhMucCay = scroll(treBaoCaoDanhMuc);
        scrBaoCaoDanhMucCay.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrBaoCaoDanhMucCay.setMinimumSize(new Dimension(220, 0));

        tblBaoCaoDanhMuc = new JTable(model) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D matVe = (Graphics2D) graphics.create();
                matVe.setColor(LUOI);
                int batDau = getRowCount() * getRowHeight();
                for (int y = batDau; y < getHeight(); y += getRowHeight()) matVe.drawLine(0, y, getWidth(), y);
                int x = 0;
                for (int col = 0; col < getColumnCount(); col++) {
                    x += getColumnModel().getColumn(col).getWidth();
                    matVe.drawLine(x, batDau, x, getHeight());
                }
                matVe.dispose();
            }
        };
        tblBaoCaoDanhMuc.setFont(UngDungPhongChu.THAN);
        tblBaoCaoDanhMuc.setRowHeight(24);
        tblBaoCaoDanhMuc.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblBaoCaoDanhMuc.setShowGrid(true);
        tblBaoCaoDanhMuc.setGridColor(LUOI);
        tblBaoCaoDanhMuc.setIntercellSpacing(new Dimension(1, 1));
        tblBaoCaoDanhMuc.setFillsViewportHeight(true);
        tblBaoCaoDanhMuc.setSelectionBackground(XANH_DUONG);
        tblBaoCaoDanhMuc.setSelectionForeground(Color.WHITE);
        tblBaoCaoDanhMuc.setDefaultRenderer(Object.class, new RowRenderer());
        tblBaoCaoDanhMuc.getTableHeader().setReorderingAllowed(false);
        tblBaoCaoDanhMuc.getTableHeader().setPreferredSize(new Dimension(0, 26));
        tblBaoCaoDanhMuc.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblBaoCaoDanhMucDanhSach2, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(tblBaoCaoDanhMucDanhSach2, v, false, false, r, c);
                setFont(UngDungPhongChu.THAN_DAM);
                setBackground(TIEU_DE_MAU_NEN);
                setForeground(new Color(35, 43, 53));
                setHorizontalAlignment(c == 2 ? SwingConstants.CENTER : SwingConstants.LEFT);
                setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 1, LUOI), new EmptyBorder(0, 8, 0, 4)));
                return this;
            }
        });
        scrBaoCaoDanhMucBang = scroll(tblBaoCaoDanhMuc);
        scrBaoCaoDanhMucBang.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrBaoCaoDanhMucBang.setColumnHeaderView(tblBaoCaoDanhMuc.getTableHeader());

        txtBaoCaoDanhMucTuKhoa.setFont(UngDungPhongChu.THAN);
        txtBaoCaoDanhMucTuKhoa.setBackground(new Color(255, 255, 204));
        txtBaoCaoDanhMucTuKhoa.setBorder(new EmptyBorder(0, 10, 0, 5));
        txtBaoCaoDanhMucTuKhoa.putClientProperty("JTextField.placeholderText", "Tìm kiếm (Ctrl+F)");
        btnBaoCaoDanhMucTimKiem.setPreferredSize(new Dimension(28, 26));
        btnBaoCaoDanhMucTimKiem.setBorder(new MatteBorder(0, 1, 0, 0, new Color(222, 220, 170)));
        btnBaoCaoDanhMucTimKiem.setContentAreaFilled(false);
        btnBaoCaoDanhMucTimKiem.setFocusPainted(false);

        pnlBaoCaoDanhMucTimKiem.setBackground(new Color(255, 255, 204));
        pnlBaoCaoDanhMucTimKiem.setBorder(new MatteBorder(0, 0, 1, 0, LUOI));
        pnlBaoCaoDanhMucTimKiem.setPreferredSize(new Dimension(0, 26));
        pnlBaoCaoDanhMucTimKiem.add(txtBaoCaoDanhMucTuKhoa, BorderLayout.CENTER);
        pnlBaoCaoDanhMucTimKiem.add(btnBaoCaoDanhMucTimKiem, BorderLayout.EAST);

        pnlBaoCaoDanhMucPhai.setMinimumSize(new Dimension());
        pnlBaoCaoDanhMucDanhMucVung.setMinimumSize(new Dimension(0, 100));
        pnlBaoCaoDanhMucDanhMucVung.add(pnlBaoCaoDanhMucTimKiem, BorderLayout.NORTH);
        pnlBaoCaoDanhMucDanhMucVung.add(scrBaoCaoDanhMucBang, BorderLayout.CENTER);
        pnlBaoCaoDanhMucPhai.add(pnlBaoCaoDanhMucDanhMucVung, BorderLayout.CENTER);

        splBaoCaoDanhMucTach = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, scrBaoCaoDanhMucCay, pnlBaoCaoDanhMucPhai);
        splBaoCaoDanhMucTach.setDividerSize(2);
        splBaoCaoDanhMucTach.setBorder(null);
        splBaoCaoDanhMucTach.setContinuousLayout(true);
        splBaoCaoDanhMucTach.setResizeWeight(0.1875);
        pnlBaoCaoDanhMucKhungChua.add(splBaoCaoDanhMucTach, BorderLayout.CENTER);

        pnlBaoCaoDanhMucChanTrang.setBackground(new Color(246, 248, 251));
        pnlBaoCaoDanhMucChanTrang.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, new Color(211, 219, 228)), new EmptyBorder(0, 8, 0, 8)));
        pnlBaoCaoDanhMucChanTrang.setPreferredSize(new Dimension(0, 24));
        lblBaoCaoDanhMucTrangThaiVien2.setFont(UngDungPhongChu.NHO);
        lblBaoCaoDanhMucTrangThaiVien2.setVerticalAlignment(SwingConstants.CENTER);
        pnlBaoCaoDanhMucChanTrang.add(lblBaoCaoDanhMucTrangThaiVien2, BorderLayout.CENTER);
        pnlBaoCaoDanhMucKhungChua.add(pnlBaoCaoDanhMucChanTrang, BorderLayout.SOUTH);

        btnBaoCaoDanhMucLuuThuTuSapXep.setToolTipText("Lưu danh mục và thứ tự trên máy này");
    }

    // Hiển thị chi tiết
    public void showDetails(JComponent cmpBaoCaoDanhMucKhung) {
        if (cmpBaoCaoDanhMucChiTiet == cmpBaoCaoDanhMucKhung && splBaoCaoDanhMucChiTietTach != null) return;
        if (splBaoCaoDanhMucChiTietTach != null) {
            cuoiChiTietVachNgan = splBaoCaoDanhMucChiTietTach.getDividerLocation();
            splBaoCaoDanhMucChiTietTach.setTopComponent(null);
            splBaoCaoDanhMucChiTietTach.setBottomComponent(null);
        }
        pnlBaoCaoDanhMucPhai.removeAll();
        cmpBaoCaoDanhMucChiTiet = cmpBaoCaoDanhMucKhung;
        cmpBaoCaoDanhMucKhung.setMinimumSize(new Dimension(0, 210));
        splBaoCaoDanhMucChiTietTach = new JSplitPane(JSplitPane.VERTICAL_SPLIT, pnlBaoCaoDanhMucDanhMucVung, cmpBaoCaoDanhMucKhung);
        splBaoCaoDanhMucChiTietTach.setBorder(null);
        splBaoCaoDanhMucChiTietTach.setDividerSize(2);
        splBaoCaoDanhMucChiTietTach.setResizeWeight(0.36);
        splBaoCaoDanhMucChiTietTach.setContinuousLayout(true);
        int banDau = cuoiChiTietVachNgan >= 0 ? cuoiChiTietVachNgan : Math.max(140, Math.min(245, (int) (pnlBaoCaoDanhMucPhai.getHeight() * 0.36)));
        splBaoCaoDanhMucChiTietTach.setDividerLocation(banDau);
        pnlBaoCaoDanhMucPhai.add(splBaoCaoDanhMucChiTietTach);
        pnlBaoCaoDanhMucPhai.revalidate();
        pnlBaoCaoDanhMucPhai.repaint();
        SwingUtilities.invokeLater(() -> {
            int daChon = tblBaoCaoDanhMuc.getSelectedRow();
            if (daChon >= 0) tblBaoCaoDanhMuc.scrollRectToVisible(tblBaoCaoDanhMuc.getCellRect(daChon, 0, true));
        });
    }

    // Ẩn chi tiết
    public void hideDetails() {
        if (splBaoCaoDanhMucChiTietTach == null) return;
        cuoiChiTietVachNgan = splBaoCaoDanhMucChiTietTach.getDividerLocation();
        splBaoCaoDanhMucChiTietTach.setTopComponent(null);
        splBaoCaoDanhMucChiTietTach.setBottomComponent(null);
        pnlBaoCaoDanhMucPhai.removeAll();
        pnlBaoCaoDanhMucPhai.add(pnlBaoCaoDanhMucDanhMucVung);
        splBaoCaoDanhMucChiTietTach = null;
        cmpBaoCaoDanhMucChiTiet = null;
        pnlBaoCaoDanhMucPhai.revalidate();
        pnlBaoCaoDanhMucPhai.repaint();
    }

    // Kiểm tra xem có phải chi tiết hiển thị
    public boolean isDetailsVisible() { return splBaoCaoDanhMucChiTietTach != null; }
    // Lấy chi tiết chia đôi
    public JSplitPane getDetailSplit() { return splBaoCaoDanhMucChiTietTach; }
    // Lấy chi tiết thành phần giao diện
    public JComponent getDetailComponent() { return cmpBaoCaoDanhMucChiTiet; }
    // Xử lý scale
    public double scale() { return 1.0; }

    // Đổi kích thước
    public void resize(JPanel pnlBaoCaoDanhMucKhungChua2) {
        pnlBaoCaoDanhMucCongCu.setPreferredSize(new Dimension(0, 58));
        pnlBaoCaoDanhMucChanTrang.setPreferredSize(new Dimension(0, 24));
        int chieuRongThanhBen = Math.max(220, Math.min(280, (int) Math.round(pnlBaoCaoDanhMucKhungChua2.getWidth() * 0.1875)));
        splBaoCaoDanhMucTach.setDividerLocation(chieuRongThanhBen);
        int chieuRongBang = Math.max(400, pnlBaoCaoDanhMucKhungChua2.getWidth() - chieuRongThanhBen - splBaoCaoDanhMucTach.getDividerSize());
        int chieuRongId = 70;
        int chieuRongTep = Math.max(220, Math.min(380, (int) Math.round(chieuRongBang * 0.34)));
        int chieuRongTen = Math.max(200, chieuRongBang - chieuRongId - chieuRongTep);
        int[] cacDoRong = {chieuRongTen, chieuRongTep, chieuRongId};
        for (int i = 0; i < cacDoRong.length; i++) {
            var c = tblBaoCaoDanhMuc.getColumnModel().getColumn(i);
            c.setMinWidth(i == 2 ? 50 : 120);
            c.setPreferredWidth(cacDoRong[i]);
            c.setWidth(cacDoRong[i]);
        }
    }

    private final class RowRenderer extends DefaultTableCellRenderer {
        private BaoCaoDanhMucMoHinh.Row dongThanhVien;
        private int cotThanhVien;

        // Hiển thị nội dung từng ô trong bảng
        @Override
        public Component getTableCellRendererComponent(JTable tblBaoCaoDanhMucDanhSach, Object value, boolean selected, boolean focus, int r, int c) {
            super.getTableCellRendererComponent(tblBaoCaoDanhMucDanhSach, value, selected, false, r, c);
            dongThanhVien = moHinhThanhVien.row(r);
            cotThanhVien = c;
            setFont(dongThanhVien.kind() == BaoCaoDanhMucMoHinh.Kind.REPORT ? UngDungPhongChu.THAN : UngDungPhongChu.THAN_DAM);
            setBackground(selected ? tblBaoCaoDanhMucDanhSach.getSelectionBackground() : r % 2 == 0 ? Color.WHITE : new Color(246, 248, 250));
            setForeground(selected ? Color.WHITE : Color.BLACK);
            setHorizontalAlignment(c == 2 ? SwingConstants.CENTER : SwingConstants.LEFT);
            setBorder(new EmptyBorder(0, c == 0 ? 22 + dongThanhVien.depth() * 22 : 8, 0, 4));
            return this;
        }

        // Vẽ giao diện thành phần
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (cotThanhVien != 0 || dongThanhVien == null) return;
            Graphics2D g = (Graphics2D) graphics.create();
            int giua = getHeight() / 2, x = 5 + dongThanhVien.depth() * 22;
            g.setColor(DONG_CHI_TIET);
            g.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{1, 2}, 0));
            if (dongThanhVien.depth() > 0) {
                int cha = x - 16;
                g.drawLine(cha, 0, cha, giua);
                g.drawLine(cha, giua, x + 5, giua);
            }
            if (dongThanhVien.kind() != BaoCaoDanhMucMoHinh.Kind.REPORT) {
                int kichThuoc = 10;
                g.setStroke(new BasicStroke(1));
                g.setColor(Color.WHITE);
                g.fillRect(x, giua - kichThuoc / 2, kichThuoc, kichThuoc);
                g.setColor(dongThanhVien.kind() == BaoCaoDanhMucMoHinh.Kind.CATEGORY ? new Color(50, 90, 235) : new Color(90, 90, 90));
                g.drawRect(x, giua - kichThuoc / 2, kichThuoc, kichThuoc);
                g.drawLine(x + 2, giua, x + kichThuoc - 2, giua);
                if (!moHinhThanhVien.expanded(dongThanhVien)) g.drawLine(x + kichThuoc / 2, giua - kichThuoc / 2 + 2, x + kichThuoc / 2, giua + kichThuoc / 2 - 2);
            }
            g.dispose();
        }
    }

    // Xử lý tool
    private static JButton tool(String text, BaoCaoBieuTuong.Kind kind, int width) {
        JButton btnBaoCaoDanhMucThaoTac3 = new JButton(text, new BaoCaoBieuTuong(kind, 24));
        btnBaoCaoDanhMucThaoTac3.setFont(UngDungPhongChu.THAN);
        btnBaoCaoDanhMucThaoTac3.setHorizontalTextPosition(SwingConstants.CENTER);
        btnBaoCaoDanhMucThaoTac3.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnBaoCaoDanhMucThaoTac3.setIconTextGap(3);
        btnBaoCaoDanhMucThaoTac3.setContentAreaFilled(false);
        btnBaoCaoDanhMucThaoTac3.setFocusPainted(false);
        btnBaoCaoDanhMucThaoTac3.setBorder(new EmptyBorder(3, 4, 3, 4));
        btnBaoCaoDanhMucThaoTac3.setPreferredSize(new Dimension(width, 54));
        return btnBaoCaoDanhMucThaoTac3;
    }

    // Xử lý nội tuyến
    private static JButton inline(String text, BaoCaoBieuTuong.Kind kind, int width) {
        JButton btnBaoCaoDanhMucThaoTac2 = new JButton(text, new BaoCaoBieuTuong(kind, 22));
        btnBaoCaoDanhMucThaoTac2.setFont(UngDungPhongChu.THAN);
        btnBaoCaoDanhMucThaoTac2.setContentAreaFilled(false);
        btnBaoCaoDanhMucThaoTac2.setFocusPainted(false);
        btnBaoCaoDanhMucThaoTac2.setBorder(new EmptyBorder(3, 6, 3, 6));
        btnBaoCaoDanhMucThaoTac2.setPreferredSize(new Dimension(width, 52));
        return btnBaoCaoDanhMucThaoTac2;
    }

    // Cuộn tới
    private static JScrollPane scroll(Component view) {
        JScrollPane scrBaoCaoDanhMucKhung = new JScrollPane(view);
        scrBaoCaoDanhMucKhung.setBorder(null);
        scrBaoCaoDanhMucKhung.getViewport().setBackground(Color.WHITE);
        scrBaoCaoDanhMucKhung.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        return scrBaoCaoDanhMucKhung;
    }
}
