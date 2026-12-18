package vn.clinicmanagement.desktop.modules.print.inventory.nhathuoc;

import vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro;



import vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort.XuatNhapTonPrintData;
import vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort.XuatNhapTonPrintRow;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.File;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Màn hình xem trước bản in toàn màn hình cho "Báo Cáo Xuất Nhập Tồn"
 * ([50004] - TH_005_BaoCaoNhapXuatTonThuoc.xls).
 */
public final class BaoCaoXuatNhapTonThuocInHopThoai extends JDialog {
    private static final String TIEU_DE = "Báo cáo xuất nhập tồn thuốc";

    private static final DecimalFormat TIEN_DINH_DANG = new DecimalFormat("#,##0");
    private static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final Color LIEN_KET_XANH_DUONG = new Color(0, 78, 178);

    private static final String[] CAC_COT_DU_LIEU = {
            "Nhóm", "Mã thuốc", "Tên thuốc", "Hàm lượng", "Hoạt chất", "Đơn vị tính", "Hạn sử dụng",
            "Giá nhập", "Giá xuất", "Tồn đầu SL", "Tồn đầu TT", "Nhập SL", "Nhập TT",
            "Xuất SL", "Xuất TT", "Tồn SL", "Tồn TT"
    };

    private final XuatNhapTonPrintData inDuLieuThanhVien;
    private final LocalDateTime tuThanhVien;
    private final LocalDateTime denThanhVien;
    private final DefaultTableModel moHinhDuLieu;
    private final JTable tblInKhoBaoCaoXuatNhapDuLieu;
    private final JPanel pnlInKhoBaoCaoXuatNhapInTrangTinh;
    private final JLabel lblInKhoBaoCaoXuatNhap100 = new JLabel("100%");
    private final JComboBox<String> cmpInKhoBaoCaoXuatNhapHuongGiayHop = new JComboBox<>(new String[]{"Chiều ngang", "Chiều dọc"});

    public BaoCaoXuatNhapTonThuocInHopThoai(Window owner, XuatNhapTonPrintData printData, LocalDateTime from, LocalDateTime to) {
        super(owner, buildTitle(), ModalityType.APPLICATION_MODAL);
        this.inDuLieuThanhVien = Objects.requireNonNull(printData, "printData");
        this.tuThanhVien = Objects.requireNonNull(from, "from");
        this.denThanhVien = Objects.requireNonNull(to, "to");

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);

        this.moHinhDuLieu = buildDataModel(printData.cacDong());
        this.tblInKhoBaoCaoXuatNhapDuLieu = new JTable(moHinhDuLieu);
        this.tblInKhoBaoCaoXuatNhapDuLieu.setFont(UngDungPhongChu.THAN);
        this.tblInKhoBaoCaoXuatNhapDuLieu.setRowHeight(22);
        this.tblInKhoBaoCaoXuatNhapDuLieu.setAutoCreateRowSorter(true);
        this.pnlInKhoBaoCaoXuatNhapInTrangTinh = buildPrintSheet();

        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(e -> inBaoCaoXuatNhapTonThuoc(),
                KeyStroke.getKeyStroke(KeyEvent.VK_P, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        add(buildSidebar(), BorderLayout.WEST);
        add(buildReportArea(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
    }

    // Dựng tiêu đề
    private static String buildTitle() {
        String nguoiDung = NguoiDungPhien.getInstance().getFullName();
        if (nguoiDung == null || nguoiDung.isBlank()) nguoiDung = "JTuongTech";
        return "In — " + TIEU_DE + " — Người đăng nhập: " + nguoiDung;
    }

    // Dựng dữ liệu mô hình dữ liệu
    private static DefaultTableModel buildDataModel(List<XuatNhapTonPrintRow> rows) {
        DefaultTableModel tm = new DefaultTableModel(CAC_COT_DU_LIEU, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (XuatNhapTonPrintRow r : rows) {
            tm.addRow(new Object[]{
                    r.tenNhom(), r.maMatHang(), r.tenMatHang(), r.hamLuong(), r.hoatChat(),
                    r.donVi(), r.ngayHetHan(), fmt(r.giaNhap()), fmt(r.giaXuat()),
                    fmt(r.soLuongTonDauKy()), fmt(r.giaTriTonDauKy()), fmt(r.soLuongNhap()), fmt(r.giaTriNhap()),
                    fmt(r.soLuongXuat()), fmt(r.giaTriXuat()), fmt(r.soLuongTonCuoiKy()), fmt(r.giaTriTonCuoiKy())
            });
        }
        return tm;
    }

    // Dựng thanh bên
    private JPanel buildSidebar() {
        JPanel pnlInKhoBaoCaoXuatNhapBen = new JPanel();
        pnlInKhoBaoCaoXuatNhapBen.setLayout(new BoxLayout(pnlInKhoBaoCaoXuatNhapBen, BoxLayout.Y_AXIS));
        pnlInKhoBaoCaoXuatNhapBen.setPreferredSize(new Dimension(212, 0));
        pnlInKhoBaoCaoXuatNhapBen.setBackground(new Color(240, 240, 240));
        pnlInKhoBaoCaoXuatNhapBen.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 0, 1, new Color(180, 180, 180)),
                new EmptyBorder(8, 8, 8, 8)));

        JPanel pnlInKhoBaoCaoXuatNhapTren = new JPanel(new BorderLayout(6, 0));
        pnlInKhoBaoCaoXuatNhapTren.setOpaque(false);
        pnlInKhoBaoCaoXuatNhapTren.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));

        JButton btnInKhoBaoCaoXuatNhapIn = new JButton("<html><center>In<br>(Ctrl+P)</center></html>");
        btnInKhoBaoCaoXuatNhapIn.setPreferredSize(new Dimension(88, 66));
        btnInKhoBaoCaoXuatNhapIn.setFont(new Font("Arial", Font.PLAIN, 15));
        btnInKhoBaoCaoXuatNhapIn.setBackground(new Color(248, 250, 252));
        btnInKhoBaoCaoXuatNhapIn.setBorder(new LineBorder(new Color(145, 165, 195)));
        btnInKhoBaoCaoXuatNhapIn.setFocusPainted(false);
        btnInKhoBaoCaoXuatNhapIn.addActionListener(e -> inBaoCaoXuatNhapTonThuoc());
        pnlInKhoBaoCaoXuatNhapTren.add(btnInKhoBaoCaoXuatNhapIn, BorderLayout.WEST);

        JPanel pnlInKhoBaoCaoXuatNhapBanSao = new JPanel();
        pnlInKhoBaoCaoXuatNhapBanSao.setLayout(new BoxLayout(pnlInKhoBaoCaoXuatNhapBanSao, BoxLayout.Y_AXIS));
        pnlInKhoBaoCaoXuatNhapBanSao.setOpaque(false);
        JPanel pnlInKhoBaoCaoXuatNhapDongChonSo = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        pnlInKhoBaoCaoXuatNhapDongChonSo.setOpaque(false);
        pnlInKhoBaoCaoXuatNhapDongChonSo.add(new JLabel("Bản in"));
        JSpinner spnInKhoBaoCaoXuatNhapBanSao = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
        spnInKhoBaoCaoXuatNhapBanSao.setPreferredSize(new Dimension(44, 22));
        pnlInKhoBaoCaoXuatNhapDongChonSo.add(spnInKhoBaoCaoXuatNhapBanSao);
        pnlInKhoBaoCaoXuatNhapBanSao.add(pnlInKhoBaoCaoXuatNhapDongChonSo);
        JCheckBox chkInKhoBaoCaoXuatNhapInTuDong = new JCheckBox("In tự động");
        chkInKhoBaoCaoXuatNhapInTuDong.setOpaque(false);
        JCheckBox chkInKhoBaoCaoXuatNhapInTiep = new JCheckBox("In tiếp");
        chkInKhoBaoCaoXuatNhapInTiep.setOpaque(false);
        pnlInKhoBaoCaoXuatNhapBanSao.add(chkInKhoBaoCaoXuatNhapInTuDong);
        pnlInKhoBaoCaoXuatNhapBanSao.add(chkInKhoBaoCaoXuatNhapInTiep);
        pnlInKhoBaoCaoXuatNhapTren.add(pnlInKhoBaoCaoXuatNhapBanSao, BorderLayout.CENTER);
        pnlInKhoBaoCaoXuatNhapBen.add(pnlInKhoBaoCaoXuatNhapTren);
        pnlInKhoBaoCaoXuatNhapBen.add(Box.createVerticalStrut(10));

        pnlInKhoBaoCaoXuatNhapBen.add(sectionLabel("Máy In"));
        pnlInKhoBaoCaoXuatNhapBen.add(fullCombo(new String[]{"Snagit 13", "Microsoft Print to PDF", "Default Printer"}));
        pnlInKhoBaoCaoXuatNhapBen.add(Box.createVerticalStrut(4));
        pnlInKhoBaoCaoXuatNhapBen.add(fullCombo(new String[]{"Automatically Select", "Tray 1", "Manual Feed"}));
        JLabel lblInKhoBaoCaoXuatNhapCauHinhMayIn = linkLabel("Cấu hình máy in");
        lblInKhoBaoCaoXuatNhapCauHinhMayIn.setAlignmentX(RIGHT_ALIGNMENT);
        lblInKhoBaoCaoXuatNhapCauHinhMayIn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { inBaoCaoXuatNhapTonThuoc(); }
        });
        pnlInKhoBaoCaoXuatNhapBen.add(lblInKhoBaoCaoXuatNhapCauHinhMayIn);
        pnlInKhoBaoCaoXuatNhapBen.add(Box.createVerticalStrut(10));

        pnlInKhoBaoCaoXuatNhapBen.add(sectionLabel("Tùy Chọn"));
        pnlInKhoBaoCaoXuatNhapBen.add(fullCombo(new String[]{"In tất cả các trang", "Trang hiện tại", "Trang chọn"}));
        pnlInKhoBaoCaoXuatNhapBen.add(Box.createVerticalStrut(4));
        JPanel pnlInKhoBaoCaoXuatNhapDongTuoiBenhNhan = new JPanel(new BorderLayout(6, 0));
        pnlInKhoBaoCaoXuatNhapDongTuoiBenhNhan.setOpaque(false);
        pnlInKhoBaoCaoXuatNhapDongTuoiBenhNhan.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        pnlInKhoBaoCaoXuatNhapDongTuoiBenhNhan.add(new JLabel("Trang in :"), BorderLayout.WEST);
        pnlInKhoBaoCaoXuatNhapDongTuoiBenhNhan.add(new JTextField(), BorderLayout.CENTER);
        pnlInKhoBaoCaoXuatNhapBen.add(pnlInKhoBaoCaoXuatNhapDongTuoiBenhNhan);
        JCheckBox chkInKhoBaoCaoXuatNhapIn2Mat = new JCheckBox("In 2 mặt");
        chkInKhoBaoCaoXuatNhapIn2Mat.setOpaque(false);
        pnlInKhoBaoCaoXuatNhapBen.add(chkInKhoBaoCaoXuatNhapIn2Mat);
        pnlInKhoBaoCaoXuatNhapBen.add(Box.createVerticalStrut(8));

        pnlInKhoBaoCaoXuatNhapBen.add(labelOnly("Chiều giấy"));
        cmpInKhoBaoCaoXuatNhapHuongGiayHop.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        pnlInKhoBaoCaoXuatNhapBen.add(cmpInKhoBaoCaoXuatNhapHuongGiayHop);
        pnlInKhoBaoCaoXuatNhapBen.add(Box.createVerticalStrut(6));
        pnlInKhoBaoCaoXuatNhapBen.add(labelOnly("Khổ giấy"));
        var khoGiayPdf = fullCombo(new String[]{"A4 (210mm x 297mm)", "A5 (148mm x 210mm)", "Letter"});
        pnlInKhoBaoCaoXuatNhapBen.add(khoGiayPdf);
        pnlInKhoBaoCaoXuatNhapBen.add(Box.createVerticalStrut(12));

        pnlInKhoBaoCaoXuatNhapBen.add(sectionLabel("Xuất File..."));
        JPanel pnlInKhoBaoCaoXuatNhapDongXuat = new JPanel(new GridLayout(1, 2, 8, 0));
        pnlInKhoBaoCaoXuatNhapDongXuat.setOpaque(false);
        pnlInKhoBaoCaoXuatNhapDongXuat.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        JButton btnInKhoBaoCaoXuatNhapPDF = exportTileButton("Pdf", new Color(46, 125, 50));
        btnInKhoBaoCaoXuatNhapPDF.addActionListener(e -> PhieuInKhungHoTro.exportPagesAsPdf(this, List.of(pnlInKhoBaoCaoXuatNhapInTrangTinh),
                "BaoCaoXuatNhapTonThuoc", cmpInKhoBaoCaoXuatNhapHuongGiayHop.getSelectedIndex() == 0, khoGiayPdf.getSelectedIndex()));
        pnlInKhoBaoCaoXuatNhapDongXuat.add(btnInKhoBaoCaoXuatNhapPDF);
        pnlInKhoBaoCaoXuatNhapBen.add(pnlInKhoBaoCaoXuatNhapDongXuat);
        pnlInKhoBaoCaoXuatNhapBen.add(Box.createVerticalGlue());
        return pnlInKhoBaoCaoXuatNhapBen;
    }

    // Dựng báo cáo area
    private JComponent buildReportArea() {
        JTabbedPane tabInKhoBaoCaoXuatNhapThe = new JTabbedPane();
        tabInKhoBaoCaoXuatNhapThe.setFont(UngDungPhongChu.THAN);

        JPanel pnlInKhoBaoCaoXuatNhapInMauNen = new JPanel(new GridBagLayout());
        pnlInKhoBaoCaoXuatNhapInMauNen.setBackground(new Color(128, 128, 128));
        pnlInKhoBaoCaoXuatNhapInMauNen.setBorder(new EmptyBorder(14, 14, 14, 14));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.NORTH;
        gbc.weighty = 1.0;
        pnlInKhoBaoCaoXuatNhapInMauNen.add(pnlInKhoBaoCaoXuatNhapInTrangTinh, gbc);

        JScrollPane scrInKhoBaoCaoXuatNhapInKhungCuon = new JScrollPane(pnlInKhoBaoCaoXuatNhapInMauNen);
        scrInKhoBaoCaoXuatNhapInKhungCuon.getVerticalScrollBar().setUnitIncrement(18);
        tabInKhoBaoCaoXuatNhapThe.addTab("Bản In", scrInKhoBaoCaoXuatNhapInKhungCuon);
        tabInKhoBaoCaoXuatNhapThe.addTab("Dữ Liệu", new JScrollPane(tblInKhoBaoCaoXuatNhapDuLieu));
        return tabInKhoBaoCaoXuatNhapThe;
    }

    // Dựng in sheet
    private JPanel buildPrintSheet() {
        JPanel pnlInKhoBaoCaoXuatNhapTrangTinh = new JPanel(new BorderLayout(0, 8));
        pnlInKhoBaoCaoXuatNhapTrangTinh.setBackground(Color.WHITE);
        pnlInKhoBaoCaoXuatNhapTrangTinh.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(70, 70, 70)),
                new EmptyBorder(26, 26, 28, 26)));
        pnlInKhoBaoCaoXuatNhapTrangTinh.setPreferredSize(new Dimension(1060, 720));

        JPanel pnlInKhoBaoCaoXuatNhapTieuDe = new JPanel();
        pnlInKhoBaoCaoXuatNhapTieuDe.setLayout(new BoxLayout(pnlInKhoBaoCaoXuatNhapTieuDe, BoxLayout.Y_AXIS));
        pnlInKhoBaoCaoXuatNhapTieuDe.setOpaque(false);
        JLabel lblInKhoBaoCaoXuatNhapTieuDe2 = new JLabel("BÁO CÁO XUẤT NHẬP TỒN THUỐC - " + inDuLieuThanhVien.tenKho(), SwingConstants.CENTER);
        lblInKhoBaoCaoXuatNhapTieuDe2.setFont(new Font("Times New Roman", Font.BOLD, 16));
        lblInKhoBaoCaoXuatNhapTieuDe2.setAlignmentX(CENTER_ALIGNMENT);
        JLabel lblInKhoBaoCaoXuatNhapTu = new JLabel("Từ " + tuThanhVien.format(DINH_DANG_NGAY_GIO) + " đến " + denThanhVien.minusMinutes(1).format(DINH_DANG_NGAY_GIO), SwingConstants.CENTER);
        lblInKhoBaoCaoXuatNhapTu.setFont(new Font("Times New Roman", Font.BOLD, 12));
        lblInKhoBaoCaoXuatNhapTu.setAlignmentX(CENTER_ALIGNMENT);
        pnlInKhoBaoCaoXuatNhapTieuDe.add(lblInKhoBaoCaoXuatNhapTieuDe2);
        pnlInKhoBaoCaoXuatNhapTieuDe.add(Box.createVerticalStrut(3));
        pnlInKhoBaoCaoXuatNhapTieuDe.add(lblInKhoBaoCaoXuatNhapTu);
        pnlInKhoBaoCaoXuatNhapTieuDe.add(Box.createVerticalStrut(10));
        pnlInKhoBaoCaoXuatNhapTrangTinh.add(pnlInKhoBaoCaoXuatNhapTieuDe, BorderLayout.NORTH);

        // Grouped HTML-like custom table using GridBagLayout for exact 2-row header matching reference
        JPanel pnlInKhoBaoCaoXuatNhapThan = new JPanel(new GridBagLayout());
        pnlInKhoBaoCaoXuatNhapThan.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.weightx = 0.0;

        Font tieuDeKieuChu = new Font("Times New Roman", Font.BOLD, 11);
        Font oKieuChu = new Font("Times New Roman", Font.PLAIN, 11);
        Font damOKieuChu = new Font("Times New Roman", Font.BOLD, 11);
        Color nhomMauNen = new Color(238, 241, 247);
        Color tongMauNen = new Color(235, 243, 223);
        Color dongChiTiet = new Color(110, 110, 110);

        String[] duyNhatCacTieuDe = {"STT", "Tên thuốc", "Hàm lượng", "Hoạt chất", "Đơn vị tính", "Hạn sử dụng"};
        for (int c = 0; c < duyNhatCacTieuDe.length; c++) {
            g.gridx = c; g.gridy = 0; g.gridwidth = 1; g.gridheight = 2;
            g.weightx = (c == 1) ? 1.0 : 0.0;
            pnlInKhoBaoCaoXuatNhapThan.add(headerCell(duyNhatCacTieuDe[c], tieuDeKieuChu, dongChiTiet), g);
        }
        String[] nhomCacTieuDe = {"Giá", "Tồn đầu kỳ", "Nhập", "Xuất", "Tồn"};
        String[][] phuCacTieuDe = {
                {"Giá nhập", "Giá xuất"},
                {"Số lượng", "Thành tiền"},
                {"Số lượng", "Thành tiền"},
                {"Số lượng", "Thành tiền"},
                {"Số lượng", "Thành tiền"}
        };
        g.weightx = 0.0;
        for (int i = 0; i < nhomCacTieuDe.length; i++) {
            int col = 6 + i * 2;
            g.gridx = col; g.gridy = 0; g.gridwidth = 2; g.gridheight = 1;
            pnlInKhoBaoCaoXuatNhapThan.add(headerCell(nhomCacTieuDe[i], tieuDeKieuChu, dongChiTiet), g);
            g.gridy = 1; g.gridwidth = 1;
            g.gridx = col;
            pnlInKhoBaoCaoXuatNhapThan.add(headerCell(phuCacTieuDe[i][0], tieuDeKieuChu, dongChiTiet), g);
            g.gridx = col + 1;
            pnlInKhoBaoCaoXuatNhapThan.add(headerCell(phuCacTieuDe[i][1], tieuDeKieuChu, dongChiTiet), g);
        }

        Map<String, List<XuatNhapTonPrintRow>> nhomTheo = new LinkedHashMap<>();
        for (XuatNhapTonPrintRow r : inDuLieuThanhVien.cacDong()) {
            nhomTheo.computeIfAbsent(r.tenNhom(), k -> new ArrayList<>()).add(r);
        }

        int dongChiSo = 2;
        BigDecimal toanBoMoSoTien = BigDecimal.ZERO;
        BigDecimal toanBoNhapSoTien = BigDecimal.ZERO;
        BigDecimal toanBoHetHanSoTien = BigDecimal.ZERO;
        BigDecimal toanBoDongSoTien = BigDecimal.ZERO;

        for (var banGhi : nhomTheo.entrySet()) {
            List<XuatNhapTonPrintRow> danhSach = banGhi.getValue();
            BigDecimal tongTienTonDauKy = danhSach.stream().map(XuatNhapTonPrintRow::giaTriTonDauKy).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal tongTienNhapKho = danhSach.stream().map(XuatNhapTonPrintRow::giaTriNhap).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal gExp = danhSach.stream().map(XuatNhapTonPrintRow::giaTriXuat).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal tongTienTonCuoiKy = danhSach.stream().map(XuatNhapTonPrintRow::giaTriTonCuoiKy).reduce(BigDecimal.ZERO, BigDecimal::add);
            toanBoMoSoTien = toanBoMoSoTien.add(tongTienTonDauKy);
            toanBoNhapSoTien = toanBoNhapSoTien.add(tongTienNhapKho);
            toanBoHetHanSoTien = toanBoHetHanSoTien.add(gExp);
            toanBoDongSoTien = toanBoDongSoTien.add(tongTienTonCuoiKy);

            // Group summary row
            addSummaryRow(pnlInKhoBaoCaoXuatNhapThan, g, dongChiSo++, banGhi.getKey(), tongTienTonDauKy, tongTienNhapKho, gExp, tongTienTonCuoiKy, nhomMauNen, damOKieuChu, dongChiTiet);

            int stt = 1;
            for (XuatNhapTonPrintRow r : danhSach) {
                addDataRow(pnlInKhoBaoCaoXuatNhapThan, g, dongChiSo++, stt++, r, oKieuChu, dongChiTiet);
            }
        }

        addSummaryRow(pnlInKhoBaoCaoXuatNhapThan, g, dongChiSo++, "Tổng cộng:", toanBoMoSoTien, toanBoNhapSoTien, toanBoHetHanSoTien, toanBoDongSoTien, tongMauNen, damOKieuChu, dongChiTiet);

        JPanel pnlInKhoBaoCaoXuatNhapGiuaBaoLai = new JPanel(new BorderLayout(0, 10));
        pnlInKhoBaoCaoXuatNhapGiuaBaoLai.setOpaque(false);
        pnlInKhoBaoCaoXuatNhapGiuaBaoLai.add(pnlInKhoBaoCaoXuatNhapThan, BorderLayout.NORTH);

        BigDecimal tongLoiNhuan = toanBoHetHanSoTien.add(toanBoDongSoTien).subtract(toanBoNhapSoTien).subtract(toanBoMoSoTien);
        JPanel pnlInKhoBaoCaoXuatNhapDongLoiNhuan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 4));
        pnlInKhoBaoCaoXuatNhapDongLoiNhuan.setOpaque(false);
        JLabel lblInKhoBaoCaoXuatNhapTongLai = new JLabel("Tổng lãi:");
        lblInKhoBaoCaoXuatNhapTongLai.setFont(damOKieuChu);
        JLabel lblInKhoBaoCaoXuatNhapLoiNhuanGiaTri = new JLabel(fmt(tongLoiNhuan));
        lblInKhoBaoCaoXuatNhapLoiNhuanGiaTri.setFont(damOKieuChu);
        pnlInKhoBaoCaoXuatNhapDongLoiNhuan.add(lblInKhoBaoCaoXuatNhapTongLai);
        pnlInKhoBaoCaoXuatNhapDongLoiNhuan.add(lblInKhoBaoCaoXuatNhapLoiNhuanGiaTri);
        pnlInKhoBaoCaoXuatNhapGiuaBaoLai.add(pnlInKhoBaoCaoXuatNhapDongLoiNhuan, BorderLayout.CENTER);

        pnlInKhoBaoCaoXuatNhapTrangTinh.add(pnlInKhoBaoCaoXuatNhapGiuaBaoLai, BorderLayout.CENTER);
        pnlInKhoBaoCaoXuatNhapTrangTinh.add(vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro.createReportSignaturePanel(
                "Thủ kho / Người lập", "Trưởng khoa Dược", "Thủ trưởng đơn vị"), BorderLayout.SOUTH);
        return pnlInKhoBaoCaoXuatNhapTrangTinh;
    }

    // Thêm tóm tắt dòng
    private static void addSummaryRow(
            JPanel pnlInKhoBaoCaoXuatNhapCoThe, GridBagConstraints g, int rowIdx, String label,
            BigDecimal openAmt, BigDecimal impAmt, BigDecimal expAmt, BigDecimal closeAmt,
            Color bg, Font font, Color line) {
        g.gridy = rowIdx;
        g.gridheight = 1;
        g.gridx = 0; g.gridwidth = 6; g.weightx = 1.0;
        pnlInKhoBaoCaoXuatNhapCoThe.add(dataCell(label, SwingConstants.LEFT, font, bg, line), g);
        g.gridwidth = 1; g.weightx = 0.0;
        for (int c = 6; c <= 15; c++) {
            String vanBan = switch (c) {
                case 9 -> dashIfZero(openAmt);
                case 11 -> dashIfZero(impAmt);
                case 13 -> dashIfZero(expAmt);
                case 15 -> dashIfZero(closeAmt);
                default -> "";
            };
            g.gridx = c;
            pnlInKhoBaoCaoXuatNhapCoThe.add(dataCell(vanBan, SwingConstants.RIGHT, font, bg, line), g);
        }
    }

    // Thêm dữ liệu dòng
    private static void addDataRow(
            JPanel pnlInKhoBaoCaoXuatNhapCoThe2, GridBagConstraints g, int rowIdx, int stt,
            XuatNhapTonPrintRow r, Font font, Color line) {
        g.gridy = rowIdx;
        g.gridheight = 1;
        g.gridwidth = 1;
        Object[] vals = {
                String.valueOf(stt), r.tenMatHang(), r.hamLuong(), r.hoatChat(), r.donVi(), r.ngayHetHan(),
                dashIfZero(r.giaNhap()), dashIfZero(r.giaXuat()),
                fmt(r.soLuongTonDauKy()), dashIfZero(r.giaTriTonDauKy()),
                dashIfZero(r.soLuongNhap()), dashIfZero(r.giaTriNhap()),
                dashIfZero(r.soLuongXuat()), dashIfZero(r.giaTriXuat()),
                fmt(r.soLuongTonCuoiKy()), dashIfZero(r.giaTriTonCuoiKy())
        };
        for (int c = 0; c < vals.length; c++) {
            g.gridx = c;
            g.weightx = (c == 1) ? 1.0 : 0.0;
            int canLe = (c == 0 || c == 4 || c == 5) ? SwingConstants.CENTER
                    : (c >= 6 ? SwingConstants.RIGHT : SwingConstants.LEFT);
            pnlInKhoBaoCaoXuatNhapCoThe2.add(dataCell(Objects.toString(vals[c], ""), canLe, font, Color.WHITE, line), g);
        }
    }

    // Tạo tiêu đề ô
    private static JLabel headerCell(String text, Font font, Color line) {
        JLabel lblInKhoBaoCaoXuatNhapThongTin = new JLabel(text, SwingConstants.CENTER);
        lblInKhoBaoCaoXuatNhapThongTin.setFont(font);
        lblInKhoBaoCaoXuatNhapThongTin.setOpaque(true);
        lblInKhoBaoCaoXuatNhapThongTin.setBackground(new Color(244, 246, 249));
        lblInKhoBaoCaoXuatNhapThongTin.setBorder(BorderFactory.createCompoundBorder(new LineBorder(line), new EmptyBorder(3, 5, 3, 5)));
        return lblInKhoBaoCaoXuatNhapThongTin;
    }

    // Xử lý dữ liệu ô
    private static JLabel dataCell(String text, int align, Font font, Color bg, Color line) {
        JLabel lblInKhoBaoCaoXuatNhapThongTin3 = new JLabel(text, align);
        lblInKhoBaoCaoXuatNhapThongTin3.setFont(font);
        lblInKhoBaoCaoXuatNhapThongTin3.setOpaque(true);
        lblInKhoBaoCaoXuatNhapThongTin3.setBackground(bg);
        lblInKhoBaoCaoXuatNhapThongTin3.setBorder(BorderFactory.createCompoundBorder(new LineBorder(line), new EmptyBorder(2, 5, 2, 5)));
        return lblInKhoBaoCaoXuatNhapThongTin3;
    }

    // Dựng trạng thái thanh
    private JPanel buildStatusBar() {
        JPanel pnlInKhoBaoCaoXuatNhapKhung = new JPanel(new BorderLayout());
        pnlInKhoBaoCaoXuatNhapKhung.setBackground(new Color(240, 240, 240));
        pnlInKhoBaoCaoXuatNhapKhung.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(180, 180, 180)),
                new EmptyBorder(3, 10, 3, 12)));

        JPanel pnlInKhoBaoCaoXuatNhapBoPhanTrang = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        pnlInKhoBaoCaoXuatNhapBoPhanTrang.setOpaque(false);
        pnlInKhoBaoCaoXuatNhapBoPhanTrang.add(new JLabel("◀"));
        JSpinner spnInKhoBaoCaoXuatNhapTuoiBenhNhan = new JSpinner(new SpinnerNumberModel(1, 1, 1, 1));
        spnInKhoBaoCaoXuatNhapTuoiBenhNhan.setPreferredSize(new Dimension(42, 22));
        pnlInKhoBaoCaoXuatNhapBoPhanTrang.add(spnInKhoBaoCaoXuatNhapTuoiBenhNhan);
        pnlInKhoBaoCaoXuatNhapBoPhanTrang.add(new JLabel("/1"));
        pnlInKhoBaoCaoXuatNhapBoPhanTrang.add(new JLabel("▶"));
        pnlInKhoBaoCaoXuatNhapKhung.add(pnlInKhoBaoCaoXuatNhapBoPhanTrang, BorderLayout.CENTER);

        JPanel pnlInKhoBaoCaoXuatNhapThuPhong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pnlInKhoBaoCaoXuatNhapThuPhong.setOpaque(false);
        pnlInKhoBaoCaoXuatNhapThuPhong.add(lblInKhoBaoCaoXuatNhap100);
        JSlider sldInKhoBaoCaoXuatNhapTruot = new JSlider(50, 150, 100);
        sldInKhoBaoCaoXuatNhapTruot.setPreferredSize(new Dimension(110, 18));
        sldInKhoBaoCaoXuatNhapTruot.setOpaque(false);
        sldInKhoBaoCaoXuatNhapTruot.addChangeListener(e -> lblInKhoBaoCaoXuatNhap100.setText(sldInKhoBaoCaoXuatNhapTruot.getValue() + "%"));
        pnlInKhoBaoCaoXuatNhapThuPhong.add(sldInKhoBaoCaoXuatNhapTruot);
        pnlInKhoBaoCaoXuatNhapKhung.add(pnlInKhoBaoCaoXuatNhapThuPhong, BorderLayout.EAST);
        return pnlInKhoBaoCaoXuatNhapKhung;
    }

    // In sheet
    private void inBaoCaoXuatNhapTonThuoc() {
        if (GraphicsEnvironment.isHeadless()) return;
        PrinterJob congViec = PrinterJob.getPrinterJob();
        PageFormat pf = congViec.defaultPage();
        pf.setOrientation("Chiều ngang".equals(cmpInKhoBaoCaoXuatNhapHuongGiayHop.getSelectedItem()) ? PageFormat.LANDSCAPE : PageFormat.PORTRAIT);
        Paper giay = pf.getPaper();
        giay.setImageableArea(20, 20, giay.getWidth() - 40, giay.getHeight() - 40);
        pf.setPaper(giay);
        congViec.setPrintable((graphics, pageFormat, pageIndex) -> {
            if (pageIndex > 0) return Printable.NO_SUCH_PAGE;
            Graphics2D g2 = (Graphics2D) graphics;
            g2.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            double tyLe = Math.min(
                    pageFormat.getImageableWidth() / pnlInKhoBaoCaoXuatNhapInTrangTinh.getWidth(),
                    pageFormat.getImageableHeight() / pnlInKhoBaoCaoXuatNhapInTrangTinh.getHeight());
            g2.scale(tyLe, tyLe);
            pnlInKhoBaoCaoXuatNhapInTrangTinh.printAll(g2);
            return Printable.PAGE_EXISTS;
        }, pf);
        if (congViec.printDialog()) {
            try {
                congViec.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this, "Không thể in báo cáo: " + ex.getMessage(), "Lỗi In", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // Định dạng
    private static String fmt(BigDecimal val) {
        return TIEN_DINH_DANG.format(val == null ? BigDecimal.ZERO : val);
    }

    // Xử lý gạch nối nếu bằng không
    private static String dashIfZero(BigDecimal val) {
        return val == null || val.compareTo(BigDecimal.ZERO) == 0 ? "-" : TIEN_DINH_DANG.format(val);
    }

    // Tạo mục nhãn
    private static JLabel sectionLabel(String text) {
        JLabel lblInKhoBaoCaoXuatNhapThongTin2 = new JLabel(text);
        lblInKhoBaoCaoXuatNhapThongTin2.setFont(UngDungPhongChu.THAN_DAM);
        lblInKhoBaoCaoXuatNhapThongTin2.setAlignmentX(LEFT_ALIGNMENT);
        return lblInKhoBaoCaoXuatNhapThongTin2;
    }

    // Tạo nhãn chỉ
    private static JLabel labelOnly(String text) {
        JLabel lblInKhoBaoCaoXuatNhapThongTin4 = new JLabel(text);
        lblInKhoBaoCaoXuatNhapThongTin4.setFont(UngDungPhongChu.THAN);
        lblInKhoBaoCaoXuatNhapThongTin4.setAlignmentX(LEFT_ALIGNMENT);
        return lblInKhoBaoCaoXuatNhapThongTin4;
    }

    // Xử lý đầy đủ hộp chọn
    private static JComboBox<String> fullCombo(String[] items) {
        JComboBox<String> cmpInKhoBaoCaoXuatNhapDieuKhien = new JComboBox<>(items);
        cmpInKhoBaoCaoXuatNhapDieuKhien.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        return cmpInKhoBaoCaoXuatNhapDieuKhien;
    }

    // Xử lý link nhãn
    private static JLabel linkLabel(String text) {
        JLabel lblInKhoBaoCaoXuatNhapThongTin5 = new JLabel("<html><u>" + text + "</u></html>");
        lblInKhoBaoCaoXuatNhapThongTin5.setForeground(LIEN_KET_XANH_DUONG);
        lblInKhoBaoCaoXuatNhapThongTin5.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return lblInKhoBaoCaoXuatNhapThongTin5;
    }

    // Xuất tile nút bấm
    private static JButton exportTileButton(String label, Color accent) {
        JButton btnInKhoBaoCaoXuatNhapStyleMauRgb = new JButton("<html><center><b style='color:rgb(" + accent.getRed() + "," + accent.getGreen() + "," + accent.getBlue()
                + ")'>" + label.toUpperCase() + "</b><br>" + label + "</center></html>");
        btnInKhoBaoCaoXuatNhapStyleMauRgb.setBackground(Color.WHITE);
        btnInKhoBaoCaoXuatNhapStyleMauRgb.setBorder(new LineBorder(new Color(145, 165, 195)));
        btnInKhoBaoCaoXuatNhapStyleMauRgb.setFocusPainted(false);
        return btnInKhoBaoCaoXuatNhapStyleMauRgb;
    }
}
