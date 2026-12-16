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
    private static final Color BORDER = new Color(200, 204, 210);
    private static final Color LINK_BLUE = new Color(0, 85, 200);

    final JRadioButton rbRange = new JRadioButton("Từ ngày", true);
    final JRadioButton rbMonth = new JRadioButton("Tháng");
    final JRadioButton rbQuarter = new JRadioButton("Quý");

    final JSpinner fromSpinner;
    final JSpinner untilSpinner;
    final JComboBox<String> monthCombo = new JComboBox<>();
    final JComboBox<String> monthYearCombo = new JComboBox<>();
    final JComboBox<String> quarterCombo = new JComboBox<>(new String[]{"Quý I", "Quý II", "Quý III", "Quý IV"});
    final JComboBox<String> quarterYearCombo = new JComboBox<>();

    final JRadioButton grpNone = new JRadioButton("Không nhóm dữ liệu", true);
    final JRadioButton grpType = new JRadioButton("Loại thuốc, vật tư");
    final JRadioButton grpRoom = new JRadioButton("Phòng lưu");
    final JRadioButton grpSupplier = new JRadioButton("Nhà cung cấp");
    final JRadioButton grpImporter = new JRadioButton("Người nhập");
    final JRadioButton grpExporter = new JRadioButton("Người xuất");
    final JRadioButton grpPharma = new JRadioButton("Nhóm dược lý");

    final JCheckBox chkMergeByCode = new JCheckBox("In gộp khi cùng mã");
    final JCheckBox chkMergeFull = new JCheckBox("In gộp khi cùng mã, giá, số lô, HSD, SĐK");
    final JCheckBox chkIncludeLocked = new JCheckBox("In cả thuốc/vật tư đã khóa");
    final JComboBox<String> printOptionCombo = new JComboBox<>(new String[]{
            "In tất cả",
            "In cơ số lượng nhập hoặc xuất khác 0",
            "In có tổng nhập xuất khác 0",
            "In có tổng nhập, xuất hoặc tồn khác 0"
    });
    final JCheckBox chkCurrentUserOnly = new JCheckBox("Chỉ in theo người dùng đang đăng nhập");
    private TuTrucBaoCaoTuyChon confirmedOptions;

    public TuTrucBaoCaoTuyChon selectedOptions() { return confirmedOptions; }

    public void setInitialRange(LocalDateTime from, LocalDateTime untilExclusive) {
        fromSpinner.setValue(Date.from(from.atZone(ZoneId.systemDefault()).toInstant()));
        untilSpinner.setValue(Date.from(untilExclusive.minusMinutes(1).atZone(ZoneId.systemDefault()).toInstant()));
    }

    public TuTrucTuyChonBaoCaoHopThoai(Window owner, Runnable onConfirm) {
        super(owner, buildTitle(), ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(new Color(245, 246, 248));

        LocalDate today = LocalDate.now();
        fromSpinner = dateTimeSpinner(today.atStartOfDay());
        untilSpinner = dateTimeSpinner(today.atTime(23, 59));

        for (int m = 1; m <= 12; m++) monthCombo.addItem("Tháng " + m);
        monthCombo.setSelectedIndex(today.getMonthValue() - 1);
        for (int y = today.getYear() - 5; y <= today.getYear() + 2; y++) {
            String label = "Năm " + y;
            monthYearCombo.addItem(label);
            quarterYearCombo.addItem(label);
        }
        monthYearCombo.setSelectedItem("Năm " + today.getYear());
        quarterYearCombo.setSelectedItem("Năm " + today.getYear());
        quarterCombo.setSelectedIndex((today.getMonthValue() - 1) / 3);

        // 1. Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(new MatteBorder(0, 0, 1, 0, BORDER));
        JLabel title = new JLabel("TÙY CHỌN BÁO CÁO");
        title.setFont(UngDungPhongChu.SECTION);
        title.setForeground(new Color(175, 0, 0));
        title.setBorder(new EmptyBorder(8, 12, 8, 12));
        header.add(title, BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        // 2. Body sections
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(new Color(245, 246, 248));
        body.setBorder(new EmptyBorder(8, 10, 6, 10));

        body.add(buildTimeSection());
        body.add(Box.createVerticalStrut(6));
        body.add(buildGroupSection());
        body.add(Box.createVerticalStrut(6));
        body.add(buildOptionSection());
        for (AbstractButton option : new AbstractButton[]{grpType, grpRoom, grpSupplier, grpImporter,
                grpExporter, grpPharma, chkMergeFull, chkIncludeLocked, chkCurrentUserOnly}) {
            option.setEnabled(false);
            option.setToolTipText("Nguồn báo cáo hiện chưa hỗ trợ tùy chọn này.");
        }
        JLabel support = new JLabel("Áp dụng thời gian, gộp cùng mã và lọc số lượng. Mục màu xám chưa được hỗ trợ.");
        support.setFont(UngDungPhongChu.SMALL);
        body.add(support);
        add(body, BorderLayout.CENTER);

        // 3. Footer
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 8));
        footer.setBackground(new Color(245, 246, 248));
        footer.setBorder(new MatteBorder(1, 0, 0, 0, BORDER));
        JButton okBtn = new JButton("OK", greenCheckIcon());
        okBtn.setFont(UngDungPhongChu.BODY_BOLD);
        okBtn.setPreferredSize(new Dimension(102, 32));
        okBtn.addActionListener(e -> {
            try {
                fromSpinner.commitEdit();
                untilSpinner.commitEdit();
                int mode = rbMonth.isSelected() ? 1 : rbQuarter.isSelected() ? 2 : 0;
                int year = Integer.parseInt(Objects.toString(mode == 2 ? quarterYearCombo.getSelectedItem()
                        : monthYearCombo.getSelectedItem()).replace("Năm ", ""));
                int period = mode == 2 ? quarterCombo.getSelectedIndex() + 1 : monthCombo.getSelectedIndex() + 1;
                var range = TuTrucBaoCaoTuyChon.period(mode, spinnerDateTime(fromSpinner),
                        spinnerDateTime(untilSpinner), year, period);
                confirmedOptions = new TuTrucBaoCaoTuyChon(range[0], range[1], chkMergeByCode.isSelected(),
                        printOptionCombo.getSelectedIndex(), false);
            } catch (java.text.ParseException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, "Kiểm tra khoảng thời gian báo cáo. " + ex.getMessage());
                return;
            }
            dispose();
            if (onConfirm != null) onConfirm.run();
        });
        footer.add(okBtn);
        add(footer, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(okBtn);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "closeDialog");
        getRootPane().getActionMap().put("closeDialog", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { dispose(); }
        });
        TuTrucBaoCaoBoCuc.prepare(this, owner, body);
    }

    // Dựng thời gian mục
    private JPanel buildTimeSection() {
        JPanel panel = sectionPanel("Thời gian lấy báo cáo");
        panel.setLayout(new GridBagLayout());
        ButtonGroup bg = new ButtonGroup();
        for (JRadioButton rb : new JRadioButton[]{rbRange, rbMonth, rbQuarter}) {
            rb.setFont(UngDungPhongChu.BODY);
            rb.setOpaque(false);
            bg.add(rb);
        }

        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(3, 4, 3, 6);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;

        // Row 0
        gc.gridy = 0;
        gc.gridx = 0; gc.weightx = 0; panel.add(rbRange, gc);
        gc.gridx = 1; gc.weightx = 0; fromSpinner.setPreferredSize(new Dimension(176, 30)); panel.add(fromSpinner, gc);
        gc.gridx = 2; gc.weightx = 0; JLabel lblDen = new JLabel("Đến ngày"); lblDen.setFont(UngDungPhongChu.BODY); panel.add(lblDen, gc);
        gc.gridx = 3; gc.weightx = 0; untilSpinner.setPreferredSize(new Dimension(176, 30)); panel.add(untilSpinner, gc);
        gc.gridx = 4; gc.weightx = 0; panel.add(quickLink("Trong Ngày", () -> setRange(LocalDate.now(), LocalDate.now())), gc);
        gc.gridx = 5; gc.weightx = 0; panel.add(quickLink("Hôm Qua", () -> {
            LocalDate y = LocalDate.now().minusDays(1);
            setRange(y, y);
        }), gc);

        // Row 1
        gc.gridy = 1;
        gc.gridx = 0; gc.weightx = 0; panel.add(rbMonth, gc);
        gc.gridx = 1; gc.weightx = 0; monthCombo.setFont(UngDungPhongChu.BODY); monthCombo.setPreferredSize(new Dimension(176, 30)); panel.add(monthCombo, gc);
        gc.gridx = 2; gc.weightx = 0; JLabel lblNam1 = new JLabel("Năm"); lblNam1.setFont(UngDungPhongChu.BODY); panel.add(lblNam1, gc);
        gc.gridx = 3; gc.weightx = 0; monthYearCombo.setFont(UngDungPhongChu.BODY); monthYearCombo.setPreferredSize(new Dimension(176, 30)); panel.add(monthYearCombo, gc);
        gc.gridx = 4; gc.weightx = 0; panel.add(quickLink("Trong Tuần", () -> {
            LocalDate now = LocalDate.now();
            setRange(now.with(DayOfWeek.MONDAY), now);
        }), gc);
        gc.gridx = 5; gc.weightx = 0; panel.add(quickLink("7 Ngày Gần Đây", () -> {
            LocalDate now = LocalDate.now();
            setRange(now.minusDays(6), now);
        }), gc);

        // Row 2
        gc.gridy = 2;
        gc.gridx = 0; gc.weightx = 0; panel.add(rbQuarter, gc);
        gc.gridx = 1; gc.weightx = 0; quarterCombo.setFont(UngDungPhongChu.BODY); quarterCombo.setPreferredSize(new Dimension(176, 30)); panel.add(quarterCombo, gc);
        gc.gridx = 2; gc.weightx = 0; JLabel lblNam2 = new JLabel("Năm"); lblNam2.setFont(UngDungPhongChu.BODY); panel.add(lblNam2, gc);
        gc.gridx = 3; gc.weightx = 0; quarterYearCombo.setFont(UngDungPhongChu.BODY); quarterYearCombo.setPreferredSize(new Dimension(176, 30)); panel.add(quarterYearCombo, gc);
        gc.gridx = 4; gc.weightx = 0; panel.add(quickLink("Trong Tháng", () -> {
            LocalDate now = LocalDate.now();
            setRange(now.withDayOfMonth(1), now);
        }), gc);
        gc.gridx = 5; gc.weightx = 0; panel.add(quickLink("30 Ngày Gần Đây", () -> {
            LocalDate now = LocalDate.now();
            setRange(now.minusDays(29), now);
        }), gc);

        return panel;
    }

    // Dựng nhóm mục
    private JPanel buildGroupSection() {
        JPanel panel = sectionPanel("Nhóm dữ liệu");
        panel.setLayout(new GridLayout(3, 3, 8, 4));
        ButtonGroup bg = new ButtonGroup();
        JRadioButton[] buttons = {
                grpNone, grpType, grpRoom,
                grpSupplier, grpImporter, grpExporter,
                grpPharma
        };
        for (JRadioButton rb : buttons) {
            rb.setFont(UngDungPhongChu.BODY);
            rb.setOpaque(false);
            bg.add(rb);
        }
        panel.add(grpNone);
        panel.add(grpType);
        panel.add(grpRoom);
        panel.add(grpSupplier);
        panel.add(grpImporter);
        panel.add(grpExporter);
        panel.add(grpPharma);
        panel.add(new JLabel());
        panel.add(new JLabel());
        return panel;
    }

    // Dựng tùy chọn mục
    private JPanel buildOptionSection() {
        JPanel panel = sectionPanel("Tùy chọn");
        panel.setLayout(new GridBagLayout());
        for (JCheckBox cb : new JCheckBox[]{chkMergeByCode, chkMergeFull, chkIncludeLocked, chkCurrentUserOnly}) {
            cb.setFont(UngDungPhongChu.BODY);
            cb.setOpaque(false);
        }
        printOptionCombo.setFont(UngDungPhongChu.BODY);
        printOptionCombo.setBackground(new Color(255, 250, 195));
        printOptionCombo.setPreferredSize(new Dimension(250, 24));
        printOptionCombo.setRenderer(new DefaultListCellRenderer() {
            // Hiển thị từng dòng trong danh sách
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setFont(UngDungPhongChu.BODY);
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
        gc.gridx = 0; gc.weightx = 0; panel.add(chkMergeByCode, gc);
        gc.gridx = 1; gc.weightx = 1; panel.add(chkMergeFull, gc);

        gc.gridy = 1;
        gc.gridx = 0; gc.weightx = 0; panel.add(chkIncludeLocked, gc);
        gc.gridx = 1; gc.weightx = 1; panel.add(chkCurrentUserOnly, gc);

        gc.gridy = 2;
        gc.gridx = 0; gc.weightx = 0;
        JLabel lblOpt = new JLabel("Tùy chọn in xuất nhập tồn");
        lblOpt.setFont(UngDungPhongChu.BODY);
        panel.add(lblOpt, gc);
        gc.gridx = 1; gc.weightx = 1; panel.add(printOptionCombo, gc);

        gc.gridy = 3;
        gc.gridx = 0; gc.weightx = 0;
        panel.add(new JLabel("Lọc nhà cung cấp — chưa hỗ trợ"), gc);
        gc.gridx = 1; gc.weightx = 1;
        panel.add(new JLabel("Lọc người nhập, xuất — chưa hỗ trợ"), gc);

        return panel;
    }

    // Gán khoảng thời gian
    private void setRange(LocalDate from, LocalDate until) {
        rbRange.setSelected(true);
        fromSpinner.setValue(Date.from(from.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()));
        untilSpinner.setValue(Date.from(until.atTime(23, 59).atZone(ZoneId.systemDefault()).toInstant()));
    }

    private static LocalDateTime spinnerDateTime(JSpinner spinner) {
        return ((Date) spinner.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    // Tạo mục khung
    private static JPanel sectionPanel(String title) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        TitledBorder tb = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDER), title);
        tb.setTitleFont(UngDungPhongChu.SMALL);
        p.setBorder(BorderFactory.createCompoundBorder(tb, new EmptyBorder(4, 8, 6, 8)));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }

    // Xử lý nhanh link
    private static JLabel quickLink(String text, Runnable action) {
        JLabel lbl = new JLabel("<html><u>" + text + "</u></html>");
        lbl.setFont(UngDungPhongChu.SMALL);
        lbl.setForeground(LINK_BLUE);
        lbl.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lbl.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (action != null) action.run();
            }
        });
        return lbl;
    }

    // Xử lý ngày thời gian ô tăng giảm số
    private static JSpinner dateTimeSpinner(LocalDateTime dt) {
        Date val = Date.from(dt.atZone(ZoneId.systemDefault()).toInstant());
        JSpinner s = new JSpinner(new SpinnerDateModel(val, null, null, Calendar.MINUTE));
        s.setEditor(new JSpinner.DateEditor(s, "HH:mm dd/MM/yyyy"));
        s.setFont(UngDungPhongChu.BODY);
        return s;
    }

    // Dựng tiêu đề
    private static String buildTitle() {
        String user = Objects.toString(NguoiDungPhien.getInstance().getFullName(), "").trim();
        if (user.isEmpty()) user = "Quản Trị Hệ Thống";
        return "JTuongTech - Tùy Chọn Báo Cáo   ----- Người đăng nhập : " + user + " -----";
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
