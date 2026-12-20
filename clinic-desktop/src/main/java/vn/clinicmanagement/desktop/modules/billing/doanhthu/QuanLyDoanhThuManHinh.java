package vn.clinicmanagement.desktop.modules.billing.doanhthu;
import vn.clinicmanagement.desktop.modules.billing.dialogs.TuyChonBaoCaoTheoDichVuHopThoai;
import vn.clinicmanagement.desktop.modules.billing.dialogs.TuyChonBaoCaoPhongKhamHopThoai;
import vn.clinicmanagement.desktop.modules.billing.dialogs.TuyChonBaoCaoLoaiHinhDichVuHopThoai;
import vn.clinicmanagement.desktop.modules.billing.dialogs.TuyChonBaoCaoDoanhThuPhieuThuHopThoai;
import vn.clinicmanagement.desktop.modules.billing.dialogs.TuyChonBaoCaoDichVuChiTietHopThoai;

import vn.clinicmanagement.application.billing.handler.BaoCaoDoanhThuHandler;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.RevenueVisitRow;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.vienphi.doanhthu.BaoCaoDoanhThuVienPhiRepository;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;

/**
 * Màn hình Quản Lý Doanh Thu (mở từ Quản Lý -> Quản Lý Doanh Thu).
 * Đồng bộ bố cục EHC và đọc dữ liệu thật từ bảng LuotKham, BenhNhan, Khoa, PhongKham, HoaDon.
 */
public final class QuanLyDoanhThuManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Quản Lý Doanh Thu";
    private static final Color LUOI = new Color(207, 210, 215);
    private static final Color DA_CHON = new Color(0, 145, 255);
    private static final Color THANH_CONG_CU_MAU_NEN = new Color(238, 242, 247);
    private static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DAU_VAO_DINH_DANG = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final DecimalFormat TIEN_DINH_DANG = new DecimalFormat("#,##0");

    private static final String[] CAC_COT = {
            "", "Ngày ra viện", "Ngày vào viện", "Mã BN", "Tên Bệnh Nhân",
            "Tuổi", "Giới Tính", "Khoa", "Phòng", "Tổng Chi Phí", "BN TT"
    };
    private static final int[] COT_CAC_DO_RONG = {26, 95, 95, 85, 190, 75, 70, 140, 165, 105, 105};

    private final IBaoCaoDoanhThuVienPhiRepository congDoc;
    final JRadioButton rdoThuNganQuanLyDoanhThuLocTheoNgayVaoVien = new JRadioButton("Lọc theo ngày vào viện", true);
    final JRadioButton rdoThuNganQuanLyDoanhThuLocTheoNgayRaVien = new JRadioButton("Lọc theo ngày ra viện");
    final JTextField txtThuNganQuanLyDoanhThuTuTruong = new JTextField();
    final JTextField txtThuNganQuanLyDoanhThuDenTruong = new JTextField();
    final JButton btnThuNganQuanLyDoanhThuTatCaBenhNhan0 = new JButton("Tất cả bệnh nhân (0)");
    final JTree treThuNganQuanLyDoanhThuBoLocCay = new JTree(new DefaultMutableTreeNode("root"));
    final JTextField txtThuNganQuanLyDoanhThuTimKiem = new JTextField() {
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) {
                g.setFont(getFont());
                g.setColor(new Color(102, 102, 81));
                g.drawString("Tìm kiếm (Ctrl+F)", 6,
                        (getHeight() - g.getFontMetrics().getHeight()) / 2 + g.getFontMetrics().getAscent());
            }
        }
    };
    final DefaultTableModel moHinhThanhVien = new DefaultTableModel(CAC_COT, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    final JTable tblThuNganQuanLyDoanhThu;
    private final JPanel pnlThuNganQuanLyDoanhThuTrai3;
    private final JSplitPane splThuNganQuanLyDoanhThu;

    private record TreeFilter(String category, String label, String value, int count) {
        @Override public String toString() { return label + " (" + count + ")"; }
    }

    private List<RevenueVisitRow> cacDongTatCaThanhVien = List.of();
    private List<RevenueVisitRow> cacDongDaHienThi = List.of();
    private String daChonDanhMuc = "";
    private String giaTriDaChon = "";
    private boolean dangDoiCay;
    private int taiTheHe;

    public QuanLyDoanhThuManHinh() {
        super("revenue-management", TIEU_DE, "💰");
        var giaoDich = new JdbcGiaoDichQuanLy();
        this.congDoc = new BaoCaoDoanhThuVienPhiRepository(new JdbcConnectionProvider(giaoDich));

        LocalDate homNay = LocalDate.now();
        txtThuNganQuanLyDoanhThuTuTruong.setText("00:00 " + homNay.minusDays(30).format(NGAY_DINH_DANG));
        txtThuNganQuanLyDoanhThuDenTruong.setText("23:59 " + homNay.format(NGAY_DINH_DANG));

        setBackground(Color.WHITE);
        pnlThuNganQuanLyDoanhThuTrai3 = buildLeftPanel();
        tblThuNganQuanLyDoanhThu = buildTable();

        JPanel pnlThuNganQuanLyDoanhThuPhai2 = new JPanel(new BorderLayout());
        pnlThuNganQuanLyDoanhThuPhai2.setBackground(Color.WHITE);
        pnlThuNganQuanLyDoanhThuPhai2.add(buildSearchBar(), BorderLayout.NORTH);

        JScrollPane scrThuNganQuanLyDoanhThuCuon = new JScrollPane(tblThuNganQuanLyDoanhThu,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrThuNganQuanLyDoanhThuCuon.setColumnHeaderView(tblThuNganQuanLyDoanhThu.getTableHeader());
        scrThuNganQuanLyDoanhThuCuon.setBorder(BorderFactory.createLineBorder(LUOI));
        scrThuNganQuanLyDoanhThuCuon.getViewport().setBackground(Color.WHITE);
        pnlThuNganQuanLyDoanhThuPhai2.add(scrThuNganQuanLyDoanhThuCuon, BorderLayout.CENTER);

        splThuNganQuanLyDoanhThu = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, pnlThuNganQuanLyDoanhThuTrai3, pnlThuNganQuanLyDoanhThuPhai2);
        splThuNganQuanLyDoanhThu.setBorder(null);
        splThuNganQuanLyDoanhThu.setDividerSize(3);
        splThuNganQuanLyDoanhThu.setContinuousLayout(true);
        splThuNganQuanLyDoanhThu.setDividerLocation(235);

        add(buildToolbar(), BorderLayout.NORTH);
        add(splThuNganQuanLyDoanhThu, BorderLayout.CENTER);

        txtThuNganQuanLyDoanhThuTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            // Cập nhật giao diện khi thêm chữ vào ô nhập
            public void insertUpdate(DocumentEvent e) { locThuNganDoanhThuTheoBoLoc(); }
            // Cập nhật giao diện khi xóa chữ trong ô nhập
            public void removeUpdate(DocumentEvent e) { locThuNganDoanhThuTheoBoLoc(); }
            // Cập nhật giao diện khi nội dung ô nhập thay đổi
            public void changedUpdate(DocumentEvent e) { locThuNganDoanhThuTheoBoLoc(); }
        });
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("control F"), "find");
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("meta F"), "find");
        getActionMap().put("find", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { txtThuNganQuanLyDoanhThuTimKiem.requestFocusInWindow(); }
        });

        refreshData();
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        loadRows();
    }

    // Dựng thanh công cụ
    private JPanel buildToolbar() {
        JPanel pnlThuNganQuanLyDoanhThuKhung = new JPanel(new BorderLayout());
        pnlThuNganQuanLyDoanhThuKhung.setBackground(THANH_CONG_CU_MAU_NEN);
        pnlThuNganQuanLyDoanhThuKhung.setBorder(new MatteBorder(0, 0, 1, 0, new Color(180, 188, 200)));
        pnlThuNganQuanLyDoanhThuKhung.setPreferredSize(new Dimension(100, 56));

        JPanel pnlThuNganQuanLyDoanhThuTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 4));
        pnlThuNganQuanLyDoanhThuTrai.setOpaque(false);

        JButton btnThuNganQuanLyDoanhThuBatTatCay = new JButton("☰");
        btnThuNganQuanLyDoanhThuBatTatCay.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        btnThuNganQuanLyDoanhThuBatTatCay.setForeground(new Color(0, 102, 184));
        btnThuNganQuanLyDoanhThuBatTatCay.setPreferredSize(new Dimension(36, 46));
        btnThuNganQuanLyDoanhThuBatTatCay.setFocusPainted(false);
        btnThuNganQuanLyDoanhThuBatTatCay.setContentAreaFilled(false);
        btnThuNganQuanLyDoanhThuBatTatCay.setBorder(new EmptyBorder(2, 4, 2, 4));
        btnThuNganQuanLyDoanhThuBatTatCay.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnThuNganQuanLyDoanhThuBatTatCay.addActionListener(e -> {
            boolean hienThi = !pnlThuNganQuanLyDoanhThuTrai3.isVisible();
            pnlThuNganQuanLyDoanhThuTrai3.setVisible(hienThi);
            if (hienThi) splThuNganQuanLyDoanhThu.setDividerLocation(235);
            revalidate();
        });

        JButton btnThuNganQuanLyDoanhThuBaoCao = new JButton("Báo Cáo ▾", reportIcon(24));
        btnThuNganQuanLyDoanhThuBaoCao.setFont(UngDungPhongChu.NHO);
        btnThuNganQuanLyDoanhThuBaoCao.setHorizontalTextPosition(SwingConstants.CENTER);
        btnThuNganQuanLyDoanhThuBaoCao.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnThuNganQuanLyDoanhThuBaoCao.setIconTextGap(2);
        btnThuNganQuanLyDoanhThuBaoCao.setPreferredSize(new Dimension(78, 48));
        btnThuNganQuanLyDoanhThuBaoCao.setFocusPainted(false);
        btnThuNganQuanLyDoanhThuBaoCao.setContentAreaFilled(false);
        btnThuNganQuanLyDoanhThuBaoCao.setBorder(new EmptyBorder(2, 6, 2, 6));
        btnThuNganQuanLyDoanhThuBaoCao.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JPopupMenu pumThuNganQuanLyDoanhThuBaoCao = buildReportMenu();
        btnThuNganQuanLyDoanhThuBaoCao.addActionListener(e -> pumThuNganQuanLyDoanhThuBaoCao.show(btnThuNganQuanLyDoanhThuBaoCao, 0, btnThuNganQuanLyDoanhThuBaoCao.getHeight()));

        pnlThuNganQuanLyDoanhThuTrai.add(btnThuNganQuanLyDoanhThuBatTatCay);
        pnlThuNganQuanLyDoanhThuTrai.add(btnThuNganQuanLyDoanhThuBaoCao);
        pnlThuNganQuanLyDoanhThuKhung.add(pnlThuNganQuanLyDoanhThuTrai, BorderLayout.WEST);

        // Right filter area
        JPanel pnlThuNganQuanLyDoanhThuPhai = new JPanel(new GridBagLayout());
        pnlThuNganQuanLyDoanhThuPhai.setOpaque(false);
        pnlThuNganQuanLyDoanhThuPhai.setBorder(new EmptyBorder(2, 8, 2, 8));
        ButtonGroup bg = new ButtonGroup();
        bg.add(rdoThuNganQuanLyDoanhThuLocTheoNgayVaoVien);
        bg.add(rdoThuNganQuanLyDoanhThuLocTheoNgayRaVien);
        for (JRadioButton rdoThuNganQuanLyDoanhThuLuaChon : List.of(rdoThuNganQuanLyDoanhThuLocTheoNgayVaoVien, rdoThuNganQuanLyDoanhThuLocTheoNgayRaVien)) {
            rdoThuNganQuanLyDoanhThuLuaChon.setOpaque(false);
            rdoThuNganQuanLyDoanhThuLuaChon.setFont(UngDungPhongChu.NHO);
            rdoThuNganQuanLyDoanhThuLuaChon.setFocusPainted(false);
        }

        txtThuNganQuanLyDoanhThuTuTruong.setFont(UngDungPhongChu.NHO);
        txtThuNganQuanLyDoanhThuTuTruong.setPreferredSize(new Dimension(130, 22));
        txtThuNganQuanLyDoanhThuDenTruong.setFont(UngDungPhongChu.NHO);
        txtThuNganQuanLyDoanhThuDenTruong.setPreferredSize(new Dimension(130, 22));

        JButton btnThuNganQuanLyDoanhThuTimKiem = new JButton("Tìm Kiếm ▾", searchIcon(22));
        btnThuNganQuanLyDoanhThuTimKiem.setFont(UngDungPhongChu.NHO);
        btnThuNganQuanLyDoanhThuTimKiem.setHorizontalTextPosition(SwingConstants.LEFT);
        btnThuNganQuanLyDoanhThuTimKiem.setIconTextGap(6);
        btnThuNganQuanLyDoanhThuTimKiem.setFocusPainted(false);
        btnThuNganQuanLyDoanhThuTimKiem.setContentAreaFilled(false);
        btnThuNganQuanLyDoanhThuTimKiem.setBorder(new EmptyBorder(4, 10, 4, 10));
        btnThuNganQuanLyDoanhThuTimKiem.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnThuNganQuanLyDoanhThuTimKiem.addActionListener(e -> loadRows());

        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(1, 4, 1, 6);
        gc.anchor = GridBagConstraints.WEST;

        gc.gridx = 0; gc.gridy = 0; pnlThuNganQuanLyDoanhThuPhai.add(rdoThuNganQuanLyDoanhThuLocTheoNgayVaoVien, gc);
        gc.gridy = 1; pnlThuNganQuanLyDoanhThuPhai.add(rdoThuNganQuanLyDoanhThuLocTheoNgayRaVien, gc);

        gc.gridx = 1; gc.gridy = 0; pnlThuNganQuanLyDoanhThuPhai.add(smallLabel("Từ ngày"), gc);
        gc.gridy = 1; pnlThuNganQuanLyDoanhThuPhai.add(smallLabel("Đến ngày"), gc);

        gc.gridx = 2; gc.gridy = 0; pnlThuNganQuanLyDoanhThuPhai.add(txtThuNganQuanLyDoanhThuTuTruong, gc);
        gc.gridy = 1; pnlThuNganQuanLyDoanhThuPhai.add(txtThuNganQuanLyDoanhThuDenTruong, gc);

        gc.gridx = 3; gc.gridy = 0; gc.gridheight = 2; gc.fill = GridBagConstraints.VERTICAL;
        pnlThuNganQuanLyDoanhThuPhai.add(btnThuNganQuanLyDoanhThuTimKiem, gc);

        pnlThuNganQuanLyDoanhThuKhung.add(pnlThuNganQuanLyDoanhThuPhai, BorderLayout.EAST);
        return pnlThuNganQuanLyDoanhThuKhung;
    }

    // Dựng báo cáo menu
    private JPopupMenu buildReportMenu() {
        JPopupMenu pumThuNganQuanLyDoanhThuTrinhDon = new JPopupMenu();
        pumThuNganQuanLyDoanhThuTrinhDon.setBackground(Color.WHITE);
        pumThuNganQuanLyDoanhThuTrinhDon.setBorder(BorderFactory.createLineBorder(new Color(165, 170, 178)));
        String[] cacPhanTu = {
                "Báo Cáo Doanh Thu Theo Phiếu Thu",
                "Báo Cáo Doanh Thu Theo Loại Hình Dịch Vụ",
                "Báo Cáo Doanh Thu Theo Phòng Khám",
                "Báo Cáo Theo Dịch Vụ (019)",
                "Báo Cáo Doanh Thu Theo Dịch Vụ Chi Tiết (019)"
        };
        for (String tieuDe : cacPhanTu) {
            JMenuItem mniThuNganQuanLyDoanhThuMi = new JMenuItem(tieuDe);
            mniThuNganQuanLyDoanhThuMi.setFont(UngDungPhongChu.THAN);
            mniThuNganQuanLyDoanhThuMi.setBackground(Color.WHITE);
            mniThuNganQuanLyDoanhThuMi.setBorder(new EmptyBorder(5, 16, 5, 16));
            if ("Báo Cáo Doanh Thu Theo Phiếu Thu".equals(tieuDe)) {
                mniThuNganQuanLyDoanhThuMi.addActionListener(e -> new TuyChonBaoCaoDoanhThuPhieuThuHopThoai(
                        SwingUtilities.getWindowAncestor(this),
                        congDoc,
                        tieuDe,
                        txtThuNganQuanLyDoanhThuTuTruong.getText(),
                        txtThuNganQuanLyDoanhThuDenTruong.getText()).setVisible(true));
            } else if ("Báo Cáo Doanh Thu Theo Loại Hình Dịch Vụ".equals(tieuDe)) {
                mniThuNganQuanLyDoanhThuMi.addActionListener(e -> new TuyChonBaoCaoLoaiHinhDichVuHopThoai(
                        SwingUtilities.getWindowAncestor(this),
                        congDoc,
                        txtThuNganQuanLyDoanhThuTuTruong.getText(),
                        txtThuNganQuanLyDoanhThuDenTruong.getText()).setVisible(true));
            } else if ("Báo Cáo Doanh Thu Theo Phòng Khám".equals(tieuDe)) {
                mniThuNganQuanLyDoanhThuMi.addActionListener(e -> new TuyChonBaoCaoPhongKhamHopThoai(
                        SwingUtilities.getWindowAncestor(this),
                        congDoc,
                        txtThuNganQuanLyDoanhThuTuTruong.getText(),
                        txtThuNganQuanLyDoanhThuDenTruong.getText()).setVisible(true));
            } else if ("Báo Cáo Theo Dịch Vụ (019)".equals(tieuDe)) {
                mniThuNganQuanLyDoanhThuMi.addActionListener(e -> new TuyChonBaoCaoTheoDichVuHopThoai(
                        SwingUtilities.getWindowAncestor(this),
                        congDoc,
                        txtThuNganQuanLyDoanhThuTuTruong.getText(),
                        txtThuNganQuanLyDoanhThuDenTruong.getText()).setVisible(true));
            } else if ("Báo Cáo Doanh Thu Theo Dịch Vụ Chi Tiết (019)".equals(tieuDe)) {
                mniThuNganQuanLyDoanhThuMi.addActionListener(e -> new TuyChonBaoCaoDichVuChiTietHopThoai(
                        SwingUtilities.getWindowAncestor(this),
                        congDoc,
                        txtThuNganQuanLyDoanhThuTuTruong.getText(),
                        txtThuNganQuanLyDoanhThuDenTruong.getText()).setVisible(true));
            } else {
                mniThuNganQuanLyDoanhThuMi.addActionListener(e -> issueThuNganDoanhThuBaoCaoCsv(tieuDe));
            }
            pumThuNganQuanLyDoanhThuTrinhDon.add(mniThuNganQuanLyDoanhThuMi);
        }
        return pumThuNganQuanLyDoanhThuTrinhDon;
    }

    // Dựng bên trái khung
    private JPanel buildLeftPanel() {
        JPanel pnlThuNganQuanLyDoanhThuTrai2 = new JPanel(new BorderLayout());
        pnlThuNganQuanLyDoanhThuTrai2.setBackground(Color.WHITE);
        pnlThuNganQuanLyDoanhThuTrai2.setBorder(new MatteBorder(0, 0, 0, 1, LUOI));

        btnThuNganQuanLyDoanhThuTatCaBenhNhan0.setFont(UngDungPhongChu.THAN_DAM);
        btnThuNganQuanLyDoanhThuTatCaBenhNhan0.setForeground(Color.WHITE);
        btnThuNganQuanLyDoanhThuTatCaBenhNhan0.setBackground(new Color(0, 114, 198));
        btnThuNganQuanLyDoanhThuTatCaBenhNhan0.setOpaque(true);
        btnThuNganQuanLyDoanhThuTatCaBenhNhan0.setBorderPainted(false);
        btnThuNganQuanLyDoanhThuTatCaBenhNhan0.setHorizontalAlignment(SwingConstants.LEFT);
        btnThuNganQuanLyDoanhThuTatCaBenhNhan0.setPreferredSize(new Dimension(235, 28));
        btnThuNganQuanLyDoanhThuTatCaBenhNhan0.setBorder(new EmptyBorder(0, 8, 0, 8));
        btnThuNganQuanLyDoanhThuTatCaBenhNhan0.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnThuNganQuanLyDoanhThuTatCaBenhNhan0.addActionListener(e -> {
            daChonDanhMuc = "";
            giaTriDaChon = "";
            treThuNganQuanLyDoanhThuBoLocCay.clearSelection();
            locThuNganDoanhThuTheoBoLoc();
        });
        pnlThuNganQuanLyDoanhThuTrai2.add(btnThuNganQuanLyDoanhThuTatCaBenhNhan0, BorderLayout.NORTH);

        treThuNganQuanLyDoanhThuBoLocCay.setRootVisible(false);
        treThuNganQuanLyDoanhThuBoLocCay.setShowsRootHandles(true);
        treThuNganQuanLyDoanhThuBoLocCay.setFont(UngDungPhongChu.THAN);
        treThuNganQuanLyDoanhThuBoLocCay.setRowHeight(22);
        var rdrThuNganQuanLyDoanhThuBoVe = new DefaultTreeCellRenderer();
        rdrThuNganQuanLyDoanhThuBoVe.setLeafIcon(null);
        rdrThuNganQuanLyDoanhThuBoVe.setOpenIcon(null);
        rdrThuNganQuanLyDoanhThuBoVe.setClosedIcon(null);
        treThuNganQuanLyDoanhThuBoLocCay.setCellRenderer(rdrThuNganQuanLyDoanhThuBoVe);
        treThuNganQuanLyDoanhThuBoLocCay.addTreeSelectionListener(e -> {
            if (dangDoiCay) return;
            var nutCay = (DefaultMutableTreeNode) treThuNganQuanLyDoanhThuBoLocCay.getLastSelectedPathComponent();
            if (nutCay == null) return;
            if (nutCay.getUserObject() instanceof TreeFilter tf) {
                daChonDanhMuc = tf.category();
                giaTriDaChon = tf.value();
            } else {
                daChonDanhMuc = "";
                giaTriDaChon = "";
            }
            locThuNganDoanhThuTheoBoLoc();
        });

        JScrollPane scrThuNganQuanLyDoanhThuCay = new JScrollPane(treThuNganQuanLyDoanhThuBoLocCay);
        scrThuNganQuanLyDoanhThuCay.setBorder(null);
        scrThuNganQuanLyDoanhThuCay.getViewport().setBackground(Color.WHITE);
        pnlThuNganQuanLyDoanhThuTrai2.add(scrThuNganQuanLyDoanhThuCay, BorderLayout.CENTER);
        return pnlThuNganQuanLyDoanhThuTrai2;
    }

    // Dựng tìm kiếm thanh
    private JPanel buildSearchBar() {
        JPanel pnlThuNganQuanLyDoanhThuTimKiem = new JPanel(new BorderLayout());
        pnlThuNganQuanLyDoanhThuTimKiem.setPreferredSize(new Dimension(100, 28));
        txtThuNganQuanLyDoanhThuTimKiem.setFont(UngDungPhongChu.THAN);
        txtThuNganQuanLyDoanhThuTimKiem.setBackground(new Color(255, 255, 193));
        txtThuNganQuanLyDoanhThuTimKiem.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(172, 172, 151)),
                new EmptyBorder(0, 6, 0, 4)));
        JButton btnThuNganQuanLyDoanhThuXoa = new JButton("🔍");
        btnThuNganQuanLyDoanhThuXoa.setFont(UngDungPhongChu.THAN);
        btnThuNganQuanLyDoanhThuXoa.setPreferredSize(new Dimension(28, 26));
        btnThuNganQuanLyDoanhThuXoa.setFocusPainted(false);
        btnThuNganQuanLyDoanhThuXoa.addActionListener(e -> {
            txtThuNganQuanLyDoanhThuTimKiem.setText("");
            locThuNganDoanhThuTheoBoLoc();
        });
        pnlThuNganQuanLyDoanhThuTimKiem.add(txtThuNganQuanLyDoanhThuTimKiem, BorderLayout.CENTER);
        pnlThuNganQuanLyDoanhThuTimKiem.add(btnThuNganQuanLyDoanhThuXoa, BorderLayout.EAST);
        return pnlThuNganQuanLyDoanhThuTimKiem;
    }

    // Dựng bảng
    private JTable buildTable() {
        JTable tblThuNganQuanLyDoanhThuDanhSach = new JTable(moHinhThanhVien);
        tblThuNganQuanLyDoanhThuDanhSach.setFont(UngDungPhongChu.THAN);
        tblThuNganQuanLyDoanhThuDanhSach.setRowHeight(23);
        tblThuNganQuanLyDoanhThuDanhSach.setShowGrid(true);
        tblThuNganQuanLyDoanhThuDanhSach.setGridColor(LUOI);
        tblThuNganQuanLyDoanhThuDanhSach.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblThuNganQuanLyDoanhThuDanhSach.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        tblThuNganQuanLyDoanhThuDanhSach.getTableHeader().setFont(UngDungPhongChu.THAN);
        tblThuNganQuanLyDoanhThuDanhSach.getTableHeader().setReorderingAllowed(false);

        for (int i = 0; i < COT_CAC_DO_RONG.length; i++) {
            tblThuNganQuanLyDoanhThuDanhSach.getColumnModel().getColumn(i).setPreferredWidth(COT_CAC_DO_RONG[i]);
        }
        tblThuNganQuanLyDoanhThuDanhSach.getColumnModel().getColumn(0).setMaxWidth(28);
        tblThuNganQuanLyDoanhThuDanhSach.getColumnModel().getColumn(0).setMinWidth(24);

        tblThuNganQuanLyDoanhThuDanhSach.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tblThuNganQuanLyDoanhThuDanhSach2, Object val, boolean sel,
                                                                     boolean foc, int row, int col) {
                super.getTableCellRendererComponent(tblThuNganQuanLyDoanhThuDanhSach2, val, sel, foc, row, col);
                setBorder(new EmptyBorder(0, 6, 0, 6));
                if (col == 0) {
                    setHorizontalAlignment(SwingConstants.CENTER);
                    setForeground(sel ? Color.WHITE : new Color(0, 145, 145));
                    setText("▶");
                } else if (col == 1 || col == 2 || col == 3 || col == 5 || col == 6) {
                    setHorizontalAlignment(SwingConstants.CENTER);
                } else if (col == 9 || col == 10) {
                    setHorizontalAlignment(SwingConstants.RIGHT);
                } else {
                    setHorizontalAlignment(SwingConstants.LEFT);
                }
                if (sel) {
                    setBackground(DA_CHON);
                    setForeground(Color.WHITE);
                } else {
                    setBackground(Color.WHITE);
                    if (col != 0) setForeground(Color.BLACK);
                }
                return this;
            }
        });
        return tblThuNganQuanLyDoanhThuDanhSach;
    }

    // Tải các dòng
    private void loadRows() {
        int theHe = ++taiTheHe;
        LocalDateTime tuNgayGio = parseDateTime(txtThuNganQuanLyDoanhThuTuTruong.getText(), LocalDate.now().minusDays(30).atStartOfDay());
        LocalDateTime toDt = parseDateTime(txtThuNganQuanLyDoanhThuDenTruong.getText(), LocalDate.now().atTime(23, 59, 59));
        boolean boLocTheoRaVien = rdoThuNganQuanLyDoanhThuLocTheoNgayRaVien.isSelected();
        var nguCanh = KhamBenhPhienNguCanh.current();
        int maCoSo = nguCanh == null ? 1 : nguCanh.idCoSo();

        new SwingWorker<List<RevenueVisitRow>, Void>() {
            @Override protected List<RevenueVisitRow> doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BaoCaoDoanhThuHandler(congDoc)).getDanhSachLuotKhamBaoCao(maCoSo, boLocTheoRaVien, tuNgayGio, toDt);
            }

            @Override protected void done() {
                if (theHe != taiTheHe || !isDisplayable()) return;
                try {
                    cacDongTatCaThanhVien = get();
                    locThuNganDoanhThuTheoBoLoc();
                } catch (Exception ex) {
                    cacDongTatCaThanhVien = List.of();
                    locThuNganDoanhThuTheoBoLoc();
                    JOptionPane.showMessageDialog(QuanLyDoanhThuManHinh.this,
                            "Không tải được dữ liệu doanh thu: " + ex.getMessage(),
                            "Quản Lý Doanh Thu", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void locThuNganDoanhThuTheoBoLoc() {
        String q = normalize(txtThuNganQuanLyDoanhThuTimKiem.getText());
        cacDongDaHienThi = cacDongTatCaThanhVien.stream()
                .filter(r -> matchesTree(r))
                .filter(r -> q.isEmpty() || normalize(
                        r.maBenhNhan() + " " + r.tenBenhNhan() + " " + r.khoa() + " " + r.phong())
                        .contains(q))
                .toList();

        moHinhThanhVien.setRowCount(0);
        for (RevenueVisitRow r : cacDongDaHienThi) {
            moHinhThanhVien.addRow(new Object[]{
                    "▶",
                    r.thoiDiemXuatVien() == null ? (r.thoiDiemNhapVien() == null ? "" : r.thoiDiemNhapVien().format(NGAY_DINH_DANG)) : r.thoiDiemXuatVien().format(NGAY_DINH_DANG),
                    r.thoiDiemNhapVien() == null ? "" : r.thoiDiemNhapVien().format(NGAY_DINH_DANG),
                    Objects.toString(r.maBenhNhan(), ""),
                    Objects.toString(r.tenBenhNhan(), ""),
                    formatAge(r.ngaySinh()),
                    formatGender(r.gioiTinh()),
                    Objects.toString(r.khoa(), ""),
                    Objects.toString(r.phong(), ""),
                    TIEN_DINH_DANG.format(r.tongChiPhi() == null ? BigDecimal.ZERO : r.tongChiPhi()),
                    TIEN_DINH_DANG.format(r.soTienBenhNhanDaTra() == null ? BigDecimal.ZERO : r.soTienBenhNhanDaTra())
            });
        }
        updateTree();
    }

    // Xử lý matches cây danh mục
    private boolean matchesTree(RevenueVisitRow r) {
        if (daChonDanhMuc.isEmpty()) return true;
        return switch (daChonDanhMuc) {
            case "AGE" -> isChild(r.ngaySinh()) ? "CHILD".equals(giaTriDaChon) : "ADULT".equals(giaTriDaChon);
            case "GENDER" -> formatGender(r.gioiTinh()).equalsIgnoreCase(giaTriDaChon);
            case "SUBJECT" -> normalizeSubject(r.loaiDoiTuong()).equals(giaTriDaChon);
            case "FEE_TYPE" -> normalizeFeeType(r.loaiDieuTri()).equals(giaTriDaChon);
            case "STATUS" -> isCompleted(r.trangThai()) ? "DONE".equals(giaTriDaChon) : "ACTIVE".equals(giaTriDaChon);
            default -> true;
        };
    }

    // Cập nhật cây danh mục
    private void updateTree() {
        btnThuNganQuanLyDoanhThuTatCaBenhNhan0.setText("Tất cả bệnh nhân (" + cacDongTatCaThanhVien.size() + ")");
        dangDoiCay = true;
        var goc = new DefaultMutableTreeNode("root");

        int conSoLuong = (int) cacDongTatCaThanhVien.stream().filter(r -> isChild(r.ngaySinh())).count();
        int nguoiLonSoLuong = cacDongTatCaThanhVien.size() - conSoLuong;
        var nhomTuoi = new DefaultMutableTreeNode("Độ tuổi");
        if (conSoLuong > 0) nhomTuoi.add(new DefaultMutableTreeNode(new TreeFilter("AGE", "Trẻ em", "CHILD", conSoLuong)));
        if (nguoiLonSoLuong > 0) nhomTuoi.add(new DefaultMutableTreeNode(new TreeFilter("AGE", "Người lớn", "ADULT", nguoiLonSoLuong)));

        int namSoLuong = (int) cacDongTatCaThanhVien.stream().filter(r -> "Nam".equalsIgnoreCase(formatGender(r.gioiTinh()))).count();
        int nuSoLuong = (int) cacDongTatCaThanhVien.stream().filter(r -> "Nữ".equalsIgnoreCase(formatGender(r.gioiTinh()))).count();
        var nhomGioiTinh = new DefaultMutableTreeNode("Giới tính");
        nhomGioiTinh.add(new DefaultMutableTreeNode(new TreeFilter("GENDER", "Nam", "Nam", namSoLuong)));
        nhomGioiTinh.add(new DefaultMutableTreeNode(new TreeFilter("GENDER", "Nữ", "Nữ", nuSoLuong)));

        int thuPhiCnt = (int) cacDongTatCaThanhVien.stream().filter(r -> "Thu phí".equals(normalizeSubject(r.loaiDoiTuong()))).count();
        int bhytCnt = cacDongTatCaThanhVien.size() - thuPhiCnt;
        var nhomDoiTuong = new DefaultMutableTreeNode("Đối tượng");
        nhomDoiTuong.add(new DefaultMutableTreeNode(new TreeFilter("SUBJECT", "Thu phí", "Thu phí", thuPhiCnt)));
        if (bhytCnt > 0) nhomDoiTuong.add(new DefaultMutableTreeNode(new TreeFilter("SUBJECT", "BHYT", "BHYT", bhytCnt)));

        int dauRaSoLuong = (int) cacDongTatCaThanhVien.stream().filter(r -> "Ngoại trú".equals(normalizeFeeType(r.loaiDieuTri()))).count();
        int inCnt = cacDongTatCaThanhVien.size() - dauRaSoLuong;
        var nhomPhi = new DefaultMutableTreeNode("Loại viện phí");
        nhomPhi.add(new DefaultMutableTreeNode(new TreeFilter("FEE_TYPE", "Ngoại trú", "Ngoại trú", dauRaSoLuong)));
        if (inCnt > 0) nhomPhi.add(new DefaultMutableTreeNode(new TreeFilter("FEE_TYPE", "Nội trú", "Nội trú", inCnt)));

        int daXongSoLuong = (int) cacDongTatCaThanhVien.stream().filter(r -> isCompleted(r.trangThai())).count();
        int hoatDongSoLuong = cacDongTatCaThanhVien.size() - daXongSoLuong;
        var nhomTrangThai = new DefaultMutableTreeNode("Trạng thái");
        nhomTrangThai.add(new DefaultMutableTreeNode(new TreeFilter("STATUS", "Đang điều trị", "ACTIVE", hoatDongSoLuong)));
        nhomTrangThai.add(new DefaultMutableTreeNode(new TreeFilter("STATUS", "Kết thúc điều trị", "DONE", daXongSoLuong)));

        goc.add(nhomTuoi);
        goc.add(nhomGioiTinh);
        goc.add(nhomDoiTuong);
        goc.add(nhomPhi);
        goc.add(nhomTrangThai);
        treThuNganQuanLyDoanhThuBoLocCay.setModel(new DefaultTreeModel(goc));
        for (int i = 0; i < treThuNganQuanLyDoanhThuBoLocCay.getRowCount(); i++) treThuNganQuanLyDoanhThuBoLocCay.expandRow(i);
        dangDoiCay = false;
    }

    // Xuất báo cáo file CSV
    private void issueThuNganDoanhThuBaoCaoCsv(String reportTitle) {
        JFileChooser fchThuNganQuanLyDoanhThuBoChon = new JFileChooser();
        fchThuNganQuanLyDoanhThuBoChon.setSelectedFile(new File(normalize(reportTitle).replaceAll("[^a-z0-9]+", "-") + ".csv"));
        if (fchThuNganQuanLyDoanhThuBoChon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try (var boGhi = new OutputStreamWriter(new FileOutputStream(fchThuNganQuanLyDoanhThuBoChon.getSelectedFile()), StandardCharsets.UTF_8)) {
            boGhi.write('\ufeff');
            for (int r = -1; r < moHinhThanhVien.getRowCount(); r++) {
                for (int c = 1; c < moHinhThanhVien.getColumnCount(); c++) {
                    if (c > 1) boGhi.write(',');
                    String o = String.valueOf(r < 0 ? moHinhThanhVien.getColumnName(c) : moHinhThanhVien.getValueAt(r, c));
                    if (o.matches("^[=+@\\-].*")) o = "'" + o;
                    boGhi.write('"' + o.replace("\"", "\"\"") + '"');
                }
                boGhi.write("\r\n");
            }
            JOptionPane.showMessageDialog(this, "Đã xuất \"" + reportTitle + "\".", reportTitle, JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Không ghi được tệp CSV.", reportTitle, JOptionPane.ERROR_MESSAGE);
        }
    }

    // Phân tích ngày thời gian
    private static LocalDateTime parseDateTime(String text, LocalDateTime fallback) {
        try {
            return LocalDateTime.parse(text == null ? "" : text.trim(), DAU_VAO_DINH_DANG);
        } catch (DateTimeParseException ex) {
            return fallback;
        }
    }

    // Kiểm tra xem có phải con
    private static boolean isChild(LocalDate dob) {
        return dob != null && Period.between(dob, LocalDate.now()).getYears() < 16;
    }

    // Định dạng tuổi
    private static String formatAge(LocalDate dob) {
        if (dob == null) return "";
        Period p = Period.between(dob, LocalDate.now());
        int soNam = p.getYears();
        if (soNam >= 3) return String.valueOf(soNam);
        int cacThang = soNam * 12 + p.getMonths();
        return Math.max(cacThang, 1) + " tháng";
    }

    // Định dạng giới tính
    private static String formatGender(String g) {
        if (g == null) return "";
        if ("M".equalsIgnoreCase(g) || "NAM".equalsIgnoreCase(g)) return "Nam";
        if ("F".equalsIgnoreCase(g) || "NU".equalsIgnoreCase(g) || "NỮ".equalsIgnoreCase(g)) return "Nữ";
        return g;
    }

    // Chuẩn hóa subject
    private static String normalizeSubject(String s) {
        return s != null && s.toUpperCase(Locale.ROOT).contains("BHYT") ? "BHYT" : "Thu phí";
    }

    // Chuẩn hóa phí loại
    private static String normalizeFeeType(String s) {
        return s != null && s.toUpperCase(Locale.ROOT).contains("NOI_TRU") ? "Nội trú" : "Ngoại trú";
    }

    // Kiểm tra xem có phải đã hoàn tất
    private static boolean isCompleted(String status) {
        if (status == null) return false;
        String u = status.toUpperCase(Locale.ROOT);
        return u.contains("HOAN_THANH") || u.contains("KET_THUC") || u.contains("DA_RA_VIEN");
    }

    // Chuẩn hóa
    private static String normalize(String s) {
        return Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT).trim();
    }

    // Xử lý small nhãn
    private static JLabel smallLabel(String text) {
        JLabel lblThuNganQuanLyDoanhThuThongTin = new JLabel(text);
        lblThuNganQuanLyDoanhThuThongTin.setFont(UngDungPhongChu.NHO);
        return lblThuNganQuanLyDoanhThuThongTin;
    }

    // Xử lý báo cáo biểu tượng
    private static Icon reportIcon(int size) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.translate(x, y);
                g.setColor(new Color(95, 165, 220));
                g.fillRoundRect(2, 7, size - 4, size - 10, 3, 3);
                g.setColor(Color.WHITE);
                g.fillRect(6, 2, size - 12, 7);
                g.fillRect(6, 13, size - 12, 8);
                g.setColor(new Color(55, 95, 140));
                g.drawRect(6, 2, size - 12, 7);
                g.drawRect(6, 13, size - 12, 8);
                g.dispose();
            }
        };
    }

    // Tìm kiếm biểu tượng
    private static Icon searchIcon(int size) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.translate(x, y);
                g.setColor(new Color(65, 135, 195));
                g.setStroke(new BasicStroke(2f));
                g.drawOval(2, 2, size - 9, size - 9);
                g.drawLine(size - 8, size - 8, size - 2, size - 2);
                g.dispose();
            }
        };
    }
}
