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
 * Màn hình mẫu phiếu in toàn màn hình cho "Báo Cáo Doanh Thu Theo Phòng Khám".
 */
public final class BaoCaoDoanhThuPhongKhamInHopThoai extends JDialog {
    public static final String TIEU_DE = "Báo cáo doanh thu theo phòng khám";
    private static final DecimalFormat TIEN_DINH_DANG = new DecimalFormat("#,##0");
    private static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final Color LIEN_KET_XANH_DUONG = new Color(0, 78, 178);

    public record ServiceLine(String name, int qty, BigDecimal amount, BigDecimal discount, BigDecimal patientPay) {}

    public record VisitDetail(
            int visitId, String dateStr, String roomName, String patientName,
            String birthMale, String birthFemale, String address,
            BigDecimal amount, BigDecimal discount, BigDecimal patientPay, BigDecimal paid,
            List<ServiceLine> services
    ) {}

    private static final String[] CAC_COT = {
            "STT", "Ngày khám", "Tên bệnh nhân", "Nam", "Nữ", "Địa chỉ",
            "SL bệnh nhân", "Thành tiền", "Miễn giảm", "Số tiền thu của người bệnh", "Số tiền đã thu"
    };
    private static final int[] COT_CAC_DO_RONG = {55, 80, 175, 48, 48, 220, 80, 90, 80, 120, 95};

    private final DefaultTableModel moHinhThanhVien;
    private final JTable tblInThuNganBaoCaoDoanhThu;
    private final JLabel lblInThuNganBaoCaoDoanhThu100 = new JLabel("100%");

    public BaoCaoDoanhThuPhongKhamInHopThoai(Window owner,
                                             List<VisitDetail> visits,
                                             boolean groupByDate,
                                             boolean withPatient,
                                             boolean withService,
                                             String selectedRoomName,
                                             LocalDateTime from,
                                             LocalDateTime to) {
        super(owner, buildTitle(), ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);

        List<Integer> cacDongDam = new ArrayList<>();
        this.moHinhThanhVien = buildModel(visits, groupByDate, withPatient, withService, cacDongDam);
        this.tblInThuNganBaoCaoDoanhThu = buildTable(this.moHinhThanhVien, cacDongDam);

        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(
                e -> printBaoCaoDoanhThuPhongKham(),
                KeyStroke.getKeyStroke(KeyEvent.VK_P, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        add(buildSidebar(), BorderLayout.WEST);
        add(buildReportArea(selectedRoomName, from, to), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
    }

    // Dựng mô hình dữ liệu
    private static DefaultTableModel buildModel(List<VisitDetail> visits,
                                                boolean groupByDate,
                                                boolean withPatient,
                                                boolean withService,
                                                List<Integer> boldRows) {
        DefaultTableModel tm = new DefaultTableModel(CAC_COT, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        Map<String, List<VisitDetail>> nhomTheo = new LinkedHashMap<>();
        for (VisitDetail v : visits) {
            String khoa = groupByDate ? v.dateStr() : "(Không nhóm dữ liệu)";
            nhomTheo.computeIfAbsent(khoa, x -> new ArrayList<>()).add(v);
        }

        int soLuongToanBo = 0;
        BigDecimal tongSoTien = BigDecimal.ZERO, tongGiamGia = BigDecimal.ZERO,
                tongBenhNhanTra = BigDecimal.ZERO, tongDaTra = BigDecimal.ZERO;

        for (var mucTheoNhom : nhomTheo.entrySet()) {
            List<VisitDetail> cacDongTrongNhom = mucTheoNhom.getValue();
            BigDecimal tongTienNhom = BigDecimal.ZERO, tongGiamGiaNhom = BigDecimal.ZERO, tongBenhNhanTraTrongNhom = BigDecimal.ZERO, gPaid = BigDecimal.ZERO;
            for (VisitDetail v : cacDongTrongNhom) {
                tongTienNhom = tongTienNhom.add(v.amount());
                tongGiamGiaNhom = tongGiamGiaNhom.add(v.discount());
                tongBenhNhanTraTrongNhom = tongBenhNhanTraTrongNhom.add(v.patientPay());
                gPaid = gPaid.add(v.paid());
            }
            boldRows.add(tm.getRowCount());
            tm.addRow(new Object[]{
                    mucTheoNhom.getKey(), "", "", "", "", "",
                    cacDongTrongNhom.size(), fmtDash(tongTienNhom), fmtDash(tongGiamGiaNhom), fmtDash(tongBenhNhanTraTrongNhom), fmtDash(gPaid)
            });

            Map<String, List<VisitDetail>> theoPhong = new LinkedHashMap<>();
            for (VisitDetail v : cacDongTrongNhom) theoPhong.computeIfAbsent(v.roomName(), x -> new ArrayList<>()).add(v);
            for (var mucTheoPhong : theoPhong.entrySet()) {
                List<VisitDetail> cacDongTrongPhong = mucTheoPhong.getValue();
                BigDecimal tongTienPhong = BigDecimal.ZERO, tongGiamGiaPhong = BigDecimal.ZERO, tongBenhNhanTraTrongPhong = BigDecimal.ZERO, rPaid = BigDecimal.ZERO;
                for (VisitDetail v : cacDongTrongPhong) {
                    tongTienPhong = tongTienPhong.add(v.amount());
                    tongGiamGiaPhong = tongGiamGiaPhong.add(v.discount());
                    tongBenhNhanTraTrongPhong = tongBenhNhanTraTrongPhong.add(v.patientPay());
                    rPaid = rPaid.add(v.paid());
                }
                boldRows.add(tm.getRowCount());
                tm.addRow(new Object[]{
                        mucTheoPhong.getKey(), "", "", "", "", "",
                        cacDongTrongPhong.size(), fmtDash(tongTienPhong), fmtDash(tongGiamGiaPhong), fmtDash(tongBenhNhanTraTrongPhong), fmtDash(rPaid)
                });
                if (withPatient || withService) {
                    int stt = 1;
                    for (VisitDetail v : cacDongTrongPhong) {
                        if (withPatient) {
                            tm.addRow(new Object[]{
                                    stt++, v.dateStr(), v.patientName(), v.birthMale(), v.birthFemale(), v.address(),
                                    1, fmtDash(v.amount()), fmtDash(v.discount()), fmtDash(v.patientPay()), fmtDash(v.paid())
                            });
                        }
                        if (withService) {
                            for (ServiceLine svc : v.services()) {
                                tm.addRow(new Object[]{
                                        withPatient ? "" : stt++,
                                        withPatient ? "" : v.dateStr(),
                                        (withPatient ? "   • " : "") + svc.name(),
                                        "", "", "",
                                        svc.qty(), fmtDash(svc.amount()), fmtDash(svc.discount()), fmtDash(svc.patientPay()), "-"
                                });
                            }
                        }
                    }
                }
            }
            soLuongToanBo += cacDongTrongNhom.size();
            tongSoTien = tongSoTien.add(tongTienNhom);
            tongGiamGia = tongGiamGia.add(tongGiamGiaNhom);
            tongBenhNhanTra = tongBenhNhanTra.add(tongBenhNhanTraTrongNhom);
            tongDaTra = tongDaTra.add(gPaid);
        }

        tm.addRow(new Object[]{
                "", "", "", "", "", "Tổng Cộng",
                soLuongToanBo, fmtDash(tongSoTien), fmtDash(tongGiamGia), fmtDash(tongBenhNhanTra), fmtDash(tongDaTra)
        });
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
                setBackground(s ? new Color(0, 120, 215) : (laDongTong ? new Color(255, 255, 224) : Color.WHITE));
                setForeground(s ? Color.WHITE : Color.BLACK);
                if (laDongTong && c == 5) setHorizontalAlignment(SwingConstants.RIGHT);
                else if (c >= 6) setHorizontalAlignment(SwingConstants.RIGHT);
                else if (c == 0 && !laNhom) setHorizontalAlignment(SwingConstants.CENTER);
                else if (c == 1 || c == 3 || c == 4) setHorizontalAlignment(SwingConstants.CENTER);
                else setHorizontalAlignment(SwingConstants.LEFT);
                setBorder(new EmptyBorder(0, 5, 0, 5));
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
        btnInThuNganBaoCaoDoanhThuIn.addActionListener(e -> printBaoCaoDoanhThuPhongKham());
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
        var huongGiayPdf = sideCombo(new String[]{"Chiều ngang", "Chiều dọc"});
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
    private JPanel buildReportArea(String selectedRoomName, LocalDateTime from, LocalDateTime to) {
        JTabbedPane tabInThuNganBaoCaoDoanhThuHienThiThe = new JTabbedPane();
        tabInThuNganBaoCaoDoanhThuHienThiThe.setFont(UngDungPhongChu.THAN);

        JPanel pnlInThuNganBaoCaoDoanhThuInMauNen = new JPanel(new BorderLayout());
        pnlInThuNganBaoCaoDoanhThuInMauNen.setBackground(new Color(210, 214, 220));
        pnlInThuNganBaoCaoDoanhThuInMauNen.setBorder(new EmptyBorder(14, 24, 14, 24));
        JPanel pnlInThuNganBaoCaoDoanhThuGiay = new JPanel(new BorderLayout());
        pnlInThuNganBaoCaoDoanhThuGiay.setBackground(Color.WHITE);
        pnlInThuNganBaoCaoDoanhThuGiay.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(145, 150, 158)),
                new EmptyBorder(18, 22, 18, 22)));

        JPanel pnlInThuNganBaoCaoDoanhThuHdr = new JPanel();
        pnlInThuNganBaoCaoDoanhThuHdr.setLayout(new BoxLayout(pnlInThuNganBaoCaoDoanhThuHdr, BoxLayout.Y_AXIS));
        pnlInThuNganBaoCaoDoanhThuHdr.setBackground(Color.WHITE);
        pnlInThuNganBaoCaoDoanhThuHdr.setBorder(new EmptyBorder(2, 12, 10, 12));
        JLabel lblInThuNganBaoCaoDoanhThuT1 = new JLabel(TIEU_DE.toUpperCase(java.util.Locale.ROOT));
        lblInThuNganBaoCaoDoanhThuT1.setFont(new Font(Font.SERIF, Font.BOLD, 17));
        lblInThuNganBaoCaoDoanhThuT1.setAlignmentX(Component.CENTER_ALIGNMENT);
        String phongPhu = (selectedRoomName == null || selectedRoomName.isEmpty()) ? "" : " — " + selectedRoomName;
        JLabel lblInThuNganBaoCaoDoanhThuTu = new JLabel("Từ " + (from == null ? "" : from.format(DINH_DANG_NGAY_GIO))
                + " đến " + (to == null ? "" : to.format(DINH_DANG_NGAY_GIO)) + phongPhu);
        lblInThuNganBaoCaoDoanhThuTu.setFont(new Font(Font.SERIF, Font.BOLD, 12));
        lblInThuNganBaoCaoDoanhThuTu.setAlignmentX(Component.CENTER_ALIGNMENT);
        pnlInThuNganBaoCaoDoanhThuHdr.add(lblInThuNganBaoCaoDoanhThuT1);
        pnlInThuNganBaoCaoDoanhThuHdr.add(Box.createVerticalStrut(4));
        pnlInThuNganBaoCaoDoanhThuHdr.add(lblInThuNganBaoCaoDoanhThuTu);
        pnlInThuNganBaoCaoDoanhThuGiay.add(pnlInThuNganBaoCaoDoanhThuHdr, BorderLayout.NORTH);

        JScrollPane scrInThuNganBaoCaoDoanhThuIn = new JScrollPane(tblInThuNganBaoCaoDoanhThu);
        scrInThuNganBaoCaoDoanhThuIn.setBorder(new LineBorder(Color.BLACK));
        scrInThuNganBaoCaoDoanhThuIn.getViewport().setBackground(Color.WHITE);
        pnlInThuNganBaoCaoDoanhThuGiay.add(scrInThuNganBaoCaoDoanhThuIn, BorderLayout.CENTER);
        pnlInThuNganBaoCaoDoanhThuGiay.add(vn.clinicmanagement.desktop.core.print.PhieuInUi.createReportSignaturePanel(
                "Người lập biểu", "Kế toán trưởng", "Thủ trưởng đơn vị"), BorderLayout.SOUTH);
        pnlInThuNganBaoCaoDoanhThuInMauNen.add(pnlInThuNganBaoCaoDoanhThuGiay, BorderLayout.CENTER);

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
    private void printBaoCaoDoanhThuPhongKham() {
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
