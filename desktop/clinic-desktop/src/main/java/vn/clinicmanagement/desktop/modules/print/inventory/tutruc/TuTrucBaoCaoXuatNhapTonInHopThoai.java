package vn.clinicmanagement.desktop.modules.print.inventory.tutruc;

import vn.clinicmanagement.desktop.core.print.PhieuInUi;
import vn.clinicmanagement.desktop.modules.cabinet.*;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.awt.event.ActionEvent;
import java.awt.print.PrinterJob;
import java.io.File;
import java.util.Objects;

/**
 * Màn hình toàn màn hình "JTuongTech - Báo cáo xuất nhập tồn - [50004] - TH_005_BaoCaoNhapXuatTonThuoc.xls"
 * mở khi bấm OK ở hộp thoại Tùy Chọn Báo Cáo.
 */
public final class TuTrucBaoCaoXuatNhapTonInHopThoai extends JDialog {
    private static final String TIEU_DE = "Báo cáo xuất nhập tồn tủ trực";
    public enum ReportTemplate { XUAT_NHAP_TON, HAO_PHI_KHOA_PHONG }

    private static final Color VIEN_THANH_VIEN = new Color(195, 199, 205);
    private static final Color MAU_PHONG_NEN = new Color(138, 142, 148);
    private static final Color SAC_XANH_LA = new Color(226, 240, 217);

    private final ReportTemplate mauThanhVien2;
    private final String tenKhoThanhVien;
    private final String tuVanBanThanhVien;
    private final String vanBanDen;
    private final String nhanNhomThanhVien;
    private final JPanel pnlInKhoTuTrucBaoCaoGiay;
    private final JLabel lblInKhoTuTrucBaoCao100 = new JLabel("100%");
    private final DefaultTableModel moHinhDuLieu;

    public TuTrucBaoCaoXuatNhapTonInHopThoai(
            Window owner,
            String warehouseName,
            String fromText,
            String untilText,
            String groupLabel) {
        this(owner, ReportTemplate.XUAT_NHAP_TON, warehouseName, fromText, untilText, groupLabel);
    }

    public TuTrucBaoCaoXuatNhapTonInHopThoai(
            Window owner,
            ReportTemplate template,
            String warehouseName,
            String fromText,
            String untilText,
            String groupLabel) {
        super(owner, buildTitle(), ModalityType.MODELESS);
        this.mauThanhVien2 = template == null ? ReportTemplate.XUAT_NHAP_TON : template;
        this.tenKhoThanhVien = (warehouseName == null || warehouseName.isBlank()) ? "Kho hóa chất" : warehouseName;
        this.tuVanBanThanhVien = fromText;
        this.vanBanDen = untilText;
        this.nhanNhomThanhVien = (groupLabel == null || groupLabel.isBlank()) ? "(Không nhóm dữ liệu)" : groupLabel;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
        setLayout(new BorderLayout());
        getContentPane().setBackground(new Color(242, 243, 245));

        add(buildLeftControls(), BorderLayout.WEST);

        JTabbedPane tabInKhoTuTrucBaoCaoThe = new JTabbedPane();
        tabInKhoTuTrucBaoCaoThe.setFont(UngDungPhongChu.THAN);

        pnlInKhoTuTrucBaoCaoGiay = buildPaperPanel();
        JPanel pnlInKhoTuTrucBaoCaoMatVe = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 18));
        pnlInKhoTuTrucBaoCaoMatVe.setBackground(MAU_PHONG_NEN);
        pnlInKhoTuTrucBaoCaoMatVe.add(pnlInKhoTuTrucBaoCaoGiay);
        JScrollPane scrInKhoTuTrucBaoCaoXemTruocKhungCuon = new JScrollPane(pnlInKhoTuTrucBaoCaoMatVe,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrInKhoTuTrucBaoCaoXemTruocKhungCuon.setBorder(null);
        tabInKhoTuTrucBaoCaoThe.addTab("Bản In", scrInKhoTuTrucBaoCaoXemTruocKhungCuon);

        String[] cols = this.mauThanhVien2 == ReportTemplate.HAO_PHI_KHOA_PHONG
                ? new String[]{"STT", "Mã thuốc/vật tư", "Tên thuốc - Vật tư", "Hãng SX, Nước SX", "Đơn Vị", "Số lượng", "Đơn giá", "Thành tiền"}
                : new String[]{"STT", "Mã thuốc", "Tên thuốc", "Đơn vị tính", "Số lô", "Hạn sử dụng",
                "Tồn đầu kỳ", "SL Nhập", "Thành tiền Nhập", "SL Xuất", "Thành tiền Xuất", "Tồn cuối kỳ"};
        moHinhDuLieu = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable tblInKhoTuTrucBaoCaoDuLieu = new JTable(moHinhDuLieu);
        tblInKhoTuTrucBaoCaoDuLieu.setRowHeight(24);
        tblInKhoTuTrucBaoCaoDuLieu.setFont(UngDungPhongChu.THAN);
        tblInKhoTuTrucBaoCaoDuLieu.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        JScrollPane scrInKhoTuTrucBaoCaoDuLieuKhungCuon = new JScrollPane(tblInKhoTuTrucBaoCaoDuLieu);
        tabInKhoTuTrucBaoCaoThe.addTab("Dữ Liệu", scrInKhoTuTrucBaoCaoDuLieuKhungCuon);

        add(tabInKhoTuTrucBaoCaoThe, BorderLayout.CENTER);
        add(buildBottomBar(), BorderLayout.SOUTH);

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("control P"), "print");
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("meta P"), "print");
        getRootPane().getActionMap().put("print", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { printBaoCaoXuatNhapTonTuTruc(); }
        });
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "closeWindow");
        getRootPane().getActionMap().put("closeWindow", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { dispose(); }
        });
    }

    // Dựng bên trái controls
    private JPanel buildLeftControls() {
        JPanel pnlInKhoTuTrucBaoCaoBen = new JPanel();
        pnlInKhoTuTrucBaoCaoBen.setLayout(new BoxLayout(pnlInKhoTuTrucBaoCaoBen, BoxLayout.Y_AXIS));
        pnlInKhoTuTrucBaoCaoBen.setBackground(new Color(242, 243, 245));
        pnlInKhoTuTrucBaoCaoBen.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 0, 1, VIEN_THANH_VIEN),
                new EmptyBorder(8, 8, 8, 8)));
        pnlInKhoTuTrucBaoCaoBen.setPreferredSize(new Dimension(176, 100));

        // Top print button + copies
        JPanel pnlInKhoTuTrucBaoCaoInTren = new JPanel(new BorderLayout(6, 0));
        pnlInKhoTuTrucBaoCaoInTren.setOpaque(false);
        pnlInKhoTuTrucBaoCaoInTren.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInKhoTuTrucBaoCaoInTren.setMaximumSize(new Dimension(160, 68));

        JButton btnInKhoTuTrucBaoCaoIn = new JButton("<html><center>In<br>(Ctrl+P)</center></html>", printerIcon());
        btnInKhoTuTrucBaoCaoIn.setFont(UngDungPhongChu.NHO);
        btnInKhoTuTrucBaoCaoIn.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInKhoTuTrucBaoCaoIn.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInKhoTuTrucBaoCaoIn.setPreferredSize(new Dimension(70, 64));
        btnInKhoTuTrucBaoCaoIn.setFocusPainted(false);
        btnInKhoTuTrucBaoCaoIn.addActionListener(e -> printBaoCaoXuatNhapTonTuTruc());
        pnlInKhoTuTrucBaoCaoInTren.add(btnInKhoTuTrucBaoCaoIn, BorderLayout.WEST);

        JPanel pnlInKhoTuTrucBaoCaoBanSao = new JPanel();
        pnlInKhoTuTrucBaoCaoBanSao.setLayout(new BoxLayout(pnlInKhoTuTrucBaoCaoBanSao, BoxLayout.Y_AXIS));
        pnlInKhoTuTrucBaoCaoBanSao.setOpaque(false);
        JPanel pnlInKhoTuTrucBaoCaoDongBanSao = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        pnlInKhoTuTrucBaoCaoDongBanSao.setOpaque(false);
        JLabel lblInKhoTuTrucBaoCaoBanIn = new JLabel("Bản in");
        lblInKhoTuTrucBaoCaoBanIn.setFont(UngDungPhongChu.CHU_RAT_NHO);
        JSpinner spnInKhoTuTrucBaoCaoBanSaoBoChonSo = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
        spnInKhoTuTrucBaoCaoBanSaoBoChonSo.setFont(UngDungPhongChu.NHO);
        spnInKhoTuTrucBaoCaoBanSaoBoChonSo.setPreferredSize(new Dimension(42, 20));
        pnlInKhoTuTrucBaoCaoDongBanSao.add(lblInKhoTuTrucBaoCaoBanIn);
        pnlInKhoTuTrucBaoCaoDongBanSao.add(spnInKhoTuTrucBaoCaoBanSaoBoChonSo);

        JCheckBox chkInKhoTuTrucBaoCaoInTuDong = new JCheckBox("In tự động");
        chkInKhoTuTrucBaoCaoInTuDong.setFont(UngDungPhongChu.CHU_RAT_NHO);
        chkInKhoTuTrucBaoCaoInTuDong.setOpaque(false);
        JCheckBox chkInKhoTuTrucBaoCaoInTiep = new JCheckBox("In tiếp");
        chkInKhoTuTrucBaoCaoInTiep.setFont(UngDungPhongChu.CHU_RAT_NHO);
        chkInKhoTuTrucBaoCaoInTiep.setOpaque(false);

        pnlInKhoTuTrucBaoCaoBanSao.add(pnlInKhoTuTrucBaoCaoDongBanSao);
        pnlInKhoTuTrucBaoCaoBanSao.add(chkInKhoTuTrucBaoCaoInTuDong);
        pnlInKhoTuTrucBaoCaoBanSao.add(chkInKhoTuTrucBaoCaoInTiep);
        pnlInKhoTuTrucBaoCaoInTren.add(pnlInKhoTuTrucBaoCaoBanSao, BorderLayout.CENTER);
        pnlInKhoTuTrucBaoCaoBen.add(pnlInKhoTuTrucBaoCaoInTren);
        pnlInKhoTuTrucBaoCaoBen.add(Box.createVerticalStrut(10));

        // Máy In
        pnlInKhoTuTrucBaoCaoBen.add(sectionLabel("Máy In"));
        JComboBox<String> cmpInKhoTuTrucBaoCaoMayInHopChon = new JComboBox<>();
        cmpInKhoTuTrucBaoCaoMayInHopChon.setFont(UngDungPhongChu.NHO);
        PrintService[] cacDichVu = PrintServiceLookup.lookupPrintServices(null, null);
        if (cacDichVu.length == 0) cmpInKhoTuTrucBaoCaoMayInHopChon.addItem("Máy in mặc định");
        else for (PrintService ps : cacDichVu) cmpInKhoTuTrucBaoCaoMayInHopChon.addItem(ps.getName());
        sizeCombo(cmpInKhoTuTrucBaoCaoMayInHopChon);
        pnlInKhoTuTrucBaoCaoBen.add(cmpInKhoTuTrucBaoCaoMayInHopChon);
        pnlInKhoTuTrucBaoCaoBen.add(Box.createVerticalStrut(4));

        JComboBox<String> cmpInKhoTuTrucBaoCaoKhayHopChon = new JComboBox<>(new String[]{"Tự động chọn khay"});
        cmpInKhoTuTrucBaoCaoKhayHopChon.setFont(UngDungPhongChu.NHO);
        sizeCombo(cmpInKhoTuTrucBaoCaoKhayHopChon);
        pnlInKhoTuTrucBaoCaoBen.add(cmpInKhoTuTrucBaoCaoKhayHopChon);
        pnlInKhoTuTrucBaoCaoBen.add(Box.createVerticalStrut(4));

        JLabel lblInKhoTuTrucBaoCaoCauHinhMayIn = new JLabel("<html><u>Cấu hình máy in</u></html>");
        lblInKhoTuTrucBaoCaoCauHinhMayIn.setFont(UngDungPhongChu.NHO);
        lblInKhoTuTrucBaoCaoCauHinhMayIn.setForeground(new Color(0, 85, 200));
        lblInKhoTuTrucBaoCaoCauHinhMayIn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblInKhoTuTrucBaoCaoCauHinhMayIn.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblInKhoTuTrucBaoCaoCauHinhMayIn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { PrinterJob.getPrinterJob().pageDialog(PrinterJob.getPrinterJob().defaultPage()); }
        });
        pnlInKhoTuTrucBaoCaoBen.add(lblInKhoTuTrucBaoCaoCauHinhMayIn);
        pnlInKhoTuTrucBaoCaoBen.add(Box.createVerticalStrut(10));

        // Tùy Chọn
        pnlInKhoTuTrucBaoCaoBen.add(sectionLabel("Tùy Chọn"));
        JComboBox<String> cmpInKhoTuTrucBaoCaoTuoiBenhNhanKhoangHopChon = new JComboBox<>(new String[]{"In tất cả các trang", "Trang hiện tại", "Chọn trang"});
        cmpInKhoTuTrucBaoCaoTuoiBenhNhanKhoangHopChon.setFont(UngDungPhongChu.NHO);
        sizeCombo(cmpInKhoTuTrucBaoCaoTuoiBenhNhanKhoangHopChon);
        pnlInKhoTuTrucBaoCaoBen.add(cmpInKhoTuTrucBaoCaoTuoiBenhNhanKhoangHopChon);
        pnlInKhoTuTrucBaoCaoBen.add(Box.createVerticalStrut(4));

        JPanel pnlInKhoTuTrucBaoCaoDongTuoiBenhNhan = new JPanel(new BorderLayout(4, 0));
        pnlInKhoTuTrucBaoCaoDongTuoiBenhNhan.setOpaque(false);
        pnlInKhoTuTrucBaoCaoDongTuoiBenhNhan.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInKhoTuTrucBaoCaoDongTuoiBenhNhan.setMaximumSize(new Dimension(160, 24));
        JLabel lblInKhoTuTrucBaoCaoTrangIn = new JLabel("Trang in :");
        lblInKhoTuTrucBaoCaoTrangIn.setFont(UngDungPhongChu.NHO);
        JTextField txtInKhoTuTrucBaoCaoTuoiBenhNhan = new JTextField();
        txtInKhoTuTrucBaoCaoTuoiBenhNhan.setFont(UngDungPhongChu.NHO);
        pnlInKhoTuTrucBaoCaoDongTuoiBenhNhan.add(lblInKhoTuTrucBaoCaoTrangIn, BorderLayout.WEST);
        pnlInKhoTuTrucBaoCaoDongTuoiBenhNhan.add(txtInKhoTuTrucBaoCaoTuoiBenhNhan, BorderLayout.CENTER);
        pnlInKhoTuTrucBaoCaoBen.add(pnlInKhoTuTrucBaoCaoDongTuoiBenhNhan);
        pnlInKhoTuTrucBaoCaoBen.add(Box.createVerticalStrut(4));

        JCheckBox chkInKhoTuTrucBaoCaoIn2Mat = new JCheckBox("In 2 mặt");
        chkInKhoTuTrucBaoCaoIn2Mat.setFont(UngDungPhongChu.NHO);
        chkInKhoTuTrucBaoCaoIn2Mat.setOpaque(false);
        chkInKhoTuTrucBaoCaoIn2Mat.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInKhoTuTrucBaoCaoBen.add(chkInKhoTuTrucBaoCaoIn2Mat);
        pnlInKhoTuTrucBaoCaoBen.add(Box.createVerticalStrut(10));

        // Chiều giấy
        pnlInKhoTuTrucBaoCaoBen.add(sectionLabel("Chiều giấy"));
        JComboBox<String> cmpInKhoTuTrucBaoCaoHuongHopChon = new JComboBox<>(new String[]{"Chiều ngang", "Chiều dọc"});
        cmpInKhoTuTrucBaoCaoHuongHopChon.setFont(UngDungPhongChu.NHO);
        sizeCombo(cmpInKhoTuTrucBaoCaoHuongHopChon);
        pnlInKhoTuTrucBaoCaoBen.add(cmpInKhoTuTrucBaoCaoHuongHopChon);
        pnlInKhoTuTrucBaoCaoBen.add(Box.createVerticalStrut(8));

        // Khổ giấy
        pnlInKhoTuTrucBaoCaoBen.add(sectionLabel("Khổ giấy"));
        JComboBox<String> cmpInKhoTuTrucBaoCaoKichThuocHopChon = new JComboBox<>(new String[]{"A4 (210mm x 297mm)", "A5 (148mm x 210mm)", "Letter"});
        cmpInKhoTuTrucBaoCaoKichThuocHopChon.setFont(UngDungPhongChu.NHO);
        sizeCombo(cmpInKhoTuTrucBaoCaoKichThuocHopChon);
        pnlInKhoTuTrucBaoCaoBen.add(cmpInKhoTuTrucBaoCaoKichThuocHopChon);
        pnlInKhoTuTrucBaoCaoBen.add(Box.createVerticalStrut(12));

        // Xuất File...
        pnlInKhoTuTrucBaoCaoBen.add(sectionLabel("Xuất File..."));
        pnlInKhoTuTrucBaoCaoBen.add(Box.createVerticalStrut(4));
        JPanel pnlInKhoTuTrucBaoCaoDongXuat = new JPanel(new GridLayout(1, 2, 6, 0));
        pnlInKhoTuTrucBaoCaoDongXuat.setOpaque(false);
        pnlInKhoTuTrucBaoCaoDongXuat.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInKhoTuTrucBaoCaoDongXuat.setMaximumSize(new Dimension(156, 56));

        JButton btnInKhoTuTrucBaoCaoPDF = new JButton("Pdf", fileBadgeIcon(new Color(190, 35, 35), "PDF"));
        btnInKhoTuTrucBaoCaoPDF.setFont(UngDungPhongChu.NHO);
        btnInKhoTuTrucBaoCaoPDF.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInKhoTuTrucBaoCaoPDF.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInKhoTuTrucBaoCaoPDF.setFocusPainted(false);
        btnInKhoTuTrucBaoCaoPDF.addActionListener(e -> PhieuInUi.exportPagesAsPdf(this, List.of(pnlInKhoTuTrucBaoCaoGiay),
                "BaoCaoXuatNhapTonTuTruc", cmpInKhoTuTrucBaoCaoHuongHopChon.getSelectedIndex() == 0,
                cmpInKhoTuTrucBaoCaoKichThuocHopChon.getSelectedIndex()));


        JButton btnInKhoTuTrucBaoCaoExcel = new JButton("Excel", fileBadgeIcon(new Color(30, 120, 60), "XLS"));
        btnInKhoTuTrucBaoCaoExcel.setFont(UngDungPhongChu.NHO);
        btnInKhoTuTrucBaoCaoExcel.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInKhoTuTrucBaoCaoExcel.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInKhoTuTrucBaoCaoExcel.setFocusPainted(false);
        btnInKhoTuTrucBaoCaoExcel.addActionListener(e -> PhieuInUi.exportTableAsExcel(this, new JTable(moHinhDuLieu), getTitle(), "", "BaoCaoXuatNhapTonTuTruc"));
        pnlInKhoTuTrucBaoCaoDongXuat.add(btnInKhoTuTrucBaoCaoPDF);
        pnlInKhoTuTrucBaoCaoDongXuat.add(btnInKhoTuTrucBaoCaoExcel);
        pnlInKhoTuTrucBaoCaoBen.add(pnlInKhoTuTrucBaoCaoDongXuat);
        pnlInKhoTuTrucBaoCaoBen.add(Box.createVerticalGlue());

        return pnlInKhoTuTrucBaoCaoBen;
    }

    // Dựng paper khung
    private JPanel buildPaperPanel() {
        JPanel pnlInKhoTuTrucBaoCaoGiay2 = new JPanel();
        pnlInKhoTuTrucBaoCaoGiay2.setLayout(new BoxLayout(pnlInKhoTuTrucBaoCaoGiay2, BoxLayout.Y_AXIS));
        pnlInKhoTuTrucBaoCaoGiay2.setBackground(Color.WHITE);
        pnlInKhoTuTrucBaoCaoGiay2.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(90, 90, 90)),
                new EmptyBorder(24, 24, 24, 24)));
        pnlInKhoTuTrucBaoCaoGiay2.setPreferredSize(new Dimension(1020, 660));

        if (mauThanhVien2 == ReportTemplate.HAO_PHI_KHOA_PHONG) {
            JPanel pnlInKhoTuTrucBaoCaoDongTieuDe = new JPanel(new BorderLayout());
            pnlInKhoTuTrucBaoCaoDongTieuDe.setOpaque(false);
            pnlInKhoTuTrucBaoCaoDongTieuDe.setMaximumSize(new Dimension(970, 60));

            var coSo = vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current();
            JLabel lblInKhoTuTrucBaoCaoDaiLy = new JLabel("<html><b>" + coSo.upperGoverningBody() + "<br/>" + coSo.upperFacilityName() + "</b></html>");
            lblInKhoTuTrucBaoCaoDaiLy.setFont(vn.clinicmanagement.desktop.core.config.UngDungPhongChu.printFont(Font.BOLD, 12));
            pnlInKhoTuTrucBaoCaoDongTieuDe.add(lblInKhoTuTrucBaoCaoDaiLy, BorderLayout.WEST);

            JPanel pnlInKhoTuTrucBaoCaoTieuDe = new JPanel();
            pnlInKhoTuTrucBaoCaoTieuDe.setLayout(new BoxLayout(pnlInKhoTuTrucBaoCaoTieuDe, BoxLayout.Y_AXIS));
            pnlInKhoTuTrucBaoCaoTieuDe.setOpaque(false);
            JLabel lblInKhoTuTrucBaoCaoKhoa = new JLabel("BÁO CÁO LĨNH HAO PHÍ THEO KHOA", SwingConstants.CENTER);
            lblInKhoTuTrucBaoCaoKhoa.setFont(new Font(Font.SERIF, Font.BOLD, 18));
            lblInKhoTuTrucBaoCaoKhoa.setAlignmentX(Component.CENTER_ALIGNMENT);
            JLabel lblInKhoTuTrucBaoCaoTu2 = new JLabel("Từ " + tuVanBanThanhVien + " đến " + vanBanDen, SwingConstants.CENTER);
            lblInKhoTuTrucBaoCaoTu2.setFont(new Font(Font.SERIF, Font.BOLD, 13));
            lblInKhoTuTrucBaoCaoTu2.setAlignmentX(Component.CENTER_ALIGNMENT);
            pnlInKhoTuTrucBaoCaoTieuDe.add(lblInKhoTuTrucBaoCaoKhoa);
            pnlInKhoTuTrucBaoCaoTieuDe.add(lblInKhoTuTrucBaoCaoTu2);
            pnlInKhoTuTrucBaoCaoDongTieuDe.add(pnlInKhoTuTrucBaoCaoTieuDe, BorderLayout.CENTER);
            pnlInKhoTuTrucBaoCaoGiay2.add(pnlInKhoTuTrucBaoCaoDongTieuDe);
            pnlInKhoTuTrucBaoCaoGiay2.add(Box.createVerticalStrut(12));

            String html = "<html><body style='font-family:Serif; font-size:11px; color:#000;'>"
                    + "<table width='100%' cellspacing='0' cellpadding='4' border='1' style='border-collapse:collapse; border-color:#333;'>"
                    + "<tr style='background:#f9f9f9; font-weight:bold; text-align:center;'>"
                    + "<td width='40'>STT</td><td width='90'>Mã thuốc/vật tư</td><td>Tên thuốc - Vật tư</td>"
                    + "<td width='160'>Hãng SX, Nước SX</td><td width='60'>Đơn Vị</td>"
                    + "<td width='70'>Số lượng</td><td width='80'>Đơn giá</td><td width='90'>Thành tiền</td>"
                    + "</tr>"
                    + "<tr><td colspan='8' style='font-weight:bold; padding:4px;'>Thuốc vật tư đánh hao phí trên bệnh nhân " + nhanNhomThanhVien + "</td></tr>"
                    + "<tr><td colspan='8' style='text-align:center; color:#555; padding:10px;'>(Chưa có dữ liệu phát sinh trong kỳ báo cáo)</td></tr>"
                    + "<tr style='font-weight:bold; font-style:italic;'>"
                    + "<td colspan='7' align='right'>Tổng:</td><td align='right'>0</td>"
                    + "</tr>"
                    + "</table></body></html>";
            JLabel lblInKhoTuTrucBaoCaoXemTruoc = new JLabel(html);
            lblInKhoTuTrucBaoCaoXemTruoc.setAlignmentX(Component.CENTER_ALIGNMENT);
            pnlInKhoTuTrucBaoCaoGiay2.add(lblInKhoTuTrucBaoCaoXemTruoc);
            pnlInKhoTuTrucBaoCaoGiay2.add(Box.createVerticalStrut(12));
            pnlInKhoTuTrucBaoCaoGiay2.add(vn.clinicmanagement.desktop.core.print.PhieuInUi.createReportSignaturePanel(
                    "Người lập biểu", "Trưởng khoa / Phòng", "Thủ trưởng đơn vị"));
            return pnlInKhoTuTrucBaoCaoGiay2;
        }

        JLabel lblInKhoTuTrucBaoCaoTieuDe = new JLabel("BÁO CÁO XUẤT NHẬP TỒN TỦ TRỰC - " + tenKhoThanhVien, SwingConstants.CENTER);
        lblInKhoTuTrucBaoCaoTieuDe.setFont(new Font(Font.SERIF, Font.BOLD, 18));
        lblInKhoTuTrucBaoCaoTieuDe.setAlignmentX(Component.CENTER_ALIGNMENT);
        pnlInKhoTuTrucBaoCaoGiay2.add(lblInKhoTuTrucBaoCaoTieuDe);

        JLabel lblInKhoTuTrucBaoCaoTu = new JLabel("Từ " + tuVanBanThanhVien + " đến " + vanBanDen, SwingConstants.CENTER);
        lblInKhoTuTrucBaoCaoTu.setFont(new Font(Font.SERIF, Font.BOLD, 13));
        lblInKhoTuTrucBaoCaoTu.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblInKhoTuTrucBaoCaoTu.setBorder(new EmptyBorder(4, 0, 14, 0));
        pnlInKhoTuTrucBaoCaoGiay2.add(lblInKhoTuTrucBaoCaoTu);

        String html = "<html><body style='font-family:Serif; font-size:10px; color:#000;'>"
                + "<table width='100%' cellspacing='0' cellpadding='3' border='1' style='border-collapse:collapse; border-color:#333;'>"
                + "<tr style='background:#f9f9f9; font-weight:bold; text-align:center;'>"
                + "<td>STT</td><td>Mã thuốc</td><td>Tên thuốc</td><td>Hoạt chất</td><td>Hàm lượng</td>"
                + "<td>Đơn vị tính</td><td>Đường dùng</td><td>Hãng sản xuất</td><td>Nước sản xuất</td>"
                + "<td>Mã ATC</td><td>Số đăng ký</td><td>Giá nhập</td><td>Giá xuất</td><td>Giá BHYT</td>"
                + "<td>Giá dịch vụ</td><td>Số lô</td><td>Quyết định trúng thầu</td><td>Hạn sử dụng</td>"
                + "</tr>"
                + "<tr><td colspan='18' style='font-weight:bold; padding:4px;'>" + nhanNhomThanhVien + "</td></tr>"
                + "<tr><td colspan='18' style='text-align:center; color:#555; padding:8px;'>(Chưa có dữ liệu phát sinh trong kỳ báo cáo)</td></tr>"
                + "</table><br/>"
                + "<table width='100%' cellspacing='0' cellpadding='4' border='1' style='border-collapse:collapse; border-color:#333;'>"
                + "<tr style='font-weight:bold; text-align:center; background:#f9f9f9;'>"
                + "<td>Tồn đầu kỳ</td><td colspan='3'>Nhập</td><td colspan='3'>Xuất</td><td>Tồn cuối kỳ</td>"
                + "</tr>"
                + "<tr style='font-weight:bold; text-align:center; background:#f9f9f9;'>"
                + "<td>Số lượng</td><td>Số lượng</td><td>Đơn giá</td><td>Thành tiền</td>"
                + "<td>Số lượng</td><td>Đơn giá</td><td>Thành tiền</td><td>Số lượng</td>"
                + "</tr>"
                + "<tr style='text-align:center;'>"
                + "<td>-</td><td>0</td><td>0</td><td>0</td><td>0</td><td>0</td><td>0</td><td>0</td>"
                + "</tr>"
                + "<tr style='background:#e2f0d9; font-weight:bold;'>"
                + "<td></td><td colspan='2' align='right'>Tổng cộng:</td><td align='right'>0</td>"
                + "<td colspan='2' align='right'>Tổng cộng:</td><td align='right'>0</td><td></td>"
                + "</tr>"
                + "</table></body></html>";
        JLabel lblInKhoTuTrucBaoCaoXemTruoc2 = new JLabel(html);
        lblInKhoTuTrucBaoCaoXemTruoc2.setAlignmentX(Component.CENTER_ALIGNMENT);
        pnlInKhoTuTrucBaoCaoGiay2.add(lblInKhoTuTrucBaoCaoXemTruoc2);
        pnlInKhoTuTrucBaoCaoGiay2.add(Box.createVerticalStrut(12));
        pnlInKhoTuTrucBaoCaoGiay2.add(vn.clinicmanagement.desktop.core.print.PhieuInUi.createReportSignaturePanel(
                "Người lập biểu", "Trưởng khoa / Phòng", "Thủ trưởng đơn vị"));

        return pnlInKhoTuTrucBaoCaoGiay2;
    }

    // Dựng phía dưới thanh
    private JPanel buildBottomBar() {
        JPanel pnlInKhoTuTrucBaoCaoKhung = new JPanel(new BorderLayout());
        pnlInKhoTuTrucBaoCaoKhung.setBackground(new Color(242, 243, 245));
        pnlInKhoTuTrucBaoCaoKhung.setBorder(new MatteBorder(1, 0, 0, 0, VIEN_THANH_VIEN));
        pnlInKhoTuTrucBaoCaoKhung.setPreferredSize(new Dimension(100, 32));

        JButton btnInKhoTuTrucBaoCaoThaoTac = new JButton("☰ ▾");
        btnInKhoTuTrucBaoCaoThaoTac.setFont(UngDungPhongChu.THAN);
        btnInKhoTuTrucBaoCaoThaoTac.setFocusPainted(false);
        btnInKhoTuTrucBaoCaoThaoTac.setContentAreaFilled(false);
        pnlInKhoTuTrucBaoCaoKhung.add(btnInKhoTuTrucBaoCaoThaoTac, BorderLayout.WEST);

        JPanel pnlInKhoTuTrucBaoCaoBoPhanTrang = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        pnlInKhoTuTrucBaoCaoBoPhanTrang.setOpaque(false);
        JButton btnInKhoTuTrucBaoCaoTruoc = new JButton("←");
        btnInKhoTuTrucBaoCaoTruoc.setFont(UngDungPhongChu.NHO);
        JSpinner spnInKhoTuTrucBaoCaoTuoiBenhNhanChonSo = new JSpinner(new SpinnerNumberModel(1, 1, 1, 1));
        spnInKhoTuTrucBaoCaoTuoiBenhNhanChonSo.setPreferredSize(new Dimension(44, 22));
        JLabel lblInKhoTuTrucBaoCaoTongSoTrang = new JLabel("/ 1");
        lblInKhoTuTrucBaoCaoTongSoTrang.setFont(UngDungPhongChu.THAN);
        JButton btnInKhoTuTrucBaoCaoKeTiep = new JButton("→");
        btnInKhoTuTrucBaoCaoKeTiep.setFont(UngDungPhongChu.NHO);
        pnlInKhoTuTrucBaoCaoBoPhanTrang.add(btnInKhoTuTrucBaoCaoTruoc);
        pnlInKhoTuTrucBaoCaoBoPhanTrang.add(spnInKhoTuTrucBaoCaoTuoiBenhNhanChonSo);
        pnlInKhoTuTrucBaoCaoBoPhanTrang.add(lblInKhoTuTrucBaoCaoTongSoTrang);
        pnlInKhoTuTrucBaoCaoBoPhanTrang.add(btnInKhoTuTrucBaoCaoKeTiep);
        pnlInKhoTuTrucBaoCaoKhung.add(pnlInKhoTuTrucBaoCaoBoPhanTrang, BorderLayout.CENTER);

        JPanel pnlInKhoTuTrucBaoCaoThuPhong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        pnlInKhoTuTrucBaoCaoThuPhong.setOpaque(false);
        lblInKhoTuTrucBaoCao100.setFont(UngDungPhongChu.NHO);
        JSlider sldInKhoTuTrucBaoCaoTruot = new JSlider(50, 150, 100);
        sldInKhoTuTrucBaoCaoTruot.setPreferredSize(new Dimension(120, 20));
        sldInKhoTuTrucBaoCaoTruot.setOpaque(false);
        sldInKhoTuTrucBaoCaoTruot.addChangeListener(e -> lblInKhoTuTrucBaoCao100.setText(sldInKhoTuTrucBaoCaoTruot.getValue() + "%"));
        pnlInKhoTuTrucBaoCaoThuPhong.add(lblInKhoTuTrucBaoCao100);
        pnlInKhoTuTrucBaoCaoThuPhong.add(sldInKhoTuTrucBaoCaoTruot);
        pnlInKhoTuTrucBaoCaoKhung.add(pnlInKhoTuTrucBaoCaoThuPhong, BorderLayout.EAST);

        return pnlInKhoTuTrucBaoCaoKhung;
    }

    // Thực hiện in
    private void printBaoCaoXuatNhapTonTuTruc() {
        PrinterJob congViec = PrinterJob.getPrinterJob();
        if (congViec.printDialog()) {
            try {
                congViec.print();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Không in được báo cáo.", "In", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    // Tạo mục nhãn
    private static JLabel sectionLabel(String text) {
        JLabel lblInKhoTuTrucBaoCaoThongTin = new JLabel(text);
        lblInKhoTuTrucBaoCaoThongTin.setFont(UngDungPhongChu.THAN_DAM);
        lblInKhoTuTrucBaoCaoThongTin.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lblInKhoTuTrucBaoCaoThongTin;
    }

    // Tính kích thước hộp chọn
    private static void sizeCombo(JComboBox<String> cmpInKhoTuTrucBaoCaoDieuKhien) {
        cmpInKhoTuTrucBaoCaoDieuKhien.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmpInKhoTuTrucBaoCaoDieuKhien.setMaximumSize(new Dimension(160, 24));
        cmpInKhoTuTrucBaoCaoDieuKhien.setPreferredSize(new Dimension(160, 24));
    }

    // Dựng tiêu đề
    private static String buildTitle() {
        String nguoiDung = Objects.toString(NguoiDungPhien.getInstance().getFullName(), "").trim();
        if (nguoiDung.isEmpty()) nguoiDung = "Quản Trị Hệ Thống";
        return "In — " + TIEU_DE + " — Người đăng nhập: " + nguoiDung;
    }

    // Xử lý bộ in biểu tượng
    private static Icon printerIcon() {
        return new Icon() {
            @Override public int getIconWidth() { return 22; }
            @Override public int getIconHeight() { return 22; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.translate(x, y);
                g.setColor(new Color(90, 95, 105));
                g.drawRect(5, 2, 12, 5);
                g.setColor(new Color(70, 100, 140));
                g.fillRect(2, 7, 18, 8);
                g.setColor(Color.WHITE);
                g.fillRect(5, 12, 12, 7);
                g.setColor(new Color(90, 95, 105));
                g.drawRect(5, 12, 12, 7);
                g.dispose();
            }
        };
    }

    // Xử lý tệp tin nhãn trạng thái biểu tượng
    private static Icon fileBadgeIcon(Color badgeColor, String text) {
        return new Icon() {
            @Override public int getIconWidth() { return 24; }
            @Override public int getIconHeight() { return 24; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.translate(x, y);
                g.setColor(Color.WHITE);
                g.fillRect(3, 1, 17, 21);
                g.setColor(new Color(120, 125, 130));
                g.drawRect(3, 1, 17, 21);
                g.setColor(badgeColor);
                g.fillRect(2, 11, 20, 9);
                g.setColor(Color.WHITE);
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 7));
                g.drawString(text, 4, 18);
                g.dispose();
            }
        };
    }
}
