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
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/**
 * Màn hình mẫu phiếu in toàn màn hình cho "Báo Cáo Doanh Thu Theo Dịch Vụ Chi Tiết (019)".
 * Tách riêng hoàn toàn khỏi Báo Cáo Theo Dịch Vụ (019).
 */
public final class BaoCaoDoanhThuDichVuChiTietInHopThoai extends JDialog {
    public static final String TIEU_DE = "Báo cáo doanh thu theo dịch vụ chi tiết (019)";
    private static final DecimalFormat TIEN_DINH_DANG = new DecimalFormat("#,##0");
    private static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final Color LIEN_KET_XANH_DUONG = new Color(0, 78, 178);

    public record DetailedServiceRow(
            String outerGroup,
            String categoryGroup,
            String serviceName,
            String patientName,
            String performer,
            int qty,
            BigDecimal unitPrice,
            BigDecimal amount,
            BigDecimal discount,
            BigDecimal patientPay,
            BigDecimal paid
    ) {}

    private static final String[] CAC_COT = {
            "STT", "Nội dung", "Số lượng", "Đơn giá",
            "Thành tiền Thu phí", "Miễn giảm", "Số tiền thu của người bệnh", "Số tiền đã thu", "Người thực hiện"
    };
    private static final int[] COT_CAC_DO_RONG = {42, 240, 58, 68, 86, 68, 95, 86, 110};

    private final DefaultTableModel moHinhThanhVien;
    private final JTable tblInThuNganBaoCaoDoanhThu;
    private final JLabel lblInThuNganBaoCaoDoanhThu100 = new JLabel("100%");

    public BaoCaoDoanhThuDichVuChiTietInHopThoai(Window owner,
                                                 List<DetailedServiceRow> rows,
                                                 boolean withPatient,
                                                 boolean mergePriceDiff,
                                                 LocalDateTime from,
                                                 LocalDateTime to) {
        super(owner, buildTitle(), ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);

        List<Integer> cacDongDam = new ArrayList<>();
        this.moHinhThanhVien = buildModel(rows, withPatient, mergePriceDiff, cacDongDam);
        this.tblInThuNganBaoCaoDoanhThu = buildTable(this.moHinhThanhVien, cacDongDam);

        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(
                e -> printBaoCaoDoanhThuDichVuChiTiet(),
                KeyStroke.getKeyStroke(KeyEvent.VK_P, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        add(buildSidebar(), BorderLayout.WEST);
        add(buildReportArea(from, to), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
    }

    // Dựng mô hình dữ liệu
    private static DefaultTableModel buildModel(List<DetailedServiceRow> rows,
                                                boolean withPatient,
                                                boolean mergePriceDiff,
                                                List<Integer> boldRows) {
        DefaultTableModel tm = new DefaultTableModel(CAC_COT, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        Map<String, List<DetailedServiceRow>> theoBenNgoai = new LinkedHashMap<>();
        for (DetailedServiceRow r : rows) {
            theoBenNgoai.computeIfAbsent(r.outerGroup(), x -> new ArrayList<>()).add(r);
        }

        BigDecimal tongSoTien = BigDecimal.ZERO, tongGiamGia = BigDecimal.ZERO,
                tongBenhNhanTra = BigDecimal.ZERO, tongDaTra = BigDecimal.ZERO;

        for (var benNgoai : theoBenNgoai.entrySet()) {
            List<DetailedServiceRow> cacDongNhomNgoai = benNgoai.getValue();
            BigDecimal tongTienNhomNgoai = cacDongNhomNgoai.stream().map(DetailedServiceRow::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal tongGiamGiaNhomNgoai = cacDongNhomNgoai.stream().map(DetailedServiceRow::discount).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal tongBenhNhanTraNhomNgoai = cacDongNhomNgoai.stream().map(DetailedServiceRow::patientPay).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal oPaid = cacDongNhomNgoai.stream().map(DetailedServiceRow::paid).reduce(BigDecimal.ZERO, BigDecimal::add);
            boldRows.add(tm.getRowCount());
            tm.addRow(new Object[]{benNgoai.getKey(), "", "", "", fmtDash(tongTienNhomNgoai), fmtDash(tongGiamGiaNhomNgoai), fmtDash(tongBenhNhanTraNhomNgoai), fmtDash(oPaid), ""});

            Map<String, List<DetailedServiceRow>> byCat = new LinkedHashMap<>();
            for (DetailedServiceRow r : cacDongNhomNgoai) byCat.computeIfAbsent(r.categoryGroup(), x -> new ArrayList<>()).add(r);
            for (var cat : byCat.entrySet()) {
                List<DetailedServiceRow> cacDongTheoDanhMuc = cat.getValue();
                BigDecimal tongTienTheoDanhMuc = cacDongTheoDanhMuc.stream().map(DetailedServiceRow::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal tongGiamGiaTheoDanhMuc = cacDongTheoDanhMuc.stream().map(DetailedServiceRow::discount).reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal tongBenhNhanTraTheoDanhMuc = cacDongTheoDanhMuc.stream().map(DetailedServiceRow::patientPay).reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal cPaid = cacDongTheoDanhMuc.stream().map(DetailedServiceRow::paid).reduce(BigDecimal.ZERO, BigDecimal::add);
                boldRows.add(tm.getRowCount());
                tm.addRow(new Object[]{cat.getKey(), "", "", "", fmtDash(tongTienTheoDanhMuc), fmtDash(tongGiamGiaTheoDanhMuc), fmtDash(tongBenhNhanTraTheoDanhMuc), fmtDash(cPaid), ""});

                int stt = 1;
                if (withPatient) {
                    for (DetailedServiceRow r : cacDongTheoDanhMuc) {
                        tm.addRow(new Object[]{
                                stt++,
                                r.serviceName() + " — " + r.patientName(),
                                r.qty(),
                                fmtDash(r.unitPrice()),
                                fmtDash(r.amount()),
                                fmtDash(r.discount()),
                                fmtDash(r.patientPay()),
                                fmtDash(r.paid()),
                                r.performer()
                        });
                    }
                } else {
                    Map<String, List<DetailedServiceRow>> bySvc = new LinkedHashMap<>();
                    for (DetailedServiceRow r : cacDongTheoDanhMuc) {
                        String khoa = mergePriceDiff ? r.serviceName() : r.serviceName() + "|" + r.unitPrice().toPlainString();
                        bySvc.computeIfAbsent(khoa, x -> new ArrayList<>()).add(r);
                    }
                    for (List<DetailedServiceRow> cacDongCungDichVu : bySvc.values()) {
                        DetailedServiceRow dauTien = cacDongCungDichVu.get(0);
                        int qty = cacDongCungDichVu.stream().mapToInt(DetailedServiceRow::qty).sum();
                        BigDecimal soTien = cacDongCungDichVu.stream().map(DetailedServiceRow::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
                        BigDecimal giamGia = cacDongCungDichVu.stream().map(DetailedServiceRow::discount).reduce(BigDecimal.ZERO, BigDecimal::add);
                        BigDecimal benhNhan = cacDongCungDichVu.stream().map(DetailedServiceRow::patientPay).reduce(BigDecimal.ZERO, BigDecimal::add);
                        BigDecimal paid = cacDongCungDichVu.stream().map(DetailedServiceRow::paid).reduce(BigDecimal.ZERO, BigDecimal::add);
                        tm.addRow(new Object[]{
                                stt++,
                                dauTien.serviceName(),
                                qty,
                                mergePriceDiff ? "-" : fmtDash(dauTien.unitPrice()),
                                fmtDash(soTien),
                                fmtDash(giamGia),
                                fmtDash(benhNhan),
                                fmtDash(paid),
                                ""
                        });
                    }
                }
            }
            tongSoTien = tongSoTien.add(tongTienNhomNgoai);
            tongGiamGia = tongGiamGia.add(tongGiamGiaNhomNgoai);
            tongBenhNhanTra = tongBenhNhanTra.add(tongBenhNhanTraNhomNgoai);
            tongDaTra = tongDaTra.add(oPaid);
        }

        tm.addRow(new Object[]{"", "", "", "Tổng Cộng:", fmtDash(tongSoTien), fmtDash(tongGiamGia), fmtDash(tongBenhNhanTra), fmtDash(tongDaTra), ""});
        return tm;
    }

    // Dựng bảng
    private static JTable buildTable(DefaultTableModel tm, List<Integer> boldRows) {
        JTable tblInThuNganBaoCaoDoanhThuDanhSach2 = new JTable(tm);
        tblInThuNganBaoCaoDoanhThuDanhSach2.setFont(new Font(Font.SERIF, Font.PLAIN, 12));
        tblInThuNganBaoCaoDoanhThuDanhSach2.setRowHeight(22);
        tblInThuNganBaoCaoDoanhThuDanhSach2.setShowGrid(true);
        tblInThuNganBaoCaoDoanhThuDanhSach2.setGridColor(Color.BLACK);
        tblInThuNganBaoCaoDoanhThuDanhSach2.getTableHeader().setFont(new Font(Font.SERIF, Font.BOLD, 12));
        tblInThuNganBaoCaoDoanhThuDanhSach2.getTableHeader().setBackground(Color.WHITE);
        tblInThuNganBaoCaoDoanhThuDanhSach2.getTableHeader().setReorderingAllowed(false);
        for (int i = 0; i < COT_CAC_DO_RONG.length; i++) tblInThuNganBaoCaoDoanhThuDanhSach2.getColumnModel().getColumn(i).setPreferredWidth(COT_CAC_DO_RONG[i]);

        Set<Integer> tapHopDam = new HashSet<>(boldRows);
        tblInThuNganBaoCaoDoanhThuDanhSach2.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tblInThuNganBaoCaoDoanhThuDanhSach, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(tblInThuNganBaoCaoDoanhThuDanhSach, v, s, f, r, c);
                boolean laDongTong = r == tblInThuNganBaoCaoDoanhThuDanhSach.getRowCount() - 1;
                boolean laNhom = tapHopDam.contains(r);
                setFont(new Font(Font.SERIF, (laDongTong || laNhom) ? Font.BOLD : Font.PLAIN, 12));
                setBackground(s ? new Color(0, 120, 215)
                        : (laDongTong ? new Color(234, 244, 223) : (laNhom ? new Color(238, 242, 246) : Color.WHITE)));
                setForeground(s ? Color.WHITE : Color.BLACK);
                if (c >= 2 && c <= 7) setHorizontalAlignment(SwingConstants.RIGHT);
                else if (c == 0 && !laNhom) setHorizontalAlignment(SwingConstants.CENTER);
                else setHorizontalAlignment(SwingConstants.LEFT);
                setBorder(new EmptyBorder(0, 6, 0, 6));
                return this;
            }
        });
        return tblInThuNganBaoCaoDoanhThuDanhSach2;
    }

    // Dựng thanh bên
    private JPanel buildSidebar() {
        JPanel pnlInThuNganBaoCaoDoanhThuBen = new JPanel();
        pnlInThuNganBaoCaoDoanhThuBen.setLayout(new BoxLayout(pnlInThuNganBaoCaoDoanhThuBen, BoxLayout.Y_AXIS));
        pnlInThuNganBaoCaoDoanhThuBen.setPreferredSize(new Dimension(190, 100));
        pnlInThuNganBaoCaoDoanhThuBen.setBackground(new Color(238, 242, 247));
        pnlInThuNganBaoCaoDoanhThuBen.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 0, 1, new Color(185, 190, 198)),
                new EmptyBorder(8, 8, 8, 8)));

        JPanel pnlInThuNganBaoCaoDoanhThuDongIn = new JPanel(new BorderLayout(6, 0));
        pnlInThuNganBaoCaoDoanhThuDongIn.setOpaque(false);
        pnlInThuNganBaoCaoDoanhThuDongIn.setMaximumSize(new Dimension(174, 72));
        pnlInThuNganBaoCaoDoanhThuDongIn.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnInThuNganBaoCaoDoanhThuIn = new JButton("<html><center>In<br>(Ctrl+P)</center></html>", printerIcon(24));
        btnInThuNganBaoCaoDoanhThuIn.setFont(UngDungPhongChu.THAN);
        btnInThuNganBaoCaoDoanhThuIn.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInThuNganBaoCaoDoanhThuIn.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInThuNganBaoCaoDoanhThuIn.setPreferredSize(new Dimension(78, 66));
        btnInThuNganBaoCaoDoanhThuIn.setFocusPainted(false);
        btnInThuNganBaoCaoDoanhThuIn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnInThuNganBaoCaoDoanhThuIn.addActionListener(e -> printBaoCaoDoanhThuDichVuChiTiet());
        pnlInThuNganBaoCaoDoanhThuDongIn.add(btnInThuNganBaoCaoDoanhThuIn, BorderLayout.WEST);

        JPanel pnlInThuNganBaoCaoDoanhThuBanSao = new JPanel();
        pnlInThuNganBaoCaoDoanhThuBanSao.setLayout(new BoxLayout(pnlInThuNganBaoCaoDoanhThuBanSao, BoxLayout.Y_AXIS));
        pnlInThuNganBaoCaoDoanhThuBanSao.setOpaque(false);
        JPanel pnlInThuNganBaoCaoDoanhThuDongChonSo = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        pnlInThuNganBaoCaoDoanhThuDongChonSo.setOpaque(false);
        JLabel lblInThuNganBaoCaoDoanhThuBanIn = new JLabel("Bản in");
        lblInThuNganBaoCaoDoanhThuBanIn.setFont(UngDungPhongChu.NHO);
        JSpinner spnInThuNganBaoCaoDoanhThuBanSao = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
        spnInThuNganBaoCaoDoanhThuBanSao.setPreferredSize(new Dimension(42, 22));
        pnlInThuNganBaoCaoDoanhThuDongChonSo.add(lblInThuNganBaoCaoDoanhThuBanIn);
        pnlInThuNganBaoCaoDoanhThuDongChonSo.add(spnInThuNganBaoCaoDoanhThuBanSao);
        JCheckBox chkInThuNganBaoCaoDoanhThuInTuDong = new JCheckBox("In tự động");
        chkInThuNganBaoCaoDoanhThuInTuDong.setOpaque(false);
        chkInThuNganBaoCaoDoanhThuInTuDong.setFont(UngDungPhongChu.NHO);
        JCheckBox chkInThuNganBaoCaoDoanhThuInTiep = new JCheckBox("In tiếp");
        chkInThuNganBaoCaoDoanhThuInTiep.setOpaque(false);
        chkInThuNganBaoCaoDoanhThuInTiep.setFont(UngDungPhongChu.NHO);
        pnlInThuNganBaoCaoDoanhThuBanSao.add(pnlInThuNganBaoCaoDoanhThuDongChonSo);
        pnlInThuNganBaoCaoDoanhThuBanSao.add(chkInThuNganBaoCaoDoanhThuInTuDong);
        pnlInThuNganBaoCaoDoanhThuBanSao.add(chkInThuNganBaoCaoDoanhThuInTiep);
        pnlInThuNganBaoCaoDoanhThuDongIn.add(pnlInThuNganBaoCaoDoanhThuBanSao, BorderLayout.CENTER);
        pnlInThuNganBaoCaoDoanhThuBen.add(pnlInThuNganBaoCaoDoanhThuDongIn);
        pnlInThuNganBaoCaoDoanhThuBen.add(Box.createVerticalStrut(8));

        pnlInThuNganBaoCaoDoanhThuBen.add(sideTitle("Máy In"));
        pnlInThuNganBaoCaoDoanhThuBen.add(sideCombo(new String[]{"Microsoft Print to PDF", "Default Printer"}));
        pnlInThuNganBaoCaoDoanhThuBen.add(Box.createVerticalStrut(4));
        pnlInThuNganBaoCaoDoanhThuBen.add(sideCombo(new String[]{"Automatically Select", "Khay 1"}));
        JLabel lblInThuNganBaoCaoDoanhThuCauHinhMayIn = new JLabel("<html><u>Cấu hình máy in</u></html>");
        lblInThuNganBaoCaoDoanhThuCauHinhMayIn.setFont(UngDungPhongChu.NHO);
        lblInThuNganBaoCaoDoanhThuCauHinhMayIn.setForeground(LIEN_KET_XANH_DUONG);
        lblInThuNganBaoCaoDoanhThuCauHinhMayIn.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblInThuNganBaoCaoDoanhThuCauHinhMayIn.setBorder(new EmptyBorder(4, 38, 8, 0));
        pnlInThuNganBaoCaoDoanhThuBen.add(lblInThuNganBaoCaoDoanhThuCauHinhMayIn);

        pnlInThuNganBaoCaoDoanhThuBen.add(sideTitle("Tùy Chọn"));
        pnlInThuNganBaoCaoDoanhThuBen.add(sideCombo(new String[]{"In tất cả các trang", "Trang hiện tại"}));
        pnlInThuNganBaoCaoDoanhThuBen.add(Box.createVerticalStrut(4));
        JPanel pnlInThuNganBaoCaoDoanhThuDongTuoiBenhNhan = new JPanel(new BorderLayout(4, 0));
        pnlInThuNganBaoCaoDoanhThuDongTuoiBenhNhan.setOpaque(false);
        pnlInThuNganBaoCaoDoanhThuDongTuoiBenhNhan.setMaximumSize(new Dimension(174, 24));
        pnlInThuNganBaoCaoDoanhThuDongTuoiBenhNhan.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lblInThuNganBaoCaoDoanhThuTrangIn = new JLabel("Trang in :");
        lblInThuNganBaoCaoDoanhThuTrangIn.setFont(UngDungPhongChu.NHO);
        pnlInThuNganBaoCaoDoanhThuDongTuoiBenhNhan.add(lblInThuNganBaoCaoDoanhThuTrangIn, BorderLayout.WEST);
        pnlInThuNganBaoCaoDoanhThuDongTuoiBenhNhan.add(new JTextField(), BorderLayout.CENTER);
        pnlInThuNganBaoCaoDoanhThuBen.add(pnlInThuNganBaoCaoDoanhThuDongTuoiBenhNhan);
        JCheckBox chkInThuNganBaoCaoDoanhThuIn2Mat = new JCheckBox("In 2 mặt");
        chkInThuNganBaoCaoDoanhThuIn2Mat.setOpaque(false);
        chkInThuNganBaoCaoDoanhThuIn2Mat.setFont(UngDungPhongChu.NHO);
        chkInThuNganBaoCaoDoanhThuIn2Mat.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInThuNganBaoCaoDoanhThuBen.add(chkInThuNganBaoCaoDoanhThuIn2Mat);
        pnlInThuNganBaoCaoDoanhThuBen.add(Box.createVerticalStrut(6));

        pnlInThuNganBaoCaoDoanhThuBen.add(sideTitle("Chiều giấy"));
        var huongGiayPdf = sideCombo(new String[]{"Chiều dọc", "Chiều ngang"});
        pnlInThuNganBaoCaoDoanhThuBen.add(huongGiayPdf);
        pnlInThuNganBaoCaoDoanhThuBen.add(Box.createVerticalStrut(6));
        pnlInThuNganBaoCaoDoanhThuBen.add(sideTitle("Khổ giấy"));
        var khoGiayPdf = sideCombo(new String[]{"A4 (210mm x 297mm)", "A5 (148mm x 210mm)"});
        pnlInThuNganBaoCaoDoanhThuBen.add(khoGiayPdf);
        pnlInThuNganBaoCaoDoanhThuBen.add(Box.createVerticalStrut(10));

        pnlInThuNganBaoCaoDoanhThuBen.add(sideTitle("Xuất File..."));
        pnlInThuNganBaoCaoDoanhThuBen.add(Box.createVerticalStrut(4));
        JPanel pnlInThuNganBaoCaoDoanhThuDongXuat = new JPanel(new GridLayout(1, 2, 8, 0));
        pnlInThuNganBaoCaoDoanhThuDongXuat.setOpaque(false);
        pnlInThuNganBaoCaoDoanhThuDongXuat.setMaximumSize(new Dimension(174, 58));
        pnlInThuNganBaoCaoDoanhThuDongXuat.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnInThuNganBaoCaoDoanhThuPDF = new JButton("Pdf", readIcon(new Color(180, 40, 40)));
        btnInThuNganBaoCaoDoanhThuPDF.setFont(UngDungPhongChu.THAN);
        btnInThuNganBaoCaoDoanhThuPDF.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInThuNganBaoCaoDoanhThuPDF.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInThuNganBaoCaoDoanhThuPDF.addActionListener(e -> PhieuInUi.exportReportAsPdf(
                this, tblInThuNganBaoCaoDoanhThu, TIEU_DE,
                "Chiều ngang".equals(huongGiayPdf.getSelectedItem()), khoGiayPdf.getSelectedIndex() == 1));


        JButton btnInThuNganBaoCaoDoanhThuExcel = new JButton("Excel", readIcon(new Color(30, 120, 60)));
        btnInThuNganBaoCaoDoanhThuExcel.setFont(UngDungPhongChu.THAN);
        btnInThuNganBaoCaoDoanhThuExcel.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInThuNganBaoCaoDoanhThuExcel.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInThuNganBaoCaoDoanhThuExcel.addActionListener(e -> PhieuInUi.exportTableAsExcel(this, tblInThuNganBaoCaoDoanhThu, TIEU_DE, "", TIEU_DE));
        pnlInThuNganBaoCaoDoanhThuDongXuat.add(btnInThuNganBaoCaoDoanhThuPDF);
        pnlInThuNganBaoCaoDoanhThuDongXuat.add(btnInThuNganBaoCaoDoanhThuExcel);
        pnlInThuNganBaoCaoDoanhThuBen.add(pnlInThuNganBaoCaoDoanhThuDongXuat);
        pnlInThuNganBaoCaoDoanhThuBen.add(Box.createVerticalGlue());
        return pnlInThuNganBaoCaoDoanhThuBen;
    }

    // Dựng báo cáo area
    private JPanel buildReportArea(LocalDateTime from, LocalDateTime to) {
        JTabbedPane tabInThuNganBaoCaoDoanhThuHienThiThe = new JTabbedPane();
        tabInThuNganBaoCaoDoanhThuHienThiThe.setFont(UngDungPhongChu.THAN);

        JPanel pnlInThuNganBaoCaoDoanhThuInMauNen = new JPanel(new GridBagLayout());
        pnlInThuNganBaoCaoDoanhThuInMauNen.setBackground(new Color(98, 98, 98));
        pnlInThuNganBaoCaoDoanhThuInMauNen.setBorder(new EmptyBorder(14, 24, 14, 24));
        JPanel pnlInThuNganBaoCaoDoanhThuGiay = new JPanel(new BorderLayout());
        pnlInThuNganBaoCaoDoanhThuGiay.setBackground(Color.WHITE);
        pnlInThuNganBaoCaoDoanhThuGiay.setPreferredSize(new Dimension(960, 680));
        pnlInThuNganBaoCaoDoanhThuGiay.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(45, 45, 45)),
                new EmptyBorder(24, 28, 24, 28)));

        JPanel pnlInThuNganBaoCaoDoanhThuHdr = new JPanel();
        pnlInThuNganBaoCaoDoanhThuHdr.setLayout(new BoxLayout(pnlInThuNganBaoCaoDoanhThuHdr, BoxLayout.Y_AXIS));
        pnlInThuNganBaoCaoDoanhThuHdr.setBackground(Color.WHITE);
        pnlInThuNganBaoCaoDoanhThuHdr.setBorder(new EmptyBorder(2, 12, 12, 12));
        JLabel lblInThuNganBaoCaoDoanhThuTien = new JLabel(TIEU_DE.toUpperCase(java.util.Locale.ROOT) + " — ĐÃ THU TIỀN");
        lblInThuNganBaoCaoDoanhThuTien.setFont(new Font(Font.SERIF, Font.BOLD, 17));
        lblInThuNganBaoCaoDoanhThuTien.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel lblInThuNganBaoCaoDoanhThuTu = new JLabel("Từ " + (from == null ? "" : from.format(DINH_DANG_NGAY_GIO))
                + " đến " + (to == null ? "" : to.format(DINH_DANG_NGAY_GIO)));
        lblInThuNganBaoCaoDoanhThuTu.setFont(new Font(Font.SERIF, Font.BOLD, 12));
        lblInThuNganBaoCaoDoanhThuTu.setAlignmentX(Component.CENTER_ALIGNMENT);
        pnlInThuNganBaoCaoDoanhThuHdr.add(lblInThuNganBaoCaoDoanhThuTien);
        pnlInThuNganBaoCaoDoanhThuHdr.add(Box.createVerticalStrut(4));
        pnlInThuNganBaoCaoDoanhThuHdr.add(lblInThuNganBaoCaoDoanhThuTu);
        pnlInThuNganBaoCaoDoanhThuGiay.add(pnlInThuNganBaoCaoDoanhThuHdr, BorderLayout.NORTH);

        JScrollPane scrInThuNganBaoCaoDoanhThuVungCuon = new JScrollPane(tblInThuNganBaoCaoDoanhThu);
        scrInThuNganBaoCaoDoanhThuVungCuon.setBorder(new LineBorder(Color.BLACK));
        scrInThuNganBaoCaoDoanhThuVungCuon.getViewport().setBackground(Color.WHITE);
        pnlInThuNganBaoCaoDoanhThuGiay.add(scrInThuNganBaoCaoDoanhThuVungCuon, BorderLayout.CENTER);
        pnlInThuNganBaoCaoDoanhThuGiay.add(vn.clinicmanagement.desktop.core.print.PhieuInUi.createReportSignaturePanel(
                "Người lập biểu", "Kế toán trưởng", "Thủ trưởng đơn vị"), BorderLayout.SOUTH);

        GridBagConstraints pgc = new GridBagConstraints();
        pgc.fill = GridBagConstraints.BOTH;
        pgc.weightx = 0.0;
        pgc.weighty = 1.0;
        pnlInThuNganBaoCaoDoanhThuInMauNen.add(pnlInThuNganBaoCaoDoanhThuGiay, pgc);

        JTable tblInThuNganBaoCaoDoanhThuDuLieuBang = buildTable(moHinhThanhVien, List.of());
        JScrollPane scrInThuNganBaoCaoDoanhThuDuLieu = new JScrollPane(tblInThuNganBaoCaoDoanhThuDuLieuBang);
        scrInThuNganBaoCaoDoanhThuDuLieu.getViewport().setBackground(Color.WHITE);

        tabInThuNganBaoCaoDoanhThuHienThiThe.addTab("Bản In", pnlInThuNganBaoCaoDoanhThuInMauNen);
        tabInThuNganBaoCaoDoanhThuHienThiThe.addTab("Dữ Liệu", scrInThuNganBaoCaoDoanhThuDuLieu);

        JPanel pnlInThuNganBaoCaoDoanhThuBaoLai = new JPanel(new BorderLayout());
        pnlInThuNganBaoCaoDoanhThuBaoLai.add(tabInThuNganBaoCaoDoanhThuHienThiThe, BorderLayout.CENTER);
        return pnlInThuNganBaoCaoDoanhThuBaoLai;
    }

    // Dựng trạng thái thanh
    private JPanel buildStatusBar() {
        JPanel pnlInThuNganBaoCaoDoanhThuKhung = new JPanel(new BorderLayout());
        pnlInThuNganBaoCaoDoanhThuKhung.setBackground(new Color(240, 242, 245));
        pnlInThuNganBaoCaoDoanhThuKhung.setBorder(new MatteBorder(1, 0, 0, 0, new Color(190, 194, 200)));
        pnlInThuNganBaoCaoDoanhThuKhung.setPreferredSize(new Dimension(100, 32));

        JPanel pnlInThuNganBaoCaoDoanhThuTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        pnlInThuNganBaoCaoDoanhThuTrai.setOpaque(false);
        pnlInThuNganBaoCaoDoanhThuTrai.add(new JLabel("☰ ▾"));
        pnlInThuNganBaoCaoDoanhThuKhung.add(pnlInThuNganBaoCaoDoanhThuTrai, BorderLayout.WEST);

        JPanel pnlInThuNganBaoCaoDoanhThuGiua = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        pnlInThuNganBaoCaoDoanhThuGiua.setOpaque(false);
        pnlInThuNganBaoCaoDoanhThuGiua.add(new JLabel("←"));
        JTextField txtInThuNganBaoCaoDoanhThuTuoiBenhNhanHop = new JTextField("1", 3);
        txtInThuNganBaoCaoDoanhThuTuoiBenhNhanHop.setHorizontalAlignment(SwingConstants.CENTER);
        pnlInThuNganBaoCaoDoanhThuGiua.add(txtInThuNganBaoCaoDoanhThuTuoiBenhNhanHop);
        pnlInThuNganBaoCaoDoanhThuGiua.add(new JLabel("/ 1 →"));
        pnlInThuNganBaoCaoDoanhThuKhung.add(pnlInThuNganBaoCaoDoanhThuGiua, BorderLayout.CENTER);

        JPanel pnlInThuNganBaoCaoDoanhThuPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        pnlInThuNganBaoCaoDoanhThuPhai.setOpaque(false);
        JSlider sldInThuNganBaoCaoDoanhThuTruot = new JSlider(60, 150, 100);
        sldInThuNganBaoCaoDoanhThuTruot.setOpaque(false);
        sldInThuNganBaoCaoDoanhThuTruot.setPreferredSize(new Dimension(130, 20));
        sldInThuNganBaoCaoDoanhThuTruot.addChangeListener(e -> {
            int z = sldInThuNganBaoCaoDoanhThuTruot.getValue();
            lblInThuNganBaoCaoDoanhThu100.setText(z + "%");
            tblInThuNganBaoCaoDoanhThu.setRowHeight(Math.max(16, 22 * z / 100));
        });
        pnlInThuNganBaoCaoDoanhThuPhai.add(lblInThuNganBaoCaoDoanhThu100);
        pnlInThuNganBaoCaoDoanhThuPhai.add(sldInThuNganBaoCaoDoanhThuTruot);
        pnlInThuNganBaoCaoDoanhThuKhung.add(pnlInThuNganBaoCaoDoanhThuPhai, BorderLayout.EAST);
        return pnlInThuNganBaoCaoDoanhThuKhung;
    }

    // In bảng
    private void printBaoCaoDoanhThuDichVuChiTiet() {
        try { tblInThuNganBaoCaoDoanhThu.print(JTable.PrintMode.FIT_WIDTH); }
        catch (PrinterException ex) {
            JOptionPane.showMessageDialog(this, "Không thể in: " + ex.getMessage(), "In Báo Cáo", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Định dạng gạch nối
    private static String fmtDash(BigDecimal v) {
        if (v == null || v.compareTo(BigDecimal.ZERO) == 0) return "-";
        return TIEN_DINH_DANG.format(v);
    }

    // Xử lý side tiêu đề
    private static JLabel sideTitle(String text) {
        JLabel lblInThuNganBaoCaoDoanhThuThongTin = new JLabel(text);
        lblInThuNganBaoCaoDoanhThuThongTin.setFont(UngDungPhongChu.NHO_DAM);
        lblInThuNganBaoCaoDoanhThuThongTin.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lblInThuNganBaoCaoDoanhThuThongTin;
    }

    // Xử lý side hộp chọn
    private static JComboBox<String> sideCombo(String[] items) {
        JComboBox<String> cmpInThuNganBaoCaoDoanhThuLuaChon = new JComboBox<>(items);
        cmpInThuNganBaoCaoDoanhThuLuaChon.setFont(UngDungPhongChu.NHO);
        cmpInThuNganBaoCaoDoanhThuLuaChon.setMaximumSize(new Dimension(174, 24));
        cmpInThuNganBaoCaoDoanhThuLuaChon.setAlignmentX(Component.LEFT_ALIGNMENT);
        return cmpInThuNganBaoCaoDoanhThuLuaChon;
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
