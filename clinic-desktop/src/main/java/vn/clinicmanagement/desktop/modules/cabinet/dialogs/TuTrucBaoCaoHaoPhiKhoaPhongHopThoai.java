package vn.clinicmanagement.desktop.modules.cabinet.dialogs;

import vn.clinicmanagement.desktop.modules.print.inventory.tutruc.TuTrucBaoCaoXuatNhapTonInHopThoai;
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
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;
import java.util.Objects;

/**
 * Hộp thoại "JTuongTech - Tùy Chọn Báo Cáo" mở khi bấm
 * Báo Cáo -> Báo Cáo Xuất Hao Phí Khoa Phòng.
 */
public final class TuTrucBaoCaoHaoPhiKhoaPhongHopThoai extends JDialog {
    private static final Color VIEN_THANH_VIEN = new Color(200, 204, 210);
    private static final Color LIEN_KET_XANH_DUONG = new Color(0, 85, 200);

    final JRadioButton rdoTuTrucBaoCaoHaoPhiTuNgay = new JRadioButton("Từ ngày", true);
    final JRadioButton rdoTuTrucBaoCaoHaoPhiThang = new JRadioButton("Tháng");
    final JRadioButton rdoTuTrucBaoCaoHaoPhiQuy = new JRadioButton("Quý");

    final JSpinner spnTuTrucBaoCaoHaoPhiTuBoChonSo;
    final JSpinner spnTuTrucBaoCaoHaoPhiDenBoChonSo;
    final JComboBox<String> cmpTuTrucBaoCaoHaoPhiThangHopChon = new JComboBox<>();
    final JComboBox<String> cmpTuTrucBaoCaoHaoPhiThangNamHopChon = new JComboBox<>();
    final JComboBox<String> cmpTuTrucBaoCaoHaoPhiQuyHopChon = new JComboBox<>(new String[]{"Quý I", "Quý II", "Quý III", "Quý IV"});
    final JComboBox<String> cmpTuTrucBaoCaoHaoPhiQuyNamHopChon = new JComboBox<>();

    final JRadioButton rdoTuTrucBaoCaoHaoPhiLayTheoSoLuongYeu = new JRadioButton("Lấy theo số lượng yêu cầu", true);
    final JRadioButton rdoTuTrucBaoCaoHaoPhiLayTheoSoLuongPhat = new JRadioButton("Lấy theo số lượng phát");
    private TuTrucBaoCaoTuyChon tuyChonDaXacNhan;

    public TuTrucBaoCaoTuyChon selectedOptions() { return tuyChonDaXacNhan; }

    public void setInitialRange(LocalDateTime from, LocalDateTime untilExclusive) {
        spnTuTrucBaoCaoHaoPhiTuBoChonSo.setValue(Date.from(from.atZone(ZoneId.systemDefault()).toInstant()));
        spnTuTrucBaoCaoHaoPhiDenBoChonSo.setValue(Date.from(untilExclusive.minusMinutes(1).atZone(ZoneId.systemDefault()).toInstant()));
    }

    public TuTrucBaoCaoHaoPhiKhoaPhongHopThoai(Window owner) {
        this(owner, null);
    }

    public TuTrucBaoCaoHaoPhiKhoaPhongHopThoai(Window owner, Runnable onConfirm) {
        super(owner, buildTitle(), ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(new Color(245, 246, 248));

        LocalDate homNay = LocalDate.now();
        spnTuTrucBaoCaoHaoPhiTuBoChonSo = dateTimeSpinner(homNay.atStartOfDay());
        spnTuTrucBaoCaoHaoPhiDenBoChonSo = dateTimeSpinner(homNay.atTime(23, 59));

        for (int m = 1; m <= 12; m++) cmpTuTrucBaoCaoHaoPhiThangHopChon.addItem("Tháng " + m);
        cmpTuTrucBaoCaoHaoPhiThangHopChon.setSelectedIndex(homNay.getMonthValue() - 1);
        for (int y = homNay.getYear() - 5; y <= homNay.getYear() + 2; y++) {
            String nhan = "Năm " + y;
            cmpTuTrucBaoCaoHaoPhiThangNamHopChon.addItem(nhan);
            cmpTuTrucBaoCaoHaoPhiQuyNamHopChon.addItem(nhan);
        }
        cmpTuTrucBaoCaoHaoPhiThangNamHopChon.setSelectedItem("Năm " + homNay.getYear());
        cmpTuTrucBaoCaoHaoPhiQuyNamHopChon.setSelectedItem("Năm " + homNay.getYear());
        cmpTuTrucBaoCaoHaoPhiQuyHopChon.setSelectedIndex((homNay.getMonthValue() - 1) / 3);

        // 1. Header
        JPanel pnlTuTrucBaoCaoHaoPhiTieuDe = new JPanel(new BorderLayout());
        pnlTuTrucBaoCaoHaoPhiTieuDe.setBackground(Color.WHITE);
        pnlTuTrucBaoCaoHaoPhiTieuDe.setBorder(new MatteBorder(0, 0, 1, 0, VIEN_THANH_VIEN));
        JLabel lblTuTrucBaoCaoHaoPhiCao = new JLabel("TÙY CHỌN BÁO CÁO");
        lblTuTrucBaoCaoHaoPhiCao.setFont(UngDungPhongChu.MUC);
        lblTuTrucBaoCaoHaoPhiCao.setForeground(new Color(175, 0, 0));
        lblTuTrucBaoCaoHaoPhiCao.setBorder(new EmptyBorder(8, 12, 8, 12));
        pnlTuTrucBaoCaoHaoPhiTieuDe.add(lblTuTrucBaoCaoHaoPhiCao, BorderLayout.WEST);
        add(pnlTuTrucBaoCaoHaoPhiTieuDe, BorderLayout.NORTH);

        // 2. Body
        JPanel pnlTuTrucBaoCaoHaoPhiThan = new JPanel();
        pnlTuTrucBaoCaoHaoPhiThan.setLayout(new BoxLayout(pnlTuTrucBaoCaoHaoPhiThan, BoxLayout.Y_AXIS));
        pnlTuTrucBaoCaoHaoPhiThan.setBackground(new Color(245, 246, 248));
        pnlTuTrucBaoCaoHaoPhiThan.setBorder(new EmptyBorder(8, 10, 6, 10));
        pnlTuTrucBaoCaoHaoPhiThan.add(buildTimeSection());
        pnlTuTrucBaoCaoHaoPhiThan.add(Box.createVerticalStrut(6));
        pnlTuTrucBaoCaoHaoPhiThan.add(buildOptionSection());
        add(pnlTuTrucBaoCaoHaoPhiThan, BorderLayout.CENTER);

        // 3. Footer
        JPanel pnlTuTrucBaoCaoHaoPhiChanTrang = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 8));
        pnlTuTrucBaoCaoHaoPhiChanTrang.setBackground(new Color(245, 246, 248));
        pnlTuTrucBaoCaoHaoPhiChanTrang.setBorder(new MatteBorder(1, 0, 0, 0, VIEN_THANH_VIEN));
        JButton btnTuTrucBaoCaoHaoPhiDongY = new JButton("OK", greenCheckIcon());
        btnTuTrucBaoCaoHaoPhiDongY.setFont(UngDungPhongChu.THAN_DAM);
        btnTuTrucBaoCaoHaoPhiDongY.setPreferredSize(new Dimension(102, 32));
        btnTuTrucBaoCaoHaoPhiDongY.addActionListener(e -> {
            try {
                spnTuTrucBaoCaoHaoPhiTuBoChonSo.commitEdit(); spnTuTrucBaoCaoHaoPhiDenBoChonSo.commitEdit();
                int cheDo = rdoTuTrucBaoCaoHaoPhiThang.isSelected() ? 1 : rdoTuTrucBaoCaoHaoPhiQuy.isSelected() ? 2 : 0;
                int nam = Integer.parseInt(Objects.toString(cheDo == 2 ? cmpTuTrucBaoCaoHaoPhiQuyNamHopChon.getSelectedItem()
                        : cmpTuTrucBaoCaoHaoPhiThangNamHopChon.getSelectedItem()).replace("Năm ", ""));
                int ky = cheDo == 2 ? cmpTuTrucBaoCaoHaoPhiQuyHopChon.getSelectedIndex() + 1 : cmpTuTrucBaoCaoHaoPhiThangHopChon.getSelectedIndex() + 1;
                var khoang = TuTrucBaoCaoTuyChon.period(cheDo, spinnerDateTime(spnTuTrucBaoCaoHaoPhiTuBoChonSo),
                        spinnerDateTime(spnTuTrucBaoCaoHaoPhiDenBoChonSo), nam, ky);
                tuyChonDaXacNhan = new TuTrucBaoCaoTuyChon(khoang[0], khoang[1], false, 0, rdoTuTrucBaoCaoHaoPhiLayTheoSoLuongPhat.isSelected());
            } catch (java.text.ParseException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, "Kiểm tra khoảng thời gian báo cáo. " + ex.getMessage());
                return;
            }
            if (onConfirm != null) {
                dispose();
                onConfirm.run();
                return;
            }
            var fmt = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
            String tuChuoi = fmt.format(spinnerDateTime(spnTuTrucBaoCaoHaoPhiTuBoChonSo));
            String denChuoi = fmt.format(spinnerDateTime(spnTuTrucBaoCaoHaoPhiDenBoChonSo));
            String soLuongCheDo = rdoTuTrucBaoCaoHaoPhiLayTheoSoLuongYeu.isSelected() ? "Theo số lượng yêu cầu" : "Theo số lượng phát";
            dispose();
            new TuTrucBaoCaoXuatNhapTonInHopThoai(
                    owner,
                    TuTrucBaoCaoXuatNhapTonInHopThoai.ReportTemplate.HAO_PHI_KHOA_PHONG,
                    "BÁO CÁO XUẤT HAO PHÍ KHOA PHÒNG",
                    tuChuoi,
                    denChuoi,
                    "(" + soLuongCheDo + ")")
                    .setVisible(true);
        });
        pnlTuTrucBaoCaoHaoPhiChanTrang.add(btnTuTrucBaoCaoHaoPhiDongY);
        add(pnlTuTrucBaoCaoHaoPhiChanTrang, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(btnTuTrucBaoCaoHaoPhiDongY);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "closeDialog");
        getRootPane().getActionMap().put("closeDialog", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { dispose(); }
        });
        TuTrucBaoCaoBoCuc.prepare(this, owner, pnlTuTrucBaoCaoHaoPhiThan);
    }

    // Dựng thời gian mục
    private JPanel buildTimeSection() {
        JPanel pnlTuTrucBaoCaoHaoPhiChua2 = sectionPanel("Thời gian lấy báo cáo");
        pnlTuTrucBaoCaoHaoPhiChua2.setLayout(new GridBagLayout());
        ButtonGroup bg = new ButtonGroup();
        for (JRadioButton rdoTuTrucBaoCaoHaoPhiLuaChon : new JRadioButton[]{rdoTuTrucBaoCaoHaoPhiTuNgay, rdoTuTrucBaoCaoHaoPhiThang, rdoTuTrucBaoCaoHaoPhiQuy}) {
            rdoTuTrucBaoCaoHaoPhiLuaChon.setFont(UngDungPhongChu.THAN);
            rdoTuTrucBaoCaoHaoPhiLuaChon.setOpaque(false);
            bg.add(rdoTuTrucBaoCaoHaoPhiLuaChon);
        }

        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(3, 4, 3, 6);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;

        gc.gridy = 0;
        gc.gridx = 0; gc.weightx = 0; pnlTuTrucBaoCaoHaoPhiChua2.add(rdoTuTrucBaoCaoHaoPhiTuNgay, gc);
        gc.gridx = 1; gc.weightx = 0; spnTuTrucBaoCaoHaoPhiTuBoChonSo.setPreferredSize(new Dimension(176, 30)); pnlTuTrucBaoCaoHaoPhiChua2.add(spnTuTrucBaoCaoHaoPhiTuBoChonSo, gc);
        gc.gridx = 2; gc.weightx = 0; JLabel lblTuTrucBaoCaoHaoPhiDenNgay = new JLabel("Đến ngày"); lblTuTrucBaoCaoHaoPhiDenNgay.setFont(UngDungPhongChu.THAN); pnlTuTrucBaoCaoHaoPhiChua2.add(lblTuTrucBaoCaoHaoPhiDenNgay, gc);
        gc.gridx = 3; gc.weightx = 0; spnTuTrucBaoCaoHaoPhiDenBoChonSo.setPreferredSize(new Dimension(176, 30)); pnlTuTrucBaoCaoHaoPhiChua2.add(spnTuTrucBaoCaoHaoPhiDenBoChonSo, gc);
        gc.gridx = 4; gc.weightx = 0; pnlTuTrucBaoCaoHaoPhiChua2.add(quickLink("Trong Ngày", () -> setRange(LocalDate.now(), LocalDate.now())), gc);
        gc.gridx = 5; gc.weightx = 0; pnlTuTrucBaoCaoHaoPhiChua2.add(quickLink("Hôm Qua", () -> {
            LocalDate y = LocalDate.now().minusDays(1);
            setRange(y, y);
        }), gc);

        gc.gridy = 1;
        gc.gridx = 0; gc.weightx = 0; pnlTuTrucBaoCaoHaoPhiChua2.add(rdoTuTrucBaoCaoHaoPhiThang, gc);
        gc.gridx = 1; gc.weightx = 0; cmpTuTrucBaoCaoHaoPhiThangHopChon.setFont(UngDungPhongChu.THAN); cmpTuTrucBaoCaoHaoPhiThangHopChon.setPreferredSize(new Dimension(176, 30)); pnlTuTrucBaoCaoHaoPhiChua2.add(cmpTuTrucBaoCaoHaoPhiThangHopChon, gc);
        gc.gridx = 2; gc.weightx = 0; JLabel lblTuTrucBaoCaoHaoPhiNam = new JLabel("Năm"); lblTuTrucBaoCaoHaoPhiNam.setFont(UngDungPhongChu.THAN); pnlTuTrucBaoCaoHaoPhiChua2.add(lblTuTrucBaoCaoHaoPhiNam, gc);
        gc.gridx = 3; gc.weightx = 0; cmpTuTrucBaoCaoHaoPhiThangNamHopChon.setFont(UngDungPhongChu.THAN); cmpTuTrucBaoCaoHaoPhiThangNamHopChon.setPreferredSize(new Dimension(176, 30)); pnlTuTrucBaoCaoHaoPhiChua2.add(cmpTuTrucBaoCaoHaoPhiThangNamHopChon, gc);
        gc.gridx = 4; gc.weightx = 0; pnlTuTrucBaoCaoHaoPhiChua2.add(quickLink("Trong Tuần", () -> {
            LocalDate hienTai = LocalDate.now();
            setRange(hienTai.with(DayOfWeek.MONDAY), hienTai);
        }), gc);
        gc.gridx = 5; gc.weightx = 0; pnlTuTrucBaoCaoHaoPhiChua2.add(quickLink("7 Ngày Gần Đây", () -> {
            LocalDate hienTai = LocalDate.now();
            setRange(hienTai.minusDays(6), hienTai);
        }), gc);

        gc.gridy = 2;
        gc.gridx = 0; gc.weightx = 0; pnlTuTrucBaoCaoHaoPhiChua2.add(rdoTuTrucBaoCaoHaoPhiQuy, gc);
        gc.gridx = 1; gc.weightx = 0; cmpTuTrucBaoCaoHaoPhiQuyHopChon.setFont(UngDungPhongChu.THAN); cmpTuTrucBaoCaoHaoPhiQuyHopChon.setPreferredSize(new Dimension(176, 30)); pnlTuTrucBaoCaoHaoPhiChua2.add(cmpTuTrucBaoCaoHaoPhiQuyHopChon, gc);
        gc.gridx = 2; gc.weightx = 0; JLabel lblTuTrucBaoCaoHaoPhiNam2 = new JLabel("Năm"); lblTuTrucBaoCaoHaoPhiNam2.setFont(UngDungPhongChu.THAN); pnlTuTrucBaoCaoHaoPhiChua2.add(lblTuTrucBaoCaoHaoPhiNam2, gc);
        gc.gridx = 3; gc.weightx = 0; cmpTuTrucBaoCaoHaoPhiQuyNamHopChon.setFont(UngDungPhongChu.THAN); cmpTuTrucBaoCaoHaoPhiQuyNamHopChon.setPreferredSize(new Dimension(176, 30)); pnlTuTrucBaoCaoHaoPhiChua2.add(cmpTuTrucBaoCaoHaoPhiQuyNamHopChon, gc);
        gc.gridx = 4; gc.weightx = 0; pnlTuTrucBaoCaoHaoPhiChua2.add(quickLink("Trong Tháng", () -> {
            LocalDate hienTai = LocalDate.now();
            setRange(hienTai.withDayOfMonth(1), hienTai);
        }), gc);
        gc.gridx = 5; gc.weightx = 0; pnlTuTrucBaoCaoHaoPhiChua2.add(quickLink("30 Ngày Gần Đây", () -> {
            LocalDate hienTai = LocalDate.now();
            setRange(hienTai.minusDays(29), hienTai);
        }), gc);

        return pnlTuTrucBaoCaoHaoPhiChua2;
    }

    // Dựng tùy chọn mục
    private JPanel buildOptionSection() {
        JPanel pnlTuTrucBaoCaoHaoPhiChua = sectionPanel("Tùy chọn");
        pnlTuTrucBaoCaoHaoPhiChua.setLayout(new GridLayout(0, 1, 0, 4));
        ButtonGroup bg = new ButtonGroup();
        for (JRadioButton rdoTuTrucBaoCaoHaoPhiLuaChon2 : new JRadioButton[]{rdoTuTrucBaoCaoHaoPhiLayTheoSoLuongYeu, rdoTuTrucBaoCaoHaoPhiLayTheoSoLuongPhat}) {
            rdoTuTrucBaoCaoHaoPhiLuaChon2.setFont(UngDungPhongChu.THAN);
            rdoTuTrucBaoCaoHaoPhiLuaChon2.setOpaque(false);
            bg.add(rdoTuTrucBaoCaoHaoPhiLuaChon2);
        }

        pnlTuTrucBaoCaoHaoPhiChua.add(new JLabel("Theo phạm vi khoa được cấp quyền. Chọn kho/tủ ở màn hình báo cáo."));
        pnlTuTrucBaoCaoHaoPhiChua.add(rdoTuTrucBaoCaoHaoPhiLayTheoSoLuongYeu);
        pnlTuTrucBaoCaoHaoPhiChua.add(rdoTuTrucBaoCaoHaoPhiLayTheoSoLuongPhat);

        return pnlTuTrucBaoCaoHaoPhiChua;
    }

    // Gán khoảng thời gian
    private void setRange(LocalDate from, LocalDate until) {
        rdoTuTrucBaoCaoHaoPhiTuNgay.setSelected(true);
        spnTuTrucBaoCaoHaoPhiTuBoChonSo.setValue(Date.from(from.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()));
        spnTuTrucBaoCaoHaoPhiDenBoChonSo.setValue(Date.from(until.atTime(23, 59).atZone(ZoneId.systemDefault()).toInstant()));
    }

    // Tạo mục khung
    private static JPanel sectionPanel(String title) {
        JPanel pnlTuTrucBaoCaoHaoPhiKhung = new JPanel();
        pnlTuTrucBaoCaoHaoPhiKhung.setOpaque(false);
        TitledBorder tb = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(VIEN_THANH_VIEN), title);
        tb.setTitleFont(UngDungPhongChu.NHO);
        pnlTuTrucBaoCaoHaoPhiKhung.setBorder(BorderFactory.createCompoundBorder(tb, new EmptyBorder(4, 8, 6, 8)));
        pnlTuTrucBaoCaoHaoPhiKhung.setAlignmentX(Component.LEFT_ALIGNMENT);
        return pnlTuTrucBaoCaoHaoPhiKhung;
    }

    // Xử lý nhanh link
    private static JLabel quickLink(String text, Runnable action) {
        JLabel lblTuTrucBaoCaoHaoPhiThongTin = new JLabel("<html><u>" + text + "</u></html>");
        lblTuTrucBaoCaoHaoPhiThongTin.setFont(UngDungPhongChu.NHO);
        lblTuTrucBaoCaoHaoPhiThongTin.setForeground(LIEN_KET_XANH_DUONG);
        lblTuTrucBaoCaoHaoPhiThongTin.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblTuTrucBaoCaoHaoPhiThongTin.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (action != null) action.run();
            }
        });
        return lblTuTrucBaoCaoHaoPhiThongTin;
    }

    // Xử lý ngày thời gian ô tăng giảm số
    private static JSpinner dateTimeSpinner(LocalDateTime dt) {
        Date val = Date.from(dt.atZone(ZoneId.systemDefault()).toInstant());
        JSpinner spnTuTrucBaoCaoHaoPhiS = new JSpinner(new SpinnerDateModel(val, null, null, Calendar.MINUTE));
        spnTuTrucBaoCaoHaoPhiS.setEditor(new JSpinner.DateEditor(spnTuTrucBaoCaoHaoPhiS, "HH:mm dd/MM/yyyy"));
        spnTuTrucBaoCaoHaoPhiS.setFont(UngDungPhongChu.THAN);
        return spnTuTrucBaoCaoHaoPhiS;
    }

    // Xử lý ô tăng giảm số ngày thời gian
    private static LocalDateTime spinnerDateTime(JSpinner spnTuTrucBaoCaoHaoPhiS2) {
        return ((Date) spnTuTrucBaoCaoHaoPhiS2.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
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
