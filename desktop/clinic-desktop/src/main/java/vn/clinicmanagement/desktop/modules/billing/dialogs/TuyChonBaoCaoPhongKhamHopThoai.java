package vn.clinicmanagement.desktop.modules.billing.dialogs;

import vn.clinicmanagement.application.billing.handler.BaoCaoDoanhThuHandler;
import vn.clinicmanagement.desktop.modules.print.thungan.doanhthu.BaoCaoDoanhThuPhongKhamInHopThoai;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;

/**
 * Hộp thoại "JTuongTech - Tùy Chọn Báo Cáo" mở khi bấm Báo Cáo -> Báo Cáo Doanh Thu Theo Phòng Khám.
 * Kết nối trực tiếp dữ liệu thật từ LuotKham, PhongKham, Khoa, HoaDon, ChiTietHoaDon trong clinicDb.
 */
public final class TuyChonBaoCaoPhongKhamHopThoai extends JDialog {
    private static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final Color LIEN_KET_XANH_DUONG = new Color(0, 78, 178);

    private final IBaoCaoDoanhThuVienPhiRepository congDoc;

    final JRadioButton rdoThuNganTuyChonBaoCaoTuNgay = new JRadioButton("Từ ngày", true);
    final JTextField txtThuNganTuyChonBaoCaoTuTruong = new JTextField();
    final JTextField txtThuNganTuyChonBaoCaoDenTruong = new JTextField();

    final JRadioButton rdoThuNganTuyChonBaoCaoThang = new JRadioButton("Tháng");
    final JComboBox<String> cmpThuNganTuyChonBaoCaoThangHopChon = new JComboBox<>();
    final JComboBox<String> cmpThuNganTuyChonBaoCaoThangNamHopChon = new JComboBox<>();

    final JRadioButton rdoThuNganTuyChonBaoCaoQuy = new JRadioButton("Quý");
    final JComboBox<String> cmpThuNganTuyChonBaoCaoQuyHopChon = new JComboBox<>(new String[]{"Quý I", "Quý II", "Quý III", "Quý IV"});
    final JComboBox<String> cmpThuNganTuyChonBaoCaoQuyNamHopChon = new JComboBox<>();

    final JRadioButton rdoThuNganTuyChonBaoCaoKhongNhomDuLieu = new JRadioButton("Không nhóm dữ liệu", true);
    final JRadioButton rdoThuNganTuyChonBaoCaoNhomTheoNgay = new JRadioButton("Nhóm theo ngày");

    final JCheckBox chkThuNganTuyChonBaoCaoChiTietBenhNhan = new JCheckBox("Chi tiết bệnh nhân");
    final JCheckBox chkThuNganTuyChonBaoCaoChiTietDichVu = new JCheckBox("Chi tiết dịch vụ");
    final JCheckBox chkThuNganTuyChonBaoCaoChiTrongDichVuDa = new JCheckBox("Chỉ in dịch vụ đã thu tiền");

    private Integer daChonMaPhong = null;
    private String daChonTenPhong = "";
    private final JLabel lblThuNganTuyChonBaoCaoLocPhongKham = new JLabel("<html><u>Lọc phòng khám</u></html>");

    public TuyChonBaoCaoPhongKhamHopThoai(Window owner, IBaoCaoDoanhThuVienPhiRepository readPort,
                                           String initialFrom, String initialTo) {
        super(owner, buildWindowTitle(), ModalityType.APPLICATION_MODAL);
        this.congDoc = readPort;

        for (int m = 1; m <= 12; m++) cmpThuNganTuyChonBaoCaoThangHopChon.addItem("Tháng " + m);
        int hienTaiNam = LocalDate.now().getYear();
        for (int y = hienTaiNam - 5; y <= hienTaiNam + 2; y++) {
            cmpThuNganTuyChonBaoCaoThangNamHopChon.addItem("Năm " + y);
            cmpThuNganTuyChonBaoCaoQuyNamHopChon.addItem("Năm " + y);
        }
        cmpThuNganTuyChonBaoCaoThangHopChon.setSelectedIndex(LocalDate.now().getMonthValue() - 1);
        cmpThuNganTuyChonBaoCaoThangNamHopChon.setSelectedItem("Năm " + hienTaiNam);
        cmpThuNganTuyChonBaoCaoQuyNamHopChon.setSelectedItem("Năm " + hienTaiNam);
        cmpThuNganTuyChonBaoCaoQuyHopChon.setSelectedIndex((LocalDate.now().getMonthValue() - 1) / 3);

        txtThuNganTuyChonBaoCaoTuTruong.setText(initialFrom != null && !initialFrom.isBlank()
                ? initialFrom : "00:00 " + LocalDate.now().minusDays(30).format(NGAY_DINH_DANG));
        txtThuNganTuyChonBaoCaoDenTruong.setText(initialTo != null && !initialTo.isBlank()
                ? initialTo : "23:59 " + LocalDate.now().format(NGAY_DINH_DANG));

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(0, 6));
        getContentPane().setBackground(new Color(245, 245, 245));

        JLabel lblThuNganTuyChonBaoCaoTuyChon = new JLabel(("Tùy chọn — " + BaoCaoDoanhThuPhongKhamInHopThoai.TIEU_DE).toUpperCase(java.util.Locale.ROOT));
        lblThuNganTuyChonBaoCaoTuyChon.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        lblThuNganTuyChonBaoCaoTuyChon.setForeground(new Color(180, 0, 0));
        lblThuNganTuyChonBaoCaoTuyChon.setBorder(new EmptyBorder(10, 14, 2, 14));
        add(lblThuNganTuyChonBaoCaoTuyChon, BorderLayout.NORTH);

        JPanel pnlThuNganTuyChonBaoCaoThan = new JPanel();
        pnlThuNganTuyChonBaoCaoThan.setLayout(new BoxLayout(pnlThuNganTuyChonBaoCaoThan, BoxLayout.Y_AXIS));
        pnlThuNganTuyChonBaoCaoThan.setOpaque(false);
        pnlThuNganTuyChonBaoCaoThan.setBorder(new EmptyBorder(0, 12, 4, 12));
        pnlThuNganTuyChonBaoCaoThan.add(buildTimePanel());
        pnlThuNganTuyChonBaoCaoThan.add(Box.createVerticalStrut(6));
        pnlThuNganTuyChonBaoCaoThan.add(buildOptionsPanel());
        add(pnlThuNganTuyChonBaoCaoThan, BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        pack();
        setMinimumSize(new Dimension(690, 390));
        setLocationRelativeTo(owner);
    }

    // Dựng thời gian khung
    private JPanel buildTimePanel() {
        JPanel pnlThuNganTuyChonBaoCaoKhung = new JPanel(new GridBagLayout());
        pnlThuNganTuyChonBaoCaoKhung.setOpaque(false);
        pnlThuNganTuyChonBaoCaoKhung.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(195, 198, 204)),
                "Thời gian lấy báo cáo", TitledBorder.LEFT, TitledBorder.TOP,
                UngDungPhongChu.NHO, Color.DARK_GRAY));

        ButtonGroup tg = new ButtonGroup();
        tg.add(rdoThuNganTuyChonBaoCaoTuNgay);
        tg.add(rdoThuNganTuyChonBaoCaoThang);
        tg.add(rdoThuNganTuyChonBaoCaoQuy);
        for (JComponent cmpThuNganTuyChonBaoCaoThanhPhan : List.of(rdoThuNganTuyChonBaoCaoTuNgay, rdoThuNganTuyChonBaoCaoThang, rdoThuNganTuyChonBaoCaoQuy)) {
            cmpThuNganTuyChonBaoCaoThanhPhan.setOpaque(false);
            cmpThuNganTuyChonBaoCaoThanhPhan.setFont(UngDungPhongChu.THAN);
        }
        for (JComboBox<?> cboThuNganTuyChonBaoCaoLuaChon : List.of(cmpThuNganTuyChonBaoCaoThangHopChon, cmpThuNganTuyChonBaoCaoThangNamHopChon, cmpThuNganTuyChonBaoCaoQuyHopChon, cmpThuNganTuyChonBaoCaoQuyNamHopChon)) {
            cboThuNganTuyChonBaoCaoLuaChon.setFont(UngDungPhongChu.THAN);
            cboThuNganTuyChonBaoCaoLuaChon.setPreferredSize(new Dimension(145, 23));
        }
        txtThuNganTuyChonBaoCaoTuTruong.setFont(UngDungPhongChu.THAN);
        txtThuNganTuyChonBaoCaoTuTruong.setPreferredSize(new Dimension(145, 23));
        txtThuNganTuyChonBaoCaoDenTruong.setFont(UngDungPhongChu.THAN);
        txtThuNganTuyChonBaoCaoDenTruong.setPreferredSize(new Dimension(145, 23));

        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(3, 6, 3, 6);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;

        // Row 0
        gc.gridy = 0; gc.gridx = 0; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung.add(rdoThuNganTuyChonBaoCaoTuNgay, gc);
        gc.gridx = 1; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung.add(txtThuNganTuyChonBaoCaoTuTruong, gc);
        gc.gridx = 2; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung.add(lbl("Đến ngày"), gc);
        gc.gridx = 3; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung.add(txtThuNganTuyChonBaoCaoDenTruong, gc);
        gc.gridx = 4; gc.weightx = 0.15; pnlThuNganTuyChonBaoCaoKhung.add(quickLink("Trong Ngày", () -> setRangeDays(0, 0)), gc);
        gc.gridx = 5; gc.weightx = 0.15; pnlThuNganTuyChonBaoCaoKhung.add(quickLink("Hôm Qua", () -> setRangeDays(-1, -1)), gc);

        // Row 1
        gc.gridy = 1; gc.gridx = 0; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung.add(rdoThuNganTuyChonBaoCaoThang, gc);
        gc.gridx = 1; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung.add(cmpThuNganTuyChonBaoCaoThangHopChon, gc);
        gc.gridx = 2; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung.add(lbl("Năm"), gc);
        gc.gridx = 3; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung.add(cmpThuNganTuyChonBaoCaoThangNamHopChon, gc);
        gc.gridx = 4; gc.weightx = 0.15; pnlThuNganTuyChonBaoCaoKhung.add(quickLink("Trong Tuần", () -> {
            LocalDate hienTai = LocalDate.now();
            setRange(hienTai.with(DayOfWeek.MONDAY), hienTai);
        }), gc);
        gc.gridx = 5; gc.weightx = 0.15; pnlThuNganTuyChonBaoCaoKhung.add(quickLink("7 Ngày Gần Đây", () -> setRangeDays(-6, 0)), gc);

        // Row 2
        gc.gridy = 2; gc.gridx = 0; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung.add(rdoThuNganTuyChonBaoCaoQuy, gc);
        gc.gridx = 1; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung.add(cmpThuNganTuyChonBaoCaoQuyHopChon, gc);
        gc.gridx = 2; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung.add(lbl("Năm"), gc);
        gc.gridx = 3; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung.add(cmpThuNganTuyChonBaoCaoQuyNamHopChon, gc);
        gc.gridx = 4; gc.weightx = 0.15; pnlThuNganTuyChonBaoCaoKhung.add(quickLink("Trong Tháng", () -> {
            LocalDate hienTai = LocalDate.now();
            setRange(hienTai.withDayOfMonth(1), hienTai);
        }), gc);
        gc.gridx = 5; gc.weightx = 0.15; pnlThuNganTuyChonBaoCaoKhung.add(quickLink("30 Ngày Gần Đây", () -> setRangeDays(-29, 0)), gc);

        return pnlThuNganTuyChonBaoCaoKhung;
    }

    // Dựng các tùy chọn khung
    private JPanel buildOptionsPanel() {
        JPanel pnlThuNganTuyChonBaoCaoKhung2 = new JPanel(new GridBagLayout());
        pnlThuNganTuyChonBaoCaoKhung2.setOpaque(false);
        pnlThuNganTuyChonBaoCaoKhung2.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(195, 198, 204)),
                "Tùy chọn", TitledBorder.LEFT, TitledBorder.TOP,
                UngDungPhongChu.NHO, Color.DARK_GRAY));

        ButtonGroup grp = new ButtonGroup();
        grp.add(rdoThuNganTuyChonBaoCaoKhongNhomDuLieu);
        grp.add(rdoThuNganTuyChonBaoCaoNhomTheoNgay);

        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 10, 4, 16);
        gc.anchor = GridBagConstraints.WEST;

        gc.gridy = 0; gc.gridx = 0; pnlThuNganTuyChonBaoCaoKhung2.add(style(rdoThuNganTuyChonBaoCaoKhongNhomDuLieu), gc);
        gc.gridx = 1; pnlThuNganTuyChonBaoCaoKhung2.add(style(rdoThuNganTuyChonBaoCaoNhomTheoNgay), gc);

        gc.gridy = 1; gc.gridx = 0; pnlThuNganTuyChonBaoCaoKhung2.add(style(chkThuNganTuyChonBaoCaoChiTietBenhNhan), gc);
        gc.gridx = 1; pnlThuNganTuyChonBaoCaoKhung2.add(style(chkThuNganTuyChonBaoCaoChiTietDichVu), gc);
        gc.gridx = 2; gc.weightx = 1.0; pnlThuNganTuyChonBaoCaoKhung2.add(style(chkThuNganTuyChonBaoCaoChiTrongDichVuDa), gc);

        lblThuNganTuyChonBaoCaoLocPhongKham.setFont(UngDungPhongChu.THAN);
        lblThuNganTuyChonBaoCaoLocPhongKham.setForeground(LIEN_KET_XANH_DUONG);
        lblThuNganTuyChonBaoCaoLocPhongKham.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblThuNganTuyChonBaoCaoLocPhongKham.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { pickClinicRoom(); }
        });
        gc.gridy = 2; gc.gridx = 0; gc.gridwidth = 3;
        pnlThuNganTuyChonBaoCaoKhung2.add(lblThuNganTuyChonBaoCaoLocPhongKham, gc);
        return pnlThuNganTuyChonBaoCaoKhung2;
    }

    // Dựng phần chân
    private JPanel buildFooter() {
        JPanel pnlThuNganTuyChonBaoCaoChanTrang = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 8));
        pnlThuNganTuyChonBaoCaoChanTrang.setOpaque(false);

        JButton btnThuNganTuyChonBaoCaoDongY = new JButton("✓ OK");
        btnThuNganTuyChonBaoCaoDongY.setFont(UngDungPhongChu.THAN_DAM);
        btnThuNganTuyChonBaoCaoDongY.setForeground(new Color(0, 110, 60));
        btnThuNganTuyChonBaoCaoDongY.setBackground(new Color(252, 232, 166));
        btnThuNganTuyChonBaoCaoDongY.setPreferredSize(new Dimension(112, 32));
        btnThuNganTuyChonBaoCaoDongY.setBorder(BorderFactory.createLineBorder(new Color(210, 168, 72)));
        btnThuNganTuyChonBaoCaoDongY.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnThuNganTuyChonBaoCaoDongY.addActionListener(e -> chayThuNganBaoCaoPhongKham());
        getRootPane().setDefaultButton(btnThuNganTuyChonBaoCaoDongY);
        pnlThuNganTuyChonBaoCaoChanTrang.add(btnThuNganTuyChonBaoCaoDongY);
        return pnlThuNganTuyChonBaoCaoChanTrang;
    }

    // Chọn phòng khám
    private void pickClinicRoom() {
        var nguCanh = KhamBenhPhienNguCanh.current();
        int maCoSo = nguCanh == null ? 1 : nguCanh.idCoSo();
        List<IBaoCaoDoanhThuVienPhiRepository.RoomOption> tuyChon = new ArrayList<>();
        tuyChon.add(new IBaoCaoDoanhThuVienPhiRepository.RoomOption(null, "(Tất cả phòng khám)"));
        try {
            tuyChon.addAll(vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BaoCaoDoanhThuHandler(congDoc)).getDanhSachPhongKham(maCoSo));
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "Không tải được danh sách phòng khám.", "Lọc phòng khám", JOptionPane.ERROR_MESSAGE);
            return;
        }
        Object daChon = JOptionPane.showInputDialog(this, "Chọn phòng khám:", "Lọc phòng khám",
                JOptionPane.PLAIN_MESSAGE, null, tuyChon.toArray(), tuyChon.get(0));
        if (daChon instanceof IBaoCaoDoanhThuVienPhiRepository.RoomOption opt) {
            daChonMaPhong = opt.id();
            daChonTenPhong = opt.id() == null ? "" : opt.ten();
            lblThuNganTuyChonBaoCaoLocPhongKham.setText(opt.id() == null
                    ? "<html><u>Lọc phòng khám</u></html>"
                    : "<html><u>Lọc phòng khám: " + opt.ten() + "</u></html>");
        }
    }

    // Chạy báo cáo
    private void chayThuNganBaoCaoPhongKham() {
        LocalDateTime[] khoang = resolveDateRange();
        var nguCanh = KhamBenhPhienNguCanh.current();
        int maCoSo = nguCanh == null ? 1 : nguCanh.idCoSo();
        boolean ngayNhomTheo = rdoThuNganTuyChonBaoCaoNhomTheoNgay.isSelected();
        boolean voiBenhNhan = chkThuNganTuyChonBaoCaoChiTietBenhNhan.isSelected();
        boolean voiDichVu = chkThuNganTuyChonBaoCaoChiTietDichVu.isSelected();
        boolean daTraDuyNhat = chkThuNganTuyChonBaoCaoChiTrongDichVuDa.isSelected();

        List<BaoCaoDoanhThuPhongKhamInHopThoai.VisitDetail> cacLuotKham;
        try {
            cacLuotKham = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BaoCaoDoanhThuHandler(congDoc)).getBaoCaoDoanhThuTheoPhong(maCoSo, khoang[0], khoang[1], daChonMaPhong, ngayNhomTheo, voiDichVu, daTraDuyNhat)
                    .stream()
                    .map(v -> new BaoCaoDoanhThuPhongKhamInHopThoai.VisitDetail(
                            v.idLuotKham(), v.ngayDangChu(), v.tenPhong(), v.tenBenhNhan(),
                            v.soBeTrai(), v.soBeGai(), v.diaChi(),
                            v.soTien(), v.giamGia(), v.soTienBenhNhanTra(), v.daThanhToan(),
                            v.cacDichVu().stream()
                                    .map(s -> new BaoCaoDoanhThuPhongKhamInHopThoai.ServiceLine(
                                            s.ten(), s.soLuong(), s.soTien(), s.giamGia(), s.soTienBenhNhanTra()))
                                    .toList()))
                    .toList();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "Không tải được báo cáo theo phòng khám: " + ex.getMessage(),
                    "Báo Cáo Doanh Thu Theo Phòng Khám", JOptionPane.ERROR_MESSAGE);
            return;
        }

        new BaoCaoDoanhThuPhongKhamInHopThoai(this, cacLuotKham, ngayNhomTheo, voiBenhNhan, voiDichVu, daChonTenPhong, khoang[0], khoang[1]).setVisible(true);
    }

    private record RoomOption(Integer id, String name) {
        @Override public String toString() { return name; }
    }

    // Xác định ngày khoảng thời gian
    private LocalDateTime[] resolveDateRange() {
        if (rdoThuNganTuyChonBaoCaoThang.isSelected()) {
            int m = cmpThuNganTuyChonBaoCaoThangHopChon.getSelectedIndex() + 1;
            int y = parseYear((String) cmpThuNganTuyChonBaoCaoThangNamHopChon.getSelectedItem());
            LocalDate batDau = LocalDate.of(y, m, 1);
            return new LocalDateTime[]{batDau.atStartOfDay(), batDau.withDayOfMonth(batDau.lengthOfMonth()).atTime(23, 59, 59)};
        }
        if (rdoThuNganTuyChonBaoCaoQuy.isSelected()) {
            int q = cmpThuNganTuyChonBaoCaoQuyHopChon.getSelectedIndex();
            int y = parseYear((String) cmpThuNganTuyChonBaoCaoQuyNamHopChon.getSelectedItem());
            LocalDate batDau = LocalDate.of(y, q * 3 + 1, 1);
            LocalDate ketThuc = batDau.plusMonths(2);
            return new LocalDateTime[]{batDau.atStartOfDay(), ketThuc.withDayOfMonth(ketThuc.lengthOfMonth()).atTime(23, 59, 59)};
        }
        return new LocalDateTime[]{
                parseDt(txtThuNganTuyChonBaoCaoTuTruong.getText(), LocalDate.now().minusDays(30).atStartOfDay()),
                parseDt(txtThuNganTuyChonBaoCaoDenTruong.getText(), LocalDate.now().atTime(23, 59, 59))
        };
    }

    // Phân tích năm
    private static int parseYear(String s) {
        try { return Integer.parseInt(s.replaceAll("\\D+", "")); }
        catch (Exception ex) { return LocalDate.now().getYear(); }
    }

    // Phân tích dt
    private static LocalDateTime parseDt(String s, LocalDateTime fallback) {
        try { return LocalDateTime.parse(s == null ? "" : s.trim(), DINH_DANG_NGAY_GIO); }
        catch (DateTimeParseException ex) { return fallback; }
    }

    // Gán khoảng thời gian số ngày
    private void setRangeDays(int startOffset, int endOffset) {
        LocalDate homNay = LocalDate.now();
        setRange(homNay.plusDays(startOffset), homNay.plusDays(endOffset));
    }

    // Gán khoảng thời gian
    private void setRange(LocalDate start, LocalDate end) {
        rdoThuNganTuyChonBaoCaoTuNgay.setSelected(true);
        txtThuNganTuyChonBaoCaoTuTruong.setText("00:00 " + start.format(NGAY_DINH_DANG));
        txtThuNganTuyChonBaoCaoDenTruong.setText("23:59 " + end.format(NGAY_DINH_DANG));
    }

    // Xử lý nhanh link
    private JLabel quickLink(String text, Runnable action) {
        JLabel lblThuNganTuyChonBaoCaoThongTin2 = new JLabel("<html><u>" + text + "</u></html>");
        lblThuNganTuyChonBaoCaoThongTin2.setFont(UngDungPhongChu.THAN);
        lblThuNganTuyChonBaoCaoThongTin2.setForeground(LIEN_KET_XANH_DUONG);
        lblThuNganTuyChonBaoCaoThongTin2.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblThuNganTuyChonBaoCaoThongTin2.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { action.run(); }
        });
        return lblThuNganTuyChonBaoCaoThongTin2;
    }

    // Định kiểu giao diện
    private static <T extends AbstractButton> T style(T cmpThuNganTuyChonBaoCaoNut) {
        cmpThuNganTuyChonBaoCaoNut.setOpaque(false);
        cmpThuNganTuyChonBaoCaoNut.setFont(UngDungPhongChu.THAN);
        return cmpThuNganTuyChonBaoCaoNut;
    }

    // Xử lý lbl
    private static JLabel lbl(String text) {
        JLabel lblThuNganTuyChonBaoCaoThongTin = new JLabel(text);
        lblThuNganTuyChonBaoCaoThongTin.setFont(UngDungPhongChu.THAN);
        return lblThuNganTuyChonBaoCaoThongTin;
    }

    // Dựng cửa sổ tiêu đề
    private static String buildWindowTitle() {
        String nguoiDung = Objects.toString(NguoiDungPhien.getInstance().getFullName(), "").trim();
        if (nguoiDung.isEmpty()) nguoiDung = "Quản Trị Hệ Thống";
        return "Tùy chọn — " + BaoCaoDoanhThuPhongKhamInHopThoai.TIEU_DE + " — Người đăng nhập: " + nguoiDung;
    }
}
