package vn.clinicmanagement.desktop.modules.print.hr;

import vn.clinicmanagement.desktop.modules.hr.*;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.print.PhieuInUi;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLuongRepository.PayrollRow;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.util.List;

/**
 * Hộp thoại xem trước và in Phiếu Lương Nhân Viên theo chuẩn phiếu in của hệ thống (tờ giấy trắng trên nền xám + thanh công cụ in).
 */
public final class PhieuLuongInHopThoai extends JDialog {
    public static final String TEN_PHIEU_LUONG = "Phiếu Lương Cá Nhân";
    public static final String TEN_BANG_LUONG = "Bảng Lương Toàn Kỳ";
    private static final DecimalFormat TIEN_DINH_DANG = new DecimalFormat("#,##0");
    private static final Font TIEU_DE_CO_CHAN = UngDungPhongChu.printFont(Font.BOLD, 18);
    private static final Font CO_CHAN_PHU = UngDungPhongChu.printFont(Font.BOLD, 12);
    private static final Font CO_CHAN_THAN = UngDungPhongChu.printFont(Font.PLAIN, 12);
    private static final Font CO_CHAN_DAM = UngDungPhongChu.printFont(Font.BOLD, 12);

    private final JPanel pnlInNhanSuPhieuLuongInGiay;
    private final String tenTacVuIn;
    private String tenTepPdf = "PhieuLuong.pdf";
    private Runnable xuatExcel;

    private PhieuLuongInHopThoai(Window owner, PayrollRow row, String periodName, int attDays, BigDecimal attHours) {
        this(owner,
                "In — " + TEN_PHIEU_LUONG + " — " + row.hoTen(),
                "Xem trước phiếu in — Phiếu Lương " + row.hoTen(),
                TEN_PHIEU_LUONG + " (Khổ A4/A5)",
                "In Phiếu Lương",
                940, 740);
        this.tenTepPdf = "PhieuLuong_" + row.maNhanVien() + ".pdf";
        initPaper(buildPaperSheet(row, periodName, attDays, attHours));
    }

    private PhieuLuongInHopThoai(Window owner, String periodName, List<PayrollRow> rows) {
        this(owner,
                "In — " + TEN_BANG_LUONG + " — " + periodName,
                "Xem trước phiếu in — Bảng Tổng Hợp Thanh Toán Lương " + periodName,
                TEN_BANG_LUONG + " (Khổ A4 ngang)",
                "In " + TEN_BANG_LUONG,
                1080, 760);
        this.tenTepPdf = "BangTongHopLuong_" + periodName + ".pdf";
        this.xuatExcel = () -> PhieuInUi.exportRowsAsExcel(this,
                List.of("STT", "Mã NV", "Họ và tên", "Chức vụ", "Lương CB", "Hệ số", "Lương công", "Phụ cấp", "Thù lao", "Khấu trừ", "Thực lĩnh"),
                java.util.stream.IntStream.range(0, rows.size()).mapToObj(i -> { var r = rows.get(i); return new Object[]{i + 1, r.maNhanVien(), r.hoTen(),
                        r.tenChucVu(), r.luongCoBan(), r.heSo(), r.luongTheoCong(), r.phuCap(), r.hoaHongKham(), r.khoanTru(), r.luongThucLanh()}; }).toList(),
                "Bảng tổng hợp thanh toán lương", periodName, tenTepPdf);
        initPaper(buildPeriodSummarySheet(periodName, rows));
    }

    private PhieuLuongInHopThoai(Window owner, String title, String subtitle, JTable tblInNhanSuPhieuLuongInNguonBang) {
        this(owner,
                "In — " + title,
                "Xem trước phiếu in — " + title,
                title + " (Khổ A4 ngang)",
                "In Bảng",
                1120, 760);
        this.tenTepPdf = title + ".pdf";
        this.xuatExcel = () -> PhieuInUi.exportTableAsExcel(this, tblInNhanSuPhieuLuongInNguonBang, title, subtitle, title);
        initPaper(buildGenericTableSheet(title, subtitle, tblInNhanSuPhieuLuongInNguonBang));
    }

    private PhieuLuongInHopThoai(Window owner, String title, String previousTitle, String hintText, String printBtnText, int w, int h) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        this.tenTacVuIn = "PhieuLuong_" + previousTitle;
        this.pnlInNhanSuPhieuLuongInGiay = new JPanel(new BorderLayout());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(920, 620));
        setBounds(vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan.usableBounds(owner));
    }

    private void issuePdfPhieuLuongNhanVien() {
        PhieuInUi.exportPagesAsPdf(this, List.of(pnlInNhanSuPhieuLuongInGiay),
                tenTepPdf.replaceAll("[\\\\/:*?\"<>|]", "_"), true, false);
    }

    // Khởi tạo paper dùng chung KhungXemTruocInChuan
    private void initPaper(JPanel pnlInNhanSuPhieuLuongInSheet) {
        pnlInNhanSuPhieuLuongInGiay.removeAll();
        pnlInNhanSuPhieuLuongInGiay.setOpaque(true);
        pnlInNhanSuPhieuLuongInGiay.setBackground(Color.WHITE);
        pnlInNhanSuPhieuLuongInGiay.add(pnlInNhanSuPhieuLuongInSheet, BorderLayout.CENTER);
        String pdfName = tenTepPdf.replaceAll("[\\\\/:*?\"<>|]", "_");
        vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan khung =
                new vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan(
                        vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan.componentsPrintable(
                                List.of(pnlInNhanSuPhieuLuongInSheet)),
                        1,
                        tenTacVuIn,
                        pdfName);
        khung.setExcelExport(xuatExcel);
        setContentPane(khung);
    }

    // Dựng paper sheet
    private JPanel buildPaperSheet(PayrollRow r, String periodName, int attDays, BigDecimal attHours) {
        JPanel pnlInNhanSuPhieuLuongInTrangTinh = new JPanel(new BorderLayout(0, 12)) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        pnlInNhanSuPhieuLuongInTrangTinh.setOpaque(false);
        pnlInNhanSuPhieuLuongInTrangTinh.setPreferredSize(new Dimension(790, 620));
        pnlInNhanSuPhieuLuongInTrangTinh.setBorder(new EmptyBorder(26, 34, 28, 38));

        // 1. Header: Facility + National Motto + Title
        JPanel pnlInNhanSuPhieuLuongInTren = new JPanel(new BorderLayout(0, 10));
        pnlInNhanSuPhieuLuongInTren.setOpaque(false);

        JPanel pnlInNhanSuPhieuLuongInDongDenChuc3 = new JPanel(new GridLayout(1, 2, 16, 0));
        pnlInNhanSuPhieuLuongInDongDenChuc3.setOpaque(false);

        JPanel pnlInNhanSuPhieuLuongInDenChucTrai3 = new JPanel();
        pnlInNhanSuPhieuLuongInDenChucTrai3.setLayout(new BoxLayout(pnlInNhanSuPhieuLuongInDenChucTrai3, BoxLayout.Y_AXIS));
        pnlInNhanSuPhieuLuongInDenChucTrai3.setOpaque(false);
        var coSo = vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current();
        JLabel lblInNhanSuPhieuLuongInLKhoa2 = new JLabel(coSo.upperGoverningBody());
        lblInNhanSuPhieuLuongInLKhoa2.setFont(CO_CHAN_THAN);
        JLabel lblInNhanSuPhieuLuongInLHosp2 = new JLabel(coSo.upperFacilityName());
        lblInNhanSuPhieuLuongInLHosp2.setFont(CO_CHAN_PHU);
        JLabel lblInNhanSuPhieuLuongInPhongTaiChinhKeToan2 = new JLabel("Phòng Tài Chính - Kế Toán & Nhân Sự");
        lblInNhanSuPhieuLuongInPhongTaiChinhKeToan2.setFont(CO_CHAN_THAN.deriveFont(Font.ITALIC, 11f));
        pnlInNhanSuPhieuLuongInDenChucTrai3.add(lblInNhanSuPhieuLuongInLKhoa2);
        pnlInNhanSuPhieuLuongInDenChucTrai3.add(lblInNhanSuPhieuLuongInLHosp2);
        pnlInNhanSuPhieuLuongInDenChucTrai3.add(lblInNhanSuPhieuLuongInPhongTaiChinhKeToan2);

        JPanel pnlInNhanSuPhieuLuongInDenChucPhai2 = new JPanel();
        pnlInNhanSuPhieuLuongInDenChucPhai2.setLayout(new BoxLayout(pnlInNhanSuPhieuLuongInDenChucPhai2, BoxLayout.Y_AXIS));
        pnlInNhanSuPhieuLuongInDenChucPhai2.setOpaque(false);
        JLabel lblInNhanSuPhieuLuongInNam = new JLabel("CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM");
        lblInNhanSuPhieuLuongInNam.setFont(CO_CHAN_PHU);
        lblInNhanSuPhieuLuongInNam.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel lblInNhanSuPhieuLuongInDocLapTuDoHanh2 = new JLabel("Độc lập - Tự do - Hạnh phúc");
        lblInNhanSuPhieuLuongInDocLapTuDoHanh2.setFont(CO_CHAN_THAN.deriveFont(Font.BOLD | Font.ITALIC, 12f));
        lblInNhanSuPhieuLuongInDocLapTuDoHanh2.setAlignmentX(Component.RIGHT_ALIGNMENT);
        pnlInNhanSuPhieuLuongInDenChucPhai2.add(lblInNhanSuPhieuLuongInNam);
        pnlInNhanSuPhieuLuongInDenChucPhai2.add(lblInNhanSuPhieuLuongInDocLapTuDoHanh2);

        pnlInNhanSuPhieuLuongInDongDenChuc3.add(pnlInNhanSuPhieuLuongInDenChucTrai3);
        pnlInNhanSuPhieuLuongInDongDenChuc3.add(pnlInNhanSuPhieuLuongInDenChucPhai2);
        pnlInNhanSuPhieuLuongInTren.add(pnlInNhanSuPhieuLuongInDongDenChuc3, BorderLayout.NORTH);

        JPanel pnlInNhanSuPhieuLuongInTieuDe2 = new JPanel();
        pnlInNhanSuPhieuLuongInTieuDe2.setLayout(new BoxLayout(pnlInNhanSuPhieuLuongInTieuDe2, BoxLayout.Y_AXIS));
        pnlInNhanSuPhieuLuongInTieuDe2.setOpaque(false);
        pnlInNhanSuPhieuLuongInTieuDe2.setBorder(new EmptyBorder(6, 0, 4, 0));
        JLabel lblInNhanSuPhieuLuongIn = new JLabel("PHIẾU THANH TOÁN LƯƠNG NHÂN VIÊN");
        lblInNhanSuPhieuLuongIn.setFont(TIEU_DE_CO_CHAN);
        lblInNhanSuPhieuLuongIn.setForeground(new Color(125, 20, 20));
        lblInNhanSuPhieuLuongIn.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel lblInNhanSuPhieuLuongInKy = new JLabel(periodName);
        lblInNhanSuPhieuLuongInKy.setFont(CO_CHAN_DAM.deriveFont(13f));
        lblInNhanSuPhieuLuongInKy.setAlignmentX(Component.CENTER_ALIGNMENT);
        pnlInNhanSuPhieuLuongInTieuDe2.add(lblInNhanSuPhieuLuongIn);
        pnlInNhanSuPhieuLuongInTieuDe2.add(Box.createVerticalStrut(3));
        pnlInNhanSuPhieuLuongInTieuDe2.add(lblInNhanSuPhieuLuongInKy);
        pnlInNhanSuPhieuLuongInTren.add(pnlInNhanSuPhieuLuongInTieuDe2, BorderLayout.CENTER);

        // Employee Info Grid
        JPanel pnlInNhanSuPhieuLuongInThongTinLuoi = new JPanel(new GridLayout(3, 2, 18, 4));
        pnlInNhanSuPhieuLuongInThongTinLuoi.setOpaque(false);
        pnlInNhanSuPhieuLuongInThongTinLuoi.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(210, 215, 220), 1),
                new EmptyBorder(8, 12, 8, 12)));
        pnlInNhanSuPhieuLuongInThongTinLuoi.add(infoLine("Mã nhân viên: ", r.maNhanVien()));
        pnlInNhanSuPhieuLuongInThongTinLuoi.add(infoLine("Họ và tên: ", r.hoTen()));
        pnlInNhanSuPhieuLuongInThongTinLuoi.add(infoLine("Chức vụ: ", r.tenChucVu().isBlank() ? "Nhân viên" : r.tenChucVu()));
        pnlInNhanSuPhieuLuongInThongTinLuoi.add(infoLine("Chấm công ghi nhận: ", attDays + " ca (" + attHours + " giờ vào/ra)"));
        pnlInNhanSuPhieuLuongInThongTinLuoi.add(infoLine("Hệ số lương: ", String.valueOf(r.heSo())));
        pnlInNhanSuPhieuLuongInThongTinLuoi.add(infoLine("Ngày lập phiếu: ", LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))));
        pnlInNhanSuPhieuLuongInTren.add(pnlInNhanSuPhieuLuongInThongTinLuoi, BorderLayout.SOUTH);
        pnlInNhanSuPhieuLuongInTrangTinh.add(pnlInNhanSuPhieuLuongInTren, BorderLayout.NORTH);

        // 2. Center Table of Earnings & Deductions
        BigDecimal coSoPhan = r.luongTheoCong();
        BigDecimal tongTruocGiam = coSoPhan.add(r.phuCap()).add(r.hoaHongKham());

        String[][] cacDong = {
                {"1", "Lương theo công thực tế", "Mức tháng: " + TIEN_DINH_DANG.format(r.luongCoBan()) + " × " + r.heSo(), TIEN_DINH_DANG.format(coSoPhan)},
                {"2", "Phụ cấp theo công / làm thêm / trực", "Tự động hoặc ghi tay", TIEN_DINH_DANG.format(r.phuCap())},
                {"3", "Thù lao khám bệnh & hoa hồng chuyên môn", "Theo lượt thực hiện", TIEN_DINH_DANG.format(r.hoaHongKham())},
                {"", "TỔNG THU NHẬP (A)", "", TIEN_DINH_DANG.format(tongTruocGiam)},
                {"4", "Bảo hiểm / khấu trừ khác", "Không trừ thiếu công hai lần", "-" + TIEN_DINH_DANG.format(r.khoanTru())},
                {"", "THỰC LĨNH CHUYỂN KHOẢN / TIỀN MẶT (B)", "", TIEN_DINH_DANG.format(r.luongThucLanh()) + " đ"}
        };

        JPanel pnlInNhanSuPhieuLuongInBang = new JPanel(new GridBagLayout());
        pnlInNhanSuPhieuLuongInBang.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = 0;

        String[] cacTieuDe = {"STT", "Nội dung khoản thu nhập / khấu trừ", "Diễn giải", "Số tiền (VNĐ)"};
        double[] cacTrongSo = {0.07, 0.50, 0.23, 0.20};
        for (int c = 0; c < cacTieuDe.length; c++) {
            gbc.gridx = c;
            gbc.weightx = cacTrongSo[c];
            JLabel lblInNhanSuPhieuLuongInThongTin8 = new JLabel(cacTieuDe[c], c == 0 ? SwingConstants.CENTER : c == 3 ? SwingConstants.RIGHT : SwingConstants.LEFT);
            lblInNhanSuPhieuLuongInThongTin8.setFont(CO_CHAN_DAM);
            lblInNhanSuPhieuLuongInThongTin8.setOpaque(true);
            lblInNhanSuPhieuLuongInThongTin8.setBackground(new Color(238, 242, 247));
            lblInNhanSuPhieuLuongInThongTin8.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(new Color(160, 170, 180), 1),
                    new EmptyBorder(6, 8, 6, 8)));
            pnlInNhanSuPhieuLuongInBang.add(lblInNhanSuPhieuLuongInThongTin8, gbc);
        }

        for (int i = 0; i < cacDong.length; i++) {
            gbc.gridy = i + 1;
            boolean toDamDongTong = i == 3 || i == 5;
            boolean cuoiThucLinh = i == 5;
            for (int c = 0; c < 4; c++) {
                gbc.gridx = c;
                gbc.weightx = cacTrongSo[c];
                JLabel lblInNhanSuPhieuLuongInThongTin3 = new JLabel(cacDong[i][c], c == 0 ? SwingConstants.CENTER : c == 3 ? SwingConstants.RIGHT : SwingConstants.LEFT);
                lblInNhanSuPhieuLuongInThongTin3.setFont(toDamDongTong ? CO_CHAN_DAM.deriveFont(cuoiThucLinh ? 13.5f : 12f) : CO_CHAN_THAN);
                if (cuoiThucLinh) {
                    lblInNhanSuPhieuLuongInThongTin3.setForeground(new Color(175, 20, 20));
                }
                lblInNhanSuPhieuLuongInThongTin3.setOpaque(toDamDongTong);
                if (toDamDongTong) {
                    lblInNhanSuPhieuLuongInThongTin3.setBackground(cuoiThucLinh ? new Color(255, 248, 235) : new Color(246, 248, 250));
                }
                lblInNhanSuPhieuLuongInThongTin3.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(new Color(180, 185, 192), 1),
                        new EmptyBorder(6, 8, 6, 8)));
                pnlInNhanSuPhieuLuongInBang.add(lblInNhanSuPhieuLuongInThongTin3, gbc);
            }
        }
        JPanel pnlInNhanSuPhieuLuongInGiuaBaoLai = new JPanel(new BorderLayout());
        pnlInNhanSuPhieuLuongInGiuaBaoLai.setOpaque(false);
        pnlInNhanSuPhieuLuongInGiuaBaoLai.add(pnlInNhanSuPhieuLuongInBang, BorderLayout.NORTH);
        pnlInNhanSuPhieuLuongInTrangTinh.add(pnlInNhanSuPhieuLuongInGiuaBaoLai, BorderLayout.CENTER);

        // 3. Footer Signatures
        LocalDate hienTai = LocalDate.now();
        JPanel pnlInNhanSuPhieuLuongInChanTrang3 = new JPanel(new BorderLayout(0, 8));
        pnlInNhanSuPhieuLuongInChanTrang3.setOpaque(false);
        JLabel lblInNhanSuPhieuLuongInNgay3 = new JLabel("Ngày " + hienTai.getDayOfMonth() + " tháng " + hienTai.getMonthValue() + " năm " + hienTai.getYear(), SwingConstants.RIGHT);
        lblInNhanSuPhieuLuongInNgay3.setFont(CO_CHAN_THAN.deriveFont(Font.ITALIC));
        pnlInNhanSuPhieuLuongInChanTrang3.add(lblInNhanSuPhieuLuongInNgay3, BorderLayout.NORTH);

        JPanel pnlInNhanSuPhieuLuongInDauHieu = new JPanel(new GridLayout(1, 3, 12, 0));
        pnlInNhanSuPhieuLuongInDauHieu.setOpaque(false);
        pnlInNhanSuPhieuLuongInDauHieu.add(signBox("NGƯỜI LẬP BIỂU", "(Ký, ghi rõ họ tên)"));
        pnlInNhanSuPhieuLuongInDauHieu.add(signBox("KẾ TOÁN TRƯỞNG", "(Ký, ghi rõ họ tên)"));
        pnlInNhanSuPhieuLuongInDauHieu.add(signBox("NGƯỜI NHẬN LƯƠNG", "(Ký, ghi rõ họ tên)"));
        pnlInNhanSuPhieuLuongInChanTrang3.add(pnlInNhanSuPhieuLuongInDauHieu, BorderLayout.CENTER);
        pnlInNhanSuPhieuLuongInTrangTinh.add(pnlInNhanSuPhieuLuongInChanTrang3, BorderLayout.SOUTH);

        return pnlInNhanSuPhieuLuongInTrangTinh;
    }

    // Hiển thị thông báo thông tin dòng
    private static JPanel infoLine(String label, String value) {
        JPanel pnlInNhanSuPhieuLuongInKhung2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pnlInNhanSuPhieuLuongInKhung2.setOpaque(false);
        JLabel lblInNhanSuPhieuLuongInThongTin = new JLabel(label);
        lblInNhanSuPhieuLuongInThongTin.setFont(CO_CHAN_THAN);
        JLabel lblInNhanSuPhieuLuongInThongTin6 = new JLabel(value != null ? value : "");
        lblInNhanSuPhieuLuongInThongTin6.setFont(CO_CHAN_DAM);
        pnlInNhanSuPhieuLuongInKhung2.add(lblInNhanSuPhieuLuongInThongTin);
        pnlInNhanSuPhieuLuongInKhung2.add(lblInNhanSuPhieuLuongInThongTin6);
        return pnlInNhanSuPhieuLuongInKhung2;
    }

    // Tạo vùng ký tên hộp
    private static JPanel signBox(String title, String sub) {
        JPanel pnlInNhanSuPhieuLuongInKhung = new JPanel();
        pnlInNhanSuPhieuLuongInKhung.setLayout(new BoxLayout(pnlInNhanSuPhieuLuongInKhung, BoxLayout.Y_AXIS));
        pnlInNhanSuPhieuLuongInKhung.setOpaque(false);
        JLabel lblInNhanSuPhieuLuongInThongTin2 = new JLabel(title);
        lblInNhanSuPhieuLuongInThongTin2.setFont(CO_CHAN_DAM);
        lblInNhanSuPhieuLuongInThongTin2.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel lblInNhanSuPhieuLuongInThongTin11 = new JLabel(sub);
        lblInNhanSuPhieuLuongInThongTin11.setFont(CO_CHAN_THAN.deriveFont(Font.ITALIC, 11f));
        lblInNhanSuPhieuLuongInThongTin11.setAlignmentX(Component.CENTER_ALIGNMENT);
        pnlInNhanSuPhieuLuongInKhung.add(lblInNhanSuPhieuLuongInThongTin2);
        pnlInNhanSuPhieuLuongInKhung.add(lblInNhanSuPhieuLuongInThongTin11);
        pnlInNhanSuPhieuLuongInKhung.add(Box.createVerticalStrut(48));
        return pnlInNhanSuPhieuLuongInKhung;
    }

    // In paper
    private void printPhieuLuongNhanVien() {
        PhieuInUi.printComponent(this, pnlInNhanSuPhieuLuongInGiay, tenTacVuIn);
    }

    // Hiển thị hộp thoại
    public static void openHopThoaiInPhieuLuongNhanVien(Window owner, PayrollRow row, String periodName, int attDays, BigDecimal attHours) {
        new PhieuLuongInHopThoai(owner, row, periodName, attDays, attHours).setVisible(true);
    }

    // Hiển thị kỳ tóm tắt hộp thoại
    public static void openHopThoaiInBangLuongCaKy(Window owner, String periodName, List<PayrollRow> rows) {
        new PhieuLuongInHopThoai(owner, periodName, rows).setVisible(true);
    }

    // Hiển thị bảng in hộp thoại
    public static void openHopThoaiInBangLuongTheoBang(Window owner, String title, String subtitle, JTable tblInNhanSuPhieuLuongInNguonBang2) {
        new PhieuLuongInHopThoai(owner, title, subtitle, tblInNhanSuPhieuLuongInNguonBang2).setVisible(true);
    }

    // Dựng generic bảng sheet
    private JPanel buildGenericTableSheet(String title, String subtitle, JTable tblInNhanSuPhieuLuongInNguonBang4) {
        int soLuongCacDong = tblInNhanSuPhieuLuongInNguonBang4.getRowCount();
        int soLuongCacCot = tblInNhanSuPhieuLuongInNguonBang4.getColumnCount();
        int chieuCaoTrangTinh = Math.max(620, 290 + soLuongCacDong * 24);
        int chieuRongTrangTinh = Math.max(980, soLuongCacCot > 15 ? 1140 : 980);
        JPanel pnlInNhanSuPhieuLuongInTrangTinh2 = new JPanel(new BorderLayout(0, 12)) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        pnlInNhanSuPhieuLuongInTrangTinh2.setOpaque(false);
        pnlInNhanSuPhieuLuongInTrangTinh2.setPreferredSize(new Dimension(chieuRongTrangTinh, chieuCaoTrangTinh));
        pnlInNhanSuPhieuLuongInTrangTinh2.setBorder(new EmptyBorder(22, 24, 24, 28));

        JPanel pnlInNhanSuPhieuLuongInTren2 = new JPanel(new BorderLayout(0, 8));
        pnlInNhanSuPhieuLuongInTren2.setOpaque(false);
        JPanel pnlInNhanSuPhieuLuongInDongDenChuc2 = new JPanel(new GridLayout(1, 2, 16, 0));
        pnlInNhanSuPhieuLuongInDongDenChuc2.setOpaque(false);
        JPanel pnlInNhanSuPhieuLuongInDenChucTrai = new JPanel();
        pnlInNhanSuPhieuLuongInDenChucTrai.setLayout(new BoxLayout(pnlInNhanSuPhieuLuongInDenChucTrai, BoxLayout.Y_AXIS));
        pnlInNhanSuPhieuLuongInDenChucTrai.setOpaque(false);
        var coSo = vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current();
        JLabel lblInNhanSuPhieuLuongInLKhoa3 = new JLabel(coSo.upperGoverningBody());
        lblInNhanSuPhieuLuongInLKhoa3.setFont(CO_CHAN_THAN);
        JLabel lblInNhanSuPhieuLuongInLHosp3 = new JLabel(coSo.upperFacilityName());
        lblInNhanSuPhieuLuongInLHosp3.setFont(CO_CHAN_PHU);
        pnlInNhanSuPhieuLuongInDenChucTrai.add(lblInNhanSuPhieuLuongInLKhoa3);
        pnlInNhanSuPhieuLuongInDenChucTrai.add(lblInNhanSuPhieuLuongInLHosp3);
        JPanel pnlInNhanSuPhieuLuongInDenChucPhai = new JPanel();
        pnlInNhanSuPhieuLuongInDenChucPhai.setLayout(new BoxLayout(pnlInNhanSuPhieuLuongInDenChucPhai, BoxLayout.Y_AXIS));
        pnlInNhanSuPhieuLuongInDenChucPhai.setOpaque(false);
        JLabel lblInNhanSuPhieuLuongInNam2 = new JLabel("CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM");
        lblInNhanSuPhieuLuongInNam2.setFont(CO_CHAN_PHU);
        lblInNhanSuPhieuLuongInNam2.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel lblInNhanSuPhieuLuongInDocLapTuDoHanh = new JLabel("Độc lập - Tự do - Hạnh phúc");
        lblInNhanSuPhieuLuongInDocLapTuDoHanh.setFont(CO_CHAN_THAN.deriveFont(Font.BOLD | Font.ITALIC, 12f));
        lblInNhanSuPhieuLuongInDocLapTuDoHanh.setAlignmentX(Component.RIGHT_ALIGNMENT);
        pnlInNhanSuPhieuLuongInDenChucPhai.add(lblInNhanSuPhieuLuongInNam2);
        pnlInNhanSuPhieuLuongInDenChucPhai.add(lblInNhanSuPhieuLuongInDocLapTuDoHanh);
        pnlInNhanSuPhieuLuongInDongDenChuc2.add(pnlInNhanSuPhieuLuongInDenChucTrai);
        pnlInNhanSuPhieuLuongInDongDenChuc2.add(pnlInNhanSuPhieuLuongInDenChucPhai);
        pnlInNhanSuPhieuLuongInTren2.add(pnlInNhanSuPhieuLuongInDongDenChuc2, BorderLayout.NORTH);

        JPanel pnlInNhanSuPhieuLuongInTieuDe = new JPanel();
        pnlInNhanSuPhieuLuongInTieuDe.setLayout(new BoxLayout(pnlInNhanSuPhieuLuongInTieuDe, BoxLayout.Y_AXIS));
        pnlInNhanSuPhieuLuongInTieuDe.setOpaque(false);
        JLabel lblInNhanSuPhieuLuongInTieuDe = new JLabel(title.toUpperCase());
        lblInNhanSuPhieuLuongInTieuDe.setFont(TIEU_DE_CO_CHAN);
        lblInNhanSuPhieuLuongInTieuDe.setForeground(new Color(125, 20, 20));
        lblInNhanSuPhieuLuongInTieuDe.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel lblInNhanSuPhieuLuongInTieuDePhu = new JLabel(subtitle);
        lblInNhanSuPhieuLuongInTieuDePhu.setFont(CO_CHAN_DAM.deriveFont(12.5f));
        lblInNhanSuPhieuLuongInTieuDePhu.setAlignmentX(Component.CENTER_ALIGNMENT);
        pnlInNhanSuPhieuLuongInTieuDe.add(lblInNhanSuPhieuLuongInTieuDe);
        pnlInNhanSuPhieuLuongInTieuDe.add(Box.createVerticalStrut(3));
        pnlInNhanSuPhieuLuongInTieuDe.add(lblInNhanSuPhieuLuongInTieuDePhu);
        pnlInNhanSuPhieuLuongInTren2.add(pnlInNhanSuPhieuLuongInTieuDe, BorderLayout.CENTER);
        pnlInNhanSuPhieuLuongInTrangTinh2.add(pnlInNhanSuPhieuLuongInTren2, BorderLayout.NORTH);

        JPanel pnlInNhanSuPhieuLuongInLuoi = new JPanel(new GridBagLayout());
        pnlInNhanSuPhieuLuongInLuoi.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = 0;
        Font oKieuChu = soLuongCacCot > 20 ? CO_CHAN_THAN.deriveFont(9.5f) : CO_CHAN_THAN.deriveFont(11f);
        Font dauKieuChu = soLuongCacCot > 20 ? CO_CHAN_DAM.deriveFont(9.5f) : CO_CHAN_DAM.deriveFont(11f);
        for (int c = 0; c < soLuongCacCot; c++) {
            gbc.gridx = c;
            gbc.weightx = c == 2 ? 2.8 : c <= 1 ? 1.0 : 0.6;
            JLabel lblInNhanSuPhieuLuongInThongTin7 = new JLabel(String.valueOf(tblInNhanSuPhieuLuongInNguonBang4.getColumnModel().getColumn(c).getHeaderValue()),
                    c == 2 ? SwingConstants.LEFT : SwingConstants.CENTER);
            lblInNhanSuPhieuLuongInThongTin7.setFont(dauKieuChu);
            lblInNhanSuPhieuLuongInThongTin7.setOpaque(true);
            lblInNhanSuPhieuLuongInThongTin7.setBackground(new Color(238, 242, 247));
            lblInNhanSuPhieuLuongInThongTin7.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(new Color(160, 170, 180), 1),
                    new EmptyBorder(3, 2, 3, 2)));
            pnlInNhanSuPhieuLuongInLuoi.add(lblInNhanSuPhieuLuongInThongTin7, gbc);
        }
        for (int r = 0; r < soLuongCacDong; r++) {
            gbc.gridy = r + 1;
            for (int c = 0; c < soLuongCacCot; c++) {
                gbc.gridx = c;
                gbc.weightx = c == 2 ? 2.8 : c <= 1 ? 1.0 : 0.6;
                Object val = tblInNhanSuPhieuLuongInNguonBang4.getValueAt(r, c);
                JLabel lblInNhanSuPhieuLuongInThongTin4 = new JLabel(val != null ? val.toString() : "",
                        c == 2 ? SwingConstants.LEFT : SwingConstants.CENTER);
                lblInNhanSuPhieuLuongInThongTin4.setFont(oKieuChu);
                lblInNhanSuPhieuLuongInThongTin4.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(new Color(190, 195, 202), 1),
                        new EmptyBorder(3, 2, 3, 2)));
                pnlInNhanSuPhieuLuongInLuoi.add(lblInNhanSuPhieuLuongInThongTin4, gbc);
            }
        }
        JPanel pnlInNhanSuPhieuLuongInGiuaBaoLai3 = new JPanel(new BorderLayout());
        pnlInNhanSuPhieuLuongInGiuaBaoLai3.setOpaque(false);
        pnlInNhanSuPhieuLuongInGiuaBaoLai3.add(pnlInNhanSuPhieuLuongInLuoi, BorderLayout.NORTH);
        pnlInNhanSuPhieuLuongInTrangTinh2.add(pnlInNhanSuPhieuLuongInGiuaBaoLai3, BorderLayout.CENTER);

        LocalDate hienTai = LocalDate.now();
        JPanel pnlInNhanSuPhieuLuongInChanTrang = new JPanel(new BorderLayout(0, 8));
        pnlInNhanSuPhieuLuongInChanTrang.setOpaque(false);
        JLabel lblInNhanSuPhieuLuongInNgay2 = new JLabel("Ngày " + hienTai.getDayOfMonth() + " tháng " + hienTai.getMonthValue() + " năm " + hienTai.getYear(), SwingConstants.RIGHT);
        lblInNhanSuPhieuLuongInNgay2.setFont(CO_CHAN_THAN.deriveFont(Font.ITALIC));
        pnlInNhanSuPhieuLuongInChanTrang.add(lblInNhanSuPhieuLuongInNgay2, BorderLayout.NORTH);
        JPanel pnlInNhanSuPhieuLuongInDauHieu2 = new JPanel(new GridLayout(1, 3, 12, 0));
        pnlInNhanSuPhieuLuongInDauHieu2.setOpaque(false);
        pnlInNhanSuPhieuLuongInDauHieu2.add(signBox("NGƯỜI LẬP BIỂU", "(Ký, ghi rõ họ tên)"));
        pnlInNhanSuPhieuLuongInDauHieu2.add(signBox("TRƯỞNG PHÒNG HÀNH CHÍNH", "(Ký, ghi rõ họ tên)"));
        pnlInNhanSuPhieuLuongInDauHieu2.add(signBox("BAN GIÁM ĐỐC", "(Ký, đóng dấu)"));
        pnlInNhanSuPhieuLuongInChanTrang.add(pnlInNhanSuPhieuLuongInDauHieu2, BorderLayout.CENTER);
        pnlInNhanSuPhieuLuongInTrangTinh2.add(pnlInNhanSuPhieuLuongInChanTrang, BorderLayout.SOUTH);

        return pnlInNhanSuPhieuLuongInTrangTinh2;
    }

    // Dựng kỳ tóm tắt sheet
    private JPanel buildPeriodSummarySheet(String periodName, List<PayrollRow> rows) {
        int chieuCaoDong = Math.max(620, 320 + rows.size() * 28);
        JPanel pnlInNhanSuPhieuLuongInTrangTinh3 = new JPanel(new BorderLayout(0, 12)) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        pnlInNhanSuPhieuLuongInTrangTinh3.setOpaque(false);
        pnlInNhanSuPhieuLuongInTrangTinh3.setPreferredSize(new Dimension(960, chieuCaoDong));
        pnlInNhanSuPhieuLuongInTrangTinh3.setBorder(new EmptyBorder(24, 28, 26, 32));

        JPanel pnlInNhanSuPhieuLuongInTren3 = new JPanel(new BorderLayout(0, 8));
        pnlInNhanSuPhieuLuongInTren3.setOpaque(false);

        JPanel pnlInNhanSuPhieuLuongInDongDenChuc = new JPanel(new GridLayout(1, 2, 16, 0));
        pnlInNhanSuPhieuLuongInDongDenChuc.setOpaque(false);
        JPanel pnlInNhanSuPhieuLuongInDenChucTrai2 = new JPanel();
        pnlInNhanSuPhieuLuongInDenChucTrai2.setLayout(new BoxLayout(pnlInNhanSuPhieuLuongInDenChucTrai2, BoxLayout.Y_AXIS));
        pnlInNhanSuPhieuLuongInDenChucTrai2.setOpaque(false);
        var coSo = vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current();
        JLabel lblInNhanSuPhieuLuongInLKhoa = new JLabel(coSo.upperGoverningBody());
        lblInNhanSuPhieuLuongInLKhoa.setFont(CO_CHAN_THAN);
        JLabel lblInNhanSuPhieuLuongInLHosp = new JLabel(coSo.upperFacilityName());
        lblInNhanSuPhieuLuongInLHosp.setFont(CO_CHAN_PHU);
        JLabel lblInNhanSuPhieuLuongInPhongTaiChinhKeToan = new JLabel("Phòng Tài Chính - Kế Toán & Nhân Sự");
        lblInNhanSuPhieuLuongInPhongTaiChinhKeToan.setFont(CO_CHAN_THAN.deriveFont(Font.ITALIC, 11f));
        pnlInNhanSuPhieuLuongInDenChucTrai2.add(lblInNhanSuPhieuLuongInLKhoa);
        pnlInNhanSuPhieuLuongInDenChucTrai2.add(lblInNhanSuPhieuLuongInLHosp);
        pnlInNhanSuPhieuLuongInDenChucTrai2.add(lblInNhanSuPhieuLuongInPhongTaiChinhKeToan);

        JPanel pnlInNhanSuPhieuLuongInDenChucPhai3 = new JPanel();
        pnlInNhanSuPhieuLuongInDenChucPhai3.setLayout(new BoxLayout(pnlInNhanSuPhieuLuongInDenChucPhai3, BoxLayout.Y_AXIS));
        pnlInNhanSuPhieuLuongInDenChucPhai3.setOpaque(false);
        JLabel lblInNhanSuPhieuLuongInNam3 = new JLabel("CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM");
        lblInNhanSuPhieuLuongInNam3.setFont(CO_CHAN_PHU);
        lblInNhanSuPhieuLuongInNam3.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel lblInNhanSuPhieuLuongInDocLapTuDoHanh3 = new JLabel("Độc lập - Tự do - Hạnh phúc");
        lblInNhanSuPhieuLuongInDocLapTuDoHanh3.setFont(CO_CHAN_THAN.deriveFont(Font.BOLD | Font.ITALIC, 12f));
        lblInNhanSuPhieuLuongInDocLapTuDoHanh3.setAlignmentX(Component.RIGHT_ALIGNMENT);
        pnlInNhanSuPhieuLuongInDenChucPhai3.add(lblInNhanSuPhieuLuongInNam3);
        pnlInNhanSuPhieuLuongInDenChucPhai3.add(lblInNhanSuPhieuLuongInDocLapTuDoHanh3);
        pnlInNhanSuPhieuLuongInDongDenChuc.add(pnlInNhanSuPhieuLuongInDenChucTrai2);
        pnlInNhanSuPhieuLuongInDongDenChuc.add(pnlInNhanSuPhieuLuongInDenChucPhai3);
        pnlInNhanSuPhieuLuongInTren3.add(pnlInNhanSuPhieuLuongInDongDenChuc, BorderLayout.NORTH);

        JPanel pnlInNhanSuPhieuLuongInTieuDe3 = new JPanel();
        pnlInNhanSuPhieuLuongInTieuDe3.setLayout(new BoxLayout(pnlInNhanSuPhieuLuongInTieuDe3, BoxLayout.Y_AXIS));
        pnlInNhanSuPhieuLuongInTieuDe3.setOpaque(false);
        JLabel lblInNhanSuPhieuLuongInLuong = new JLabel("BẢNG TỔNG HỢP THANH TOÁN LƯƠNG TOÀN BỘ KỲ LƯƠNG");
        lblInNhanSuPhieuLuongInLuong.setFont(TIEU_DE_CO_CHAN);
        lblInNhanSuPhieuLuongInLuong.setForeground(new Color(125, 20, 20));
        lblInNhanSuPhieuLuongInLuong.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel lblInNhanSuPhieuLuongInTongSoNhanSu = new JLabel(periodName + "  •  Tổng số nhân sự: " + rows.size());
        lblInNhanSuPhieuLuongInTongSoNhanSu.setFont(CO_CHAN_DAM.deriveFont(13f));
        lblInNhanSuPhieuLuongInTongSoNhanSu.setAlignmentX(Component.CENTER_ALIGNMENT);
        pnlInNhanSuPhieuLuongInTieuDe3.add(lblInNhanSuPhieuLuongInLuong);
        pnlInNhanSuPhieuLuongInTieuDe3.add(Box.createVerticalStrut(3));
        pnlInNhanSuPhieuLuongInTieuDe3.add(lblInNhanSuPhieuLuongInTongSoNhanSu);
        pnlInNhanSuPhieuLuongInTren3.add(pnlInNhanSuPhieuLuongInTieuDe3, BorderLayout.CENTER);
        pnlInNhanSuPhieuLuongInTrangTinh3.add(pnlInNhanSuPhieuLuongInTren3, BorderLayout.NORTH);

        JPanel pnlInNhanSuPhieuLuongInBang2 = new JPanel(new GridBagLayout());
        pnlInNhanSuPhieuLuongInBang2.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = 0;

        String[] cacTieuDe = {"STT", "Mã NV", "Họ và tên", "Chức vụ", "Lương CB", "Hệ số", "Lương công", "Phụ cấp", "Thù lao", "Khấu trừ", "Thực lĩnh"};
        double[] cacTrongSo = {0.035, 0.075, 0.15, 0.12, 0.095, 0.05, 0.105, 0.09, 0.09, 0.085, 0.105};
        for (int c = 0; c < cacTieuDe.length; c++) {
            gbc.gridx = c;
            gbc.weightx = cacTrongSo[c];
            int canLe = c <= 1 || c == 5 ? SwingConstants.CENTER : c >= 4 ? SwingConstants.RIGHT : SwingConstants.LEFT;
            JLabel lblInNhanSuPhieuLuongInThongTin5 = new JLabel(cacTieuDe[c], canLe);
            lblInNhanSuPhieuLuongInThongTin5.setFont(CO_CHAN_DAM.deriveFont(11.5f));
            lblInNhanSuPhieuLuongInThongTin5.setOpaque(true);
            lblInNhanSuPhieuLuongInThongTin5.setBackground(new Color(238, 242, 247));
            lblInNhanSuPhieuLuongInThongTin5.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(new Color(160, 170, 180), 1),
                    new EmptyBorder(5, 5, 5, 5)));
            pnlInNhanSuPhieuLuongInBang2.add(lblInNhanSuPhieuLuongInThongTin5, gbc);
        }

        BigDecimal tongCoSo = BigDecimal.ZERO;
        BigDecimal tongTheoCong = BigDecimal.ZERO;
        BigDecimal tongChoPhep = BigDecimal.ZERO;
        BigDecimal tongThuLaoKham = BigDecimal.ZERO;
        BigDecimal tongKhauTru = BigDecimal.ZERO;
        BigDecimal tongThucLinh2 = BigDecimal.ZERO;

        for (int i = 0; i < rows.size(); i++) {
            PayrollRow r = rows.get(i);
            tongCoSo = tongCoSo.add(r.luongCoBan());
            tongTheoCong = tongTheoCong.add(r.luongTheoCong());
            tongChoPhep = tongChoPhep.add(r.phuCap());
            tongThuLaoKham = tongThuLaoKham.add(r.hoaHongKham());
            tongKhauTru = tongKhauTru.add(r.khoanTru());
            tongThucLinh2 = tongThucLinh2.add(r.luongThucLanh());

            String[] vals = {
                    String.valueOf(i + 1), r.maNhanVien(), r.hoTen(), r.tenChucVu(),
                    TIEN_DINH_DANG.format(r.luongCoBan()), String.valueOf(r.heSo()), TIEN_DINH_DANG.format(r.luongTheoCong()),
                    TIEN_DINH_DANG.format(r.phuCap()), TIEN_DINH_DANG.format(r.hoaHongKham()),
                    TIEN_DINH_DANG.format(r.khoanTru()), TIEN_DINH_DANG.format(r.luongThucLanh())
            };
            gbc.gridy = i + 1;
            for (int c = 0; c < vals.length; c++) {
                gbc.gridx = c;
                gbc.weightx = cacTrongSo[c];
                int canLe = c <= 1 || c == 5 ? SwingConstants.CENTER : c >= 4 ? SwingConstants.RIGHT : SwingConstants.LEFT;
                JLabel lblInNhanSuPhieuLuongInThongTin9 = new JLabel(vals[c], canLe);
                lblInNhanSuPhieuLuongInThongTin9.setFont(c == 10 ? CO_CHAN_DAM.deriveFont(11.5f) : CO_CHAN_THAN.deriveFont(11.5f));
                lblInNhanSuPhieuLuongInThongTin9.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(new Color(185, 190, 198), 1),
                        new EmptyBorder(4, 5, 4, 5)));
                pnlInNhanSuPhieuLuongInBang2.add(lblInNhanSuPhieuLuongInThongTin9, gbc);
            }
        }

        gbc.gridy = rows.size() + 1;
        String[] tongCacGiaTri = {
                "", "", "TỔNG CỘNG TOÀN KỲ", "",
                TIEN_DINH_DANG.format(tongCoSo), "", TIEN_DINH_DANG.format(tongTheoCong),
                TIEN_DINH_DANG.format(tongChoPhep), TIEN_DINH_DANG.format(tongThuLaoKham),
                TIEN_DINH_DANG.format(tongKhauTru), TIEN_DINH_DANG.format(tongThucLinh2) + " đ"
        };
        for (int c = 0; c < tongCacGiaTri.length; c++) {
            gbc.gridx = c;
            gbc.weightx = cacTrongSo[c];
            int canLe = c <= 1 || c == 5 ? SwingConstants.CENTER : c >= 4 ? SwingConstants.RIGHT : SwingConstants.LEFT;
            JLabel lblInNhanSuPhieuLuongInThongTin10 = new JLabel(tongCacGiaTri[c], canLe);
            lblInNhanSuPhieuLuongInThongTin10.setFont(CO_CHAN_DAM.deriveFont(12f));
            lblInNhanSuPhieuLuongInThongTin10.setOpaque(true);
            lblInNhanSuPhieuLuongInThongTin10.setBackground(new Color(255, 248, 235));
            if (c == 10) lblInNhanSuPhieuLuongInThongTin10.setForeground(new Color(175, 20, 20));
            lblInNhanSuPhieuLuongInThongTin10.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(new Color(160, 170, 180), 1),
                    new EmptyBorder(6, 5, 6, 5)));
            pnlInNhanSuPhieuLuongInBang2.add(lblInNhanSuPhieuLuongInThongTin10, gbc);
        }

        JPanel pnlInNhanSuPhieuLuongInGiuaBaoLai2 = new JPanel(new BorderLayout());
        pnlInNhanSuPhieuLuongInGiuaBaoLai2.setOpaque(false);
        pnlInNhanSuPhieuLuongInGiuaBaoLai2.add(pnlInNhanSuPhieuLuongInBang2, BorderLayout.NORTH);
        pnlInNhanSuPhieuLuongInTrangTinh3.add(pnlInNhanSuPhieuLuongInGiuaBaoLai2, BorderLayout.CENTER);

        LocalDate hienTai = LocalDate.now();
        JPanel pnlInNhanSuPhieuLuongInChanTrang2 = new JPanel(new BorderLayout(0, 8));
        pnlInNhanSuPhieuLuongInChanTrang2.setOpaque(false);
        JLabel lblInNhanSuPhieuLuongInNgay = new JLabel("Ngày " + hienTai.getDayOfMonth() + " tháng " + hienTai.getMonthValue() + " năm " + hienTai.getYear(), SwingConstants.RIGHT);
        lblInNhanSuPhieuLuongInNgay.setFont(CO_CHAN_THAN.deriveFont(Font.ITALIC));
        pnlInNhanSuPhieuLuongInChanTrang2.add(lblInNhanSuPhieuLuongInNgay, BorderLayout.NORTH);

        JPanel pnlInNhanSuPhieuLuongInDauHieu3 = new JPanel(new GridLayout(1, 3, 12, 0));
        pnlInNhanSuPhieuLuongInDauHieu3.setOpaque(false);
        pnlInNhanSuPhieuLuongInDauHieu3.add(signBox("NGƯỜI LẬP BIỂU", "(Ký, ghi rõ họ tên)"));
        pnlInNhanSuPhieuLuongInDauHieu3.add(signBox("KẾ TOÁN TRƯỞNG", "(Ký, ghi rõ họ tên)"));
        pnlInNhanSuPhieuLuongInDauHieu3.add(signBox("GIÁM ĐỐC BỆNH VIỆN", "(Ký, đóng dấu)"));
        pnlInNhanSuPhieuLuongInChanTrang2.add(pnlInNhanSuPhieuLuongInDauHieu3, BorderLayout.CENTER);
        pnlInNhanSuPhieuLuongInTrangTinh3.add(pnlInNhanSuPhieuLuongInChanTrang2, BorderLayout.SOUTH);

        return pnlInNhanSuPhieuLuongInTrangTinh3;
    }
}
