package vn.clinicmanagement.desktop.modules.system.dialogs;

import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.desktop.modules.system.HeThongTieuDe;

import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhMucVatTuRepository.VatTuRow;

import vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.NhaThuocDanhMucVatTuRepository;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocBieuTuong;
import vn.clinicmanagement.desktop.modules.pharmacy.thuoc.ThongTinThuocBieuMau;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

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
 * Màn hình toàn màn hình "Danh Sách Vật Tư" mở từ Hệ Thống -> Quản Lý Hệ Thống -> Danh Sách Vật Tư.
 * Bố cục đồng bộ với Danh Sách Thuốc và đọc dữ liệu thật từ bảng Item (loaiItem IN ('VAT_TU', 'HOA_CHAT')).
 */
public final class HeThongDanhSachVatTuHopThoai extends JDialog {
    private static final Color LUOI = new Color(207, 210, 215);
    private static final Color DA_CHON = new Color(0, 145, 255);
    private static final String[] CAC_COT = {
            "Mã Vật Tư", "Mã Tương Đương", "Tên Vật Tư", "Đơn Vị", "Quy Cách", "Hãng SX", "Nước SX"
    };
    private static final int[] COT_CAC_DO_RONG = {120, 110, 270, 90, 140, 140, 110};

    private static final List<String> MAC_DINH_CAC_LOAI = List.of(
            "Vật tư y tế", "Vật tư tiêu hao", "Vật tư hóa chất", "Vật tư nhà thuốc", "Vật tư khác"
    );

    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.VatTuHoaChatCauHinhRepository cauHinhThanhVien2;

    final JCheckBox chkHeThongDanhSachVatTuAnhXaDanhMucPhe = new JCheckBox("Ánh Xạ Danh Mục Phê Duyệt");
    final JCheckBox chkHeThongDanhSachVatTuHienThiTongHop = new JCheckBox("Hiển thị tổng hợp", true);
    final JButton btnHeThongDanhSachVatTuTatCaVatTu0 = new JButton("Tất Cả Vật Tư (0)");
    final JTree treHeThongDanhSachVatTuNgay = new JTree(new DefaultMutableTreeNode("root"));
    final JTextField txtHeThongDanhSachVatTuTimKiem = new JTextField() {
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
    final JTable tblHeThongDanhSachVatTuNgay;

    private List<VatTuRow> tatCaVatTu = List.of();
    private List<VatTuRow> daHienThi = List.of();
    private String daChonNhomBoLoc = "",loaiPhanTuDangChon="";
    private Boolean daChonBhytBoLoc = null;
    private boolean dangDoiCay;
    private int taiTheHe;

    public HeThongDanhSachVatTuHopThoai(Window owner) {
        super(owner, HeThongTieuDe.VAT_TU, ModalityType.APPLICATION_MODAL);
        var giaoDich = new JdbcGiaoDichQuanLy();
        this.nguonKetNoiThanhVien = new JdbcConnectionProvider(giaoDich);
        this.cauHinhThanhVien2=new vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.VatTuHoaChatCauHinhRepository(nguonKetNoiThanhVien,giaoDich,
                new vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository(nguonKetNoiThanhVien,vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection::getConnection));

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);

        add(buildToolbar(), BorderLayout.NORTH);

        JPanel pnlHeThongDanhSachVatTuTrai2 = buildLeftPanel();
        JPanel pnlHeThongDanhSachVatTuPhai = new JPanel(new BorderLayout());
        pnlHeThongDanhSachVatTuPhai.setBackground(Color.WHITE);

        JPanel pnlHeThongDanhSachVatTuTimKiem = new JPanel(new BorderLayout());
        pnlHeThongDanhSachVatTuTimKiem.setPreferredSize(new Dimension(100, 28));
        txtHeThongDanhSachVatTuTimKiem.setFont(UngDungPhongChu.THAN);
        txtHeThongDanhSachVatTuTimKiem.setBackground(new Color(255, 255, 193));
        txtHeThongDanhSachVatTuTimKiem.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(172, 172, 151)),
                new EmptyBorder(0, 6, 0, 4)));
        JButton btnHeThongDanhSachVatTuXoa = new JButton("✕");
        btnHeThongDanhSachVatTuXoa.setFont(UngDungPhongChu.THAN_DAM);
        btnHeThongDanhSachVatTuXoa.setForeground(new Color(180, 40, 40));
        btnHeThongDanhSachVatTuXoa.setPreferredSize(new Dimension(28, 26));
        btnHeThongDanhSachVatTuXoa.setFocusPainted(false);
        btnHeThongDanhSachVatTuXoa.addActionListener(e -> {
            txtHeThongDanhSachVatTuTimKiem.setText("");
            locHeThongDanhSachVatTuTheoBoLoc();
        });
        pnlHeThongDanhSachVatTuTimKiem.add(txtHeThongDanhSachVatTuTimKiem, BorderLayout.CENTER);
        pnlHeThongDanhSachVatTuTimKiem.add(btnHeThongDanhSachVatTuXoa, BorderLayout.EAST);
        pnlHeThongDanhSachVatTuPhai.add(pnlHeThongDanhSachVatTuTimKiem, BorderLayout.NORTH);

        tblHeThongDanhSachVatTuNgay = buildTable();
        JScrollPane scrHeThongDanhSachVatTuCuon = new JScrollPane(tblHeThongDanhSachVatTuNgay,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrHeThongDanhSachVatTuCuon.setColumnHeaderView(tblHeThongDanhSachVatTuNgay.getTableHeader());
        scrHeThongDanhSachVatTuCuon.setBorder(BorderFactory.createLineBorder(LUOI));
        scrHeThongDanhSachVatTuCuon.getViewport().setBackground(Color.WHITE);
        pnlHeThongDanhSachVatTuPhai.add(scrHeThongDanhSachVatTuCuon, BorderLayout.CENTER);

        JSplitPane splHeThongDanhSachVatTuTach = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, pnlHeThongDanhSachVatTuTrai2, pnlHeThongDanhSachVatTuPhai);
        splHeThongDanhSachVatTuTach.setBorder(null);
        splHeThongDanhSachVatTuTach.setDividerSize(3);
        splHeThongDanhSachVatTuTach.setContinuousLayout(true);
        splHeThongDanhSachVatTuTach.setDividerLocation(245);
        add(splHeThongDanhSachVatTuTach, BorderLayout.CENTER);

        chkHeThongDanhSachVatTuHienThiTongHop.addActionListener(e -> {updateTree(chkHeThongDanhSachVatTuHienThiTongHop.isSelected()?deduplicateById(tatCaVatTu):tatCaVatTu);locHeThongDanhSachVatTuTheoBoLoc();});
        txtHeThongDanhSachVatTuTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            // Cập nhật giao diện khi thêm chữ vào ô nhập
            public void insertUpdate(DocumentEvent e) { locHeThongDanhSachVatTuTheoBoLoc(); }
            // Cập nhật giao diện khi xóa chữ trong ô nhập
            public void removeUpdate(DocumentEvent e) { locHeThongDanhSachVatTuTheoBoLoc(); }
            // Cập nhật giao diện khi nội dung ô nhập thay đổi
            public void changedUpdate(DocumentEvent e) { locHeThongDanhSachVatTuTheoBoLoc(); }
        });

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("control F"), "find");
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("meta F"), "find");
        getRootPane().getActionMap().put("find", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            public void actionPerformed(ActionEvent e) {
                txtHeThongDanhSachVatTuTimKiem.requestFocusInWindow();
                txtHeThongDanhSachVatTuTimKiem.selectAll();
            }
        });
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "closeDialog");
        getRootPane().getActionMap().put("closeDialog", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            public void actionPerformed(ActionEvent e) { dispose(); }
        });

        loadHeThongDanhSachVatTu();
    }

    // Dựng thanh công cụ
    private JPanel buildToolbar() {
        JPanel pnlHeThongDanhSachVatTuKhung = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        pnlHeThongDanhSachVatTuKhung.setBackground(new Color(248, 248, 248));
        pnlHeThongDanhSachVatTuKhung.setBorder(new MatteBorder(0, 0, 1, 0, LUOI));
        pnlHeThongDanhSachVatTuKhung.setPreferredSize(new Dimension(100, 56));

        JButton btnHeThongDanhSachVatTuThaoTac2 = new JButton(scaleIcon(NhaThuocBieuTuong.createMenuIcon(), 22));
        btnHeThongDanhSachVatTuThaoTac2.setPreferredSize(new Dimension(40, 46));
        btnHeThongDanhSachVatTuThaoTac2.setFocusPainted(false);
        btnHeThongDanhSachVatTuThaoTac2.setContentAreaFilled(false);
        btnHeThongDanhSachVatTuThaoTac2.setBorder(new EmptyBorder(2, 4, 2, 4));
        btnHeThongDanhSachVatTuThaoTac2.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JPopupMenu pumHeThongDanhSachVatTuHeThong = new JPopupMenu();
        JMenuItem mniHeThongDanhSachVatTuLamMoi = new JMenuItem("Làm mới");
        mniHeThongDanhSachVatTuLamMoi.setFont(UngDungPhongChu.THAN);
        mniHeThongDanhSachVatTuLamMoi.addActionListener(e -> loadHeThongDanhSachVatTu());
        JMenuItem mniHeThongDanhSachVatTuXuatCSV = new JMenuItem("Xuất CSV");
        mniHeThongDanhSachVatTuXuatCSV.setFont(UngDungPhongChu.THAN);
        mniHeThongDanhSachVatTuXuatCSV.addActionListener(e -> issueHeThongDanhSachVatTuCsv());
        JMenuItem mniHeThongDanhSachVatTuDong = new JMenuItem("Đóng");
        mniHeThongDanhSachVatTuDong.setFont(UngDungPhongChu.THAN);
        mniHeThongDanhSachVatTuDong.addActionListener(e -> dispose());
        pumHeThongDanhSachVatTuHeThong.add(mniHeThongDanhSachVatTuLamMoi);
        pumHeThongDanhSachVatTuHeThong.add(mniHeThongDanhSachVatTuXuatCSV);
        pumHeThongDanhSachVatTuHeThong.addSeparator();
        pumHeThongDanhSachVatTuHeThong.add(mniHeThongDanhSachVatTuDong);
        btnHeThongDanhSachVatTuThaoTac2.addActionListener(e -> pumHeThongDanhSachVatTuHeThong.show(btnHeThongDanhSachVatTuThaoTac2, 0, btnHeThongDanhSachVatTuThaoTac2.getHeight()));

        JButton btnHeThongDanhSachVatTuLamMoi = toolBtn("Làm Mới", refreshIcon(22), 62);
        btnHeThongDanhSachVatTuLamMoi.addActionListener(e -> loadHeThongDanhSachVatTu());

        JButton btnHeThongDanhSachVatTuThem = toolBtn("Thêm", scaleIcon(NhaThuocBieuTuong.createPlusIcon(), 22), 54);
        btnHeThongDanhSachVatTuThem.addActionListener(e -> addHeThongDanhSachVatTuMoi());

        chkHeThongDanhSachVatTuAnhXaDanhMucPhe.setFont(UngDungPhongChu.THAN);
        chkHeThongDanhSachVatTuAnhXaDanhMucPhe.setOpaque(false);
        chkHeThongDanhSachVatTuAnhXaDanhMucPhe.setFocusPainted(false);chkHeThongDanhSachVatTuAnhXaDanhMucPhe.setEnabled(false);chkHeThongDanhSachVatTuAnhXaDanhMucPhe.setToolTipText("Chưa có danh mục phê duyệt để đối chiếu.");
        chkHeThongDanhSachVatTuHienThiTongHop.setFont(UngDungPhongChu.THAN);
        chkHeThongDanhSachVatTuHienThiTongHop.setOpaque(false);
        chkHeThongDanhSachVatTuHienThiTongHop.setFocusPainted(false);

        pnlHeThongDanhSachVatTuKhung.add(btnHeThongDanhSachVatTuThaoTac2);
        pnlHeThongDanhSachVatTuKhung.add(btnHeThongDanhSachVatTuLamMoi);
        pnlHeThongDanhSachVatTuKhung.add(btnHeThongDanhSachVatTuThem);
        pnlHeThongDanhSachVatTuKhung.add(Box.createHorizontalStrut(8));
        pnlHeThongDanhSachVatTuKhung.add(chkHeThongDanhSachVatTuAnhXaDanhMucPhe);
        pnlHeThongDanhSachVatTuKhung.add(Box.createHorizontalStrut(8));
        pnlHeThongDanhSachVatTuKhung.add(chkHeThongDanhSachVatTuHienThiTongHop);

        return pnlHeThongDanhSachVatTuKhung;
    }

    // Dựng bên trái khung
    private JPanel buildLeftPanel() {
        JPanel pnlHeThongDanhSachVatTuTrai = new JPanel(new BorderLayout());
        pnlHeThongDanhSachVatTuTrai.setBackground(Color.WHITE);
        pnlHeThongDanhSachVatTuTrai.setMinimumSize(new Dimension(190, 0));

        btnHeThongDanhSachVatTuTatCaVatTu0.setFont(UngDungPhongChu.THAN_DAM);
        btnHeThongDanhSachVatTuTatCaVatTu0.setHorizontalAlignment(SwingConstants.LEFT);
        btnHeThongDanhSachVatTuTatCaVatTu0.setBorder(new EmptyBorder(3, 8, 3, 4));
        btnHeThongDanhSachVatTuTatCaVatTu0.setPreferredSize(new Dimension(245, 25));
        btnHeThongDanhSachVatTuTatCaVatTu0.setBackground(DA_CHON);
        btnHeThongDanhSachVatTuTatCaVatTu0.setForeground(Color.WHITE);
        btnHeThongDanhSachVatTuTatCaVatTu0.setOpaque(true);
        btnHeThongDanhSachVatTuTatCaVatTu0.setFocusPainted(false);
        btnHeThongDanhSachVatTuTatCaVatTu0.addActionListener(e -> {
            daChonNhomBoLoc = "";loaiPhanTuDangChon="";
            daChonBhytBoLoc = null;
            treHeThongDanhSachVatTuNgay.clearSelection();
            btnHeThongDanhSachVatTuTatCaVatTu0.setBackground(DA_CHON);
            btnHeThongDanhSachVatTuTatCaVatTu0.setForeground(Color.WHITE);
            locHeThongDanhSachVatTuTheoBoLoc();
        });
        pnlHeThongDanhSachVatTuTrai.add(btnHeThongDanhSachVatTuTatCaVatTu0, BorderLayout.NORTH);

        treHeThongDanhSachVatTuNgay.setRootVisible(false);
        treHeThongDanhSachVatTuNgay.setShowsRootHandles(true);
        treHeThongDanhSachVatTuNgay.setRowHeight(21);
        treHeThongDanhSachVatTuNgay.setFont(UngDungPhongChu.NHO);
        treHeThongDanhSachVatTuNgay.setBackground(Color.WHITE);
        treHeThongDanhSachVatTuNgay.putClientProperty("JTree.lineStyle", "Angled");
        if (treHeThongDanhSachVatTuNgay.getUI() instanceof javax.swing.plaf.basic.BasicTreeUI ui) {
            ui.setExpandedIcon(NhaThuocBieuTuong.createMinusBoxIcon());
            ui.setLeftChildIndent(10);
            ui.setRightChildIndent(16);
        }
        treHeThongDanhSachVatTuNgay.setCellRenderer(new DefaultTreeCellRenderer() {
            // Hiển thị từng mục trên cây danh mục
            @Override
            public Component getTreeCellRendererComponent(JTree treHeThongDanhSachVatTuDanhMuc, Object value, boolean selected,
                                                          boolean expanded, boolean leaf, int row, boolean focus) {
                super.getTreeCellRendererComponent(treHeThongDanhSachVatTuDanhMuc, value, selected, expanded, leaf, row, false);
                setLeafIcon(null);
                setClosedIcon(null);
                setOpenIcon(null);
                setFont(leaf ? UngDungPhongChu.NHO : UngDungPhongChu.NHO_DAM);
                boolean khongHoTro=value instanceof DefaultMutableTreeNode nutCay&&("Trạng Thái Nhập Nhà Cung Cấp".equals(nutCay.getUserObject())||"Được nhập mới".equals(nutCay.getUserObject()));setEnabled(!khongHoTro);
                setTextSelectionColor(Color.WHITE);
                setBackgroundSelectionColor(DA_CHON);
                return this;
            }
        });
        treHeThongDanhSachVatTuNgay.addTreeSelectionListener(e -> {
            if (dangDoiCay) return;
            var nutCay = (DefaultMutableTreeNode) treHeThongDanhSachVatTuNgay.getLastSelectedPathComponent();
            if (nutCay == null) return;
            if (nutCay.getUserObject() instanceof TreeFilter tf) {
                daChonNhomBoLoc = tf.group();loaiPhanTuDangChon=tf.itemType();
                daChonBhytBoLoc = tf.insured();
                btnHeThongDanhSachVatTuTatCaVatTu0.setBackground(Color.WHITE);
                btnHeThongDanhSachVatTuTatCaVatTu0.setForeground(Color.BLACK);
                locHeThongDanhSachVatTuTheoBoLoc();
            }
        });

        JScrollPane scrHeThongDanhSachVatTuCuon2 = new JScrollPane(treHeThongDanhSachVatTuNgay);
        scrHeThongDanhSachVatTuCuon2.setBorder(null);
        pnlHeThongDanhSachVatTuTrai.add(scrHeThongDanhSachVatTuCuon2, BorderLayout.CENTER);
        return pnlHeThongDanhSachVatTuTrai;
    }

    // Dựng bảng
    private JTable buildTable() {
        JTable tblHeThongDanhSachVatTuDanhSach = new JTable(moHinhThanhVien) {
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
        tblHeThongDanhSachVatTuDanhSach.setRowHeight(23);
        tblHeThongDanhSachVatTuDanhSach.setFont(UngDungPhongChu.THAN);
        tblHeThongDanhSachVatTuDanhSach.setGridColor(LUOI);
        tblHeThongDanhSachVatTuDanhSach.setShowGrid(true);
        tblHeThongDanhSachVatTuDanhSach.setIntercellSpacing(new Dimension(1, 1));
        tblHeThongDanhSachVatTuDanhSach.setFillsViewportHeight(true);
        tblHeThongDanhSachVatTuDanhSach.setBackground(Color.WHITE);
        tblHeThongDanhSachVatTuDanhSach.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblHeThongDanhSachVatTuDanhSach.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        tblHeThongDanhSachVatTuDanhSach.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        tblHeThongDanhSachVatTuDanhSach.getTableHeader().setPreferredSize(new Dimension(100, 26));
        tblHeThongDanhSachVatTuDanhSach.getTableHeader().setReorderingAllowed(false);
        tblHeThongDanhSachVatTuDanhSach.getTableHeader().setBackground(new Color(250, 250, 250));

        for (int i = 0; i < COT_CAC_DO_RONG.length; i++) {
            var col = tblHeThongDanhSachVatTuDanhSach.getColumnModel().getColumn(i);
            col.setPreferredWidth(COT_CAC_DO_RONG[i]);
            col.setWidth(COT_CAC_DO_RONG[i]);
        }

        tblHeThongDanhSachVatTuDanhSach.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblHeThongDanhSachVatTuDanhSach2, Object value, boolean selected,
                                                           boolean focus, int row, int column) {
                super.getTableCellRendererComponent(tblHeThongDanhSachVatTuDanhSach2, value, selected, false, row, column);
                setFont(UngDungPhongChu.THAN);
                setBorder(new EmptyBorder(0, 5, 0, 5));
                setHorizontalAlignment(column == 1 || column == 3 ? CENTER : LEFT);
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
        tblHeThongDanhSachVatTuDanhSach.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) suaHeThongDanhSachVatTuDaChon();
            }
        });
        return tblHeThongDanhSachVatTuDanhSach;
    }

    // Tải vật tư y tế
    private void loadHeThongDanhSachVatTu() {
        int theHe = ++taiTheHe;
        new SwingWorker<List<VatTuRow>, Void>() {
            @Override protected List<VatTuRow> doInBackground() {
                return UngDungHandlerFactory.createNhaThuocVatTuDanhMucHandler(nguonKetNoiThanhVien).getDanhMucVatTuNhaThuoc();
            }

            @Override protected void done() {
                if (theHe != taiTheHe || !isDisplayable()) return;
                try {
                    tatCaVatTu = get();
                    updateTree(chkHeThongDanhSachVatTuHienThiTongHop.isSelected()?deduplicateById(tatCaVatTu):tatCaVatTu);locHeThongDanhSachVatTuTheoBoLoc();
                } catch (Exception ex) {
                    tatCaVatTu = List.of();
                    updateTree(List.of());locHeThongDanhSachVatTuTheoBoLoc();
                    JOptionPane.showMessageDialog(HeThongDanhSachVatTuHopThoai.this,"Không tải được danh mục vật tư / hóa chất. Vui lòng làm mới để thử lại.",HeThongTieuDe.VAT_TU,JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void locHeThongDanhSachVatTuTheoBoLoc() {
        String q = normalize(txtHeThongDanhSachVatTuTimKiem.getText());
        List<VatTuRow> nguon = chkHeThongDanhSachVatTuHienThiTongHop.isSelected() ? deduplicateById(tatCaVatTu) : tatCaVatTu;

        daHienThi = nguon.stream()
                .filter(d -> loaiPhanTuDangChon.isEmpty()||loaiPhanTuDangChon.equals(d.itemType()))
                .filter(d -> daChonNhomBoLoc.isEmpty() || daChonNhomBoLoc.equals(d.group()))
                .filter(d -> daChonBhytBoLoc == null || Objects.equals(daChonBhytBoLoc,d.insured()))
                .filter(d -> q.isEmpty() || normalize(
                        d.code() + " " + d.equivalentCode() + " " + d.name() + " " + d.unit() + " " + d.packing())
                        .contains(q))
                .toList();

        moHinhThanhVien.setRowCount(0);
        for (VatTuRow d : daHienThi) {
            moHinhThanhVien.addRow(new Object[]{
                    Objects.toString(d.code(), ""),
                    Objects.toString(d.equivalentCode(), ""),
                    Objects.toString(d.name(), ""),
                    Objects.toString(d.unit(), ""),
                    Objects.toString(d.packing(), ""),
                    Objects.toString(d.manufacturer(), ""),
                    Objects.toString(d.origin(), "")
            });
        }
    }

    // Xử lý deduplicate theo mã định danh
    private static List<VatTuRow> deduplicateById(List<VatTuRow> list) {
        Map<Integer, VatTuRow> byId = new LinkedHashMap<>();
        for (VatTuRow d : list) byId.putIfAbsent(d.id(), d);
        return List.copyOf(byId.values());
    }

    private record TreeFilter(String label, String group, Boolean insured, int count,String itemType) {
        TreeFilter(String label,String group,Boolean insured,int count){this(label,group,insured,count,"");}
        @Override public String toString() { return label + " (" + count + ")"; }
    }

    // Cập nhật cây danh mục
    private void updateTree(List<VatTuRow> source) {
        btnHeThongDanhSachVatTuTatCaVatTu0.setText("Tất Cả Vật Tư (" + source.size() + ")");
        dangDoiCay = true;
        var goc = new DefaultMutableTreeNode("root");

        var nhomLoai = new DefaultMutableTreeNode("Loại Vật Tư");
        nhomLoai.add(new DefaultMutableTreeNode(new TreeFilter("Vật tư","",null,(int)source.stream().filter(d->"VAT_TU".equals(d.itemType())).count(),"VAT_TU")));
        nhomLoai.add(new DefaultMutableTreeNode(new TreeFilter("Hóa chất","",null,(int)source.stream().filter(d->"HOA_CHAT".equals(d.itemType())).count(),"HOA_CHAT")));
        Set<String> cacNhom = new LinkedHashSet<>(MAC_DINH_CAC_LOAI);
        for (VatTuRow d : source) {
            if (d.group() != null && !d.group().isBlank()&&!Set.of("Vật tư","Hóa chất").contains(d.group())) cacNhom.add(d.group());
        }
        for (String g : cacNhom) {
            int cnt = (int) source.stream().filter(d -> g.equals(d.group())).count();
            nhomLoai.add(new DefaultMutableTreeNode(new TreeFilter(g, g, null, cnt)));
        }

        var nhomBhyt = new DefaultMutableTreeNode("Nhóm BHYT");
        int inBhyt = (int) source.stream().filter(d->Boolean.TRUE.equals(d.insured())).count();
        int dauRaBhyt = (int) source.stream().filter(d -> Boolean.FALSE.equals(d.insured())).count();
        nhomBhyt.add(new DefaultMutableTreeNode(new TreeFilter("Vật tư trong danh mục BHYT", "", Boolean.TRUE, inBhyt)));
        nhomBhyt.add(new DefaultMutableTreeNode(new TreeFilter("Vật tư ngoài danh mục", "", Boolean.FALSE, dauRaBhyt)));

        var nhomTrangThai = new DefaultMutableTreeNode("Trạng Thái Nhập Nhà Cung Cấp");
        nhomTrangThai.add(new DefaultMutableTreeNode("Được nhập mới"));

        goc.add(nhomLoai);
        goc.add(nhomBhyt);
        goc.add(nhomTrangThai);
        treHeThongDanhSachVatTuNgay.setModel(new DefaultTreeModel(goc));
        for (int i = 0; i < treHeThongDanhSachVatTuNgay.getRowCount(); i++) treHeThongDanhSachVatTuNgay.expandRow(i);
        dangDoiCay = false;
    }

    // Mở thêm vật tư
    private void addHeThongDanhSachVatTuMoi() {
        JDialog dlg = new JDialog(this, "Thêm Vật Tư", ModalityType.APPLICATION_MODAL);
        dlg.setContentPane(ThongTinThuocBieuMau.forMaterials(UngDungHandlerFactory.createVatTuHoaChatCauHinhHandler(cauHinhThanhVien2)::saveCauHinhVatTuHoaChat,null,null, () -> {
            dlg.dispose();
            loadHeThongDanhSachVatTu();
        }));
        dlg.pack();
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    // Mở sửa vật tư
    private void suaHeThongDanhSachVatTuDaChon() {
        int dong = tblHeThongDanhSachVatTuNgay.getSelectedRow();
        if (dong < 0 || dong >= daHienThi.size()) return;
        VatTuRow daChon = daHienThi.get(dong);
        var nguoiThucHien=KhamBenhPhienNguCanh.current();if(nguoiThucHien==null)return;
        new SwingWorker<Map<String,String>,Void>(){
            protected Map<String,String> doInBackground(){return UngDungHandlerFactory.createVatTuHoaChatCauHinhHandler(cauHinhThanhVien2).getBieuMauVatTuHoaChat(daChon.id(),nguoiThucHien);}
            protected void done(){
                if(!isDisplayable()||!nguoiThucHien.equals(KhamBenhPhienNguCanh.current()))return;
                try{
                    var cacGiaTri=get();JDialog dlg=new JDialog(HeThongDanhSachVatTuHopThoai.this,"Thông Tin Vật Tư / Hóa Chất - "+daChon.code(),ModalityType.APPLICATION_MODAL);
                    dlg.setContentPane(ThongTinThuocBieuMau.forMaterials(UngDungHandlerFactory.createVatTuHoaChatCauHinhHandler(cauHinhThanhVien2)::saveCauHinhVatTuHoaChat,daChon.id(),cacGiaTri,()->{dlg.dispose();loadHeThongDanhSachVatTu();}));
                    dlg.pack();dlg.setLocationRelativeTo(HeThongDanhSachVatTuHopThoai.this);dlg.setVisible(true);
                }catch(Exception ex){JOptionPane.showMessageDialog(HeThongDanhSachVatTuHopThoai.this,"Không tải được cấu hình vật tư / hóa chất. Vui lòng làm mới để thử lại.","Cấu Hình Vật Tư / Hóa Chất",JOptionPane.ERROR_MESSAGE);}
            }
        }.execute();
    }

    // Xuất file CSV
    private void issueHeThongDanhSachVatTuCsv() {
        JFileChooser fchHeThongDanhSachVatTuBoChon = new JFileChooser();
        fchHeThongDanhSachVatTuBoChon.setSelectedFile(new File("danh-sach-vat-tu.csv"));
        if (fchHeThongDanhSachVatTuBoChon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File tep = fchHeThongDanhSachVatTuBoChon.getSelectedFile();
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
        JButton btnHeThongDanhSachVatTuThaoTac = new JButton(text, icon);
        btnHeThongDanhSachVatTuThaoTac.setFont(UngDungPhongChu.NHO);
        btnHeThongDanhSachVatTuThaoTac.setHorizontalTextPosition(SwingConstants.CENTER);
        btnHeThongDanhSachVatTuThaoTac.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnHeThongDanhSachVatTuThaoTac.setIconTextGap(2);
        btnHeThongDanhSachVatTuThaoTac.setPreferredSize(new Dimension(width, 46));
        btnHeThongDanhSachVatTuThaoTac.setFocusPainted(false);
        btnHeThongDanhSachVatTuThaoTac.setContentAreaFilled(false);
        btnHeThongDanhSachVatTuThaoTac.setBorder(new EmptyBorder(2, 4, 2, 4));
        btnHeThongDanhSachVatTuThaoTac.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btnHeThongDanhSachVatTuThaoTac;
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
