package vn.clinicmanagement.desktop.modules.cabinet.dialogs;
import vn.clinicmanagement.desktop.modules.cabinet.components.TuTrucThanhCongCu;
import vn.clinicmanagement.desktop.modules.cabinet.TuTrucVatTuManHinh;

import vn.clinicmanagement.application.cabinet.handler.TuTrucVatTuHandler;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.Kho;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.Lo;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.NhomTonKho;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocBieuTuong;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicMenuItemUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreeSelectionModel;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/**
 * Cửa sổ "Danh Sách Vật Tư Trong Kho" mở từ menu Danh Sách của Tủ Trực Vật Tư.
 * Tra cứu tồn theo kho, tủ trực và nhóm mặt hàng.
 */
public final class TuTrucVatTuTrongKhoHopThoai extends JDialog {
    private static final Color LUOI = new Color(207, 210, 215);
    private static final Color DA_CHON = new Color(0, 145, 255);
    private static final Color LE_BEN = new Color(226, 226, 226);
    private static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DecimalFormat DINH_DANG_SO_LUONG = createQtyFormat();

    private static final String[] CAC_COT = {
            "Mã Mặt Hàng", "Tên Mặt Hàng", "Đơn Vị", "Số Lô", "Tồn Kho",
            "Chờ Xuất", "Đóng Băng", "Hạn Dùng", "Số Đăng Ký", "Đầu Kỳ (Khởi Tạo)"
    };
    private static final int[] COT_CAC_DO_RONG = {95, 250, 65, 90, 80, 75, 80, 90, 95, 120};

    private final ITuTrucRepository duLieuThanhVien;
    private final String phienThanhVien;

    final JComboBox<Kho> cmpTuTrucVatTuTrongKhoKho = new JComboBox<>();
    final JCheckBox chkTuTrucVatTuTrongKhoHienThiLoDaHet = new JCheckBox("Hiển thị lô đã hết");
    final JCheckBox chkTuTrucVatTuTrongKhoHienThiCanhBaoTon = new JCheckBox("Hiển thị cảnh báo tồn kho = 0");
    final JCheckBox chkTuTrucVatTuTrongKhoHienThiTongHop = new JCheckBox("Hiển thị tổng hợp");
    final JCheckBox chkTuTrucVatTuTrongKhoHienThiTongHopKhi = new JCheckBox("Hiển thị tổng hợp khi cùng giá, số lô, HSD, SĐK");
    final JButton btnTuTrucVatTuTrongKhoTatCa0 = new JButton("Tất cả (0)");
    final JTree treTuTrucVatTuTrongKhoDanhMuc2 = new JTree(new DefaultMutableTreeNode("root"));
    private final Map<NhomTonKho, DefaultMutableTreeNode> danhMucCacNutCay = new EnumMap<>(NhomTonKho.class);
    final JTextField txtTuTrucVatTuTrongKhoTimKiem = new JTextField() {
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
    final JTable tblTuTrucVatTuTrongKho;
    private final JLabel lblTuTrucVatTuTrongKhoTrangThaiVien2 = new JLabel();
    private final JPopupMenu pumTuTrucVatTuTrongKhoDongNguCanh;

    private List<Lo> thoTonKho = List.of();
    private List<Lo> daHienThi = List.of();
    private boolean dangDoiCacKho;
    private int khoTheHe, tonKhoTheHe;

    public TuTrucVatTuTrongKhoHopThoai(Window owner, ITuTrucRepository data, int initialWarehouseId) {
        super(owner, "Danh Sách Vật Tư Trong Kho", ModalityType.MODELESS);
        this.duLieuThanhVien = Objects.requireNonNull(data);
        var nguCanh = KhamBenhPhienNguCanh.current();
        this.phienThanhVien = nguCanh == null ? "" : nguCanh.idPhien().toString();

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1240, 720);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);

        // 1. Toolbar
        add(buildToolbar(), BorderLayout.NORTH);

        // 2. Left sidebar + Right table split
        JPanel pnlTuTrucVatTuTrongKhoTrai = buildLeftPanel();
        JPanel pnlTuTrucVatTuTrongKhoPhai = new JPanel(new BorderLayout());
        pnlTuTrucVatTuTrongKhoPhai.setBackground(Color.WHITE);

        JPanel pnlTuTrucVatTuTrongKhoTimKiem = new JPanel(new BorderLayout());
        pnlTuTrucVatTuTrongKhoTimKiem.setPreferredSize(new Dimension(100, 28));
        txtTuTrucVatTuTrongKhoTimKiem.setName("tuTrucKhoTimNhanh");
        txtTuTrucVatTuTrongKhoTimKiem.setFont(UngDungPhongChu.THAN);
        txtTuTrucVatTuTrongKhoTimKiem.setBackground(new Color(255, 255, 193));
        txtTuTrucVatTuTrongKhoTimKiem.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(172, 172, 151)),
                new EmptyBorder(0, 6, 0, 4)));
        JButton btnTuTrucVatTuTrongKhoTim = new JButton(TuTrucThanhCongCu.scaled(NhaThuocBieuTuong.createSearchIcon(), 16));
        btnTuTrucVatTuTrongKhoTim.setPreferredSize(new Dimension(28, 26));
        btnTuTrucVatTuTrongKhoTim.addActionListener(e -> locTuTrucVatTuTrongKhoTheoBoLoc());
        pnlTuTrucVatTuTrongKhoTimKiem.add(txtTuTrucVatTuTrongKhoTimKiem, BorderLayout.CENTER);
        pnlTuTrucVatTuTrongKhoTimKiem.add(btnTuTrucVatTuTrongKhoTim, BorderLayout.EAST);
        pnlTuTrucVatTuTrongKhoPhai.add(pnlTuTrucVatTuTrongKhoTimKiem, BorderLayout.NORTH);

        tblTuTrucVatTuTrongKho = buildTable();
        pumTuTrucVatTuTrongKhoDongNguCanh = buildRowContextMenu();
        wireTableInteractions();

        JScrollPane scrTuTrucVatTuTrongKhoCuon = new JScrollPane(tblTuTrucVatTuTrongKho,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrTuTrucVatTuTrongKhoCuon.setColumnHeaderView(tblTuTrucVatTuTrongKho.getTableHeader());
        scrTuTrucVatTuTrongKhoCuon.setBorder(BorderFactory.createLineBorder(LUOI));
        scrTuTrucVatTuTrongKhoCuon.getViewport().setBackground(Color.WHITE);
        pnlTuTrucVatTuTrongKhoPhai.add(scrTuTrucVatTuTrongKhoCuon, BorderLayout.CENTER);

        JSplitPane splTuTrucVatTuTrongKhoTach = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, pnlTuTrucVatTuTrongKhoTrai, pnlTuTrucVatTuTrongKhoPhai);
        splTuTrucVatTuTrongKhoTach.setBorder(null);
        splTuTrucVatTuTrongKhoTach.setDividerSize(3);
        splTuTrucVatTuTrongKhoTach.setContinuousLayout(true);
        splTuTrucVatTuTrongKhoTach.setDividerLocation(240);
        add(splTuTrucVatTuTrongKhoTach, BorderLayout.CENTER);

        // 3. Bottom status bar
        JPanel pnlTuTrucVatTuTrongKhoTrangThai = new JPanel(new BorderLayout());
        pnlTuTrucVatTuTrongKhoTrangThai.setBackground(new Color(245, 245, 245));
        pnlTuTrucVatTuTrongKhoTrangThai.setBorder(new MatteBorder(1, 0, 0, 0, LUOI));
        lblTuTrucVatTuTrongKhoTrangThaiVien2.setFont(UngDungPhongChu.NHO);
        lblTuTrucVatTuTrongKhoTrangThaiVien2.setForeground(new Color(0, 51, 153));
        lblTuTrucVatTuTrongKhoTrangThaiVien2.setBorder(new EmptyBorder(3, 8, 3, 8));
        pnlTuTrucVatTuTrongKhoTrangThai.add(lblTuTrucVatTuTrongKhoTrangThaiVien2, BorderLayout.WEST);
        add(pnlTuTrucVatTuTrongKhoTrangThai, BorderLayout.SOUTH);

        // Listeners
        cmpTuTrucVatTuTrongKhoKho.addActionListener(e -> {
            if (!dangDoiCacKho) loadTuTrucVatTuTrongKho();
        });
        ItemListener boLocBoLangNghe = e -> locTuTrucVatTuTrongKhoTheoBoLoc();
        chkTuTrucVatTuTrongKhoHienThiLoDaHet.addItemListener(boLocBoLangNghe);
        chkTuTrucVatTuTrongKhoHienThiCanhBaoTon.addItemListener(boLocBoLangNghe);
        chkTuTrucVatTuTrongKhoHienThiTongHop.addItemListener(boLocBoLangNghe);
        chkTuTrucVatTuTrongKhoHienThiTongHopKhi.addItemListener(boLocBoLangNghe);
        txtTuTrucVatTuTrongKhoTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            // Cập nhật giao diện khi thêm chữ vào ô nhập
            public void insertUpdate(DocumentEvent e) { locTuTrucVatTuTrongKhoTheoBoLoc(); }
            // Cập nhật giao diện khi xóa chữ trong ô nhập
            public void removeUpdate(DocumentEvent e) { locTuTrucVatTuTrongKhoTheoBoLoc(); }
            // Cập nhật giao diện khi nội dung ô nhập thay đổi
            public void changedUpdate(DocumentEvent e) { locTuTrucVatTuTrongKhoTheoBoLoc(); }
        });

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("control F"), "find");
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("meta F"), "find");
        getRootPane().getActionMap().put("find", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            public void actionPerformed(ActionEvent e) {
                txtTuTrucVatTuTrongKhoTimKiem.requestFocusInWindow();
                txtTuTrucVatTuTrongKhoTimKiem.selectAll();
            }
        });

        loadTuTrucVatTuDanhSachKho(initialWarehouseId);
    }

    // Dựng thanh công cụ
    private JPanel buildToolbar() {
        JPanel pnlTuTrucVatTuTrongKhoKhung = new JPanel(new BorderLayout());
        pnlTuTrucVatTuTrongKhoKhung.setBackground(new Color(248, 248, 248));
        pnlTuTrucVatTuTrongKhoKhung.setBorder(new MatteBorder(0, 0, 1, 0, LUOI));
        pnlTuTrucVatTuTrongKhoKhung.setPreferredSize(new Dimension(100, 56));

        JPanel pnlTuTrucVatTuTrongKhoCongCuTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        pnlTuTrucVatTuTrongKhoCongCuTrai.setOpaque(false);

        JButton btnTuTrucVatTuTrongKhoThaoTac = new JButton(TuTrucThanhCongCu.scaled(NhaThuocBieuTuong.createMenuIcon(), 24));
        btnTuTrucVatTuTrongKhoThaoTac.setPreferredSize(new Dimension(42, 48));
        btnTuTrucVatTuTrongKhoThaoTac.setFocusPainted(false);
        btnTuTrucVatTuTrongKhoThaoTac.setContentAreaFilled(false);
        btnTuTrucVatTuTrongKhoThaoTac.setBorder(new EmptyBorder(2, 4, 2, 4));
        btnTuTrucVatTuTrongKhoThaoTac.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JPopupMenu pumTuTrucVatTuTrongKhoHeThong = new JPopupMenu();
        JMenuItem mniTuTrucVatTuTrongKhoLamMoi = new JMenuItem("Làm mới");
        mniTuTrucVatTuTrongKhoLamMoi.setFont(UngDungPhongChu.THAN);
        mniTuTrucVatTuTrongKhoLamMoi.addActionListener(e -> loadLaiTuTrucVatTuDanhSachKho());
        JMenuItem mniTuTrucVatTuTrongKhoXuatDanhSachCSV = new JMenuItem("Xuất danh sách CSV");
        mniTuTrucVatTuTrongKhoXuatDanhSachCSV.setFont(UngDungPhongChu.THAN);
        mniTuTrucVatTuTrongKhoXuatDanhSachCSV.addActionListener(e -> issueTuTrucVatTuTrongKhoCsv());
        JMenuItem mniTuTrucVatTuTrongKhoDong = new JMenuItem("Đóng");
        mniTuTrucVatTuTrongKhoDong.setFont(UngDungPhongChu.THAN);
        mniTuTrucVatTuTrongKhoDong.addActionListener(e -> dispose());
        pumTuTrucVatTuTrongKhoHeThong.add(mniTuTrucVatTuTrongKhoLamMoi);
        pumTuTrucVatTuTrongKhoHeThong.add(mniTuTrucVatTuTrongKhoXuatDanhSachCSV);
        pumTuTrucVatTuTrongKhoHeThong.addSeparator();
        pumTuTrucVatTuTrongKhoHeThong.add(mniTuTrucVatTuTrongKhoDong);
        btnTuTrucVatTuTrongKhoThaoTac.addActionListener(e -> pumTuTrucVatTuTrongKhoHeThong.show(btnTuTrucVatTuTrongKhoThaoTac, 0, btnTuTrucVatTuTrongKhoThaoTac.getHeight()));

        JButton btnTuTrucVatTuTrongKhoLamMoi = new JButton("Làm Mới", refreshIcon(22));
        btnTuTrucVatTuTrongKhoLamMoi.setFont(UngDungPhongChu.NHO);
        btnTuTrucVatTuTrongKhoLamMoi.setHorizontalTextPosition(SwingConstants.CENTER);
        btnTuTrucVatTuTrongKhoLamMoi.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnTuTrucVatTuTrongKhoLamMoi.setIconTextGap(2);
        btnTuTrucVatTuTrongKhoLamMoi.setPreferredSize(new Dimension(64, 48));
        btnTuTrucVatTuTrongKhoLamMoi.setFocusPainted(false);
        btnTuTrucVatTuTrongKhoLamMoi.setContentAreaFilled(false);
        btnTuTrucVatTuTrongKhoLamMoi.setBorder(new EmptyBorder(2, 4, 2, 4));
        btnTuTrucVatTuTrongKhoLamMoi.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnTuTrucVatTuTrongKhoLamMoi.addActionListener(e -> loadLaiTuTrucVatTuDanhSachKho());

        pnlTuTrucVatTuTrongKhoCongCuTrai.add(btnTuTrucVatTuTrongKhoThaoTac);
        pnlTuTrucVatTuTrongKhoCongCuTrai.add(btnTuTrucVatTuTrongKhoLamMoi);

        // Checkboxes grid (2x2)
        JPanel pnlTuTrucVatTuTrongKhoKiemTra = new JPanel(new GridLayout(2, 2, 12, 0));
        pnlTuTrucVatTuTrongKhoKiemTra.setOpaque(false);
        pnlTuTrucVatTuTrongKhoKiemTra.setBorder(new EmptyBorder(4, 12, 4, 8));
        for (JCheckBox chkTuTrucVatTuTrongKhoLuaChon : List.of(chkTuTrucVatTuTrongKhoHienThiLoDaHet, chkTuTrucVatTuTrongKhoHienThiTongHop, chkTuTrucVatTuTrongKhoHienThiCanhBaoTon, chkTuTrucVatTuTrongKhoHienThiTongHopKhi)) {
            chkTuTrucVatTuTrongKhoLuaChon.setFont(UngDungPhongChu.NHO);
            chkTuTrucVatTuTrongKhoLuaChon.setOpaque(false);
            chkTuTrucVatTuTrongKhoLuaChon.setFocusPainted(false);
        }
        pnlTuTrucVatTuTrongKhoKiemTra.add(chkTuTrucVatTuTrongKhoHienThiLoDaHet);
        pnlTuTrucVatTuTrongKhoKiemTra.add(chkTuTrucVatTuTrongKhoHienThiTongHop);
        pnlTuTrucVatTuTrongKhoKiemTra.add(chkTuTrucVatTuTrongKhoHienThiCanhBaoTon);
        pnlTuTrucVatTuTrongKhoKiemTra.add(chkTuTrucVatTuTrongKhoHienThiTongHopKhi);
        pnlTuTrucVatTuTrongKhoCongCuTrai.add(pnlTuTrucVatTuTrongKhoKiemTra);

        pnlTuTrucVatTuTrongKhoKhung.add(pnlTuTrucVatTuTrongKhoCongCuTrai, BorderLayout.WEST);

        JLabel lblTuTrucVatTuTrongKhoKho = new JLabel("DANH SÁCH VẬT TƯ TRONG KHO");
        lblTuTrucVatTuTrongKhoKho.setFont(UngDungPhongChu.TIEU_DE_THANH_VIEN);
        lblTuTrucVatTuTrongKhoKho.setForeground(new Color(175, 0, 0));
        lblTuTrucVatTuTrongKhoKho.setBorder(new EmptyBorder(0, 8, 0, 16));
        pnlTuTrucVatTuTrongKhoKhung.add(lblTuTrucVatTuTrongKhoKho, BorderLayout.EAST);

        return pnlTuTrucVatTuTrongKhoKhung;
    }

    // Dựng bên trái khung
    private JPanel buildLeftPanel() {
        JPanel pnlTuTrucVatTuTrongKhoTrai2 = new JPanel(new BorderLayout());
        pnlTuTrucVatTuTrongKhoTrai2.setBackground(Color.WHITE);
        pnlTuTrucVatTuTrongKhoTrai2.setMinimumSize(new Dimension(190, 0));

        cmpTuTrucVatTuTrongKhoKho.setFont(UngDungPhongChu.TU_TRUC_TEN_TU);
        cmpTuTrucVatTuTrongKhoKho.setForeground(Color.RED);
        cmpTuTrucVatTuTrongKhoKho.setBackground(Color.WHITE);
        cmpTuTrucVatTuTrongKhoKho.setPreferredSize(new Dimension(240, 28));
        cmpTuTrucVatTuTrongKhoKho.setToolTipText("Chọn kho hoặc tủ trực");
        cmpTuTrucVatTuTrongKhoKho.setRenderer(new DefaultListCellRenderer() {
            // Hiển thị từng dòng trong danh sách
            @Override
            public Component getListCellRendererComponent(JList<?> lstTuTrucVatTuTrongKhoDanhSach, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(lstTuTrucVatTuTrongKhoDanhSach, value, index, selected, focus);
                if (value == null) setText("(Chọn kho hoặc tủ trực)");
                setForeground(selected ? Color.WHITE : Color.RED);
                return this;
            }
        });
        pnlTuTrucVatTuTrongKhoTrai2.add(cmpTuTrucVatTuTrongKhoKho, BorderLayout.NORTH);

        JPanel pnlTuTrucVatTuTrongKhoVung = new JPanel(new BorderLayout());
        pnlTuTrucVatTuTrongKhoVung.setBackground(Color.WHITE);

        btnTuTrucVatTuTrongKhoTatCa0.setFont(UngDungPhongChu.TU_TRUC_DAM);
        btnTuTrucVatTuTrongKhoTatCa0.setHorizontalAlignment(SwingConstants.LEFT);
        btnTuTrucVatTuTrongKhoTatCa0.setBorder(new EmptyBorder(2, 8, 2, 4));
        btnTuTrucVatTuTrongKhoTatCa0.setPreferredSize(new Dimension(240, 24));
        btnTuTrucVatTuTrongKhoTatCa0.setBackground(DA_CHON);
        btnTuTrucVatTuTrongKhoTatCa0.setForeground(Color.WHITE);
        btnTuTrucVatTuTrongKhoTatCa0.setOpaque(true);
        btnTuTrucVatTuTrongKhoTatCa0.setFocusPainted(false);
        btnTuTrucVatTuTrongKhoTatCa0.addActionListener(e -> treTuTrucVatTuTrongKhoDanhMuc2.clearSelection());
        pnlTuTrucVatTuTrongKhoVung.add(btnTuTrucVatTuTrongKhoTatCa0, BorderLayout.NORTH);

        treTuTrucVatTuTrongKhoDanhMuc2.setRootVisible(false);
        treTuTrucVatTuTrongKhoDanhMuc2.setShowsRootHandles(false);
        treTuTrucVatTuTrongKhoDanhMuc2.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        treTuTrucVatTuTrongKhoDanhMuc2.setRowHeight(22);
        treTuTrucVatTuTrongKhoDanhMuc2.setFont(UngDungPhongChu.TU_TRUC);
        treTuTrucVatTuTrongKhoDanhMuc2.setBackground(Color.WHITE);
        treTuTrucVatTuTrongKhoDanhMuc2.putClientProperty("JTree.lineStyle", "Angled");
        if (treTuTrucVatTuTrongKhoDanhMuc2.getUI() instanceof javax.swing.plaf.basic.BasicTreeUI ui) {
            ui.setExpandedIcon(NhaThuocBieuTuong.createMinusBoxIcon());
            ui.setLeftChildIndent(10);
            ui.setRightChildIndent(18);
        }
        treTuTrucVatTuTrongKhoDanhMuc2.setCellRenderer(new DefaultTreeCellRenderer() {
            // Hiển thị từng mục trên cây danh mục
            @Override
            public Component getTreeCellRendererComponent(JTree treTuTrucVatTuTrongKhoDanhMuc, Object value, boolean selected,
                                                          boolean expanded, boolean leaf, int row, boolean focus) {
                super.getTreeCellRendererComponent(treTuTrucVatTuTrongKhoDanhMuc, value, selected, expanded, leaf, row, focus);
                setLeafIcon(null);
                setClosedIcon(null);
                setOpenIcon(null);
                setFont(leaf ? UngDungPhongChu.TU_TRUC : UngDungPhongChu.TU_TRUC_DAM);
                setTextSelectionColor(Color.WHITE);
                setBackgroundSelectionColor(DA_CHON);
                return this;
            }
        });
        var goc = (DefaultMutableTreeNode) treTuTrucVatTuTrongKhoDanhMuc2.getModel().getRoot();
        for (NhomTonKho nhom : NhomTonKho.values()) {
            var nutCay = new DefaultMutableTreeNode(new CategoryCount(nhom, 0));
            danhMucCacNutCay.put(nhom, nutCay);
            goc.add(nutCay);
        }
        ((DefaultTreeModel) treTuTrucVatTuTrongKhoDanhMuc2.getModel()).reload();
        treTuTrucVatTuTrongKhoDanhMuc2.addTreeSelectionListener(e -> {
            boolean tatCa = treTuTrucVatTuTrongKhoDanhMuc2.isSelectionEmpty();
            btnTuTrucVatTuTrongKhoTatCa0.setBackground(tatCa ? DA_CHON : Color.WHITE);
            btnTuTrucVatTuTrongKhoTatCa0.setForeground(tatCa ? Color.WHITE : Color.BLACK);
            locTuTrucVatTuTrongKhoTheoBoLoc();
        });

        JScrollPane scrTuTrucVatTuTrongKhoCay = new JScrollPane(treTuTrucVatTuTrongKhoDanhMuc2);
        scrTuTrucVatTuTrongKhoCay.setBorder(null);
        pnlTuTrucVatTuTrongKhoVung.add(scrTuTrucVatTuTrongKhoCay, BorderLayout.CENTER);
        pnlTuTrucVatTuTrongKhoTrai2.add(pnlTuTrucVatTuTrongKhoVung, BorderLayout.CENTER);
        return pnlTuTrucVatTuTrongKhoTrai2;
    }

    // Dựng bảng
    private JTable buildTable() {
        JTable tblTuTrucVatTuTrongKhoDanhSach2 = new JTable(moHinhThanhVien) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int y = getRowCount() * getRowHeight();
                g.setColor(LUOI);
                for (int dongChiTiet = y; dongChiTiet < getHeight(); dongChiTiet += getRowHeight()) {
                    g.drawLine(0, dongChiTiet, getWidth(), dongChiTiet);
                }
                int x = 0;
                for (int c = 0; c < getColumnCount(); c++) {
                    x += getColumnModel().getColumn(c).getWidth();
                    g.drawLine(x - 1, y, x - 1, getHeight());
                }
            }
        };
        tblTuTrucVatTuTrongKhoDanhSach2.setRowHeight(24);
        tblTuTrucVatTuTrongKhoDanhSach2.setFont(UngDungPhongChu.THAN);
        tblTuTrucVatTuTrongKhoDanhSach2.setGridColor(LUOI);
        tblTuTrucVatTuTrongKhoDanhSach2.setShowGrid(true);
        tblTuTrucVatTuTrongKhoDanhSach2.setIntercellSpacing(new Dimension(1, 1));
        tblTuTrucVatTuTrongKhoDanhSach2.setFillsViewportHeight(true);
        tblTuTrucVatTuTrongKhoDanhSach2.setBackground(Color.WHITE);
        tblTuTrucVatTuTrongKhoDanhSach2.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblTuTrucVatTuTrongKhoDanhSach2.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        tblTuTrucVatTuTrongKhoDanhSach2.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        tblTuTrucVatTuTrongKhoDanhSach2.getTableHeader().setPreferredSize(new Dimension(100, 28));
        tblTuTrucVatTuTrongKhoDanhSach2.getTableHeader().setReorderingAllowed(false);
        tblTuTrucVatTuTrongKhoDanhSach2.getTableHeader().setBackground(new Color(250, 250, 250));

        for (int i = 0; i < COT_CAC_DO_RONG.length; i++) {
            var col = tblTuTrucVatTuTrongKhoDanhSach2.getColumnModel().getColumn(i);
            col.setPreferredWidth(COT_CAC_DO_RONG[i]);
            col.setWidth(COT_CAC_DO_RONG[i]);
        }

        tblTuTrucVatTuTrongKhoDanhSach2.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblTuTrucVatTuTrongKhoDanhSach, Object value, boolean selected,
                                                           boolean focus, int row, int column) {
                super.getTableCellRendererComponent(tblTuTrucVatTuTrongKhoDanhSach, value, selected, false, row, column);
                setFont(UngDungPhongChu.THAN);
                setBorder(new EmptyBorder(0, 5, 0, 5));
                if (column == 2 || column == 3 || column == 7 || column == 8) {
                    setHorizontalAlignment(CENTER);
                } else if (column == 4 || column == 5 || column == 6 || column == 9) {
                    setHorizontalAlignment(RIGHT);
                } else {
                    setHorizontalAlignment(LEFT);
                }

                if (selected) {
                    setBackground(DA_CHON);
                    setForeground(Color.WHITE);
                } else {
                    Lo phanTu = row >= 0 && row < daHienThi.size() ? daHienThi.get(row) : null;
                    boolean canhBaoHetTon = chkTuTrucVatTuTrongKhoHienThiCanhBaoTon.isSelected() && phanTu != null
                            && phanTu.soLuong() != null && phanTu.soLuong().signum() <= 0;
                    if (canhBaoHetTon) {
                        setBackground(new Color(255, 232, 232));
                        setForeground(new Color(175, 0, 0));
                    } else if (phanTu != null && phanTu.hanSuDung() != null && phanTu.hanSuDung().isBefore(LocalDate.now())) {
                        setBackground(new Color(255, 240, 240));
                        setForeground(new Color(165, 0, 0));
                    } else {
                        setBackground(Color.WHITE);
                        setForeground(Color.BLACK);
                    }
                }
                return this;
            }
        });
        return tblTuTrucVatTuTrongKhoDanhSach2;
    }

    // Dựng dòng ngữ cảnh menu
    private JPopupMenu buildRowContextMenu() {
        JPopupMenu pumTuTrucVatTuTrongKhoTrinhDon2 = new JPopupMenu();
        pumTuTrucVatTuTrongKhoTrinhDon2.setLayout(new BoxLayout(pumTuTrucVatTuTrongKhoTrinhDon2, BoxLayout.Y_AXIS));
        pumTuTrucVatTuTrongKhoTrinhDon2.setBackground(Color.WHITE);
        pumTuTrucVatTuTrongKhoTrinhDon2.setBorder(new LineBorder(new Color(160, 160, 155)));

        addMenuGroup(pumTuTrucVatTuTrongKhoTrinhDon2, "Vật tư");
        addMenuItem(pumTuTrucVatTuTrongKhoTrinhDon2, "Lịch Sử Nhập Xuất", null, false, () -> xuLyTuTrucVatTuTrongKhoTacVuDong("Lịch Sử Nhập Xuất"));
        addMenuItem(pumTuTrucVatTuTrongKhoTrinhDon2, "Lịch Sử Thay Đổi Đầu Kỳ, Tồn Kho, Duyệt Xuất", null, false,
                () -> xuLyTuTrucVatTuTrongKhoTacVuDong("Lịch Sử Thay Đổi Đầu Kỳ, Tồn Kho, Duyệt Xuất"));
        addMenuItem(pumTuTrucVatTuTrongKhoTrinhDon2, "Danh Sách Phiếu Chờ Xuất", null, false,
                () -> xuLyTuTrucVatTuTrongKhoTacVuDong("Danh Sách Phiếu Chờ Xuất"));
        addMenuItem(pumTuTrucVatTuTrongKhoTrinhDon2, "Thẻ Kho", printerIcon(), true,
                () -> xuLyTuTrucVatTuTrongKhoTacVuDong("Thẻ Kho"));

        addMenuGroup(pumTuTrucVatTuTrongKhoTrinhDon2, "Sửa");
        Icon chinhSuaBieuTuong = editDocIcon();
        addMenuItem(pumTuTrucVatTuTrongKhoTrinhDon2, "Sửa Cơ Số Tủ Trực", chinhSuaBieuTuong, false, () -> xuLyTuTrucVatTuTrongKhoTacVuDong("Sửa Cơ Số Tủ Trực"));
        addMenuItem(pumTuTrucVatTuTrongKhoTrinhDon2, "Sửa Số Lượng Đóng Băng", chinhSuaBieuTuong, false, () -> xuLyTuTrucVatTuTrongKhoTacVuDong("Sửa Số Lượng Đóng Băng"));
        addMenuItem(pumTuTrucVatTuTrongKhoTrinhDon2, "Sửa Số Lượng Sử Dụng", chinhSuaBieuTuong, false, () -> xuLyTuTrucVatTuTrongKhoTacVuDong("Sửa Số Lượng Sử Dụng"));

        addMenuGroup(pumTuTrucVatTuTrongKhoTrinhDon2, "Khóa Vật Tư");
        addMenuItem(pumTuTrucVatTuTrongKhoTrinhDon2, "Bỏ Khóa Vật Tư", null, false, () -> xuLyTuTrucVatTuTrongKhoTacVuDong("Bỏ Khóa Vật Tư"));
        addMenuItem(pumTuTrucVatTuTrongKhoTrinhDon2, "Khóa Vật Tư", null, false, () -> xuLyTuTrucVatTuTrongKhoTacVuDong("Khóa Vật Tư"));

        return pumTuTrucVatTuTrongKhoTrinhDon2;
    }

    // Thêm menu nhóm
    private void addMenuGroup(JPopupMenu pumTuTrucVatTuTrongKhoTrinhDon, String title) {
        JLabel lblTuTrucVatTuTrongKhoTieuDe2 = new JLabel(title) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setPaint(new GradientPaint(0, 0, new Color(244, 244, 241),
                        0, getHeight(), new Color(218, 218, 216)));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        lblTuTrucVatTuTrongKhoTieuDe2.setFont(UngDungPhongChu.TU_TRUC_TRINH_DON_NHOM);
        lblTuTrucVatTuTrongKhoTieuDe2.setForeground(Color.BLACK);
        lblTuTrucVatTuTrongKhoTieuDe2.setBorder(new EmptyBorder(0, 10, 0, 8));
        sizeMenuRow(lblTuTrucVatTuTrongKhoTieuDe2, 21);
        pumTuTrucVatTuTrongKhoTrinhDon.add(lblTuTrucVatTuTrongKhoTieuDe2);
    }

    // Thêm menu mục
    private void addMenuItem(JPopupMenu pumTuTrucVatTuTrongKhoTrinhDon3, String text, Icon icon, boolean separatorAbove, Runnable action) {
        JMenuItem mniTuTrucVatTuTrongKhoPhanTu = new JMenuItem(text) {
            @Override protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                graphics.setColor(LE_BEN);
                graphics.drawLine(24, 0, 24, getHeight() - 1);
                if (separatorAbove) graphics.drawLine(32, 0, getWidth() - 3, 0);
            }
        };
        mniTuTrucVatTuTrongKhoPhanTu.setUI(new BasicMenuItemUI() {
            @Override protected void installDefaults() {
                super.installDefaults();
                selectionBackground = new Color(255, 232, 166);
                selectionForeground = Color.BLACK;
            }
        });
        mniTuTrucVatTuTrongKhoPhanTu.setFont(UngDungPhongChu.TRINH_DON_TU_TRUC);
        mniTuTrucVatTuTrongKhoPhanTu.setForeground(Color.BLACK);
        mniTuTrucVatTuTrongKhoPhanTu.setBackground(Color.WHITE);
        mniTuTrucVatTuTrongKhoPhanTu.setOpaque(true);
        if (icon != null) {
            mniTuTrucVatTuTrongKhoPhanTu.setIcon(icon);
            mniTuTrucVatTuTrongKhoPhanTu.setIconTextGap(10);
            mniTuTrucVatTuTrongKhoPhanTu.setBorder(new EmptyBorder(0, 5, 0, 12));
        } else {
            mniTuTrucVatTuTrongKhoPhanTu.setIconTextGap(0);
            mniTuTrucVatTuTrongKhoPhanTu.setBorder(new EmptyBorder(0, 32, 0, 12));
        }
        mniTuTrucVatTuTrongKhoPhanTu.addActionListener(e -> action.run());
        sizeMenuRow(mniTuTrucVatTuTrongKhoPhanTu, 22);
        pumTuTrucVatTuTrongKhoTrinhDon3.add(mniTuTrucVatTuTrongKhoPhanTu);
    }

    // Tính kích thước menu dòng
    private static void sizeMenuRow(JComponent cmpTuTrucVatTuTrongKhoThanhPhan, int height) {
        cmpTuTrucVatTuTrongKhoThanhPhan.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmpTuTrucVatTuTrongKhoThanhPhan.setPreferredSize(new Dimension(296, height));
        cmpTuTrucVatTuTrongKhoThanhPhan.setMinimumSize(new Dimension(296, height));
        cmpTuTrucVatTuTrongKhoThanhPhan.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
    }

    // Kết nối bảng interactions
    private void wireTableInteractions() {
        tblTuTrucVatTuTrongKho.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { maybeShowContextMenu(e); }
            @Override public void mouseReleased(MouseEvent e) { maybeShowContextMenu(e); }

            // Thực hiện nếu đủ điều kiện hiện ngữ cảnh menu
            private void maybeShowContextMenu(MouseEvent e) {
                if (!e.isPopupTrigger() && !SwingUtilities.isRightMouseButton(e)) return;
                int dong = tblTuTrucVatTuTrongKho.rowAtPoint(e.getPoint());
                if (dong < 0 || dong >= daHienThi.size()) return;
                tblTuTrucVatTuTrongKho.setRowSelectionInterval(dong, dong);
                pumTuTrucVatTuTrongKhoDongNguCanh.show(tblTuTrucVatTuTrongKho, e.getX(), e.getY());
            }
        });
    }

    // Xử lý sự kiện dòng thao tác
    private void xuLyTuTrucVatTuTrongKhoTacVuDong(String actionName) {
        int dong = tblTuTrucVatTuTrongKho.getSelectedRow();
        if (dong < 0 || dong >= daHienThi.size()) return;
        Lo phanTu = daHienThi.get(dong);
        lblTuTrucVatTuTrongKhoTrangThaiVien2.setText("Đã chọn [" + actionName + "] cho vật tư: " + phanTu.ma() + " — " + phanTu.ten());
        if ("Lịch Sử Nhập Xuất".equals(actionName)) {
            List<Kho> danhSachKho = new ArrayList<>();
            for (int i = 0; i < cmpTuTrucVatTuTrongKhoKho.getItemCount(); i++) danhSachKho.add(cmpTuTrucVatTuTrongKhoKho.getItemAt(i));
            var lichSu = new TuTrucLichSuNhapXuatHopThoai(this, duLieuThanhVien, phanTu, danhSachKho, (Kho) cmpTuTrucVatTuTrongKhoKho.getSelectedItem());
            lichSu.setVisible(true);
            return;
        }
        JOptionPane.showMessageDialog(this,
                "Thao tác: " + actionName + "\nVật tư: " + phanTu.ma() + " - " + phanTu.ten()
                        + "\nSố lô: " + (phanTu.lo() == null ? "-" : phanTu.lo())
                        + " | Tồn kho: " + formatQty(phanTu.soLuong()) + " " + (phanTu.donVi() == null ? "" : phanTu.donVi()),
                actionName,
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void loadLaiTuTrucVatTuDanhSachKho() {
        Kho daChon = (Kho) cmpTuTrucVatTuTrongKhoKho.getSelectedItem();
        loadTuTrucVatTuDanhSachKho(daChon == null ? 0 : daChon.id());
    }

    private void loadTuTrucVatTuDanhSachKho(int preferredWarehouseId) {
        var nguCanh = KhamBenhPhienNguCanh.current();
        int theHe = ++khoTheHe;
        ++tonKhoTheHe;
        thoTonKho = List.of();
        locTuTrucVatTuTrongKhoTheoBoLoc();
        cmpTuTrucVatTuTrongKhoKho.setEnabled(false);
        if (nguCanh == null || !TuTrucVatTuManHinh.current(phienThanhVien)) {
            lblTuTrucVatTuTrongKhoTrangThaiVien2.setText("Vui lòng đăng nhập lại.");
            return;
        }
        lblTuTrucVatTuTrongKhoTrangThaiVien2.setText("Đang tải danh sách kho…");
        TuTrucVatTuManHinh.async(() -> new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachKhoTraCuuTon(nguCanh), items -> {
            if (theHe != khoTheHe || !TuTrucVatTuManHinh.current(phienThanhVien)) return;
            dangDoiCacKho = true;
            cmpTuTrucVatTuTrongKhoKho.setModel(new DefaultComboBoxModel<>(items.toArray(Kho[]::new)));
            items.stream().filter(k -> k.id() == preferredWarehouseId).findFirst()
                    .ifPresent(cmpTuTrucVatTuTrongKhoKho::setSelectedItem);
            dangDoiCacKho = false;
            cmpTuTrucVatTuTrongKhoKho.setEnabled(!items.isEmpty());
            loadTuTrucVatTuTrongKho();
        }, err -> {
            if (theHe == khoTheHe && TuTrucVatTuManHinh.current(phienThanhVien)) {
                cmpTuTrucVatTuTrongKhoKho.setModel(new DefaultComboBoxModel<>());
                lblTuTrucVatTuTrongKhoTrangThaiVien2.setText("Không tải được danh sách kho.");
            }
        });
    }

    // Tải tồn kho
    private void loadTuTrucVatTuTrongKho() {
        var nguCanh = KhamBenhPhienNguCanh.current();
        Kho daChon = (Kho) cmpTuTrucVatTuTrongKhoKho.getSelectedItem();
        int theHe = ++tonKhoTheHe;
        thoTonKho = List.of();
        locTuTrucVatTuTrongKhoTheoBoLoc();
        if (nguCanh == null || !TuTrucVatTuManHinh.current(phienThanhVien)) {
            lblTuTrucVatTuTrongKhoTrangThaiVien2.setText("Vui lòng đăng nhập lại.");
            return;
        }
        if (daChon == null) {
            lblTuTrucVatTuTrongKhoTrangThaiVien2.setText("Không có kho đang hoạt động trong phạm vi tra cứu.");
            return;
        }
        lblTuTrucVatTuTrongKhoTrangThaiVien2.setText("Đang tải tồn kho…");
        TuTrucVatTuManHinh.async(() -> new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachLoTonDeTraCuu(nguCanh, daChon.id()), stock -> {
            if (theHe != tonKhoTheHe || !TuTrucVatTuManHinh.current(phienThanhVien)) return;
            thoTonKho = List.copyOf(stock);
            locTuTrucVatTuTrongKhoTheoBoLoc();
            lblTuTrucVatTuTrongKhoTrangThaiVien2.setText(thoTonKho.isEmpty() ? "Kho chưa có lô hàng." : "Tồn kho — " + daChon.ten());
        }, err -> {
            if (theHe == tonKhoTheHe && TuTrucVatTuManHinh.current(phienThanhVien)) {
                lblTuTrucVatTuTrongKhoTrangThaiVien2.setText("Không tải được tồn kho.");
            }
        });
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void locTuTrucVatTuTrongKhoTheoBoLoc() {
        String q = TuTrucVatTuManHinh.normalize(txtTuTrucVatTuTrongKhoTimKiem.getText());
        boolean gomCaDaHet = chkTuTrucVatTuTrongKhoHienThiLoDaHet.isSelected() || chkTuTrucVatTuTrongKhoHienThiCanhBaoTon.isSelected();
        List<Lo> filtered = thoTonKho.stream()
                .filter(lo -> gomCaDaHet || safeQty(lo.soLuong()).signum() > 0)
                .filter(lo -> q.isEmpty() || TuTrucVatTuManHinh.normalize(
                        lo.ma() + " " + lo.ten() + " " + lo.donVi() + " " + lo.lo()
                                + " " + Objects.toString(lo.soDangKy(), "")).contains(q))
                .toList();

        if (chkTuTrucVatTuTrongKhoHienThiTongHop.isSelected()) {
            filtered = aggregate(filtered, false);
        } else if (chkTuTrucVatTuTrongKhoHienThiTongHopKhi.isSelected()) {
            filtered = aggregate(filtered, true);
        }

        updateTreeCounts(filtered);
        var luaChon = (DefaultMutableTreeNode) treTuTrucVatTuTrongKhoDanhMuc2.getLastSelectedPathComponent();
        daHienThi = luaChon != null && luaChon.getUserObject() instanceof CategoryCount danhMuc
                ? filtered.stream().filter(lo -> lo.phanLoaiTonKho() == danhMuc.group()).toList()
                : filtered;
        moHinhThanhVien.setRowCount(0);
        for (Lo lo : daHienThi) {
            moHinhThanhVien.addRow(new Object[]{
                    lo.ma(),
                    lo.ten(),
                    lo.donVi(),
                    lo.lo() == null ? "" : lo.lo(),
                    formatQty(lo.soLuong()),
                    "",
                    "",
                    lo.hanSuDung() == null ? "" : NGAY_DINH_DANG.format(lo.hanSuDung()),
                    Objects.toString(lo.soDangKy(), ""),
                    ""
            });
        }
    }

    private record LotGroup(int itemId, String code, String batch, LocalDate expiry,
                            BigDecimal unitCost, String registrationNo) {}

    static List<Lo> aggregate(List<Lo> source, boolean byBatch) {
        Map<LotGroup, Lo> daNhom = new LinkedHashMap<>();
        for (Lo lo : source) {
            BigDecimal chiPhi = lo.donGiaVon() == null ? null : lo.donGiaVon().stripTrailingZeros();
            LotGroup khoa = byBatch
                    ? new LotGroup(lo.idMatHang(), lo.ma(), lo.lo(), lo.hanSuDung(), chiPhi, lo.soDangKy())
                    : new LotGroup(lo.idMatHang(), lo.ma(), null, null, null, null);
            Lo dong = byBatch ? lo : new Lo(lo.id(), lo.idMatHang(), lo.ma(), lo.ten(), lo.donVi(),
                    null, null, lo.soLuong(), lo.loaiMatHang(), null, lo.soDangKy());
            daNhom.merge(khoa, dong, (a, b) -> new Lo(a.id(), a.idMatHang(), a.ma(), a.ten(), a.donVi(),
                    a.lo(), a.hanSuDung(), safeQty(a.soLuong()).add(safeQty(b.soLuong())),
                    a.loaiMatHang(), a.donGiaVon(), a.soDangKy()));
        }
        return List.copyOf(daNhom.values());
    }

    private record CategoryCount(NhomTonKho group, int count) {
        @Override public String toString() {
            String nhan = switch (group) {
                case VAT_TU -> "Vật tư";
                case THUOC -> "Thuốc";
                case HOA_CHAT -> "Hóa chất";
            };
            return nhan + " (" + count + ")";
        }
    }

    private void updateTreeCounts(List<Lo> stock) {
        btnTuTrucVatTuTrongKhoTatCa0.setText("Tất cả (" + stock.size() + ")");
        Map<NhomTonKho, Integer> cacSoLuong = new EnumMap<>(NhomTonKho.class);
        for (Lo lo : stock) {
            NhomTonKho nhom = lo.phanLoaiTonKho();
            if (nhom != null) cacSoLuong.merge(nhom, 1, Integer::sum);
        }
        var moHinhCay = (DefaultTreeModel) treTuTrucVatTuTrongKhoDanhMuc2.getModel();
        danhMucCacNutCay.forEach((group, node) -> {
            node.setUserObject(new CategoryCount(group, cacSoLuong.getOrDefault(group, 0)));
            moHinhCay.nodeChanged(node);
        });
    }

    // Xuất file CSV
    private void issueTuTrucVatTuTrongKhoCsv() {
        JFileChooser fchTuTrucVatTuTrongKhoBoChon = new JFileChooser();
        fchTuTrucVatTuTrongKhoBoChon.setSelectedFile(new File("danh-sach-vat-tu-trong-kho.csv"));
        if (fchTuTrucVatTuTrongKhoBoChon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File tep = fchTuTrucVatTuTrongKhoBoChon.getSelectedFile();
        try (var boGhi = new OutputStreamWriter(new FileOutputStream(tep), StandardCharsets.UTF_8)) {
            boGhi.write('\ufeff');
            for (int r = -1; r < moHinhThanhVien.getRowCount(); r++) {
                for (int c = 0; c < moHinhThanhVien.getColumnCount(); c++) {
                    if (c > 0) boGhi.write(',');
                    String o = String.valueOf(r < 0 ? moHinhThanhVien.getColumnName(c) : moHinhThanhVien.getValueAt(r, c));
                    if (o.matches("^[=+@\\-].*")) o = "'" + o;
                    boGhi.write('"' + o.replace("\"", "\"\"") + '"');
                }
                boGhi.write("\r\n");
            }
            lblTuTrucVatTuTrongKhoTrangThaiVien2.setText("Đã xuất " + moHinhThanhVien.getRowCount() + " dòng vật tư.");
        } catch (IOException ex) {
            lblTuTrucVatTuTrongKhoTrangThaiVien2.setText("Không ghi được tệp CSV.");
        }
    }

    // Lấy giá trị an toàn số lượng
    private static BigDecimal safeQty(BigDecimal q) {
        return q == null ? BigDecimal.ZERO : q;
    }

    // Định dạng số lượng
    private static String formatQty(BigDecimal q) {
        return DINH_DANG_SO_LUONG.format(safeQty(q));
    }

    // Tạo số lượng format
    private static DecimalFormat createQtyFormat() {
        DecimalFormatSymbols sym = new DecimalFormatSymbols(Locale.forLanguageTag("vi-VN"));
        DecimalFormat df = new DecimalFormat("#,##0.####", sym);
        df.setGroupingUsed(true);
        return df;
    }

    // Làm mới biểu tượng
    private static Icon refreshIcon(int size) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.translate(x, y);
                g.setColor(new Color(0, 114, 198));
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int m = 3;
                int d = size - m * 2;
                g.drawArc(m, m, d, d, 30, 290);
                int ax = size - m - 2;
                int ay = m + 3;
                g.fillPolygon(new int[]{ax - 4, ax + 2, ax + 1}, new int[]{ay, ay - 3, ay + 4}, 3);
                g.dispose();
            }
        };
    }

    // Xử lý bộ in biểu tượng
    private static Icon printerIcon() {
        return new Icon() {
            @Override public int getIconWidth() { return 14; }
            @Override public int getIconHeight() { return 14; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.translate(x, y);
                g.setColor(new Color(90, 95, 105));
                g.drawRect(3, 1, 7, 4);
                g.setColor(new Color(70, 100, 140));
                g.fillRect(1, 5, 12, 5);
                g.setColor(Color.WHITE);
                g.fillRect(3, 8, 8, 5);
                g.setColor(new Color(90, 95, 105));
                g.drawRect(3, 8, 8, 5);
                g.dispose();
            }
        };
    }

    // Sửa doc biểu tượng
    private static Icon editDocIcon() {
        return new Icon() {
            @Override public int getIconWidth() { return 14; }
            @Override public int getIconHeight() { return 14; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.translate(x, y);
                g.setColor(Color.WHITE);
                g.fillRect(2, 1, 9, 12);
                g.setColor(new Color(60, 115, 185));
                g.drawRect(2, 1, 9, 12);
                g.drawLine(4, 5, 9, 5);
                g.drawLine(4, 8, 9, 8);
                g.dispose();
            }
        };
    }
}
