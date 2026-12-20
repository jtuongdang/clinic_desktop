package vn.clinicmanagement.desktop.modules.cabinet.dialogs;
import vn.clinicmanagement.desktop.modules.cabinet.components.TuTrucTaoPhieuMenu;
import vn.clinicmanagement.desktop.modules.cabinet.components.TuTrucThanhCongCu;
import vn.clinicmanagement.desktop.modules.cabinet.TuTrucVatTuManHinh;

import vn.clinicmanagement.application.cabinet.handler.TuTrucVatTuHandler;

import vn.clinicmanagement.desktop.modules.print.inventory.tutruc.TuTrucBaoCaoXuatNhapTonInHopThoai;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.Kho;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.Phieu;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocBieuTuong;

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
import javax.swing.tree.TreePath;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/**
 * Màn hình toàn màn hình "Báo Cáo Xuất Nhập Tồn" (Kho Vật Tư) mở khi bấm
 * Báo Cáo -> Báo Cáo Xuất Nhập Tồn trong tab Tủ Trực Vật Tư.
 */
public final class TuTrucBaoCaoXuatNhapTonHopThoai extends JDialog {
    private static final Color LUOI = new Color(207, 210, 215);
    private static final Color DA_CHON = new Color(0, 145, 255);
    private static final DateTimeFormatter THOI_GIAN_DINH_DANG = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    private static final String[] CAC_COT = {
            "", "Trạng Thái Phiếu", "Mã Phiếu", "Loại Phiếu",
            "Ngày Tạo", "Ngày Y Lệnh", "Ngày Duyệt", "Ngày Nhập/Xuất", "Khoa Lập Phiếu"
    };
    private static final int[] COT_CAC_DO_RONG = {26, 125, 85, 165, 125, 125, 125, 125, 180};

    private final ITuTrucRepository duLieuThanhVien;
    private final String phienThanhVien;

    final JComboBox<Kho> cmpTuTrucBaoCaoXuatNhapKho = new JComboBox<>();
    final JTextField txtTuTrucBaoCaoXuatNhapPhieuMa = new JTextField();
    final JComboBox<String> cmpTuTrucBaoCaoXuatNhapTimTheoHopChon = new JComboBox<>(new String[]{
            "Hiển thị tổng hợp", "Chi tiết theo lô", "Theo loại phiếu"
    });
    final JSpinner spnTuTrucBaoCaoXuatNhapTuNgay;
    final JSpinner spnTuTrucBaoCaoXuatNhapNgayDen;
    final JButton btnTuTrucBaoCaoXuatNhapTatCaPhieu0 = new JButton("Tất Cả Phiếu (0)");
    final JTree treTuTrucBaoCaoXuatNhapDanhMuc2 = new JTree(new DefaultMutableTreeNode("root"));
    final JTextField txtTuTrucBaoCaoXuatNhapTimKiem = new JTextField() {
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
    final JTable tblTuTrucBaoCaoXuatNhap;

    private List<Phieu> cacPhieuThanhVien = List.of();
    private List<Phieu> daHienThi = List.of();
    private String loaiDaChon = "";
    private String daChonKhoaThanhVien = "";
    private boolean dangDoiCay, dangDoiCacKho;
    private int theHeTaiKho, phieuTheHe;

    public TuTrucBaoCaoXuatNhapTonHopThoai(Window owner, ITuTrucRepository data) {
        this(owner, data, "Báo cáo xuất nhập tồn tủ trực");
    }

    public TuTrucBaoCaoXuatNhapTonHopThoai(Window owner, ITuTrucRepository data, String dialogTitle) {
        super(owner, dialogTitle != null && !dialogTitle.isBlank() ? dialogTitle : "Báo cáo xuất nhập tồn tủ trực", ModalityType.MODELESS);
        this.duLieuThanhVien = Objects.requireNonNull(data);
        var nguCanh = KhamBenhPhienNguCanh.current();
        this.phienThanhVien = nguCanh == null ? "" : nguCanh.idPhien().toString();

        LocalDate homNay = LocalDate.now();
        spnTuTrucBaoCaoXuatNhapTuNgay = dateTimeSpinner(homNay.atStartOfDay());
        spnTuTrucBaoCaoXuatNhapNgayDen = dateTimeSpinner(homNay.atTime(23, 59));

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);

        add(buildToolbar(), BorderLayout.NORTH);

        JPanel pnlTuTrucBaoCaoXuatNhapTrai = buildLeftPanel();
        JPanel pnlTuTrucBaoCaoXuatNhapPhai = new JPanel(new BorderLayout());
        pnlTuTrucBaoCaoXuatNhapPhai.setBackground(Color.WHITE);

        JPanel pnlTuTrucBaoCaoXuatNhapTimKiem = new JPanel(new BorderLayout());
        pnlTuTrucBaoCaoXuatNhapTimKiem.setPreferredSize(new Dimension(100, 28));
        txtTuTrucBaoCaoXuatNhapTimKiem.setFont(UngDungPhongChu.THAN);
        txtTuTrucBaoCaoXuatNhapTimKiem.setBackground(new Color(255, 255, 193));
        txtTuTrucBaoCaoXuatNhapTimKiem.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(172, 172, 151)),
                new EmptyBorder(0, 6, 0, 4)));
        JButton btnTuTrucBaoCaoXuatNhapTim = new JButton(TuTrucThanhCongCu.scaled(NhaThuocBieuTuong.createSearchIcon(), 16));
        btnTuTrucBaoCaoXuatNhapTim.setPreferredSize(new Dimension(28, 26));
        btnTuTrucBaoCaoXuatNhapTim.addActionListener(e -> locTuTrucVatTuBaoCaoXuatNhapTon());
        pnlTuTrucBaoCaoXuatNhapTimKiem.add(txtTuTrucBaoCaoXuatNhapTimKiem, BorderLayout.CENTER);
        pnlTuTrucBaoCaoXuatNhapTimKiem.add(btnTuTrucBaoCaoXuatNhapTim, BorderLayout.EAST);
        pnlTuTrucBaoCaoXuatNhapPhai.add(pnlTuTrucBaoCaoXuatNhapTimKiem, BorderLayout.NORTH);

        tblTuTrucBaoCaoXuatNhap = buildTable();
        JScrollPane scrTuTrucBaoCaoXuatNhapCuon = new JScrollPane(tblTuTrucBaoCaoXuatNhap,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrTuTrucBaoCaoXuatNhapCuon.setColumnHeaderView(tblTuTrucBaoCaoXuatNhap.getTableHeader());
        scrTuTrucBaoCaoXuatNhapCuon.setBorder(BorderFactory.createLineBorder(LUOI));
        scrTuTrucBaoCaoXuatNhapCuon.getViewport().setBackground(Color.WHITE);
        pnlTuTrucBaoCaoXuatNhapPhai.add(scrTuTrucBaoCaoXuatNhapCuon, BorderLayout.CENTER);

        JSplitPane splTuTrucBaoCaoXuatNhapTach = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, pnlTuTrucBaoCaoXuatNhapTrai, pnlTuTrucBaoCaoXuatNhapPhai);
        splTuTrucBaoCaoXuatNhapTach.setBorder(null);
        splTuTrucBaoCaoXuatNhapTach.setDividerSize(3);
        splTuTrucBaoCaoXuatNhapTach.setContinuousLayout(true);
        splTuTrucBaoCaoXuatNhapTach.setDividerLocation(235);
        add(splTuTrucBaoCaoXuatNhapTach, BorderLayout.CENTER);

        cmpTuTrucBaoCaoXuatNhapKho.addActionListener(e -> {
            if (!dangDoiCacKho) {
                loaiDaChon = "";
                daChonKhoaThanhVien = "";
                loadTuTrucVatTuBaoCaoXuatNhapTonPhieu();
            }
        });
        DocumentListener boLocDoc = new DocumentListener() {
            // Cập nhật giao diện khi thêm chữ vào ô nhập
            public void insertUpdate(DocumentEvent e) { locTuTrucVatTuBaoCaoXuatNhapTon(); }
            // Cập nhật giao diện khi xóa chữ trong ô nhập
            public void removeUpdate(DocumentEvent e) { locTuTrucVatTuBaoCaoXuatNhapTon(); }
            // Cập nhật giao diện khi nội dung ô nhập thay đổi
            public void changedUpdate(DocumentEvent e) { locTuTrucVatTuBaoCaoXuatNhapTon(); }
        };
        txtTuTrucBaoCaoXuatNhapPhieuMa.getDocument().addDocumentListener(boLocDoc);
        txtTuTrucBaoCaoXuatNhapTimKiem.getDocument().addDocumentListener(boLocDoc);

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("control F"), "find");
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("meta F"), "find");
        getRootPane().getActionMap().put("find", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            public void actionPerformed(ActionEvent e) {
                txtTuTrucBaoCaoXuatNhapTimKiem.requestFocusInWindow();
                txtTuTrucBaoCaoXuatNhapTimKiem.selectAll();
            }
        });
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "closeWindow");
        getRootPane().getActionMap().put("closeWindow", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            public void actionPerformed(ActionEvent e) { dispose(); }
        });

        loadTuTrucVatTuBaoCaoXuatNhapTonDanhSachKho();
    }

    // Dựng thanh công cụ
    private JPanel buildToolbar() {
        JPanel pnlTuTrucBaoCaoXuatNhapKhung = new JPanel(new BorderLayout());
        pnlTuTrucBaoCaoXuatNhapKhung.setBackground(new Color(248, 248, 248));
        pnlTuTrucBaoCaoXuatNhapKhung.setBorder(new MatteBorder(0, 0, 1, 0, LUOI));
        pnlTuTrucBaoCaoXuatNhapKhung.setPreferredSize(new Dimension(100, 62));

        JPanel pnlTuTrucBaoCaoXuatNhapCongCuTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 4));
        pnlTuTrucBaoCaoXuatNhapCongCuTrai.setOpaque(false);

        JButton btnTuTrucBaoCaoXuatNhapTrinhDon = toolBtn("Menu", TuTrucThanhCongCu.scaled(NhaThuocBieuTuong.createMenuIcon(), 22), 50);
        JPopupMenu pumTuTrucBaoCaoXuatNhapHeThong = new JPopupMenu();
        JMenuItem mniTuTrucBaoCaoXuatNhapLamMoi = new JMenuItem("Làm mới");
        mniTuTrucBaoCaoXuatNhapLamMoi.setFont(UngDungPhongChu.THAN);
        mniTuTrucBaoCaoXuatNhapLamMoi.addActionListener(e -> loadTuTrucVatTuBaoCaoXuatNhapTonPhieu());
        JMenuItem mniTuTrucBaoCaoXuatNhapXuatCSV = new JMenuItem("Xuất CSV");
        mniTuTrucBaoCaoXuatNhapXuatCSV.setFont(UngDungPhongChu.THAN);
        mniTuTrucBaoCaoXuatNhapXuatCSV.addActionListener(e -> issueTuTrucVatTuBaoCaoXuatNhapTonCsv());
        JMenuItem mniTuTrucBaoCaoXuatNhapDong = new JMenuItem("Đóng");
        mniTuTrucBaoCaoXuatNhapDong.setFont(UngDungPhongChu.THAN);
        mniTuTrucBaoCaoXuatNhapDong.addActionListener(e -> dispose());
        pumTuTrucBaoCaoXuatNhapHeThong.add(mniTuTrucBaoCaoXuatNhapLamMoi);
        pumTuTrucBaoCaoXuatNhapHeThong.add(mniTuTrucBaoCaoXuatNhapXuatCSV);
        pumTuTrucBaoCaoXuatNhapHeThong.addSeparator();
        pumTuTrucBaoCaoXuatNhapHeThong.add(mniTuTrucBaoCaoXuatNhapDong);
        btnTuTrucBaoCaoXuatNhapTrinhDon.addActionListener(e -> pumTuTrucBaoCaoXuatNhapHeThong.show(btnTuTrucBaoCaoXuatNhapTrinhDon, 0, btnTuTrucBaoCaoXuatNhapTrinhDon.getHeight()));

        JButton btnTuTrucBaoCaoXuatNhapBaoCao = toolBtn("Báo Cáo ▾", TuTrucThanhCongCu.scaled(NhaThuocBieuTuong.createReportIcon(), 22), 68);
        JPopupMenu pumTuTrucBaoCaoXuatNhapBaoCao = new JPopupMenu();
        JMenuItem mniTuTrucBaoCaoXuatNhapTrongBaoCaoXuatNhap = new JMenuItem("In báo cáo xuất nhập tồn");
        mniTuTrucBaoCaoXuatNhapTrongBaoCaoXuatNhap.setFont(UngDungPhongChu.THAN);
        mniTuTrucBaoCaoXuatNhapTrongBaoCaoXuatNhap.addActionListener(e -> openTuTrucVatTuTuyChonBaoCaoXuatNhapTon());
        JMenuItem mniTuTrucBaoCaoXuatNhapXuatDanhSachCSV = new JMenuItem("Xuất danh sách CSV");
        mniTuTrucBaoCaoXuatNhapXuatDanhSachCSV.setFont(UngDungPhongChu.THAN);
        mniTuTrucBaoCaoXuatNhapXuatDanhSachCSV.addActionListener(e -> issueTuTrucVatTuBaoCaoXuatNhapTonCsv());
        pumTuTrucBaoCaoXuatNhapBaoCao.add(mniTuTrucBaoCaoXuatNhapTrongBaoCaoXuatNhap);
        pumTuTrucBaoCaoXuatNhapBaoCao.add(mniTuTrucBaoCaoXuatNhapXuatDanhSachCSV);
        btnTuTrucBaoCaoXuatNhapBaoCao.addActionListener(e -> pumTuTrucBaoCaoXuatNhapBaoCao.show(btnTuTrucBaoCaoXuatNhapBaoCao, 0, btnTuTrucBaoCaoXuatNhapBaoCao.getHeight()));

        JButton btnTuTrucBaoCaoXuatNhapDanhSach = toolBtn("Danh Sách ▾", TuTrucThanhCongCu.scaled(NhaThuocBieuTuong.createListIcon(), 22), 74);
        JPopupMenu pumTuTrucBaoCaoXuatNhapDanhSach = new JPopupMenu();
        JMenuItem mniTuTrucBaoCaoXuatNhapDanhSachVatTuTrong = new JMenuItem("Danh sách vật tư trong kho");
        mniTuTrucBaoCaoXuatNhapDanhSachVatTuTrong.setFont(UngDungPhongChu.THAN);
        mniTuTrucBaoCaoXuatNhapDanhSachVatTuTrong.addActionListener(e -> {
            Kho wh = (Kho) cmpTuTrucBaoCaoXuatNhapKho.getSelectedItem();
            new TuTrucVatTuTrongKhoHopThoai(this, duLieuThanhVien, wh == null ? 0 : wh.id()).setVisible(true);
        });
        pumTuTrucBaoCaoXuatNhapDanhSach.add(mniTuTrucBaoCaoXuatNhapDanhSachVatTuTrong);
        btnTuTrucBaoCaoXuatNhapDanhSach.addActionListener(e -> pumTuTrucBaoCaoXuatNhapDanhSach.show(btnTuTrucBaoCaoXuatNhapDanhSach, 0, btnTuTrucBaoCaoXuatNhapDanhSach.getHeight()));

        JButton btnTuTrucBaoCaoXuatNhapTaoPhieu = toolBtn("Tạo Phiếu ▾", TuTrucThanhCongCu.scaled(NhaThuocBieuTuong.createPlusIcon(), 22), 74);
        JPopupMenu pumTuTrucBaoCaoXuatNhapTao = new TuTrucTaoPhieuMenu(type -> {});
        btnTuTrucBaoCaoXuatNhapTaoPhieu.addActionListener(e -> pumTuTrucBaoCaoXuatNhapTao.show(btnTuTrucBaoCaoXuatNhapTaoPhieu, 0, btnTuTrucBaoCaoXuatNhapTaoPhieu.getHeight()));

        pnlTuTrucBaoCaoXuatNhapCongCuTrai.add(btnTuTrucBaoCaoXuatNhapTrinhDon);
        pnlTuTrucBaoCaoXuatNhapCongCuTrai.add(btnTuTrucBaoCaoXuatNhapBaoCao);
        pnlTuTrucBaoCaoXuatNhapCongCuTrai.add(btnTuTrucBaoCaoXuatNhapDanhSach);
        pnlTuTrucBaoCaoXuatNhapCongCuTrai.add(btnTuTrucBaoCaoXuatNhapTaoPhieu);

        JLabel lblTuTrucBaoCaoXuatNhapMaPhieu = new JLabel("Mã phiếu:");
        lblTuTrucBaoCaoXuatNhapMaPhieu.setFont(UngDungPhongChu.THAN);
        lblTuTrucBaoCaoXuatNhapMaPhieu.setBorder(new EmptyBorder(0, 6, 0, 2));
        txtTuTrucBaoCaoXuatNhapPhieuMa.setFont(UngDungPhongChu.THAN);
        txtTuTrucBaoCaoXuatNhapPhieuMa.setPreferredSize(new Dimension(120, 26));
        pnlTuTrucBaoCaoXuatNhapCongCuTrai.add(lblTuTrucBaoCaoXuatNhapMaPhieu);
        pnlTuTrucBaoCaoXuatNhapCongCuTrai.add(txtTuTrucBaoCaoXuatNhapPhieuMa);

        JLabel lblTuTrucBaoCaoXuatNhapTimTheo = new JLabel("Tìm theo:");
        lblTuTrucBaoCaoXuatNhapTimTheo.setFont(UngDungPhongChu.THAN);
        lblTuTrucBaoCaoXuatNhapTimTheo.setBorder(new EmptyBorder(0, 10, 0, 2));
        cmpTuTrucBaoCaoXuatNhapTimTheoHopChon.setFont(UngDungPhongChu.THAN);
        cmpTuTrucBaoCaoXuatNhapTimTheoHopChon.setPreferredSize(new Dimension(150, 26));
        pnlTuTrucBaoCaoXuatNhapCongCuTrai.add(lblTuTrucBaoCaoXuatNhapTimTheo);
        pnlTuTrucBaoCaoXuatNhapCongCuTrai.add(cmpTuTrucBaoCaoXuatNhapTimTheoHopChon);

        pnlTuTrucBaoCaoXuatNhapKhung.add(pnlTuTrucBaoCaoXuatNhapCongCuTrai, BorderLayout.WEST);

        JPanel pnlTuTrucBaoCaoXuatNhapCongCuPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 6));
        pnlTuTrucBaoCaoXuatNhapCongCuPhai.setOpaque(false);

        JPanel pnlTuTrucBaoCaoXuatNhapNgay = new JPanel(new GridLayout(2, 2, 4, 2));
        pnlTuTrucBaoCaoXuatNhapNgay.setOpaque(false);
        JLabel lblTuTrucBaoCaoXuatNhapTuNgay = new JLabel("Từ ngày");
        lblTuTrucBaoCaoXuatNhapTuNgay.setFont(UngDungPhongChu.NHO);
        JLabel lblTuTrucBaoCaoXuatNhapDenNgay = new JLabel("Đến ngày");
        lblTuTrucBaoCaoXuatNhapDenNgay.setFont(UngDungPhongChu.NHO);
        spnTuTrucBaoCaoXuatNhapTuNgay.setPreferredSize(new Dimension(135, 24));
        spnTuTrucBaoCaoXuatNhapNgayDen.setPreferredSize(new Dimension(135, 24));
        pnlTuTrucBaoCaoXuatNhapNgay.add(lblTuTrucBaoCaoXuatNhapTuNgay);
        pnlTuTrucBaoCaoXuatNhapNgay.add(spnTuTrucBaoCaoXuatNhapTuNgay);
        pnlTuTrucBaoCaoXuatNhapNgay.add(lblTuTrucBaoCaoXuatNhapDenNgay);
        pnlTuTrucBaoCaoXuatNhapNgay.add(spnTuTrucBaoCaoXuatNhapNgayDen);

        JButton btnTuTrucBaoCaoXuatNhapTimKiem = new JButton("Tìm Kiếm", TuTrucThanhCongCu.scaled(NhaThuocBieuTuong.createSearchIcon(), 22));
        btnTuTrucBaoCaoXuatNhapTimKiem.setFont(UngDungPhongChu.THAN);
        btnTuTrucBaoCaoXuatNhapTimKiem.setPreferredSize(new Dimension(102, 46));
        btnTuTrucBaoCaoXuatNhapTimKiem.setFocusPainted(false);
        btnTuTrucBaoCaoXuatNhapTimKiem.setContentAreaFilled(false);
        btnTuTrucBaoCaoXuatNhapTimKiem.setBorder(new EmptyBorder(2, 6, 2, 6));
        btnTuTrucBaoCaoXuatNhapTimKiem.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnTuTrucBaoCaoXuatNhapTimKiem.addActionListener(e -> loadTuTrucVatTuBaoCaoXuatNhapTonPhieu());

        pnlTuTrucBaoCaoXuatNhapCongCuPhai.add(pnlTuTrucBaoCaoXuatNhapNgay);
        pnlTuTrucBaoCaoXuatNhapCongCuPhai.add(btnTuTrucBaoCaoXuatNhapTimKiem);
        pnlTuTrucBaoCaoXuatNhapKhung.add(pnlTuTrucBaoCaoXuatNhapCongCuPhai, BorderLayout.EAST);

        return pnlTuTrucBaoCaoXuatNhapKhung;
    }

    // Dựng bên trái khung
    private JPanel buildLeftPanel() {
        JPanel pnlTuTrucBaoCaoXuatNhapTrai2 = new JPanel(new BorderLayout());
        pnlTuTrucBaoCaoXuatNhapTrai2.setBackground(Color.WHITE);
        pnlTuTrucBaoCaoXuatNhapTrai2.setMinimumSize(new Dimension(180, 0));

        cmpTuTrucBaoCaoXuatNhapKho.setFont(UngDungPhongChu.TU_TRUC_TEN_TU);
        cmpTuTrucBaoCaoXuatNhapKho.setForeground(Color.RED);
        cmpTuTrucBaoCaoXuatNhapKho.setBackground(Color.WHITE);
        cmpTuTrucBaoCaoXuatNhapKho.setPreferredSize(new Dimension(235, 28));
        cmpTuTrucBaoCaoXuatNhapKho.setRenderer(new DefaultListCellRenderer() {
            // Hiển thị từng dòng trong danh sách
            @Override
            public Component getListCellRendererComponent(JList<?> lstTuTrucBaoCaoXuatNhapDanhSach, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(lstTuTrucBaoCaoXuatNhapDanhSach, value, index, selected, focus);
                if (value == null) setText("(Chọn kho vật tư)");
                setForeground(selected ? Color.WHITE : Color.RED);
                return this;
            }
        });
        pnlTuTrucBaoCaoXuatNhapTrai2.add(cmpTuTrucBaoCaoXuatNhapKho, BorderLayout.NORTH);

        JPanel pnlTuTrucBaoCaoXuatNhapVung = new JPanel(new BorderLayout());
        pnlTuTrucBaoCaoXuatNhapVung.setBackground(Color.WHITE);

        btnTuTrucBaoCaoXuatNhapTatCaPhieu0.setFont(UngDungPhongChu.TU_TRUC_DAM);
        btnTuTrucBaoCaoXuatNhapTatCaPhieu0.setHorizontalAlignment(SwingConstants.LEFT);
        btnTuTrucBaoCaoXuatNhapTatCaPhieu0.setBorder(new EmptyBorder(2, 8, 2, 4));
        btnTuTrucBaoCaoXuatNhapTatCaPhieu0.setPreferredSize(new Dimension(235, 24));
        btnTuTrucBaoCaoXuatNhapTatCaPhieu0.setBackground(DA_CHON);
        btnTuTrucBaoCaoXuatNhapTatCaPhieu0.setForeground(Color.WHITE);
        btnTuTrucBaoCaoXuatNhapTatCaPhieu0.setOpaque(true);
        btnTuTrucBaoCaoXuatNhapTatCaPhieu0.setFocusPainted(false);
        btnTuTrucBaoCaoXuatNhapTatCaPhieu0.addActionListener(e -> {
            loaiDaChon = "";
            daChonKhoaThanhVien = "";
            treTuTrucBaoCaoXuatNhapDanhMuc2.clearSelection();
            btnTuTrucBaoCaoXuatNhapTatCaPhieu0.setBackground(DA_CHON);
            btnTuTrucBaoCaoXuatNhapTatCaPhieu0.setForeground(Color.WHITE);
            locTuTrucVatTuBaoCaoXuatNhapTon();
        });
        pnlTuTrucBaoCaoXuatNhapVung.add(btnTuTrucBaoCaoXuatNhapTatCaPhieu0, BorderLayout.NORTH);

        treTuTrucBaoCaoXuatNhapDanhMuc2.setRootVisible(false);
        treTuTrucBaoCaoXuatNhapDanhMuc2.setShowsRootHandles(true);
        treTuTrucBaoCaoXuatNhapDanhMuc2.setRowHeight(22);
        treTuTrucBaoCaoXuatNhapDanhMuc2.setFont(UngDungPhongChu.TU_TRUC);
        treTuTrucBaoCaoXuatNhapDanhMuc2.setBackground(Color.WHITE);
        treTuTrucBaoCaoXuatNhapDanhMuc2.putClientProperty("JTree.lineStyle", "Angled");
        if (treTuTrucBaoCaoXuatNhapDanhMuc2.getUI() instanceof javax.swing.plaf.basic.BasicTreeUI ui) {
            ui.setExpandedIcon(NhaThuocBieuTuong.createMinusBoxIcon());
            ui.setLeftChildIndent(10);
            ui.setRightChildIndent(16);
        }
        treTuTrucBaoCaoXuatNhapDanhMuc2.setCellRenderer(new DefaultTreeCellRenderer() {
            // Hiển thị từng mục trên cây danh mục
            @Override
            public Component getTreeCellRendererComponent(JTree treTuTrucBaoCaoXuatNhapDanhMuc, Object value, boolean selected,
                                                          boolean expanded, boolean leaf, int row, boolean focus) {
                super.getTreeCellRendererComponent(treTuTrucBaoCaoXuatNhapDanhMuc, value, selected, expanded, leaf, row, focus);
                setLeafIcon(null);
                setClosedIcon(null);
                setOpenIcon(null);
                setFont(leaf ? UngDungPhongChu.TU_TRUC : UngDungPhongChu.TU_TRUC_DAM);
                setTextSelectionColor(Color.WHITE);
                setBackgroundSelectionColor(DA_CHON);
                return this;
            }
        });
        treTuTrucBaoCaoXuatNhapDanhMuc2.addTreeSelectionListener(e -> {
            if (dangDoiCay) return;
            var nutCay = (DefaultMutableTreeNode) treTuTrucBaoCaoXuatNhapDanhMuc2.getLastSelectedPathComponent();
            if (nutCay == null) return;
            if (nutCay.getUserObject() instanceof FilterNode fn) {
                loaiDaChon = fn.isDept() ? "" : fn.key();
                daChonKhoaThanhVien = fn.isDept() ? fn.key() : "";
                btnTuTrucBaoCaoXuatNhapTatCaPhieu0.setBackground(Color.WHITE);
                btnTuTrucBaoCaoXuatNhapTatCaPhieu0.setForeground(Color.BLACK);
                locTuTrucVatTuBaoCaoXuatNhapTon();
            }
        });

        JScrollPane scrTuTrucBaoCaoXuatNhapCay = new JScrollPane(treTuTrucBaoCaoXuatNhapDanhMuc2);
        scrTuTrucBaoCaoXuatNhapCay.setBorder(null);
        pnlTuTrucBaoCaoXuatNhapVung.add(scrTuTrucBaoCaoXuatNhapCay, BorderLayout.CENTER);
        pnlTuTrucBaoCaoXuatNhapTrai2.add(pnlTuTrucBaoCaoXuatNhapVung, BorderLayout.CENTER);
        return pnlTuTrucBaoCaoXuatNhapTrai2;
    }

    // Dựng bảng
    private JTable buildTable() {
        JTable tblTuTrucBaoCaoXuatNhapDanhSach = new JTable(moHinhThanhVien) {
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
        tblTuTrucBaoCaoXuatNhapDanhSach.setRowHeight(24);
        tblTuTrucBaoCaoXuatNhapDanhSach.setFont(UngDungPhongChu.THAN);
        tblTuTrucBaoCaoXuatNhapDanhSach.setGridColor(LUOI);
        tblTuTrucBaoCaoXuatNhapDanhSach.setShowGrid(true);
        tblTuTrucBaoCaoXuatNhapDanhSach.setIntercellSpacing(new Dimension(1, 1));
        tblTuTrucBaoCaoXuatNhapDanhSach.setFillsViewportHeight(true);
        tblTuTrucBaoCaoXuatNhapDanhSach.setBackground(Color.WHITE);
        tblTuTrucBaoCaoXuatNhapDanhSach.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblTuTrucBaoCaoXuatNhapDanhSach.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        tblTuTrucBaoCaoXuatNhapDanhSach.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        tblTuTrucBaoCaoXuatNhapDanhSach.getTableHeader().setPreferredSize(new Dimension(100, 28));
        tblTuTrucBaoCaoXuatNhapDanhSach.getTableHeader().setReorderingAllowed(false);
        tblTuTrucBaoCaoXuatNhapDanhSach.getTableHeader().setBackground(new Color(250, 250, 250));

        for (int i = 0; i < COT_CAC_DO_RONG.length; i++) {
            var col = tblTuTrucBaoCaoXuatNhapDanhSach.getColumnModel().getColumn(i);
            col.setPreferredWidth(COT_CAC_DO_RONG[i]);
            col.setWidth(COT_CAC_DO_RONG[i]);
        }

        tblTuTrucBaoCaoXuatNhapDanhSach.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblTuTrucBaoCaoXuatNhapDanhSach2, Object value, boolean selected,
                                                           boolean focus, int row, int column) {
                super.getTableCellRendererComponent(tblTuTrucBaoCaoXuatNhapDanhSach2, value, selected, false, row, column);
                setFont(UngDungPhongChu.THAN);
                setBorder(new EmptyBorder(0, 5, 0, 5));
                setIcon(null);
                setHorizontalAlignment(column == 2 || (column >= 4 && column <= 7) ? CENTER : LEFT);

                Phieu p = row >= 0 && row < daHienThi.size() ? daHienThi.get(row) : null;
                if (column == 0 && p != null) {
                    setText("");
                    setHorizontalAlignment(CENTER);
                    setIcon(dot(p.trangThai()));
                    setBackground(Color.WHITE);
                    return this;
                }

                if (selected) {
                    setBackground(column == 1 ? new Color(182, 250, 252) : DA_CHON);
                    setForeground(column == 1 ? Color.BLACK : Color.WHITE);
                } else {
                    setBackground(Color.WHITE);
                    setForeground("DA_HUY".equals(p == null ? "" : p.trangThai()) ? Color.RED : Color.BLACK);
                }
                return this;
            }
        });
        tblTuTrucBaoCaoXuatNhapDanhSach.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) openTuTrucVatTuTuyChonBaoCaoXuatNhapTon();
            }
        });
        tblTuTrucBaoCaoXuatNhapDanhSach.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "openOptions");
        tblTuTrucBaoCaoXuatNhapDanhSach.getActionMap().put("openOptions", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { openTuTrucVatTuTuyChonBaoCaoXuatNhapTon(); }
        });
        return tblTuTrucBaoCaoXuatNhapDanhSach;
    }

    // Mở báo cáo các tùy chọn
    private void openTuTrucVatTuTuyChonBaoCaoXuatNhapTon() {
        var opts = new TuTrucTuyChonBaoCaoHopThoai[1];
        opts[0] = new TuTrucTuyChonBaoCaoHopThoai(this, () -> {
            Kho wh = (Kho) cmpTuTrucBaoCaoXuatNhapKho.getSelectedItem();
            String tenKho = wh == null ? "Kho hóa chất" : wh.ten();
            var fmt = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
            String tuChuoi = fmt.format(spinnerDateTime(opts[0].spnTuTrucTuyChonBaoCaoTuBoChonSo));
            String denChuoi = fmt.format(spinnerDateTime(opts[0].spnTuTrucTuyChonBaoCaoDenBoChonSo));
            String grp = "(" + selectedGroupText(opts[0]) + ")";
            new TuTrucBaoCaoXuatNhapTonInHopThoai(this, tenKho, tuChuoi, denChuoi, grp).setVisible(true);
        });
        opts[0].setVisible(true);
    }

    // Xử lý đang chọn nhóm nội dung chữ
    private static String selectedGroupText(TuTrucTuyChonBaoCaoHopThoai o) {
        for (JRadioButton rdoTuTrucBaoCaoXuatNhapLuaChon : new JRadioButton[]{
                o.rdoTuTrucTuyChonBaoCaoKhongNhomDuLieu, o.rdoTuTrucTuyChonBaoCaoLoaiThuocVatTu, o.rdoTuTrucTuyChonBaoCaoPhongLuu, o.rdoTuTrucTuyChonBaoCaoNhaCungCap, o.rdoTuTrucTuyChonBaoCaoNguoiNhap, o.rdoTuTrucTuyChonBaoCaoNguoiXuat, o.rdoTuTrucTuyChonBaoCaoNhomDuocLy
        }) {
            if (rdoTuTrucBaoCaoXuatNhapLuaChon.isSelected()) return rdoTuTrucBaoCaoXuatNhapLuaChon.getText();
        }
        return "Không nhóm dữ liệu";
    }

    // Tải warehouses
    private void loadTuTrucVatTuBaoCaoXuatNhapTonDanhSachKho() {
        var nguCanh = KhamBenhPhienNguCanh.current();
        if (nguCanh == null) return;
        int theHe = ++theHeTaiKho;
        TuTrucVatTuManHinh.async(() -> new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachKhoCapVatTu(nguCanh), items -> {
            if (theHe != theHeTaiKho || !TuTrucVatTuManHinh.current(phienThanhVien)) return;
            dangDoiCacKho = true;
            cmpTuTrucBaoCaoXuatNhapKho.removeAllItems();
            if (items != null) items.forEach(cmpTuTrucBaoCaoXuatNhapKho::addItem);
            dangDoiCacKho = false;
            loadTuTrucVatTuBaoCaoXuatNhapTonPhieu();
        }, err -> {});
    }

    // Tải các phiếu
    private void loadTuTrucVatTuBaoCaoXuatNhapTonPhieu() {
        var nguCanh = KhamBenhPhienNguCanh.current();
        Kho daChon = (Kho) cmpTuTrucBaoCaoXuatNhapKho.getSelectedItem();
        if (nguCanh == null || daChon == null) {
            cacPhieuThanhVien = List.of();
            locTuTrucVatTuBaoCaoXuatNhapTon();
            return;
        }
        int theHe = ++phieuTheHe;
        LocalDateTime tu = spinnerDateTime(spnTuTrucBaoCaoXuatNhapTuNgay);
        LocalDateTime den = spinnerDateTime(spnTuTrucBaoCaoXuatNhapNgayDen);
        TuTrucVatTuManHinh.async(() -> new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachPhieuTuTruc(nguCanh, daChon.id(), tu, den), items -> {
            if (theHe != phieuTheHe || !TuTrucVatTuManHinh.current(phienThanhVien)) return;
            cacPhieuThanhVien = items == null ? List.of() : List.copyOf(items);
            locTuTrucVatTuBaoCaoXuatNhapTon();
        }, err -> {
            if (theHe == phieuTheHe) {
                cacPhieuThanhVien = List.of();
                locTuTrucVatTuBaoCaoXuatNhapTon();
            }
        });
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void locTuTrucVatTuBaoCaoXuatNhapTon() {
        String maQ = TuTrucVatTuManHinh.normalize(txtTuTrucBaoCaoXuatNhapPhieuMa.getText());
        String q = TuTrucVatTuManHinh.normalize(txtTuTrucBaoCaoXuatNhapTimKiem.getText());
        daHienThi = cacPhieuThanhVien.stream()
                .filter(p -> loaiDaChon.isEmpty() || loaiDaChon.equals(p.loai()))
                .filter(p -> daChonKhoaThanhVien.isEmpty() || daChonKhoaThanhVien.equals(p.khoa()))
                .filter(p -> maQ.isEmpty() || TuTrucVatTuManHinh.normalize(p.ma()).contains(maQ))
                .filter(p -> q.isEmpty() || TuTrucVatTuManHinh.normalize(
                        p.ma() + " " + TuTrucVatTuManHinh.status(p) + " " + p.loai() + " " + p.khoa()).contains(q))
                .toList();

        moHinhThanhVien.setRowCount(0);
        for (Phieu p : daHienThi) {
            String created = p.thoiDiemTao() == null ? "" : THOI_GIAN_DINH_DANG.format(p.thoiDiemTao());
            String chiDinh = p.ngayChiDinh() == null ? "" : THOI_GIAN_DINH_DANG.format(p.ngayChiDinh());
            moHinhThanhVien.addRow(new Object[]{
                    p,
                    TuTrucVatTuManHinh.status(p),
                    p.ma(),
                    p.loai(),
                    created,
                    chiDinh,
                    "",
                    "",
                    p.khoa()
            });
        }
        updateTree();
    }

    private record FilterNode(String key, int count, boolean isDept) {
        @Override public String toString() { return key + " (" + count + ")"; }
    }

    // Cập nhật cây danh mục
    private void updateTree() {
        btnTuTrucBaoCaoXuatNhapTatCaPhieu0.setText("Tất Cả Phiếu (" + cacPhieuThanhVien.size() + ")");
        dangDoiCay = true;
        var goc = new DefaultMutableTreeNode("root");
        var nhomLoai = new DefaultMutableTreeNode("Loại Phiếu");
        var nhomKhoa = new DefaultMutableTreeNode("Khoa Lập Phiếu");

        Map<String, Integer> cacLoai = new LinkedHashMap<>();
        Map<String, Integer> depts = new LinkedHashMap<>();
        for (Phieu p : cacPhieuThanhVien) {
            if (p.loai() != null && !p.loai().isBlank()) cacLoai.merge(p.loai(), 1, Integer::sum);
            if (p.khoa() != null && !p.khoa().isBlank()) depts.merge(p.khoa(), 1, Integer::sum);
        }
        cacLoai.forEach((k, v) -> nhomLoai.add(new DefaultMutableTreeNode(new FilterNode(k, v, false))));
        depts.forEach((k, v) -> nhomKhoa.add(new DefaultMutableTreeNode(new FilterNode(k, v, true))));

        goc.add(nhomLoai);
        goc.add(nhomKhoa);
        treTuTrucBaoCaoXuatNhapDanhMuc2.setModel(new DefaultTreeModel(goc));
        for (int i = 0; i < treTuTrucBaoCaoXuatNhapDanhMuc2.getRowCount(); i++) treTuTrucBaoCaoXuatNhapDanhMuc2.expandRow(i);
        dangDoiCay = false;
    }

    // Xuất file CSV
    private void issueTuTrucVatTuBaoCaoXuatNhapTonCsv() {
        JFileChooser fchTuTrucBaoCaoXuatNhapBoChon = new JFileChooser();
        fchTuTrucBaoCaoXuatNhapBoChon.setSelectedFile(new File("bao-cao-xuat-nhap-ton.csv"));
        if (fchTuTrucBaoCaoXuatNhapBoChon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File tep = fchTuTrucBaoCaoXuatNhapBoChon.getSelectedFile();
        try (var boGhi = new OutputStreamWriter(new FileOutputStream(tep), StandardCharsets.UTF_8)) {
            boGhi.write('\ufeff');
            for (int r = -1; r < moHinhThanhVien.getRowCount(); r++) {
                for (int c = 1; c < moHinhThanhVien.getColumnCount(); c++) {
                    if (c > 1) boGhi.write(',');
                    String o2 = String.valueOf(r < 0 ? moHinhThanhVien.getColumnName(c) : moHinhThanhVien.getValueAt(r, c));
                    if (o2.matches("^[=+@\\-].*")) o2 = "'" + o2;
                    boGhi.write('"' + o2.replace("\"", "\"\"") + '"');
                }
                boGhi.write("\r\n");
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Không ghi được tệp CSV.", "Xuất CSV", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Xử lý tool nút
    private static JButton toolBtn(String text, Icon icon, int width) {
        JButton btnTuTrucBaoCaoXuatNhapThaoTac = new JButton(text, icon);
        btnTuTrucBaoCaoXuatNhapThaoTac.setFont(UngDungPhongChu.NHO);
        btnTuTrucBaoCaoXuatNhapThaoTac.setHorizontalTextPosition(SwingConstants.CENTER);
        btnTuTrucBaoCaoXuatNhapThaoTac.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnTuTrucBaoCaoXuatNhapThaoTac.setIconTextGap(2);
        btnTuTrucBaoCaoXuatNhapThaoTac.setPreferredSize(new Dimension(width, 50));
        btnTuTrucBaoCaoXuatNhapThaoTac.setFocusPainted(false);
        btnTuTrucBaoCaoXuatNhapThaoTac.setContentAreaFilled(false);
        btnTuTrucBaoCaoXuatNhapThaoTac.setBorder(new EmptyBorder(2, 4, 2, 4));
        btnTuTrucBaoCaoXuatNhapThaoTac.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btnTuTrucBaoCaoXuatNhapThaoTac;
    }

    // Xử lý ngày thời gian ô tăng giảm số
    private static JSpinner dateTimeSpinner(LocalDateTime dt) {
        Date val = Date.from(dt.atZone(ZoneId.systemDefault()).toInstant());
        JSpinner spnTuTrucBaoCaoXuatNhapS2 = new JSpinner(new SpinnerDateModel(val, null, null, Calendar.MINUTE));
        spnTuTrucBaoCaoXuatNhapS2.setEditor(new JSpinner.DateEditor(spnTuTrucBaoCaoXuatNhapS2, "HH:mm dd/MM/yyyy"));
        spnTuTrucBaoCaoXuatNhapS2.setFont(UngDungPhongChu.NHO);
        return spnTuTrucBaoCaoXuatNhapS2;
    }

    // Xử lý ô tăng giảm số ngày thời gian
    private static LocalDateTime spinnerDateTime(JSpinner spnTuTrucBaoCaoXuatNhapS) {
        return ((Date) spnTuTrucBaoCaoXuatNhapS.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    // Xử lý dot
    private static Icon dot(String status) {
        return new Icon() {
            @Override public int getIconWidth() { return 12; }
            @Override public int getIconHeight() { return 12; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D banSao = (Graphics2D) g.create();
                banSao.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                banSao.setColor(switch (status == null ? "" : status) {
                    case "DA_XUAT" -> new Color(0, 128, 0);
                    case "CHO_DUYET", "TAM" -> new Color(244, 170, 20);
                    case "DA_HUY", "TU_CHOI" -> Color.GRAY;
                    default -> new Color(185, 0, 0);
                });
                banSao.fillOval(x, y, 12, 12);
                banSao.dispose();
            }
        };
    }
}
