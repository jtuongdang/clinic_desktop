package vn.clinicmanagement.desktop.modules.print.khambenh.xutri;

import vn.clinicmanagement.desktop.core.print.PhieuInUi;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.FunctionalFoodConsultData;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.FunctionalFoodConsultLine;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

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
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/** Cửa sổ xem trước bản in "Phiếu Tư Vấn Thực Phẩm Chức Năng". */
public final class PhieuTuVanThucPhamChucNangInHopThoai extends JDialog {

    private static final DecimalFormat TIEN_DINH_DANG = new DecimalFormat("#,##0");
    private static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final String[] CAC_COT = {"STT", "Mã SP", "Tên thực phẩm chức năng", "ĐVT", "SL", "Đơn giá", "Thành tiền", "Cách dùng / Hướng dẫn"};

    private final FunctionalFoodConsultData duLieuThanhVien;
    private final DefaultTableModel moHinhThanhVien;
    private final JTable tblInKhamBenhPhieuTuVanThuc;
    private final JPanel pnlInKhamBenhPhieuTuVanThucTrangTinh2;

    public PhieuTuVanThucPhamChucNangInHopThoai(Window owner, FunctionalFoodConsultData data) {
        super(owner, "In — Phiếu tư vấn thực phẩm chức năng", ModalityType.APPLICATION_MODAL);
        this.duLieuThanhVien = Objects.requireNonNull(data, "data");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);

        this.moHinhThanhVien = buildModel(data);
        this.tblInKhamBenhPhieuTuVanThuc = new JTable(moHinhThanhVien);
        this.tblInKhamBenhPhieuTuVanThuc.setFont(UngDungPhongChu.THAN);
        this.tblInKhamBenhPhieuTuVanThuc.setRowHeight(24);
        this.pnlInKhamBenhPhieuTuVanThucTrangTinh2 = buildSheet();
        this.pnlInKhamBenhPhieuTuVanThucTrangTinh2.setBorder(new EmptyBorder(28, 30, 30, 30));

        setBounds(vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan.usableBounds(owner));
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        String code = Objects.toString(data.maLuotKham(), "TPCN").replaceAll("[^a-zA-Z0-9_-]", "_");
        vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan khung =
                new vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan(
                        vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan.componentsPrintable(
                                java.util.List.of(pnlInKhamBenhPhieuTuVanThucTrangTinh2)),
                        1,
                        "PhieuTuVanTPCN_" + code,
                        "PhieuTuVanTPCN_" + code + ".pdf");
        setContentPane(khung);
    }

    // Dựng tiêu đề
    // Dựng mô hình dữ liệu
    private static DefaultTableModel buildModel(FunctionalFoodConsultData data) {
        DefaultTableModel tm = new DefaultTableModel(CAC_COT, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        int stt = 1;
        for (FunctionalFoodConsultLine dongChiTiet : data.cacDong()) {
            String huongDan = (Objects.toString(dongChiTiet.lieuDung(), "") + " "
                    + Objects.toString(dongChiTiet.tanSuat(), "") + " "
                    + Objects.toString(dongChiTiet.huongDanSuDung(), "")).trim();
            tm.addRow(new Object[]{
                    stt++, dongChiTiet.maMatHang(), dongChiTiet.tenMatHang(), dongChiTiet.donVi(),
                    TIEN_DINH_DANG.format(dongChiTiet.soLuong()), TIEN_DINH_DANG.format(dongChiTiet.gia()),
                    TIEN_DINH_DANG.format(dongChiTiet.soTien()), huongDan
            });
        }
        return tm;
    }

    // Dựng thanh bên
    private JPanel buildSidebar() {
        JPanel pnlInKhamBenhPhieuTuVanThucBen = new JPanel();
        pnlInKhamBenhPhieuTuVanThucBen.setLayout(new BoxLayout(pnlInKhamBenhPhieuTuVanThucBen, BoxLayout.Y_AXIS));
        pnlInKhamBenhPhieuTuVanThucBen.setPreferredSize(new Dimension(200, 0));
        pnlInKhamBenhPhieuTuVanThucBen.setBackground(new Color(240, 240, 240));
        pnlInKhamBenhPhieuTuVanThucBen.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 0, 1, new Color(180, 180, 180)),
                new EmptyBorder(10, 10, 10, 10)));

        JButton btnInKhamBenhPhieuTuVanThucIn = new JButton("<html><center>In<br>(Ctrl+P)</center></html>");
        btnInKhamBenhPhieuTuVanThucIn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        btnInKhamBenhPhieuTuVanThucIn.setFont(new Font("Arial", Font.PLAIN, 15));
        btnInKhamBenhPhieuTuVanThucIn.addActionListener(e -> printPhieuTuVanThucPhamChucNang());
        pnlInKhamBenhPhieuTuVanThucBen.add(btnInKhamBenhPhieuTuVanThucIn);
        pnlInKhamBenhPhieuTuVanThucBen.add(Box.createVerticalStrut(12));

        JButton btnInKhamBenhPhieuTuVanThucXuatPDF = new JButton("Xuất PDF");
        btnInKhamBenhPhieuTuVanThucXuatPDF.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btnInKhamBenhPhieuTuVanThucXuatPDF.addActionListener(e -> PhieuInUi.exportComponentAsPdf(
                this, pnlInKhamBenhPhieuTuVanThucTrangTinh2, "PhieuTuVanThucPhamChucNang"));
        pnlInKhamBenhPhieuTuVanThucBen.add(btnInKhamBenhPhieuTuVanThucXuatPDF);
        pnlInKhamBenhPhieuTuVanThucBen.add(Box.createVerticalGlue());
        return pnlInKhamBenhPhieuTuVanThucBen;
    }

    // Dựng các thẻ
    private JComponent buildTabs() {
        JTabbedPane tabInKhamBenhPhieuTuVanThucThe = new JTabbedPane();
        JPanel pnlInKhamBenhPhieuTuVanThucBg = new JPanel(new GridBagLayout());
        pnlInKhamBenhPhieuTuVanThucBg.setBackground(new Color(128, 128, 128));
        pnlInKhamBenhPhieuTuVanThucBg.setBorder(new EmptyBorder(16, 16, 16, 16));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.NORTH;
        gbc.weighty = 1.0;
        pnlInKhamBenhPhieuTuVanThucBg.add(pnlInKhamBenhPhieuTuVanThucTrangTinh2, gbc);
        tabInKhamBenhPhieuTuVanThucThe.addTab("Bản In", new JScrollPane(pnlInKhamBenhPhieuTuVanThucBg));
        tabInKhamBenhPhieuTuVanThucThe.addTab("Dữ Liệu", new JScrollPane(tblInKhamBenhPhieuTuVanThuc));
        return tabInKhamBenhPhieuTuVanThucThe;
    }

    // Dựng sheet
    private JPanel buildSheet() {
        JPanel pnlInKhamBenhPhieuTuVanThucTrangTinh = new JPanel(new BorderLayout(0, 10));
        pnlInKhamBenhPhieuTuVanThucTrangTinh.setBackground(Color.WHITE);
        pnlInKhamBenhPhieuTuVanThucTrangTinh.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(70, 70, 70)),
                new EmptyBorder(28, 30, 30, 30)));
        pnlInKhamBenhPhieuTuVanThucTrangTinh.setPreferredSize(new Dimension(780, 900));

        JPanel pnlInKhamBenhPhieuTuVanThucTren = new JPanel();
        pnlInKhamBenhPhieuTuVanThucTren.setLayout(new BoxLayout(pnlInKhamBenhPhieuTuVanThucTren, BoxLayout.Y_AXIS));
        pnlInKhamBenhPhieuTuVanThucTren.setOpaque(false);

        JLabel lblInKhamBenhPhieuTuVanThucNang = new JLabel("PHIẾU TƯ VẤN THỰC PHẨM CHỨC NĂNG", SwingConstants.CENTER);
        lblInKhamBenhPhieuTuVanThucNang.setFont(new Font("Times New Roman", Font.BOLD, 17));
        lblInKhamBenhPhieuTuVanThucNang.setAlignmentX(CENTER_ALIGNMENT);
        JLabel lblInKhamBenhPhieuTuVanThucMaLuotKham = new JLabel("Mã lượt khám: " + Objects.toString(duLieuThanhVien.maLuotKham(), "")
                + "   |   Ngày tư vấn: " + (duLieuThanhVien.thoiDiemKeDon() != null ? duLieuThanhVien.thoiDiemKeDon().format(DINH_DANG_NGAY_GIO) : ""), SwingConstants.CENTER);
        lblInKhamBenhPhieuTuVanThucMaLuotKham.setFont(new Font("Times New Roman", Font.PLAIN, 12));
        lblInKhamBenhPhieuTuVanThucMaLuotKham.setAlignmentX(CENTER_ALIGNMENT);

        JPanel pnlInKhamBenhPhieuTuVanThucThongTin = new JPanel(new GridLayout(2, 2, 12, 4));
        pnlInKhamBenhPhieuTuVanThucThongTin.setOpaque(false);
        pnlInKhamBenhPhieuTuVanThucThongTin.setBorder(new EmptyBorder(10, 0, 6, 0));
        pnlInKhamBenhPhieuTuVanThucThongTin.add(new JLabel("Họ tên người bệnh: " + Objects.toString(duLieuThanhVien.tenBenhNhan(), "")));
        pnlInKhamBenhPhieuTuVanThucThongTin.add(new JLabel("Mã bệnh nhân: " + Objects.toString(duLieuThanhVien.maBenhNhan(), "")));
        pnlInKhamBenhPhieuTuVanThucThongTin.add(new JLabel("Giới tính: " + Objects.toString(duLieuThanhVien.gioiTinh(), "")));
        pnlInKhamBenhPhieuTuVanThucThongTin.add(new JLabel("Bác sĩ tư vấn: " + Objects.toString(duLieuThanhVien.tenBacSi(), "")));

        pnlInKhamBenhPhieuTuVanThucTren.add(lblInKhamBenhPhieuTuVanThucNang);
        pnlInKhamBenhPhieuTuVanThucTren.add(Box.createVerticalStrut(4));
        pnlInKhamBenhPhieuTuVanThucTren.add(lblInKhamBenhPhieuTuVanThucMaLuotKham);
        pnlInKhamBenhPhieuTuVanThucTren.add(pnlInKhamBenhPhieuTuVanThucThongTin);
        pnlInKhamBenhPhieuTuVanThucTrangTinh.add(pnlInKhamBenhPhieuTuVanThucTren, BorderLayout.NORTH);

        JTable tblInKhamBenhPhieuTuVanThucIn = new JTable(moHinhThanhVien);
        tblInKhamBenhPhieuTuVanThucIn.setFont(new Font("Times New Roman", Font.PLAIN, 12));
        tblInKhamBenhPhieuTuVanThucIn.setRowHeight(24);
        tblInKhamBenhPhieuTuVanThucIn.setGridColor(Color.BLACK);
        tblInKhamBenhPhieuTuVanThucIn.setShowGrid(true);
        tblInKhamBenhPhieuTuVanThucIn.getTableHeader().setFont(new Font("Times New Roman", Font.BOLD, 12));
        JScrollPane scrInKhamBenhPhieuTuVanThucKhung = new JScrollPane(tblInKhamBenhPhieuTuVanThucIn);
        scrInKhamBenhPhieuTuVanThucKhung.setBorder(new LineBorder(Color.BLACK));
        pnlInKhamBenhPhieuTuVanThucTrangTinh.add(scrInKhamBenhPhieuTuVanThucKhung, BorderLayout.CENTER);

        BigDecimal tong = duLieuThanhVien.cacDong().stream().map(FunctionalFoodConsultLine::soTien).reduce(BigDecimal.ZERO, BigDecimal::add);
        JPanel pnlInKhamBenhPhieuTuVanThucDuoi = new JPanel(new BorderLayout(0, 12));
        pnlInKhamBenhPhieuTuVanThucDuoi.setOpaque(false);
        pnlInKhamBenhPhieuTuVanThucDuoi.add(new JLabel("Tổng giá trị tham khảo: " + TIEN_DINH_DANG.format(tong) + " đ"
                + (duLieuThanhVien.loiDan() != null && !duLieuThanhVien.loiDan().isBlank() ? "   |   Lời dặn: " + duLieuThanhVien.loiDan() : "")), BorderLayout.NORTH);

        JPanel pnlInKhamBenhPhieuTuVanThucKy = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        pnlInKhamBenhPhieuTuVanThucKy.setOpaque(false);
        pnlInKhamBenhPhieuTuVanThucKy.add(new JLabel("<html><center>Bác sĩ tư vấn<br><br><br><b>" + Objects.toString(duLieuThanhVien.tenBacSi(), "") + "</b></center></html>"));
        pnlInKhamBenhPhieuTuVanThucDuoi.add(pnlInKhamBenhPhieuTuVanThucKy, BorderLayout.SOUTH);
        pnlInKhamBenhPhieuTuVanThucTrangTinh.add(pnlInKhamBenhPhieuTuVanThucDuoi, BorderLayout.SOUTH);
        return pnlInKhamBenhPhieuTuVanThucTrangTinh;
    }

    // In sheet
    private void printPhieuTuVanThucPhamChucNang() {
        if (GraphicsEnvironment.isHeadless()) return;
        PrinterJob congViec = PrinterJob.getPrinterJob();
        PageFormat pf = congViec.defaultPage();
        Paper p = pf.getPaper();
        p.setImageableArea(24, 24, p.getWidth() - 48, p.getHeight() - 48);
        pf.setPaper(p);
        congViec.setPrintable((g, format, idx) -> {
            if (idx > 0) return Printable.NO_SUCH_PAGE;
            Graphics2D g2 = (Graphics2D) g;
            g2.translate(format.getImageableX(), format.getImageableY());
            double s = Math.min(format.getImageableWidth() / pnlInKhamBenhPhieuTuVanThucTrangTinh2.getWidth(), format.getImageableHeight() / pnlInKhamBenhPhieuTuVanThucTrangTinh2.getHeight());
            g2.scale(s, s);
            pnlInKhamBenhPhieuTuVanThucTrangTinh2.printAll(g2);
            return Printable.PAGE_EXISTS;
        }, pf);
        if (congViec.printDialog()) {
            try { congViec.print(); } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this, "Không thể in: " + ex.getMessage(), "Lỗi In", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

}
