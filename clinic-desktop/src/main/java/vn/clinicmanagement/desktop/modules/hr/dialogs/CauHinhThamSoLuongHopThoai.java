package vn.clinicmanagement.desktop.modules.hr.dialogs;

import vn.clinicmanagement.application.hr.NhanSuReadPort;
import vn.clinicmanagement.application.hr.NhanSuHoSoPort.DepartmentOption;
import vn.clinicmanagement.application.hr.NhanSuHoSoPort.RoleOption;
import vn.clinicmanagement.application.payroll.CauHinhThamSoLuongDuLieu;
import vn.clinicmanagement.application.payroll.CauHinhThamSoLuongHandler;
import vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Hộp thoại quản lý bảng cấu hình tham số lương theo vai trò / khoa. */
public final class CauHinhThamSoLuongHopThoai extends JDialog {
    private static final NumberFormat MONEY_FMT = NumberFormat.getNumberInstance(Locale.US);

    private final CauHinhThamSoLuongHandler handler;
    private final NhanSuReadPort readPort;

    private final DefaultTableModel model = new DefaultTableModel(new String[]{
            "ID", "Vai trò", "Khoa", "Đơn giá khám", "Công chuẩn", "Giờ chuẩn",
            "Hệ số OT", "Phụ cấp trực", "Chuyên cần", "BHXH (%)", "Hiệu lực"
    }, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);

    private final JComboBox<ScopeChoice> cboRole = new JComboBox<>();
    private final JComboBox<ScopeChoice> cboDept = new JComboBox<>();
    private final JTextField txtVisitRate = new JTextField("30000", 10);
    private final JTextField txtWorkDays = new JTextField("26", 6);
    private final JTextField txtWorkHours = new JTextField("208", 6);
    private final JTextField txtOtMultiplier = new JTextField("1.50", 6);
    private final JTextField txtShiftAllowance = new JTextField("0", 10);
    private final JTextField txtPerfectBonus = new JTextField("0", 10);
    private final JTextField txtBhxhPercent = new JTextField("0", 6);
    private final JCheckBox chkActive = new JCheckBox("Đang áp dụng", true);
    private final JLabel lblStatus = new JLabel("Chọn một dòng để sửa hoặc bấm Thêm mới.");

    private List<CauHinhThamSoLuongDuLieu> policies = List.of();
    private int editingId;

    private record ScopeChoice(Integer id, String label) {
        @Override public String toString() { return label; }
    }

    public CauHinhThamSoLuongHopThoai(Window owner, CauHinhThamSoLuongHandler handler, NhanSuReadPort readPort) {
        super(owner, "Cấu Hình Tham Số Lương (Vai Trò / Khoa / OT / BHXH)", ModalityType.APPLICATION_MODAL);
        this.handler = Objects.requireNonNull(handler, "handler");
        this.readPort = Objects.requireNonNull(readPort, "readPort");
        setSize(980, 560);
        setLocationRelativeTo(owner);
        buildUi();
        loadInitialData();
    }

    // Dựng các thành phần hiển thị trên giao diện
    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setBorder(new EmptyBorder(10, 12, 10, 12));
        root.setBackground(Color.WHITE);

        JLabel title = new JLabel("BẢNG CẤU HÌNH THAM SỐ LƯƠNG (ƯU TIÊN: VAI TRÒ + KHOA → VAI TRÒ → KHOA → MẶC ĐỊNH)");
        title.setFont(UngDungPhongChu.BODY_BOLD);
        title.setForeground(new Color(10, 86, 179));
        root.add(title, BorderLayout.NORTH);

        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = table.getSelectedRow();
                if (row >= 0 && row < policies.size()) {
                    populateForm(policies.get(row));
                }
            }
        });
        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new Dimension(940, 230));
        root.add(scroll, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(buildFormPanel(), BorderLayout.CENTER);
        south.add(buildActionBar(), BorderLayout.SOUTH);
        root.add(south, BorderLayout.SOUTH);

        setContentPane(root);
    }

    // Dựng biểu mẫu khung
    private JPanel buildFormPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(new Color(248, 250, 253));
        p.setBorder(BorderFactory.createTitledBorder("Chi tiết quy tắc áp dụng"));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        addPair(p, g, 0, row, "Vai trò:", cboRole);
        addPair(p, g, 2, row, "Khoa:", cboDept);
        addPair(p, g, 4, row, "Đơn giá lượt khám (đ):", txtVisitRate);

        row++;
        addPair(p, g, 0, row, "Ngày công chuẩn:", txtWorkDays);
        addPair(p, g, 2, row, "Giờ công chuẩn:", txtWorkHours);
        addPair(p, g, 4, row, "Hệ số tăng ca (OT):", txtOtMultiplier);

        row++;
        addPair(p, g, 0, row, "Phụ cấp ca trực (đ):", txtShiftAllowance);
        addPair(p, g, 2, row, "Thưởng chuyên cần (đ):", txtPerfectBonus);

        JPanel bhxhBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        bhxhBox.setOpaque(false);
        bhxhBox.add(txtBhxhPercent);
        JButton btnStandardBhxh = new JButton("10.5%");
        btnStandardBhxh.setToolTipText("Áp dụng mức BHXH/BHYT/BHTN chuẩn 10.5%");
        btnStandardBhxh.addActionListener(e -> txtBhxhPercent.setText("10.5"));
        bhxhBox.add(btnStandardBhxh);
        addPair(p, g, 4, row, "Tỷ lệ BHXH (%):", bhxhBox);

        row++;
        g.gridx = 0; g.gridy = row; g.gridwidth = 6;
        chkActive.setOpaque(false);
        p.add(chkActive, g);
        return p;
    }

    // Thêm cặp thông tin
    private static void addPair(JPanel panel, GridBagConstraints g, int col, int row, String label, Component comp) {
        g.gridwidth = 1;
        g.weightx = 0;
        g.gridx = col;
        g.gridy = row;
        JLabel lbl = new JLabel(label);
        lbl.setFont(UngDungPhongChu.BODY);
        panel.add(lbl, g);
        g.weightx = 1;
        g.gridx = col + 1;
        panel.add(comp, g);
    }

    // Dựng thao tác thanh
    private JPanel buildActionBar() {
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setOpaque(false);
        lblStatus.setFont(UngDungPhongChu.SMALL);
        lblStatus.setForeground(new Color(60, 75, 90));
        bar.add(lblStatus, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.setOpaque(false);
        JButton btnNew = new JButton("Thêm mới");
        btnNew.addActionListener(e -> resetForm());
        JButton btnSave = new JButton("Lưu cấu hình");
        btnSave.setFont(UngDungPhongChu.BODY_BOLD);
        btnSave.addActionListener(e -> saveForm());
        JButton btnDelete = new JButton("Xóa dòng");
        btnDelete.addActionListener(e -> deleteSelected());
        JButton btnClose = new JButton("Đóng");
        btnClose.addActionListener(e -> dispose());
        buttons.add(btnNew);
        buttons.add(btnSave);
        buttons.add(btnDelete);
        buttons.add(btnClose);
        bar.add(buttons, BorderLayout.EAST);
        return bar;
    }

    // Tải ban đầu dữ liệu
    private void loadInitialData() {
        var auth = KhamBenhPhienNguCanh.current();
        int facilityId = auth != null ? auth.facilityId() : 1;
        DocDuLieuNen.load(() -> new LoadedState(
                readPort.listRoles(),
                readPort.listDepartments(facilityId),
                handler.listAll()
        ), state -> {
            cboRole.removeAllItems();
            cboRole.addItem(new ScopeChoice(null, "Tất cả vai trò"));
            for (RoleOption r : state.roles()) {
                cboRole.addItem(new ScopeChoice(r.id(), r.name()));
            }
            cboDept.removeAllItems();
            cboDept.addItem(new ScopeChoice(null, "Tất cả khoa"));
            for (DepartmentOption d : state.departments()) {
                cboDept.addItem(new ScopeChoice(d.id(), d.name()));
            }
            renderPolicies(state.policies());
        }, ex -> lblStatus.setText("Không tải được dữ liệu cấu hình lương."));
    }

    // Tải lại policies
    private void reloadPolicies() {
        DocDuLieuNen.load(handler::listAll, this::renderPolicies,
                ex -> lblStatus.setText("Không tải lại được danh sách cấu hình."));
    }

    // Hiển thị policies
    private void renderPolicies(List<CauHinhThamSoLuongDuLieu> rows) {
        policies = rows == null ? List.of() : rows;
        model.setRowCount(0);
        for (var p : policies) {
            BigDecimal pct = p.socialInsuranceRate().multiply(BigDecimal.valueOf(100)).stripTrailingZeros();
            model.addRow(new Object[]{
                    p.id(), p.roleName(), p.departmentName(),
                    MONEY_FMT.format(p.examVisitRate()),
                    p.standardWorkDays().stripTrailingZeros().toPlainString(),
                    p.standardWorkHours().stripTrailingZeros().toPlainString(),
                    p.overtimeMultiplier().stripTrailingZeros().toPlainString(),
                    MONEY_FMT.format(p.onCallShiftAllowance()),
                    MONEY_FMT.format(p.perfectAttendanceBonus()),
                    pct.toPlainString() + "%",
                    p.active() ? "Đang dùng" : "Tạm dừng"
            });
        }
        lblStatus.setText("Đã tải " + policies.size() + " dòng cấu hình tham số lương.");
    }

    // Đổ dữ liệu vào biểu mẫu
    private void populateForm(CauHinhThamSoLuongDuLieu p) {
        editingId = p.id();
        selectChoice(cboRole, p.roleId());
        selectChoice(cboDept, p.departmentId());
        txtVisitRate.setText(p.examVisitRate().stripTrailingZeros().toPlainString());
        txtWorkDays.setText(p.standardWorkDays().stripTrailingZeros().toPlainString());
        txtWorkHours.setText(p.standardWorkHours().stripTrailingZeros().toPlainString());
        txtOtMultiplier.setText(p.overtimeMultiplier().stripTrailingZeros().toPlainString());
        txtShiftAllowance.setText(p.onCallShiftAllowance().stripTrailingZeros().toPlainString());
        txtPerfectBonus.setText(p.perfectAttendanceBonus().stripTrailingZeros().toPlainString());
        txtBhxhPercent.setText(p.socialInsuranceRate().multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString());
        chkActive.setSelected(p.active());
    }

    // Đặt lại biểu mẫu về trạng thái ban đầu
    private void resetForm() {
        editingId = 0;
        table.clearSelection();
        if (cboRole.getItemCount() > 0) cboRole.setSelectedIndex(0);
        if (cboDept.getItemCount() > 0) cboDept.setSelectedIndex(0);
        txtVisitRate.setText("30000");
        txtWorkDays.setText("26");
        txtWorkHours.setText("208");
        txtOtMultiplier.setText("1.5");
        txtShiftAllowance.setText("0");
        txtPerfectBonus.setText("0");
        txtBhxhPercent.setText("10.5");
        chkActive.setSelected(true);
        lblStatus.setText("Đang tạo dòng cấu hình mới.");
    }

    // Lưu biểu mẫu
    private void saveForm() {
        var actor = KhamBenhPhienNguCanh.current();
        try {
            var role = (ScopeChoice) cboRole.getSelectedItem();
            var dept = (ScopeChoice) cboDept.getSelectedItem();
            BigDecimal visitRate = parseNumber(txtVisitRate.getText());
            BigDecimal workDays = parseNumber(txtWorkDays.getText());
            BigDecimal workHours = parseNumber(txtWorkHours.getText());
            BigDecimal otMul = parseNumber(txtOtMultiplier.getText());
            BigDecimal shiftAllow = parseNumber(txtShiftAllowance.getText());
            BigDecimal perfectBonus = parseNumber(txtPerfectBonus.getText());
            BigDecimal bhxhRate = parseNumber(txtBhxhPercent.getText())
                    .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);

            var payload = new CauHinhThamSoLuongDuLieu(
                    editingId,
                    role != null ? role.id() : null, role != null ? role.label() : "",
                    dept != null ? dept.id() : null, dept != null ? dept.label() : "",
                    visitRate, workDays, workHours, otMul, shiftAllow, perfectBonus, bhxhRate,
                    chkActive.isSelected());

            DocDuLieuNen.load(() -> handler.save(payload, actor), result -> {
                if (result.isFailure()) {
                    JOptionPane.showMessageDialog(this, result.getError().orElseThrow().message(),
                            "Không thể lưu cấu hình", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                editingId = result.valueOrThrow();
                lblStatus.setText("Đã lưu cấu hình tham số lương thành công.");
                reloadPolicies();
            }, ex -> JOptionPane.showMessageDialog(this, "Lỗi khi lưu cấu hình: " + ex.getMessage(),
                    "Lỗi hệ thống", JOptionPane.ERROR_MESSAGE));
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
        }
    }

    // Xóa đang chọn
    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= policies.size()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn dòng cấu hình cần xóa.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        var target = policies.get(row);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Xóa cấu hình lương cho [" + target.roleName() + " / " + target.departmentName() + "]?",
                "Xác nhận xóa", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        var actor = KhamBenhPhienNguCanh.current();
        DocDuLieuNen.load(() -> handler.delete(target.id(), actor), result -> {
            if (result.isFailure()) {
                JOptionPane.showMessageDialog(this, result.getError().orElseThrow().message(),
                        "Không thể xóa", JOptionPane.WARNING_MESSAGE);
                return;
            }
            resetForm();
            reloadPolicies();
        }, ex -> JOptionPane.showMessageDialog(this, "Lỗi khi xóa cấu hình: " + ex.getMessage(),
                "Lỗi hệ thống", JOptionPane.ERROR_MESSAGE));
    }

    // Chọn choice
    private static void selectChoice(JComboBox<ScopeChoice> combo, Integer targetId) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            ScopeChoice item = combo.getItemAt(i);
            if (Objects.equals(item.id(), targetId)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
        if (combo.getItemCount() > 0) combo.setSelectedIndex(0);
    }

    // Phân tích số
    private static BigDecimal parseNumber(String raw) {
        String cleaned = Objects.toString(raw, "").trim().replace(",", "");
        if (cleaned.isEmpty()) throw new IllegalArgumentException("Vui lòng nhập đầy đủ các trường số.");
        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Giá trị số không hợp lệ: " + raw);
        }
    }

    private record LoadedState(List<RoleOption> roles, List<DepartmentOption> departments,
                               List<CauHinhThamSoLuongDuLieu> policies) {}
}
