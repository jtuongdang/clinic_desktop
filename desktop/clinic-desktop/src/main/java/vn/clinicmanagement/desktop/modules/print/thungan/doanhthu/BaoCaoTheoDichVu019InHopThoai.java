package vn.clinicmanagement.desktop.modules.print.thungan.doanhthu;

import vn.clinicmanagement.desktop.core.print.PhieuInUi;
import vn.clinicmanagement.desktop.modules.billing.*;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.print.PrinterException;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/**
 * Màn hình mẫu phiếu in toàn màn hình cho "Báo Cáo Theo Dịch Vụ (019)".
 */
public final class BaoCaoTheoDichVu019InHopThoai extends JDialog {
    public static final String TIEU_DE = "Báo cáo theo dịch vụ (019)";
    private static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final Color LIEN_KET_XANH_DUONG = new Color(0, 78, 178);

    public record Svc019Row(
            String outerGroup,
            String categoryGroup,
            String serviceName,
            String patientCode,
            String patientName,
            int qty
    ) {}

    private static final String[] CAC_COT = {"STT", "Mã BN", "Nội dung", "Số lượng"};
    private static final int[] COT_CAC_DO_RONG = {50, 85, 440, 85};

    private final DefaultTableModel moHinhThanhVien;
    private final JTable tblInThuNganBaoCaoTheoDich;
    private final JLabel lblInThuNganBaoCaoTheoDich100 = new JLabel("100%");

    public BaoCaoTheoDichVu019InHopThoai(Window owner,
                                         List<Svc019Row> rows,
                                         boolean withPatient,
                                         LocalDateTime from,
                                         LocalDateTime to) {
        super(owner, buildTitle(), ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);

        List<Integer> cacDongDam = new ArrayList<>();
        this.moHinhThanhVien = buildModel(rows, withPatient, cacDongDam);
        this.tblInThuNganBaoCaoTheoDich = buildTable(this.moHinhThanhVien, cacDongDam);

        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(
                e -> printBaoCaoDoanhThu019TheoDichVu(),
                KeyStroke.getKeyStroke(KeyEvent.VK_P, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        add(buildSidebar(), BorderLayout.WEST);
        add(buildReportArea(from, to), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
    }

    // Dựng mô hình dữ liệu
    private static DefaultTableModel buildModel(List<Svc019Row> rows,
                                                boolean withPatient,
                                                List<Integer> boldRows) {
        DefaultTableModel tm = new DefaultTableModel(CAC_COT, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        Map<String, List<Svc019Row>> nhomTheo = new LinkedHashMap<>();
        for (Svc019Row r : rows) {
            nhomTheo.computeIfAbsent(r.outerGroup(), x -> new ArrayList<>()).add(r);
        }

        int toanBoSoLuong = 0;
        for (var g : nhomTheo.entrySet()) {
            boldRows.add(tm.getRowCount());
            tm.addRow(new Object[]{g.getKey(), "", "", ""});

            Map<String, List<Svc019Row>> loaiTheo = new LinkedHashMap<>();
            for (Svc019Row r : g.getValue()) loaiTheo.computeIfAbsent(r.categoryGroup(), x -> new ArrayList<>()).add(r);
            for (var mucTheoLoaiDichVu : loaiTheo.entrySet()) {
                boldRows.add(tm.getRowCount());
                tm.addRow(new Object[]{mucTheoLoaiDichVu.getKey(), "", "", ""});

                int stt = 1;
                if (withPatient) {
                    for (Svc019Row r : mucTheoLoaiDichVu.getValue()) {
                        toanBoSoLuong += r.qty();
                        tm.addRow(new Object[]{stt++, r.patientCode(), r.serviceName() + " — " + r.patientName(), r.qty()});
                    }
                } else {
                    Map<String, Integer> bySvc = new LinkedHashMap<>();
                    for (Svc019Row r : mucTheoLoaiDichVu.getValue()) {
                        bySvc.merge(r.serviceName(), r.qty(), Integer::sum);
                    }
                    for (var mucTheoDichVu : bySvc.entrySet()) {
                        toanBoSoLuong += mucTheoDichVu.getValue();
                        tm.addRow(new Object[]{stt++, "", mucTheoDichVu.getKey(), mucTheoDichVu.getValue()});
                    }
                }
            }
        }

        tm.addRow(new Object[]{"", "", "Tổng Cộng :", toanBoSoLuong});
        return tm;
    }

    // Dựng bảng
    private static JTable buildTable(DefaultTableModel tm, List<Integer> boldRows) {
        JTable tblInThuNganBaoCaoTheoDichDanhSach = new JTable(tm);
        tblInThuNganBaoCaoTheoDichDanhSach.setFont(new Font(Font.SERIF, Font.PLAIN, 12));
        tblInThuNganBaoCaoTheoDichDanhSach.setRowHeight(22);
        tblInThuNganBaoCaoTheoDichDanhSach.setShowGrid(true);
        tblInThuNganBaoCaoTheoDichDanhSach.setGridColor(Color.BLACK);
        tblInThuNganBaoCaoTheoDichDanhSach.getTableHeader().setFont(new Font(Font.SERIF, Font.BOLD, 12));
        tblInThuNganBaoCaoTheoDichDanhSach.getTableHeader().setBackground(Color.WHITE);
        tblInThuNganBaoCaoTheoDichDanhSach.getTableHeader().setReorderingAllowed(false);
        for (int i = 0; i < COT_CAC_DO_RONG.length; i++) tblInThuNganBaoCaoTheoDichDanhSach.getColumnModel().getColumn(i).setPreferredWidth(COT_CAC_DO_RONG[i]);

        Set<Integer> tapHopDam = new HashSet<>(boldRows);
        tblInThuNganBaoCaoTheoDichDanhSach.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tblInThuNganBaoCaoTheoDichDanhSach2, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(tblInThuNganBaoCaoTheoDichDanhSach2, v, s, f, r, c);
                boolean laDongTong = r == tblInThuNganBaoCaoTheoDichDanhSach2.getRowCount() - 1;
                boolean laNhom = tapHopDam.contains(r);
                setFont(new Font(Font.SERIF, (laDongTong || laNhom) ? Font.BOLD : Font.PLAIN, 12));
                setBackground(s ? new Color(0, 120, 215)
                        : (laDongTong ? new Color(234, 244, 223) : (laNhom ? new Color(238, 242, 246) : Color.WHITE)));
                setForeground(s ? Color.WHITE : Color.BLACK);
                if (c == 3 || (laDongTong && c == 2)) setHorizontalAlignment(SwingConstants.RIGHT);
                else if ((c == 0 || c == 1) && !laNhom) setHorizontalAlignment(SwingConstants.CENTER);
                else setHorizontalAlignment(SwingConstants.LEFT);
                setBorder(new EmptyBorder(0, 6, 0, 6));
                return this;
            }
        });
        return tblInThuNganBaoCaoTheoDichDanhSach;
    }

    // Dựng thanh bên
    private JPanel buildSidebar() {
        JPanel pnlInThuNganBaoCaoTheoDichBen = new JPanel();
        pnlInThuNganBaoCaoTheoDichBen.setLayout(new BoxLayout(pnlInThuNganBaoCaoTheoDichBen, BoxLayout.Y_AXIS));
        pnlInThuNganBaoCaoTheoDichBen.setPreferredSize(new Dimension(190, 100));
        pnlInThuNganBaoCaoTheoDichBen.setBackground(new Color(238, 242, 247));
        pnlInThuNganBaoCaoTheoDichBen.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 0, 1, new Color(185, 190, 198)),
                new EmptyBorder(8, 8, 8, 8)));

        JPanel pnlInThuNganBaoCaoTheoDichDongIn = new JPanel(new BorderLayout(6, 0));
        pnlInThuNganBaoCaoTheoDichDongIn.setOpaque(false);
        pnlInThuNganBaoCaoTheoDichDongIn.setMaximumSize(new Dimension(174, 72));
        pnlInThuNganBaoCaoTheoDichDongIn.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnInThuNganBaoCaoTheoDichIn = new JButton("<html><center>In<br>(Ctrl+P)</center></html>", printerIcon(24));
        btnInThuNganBaoCaoTheoDichIn.setFont(UngDungPhongChu.THAN);
        btnInThuNganBaoCaoTheoDichIn.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInThuNganBaoCaoTheoDichIn.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInThuNganBaoCaoTheoDichIn.setPreferredSize(new Dimension(78, 66));
        btnInThuNganBaoCaoTheoDichIn.setFocusPainted(false);
        btnInThuNganBaoCaoTheoDichIn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnInThuNganBaoCaoTheoDichIn.addActionListener(e -> printBaoCaoDoanhThu019TheoDichVu());
        pnlInThuNganBaoCaoTheoDichDongIn.add(btnInThuNganBaoCaoTheoDichIn, BorderLayout.WEST);

        JPanel pnlInThuNganBaoCaoTheoDichBanSao = new JPanel();
        pnlInThuNganBaoCaoTheoDichBanSao.setLayout(new BoxLayout(pnlInThuNganBaoCaoTheoDichBanSao, BoxLayout.Y_AXIS));
        pnlInThuNganBaoCaoTheoDichBanSao.setOpaque(false);
        JPanel pnlInThuNganBaoCaoTheoDichDongChonSo = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        pnlInThuNganBaoCaoTheoDichDongChonSo.setOpaque(false);
        JLabel lblInThuNganBaoCaoTheoDichBanIn = new JLabel("Bản in");
        lblInThuNganBaoCaoTheoDichBanIn.setFont(UngDungPhongChu.NHO);
        JSpinner spnInThuNganBaoCaoTheoDichBanSao = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
        spnInThuNganBaoCaoTheoDichBanSao.setPreferredSize(new Dimension(42, 22));
        pnlInThuNganBaoCaoTheoDichDongChonSo.add(lblInThuNganBaoCaoTheoDichBanIn);
        pnlInThuNganBaoCaoTheoDichDongChonSo.add(spnInThuNganBaoCaoTheoDichBanSao);
        JCheckBox chkInThuNganBaoCaoTheoDichInTuDong = new JCheckBox("In tự động");
        chkInThuNganBaoCaoTheoDichInTuDong.setOpaque(false);
        chkInThuNganBaoCaoTheoDichInTuDong.setFont(UngDungPhongChu.NHO);
        JCheckBox chkInThuNganBaoCaoTheoDichInTiep = new JCheckBox("In tiếp");
        chkInThuNganBaoCaoTheoDichInTiep.setOpaque(false);
        chkInThuNganBaoCaoTheoDichInTiep.setFont(UngDungPhongChu.NHO);
        pnlInThuNganBaoCaoTheoDichBanSao.add(pnlInThuNganBaoCaoTheoDichDongChonSo);
        pnlInThuNganBaoCaoTheoDichBanSao.add(chkInThuNganBaoCaoTheoDichInTuDong);
        pnlInThuNganBaoCaoTheoDichBanSao.add(chkInThuNganBaoCaoTheoDichInTiep);
        pnlInThuNganBaoCaoTheoDichDongIn.add(pnlInThuNganBaoCaoTheoDichBanSao, BorderLayout.CENTER);
        pnlInThuNganBaoCaoTheoDichBen.add(pnlInThuNganBaoCaoTheoDichDongIn);
        pnlInThuNganBaoCaoTheoDichBen.add(Box.createVerticalStrut(8));

        pnlInThuNganBaoCaoTheoDichBen.add(sideTitle("Máy In"));
        pnlInThuNganBaoCaoTheoDichBen.add(sideCombo(new String[]{"Microsoft Print to PDF", "Default Printer"}));
        pnlInThuNganBaoCaoTheoDichBen.add(Box.createVerticalStrut(4));
        pnlInThuNganBaoCaoTheoDichBen.add(sideCombo(new String[]{"Automatically Select", "Khay 1"}));
        JLabel lblInThuNganBaoCaoTheoDichCauHinhMayIn = new JLabel("<html><u>Cấu hình máy in</u></html>");
        lblInThuNganBaoCaoTheoDichCauHinhMayIn.setFont(UngDungPhongChu.NHO);
        lblInThuNganBaoCaoTheoDichCauHinhMayIn.setForeground(LIEN_KET_XANH_DUONG);
        lblInThuNganBaoCaoTheoDichCauHinhMayIn.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblInThuNganBaoCaoTheoDichCauHinhMayIn.setBorder(new EmptyBorder(4, 38, 8, 0));
        pnlInThuNganBaoCaoTheoDichBen.add(lblInThuNganBaoCaoTheoDichCauHinhMayIn);

        pnlInThuNganBaoCaoTheoDichBen.add(sideTitle("Tùy Chọn"));
        pnlInThuNganBaoCaoTheoDichBen.add(sideCombo(new String[]{"In tất cả các trang", "Trang hiện tại"}));
        pnlInThuNganBaoCaoTheoDichBen.add(Box.createVerticalStrut(4));
        JPanel pnlInThuNganBaoCaoTheoDichDongTuoiBenhNhan = new JPanel(new BorderLayout(4, 0));
        pnlInThuNganBaoCaoTheoDichDongTuoiBenhNhan.setOpaque(false);
        pnlInThuNganBaoCaoTheoDichDongTuoiBenhNhan.setMaximumSize(new Dimension(174, 24));
        pnlInThuNganBaoCaoTheoDichDongTuoiBenhNhan.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lblInThuNganBaoCaoTheoDichTrangIn = new JLabel("Trang in :");
        lblInThuNganBaoCaoTheoDichTrangIn.setFont(UngDungPhongChu.NHO);
        pnlInThuNganBaoCaoTheoDichDongTuoiBenhNhan.add(lblInThuNganBaoCaoTheoDichTrangIn, BorderLayout.WEST);
        pnlInThuNganBaoCaoTheoDichDongTuoiBenhNhan.add(new JTextField(), BorderLayout.CENTER);
        pnlInThuNganBaoCaoTheoDichBen.add(pnlInThuNganBaoCaoTheoDichDongTuoiBenhNhan);
        JCheckBox chkInThuNganBaoCaoTheoDichIn2Mat = new JCheckBox("In 2 mặt");
        chkInThuNganBaoCaoTheoDichIn2Mat.setOpaque(false);
        chkInThuNganBaoCaoTheoDichIn2Mat.setFont(UngDungPhongChu.NHO);
        chkInThuNganBaoCaoTheoDichIn2Mat.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInThuNganBaoCaoTheoDichBen.add(chkInThuNganBaoCaoTheoDichIn2Mat);
        pnlInThuNganBaoCaoTheoDichBen.add(Box.createVerticalStrut(6));

        pnlInThuNganBaoCaoTheoDichBen.add(sideTitle("Chiều giấy"));
        var huongGiayPdf = sideCombo(new String[]{"Chiều dọc", "Chiều ngang"});
        pnlInThuNganBaoCaoTheoDichBen.add(huongGiayPdf);
        pnlInThuNganBaoCaoTheoDichBen.add(Box.createVerticalStrut(6));
        pnlInThuNganBaoCaoTheoDichBen.add(sideTitle("Khổ giấy"));
        var khoGiayPdf = sideCombo(new String[]{"A4 (210mm x 297mm)", "A5 (148mm x 210mm)"});
        pnlInThuNganBaoCaoTheoDichBen.add(khoGiayPdf);
        pnlInThuNganBaoCaoTheoDichBen.add(Box.createVerticalStrut(10));

        pnlInThuNganBaoCaoTheoDichBen.add(sideTitle("Xuất File..."));
        pnlInThuNganBaoCaoTheoDichBen.add(Box.createVerticalStrut(4));
        JPanel pnlInThuNganBaoCaoTheoDichDongXuat = new JPanel(new GridLayout(1, 2, 8, 0));
        pnlInThuNganBaoCaoTheoDichDongXuat.setOpaque(false);
        pnlInThuNganBaoCaoTheoDichDongXuat.setMaximumSize(new Dimension(174, 58));
        pnlInThuNganBaoCaoTheoDichDongXuat.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnInThuNganBaoCaoTheoDichPDF = new JButton("Pdf", readIcon(new Color(180, 40, 40)));
        btnInThuNganBaoCaoTheoDichPDF.setFont(UngDungPhongChu.THAN);
        btnInThuNganBaoCaoTheoDichPDF.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInThuNganBaoCaoTheoDichPDF.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInThuNganBaoCaoTheoDichPDF.addActionListener(e -> PhieuInUi.exportReportAsPdf(
                this, tblInThuNganBaoCaoTheoDich, TIEU_DE,
                "Chiều ngang".equals(huongGiayPdf.getSelectedItem()), khoGiayPdf.getSelectedIndex() == 1));


        JButton btnInThuNganBaoCaoTheoDichExcel = new JButton("Excel", readIcon(new Color(30, 120, 60)));
        btnInThuNganBaoCaoTheoDichExcel.setFont(UngDungPhongChu.THAN);
        btnInThuNganBaoCaoTheoDichExcel.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInThuNganBaoCaoTheoDichExcel.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInThuNganBaoCaoTheoDichExcel.addActionListener(e -> PhieuInUi.exportTableAsExcel(this, tblInThuNganBaoCaoTheoDich, TIEU_DE, "", TIEU_DE));
        pnlInThuNganBaoCaoTheoDichDongXuat.add(btnInThuNganBaoCaoTheoDichPDF);
        pnlInThuNganBaoCaoTheoDichDongXuat.add(btnInThuNganBaoCaoTheoDichExcel);
        pnlInThuNganBaoCaoTheoDichBen.add(pnlInThuNganBaoCaoTheoDichDongXuat);
        pnlInThuNganBaoCaoTheoDichBen.add(Box.createVerticalGlue());
        return pnlInThuNganBaoCaoTheoDichBen;
    }

    // Dựng báo cáo area
    private JPanel buildReportArea(LocalDateTime from, LocalDateTime to) {
        JTabbedPane tabInThuNganBaoCaoTheoDichHienThiThe = new JTabbedPane();
        tabInThuNganBaoCaoTheoDichHienThiThe.setFont(UngDungPhongChu.THAN);

        JPanel pnlInThuNganBaoCaoTheoDichInMauNen = new JPanel(new GridBagLayout());
        pnlInThuNganBaoCaoTheoDichInMauNen.setBackground(new Color(98, 98, 98));
        pnlInThuNganBaoCaoTheoDichInMauNen.setBorder(new EmptyBorder(14, 24, 14, 24));
        JPanel pnlInThuNganBaoCaoTheoDichGiay = new JPanel(new BorderLayout());
        pnlInThuNganBaoCaoTheoDichGiay.setBackground(Color.WHITE);
        pnlInThuNganBaoCaoTheoDichGiay.setPreferredSize(new Dimension(760, 680));
        pnlInThuNganBaoCaoTheoDichGiay.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(45, 45, 45)),
                new EmptyBorder(24, 28, 24, 28)));

        JPanel pnlInThuNganBaoCaoTheoDichHdr = new JPanel();
        pnlInThuNganBaoCaoTheoDichHdr.setLayout(new BoxLayout(pnlInThuNganBaoCaoTheoDichHdr, BoxLayout.Y_AXIS));
        pnlInThuNganBaoCaoTheoDichHdr.setBackground(Color.WHITE);
        pnlInThuNganBaoCaoTheoDichHdr.setBorder(new EmptyBorder(2, 12, 12, 12));
        JLabel lblInThuNganBaoCaoTheoDichTien = new JLabel(TIEU_DE.toUpperCase(java.util.Locale.ROOT) + " — ĐÃ THU TIỀN");
        lblInThuNganBaoCaoTheoDichTien.setFont(new Font(Font.SERIF, Font.BOLD, 17));
        lblInThuNganBaoCaoTheoDichTien.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel lblInThuNganBaoCaoTheoDichTu = new JLabel("Từ " + (from == null ? "" : from.format(DINH_DANG_NGAY_GIO))
                + " đến " + (to == null ? "" : to.format(DINH_DANG_NGAY_GIO)));
        lblInThuNganBaoCaoTheoDichTu.setFont(new Font(Font.SERIF, Font.BOLD, 12));
        lblInThuNganBaoCaoTheoDichTu.setAlignmentX(Component.CENTER_ALIGNMENT);
        pnlInThuNganBaoCaoTheoDichHdr.add(lblInThuNganBaoCaoTheoDichTien);
        pnlInThuNganBaoCaoTheoDichHdr.add(Box.createVerticalStrut(4));
        pnlInThuNganBaoCaoTheoDichHdr.add(lblInThuNganBaoCaoTheoDichTu);
        pnlInThuNganBaoCaoTheoDichGiay.add(pnlInThuNganBaoCaoTheoDichHdr, BorderLayout.NORTH);

        JScrollPane scrInThuNganBaoCaoTheoDichVungCuon = new JScrollPane(tblInThuNganBaoCaoTheoDich);
        scrInThuNganBaoCaoTheoDichVungCuon.setBorder(new LineBorder(Color.BLACK));
        scrInThuNganBaoCaoTheoDichVungCuon.getViewport().setBackground(Color.WHITE);
        pnlInThuNganBaoCaoTheoDichGiay.add(scrInThuNganBaoCaoTheoDichVungCuon, BorderLayout.CENTER);
        pnlInThuNganBaoCaoTheoDichGiay.add(vn.clinicmanagement.desktop.core.print.PhieuInUi.createReportSignaturePanel(
                "Người lập biểu", "Kế toán trưởng", "Thủ trưởng đơn vị"), BorderLayout.SOUTH);

        GridBagConstraints pgc = new GridBagConstraints();
        pgc.fill = GridBagConstraints.BOTH;
        pgc.weightx = 0.0;
        pgc.weighty = 1.0;
        pnlInThuNganBaoCaoTheoDichInMauNen.add(pnlInThuNganBaoCaoTheoDichGiay, pgc);

        JTable tblInThuNganBaoCaoTheoDichDuLieuBang = buildTable(moHinhThanhVien, List.of());
        JScrollPane scrInThuNganBaoCaoTheoDichDuLieu = new JScrollPane(tblInThuNganBaoCaoTheoDichDuLieuBang);
        scrInThuNganBaoCaoTheoDichDuLieu.getViewport().setBackground(Color.WHITE);

        tabInThuNganBaoCaoTheoDichHienThiThe.addTab("Bản In", pnlInThuNganBaoCaoTheoDichInMauNen);
        tabInThuNganBaoCaoTheoDichHienThiThe.addTab("Dữ Liệu", scrInThuNganBaoCaoTheoDichDuLieu);

        JPanel pnlInThuNganBaoCaoTheoDichBaoLai = new JPanel(new BorderLayout());
        pnlInThuNganBaoCaoTheoDichBaoLai.add(tabInThuNganBaoCaoTheoDichHienThiThe, BorderLayout.CENTER);
        return pnlInThuNganBaoCaoTheoDichBaoLai;
    }

    // Dựng trạng thái thanh
    private JPanel buildStatusBar() {
        JPanel pnlInThuNganBaoCaoTheoDichKhung = new JPanel(new BorderLayout());
        pnlInThuNganBaoCaoTheoDichKhung.setBackground(new Color(240, 242, 245));
        pnlInThuNganBaoCaoTheoDichKhung.setBorder(new MatteBorder(1, 0, 0, 0, new Color(190, 194, 200)));
        pnlInThuNganBaoCaoTheoDichKhung.setPreferredSize(new Dimension(100, 32));

        JPanel pnlInThuNganBaoCaoTheoDichTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        pnlInThuNganBaoCaoTheoDichTrai.setOpaque(false);
        pnlInThuNganBaoCaoTheoDichTrai.add(new JLabel("☰ ▾"));
        pnlInThuNganBaoCaoTheoDichKhung.add(pnlInThuNganBaoCaoTheoDichTrai, BorderLayout.WEST);

        JPanel pnlInThuNganBaoCaoTheoDichGiua = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        pnlInThuNganBaoCaoTheoDichGiua.setOpaque(false);
        pnlInThuNganBaoCaoTheoDichGiua.add(new JLabel("←"));
        JTextField txtInThuNganBaoCaoTheoDichTuoiBenhNhanHop = new JTextField("1", 3);
        txtInThuNganBaoCaoTheoDichTuoiBenhNhanHop.setHorizontalAlignment(SwingConstants.CENTER);
        pnlInThuNganBaoCaoTheoDichGiua.add(txtInThuNganBaoCaoTheoDichTuoiBenhNhanHop);
        pnlInThuNganBaoCaoTheoDichGiua.add(new JLabel("/ 1 →"));
        pnlInThuNganBaoCaoTheoDichKhung.add(pnlInThuNganBaoCaoTheoDichGiua, BorderLayout.CENTER);

        JPanel pnlInThuNganBaoCaoTheoDichPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        pnlInThuNganBaoCaoTheoDichPhai.setOpaque(false);
        JSlider sldInThuNganBaoCaoTheoDichTruot = new JSlider(60, 150, 100);
        sldInThuNganBaoCaoTheoDichTruot.setOpaque(false);
        sldInThuNganBaoCaoTheoDichTruot.setPreferredSize(new Dimension(130, 20));
        sldInThuNganBaoCaoTheoDichTruot.addChangeListener(e -> {
            int z = sldInThuNganBaoCaoTheoDichTruot.getValue();
            lblInThuNganBaoCaoTheoDich100.setText(z + "%");
            tblInThuNganBaoCaoTheoDich.setRowHeight(Math.max(16, 22 * z / 100));
        });
        pnlInThuNganBaoCaoTheoDichPhai.add(lblInThuNganBaoCaoTheoDich100);
        pnlInThuNganBaoCaoTheoDichPhai.add(sldInThuNganBaoCaoTheoDichTruot);
        pnlInThuNganBaoCaoTheoDichKhung.add(pnlInThuNganBaoCaoTheoDichPhai, BorderLayout.EAST);
        return pnlInThuNganBaoCaoTheoDichKhung;
    }

    // In bảng
    private void printBaoCaoDoanhThu019TheoDichVu() {
        try { tblInThuNganBaoCaoTheoDich.print(JTable.PrintMode.FIT_WIDTH); }
        catch (PrinterException ex) {
            JOptionPane.showMessageDialog(this, "Không thể in: " + ex.getMessage(), "In Báo Cáo", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Xử lý side tiêu đề
    private static JLabel sideTitle(String text) {
        JLabel lblInThuNganBaoCaoTheoDichThongTin = new JLabel(text);
        lblInThuNganBaoCaoTheoDichThongTin.setFont(UngDungPhongChu.NHO_DAM);
        lblInThuNganBaoCaoTheoDichThongTin.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lblInThuNganBaoCaoTheoDichThongTin;
    }

    // Xử lý side hộp chọn
    private static JComboBox<String> sideCombo(String[] items) {
        JComboBox<String> cmpInThuNganBaoCaoTheoDichLuaChon = new JComboBox<>(items);
        cmpInThuNganBaoCaoTheoDichLuaChon.setFont(UngDungPhongChu.NHO);
        cmpInThuNganBaoCaoTheoDichLuaChon.setMaximumSize(new Dimension(174, 24));
        cmpInThuNganBaoCaoTheoDichLuaChon.setAlignmentX(Component.LEFT_ALIGNMENT);
        return cmpInThuNganBaoCaoTheoDichLuaChon;
    }

    // Xử lý bộ in biểu tượng
    private static Icon printerIcon(int size) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.translate(x, y);
                g.setColor(new Color(85, 95, 110));
                g.fillRect(5, 2, size - 10, 6);
                g.setColor(new Color(70, 125, 190));
                g.fillRoundRect(2, 7, size - 4, 10, 3, 3);
                g.setColor(Color.WHITE);
                g.fillRect(6, 13, size - 12, 9);
                g.setColor(Color.DARK_GRAY);
                g.drawRect(6, 13, size - 12, 9);
                g.dispose();
            }
        };
    }

    // Xử lý doc biểu tượng
    private static Icon readIcon(Color accent) {
        return new Icon() {
            @Override public int getIconWidth() { return 22; }
            @Override public int getIconHeight() { return 22; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.translate(x, y);
                g.setColor(Color.WHITE);
                g.fillRect(3, 1, 16, 20);
                g.setColor(accent);
                g.fillRect(3, 8, 12, 8);
                g.setColor(new Color(90, 95, 105));
                g.drawRect(3, 1, 16, 20);
                g.dispose();
            }
        };
    }

    // Dựng tiêu đề
    private static String buildTitle() {
        String nguoiDung = Objects.toString(NguoiDungPhien.getInstance().getFullName(), "").trim();
        if (nguoiDung.isEmpty()) nguoiDung = "Quản Trị Hệ Thống";
        return "In — " + TIEU_DE + " — Người đăng nhập: " + nguoiDung;
    }
}
