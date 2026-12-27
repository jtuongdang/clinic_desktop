package vn.clinicmanagement.desktop.modules.hr.dialogs;

import java.awt.*;
import java.util.List;
import java.util.HashSet;
import javax.swing.*;
import vn.clinicmanagement.application.hr.handler.PhanCongNhanVienHandler;
import vn.clinicmanagement.application.hr.handler.PhanCongNhanVienHandler.PhanCong;
import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.*;
import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop;
import vn.clinicmanagement.desktop.core.audit.NhatKyKiemToanDesktop;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;

final class PhanCongNhanVienBieuMau extends JPanel {
    private final INhanSuRepository data;
    private final JComboBox<EmployeeRow> employees = new JComboBox<>();
    private final JList<RoleOption> roles = new JList<>();
    private final JList<DepartmentOption> departments = new JList<>();
    private final JButton load = new JButton("Tải phân công");
    private final JButton save = new JButton("Lưu phân công");
    private final JLabel status = new JLabel("Chọn nhân viên và tải phân công.");
    private List<RoleOption> roleOptions = List.of();
    private List<DepartmentOption> departmentOptions = List.of();
    private PhanCong before;
    private boolean busy;

    PhanCongNhanVienBieuMau(INhanSuRepository data, int employeeId) {
        super(new BorderLayout(8, 8));
        this.data = data;
        setBorder(BorderFactory.createEmptyBorder(12, 8, 8, 8));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Nhân viên"));
        employees.setPreferredSize(new Dimension(280, 28));
        employees.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, v instanceof EmployeeRow e ? e.maNhanVien() + " · " + e.hoTen() : v, i, s, f);
            }
        });
        top.add(employees);
        top.add(load);
        add(top, BorderLayout.NORTH);
        roles.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        roles.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, v instanceof RoleOption r
                        ? PhanQuyenNhanSuGiaoDien.role(r.ma(), r.ten()) : v, i, s, f);
            }
        });
        departments.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JPanel center = new JPanel(new GridLayout(1, 2, 12, 0));
        center.add(section("Vai trò · dùng chung toàn hệ thống", roles));
        center.add(section("Khoa phòng tại cơ sở hiện tại", departments));
        add(center, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(status, BorderLayout.CENTER);
        bottom.add(save, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);
        save.setEnabled(false);
        roles.setEnabled(false);
        departments.setEnabled(false);
        load.addActionListener(e -> loadEmployee());
        save.addActionListener(e -> save());
        employees.addActionListener(e -> update());
        initialize(employeeId);
    }

    private static JPanel section(String title, JList<?> list) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createTitledBorder(title));
        p.add(new JScrollPane(list));
        return p;
    }

    private PhanCongNhanVienHandler handler() { return PhanQuyenDesktop.gan(new PhanCongNhanVienHandler(data)); }

    private record Options(List<EmployeeRow> employees, List<RoleOption> roles, List<DepartmentOption> departments) {}
    private void initialize(int employeeId) {
        busy = true;
        update();
        PhanQuyenNhanSuGiaoDien.background(this, () -> {
            var h = handler();
            return new Options(h.employees(), h.roles(), h.departments());
        }, options -> {
            roleOptions = options.roles();
            departmentOptions = options.departments();
            roles.setListData(roleOptions.toArray(RoleOption[]::new));
            departments.setListData(departmentOptions.toArray(DepartmentOption[]::new));
            for (var e : options.employees()) employees.addItem(e);
        }, () -> {
            busy = false;
            update();
            for (int i = 0; i < employees.getItemCount(); i++) {
                if (employees.getItemAt(i).id() == employeeId) {
                    employees.setSelectedIndex(i);
                    loadEmployee();
                    break;
                }
            }
        });
    }

    private boolean matchesSelected() {
        return before != null && employees.getSelectedItem() instanceof EmployeeRow e && e.id() == before.employeeId();
    }
    private List<Integer> selectedRoles() { return roles.getSelectedValuesList().stream().map(RoleOption::id).toList(); }
    private List<Integer> selectedDepartments() { return departments.getSelectedValuesList().stream().map(DepartmentOption::id).toList(); }
    private boolean dirty() {
        return before != null && (!new HashSet<>(before.roles()).equals(new HashSet<>(selectedRoles()))
                || !new HashSet<>(before.departments()).equals(new HashSet<>(selectedDepartments())));
    }
    boolean hasChanges() { return dirty(); }
    boolean isBusy() { return busy; }
    private void update() {
        employees.setEnabled(!busy);
        load.setEnabled(!busy && employees.getSelectedItem() != null);
        roles.setEnabled(!busy && matchesSelected());
        departments.setEnabled(!busy && matchesSelected());
        save.setEnabled(!busy && matchesSelected() && dirty());
    }
    private void loadEmployee() {
        if (busy || !(employees.getSelectedItem() instanceof EmployeeRow e)) return;
        if (dirty() && JOptionPane.showConfirmDialog(this, "Bỏ thay đổi chưa lưu?", "Tải phân công",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        busy = true; update();
        PhanQuyenNhanSuGiaoDien.background(this, () -> handler().load(e.id()), this::display,
                () -> { busy = false; update(); });
    }
    private void display(PhanCong assignment) {
        before = assignment;
        roles.setSelectedIndices(java.util.stream.IntStream.range(0, roleOptions.size())
                .filter(i -> assignment.roles().contains(roleOptions.get(i).id())).toArray());
        departments.setSelectedIndices(java.util.stream.IntStream.range(0, departmentOptions.size())
                .filter(i -> assignment.departments().contains(departmentOptions.get(i).id())).toArray());
        status.setText("Đã tải phân công · Giữ Ctrl hoặc Command để chọn nhiều mục.");
    }
    private void save() {
        if (busy || !matchesSelected()) return;
        var original = before;
        var r = selectedRoles();
        var d = selectedDepartments();
        if (!dirty()) return;
        if (JOptionPane.showConfirmDialog(this,
                "Thay đổi vai trò có hiệu lực trên toàn hệ thống. Lưu phân công này?",
                "Xác nhận phân công", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        String reason = PhanQuyenNhanSuGiaoDien.reason(this);
        if (reason == null) return;
        busy = true; update();
        PhanQuyenNhanSuGiaoDien.background(this, () -> {
            handler().save(original, r, d, reason);
            NhatKyKiemToanDesktop.logAction(KiemToanHanhDongMa.ROLE_ASSIGNMENT_CHANGED,
                    KiemToanTaiNguyenLoai.EMPLOYEE, original.employeeId());
            return new PhanCong(original.employeeId(), r, d);
        }, x -> { display(x); status.setText("Đã lưu phân công."); }, () -> { busy = false; update(); });
    }
    {
        roles.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) update(); });
        departments.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) update(); });
    }
}
