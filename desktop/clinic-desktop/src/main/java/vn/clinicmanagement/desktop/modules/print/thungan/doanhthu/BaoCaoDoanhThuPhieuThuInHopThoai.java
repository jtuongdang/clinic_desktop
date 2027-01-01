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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Màn hình mẫu phiếu in báo cáo doanh thu theo phiếu thu (mở toàn màn hình khi bấm OK ở Tùy Chọn Báo Cáo).
 * Đồng bộ giao diện EHC: [8018] - BC_008_BaoCaoDoanhThu_PhieuThu.xls.
 */
public final class BaoCaoDoanhThuPhieuThuInHopThoai extends JDialog {
    public static final String TIEU_DE = "Báo cáo doanh thu theo phiếu thu";
    private static final DecimalFormat TIEN_DINH_DANG = new DecimalFormat("#,##0");
    private static final DateTimeFormatter DAU_RA_NGAY_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final DateTimeFormatter NGAY_DAU_RA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public record ReceiptPrintRow(
            String cashierName,
            String receiptCode,
            LocalDateTime receiptTime,
            LocalDateTime visitDate,
            String patientName,
            String birthMale,
            String birthFemale,
            String address,
            String receiptType,
            String feeCode,
            String paymentMethod,
            String note,
            BigDecimal cancelAmount,
            String cancelReason,
            BigDecimal collectAmount,
            BigDecimal refundAmount,
            BigDecimal advanceAmount,
            BigDecimal advanceRefundAmount,
            BigDecimal discountAmount,
            String discountReason
    ) {}

    private static final String[] CAC_COT = {
            "STT", "Số phiếu thu", "Ngày phiếu thu", "Ngày đến khám", "Tên bệnh nhân",
            "Năm sinh (Nam)", "Năm sinh (Nữ)", "Địa chỉ", "Loại phiếu", "Mã viện phí",
            "Hình thức phiếu thu", "Ghi chú",
            "Hủy phiếu - Số tiền", "Hủy phiếu - Lý do hủy",
            "Thu tiền", "Hoàn tiền", "Tạm ứng", "Hoàn ứng", "Miễn giảm", "Lý do miễn giảm"
    };
    private static final int[] COT_CAC_DO_RONG = {
            42, 115, 110, 90, 165,
            60, 60, 200, 75, 75,
            105, 220,
            75, 110,
            90, 80, 80, 80, 80, 120
    };

    private final List<ReceiptPrintRow> cacDongThanhVien;
    private final String nhomCheDo;
    private final boolean nhomDuyNhat;
    private final LocalDateTime tuThanhVien;
    private final LocalDateTime denThanhVien;
    private final DefaultTableModel moHinhThanhVien;
    private final JTable tblInThuNganBaoCaoDoanhThu;
    private final JTable tblInThuNganBaoCaoDoanhThuXemTruoc;
    private final JLabel lblInThuNganBaoCaoDoanhThu100 = new JLabel("100%");

    public BaoCaoDoanhThuPhieuThuInHopThoai(Window owner,
                                            List<ReceiptPrintRow> rows,
                                            String groupMode,
                                            boolean groupOnly,
                                            LocalDateTime from,
                                            LocalDateTime to) {
        super(owner, buildTitle(), ModalityType.APPLICATION_MODAL);
        this.cacDongThanhVien = rows == null ? List.of() : List.copyOf(rows);
        this.nhomCheDo = groupMode == null ? "NONE" : groupMode;
        this.nhomDuyNhat = groupOnly;
        this.tuThanhVien = from;
        this.denThanhVien = to;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);

        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(
                e -> printBaoCaoDoanhThuTheoPhieuThu(),
                KeyStroke.getKeyStroke(KeyEvent.VK_P, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        this.moHinhThanhVien = buildModel();
        this.tblInThuNganBaoCaoDoanhThu = buildTable();
        this.tblInThuNganBaoCaoDoanhThuXemTruoc = buildTable();

        add(buildLeftSidebar(), BorderLayout.WEST);
        add(buildRightReportArea(), BorderLayout.CENTER);
        add(buildBottomStatusBar(), BorderLayout.SOUTH);
    }

    // Dựng mô hình dữ liệu
    private DefaultTableModel buildModel() {
        DefaultTableModel tm = new DefaultTableModel(CAC_COT, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };

        if (!"NONE".equals(nhomCheDo)) {
            Map<String, List<ReceiptPrintRow>> cacNhom = new LinkedHashMap<>();
            for (ReceiptPrintRow r : cacDongThanhVien) {
                String k = "DATE".equals(nhomCheDo)
                        ? (r.receiptTime() == null ? "Không rõ ngày" : r.receiptTime().toLocalDate().format(NGAY_DAU_RA))
                        : (r.cashierName() == null || r.cashierName().isBlank()) ? "Thu ngân" : r.cashierName();
                cacNhom.computeIfAbsent(k, x -> new ArrayList<>()).add(r);
            }
            for (var banGhi : cacNhom.entrySet()) {
                BigDecimal nhomThu = BigDecimal.ZERO;
                BigDecimal nhomHuy = BigDecimal.ZERO;
                BigDecimal nhomHoanTra = BigDecimal.ZERO;
                BigDecimal grpAdv = BigDecimal.ZERO;
                BigDecimal grpAdvRef = BigDecimal.ZERO;
                BigDecimal nhomGiamGia = BigDecimal.ZERO;
                for (ReceiptPrintRow r : banGhi.getValue()) {
                    nhomThu = nhomThu.add(nz(r.collectAmount()));
                    nhomHuy = nhomHuy.add(nz(r.cancelAmount()));
                    nhomHoanTra = nhomHoanTra.add(nz(r.refundAmount()));
                    grpAdv = grpAdv.add(nz(r.advanceAmount()));
                    grpAdvRef = grpAdvRef.add(nz(r.advanceRefundAmount()));
                    nhomGiamGia = nhomGiamGia.add(nz(r.discountAmount()));
                }
                tm.addRow(new Object[]{
                        banGhi.getKey(), "", "", "", "", "", "", "", "", "", "", "",
                        fmtDash(nhomHuy), "",
                        fmtDash(nhomThu), fmtDash(nhomHoanTra), fmtDash(grpAdv), fmtDash(grpAdvRef), fmtDash(nhomGiamGia), ""
                });
                if (nhomDuyNhat) continue;
                int stt = 1;
                for (ReceiptPrintRow r : banGhi.getValue()) {
                    tm.addRow(toRowArray(stt++, r));
                }
            }
        } else {
            int stt = 1;
            for (ReceiptPrintRow r : cacDongThanhVien) {
                tm.addRow(toRowArray(stt++, r));
            }
        }
        return tm;
    }

    // Chuyển sang dòng array
    private static Object[] toRowArray(int stt, ReceiptPrintRow r) {
        return new Object[]{
                stt,
                Objects.toString(r.receiptCode(), ""),
                r.receiptTime() == null ? "" : r.receiptTime().format(DAU_RA_NGAY_GIO),
                r.visitDate() == null ? "" : r.visitDate().format(NGAY_DAU_RA),
                Objects.toString(r.patientName(), ""),
                Objects.toString(r.birthMale(), ""),
                Objects.toString(r.birthFemale(), ""),
                Objects.toString(r.address(), ""),
                Objects.toString(r.receiptType(), "Thu tiền"),
                Objects.toString(r.feeCode(), ""),
                Objects.toString(r.paymentMethod(), "Tiền mặt"),
                Objects.toString(r.note(), ""),
                fmtDash(r.cancelAmount()),
                Objects.toString(r.cancelReason(), ""),
                fmtDash(r.collectAmount()),
                fmtDash(r.refundAmount()),
                fmtDash(r.advanceAmount()),
                fmtDash(r.advanceRefundAmount()),
                fmtDash(r.discountAmount()),
                Objects.toString(r.discountReason(), "")
        };
    }

    // Dựng bảng
    private JTable buildTable() {
        JTable tblInThuNganBaoCaoDoanhThuDanhSach = new JTable(moHinhThanhVien);
        tblInThuNganBaoCaoDoanhThuDanhSach.setFont(UngDungPhongChu.THAN);
        tblInThuNganBaoCaoDoanhThuDanhSach.setRowHeight(24);
        tblInThuNganBaoCaoDoanhThuDanhSach.setShowGrid(true);
        tblInThuNganBaoCaoDoanhThuDanhSach.setGridColor(new Color(170, 175, 182));
        tblInThuNganBaoCaoDoanhThuDanhSach.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        tblInThuNganBaoCaoDoanhThuDanhSach.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        tblInThuNganBaoCaoDoanhThuDanhSach.getTableHeader().setReorderingAllowed(false);

        for (int i = 0; i < COT_CAC_DO_RONG.length; i++) {
            tblInThuNganBaoCaoDoanhThuDanhSach.getColumnModel().getColumn(i).setPreferredWidth(COT_CAC_DO_RONG[i]);
        }

        tblInThuNganBaoCaoDoanhThuDanhSach.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tblInThuNganBaoCaoDoanhThuDanhSach2, Object val, boolean sel,
                                                                     boolean foc, int row, int col) {
                super.getTableCellRendererComponent(tblInThuNganBaoCaoDoanhThuDanhSach2, val, sel, foc, row, col);
                setBorder(new EmptyBorder(0, 5, 0, 5));
                Object dauTien = tblInThuNganBaoCaoDoanhThuDanhSach2.getValueAt(row, 0);
                boolean dongLaNhom = dauTien instanceof String s && !(s.matches("\\d+"));
                if (dongLaNhom) {
                    setFont(UngDungPhongChu.THAN_DAM);
                    setBackground(sel ? new Color(0, 120, 215) : new Color(242, 245, 249));
                } else {
                    setFont(UngDungPhongChu.THAN);
                    setBackground(sel ? new Color(0, 120, 215) : Color.WHITE);
                }
                setForeground(sel ? Color.WHITE : Color.BLACK);

                if (col == 0 && !dongLaNhom) setHorizontalAlignment(SwingConstants.CENTER);
                else if (col == 2 || col == 3 || col == 5 || col == 6 || col == 9) setHorizontalAlignment(SwingConstants.CENTER);
                else if (col == 12 || col >= 14 && col <= 18) setHorizontalAlignment(SwingConstants.RIGHT);
                else setHorizontalAlignment(SwingConstants.LEFT);
                return this;
            }
        });
        return tblInThuNganBaoCaoDoanhThuDanhSach;
    }

    // Dựng bên trái thanh bên
    private JPanel buildLeftSidebar() {
        JPanel pnlInThuNganBaoCaoDoanhThuBen = new JPanel();
        pnlInThuNganBaoCaoDoanhThuBen.setLayout(new BoxLayout(pnlInThuNganBaoCaoDoanhThuBen, BoxLayout.Y_AXIS));
        pnlInThuNganBaoCaoDoanhThuBen.setPreferredSize(new Dimension(190, 100));
        pnlInThuNganBaoCaoDoanhThuBen.setBackground(new Color(238, 242, 247));
        pnlInThuNganBaoCaoDoanhThuBen.setBorder(new MatteBorder(0, 0, 0, 1, new Color(185, 190, 198)));
        pnlInThuNganBaoCaoDoanhThuBen.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 0, 1, new Color(185, 190, 198)),
                new EmptyBorder(8, 8, 8, 8)));

        // Top Print button + copies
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
        btnInThuNganBaoCaoDoanhThuIn.addActionListener(e -> printBaoCaoDoanhThuTheoPhieuThu());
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

        // Máy In
        pnlInThuNganBaoCaoDoanhThuBen.add(sectionTitle("Máy In"));
        pnlInThuNganBaoCaoDoanhThuBen.add(combo(new String[]{"Microsoft Print to PDF", "Default Printer"}));
        pnlInThuNganBaoCaoDoanhThuBen.add(Box.createVerticalStrut(4));
        pnlInThuNganBaoCaoDoanhThuBen.add(combo(new String[]{"Automatically Select", "Khay 1"}));
        JLabel lblInThuNganBaoCaoDoanhThuCauHinhMayIn = new JLabel("<html><u>Cấu hình máy in</u></html>");
        lblInThuNganBaoCaoDoanhThuCauHinhMayIn.setFont(UngDungPhongChu.NHO);
        lblInThuNganBaoCaoDoanhThuCauHinhMayIn.setForeground(new Color(0, 78, 178));
        lblInThuNganBaoCaoDoanhThuCauHinhMayIn.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblInThuNganBaoCaoDoanhThuCauHinhMayIn.setBorder(new EmptyBorder(4, 38, 8, 0));
        pnlInThuNganBaoCaoDoanhThuBen.add(lblInThuNganBaoCaoDoanhThuCauHinhMayIn);

        // Tùy Chọn
        pnlInThuNganBaoCaoDoanhThuBen.add(sectionTitle("Tùy Chọn"));
        pnlInThuNganBaoCaoDoanhThuBen.add(combo(new String[]{"In tất cả các trang", "Trang hiện tại"}));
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

        // Chiều giấy & Khổ giấy
        pnlInThuNganBaoCaoDoanhThuBen.add(sectionTitle("Chiều giấy"));
        var huongGiayPdf = combo(new String[]{"Chiều ngang", "Chiều dọc"});
        pnlInThuNganBaoCaoDoanhThuBen.add(huongGiayPdf);
        pnlInThuNganBaoCaoDoanhThuBen.add(Box.createVerticalStrut(6));
        pnlInThuNganBaoCaoDoanhThuBen.add(sectionTitle("Khổ giấy"));
        var khoGiayPdf = combo(new String[]{"A4 (210mm x 297mm)", "A5 (148mm x 210mm)"});
        pnlInThuNganBaoCaoDoanhThuBen.add(khoGiayPdf);
        pnlInThuNganBaoCaoDoanhThuBen.add(Box.createVerticalStrut(10));

        // Xuất File...
        pnlInThuNganBaoCaoDoanhThuBen.add(sectionTitle("Xuất File..."));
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
                this, tblInThuNganBaoCaoDoanhThuXemTruoc, TIEU_DE,
                "Chiều ngang".equals(huongGiayPdf.getSelectedItem()), khoGiayPdf.getSelectedIndex() == 1));


        JButton btnInThuNganBaoCaoDoanhThuExcel = new JButton("Excel", readIcon(new Color(30, 120, 60)));
        btnInThuNganBaoCaoDoanhThuExcel.setFont(UngDungPhongChu.THAN);
        btnInThuNganBaoCaoDoanhThuExcel.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInThuNganBaoCaoDoanhThuExcel.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInThuNganBaoCaoDoanhThuExcel.addActionListener(e -> PhieuInUi.exportTableAsExcel(this, tblInThuNganBaoCaoDoanhThuXemTruoc, TIEU_DE, "", TIEU_DE));
        pnlInThuNganBaoCaoDoanhThuDongXuat.add(btnInThuNganBaoCaoDoanhThuPDF);
        pnlInThuNganBaoCaoDoanhThuDongXuat.add(btnInThuNganBaoCaoDoanhThuExcel);
        pnlInThuNganBaoCaoDoanhThuBen.add(pnlInThuNganBaoCaoDoanhThuDongXuat);
        pnlInThuNganBaoCaoDoanhThuBen.add(Box.createVerticalGlue());
        return pnlInThuNganBaoCaoDoanhThuBen;
    }

    // Dựng bên phải báo cáo area
    private JPanel buildRightReportArea() {
        JPanel pnlInThuNganBaoCaoDoanhThuBaoLai = new JPanel(new BorderLayout());
        pnlInThuNganBaoCaoDoanhThuBaoLai.setBackground(Color.WHITE);

        JTabbedPane tabInThuNganBaoCaoDoanhThuHienThiThe = new JTabbedPane();
        tabInThuNganBaoCaoDoanhThuHienThiThe.setFont(UngDungPhongChu.THAN);

        // Mỗi thẻ cần bảng riêng; dùng lại cùng JTable sẽ chuyển nó khỏi thẻ Bản In.
        tabInThuNganBaoCaoDoanhThuHienThiThe.addTab("Bản In", buildSheetPanel(tblInThuNganBaoCaoDoanhThuXemTruoc));
        tabInThuNganBaoCaoDoanhThuHienThiThe.addTab("Dữ Liệu", buildSheetPanel(tblInThuNganBaoCaoDoanhThu));
        tabInThuNganBaoCaoDoanhThuHienThiThe.setSelectedIndex(0);

        pnlInThuNganBaoCaoDoanhThuBaoLai.add(tabInThuNganBaoCaoDoanhThuHienThiThe, BorderLayout.CENTER);
        return pnlInThuNganBaoCaoDoanhThuBaoLai;
    }

    // Dựng sheet khung
    private JPanel buildSheetPanel(JTable tblInThuNganBaoCaoDoanhThuSheetBang) {
        JPanel pnlInThuNganBaoCaoDoanhThuTrangTinh = new JPanel(new BorderLayout());
        pnlInThuNganBaoCaoDoanhThuTrangTinh.setBackground(Color.WHITE);

        JPanel pnlInThuNganBaoCaoDoanhThuTieuDe = new JPanel();
        pnlInThuNganBaoCaoDoanhThuTieuDe.setLayout(new BoxLayout(pnlInThuNganBaoCaoDoanhThuTieuDe, BoxLayout.Y_AXIS));
        pnlInThuNganBaoCaoDoanhThuTieuDe.setBackground(Color.WHITE);
        pnlInThuNganBaoCaoDoanhThuTieuDe.setBorder(new EmptyBorder(8, 12, 8, 12));

        JLabel lblInThuNganBaoCaoDoanhThuT1 = new JLabel(TIEU_DE.toUpperCase(java.util.Locale.ROOT), SwingConstants.CENTER);
        lblInThuNganBaoCaoDoanhThuT1.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        lblInThuNganBaoCaoDoanhThuT1.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblInThuNganBaoCaoDoanhThuToanBoThoiGian = new JLabel(tuThanhVien == null || denThanhVien == null ? "Toàn bộ thời gian"
                : "Từ " + tuThanhVien.format(DAU_RA_NGAY_GIO) + " đến " + denThanhVien.format(DAU_RA_NGAY_GIO), SwingConstants.CENTER);
        lblInThuNganBaoCaoDoanhThuToanBoThoiGian.setFont(UngDungPhongChu.THAN_DAM);
        lblInThuNganBaoCaoDoanhThuToanBoThoiGian.setAlignmentX(Component.CENTER_ALIGNMENT);

        pnlInThuNganBaoCaoDoanhThuTieuDe.add(lblInThuNganBaoCaoDoanhThuT1);
        pnlInThuNganBaoCaoDoanhThuTieuDe.add(Box.createVerticalStrut(3));
        pnlInThuNganBaoCaoDoanhThuTieuDe.add(lblInThuNganBaoCaoDoanhThuToanBoThoiGian);
        pnlInThuNganBaoCaoDoanhThuTrangTinh.add(pnlInThuNganBaoCaoDoanhThuTieuDe, BorderLayout.NORTH);

        JScrollPane scrInThuNganBaoCaoDoanhThuVungCuon = new JScrollPane(tblInThuNganBaoCaoDoanhThuSheetBang,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrInThuNganBaoCaoDoanhThuVungCuon.setBorder(new LineBorder(new Color(180, 185, 192)));
        scrInThuNganBaoCaoDoanhThuVungCuon.getViewport().setBackground(Color.WHITE);
        pnlInThuNganBaoCaoDoanhThuTrangTinh.add(scrInThuNganBaoCaoDoanhThuVungCuon, BorderLayout.CENTER);

        JPanel pnlInThuNganBaoCaoDoanhThuTrangTinhThe = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        pnlInThuNganBaoCaoDoanhThuTrangTinhThe.setBackground(new Color(240, 242, 245));
        pnlInThuNganBaoCaoDoanhThuTrangTinhThe.setBorder(new MatteBorder(1, 0, 0, 0, new Color(195, 200, 206)));
        JLabel lblInThuNganBaoCaoDoanhThu1TongHopPhieuThu = new JLabel("1.TongHopPhieuThu");
        lblInThuNganBaoCaoDoanhThu1TongHopPhieuThu.setFont(UngDungPhongChu.NHO_DAM);
        lblInThuNganBaoCaoDoanhThu1TongHopPhieuThu.setOpaque(true);
        lblInThuNganBaoCaoDoanhThu1TongHopPhieuThu.setBackground(Color.WHITE);
        lblInThuNganBaoCaoDoanhThu1TongHopPhieuThu.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(180, 185, 192)),
                new EmptyBorder(2, 8, 2, 8)));
        pnlInThuNganBaoCaoDoanhThuTrangTinhThe.add(lblInThuNganBaoCaoDoanhThu1TongHopPhieuThu);
        JPanel pnlInThuNganBaoCaoDoanhThuPhiaDuoiBaoLai = new JPanel(new BorderLayout());
        pnlInThuNganBaoCaoDoanhThuPhiaDuoiBaoLai.setBackground(Color.WHITE);
        pnlInThuNganBaoCaoDoanhThuPhiaDuoiBaoLai.add(vn.clinicmanagement.desktop.core.print.PhieuInUi.createReportSignaturePanel(
                "Người lập biểu", "Kế toán trưởng", "Thủ trưởng đơn vị"), BorderLayout.CENTER);
        pnlInThuNganBaoCaoDoanhThuPhiaDuoiBaoLai.add(pnlInThuNganBaoCaoDoanhThuTrangTinhThe, BorderLayout.SOUTH);
        pnlInThuNganBaoCaoDoanhThuTrangTinh.add(pnlInThuNganBaoCaoDoanhThuPhiaDuoiBaoLai, BorderLayout.SOUTH);

        return pnlInThuNganBaoCaoDoanhThuTrangTinh;
    }

    // Dựng phía dưới trạng thái thanh
    private JPanel buildBottomStatusBar() {
        JPanel pnlInThuNganBaoCaoDoanhThuKhung = new JPanel(new BorderLayout());
        pnlInThuNganBaoCaoDoanhThuKhung.setBackground(new Color(240, 242, 245));
        pnlInThuNganBaoCaoDoanhThuKhung.setBorder(new MatteBorder(1, 0, 0, 0, new Color(190, 194, 200)));
        pnlInThuNganBaoCaoDoanhThuKhung.setPreferredSize(new Dimension(100, 32));

        JPanel pnlInThuNganBaoCaoDoanhThuTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        pnlInThuNganBaoCaoDoanhThuTrai.setOpaque(false);
        JLabel lblInThuNganBaoCaoDoanhThuThongTin2 = new JLabel("☰ ▾");
        lblInThuNganBaoCaoDoanhThuThongTin2.setFont(UngDungPhongChu.THAN);
        pnlInThuNganBaoCaoDoanhThuTrai.add(lblInThuNganBaoCaoDoanhThuThongTin2);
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
            tblInThuNganBaoCaoDoanhThu.setRowHeight(Math.max(18, 24 * z / 100));
            tblInThuNganBaoCaoDoanhThuXemTruoc.setRowHeight(Math.max(18, 24 * z / 100));
        });
        pnlInThuNganBaoCaoDoanhThuPhai.add(lblInThuNganBaoCaoDoanhThu100);
        pnlInThuNganBaoCaoDoanhThuPhai.add(sldInThuNganBaoCaoDoanhThuTruot);
        pnlInThuNganBaoCaoDoanhThuKhung.add(pnlInThuNganBaoCaoDoanhThuPhai, BorderLayout.EAST);
        return pnlInThuNganBaoCaoDoanhThuKhung;
    }

    // In bảng
    private void printBaoCaoDoanhThuTheoPhieuThu() {
        try {
            tblInThuNganBaoCaoDoanhThu.print(JTable.PrintMode.FIT_WIDTH);
        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(this, "Không thể in: " + ex.getMessage(), "In Báo Cáo", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Xử lý nz
    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }

    // Định dạng gạch nối
    private static String fmtDash(BigDecimal v) {
        if (v == null || v.compareTo(BigDecimal.ZERO) == 0) return "-";
        return TIEN_DINH_DANG.format(v);
    }

    // Tạo mục tiêu đề
    private static JLabel sectionTitle(String text) {
        JLabel lblInThuNganBaoCaoDoanhThuThongTin = new JLabel(text);
        lblInThuNganBaoCaoDoanhThuThongTin.setFont(UngDungPhongChu.NHO_DAM);
        lblInThuNganBaoCaoDoanhThuThongTin.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lblInThuNganBaoCaoDoanhThuThongTin;
    }

    // Xử lý hộp chọn
    private static JComboBox<String> combo(String[] items) {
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
