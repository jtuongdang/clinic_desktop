package vn.clinicmanagement.desktop.modules.billing.dialogs;

import vn.clinicmanagement.application.billing.handler.BaoCaoDoanhThuHandler;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository.ReceiptReportRow;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.print.PrinterException;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.DecimalFormat;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Màn hình Danh Sách Phiếu Thu kết nối CSDL (dbo.PhieuThu, dbo.HoaDon). */
public final class DanhSachPhieuThuKhung extends JPanel {

    private static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DecimalFormat TIEN_DINH_DANG = new DecimalFormat("#,##0");
    private static final String[] CAC_COT = {
            "STT", "Mã phiếu thu", "Ngày thu", "Bệnh nhân", "Đối tượng", "Khoa / Phòng",
            "Số tiền thu", "Miễn giảm", "Tạm ứng", "Hoàn trả", "Phương thức", "Sổ thu", "Người thu", "Trạng thái"
    };

    private final IBaoCaoDoanhThuVienPhiRepository congDoc;
    private final JTextField txtThuNganDanhSachPhieuThuTu = new JTextField(12);
    private final JTextField txtThuNganDanhSachPhieuThuDen = new JTextField(12);
    private final JTextField txtThuNganDanhSachPhieuThuTimKiem = new JTextField(16);
    private final DefaultTableModel moHinhThanhVien;
    private final JTable tblThuNganDanhSachPhieuThu;
    private final JLabel lblThuNganDanhSachPhieuThuDangTaiDuLieu = new JLabel("Đang tải dữ liệu...");
    private final JLabel lblThuNganDanhSachPhieuThuTongHop = new JLabel("");
    private List<ReceiptReportRow> cacDongDaTai = List.of();

    public DanhSachPhieuThuKhung(IBaoCaoDoanhThuVienPhiRepository readPort, LocalDateTime initialFrom, LocalDateTime initialTo) {
        this.congDoc = readPort;
        setLayout(new BorderLayout(0, 8));
        setBackground(Color.WHITE);
        setBorder(new EmptyBorder(10, 12, 10, 12));
        setPreferredSize(new Dimension(1180, 640));

        LocalDate homNay = LocalDate.now();
        txtThuNganDanhSachPhieuThuTu.setText((initialFrom != null ? initialFrom : homNay.atStartOfDay()).format(DINH_DANG_NGAY_GIO));
        txtThuNganDanhSachPhieuThuDen.setText((initialTo != null ? initialTo : LocalDateTime.of(homNay, LocalTime.of(23, 59))).format(DINH_DANG_NGAY_GIO));

        add(buildToolbar(), BorderLayout.NORTH);

        moHinhThanhVien = new DefaultTableModel(CAC_COT, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblThuNganDanhSachPhieuThu = new JTable(moHinhThanhVien);
        tblThuNganDanhSachPhieuThu.setFont(UngDungPhongChu.THAN);
        tblThuNganDanhSachPhieuThu.setRowHeight(24);
        tblThuNganDanhSachPhieuThu.setAutoCreateRowSorter(true);
        tblThuNganDanhSachPhieuThu.setGridColor(new Color(224, 230, 236));
        tblThuNganDanhSachPhieuThu.setSelectionBackground(new Color(214, 234, 255));
        tblThuNganDanhSachPhieuThu.setSelectionForeground(Color.BLACK);
        tblThuNganDanhSachPhieuThu.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        tblThuNganDanhSachPhieuThu.getTableHeader().setBackground(new Color(238, 243, 249));
        tblThuNganDanhSachPhieuThu.setDefaultRenderer(Object.class, new ReceiptCellRenderer());

        JScrollPane scrThuNganDanhSachPhieuThuCuon = new JScrollPane(tblThuNganDanhSachPhieuThu);
        scrThuNganDanhSachPhieuThuCuon.setBorder(new LineBorder(new Color(189, 202, 215)));
        add(scrThuNganDanhSachPhieuThuCuon, BorderLayout.CENTER);

        JPanel pnlThuNganDanhSachPhieuThuChanTrang = new JPanel(new BorderLayout(8, 0));
        pnlThuNganDanhSachPhieuThuChanTrang.setOpaque(false);
        lblThuNganDanhSachPhieuThuDangTaiDuLieu.setFont(UngDungPhongChu.THAN);
        lblThuNganDanhSachPhieuThuDangTaiDuLieu.setForeground(new Color(75, 90, 106));
        lblThuNganDanhSachPhieuThuTongHop.setFont(UngDungPhongChu.THAN_DAM);
        lblThuNganDanhSachPhieuThuTongHop.setForeground(new Color(10, 86, 179));
        pnlThuNganDanhSachPhieuThuChanTrang.add(lblThuNganDanhSachPhieuThuDangTaiDuLieu, BorderLayout.WEST);
        pnlThuNganDanhSachPhieuThuChanTrang.add(lblThuNganDanhSachPhieuThuTongHop, BorderLayout.EAST);
        add(pnlThuNganDanhSachPhieuThuChanTrang, BorderLayout.SOUTH);

        loadThuNganDanhSachPhieuThu();
    }

    // Lấy bảng
    public JTable getTable() {
        return tblThuNganDanhSachPhieuThu;
    }

    // Lấy lbl totals
    public JLabel getLblTotals() {
        return lblThuNganDanhSachPhieuThuTongHop;
    }

    // Dựng thanh công cụ
    private JPanel buildToolbar() {
        JPanel pnlThuNganDanhSachPhieuThuKhung = new JPanel(new BorderLayout(8, 6));
        pnlThuNganDanhSachPhieuThuKhung.setOpaque(false);

        JLabel lblThuNganDanhSachPhieuThuPhi = new JLabel("DANH SÁCH PHIẾU THU VIỆN PHÍ");
        lblThuNganDanhSachPhieuThuPhi.setFont(UngDungPhongChu.THAN_DAM.deriveFont(15f));
        lblThuNganDanhSachPhieuThuPhi.setForeground(new Color(10, 86, 179));
        pnlThuNganDanhSachPhieuThuKhung.add(lblThuNganDanhSachPhieuThuPhi, BorderLayout.NORTH);

        JPanel pnlThuNganDanhSachPhieuThuDieuKhien = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pnlThuNganDanhSachPhieuThuDieuKhien.setOpaque(false);
        pnlThuNganDanhSachPhieuThuDieuKhien.add(new JLabel("Từ ngày:"));
        pnlThuNganDanhSachPhieuThuDieuKhien.add(txtThuNganDanhSachPhieuThuTu);
        pnlThuNganDanhSachPhieuThuDieuKhien.add(new JLabel("Đến ngày:"));
        pnlThuNganDanhSachPhieuThuDieuKhien.add(txtThuNganDanhSachPhieuThuDen);
        pnlThuNganDanhSachPhieuThuDieuKhien.add(new JLabel("Tìm:"));
        pnlThuNganDanhSachPhieuThuDieuKhien.add(txtThuNganDanhSachPhieuThuTimKiem);

        JButton btnThuNganDanhSachPhieuThuTimTaiLai = actionBtn("Tìm / Tải lại");
        JButton btnThuNganDanhSachPhieuThuTrong = actionBtn("In");
        JButton btnThuNganDanhSachPhieuThuXuatCSV = actionBtn("Xuất CSV");
        btnThuNganDanhSachPhieuThuTimTaiLai.addActionListener(e -> loadThuNganDanhSachPhieuThu());
        txtThuNganDanhSachPhieuThuTimKiem.addActionListener(e -> locThuNganDanhSachPhieuThuTheoTuKhoa());
        btnThuNganDanhSachPhieuThuTrong.addActionListener(e -> printThuNganDanhSachPhieuThu());
        btnThuNganDanhSachPhieuThuXuatCSV.addActionListener(e -> issueThuNganDanhSachPhieuThuCsv());

        pnlThuNganDanhSachPhieuThuDieuKhien.add(btnThuNganDanhSachPhieuThuTimTaiLai);
        pnlThuNganDanhSachPhieuThuDieuKhien.add(btnThuNganDanhSachPhieuThuTrong);
        pnlThuNganDanhSachPhieuThuDieuKhien.add(btnThuNganDanhSachPhieuThuXuatCSV);
        pnlThuNganDanhSachPhieuThuKhung.add(pnlThuNganDanhSachPhieuThuDieuKhien, BorderLayout.CENTER);
        return pnlThuNganDanhSachPhieuThuKhung;
    }

    // Tải dữ liệu từ hệ thống lên giao diện
    public void loadThuNganDanhSachPhieuThu() {
        var auth = KhamBenhPhienNguCanh.current();
        if (congDoc == null || auth == null) {
            lblThuNganDanhSachPhieuThuDangTaiDuLieu.setText("Cần phiên đăng nhập và kết nối CSDL để tải danh sách phiếu thu.");
            return;
        }
        LocalDateTime tu;
        LocalDateTime to;
        try {
            tu = LocalDateTime.parse(txtThuNganDanhSachPhieuThuTu.getText().trim(), DINH_DANG_NGAY_GIO);
            to = LocalDateTime.parse(txtThuNganDanhSachPhieuThuDen.getText().trim(), DINH_DANG_NGAY_GIO).plusMinutes(1);
            if (!tu.isBefore(to)) throw new IllegalArgumentException();
        } catch (Exception ex) {
            if (isShowing()) {
                JOptionPane.showMessageDialog(this, "Ngày phải có dạng HH:mm dd/MM/yyyy và Từ ngày phải trước Đến ngày.",
                        "Kiểm tra ngày", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }

        lblThuNganDanhSachPhieuThuDangTaiDuLieu.setText("Đang tải phiếu thu từ CSDL...");
        lblThuNganDanhSachPhieuThuTongHop.setText("");
        new SwingWorker<List<ReceiptReportRow>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<ReceiptReportRow> doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BaoCaoDoanhThuHandler(congDoc)).getBaoCaoPhieuThu(auth.idCoSo(), true, 0, tu, to, 0);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    cacDongDaTai = get();
                    locThuNganDanhSachPhieuThuTheoTuKhoa();
                } catch (Exception ex) {
                    lblThuNganDanhSachPhieuThuDangTaiDuLieu.setText("Không thể tải phiếu thu từ CSDL: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Áp dụng từ khóa bộ lọc
    private void locThuNganDanhSachPhieuThuTheoTuKhoa() {
        String kw = txtThuNganDanhSachPhieuThuTimKiem.getText().trim().toLowerCase(Locale.ROOT);
        moHinhThanhVien.setRowCount(0);
        int stt = 1;
        BigDecimal soTienTong = BigDecimal.ZERO;
        BigDecimal tongGiamGia = BigDecimal.ZERO;
        BigDecimal tongHoanTra = BigDecimal.ZERO;

        for (ReceiptReportRow r : cacDongDaTai) {
            String vanBanTimKiem = (Objects.toString(r.maPhieuThu(), "") + " "
                    + Objects.toString(r.tenBenhNhan(), "") + " "
                    + Objects.toString(r.tenThuNgan(), "") + " "
                    + Objects.toString(r.soPhieuThu(), "")).toLowerCase(Locale.ROOT);
            if (!kw.isBlank() && !vanBanTimKiem.contains(kw)) continue;

            BigDecimal soTien = safe(r.soTien());
            BigDecimal giamGia = safe(r.soTienGiamGia());
            BigDecimal adv = safe(r.soTienTamUng());
            BigDecimal ref = safe(r.soTienHoanTien());
            soTienTong = soTienTong.add(soTien);
            tongGiamGia = tongGiamGia.add(giamGia);
            tongHoanTra = tongHoanTra.add(ref);

            String khoaPhong = (Objects.toString(r.khoa(), "") + " " + Objects.toString(r.phong(), "")).trim();
            moHinhThanhVien.addRow(new Object[]{
                    stt++,
                    r.maPhieuThu(),
                    r.thoiDiemPhieuThu() != null ? r.thoiDiemPhieuThu().format(DINH_DANG_NGAY_GIO) : "",
                    r.tenBenhNhan(),
                    r.loaiDoiTuong(),
                    khoaPhong,
                    TIEN_DINH_DANG.format(soTien),
                    TIEN_DINH_DANG.format(giamGia),
                    TIEN_DINH_DANG.format(adv),
                    TIEN_DINH_DANG.format(ref),
                    r.phuongThucThanhToan(),
                    r.soPhieuThu(),
                    r.tenThuNgan(),
                    r.daChot() ? "Đã chốt" : "Đang mở"
            });
        }

        lblThuNganDanhSachPhieuThuDangTaiDuLieu.setText("Số phiếu thu: " + moHinhThanhVien.getRowCount());
        lblThuNganDanhSachPhieuThuTongHop.setText("Tổng thu: " + TIEN_DINH_DANG.format(soTienTong) + " đ   |   Miễn giảm: "
                + TIEN_DINH_DANG.format(tongGiamGia) + " đ   |   Hoàn trả: " + TIEN_DINH_DANG.format(tongHoanTra) + " đ");
    }

    // In bảng
    private void printThuNganDanhSachPhieuThu() {
        if (GraphicsEnvironment.isHeadless()) return;
        try {
            tblThuNganDanhSachPhieuThu.print(JTable.PrintMode.FIT_WIDTH, new MessageFormat("DANH SÁCH PHIẾU THU VIỆN PHÍ"), new MessageFormat("Trang {0}"));
        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(this, "Không thể in: " + ex.getMessage(), "Lỗi In", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Xuất file CSV
    private void issueThuNganDanhSachPhieuThuCsv() {
        if (GraphicsEnvironment.isHeadless()) return;
        JFileChooser fchThuNganDanhSachPhieuThuBoChon = new JFileChooser();
        fchThuNganDanhSachPhieuThuBoChon.setSelectedFile(new File("danh-sach-phieu-thu.csv"));
        if (fchThuNganDanhSachPhieuThuBoChon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try (var boGhi = Files.newBufferedWriter(fchThuNganDanhSachPhieuThuBoChon.getSelectedFile().toPath(), StandardCharsets.UTF_8)) {
            boGhi.write('\ufeff');
            for (int dong = -1; dong < tblThuNganDanhSachPhieuThu.getRowCount(); dong++) {
                for (int col = 0; col < tblThuNganDanhSachPhieuThu.getColumnCount(); col++) {
                    if (col > 0) boGhi.write(',');
                    String val = Objects.toString(dong < 0 ? tblThuNganDanhSachPhieuThu.getColumnModel().getColumn(col).getHeaderValue() : tblThuNganDanhSachPhieuThu.getValueAt(dong, col), "");
                    if (val.startsWith("=") || val.startsWith("+") || val.startsWith("-") || val.startsWith("@")) val = "'" + val;
                    boGhi.write("\"" + val.replace("\"", "\"\"") + "\"");
                }
                boGhi.newLine();
            }
            lblThuNganDanhSachPhieuThuDangTaiDuLieu.setText("Đã xuất CSV thành công.");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Không thể xuất CSV: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Lấy giá trị an toàn
    private static BigDecimal safe(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    // Xử lý thao tác nút
    private static JButton actionBtn(String text) {
        JButton btnThuNganDanhSachPhieuThuThaoTac = new JButton(text);
        btnThuNganDanhSachPhieuThuThaoTac.setFont(UngDungPhongChu.THAN_DAM);
        btnThuNganDanhSachPhieuThuThaoTac.setBackground(new Color(242, 246, 250));
        btnThuNganDanhSachPhieuThuThaoTac.setFocusPainted(false);
        btnThuNganDanhSachPhieuThuThaoTac.setBorder(BorderFactory.createCompoundBorder(new LineBorder(new Color(175, 192, 210)), new EmptyBorder(4, 10, 4, 10)));
        return btnThuNganDanhSachPhieuThuThaoTac;
    }

    private static final class ReceiptCellRenderer extends DefaultTableCellRenderer {
        // Hiển thị nội dung từng ô trong bảng
        @Override
        public Component getTableCellRendererComponent(JTable tblThuNganDanhSachPhieuThuDanhSach, Object val, boolean sel, boolean foc, int r, int c) {
            Component comp = super.getTableCellRendererComponent(tblThuNganDanhSachPhieuThuDanhSach, val, sel, foc, r, c);
            setHorizontalAlignment(c == 0 ? SwingConstants.CENTER : (c >= 6 && c <= 9 ? SwingConstants.RIGHT : SwingConstants.LEFT));
            setBorder(new EmptyBorder(0, 6, 0, 6));
            return comp;
        }
    }
}
