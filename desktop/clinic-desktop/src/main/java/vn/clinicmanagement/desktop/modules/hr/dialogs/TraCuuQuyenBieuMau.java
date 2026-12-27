package vn.clinicmanagement.desktop.modules.hr.dialogs;

import java.awt.*;
import java.util.Comparator;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import vn.clinicmanagement.application.hr.handler.PhanCongNhanVienHandler;
import vn.clinicmanagement.application.hr.handler.QuyenVaiTroNhanSuHandler;
import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.*;
import vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.PermissionRow;
import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

final class TraCuuQuyenBieuMau extends JPanel {
    private final INhanSuRepository data;
    private final JComboBox<EmployeeRow> employees = new JComboBox<>();
    private final JComboBox<RoleOption> roles = new JComboBox<>();
    private final JComboBox<DepartmentOption> departments = new JComboBox<>();
    private final JButton lookup = new JButton("Tra cứu");
    private final JLabel context = new JLabel("Chọn nhân viên để xem quyền theo vai trò.");
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Phân hệ", "Hành động", "Trạng thái", "Phạm vi"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private List<RoleOption> allRoles = List.of();
    private PhanCongNhanVienHandler.PhanCong assignment;
    private final JLabel warehouse = new JLabel();
    private boolean busy;

    TraCuuQuyenBieuMau(INhanSuRepository data) {
        super(new BorderLayout(8, 8));
        this.data = data;
        setBorder(BorderFactory.createEmptyBorder(12, 8, 8, 8));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        employees.setPreferredSize(new Dimension(260, 28));
        employees.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, v instanceof EmployeeRow e ? e.maNhanVien() + " · " + e.hoTen() : v, i, s, f);
            }
        });
        roles.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, v instanceof RoleOption r
                        ? PhanQuyenNhanSuGiaoDien.role(r.ma(), r.ten()) : v, i, s, f);
            }
        });
        top.add(new JLabel("Nhân viên")); top.add(employees);
        top.add(new JLabel("Vai trò")); top.add(roles);
        top.add(new JLabel("Khoa")); top.add(departments); top.add(lookup);
        add(top, BorderLayout.NORTH);
        table.setRowHeight(25);
        table.setAutoCreateRowSorter(true);
        add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel bottom = new JPanel(new GridLayout(0, 1, 0, 4));
        bottom.add(context);
        bottom.add(warehouse);
        bottom.add(new JLabel("Quyền theo ma trận còn phụ thuộc phiên, khoa, phân công và trạng thái hồ sơ khi thực hiện."));
        add(bottom, BorderLayout.SOUTH);
        lookup.addActionListener(e -> lookup());
        departments.addActionListener(e -> { if (!busy) loadMatrix(); });
        employees.addActionListener(e -> {
            if (!busy) {
                assignment = null;
                roles.removeAllItems();
                departments.removeAllItems();
                model.setRowCount(0);
                warehouse.setText("");
                context.setText("Bấm Tra cứu để tải nhân viên đã chọn.");
            }
        });
        initialize();
    }
    private PhanCongNhanVienHandler handler() { return PhanQuyenDesktop.gan(new PhanCongNhanVienHandler(data)); }
    private record Options(List<EmployeeRow> employees, List<RoleOption> roles) {}
    private void initialize() {
        busy = true;
        PhanQuyenNhanSuGiaoDien.background(this, () -> new Options(handler().employees(), handler().roles()), x -> {
            allRoles = x.roles();
            for (var employee : x.employees()) employees.addItem(employee);
        }, () -> busy = false);
    }
    private record Result(PhanCongNhanVienHandler.PhanCong assignment, List<DepartmentOption> departments) {}
    private void lookup() {
        if (busy || !(employees.getSelectedItem() instanceof EmployeeRow employee)) return;
        busy = true; employees.setEnabled(false); lookup.setEnabled(false);
        roles.removeAllItems();
        departments.removeAllItems();
        assignment = null;
        warehouse.setText("");
        model.setRowCount(0);
        context.setText("Đang tải phân công…");
        PhanQuyenNhanSuGiaoDien.background(this, () -> new Result(handler().load(employee.id()), handler().departments()), result -> {
            assignment = result.assignment();
            for (var role : allRoles) if (result.assignment().roles().contains(role.id())) roles.addItem(role);
            result.departments().stream().filter(d -> assignment.departments().contains(d.id()))
                    .forEach(departments::addItem);
            String state = !assignment.active() ? "Đã khóa" : "Đang hoạt động";
            context.setText(employee.hoTen() + " · " + state + " · "
                    + departments.getItemCount() + " khoa được phân công tại cơ sở");
            model.setRowCount(0);
        }, () -> {
            busy = false;
            employees.setEnabled(true);
            lookup.setEnabled(true);
            if (roles.getSelectedItem() != null) loadMatrix();
        });
    }
    {
        roles.addActionListener(e -> { if (!busy) loadMatrix(); });
    }
    private record Access(List<PermissionRow> rows, java.util.Set<String> pending, List<String> warehouses) {}
    private void loadMatrix() {
        if (!(roles.getSelectedItem() instanceof RoleOption role) || assignment == null) {
            model.setRowCount(0);
            return;
        }
        var employee = assignment;
        var department = (DepartmentOption) departments.getSelectedItem();
        model.setRowCount(0);
        warehouse.setText("");
        departments.setEnabled(false);
        busy = true; employees.setEnabled(false); roles.setEnabled(false); lookup.setEnabled(false);
        PhanQuyenNhanSuGiaoDien.background(this, () -> {
                    var permissions = PhanQuyenDesktop.gan(new QuyenVaiTroNhanSuHandler(data));
                    var pending = permissions.getChoChot(role.id()).stream().map(p -> p.key())
                            .collect(java.util.stream.Collectors.toSet());
                    return new Access(permissions.getDanhSachQuyenVaiTro(role.id()), pending,
                            department == null ? List.of() : handler().warehouses(employee.employeeId(), department.id()));
                }, access -> {
                    model.setRowCount(0);
                    if (department != null) warehouse.setText("Kho được giao · "
                            + (access.warehouses().isEmpty() ? "Chưa có" : String.join(", ", access.warehouses())));
                    access.rows().stream().sorted(Comparator.comparing(PermissionRow::phanHe).thenComparing(PermissionRow::hanhDong))
                            .forEach(p -> {
                                String action;
                                try { action = HanhDongQuyen.tuMa(p.hanhDong()).getDescription(); }
                                catch (RuntimeException ex) { action = p.hanhDong(); }
                                String state = "Chưa cấp";
                                if (access.pending().contains(p.phanHe() + "::" + p.hanhDong())) state = "Cần chốt";
                                else if (p.duocPhep()) {
                                    if (!employee.active()) state = "Tài khoản đã khóa";
                                    else if (department == null) state = "Chưa có khoa";
                                    else if ("KHO_DUOC_GIAO".equals(p.phamViDuLieu()) && access.warehouses().isEmpty())
                                        state = "Chưa có kho được giao";
                                    else state = "Được cấp theo ma trận";
                                }
                                model.addRow(new Object[]{PhanQuyenNhanSuGiaoDien.module(p.phanHe()), action,
                                        state,
                                        p.duocPhep() ? PhanQuyenNhanSuGiaoDien.scope(p.phamViDuLieu()) : "—"});
                            });
                }, () -> {
                    busy = false;
                    employees.setEnabled(true); roles.setEnabled(true); lookup.setEnabled(true);
                    departments.setEnabled(true);
                });
    }
}
