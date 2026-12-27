package vn.clinicmanagement.desktop.modules.cabinet.dialogs;
import vn.clinicmanagement.desktop.modules.cabinet.components.TuTrucThanhCongCu;
import vn.clinicmanagement.desktop.modules.cabinet.TuTrucVatTuManHinh;

import vn.clinicmanagement.application.cabinet.handler.TuTrucVatTuHandler;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.GiaoDichTon;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.Kho;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.Lo;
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
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/**
 * Cửa sổ "Lịch Sử Nhập Xuất" mở từ menu chuột phải trên một dòng vật tư trong kho tủ trực.
 */
public final class TuTrucLichSuNhapXuatHopThoai extends JDialog {
    private static final Color LUOI = new Color(207, 210, 215);
    private static final Color DA_CHON = new Color(0, 145, 255);
    private static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter THOI_GIAN_DINH_DANG = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final DecimalFormat DINH_DANG_SO = createNumFormat();

    private static final String[] CAC_COT = {
            "ID", "Số Phiếu", "Thời Gian", "Loại", "Số Lượng",
            "Đơn Giá", "Số Lô", "HSD", "SĐK", "Người Thực Hiện", "Mã BN"
    };
    private static final int[] COT_CAC_DO_RONG = {60, 85, 130, 55, 75, 75, 75, 90, 75, 140, 85};

    public record LichSuDong(
            String id, String ticketCode, LocalDateTime time, String direction,
            BigDecimal quantity, BigDecimal unitPrice, String batch, LocalDate expiry,
            String registrationNo, String performer, String patientCode,
            String groupType, String department
    ) {}

    final JComboBox<Kho> cmpTuTrucLichSuNhapXuatTuTruc = new JComboBox<>();
    final JSpinner spnTuTrucLichSuNhapXuatTuNgay;
    final JSpinner spnTuTrucLichSuNhapXuatNgayDen;
    final JButton btnTuTrucLichSuNhapXuatTatCaThuocVatTu = new JButton("Tất Cả Thuốc, Vật Tư (0)");
    final JTree treTuTrucLichSuNhapXuatDanhMuc2 = new JTree(new DefaultMutableTreeNode("root"));
    final JTextField txtTuTrucLichSuNhapXuatTimKiem = new JTextField() {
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
    final JTable tblTuTrucLichSuNhapXuat;
    private final JLabel lblTuTrucLichSuNhapXuatTongHop = new JLabel();

    private final ITuTrucRepository duLieuThanhVien;
    private final Lo dichPhanTuThanhVien;
    private final List<LichSuDong> cacDongTatCaThanhVien = new ArrayList<>();
    private List<LichSuDong> daHienThi = List.of();
    private String nhomDaChon = "";
    private boolean dangDoiCay;
    private int taiTheHe;

    public TuTrucLichSuNhapXuatHopThoai(Window owner, Lo item, List<Kho> cabinetList, Kho selectedCabinet) {
        this(owner, null, item, cabinetList, selectedCabinet);
    }

    public TuTrucLichSuNhapXuatHopThoai(Window owner, ITuTrucRepository data, Lo item, List<Kho> cabinetList, Kho selectedCabinet) {
        super(owner, buildTitle(item), ModalityType.MODELESS);
        this.duLieuThanhVien = data;
        this.dichPhanTuThanhVien = item;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1180, 680);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);

        LocalDate hienTai = LocalDate.now();
        spnTuTrucLichSuNhapXuatTuNgay = dateSpinner(hienTai.withDayOfYear(1));
        spnTuTrucLichSuNhapXuatNgayDen = dateSpinner(hienTai.withMonth(12).withDayOfMonth(31));

        add(buildToolbar(), BorderLayout.NORTH);

        JPanel pnlTuTrucLichSuNhapXuatTrai3 = buildLeftPanel(cabinetList, selectedCabinet);
        JPanel pnlTuTrucLichSuNhapXuatPhai = new JPanel(new BorderLayout());
        pnlTuTrucLichSuNhapXuatPhai.setBackground(Color.WHITE);

        JPanel pnlTuTrucLichSuNhapXuatTimKiem = new JPanel(new BorderLayout());
        pnlTuTrucLichSuNhapXuatTimKiem.setPreferredSize(new Dimension(100, 28));
        txtTuTrucLichSuNhapXuatTimKiem.setName("tuTrucLichSuTimNhanh");
        txtTuTrucLichSuNhapXuatTimKiem.setFont(UngDungPhongChu.THAN);
        txtTuTrucLichSuNhapXuatTimKiem.setBackground(new Color(255, 255, 193));
        txtTuTrucLichSuNhapXuatTimKiem.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(172, 172, 151)),
                new EmptyBorder(0, 6, 0, 4)));
        JButton btnTuTrucLichSuNhapXuatTim = new JButton(TuTrucThanhCongCu.scaled(NhaThuocBieuTuong.createSearchIcon(), 16));
        btnTuTrucLichSuNhapXuatTim.setPreferredSize(new Dimension(28, 26));
        btnTuTrucLichSuNhapXuatTim.addActionListener(e -> locTuTrucVatTuLichSuNhapXuat());
        pnlTuTrucLichSuNhapXuatTimKiem.add(txtTuTrucLichSuNhapXuatTimKiem, BorderLayout.CENTER);
        pnlTuTrucLichSuNhapXuatTimKiem.add(btnTuTrucLichSuNhapXuatTim, BorderLayout.EAST);
        pnlTuTrucLichSuNhapXuatPhai.add(pnlTuTrucLichSuNhapXuatTimKiem, BorderLayout.NORTH);

        tblTuTrucLichSuNhapXuat = buildTable();
        JScrollPane scrTuTrucLichSuNhapXuatCuon = new JScrollPane(tblTuTrucLichSuNhapXuat,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrTuTrucLichSuNhapXuatCuon.setColumnHeaderView(tblTuTrucLichSuNhapXuat.getTableHeader());
        scrTuTrucLichSuNhapXuatCuon.setBorder(BorderFactory.createLineBorder(LUOI));
        scrTuTrucLichSuNhapXuatCuon.getViewport().setBackground(Color.WHITE);
        pnlTuTrucLichSuNhapXuatPhai.add(scrTuTrucLichSuNhapXuatCuon, BorderLayout.CENTER);

        JSplitPane splTuTrucLichSuNhapXuatTach = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, pnlTuTrucLichSuNhapXuatTrai3, pnlTuTrucLichSuNhapXuatPhai);
        splTuTrucLichSuNhapXuatTach.setBorder(null);
        splTuTrucLichSuNhapXuatTach.setDividerSize(3);
        splTuTrucLichSuNhapXuatTach.setContinuousLayout(true);
        splTuTrucLichSuNhapXuatTach.setDividerLocation(230);
        add(splTuTrucLichSuNhapXuatTach, BorderLayout.CENTER);

        JPanel pnlTuTrucLichSuNhapXuatTrangThai = new JPanel(new BorderLayout());
        pnlTuTrucLichSuNhapXuatTrangThai.setBackground(new Color(245, 245, 245));
        pnlTuTrucLichSuNhapXuatTrangThai.setBorder(new MatteBorder(1, 0, 0, 0, LUOI));
        lblTuTrucLichSuNhapXuatTongHop.setFont(UngDungPhongChu.NHO);
        lblTuTrucLichSuNhapXuatTongHop.setForeground(new Color(0, 51, 153));
        lblTuTrucLichSuNhapXuatTongHop.setBorder(new EmptyBorder(4, 8, 4, 8));
        pnlTuTrucLichSuNhapXuatTrangThai.add(lblTuTrucLichSuNhapXuatTongHop, BorderLayout.WEST);
        add(pnlTuTrucLichSuNhapXuatTrangThai, BorderLayout.SOUTH);

        txtTuTrucLichSuNhapXuatTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            // Cập nhật giao diện khi thêm chữ vào ô nhập
            public void insertUpdate(DocumentEvent e) { locTuTrucVatTuLichSuNhapXuat(); }
            // Cập nhật giao diện khi xóa chữ trong ô nhập
            public void removeUpdate(DocumentEvent e) { locTuTrucVatTuLichSuNhapXuat(); }
            // Cập nhật giao diện khi nội dung ô nhập thay đổi
            public void changedUpdate(DocumentEvent e) { locTuTrucVatTuLichSuNhapXuat(); }
        });

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("control F"), "find");
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("meta F"), "find");
        getRootPane().getActionMap().put("find", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            public void actionPerformed(ActionEvent e) {
                txtTuTrucLichSuNhapXuatTimKiem.requestFocusInWindow();
                txtTuTrucLichSuNhapXuatTimKiem.selectAll();
            }
        });

        locTuTrucVatTuLichSuNhapXuat();
        loadTuTrucVatTuLichSuNhapXuat();
    }

    // Tải lịch sử
    private void loadTuTrucVatTuLichSuNhapXuat() {
        if (duLieuThanhVien == null) return;
        var nguCanh = KhamBenhPhienNguCanh.current();
        Kho tuTruc = (Kho) cmpTuTrucLichSuNhapXuatTuTruc.getSelectedItem();
        if (nguCanh == null || tuTruc == null) return;
        int theHe = ++taiTheHe;
        LocalDate tu = spinnerDate(spnTuTrucLichSuNhapXuatTuNgay);
        LocalDate den = spinnerDate(spnTuTrucLichSuNhapXuatNgayDen);
        TuTrucVatTuManHinh.async(
                () -> new TuTrucVatTuHandler(duLieuThanhVien).getBaoCaoXuatNhapTonTheoKy(nguCanh, tuTruc.id(), tu.atStartOfDay(), den.atTime(23, 59, 59)),
                report -> {
                    if (theHe != taiTheHe || !isDisplayable()) return;
                    cacDongTatCaThanhVien.clear();
                    if (report != null && report.giaoDich() != null) {
                        int idx = 1;
                        for (GiaoDichTon giaoDich : report.giaoDich()) {
                            if (dichPhanTuThanhVien != null && dichPhanTuThanhVien.ma() != null
                                    && !dichPhanTuThanhVien.ma().equals(giaoDich.ma())) {
                                continue;
                            }
                            boolean isIn = giaoDich.chenhLech() != null && giaoDich.chenhLech().signum() >= 0;
                            BigDecimal qty = giaoDich.chenhLech() == null ? BigDecimal.ZERO : giaoDich.chenhLech().abs();
                            cacDongTatCaThanhVien.add(new LichSuDong(
                                    String.valueOf(idx++),
                                    Objects.toString(giaoDich.maChungTu(), ""),
                                    giaoDich.thoiDiemPhatSinh(),
                                    isIn ? "Nhập" : "Xuất",
                                    qty,
                                    null,
                                    Objects.toString(giaoDich.lo(), ""),
                                    null,
                                    "",
                                    "",
                                    "",
                                    Objects.toString(giaoDich.loaiGiaoDich(), ""),
                                    tuTruc.ten()));
                        }
                    }
                    locTuTrucVatTuLichSuNhapXuat();
                },
                err -> {});
    }

    // Dựng tiêu đề
    private static String buildTitle(Lo item) {
        if (item == null) return "Lịch Sử Nhập Xuất";
        String ma = item.ma() == null ? "" : item.ma();
        String ten = item.ten() == null ? "" : item.ten();
        return "Lịch Sử Nhập Xuất - " + ma + " - " + ten;
    }

    // Dựng thanh công cụ
    private JPanel buildToolbar() {
        JPanel pnlTuTrucLichSuNhapXuatKhung = new JPanel(new BorderLayout());
        pnlTuTrucLichSuNhapXuatKhung.setBackground(new Color(248, 248, 248));
        pnlTuTrucLichSuNhapXuatKhung.setBorder(new MatteBorder(0, 0, 1, 0, LUOI));
        pnlTuTrucLichSuNhapXuatKhung.setPreferredSize(new Dimension(100, 54));

        JPanel pnlTuTrucLichSuNhapXuatTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        pnlTuTrucLichSuNhapXuatTrai.setOpaque(false);

        JButton btnTuTrucLichSuNhapXuatThaoTac = new JButton(TuTrucThanhCongCu.scaled(NhaThuocBieuTuong.createMenuIcon(), 22));
        btnTuTrucLichSuNhapXuatThaoTac.setPreferredSize(new Dimension(38, 44));
        btnTuTrucLichSuNhapXuatThaoTac.setFocusPainted(false);
        btnTuTrucLichSuNhapXuatThaoTac.setContentAreaFilled(false);
        btnTuTrucLichSuNhapXuatThaoTac.setBorder(new EmptyBorder(2, 4, 2, 4));
        btnTuTrucLichSuNhapXuatThaoTac.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JPopupMenu pumTuTrucLichSuNhapXuatHeThong = new JPopupMenu();
        JMenuItem mniTuTrucLichSuNhapXuatLamMoi = new JMenuItem("Làm mới");
        mniTuTrucLichSuNhapXuatLamMoi.setFont(UngDungPhongChu.THAN);
        mniTuTrucLichSuNhapXuatLamMoi.addActionListener(e -> locTuTrucVatTuLichSuNhapXuat());
        JMenuItem mniTuTrucLichSuNhapXuatXuatCSV = new JMenuItem("Xuất CSV");
        mniTuTrucLichSuNhapXuatXuatCSV.setFont(UngDungPhongChu.THAN);
        mniTuTrucLichSuNhapXuatXuatCSV.addActionListener(e -> issueTuTrucVatTuLichSuNhapXuatCsv());
        JMenuItem mniTuTrucLichSuNhapXuatDong = new JMenuItem("Đóng");
        mniTuTrucLichSuNhapXuatDong.setFont(UngDungPhongChu.THAN);
        mniTuTrucLichSuNhapXuatDong.addActionListener(e -> dispose());
        pumTuTrucLichSuNhapXuatHeThong.add(mniTuTrucLichSuNhapXuatLamMoi);
        pumTuTrucLichSuNhapXuatHeThong.add(mniTuTrucLichSuNhapXuatXuatCSV);
        pumTuTrucLichSuNhapXuatHeThong.addSeparator();
        pumTuTrucLichSuNhapXuatHeThong.add(mniTuTrucLichSuNhapXuatDong);
        btnTuTrucLichSuNhapXuatThaoTac.addActionListener(e -> pumTuTrucLichSuNhapXuatHeThong.show(btnTuTrucLichSuNhapXuatThaoTac, 0, btnTuTrucLichSuNhapXuatThaoTac.getHeight()));

        JButton btnTuTrucLichSuNhapXuatLamMoi = new JButton("Làm Mới", refreshIcon(20));
        btnTuTrucLichSuNhapXuatLamMoi.setFont(UngDungPhongChu.NHO);
        btnTuTrucLichSuNhapXuatLamMoi.setHorizontalTextPosition(SwingConstants.CENTER);
        btnTuTrucLichSuNhapXuatLamMoi.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnTuTrucLichSuNhapXuatLamMoi.setIconTextGap(2);
        btnTuTrucLichSuNhapXuatLamMoi.setPreferredSize(new Dimension(62, 44));
        btnTuTrucLichSuNhapXuatLamMoi.setFocusPainted(false);
        btnTuTrucLichSuNhapXuatLamMoi.setContentAreaFilled(false);
        btnTuTrucLichSuNhapXuatLamMoi.setBorder(new EmptyBorder(2, 4, 2, 4));
        btnTuTrucLichSuNhapXuatLamMoi.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnTuTrucLichSuNhapXuatLamMoi.addActionListener(e -> locTuTrucVatTuLichSuNhapXuat());

        JSeparator sepTuTrucLichSuNhapXuatSep = new JSeparator(SwingConstants.VERTICAL);
        sepTuTrucLichSuNhapXuatSep.setPreferredSize(new Dimension(2, 36));

        JButton btnTuTrucLichSuNhapXuatBaoCao = new JButton("Báo Cáo ▾",
                TuTrucThanhCongCu.scaled(NhaThuocBieuTuong.createReportIcon(), 20));
        btnTuTrucLichSuNhapXuatBaoCao.setFont(UngDungPhongChu.THAN);
        btnTuTrucLichSuNhapXuatBaoCao.setPreferredSize(new Dimension(106, 40));
        btnTuTrucLichSuNhapXuatBaoCao.setFocusPainted(false);
        btnTuTrucLichSuNhapXuatBaoCao.setContentAreaFilled(false);
        btnTuTrucLichSuNhapXuatBaoCao.setBorder(new EmptyBorder(2, 4, 2, 4));
        btnTuTrucLichSuNhapXuatBaoCao.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JPopupMenu pumTuTrucLichSuNhapXuatBaoCao = new JPopupMenu();
        JMenuItem mniTuTrucLichSuNhapXuatTrongLichSuNhapXuat = new JMenuItem("In lịch sử nhập xuất");
        mniTuTrucLichSuNhapXuatTrongLichSuNhapXuat.setFont(UngDungPhongChu.THAN);
        mniTuTrucLichSuNhapXuatTrongLichSuNhapXuat.addActionListener(e -> {
            try { vn.clinicmanagement.desktop.modules.print.inventory.tutruc.InBangTuTruc.printBangTuTruc(tblTuTrucLichSuNhapXuat); }
            catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Không in được danh sách.", "In", JOptionPane.WARNING_MESSAGE);
            }
        });
        JMenuItem mniTuTrucLichSuNhapXuatXuatDanhSachCSV = new JMenuItem("Xuất danh sách CSV");
        mniTuTrucLichSuNhapXuatXuatDanhSachCSV.setFont(UngDungPhongChu.THAN);
        mniTuTrucLichSuNhapXuatXuatDanhSachCSV.addActionListener(e -> issueTuTrucVatTuLichSuNhapXuatCsv());
        pumTuTrucLichSuNhapXuatBaoCao.add(mniTuTrucLichSuNhapXuatTrongLichSuNhapXuat);
        pumTuTrucLichSuNhapXuatBaoCao.add(mniTuTrucLichSuNhapXuatXuatDanhSachCSV);
        btnTuTrucLichSuNhapXuatBaoCao.addActionListener(e -> pumTuTrucLichSuNhapXuatBaoCao.show(btnTuTrucLichSuNhapXuatBaoCao, 0, btnTuTrucLichSuNhapXuatBaoCao.getHeight()));

        JLabel lblTuTrucLichSuNhapXuatTuNgay = new JLabel("Từ ngày");
        lblTuTrucLichSuNhapXuatTuNgay.setFont(UngDungPhongChu.THAN);
        spnTuTrucLichSuNhapXuatTuNgay.setPreferredSize(new Dimension(112, 26));
        spnTuTrucLichSuNhapXuatTuNgay.addChangeListener(e -> locTuTrucVatTuLichSuNhapXuat());

        JLabel lblTuTrucLichSuNhapXuatDenNgay = new JLabel("Đến ngày");
        lblTuTrucLichSuNhapXuatDenNgay.setFont(UngDungPhongChu.THAN);
        spnTuTrucLichSuNhapXuatNgayDen.setPreferredSize(new Dimension(112, 26));
        spnTuTrucLichSuNhapXuatNgayDen.addChangeListener(e -> locTuTrucVatTuLichSuNhapXuat());

        pnlTuTrucLichSuNhapXuatTrai.add(btnTuTrucLichSuNhapXuatThaoTac);
        pnlTuTrucLichSuNhapXuatTrai.add(btnTuTrucLichSuNhapXuatLamMoi);
        pnlTuTrucLichSuNhapXuatTrai.add(sepTuTrucLichSuNhapXuatSep);
        pnlTuTrucLichSuNhapXuatTrai.add(btnTuTrucLichSuNhapXuatBaoCao);
        pnlTuTrucLichSuNhapXuatTrai.add(lblTuTrucLichSuNhapXuatTuNgay);
        pnlTuTrucLichSuNhapXuatTrai.add(spnTuTrucLichSuNhapXuatTuNgay);
        pnlTuTrucLichSuNhapXuatTrai.add(lblTuTrucLichSuNhapXuatDenNgay);
        pnlTuTrucLichSuNhapXuatTrai.add(spnTuTrucLichSuNhapXuatNgayDen);

        pnlTuTrucLichSuNhapXuatKhung.add(pnlTuTrucLichSuNhapXuatTrai, BorderLayout.WEST);

        JLabel lblTuTrucLichSuNhapXuatXuat = new JLabel("LỊCH SỬ NHẬP XUẤT");
        lblTuTrucLichSuNhapXuatXuat.setFont(UngDungPhongChu.TIEU_DE_THANH_VIEN);
        lblTuTrucLichSuNhapXuatXuat.setForeground(new Color(175, 0, 0));
        lblTuTrucLichSuNhapXuatXuat.setBorder(new EmptyBorder(0, 8, 0, 16));
        pnlTuTrucLichSuNhapXuatKhung.add(lblTuTrucLichSuNhapXuatXuat, BorderLayout.EAST);

        return pnlTuTrucLichSuNhapXuatKhung;
    }

    // Dựng bên trái khung
    private JPanel buildLeftPanel(List<Kho> cabinetList, Kho selectedCabinet) {
        JPanel pnlTuTrucLichSuNhapXuatTrai2 = new JPanel(new BorderLayout());
        pnlTuTrucLichSuNhapXuatTrai2.setBackground(Color.WHITE);
        pnlTuTrucLichSuNhapXuatTrai2.setMinimumSize(new Dimension(180, 0));

        if (cabinetList != null) {
            cabinetList.forEach(cmpTuTrucLichSuNhapXuatTuTruc::addItem);
            if (selectedCabinet != null) cmpTuTrucLichSuNhapXuatTuTruc.setSelectedItem(selectedCabinet);
        }
        cmpTuTrucLichSuNhapXuatTuTruc.setFont(UngDungPhongChu.TU_TRUC_TEN_TU);
        cmpTuTrucLichSuNhapXuatTuTruc.setForeground(Color.RED);
        cmpTuTrucLichSuNhapXuatTuTruc.setBackground(Color.WHITE);
        cmpTuTrucLichSuNhapXuatTuTruc.setPreferredSize(new Dimension(230, 28));
        cmpTuTrucLichSuNhapXuatTuTruc.setRenderer(new DefaultListCellRenderer() {
            // Hiển thị từng dòng trong danh sách
            @Override
            public Component getListCellRendererComponent(JList<?> lstTuTrucLichSuNhapXuatDanhSach, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(lstTuTrucLichSuNhapXuatDanhSach, value, index, selected, focus);
                if (value == null) setText("(Chọn tủ trực)");
                setForeground(selected ? Color.WHITE : Color.RED);
                return this;
            }
        });
        pnlTuTrucLichSuNhapXuatTrai2.add(cmpTuTrucLichSuNhapXuatTuTruc, BorderLayout.NORTH);

        JPanel pnlTuTrucLichSuNhapXuatVung = new JPanel(new BorderLayout());
        pnlTuTrucLichSuNhapXuatVung.setBackground(Color.WHITE);

        btnTuTrucLichSuNhapXuatTatCaThuocVatTu.setFont(UngDungPhongChu.TU_TRUC_DAM);
        btnTuTrucLichSuNhapXuatTatCaThuocVatTu.setHorizontalAlignment(SwingConstants.LEFT);
        btnTuTrucLichSuNhapXuatTatCaThuocVatTu.setBorder(new EmptyBorder(2, 8, 2, 4));
        btnTuTrucLichSuNhapXuatTatCaThuocVatTu.setPreferredSize(new Dimension(230, 24));
        btnTuTrucLichSuNhapXuatTatCaThuocVatTu.setBackground(DA_CHON);
        btnTuTrucLichSuNhapXuatTatCaThuocVatTu.setForeground(Color.WHITE);
        btnTuTrucLichSuNhapXuatTatCaThuocVatTu.setOpaque(true);
        btnTuTrucLichSuNhapXuatTatCaThuocVatTu.setFocusPainted(false);
        btnTuTrucLichSuNhapXuatTatCaThuocVatTu.addActionListener(e -> {
            nhomDaChon = "";
            treTuTrucLichSuNhapXuatDanhMuc2.clearSelection();
            btnTuTrucLichSuNhapXuatTatCaThuocVatTu.setBackground(DA_CHON);
            btnTuTrucLichSuNhapXuatTatCaThuocVatTu.setForeground(Color.WHITE);
            locTuTrucVatTuLichSuNhapXuat();
        });
        pnlTuTrucLichSuNhapXuatVung.add(btnTuTrucLichSuNhapXuatTatCaThuocVatTu, BorderLayout.NORTH);

        treTuTrucLichSuNhapXuatDanhMuc2.setRootVisible(false);
        treTuTrucLichSuNhapXuatDanhMuc2.setShowsRootHandles(true);
        treTuTrucLichSuNhapXuatDanhMuc2.setRowHeight(22);
        treTuTrucLichSuNhapXuatDanhMuc2.setFont(UngDungPhongChu.TU_TRUC_DAM);
        treTuTrucLichSuNhapXuatDanhMuc2.setBackground(Color.WHITE);
        treTuTrucLichSuNhapXuatDanhMuc2.putClientProperty("JTree.lineStyle", "Angled");
        if (treTuTrucLichSuNhapXuatDanhMuc2.getUI() instanceof javax.swing.plaf.basic.BasicTreeUI ui) {
            ui.setExpandedIcon(NhaThuocBieuTuong.createMinusBoxIcon());
            ui.setLeftChildIndent(10);
            ui.setRightChildIndent(16);
        }
        treTuTrucLichSuNhapXuatDanhMuc2.setCellRenderer(new DefaultTreeCellRenderer() {
            // Hiển thị từng mục trên cây danh mục
            @Override
            public Component getTreeCellRendererComponent(JTree treTuTrucLichSuNhapXuatDanhMuc, Object value, boolean selected,
                                                          boolean expanded, boolean leaf, int row, boolean focus) {
                super.getTreeCellRendererComponent(treTuTrucLichSuNhapXuatDanhMuc, value, selected, expanded, leaf, row, focus);
                setLeafIcon(null);
                setClosedIcon(null);
                setOpenIcon(null);
                setFont(UngDungPhongChu.TU_TRUC_DAM);
                setTextSelectionColor(Color.WHITE);
                setBackgroundSelectionColor(DA_CHON);
                return this;
            }
        });
        treTuTrucLichSuNhapXuatDanhMuc2.addTreeSelectionListener(e -> {
            if (dangDoiCay) return;
            var nutCay = (DefaultMutableTreeNode) treTuTrucLichSuNhapXuatDanhMuc2.getLastSelectedPathComponent();
            if (nutCay != null && nutCay.getUserObject() instanceof GroupNode gn) {
                nhomDaChon = gn.key();
                btnTuTrucLichSuNhapXuatTatCaThuocVatTu.setBackground(Color.WHITE);
                btnTuTrucLichSuNhapXuatTatCaThuocVatTu.setForeground(Color.BLACK);
                locTuTrucVatTuLichSuNhapXuat();
            }
        });

        JScrollPane scrTuTrucLichSuNhapXuatCay = new JScrollPane(treTuTrucLichSuNhapXuatDanhMuc2);
        scrTuTrucLichSuNhapXuatCay.setBorder(null);
        pnlTuTrucLichSuNhapXuatVung.add(scrTuTrucLichSuNhapXuatCay, BorderLayout.CENTER);
        pnlTuTrucLichSuNhapXuatTrai2.add(pnlTuTrucLichSuNhapXuatVung, BorderLayout.CENTER);
        return pnlTuTrucLichSuNhapXuatTrai2;
    }

    // Dựng bảng
    private JTable buildTable() {
        JTable tblTuTrucLichSuNhapXuatDanhSach = new JTable(moHinhThanhVien) {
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
        tblTuTrucLichSuNhapXuatDanhSach.setRowHeight(24);
        tblTuTrucLichSuNhapXuatDanhSach.setFont(UngDungPhongChu.THAN);
        tblTuTrucLichSuNhapXuatDanhSach.setGridColor(LUOI);
        tblTuTrucLichSuNhapXuatDanhSach.setShowGrid(true);
        tblTuTrucLichSuNhapXuatDanhSach.setIntercellSpacing(new Dimension(1, 1));
        tblTuTrucLichSuNhapXuatDanhSach.setFillsViewportHeight(true);
        tblTuTrucLichSuNhapXuatDanhSach.setBackground(Color.WHITE);
        tblTuTrucLichSuNhapXuatDanhSach.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblTuTrucLichSuNhapXuatDanhSach.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        tblTuTrucLichSuNhapXuatDanhSach.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        tblTuTrucLichSuNhapXuatDanhSach.getTableHeader().setPreferredSize(new Dimension(100, 28));
        tblTuTrucLichSuNhapXuatDanhSach.getTableHeader().setReorderingAllowed(false);
        tblTuTrucLichSuNhapXuatDanhSach.getTableHeader().setBackground(new Color(250, 250, 250));

        for (int i = 0; i < COT_CAC_DO_RONG.length; i++) {
            var col = tblTuTrucLichSuNhapXuatDanhSach.getColumnModel().getColumn(i);
            col.setPreferredWidth(COT_CAC_DO_RONG[i]);
            col.setWidth(COT_CAC_DO_RONG[i]);
        }

        tblTuTrucLichSuNhapXuatDanhSach.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblTuTrucLichSuNhapXuatDanhSach2, Object value, boolean selected,
                                                           boolean focus, int row, int column) {
                super.getTableCellRendererComponent(tblTuTrucLichSuNhapXuatDanhSach2, value, selected, false, row, column);
                setFont(UngDungPhongChu.THAN);
                setBorder(new EmptyBorder(0, 5, 0, 5));
                if (column == 0 || column == 1 || column == 2 || column == 3 || column == 6 || column == 7 || column == 8 || column == 10) {
                    setHorizontalAlignment(CENTER);
                } else if (column == 4 || column == 5) {
                    setHorizontalAlignment(RIGHT);
                } else {
                    setHorizontalAlignment(LEFT);
                }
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
        return tblTuTrucLichSuNhapXuatDanhSach;
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void locTuTrucVatTuLichSuNhapXuat() {
        String q = TuTrucVatTuManHinh.normalize(txtTuTrucLichSuNhapXuatTimKiem.getText());
        LocalDate tu = spinnerDate(spnTuTrucLichSuNhapXuatTuNgay);
        LocalDate den = spinnerDate(spnTuTrucLichSuNhapXuatNgayDen);

        daHienThi = cacDongTatCaThanhVien.stream()
                .filter(r -> r.time() == null || (!r.time().toLocalDate().isBefore(tu) && !r.time().toLocalDate().isAfter(den)))
                .filter(r -> nhomDaChon.isEmpty() || nhomDaChon.equals(r.groupType()) || nhomDaChon.equals(r.department()))
                .filter(r -> q.isEmpty() || TuTrucVatTuManHinh.normalize(
                        r.id() + " " + r.ticketCode() + " " + r.direction() + " "
                                + r.batch() + " " + r.registrationNo() + " " + r.performer() + " " + r.patientCode())
                        .contains(q))
                .toList();

        moHinhThanhVien.setRowCount(0);
        BigDecimal tongIn = BigDecimal.ZERO;
        BigDecimal tongDauRa = BigDecimal.ZERO;
        for (LichSuDong r : daHienThi) {
            moHinhThanhVien.addRow(new Object[]{
                    r.id(),
                    r.ticketCode(),
                    r.time() == null ? "" : THOI_GIAN_DINH_DANG.format(r.time()),
                    r.direction(),
                    r.quantity() == null ? "" : DINH_DANG_SO.format(r.quantity()),
                    r.unitPrice() == null ? "" : DINH_DANG_SO.format(r.unitPrice()),
                    r.batch(),
                    r.expiry() == null ? "" : NGAY_DINH_DANG.format(r.expiry()),
                    r.registrationNo(),
                    r.performer(),
                    r.patientCode()
            });
            if ("Nhập".equals(r.direction()) && r.quantity() != null) tongIn = tongIn.add(r.quantity());
            if ("Xuất".equals(r.direction()) && r.quantity() != null) tongDauRa = tongDauRa.add(r.quantity());
        }
        lblTuTrucLichSuNhapXuatTongHop.setText("<html>Tổng số lượng nhập: <b>" + DINH_DANG_SO.format(tongIn)
                + "</b> &nbsp;&nbsp;|&nbsp;&nbsp; Tổng số lượng xuất: <b>" + DINH_DANG_SO.format(tongDauRa) + "</b></html>");
        updateTree();
    }

    private record GroupNode(String key, int count) {
        @Override public String toString() { return key + " (" + count + ")"; }
    }

    // Cập nhật cây danh mục
    private void updateTree() {
        int tongCacBanGhi = cacDongTatCaThanhVien.size();
        btnTuTrucLichSuNhapXuatTatCaThuocVatTu.setText("Tất Cả Thuốc, Vật Tư (" + tongCacBanGhi + ")");
        dangDoiCay = true;
        var goc = new DefaultMutableTreeNode("root");
        Map<String, Integer> cacNhom = new LinkedHashMap<>();
        for (LichSuDong r : cacDongTatCaThanhVien) {
            if (r.groupType() != null && !r.groupType().isBlank()) cacNhom.merge(r.groupType(), 1, Integer::sum);
            if (r.department() != null && !r.department().isBlank()) cacNhom.merge(r.department(), 1, Integer::sum);
        }
        for (var e : cacNhom.entrySet()) {
            goc.add(new DefaultMutableTreeNode(new GroupNode(e.getKey(), e.getValue())));
        }
        treTuTrucLichSuNhapXuatDanhMuc2.setModel(new DefaultTreeModel(goc));
        dangDoiCay = false;
    }

    // Xuất file CSV
    private void issueTuTrucVatTuLichSuNhapXuatCsv() {
        JFileChooser fchTuTrucLichSuNhapXuatBoChon = new JFileChooser();
        fchTuTrucLichSuNhapXuatBoChon.setSelectedFile(new File("lich-su-nhap-xuat.csv"));
        if (fchTuTrucLichSuNhapXuatBoChon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File tep = fchTuTrucLichSuNhapXuatBoChon.getSelectedFile();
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

    // Xử lý ngày ô tăng giảm số
    private static JSpinner dateSpinner(LocalDate date) {
        Date giaTri = Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
        JSpinner spnTuTrucLichSuNhapXuatS2 = new JSpinner(new SpinnerDateModel(giaTri, null, null, Calendar.DAY_OF_MONTH));
        spnTuTrucLichSuNhapXuatS2.setEditor(new JSpinner.DateEditor(spnTuTrucLichSuNhapXuatS2, "dd/MM/yyyy"));
        spnTuTrucLichSuNhapXuatS2.setFont(UngDungPhongChu.THAN);
        return spnTuTrucLichSuNhapXuatS2;
    }

    // Xử lý ô tăng giảm số ngày
    private static LocalDate spinnerDate(JSpinner spnTuTrucLichSuNhapXuatS) {
        return ((Date) spnTuTrucLichSuNhapXuatS.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    // Tạo num format
    private static DecimalFormat createNumFormat() {
        DecimalFormatSymbols sym = new DecimalFormatSymbols(Locale.forLanguageTag("vi-VN"));
        return new DecimalFormat("#,##0.####", sym);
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
