package vn.clinicmanagement.desktop.modules.print.thungan.bangke;

import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.infrastructure.persistence.vienphi.thanhtoan.PhieuInVienPhiRepository;

import vn.clinicmanagement.application.reports.print.PhieuInVienPhiDTO;

import vn.clinicmanagement.application.reports.print.PhieuInVienPhiDTO.CostRow;

import vn.clinicmanagement.application.reports.print.PhieuInVienPhiDTO.BillingSlipData;


import vn.clinicmanagement.desktop.modules.print.reception.PhieuDangKyKhamPdf;
import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;
import vn.clinicmanagement.application.billing.dto.HoaDonDTO;
import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Giao diện xem trước và in: "BẢNG KÊ CHI PHÍ KHÁM BỆNH" (Mẫu 01/KCCB chuẩn Bộ Y Tế).
 * Nối trực tiếp dữ liệu thật từ SQL Server (`LuotKham`, `BenhNhan`, `BaoHiem`, `ChanDoan`,
 * `HoaDon`, `ChiTietHoaDon`, `ChiDinhDichVu`, `DonThuoc`).
 */
public class BangKeChiPhiKhamChuaBenhXemTruocKhung extends JPanel {

    private static final DecimalFormat TIEN_DINH_DANG = new DecimalFormat("#,##0");
    private static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter THOI_GIAN_DAY_DU_DINH_DANG = DateTimeFormatter.ofPattern("HH 'giờ' mm 'phút, ngày' dd / MM / yyyy");

    private BillingSlipData gioiHanDuLieu;
    private String tenBenhNhanThanhVien = "";
    private String maBenhNhanThanhVien = "";
    private String namSinhBenhNhanThanhVien = "";
    private String benhNhanTuoi = "";
    private String benhNhanGioiTinh = "";
    private String maPhi = "";
    private String maBhytThanhVien = "";
    private String soNgayTraiThanhVien = "";
    private String diaChiThanhVien = "";
    private String bhytPhanTram = "0%";
    private String tenKhoaThanhVien = "Khoa khám bệnh";
    private String maKhoaThanhVien2 = "K01";
    private String bhytHopLeKhoang = "";
    private String bhytTenCoSo = "";
    private String maBhytCoSoThanhVien = "";
    private String vanBanThoiGianDen = "";
    private String vanBanGioKetThuc = "";
    private String maChanDoanThanhVien = "";
    private String vanBanChanDoanThanhVien2 = "";
    private boolean inTuyen = true;
    private List<CostRow> cacDongChiPhi = List.of();
    private JPanel pnlInThuNganBangKeChiPhiTuoiBenhNhan1ThamChieu;
    private JPanel pnlInThuNganBangKeChiPhiTuoiBenhNhan2ThamChieu;

    public BangKeChiPhiKhamChuaBenhXemTruocKhung() {
        this(null);
    }

    public BangKeChiPhiKhamChuaBenhXemTruocKhung(BillingSlipData data) {
        bindData(data);
    }

    /** Nạp toàn bộ dữ liệu bảng kê chi phí thật từ SQL Server theo `visitId`. */
    public static BillingSlipData loadFromDatabase(int visitId) {
        if (visitId <= 0 || GraphicsEnvironment.isHeadless() || System.getProperty("surefire.test.class.path") != null) {
            return null;
        }
        return UngDungHandlerFactory.getPhieuInVienPhiHandler().getDuLieuInPhieuVienPhi(visitId);
    }

    /** Tạo BillingSlipData trực tiếp từ `HoaDonDTO` tại màn hình Thu Ngân (nếu DB trả thêm chi tiết thì tự bổ sung). */
    public static BillingSlipData fromInvoice(HoaDonDTO invoice, IThongTinVienPhiTheoLuotKhamRepository.ThongTin info) {
        if (invoice == null) return null;
        BillingSlipData dbDuLieu = loadFromDatabase(invoice.idLuotKham());
        if (dbDuLieu != null && !dbDuLieu.cacDongChiPhi().isEmpty()) {
            return dbDuLieu;
        }
        return PhieuInVienPhiDTO.fromInvoice(invoice, info);
    }

    // Gắn kết dữ liệu
    public void bindData(BillingSlipData data) {
        this.gioiHanDuLieu = data;
        if (data != null) {
            this.tenBenhNhanThanhVien = safe(data.tenBenhNhan());
            this.maBenhNhanThanhVien = safe(data.maBenhNhan());
            this.namSinhBenhNhanThanhVien = safe(data.namSinh());
            this.benhNhanTuoi = safe(data.tuoi());
            this.benhNhanGioiTinh = safe(data.gioiTinh());
            this.maPhi = safe(data.maPhi());
            this.maBhytThanhVien = safe(data.maBHYT());
            this.soNgayTraiThanhVien = safe(data.soNgayConLai());
            this.diaChiThanhVien = safe(data.diaChi());
            this.bhytPhanTram = safe(data.phanTramBHYT()).isEmpty() ? "0%" : data.phanTramBHYT();
            this.tenKhoaThanhVien = safe(data.tenKhoa()).isEmpty() ? "Khoa khám bệnh" : data.tenKhoa();
            this.maKhoaThanhVien2 = safe(data.maKhoa()).isEmpty() ? "K01" : data.maKhoa();
            this.bhytHopLeKhoang = safe(data.phamViHieuLucBHYT());
            this.bhytTenCoSo = safe(data.tenCoSoBHYT());
            this.maBhytCoSoThanhVien = safe(data.maCoSoBHYT());
            this.vanBanThoiGianDen = safe(data.thoiGianDenDangChu());
            this.vanBanGioKetThuc = safe(data.thoiGianKetThucDangChu());
            this.maChanDoanThanhVien = safe(data.maChanDoan());
            this.vanBanChanDoanThanhVien2 = safe(data.chanDoanDangChu());
            this.inTuyen = data.dangTrenTuyen();
            this.cacDongChiPhi = data.cacDongChiPhi() != null ? data.cacDongChiPhi() : List.of();
        }
        rebuildUi();
    }

    // Lấy bound dữ liệu
    public BillingSlipData getBoundData() {
        return gioiHanDuLieu;
    }

    // Dựng lại giao diện
    private void rebuildUi() {
        removeAll();
        setLayout(new BorderLayout());
        setBackground(new Color(245, 245, 245));
        add(buildTopToolBar(), BorderLayout.NORTH);

        JScrollPane scrInThuNganBangKeChiPhiCuon = new JScrollPane(buildMultiPageDocumentView());
        scrInThuNganBangKeChiPhiCuon.getViewport().setBackground(new Color(105, 110, 115));
        scrInThuNganBangKeChiPhiCuon.setBorder(BorderFactory.createEmptyBorder());
        scrInThuNganBangKeChiPhiCuon.getVerticalScrollBar().setUnitIncrement(20);
        scrInThuNganBangKeChiPhiCuon.getHorizontalScrollBar().setUnitIncrement(20);
        add(scrInThuNganBangKeChiPhiCuon, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    // Dựng nổi bật tool thanh
    private JPanel buildTopToolBar() {
        JPanel pnlInThuNganBangKeChiPhiKhung = new JPanel(new BorderLayout(12, 0));
        pnlInThuNganBangKeChiPhiKhung.setBackground(new Color(244, 246, 249));
        pnlInThuNganBangKeChiPhiKhung.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(195, 205, 218)));
        pnlInThuNganBangKeChiPhiKhung.setPreferredSize(new Dimension(1000, 64));

        JPanel pnlInThuNganBangKeChiPhiTrai2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 14));
        pnlInThuNganBangKeChiPhiTrai2.setOpaque(false);

        JButton btnInThuNganBangKeChiPhiInBangKe = createToolbarActionButton(
                "In Bảng Kê", new ToolbarActionIcon(ToolbarActionIcon.Kind.PRINT), "In bảng kê chi phí (01/KCCB)");
        btnInThuNganBangKeChiPhiInBangKe.setName("billingSlip.print");
        btnInThuNganBangKeChiPhiInBangKe.addActionListener(e -> printBangKeChiPhiKhamChuaBenh());

        JButton btnInThuNganBangKeChiPhiXuatPDF = createToolbarActionButton(
                "Xuất PDF", new ToolbarActionIcon(ToolbarActionIcon.Kind.PDF), "Lưu bảng kê chi phí ra tệp PDF");
        btnInThuNganBangKeChiPhiXuatPDF.setName("billingSlip.exportPdf");
        btnInThuNganBangKeChiPhiXuatPDF.addActionListener(e -> issuePdfBangKeChiPhiKhamChuaBenh());


        pnlInThuNganBangKeChiPhiTrai2.add(btnInThuNganBangKeChiPhiInBangKe);
        pnlInThuNganBangKeChiPhiTrai2.add(btnInThuNganBangKeChiPhiXuatPDF);

        JPanel pnlInThuNganBangKeChiPhiPhai2 = new JPanel(new BorderLayout(10, 0));
        pnlInThuNganBangKeChiPhiPhai2.setOpaque(false);
        pnlInThuNganBangKeChiPhiPhai2.setBorder(new EmptyBorder(4, 6, 4, 14));

        JPanel pnlInThuNganBangKeChiPhiVanBan = new JPanel(new GridLayout(3, 1, 0, 1));
        pnlInThuNganBangKeChiPhiVanBan.setOpaque(false);
        String dongChiTiet1 = (tenBenhNhanThanhVien.isBlank() ? "---" : tenBenhNhanThanhVien) + " | "
                + (maBenhNhanThanhVien.isBlank() ? "---" : maBenhNhanThanhVien) + " | "
                + (namSinhBenhNhanThanhVien.isBlank() ? "---" : namSinhBenhNhanThanhVien)
                + (benhNhanTuoi.isBlank() ? "" : " (" + benhNhanTuoi + " tuổi)") + " | "
                + (benhNhanGioiTinh.isBlank() ? "---" : benhNhanGioiTinh);
        JLabel lblInThuNganBangKeChiPhiL1 = new JLabel(dongChiTiet1, SwingConstants.RIGHT);
        lblInThuNganBangKeChiPhiL1.setFont(UngDungPhongChu.THAN_DAM);
        lblInThuNganBangKeChiPhiL1.setForeground(new Color(145, 22, 22));

        String dongChiTiet2 = "Mã VP: " + (maPhi.isBlank() ? "---" : maPhi) + " | "
                + (maBhytThanhVien.isBlank() ? "Viện phí" : maBhytThanhVien)
                + (soNgayTraiThanhVien.isBlank() ? "" : " | " + soNgayTraiThanhVien);
        JLabel lblInThuNganBangKeChiPhiL2 = new JLabel(dongChiTiet2, SwingConstants.RIGHT);
        lblInThuNganBangKeChiPhiL2.setFont(UngDungPhongChu.NHO);
        lblInThuNganBangKeChiPhiL2.setForeground(new Color(125, 20, 20));

        JLabel lblInThuNganBangKeChiPhiL3 = new JLabel(diaChiThanhVien.isBlank() ? "---" : diaChiThanhVien, SwingConstants.RIGHT);
        lblInThuNganBangKeChiPhiL3.setFont(UngDungPhongChu.NHO);
        lblInThuNganBangKeChiPhiL3.setForeground(new Color(125, 20, 20));

        pnlInThuNganBangKeChiPhiVanBan.add(lblInThuNganBangKeChiPhiL1);
        pnlInThuNganBangKeChiPhiVanBan.add(lblInThuNganBangKeChiPhiL2);
        pnlInThuNganBangKeChiPhiVanBan.add(lblInThuNganBangKeChiPhiL3);

        boolean coBhyt = !maBhytThanhVien.isBlank() && !"0%".equals(bhytPhanTram);
        String huyHieuHtml = coBhyt
                ? "<html><center><font color='#800000'><b>BHYT</b></font><br><font color='#0044CC'><b>" + bhytPhanTram + "</b></font></center></html>"
                : "<html><center><font color='#800000'><b>Viện phí</b></font></center></html>";
        JLabel lblInThuNganBangKeChiPhiBHYT = new JLabel(huyHieuHtml, SwingConstants.CENTER);
        lblInThuNganBangKeChiPhiBHYT.setFont(UngDungPhongChu.THAN_DAM);
        lblInThuNganBangKeChiPhiBHYT.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(210, 218, 228)),
                new EmptyBorder(0, 12, 0, 4)));
        pnlInThuNganBangKeChiPhiPhai2.add(pnlInThuNganBangKeChiPhiVanBan, BorderLayout.CENTER);
        pnlInThuNganBangKeChiPhiPhai2.add(lblInThuNganBangKeChiPhiBHYT, BorderLayout.EAST);

        pnlInThuNganBangKeChiPhiKhung.add(pnlInThuNganBangKeChiPhiTrai2, BorderLayout.WEST);
        pnlInThuNganBangKeChiPhiKhung.add(pnlInThuNganBangKeChiPhiPhai2, BorderLayout.EAST);
        return pnlInThuNganBangKeChiPhiKhung;
    }

    // Tạo nút thao tác trên thanh công cụ in/xuất file
    private JButton createToolbarActionButton(String text, Icon icon, String tooltip) {
        JButton btnInThuNganBangKeChiPhiThaoTac = new JButton(text, icon);
        btnInThuNganBangKeChiPhiThaoTac.setFont(UngDungPhongChu.THAN_DAM);
        btnInThuNganBangKeChiPhiThaoTac.setForeground(new Color(30, 45, 70));
        btnInThuNganBangKeChiPhiThaoTac.setBackground(Color.WHITE);
        btnInThuNganBangKeChiPhiThaoTac.setFocusPainted(false);
        btnInThuNganBangKeChiPhiThaoTac.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnInThuNganBangKeChiPhiThaoTac.setIconTextGap(6);
        btnInThuNganBangKeChiPhiThaoTac.setToolTipText(tooltip);
        btnInThuNganBangKeChiPhiThaoTac.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(175, 188, 204), 1),
                new EmptyBorder(6, 12, 6, 12)));
        return btnInThuNganBangKeChiPhiThaoTac;
    }

    // Lấy danh sách trang hiện có để in hoặc xuất PDF
    private List<JPanel> currentPages() {
        List<JPanel> cacTrang = new ArrayList<>();
        if (pnlInThuNganBangKeChiPhiTuoiBenhNhan1ThamChieu != null) cacTrang.add(pnlInThuNganBangKeChiPhiTuoiBenhNhan1ThamChieu);
        if (pnlInThuNganBangKeChiPhiTuoiBenhNhan2ThamChieu != null) cacTrang.add(pnlInThuNganBangKeChiPhiTuoiBenhNhan2ThamChieu);
        return cacTrang;
    }

    // Tạo Printable dùng chung cho in giấy và xuất PDF
    private Printable buildPrintable(List<JPanel> pages) {
        return (graphics, pageFormat, pageIndex) -> {
            if (pageIndex >= pages.size()) return Printable.NO_SUCH_PAGE;
            JPanel pnlInThuNganBangKeChiPhiDich = pages.get(pageIndex);
            Dimension pref = pnlInThuNganBangKeChiPhiDich.getPreferredSize();
            int dichChieuRong = pnlInThuNganBangKeChiPhiDich.getWidth() > 0 ? pnlInThuNganBangKeChiPhiDich.getWidth() : Math.max(1, pref.width);
            int dichChieuCao = pnlInThuNganBangKeChiPhiDich.getHeight() > 0 ? pnlInThuNganBangKeChiPhiDich.getHeight() : Math.max(1, pref.height);
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            double tyLe = Math.min(pageFormat.getImageableWidth() / dichChieuRong,
                    pageFormat.getImageableHeight() / dichChieuCao);
            g2.scale(tyLe, tyLe);
            pnlInThuNganBangKeChiPhiDich.printAll(g2);
            g2.dispose();
            return Printable.PAGE_EXISTS;
        };
    }

    // In các trang
    private void printBangKeChiPhiKhamChuaBenh() {
        if (GraphicsEnvironment.isHeadless()) return;
        List<JPanel> cacTrang = currentPages();
        if (cacTrang.isEmpty()) return;
        PrinterJob congViec = PrinterJob.getPrinterJob();
        congViec.setJobName("BangKeChiPhi_" + (maBenhNhanThanhVien.isBlank() ? maPhi : maBenhNhanThanhVien));
        congViec.setPrintable(buildPrintable(cacTrang));
        if (congViec.printDialog()) {
            try { congViec.print(); }
            catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this, "Không thể in bảng kê: " + ex.getMessage(), "Lỗi In", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // Xuất bảng kê chi phí ra file PDF
    private void issuePdfBangKeChiPhiKhamChuaBenh() {
        if (GraphicsEnvironment.isHeadless()) return;
        List<JPanel> cacTrang = currentPages();
        if (cacTrang.isEmpty()) return;
        JFileChooser fchInThuNganBangKeChiPhiBoChon = new JFileChooser();
        fchInThuNganBangKeChiPhiBoChon.setDialogTitle("Xuất Bảng Kê Chi Phí (01/KCCB) ra PDF");
        String nhan = (maBenhNhanThanhVien.isBlank() ? maPhi : maBenhNhanThanhVien).replaceAll("[^a-zA-Z0-9_-]", "_");
        if (nhan.isBlank()) nhan = "01KCCB";
        fchInThuNganBangKeChiPhiBoChon.setSelectedFile(new java.io.File("BangKeChiPhi_" + nhan + ".pdf"));
        if (fchInThuNganBangKeChiPhiBoChon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path daChon = fchInThuNganBangKeChiPhiBoChon.getSelectedFile().toPath();
        Path dich2 = daChon.toString().toLowerCase(Locale.ROOT).endsWith(".pdf") ? daChon : Path.of(daChon + ".pdf");
        if (Files.exists(dich2)
                && JOptionPane.showConfirmDialog(this, "Thay thế tệp PDF đã tồn tại?", "Lưu PDF", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        Paper giay = new Paper();
        giay.setSize(595.28, 841.89);
        giay.setImageableArea(20, 20, 595.28 - 40, 841.89 - 40);
        PageFormat dinhDang = new PageFormat();
        dinhDang.setPaper(giay);
        int[] cacChiSo = new int[cacTrang.size()];
        for (int i = 0; i < cacTrang.size(); i++) cacChiSo[i] = i;
        Printable inDuoc = buildPrintable(cacTrang);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                PhieuDangKyKhamPdf.write(inDuoc, cacTrang.size(), dich2, cacChiSo, dinhDang);
                return null;
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    get();
                    JOptionPane.showMessageDialog(BangKeChiPhiKhamChuaBenhXemTruocKhung.this,
                            "Đã lưu PDF: " + dich2, "Xuất PDF", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(BangKeChiPhiKhamChuaBenhXemTruocKhung.this,
                            "Không thể lưu PDF: " + ex.getMessage(), "Lỗi Xuất PDF", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Dựng nhiều trang document khung hiển thị
    private JPanel buildMultiPageDocumentView() {
        JPanel pnlInThuNganBangKeChiPhiBao = new JPanel();
        pnlInThuNganBangKeChiPhiBao.setLayout(new BoxLayout(pnlInThuNganBangKeChiPhiBao, BoxLayout.Y_AXIS));
        pnlInThuNganBangKeChiPhiBao.setOpaque(false);
        pnlInThuNganBangKeChiPhiBao.setBorder(new EmptyBorder(16, 20, 28, 20));

        List<CostRow> cacDongTatCa = cacDongChiPhi;
        int tachTai = Math.min(cacDongTatCa.size(), 12);
        List<CostRow> cacDongTuoiBenhNhan1 = cacDongTatCa.subList(0, tachTai);
        List<CostRow> cacDongTuoiBenhNhan2 = tachTai < cacDongTatCa.size() ? cacDongTatCa.subList(tachTai, cacDongTatCa.size()) : List.of();

        JPanel pnlInThuNganBangKeChiPhiNoiDungTrangMot = buildPage1Content(cacDongTuoiBenhNhan1);
        pnlInThuNganBangKeChiPhiTuoiBenhNhan1ThamChieu = createPaperContainer(pnlInThuNganBangKeChiPhiNoiDungTrangMot);
        pnlInThuNganBangKeChiPhiBao.add(wrapInCenter(pnlInThuNganBangKeChiPhiTuoiBenhNhan1ThamChieu));

        if (!cacDongTuoiBenhNhan2.isEmpty()) {
            JPanel pnlInThuNganBangKeChiPhiNoiDungTrangHai = buildPage2Content(cacDongTuoiBenhNhan2);
            pnlInThuNganBangKeChiPhiTuoiBenhNhan2ThamChieu = createPaperContainer(pnlInThuNganBangKeChiPhiNoiDungTrangHai);
            pnlInThuNganBangKeChiPhiBao.add(Box.createVerticalStrut(22));
            pnlInThuNganBangKeChiPhiBao.add(wrapInCenter(pnlInThuNganBangKeChiPhiTuoiBenhNhan2ThamChieu));
        } else {
            pnlInThuNganBangKeChiPhiTuoiBenhNhan2ThamChieu = null;
        }
        return pnlInThuNganBangKeChiPhiBao;
    }

    // Bọc giao diện trong ở giữa
    private JPanel wrapInCenter(JComponent cmpInThuNganBangKeChiPhiComp) {
        JPanel pnlInThuNganBangKeChiPhiKhung5 = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        pnlInThuNganBangKeChiPhiKhung5.setOpaque(false);
        pnlInThuNganBangKeChiPhiKhung5.add(cmpInThuNganBangKeChiPhiComp);
        return pnlInThuNganBangKeChiPhiKhung5;
    }

    // Tạo paper khung chứa co giãn theo nội dung thực tế
    private JPanel createPaperContainer(JPanel pnlInThuNganBangKeChiPhiInnerNoiDung) {
        JPanel pnlInThuNganBangKeChiPhiGiay = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(new Color(30, 30, 30, 110));
                g2.fillRect(3, 3, getWidth(), getHeight());
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, getWidth() - 3, getHeight() - 3);
                g2.setColor(new Color(195, 195, 195));
                g2.drawRect(0, 0, getWidth() - 3, getHeight() - 3);
                g2.dispose();
            }
        };
        pnlInThuNganBangKeChiPhiGiay.setOpaque(false);
        pnlInThuNganBangKeChiPhiGiay.setBorder(new EmptyBorder(18, 22, 22, 22));
        pnlInThuNganBangKeChiPhiGiay.add(pnlInThuNganBangKeChiPhiInnerNoiDung, BorderLayout.CENTER);
        Dimension kichThuocUuTienNoiDung = pnlInThuNganBangKeChiPhiInnerNoiDung.getPreferredSize();
        int chieuCaoGiay = Math.max(560, kichThuocUuTienNoiDung.height + 44);
        pnlInThuNganBangKeChiPhiGiay.setPreferredSize(new Dimension(904, chieuCaoGiay));
        return pnlInThuNganBangKeChiPhiGiay;
    }

    // Dựng trang 1 nội dung
    private JPanel buildPage1Content(List<CostRow> rows) {
        JPanel pnlInThuNganBangKeChiPhiNoiDung2 = new JPanel();
        pnlInThuNganBangKeChiPhiNoiDung2.setLayout(new BoxLayout(pnlInThuNganBangKeChiPhiNoiDung2, BoxLayout.Y_AXIS));
        pnlInThuNganBangKeChiPhiNoiDung2.setOpaque(false);

        JPanel pnlInThuNganBangKeChiPhiTieuDe = buildPaperHeader();
        pnlInThuNganBangKeChiPhiTieuDe.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInThuNganBangKeChiPhiNoiDung2.add(pnlInThuNganBangKeChiPhiTieuDe);
        pnlInThuNganBangKeChiPhiNoiDung2.add(Box.createVerticalStrut(8));

        JPanel pnlInThuNganBangKeChiPhiDongTieuDe = new JPanel(new BorderLayout());
        pnlInThuNganBangKeChiPhiDongTieuDe.setOpaque(false);
        pnlInThuNganBangKeChiPhiDongTieuDe.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lblInThuNganBangKeChiPhiBenh = new JLabel("BẢNG KÊ CHI PHÍ KHÁM BỆNH", SwingConstants.CENTER);
        lblInThuNganBangKeChiPhiBenh.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.BOLD, 20));
        pnlInThuNganBangKeChiPhiDongTieuDe.add(lblInThuNganBangKeChiPhiBenh, BorderLayout.CENTER);
        pnlInThuNganBangKeChiPhiDongTieuDe.setMaximumSize(new Dimension(860, 32));
        pnlInThuNganBangKeChiPhiNoiDung2.add(pnlInThuNganBangKeChiPhiDongTieuDe);
        pnlInThuNganBangKeChiPhiNoiDung2.add(Box.createVerticalStrut(8));

        JPanel pnlInThuNganBangKeChiPhiQuanTri = buildAdminSection();
        pnlInThuNganBangKeChiPhiQuanTri.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInThuNganBangKeChiPhiNoiDung2.add(pnlInThuNganBangKeChiPhiQuanTri);
        pnlInThuNganBangKeChiPhiNoiDung2.add(Box.createVerticalStrut(8));

        JPanel pnlInThuNganBangKeChiPhiTieuDeChiPhi = buildCostSectionHeader();
        pnlInThuNganBangKeChiPhiTieuDeChiPhi.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInThuNganBangKeChiPhiNoiDung2.add(pnlInThuNganBangKeChiPhiTieuDeChiPhi);
        pnlInThuNganBangKeChiPhiNoiDung2.add(Box.createVerticalStrut(6));

        CostTableCustomView cmpInThuNganBangKeChiPhiBang2 = new CostTableCustomView(rows);
        cmpInThuNganBangKeChiPhiBang2.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInThuNganBangKeChiPhiNoiDung2.add(cmpInThuNganBangKeChiPhiBang2);
        return pnlInThuNganBangKeChiPhiNoiDung2;
    }

    // Dựng trang 2 nội dung
    private JPanel buildPage2Content(List<CostRow> rows) {
        JPanel pnlInThuNganBangKeChiPhiNoiDung = new JPanel();
        pnlInThuNganBangKeChiPhiNoiDung.setLayout(new BoxLayout(pnlInThuNganBangKeChiPhiNoiDung, BoxLayout.Y_AXIS));
        pnlInThuNganBangKeChiPhiNoiDung.setOpaque(false);
        pnlInThuNganBangKeChiPhiNoiDung.setBorder(new EmptyBorder(6, 0, 0, 0));
        CostTableCustomView cmpInThuNganBangKeChiPhiBang = new CostTableCustomView(rows);
        cmpInThuNganBangKeChiPhiBang.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInThuNganBangKeChiPhiNoiDung.add(cmpInThuNganBangKeChiPhiBang);
        return pnlInThuNganBangKeChiPhiNoiDung;
    }

    // Dựng paper phần đầu
    private JPanel buildPaperHeader() {
        JPanel pnlInThuNganBangKeChiPhiKhung2 = new JPanel(new BorderLayout());
        pnlInThuNganBangKeChiPhiKhung2.setOpaque(false);

        JPanel pnlInThuNganBangKeChiPhiTrai = new JPanel();
        pnlInThuNganBangKeChiPhiTrai.setLayout(new BoxLayout(pnlInThuNganBangKeChiPhiTrai, BoxLayout.Y_AXIS));
        pnlInThuNganBangKeChiPhiTrai.setOpaque(false);
        var coSo = vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current();
        pnlInThuNganBangKeChiPhiTrai.add(createDocText("Bộ Y tế/Sở Y tế/ Y tế ngành: " + coSo.upperGoverningBody(), true));
        pnlInThuNganBangKeChiPhiTrai.add(createDocText("Cơ sở khám, chữa bệnh: " + coSo.upperFacilityName(), true));
        pnlInThuNganBangKeChiPhiTrai.add(createDocText("Khoa: " + tenKhoaThanhVien, false));
        pnlInThuNganBangKeChiPhiTrai.add(createDocText("Mã khoa: " + maKhoaThanhVien2, false));

        JPanel pnlInThuNganBangKeChiPhiPhai = new JPanel(new BorderLayout(10, 0));
        pnlInThuNganBangKeChiPhiPhai.setOpaque(false);
        JPanel pnlInThuNganBangKeChiPhiVanBanPhai = new JPanel();
        pnlInThuNganBangKeChiPhiVanBanPhai.setLayout(new BoxLayout(pnlInThuNganBangKeChiPhiVanBanPhai, BoxLayout.Y_AXIS));
        pnlInThuNganBangKeChiPhiVanBanPhai.setOpaque(false);
        pnlInThuNganBangKeChiPhiVanBanPhai.add(createDocText("Mẫu số: 01/KCCB", true));
        pnlInThuNganBangKeChiPhiVanBanPhai.add(createDocText("Mã số người bệnh: " + maBenhNhanThanhVien, false));
        pnlInThuNganBangKeChiPhiVanBanPhai.add(createDocText("Số khám bệnh: " + maPhi, false));
        pnlInThuNganBangKeChiPhiVanBanPhai.add(Box.createVerticalStrut(3));
        pnlInThuNganBangKeChiPhiVanBanPhai.add(new JLabel(new BarcodeVectorIcon(96, 24)));

        JLabel lblInThuNganBangKeChiPhiBox1 = new JLabel("1", SwingConstants.CENTER);
        lblInThuNganBangKeChiPhiBox1.setFont(new Font("Times New Roman", Font.BOLD, 16));
        lblInThuNganBangKeChiPhiBox1.setBorder(BorderFactory.createLineBorder(Color.BLACK, 1));
        lblInThuNganBangKeChiPhiBox1.setPreferredSize(new Dimension(32, 52));
        pnlInThuNganBangKeChiPhiPhai.add(pnlInThuNganBangKeChiPhiVanBanPhai, BorderLayout.CENTER);
        pnlInThuNganBangKeChiPhiPhai.add(lblInThuNganBangKeChiPhiBox1, BorderLayout.EAST);

        pnlInThuNganBangKeChiPhiKhung2.add(pnlInThuNganBangKeChiPhiTrai, BorderLayout.WEST);
        pnlInThuNganBangKeChiPhiKhung2.add(pnlInThuNganBangKeChiPhiPhai, BorderLayout.EAST);
        return pnlInThuNganBangKeChiPhiKhung2;
    }

    // Dựng admin mục
    private JPanel buildAdminSection() {
        JPanel pnlInThuNganBangKeChiPhiKhung4 = new JPanel();
        pnlInThuNganBangKeChiPhiKhung4.setLayout(new BoxLayout(pnlInThuNganBangKeChiPhiKhung4, BoxLayout.Y_AXIS));
        pnlInThuNganBangKeChiPhiKhung4.setOpaque(false);
        JLabel lblInThuNganBangKeChiPhiPhanHanhChinh = createDocText("I. Phần hành chính:", true);
        lblInThuNganBangKeChiPhiPhanHanhChinh.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInThuNganBangKeChiPhiKhung4.add(lblInThuNganBangKeChiPhiPhanHanhChinh);

        JPanel pnlInThuNganBangKeChiPhiR1 = leftRow();
        pnlInThuNganBangKeChiPhiR1.setOpaque(false);
        pnlInThuNganBangKeChiPhiR1.add(createDocText("(1) Họ tên người bệnh: ", false));
        pnlInThuNganBangKeChiPhiR1.add(createDocText(tenBenhNhanThanhVien.isBlank() ? "---" : tenBenhNhanThanhVien, true));
        pnlInThuNganBangKeChiPhiR1.add(Box.createHorizontalStrut(20));
        pnlInThuNganBangKeChiPhiR1.add(createDocText("Ngày, tháng, năm sinh: " + namSinhBenhNhanThanhVien, false));
        pnlInThuNganBangKeChiPhiR1.add(Box.createHorizontalStrut(20));
        pnlInThuNganBangKeChiPhiR1.add(createDocText("Giới tính: " + benhNhanGioiTinh, false));
        pnlInThuNganBangKeChiPhiR1.add(Box.createHorizontalStrut(20));
        pnlInThuNganBangKeChiPhiR1.add(createNumberedBox("2"));
        pnlInThuNganBangKeChiPhiKhung4.add(pnlInThuNganBangKeChiPhiR1);

        JPanel pnlInThuNganBangKeChiPhiR2 = leftRow();
        pnlInThuNganBangKeChiPhiR2.setOpaque(false);
        pnlInThuNganBangKeChiPhiR2.add(createDocText("(2) Địa chỉ hiện tại: " + diaChiThanhVien, false));
        pnlInThuNganBangKeChiPhiR2.add(Box.createHorizontalStrut(25));
        pnlInThuNganBangKeChiPhiR2.add(createDocText("(3) Mã khu vực (K1/K2/K3):", false));
        pnlInThuNganBangKeChiPhiR2.add(createBoxText("", 40));
        pnlInThuNganBangKeChiPhiKhung4.add(pnlInThuNganBangKeChiPhiR2);

        JPanel pnlInThuNganBangKeChiPhiR3 = leftRow();
        pnlInThuNganBangKeChiPhiR3.setOpaque(false);
        pnlInThuNganBangKeChiPhiR3.add(createDocText("(4) Mã thẻ BHYT: ", false));
        pnlInThuNganBangKeChiPhiR3.add(createBoxText(maBhytThanhVien, 170));
        pnlInThuNganBangKeChiPhiR3.add(Box.createHorizontalStrut(10));
        pnlInThuNganBangKeChiPhiR3.add(createDocText(bhytHopLeKhoang, false));
        pnlInThuNganBangKeChiPhiKhung4.add(pnlInThuNganBangKeChiPhiR3);

        JPanel pnlInThuNganBangKeChiPhiR4 = leftRow();
        pnlInThuNganBangKeChiPhiR4.setOpaque(false);
        pnlInThuNganBangKeChiPhiR4.add(createDocText("(5) Cơ sở ĐK KCB ban đầu: " + bhytTenCoSo, false));
        pnlInThuNganBangKeChiPhiR4.add(Box.createHorizontalStrut(20));
        pnlInThuNganBangKeChiPhiR4.add(createDocText("(6) Mã:", false));
        pnlInThuNganBangKeChiPhiR4.add(createBoxText(maBhytCoSoThanhVien, 66));
        pnlInThuNganBangKeChiPhiKhung4.add(pnlInThuNganBangKeChiPhiR4);

        JPanel pnlInThuNganBangKeChiPhiR5 = leftRow();
        pnlInThuNganBangKeChiPhiR5.setOpaque(false);
        pnlInThuNganBangKeChiPhiR5.add(createDocText("(7) Đến khám: " + (vanBanThoiGianDen.isBlank() ? "---" : vanBanThoiGianDen), false));
        pnlInThuNganBangKeChiPhiKhung4.add(pnlInThuNganBangKeChiPhiR5);

        JPanel pnlInThuNganBangKeChiPhiR6 = leftRow();
        pnlInThuNganBangKeChiPhiR6.setOpaque(false);
        pnlInThuNganBangKeChiPhiR6.add(createDocText("(8) Điều trị ngoại trú/nội trú từ: " + (vanBanThoiGianDen.isBlank() ? "---" : vanBanThoiGianDen), false));
        pnlInThuNganBangKeChiPhiR6.add(Box.createHorizontalStrut(12));
        pnlInThuNganBangKeChiPhiR6.add(createDocText("Tổng số ngày điều trị: 1", false));
        pnlInThuNganBangKeChiPhiR6.add(Box.createHorizontalStrut(16));
        pnlInThuNganBangKeChiPhiR6.add(createDocText("(10) Tình trạng ra viện:", false));
        pnlInThuNganBangKeChiPhiR6.add(createBoxText("", 40));
        pnlInThuNganBangKeChiPhiKhung4.add(pnlInThuNganBangKeChiPhiR6);

        JPanel pnlInThuNganBangKeChiPhiR7 = leftRow();
        pnlInThuNganBangKeChiPhiR7.setOpaque(false);
        pnlInThuNganBangKeChiPhiR7.add(createDocText("(9) Kết thúc khám/điều trị: " + (vanBanGioKetThuc.isBlank() ? "---" : vanBanGioKetThuc), false));
        pnlInThuNganBangKeChiPhiR7.add(Box.createHorizontalStrut(10));
        pnlInThuNganBangKeChiPhiR7.add(createDocText("(13) Thông tuyến ☐  (14) Trái tuyến", false));
        pnlInThuNganBangKeChiPhiR7.add(createBoxText(inTuyen ? "" : "X", 24));
        pnlInThuNganBangKeChiPhiKhung4.add(pnlInThuNganBangKeChiPhiR7);

        JPanel pnlInThuNganBangKeChiPhiR8 = leftRow();
        pnlInThuNganBangKeChiPhiR8.setOpaque(false);
        pnlInThuNganBangKeChiPhiR8.add(createDocText("(11) Cấp cứu ☐   (12) Đúng tuyến", false));
        pnlInThuNganBangKeChiPhiR8.add(createBoxText(inTuyen ? "X" : "", 20));
        pnlInThuNganBangKeChiPhiR8.add(Box.createHorizontalStrut(20));
        pnlInThuNganBangKeChiPhiR8.add(createDocText("(16) Mã bệnh (ICD-10):", false));
        pnlInThuNganBangKeChiPhiR8.add(createBoxText(maChanDoanThanhVien, 70));
        pnlInThuNganBangKeChiPhiKhung4.add(pnlInThuNganBangKeChiPhiR8);

        JPanel pnlInThuNganBangKeChiPhiR9 = leftRow();
        pnlInThuNganBangKeChiPhiR9.setOpaque(false);
        pnlInThuNganBangKeChiPhiR9.add(createDocText("(15) Chẩn đoán xác định: " + vanBanChanDoanThanhVien2, false));
        pnlInThuNganBangKeChiPhiKhung4.add(pnlInThuNganBangKeChiPhiR9);

        return pnlInThuNganBangKeChiPhiKhung4;
    }

    // Dựng dòng hành chính căn trái
    private JPanel leftRow() {
        JPanel pnlInThuNganBangKeChiPhiDong = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 1));
        pnlInThuNganBangKeChiPhiDong.setOpaque(false);
        pnlInThuNganBangKeChiPhiDong.setAlignmentX(Component.LEFT_ALIGNMENT);
        return pnlInThuNganBangKeChiPhiDong;
    }

    // Dựng chi phí mục phần đầu
    private JPanel buildCostSectionHeader() {
        JPanel pnlInThuNganBangKeChiPhiKhung3 = new JPanel();
        pnlInThuNganBangKeChiPhiKhung3.setLayout(new BoxLayout(pnlInThuNganBangKeChiPhiKhung3, BoxLayout.Y_AXIS));
        pnlInThuNganBangKeChiPhiKhung3.setOpaque(false);
        JLabel lblInThuNganBangKeChiPhiPhanChiPhiKhamBenh = createDocText("II. Phần chi phí khám bệnh, chữa bệnh:", true);
        lblInThuNganBangKeChiPhiPhanChiPhiKhamBenh.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInThuNganBangKeChiPhiKhung3.add(lblInThuNganBangKeChiPhiPhanChiPhiKhamBenh);

        JPanel pnlInThuNganBangKeChiPhiR12 = leftRow();
        pnlInThuNganBangKeChiPhiR12.setOpaque(false);
        pnlInThuNganBangKeChiPhiR12.add(createDocText("Mã thẻ BHYT: ", false));
        pnlInThuNganBangKeChiPhiR12.add(createBoxText(maBhytThanhVien, 170));
        pnlInThuNganBangKeChiPhiR12.add(Box.createHorizontalStrut(10));
        pnlInThuNganBangKeChiPhiR12.add(createDocText(bhytHopLeKhoang, false));
        pnlInThuNganBangKeChiPhiR12.add(Box.createHorizontalStrut(25));
        pnlInThuNganBangKeChiPhiR12.add(createDocText("Mức hưởng", false));
        pnlInThuNganBangKeChiPhiR12.add(createBoxText(bhytPhanTram, 56));
        pnlInThuNganBangKeChiPhiKhung3.add(pnlInThuNganBangKeChiPhiR12);
        return pnlInThuNganBangKeChiPhiKhung3;
    }

    private static class CostTableCustomView extends JComponent {
        private static final Font KIEU_CHU_THUONG = new Font("Times New Roman", Font.PLAIN, 12);
        private static final Font KIEU_CHU_DAM = new Font("Times New Roman", Font.BOLD, 12);
        private static final Font TIEU_DE_KIEU_CHU_THANH_VIEN = new Font("Times New Roman", Font.BOLD, 11);
        private static final Font KIEU_CHU_COT_SO = new Font("Times New Roman", Font.PLAIN, 11);

        private final int[] cotCacDoRongThanhVien = {220, 38, 28, 58, 58, 46, 68, 44, 68, 58, 64, 34, 76};
        private final int chieuRongTong = 860;
        private final int chieuCaoTang1 = 22;
        private final int chieuCaoTang2 = 48;
        private final int chieuCaoTieuDe = chieuCaoTang1 + chieuCaoTang2;
        private final int cotSoChieuCaoDong = 18;
        private final int coSoChieuCaoDong = 24;
        private final List<CostRow> cacDongThanhVien;
        private final List<List<String>> daBaoCacNoiDung;
        private final int[] dongCacChieuCao;

        CostTableCustomView(List<CostRow> rows) {
            this.cacDongThanhVien = rows != null ? rows : List.of();
            this.daBaoCacNoiDung = new ArrayList<>(this.cacDongThanhVien.size());
            this.dongCacChieuCao = new int[this.cacDongThanhVien.size()];
            FontMetrics thongSoChuThuong = getFontMetrics(KIEU_CHU_THUONG);
            FontMetrics thongSoChuDam = getFontMetrics(KIEU_CHU_DAM);
            int thanChieuCao = 0;
            if (this.cacDongThanhVien.isEmpty()) {
                thanChieuCao = coSoChieuCaoDong;
            } else {
                for (int i = 0; i < this.cacDongThanhVien.size(); i++) {
                    CostRow r = this.cacDongThanhVien.get(i);
                    int dem = r.le() > 0 ? 12 : 4;
                    int maxW = Math.max(40, cotCacDoRongThanhVien[0] - dem - 6);
                    List<String> cacDongChiTiet = wrapText(r.noiDung(), r.dam() ? thongSoChuDam : thongSoChuThuong, maxW);
                    daBaoCacNoiDung.add(cacDongChiTiet);
                    int h = Math.max(coSoChieuCaoDong, cacDongChiTiet.size() * 15 + 8);
                    dongCacChieuCao[i] = h;
                    thanChieuCao += h;
                }
            }
            int tongChieuCao = chieuCaoTieuDe + cotSoChieuCaoDong + thanChieuCao + 1;
            setPreferredSize(new Dimension(chieuRongTong, tongChieuCao));
            setMinimumSize(new Dimension(chieuRongTong, tongChieuCao));
            setMaximumSize(new Dimension(chieuRongTong, tongChieuCao));
        }

        private static List<String> wrapText(String text, FontMetrics fm, int maxWidth) {
            if (text == null || text.isBlank()) return List.of("");
            List<String> cacDongChiTiet = new ArrayList<>();
            String[] cacTu = text.trim().split("\\s+");
            StringBuilder hienTai = new StringBuilder();
            for (String tu : cacTu) {
                if (hienTai.length() == 0) {
                    hienTai.append(tu);
                } else if (fm.stringWidth(hienTai + " " + tu) <= maxWidth) {
                    hienTai.append(' ').append(tu);
                } else {
                    cacDongChiTiet.add(hienTai.toString());
                    hienTai.setLength(0);
                    hienTai.append(tu);
                }
            }
            if (hienTai.length() > 0) cacDongChiTiet.add(hienTai.toString());
            return cacDongChiTiet.isEmpty() ? List.of("") : cacDongChiTiet;
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, chieuRongTong, getHeight());
            g2.setColor(Color.BLACK);

            int[] colX = new int[cotCacDoRongThanhVien.length + 1];
            for (int i = 0; i < cotCacDoRongThanhVien.length; i++) colX[i + 1] = colX[i] + cotCacDoRongThanhVien[i];

            String[] trenCacTieuDe = {
                    "Nội dung", "Đơn\nvị\ntính", "Số\nlượng",
                    "Đơn giá\nBV\n(đồng)", "Đơn giá\nBH\n(đồng)",
                    "Tỷ lệ\nthanh\ntoán\ndịch vụ %", "Thành\ntiền\nBV\n(đồng)",
                    "Tỷ lệ\nBHYT\n%", "Thành\ntiền\nBH\n(đồng)"
            };
            for (int i = 0; i <= 8; i++) {
                g2.drawRect(colX[i], 0, cotCacDoRongThanhVien[i], chieuCaoTieuDe);
                drawCenteredMultiLineText(g2, trenCacTieuDe[i], colX[i], 0, cotCacDoRongThanhVien[i], chieuCaoTieuDe, TIEU_DE_KIEU_CHU_THANH_VIEN);
            }

            int nguonX = colX[9], nguonChieuRong = colX[13] - colX[9];
            g2.drawRect(nguonX, 0, nguonChieuRong, chieuCaoTang1);
            drawCenteredMultiLineText(g2, "Nguồn thanh toán (đồng)", nguonX, 0, nguonChieuRong, chieuCaoTang1, TIEU_DE_KIEU_CHU_THANH_VIEN);

            String[] phuCacTieuDe = {"Quỹ\nBHYT", "Người\nbệnh cùng\nchi trả", "Khác", "Người\nbệnh tự\ntrả"};
            for (int i = 0; i < 4; i++) {
                int cIdx = 9 + i;
                g2.drawRect(colX[cIdx], chieuCaoTang1, cotCacDoRongThanhVien[cIdx], chieuCaoTang2);
                drawCenteredMultiLineText(g2, phuCacTieuDe[i], colX[cIdx], chieuCaoTang1, cotCacDoRongThanhVien[cIdx], chieuCaoTang2, TIEU_DE_KIEU_CHU_THANH_VIEN);
            }

            int colNumY = chieuCaoTieuDe;
            g2.setFont(KIEU_CHU_COT_SO);
            for (int c = 0; c < cotCacDoRongThanhVien.length; c++) {
                g2.drawRect(colX[c], colNumY, cotCacDoRongThanhVien[c], cotSoChieuCaoDong);
                String numStr = "(" + (c + 1) + ")";
                FontMetrics fm = g2.getFontMetrics();
                int tw = fm.stringWidth(numStr);
                g2.drawString(numStr, colX[c] + (cotCacDoRongThanhVien[c] - tw) / 2, colNumY + ((cotSoChieuCaoDong - fm.getHeight()) / 2) + fm.getAscent());
            }

            int hienTaiY = chieuCaoTieuDe + cotSoChieuCaoDong;
            Shape vungVeBanDau = g2.getClip();
            if (cacDongThanhVien.isEmpty()) {
                g2.setFont(KIEU_CHU_THUONG);
                for (int c = 0; c < cotCacDoRongThanhVien.length; c++) g2.drawRect(colX[c], hienTaiY, cotCacDoRongThanhVien[c], coSoChieuCaoDong);
                g2.drawString("(Chưa phát sinh chi phí)", colX[0] + 8, hienTaiY + 16);
                g2.dispose();
                return;
            }

            for (int rIdx = 0; rIdx < cacDongThanhVien.size(); rIdx++) {
                CostRow dong = cacDongThanhVien.get(rIdx);
                int chieuCaoDong = dongCacChieuCao[rIdx];
                g2.setFont(dong.dam() ? KIEU_CHU_DAM : KIEU_CHU_THUONG);
                String[] cacO = {
                        dong.noiDung(), dong.donVi(), dong.soLuong(), dong.donGiaBenhVien(), dong.donGiaBHYT(),
                        dong.tyLeThanhToanDichVu(), dong.tongBenhVien(), dong.tyLeThanhToanBHYT(), dong.tongBHYT(),
                        dong.soTienQuyBHYTDaTra(), dong.soTienDongChiTra(), dong.soTienKhacDaTra(), dong.soTienTuChiTra()
                };
                for (int c = 0; c < cotCacDoRongThanhVien.length; c++) {
                    g2.drawRect(colX[c], hienTaiY, cotCacDoRongThanhVien[c], chieuCaoDong);
                    String val = cacO[c];
                    if (val == null || val.isEmpty()) continue;
                    g2.setClip(colX[c] + 1, hienTaiY + 1, cotCacDoRongThanhVien[c] - 2, chieuCaoDong - 2);
                    FontMetrics fm = g2.getFontMetrics();
                    if (c == 0) {
                        int dem = dong.le() > 0 ? 12 : 4;
                        List<String> cacDongChiTiet = daBaoCacNoiDung.get(rIdx);
                        int dongChiTietChieuCao = 15;
                        int khoiChieuCao = cacDongChiTiet.size() * dongChiTietChieuCao;
                        int batDauY = hienTaiY + (chieuCaoDong - khoiChieuCao) / 2 + fm.getAscent() - 1;
                        for (int li = 0; li < cacDongChiTiet.size(); li++) {
                            g2.drawString(cacDongChiTiet.get(li), colX[c] + dem, batDauY + li * dongChiTietChieuCao);
                        }
                    } else {
                        int vanBanY = hienTaiY + ((chieuCaoDong - fm.getHeight()) / 2) + fm.getAscent();
                        if (c == 1 || c == 2) {
                            g2.drawString(val, colX[c] + (cotCacDoRongThanhVien[c] - fm.stringWidth(val)) / 2, vanBanY);
                        } else {
                            g2.drawString(val, colX[c] + cotCacDoRongThanhVien[c] - fm.stringWidth(val) - 4, vanBanY);
                        }
                    }
                    g2.setClip(vungVeBanDau);
                }
                hienTaiY += chieuCaoDong;
            }
            g2.dispose();
        }

        // Vẽ căn giữa nhiều dòng nội dung chữ
        private void drawCenteredMultiLineText(Graphics2D g2, String text, int x, int y, int w, int h, Font font) {
            Shape orig = g2.getClip();
            g2.setClip(x + 1, y + 1, w - 2, h - 2);
            g2.setFont(font);
            FontMetrics fm = g2.getFontMetrics();
            String[] cacDongChiTiet = text.split("\n");
            int dongChiTietBuoc = Math.max(11, fm.getHeight() - 2);
            int tongChieuCao = cacDongChiTiet.length * dongChiTietBuoc;
            int batDauY = y + (h - tongChieuCao) / 2 + fm.getAscent() - 1;
            for (int i = 0; i < cacDongChiTiet.length; i++) {
                g2.drawString(cacDongChiTiet[i], x + (w - fm.stringWidth(cacDongChiTiet[i])) / 2, batDauY + i * dongChiTietBuoc);
            }
            g2.setClip(orig);
        }
    }

    // Xử lý nz
    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
    // Định dạng
    private static String fmt(BigDecimal v) { return TIEN_DINH_DANG.format(nz(v)); }
    // Lấy giá trị an toàn
    private static String safe(String s) { return s == null ? "" : s.trim(); }

    // Tạo doc nội dung chữ
    private JLabel createDocText(String text, boolean isBold) {
        JLabel lblInThuNganBangKeChiPhiThongTin2 = new JLabel(text);
        lblInThuNganBangKeChiPhiThongTin2.setFont(new Font("Times New Roman", isBold ? Font.BOLD : Font.PLAIN, 13));
        lblInThuNganBangKeChiPhiThongTin2.setForeground(Color.BLACK);
        return lblInThuNganBangKeChiPhiThongTin2;
    }

    // Tạo numbered hộp
    private JLabel createNumberedBox(String num) {
        JLabel lblInThuNganBangKeChiPhiThongTin3 = new JLabel(num, SwingConstants.CENTER);
        lblInThuNganBangKeChiPhiThongTin3.setFont(new Font("Times New Roman", Font.BOLD, 13));
        lblInThuNganBangKeChiPhiThongTin3.setBorder(BorderFactory.createLineBorder(Color.BLACK, 1));
        lblInThuNganBangKeChiPhiThongTin3.setPreferredSize(new Dimension(38, 18));
        return lblInThuNganBangKeChiPhiThongTin3;
    }

    // Tạo hộp nội dung chữ
    private JLabel createBoxText(String text, int width) {
        JLabel lblInThuNganBangKeChiPhiThongTin = new JLabel(text, SwingConstants.CENTER);
        lblInThuNganBangKeChiPhiThongTin.setFont(new Font("Times New Roman", Font.BOLD, 12));
        lblInThuNganBangKeChiPhiThongTin.setBorder(BorderFactory.createLineBorder(Color.BLACK, 1));
        lblInThuNganBangKeChiPhiThongTin.setPreferredSize(new Dimension(width, 18));
        return lblInThuNganBangKeChiPhiThongTin;
    }

    /** Số trang giấy của bảng kê chi phí để render trong KhungXemTruocInChuan. */
    public int getPaperPageCount() {
        return pnlInThuNganBangKeChiPhiTuoiBenhNhan2ThamChieu != null ? 2 : 1;
    }

    /** Trả về Printable chuẩn cho KhungXemTruocInChuan vẽ từng trang A4/A5 của bảng kê 01/KCCB. */
    public Printable toPrintable() {
        List<JPanel> pages = new ArrayList<>();
        if (pnlInThuNganBangKeChiPhiTuoiBenhNhan1ThamChieu != null) pages.add(pnlInThuNganBangKeChiPhiTuoiBenhNhan1ThamChieu);
        if (pnlInThuNganBangKeChiPhiTuoiBenhNhan2ThamChieu != null) pages.add(pnlInThuNganBangKeChiPhiTuoiBenhNhan2ThamChieu);
        return (graphics, format, pageIndex) -> {
            if (pageIndex < 0 || pageIndex >= pages.size()) return Printable.NO_SUCH_PAGE;
            JPanel outer = pages.get(pageIndex);
            // Lấy trực tiếp nội dung bên trong (bỏ khung viền/bóng đổ lồng nhau) và giữ đúng chiều cao tự nhiên
            Component innerComp = outer.getComponentCount() > 0 ? outer.getComponent(0) : outer;
            if (innerComp instanceof JComponent inner) {
                Dimension pref = inner.getPreferredSize();
                int w = Math.max(860, pref.width);
                int h = Math.max(1, pref.height);
                if (inner.getWidth() != w || inner.getHeight() != h) {
                    inner.setSize(w, h);
                    layoutTree(inner);
                }
                Graphics2D g2 = (Graphics2D) graphics.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    double sx = format.getImageableWidth() / w;
                    double sy = format.getImageableHeight() / h;
                    double scale = Math.min(sx, sy);
                    double ox = format.getImageableX() + (format.getImageableWidth() - w * scale) / 2.0;
                    double oy = format.getImageableY();
                    g2.translate(ox, oy);
                    g2.scale(scale, scale);
                    inner.printAll(g2);
                } finally {
                    g2.dispose();
                }
            }
            return Printable.PAGE_EXISTS;
        };
    }

    private static void layoutTree(Container c) {
        c.doLayout();
        for (Component child : c.getComponents()) {
            if (child instanceof Container nested) layoutTree(nested);
        }
    }

    private static class CheckmarkIcon implements Icon {
        @Override public int getIconWidth() { return 14; }
        @Override public int getIconHeight() { return 14; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(40, 165, 70));
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 2, y + 7, x + 5, y + 11);
            g2.drawLine(x + 5, y + 11, x + 12, y + 2);
            g2.dispose();
        }
    }

    private static class BarcodeVectorIcon implements Icon {
        private final int chieuRongThanhVien, chieuCaoThanhVien;
        BarcodeVectorIcon(int w, int h) { this.chieuRongThanhVien = w; this.chieuCaoThanhVien = h; }
        @Override public int getIconWidth() { return chieuRongThanhVien; }
        @Override public int getIconHeight() { return chieuCaoThanhVien; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(Color.BLACK);
            int[] thanhCacDoRong = {2, 1, 3, 1, 2, 4, 1, 2, 1, 3, 2, 1, 4, 1, 2, 3, 1, 2, 4, 1, 2, 1, 3, 2, 1, 4, 2, 1, 3, 1, 2};
            int hienTaiX = x;
            for (int i = 0; i < thanhCacDoRong.length && hienTaiX < x + chieuRongThanhVien; i++) {
                int w = thanhCacDoRong[i];
                if (i % 2 == 0) g2.fillRect(hienTaiX, y, Math.min(w, x + chieuRongThanhVien - hienTaiX), chieuCaoThanhVien);
                hienTaiX += w;
            }
            g2.dispose();
        }
    }

    private static class ToolbarActionIcon implements Icon {
        enum Kind { PRINT, PDF }
        private final Kind loaiThanhVien2;
        ToolbarActionIcon(Kind kind) { this.loaiThanhVien2 = kind; }
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (loaiThanhVien2 == Kind.PRINT) {
                g2.setColor(new Color(55, 72, 96));
                g2.drawRect(x + 4, y + 1, 10, 5);
                g2.fillRoundRect(x + 1, y + 5, 16, 8, 3, 3);
                g2.setColor(Color.WHITE);
                g2.fillRect(x + 4, y + 9, 10, 7);
                g2.setColor(new Color(55, 72, 96));
                g2.drawRect(x + 4, y + 9, 10, 7);
                g2.drawLine(x + 6, y + 12, x + 12, y + 12);
                g2.drawLine(x + 6, y + 14, x + 11, y + 14);
            } else {
                Color diemNhan = new Color(190, 42, 42);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(x + 2, y + 1, 14, 16, 3, 3);
                g2.setColor(diemNhan);
                g2.drawRoundRect(x + 2, y + 1, 14, 16, 3, 3);
                g2.fillRect(x + 2, y + 9, 15, 7);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.BOLD, 7));
                String nhan = "PDF";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(nhan, x + 2 + (15 - fm.stringWidth(nhan)) / 2, y + 15);
            }
            g2.dispose();
        }
    }
}
