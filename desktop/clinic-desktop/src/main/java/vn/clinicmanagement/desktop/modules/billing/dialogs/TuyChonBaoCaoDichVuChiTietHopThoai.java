package vn.clinicmanagement.desktop.modules.billing.dialogs;

import vn.clinicmanagement.application.billing.handler.BaoCaoDoanhThuHandler;
import vn.clinicmanagement.desktop.modules.print.thungan.doanhthu.BaoCaoDoanhThuDichVuChiTietInHopThoai;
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
 * Hộp thoại "JTuongTech - Tùy Chọn Báo Cáo" dành riêng cho "Báo Cáo Doanh Thu Theo Dịch Vụ Chi Tiết (019)".
 * Tách riêng hoàn toàn khỏi TuyChonBaoCaoTheoDichVuHopThoai và gắn toàn bộ tùy chọn vào truy vấn clinicDb.
 */
public final class TuyChonBaoCaoDichVuChiTietHopThoai extends JDialog {
    private static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final Color LIEN_KET_XANH_DUONG = new Color(0, 78, 178);
    private static final Color XOA_DO = new Color(176, 40, 40);

    private final IBaoCaoDoanhThuVienPhiRepository congDoc;

    final JComboBox<String> cmpThuNganTuyChonBaoCaoTimKiemTheoHopChon = new JComboBox<>(new String[]{"Ngày tạo phiếu thu", "Ngày tiếp nhận", "Ngày lập hóa đơn"});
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
    final JRadioButton rdoThuNganTuyChonBaoCaoKhac = new JRadioButton("Khác");

    final JRadioButton rdoThuNganTuyChonBaoCaoKhongNhomDuLieu = new JRadioButton("Không nhóm dữ liệu", true);
    final JRadioButton rdoThuNganTuyChonBaoCaoNhomTheoNgay = new JRadioButton("Nhóm theo ngày");
    final JRadioButton rdoThuNganTuyChonBaoCaoNhomTheoPhongChiDinh = new JRadioButton("Nhóm theo phòng chỉ định");
    final JRadioButton rdoThuNganTuyChonBaoCaoNhomTheoPhongThucHien = new JRadioButton("Nhóm theo phòng thực hiện");
    final JRadioButton rdoThuNganTuyChonBaoCaoNhomTheoNhomTaiKhoan = new JRadioButton("Nhóm theo nhóm tài khoản");
    final JRadioButton rdoThuNganTuyChonBaoCaoNhomTheoLoaiDichVu = new JRadioButton("Nhóm theo loại dịch vụ");
    final JRadioButton rdoThuNganTuyChonBaoCaoNhomTheoNhomChiPhi = new JRadioButton("Nhóm theo nhóm chi phí BHYT/loại dịch vụ");

    final JCheckBox chkThuNganTuyChonBaoCaoChiTietBenhNhan = new JCheckBox("Chi tiết bệnh nhân");
    final JCheckBox chkThuNganTuyChonBaoCaoTrongGopChenhLechDich = new JCheckBox("In gộp chênh lệch dịch vụ");
    final JCheckBox chkThuNganTuyChonBaoCaoTiepTucLayBaoCao = new JCheckBox("Tiếp tục lấy báo cáo", true);

    private LocalDateTime tuyChinhKhacTu;
    private LocalDateTime tuyChinhKhacTo;
    private final Map<String, String> hoatDongCacBoLoc = new LinkedHashMap<>();
    private final Map<String, JLabel> boLocGiaTriCacNhan = new LinkedHashMap<>();

    public TuyChonBaoCaoDichVuChiTietHopThoai(Window owner, IBaoCaoDoanhThuVienPhiRepository readPort,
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

        JPanel pnlThuNganTuyChonBaoCaoThan = new JPanel();
        pnlThuNganTuyChonBaoCaoThan.setLayout(new BoxLayout(pnlThuNganTuyChonBaoCaoThan, BoxLayout.Y_AXIS));
        pnlThuNganTuyChonBaoCaoThan.setOpaque(false);
        pnlThuNganTuyChonBaoCaoThan.setBorder(new EmptyBorder(6, 12, 4, 12));
        pnlThuNganTuyChonBaoCaoThan.add(buildTimePanel());
        pnlThuNganTuyChonBaoCaoThan.add(Box.createVerticalStrut(6));
        pnlThuNganTuyChonBaoCaoThan.add(buildOptionsPanel());
        add(pnlThuNganTuyChonBaoCaoThan, BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        pack();
        setMinimumSize(new Dimension(790, 650));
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
        for (JRadioButton rdoThuNganTuyChonBaoCaoLuaChon : List.of(rdoThuNganTuyChonBaoCaoTuNgay, rdoThuNganTuyChonBaoCaoThang, rdoThuNganTuyChonBaoCaoQuy, rdoThuNganTuyChonBaoCaoKhac)) {
            tg.add(rdoThuNganTuyChonBaoCaoLuaChon);
            rdoThuNganTuyChonBaoCaoLuaChon.setOpaque(false);
            rdoThuNganTuyChonBaoCaoLuaChon.setFont(UngDungPhongChu.THAN);
        }
        for (JComboBox<?> cboThuNganTuyChonBaoCaoLuaChon : List.of(cmpThuNganTuyChonBaoCaoTimKiemTheoHopChon, cmpThuNganTuyChonBaoCaoBanGhiHopChon, cmpThuNganTuyChonBaoCaoThangHopChon, cmpThuNganTuyChonBaoCaoThangNamHopChon, cmpThuNganTuyChonBaoCaoQuyHopChon, cmpThuNganTuyChonBaoCaoQuyNamHopChon)) {
            cboThuNganTuyChonBaoCaoLuaChon.setFont(UngDungPhongChu.THAN);
            cboThuNganTuyChonBaoCaoLuaChon.setPreferredSize(new Dimension(150, 22));
        }
        txtThuNganTuyChonBaoCaoTuTruong.setFont(UngDungPhongChu.THAN);
        txtThuNganTuyChonBaoCaoTuTruong.setPreferredSize(new Dimension(150, 22));
        txtThuNganTuyChonBaoCaoDenTruong.setFont(UngDungPhongChu.THAN);
        txtThuNganTuyChonBaoCaoDenTruong.setPreferredSize(new Dimension(150, 22));

        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(2, 6, 2, 6);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;

        gc.gridy = 0; gc.gridx = 0; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung.add(lbl("Tìm theo"), gc);
        gc.gridx = 1; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung.add(cmpThuNganTuyChonBaoCaoTimKiemTheoHopChon, gc);
        gc.gridx = 2; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung.add(lbl("Bệnh án"), gc);
        gc.gridx = 3; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung.add(cmpThuNganTuyChonBaoCaoBanGhiHopChon, gc);
        gc.gridx = 4; gc.gridwidth = 2; gc.weightx = 0.5; pnlThuNganTuyChonBaoCaoKhung.add(Box.createHorizontalGlue(), gc);
        gc.gridwidth = 1;

        gc.gridy = 1; gc.gridx = 0; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung.add(rdoThuNganTuyChonBaoCaoTuNgay, gc);
        gc.gridx = 1; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung.add(txtThuNganTuyChonBaoCaoTuTruong, gc);
        gc.gridx = 2; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung.add(lbl("Đến ngày"), gc);
        gc.gridx = 3; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung.add(txtThuNganTuyChonBaoCaoDenTruong, gc);
        gc.gridx = 4; gc.weightx = 0.15; pnlThuNganTuyChonBaoCaoKhung.add(quickLink("Trong Ngày", () -> setRangeDays(0, 0)), gc);
        gc.gridx = 5; gc.weightx = 0.15; pnlThuNganTuyChonBaoCaoKhung.add(quickLink("Hôm Qua", () -> setRangeDays(-1, -1)), gc);

        gc.gridy = 2; gc.gridx = 0; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung.add(rdoThuNganTuyChonBaoCaoThang, gc);
        gc.gridx = 1; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung.add(cmpThuNganTuyChonBaoCaoThangHopChon, gc);
        gc.gridx = 2; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung.add(lbl("Năm"), gc);
        gc.gridx = 3; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung.add(cmpThuNganTuyChonBaoCaoThangNamHopChon, gc);
        gc.gridx = 4; gc.weightx = 0.15; pnlThuNganTuyChonBaoCaoKhung.add(quickLink("Trong Tuần", () -> {
            LocalDate hienTai = LocalDate.now();
            setRange(hienTai.with(DayOfWeek.MONDAY), hienTai);
        }), gc);
        gc.gridx = 5; gc.weightx = 0.15; pnlThuNganTuyChonBaoCaoKhung.add(quickLink("7 Ngày Gần Đây", () -> setRangeDays(-6, 0)), gc);

        gc.gridy = 3; gc.gridx = 0; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung.add(rdoThuNganTuyChonBaoCaoQuy, gc);
        gc.gridx = 1; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung.add(cmpThuNganTuyChonBaoCaoQuyHopChon, gc);
        gc.gridx = 2; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung.add(lbl("Năm"), gc);
        gc.gridx = 3; gc.weightx = 0.25; pnlThuNganTuyChonBaoCaoKhung.add(cmpThuNganTuyChonBaoCaoQuyNamHopChon, gc);
        gc.gridx = 4; gc.weightx = 0.15; pnlThuNganTuyChonBaoCaoKhung.add(quickLink("Trong Tháng", () -> {
            LocalDate hienTai = LocalDate.now();
            setRange(hienTai.withDayOfMonth(1), hienTai);
        }), gc);
        gc.gridx = 5; gc.weightx = 0.15; pnlThuNganTuyChonBaoCaoKhung.add(quickLink("30 Ngày Gần Đây", () -> setRangeDays(-29, 0)), gc);

        JLabel lblThuNganTuyChonBaoCaoChonNhieuKhoangThoiGian = quickLink("Chọn nhiều khoảng thời gian", this::pickOtherRange);
        gc.gridy = 4; gc.gridx = 0; gc.weightx = 0; pnlThuNganTuyChonBaoCaoKhung.add(rdoThuNganTuyChonBaoCaoKhac, gc);
        gc.gridx = 1; gc.gridwidth = 3; pnlThuNganTuyChonBaoCaoKhung.add(lblThuNganTuyChonBaoCaoChonNhieuKhoangThoiGian, gc);
        rdoThuNganTuyChonBaoCaoKhac.addActionListener(e -> pickOtherRange());

        return pnlThuNganTuyChonBaoCaoKhung;
    }

    // Dựng các tùy chọn khung
    private JPanel buildOptionsPanel() {
        JPanel pnlThuNganTuyChonBaoCaoKhung2 = new JPanel();
        pnlThuNganTuyChonBaoCaoKhung2.setLayout(new BoxLayout(pnlThuNganTuyChonBaoCaoKhung2, BoxLayout.Y_AXIS));
        pnlThuNganTuyChonBaoCaoKhung2.setOpaque(false);
        pnlThuNganTuyChonBaoCaoKhung2.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(195, 198, 204)),
                "Tùy chọn", TitledBorder.LEFT, TitledBorder.TOP,
                UngDungPhongChu.NHO, Color.DARK_GRAY));

        ButtonGroup grp = new ButtonGroup();
        for (JRadioButton rdoThuNganTuyChonBaoCaoLuaChon2 : List.of(rdoThuNganTuyChonBaoCaoKhongNhomDuLieu, rdoThuNganTuyChonBaoCaoNhomTheoNgay, rdoThuNganTuyChonBaoCaoNhomTheoPhongChiDinh, rdoThuNganTuyChonBaoCaoNhomTheoPhongThucHien,
                rdoThuNganTuyChonBaoCaoNhomTheoNhomTaiKhoan, rdoThuNganTuyChonBaoCaoNhomTheoLoaiDichVu, rdoThuNganTuyChonBaoCaoNhomTheoNhomChiPhi)) {
            grp.add(rdoThuNganTuyChonBaoCaoLuaChon2);
            rdoThuNganTuyChonBaoCaoLuaChon2.setOpaque(false);
            rdoThuNganTuyChonBaoCaoLuaChon2.setFont(UngDungPhongChu.THAN);
        }

        JPanel pnlThuNganTuyChonBaoCaoR1 = new JPanel(new GridLayout(1, 4, 8, 0));
        pnlThuNganTuyChonBaoCaoR1.setOpaque(false);
        pnlThuNganTuyChonBaoCaoR1.add(rdoThuNganTuyChonBaoCaoKhongNhomDuLieu);
        pnlThuNganTuyChonBaoCaoR1.add(rdoThuNganTuyChonBaoCaoNhomTheoNgay);
        pnlThuNganTuyChonBaoCaoR1.add(rdoThuNganTuyChonBaoCaoNhomTheoPhongChiDinh);
        pnlThuNganTuyChonBaoCaoR1.add(rdoThuNganTuyChonBaoCaoNhomTheoPhongThucHien);
        pnlThuNganTuyChonBaoCaoKhung2.add(pnlThuNganTuyChonBaoCaoR1);

        JPanel pnlThuNganTuyChonBaoCaoR2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 2));
        pnlThuNganTuyChonBaoCaoR2.setOpaque(false);
        pnlThuNganTuyChonBaoCaoR2.add(rdoThuNganTuyChonBaoCaoNhomTheoNhomTaiKhoan);
        pnlThuNganTuyChonBaoCaoR2.add(rdoThuNganTuyChonBaoCaoNhomTheoLoaiDichVu);
        pnlThuNganTuyChonBaoCaoR2.add(rdoThuNganTuyChonBaoCaoNhomTheoNhomChiPhi);
        pnlThuNganTuyChonBaoCaoKhung2.add(pnlThuNganTuyChonBaoCaoR2);

        JPanel pnlThuNganTuyChonBaoCaoR3 = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 2));
        pnlThuNganTuyChonBaoCaoR3.setOpaque(false);
        chkThuNganTuyChonBaoCaoChiTietBenhNhan.setOpaque(false);
        chkThuNganTuyChonBaoCaoChiTietBenhNhan.setFont(UngDungPhongChu.THAN);
        chkThuNganTuyChonBaoCaoTrongGopChenhLechDich.setOpaque(false);
        chkThuNganTuyChonBaoCaoTrongGopChenhLechDich.setFont(UngDungPhongChu.THAN);
        pnlThuNganTuyChonBaoCaoR3.add(chkThuNganTuyChonBaoCaoChiTietBenhNhan);
        pnlThuNganTuyChonBaoCaoR3.add(chkThuNganTuyChonBaoCaoTrongGopChenhLechDich);
        pnlThuNganTuyChonBaoCaoKhung2.add(pnlThuNganTuyChonBaoCaoR3);
        pnlThuNganTuyChonBaoCaoKhung2.add(Box.createVerticalStrut(4));

        String[][] cacDongBoLoc = {
                {"ORDER_ROOM", "Lọc phòng chỉ định"},
                {"EXEC_ROOM", "Lọc phòng thực hiện"},
                {"SVC_GROUP", "Lọc nhóm - loại dịch vụ"},
                {"SERVICE", "Lọc dịch vụ"},
                {"DRUG_SUPPLY", "Lọc thuốc, vật tư"},
                {"ACCT_GROUP", "Lọc nhóm tài khoản"},
                {"SVC_SUBJECT", "Lọc đối tượng dịch vụ"},
                {"RECEIPT_BOOK", "Lọc sổ thu"},
                {"CASHIER", "Lọc thu ngân"},
                {"BHYT_GROUP", "Lọc nhóm chi phí BHYT"},
                {"ORDER_DOCTOR", "Lọc nhân viên chỉ định"},
                {"PATIENT_SUBJECT", "Lọc đối tượng BN"}
        };

        JPanel pnlThuNganTuyChonBaoCaoLuoi = new JPanel(new GridBagLayout());
        pnlThuNganTuyChonBaoCaoLuoi.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(2, 6, 2, 6);
        gc.fill = GridBagConstraints.HORIZONTAL;
        for (int i = 0; i < cacDongBoLoc.length; i++) {
            String khoa = cacDongBoLoc[i][0];
            String nhan = cacDongBoLoc[i][1];

            JLabel lblThuNganTuyChonBaoCaoChonLienKet = quickLink(nhan, () -> chooseFilter(khoa, nhan));
            JLabel lblThuNganTuyChonBaoCaoGiaTriNhan = new JLabel("---");
            lblThuNganTuyChonBaoCaoGiaTriNhan.setFont(UngDungPhongChu.NHO);
            lblThuNganTuyChonBaoCaoGiaTriNhan.setForeground(XOA_DO);
            boLocGiaTriCacNhan.put(khoa, lblThuNganTuyChonBaoCaoGiaTriNhan);

            JLabel lblThuNganTuyChonBaoCaoBo = new JLabel("<html><u>Bỏ (X)</u></html>");
            lblThuNganTuyChonBaoCaoBo.setFont(UngDungPhongChu.NHO);
            lblThuNganTuyChonBaoCaoBo.setForeground(XOA_DO);
            lblThuNganTuyChonBaoCaoBo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            lblThuNganTuyChonBaoCaoBo.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                    hoatDongCacBoLoc.remove(khoa);
                    lblThuNganTuyChonBaoCaoGiaTriNhan.setText("---");
                }
            });

            gc.gridy = i;
            gc.gridx = 0; gc.weightx = 0.28; pnlThuNganTuyChonBaoCaoLuoi.add(lblThuNganTuyChonBaoCaoChonLienKet, gc);
            gc.gridx = 1; gc.weightx = 0.62; pnlThuNganTuyChonBaoCaoLuoi.add(lblThuNganTuyChonBaoCaoGiaTriNhan, gc);
            gc.gridx = 2; gc.weightx = 0.10; gc.anchor = GridBagConstraints.EAST; pnlThuNganTuyChonBaoCaoLuoi.add(lblThuNganTuyChonBaoCaoBo, gc);
            gc.anchor = GridBagConstraints.WEST;
        }
        pnlThuNganTuyChonBaoCaoKhung2.add(pnlThuNganTuyChonBaoCaoLuoi);
        return pnlThuNganTuyChonBaoCaoKhung2;
    }

    // Dựng phần chân
    private JPanel buildFooter() {
        JPanel pnlThuNganTuyChonBaoCaoChanTrang = new JPanel(new BorderLayout());
        pnlThuNganTuyChonBaoCaoChanTrang.setOpaque(false);
        pnlThuNganTuyChonBaoCaoChanTrang.setBorder(new EmptyBorder(4, 12, 8, 12));

        chkThuNganTuyChonBaoCaoTiepTucLayBaoCao.setOpaque(false);
        chkThuNganTuyChonBaoCaoTiepTucLayBaoCao.setFont(UngDungPhongChu.THAN);
        chkThuNganTuyChonBaoCaoTiepTucLayBaoCao.setForeground(new Color(180, 0, 0));
        pnlThuNganTuyChonBaoCaoChanTrang.add(chkThuNganTuyChonBaoCaoTiepTucLayBaoCao, BorderLayout.WEST);

        JButton btnThuNganTuyChonBaoCaoDongY = new JButton("✓ OK");
        btnThuNganTuyChonBaoCaoDongY.setFont(UngDungPhongChu.THAN_DAM);
        btnThuNganTuyChonBaoCaoDongY.setForeground(new Color(0, 110, 60));
        btnThuNganTuyChonBaoCaoDongY.setPreferredSize(new Dimension(92, 30));
        btnThuNganTuyChonBaoCaoDongY.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnThuNganTuyChonBaoCaoDongY.addActionListener(e -> chayThuNganBaoCaoChiTietDichVu());
        getRootPane().setDefaultButton(btnThuNganTuyChonBaoCaoDongY);
        pnlThuNganTuyChonBaoCaoChanTrang.add(btnThuNganTuyChonBaoCaoDongY, BorderLayout.EAST);
        return pnlThuNganTuyChonBaoCaoChanTrang;
    }

    // Chọn khác khoảng thời gian
    private void pickOtherRange() {
        String dauVao = JOptionPane.showInputDialog(this,
                "Nhập khoảng thời gian (vd: 00:00 01/11/2026 - 23:59 30/11/2026):",
                txtThuNganTuyChonBaoCaoTuTruong.getText() + " - " + txtThuNganTuyChonBaoCaoDenTruong.getText());
        if (dauVao == null || !dauVao.contains("-")) return;
        String[] cacPhan = dauVao.split("-", 2);
        tuyChinhKhacTu = parseDt(cacPhan[0], LocalDate.now().minusDays(30).atStartOfDay());
        tuyChinhKhacTo = parseDt(cacPhan[1], LocalDate.now().atTime(23, 59, 59));
        rdoThuNganTuyChonBaoCaoKhac.setSelected(true);
    }

    // Chọn bộ lọc
    private void chooseFilter(String key, String title) {
        var nguCanh = KhamBenhPhienNguCanh.current();
        int maCoSo = nguCanh == null ? 1 : nguCanh.idCoSo();
        List<String> tuyChon = new ArrayList<>();
        try {
            tuyChon.addAll(vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BaoCaoDoanhThuHandler(congDoc)).getGiaTriLocDichVu019(maCoSo, key));
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "Không tải được danh sách lọc: " + ex.getMessage(), title, JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (tuyChon.isEmpty()) {
            if ("PATIENT_SUBJECT".equals(key)) tuyChon.addAll(List.of("BHYT", "THU_PHI", "DICH_VU_YEU_CAU"));
            else if ("BHYT_GROUP".equals(key)) tuyChon.addAll(List.of("Trong danh mục BHYT", "Ngoài danh mục / Thu phí"));
        }

        if (tuyChon.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Chưa có dữ liệu cho \"" + title + "\".", title, JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Object daChon = JOptionPane.showInputDialog(this, title + ":", title, JOptionPane.PLAIN_MESSAGE,
                null, tuyChon.toArray(), tuyChon.get(0));
        if (daChon instanceof String val) {
            hoatDongCacBoLoc.put(key, val);
            boLocGiaTriCacNhan.get(key).setText(val);
        }
    }

    // Chạy báo cáo
    private void chayThuNganBaoCaoChiTietDichVu() {
        LocalDateTime[] khoang = resolveDateRange();
        var nguCanh = KhamBenhPhienNguCanh.current();
        int maCoSo = nguCanh == null ? 1 : nguCanh.idCoSo();

        List<IBaoCaoDoanhThuVienPhiRepository.Service019RawRow> tho;
        try {
            tho = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BaoCaoDoanhThuHandler(congDoc)).getBaoCaoDichVu019(maCoSo, cmpThuNganTuyChonBaoCaoTimKiemTheoHopChon.getSelectedIndex(), khoang[0], khoang[1]);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "Không tải được báo cáo doanh thu dịch vụ chi tiết: " + ex.getMessage(),
                    "Báo Cáo Doanh Thu Theo Dịch Vụ Chi Tiết (019)", JOptionPane.ERROR_MESSAGE);
            return;
        }

        List<BaoCaoDoanhThuDichVuChiTietInHopThoai.DetailedServiceRow> cacDong = new ArrayList<>();
        String rec = Objects.toString(cmpThuNganTuyChonBaoCaoBanGhiHopChon.getSelectedItem(), "");
        for (var r : tho) {
            String hinhThuc = r.loaiDieuTri().toUpperCase(Locale.ROOT);
            String dangKy = r.loaiKham().toUpperCase(Locale.ROOT);
            if ("Nội trú".equals(rec) && !hinhThuc.contains("NOI_TRU")) continue;
            if ("Ngoại trú".equals(rec) && hinhThuc.contains("NOI_TRU")) continue;
            if ("Khám bệnh".equals(rec) && !dangKy.contains("KHAM") && !dangKy.contains("KHÁM")) continue;

            if (hoatDongCacBoLoc.containsKey("ORDER_ROOM") && !hoatDongCacBoLoc.get("ORDER_ROOM").equals(r.tenPhong())) continue;
            if (hoatDongCacBoLoc.containsKey("EXEC_ROOM") && !hoatDongCacBoLoc.get("EXEC_ROOM").equals(r.tenPhong())) continue;
            if (hoatDongCacBoLoc.containsKey("SVC_GROUP") && !hoatDongCacBoLoc.get("SVC_GROUP").equals(r.loaiNhom())) continue;
            if (hoatDongCacBoLoc.containsKey("SERVICE") && !hoatDongCacBoLoc.get("SERVICE").equals(r.tenDichVu())) continue;
            if (hoatDongCacBoLoc.containsKey("DRUG_SUPPLY") && !hoatDongCacBoLoc.get("DRUG_SUPPLY").equals(r.tenDichVu())) continue;
            if (hoatDongCacBoLoc.containsKey("ACCT_GROUP") && !hoatDongCacBoLoc.get("ACCT_GROUP").equals(r.doiTuongDichVu())) continue;
            if (hoatDongCacBoLoc.containsKey("SVC_SUBJECT") && !r.doiTuongDichVu().toUpperCase(Locale.ROOT).contains(hoatDongCacBoLoc.get("SVC_SUBJECT"))) continue;
            if (hoatDongCacBoLoc.containsKey("RECEIPT_BOOK") && !hoatDongCacBoLoc.get("RECEIPT_BOOK").equals(r.soPhieuThu())) continue;
            if (hoatDongCacBoLoc.containsKey("CASHIER") && !hoatDongCacBoLoc.get("CASHIER").equals(r.tenThuNgan())) continue;
            if (hoatDongCacBoLoc.containsKey("ORDER_DOCTOR") && !hoatDongCacBoLoc.get("ORDER_DOCTOR").equals(r.nguoiThucHien())) continue;
            if (hoatDongCacBoLoc.containsKey("PATIENT_SUBJECT") && !r.doiTuongBenhNhan().toUpperCase(Locale.ROOT).contains(hoatDongCacBoLoc.get("PATIENT_SUBJECT"))) continue;
            if (hoatDongCacBoLoc.containsKey("BHYT_GROUP")) {
                boolean bhyt = r.doiTuongDichVu().toUpperCase(Locale.ROOT).contains("BHYT");
                if ("Trong danh mục BHYT".equals(hoatDongCacBoLoc.get("BHYT_GROUP")) && !bhyt) continue;
                if ("Ngoài danh mục / Thu phí".equals(hoatDongCacBoLoc.get("BHYT_GROUP")) && bhyt) continue;
            }

            String nhomBenNgoai = rdoThuNganTuyChonBaoCaoNhomTheoNgay.isSelected() ? r.ngayDangChu()
                    : (rdoThuNganTuyChonBaoCaoNhomTheoPhongChiDinh.isSelected() || rdoThuNganTuyChonBaoCaoNhomTheoPhongThucHien.isSelected()) ? r.tenPhong()
                    : rdoThuNganTuyChonBaoCaoNhomTheoNhomTaiKhoan.isSelected() ? r.doiTuongDichVu()
                    : rdoThuNganTuyChonBaoCaoNhomTheoLoaiDichVu.isSelected() ? formatGroupLabel(r.loaiNhom())
                    : rdoThuNganTuyChonBaoCaoNhomTheoNhomChiPhi.isSelected() ? (r.doiTuongDichVu().toUpperCase(Locale.ROOT).contains("BHYT") ? "BHYT" : "Thu phí") + " / " + formatGroupLabel(r.loaiNhom())
                    : "(Không nhóm dữ liệu)";

            cacDong.add(new BaoCaoDoanhThuDichVuChiTietInHopThoai.DetailedServiceRow(
                    nhomBenNgoai,
                    formatGroupLabel(r.loaiNhom()),
                    r.tenDichVu(),
                    r.tenBenhNhan(),
                    r.nguoiThucHien(),
                    r.soLuong(),
                    r.donGia(),
                    r.soTien(),
                    r.giamGia(),
                    r.soTienBenhNhanTra(),
                    r.daThanhToan()
            ));
        }

        new BaoCaoDoanhThuDichVuChiTietInHopThoai(
                this,
                cacDong,
                chkThuNganTuyChonBaoCaoChiTietBenhNhan.isSelected(),
                chkThuNganTuyChonBaoCaoTrongGopChenhLechDich.isSelected(),
                khoang[0],
                khoang[1]).setVisible(true);
        if (!chkThuNganTuyChonBaoCaoTiepTucLayBaoCao.isSelected()) dispose();
    }

    // Định dạng nhóm nhãn
    private static String formatGroupLabel(String code) {
        if (code == null) return "Khác";
        return switch (code.toUpperCase(Locale.ROOT)) {
            case "KHAM_BENH" -> "Khám bệnh";
            case "DICH_VU_CLS" -> "Chẩn đoán hình ảnh / CLS";
            case "DON_THUOC" -> "Thuốc";
            default -> code;
        };
    }

    // Xác định ngày khoảng thời gian
    private LocalDateTime[] resolveDateRange() {
        if (rdoThuNganTuyChonBaoCaoKhac.isSelected() && tuyChinhKhacTu != null && tuyChinhKhacTo != null) {
            return new LocalDateTime[]{tuyChinhKhacTu, tuyChinhKhacTo};
        }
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
    private static JLabel quickLink(String text, Runnable action) {
        JLabel lblThuNganTuyChonBaoCaoThongTin2 = new JLabel("<html><u>" + text + "</u></html>");
        lblThuNganTuyChonBaoCaoThongTin2.setFont(UngDungPhongChu.THAN);
        lblThuNganTuyChonBaoCaoThongTin2.setForeground(LIEN_KET_XANH_DUONG);
        lblThuNganTuyChonBaoCaoThongTin2.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblThuNganTuyChonBaoCaoThongTin2.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { action.run(); }
        });
        return lblThuNganTuyChonBaoCaoThongTin2;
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
        return "Tùy chọn — " + BaoCaoDoanhThuDichVuChiTietInHopThoai.TIEU_DE + " — Người đăng nhập: " + nguoiDung;
    }
}
