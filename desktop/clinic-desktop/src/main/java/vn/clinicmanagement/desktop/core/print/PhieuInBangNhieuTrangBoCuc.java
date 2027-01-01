package vn.clinicmanagement.desktop.core.print;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;
import javax.print.attribute.standard.Copies;
import javax.print.attribute.standard.OrientationRequested;
import javax.print.attribute.standard.Sides;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Khung xem trước và in bảng nhiều trang dùng chung cho mọi mẫu biểu / danh mục / báo cáo:
 * - Hỗ trợ tab Bản In (xem nhiều trang rời) và tab Dữ Liệu (bảng cuộn toàn bộ), kèm thanh Zoom dưới đáy.
 */
public final class PhieuInBangNhieuTrangBoCuc extends JPanel {

    public record TablePrintSpec(
            String reportTitle,
            String subtitle,
            String formCode,
            String categoryLabel,
            String leftSigner,
            String rightSigner,
            String[] columns,
            int[] widths,
            int[] alignments,
            List<Object[]> rows,
            String defaultExportName) {
        public TablePrintSpec {
            columns = columns != null ? columns : new String[0];
            widths = widths != null ? widths : new int[0];
            alignments = alignments != null ? alignments : new int[0];
            rows = rows != null ? List.copyOf(rows) : List.of();
        }
    }

    private static final Color BEN_MAU_NEN = new Color(243, 245, 248);
    private static final Color VIEN_THANH_VIEN = new Color(195, 200, 208);
    private static final Color TIEU_DE_MAU_NEN = new Color(234, 239, 245);
    private static final int CHIEU_CAO_DONG_THANH_VIEN = 23;

    private final TablePrintSpec tieuChuanThanhVien;
    private final Runnable batDong;
    private final DefaultTableModel moHinhDayDu;
    private final JComboBox<PrintService> cmpInPhieuInBangNhieuMayInHopChon = new JComboBox<>();
    private final JSpinner spnInPhieuInBangNhieuBanSaoSoBanSao = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
    private final JCheckBox chkInPhieuInBangNhieuInTuDong = new JCheckBox("In tự động");
    private final JCheckBox chkInPhieuInBangNhieuInTiep = new JCheckBox("In tiếp");
    private final JComboBox<String> cmpInPhieuInBangNhieuPhamViHopChon = new JComboBox<>(new String[]{"In tất cả các trang", "Trang hiện tại", "Các trang chỉ định"});
    private final JTextField txtInPhieuInBangNhieuTuoiBenhNhanKhoang = new JTextField();
    private final JCheckBox chkInPhieuInBangNhieuIn2Mat = new JCheckBox("In 2 mặt");
    private final JComboBox<String> cmpInPhieuInBangNhieuHuongGiayHopChon = new JComboBox<>(new String[]{"Chiều dọc", "Chiều ngang"});
    private final JComboBox<String> cmpInPhieuInBangNhieuGiayHopChon = new JComboBox<>(new String[]{"A4 (210mm x 297mm)", "A5 (148mm x 210mm)"});
    private final JPanel pnlInPhieuInBangNhieuTrangMatVe = new JPanel();
    private final JSlider sldInPhieuInBangNhieuThuPhongTruot = new JSlider(50, 150, 100);
    private final JLabel lblInPhieuInBangNhieu100 = new JLabel("100%");
    private final JLabel lblInPhieuInBangNhieuTrang11 = new JLabel("Trang 1 / 1");
    private final JLabel lblInPhieuInBangNhieuDuoiTrangThai = new JLabel();

    private final List<JPanel> tuoiBenhNhanCacBangDieuKhien = new ArrayList<>();
    private int hienTaiChiSoTrang = 0;

    public PhieuInBangNhieuTrangBoCuc(TablePrintSpec spec, Runnable onClose) {
        super(new BorderLayout());
        this.tieuChuanThanhVien = Objects.requireNonNull(spec, "spec");
        this.batDong = onClose;

        this.moHinhDayDu = new DefaultTableModel(spec.columns(), 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Object[] dong : spec.rows()) {
            moHinhDayDu.addRow(dong);
        }

        setBackground(Color.WHITE);
        loadPrinters();
        add(buildLeftSidebar(), BorderLayout.WEST);
        add(buildCenterTabs(), BorderLayout.CENTER);
        add(buildBottomBar(), BorderLayout.SOUTH);

        registerShortcuts();
        rebuildPages();
    }

    // Cài đặt hộp thoại các phím tắt
    public static void installDialogShortcuts(JDialog dialog, PhieuInBangNhieuTrangBoCuc cmpInPhieuInBangNhieuKhung) {
        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.getRootPane().registerKeyboardAction(
                e -> cmpInPhieuInBangNhieuKhung.printDocument(),
                KeyStroke.getKeyStroke(KeyEvent.VK_P, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    // Đăng ký các phím tắt
    private void registerShortcuts() {
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control P"), "print");
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("meta P"), "print");
        getActionMap().put("print", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { printDocument(); }
        });
    }

    // Tải danh sách máy in
    private void loadPrinters() {
        PrintService[] cacDichVu = PrintServiceLookup.lookupPrintServices(null, null);
        PrintService def = PrintServiceLookup.lookupDefaultPrintService();
        cmpInPhieuInBangNhieuMayInHopChon.setRenderer(new DefaultListCellRenderer() {
            // Hiển thị từng dòng trong danh sách
            @Override
            public Component getListCellRendererComponent(JList<?> lstInPhieuInBangNhieuDanhSach, Object value, int index, boolean sel, boolean foc) {
                super.getListCellRendererComponent(lstInPhieuInBangNhieuDanhSach, value, index, sel, foc);
                setText(value instanceof PrintService ps ? ps.getName() : Objects.toString(value, "(Mặc định)"));
                return this;
            }
        });
        for (PrintService s : cacDichVu) cmpInPhieuInBangNhieuMayInHopChon.addItem(s);
        if (def != null) cmpInPhieuInBangNhieuMayInHopChon.setSelectedItem(def);
    }

    // Dựng bên trái thanh bên
    private JPanel buildLeftSidebar() {
        JPanel pnlInPhieuInBangNhieuBen = new JPanel();
        pnlInPhieuInBangNhieuBen.setLayout(new BoxLayout(pnlInPhieuInBangNhieuBen, BoxLayout.Y_AXIS));
        pnlInPhieuInBangNhieuBen.setPreferredSize(new Dimension(214, 0));
        pnlInPhieuInBangNhieuBen.setBackground(BEN_MAU_NEN);
        pnlInPhieuInBangNhieuBen.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 0, 1, VIEN_THANH_VIEN),
                new EmptyBorder(10, 10, 10, 10)));

        // Hàng nút In + Số bản
        JPanel pnlInPhieuInBangNhieuDongIn = new JPanel(new BorderLayout(8, 0));
        pnlInPhieuInBangNhieuDongIn.setOpaque(false);
        pnlInPhieuInBangNhieuDongIn.setMaximumSize(new Dimension(194, 70));
        pnlInPhieuInBangNhieuDongIn.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnInPhieuInBangNhieuIn = new JButton("<html><center>In<br>(Ctrl+P)</center></html>", new PhieuInBieuTuong(false));
        btnInPhieuInBangNhieuIn.setFont(UngDungPhongChu.NHO_DAM);
        btnInPhieuInBangNhieuIn.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInPhieuInBangNhieuIn.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInPhieuInBangNhieuIn.setPreferredSize(new Dimension(80, 66));
        btnInPhieuInBangNhieuIn.setFocusPainted(false);
        btnInPhieuInBangNhieuIn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnInPhieuInBangNhieuIn.addActionListener(e -> printDocument());
        pnlInPhieuInBangNhieuDongIn.add(btnInPhieuInBangNhieuIn, BorderLayout.WEST);

        JPanel pnlInPhieuInBangNhieuBanSao = new JPanel();
        pnlInPhieuInBangNhieuBanSao.setLayout(new BoxLayout(pnlInPhieuInBangNhieuBanSao, BoxLayout.Y_AXIS));
        pnlInPhieuInBangNhieuBanSao.setOpaque(false);
        JPanel pnlInPhieuInBangNhieuDongChonSo = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        pnlInPhieuInBangNhieuDongChonSo.setOpaque(false);
        JLabel lblInPhieuInBangNhieuBanIn = new JLabel("Bản in");
        lblInPhieuInBangNhieuBanIn.setFont(UngDungPhongChu.NHO);
        spnInPhieuInBangNhieuBanSaoSoBanSao.setPreferredSize(new Dimension(44, 22));
        pnlInPhieuInBangNhieuDongChonSo.add(lblInPhieuInBangNhieuBanIn);
        pnlInPhieuInBangNhieuDongChonSo.add(spnInPhieuInBangNhieuBanSaoSoBanSao);
        chkInPhieuInBangNhieuInTuDong.setOpaque(false);
        chkInPhieuInBangNhieuInTuDong.setFont(UngDungPhongChu.NHO);
        chkInPhieuInBangNhieuInTiep.setOpaque(false);
        chkInPhieuInBangNhieuInTiep.setFont(UngDungPhongChu.NHO);
        pnlInPhieuInBangNhieuBanSao.add(pnlInPhieuInBangNhieuDongChonSo);
        pnlInPhieuInBangNhieuBanSao.add(chkInPhieuInBangNhieuInTuDong);
        pnlInPhieuInBangNhieuBanSao.add(chkInPhieuInBangNhieuInTiep);
        pnlInPhieuInBangNhieuDongIn.add(pnlInPhieuInBangNhieuBanSao, BorderLayout.CENTER);
        pnlInPhieuInBangNhieuBen.add(pnlInPhieuInBangNhieuDongIn);
        pnlInPhieuInBangNhieuBen.add(Box.createVerticalStrut(10));

        // Máy In
        pnlInPhieuInBangNhieuBen.add(sectionTitle("Máy In"));
        styleCombo(cmpInPhieuInBangNhieuMayInHopChon);
        pnlInPhieuInBangNhieuBen.add(cmpInPhieuInBangNhieuMayInHopChon);
        pnlInPhieuInBangNhieuBen.add(Box.createVerticalStrut(8));

        // Tùy Chọn
        pnlInPhieuInBangNhieuBen.add(sectionTitle("Tùy Chọn"));
        styleCombo(cmpInPhieuInBangNhieuPhamViHopChon);
        cmpInPhieuInBangNhieuPhamViHopChon.addActionListener(e -> txtInPhieuInBangNhieuTuoiBenhNhanKhoang.setEnabled(cmpInPhieuInBangNhieuPhamViHopChon.getSelectedIndex() == 2));
        pnlInPhieuInBangNhieuBen.add(cmpInPhieuInBangNhieuPhamViHopChon);
        pnlInPhieuInBangNhieuBen.add(Box.createVerticalStrut(4));

        JPanel pnlInPhieuInBangNhieuDongTuoiBenhNhan = new JPanel(new BorderLayout(4, 0));
        pnlInPhieuInBangNhieuDongTuoiBenhNhan.setOpaque(false);
        pnlInPhieuInBangNhieuDongTuoiBenhNhan.setMaximumSize(new Dimension(194, 24));
        pnlInPhieuInBangNhieuDongTuoiBenhNhan.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lblInPhieuInBangNhieuTrangIn = new JLabel("Trang in:");
        lblInPhieuInBangNhieuTrangIn.setFont(UngDungPhongChu.NHO);
        txtInPhieuInBangNhieuTuoiBenhNhanKhoang.setFont(UngDungPhongChu.NHO);
        txtInPhieuInBangNhieuTuoiBenhNhanKhoang.setEnabled(false);
        txtInPhieuInBangNhieuTuoiBenhNhanKhoang.setToolTipText("Ví dụ: 1-3,5");
        pnlInPhieuInBangNhieuDongTuoiBenhNhan.add(lblInPhieuInBangNhieuTrangIn, BorderLayout.WEST);
        pnlInPhieuInBangNhieuDongTuoiBenhNhan.add(txtInPhieuInBangNhieuTuoiBenhNhanKhoang, BorderLayout.CENTER);
        pnlInPhieuInBangNhieuBen.add(pnlInPhieuInBangNhieuDongTuoiBenhNhan);

        chkInPhieuInBangNhieuIn2Mat.setOpaque(false);
        chkInPhieuInBangNhieuIn2Mat.setFont(UngDungPhongChu.NHO);
        chkInPhieuInBangNhieuIn2Mat.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInPhieuInBangNhieuBen.add(chkInPhieuInBangNhieuIn2Mat);
        pnlInPhieuInBangNhieuBen.add(Box.createVerticalStrut(8));

        // Chiều giấy & Khổ giấy
        pnlInPhieuInBangNhieuBen.add(sectionTitle("Chiều giấy"));
        styleCombo(cmpInPhieuInBangNhieuHuongGiayHopChon);
        cmpInPhieuInBangNhieuHuongGiayHopChon.addActionListener(e -> rebuildPages());
        pnlInPhieuInBangNhieuBen.add(cmpInPhieuInBangNhieuHuongGiayHopChon);
        pnlInPhieuInBangNhieuBen.add(Box.createVerticalStrut(6));

        pnlInPhieuInBangNhieuBen.add(sectionTitle("Khổ giấy"));
        styleCombo(cmpInPhieuInBangNhieuGiayHopChon);
        cmpInPhieuInBangNhieuGiayHopChon.addActionListener(e -> rebuildPages());
        pnlInPhieuInBangNhieuBen.add(cmpInPhieuInBangNhieuGiayHopChon);
        pnlInPhieuInBangNhieuBen.add(Box.createVerticalStrut(12));

        // Xuất file & Đóng
        pnlInPhieuInBangNhieuBen.add(sectionTitle("Xuất file"));
        JButton btnInPhieuInBangNhieuXuatPDF = sideButton("Xuất PDF", new PhieuInBieuTuong(true));
        btnInPhieuInBangNhieuXuatPDF.addActionListener(e -> exportMultiPagePdf());
        JButton btnInPhieuInBangNhieuDongEsc = sideButton("Đóng (Esc)", null);
        btnInPhieuInBangNhieuDongEsc.addActionListener(e -> { if (batDong != null) batDong.run(); });

        JButton btnInPhieuInBangNhieuXuatExcel = sideButton("Xuất Excel", null);
        btnInPhieuInBangNhieuXuatExcel.addActionListener(e -> PhieuInUi.exportRowsAsExcel(this, List.of(tieuChuanThanhVien.columns()),
                tieuChuanThanhVien.rows(), tieuChuanThanhVien.reportTitle(), tieuChuanThanhVien.subtitle(), tieuChuanThanhVien.defaultExportName()));
        pnlInPhieuInBangNhieuBen.add(btnInPhieuInBangNhieuXuatPDF);
        pnlInPhieuInBangNhieuBen.add(Box.createVerticalStrut(4));
        pnlInPhieuInBangNhieuBen.add(btnInPhieuInBangNhieuXuatExcel);
        pnlInPhieuInBangNhieuBen.add(Box.createVerticalStrut(4));
        pnlInPhieuInBangNhieuBen.add(Box.createVerticalStrut(8));
        pnlInPhieuInBangNhieuBen.add(btnInPhieuInBangNhieuDongEsc);
        pnlInPhieuInBangNhieuBen.add(Box.createVerticalGlue());
        return pnlInPhieuInBangNhieuBen;
    }

    // Dựng ở giữa các thẻ
    private JComponent buildCenterTabs() {
        JTabbedPane tabInPhieuInBangNhieuThe = new JTabbedPane();
        tabInPhieuInBangNhieuThe.setFont(UngDungPhongChu.THAN);

        pnlInPhieuInBangNhieuTrangMatVe.setLayout(new BoxLayout(pnlInPhieuInBangNhieuTrangMatVe, BoxLayout.Y_AXIS));
        pnlInPhieuInBangNhieuTrangMatVe.setBackground(PhieuInUi.XEM_TRUOC_MAU_NEN);
        pnlInPhieuInBangNhieuTrangMatVe.setBorder(new EmptyBorder(18, 24, 18, 24));

        JScrollPane scrInPhieuInBangNhieuXemTruocKhungCuon = new JScrollPane(pnlInPhieuInBangNhieuTrangMatVe,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrInPhieuInBangNhieuXemTruocKhungCuon.setBorder(null);
        scrInPhieuInBangNhieuXemTruocKhungCuon.getViewport().setBackground(PhieuInUi.XEM_TRUOC_MAU_NEN);
        scrInPhieuInBangNhieuXemTruocKhungCuon.getVerticalScrollBar().setUnitIncrement(28);
        tabInPhieuInBangNhieuThe.addTab("Bản In", scrInPhieuInBangNhieuXemTruocKhungCuon);

        JTable tblInPhieuInBangNhieuDuLieu = createStyledTable(moHinhDayDu, false);
        JScrollPane scrInPhieuInBangNhieuDuLieuKhungCuon = new JScrollPane(tblInPhieuInBangNhieuDuLieu);
        scrInPhieuInBangNhieuDuLieuKhungCuon.setBorder(null);
        scrInPhieuInBangNhieuDuLieuKhungCuon.getViewport().setBackground(Color.WHITE);
        tabInPhieuInBangNhieuThe.addTab("Dữ Liệu (" + moHinhDayDu.getRowCount() + ")", scrInPhieuInBangNhieuDuLieuKhungCuon);

        return tabInPhieuInBangNhieuThe;
    }

    // Dựng phía dưới thanh
    private JPanel buildBottomBar() {
        JPanel pnlInPhieuInBangNhieuKhung = new JPanel(new BorderLayout(12, 0));
        pnlInPhieuInBangNhieuKhung.setBackground(new Color(246, 248, 251));
        pnlInPhieuInBangNhieuKhung.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(1, 0, 0, 0, VIEN_THANH_VIEN),
                new EmptyBorder(3, 10, 3, 10)));
        pnlInPhieuInBangNhieuKhung.setPreferredSize(new Dimension(0, 28));

        lblInPhieuInBangNhieuDuoiTrangThai.setFont(UngDungPhongChu.NHO);
        pnlInPhieuInBangNhieuKhung.add(lblInPhieuInBangNhieuDuoiTrangThai, BorderLayout.WEST);

        JPanel pnlInPhieuInBangNhieuPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlInPhieuInBangNhieuPhai.setOpaque(false);

        JButton btnInPhieuInBangNhieuTruoc = new JButton("◀");
        btnInPhieuInBangNhieuTruoc.setMargin(new Insets(1, 6, 1, 6));
        btnInPhieuInBangNhieuTruoc.setFocusPainted(false);
        btnInPhieuInBangNhieuTruoc.addActionListener(e -> scrollToPage(hienTaiChiSoTrang - 1));

        JButton btnInPhieuInBangNhieuKeTiep = new JButton("▶");
        btnInPhieuInBangNhieuKeTiep.setMargin(new Insets(1, 6, 1, 6));
        btnInPhieuInBangNhieuKeTiep.setFocusPainted(false);
        btnInPhieuInBangNhieuKeTiep.addActionListener(e -> scrollToPage(hienTaiChiSoTrang + 1));

        lblInPhieuInBangNhieuTrang11.setFont(UngDungPhongChu.NHO_DAM);
        sldInPhieuInBangNhieuThuPhongTruot.setOpaque(false);
        sldInPhieuInBangNhieuThuPhongTruot.setPreferredSize(new Dimension(120, 20));
        sldInPhieuInBangNhieuThuPhongTruot.addChangeListener(e -> {
            lblInPhieuInBangNhieu100.setText(sldInPhieuInBangNhieuThuPhongTruot.getValue() + "%");
            if (!sldInPhieuInBangNhieuThuPhongTruot.getValueIsAdjusting()) rebuildPages();
        });
        lblInPhieuInBangNhieu100.setFont(UngDungPhongChu.NHO_DAM);

        pnlInPhieuInBangNhieuPhai.add(btnInPhieuInBangNhieuTruoc);
        pnlInPhieuInBangNhieuPhai.add(lblInPhieuInBangNhieuTrang11);
        pnlInPhieuInBangNhieuPhai.add(btnInPhieuInBangNhieuKeTiep);
        pnlInPhieuInBangNhieuPhai.add(new JSeparator(SwingConstants.VERTICAL));
        pnlInPhieuInBangNhieuPhai.add(new JLabel("Thu phóng:"));
        pnlInPhieuInBangNhieuPhai.add(sldInPhieuInBangNhieuThuPhongTruot);
        pnlInPhieuInBangNhieuPhai.add(lblInPhieuInBangNhieu100);
        pnlInPhieuInBangNhieuKhung.add(pnlInPhieuInBangNhieuPhai, BorderLayout.EAST);
        return pnlInPhieuInBangNhieuKhung;
    }

    // Dựng lại các trang
    private void rebuildPages() {
        tuoiBenhNhanCacBangDieuKhien.clear();
        pnlInPhieuInBangNhieuTrangMatVe.removeAll();

        boolean namNgang = cmpInPhieuInBangNhieuHuongGiayHopChon.getSelectedIndex() == 1;
        boolean a5 = cmpInPhieuInBangNhieuGiayHopChon.getSelectedIndex() == 1;
        double thuPhong = sldInPhieuInBangNhieuThuPhongTruot.getValue() / 100.0;

        int coSoChieuRong = a5 ? (namNgang ? 794 : 560) : (namNgang ? 1122 : 794);
        int coSoChieuCao = a5 ? (namNgang ? 560 : 794) : (namNgang ? 794 : 1122);
        int tongCotChieuRong = 0;
        for (int w : tieuChuanThanhVien.widths()) tongCotChieuRong += w;
        int tuoiBenhNhanChieuRong = Math.max(coSoChieuRong, tongCotChieuRong + 64);
        int tuoiBenhNhanChieuCao = (int) Math.round(tuoiBenhNhanChieuRong * ((double) coSoChieuCao / coSoChieuRong));

        int tieuDeChieuCao = 148;
        int bangTieuDeChieuCao = 26;
        int chuKyChieuCao = 115;
        int chanTrangChieuCao = 26;
        int cacLe = 52;

        int cacDongTong = moHinhDayDu.getRowCount();
        List<int[]> tuoiBenhNhanCacKhoang = new ArrayList<>();
        int idx = 0;
        if (cacDongTong == 0) {
            tuoiBenhNhanCacKhoang.add(new int[]{0, 0});
        } else {
            while (idx < cacDongTong) {
                boolean laDauTien = tuoiBenhNhanCacKhoang.isEmpty();
                int khaDung = tuoiBenhNhanChieuCao - cacLe - (laDauTien ? tieuDeChieuCao : 28) - bangTieuDeChieuCao - chanTrangChieuCao;
                int toiDaCacDongNoKy = Math.max(1, khaDung / CHIEU_CAO_DONG_THANH_VIEN);
                int toiDaCacDongVoiKy = Math.max(1, (khaDung - chuKyChieuCao) / CHIEU_CAO_DONG_THANH_VIEN);
                int remaining = cacDongTong - idx;
                if (remaining <= toiDaCacDongVoiKy) {
                    tuoiBenhNhanCacKhoang.add(new int[]{idx, cacDongTong});
                    idx = cacDongTong;
                } else {
                    int lay = Math.min(remaining, toiDaCacDongNoKy);
                    tuoiBenhNhanCacKhoang.add(new int[]{idx, idx + lay});
                    idx += lay;
                    if (idx == cacDongTong) {
                        // Phần chữ ký không vừa trang cuối -> tạo trang cuối riêng chỉ chứa chữ ký nếu cần,
                        // nhưng nếu take > maxRowsWithSign thì tách bớt 4 dòng sang trang sau để chữ ký luôn kèm bảng.
                        int truocBatDau = tuoiBenhNhanCacKhoang.get(tuoiBenhNhanCacKhoang.size() - 1)[0];
                        if (lay > 4) {
                            int tach = truocBatDau + Math.max(1, lay - 5);
                            tuoiBenhNhanCacKhoang.set(tuoiBenhNhanCacKhoang.size() - 1, new int[]{truocBatDau, tach});
                            tuoiBenhNhanCacKhoang.add(new int[]{tach, cacDongTong});
                        }
                    }
                }
            }
        }

        int tongSoTrang = tuoiBenhNhanCacKhoang.size();
        for (int p = 0; p < tongSoTrang; p++) {
            int[] khoang = tuoiBenhNhanCacKhoang.get(p);
            JPanel pnlInPhieuInBangNhieuGiay4 = buildSinglePage(p, tongSoTrang, khoang[0], khoang[1], tuoiBenhNhanChieuRong, tuoiBenhNhanChieuCao);
            tuoiBenhNhanCacBangDieuKhien.add(pnlInPhieuInBangNhieuGiay4);

            JPanel pnlInPhieuInBangNhieuBao = wrapZoomed(pnlInPhieuInBangNhieuGiay4, tuoiBenhNhanChieuRong, tuoiBenhNhanChieuCao, thuPhong);
            pnlInPhieuInBangNhieuBao.setAlignmentX(Component.CENTER_ALIGNMENT);
            pnlInPhieuInBangNhieuTrangMatVe.add(pnlInPhieuInBangNhieuBao);
            if (p < tongSoTrang - 1) pnlInPhieuInBangNhieuTrangMatVe.add(Box.createVerticalStrut(18));
        }

        hienTaiChiSoTrang = Math.min(hienTaiChiSoTrang, Math.max(0, tongSoTrang - 1));
        lblInPhieuInBangNhieuTrang11.setText("Trang " + (hienTaiChiSoTrang + 1) + " / " + tongSoTrang);
        lblInPhieuInBangNhieuDuoiTrangThai.setText(String.format("Tổng số: %d dòng | %d trang | %s",
                cacDongTong, tongSoTrang, Objects.toString(tieuChuanThanhVien.categoryLabel(), tieuChuanThanhVien.formCode())));
        pnlInPhieuInBangNhieuTrangMatVe.revalidate();
        pnlInPhieuInBangNhieuTrangMatVe.repaint();
    }

    // Dựng đơn lẻ trang
    private JPanel buildSinglePage(int pageIdx, int totalPages, int startRow, int endRow, int pageW, int pageH) {
        JPanel pnlInPhieuInBangNhieuGiay3 = new JPanel(new BorderLayout(0, 8));
        pnlInPhieuInBangNhieuGiay3.setBackground(Color.WHITE);
        pnlInPhieuInBangNhieuGiay3.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(145, 150, 158), 1),
                new EmptyBorder(24, 28, 22, 28)));
        pnlInPhieuInBangNhieuGiay3.setPreferredSize(new Dimension(pageW, pageH));

        if (pageIdx == 0) {
            pnlInPhieuInBangNhieuGiay3.add(buildFirstPageNorth(), BorderLayout.NORTH);
        } else {
            JLabel lblInPhieuInBangNhieuTiepTheo = new JLabel(tieuChuanThanhVien.reportTitle() + " (tiếp theo)", SwingConstants.CENTER);
            lblInPhieuInBangNhieuTiepTheo.setFont(UngDungPhongChu.NHO_DAM);
            lblInPhieuInBangNhieuTiepTheo.setForeground(new Color(71, 85, 105));
            lblInPhieuInBangNhieuTiepTheo.setBorder(new EmptyBorder(0, 0, 4, 0));
            pnlInPhieuInBangNhieuGiay3.add(lblInPhieuInBangNhieuTiepTheo, BorderLayout.NORTH);
        }

        DefaultTableModel latCat = new DefaultTableModel(tieuChuanThanhVien.columns(), 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (int r = startRow; r < endRow; r++) {
            Object[] dong = new Object[moHinhDayDu.getColumnCount()];
            for (int c = 0; c < dong.length; c++) dong[c] = moHinhDayDu.getValueAt(r, c);
            latCat.addRow(dong);
        }

        JTable tblInPhieuInBangNhieuTuoiBenhNhan = createStyledTable(latCat, true);
        JPanel pnlInPhieuInBangNhieuHop = new JPanel(new BorderLayout());
        pnlInPhieuInBangNhieuHop.setOpaque(false);
        pnlInPhieuInBangNhieuHop.add(tblInPhieuInBangNhieuTuoiBenhNhan.getTableHeader(), BorderLayout.NORTH);
        pnlInPhieuInBangNhieuHop.add(tblInPhieuInBangNhieuTuoiBenhNhan, BorderLayout.CENTER);

        JPanel pnlInPhieuInBangNhieuGiua = new JPanel(new BorderLayout());
        pnlInPhieuInBangNhieuGiua.setOpaque(false);
        pnlInPhieuInBangNhieuGiua.add(pnlInPhieuInBangNhieuHop, BorderLayout.NORTH);
        pnlInPhieuInBangNhieuGiay3.add(pnlInPhieuInBangNhieuGiua, BorderLayout.CENTER);

        JPanel pnlInPhieuInBangNhieuPhiaDuoi = new JPanel(new BorderLayout(0, 6));
        pnlInPhieuInBangNhieuPhiaDuoi.setOpaque(false);
        if (pageIdx == totalPages - 1) {
            pnlInPhieuInBangNhieuPhiaDuoi.add(buildSignatureBlock(), BorderLayout.CENTER);
        }
        JLabel lblInPhieuInBangNhieuTrang = new JLabel("Trang " + (pageIdx + 1) + " / " + totalPages, SwingConstants.RIGHT);
        lblInPhieuInBangNhieuTrang.setFont(UngDungPhongChu.NHO);
        lblInPhieuInBangNhieuTrang.setForeground(new Color(90, 98, 110));
        pnlInPhieuInBangNhieuPhiaDuoi.add(lblInPhieuInBangNhieuTrang, BorderLayout.SOUTH);
        pnlInPhieuInBangNhieuGiay3.add(pnlInPhieuInBangNhieuPhiaDuoi, BorderLayout.SOUTH);

        pnlInPhieuInBangNhieuGiay3.setSize(pageW, pageH);
        pnlInPhieuInBangNhieuGiay3.doLayout();
        return pnlInPhieuInBangNhieuGiay3;
    }

    // Dựng đầu tiên trang phía trên
    private JPanel buildFirstPageNorth() {
        ThongTinCoSoIn.FacilityInfo info = ThongTinCoSoIn.current();
        JPanel pnlInPhieuInBangNhieuTieuDeTren = new JPanel(new BorderLayout(16, 4));
        pnlInPhieuInBangNhieuTieuDeTren.setOpaque(false);

        JPanel pnlInPhieuInBangNhieuCoSoHop = new JPanel(new GridLayout(0, 1, 0, 2));
        pnlInPhieuInBangNhieuCoSoHop.setOpaque(false);
        JLabel lblInPhieuInBangNhieuGov = new JLabel(info.upperGoverningBody());
        lblInPhieuInBangNhieuGov.setFont(UngDungPhongChu.NHO);
        JLabel lblInPhieuInBangNhieuFac = new JLabel(info.upperFacilityName());
        lblInPhieuInBangNhieuFac.setFont(UngDungPhongChu.THAN_DAM);
        String dongDiaChi = info.address() + (info.phone().isBlank() ? "" : (info.address().isBlank() ? "ĐT: " : " - ĐT: ") + info.phone());
        JLabel lblInPhieuInBangNhieuAddr = new JLabel(dongDiaChi);
        lblInPhieuInBangNhieuAddr.setFont(UngDungPhongChu.NHO);
        if (!info.upperGoverningBody().isBlank()) pnlInPhieuInBangNhieuCoSoHop.add(lblInPhieuInBangNhieuGov);
        if (!info.upperFacilityName().isBlank()) pnlInPhieuInBangNhieuCoSoHop.add(lblInPhieuInBangNhieuFac);
        if (!dongDiaChi.isBlank()) pnlInPhieuInBangNhieuCoSoHop.add(lblInPhieuInBangNhieuAddr);

        JPanel pnlInPhieuInBangNhieuSieuDuLieuHop = new JPanel(new GridLayout(0, 1, 0, 2));
        pnlInPhieuInBangNhieuSieuDuLieuHop.setOpaque(false);
        JLabel lblInPhieuInBangNhieuBieuMau = new JLabel(Objects.toString(tieuChuanThanhVien.formCode(), ""), SwingConstants.RIGHT);
        lblInPhieuInBangNhieuBieuMau.setFont(UngDungPhongChu.THAN_DAM);
        JLabel lblInPhieuInBangNhieuNgayIn = new JLabel("Ngày in: " + DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy").format(LocalDateTime.now()), SwingConstants.RIGHT);
        lblInPhieuInBangNhieuNgayIn.setFont(UngDungPhongChu.NHO);
        pnlInPhieuInBangNhieuSieuDuLieuHop.add(lblInPhieuInBangNhieuBieuMau);
        pnlInPhieuInBangNhieuSieuDuLieuHop.add(lblInPhieuInBangNhieuNgayIn);

        pnlInPhieuInBangNhieuTieuDeTren.add(pnlInPhieuInBangNhieuCoSoHop, BorderLayout.WEST);
        pnlInPhieuInBangNhieuTieuDeTren.add(pnlInPhieuInBangNhieuSieuDuLieuHop, BorderLayout.EAST);

        JPanel pnlInPhieuInBangNhieuTieuDe = new JPanel(new GridLayout(0, 1, 0, 4));
        pnlInPhieuInBangNhieuTieuDe.setOpaque(false);
        pnlInPhieuInBangNhieuTieuDe.setBorder(new EmptyBorder(8, 0, 4, 0));
        JLabel lblInPhieuInBangNhieuTieuDe = new JLabel(tieuChuanThanhVien.reportTitle(), SwingConstants.CENTER);
        lblInPhieuInBangNhieuTieuDe.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.BOLD, 16));
        lblInPhieuInBangNhieuTieuDe.setForeground(new Color(15, 23, 42));
        pnlInPhieuInBangNhieuTieuDe.add(lblInPhieuInBangNhieuTieuDe);

        if (tieuChuanThanhVien.subtitle() != null && !tieuChuanThanhVien.subtitle().isBlank()) {
            JLabel lblInPhieuInBangNhieuPhu = new JLabel(tieuChuanThanhVien.subtitle(), SwingConstants.CENTER);
            lblInPhieuInBangNhieuPhu.setFont(UngDungPhongChu.NHO);
            lblInPhieuInBangNhieuPhu.setForeground(new Color(71, 85, 105));
            pnlInPhieuInBangNhieuTieuDe.add(lblInPhieuInBangNhieuPhu);
        }

        JPanel pnlInPhieuInBangNhieuPhiaTren = new JPanel(new BorderLayout());
        pnlInPhieuInBangNhieuPhiaTren.setOpaque(false);
        pnlInPhieuInBangNhieuPhiaTren.add(pnlInPhieuInBangNhieuTieuDeTren, BorderLayout.NORTH);
        pnlInPhieuInBangNhieuPhiaTren.add(pnlInPhieuInBangNhieuTieuDe, BorderLayout.CENTER);
        return pnlInPhieuInBangNhieuPhiaTren;
    }

    // Dựng chữ ký khối
    private JPanel buildSignatureBlock() {
        JPanel pnlInPhieuInBangNhieuKy = new JPanel(new GridLayout(1, 2, 40, 0));
        pnlInPhieuInBangNhieuKy.setOpaque(false);
        pnlInPhieuInBangNhieuKy.setBorder(new EmptyBorder(12, 20, 4, 20));

        String nguoiDungDayDu = NguoiDungPhien.getInstance().getFullName();
        if (nguoiDungDayDu == null || nguoiDungDayDu.isBlank()) nguoiDungDayDu = NguoiDungPhien.getInstance().getUsername();
        String homNay = DateTimeFormatter.ofPattern("'Ngày' dd 'tháng' MM 'năm' yyyy").format(LocalDateTime.now());

        pnlInPhieuInBangNhieuKy.add(signColumn(tieuChuanThanhVien.leftSigner(), "(Ký, ghi rõ họ tên)", nguoiDungDayDu));
        pnlInPhieuInBangNhieuKy.add(signColumn(tieuChuanThanhVien.rightSigner(), homNay, "(Ký, đóng dấu)"));
        return pnlInPhieuInBangNhieuKy;
    }

    // Tạo vùng ký tên cột
    private static JPanel signColumn(String title, String sub, String name) {
        JPanel pnlInPhieuInBangNhieuKhung2 = new JPanel(new GridLayout(0, 1, 0, 3));
        pnlInPhieuInBangNhieuKhung2.setOpaque(false);
        JLabel lblInPhieuInBangNhieuTieuDePhu = new JLabel(sub, SwingConstants.CENTER);
        lblInPhieuInBangNhieuTieuDePhu.setFont(UngDungPhongChu.NHO);
        JLabel lblInPhieuInBangNhieuTieuDe2 = new JLabel(title, SwingConstants.CENTER);
        lblInPhieuInBangNhieuTieuDe2.setFont(UngDungPhongChu.THAN_DAM);
        JLabel lblInPhieuInBangNhieuKhoangTrang = new JLabel(" ", SwingConstants.CENTER);
        lblInPhieuInBangNhieuKhoangTrang.setPreferredSize(new Dimension(10, 36));
        JLabel lblInPhieuInBangNhieuTen = new JLabel(name == null ? "" : name, SwingConstants.CENTER);
        lblInPhieuInBangNhieuTen.setFont(UngDungPhongChu.THAN_DAM);
        pnlInPhieuInBangNhieuKhung2.add(lblInPhieuInBangNhieuTieuDePhu);
        pnlInPhieuInBangNhieuKhung2.add(lblInPhieuInBangNhieuTieuDe2);
        pnlInPhieuInBangNhieuKhung2.add(lblInPhieuInBangNhieuKhoangTrang);
        pnlInPhieuInBangNhieuKhung2.add(lblInPhieuInBangNhieuTen);
        return pnlInPhieuInBangNhieuKhung2;
    }

    // Bọc giao diện thu phóng
    private static JPanel wrapZoomed(JPanel pnlInPhieuInBangNhieuGiay, int pageW, int pageH, double zoom) {
        if (Math.abs(zoom - 1.0) < 0.01) return pnlInPhieuInBangNhieuGiay;
        int zw = (int) Math.round(pageW * zoom);
        int zh = (int) Math.round(pageH * zoom);
        JPanel pnlInPhieuInBangNhieuZoomed = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.scale(zoom, zoom);
                pnlInPhieuInBangNhieuGiay.printAll(g2);
                g2.dispose();
            }
        };
        pnlInPhieuInBangNhieuZoomed.setBackground(Color.WHITE);
        pnlInPhieuInBangNhieuZoomed.setPreferredSize(new Dimension(zw, zh));
        pnlInPhieuInBangNhieuZoomed.setMaximumSize(new Dimension(zw, zh));
        return pnlInPhieuInBangNhieuZoomed;
    }

    // Tạo styled bảng
    private JTable createStyledTable(DefaultTableModel model, boolean forPrint) {
        JTable tblInPhieuInBangNhieuDanhSach = new JTable(model);
        tblInPhieuInBangNhieuDanhSach.setFont(UngDungPhongChu.THAN);
        tblInPhieuInBangNhieuDanhSach.setRowHeight(CHIEU_CAO_DONG_THANH_VIEN);
        tblInPhieuInBangNhieuDanhSach.setGridColor(VIEN_THANH_VIEN);
        tblInPhieuInBangNhieuDanhSach.setShowGrid(true);
        tblInPhieuInBangNhieuDanhSach.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        tblInPhieuInBangNhieuDanhSach.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        tblInPhieuInBangNhieuDanhSach.getTableHeader().setBackground(TIEU_DE_MAU_NEN);
        tblInPhieuInBangNhieuDanhSach.getTableHeader().setPreferredSize(new Dimension(0, 26));
        tblInPhieuInBangNhieuDanhSach.getTableHeader().setReorderingAllowed(false);

        for (int i = 0; i < tieuChuanThanhVien.widths().length && i < tblInPhieuInBangNhieuDanhSach.getColumnModel().getColumnCount(); i++) {
            var col = tblInPhieuInBangNhieuDanhSach.getColumnModel().getColumn(i);
            col.setPreferredWidth(tieuChuanThanhVien.widths()[i]);
            final int canLe = i < tieuChuanThanhVien.alignments().length ? tieuChuanThanhVien.alignments()[i] : SwingConstants.LEFT;
            col.setCellRenderer(new DefaultTableCellRenderer() {
                // Hiển thị nội dung từng ô trong bảng
                @Override
                public Component getTableCellRendererComponent(JTable tblInPhieuInBangNhieuDanhSach2, Object val, boolean sel, boolean foc, int r, int c) {
                    super.getTableCellRendererComponent(tblInPhieuInBangNhieuDanhSach2, val, !forPrint && sel, false, r, c);
                    setHorizontalAlignment(canLe);
                    setBorder(new EmptyBorder(0, 6, 0, 6));
                    if (forPrint) {
                        setBackground(Color.WHITE);
                        setForeground(Color.BLACK);
                    }
                    return this;
                }
            });
        }
        return tblInPhieuInBangNhieuDanhSach;
    }

    // Cuộn tới đến trang
    private void scrollToPage(int index) {
        if (tuoiBenhNhanCacBangDieuKhien.isEmpty()) return;
        hienTaiChiSoTrang = Math.max(0, Math.min(tuoiBenhNhanCacBangDieuKhien.size() - 1, index));
        lblInPhieuInBangNhieuTrang11.setText("Trang " + (hienTaiChiSoTrang + 1) + " / " + tuoiBenhNhanCacBangDieuKhien.size());
        Component dich = pnlInPhieuInBangNhieuTrangMatVe.getComponent(hienTaiChiSoTrang * 2);
        if (dich instanceof JComponent cmpInPhieuInBangNhieuJc) {
            pnlInPhieuInBangNhieuTrangMatVe.scrollRectToVisible(cmpInPhieuInBangNhieuJc.getBounds());
        }
    }

    // In document
    public void printDocument() {
        if (tuoiBenhNhanCacBangDieuKhien.isEmpty()) return;
        List<JPanel> dichCacTrang = resolvePagesToPrint();
        if (dichCacTrang.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Khoảng trang in không hợp lệ.", "In Tài Liệu", JOptionPane.WARNING_MESSAGE);
            return;
        }

        PrinterJob congViec = PrinterJob.getPrinterJob();
        congViec.setJobName(tieuChuanThanhVien.reportTitle());
        if (cmpInPhieuInBangNhieuMayInHopChon.getSelectedItem() instanceof PrintService ps) {
            try { congViec.setPrintService(ps); } catch (PrinterException ignored) {}
        }

        PageFormat pf = congViec.defaultPage();
        boolean namNgang = cmpInPhieuInBangNhieuHuongGiayHopChon.getSelectedIndex() == 1;
        boolean a5 = cmpInPhieuInBangNhieuGiayHopChon.getSelectedIndex() == 1;
        Paper p = pf.getPaper();
        double wPt = a5 ? 419.53 : 595.28;
        double hPt = a5 ? 595.28 : 841.89;
        p.setSize(wPt, hPt);
        p.setImageableArea(18, 18, wPt - 36, hPt - 36);
        pf.setPaper(p);
        pf.setOrientation(namNgang ? PageFormat.LANDSCAPE : PageFormat.PORTRAIT);

        congViec.setPrintable((Graphics g, PageFormat pageFormat, int pageIndex) -> {
            if (pageIndex < 0 || pageIndex >= dichCacTrang.size()) return Printable.NO_SUCH_PAGE;
            JPanel pnlInPhieuInBangNhieuGiay2 = dichCacTrang.get(pageIndex);
            Graphics2D g2 = (Graphics2D) g;
            g2.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            double tyLeX = pageFormat.getImageableWidth() / Math.max(1, pnlInPhieuInBangNhieuGiay2.getWidth());
            double tyLeY = pageFormat.getImageableHeight() / Math.max(1, pnlInPhieuInBangNhieuGiay2.getHeight());
            double tyLe = Math.min(1.0, Math.min(tyLeX, tyLeY));
            g2.scale(tyLe, tyLe);
            pnlInPhieuInBangNhieuGiay2.printAll(g2);
            return Printable.PAGE_EXISTS;
        }, pf);

        PrintRequestAttributeSet attrs = new HashPrintRequestAttributeSet();
        attrs.add(new Copies((Integer) spnInPhieuInBangNhieuBanSaoSoBanSao.getValue()));
        attrs.add(namNgang ? OrientationRequested.LANDSCAPE : OrientationRequested.PORTRAIT);
        if (chkInPhieuInBangNhieuIn2Mat.isSelected()) attrs.add(Sides.DUPLEX);

        boolean tiepTuc = chkInPhieuInBangNhieuInTuDong.isSelected() || congViec.printDialog(attrs);
        if (!tiepTuc) return;
        try {
            congViec.print(attrs);
            if (!chkInPhieuInBangNhieuInTiep.isSelected() && batDong != null) batDong.run();
        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(this, "Không thể in tài liệu: " + ex.getMessage(), "Lỗi In", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Xác định các trang đến in
    private List<JPanel> resolvePagesToPrint() {
        int cheDo = cmpInPhieuInBangNhieuPhamViHopChon.getSelectedIndex();
        if (cheDo == 1) {
            return List.of(tuoiBenhNhanCacBangDieuKhien.get(Math.min(hienTaiChiSoTrang, tuoiBenhNhanCacBangDieuKhien.size() - 1)));
        }
        if (cheDo == 2) {
            Set<Integer> cacChiSo = new LinkedHashSet<>();
            String tho = txtInPhieuInBangNhieuTuoiBenhNhanKhoang.getText().trim();
            if (tho.isEmpty()) return List.of();
            for (String maXacThuc : tho.split(",")) {
                String t = maXacThuc.trim();
                if (t.isEmpty()) continue;
                try {
                    if (t.contains("-")) {
                        String[] cacPhan = t.split("-", 2);
                        int batDau = Integer.parseInt(cacPhan[0].trim());
                        int ketThuc = Integer.parseInt(cacPhan[1].trim());
                        for (int i = Math.min(batDau, ketThuc); i <= Math.max(batDau, ketThuc); i++) {
                            if (i >= 1 && i <= tuoiBenhNhanCacBangDieuKhien.size()) cacChiSo.add(i - 1);
                        }
                    } else {
                        int p = Integer.parseInt(t);
                        if (p >= 1 && p <= tuoiBenhNhanCacBangDieuKhien.size()) cacChiSo.add(p - 1);
                    }
                } catch (NumberFormatException ex) {
                    return List.of();
                }
            }
            List<JPanel> dauRa = new ArrayList<>();
            for (int i : cacChiSo) dauRa.add(tuoiBenhNhanCacBangDieuKhien.get(i));
            return dauRa;
        }
        return tuoiBenhNhanCacBangDieuKhien;
    }

    private void exportMultiPagePdf() {
        if (tuoiBenhNhanCacBangDieuKhien.isEmpty()) return;
        List<JPanel> cacTrang = resolvePagesToPrint();
        if (cacTrang.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Khoảng trang in không hợp lệ.", "Xuất PDF", JOptionPane.WARNING_MESSAGE);
            return;
        }
        boolean namNgang = cmpInPhieuInBangNhieuHuongGiayHopChon.getSelectedIndex() == 1;
        boolean a5 = cmpInPhieuInBangNhieuGiayHopChon.getSelectedIndex() == 1;
        PhieuInUi.exportPagesAsPdf(this, cacTrang, tieuChuanThanhVien.defaultExportName(), namNgang, a5);
    }

    // Lấy trang số lượng
    public int getPageCount() { return tuoiBenhNhanCacBangDieuKhien.size(); }
    // Lấy dòng số lượng
    public int getRowCount() { return moHinhDayDu.getRowCount(); }

    // Tạo mục tiêu đề
    private static JLabel sectionTitle(String text) {
        JLabel lblInPhieuInBangNhieuThongTin = new JLabel(text);
        lblInPhieuInBangNhieuThongTin.setFont(UngDungPhongChu.NHO_DAM);
        lblInPhieuInBangNhieuThongTin.setForeground(new Color(45, 55, 72));
        lblInPhieuInBangNhieuThongTin.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblInPhieuInBangNhieuThongTin.setBorder(new EmptyBorder(0, 0, 3, 0));
        return lblInPhieuInBangNhieuThongTin;
    }

    // Định kiểu giao diện hộp chọn
    private static void styleCombo(JComboBox<?> cboInPhieuInBangNhieuLuaChon) {
        cboInPhieuInBangNhieuLuaChon.setFont(UngDungPhongChu.NHO);
        cboInPhieuInBangNhieuLuaChon.setMaximumSize(new Dimension(194, 24));
        cboInPhieuInBangNhieuLuaChon.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    // Xử lý side nút bấm
    private static JButton sideButton(String text, Icon icon) {
        JButton btnInPhieuInBangNhieuThaoTac = icon != null ? new JButton(text, icon) : new JButton(text);
        btnInPhieuInBangNhieuThaoTac.setFont(UngDungPhongChu.NHO_DAM);
        btnInPhieuInBangNhieuThaoTac.setFocusPainted(false);
        btnInPhieuInBangNhieuThaoTac.setMaximumSize(new Dimension(194, 30));
        btnInPhieuInBangNhieuThaoTac.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnInPhieuInBangNhieuThaoTac.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btnInPhieuInBangNhieuThaoTac;
    }
}
