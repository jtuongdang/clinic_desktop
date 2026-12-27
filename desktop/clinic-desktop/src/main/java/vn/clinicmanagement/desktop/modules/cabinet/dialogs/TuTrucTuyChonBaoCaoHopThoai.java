package vn.clinicmanagement.desktop.modules.cabinet.dialogs;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.Objects;

/**
 * Hộp thoại "JTuongTech - Tùy Chọn Báo Cáo" mở khi bấm vào phiếu / chọn in báo cáo
 * trên màn hình Báo Cáo Xuất Nhập Tồn.
 */
public final class TuTrucTuyChonBaoCaoHopThoai extends JDialog {
    private static final Color VIEN_THANH_VIEN = new Color(200, 204, 210);
    private static final Color LIEN_KET_XANH_DUONG = new Color(0, 85, 200);

    final JRadioButton rdoTuTrucTuyChonBaoCaoTuNgay = new JRadioButton("Từ ngày", true);
    final JRadioButton rdoTuTrucTuyChonBaoCaoThang = new JRadioButton("Tháng");
    final JRadioButton rdoTuTrucTuyChonBaoCaoQuy = new JRadioButton("Quý");

    final JSpinner spnTuTrucTuyChonBaoCaoTuBoChonSo;
    final JSpinner spnTuTrucTuyChonBaoCaoDenBoChonSo;
    final JComboBox<String> cmpTuTrucTuyChonBaoCaoThangHopChon = new JComboBox<>();
    final JComboBox<String> cmpTuTrucTuyChonBaoCaoThangNamHopChon = new JComboBox<>();
    final JComboBox<String> cmpTuTrucTuyChonBaoCaoQuyHopChon = new JComboBox<>(new String[]{"Quý I", "Quý II", "Quý III", "Quý IV"});
    final JComboBox<String> cmpTuTrucTuyChonBaoCaoQuyNamHopChon = new JComboBox<>();

    final JRadioButton rdoTuTrucTuyChonBaoCaoKhongNhomDuLieu = new JRadioButton("Không nhóm dữ liệu", true);
    final JRadioButton rdoTuTrucTuyChonBaoCaoLoaiThuocVatTu = new JRadioButton("Loại thuốc, vật tư");
    final JRadioButton rdoTuTrucTuyChonBaoCaoPhongLuu = new JRadioButton("Phòng lưu");
    final JRadioButton rdoTuTrucTuyChonBaoCaoNhaCungCap = new JRadioButton("Nhà cung cấp");
    final JRadioButton rdoTuTrucTuyChonBaoCaoNguoiNhap = new JRadioButton("Người nhập");
    final JRadioButton rdoTuTrucTuyChonBaoCaoNguoiXuat = new JRadioButton("Người xuất");
    final JRadioButton rdoTuTrucTuyChonBaoCaoNhomDuocLy = new JRadioButton("Nhóm dược lý");

    final JCheckBox chkTuTrucTuyChonBaoCaoTrongGopKhiCungMa = new JCheckBox("In gộp khi cùng mã");
    final JCheckBox chkTuTrucTuyChonBaoCaoTrongGopKhiCungMa2 = new JCheckBox("In gộp khi cùng mã, giá, số lô, HSD, SĐK");
    final JCheckBox chkTuTrucTuyChonBaoCaoTrongCaThuocVatTu = new JCheckBox("In cả thuốc/vật tư đã khóa");
    final JComboBox<String> cmpTuTrucTuyChonBaoCaoInTuyChonHopChon = new JComboBox<>(new String[]{
            "In tất cả",
            "In cơ số lượng nhập hoặc xuất khác 0",
            "In có tổng nhập xuất khác 0",
            "In có tổng nhập, xuất hoặc tồn khác 0"
    });
    final JCheckBox chkTuTrucTuyChonBaoCaoChiTrongTheoNguoiDung = new JCheckBox("Chỉ in theo người dùng đang đăng nhập");
    private TuTrucBaoCaoTuyChon tuyChonDaXacNhan;

    public TuTrucBaoCaoTuyChon selectedOptions() { return tuyChonDaXacNhan; }

    public void setInitialRange(LocalDateTime from, LocalDateTime untilExclusive) {
        spnTuTrucTuyChonBaoCaoTuBoChonSo.setValue(Date.from(from.atZone(ZoneId.systemDefault()).toInstant()));
        spnTuTrucTuyChonBaoCaoDenBoChonSo.setValue(Date.from(untilExclusive.minusMinutes(1).atZone(ZoneId.systemDefault()).toInstant()));
    }

    public TuTrucTuyChonBaoCaoHopThoai(Window owner, Runnable onConfirm) {
        super(owner, buildTitle(), ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(new Color(245, 246, 248));

        LocalDate homNay = LocalDate.now();
        spnTuTrucTuyChonBaoCaoTuBoChonSo = dateTimeSpinner(homNay.atStartOfDay());
        spnTuTrucTuyChonBaoCaoDenBoChonSo = dateTimeSpinner(homNay.atTime(23, 59));

        for (int m = 1; m <= 12; m++) cmpTuTrucTuyChonBaoCaoThangHopChon.addItem("Tháng " + m);
        cmpTuTrucTuyChonBaoCaoThangHopChon.setSelectedIndex(homNay.getMonthValue() - 1);
        for (int y = homNay.getYear() - 5; y <= homNay.getYear() + 2; y++) {
            String nhan = "Năm " + y;
            cmpTuTrucTuyChonBaoCaoThangNamHopChon.addItem(nhan);
            cmpTuTrucTuyChonBaoCaoQuyNamHopChon.addItem(nhan);
        }
        cmpTuTrucTuyChonBaoCaoThangNamHopChon.setSelectedItem("Năm " + homNay.getYear());
        cmpTuTrucTuyChonBaoCaoQuyNamHopChon.setSelectedItem("Năm " + homNay.getYear());
        cmpTuTrucTuyChonBaoCaoQuyHopChon.setSelectedIndex((homNay.getMonthValue() - 1) / 3);

        // 1. Header
        JPanel pnlTuTrucTuyChonBaoCaoTieuDe = new JPanel(new BorderLayout());
        pnlTuTrucTuyChonBaoCaoTieuDe.setBackground(Color.WHITE);
        pnlTuTrucTuyChonBaoCaoTieuDe.setBorder(new MatteBorder(0, 0, 1, 0, VIEN_THANH_VIEN));
        JLabel lblTuTrucTuyChonBaoCaoCao = new JLabel("TÙY CHỌN BÁO CÁO");
        lblTuTrucTuyChonBaoCaoCao.setFont(UngDungPhongChu.MUC);
        lblTuTrucTuyChonBaoCaoCao.setForeground(new Color(175, 0, 0));
        lblTuTrucTuyChonBaoCaoCao.setBorder(new EmptyBorder(8, 12, 8, 12));
        pnlTuTrucTuyChonBaoCaoTieuDe.add(lblTuTrucTuyChonBaoCaoCao, BorderLayout.WEST);
        add(pnlTuTrucTuyChonBaoCaoTieuDe, BorderLayout.NORTH);

        // 2. Body sections
        JPanel pnlTuTrucTuyChonBaoCaoThan = new JPanel();
        pnlTuTrucTuyChonBaoCaoThan.setLayout(new BoxLayout(pnlTuTrucTuyChonBaoCaoThan, BoxLayout.Y_AXIS));
        pnlTuTrucTuyChonBaoCaoThan.setBackground(new Color(245, 246, 248));
        pnlTuTrucTuyChonBaoCaoThan.setBorder(new EmptyBorder(8, 10, 6, 10));

        pnlTuTrucTuyChonBaoCaoThan.add(buildTimeSection());
        pnlTuTrucTuyChonBaoCaoThan.add(Box.createVerticalStrut(6));
        pnlTuTrucTuyChonBaoCaoThan.add(buildGroupSection());
        pnlTuTrucTuyChonBaoCaoThan.add(Box.createVerticalStrut(6));
        pnlTuTrucTuyChonBaoCaoThan.add(buildOptionSection());
        for (AbstractButton btnTuTrucTuyChonBaoCaoTuyChon : new AbstractButton[]{rdoTuTrucTuyChonBaoCaoLoaiThuocVatTu, rdoTuTrucTuyChonBaoCaoPhongLuu, rdoTuTrucTuyChonBaoCaoNhaCungCap, rdoTuTrucTuyChonBaoCaoNguoiNhap,
                rdoTuTrucTuyChonBaoCaoNguoiXuat, rdoTuTrucTuyChonBaoCaoNhomDuocLy, chkTuTrucTuyChonBaoCaoTrongGopKhiCungMa2, chkTuTrucTuyChonBaoCaoTrongCaThuocVatTu, chkTuTrucTuyChonBaoCaoChiTrongTheoNguoiDung}) {
            btnTuTrucTuyChonBaoCaoTuyChon.setEnabled(false);
            btnTuTrucTuyChonBaoCaoTuyChon.setToolTipText("Nguồn báo cáo hiện chưa hỗ trợ tùy chọn này.");
        }
        JLabel lblTuTrucTuyChonBaoCaoApDungThoiGianGop = new JLabel("Áp dụng thời gian, gộp cùng mã và lọc số lượng. Mục màu xám chưa được hỗ trợ.");
        lblTuTrucTuyChonBaoCaoApDungThoiGianGop.setFont(UngDungPhongChu.NHO);
        pnlTuTrucTuyChonBaoCaoThan.add(lblTuTrucTuyChonBaoCaoApDungThoiGianGop);
        add(pnlTuTrucTuyChonBaoCaoThan, BorderLayout.CENTER);

        // 3. Footer
        JPanel pnlTuTrucTuyChonBaoCaoChanTrang = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 8));
        pnlTuTrucTuyChonBaoCaoChanTrang.setBackground(new Color(245, 246, 248));
        pnlTuTrucTuyChonBaoCaoChanTrang.setBorder(new MatteBorder(1, 0, 0, 0, VIEN_THANH_VIEN));
        JButton btnTuTrucTuyChonBaoCaoDongY = new JButton("OK", greenCheckIcon());
        btnTuTrucTuyChonBaoCaoDongY.setFont(UngDungPhongChu.THAN_DAM);
        btnTuTrucTuyChonBaoCaoDongY.setPreferredSize(new Dimension(102, 32));
        btnTuTrucTuyChonBaoCaoDongY.addActionListener(e -> {
            try {
                spnTuTrucTuyChonBaoCaoTuBoChonSo.commitEdit();
                spnTuTrucTuyChonBaoCaoDenBoChonSo.commitEdit();
                int cheDo = rdoTuTrucTuyChonBaoCaoThang.isSelected() ? 1 : rdoTuTrucTuyChonBaoCaoQuy.isSelected() ? 2 : 0;
                int nam = Integer.parseInt(Objects.toString(cheDo == 2 ? cmpTuTrucTuyChonBaoCaoQuyNamHopChon.getSelectedItem()
                        : cmpTuTrucTuyChonBaoCaoThangNamHopChon.getSelectedItem()).replace("Năm ", ""));
                int ky = cheDo == 2 ? cmpTuTrucTuyChonBaoCaoQuyHopChon.getSelectedIndex() + 1 : cmpTuTrucTuyChonBaoCaoThangHopChon.getSelectedIndex() + 1;
                var khoang = TuTrucBaoCaoTuyChon.period(cheDo, spinnerDateTime(spnTuTrucTuyChonBaoCaoTuBoChonSo),
                        spinnerDateTime(spnTuTrucTuyChonBaoCaoDenBoChonSo), nam, ky);
                tuyChonDaXacNhan = new TuTrucBaoCaoTuyChon(khoang[0], khoang[1], chkTuTrucTuyChonBaoCaoTrongGopKhiCungMa.isSelected(),
                        cmpTuTrucTuyChonBaoCaoInTuyChonHopChon.getSelectedIndex(), false);
            } catch (java.text.ParseException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, "Kiểm tra khoảng thời gian báo cáo. " + ex.getMessage());
                return;
            }
            dispose();
            if (onConfirm != null) onConfirm.run();
        });
        pnlTuTrucTuyChonBaoCaoChanTrang.add(btnTuTrucTuyChonBaoCaoDongY);
        add(pnlTuTrucTuyChonBaoCaoChanTrang, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(btnTuTrucTuyChonBaoCaoDongY);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "closeDialog");
        getRootPane().getActionMap().put("closeDialog", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { dispose(); }
        });
        TuTrucBaoCaoBoCuc.prepare(this, owner, pnlTuTrucTuyChonBaoCaoThan);
    }

    // Dựng thời gian mục
    private JPanel buildTimeSection() {
        JPanel pnlTuTrucTuyChonBaoCaoChua = sectionPanel("Thời gian lấy báo cáo");
        pnlTuTrucTuyChonBaoCaoChua.setLayout(new GridBagLayout());
        ButtonGroup bg = new ButtonGroup();
        for (JRadioButton rdoTuTrucTuyChonBaoCaoLuaChon2 : new JRadioButton[]{rdoTuTrucTuyChonBaoCaoTuNgay, rdoTuTrucTuyChonBaoCaoThang, rdoTuTrucTuyChonBaoCaoQuy}) {
            rdoTuTrucTuyChonBaoCaoLuaChon2.setFont(UngDungPhongChu.THAN);
            rdoTuTrucTuyChonBaoCaoLuaChon2.setOpaque(false);
            bg.add(rdoTuTrucTuyChonBaoCaoLuaChon2);
        }

        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(3, 4, 3, 6);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;

        // Row 0
        gc.gridy = 0;
        gc.gridx = 0; gc.weightx = 0; pnlTuTrucTuyChonBaoCaoChua.add(rdoTuTrucTuyChonBaoCaoTuNgay, gc);
        gc.gridx = 1; gc.weightx = 0; spnTuTrucTuyChonBaoCaoTuBoChonSo.setPreferredSize(new Dimension(176, 30)); pnlTuTrucTuyChonBaoCaoChua.add(spnTuTrucTuyChonBaoCaoTuBoChonSo, gc);
        gc.gridx = 2; gc.weightx = 0; JLabel lblTuTrucTuyChonBaoCaoDenNgay = new JLabel("Đến ngày"); lblTuTrucTuyChonBaoCaoDenNgay.setFont(UngDungPhongChu.THAN); pnlTuTrucTuyChonBaoCaoChua.add(lblTuTrucTuyChonBaoCaoDenNgay, gc);
        gc.gridx = 3; gc.weightx = 0; spnTuTrucTuyChonBaoCaoDenBoChonSo.setPreferredSize(new Dimension(176, 30)); pnlTuTrucTuyChonBaoCaoChua.add(spnTuTrucTuyChonBaoCaoDenBoChonSo, gc);
        gc.gridx = 4; gc.weightx = 0; pnlTuTrucTuyChonBaoCaoChua.add(quickLink("Trong Ngày", () -> setRange(LocalDate.now(), LocalDate.now())), gc);
        gc.gridx = 5; gc.weightx = 0; pnlTuTrucTuyChonBaoCaoChua.add(quickLink("Hôm Qua", () -> {
            LocalDate y = LocalDate.now().minusDays(1);
            setRange(y, y);
        }), gc);

        // Row 1
        gc.gridy = 1;
        gc.gridx = 0; gc.weightx = 0; pnlTuTrucTuyChonBaoCaoChua.add(rdoTuTrucTuyChonBaoCaoThang, gc);
        gc.gridx = 1; gc.weightx = 0; cmpTuTrucTuyChonBaoCaoThangHopChon.setFont(UngDungPhongChu.THAN); cmpTuTrucTuyChonBaoCaoThangHopChon.setPreferredSize(new Dimension(176, 30)); pnlTuTrucTuyChonBaoCaoChua.add(cmpTuTrucTuyChonBaoCaoThangHopChon, gc);
        gc.gridx = 2; gc.weightx = 0; JLabel lblTuTrucTuyChonBaoCaoNam = new JLabel("Năm"); lblTuTrucTuyChonBaoCaoNam.setFont(UngDungPhongChu.THAN); pnlTuTrucTuyChonBaoCaoChua.add(lblTuTrucTuyChonBaoCaoNam, gc);
        gc.gridx = 3; gc.weightx = 0; cmpTuTrucTuyChonBaoCaoThangNamHopChon.setFont(UngDungPhongChu.THAN); cmpTuTrucTuyChonBaoCaoThangNamHopChon.setPreferredSize(new Dimension(176, 30)); pnlTuTrucTuyChonBaoCaoChua.add(cmpTuTrucTuyChonBaoCaoThangNamHopChon, gc);
        gc.gridx = 4; gc.weightx = 0; pnlTuTrucTuyChonBaoCaoChua.add(quickLink("Trong Tuần", () -> {
            LocalDate hienTai = LocalDate.now();
            setRange(hienTai.with(DayOfWeek.MONDAY), hienTai);
        }), gc);
        gc.gridx = 5; gc.weightx = 0; pnlTuTrucTuyChonBaoCaoChua.add(quickLink("7 Ngày Gần Đây", () -> {
            LocalDate hienTai = LocalDate.now();
            setRange(hienTai.minusDays(6), hienTai);
        }), gc);

        // Row 2
        gc.gridy = 2;
        gc.gridx = 0; gc.weightx = 0; pnlTuTrucTuyChonBaoCaoChua.add(rdoTuTrucTuyChonBaoCaoQuy, gc);
        gc.gridx = 1; gc.weightx = 0; cmpTuTrucTuyChonBaoCaoQuyHopChon.setFont(UngDungPhongChu.THAN); cmpTuTrucTuyChonBaoCaoQuyHopChon.setPreferredSize(new Dimension(176, 30)); pnlTuTrucTuyChonBaoCaoChua.add(cmpTuTrucTuyChonBaoCaoQuyHopChon, gc);
        gc.gridx = 2; gc.weightx = 0; JLabel lblTuTrucTuyChonBaoCaoNam2 = new JLabel("Năm"); lblTuTrucTuyChonBaoCaoNam2.setFont(UngDungPhongChu.THAN); pnlTuTrucTuyChonBaoCaoChua.add(lblTuTrucTuyChonBaoCaoNam2, gc);
        gc.gridx = 3; gc.weightx = 0; cmpTuTrucTuyChonBaoCaoQuyNamHopChon.setFont(UngDungPhongChu.THAN); cmpTuTrucTuyChonBaoCaoQuyNamHopChon.setPreferredSize(new Dimension(176, 30)); pnlTuTrucTuyChonBaoCaoChua.add(cmpTuTrucTuyChonBaoCaoQuyNamHopChon, gc);
        gc.gridx = 4; gc.weightx = 0; pnlTuTrucTuyChonBaoCaoChua.add(quickLink("Trong Tháng", () -> {
            LocalDate hienTai = LocalDate.now();
            setRange(hienTai.withDayOfMonth(1), hienTai);
        }), gc);
        gc.gridx = 5; gc.weightx = 0; pnlTuTrucTuyChonBaoCaoChua.add(quickLink("30 Ngày Gần Đây", () -> {
            LocalDate hienTai = LocalDate.now();
            setRange(hienTai.minusDays(29), hienTai);
        }), gc);

        return pnlTuTrucTuyChonBaoCaoChua;
    }

    // Dựng nhóm mục
    private JPanel buildGroupSection() {
        JPanel pnlTuTrucTuyChonBaoCaoChua2 = sectionPanel("Nhóm dữ liệu");
        pnlTuTrucTuyChonBaoCaoChua2.setLayout(new GridLayout(3, 3, 8, 4));
        ButtonGroup bg = new ButtonGroup();
        JRadioButton[] cacNut = {
                rdoTuTrucTuyChonBaoCaoKhongNhomDuLieu, rdoTuTrucTuyChonBaoCaoLoaiThuocVatTu, rdoTuTrucTuyChonBaoCaoPhongLuu,
                rdoTuTrucTuyChonBaoCaoNhaCungCap, rdoTuTrucTuyChonBaoCaoNguoiNhap, rdoTuTrucTuyChonBaoCaoNguoiXuat,
                rdoTuTrucTuyChonBaoCaoNhomDuocLy
        };
        for (JRadioButton rdoTuTrucTuyChonBaoCaoLuaChon : cacNut) {
            rdoTuTrucTuyChonBaoCaoLuaChon.setFont(UngDungPhongChu.THAN);
            rdoTuTrucTuyChonBaoCaoLuaChon.setOpaque(false);
            bg.add(rdoTuTrucTuyChonBaoCaoLuaChon);
        }
        pnlTuTrucTuyChonBaoCaoChua2.add(rdoTuTrucTuyChonBaoCaoKhongNhomDuLieu);
        pnlTuTrucTuyChonBaoCaoChua2.add(rdoTuTrucTuyChonBaoCaoLoaiThuocVatTu);
        pnlTuTrucTuyChonBaoCaoChua2.add(rdoTuTrucTuyChonBaoCaoPhongLuu);
        pnlTuTrucTuyChonBaoCaoChua2.add(rdoTuTrucTuyChonBaoCaoNhaCungCap);
        pnlTuTrucTuyChonBaoCaoChua2.add(rdoTuTrucTuyChonBaoCaoNguoiNhap);
        pnlTuTrucTuyChonBaoCaoChua2.add(rdoTuTrucTuyChonBaoCaoNguoiXuat);
        pnlTuTrucTuyChonBaoCaoChua2.add(rdoTuTrucTuyChonBaoCaoNhomDuocLy);
        pnlTuTrucTuyChonBaoCaoChua2.add(new JLabel());
        pnlTuTrucTuyChonBaoCaoChua2.add(new JLabel());
        return pnlTuTrucTuyChonBaoCaoChua2;
    }

    // Dựng tùy chọn mục
    private JPanel buildOptionSection() {
        JPanel pnlTuTrucTuyChonBaoCaoChua3 = sectionPanel("Tùy chọn");
        pnlTuTrucTuyChonBaoCaoChua3.setLayout(new GridBagLayout());
        for (JCheckBox chkTuTrucTuyChonBaoCaoLuaChon : new JCheckBox[]{chkTuTrucTuyChonBaoCaoTrongGopKhiCungMa, chkTuTrucTuyChonBaoCaoTrongGopKhiCungMa2, chkTuTrucTuyChonBaoCaoTrongCaThuocVatTu, chkTuTrucTuyChonBaoCaoChiTrongTheoNguoiDung}) {
            chkTuTrucTuyChonBaoCaoLuaChon.setFont(UngDungPhongChu.THAN);
            chkTuTrucTuyChonBaoCaoLuaChon.setOpaque(false);
        }
        cmpTuTrucTuyChonBaoCaoInTuyChonHopChon.setFont(UngDungPhongChu.THAN);
        cmpTuTrucTuyChonBaoCaoInTuyChonHopChon.setBackground(new Color(255, 250, 195));
        cmpTuTrucTuyChonBaoCaoInTuyChonHopChon.setPreferredSize(new Dimension(250, 24));
        cmpTuTrucTuyChonBaoCaoInTuyChonHopChon.setRenderer(new DefaultListCellRenderer() {
            // Hiển thị từng dòng trong danh sách
            @Override
            public Component getListCellRendererComponent(JList<?> lstTuTrucTuyChonBaoCaoDanhSach, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(lstTuTrucTuyChonBaoCaoDanhSach, value, index, isSelected, cellHasFocus);
                setFont(UngDungPhongChu.THAN);
                setBackground(isSelected ? new Color(255, 232, 166) : Color.WHITE);
                setForeground(Color.BLACK);
                return this;
            }
        });

        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(3, 6, 3, 8);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;

        gc.gridy = 0;
        gc.gridx = 0; gc.weightx = 0; pnlTuTrucTuyChonBaoCaoChua3.add(chkTuTrucTuyChonBaoCaoTrongGopKhiCungMa, gc);
        gc.gridx = 1; gc.weightx = 1; pnlTuTrucTuyChonBaoCaoChua3.add(chkTuTrucTuyChonBaoCaoTrongGopKhiCungMa2, gc);

        gc.gridy = 1;
        gc.gridx = 0; gc.weightx = 0; pnlTuTrucTuyChonBaoCaoChua3.add(chkTuTrucTuyChonBaoCaoTrongCaThuocVatTu, gc);
        gc.gridx = 1; gc.weightx = 1; pnlTuTrucTuyChonBaoCaoChua3.add(chkTuTrucTuyChonBaoCaoChiTrongTheoNguoiDung, gc);

        gc.gridy = 2;
        gc.gridx = 0; gc.weightx = 0;
        JLabel lblTuTrucTuyChonBaoCaoTuyChonTrongXuatNhap = new JLabel("Tùy chọn in xuất nhập tồn");
        lblTuTrucTuyChonBaoCaoTuyChonTrongXuatNhap.setFont(UngDungPhongChu.THAN);
        pnlTuTrucTuyChonBaoCaoChua3.add(lblTuTrucTuyChonBaoCaoTuyChonTrongXuatNhap, gc);
        gc.gridx = 1; gc.weightx = 1; pnlTuTrucTuyChonBaoCaoChua3.add(cmpTuTrucTuyChonBaoCaoInTuyChonHopChon, gc);

        gc.gridy = 3;
        gc.gridx = 0; gc.weightx = 0;
        pnlTuTrucTuyChonBaoCaoChua3.add(new JLabel("Lọc nhà cung cấp — chưa hỗ trợ"), gc);
        gc.gridx = 1; gc.weightx = 1;
        pnlTuTrucTuyChonBaoCaoChua3.add(new JLabel("Lọc người nhập, xuất — chưa hỗ trợ"), gc);

        return pnlTuTrucTuyChonBaoCaoChua3;
    }

    // Gán khoảng thời gian
    private void setRange(LocalDate from, LocalDate until) {
        rdoTuTrucTuyChonBaoCaoTuNgay.setSelected(true);
        spnTuTrucTuyChonBaoCaoTuBoChonSo.setValue(Date.from(from.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()));
        spnTuTrucTuyChonBaoCaoDenBoChonSo.setValue(Date.from(until.atTime(23, 59).atZone(ZoneId.systemDefault()).toInstant()));
    }

    private static LocalDateTime spinnerDateTime(JSpinner spnTuTrucTuyChonBaoCaoSpinner) {
        return ((Date) spnTuTrucTuyChonBaoCaoSpinner.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    // Tạo mục khung
    private static JPanel sectionPanel(String title) {
        JPanel pnlTuTrucTuyChonBaoCaoKhung = new JPanel();
        pnlTuTrucTuyChonBaoCaoKhung.setOpaque(false);
        TitledBorder tb = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(VIEN_THANH_VIEN), title);
        tb.setTitleFont(UngDungPhongChu.NHO);
        pnlTuTrucTuyChonBaoCaoKhung.setBorder(BorderFactory.createCompoundBorder(tb, new EmptyBorder(4, 8, 6, 8)));
        pnlTuTrucTuyChonBaoCaoKhung.setAlignmentX(Component.LEFT_ALIGNMENT);
        return pnlTuTrucTuyChonBaoCaoKhung;
    }

    // Xử lý nhanh link
    private static JLabel quickLink(String text, Runnable action) {
        JLabel lblTuTrucTuyChonBaoCaoThongTin = new JLabel("<html><u>" + text + "</u></html>");
        lblTuTrucTuyChonBaoCaoThongTin.setFont(UngDungPhongChu.NHO);
        lblTuTrucTuyChonBaoCaoThongTin.setForeground(LIEN_KET_XANH_DUONG);
        lblTuTrucTuyChonBaoCaoThongTin.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblTuTrucTuyChonBaoCaoThongTin.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (action != null) action.run();
            }
        });
        return lblTuTrucTuyChonBaoCaoThongTin;
    }

    // Xử lý ngày thời gian ô tăng giảm số
    private static JSpinner dateTimeSpinner(LocalDateTime dt) {
        Date val = Date.from(dt.atZone(ZoneId.systemDefault()).toInstant());
        JSpinner spnTuTrucTuyChonBaoCaoS = new JSpinner(new SpinnerDateModel(val, null, null, Calendar.MINUTE));
        spnTuTrucTuyChonBaoCaoS.setEditor(new JSpinner.DateEditor(spnTuTrucTuyChonBaoCaoS, "HH:mm dd/MM/yyyy"));
        spnTuTrucTuyChonBaoCaoS.setFont(UngDungPhongChu.THAN);
        return spnTuTrucTuyChonBaoCaoS;
    }

    // Dựng tiêu đề
    private static String buildTitle() {
        String nguoiDung = Objects.toString(NguoiDungPhien.getInstance().getFullName(), "").trim();
        if (nguoiDung.isEmpty()) nguoiDung = "Quản Trị Hệ Thống";
        return "JTuongTech - Tùy Chọn Báo Cáo   ----- Người đăng nhập : " + nguoiDung + " -----";
    }

    // Xử lý green kiểm tra biểu tượng
    private static Icon greenCheckIcon() {
        return new Icon() {
            @Override public int getIconWidth() { return 16; }
            @Override public int getIconHeight() { return 16; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.translate(x, y);
                g.setColor(new Color(46, 139, 87));
                g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawPolyline(new int[]{2, 6, 14}, new int[]{9, 13, 3}, 3);
                g.dispose();
            }
        };
    }
}
