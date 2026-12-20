package vn.clinicmanagement.desktop.modules.system.dialogs;

import vn.clinicmanagement.application.inventory.handler.DanhSachNhaThuocHandler;
import vn.clinicmanagement.desktop.modules.system.HeThongTieuDe;

import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.Thuoc;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.pharmacy.NhaThuocCompositionRoot;
import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocBieuTuong;
import vn.clinicmanagement.desktop.modules.pharmacy.thuoc.ThongTinThuocBieuMau;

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
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;
import java.util.List;

/**
 * Màn hình toàn màn hình "Danh Sách Thuốc" mở từ Hệ Thống -> Quản Lý Hệ Thống -> Danh Sách Thuốc.
 */
public final class HeThongDanhSachThuocHopThoai extends JDialog {
    private static final Color LUOI = new Color(207, 210, 215);
    private static final Color DA_CHON = new Color(0, 145, 255);
    private static final String[] CAC_COT = {
            "Mã Thuốc", "Mã Tương Đương", "Tên Thuốc", "Hoạt Chất", "Hàm Lượng", "Nồng Độ", "Thể tích"
    };
    private static final int[] COT_CAC_DO_RONG = {120, 110, 260, 180, 120, 100, 100};

    private static final List<String> MAC_DINH_CAC_LOAI = List.of(
            "Thuốc viên", "Dịch truyền", "Thuốc đông y", "Thuốc gây nghiện",
            "Thuốc hướng tâm thần", "Nhóm corticoid", "Thuốc gây tê, mê",
            "Thuốc ung thư và điều hoà miễn dịch", "Vật tư nhà thuốc", "Thuốc khác",
            "Thuốc phóng xạ", "Thuốc kháng sinh dấu sao", "Thuốc khắc dấu sao",
            "Thuốc kháng sinh", "DƯỢC DƯỢC DỤNG"
    );

    private final INhaThuocDanhSachRepository docThanhVien;
    private final NhaThuocCompositionRoot.Services nhaThuocCacDichVu;

    final JCheckBox chkHeThongDanhSachThuocAnhXaDanhMucPhe = new JCheckBox("Ánh Xạ Danh Mục Phê Duyệt");
    final JCheckBox chkHeThongDanhSachThuocHienThiTongHop = new JCheckBox("Hiển thị tổng hợp", true);
    final JButton btnHeThongDanhSachThuocTatCaThuoc0 = new JButton("Tất Cả Thuốc (0)");
    final JTree treHeThongDanhSachThuoc = new JTree(new DefaultMutableTreeNode("root"));
    final JTextField txtHeThongDanhSachThuocTimKiem = new JTextField() {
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
    final JTable tblHeThongDanhSachThuoc;

    private List<Thuoc> tatCaCacThuocThanhVien = List.of();
    private List<Thuoc> daHienThi = List.of();
    private String daChonNhomBoLoc = "";
    private Boolean daChonBhytBoLoc = null;
    private boolean dangDoiCay;
    private int taiTheHe;

    public HeThongDanhSachThuocHopThoai(Window owner) {
        super(owner, HeThongTieuDe.THUOC, ModalityType.APPLICATION_MODAL);
        this.nhaThuocCacDichVu = NhaThuocCompositionRoot.createProduction();
        this.docThanhVien = new vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.NhaThuocDanhSachRepository(
                new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider(
                        new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy()));

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);

        add(buildToolbar(), BorderLayout.NORTH);

        JPanel pnlHeThongDanhSachThuocTrai = buildLeftPanel();
        JPanel pnlHeThongDanhSachThuocPhai = new JPanel(new BorderLayout());
        pnlHeThongDanhSachThuocPhai.setBackground(Color.WHITE);

        JPanel pnlHeThongDanhSachThuocTimKiem = new JPanel(new BorderLayout());
        pnlHeThongDanhSachThuocTimKiem.setPreferredSize(new Dimension(100, 28));
        txtHeThongDanhSachThuocTimKiem.setFont(UngDungPhongChu.THAN);
        txtHeThongDanhSachThuocTimKiem.setBackground(new Color(255, 255, 193));
        txtHeThongDanhSachThuocTimKiem.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(172, 172, 151)),
                new EmptyBorder(0, 6, 0, 4)));
        JButton btnHeThongDanhSachThuocXoa = new JButton("✕");
        btnHeThongDanhSachThuocXoa.setFont(UngDungPhongChu.THAN_DAM);
        btnHeThongDanhSachThuocXoa.setForeground(new Color(180, 40, 40));
        btnHeThongDanhSachThuocXoa.setPreferredSize(new Dimension(28, 26));
        btnHeThongDanhSachThuocXoa.setFocusPainted(false);
        btnHeThongDanhSachThuocXoa.addActionListener(e -> {
            txtHeThongDanhSachThuocTimKiem.setText("");
            locHeThongDanhSachThuocTheoBoLoc();
        });
        pnlHeThongDanhSachThuocTimKiem.add(txtHeThongDanhSachThuocTimKiem, BorderLayout.CENTER);
        pnlHeThongDanhSachThuocTimKiem.add(btnHeThongDanhSachThuocXoa, BorderLayout.EAST);
        pnlHeThongDanhSachThuocPhai.add(pnlHeThongDanhSachThuocTimKiem, BorderLayout.NORTH);

        tblHeThongDanhSachThuoc = buildTable();
        JScrollPane scrHeThongDanhSachThuocCuon2 = new JScrollPane(tblHeThongDanhSachThuoc,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrHeThongDanhSachThuocCuon2.setColumnHeaderView(tblHeThongDanhSachThuoc.getTableHeader());
        scrHeThongDanhSachThuocCuon2.setBorder(BorderFactory.createLineBorder(LUOI));
        scrHeThongDanhSachThuocCuon2.getViewport().setBackground(Color.WHITE);
        pnlHeThongDanhSachThuocPhai.add(scrHeThongDanhSachThuocCuon2, BorderLayout.CENTER);

        JSplitPane splHeThongDanhSachThuocTach = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, pnlHeThongDanhSachThuocTrai, pnlHeThongDanhSachThuocPhai);
        splHeThongDanhSachThuocTach.setBorder(null);
        splHeThongDanhSachThuocTach.setDividerSize(3);
        splHeThongDanhSachThuocTach.setContinuousLayout(true);
        splHeThongDanhSachThuocTach.setDividerLocation(245);
        add(splHeThongDanhSachThuocTach, BorderLayout.CENTER);

        chkHeThongDanhSachThuocHienThiTongHop.addActionListener(e -> locHeThongDanhSachThuocTheoBoLoc());
        txtHeThongDanhSachThuocTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            // Cập nhật giao diện khi thêm chữ vào ô nhập
            public void insertUpdate(DocumentEvent e) { locHeThongDanhSachThuocTheoBoLoc(); }
            // Cập nhật giao diện khi xóa chữ trong ô nhập
            public void removeUpdate(DocumentEvent e) { locHeThongDanhSachThuocTheoBoLoc(); }
            // Cập nhật giao diện khi nội dung ô nhập thay đổi
            public void changedUpdate(DocumentEvent e) { locHeThongDanhSachThuocTheoBoLoc(); }
        });

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("control F"), "find");
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("meta F"), "find");
        getRootPane().getActionMap().put("find", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            public void actionPerformed(ActionEvent e) {
                txtHeThongDanhSachThuocTimKiem.requestFocusInWindow();
                txtHeThongDanhSachThuocTimKiem.selectAll();
            }
        });
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "closeDialog");
        getRootPane().getActionMap().put("closeDialog", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            public void actionPerformed(ActionEvent e) { dispose(); }
        });

        loadHeThongDanhSachThuoc();
    }

    // Dựng thanh công cụ
    private JPanel buildToolbar() {
        JPanel pnlHeThongDanhSachThuocKhung = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        pnlHeThongDanhSachThuocKhung.setBackground(new Color(248, 248, 248));
        pnlHeThongDanhSachThuocKhung.setBorder(new MatteBorder(0, 0, 1, 0, LUOI));
        pnlHeThongDanhSachThuocKhung.setPreferredSize(new Dimension(100, 56));

        JButton btnHeThongDanhSachThuocThaoTac = new JButton(scaleIcon(NhaThuocBieuTuong.createMenuIcon(), 22));
        btnHeThongDanhSachThuocThaoTac.setPreferredSize(new Dimension(40, 46));
        btnHeThongDanhSachThuocThaoTac.setFocusPainted(false);
        btnHeThongDanhSachThuocThaoTac.setContentAreaFilled(false);
        btnHeThongDanhSachThuocThaoTac.setBorder(new EmptyBorder(2, 4, 2, 4));
        btnHeThongDanhSachThuocThaoTac.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JPopupMenu pumHeThongDanhSachThuocHeThong = new JPopupMenu();
        JMenuItem mniHeThongDanhSachThuocLamMoi = new JMenuItem("Làm mới");
        mniHeThongDanhSachThuocLamMoi.setFont(UngDungPhongChu.THAN);
        mniHeThongDanhSachThuocLamMoi.addActionListener(e -> loadHeThongDanhSachThuoc());
        JMenuItem mniHeThongDanhSachThuocXuatCSV = new JMenuItem("Xuất CSV");
        mniHeThongDanhSachThuocXuatCSV.setFont(UngDungPhongChu.THAN);
        mniHeThongDanhSachThuocXuatCSV.addActionListener(e -> issueHeThongDanhSachThuocCsv());
        JMenuItem mniHeThongDanhSachThuocDong = new JMenuItem("Đóng");
        mniHeThongDanhSachThuocDong.setFont(UngDungPhongChu.THAN);
        mniHeThongDanhSachThuocDong.addActionListener(e -> dispose());
        pumHeThongDanhSachThuocHeThong.add(mniHeThongDanhSachThuocLamMoi);
        pumHeThongDanhSachThuocHeThong.add(mniHeThongDanhSachThuocXuatCSV);
        pumHeThongDanhSachThuocHeThong.addSeparator();
        pumHeThongDanhSachThuocHeThong.add(mniHeThongDanhSachThuocDong);
        btnHeThongDanhSachThuocThaoTac.addActionListener(e -> pumHeThongDanhSachThuocHeThong.show(btnHeThongDanhSachThuocThaoTac, 0, btnHeThongDanhSachThuocThaoTac.getHeight()));

        JButton btnHeThongDanhSachThuocLamMoi = toolBtn("Làm Mới", refreshIcon(22), 62);
        btnHeThongDanhSachThuocLamMoi.addActionListener(e -> loadHeThongDanhSachThuoc());

        JButton btnHeThongDanhSachThuocThem = toolBtn("Thêm", scaleIcon(NhaThuocBieuTuong.createPlusIcon(), 22), 54);
        btnHeThongDanhSachThuocThem.addActionListener(e -> addHeThongDanhSachThuocMoi());

        chkHeThongDanhSachThuocAnhXaDanhMucPhe.setFont(UngDungPhongChu.THAN);
        chkHeThongDanhSachThuocAnhXaDanhMucPhe.setOpaque(false);
        chkHeThongDanhSachThuocAnhXaDanhMucPhe.setFocusPainted(false);
        chkHeThongDanhSachThuocAnhXaDanhMucPhe.setEnabled(false);chkHeThongDanhSachThuocAnhXaDanhMucPhe.setToolTipText("Chưa có danh mục phê duyệt để đối chiếu.");
        chkHeThongDanhSachThuocHienThiTongHop.setFont(UngDungPhongChu.THAN);
        chkHeThongDanhSachThuocHienThiTongHop.setOpaque(false);
        chkHeThongDanhSachThuocHienThiTongHop.setFocusPainted(false);
        chkHeThongDanhSachThuocHienThiTongHop.addActionListener(e->{updateTree(chkHeThongDanhSachThuocHienThiTongHop.isSelected()?deduplicateByCode(tatCaCacThuocThanhVien):tatCaCacThuocThanhVien);locHeThongDanhSachThuocTheoBoLoc();});

        pnlHeThongDanhSachThuocKhung.add(btnHeThongDanhSachThuocThaoTac);
        pnlHeThongDanhSachThuocKhung.add(btnHeThongDanhSachThuocLamMoi);
        pnlHeThongDanhSachThuocKhung.add(btnHeThongDanhSachThuocThem);
        pnlHeThongDanhSachThuocKhung.add(Box.createHorizontalStrut(8));
        pnlHeThongDanhSachThuocKhung.add(chkHeThongDanhSachThuocAnhXaDanhMucPhe);
        pnlHeThongDanhSachThuocKhung.add(Box.createHorizontalStrut(8));
        pnlHeThongDanhSachThuocKhung.add(chkHeThongDanhSachThuocHienThiTongHop);

        return pnlHeThongDanhSachThuocKhung;
    }

    // Dựng bên trái khung
    private JPanel buildLeftPanel() {
        JPanel pnlHeThongDanhSachThuocTrai2 = new JPanel(new BorderLayout());
        pnlHeThongDanhSachThuocTrai2.setBackground(Color.WHITE);
        pnlHeThongDanhSachThuocTrai2.setMinimumSize(new Dimension(190, 0));

        btnHeThongDanhSachThuocTatCaThuoc0.setFont(UngDungPhongChu.THAN_DAM);
        btnHeThongDanhSachThuocTatCaThuoc0.setHorizontalAlignment(SwingConstants.LEFT);
        btnHeThongDanhSachThuocTatCaThuoc0.setBorder(new EmptyBorder(3, 8, 3, 4));
        btnHeThongDanhSachThuocTatCaThuoc0.setPreferredSize(new Dimension(245, 25));
        btnHeThongDanhSachThuocTatCaThuoc0.setBackground(DA_CHON);
        btnHeThongDanhSachThuocTatCaThuoc0.setForeground(Color.WHITE);
        btnHeThongDanhSachThuocTatCaThuoc0.setOpaque(true);
        btnHeThongDanhSachThuocTatCaThuoc0.setFocusPainted(false);
        btnHeThongDanhSachThuocTatCaThuoc0.addActionListener(e -> {
            daChonNhomBoLoc = "";
            daChonBhytBoLoc = null;
            treHeThongDanhSachThuoc.clearSelection();
            btnHeThongDanhSachThuocTatCaThuoc0.setBackground(DA_CHON);
            btnHeThongDanhSachThuocTatCaThuoc0.setForeground(Color.WHITE);
            locHeThongDanhSachThuocTheoBoLoc();
        });
        pnlHeThongDanhSachThuocTrai2.add(btnHeThongDanhSachThuocTatCaThuoc0, BorderLayout.NORTH);

        treHeThongDanhSachThuoc.setRootVisible(false);
        treHeThongDanhSachThuoc.setShowsRootHandles(true);
        treHeThongDanhSachThuoc.setRowHeight(21);
        treHeThongDanhSachThuoc.setFont(UngDungPhongChu.NHO);
        treHeThongDanhSachThuoc.setBackground(Color.WHITE);
        treHeThongDanhSachThuoc.putClientProperty("JTree.lineStyle", "Angled");
        if (treHeThongDanhSachThuoc.getUI() instanceof javax.swing.plaf.basic.BasicTreeUI ui) {
            ui.setExpandedIcon(NhaThuocBieuTuong.createMinusBoxIcon());
            ui.setLeftChildIndent(10);
            ui.setRightChildIndent(16);
        }
        treHeThongDanhSachThuoc.setCellRenderer(new DefaultTreeCellRenderer() {
            // Hiển thị từng mục trên cây danh mục
            @Override
            public Component getTreeCellRendererComponent(JTree treHeThongDanhSachThuocDanhMuc, Object value, boolean selected,
                                                          boolean expanded, boolean leaf, int row, boolean focus) {
                super.getTreeCellRendererComponent(treHeThongDanhSachThuocDanhMuc, value, selected, expanded, leaf, row, false);
                setLeafIcon(null);
                setClosedIcon(null);
                setOpenIcon(null);
                setFont(leaf ? UngDungPhongChu.NHO : UngDungPhongChu.NHO_DAM);
                boolean khongHoTro=value instanceof DefaultMutableTreeNode nutCay&&("Trạng Thái Nhập Nhà Cung Cấp".equals(nutCay.getUserObject())||"Được nhập mới".equals(nutCay.getUserObject()));
                setEnabled(!khongHoTro);
                setTextSelectionColor(Color.WHITE);
                setBackgroundSelectionColor(DA_CHON);
                return this;
            }
        });
        treHeThongDanhSachThuoc.addTreeSelectionListener(e -> {
            if (dangDoiCay) return;
            var nutCay = (DefaultMutableTreeNode) treHeThongDanhSachThuoc.getLastSelectedPathComponent();
            if (nutCay == null) return;
            if (nutCay.getUserObject() instanceof TreeFilter tf) {
                daChonNhomBoLoc = tf.group();
                daChonBhytBoLoc = tf.insured();
                btnHeThongDanhSachThuocTatCaThuoc0.setBackground(Color.WHITE);
                btnHeThongDanhSachThuocTatCaThuoc0.setForeground(Color.BLACK);
                locHeThongDanhSachThuocTheoBoLoc();
            }
        });

        JScrollPane scrHeThongDanhSachThuocCuon = new JScrollPane(treHeThongDanhSachThuoc);
        scrHeThongDanhSachThuocCuon.setBorder(null);
        pnlHeThongDanhSachThuocTrai2.add(scrHeThongDanhSachThuocCuon, BorderLayout.CENTER);
        return pnlHeThongDanhSachThuocTrai2;
    }

    // Dựng bảng
    private JTable buildTable() {
        JTable tblHeThongDanhSachThuocDanhSach2 = new JTable(moHinhThanhVien) {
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
        tblHeThongDanhSachThuocDanhSach2.setRowHeight(23);
        tblHeThongDanhSachThuocDanhSach2.setFont(UngDungPhongChu.THAN);
        tblHeThongDanhSachThuocDanhSach2.setGridColor(LUOI);
        tblHeThongDanhSachThuocDanhSach2.setShowGrid(true);
        tblHeThongDanhSachThuocDanhSach2.setIntercellSpacing(new Dimension(1, 1));
        tblHeThongDanhSachThuocDanhSach2.setFillsViewportHeight(true);
        tblHeThongDanhSachThuocDanhSach2.setBackground(Color.WHITE);
        tblHeThongDanhSachThuocDanhSach2.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblHeThongDanhSachThuocDanhSach2.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        tblHeThongDanhSachThuocDanhSach2.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        tblHeThongDanhSachThuocDanhSach2.getTableHeader().setPreferredSize(new Dimension(100, 26));
        tblHeThongDanhSachThuocDanhSach2.getTableHeader().setReorderingAllowed(false);
        tblHeThongDanhSachThuocDanhSach2.getTableHeader().setBackground(new Color(250, 250, 250));

        for (int i = 0; i < COT_CAC_DO_RONG.length; i++) {
            var col = tblHeThongDanhSachThuocDanhSach2.getColumnModel().getColumn(i);
            col.setPreferredWidth(COT_CAC_DO_RONG[i]);
            col.setWidth(COT_CAC_DO_RONG[i]);
        }

        tblHeThongDanhSachThuocDanhSach2.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblHeThongDanhSachThuocDanhSach, Object value, boolean selected,
                                                           boolean focus, int row, int column) {
                super.getTableCellRendererComponent(tblHeThongDanhSachThuocDanhSach, value, selected, false, row, column);
                setFont(UngDungPhongChu.THAN);
                setBorder(new EmptyBorder(0, 5, 0, 5));
                setHorizontalAlignment(column == 1 || column == 5 || column == 6 ? CENTER : LEFT);
                if (selected) {
                    setBackground(DA_CHON);
                    setForeground(Color.WHITE);
                } else {
                    setBackground(Color.WHITE);
                    setForeground(Color.BLACK);
                }
                return this;
            }
        });
        tblHeThongDanhSachThuocDanhSach2.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) suaHeThongDanhSachThuocDaChon();
            }
        });
        return tblHeThongDanhSachThuocDanhSach2;
    }

    // Tải thuốc
    private void loadHeThongDanhSachThuoc() {
        var nguCanh = KhamBenhPhienNguCanh.current();
        int maCoSo = nguCanh == null ? 1 : nguCanh.idCoSo();
        int theHe = ++taiTheHe;
        new SwingWorker<List<Thuoc>, Void>() {
            @Override protected List<Thuoc> doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new DanhSachNhaThuocHandler(docThanhVien)).getDanhMucThuoc(maCoSo, null);
            }
            @Override protected void done() {
                if (theHe != taiTheHe || !isDisplayable()) return;
                try {
                    List<Thuoc> danhSach = get();
                    tatCaCacThuocThanhVien = danhSach == null ? List.of() : List.copyOf(danhSach);
                    updateTree(chkHeThongDanhSachThuocHienThiTongHop.isSelected()?deduplicateByCode(tatCaCacThuocThanhVien):tatCaCacThuocThanhVien);locHeThongDanhSachThuocTheoBoLoc();
                } catch (Exception ex) {
                    tatCaCacThuocThanhVien = List.of();
                    updateTree(List.of());locHeThongDanhSachThuocTheoBoLoc();
                    JOptionPane.showMessageDialog(HeThongDanhSachThuocHopThoai.this,"Không tải được danh mục thuốc. Vui lòng làm mới để thử lại.",HeThongTieuDe.THUOC,JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void locHeThongDanhSachThuocTheoBoLoc() {
        String q = normalize(txtHeThongDanhSachThuocTimKiem.getText());
        List<Thuoc> nguon = chkHeThongDanhSachThuocHienThiTongHop.isSelected() ? deduplicateByCode(tatCaCacThuocThanhVien) : tatCaCacThuocThanhVien;

        daHienThi = nguon.stream()
                .filter(d -> daChonNhomBoLoc.isEmpty() || daChonNhomBoLoc.equals(d.nhom()))
                .filter(d -> daChonBhytBoLoc == null || Objects.equals(daChonBhytBoLoc, d.duocBaoHiem()))
                .filter(d -> q.isEmpty() || normalize(
                        d.ma() + " " + d.maTuongDuong() + " " + d.ten() + " " + d.hoatChat() + " " + d.hamLuong())
                        .contains(q))
                .toList();

        moHinhThanhVien.setRowCount(0);
        for (Thuoc d : daHienThi) {
            moHinhThanhVien.addRow(new Object[]{
                    Objects.toString(d.ma(), ""),
                    Objects.toString(d.maTuongDuong(), ""),
                    Objects.toString(d.ten(), ""),
                    Objects.toString(d.hoatChat(), ""),
                    Objects.toString(d.hamLuong(), ""),
                    Objects.toString(d.nongDo(), ""),
                    Objects.toString(d.theTich(), "")
            });
        }
    }

    // Xử lý deduplicate theo mã
    private static List<Thuoc> deduplicateByCode(List<Thuoc> list) {
        Map<Integer, Thuoc> byId = new LinkedHashMap<>();
        for (Thuoc d : list) byId.putIfAbsent(d.id(), d);
        return List.copyOf(byId.values());
    }

    private record TreeFilter(String label, String group, Boolean insured, int count) {
        @Override public String toString() { return label + " (" + count + ")"; }
    }

    // Cập nhật cây danh mục
    private void updateTree(List<Thuoc> source) {
        btnHeThongDanhSachThuocTatCaThuoc0.setText("Tất Cả Thuốc (" + source.size() + ")");
        dangDoiCay = true;
        var goc = new DefaultMutableTreeNode("root");

        var nhomLoai = new DefaultMutableTreeNode("Loại Thuốc");
        Set<String> cacNhom = new LinkedHashSet<>(MAC_DINH_CAC_LOAI);
        for (Thuoc d : source) {
            if (d.nhom() != null && !d.nhom().isBlank()) cacNhom.add(d.nhom());
        }
        for (String g : cacNhom) {
            int cnt = (int) source.stream().filter(d -> g.equals(d.nhom())).count();
            nhomLoai.add(new DefaultMutableTreeNode(new TreeFilter(g, g, null, cnt)));
        }

        var nhomBhyt = new DefaultMutableTreeNode("Nhóm BHYT");
        int inBhyt = (int) source.stream().filter(d -> Boolean.TRUE.equals(d.duocBaoHiem())).count();
        int dauRaBhyt = (int) source.stream().filter(d -> !Boolean.TRUE.equals(d.duocBaoHiem())).count();
        nhomBhyt.add(new DefaultMutableTreeNode(new TreeFilter("Thuốc trong danh mục BHYT", "", Boolean.TRUE, inBhyt)));
        nhomBhyt.add(new DefaultMutableTreeNode(new TreeFilter("Thuốc ngoài danh mục", "", Boolean.FALSE, dauRaBhyt)));

        var nhomTrangThai = new DefaultMutableTreeNode("Trạng Thái Nhập Nhà Cung Cấp");
        nhomTrangThai.add(new DefaultMutableTreeNode("Được nhập mới"));

        goc.add(nhomLoai);
        goc.add(nhomBhyt);
        goc.add(nhomTrangThai);
        treHeThongDanhSachThuoc.setModel(new DefaultTreeModel(goc));
        for (int i = 0; i < treHeThongDanhSachThuoc.getRowCount(); i++) treHeThongDanhSachThuoc.expandRow(i);
        dangDoiCay = false;
    }

    // Mở thêm thuốc
    private void addHeThongDanhSachThuocMoi() {
        JDialog dlg = new JDialog(this, "Thêm Thuốc", ModalityType.APPLICATION_MODAL);
        dlg.setContentPane(new ThongTinThuocBieuMau(nhaThuocCacDichVu.saveDrug(), () -> {
            dlg.dispose();
            loadHeThongDanhSachThuoc();
        }));
        dlg.pack();
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    // Mở sửa thuốc
    private void suaHeThongDanhSachThuocDaChon() {
        int dong = tblHeThongDanhSachThuoc.getSelectedRow();
        if (dong < 0 || dong >= daHienThi.size()) return;
        Thuoc daChon = daHienThi.get(dong);
        var nguCanh = KhamBenhPhienNguCanh.current();
        int maCoSo = nguCanh == null ? 1 : nguCanh.idCoSo();
        Map<String, String> vals = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new DanhSachNhaThuocHandler(docThanhVien)).getDuLieuThuocDayDu(daChon.id(), maCoSo);
        JDialog dlg = new JDialog(this, "Thông Tin Thuốc - " + daChon.ma(), ModalityType.APPLICATION_MODAL);
        dlg.setContentPane(new ThongTinThuocBieuMau(nhaThuocCacDichVu.saveDrug(), daChon.id(), vals, () -> {
            dlg.dispose();
            loadHeThongDanhSachThuoc();
        }));
        dlg.pack();
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    // Xuất file CSV
    private void issueHeThongDanhSachThuocCsv() {
        JFileChooser fchHeThongDanhSachThuocBoChon = new JFileChooser();
        fchHeThongDanhSachThuocBoChon.setSelectedFile(new File("danh-sach-thuoc.csv"));
        if (fchHeThongDanhSachThuocBoChon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File tep = fchHeThongDanhSachThuocBoChon.getSelectedFile();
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
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Không ghi được tệp CSV.", "Xuất CSV", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Chuẩn hóa
    private static String normalize(String s) {
        return Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT).trim();
    }

    // Xử lý tool nút
    private static JButton toolBtn(String text, Icon icon, int width) {
        JButton btnHeThongDanhSachThuocThaoTac2 = new JButton(text, icon);
        btnHeThongDanhSachThuocThaoTac2.setFont(UngDungPhongChu.NHO);
        btnHeThongDanhSachThuocThaoTac2.setHorizontalTextPosition(SwingConstants.CENTER);
        btnHeThongDanhSachThuocThaoTac2.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnHeThongDanhSachThuocThaoTac2.setIconTextGap(2);
        btnHeThongDanhSachThuocThaoTac2.setPreferredSize(new Dimension(width, 46));
        btnHeThongDanhSachThuocThaoTac2.setFocusPainted(false);
        btnHeThongDanhSachThuocThaoTac2.setContentAreaFilled(false);
        btnHeThongDanhSachThuocThaoTac2.setBorder(new EmptyBorder(2, 4, 2, 4));
        btnHeThongDanhSachThuocThaoTac2.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btnHeThongDanhSachThuocThaoTac2;
    }

    // Xử lý scale biểu tượng
    private static Icon scaleIcon(Icon icon, int size) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D banSao = (Graphics2D) g.create();
                banSao.translate(x, y);
                banSao.scale((double) size / icon.getIconWidth(), (double) size / icon.getIconHeight());
                icon.paintIcon(c, banSao, 0, 0);
                banSao.dispose();
            }
        };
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

}
