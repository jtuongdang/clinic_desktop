package vn.clinicmanagement.desktop.modules.billing.dialogs;

import vn.clinicmanagement.application.billing.handler.BaoCaoDoanhThuHandler;
import vn.clinicmanagement.desktop.modules.print.thungan.doanhthu.BaoCaoDoanhThuPhieuThuInHopThoai;
import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;

/**
 * Hộp thoại "JTuongTech - Tùy Chọn Báo Cáo" mở khi chọn Báo Cáo -> Báo Cáo Doanh Thu Theo Phiếu Thu.
 * Kết nối trực tiếp bảng PhieuThu, HoaDon, LuotKham, BenhNhan, NhanVien trong clinicDb.
 */
public final class TuyChonBaoCaoDoanhThuPhieuThuHopThoai extends JDialog {
    private static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final Color LIEN_KET_XANH_DUONG = new Color(0, 78, 178);

    private final IBaoCaoDoanhThuVienPhiRepository congDoc;
    private final String tieuDeBaoCao;

    // Thời gian lấy báo cáo
    final JCheckBox chkThuNganTuyChonBaoCaoTimTheo = new JCheckBox("Tìm theo");
    final JComboBox<String> cmpThuNganTuyChonBaoCaoThoiGianCheDoHopChon = new JComboBox<>(new String[]{"(Tất cả thời gian)", "Ngày thu tiền", "Ngày lập hóa đơn"});
    final JComboBox<String> cmpThuNganTuyChonBaoCaoBanGhiHopChon = new JComboBox<>(new String[]{"(Tất cả bệnh án)", "Nội trú", "Ngoại trú", "Khám bệnh"});

    final JRadioButton rdoThuNganTuyChonBaoCaoTuNgay = new JRadioButton("Từ ngày", true);
    final JTextField txtThuNganTuyChonBaoCaoTuTruong = new JTextField();
    final JTextField txtThuNganTuyChonBaoCaoDenTruong = new JTextField();

    final JRadioButton rdoThuNganTuyChonBaoCaoThang = new JRadioButton("Tháng");
    final JComboBox<String> cmpThuNganTuyChonBaoCaoThangHopChon = new JComboBox<>();
    final JComboBox<String> cmpThuNganTuyChonBaoCaoThangNamHopChon = new JComboBox<>();

    final JRadioButton rdoThuNganTuyChonBaoCaoQuy = new JRadioButton("Quý");
    final JComboBox<String> cmpThuNganTuyChonBaoCaoQuyHopChon = new JComboBox<>(new String[]{"Quý I", "Quý II", "Quý III", "Quý IV"});
    final JComboBox<String> cmpThuNganTuyChonBaoCaoQuyNamHopChon = new JComboBox<>();

    // Tùy chọn nhóm & hiển thị
    final JRadioButton rdoThuNganTuyChonBaoCaoKhongNhomDuLieu = new JRadioButton("Không nhóm dữ liệu");
    final JRadioButton rdoThuNganTuyChonBaoCaoNhomTheoNgay = new JRadioButton("Nhóm theo ngày");
    final JRadioButton rdoThuNganTuyChonBaoCaoNhomTheoThuNgan = new JRadioButton("Nhóm theo thu ngân", true);

    final JCheckBox chkThuNganTuyChonBaoCaoChiTrongNhom = new JCheckBox("Chỉ in nhóm");
    final JCheckBox chkThuNganTuyChonBaoCaoTrongCaPhieuThuDa = new JCheckBox("In cả phiếu thu đã hủy", true);
    final JCheckBox chkThuNganTuyChonBaoCaoChiTrongPhieuThuDa = new JCheckBox("Chỉ in phiếu thu đã hủy");
    final JCheckBox chkThuNganTuyChonBaoCaoTrongChiTietDichVu = new JCheckBox("In chi tiết dịch vụ");

    final JCheckBox chkThuNganTuyChonBaoCaoTatCaLoaiPhieuThu = new JCheckBox("Tất cả loại phiếu thu", true);
    final JCheckBox chkThuNganTuyChonBaoCaoChiLayBaoCaoTam = new JCheckBox("Chỉ lấy báo cáo tạm ứng");
    final JCheckBox chkThuNganTuyChonBaoCaoChiLayBaoCaoHoan = new JCheckBox("Chỉ lấy báo cáo hoàn ứng");

    final JCheckBox chkThuNganTuyChonBaoCaoTatCaLoaiTaiKhoan = new JCheckBox("Tất cả loại tài khoản", true);
    final JCheckBox chkThuNganTuyChonBaoCaoChiLayBaoCaoThu2 = new JCheckBox("Chỉ lấy báo cáo thu tiền ĐCT BH");
    final JCheckBox chkThuNganTuyChonBaoCaoChiLayBaoCaoThu = new JCheckBox("Chỉ lấy báo cáo thu tiền dịch vụ");

    final JCheckBox chkThuNganTuyChonBaoCaoBHYT = new JCheckBox("BHYT", true);
    final JCheckBox chkThuNganTuyChonBaoCaoVienPhi2 = new JCheckBox("Viện phí", true);

    final JCheckBox chkThuNganTuyChonBaoCaoBHYT2 = new JCheckBox("BHYT", true);
    final JCheckBox chkThuNganTuyChonBaoCaoDichVu = new JCheckBox("Dịch vụ", true);
    final JCheckBox chkThuNganTuyChonBaoCaoVienPhi = new JCheckBox("Viện phí", true);

    final JCheckBox chkThuNganTuyChonBaoCaoSoTruc = new JCheckBox("Sổ trực", true);
    final JCheckBox chkThuNganTuyChonBaoCaoKhongPhaiSoTruc = new JCheckBox("Không phải sổ trực", true);

    final JCheckBox chkThuNganTuyChonBaoCaoNoiTru = new JCheckBox("Nội trú", true);
    final JCheckBox chkThuNganTuyChonBaoCaoNgoaiTru = new JCheckBox("Ngoại trú", true);
    final JCheckBox chkThuNganTuyChonBaoCaoKhamBenh = new JCheckBox("Khám bệnh", true);

    final JCheckBox chkThuNganTuyChonBaoCaoDaChotSoLieu = new JCheckBox("Đã chốt số liệu", true);
    final JCheckBox chkThuNganTuyChonBaoCaoChuaChotSoLieu = new JCheckBox("Chưa chốt số liệu", true);

    final JRadioButton rdoThuNganTuyChonBaoCaoSapXepTheoThoiGian = new JRadioButton("Sắp xếp theo thời gian", true);
    final JRadioButton rdoThuNganTuyChonBaoCaoSapXepTheoLoaiPhieu = new JRadioButton("Sắp xếp theo loại phiếu");
    final JRadioButton rdoThuNganTuyChonBaoCaoSapXepTheoKyHieu = new JRadioButton("Sắp xếp theo ký hiệu");

    final JCheckBox chkThuNganTuyChonBaoCaoTiepTucLayBaoCao = new JCheckBox("Tiếp tục lấy báo cáo", true);

    private final Map<String, Set<String>> daChonLienKetCacBoLoc = new LinkedHashMap<>();

    public TuyChonBaoCaoDoanhThuPhieuThuHopThoai(Window owner, IBaoCaoDoanhThuVienPhiRepository readPort, String reportTitle,
                                         String initialFrom, String initialTo) {
        super(owner, buildWindowTitle(), ModalityType.APPLICATION_MODAL);
        this.congDoc = readPort;
        this.tieuDeBaoCao = reportTitle;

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

        JLabel lblThuNganTuyChonBaoCaoTuyChon = new JLabel(("Tùy chọn — " + BaoCaoDoanhThuPhieuThuInHopThoai.TIEU_DE).toUpperCase(java.util.Locale.ROOT));
        lblThuNganTuyChonBaoCaoTuyChon.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        lblThuNganTuyChonBaoCaoTuyChon.setForeground(new Color(180, 0, 0));
        lblThuNganTuyChonBaoCaoTuyChon.setBorder(new EmptyBorder(8, 12, 2, 12));
        add(lblThuNganTuyChonBaoCaoTuyChon, BorderLayout.NORTH);

        JPanel pnlThuNganTuyChonBaoCaoThan = new JPanel();
        pnlThuNganTuyChonBaoCaoThan.setLayout(new BoxLayout(pnlThuNganTuyChonBaoCaoThan, BoxLayout.Y_AXIS));
        pnlThuNganTuyChonBaoCaoThan.setOpaque(false);
        pnlThuNganTuyChonBaoCaoThan.setBorder(new EmptyBorder(0, 10, 4, 10));
        pnlThuNganTuyChonBaoCaoThan.add(buildTimePanel());
        pnlThuNganTuyChonBaoCaoThan.add(Box.createVerticalStrut(6));
        pnlThuNganTuyChonBaoCaoThan.add(buildOptionsPanel());
        add(pnlThuNganTuyChonBaoCaoThan, BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        pack();
        setMinimumSize(new Dimension(880, 620));
        setLocationRelativeTo(owner);
    }

    // Dựng thời gian khung
    private JPanel buildTimePanel() {
        JPanel pnlThuNganTuyChonBaoCaoKhung2 = new JPanel(new GridBagLayout());
        pnlThuNganTuyChonBaoCaoKhung2.setOpaque(false);
        pnlThuNganTuyChonBaoCaoKhung2.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(195, 198, 204)),
                "Thời gian lấy báo cáo", TitledBorder.LEFT, TitledBorder.TOP,
                UngDungPhongChu.NHO, Color.DARK_GRAY));

        ButtonGroup tg = new ButtonGroup();
        tg.add(rdoThuNganTuyChonBaoCaoTuNgay);
        tg.add(rdoThuNganTuyChonBaoCaoThang);
        tg.add(rdoThuNganTuyChonBaoCaoQuy);
        for (JComponent cmpThuNganTuyChonBaoCaoThanhPhan : List.of(chkThuNganTuyChonBaoCaoTimTheo, rdoThuNganTuyChonBaoCaoTuNgay, rdoThuNganTuyChonBaoCaoThang, rdoThuNganTuyChonBaoCaoQuy)) {
            cmpThuNganTuyChonBaoCaoThanhPhan.setOpaque(false);
            cmpThuNganTuyChonBaoCaoThanhPhan.setFont(UngDungPhongChu.THAN);
        }
        for (JComboBox<?> cboThuNganTuyChonBaoCaoLuaChon : List.of(cmpThuNganTuyChonBaoCaoThoiGianCheDoHopChon, cmpThuNganTuyChonBaoCaoBanGhiHopChon, cmpThuNganTuyChonBaoCaoThangHopChon, cmpThuNganTuyChonBaoCaoThangNamHopChon, cmpThuNganTuyChonBaoCaoQuyHopChon, cmpThuNganTuyChonBaoCaoQuyNamHopChon)) {
            cboThuNganTuyChonBaoCaoLuaChon.setFont(UngDungPhongChu.THAN);
            cboThuNganTuyChonBaoCaoLuaChon.setPreferredSize(new Dimension(145, 23));
        }
        txtThuNganTuyChonBaoCaoTuTruong.setFont(UngDungPhongChu.THAN);
        txtThuNganTuyChonBaoCaoTuTruong.setPreferredSize(new Dimension(145, 23));
        txtThuNganTuyChonBaoCaoDenTruong.setFont(UngDungPhongChu.THAN);
        txtThuNganTuyChonBaoCaoDenTruong.setPreferredSize(new Dimension(145, 23));

        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(2, 6, 2, 6);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;

        // Row 0
        gc.gridy = 0; gc.gridx = 0; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung2.add(chkThuNganTuyChonBaoCaoTimTheo, gc);
        gc.gridx = 1; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung2.add(cmpThuNganTuyChonBaoCaoThoiGianCheDoHopChon, gc);
        gc.gridx = 2; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung2.add(lbl("Bệnh án"), gc);
        gc.gridx = 3; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung2.add(cmpThuNganTuyChonBaoCaoBanGhiHopChon, gc);
        gc.gridx = 4; gc.gridwidth = 2; gc.weightx = 0.5; pnlThuNganTuyChonBaoCaoKhung2.add(Box.createHorizontalGlue(), gc);
        gc.gridwidth = 1;

        // Row 1
        gc.gridy = 1; gc.gridx = 0; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung2.add(rdoThuNganTuyChonBaoCaoTuNgay, gc);
        gc.gridx = 1; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung2.add(txtThuNganTuyChonBaoCaoTuTruong, gc);
        gc.gridx = 2; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung2.add(lbl("Đến ngày"), gc);
        gc.gridx = 3; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung2.add(txtThuNganTuyChonBaoCaoDenTruong, gc);
        gc.gridx = 4; gc.weightx = 0.15; pnlThuNganTuyChonBaoCaoKhung2.add(quickLink("Trong Ngày", () -> setRangeDays(0, 0)), gc);
        gc.gridx = 5; gc.weightx = 0.15; pnlThuNganTuyChonBaoCaoKhung2.add(quickLink("Hôm Qua", () -> setRangeDays(-1, -1)), gc);

        // Row 2
        gc.gridy = 2; gc.gridx = 0; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung2.add(rdoThuNganTuyChonBaoCaoThang, gc);
        gc.gridx = 1; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung2.add(cmpThuNganTuyChonBaoCaoThangHopChon, gc);
        gc.gridx = 2; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung2.add(lbl("Năm"), gc);
        gc.gridx = 3; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung2.add(cmpThuNganTuyChonBaoCaoThangNamHopChon, gc);
        gc.gridx = 4; gc.weightx = 0.15; pnlThuNganTuyChonBaoCaoKhung2.add(quickLink("Trong Tuần", () -> {
            LocalDate hienTai = LocalDate.now();
            setRange(hienTai.with(DayOfWeek.MONDAY), hienTai);
        }), gc);
        gc.gridx = 5; gc.weightx = 0.15; pnlThuNganTuyChonBaoCaoKhung2.add(quickLink("7 Ngày Gần Đây", () -> setRangeDays(-6, 0)), gc);

        // Row 3
        gc.gridy = 3; gc.gridx = 0; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung2.add(rdoThuNganTuyChonBaoCaoQuy, gc);
        gc.gridx = 1; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung2.add(cmpThuNganTuyChonBaoCaoQuyHopChon, gc);
        gc.gridx = 2; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung2.add(lbl("Năm"), gc);
        gc.gridx = 3; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung2.add(cmpThuNganTuyChonBaoCaoQuyNamHopChon, gc);
        gc.gridx = 4; gc.weightx = 0.15; pnlThuNganTuyChonBaoCaoKhung2.add(quickLink("Trong Tháng", () -> {
            LocalDate hienTai = LocalDate.now();
            setRange(hienTai.withDayOfMonth(1), hienTai);
        }), gc);
        gc.gridx = 5; gc.weightx = 0.15; pnlThuNganTuyChonBaoCaoKhung2.add(quickLink("30 Ngày Gần Đây", () -> setRangeDays(-29, 0)), gc);

        return pnlThuNganTuyChonBaoCaoKhung2;
    }

    // Dựng các tùy chọn khung
    private JPanel buildOptionsPanel() {
        JPanel pnlThuNganTuyChonBaoCaoKhung3 = new JPanel();
        pnlThuNganTuyChonBaoCaoKhung3.setLayout(new BoxLayout(pnlThuNganTuyChonBaoCaoKhung3, BoxLayout.Y_AXIS));
        pnlThuNganTuyChonBaoCaoKhung3.setOpaque(false);
        pnlThuNganTuyChonBaoCaoKhung3.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(195, 198, 204)),
                "Tùy chọn", TitledBorder.LEFT, TitledBorder.TOP,
                UngDungPhongChu.NHO, Color.DARK_GRAY));

        ButtonGroup grp = new ButtonGroup();
        grp.add(rdoThuNganTuyChonBaoCaoKhongNhomDuLieu);
        grp.add(rdoThuNganTuyChonBaoCaoNhomTheoNgay);
        grp.add(rdoThuNganTuyChonBaoCaoNhomTheoThuNgan);

        JPanel pnlThuNganTuyChonBaoCaoR1 = new JPanel(new GridLayout(1, 3, 12, 0));
        pnlThuNganTuyChonBaoCaoR1.setOpaque(false);
        pnlThuNganTuyChonBaoCaoR1.add(style(rdoThuNganTuyChonBaoCaoKhongNhomDuLieu));
        pnlThuNganTuyChonBaoCaoR1.add(style(rdoThuNganTuyChonBaoCaoNhomTheoNgay));
        pnlThuNganTuyChonBaoCaoR1.add(style(rdoThuNganTuyChonBaoCaoNhomTheoThuNgan));
        pnlThuNganTuyChonBaoCaoKhung3.add(pnlThuNganTuyChonBaoCaoR1);

        JPanel pnlThuNganTuyChonBaoCaoR2 = new JPanel(new GridLayout(1, 4, 8, 0));
        pnlThuNganTuyChonBaoCaoR2.setOpaque(false);
        pnlThuNganTuyChonBaoCaoR2.add(style(chkThuNganTuyChonBaoCaoChiTrongNhom));
        pnlThuNganTuyChonBaoCaoR2.add(style(chkThuNganTuyChonBaoCaoTrongCaPhieuThuDa));
        pnlThuNganTuyChonBaoCaoR2.add(style(chkThuNganTuyChonBaoCaoChiTrongPhieuThuDa));
        pnlThuNganTuyChonBaoCaoR2.add(style(chkThuNganTuyChonBaoCaoTrongChiTietDichVu));
        pnlThuNganTuyChonBaoCaoKhung3.add(pnlThuNganTuyChonBaoCaoR2);
        pnlThuNganTuyChonBaoCaoKhung3.add(Box.createVerticalStrut(4));

        // Blue filter links
        JPanel pnlThuNganTuyChonBaoCaoLienKet1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 2));
        pnlThuNganTuyChonBaoCaoLienKet1.setOpaque(false);
        for (String s : List.of("Lọc theo nhóm tài khoản", "Lọc theo sổ thu", "Lọc theo hình thức phiếu thu",
                "Lọc theo loại phiếu thu", "Lọc theo thu ngân", "Lọc theo khoa")) {
            pnlThuNganTuyChonBaoCaoLienKet1.add(filterLink(s));
        }
        JPanel pnlThuNganTuyChonBaoCaoLienKet2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 2));
        pnlThuNganTuyChonBaoCaoLienKet2.setOpaque(false);
        for (String s : List.of("Lọc theo phòng chỉ định", "Lọc theo đối tượng chi tiết",
                "Lọc theo loại phiếu thu chi tiết", "Lọc theo thứ", "Lọc theo loại công khám")) {
            pnlThuNganTuyChonBaoCaoLienKet2.add(filterLink(s));
        }
        pnlThuNganTuyChonBaoCaoKhung3.add(pnlThuNganTuyChonBaoCaoLienKet1);
        pnlThuNganTuyChonBaoCaoKhung3.add(pnlThuNganTuyChonBaoCaoLienKet2);
        pnlThuNganTuyChonBaoCaoKhung3.add(Box.createVerticalStrut(6));

        // 4-column checkboxes block 1
        JPanel pnlThuNganTuyChonBaoCaoCot1 = new JPanel(new GridLayout(1, 4, 8, 0));
        pnlThuNganTuyChonBaoCaoCot1.setOpaque(false);

        JPanel pnlThuNganTuyChonBaoCaoC1 = verticalCol();
        pnlThuNganTuyChonBaoCaoC1.add(style(chkThuNganTuyChonBaoCaoTatCaLoaiPhieuThu));
        pnlThuNganTuyChonBaoCaoC1.add(style(chkThuNganTuyChonBaoCaoChiLayBaoCaoTam));
        pnlThuNganTuyChonBaoCaoC1.add(style(chkThuNganTuyChonBaoCaoChiLayBaoCaoHoan));

        JPanel pnlThuNganTuyChonBaoCaoC2 = verticalCol();
        pnlThuNganTuyChonBaoCaoC2.add(style(chkThuNganTuyChonBaoCaoTatCaLoaiTaiKhoan));
        pnlThuNganTuyChonBaoCaoC2.add(style(chkThuNganTuyChonBaoCaoChiLayBaoCaoThu2));
        pnlThuNganTuyChonBaoCaoC2.add(style(chkThuNganTuyChonBaoCaoChiLayBaoCaoThu));

        JPanel pnlThuNganTuyChonBaoCaoC3 = verticalCol();
        pnlThuNganTuyChonBaoCaoC3.add(boldLbl("Đối tượng bệnh nhân"));
        pnlThuNganTuyChonBaoCaoC3.add(style(chkThuNganTuyChonBaoCaoBHYT));
        pnlThuNganTuyChonBaoCaoC3.add(style(chkThuNganTuyChonBaoCaoVienPhi2));

        JPanel pnlThuNganTuyChonBaoCaoC4 = verticalCol();
        pnlThuNganTuyChonBaoCaoC4.add(boldLbl("Đối tượng dịch vụ"));
        JPanel pnlThuNganTuyChonBaoCaoDongDichVu = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        pnlThuNganTuyChonBaoCaoDongDichVu.setOpaque(false);
        pnlThuNganTuyChonBaoCaoDongDichVu.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlThuNganTuyChonBaoCaoDongDichVu.add(style(chkThuNganTuyChonBaoCaoBHYT2));
        pnlThuNganTuyChonBaoCaoDongDichVu.add(style(chkThuNganTuyChonBaoCaoDichVu));
        pnlThuNganTuyChonBaoCaoC4.add(pnlThuNganTuyChonBaoCaoDongDichVu);
        pnlThuNganTuyChonBaoCaoC4.add(style(chkThuNganTuyChonBaoCaoVienPhi));

        pnlThuNganTuyChonBaoCaoCot1.add(pnlThuNganTuyChonBaoCaoC1);
        pnlThuNganTuyChonBaoCaoCot1.add(pnlThuNganTuyChonBaoCaoC2);
        pnlThuNganTuyChonBaoCaoCot1.add(pnlThuNganTuyChonBaoCaoC3);
        pnlThuNganTuyChonBaoCaoCot1.add(pnlThuNganTuyChonBaoCaoC4);
        pnlThuNganTuyChonBaoCaoKhung3.add(pnlThuNganTuyChonBaoCaoCot1);
        pnlThuNganTuyChonBaoCaoKhung3.add(Box.createVerticalStrut(6));

        // 4-column checkboxes block 2
        JPanel pnlThuNganTuyChonBaoCaoCot2 = new JPanel(new GridLayout(1, 4, 8, 0));
        pnlThuNganTuyChonBaoCaoCot2.setOpaque(false);

        JPanel pnlThuNganTuyChonBaoCaoB1 = verticalCol();
        pnlThuNganTuyChonBaoCaoB1.add(boldLbl("Sổ thu"));
        pnlThuNganTuyChonBaoCaoB1.add(style(chkThuNganTuyChonBaoCaoSoTruc));
        pnlThuNganTuyChonBaoCaoB1.add(style(chkThuNganTuyChonBaoCaoKhongPhaiSoTruc));

        JPanel pnlThuNganTuyChonBaoCaoB2 = verticalCol();
        pnlThuNganTuyChonBaoCaoB2.add(boldLbl("Bệnh án (thời điểm tạo phiếu)"));
        pnlThuNganTuyChonBaoCaoB2.add(style(chkThuNganTuyChonBaoCaoNoiTru));
        pnlThuNganTuyChonBaoCaoB2.add(style(chkThuNganTuyChonBaoCaoNgoaiTru));
        pnlThuNganTuyChonBaoCaoB2.add(style(chkThuNganTuyChonBaoCaoKhamBenh));

        JPanel pnlThuNganTuyChonBaoCaoB3 = verticalCol();
        pnlThuNganTuyChonBaoCaoB3.add(Box.createVerticalStrut(18));
        pnlThuNganTuyChonBaoCaoB3.add(style(chkThuNganTuyChonBaoCaoDaChotSoLieu));

        JPanel pnlThuNganTuyChonBaoCaoB4 = verticalCol();
        pnlThuNganTuyChonBaoCaoB4.add(Box.createVerticalStrut(18));
        pnlThuNganTuyChonBaoCaoB4.add(style(chkThuNganTuyChonBaoCaoChuaChotSoLieu));

        pnlThuNganTuyChonBaoCaoCot2.add(pnlThuNganTuyChonBaoCaoB1);
        pnlThuNganTuyChonBaoCaoCot2.add(pnlThuNganTuyChonBaoCaoB2);
        pnlThuNganTuyChonBaoCaoCot2.add(pnlThuNganTuyChonBaoCaoB3);
        pnlThuNganTuyChonBaoCaoCot2.add(pnlThuNganTuyChonBaoCaoB4);
        pnlThuNganTuyChonBaoCaoKhung3.add(pnlThuNganTuyChonBaoCaoCot2);
        pnlThuNganTuyChonBaoCaoKhung3.add(Box.createVerticalStrut(6));

        // Sort radios
        ButtonGroup sapXepNhom = new ButtonGroup();
        sapXepNhom.add(rdoThuNganTuyChonBaoCaoSapXepTheoThoiGian);
        sapXepNhom.add(rdoThuNganTuyChonBaoCaoSapXepTheoLoaiPhieu);
        sapXepNhom.add(rdoThuNganTuyChonBaoCaoSapXepTheoKyHieu);
        JPanel pnlThuNganTuyChonBaoCaoDongSapXep = new JPanel(new GridLayout(1, 3, 12, 0));
        pnlThuNganTuyChonBaoCaoDongSapXep.setOpaque(false);
        pnlThuNganTuyChonBaoCaoDongSapXep.add(style(rdoThuNganTuyChonBaoCaoSapXepTheoThoiGian));
        pnlThuNganTuyChonBaoCaoDongSapXep.add(style(rdoThuNganTuyChonBaoCaoSapXepTheoLoaiPhieu));
        pnlThuNganTuyChonBaoCaoDongSapXep.add(style(rdoThuNganTuyChonBaoCaoSapXepTheoKyHieu));
        pnlThuNganTuyChonBaoCaoKhung3.add(pnlThuNganTuyChonBaoCaoDongSapXep);

        return pnlThuNganTuyChonBaoCaoKhung3;
    }

    // Dựng phần chân
    private JPanel buildFooter() {
        JPanel pnlThuNganTuyChonBaoCaoChanTrang = new JPanel(new BorderLayout(0, 5));
        pnlThuNganTuyChonBaoCaoChanTrang.setOpaque(false);
        pnlThuNganTuyChonBaoCaoChanTrang.setBorder(new EmptyBorder(4, 12, 8, 12));

        JPanel pnlThuNganTuyChonBaoCaoDieuKhien = new JPanel(new BorderLayout());
        pnlThuNganTuyChonBaoCaoDieuKhien.setOpaque(false);
        chkThuNganTuyChonBaoCaoTiepTucLayBaoCao.setOpaque(false);
        chkThuNganTuyChonBaoCaoTiepTucLayBaoCao.setFont(UngDungPhongChu.THAN);
        chkThuNganTuyChonBaoCaoTiepTucLayBaoCao.setForeground(new Color(180, 0, 0));
        pnlThuNganTuyChonBaoCaoDieuKhien.add(chkThuNganTuyChonBaoCaoTiepTucLayBaoCao, BorderLayout.WEST);

        chkThuNganTuyChonBaoCaoTimTheo.addActionListener(e -> updateTimeControls());
        chkThuNganTuyChonBaoCaoTatCaLoaiPhieuThu.addActionListener(e -> { if (chkThuNganTuyChonBaoCaoTatCaLoaiPhieuThu.isSelected()) { chkThuNganTuyChonBaoCaoChiLayBaoCaoTam.setSelected(false); chkThuNganTuyChonBaoCaoChiLayBaoCaoHoan.setSelected(false); } });
        chkThuNganTuyChonBaoCaoChiLayBaoCaoTam.addActionListener(e -> { if (chkThuNganTuyChonBaoCaoChiLayBaoCaoTam.isSelected()) chkThuNganTuyChonBaoCaoTatCaLoaiPhieuThu.setSelected(false); });
        chkThuNganTuyChonBaoCaoChiLayBaoCaoHoan.addActionListener(e -> { if (chkThuNganTuyChonBaoCaoChiLayBaoCaoHoan.isSelected()) chkThuNganTuyChonBaoCaoTatCaLoaiPhieuThu.setSelected(false); });
        chkThuNganTuyChonBaoCaoTatCaLoaiTaiKhoan.addActionListener(e -> { if (chkThuNganTuyChonBaoCaoTatCaLoaiTaiKhoan.isSelected()) { chkThuNganTuyChonBaoCaoChiLayBaoCaoThu2.setSelected(false); chkThuNganTuyChonBaoCaoChiLayBaoCaoThu.setSelected(false); } });
        chkThuNganTuyChonBaoCaoChiLayBaoCaoThu2.addActionListener(e -> { if (chkThuNganTuyChonBaoCaoChiLayBaoCaoThu2.isSelected()) chkThuNganTuyChonBaoCaoTatCaLoaiTaiKhoan.setSelected(false); });
        chkThuNganTuyChonBaoCaoChiLayBaoCaoThu.addActionListener(e -> { if (chkThuNganTuyChonBaoCaoChiLayBaoCaoThu.isSelected()) chkThuNganTuyChonBaoCaoTatCaLoaiTaiKhoan.setSelected(false); });
        cmpThuNganTuyChonBaoCaoThoiGianCheDoHopChon.addActionListener(e -> updateTimeControls());
        rdoThuNganTuyChonBaoCaoTuNgay.addActionListener(e -> updateTimeControls());
        rdoThuNganTuyChonBaoCaoThang.addActionListener(e -> updateTimeControls());
        rdoThuNganTuyChonBaoCaoQuy.addActionListener(e -> updateTimeControls());
        chkThuNganTuyChonBaoCaoChiTrongPhieuThuDa.addActionListener(e -> { if (chkThuNganTuyChonBaoCaoChiTrongPhieuThuDa.isSelected()) chkThuNganTuyChonBaoCaoTrongCaPhieuThuDa.setSelected(true); });
        updateTimeControls();

        JButton btnThuNganTuyChonBaoCaoDongY = new JButton("✓ OK");
        btnThuNganTuyChonBaoCaoDongY.setFont(UngDungPhongChu.THAN_DAM);
        btnThuNganTuyChonBaoCaoDongY.setForeground(new Color(0, 110, 60));
        btnThuNganTuyChonBaoCaoDongY.setPreferredSize(new Dimension(88, 30));
        btnThuNganTuyChonBaoCaoDongY.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnThuNganTuyChonBaoCaoDongY.addActionListener(e -> chayThuNganBaoCaoDoanhThuPhieuThu());
        pnlThuNganTuyChonBaoCaoDieuKhien.add(btnThuNganTuyChonBaoCaoDongY, BorderLayout.EAST);
        pnlThuNganTuyChonBaoCaoChanTrang.add(pnlThuNganTuyChonBaoCaoDieuKhien, BorderLayout.SOUTH);

        return pnlThuNganTuyChonBaoCaoChanTrang;
    }

    // Chạy báo cáo
    private void chayThuNganBaoCaoDoanhThuPhieuThu() {
        LocalDateTime[] khoang;
        boolean ngayBoLocTheo = chkThuNganTuyChonBaoCaoTimTheo.isSelected() && !"(Tất cả thời gian)".equals(cmpThuNganTuyChonBaoCaoThoiGianCheDoHopChon.getSelectedItem());
        try {
            khoang = ngayBoLocTheo ? resolveDateRange() : new LocalDateTime[]{null, null};
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), tieuDeBaoCao, JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!hasAnySelected(chkThuNganTuyChonBaoCaoBHYT, chkThuNganTuyChonBaoCaoVienPhi2)
                || !hasAnySelected(chkThuNganTuyChonBaoCaoBHYT2, chkThuNganTuyChonBaoCaoDichVu, chkThuNganTuyChonBaoCaoVienPhi)
                || !hasAnySelected(chkThuNganTuyChonBaoCaoSoTruc, chkThuNganTuyChonBaoCaoKhongPhaiSoTruc)
                || !hasAnySelected(chkThuNganTuyChonBaoCaoNoiTru, chkThuNganTuyChonBaoCaoNgoaiTru, chkThuNganTuyChonBaoCaoKhamBenh)
                || !hasAnySelected(chkThuNganTuyChonBaoCaoDaChotSoLieu, chkThuNganTuyChonBaoCaoChuaChotSoLieu)
                || !hasAnySelected(chkThuNganTuyChonBaoCaoTatCaLoaiPhieuThu, chkThuNganTuyChonBaoCaoChiLayBaoCaoTam, chkThuNganTuyChonBaoCaoChiLayBaoCaoHoan)
                || !hasAnySelected(chkThuNganTuyChonBaoCaoTatCaLoaiTaiKhoan, chkThuNganTuyChonBaoCaoChiLayBaoCaoThu2, chkThuNganTuyChonBaoCaoChiLayBaoCaoThu)) {
            JOptionPane.showMessageDialog(this,
                    "Mỗi nhóm lọc phải có ít nhất một lựa chọn được tích.", tieuDeBaoCao, JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (chkThuNganTuyChonBaoCaoChiTrongNhom.isSelected() && rdoThuNganTuyChonBaoCaoKhongNhomDuLieu.isSelected()) {
            JOptionPane.showMessageDialog(this, "Hãy chọn nhóm theo ngày hoặc theo thu ngân để chỉ in nhóm.",
                    tieuDeBaoCao, JOptionPane.WARNING_MESSAGE);
            return;
        }
        var nguCanh = KhamBenhPhienNguCanh.current();
        int maCoSo = nguCanh == null ? 1 : nguCanh.idCoSo();

        int thoiGianCheDoChiSo = "Ngày lập hóa đơn".equals(cmpThuNganTuyChonBaoCaoThoiGianCheDoHopChon.getSelectedItem()) ? 2 : 1;
        int sapXepCheDoChiSo = rdoThuNganTuyChonBaoCaoSapXepTheoLoaiPhieu.isSelected() ? 1 : rdoThuNganTuyChonBaoCaoSapXepTheoKyHieu.isSelected() ? 2 : 0;

        List<IBaoCaoDoanhThuVienPhiRepository.ReceiptReportRow> cacDongTho;
        try {
            cacDongTho = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BaoCaoDoanhThuHandler(congDoc)).getBaoCaoPhieuThu(maCoSo, ngayBoLocTheo, thoiGianCheDoChiSo, khoang[0], khoang[1], sapXepCheDoChiSo);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "Không tải được dữ liệu báo cáo: " + ex.getMessage(),
                    tieuDeBaoCao, JOptionPane.ERROR_MESSAGE);
            return;
        }

        List<BaoCaoDoanhThuPhieuThuInHopThoai.ReceiptPrintRow> cacDongIn = new ArrayList<>();
        for (var r : cacDongTho) {
            String trangThai = r.trangThaiHoaDon();
            boolean cancelled = "DA_HUY".equalsIgnoreCase(trangThai) || "HUY".equalsIgnoreCase(trangThai);
            if (chkThuNganTuyChonBaoCaoChiTrongPhieuThuDa.isSelected() && !cancelled) continue;
            if (!chkThuNganTuyChonBaoCaoTrongCaPhieuThuDa.isSelected() && !chkThuNganTuyChonBaoCaoChiTrongPhieuThuDa.isSelected() && cancelled) continue;

            String loaiPhieu = Objects.toString(r.loaiPhieuThu(), "THU_TIEN").toUpperCase(Locale.ROOT);
            boolean tamUng = "TAM_UNG".equals(loaiPhieu) || r.tongSoTienTamUng().compareTo(BigDecimal.ZERO) > 0;
            boolean hoanTra = "HOAN_UNG".equals(loaiPhieu) || r.tongSoTienHoan().compareTo(BigDecimal.ZERO) > 0;
            if (!chkThuNganTuyChonBaoCaoTatCaLoaiPhieuThu.isSelected()
                    && !(chkThuNganTuyChonBaoCaoChiLayBaoCaoTam.isSelected() && tamUng)
                    && !(chkThuNganTuyChonBaoCaoChiLayBaoCaoHoan.isSelected() && hoanTra)) continue;

            boolean laCaTrucDatLich = r.soPhieuCa();
            if (laCaTrucDatLich && !chkThuNganTuyChonBaoCaoSoTruc.isSelected()) continue;
            if (!laCaTrucDatLich && !chkThuNganTuyChonBaoCaoKhongPhaiSoTruc.isSelected()) continue;

            String loaiTaiKhoan = Objects.toString(r.loaiDoiTuong(), "THU_PHI").toUpperCase(Locale.ROOT);
            boolean laBhytTaiKhoan = loaiTaiKhoan.contains("BHYT");
            boolean laDichVuTaiKhoan = !laBhytTaiKhoan;
            if (!chkThuNganTuyChonBaoCaoTatCaLoaiTaiKhoan.isSelected()
                    && !(chkThuNganTuyChonBaoCaoChiLayBaoCaoThu2.isSelected() && laBhytTaiKhoan)
                    && !(chkThuNganTuyChonBaoCaoChiLayBaoCaoThu.isSelected() && laDichVuTaiKhoan)) continue;

            String subj = r.loaiDoiTuong();
            boolean isBhyt = subj != null && subj.toUpperCase(Locale.ROOT).contains("BHYT");
            if (isBhyt && !chkThuNganTuyChonBaoCaoBHYT.isSelected()) continue;
            if (!isBhyt && !chkThuNganTuyChonBaoCaoVienPhi2.isSelected()) continue;

            int soLuongDongChiTiet = r.soDong();
            if (soLuongDongChiTiet > 0 && !chkThuNganTuyChonBaoCaoBHYT2.isSelected() && !chkThuNganTuyChonBaoCaoDichVu.isSelected() && !chkThuNganTuyChonBaoCaoVienPhi.isSelected()) continue;
            if (soLuongDongChiTiet > 0 && !((chkThuNganTuyChonBaoCaoBHYT2.isSelected() && r.soLuotBHYT() > 0)
                    || (chkThuNganTuyChonBaoCaoDichVu.isSelected() && (r.soDichVu() > 0 || "DICH_VU_YEU_CAU".equalsIgnoreCase(subj)))
                    || (chkThuNganTuyChonBaoCaoVienPhi.isSelected() && r.soKhoanPhi() > 0))) continue;

            String dieuTri = Objects.toString(r.loaiDieuTri(), "").toUpperCase(Locale.ROOT);
            boolean noiTru = dieuTri.contains("NOI_TRU");
            boolean kham = Objects.toString(r.loaiKham(), "").toUpperCase(Locale.ROOT).contains("KHÁM");
            if (noiTru && !chkThuNganTuyChonBaoCaoNoiTru.isSelected()) continue;
            if (!noiTru && kham && !chkThuNganTuyChonBaoCaoKhamBenh.isSelected()) continue;
            if (!noiTru && !kham && !chkThuNganTuyChonBaoCaoNgoaiTru.isSelected()) continue;
            String loaiBanGhi = Objects.toString(cmpThuNganTuyChonBaoCaoBanGhiHopChon.getSelectedItem(), "");
            if ("Nội trú".equals(loaiBanGhi) && !noiTru) continue;
            if ("Ngoại trú".equals(loaiBanGhi) && (noiTru || kham)) continue;
            if ("Khám bệnh".equals(loaiBanGhi) && !kham) continue;
            boolean daDong = r.daChot();
            if (daDong && !chkThuNganTuyChonBaoCaoDaChotSoLieu.isSelected()) continue;
            if (!daDong && !chkThuNganTuyChonBaoCaoChuaChotSoLieu.isSelected()) continue;

            if (!matchesLinkFilters(r)) continue;

            var ngaySinh = r.ngaySinh();
            String namChuoi = ngaySinh == null ? "" : String.valueOf(ngaySinh.getYear());
            String gioiTinh = r.gioiTinh();
            boolean laNu = "F".equalsIgnoreCase(gioiTinh) || "NU".equalsIgnoreCase(gioiTinh) || "NỮ".equalsIgnoreCase(gioiTinh);
            String sinhNam = laNu ? "" : namChuoi;
            String sinhNu = laNu ? namChuoi : "";

            BigDecimal soTien = r.soTien();
            String ghiChu = r.ghiChu();
            if (ghiChu == null || ghiChu.isBlank()) ghiChu = chkThuNganTuyChonBaoCaoTrongChiTietDichVu.isSelected() ? r.tomTatDichVu() : "";
            else if (chkThuNganTuyChonBaoCaoTrongChiTietDichVu.isSelected() && r.tomTatDichVu() != null
                    && !r.tomTatDichVu().isBlank()) ghiChu += " | " + r.tomTatDichVu();

            String pm = r.phuongThucThanhToan();
            String tenPhuongThucThanhToan = "TIEN_MAT".equalsIgnoreCase(pm) ? "Tiền mặt"
                    : "CHUYEN_KHOAN".equalsIgnoreCase(pm) ? "Chuyển khoản" : pm;

            cacDongIn.add(new BaoCaoDoanhThuPhieuThuInHopThoai.ReceiptPrintRow(
                    r.tenThuNgan(),
                    r.maPhieuThu(),
                    r.thoiDiemPhieuThu(),
                    r.ngayKham(),
                    r.tenBenhNhan(),
                    sinhNam,
                    sinhNu,
                    r.diaChi(),
                    tamUng ? "Tạm ứng" : hoanTra ? "Hoàn ứng" : "Thu tiền",
                    String.valueOf(r.idHoaDon()),
                    tenPhuongThucThanhToan,
                    ghiChu,
                    cancelled ? soTien : BigDecimal.ZERO,
                    cancelled ? "Đã hủy" : "",
                    cancelled ? BigDecimal.ZERO : soTien,
                    r.soTienHoanTien(),
                    r.soTienTamUng(),
                    BigDecimal.ZERO,
                    r.soTienGiamGia(),
                    r.lyDoGiamGia()
            ));
        }

        new BaoCaoDoanhThuPhieuThuInHopThoai(
                this,
                cacDongIn,
                rdoThuNganTuyChonBaoCaoNhomTheoThuNgan.isSelected() ? "CASHIER" : rdoThuNganTuyChonBaoCaoNhomTheoNgay.isSelected() ? "DATE" : "NONE",
                chkThuNganTuyChonBaoCaoChiTrongNhom.isSelected(),
                khoang[0],
                khoang[1]).setVisible(true);
        if (!chkThuNganTuyChonBaoCaoTiepTucLayBaoCao.isSelected()) dispose();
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
        LocalDateTime tu = parseRequiredDt(txtThuNganTuyChonBaoCaoTuTruong.getText(), "Từ ngày");
        LocalDateTime to = parseRequiredDt(txtThuNganTuyChonBaoCaoDenTruong.getText(), "Đến ngày");
        if (to.getSecond() == 0 && to.getNano() == 0) to = to.plusSeconds(59);
        if (tu.isAfter(to)) throw new IllegalArgumentException("Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.");
        return new LocalDateTime[]{tu, to};
    }

    // Phân tích bắt buộc dt
    private static LocalDateTime parseRequiredDt(String value, String label) {
        try {
            return LocalDateTime.parse(value == null ? "" : value.trim(), DINH_DANG_NGAY_GIO);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(label + " không hợp lệ. Định dạng cần dùng: HH:mm dd/MM/yyyy.");
        }
    }

    // Cập nhật thời gian controls
    private void updateTimeControls() {
        boolean enabled = chkThuNganTuyChonBaoCaoTimTheo.isSelected();
        cmpThuNganTuyChonBaoCaoThoiGianCheDoHopChon.setEnabled(enabled);
        cmpThuNganTuyChonBaoCaoBanGhiHopChon.setEnabled(true);
        boolean khoangKichHoat = enabled && !"(Tất cả thời gian)".equals(cmpThuNganTuyChonBaoCaoThoiGianCheDoHopChon.getSelectedItem());
        rdoThuNganTuyChonBaoCaoTuNgay.setEnabled(khoangKichHoat);
        rdoThuNganTuyChonBaoCaoThang.setEnabled(khoangKichHoat);
        rdoThuNganTuyChonBaoCaoQuy.setEnabled(khoangKichHoat);
        boolean tuyChinhKhoang = khoangKichHoat && rdoThuNganTuyChonBaoCaoTuNgay.isSelected();
        txtThuNganTuyChonBaoCaoTuTruong.setEnabled(tuyChinhKhoang);
        txtThuNganTuyChonBaoCaoDenTruong.setEnabled(tuyChinhKhoang);
        cmpThuNganTuyChonBaoCaoThangHopChon.setEnabled(khoangKichHoat && rdoThuNganTuyChonBaoCaoThang.isSelected());
        cmpThuNganTuyChonBaoCaoThangNamHopChon.setEnabled(khoangKichHoat && rdoThuNganTuyChonBaoCaoThang.isSelected());
        cmpThuNganTuyChonBaoCaoQuyHopChon.setEnabled(khoangKichHoat && rdoThuNganTuyChonBaoCaoQuy.isSelected());
        cmpThuNganTuyChonBaoCaoQuyNamHopChon.setEnabled(khoangKichHoat && rdoThuNganTuyChonBaoCaoQuy.isSelected());
    }

    // Kiểm tra có tồn tại any đang chọn
    private static boolean hasAnySelected(JCheckBox... boxes) {
        for (JCheckBox chkThuNganTuyChonBaoCaoTuyChon : boxes) if (chkThuNganTuyChonBaoCaoTuyChon.isSelected()) return true;
        return false;
    }

    // Xử lý matches link các bộ lọc
    private boolean matchesLinkFilters(IBaoCaoDoanhThuVienPhiRepository.ReceiptReportRow r) {
        for (var boLoc : daChonLienKetCacBoLoc.entrySet()) {
            String giaTri = switch (boLoc.getKey()) {
                case "account", "detailAccount" -> r.loaiDoiTuong();
                case "payment", "detailPayment" -> r.phuongThucThanhToan();
                case "cashier" -> r.tenThuNgan();
                case "department" -> r.khoa();
                case "room" -> r.phong();
                case "examType" -> r.loaiKham();
                case "book" -> r.soPhieuThu();
                case "weekday" -> {
                    LocalDateTime ts = r.thoiDiemPhieuThu();
                    yield ts == null ? "" : switch (ts.getDayOfWeek()) {
                        case MONDAY -> "Thứ Hai"; case TUESDAY -> "Thứ Ba"; case WEDNESDAY -> "Thứ Tư";
                        case THURSDAY -> "Thứ Năm"; case FRIDAY -> "Thứ Sáu"; case SATURDAY -> "Thứ Bảy";
                        case SUNDAY -> "Chủ Nhật";
                    };
                }
                case "receiptType", "detailReceiptType" -> {
                    boolean tamUng = r.tongSoTienTamUng().compareTo(BigDecimal.ZERO) > 0;
                    boolean hoanTra = r.tongSoTienHoan().compareTo(BigDecimal.ZERO) > 0;
                    yield tamUng ? "Tạm ứng" : hoanTra ? "Hoàn ứng" : "Thu tiền";
                }
                default -> "";
            };
            String normalized = Objects.toString(giaTri, "").trim();
            if (boLoc.getValue().stream().noneMatch(v -> v.equalsIgnoreCase(normalized))) return false;
        }
        return true;
    }

    // Phân tích năm
    private static int parseYear(String s) {
        try {
            return Integer.parseInt(s.replaceAll("\\D+", ""));
        } catch (Exception ex) {
            return LocalDate.now().getYear();
        }
    }

    // Phân tích dt
    private static LocalDateTime parseDt(String s, LocalDateTime fallback) {
        try {
            return LocalDateTime.parse(s == null ? "" : s.trim(), DINH_DANG_NGAY_GIO);
        } catch (DateTimeParseException ex) {
            return fallback;
        }
    }

    // Gán khoảng thời gian số ngày
    private void setRangeDays(int startOffset, int endOffset) {
        LocalDate homNay = LocalDate.now();
        setRange(homNay.plusDays(startOffset), homNay.plusDays(endOffset));
    }

    // Gán khoảng thời gian
    private void setRange(LocalDate start, LocalDate end) {
        chkThuNganTuyChonBaoCaoTimTheo.setSelected(true);
        cmpThuNganTuyChonBaoCaoThoiGianCheDoHopChon.setSelectedItem("Ngày thu tiền");
        rdoThuNganTuyChonBaoCaoTuNgay.setSelected(true);
        txtThuNganTuyChonBaoCaoTuTruong.setText("00:00 " + start.format(NGAY_DINH_DANG));
        txtThuNganTuyChonBaoCaoDenTruong.setText("23:59 " + end.format(NGAY_DINH_DANG));
    }

    // Xử lý nhanh link
    private JLabel quickLink(String text, Runnable action) {
        JLabel lblThuNganTuyChonBaoCaoThongTin3 = new JLabel("<html><u>" + text + "</u></html>");
        lblThuNganTuyChonBaoCaoThongTin3.setFont(UngDungPhongChu.THAN);
        lblThuNganTuyChonBaoCaoThongTin3.setForeground(LIEN_KET_XANH_DUONG);
        lblThuNganTuyChonBaoCaoThongTin3.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblThuNganTuyChonBaoCaoThongTin3.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { action.run(); }
        });
        return lblThuNganTuyChonBaoCaoThongTin3;
    }

    // Lọc link
    private JLabel filterLink(String text) {
        String khoa2 = switch (text) {
            case "Lọc theo nhóm tài khoản" -> "account";
            case "Lọc theo sổ thu" -> "book";
            case "Lọc theo hình thức phiếu thu" -> "payment";
            case "Lọc theo loại phiếu thu" -> "receiptType";
            case "Lọc theo thu ngân" -> "cashier";
            case "Lọc theo khoa" -> "department";
            case "Lọc theo phòng chỉ định" -> "room";
            case "Lọc theo đối tượng chi tiết" -> "detailAccount";
            case "Lọc theo loại phiếu thu chi tiết" -> "detailReceiptType";
            case "Lọc theo thứ" -> "weekday";
            case "Lọc theo loại công khám" -> "examType";
            default -> "unsupported";
        };
        return quickLink(text, () -> {
            if ("unsupported".equals(khoa2)) {
                JOptionPane.showMessageDialog(this,
                        "Cơ sở dữ liệu hiện chưa có thông tin sổ thu để lọc.", text, JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            List<String> tuyChon = loadFilterOptions(khoa2);
            if (tuyChon.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Không có giá trị để lọc.", text, JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            JList<String> cmpThuNganTuyChonBaoCaoDanhSach = new JList<>(tuyChon.toArray(String[]::new));
            cmpThuNganTuyChonBaoCaoDanhSach.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
            Set<String> hienTai2 = daChonLienKetCacBoLoc.getOrDefault(khoa2, Set.of());
            int[] daChon = new ArrayList<>(tuyChon).stream().filter(hienTai2::contains)
                    .mapToInt(tuyChon::indexOf).toArray();
            cmpThuNganTuyChonBaoCaoDanhSach.setSelectedIndices(daChon);
            int ketQua = JOptionPane.showConfirmDialog(this, new JScrollPane(cmpThuNganTuyChonBaoCaoDanhSach), text,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (ketQua == JOptionPane.OK_OPTION) {
                List<String> cacGiaTri = cmpThuNganTuyChonBaoCaoDanhSach.getSelectedValuesList();
                if (cacGiaTri.isEmpty()) daChonLienKetCacBoLoc.remove(khoa2);
                else daChonLienKetCacBoLoc.put(khoa2, new LinkedHashSet<>(cacGiaTri));
            }
        });
    }

    // Tải bộ lọc các tùy chọn
    private List<String> loadFilterOptions(String key) {
        if ("receiptType".equals(key) || "detailReceiptType".equals(key))
            return List.of("Thu tiền", "Tạm ứng", "Hoàn ứng");
        if ("weekday".equals(key))
            return List.of("Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ Nhật");

        var nguCanh = KhamBenhPhienNguCanh.current();
        try {
            return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BaoCaoDoanhThuHandler(congDoc)).getGiaTriLocPhieuThu(nguCanh == null ? 1 : nguCanh.idCoSo(), key);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "Không tải được danh sách lọc: " + ex.getMessage(),
                    tieuDeBaoCao, JOptionPane.ERROR_MESSAGE);
            return List.of();
        }
    }

    // Định kiểu giao diện
    private static <T extends AbstractButton> T style(T cmpThuNganTuyChonBaoCaoNut) {
        cmpThuNganTuyChonBaoCaoNut.setOpaque(false);
        cmpThuNganTuyChonBaoCaoNut.setFont(UngDungPhongChu.THAN);
        cmpThuNganTuyChonBaoCaoNut.setAlignmentX(Component.LEFT_ALIGNMENT);
        return cmpThuNganTuyChonBaoCaoNut;
    }

    // Xử lý dọc cột
    private static JPanel verticalCol() {
        JPanel pnlThuNganTuyChonBaoCaoKhung = new JPanel();
        pnlThuNganTuyChonBaoCaoKhung.setLayout(new BoxLayout(pnlThuNganTuyChonBaoCaoKhung, BoxLayout.Y_AXIS));
        pnlThuNganTuyChonBaoCaoKhung.setOpaque(false);
        return pnlThuNganTuyChonBaoCaoKhung;
    }

    // Xử lý lbl
    private static JLabel lbl(String text) {
        JLabel lblThuNganTuyChonBaoCaoThongTin2 = new JLabel(text);
        lblThuNganTuyChonBaoCaoThongTin2.setFont(UngDungPhongChu.THAN);
        return lblThuNganTuyChonBaoCaoThongTin2;
    }

    // Xử lý bold lbl
    private static JLabel boldLbl(String text) {
        JLabel lblThuNganTuyChonBaoCaoThongTin = new JLabel(text);
        lblThuNganTuyChonBaoCaoThongTin.setFont(UngDungPhongChu.THAN_DAM);
        lblThuNganTuyChonBaoCaoThongTin.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lblThuNganTuyChonBaoCaoThongTin;
    }

    // Dựng cửa sổ tiêu đề
    private static String buildWindowTitle() {
        String nguoiDung = Objects.toString(NguoiDungPhien.getInstance().getFullName(), "").trim();
        if (nguoiDung.isEmpty()) nguoiDung = "Quản Trị Hệ Thống";
        return "Tùy chọn — " + BaoCaoDoanhThuPhieuThuInHopThoai.TIEU_DE + " — Người đăng nhập: " + nguoiDung;
    }
}
