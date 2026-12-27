package vn.clinicmanagement.desktop.modules.pharmacy.baocao;

import vn.clinicmanagement.application.inventory.handler.BaoCaoNhaThuocHandler;

import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.FilterItem;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.LoaiBaoCao;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.XuatNhapTonOptions;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Hộp thoại Tùy Chọn Báo Cáo Xuất Nhập Tồn (khớp giao diện EHC - Tùy Chọn Báo Cáo). */
public final class TuyChonBaoCaoXuatNhapTonThuocBieuMau extends JPanel {

    public interface ConfirmListener {
        void confirmNhaThuocBaoCaoXuatNhapTon(LocalDateTime from, LocalDateTime to, XuatNhapTonOptions options);
    }

    private static final DateTimeFormatter DINH_DANG = DateTimeFormatter.ofPattern("HH:mm dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final Color LIEN_KET_XANH_DUONG = new Color(10, 86, 179);

    private final INhaThuocBaoCaoRepository baoCaoDoc;
    private final ConfirmListener xacNhanBoLangNghe;
    private final LoaiBaoCao nhomBaoCao;
    private Runnable dongHanhDong;

    // Thời gian lấy báo cáo
    private final JRadioButton rdoNhaThuocTuyChonBaoCaoTuNgay = new JRadioButton("Từ ngày", true);
    private final JRadioButton rdoNhaThuocTuyChonBaoCaoThang = new JRadioButton("Tháng");
    private final JRadioButton rdoNhaThuocTuyChonBaoCaoQuy = new JRadioButton("Quý");
    private final JTextField txtNhaThuocTuyChonBaoCaoTu = new JTextField(13);
    private final JTextField txtNhaThuocTuyChonBaoCaoDen = new JTextField(13);
    private final JComboBox<String> cmpNhaThuocTuyChonBaoCaoThang = new JComboBox<>();
    private final JComboBox<String> cmpNhaThuocTuyChonBaoCaoThangNam = new JComboBox<>();
    private final JComboBox<String> cmpNhaThuocTuyChonBaoCaoQuy = new JComboBox<>(new String[]{"Quý I", "Quý II", "Quý III", "Quý IV"});
    private final JComboBox<String> cmpNhaThuocTuyChonBaoCaoQuyNam = new JComboBox<>();

    // Nhóm dữ liệu
    private final JRadioButton rdoNhaThuocTuyChonBaoCaoKhongNhomDuLieu = new JRadioButton("Không nhóm dữ liệu", true);
    private final JRadioButton rdoNhaThuocTuyChonBaoCaoLoaiThuocVatTu = new JRadioButton("Loại thuốc, vật tư");
    private final JRadioButton rdoNhaThuocTuyChonBaoCaoPhongLuu = new JRadioButton("Phòng lưu");
    private final JRadioButton rdoNhaThuocTuyChonBaoCaoNhaCungCap = new JRadioButton("Nhà cung cấp");
    private final JRadioButton rdoNhaThuocTuyChonBaoCaoNguoiNhap = new JRadioButton("Người nhập");
    private final JRadioButton rdoNhaThuocTuyChonBaoCaoNguoiXuat = new JRadioButton("Người xuất");
    private final JRadioButton rdoNhaThuocTuyChonBaoCaoNhomDuocLy = new JRadioButton("Nhóm dược lý");
    private final JComboBox<String> cmpNhaThuocTuyChonBaoCaoSapXep = new JComboBox<>(new String[]{
            "", "Tên thuốc", "Mã thuốc", "Giá trị tồn giảm dần", "Số lượng tồn giảm dần"
    });

    // Tùy chọn
    private final JCheckBox chkNhaThuocTuyChonBaoCaoInGopKhiCungMa = new JCheckBox("In gộp khi cùng mã");
    private final JCheckBox chkNhaThuocTuyChonBaoCaoInGopKhiCungMa2 = new JCheckBox("In gộp khi cùng mã, giá, số lô, HSD, SĐK");
    private final JCheckBox chkNhaThuocTuyChonBaoCaoInCaThuocVatTu = new JCheckBox("In cả thuốc/vật tư đã khóa");
    private final JComboBox<String> cmpNhaThuocTuyChonBaoCaoInCheDo = new JComboBox<>(new String[]{
            "In tất cả", "Chỉ in hàng có phát sinh", "Chỉ in hàng còn tồn > 0", "Chỉ in hàng tồn = 0"
    });
    private final JCheckBox chkNhaThuocTuyChonBaoCaoChiInTheoNguoiDung = new JCheckBox("Chỉ in theo người dùng đang đăng nhập");

    // Bộ lọc liên kết
    private String nhaCungCapBoLoc = "";
    private String nguoiThucHienBoLoc = "";
    private String nguonBoLoc = "";
    private List<Integer> daChonKhoCacMa = List.of();
    private final JButton btnNhaThuocTuyChonBaoCaoDongY = new JButton("✓  OK");

    public TuyChonBaoCaoXuatNhapTonThuocBieuMau(
            INhaThuocBaoCaoRepository reportRead,
            LocalDateTime initialFrom,
            LocalDateTime initialTo,
            ConfirmListener confirmListener
    ) {
        this(reportRead, initialFrom, initialTo, LoaiBaoCao.XUAT_NHAP_TON, confirmListener);
    }

    public TuyChonBaoCaoXuatNhapTonThuocBieuMau(INhaThuocBaoCaoRepository reportRead,
            LocalDateTime initialFrom, LocalDateTime initialTo, LoaiBaoCao loai, ConfirmListener confirmListener) {
        this.nhomBaoCao = Objects.requireNonNull(loai).nhomChinh();
        this.baoCaoDoc = reportRead;
        this.xacNhanBoLangNghe = Objects.requireNonNull(confirmListener, "confirmListener");

        setLayout(new BorderLayout(0, 8));
        setBackground(Color.WHITE);
        setBorder(new EmptyBorder(10, 14, 12, 14));
        setPreferredSize(new Dimension(760, 415));

        JLabel lblNhaThuocTuyChonBaoCaoCao = new JLabel(nhomBaoCao.title().toUpperCase(java.util.Locale.ROOT));
        lblNhaThuocTuyChonBaoCaoCao.setFont(UngDungPhongChu.THAN_DAM.deriveFont(15f));
        lblNhaThuocTuyChonBaoCaoCao.setForeground(new Color(163, 29, 36));
        add(lblNhaThuocTuyChonBaoCaoCao, BorderLayout.NORTH);

        JPanel pnlNhaThuocTuyChonBaoCaoGiua = new JPanel();
        pnlNhaThuocTuyChonBaoCaoGiua.setLayout(new BoxLayout(pnlNhaThuocTuyChonBaoCaoGiua, BoxLayout.Y_AXIS));
        pnlNhaThuocTuyChonBaoCaoGiua.setOpaque(false);
        var thoiGian = buildTimeSection(initialFrom, initialTo);
        if (nhomBaoCao == LoaiBaoCao.THU_HOI_KHA_DUNG) {
            setEnabledDeep(thoiGian, false);
            thoiGian.setBorder(createTitledPanel("Tồn hiện tại · Hết hạn hoặc cận hạn trong 30 ngày tới").getBorder());
        }
        pnlNhaThuocTuyChonBaoCaoGiua.add(thoiGian);
        pnlNhaThuocTuyChonBaoCaoGiua.add(Box.createVerticalStrut(6));
        pnlNhaThuocTuyChonBaoCaoGiua.add(buildGroupSection());
        pnlNhaThuocTuyChonBaoCaoGiua.add(Box.createVerticalStrut(6));
        pnlNhaThuocTuyChonBaoCaoGiua.add(buildOptionsSection());
        add(pnlNhaThuocTuyChonBaoCaoGiua, BorderLayout.CENTER);

        JPanel pnlNhaThuocTuyChonBaoCaoDuoi = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pnlNhaThuocTuyChonBaoCaoDuoi.setOpaque(false);
        btnNhaThuocTuyChonBaoCaoDongY.setFont(UngDungPhongChu.THAN_DAM);
        btnNhaThuocTuyChonBaoCaoDongY.setPreferredSize(new Dimension(112, 32));
        btnNhaThuocTuyChonBaoCaoDongY.setBackground(new Color(242, 246, 250));
        btnNhaThuocTuyChonBaoCaoDongY.setFocusPainted(false);
        btnNhaThuocTuyChonBaoCaoDongY.setBorder(new LineBorder(new Color(145, 165, 185)));
        btnNhaThuocTuyChonBaoCaoDongY.addActionListener(e -> confirm());
        pnlNhaThuocTuyChonBaoCaoDuoi.add(btnNhaThuocTuyChonBaoCaoDongY);
        add(pnlNhaThuocTuyChonBaoCaoDuoi, BorderLayout.SOUTH);
        boolean xnt = nhomBaoCao == LoaiBaoCao.XUAT_NHAP_TON;
        boolean nhap = nhomBaoCao == LoaiBaoCao.PHIEU_NHAP_NCC;
        boolean ton = nhomBaoCao == LoaiBaoCao.THU_HOI_KHA_DUNG;
        rdoNhaThuocTuyChonBaoCaoNhaCungCap.setEnabled(xnt || nhap);
        rdoNhaThuocTuyChonBaoCaoNguoiNhap.setEnabled(xnt || nhap);
        rdoNhaThuocTuyChonBaoCaoNguoiXuat.setEnabled(xnt || (!nhap && !ton));
        chkNhaThuocTuyChonBaoCaoInGopKhiCungMa.setEnabled(xnt);
        chkNhaThuocTuyChonBaoCaoInGopKhiCungMa2.setEnabled(xnt);
        cmpNhaThuocTuyChonBaoCaoInCheDo.setEnabled(xnt);
        chkNhaThuocTuyChonBaoCaoChiInTheoNguoiDung.setEnabled(!ton);
        if (!xnt) {
            cmpNhaThuocTuyChonBaoCaoSapXep.removeAllItems();
            for (String text : new String[]{"", "Tên thuốc", "Mã thuốc", "Giá trị giảm dần", "Số lượng giảm dần"})
                cmpNhaThuocTuyChonBaoCaoSapXep.addItem(text);
        }
    }

    private static void setEnabledDeep(Component c, boolean enabled) {
        c.setEnabled(enabled);
        if (c instanceof Container container) for (Component child : container.getComponents()) setEnabledDeep(child, enabled);
    }

    // Gán đóng thao tác
    public void setCloseAction(Runnable closeAction) {
        this.dongHanhDong = closeAction;
    }

    // Lấy nút ok
    public JButton getBtnOk() {
        return btnNhaThuocTuyChonBaoCaoDongY;
    }

    // Lấy chk include đã khóa
    public JCheckBox getChkIncludeLocked() {
        return chkNhaThuocTuyChonBaoCaoInCaThuocVatTu;
    }

    // Lấy cbo in mode
    public JComboBox<String> getCboPrintMode() {
        return cmpNhaThuocTuyChonBaoCaoInCheDo;
    }

    // Lấy rad kho
    public JRadioButton getRadWarehouse() {
        return rdoNhaThuocTuyChonBaoCaoPhongLuu;
    }

    // Dựng thời gian mục
    private JPanel buildTimeSection(LocalDateTime initialFrom, LocalDateTime initialTo) {
        JPanel pnlNhaThuocTuyChonBaoCaoNoiDung4 = createTitledPanel("Thời gian lấy báo cáo");
        pnlNhaThuocTuyChonBaoCaoNoiDung4.setLayout(new BorderLayout(12, 0));

        ButtonGroup bg = new ButtonGroup();
        bg.add(rdoNhaThuocTuyChonBaoCaoTuNgay);
        bg.add(rdoNhaThuocTuyChonBaoCaoThang);
        bg.add(rdoNhaThuocTuyChonBaoCaoQuy);

        LocalDate homNay = initialFrom != null ? initialFrom.toLocalDate() : LocalDate.now();
        txtNhaThuocTuyChonBaoCaoTu.setText((initialFrom != null ? initialFrom : homNay.atStartOfDay()).format(DINH_DANG));
        txtNhaThuocTuyChonBaoCaoDen.setText((initialTo != null ? initialTo : LocalDateTime.of(homNay, LocalTime.of(23, 59))).format(DINH_DANG));

        for (int m = 1; m <= 12; m++) cmpNhaThuocTuyChonBaoCaoThang.addItem("Tháng " + m);
        cmpNhaThuocTuyChonBaoCaoThang.setSelectedIndex(homNay.getMonthValue() - 1);

        int hienTaiNam = LocalDate.now().getYear();
        for (int y = hienTaiNam - 5; y <= hienTaiNam + 1; y++) {
            cmpNhaThuocTuyChonBaoCaoThangNam.addItem("Năm " + y);
            cmpNhaThuocTuyChonBaoCaoQuyNam.addItem("Năm " + y);
        }
        cmpNhaThuocTuyChonBaoCaoThangNam.setSelectedItem("Năm " + homNay.getYear());
        cmpNhaThuocTuyChonBaoCaoQuyNam.setSelectedItem("Năm " + homNay.getYear());
        cmpNhaThuocTuyChonBaoCaoQuy.setSelectedIndex((homNay.getMonthValue() - 1) / 3);

        JPanel pnlNhaThuocTuyChonBaoCaoTrai = new JPanel(new GridBagLayout());
        pnlNhaThuocTuyChonBaoCaoTrai.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(2, 4, 2, 6);
        g.anchor = GridBagConstraints.WEST;

        g.gridx = 0; g.gridy = 0; pnlNhaThuocTuyChonBaoCaoTrai.add(rdoNhaThuocTuyChonBaoCaoTuNgay, g);
        g.gridx = 1; pnlNhaThuocTuyChonBaoCaoTrai.add(txtNhaThuocTuyChonBaoCaoTu, g);
        g.gridx = 2; pnlNhaThuocTuyChonBaoCaoTrai.add(new JLabel("Đến ngày"), g);
        g.gridx = 3; pnlNhaThuocTuyChonBaoCaoTrai.add(txtNhaThuocTuyChonBaoCaoDen, g);

        g.gridx = 0; g.gridy = 1; pnlNhaThuocTuyChonBaoCaoTrai.add(rdoNhaThuocTuyChonBaoCaoThang, g);
        g.gridx = 1; pnlNhaThuocTuyChonBaoCaoTrai.add(cmpNhaThuocTuyChonBaoCaoThang, g);
        g.gridx = 2; pnlNhaThuocTuyChonBaoCaoTrai.add(new JLabel("Năm"), g);
        g.gridx = 3; pnlNhaThuocTuyChonBaoCaoTrai.add(cmpNhaThuocTuyChonBaoCaoThangNam, g);

        g.gridx = 0; g.gridy = 2; pnlNhaThuocTuyChonBaoCaoTrai.add(rdoNhaThuocTuyChonBaoCaoQuy, g);
        g.gridx = 1; pnlNhaThuocTuyChonBaoCaoTrai.add(cmpNhaThuocTuyChonBaoCaoQuy, g);
        g.gridx = 2; pnlNhaThuocTuyChonBaoCaoTrai.add(new JLabel("Năm"), g);
        g.gridx = 3; pnlNhaThuocTuyChonBaoCaoTrai.add(cmpNhaThuocTuyChonBaoCaoQuyNam, g);

        styleRadio(rdoNhaThuocTuyChonBaoCaoTuNgay, rdoNhaThuocTuyChonBaoCaoThang, rdoNhaThuocTuyChonBaoCaoQuy);
        cmpNhaThuocTuyChonBaoCaoThang.setPreferredSize(new Dimension(130, 22));
        cmpNhaThuocTuyChonBaoCaoThangNam.setPreferredSize(new Dimension(130, 22));
        cmpNhaThuocTuyChonBaoCaoQuy.setPreferredSize(new Dimension(130, 22));
        cmpNhaThuocTuyChonBaoCaoQuyNam.setPreferredSize(new Dimension(130, 22));

        JPanel pnlNhaThuocTuyChonBaoCaoLienKet = new JPanel(new GridLayout(3, 2, 16, 4));
        pnlNhaThuocTuyChonBaoCaoLienKet.setOpaque(false);
        pnlNhaThuocTuyChonBaoCaoLienKet.add(createLink("Trong Ngày", () -> setDatePreset(LocalDate.now(), LocalDate.now())));
        pnlNhaThuocTuyChonBaoCaoLienKet.add(createLink("Hôm Qua", () -> setDatePreset(LocalDate.now().minusDays(1), LocalDate.now().minusDays(1))));
        pnlNhaThuocTuyChonBaoCaoLienKet.add(createLink("Trong Tuần", () -> setDatePreset(LocalDate.now().with(DayOfWeek.MONDAY), LocalDate.now())));
        pnlNhaThuocTuyChonBaoCaoLienKet.add(createLink("7 Ngày Gần Đây", () -> setDatePreset(LocalDate.now().minusDays(6), LocalDate.now())));
        pnlNhaThuocTuyChonBaoCaoLienKet.add(createLink("Trong Tháng", () -> setDatePreset(LocalDate.now().withDayOfMonth(1), LocalDate.now())));
        pnlNhaThuocTuyChonBaoCaoLienKet.add(createLink("30 Ngày Gần Đây", () -> setDatePreset(LocalDate.now().minusDays(29), LocalDate.now())));

        pnlNhaThuocTuyChonBaoCaoNoiDung4.add(pnlNhaThuocTuyChonBaoCaoTrai, BorderLayout.WEST);
        pnlNhaThuocTuyChonBaoCaoNoiDung4.add(pnlNhaThuocTuyChonBaoCaoLienKet, BorderLayout.CENTER);
        return pnlNhaThuocTuyChonBaoCaoNoiDung4;
    }

    // Dựng nhóm mục
    private JPanel buildGroupSection() {
        JPanel pnlNhaThuocTuyChonBaoCaoNoiDung3 = createTitledPanel("Nhóm dữ liệu");
        pnlNhaThuocTuyChonBaoCaoNoiDung3.setLayout(new GridBagLayout());
        ButtonGroup bg = new ButtonGroup();
        JRadioButton[] cacNutLuaChon = {rdoNhaThuocTuyChonBaoCaoKhongNhomDuLieu, rdoNhaThuocTuyChonBaoCaoLoaiThuocVatTu, rdoNhaThuocTuyChonBaoCaoPhongLuu, rdoNhaThuocTuyChonBaoCaoNhaCungCap, rdoNhaThuocTuyChonBaoCaoNguoiNhap, rdoNhaThuocTuyChonBaoCaoNguoiXuat, rdoNhaThuocTuyChonBaoCaoNhomDuocLy};
        for (JRadioButton rdoNhaThuocTuyChonBaoCaoLuaChon2 : cacNutLuaChon) bg.add(rdoNhaThuocTuyChonBaoCaoLuaChon2);
        styleRadio(cacNutLuaChon);

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(2, 6, 2, 14);
        g.anchor = GridBagConstraints.WEST;
        g.weightx = 1;

        g.gridx = 0; g.gridy = 0; pnlNhaThuocTuyChonBaoCaoNoiDung3.add(rdoNhaThuocTuyChonBaoCaoKhongNhomDuLieu, g);
        g.gridx = 1; pnlNhaThuocTuyChonBaoCaoNoiDung3.add(rdoNhaThuocTuyChonBaoCaoLoaiThuocVatTu, g);
        g.gridx = 2; pnlNhaThuocTuyChonBaoCaoNoiDung3.add(rdoNhaThuocTuyChonBaoCaoPhongLuu, g);

        g.gridx = 0; g.gridy = 1; pnlNhaThuocTuyChonBaoCaoNoiDung3.add(rdoNhaThuocTuyChonBaoCaoNhaCungCap, g);
        g.gridx = 1; pnlNhaThuocTuyChonBaoCaoNoiDung3.add(rdoNhaThuocTuyChonBaoCaoNguoiNhap, g);
        g.gridx = 2; pnlNhaThuocTuyChonBaoCaoNoiDung3.add(rdoNhaThuocTuyChonBaoCaoNguoiXuat, g);

        g.gridx = 0; g.gridy = 2; pnlNhaThuocTuyChonBaoCaoNoiDung3.add(rdoNhaThuocTuyChonBaoCaoNhomDuocLy, g);
        JPanel pnlNhaThuocTuyChonBaoCaoSapXepHop = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pnlNhaThuocTuyChonBaoCaoSapXepHop.setOpaque(false);
        JLabel lblNhaThuocTuyChonBaoCaoSapXep = new JLabel("Sắp xếp");
        lblNhaThuocTuyChonBaoCaoSapXep.setFont(UngDungPhongChu.THAN);
        cmpNhaThuocTuyChonBaoCaoSapXep.setPreferredSize(new Dimension(210, 22));
        pnlNhaThuocTuyChonBaoCaoSapXepHop.add(lblNhaThuocTuyChonBaoCaoSapXep);
        pnlNhaThuocTuyChonBaoCaoSapXepHop.add(cmpNhaThuocTuyChonBaoCaoSapXep);
        g.gridx = 1; g.gridwidth = 2; g.fill = GridBagConstraints.HORIZONTAL;
        pnlNhaThuocTuyChonBaoCaoNoiDung3.add(pnlNhaThuocTuyChonBaoCaoSapXepHop, g);
        return pnlNhaThuocTuyChonBaoCaoNoiDung3;
    }

    // Dựng các tùy chọn mục
    private JPanel buildOptionsSection() {
        JPanel pnlNhaThuocTuyChonBaoCaoNoiDung = createTitledPanel("Tùy chọn");
        pnlNhaThuocTuyChonBaoCaoNoiDung.setLayout(new GridBagLayout());
        chkNhaThuocTuyChonBaoCaoInGopKhiCungMa.setOpaque(false);
        chkNhaThuocTuyChonBaoCaoInGopKhiCungMa2.setOpaque(false);
        chkNhaThuocTuyChonBaoCaoInCaThuocVatTu.setOpaque(false);
        chkNhaThuocTuyChonBaoCaoChiInTheoNguoiDung.setOpaque(false);
        chkNhaThuocTuyChonBaoCaoInGopKhiCungMa.setFont(UngDungPhongChu.THAN);
        chkNhaThuocTuyChonBaoCaoInGopKhiCungMa2.setFont(UngDungPhongChu.THAN);
        chkNhaThuocTuyChonBaoCaoInCaThuocVatTu.setFont(UngDungPhongChu.THAN);
        chkNhaThuocTuyChonBaoCaoChiInTheoNguoiDung.setFont(UngDungPhongChu.THAN);

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(3, 6, 3, 10);
        g.anchor = GridBagConstraints.WEST;
        g.weightx = 1;

        g.gridx = 0; g.gridy = 0; pnlNhaThuocTuyChonBaoCaoNoiDung.add(chkNhaThuocTuyChonBaoCaoInGopKhiCungMa, g);
        g.gridx = 1; pnlNhaThuocTuyChonBaoCaoNoiDung.add(chkNhaThuocTuyChonBaoCaoInGopKhiCungMa2, g);
        g.gridx = 2; pnlNhaThuocTuyChonBaoCaoNoiDung.add(chkNhaThuocTuyChonBaoCaoInCaThuocVatTu, g);

        JPanel pnlNhaThuocTuyChonBaoCaoCheDoHop = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pnlNhaThuocTuyChonBaoCaoCheDoHop.setOpaque(false);
        JLabel lblNhaThuocTuyChonBaoCaoTuyChonInXuatNhap = new JLabel(nhomBaoCao == LoaiBaoCao.XUAT_NHAP_TON ? "Tùy chọn in xuất nhập tồn" : "Phạm vi dữ liệu");
        lblNhaThuocTuyChonBaoCaoTuyChonInXuatNhap.setFont(UngDungPhongChu.THAN);
        cmpNhaThuocTuyChonBaoCaoInCheDo.setPreferredSize(new Dimension(210, 22));
        pnlNhaThuocTuyChonBaoCaoCheDoHop.add(lblNhaThuocTuyChonBaoCaoTuyChonInXuatNhap);
        pnlNhaThuocTuyChonBaoCaoCheDoHop.add(cmpNhaThuocTuyChonBaoCaoInCheDo);
        g.gridx = 0; g.gridy = 1; g.gridwidth = 2;
        pnlNhaThuocTuyChonBaoCaoNoiDung.add(pnlNhaThuocTuyChonBaoCaoCheDoHop, g);
        g.gridx = 2; g.gridwidth = 1;
        pnlNhaThuocTuyChonBaoCaoNoiDung.add(chkNhaThuocTuyChonBaoCaoChiInTheoNguoiDung, g);

        JPanel pnlNhaThuocTuyChonBaoCaoBoLocLienKet = new JPanel(new GridLayout(1, 4, 12, 0));
        pnlNhaThuocTuyChonBaoCaoBoLocLienKet.setOpaque(false);
        boolean xnt = nhomBaoCao == LoaiBaoCao.XUAT_NHAP_TON;
        boolean ton = nhomBaoCao == LoaiBaoCao.THU_HOI_KHA_DUNG;
        var nhaCungCap = createLink("Lọc theo nhà cung cấp", this::chooseSupplierFilter);
        nhaCungCap.setEnabled(xnt || nhomBaoCao == LoaiBaoCao.PHIEU_NHAP_NCC);
        var nguoi = createLink("Lọc theo người nhập, xuất", this::chooseActorFilter);
        nguoi.setEnabled(!ton);
        var nguon = createLink("Lọc theo loại phiếu", this::chooseSourceFilter);
        nguon.setEnabled(!ton);
        pnlNhaThuocTuyChonBaoCaoBoLocLienKet.add(nhaCungCap);
        pnlNhaThuocTuyChonBaoCaoBoLocLienKet.add(nguoi);
        pnlNhaThuocTuyChonBaoCaoBoLocLienKet.add(createLink("Tổng hợp nhiều kho", this::chooseWarehouses));
        pnlNhaThuocTuyChonBaoCaoBoLocLienKet.add(nguon);
        g.gridx = 0; g.gridy = 2; g.gridwidth = 3; g.fill = GridBagConstraints.HORIZONTAL;
        pnlNhaThuocTuyChonBaoCaoNoiDung.add(pnlNhaThuocTuyChonBaoCaoBoLocLienKet, g);
        return pnlNhaThuocTuyChonBaoCaoNoiDung;
    }

    // Gán ngày preset
    private void setDatePreset(LocalDate from, LocalDate to) {
        rdoNhaThuocTuyChonBaoCaoTuNgay.setSelected(true);
        txtNhaThuocTuyChonBaoCaoTu.setText(from.atStartOfDay().format(DINH_DANG));
        txtNhaThuocTuyChonBaoCaoDen.setText(LocalDateTime.of(to, LocalTime.of(23, 59)).format(DINH_DANG));
    }

    // Chọn hàm cung cấp dữ liệu bộ lọc
    private void chooseSupplierFilter() {
        var auth = KhamBenhPhienNguCanh.current();
        List<FilterItem> cacPhanTu = (baoCaoDoc != null && auth != null) ? vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BaoCaoNhaThuocHandler(baoCaoDoc)).getDanhSachNhaCungCap(auth.idCoSo()) : List.of();
        String daChon = promptFilterValue("Lọc theo nhà cung cấp", "Nhập hoặc chọn tên nhà cung cấp (để trống = tất cả):",
                cacPhanTu.stream().map(FilterItem::ten).toList(), nhaCungCapBoLoc);
        if (daChon != null) nhaCungCapBoLoc = daChon;
    }

    // Chọn actor bộ lọc
    private void chooseActorFilter() {
        var auth = KhamBenhPhienNguCanh.current();
        List<FilterItem> cacPhanTu = (baoCaoDoc != null && auth != null) ? vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BaoCaoNhaThuocHandler(baoCaoDoc)).getDanhSachNguoiThucHien(auth.idCoSo()) : List.of();
        String daChon = promptFilterValue("Lọc theo người nhập, xuất", "Nhập hoặc chọn nhân viên (để trống = tất cả):",
                cacPhanTu.stream().map(FilterItem::ten).toList(), nguoiThucHienBoLoc);
        if (daChon != null) nguoiThucHienBoLoc = daChon;
    }

    // Chọn mã nguồn bộ lọc
    private void chooseSourceFilter() {
        String daChon = promptFilterValue("Lọc theo nguồn nhập", "Chọn hoặc nhập trạng thái/nguồn nhập (để trống = tất cả):",
                nhomBaoCao == LoaiBaoCao.PHIEU_NHAP_NCC ? List.of("NHAP_NCC", "DA_NHAP", "HOAN_THANH")
                        : List.of("XUAT_DON", "XUAT_LE", "BAN_THUOC", "TRA_NCC", "NHAP_TRA_BENH_NHAN", "CHUYEN_KHO"), nguonBoLoc);
        if (daChon != null) nguonBoLoc = daChon;
    }

    // Chọn warehouses
    private void chooseWarehouses() {
        var auth = KhamBenhPhienNguCanh.current();
        List<FilterItem> cacPhanTu = (baoCaoDoc != null && auth != null) ? vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BaoCaoNhaThuocHandler(baoCaoDoc)).getDanhSachKho(auth.idCoSo()) : List.of();
        if (cacPhanTu.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Không có danh sách kho để tổng hợp.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JPanel pnlNhaThuocTuyChonBaoCaoKhung = new JPanel();
        pnlNhaThuocTuyChonBaoCaoKhung.setLayout(new BoxLayout(pnlNhaThuocTuyChonBaoCaoKhung, BoxLayout.Y_AXIS));
        List<JCheckBox> cacKiemTra = new ArrayList<>();
        for (FilterItem wh : cacPhanTu) {
            JCheckBox chkNhaThuocTuyChonBaoCaoLuaChon = new JCheckBox(wh.ten(), daChonKhoCacMa.contains(wh.id()));
            cacKiemTra.add(chkNhaThuocTuyChonBaoCaoLuaChon);
            pnlNhaThuocTuyChonBaoCaoKhung.add(chkNhaThuocTuyChonBaoCaoLuaChon);
        }
        int res = JOptionPane.showConfirmDialog(this, new JScrollPane(pnlNhaThuocTuyChonBaoCaoKhung), "Tổng hợp nhiều kho", JOptionPane.OK_CANCEL_OPTION);
        if (res == JOptionPane.OK_OPTION) {
            List<Integer> keTiep = new ArrayList<>();
            for (int i = 0; i < cacPhanTu.size(); i++) {
                if (cacKiemTra.get(i).isSelected()) keTiep.add(cacPhanTu.get(i).id());
            }
            daChonKhoCacMa = List.copyOf(keTiep);
        }
    }

    // Hỏi xác nhận bộ lọc giá trị
    private String promptFilterValue(String title, String message, List<String> suggestions, String currentValue) {
        JComboBox<String> cmpNhaThuocTuyChonBaoCaoDieuKhien = new JComboBox<>();
        cmpNhaThuocTuyChonBaoCaoDieuKhien.setEditable(true);
        cmpNhaThuocTuyChonBaoCaoDieuKhien.addItem("");
        for (String s : suggestions) {
            if (s != null && !s.isBlank()) cmpNhaThuocTuyChonBaoCaoDieuKhien.addItem(s);
        }
        cmpNhaThuocTuyChonBaoCaoDieuKhien.setSelectedItem(currentValue == null ? "" : currentValue);
        JPanel pnlNhaThuocTuyChonBaoCaoNoiDung2 = new JPanel(new BorderLayout(0, 6));
        pnlNhaThuocTuyChonBaoCaoNoiDung2.add(new JLabel(message), BorderLayout.NORTH);
        pnlNhaThuocTuyChonBaoCaoNoiDung2.add(cmpNhaThuocTuyChonBaoCaoDieuKhien, BorderLayout.CENTER);
        int res = JOptionPane.showConfirmDialog(this, pnlNhaThuocTuyChonBaoCaoNoiDung2, title, JOptionPane.OK_CANCEL_OPTION);
        if (res != JOptionPane.OK_OPTION) return null;
        return Objects.toString(cmpNhaThuocTuyChonBaoCaoDieuKhien.getEditor().getItem(), "").trim();
    }

    // Xác nhận
    private void confirm() {
        LocalDateTime[] khoang;
        try {
            khoang = resolveDateRange();
        } catch (IllegalArgumentException ex) {
            if (isShowing()) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Kiểm tra ngày", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }
        String nhomTheo = rdoNhaThuocTuyChonBaoCaoLoaiThuocVatTu.isSelected() ? "ITEM_TYPE"
                : rdoNhaThuocTuyChonBaoCaoPhongLuu.isSelected() ? "WAREHOUSE"
                : rdoNhaThuocTuyChonBaoCaoNhaCungCap.isSelected() ? "SUPPLIER"
                : rdoNhaThuocTuyChonBaoCaoNguoiNhap.isSelected() ? "IMPORTER"
                : rdoNhaThuocTuyChonBaoCaoNguoiXuat.isSelected() ? "EXPORTER"
                : rdoNhaThuocTuyChonBaoCaoNhomDuocLy.isSelected() ? "PHARMACY_GROUP"
                : "NONE";
        String sapXepTheo = switch (cmpNhaThuocTuyChonBaoCaoSapXep.getSelectedIndex()) {
            case 1 -> "NAME";
            case 2 -> "CODE";
            case 3 -> "STOCK_VALUE_DESC";
            case 4 -> "STOCK_QTY_DESC";
            default -> "";
        };
        String inBoLoc = switch (cmpNhaThuocTuyChonBaoCaoInCheDo.getSelectedIndex()) {
            case 1 -> "WITH_MOVEMENT";
            case 2 -> "STOCK_GT_ZERO";
            case 3 -> "STOCK_ZERO";
            default -> "ALL";
        };
        var auth = KhamBenhPhienNguCanh.current();
        Integer hienTaiMaNguoiDung = auth != null ? auth.idNhanVien() : null;
        XuatNhapTonOptions tuyChon = new XuatNhapTonOptions(
                nhomTheo,
                sapXepTheo,
                chkNhaThuocTuyChonBaoCaoInGopKhiCungMa.isSelected(),
                chkNhaThuocTuyChonBaoCaoInGopKhiCungMa2.isSelected(),
                chkNhaThuocTuyChonBaoCaoInCaThuocVatTu.isSelected(),
                inBoLoc,
                chkNhaThuocTuyChonBaoCaoChiInTheoNguoiDung.isSelected(),
                hienTaiMaNguoiDung,
                daChonKhoCacMa,
                nhaCungCapBoLoc,
                nguoiThucHienBoLoc,
                nguonBoLoc
        );
        if (dongHanhDong != null) dongHanhDong.run();
        xacNhanBoLangNghe.confirmNhaThuocBaoCaoXuatNhapTon(khoang[0], khoang[1], tuyChon);
    }

    // Xác định ngày khoảng thời gian
    private LocalDateTime[] resolveDateRange() {
        if (rdoNhaThuocTuyChonBaoCaoThang.isSelected()) {
            int thang = cmpNhaThuocTuyChonBaoCaoThang.getSelectedIndex() + 1;
            int nam = parseYear((String) cmpNhaThuocTuyChonBaoCaoThangNam.getSelectedItem());
            YearMonth ym = YearMonth.of(nam, thang);
            return new LocalDateTime[]{ym.atDay(1).atStartOfDay(), ym.atEndOfMonth().plusDays(1).atStartOfDay()};
        }
        if (rdoNhaThuocTuyChonBaoCaoQuy.isSelected()) {
            int batDauThang = cmpNhaThuocTuyChonBaoCaoQuy.getSelectedIndex() * 3 + 1;
            int nam = parseYear((String) cmpNhaThuocTuyChonBaoCaoQuyNam.getSelectedItem());
            LocalDate batDau = LocalDate.of(nam, batDauThang, 1);
            LocalDate ketThuc = batDau.plusMonths(3);
            return new LocalDateTime[]{batDau.atStartOfDay(), ketThuc.atStartOfDay()};
        }
        try {
            LocalDateTime tu = LocalDateTime.parse(txtNhaThuocTuyChonBaoCaoTu.getText().trim(), DINH_DANG);
            LocalDateTime to = LocalDateTime.parse(txtNhaThuocTuyChonBaoCaoDen.getText().trim(), DINH_DANG).plusMinutes(1);
            if (!tu.isBefore(to)) throw new IllegalArgumentException();
            return new LocalDateTime[]{tu, to};
        } catch (Exception ex) {
            throw new IllegalArgumentException("Ngày phải có dạng HH:mm dd/MM/yyyy và Từ ngày phải trước Đến ngày.");
        }
    }

    // Phân tích năm
    private static int parseYear(String label) {
        return Integer.parseInt(Objects.toString(label, "2023").replace("Năm", "").trim());
    }

    // Tạo titled khung
    private static JPanel createTitledPanel(String title) {
        JPanel pnlNhaThuocTuyChonBaoCaoKhung2 = new JPanel();
        pnlNhaThuocTuyChonBaoCaoKhung2.setOpaque(false);
        pnlNhaThuocTuyChonBaoCaoKhung2.setBorder(BorderFactory.createTitledBorder(
                new LineBorder(new Color(189, 202, 215)),
                title,
                TitledBorder.LEFT,
                TitledBorder.TOP,
                UngDungPhongChu.THAN,
                new Color(45, 58, 72)
        ));
        return pnlNhaThuocTuyChonBaoCaoKhung2;
    }

    // Định kiểu giao diện nút chọn
    private static void styleRadio(JRadioButton... radios) {
        for (JRadioButton rdoNhaThuocTuyChonBaoCaoLuaChon : radios) {
            rdoNhaThuocTuyChonBaoCaoLuaChon.setOpaque(false);
            rdoNhaThuocTuyChonBaoCaoLuaChon.setFont(UngDungPhongChu.THAN);
        }
    }

    // Tạo link
    private static JLabel createLink(String text, Runnable action) {
        JLabel lblNhaThuocTuyChonBaoCaoLienKet = new JLabel("<html><u>" + text + "</u></html>");
        lblNhaThuocTuyChonBaoCaoLienKet.setFont(UngDungPhongChu.THAN);
        lblNhaThuocTuyChonBaoCaoLienKet.setForeground(LIEN_KET_XANH_DUONG);
        lblNhaThuocTuyChonBaoCaoLienKet.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblNhaThuocTuyChonBaoCaoLienKet.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                if (lblNhaThuocTuyChonBaoCaoLienKet.isEnabled()) action.run();
            }
        });
        return lblNhaThuocTuyChonBaoCaoLienKet;
    }
}
