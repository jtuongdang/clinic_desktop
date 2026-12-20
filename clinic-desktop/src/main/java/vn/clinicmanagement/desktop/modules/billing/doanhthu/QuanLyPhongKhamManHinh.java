package vn.clinicmanagement.desktop.modules.billing.doanhthu;

import vn.clinicmanagement.application.billing.handler.BaoCaoDoanhThuHandler;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.ClinicSummaryStats;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.vienphi.doanhthu.BaoCaoDoanhThuVienPhiRepository;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Màn hình "Quản Lý Phòng Khám" (mở từ Quản Lý -> Quản Lý Phòng Khám).
 * Hiển thị 9 thẻ KPI tổng hợp doanh thu & biểu đồ trực tiếp từ clinicDb qua IBaoCaoDoanhThuVienPhiRepository.
 */
public final class QuanLyPhongKhamManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Quản Lý Phòng Khám";
    private static final Color O_GACH_XANH_DUONG = new Color(10, 86, 179);
    private static final Color THANH_CONG_CU_MAU_NEN = new Color(238, 242, 247);
    private static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DAU_VAO_DINH_DANG = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final DecimalFormat TIEN_DINH_DANG = new DecimalFormat("#,##0");

    // Dịch vụ đọc dữ liệu doanh thu từ cơ sở dữ liệu
    private final IBaoCaoDoanhThuVienPhiRepository congDoc;
    private final JTextField txtThuNganQuanLyPhongKhamTuTruong = new JTextField();
    private final JTextField txtThuNganQuanLyPhongKhamDenTruong = new JTextField();
    private final CardLayout noiDungCacThe = new CardLayout();
    private final JPanel pnlThuNganQuanLyPhongKhamNoiDung = new JPanel(noiDungCacThe);

    private final JLabel lblThuNganQuanLyPhongKhamGiaTriLuotKham = tileValueLabel();
    private final JLabel lblThuNganQuanLyPhongKhamGiaTriTongPhienBan = tileValueLabel();
    private final JLabel lblThuNganQuanLyPhongKhamGiaTriKhamPhienBan = tileValueLabel();
    private final JLabel lblThuNganQuanLyPhongKhamGiaTriXetNghiemPhienBan = tileValueLabel();
    private final JLabel lblThuNganQuanLyPhongKhamGiaTriChanDoanHinhAnhPhienBan = tileValueLabel();
    private final JLabel lblThuNganQuanLyPhongKhamGiaTriBanLeThuoc = tileValueLabel();
    private final JLabel lblThuNganQuanLyPhongKhamGiaTriDaThu = tileValueLabel();
    private final JLabel lblThuNganQuanLyPhongKhamGiaTriDichVuGiamGia = tileValueLabel();
    private final JLabel lblThuNganQuanLyPhongKhamGiaTriHoaDonGiamGia = tileValueLabel();

    private ClinicSummaryStats moiNhatThongKe = new ClinicSummaryStats(
            0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    private int taiTheHe;

    public QuanLyPhongKhamManHinh() {
        super("clinic-management", TIEU_DE, "🏥");
        // Khởi tạo kết nối đọc dữ liệu doanh thu từ cơ sở dữ liệu
        var giaoDich = new JdbcGiaoDichQuanLy();
        // Sử dụng BaoCaoDoanhThuVienPhiRepository để đọc dữ liệu doanh thu từ cơ sở dữ liệu
        this.congDoc = new BaoCaoDoanhThuVienPhiRepository(new JdbcConnectionProvider(giaoDich));

        LocalDate homNay = LocalDate.now();
        txtThuNganQuanLyPhongKhamTuTruong.setText("00:00 " + homNay.minusDays(30).format(NGAY_DINH_DANG));
        txtThuNganQuanLyPhongKhamDenTruong.setText("23:59 " + homNay.format(NGAY_DINH_DANG));

        setBackground(Color.WHITE);
        add(buildToolbar(), BorderLayout.NORTH);

        pnlThuNganQuanLyPhongKhamNoiDung.setBackground(Color.WHITE);
        pnlThuNganQuanLyPhongKhamNoiDung.add(buildKpiGrid(), "KPI");
        pnlThuNganQuanLyPhongKhamNoiDung.add(buildChartPanel(), "CHART");
        add(pnlThuNganQuanLyPhongKhamNoiDung, BorderLayout.CENTER);

        refreshData();
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        loadThuNganTongQuanPhongKham();
    }

    // Dựng thanh công cụ
    private JPanel buildToolbar() {
        JPanel pnlThuNganQuanLyPhongKhamKhung = new JPanel(new BorderLayout());
        pnlThuNganQuanLyPhongKhamKhung.setBackground(THANH_CONG_CU_MAU_NEN);
        pnlThuNganQuanLyPhongKhamKhung.setBorder(new MatteBorder(0, 0, 1, 0, new Color(180, 188, 200)));
        pnlThuNganQuanLyPhongKhamKhung.setPreferredSize(new Dimension(100, 48));

        JPanel pnlThuNganQuanLyPhongKhamTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        pnlThuNganQuanLyPhongKhamTrai.setOpaque(false);

        JButton btnThuNganQuanLyPhongKhamThaoTac = new JButton("☰");
        btnThuNganQuanLyPhongKhamThaoTac.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        btnThuNganQuanLyPhongKhamThaoTac.setForeground(new Color(0, 102, 184));
        btnThuNganQuanLyPhongKhamThaoTac.setFocusPainted(false);
        btnThuNganQuanLyPhongKhamThaoTac.setContentAreaFilled(false);
        btnThuNganQuanLyPhongKhamThaoTac.setBorder(new EmptyBorder(4, 6, 4, 6));
        btnThuNganQuanLyPhongKhamThaoTac.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnThuNganQuanLyPhongKhamThaoTac.addActionListener(e -> noiDungCacThe.show(pnlThuNganQuanLyPhongKhamNoiDung, "KPI"));

        JButton btnThuNganQuanLyPhongKhamBaoCao = toolbarBtn("Báo Cáo ▾", reportIcon(20));
        btnThuNganQuanLyPhongKhamBaoCao.addActionListener(e -> issueThuNganTongQuanPhongKhamCsv());

        JButton btnThuNganQuanLyPhongKhamDoanhThu = toolbarBtn("Doanh Thu", revIcon(20));
        btnThuNganQuanLyPhongKhamDoanhThu.addActionListener(e -> noiDungCacThe.show(pnlThuNganQuanLyPhongKhamNoiDung, "KPI"));

        JButton btnThuNganQuanLyPhongKhamBieuDo = toolbarBtn("Biểu Đồ", chartIcon(20));
        btnThuNganQuanLyPhongKhamBieuDo.addActionListener(e -> {
            pnlThuNganQuanLyPhongKhamNoiDung.repaint();
            noiDungCacThe.show(pnlThuNganQuanLyPhongKhamNoiDung, "CHART");
        });

        pnlThuNganQuanLyPhongKhamTrai.add(btnThuNganQuanLyPhongKhamThaoTac);
        pnlThuNganQuanLyPhongKhamTrai.add(btnThuNganQuanLyPhongKhamBaoCao);
        pnlThuNganQuanLyPhongKhamTrai.add(btnThuNganQuanLyPhongKhamDoanhThu);
        pnlThuNganQuanLyPhongKhamTrai.add(btnThuNganQuanLyPhongKhamBieuDo);
        pnlThuNganQuanLyPhongKhamKhung.add(pnlThuNganQuanLyPhongKhamTrai, BorderLayout.WEST);

        JPanel pnlThuNganQuanLyPhongKhamPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        pnlThuNganQuanLyPhongKhamPhai.setOpaque(false);

        JLabel lblThuNganQuanLyPhongKhamTuNgay = new JLabel("Từ ngày");
        lblThuNganQuanLyPhongKhamTuNgay.setFont(UngDungPhongChu.THAN);
        txtThuNganQuanLyPhongKhamTuTruong.setFont(UngDungPhongChu.THAN);
        txtThuNganQuanLyPhongKhamTuTruong.setPreferredSize(new Dimension(136, 26));

        JLabel lblThuNganQuanLyPhongKhamDenNgay = new JLabel("Đến ngày");
        lblThuNganQuanLyPhongKhamDenNgay.setFont(UngDungPhongChu.THAN);
        txtThuNganQuanLyPhongKhamDenTruong.setFont(UngDungPhongChu.THAN);
        txtThuNganQuanLyPhongKhamDenTruong.setPreferredSize(new Dimension(136, 26));

        JButton btnThuNganQuanLyPhongKhamTimKiem = toolbarBtn("Tìm Kiếm ▾", searchIcon(20));
        btnThuNganQuanLyPhongKhamTimKiem.addActionListener(e -> loadThuNganTongQuanPhongKham());

        pnlThuNganQuanLyPhongKhamPhai.add(lblThuNganQuanLyPhongKhamTuNgay);
        pnlThuNganQuanLyPhongKhamPhai.add(txtThuNganQuanLyPhongKhamTuTruong);
        pnlThuNganQuanLyPhongKhamPhai.add(lblThuNganQuanLyPhongKhamDenNgay);
        pnlThuNganQuanLyPhongKhamPhai.add(txtThuNganQuanLyPhongKhamDenTruong);
        pnlThuNganQuanLyPhongKhamPhai.add(btnThuNganQuanLyPhongKhamTimKiem);
        pnlThuNganQuanLyPhongKhamKhung.add(pnlThuNganQuanLyPhongKhamPhai, BorderLayout.EAST);
        return pnlThuNganQuanLyPhongKhamKhung;
    }

    // Dựng chỉ số hiệu suất lưới
    private JPanel buildKpiGrid() {
        JPanel pnlThuNganQuanLyPhongKhamBenNgoai = new JPanel(new BorderLayout());
        pnlThuNganQuanLyPhongKhamBenNgoai.setBackground(Color.WHITE);
        pnlThuNganQuanLyPhongKhamBenNgoai.setBorder(new EmptyBorder(14, 18, 18, 18));

        JPanel pnlThuNganQuanLyPhongKhamLuoi = new JPanel(new GridLayout(3, 4, 18, 18));
        pnlThuNganQuanLyPhongKhamLuoi.setOpaque(false);

        pnlThuNganQuanLyPhongKhamLuoi.add(kpiTile("Số lượt khám", lblThuNganQuanLyPhongKhamGiaTriLuotKham));
        pnlThuNganQuanLyPhongKhamLuoi.add(kpiTile("Tổng doanh thu", lblThuNganQuanLyPhongKhamGiaTriTongPhienBan));
        pnlThuNganQuanLyPhongKhamLuoi.add(kpiTile("Tổng doanh thu khám", lblThuNganQuanLyPhongKhamGiaTriKhamPhienBan));
        pnlThuNganQuanLyPhongKhamLuoi.add(kpiTile("Tổng doanh thu - Xét nghiệm", lblThuNganQuanLyPhongKhamGiaTriXetNghiemPhienBan));

        pnlThuNganQuanLyPhongKhamLuoi.add(kpiTile("Tổng doanh thu - CDHA", lblThuNganQuanLyPhongKhamGiaTriChanDoanHinhAnhPhienBan));
        pnlThuNganQuanLyPhongKhamLuoi.add(kpiTile("Tổng doanh thu - Thuốc bán lẻ", lblThuNganQuanLyPhongKhamGiaTriBanLeThuoc));
        pnlThuNganQuanLyPhongKhamLuoi.add(kpiTile("Tổng tiền đã thu", lblThuNganQuanLyPhongKhamGiaTriDaThu));
        pnlThuNganQuanLyPhongKhamLuoi.add(kpiTile("Tổng miễn giảm dịch vụ", lblThuNganQuanLyPhongKhamGiaTriDichVuGiamGia));

        pnlThuNganQuanLyPhongKhamLuoi.add(kpiTile("Tổng miễn giảm theo phiếu", lblThuNganQuanLyPhongKhamGiaTriHoaDonGiamGia));
        pnlThuNganQuanLyPhongKhamLuoi.add(emptySlot());
        pnlThuNganQuanLyPhongKhamLuoi.add(emptySlot());
        pnlThuNganQuanLyPhongKhamLuoi.add(emptySlot());

        JPanel pnlThuNganQuanLyPhongKhamBao = new JPanel(new BorderLayout());
        pnlThuNganQuanLyPhongKhamBao.setOpaque(false);
        pnlThuNganQuanLyPhongKhamBao.add(pnlThuNganQuanLyPhongKhamLuoi, BorderLayout.NORTH);
        pnlThuNganQuanLyPhongKhamBenNgoai.add(pnlThuNganQuanLyPhongKhamBao, BorderLayout.CENTER);
        return pnlThuNganQuanLyPhongKhamBenNgoai;
    }

    // Dựng biểu đồ khung
    private JPanel buildChartPanel() {
        JPanel pnlThuNganQuanLyPhongKhamKhung3 = new JPanel() {
            @Override protected void paintComponent(Graphics gr) {
                super.paintComponent(gr);
                Graphics2D g = (Graphics2D) gr.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, w, h);

                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
                g.setColor(new Color(20, 60, 120));
                g.drawString("BIỂU ĐỒ TỔNG HỢP DOANH THU PHÒNG KHÁM", 30, 34);

                String[] cacNhan = {"Khám", "Xét nghiệm", "CĐHA", "Thuốc bán lẻ", "Đã thu", "Miễn giảm DV", "Miễn giảm phiếu"};
                BigDecimal[] vals = {
                        moiNhatThongKe.doanhThuKham(), moiNhatThongKe.doanhThuXetNghiem(), moiNhatThongKe.doanhThuCDHA(),
                        moiNhatThongKe.doanhThuBanLeThuoc(), moiNhatThongKe.tongSoTienDaThu(),
                        moiNhatThongKe.giamGiaDichVu(), moiNhatThongKe.giamGiaHoaDon()
                };
                BigDecimal max = BigDecimal.ONE;
                for (BigDecimal v : vals) if (v.compareTo(max) > 0) max = v;

                int coSoY = h - 70;
                int trenY = 70;
                int khaDungChieuCao = Math.max(80, coSoY - trenY);
                int thanhChieuRong = Math.max(48, (w - 120) / (cacNhan.length * 2));
                int buoc = (w - 80) / cacNhan.length;

                g.setColor(new Color(180, 188, 200));
                g.drawLine(40, coSoY, w - 40, coSoY);

                for (int i = 0; i < cacNhan.length; i++) {
                    int x = 50 + i * buoc;
                    double tyLe = vals[i].doubleValue() / max.doubleValue();
                    int bh = (int) Math.round(tyLe * khaDungChieuCao);
                    g.setColor(O_GACH_XANH_DUONG);
                    g.fillRect(x, coSoY - bh, thanhChieuRong, bh);
                    g.setColor(Color.BLACK);
                    g.setFont(UngDungPhongChu.NHO_DAM);
                    g.drawString(TIEN_DINH_DANG.format(vals[i]), x, coSoY - bh - 6);
                    g.setFont(UngDungPhongChu.NHO);
                    g.drawString(cacNhan[i], x, coSoY + 18);
                }
                g.dispose();
            }
        };
        pnlThuNganQuanLyPhongKhamKhung3.setBackground(Color.WHITE);
        return pnlThuNganQuanLyPhongKhamKhung3;
    }

    // Tải thống kê
    private void loadThuNganTongQuanPhongKham() {
        int theHe = ++taiTheHe;
        LocalDateTime tu = parseDt(txtThuNganQuanLyPhongKhamTuTruong.getText(), LocalDate.now().minusDays(30).atStartOfDay());
        LocalDateTime to = parseDt(txtThuNganQuanLyPhongKhamDenTruong.getText(), LocalDate.now().atTime(23, 59, 59));
        var nguCanh = KhamBenhPhienNguCanh.current();
        int maCoSo = nguCanh == null ? 1 : nguCanh.idCoSo();

        new SwingWorker<ClinicSummaryStats, Void>() {
            @Override protected ClinicSummaryStats doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BaoCaoDoanhThuHandler(congDoc)).getTongHopKhamBenhVien(maCoSo, tu, to);
            }

            @Override protected void done() {
                if (theHe != taiTheHe || !isDisplayable()) return;
                try {
                    moiNhatThongKe = get();
                    lblThuNganQuanLyPhongKhamGiaTriLuotKham.setText(TIEN_DINH_DANG.format(moiNhatThongKe.soLuotKham()));
                    lblThuNganQuanLyPhongKhamGiaTriTongPhienBan.setText(TIEN_DINH_DANG.format(moiNhatThongKe.tongDoanhThu()));
                    lblThuNganQuanLyPhongKhamGiaTriKhamPhienBan.setText(TIEN_DINH_DANG.format(moiNhatThongKe.doanhThuKham()));
                    lblThuNganQuanLyPhongKhamGiaTriXetNghiemPhienBan.setText(TIEN_DINH_DANG.format(moiNhatThongKe.doanhThuXetNghiem()));
                    lblThuNganQuanLyPhongKhamGiaTriChanDoanHinhAnhPhienBan.setText(TIEN_DINH_DANG.format(moiNhatThongKe.doanhThuCDHA()));
                    lblThuNganQuanLyPhongKhamGiaTriBanLeThuoc.setText(TIEN_DINH_DANG.format(moiNhatThongKe.doanhThuBanLeThuoc()));
                    lblThuNganQuanLyPhongKhamGiaTriDaThu.setText(TIEN_DINH_DANG.format(moiNhatThongKe.tongSoTienDaThu()));
                    lblThuNganQuanLyPhongKhamGiaTriDichVuGiamGia.setText(TIEN_DINH_DANG.format(moiNhatThongKe.giamGiaDichVu()));
                    lblThuNganQuanLyPhongKhamGiaTriHoaDonGiamGia.setText(TIEN_DINH_DANG.format(moiNhatThongKe.giamGiaHoaDon()));
                    pnlThuNganQuanLyPhongKhamNoiDung.repaint();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(QuanLyPhongKhamManHinh.this,
                            "Không tải được thống kê phòng khám: " + ex.getMessage(),
                            "Quản Lý Phòng Khám", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Xuất tóm tắt file CSV
    private void issueThuNganTongQuanPhongKhamCsv() {
        JFileChooser fchThuNganQuanLyPhongKhamBoChon = new JFileChooser();
        fchThuNganQuanLyPhongKhamBoChon.setSelectedFile(new File("quan-ly-phong-kham.csv"));
        if (fchThuNganQuanLyPhongKhamBoChon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        List<String[]> cacDong = List.of(
                new String[]{"Chỉ tiêu", "Giá trị"},
                new String[]{"Số lượt khám", TIEN_DINH_DANG.format(moiNhatThongKe.soLuotKham())},
                new String[]{"Tổng doanh thu", TIEN_DINH_DANG.format(moiNhatThongKe.tongDoanhThu())},
                new String[]{"Tổng doanh thu khám", TIEN_DINH_DANG.format(moiNhatThongKe.doanhThuKham())},
                new String[]{"Tổng doanh thu - Xét nghiệm", TIEN_DINH_DANG.format(moiNhatThongKe.doanhThuXetNghiem())},
                new String[]{"Tổng doanh thu - CDHA", TIEN_DINH_DANG.format(moiNhatThongKe.doanhThuCDHA())},
                new String[]{"Tổng doanh thu - Thuốc bán lẻ", TIEN_DINH_DANG.format(moiNhatThongKe.doanhThuBanLeThuoc())},
                new String[]{"Tổng tiền đã thu", TIEN_DINH_DANG.format(moiNhatThongKe.tongSoTienDaThu())},
                new String[]{"Tổng miễn giảm dịch vụ", TIEN_DINH_DANG.format(moiNhatThongKe.giamGiaDichVu())},
                new String[]{"Tổng miễn giảm theo phiếu", TIEN_DINH_DANG.format(moiNhatThongKe.giamGiaHoaDon())}
        );
        try (var boGhi = new OutputStreamWriter(new FileOutputStream(fchThuNganQuanLyPhongKhamBoChon.getSelectedFile()), StandardCharsets.UTF_8)) {
            boGhi.write('\ufeff');
            for (String[] r : cacDong) {
                boGhi.write('"' + r[0] + "\",\"" + r[1] + "\"\r\n");
            }
            JOptionPane.showMessageDialog(this, "Đã xuất báo cáo CSV.", "Quản Lý Phòng Khám", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Không ghi được tệp CSV.", "Quản Lý Phòng Khám", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Xử lý chỉ số hiệu suất tile
    private static JPanel kpiTile(String title, JLabel lblThuNganQuanLyPhongKhamGiaTriNhan) {
        JPanel pnlThuNganQuanLyPhongKhamOGach = new JPanel(new BorderLayout());
        pnlThuNganQuanLyPhongKhamOGach.setBackground(O_GACH_XANH_DUONG);
        pnlThuNganQuanLyPhongKhamOGach.setPreferredSize(new Dimension(220, 145));
        pnlThuNganQuanLyPhongKhamOGach.setBorder(new EmptyBorder(10, 14, 14, 14));

        JLabel lblThuNganQuanLyPhongKhamTieuDeNhan = new JLabel(title);
        lblThuNganQuanLyPhongKhamTieuDeNhan.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        lblThuNganQuanLyPhongKhamTieuDeNhan.setForeground(Color.WHITE);
        pnlThuNganQuanLyPhongKhamOGach.add(lblThuNganQuanLyPhongKhamTieuDeNhan, BorderLayout.NORTH);
        pnlThuNganQuanLyPhongKhamOGach.add(lblThuNganQuanLyPhongKhamGiaTriNhan, BorderLayout.CENTER);
        return pnlThuNganQuanLyPhongKhamOGach;
    }

    // Xử lý tile giá trị nhãn
    private static JLabel tileValueLabel() {
        JLabel lblThuNganQuanLyPhongKham0 = new JLabel("0", SwingConstants.CENTER);
        lblThuNganQuanLyPhongKham0.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 32));
        lblThuNganQuanLyPhongKham0.setForeground(Color.WHITE);
        return lblThuNganQuanLyPhongKham0;
    }

    // Xử lý trống slot
    private static JPanel emptySlot() {
        JPanel pnlThuNganQuanLyPhongKhamKhung2 = new JPanel();
        pnlThuNganQuanLyPhongKhamKhung2.setOpaque(false);
        return pnlThuNganQuanLyPhongKhamKhung2;
    }

    // Xử lý thanh công cụ nút
    private static JButton toolbarBtn(String text, Icon icon) {
        JButton btnThuNganQuanLyPhongKhamThaoTac2 = new JButton(text, icon);
        btnThuNganQuanLyPhongKhamThaoTac2.setFont(UngDungPhongChu.THAN);
        btnThuNganQuanLyPhongKhamThaoTac2.setFocusPainted(false);
        btnThuNganQuanLyPhongKhamThaoTac2.setContentAreaFilled(false);
        btnThuNganQuanLyPhongKhamThaoTac2.setBorder(new EmptyBorder(4, 8, 4, 8));
        btnThuNganQuanLyPhongKhamThaoTac2.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btnThuNganQuanLyPhongKhamThaoTac2;
    }

    // Phân tích dt
    private static LocalDateTime parseDt(String text, LocalDateTime fallback) {
        try { return LocalDateTime.parse(text == null ? "" : text.trim(), DAU_VAO_DINH_DANG); }
        catch (DateTimeParseException ex) { return fallback; }
    }

    // Xử lý báo cáo biểu tượng
    private static Icon reportIcon(int size) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.translate(x, y);
                g.setColor(new Color(90, 150, 210));
                g.fillRoundRect(2, 6, size - 4, size - 9, 3, 3);
                g.setColor(Color.WHITE);
                g.fillRect(5, 2, size - 10, 6);
                g.fillRect(5, 11, size - 10, 7);
                g.dispose();
            }
        };
    }

    // Xử lý rev biểu tượng
    private static Icon revIcon(int size) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.translate(x, y);
                g.setColor(Color.WHITE);
                g.fillRect(3, 2, size - 6, size - 4);
                g.setColor(new Color(80, 95, 115));
                g.drawRect(3, 2, size - 6, size - 4);
                g.setColor(new Color(195, 45, 45));
                g.fillRect(6, 6, 4, 4);
                g.dispose();
            }
        };
    }

    // Xử lý biểu đồ biểu tượng
    private static Icon chartIcon(int size) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.translate(x, y);
                g.setColor(new Color(40, 150, 90));
                g.fillRect(2, 10, 4, 8);
                g.setColor(new Color(230, 145, 30));
                g.fillRect(8, 6, 4, 12);
                g.setColor(new Color(45, 115, 200));
                g.fillRect(14, 3, 4, 15);
                g.dispose();
            }
        };
    }

    // Tìm kiếm biểu tượng
    private static Icon searchIcon(int size) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.translate(x, y);
                g.setColor(new Color(65, 135, 195));
                g.setStroke(new BasicStroke(2f));
                g.drawOval(2, 2, size - 9, size - 9);
                g.drawLine(size - 8, size - 8, size - 2, size - 2);
                g.dispose();
            }
        };
    }
}
