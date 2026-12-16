package vn.clinicmanagement.desktop.modules.hr;
import vn.clinicmanagement.desktop.modules.hr.dialogs.CapNhatNhanVienHopThoai;

import vn.clinicmanagement.application.hr.NhanSuHoSoPort.DepartmentOption;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.hr.components.*;
import vn.clinicmanagement.desktop.modules.hr.components.NhanSuBangHoTro.ViewSection;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import static vn.clinicmanagement.desktop.modules.hr.components.NhanSuBangHoTro.exportTableCsv;

/**
 * Màn hình Quản Lý Nhân Sự, Chấm Công & Tiền Lương (theo kiến trúc điều phối các panel con).
 */
public class NhanSuDesktop extends CoSoManHinhDesktop {
    private static final String SEARCH_PLACEHOLDER = "Tìm kiếm (Ctrl+F)";

    private final NhanSuCompositionRoot.Services services;
    private final boolean selfOnlyMode;
    private final int selfEmployeeId;
    private ViewSection activeSection = ViewSection.ALL_EMPLOYEES;

    private NhanSuThanhCongCu toolbar;
    private final NhanSuCayDanhMucPanel treePanel;
    private final NhanSuHoSoPanel hoSoPanel;
    private final NhanSuLichChamCongPanel lichChamCongPanel;
    private NhanSuTienLuongPanel tienLuongPanel;

    private final JTextField txtSearch = new JTextField(SEARCH_PLACEHOLDER);
    private final JLabel lblSectionTitle = new JLabel("DANH SÁCH NHÂN VIÊN");
    private final JLabel lblStatus = new JLabel("Sẵn sàng.");
    private final CardLayout tableCards = new CardLayout();
    private final JPanel tableCardPanel = new JPanel(tableCards);

    public NhanSuDesktop() {
        this(GraphicsEnvironment.isHeadless() || System.getProperty("surefire.test.class.path") != null
                ? NhanSuCompositionRoot.createDefault()
                : NhanSuCompositionRoot.createProduction());
    }

    public NhanSuDesktop(NhanSuCompositionRoot.Services rawServices) {
        super("user", resolveViewTitle(), "👥");
        Objects.requireNonNull(rawServices, "services");
        var auth = KhamBenhPhienNguCanh.current();
        this.selfOnlyMode = auth != null && !"ADMIN".equalsIgnoreCase(auth.roleCode());
        this.selfEmployeeId = this.selfOnlyMode ? auth.employeeId() : 0;
        this.services = this.selfOnlyMode ? wrapSelfOnlyServices(rawServices, this.selfEmployeeId) : rawServices;
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        this.treePanel = new NhanSuCayDanhMucPanel(this::switchSection);

        this.hoSoPanel = new NhanSuHoSoPanel(
                this.services,
                lblStatus::setText,
                (total, active) -> {
                    treePanel.setTotalEmployees(total);
                    treePanel.setActiveEmployees(active);
                },
                () -> guarded("THEM", this::openScheduleForSelected),
                (empId, checkOut) -> recordAttendanceFor(empId, checkOut),
                this::reloadEmployeesOnly
        );

        this.lichChamCongPanel = new NhanSuLichChamCongPanel(
                this.services.readPort(),
                hoSoPanel::getAllEmployees,
                lblStatus::setText,
                treePanel::setAttendanceCount,
                () -> switchSection(ViewSection.SCHEDULES)
        );

        this.toolbar = new NhanSuThanhCongCu(new NhanSuThanhCongCu.Actions(
                () -> guarded("THEM", () -> hoSoPanel.openCreateEmployeeDialog(this::reloadEmployeesOnly)),
                () -> guarded("SUA", hoSoPanel::editSelectedEmployee),
                () -> guarded("SUA", hoSoPanel::openAssignRolesDialog),
                () -> guarded("SUA", hoSoPanel::openResetPasswordDialog),
                () -> guarded("DUYET", hoSoPanel::openPermissionMatrixDialog),
                () -> guarded("SUA", hoSoPanel::toggleSelectedEmployeeStatus),
                () -> guarded("THEM", this::openScheduleForSelected),
                () -> guarded("SUA", lichChamCongPanel::openShiftManager),
                () -> recordAttendanceFor(null, false),
                () -> recordAttendanceFor(null, true),
                () -> guarded("SUA", lichChamCongPanel::openAdjustAttendanceDialog),
                () -> guarded("IN_XUAT", () -> lichChamCongPanel.printMatrix(activeSection == ViewSection.ATTENDANCE)),
                () -> guarded("SUA", () -> tienLuongPanel.calculatePayroll(toolbar.selectedMonth(), toolbar.selectedYear())),
                () -> guarded("SUA", () -> tienLuongPanel.openAdjustPayrollLineDialog()),
                () -> guarded("IN_XUAT", tienLuongPanel::showPayslipDialog),
                () -> guarded("IN_XUAT", tienLuongPanel::showPeriodPayrollPrintDialog),
                () -> guarded("DUYET", () -> tienLuongPanel.lockPayroll()),
                () -> guarded("DUYET", () -> tienLuongPanel.reopenPayroll()),
                () -> guarded("IN_XUAT", this::exportActiveTableCsv),
                this::switchSection,
                this::applyFilter,
                () -> tienLuongPanel.loadPayrollLines(searchKeyword()),
                this::onMonthYearChanged,
                kw -> {
                    txtSearch.setForeground(Color.BLACK);
                    txtSearch.setText(kw);
                    applyFilter();
                },
                this::reloadAll
        ));

        this.tienLuongPanel = new NhanSuTienLuongPanel(
                this.services.readPort(),
                this.services.payroll(),
                this.services.payrollPolicy(),
                toolbar.getCboPeriod(),
                lblStatus::setText,
                lblSectionTitle::setText,
                treePanel::setTotalPayrollText,
                (m, y) -> {
                    toolbar.getCboMonth().setSelectedItem(m);
                    toolbar.getCboYear().setSelectedItem(y);
                    onMonthYearChanged();
                    switchSection(ViewSection.ATTENDANCE);
                }
        );

        add(toolbar, BorderLayout.NORTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, treePanel, buildRightTablePanel());
        splitPane.setDividerLocation(245);
        splitPane.setDividerSize(4);
        splitPane.setBorder(null);
        add(splitPane, BorderLayout.CENTER);

        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("control F"), "focus-search");
        getActionMap().put("focus-search", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                txtSearch.requestFocusInWindow();
                txtSearch.selectAll();
            }
        });

        reloadAll();
    }

    // Lấy tbl employees
    public JTable getTblEmployees() { return hoSoPanel.getTable(); }
    // Lấy tbl schedules
    public JTable getTblSchedules() { return lichChamCongPanel.getTblSchedules(); }
    // Lấy tbl chấm công
    public JTable getTblAttendance() { return lichChamCongPanel.getTblAttendance(); }
    // Lấy tbl bảng lương periods
    public JTable getTblPayrollPeriods() { return tienLuongPanel.getTblPayrollPeriods(); }
    // Lấy tbl bảng lương
    public JTable getTblPayroll() { return tienLuongPanel.getTblPayroll(); }

    // Tạo nhân viên sửa khung
    public CapNhatNhanVienHopThoai createEmployeeEditPanel(int employeeId) {
        return hoSoPanel.createEmployeeEditPanel(employeeId);
    }

    // Dựng bên phải bảng khung
    private JPanel buildRightTablePanel() {
        JPanel right = new JPanel(new BorderLayout(0, 0));
        right.setBackground(Color.WHITE);

        JPanel north = new JPanel(new BorderLayout(0, 2));
        north.setBackground(Color.WHITE);
        lblSectionTitle.setFont(UngDungPhongChu.BODY_BOLD);
        lblSectionTitle.setForeground(new Color(10, 86, 179));
        lblSectionTitle.setBorder(new EmptyBorder(5, 8, 4, 8));
        north.add(lblSectionTitle, BorderLayout.NORTH);

        JPanel searchBar = new JPanel(new BorderLayout(5, 0));
        searchBar.setBackground(new Color(255, 255, 204));
        searchBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 215, 180), 1),
                new EmptyBorder(3, 8, 3, 8)));
        txtSearch.setFont(UngDungPhongChu.BODY);
        txtSearch.setForeground(new Color(120, 120, 120));
        txtSearch.setBackground(new Color(255, 255, 204));
        txtSearch.setBorder(null);
        txtSearch.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) {
                if (SEARCH_PLACEHOLDER.equals(txtSearch.getText())) {
                    txtSearch.setText("");
                    txtSearch.setForeground(Color.BLACK);
                }
            }
            @Override public void focusLost(java.awt.event.FocusEvent e) {
                if (txtSearch.getText().trim().isEmpty()) {
                    txtSearch.setText(SEARCH_PLACEHOLDER);
                    txtSearch.setForeground(new Color(120, 120, 120));
                }
            }
        });
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        searchBar.add(txtSearch, BorderLayout.CENTER);
        searchBar.add(new JLabel("🔍"), BorderLayout.EAST);
        north.add(searchBar, BorderLayout.SOUTH);
        right.add(north, BorderLayout.NORTH);

        tableCardPanel.add(hoSoPanel, "EMPLOYEES");
        tableCardPanel.add(lichChamCongPanel.getSchedulesView(), "SCHEDULES");
        tableCardPanel.add(lichChamCongPanel.getAttendanceView(), "ATTENDANCE");
        tableCardPanel.add(tienLuongPanel, "PAYROLL");
        right.add(tableCardPanel, BorderLayout.CENTER);

        lblStatus.setFont(UngDungPhongChu.BODY);
        lblStatus.setForeground(new Color(70, 85, 100));
        lblStatus.setBorder(new EmptyBorder(4, 8, 4, 8));
        right.add(lblStatus, BorderLayout.SOUTH);
        return right;
    }

    // Chuyển mục
    private void switchSection(ViewSection section) {
        activeSection = section;
        lblSectionTitle.setText(section.label.toUpperCase(Locale.ROOT));
        switch (section) {
            case ALL_EMPLOYEES, ACTIVE_EMPLOYEES, LOCKED_EMPLOYEES -> {
                tableCards.show(tableCardPanel, "EMPLOYEES");
                hoSoPanel.filterEmployees(activeSection, searchKeyword(), selectedDept());
            }
            case SCHEDULES -> {
                tableCards.show(tableCardPanel, "SCHEDULES");
                lichChamCongPanel.renderSchedules(toolbar.selectedMonth(), toolbar.selectedYear(), searchKeyword(), selectedDept());
            }
            case ATTENDANCE -> {
                tableCards.show(tableCardPanel, "ATTENDANCE");
                lichChamCongPanel.renderAttendance(toolbar.selectedMonth(), toolbar.selectedYear(), searchKeyword(), selectedDept());
            }
            case PAYROLL -> {
                tableCards.show(tableCardPanel, "PAYROLL");
                tienLuongPanel.showPayrollPeriodsOverview(searchKeyword());
            }
        }
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void applyFilter() {
        String kw = searchKeyword();
        String dept = selectedDept();
        switch (activeSection) {
            case ALL_EMPLOYEES, ACTIVE_EMPLOYEES, LOCKED_EMPLOYEES -> hoSoPanel.filterEmployees(activeSection, kw, dept);
            case SCHEDULES -> lichChamCongPanel.renderSchedules(toolbar.selectedMonth(), toolbar.selectedYear(), kw, dept);
            case ATTENDANCE -> lichChamCongPanel.renderAttendance(toolbar.selectedMonth(), toolbar.selectedYear(), kw, dept);
            case PAYROLL -> tienLuongPanel.applyFilter(kw);
        }
    }

    // Tìm kiếm từ khóa
    private String searchKeyword() {
        String s = txtSearch.getText().trim();
        return SEARCH_PLACEHOLDER.equals(s) ? "" : s.toLowerCase(Locale.ROOT);
    }

    // Xử lý đang chọn khoa
    private String selectedDept() {
        return Objects.toString(toolbar.getCboDeptFilter().getSelectedItem(), "Tất cả khoa");
    }

    @Override public void onShow() { reloadAll(); }
    @Override public void refreshData() { reloadAll(); }

    // Tải lại tất cả
    public void reloadAll() {
        loadDepartmentsFilter();
        reloadEmployeesOnly();
        onMonthYearChanged();
        tienLuongPanel.loadPayrollPeriods(searchKeyword());
    }

    // Tải lại employees chỉ
    private void reloadEmployeesOnly() {
        hoSoPanel.loadEmployees(activeSection, searchKeyword(), selectedDept());
    }

    // Xử lý sự kiện tháng năm thay đổi
    private void onMonthYearChanged() {
        int m = toolbar.selectedMonth();
        int y = toolbar.selectedYear();
        lichChamCongPanel.loadSchedules(m, y, searchKeyword(), selectedDept());
        lichChamCongPanel.loadAttendance(m, y, searchKeyword(), selectedDept());
    }

    // Tải departments bộ lọc
    private void loadDepartmentsFilter() {
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) return;
        new SwingWorker<List<DepartmentOption>, Void>() {
            @Override protected List<DepartmentOption> doInBackground() { return services.readPort().listDepartments(auth.facilityId()); }
            @Override protected void done() {
                try {
                    JComboBox<String> cbo = toolbar.getCboDeptFilter();
                    String current = Objects.toString(cbo.getSelectedItem(), "Tất cả khoa");
                    cbo.removeAllItems();
                    cbo.addItem("Tất cả khoa");
                    for (DepartmentOption d : get()) cbo.addItem(d.name());
                    cbo.setSelectedItem(current);
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Mở lịch làm việc cho đang chọn
    private void openScheduleForSelected() {
        ViewSection requestSection = activeSection;
        lichChamCongPanel.openScheduleDialogFor(hoSoPanel.getSelectedEmployeeId(), LocalDate.now(),
                () -> isShowing() && activeSection == requestSection);
    }

    // Ghi nhận chấm công cho nhân viên (chế độ cá nhân luôn chấm công cho chính mình)
    private void recordAttendanceFor(Integer empId, boolean checkOut) {
        Integer targetId = selfOnlyMode ? selfEmployeeId : empId;
        lichChamCongPanel.recordAttendance(targetId, checkOut);
    }

    // Xác định tiêu đề thẻ theo vai trò quản trị hay nhân viên cá nhân
    private static String resolveViewTitle() {
        var auth = KhamBenhPhienNguCanh.current();
        return (auth != null && !"ADMIN".equalsIgnoreCase(auth.roleCode()))
                ? "Cá Nhân & Chấm Công"
                : "Quản Lý Nhân Sự";
    }

    // Bọc cổng đọc nhân sự chỉ cho phép xem dữ liệu và tự chấm công của chính nhân viên đang đăng nhập
    private static NhanSuCompositionRoot.Services wrapSelfOnlyServices(
            NhanSuCompositionRoot.Services base, int selfEmpId) {
        var delegate = base.readPort();
        final String[] selfCodeHolder = new String[]{null};
        var wrappedPort = (vn.clinicmanagement.application.hr.NhanSuReadPort) java.lang.reflect.Proxy.newProxyInstance(
                vn.clinicmanagement.application.hr.NhanSuReadPort.class.getClassLoader(),
                new Class<?>[]{vn.clinicmanagement.application.hr.NhanSuReadPort.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("hasPermission".equals(name)) {
                        String action = args != null && args.length >= 3 ? String.valueOf(args[2]) : "";
                        return "XEM".equalsIgnoreCase(action) || "IN_XUAT".equalsIgnoreCase(action);
                    }
                    if ("recordCheckInOrOut".equals(name) && args != null && args.length >= 4) {
                        delegate.recordCheckInOrOut(selfEmpId, (int) args[1], (boolean) args[2], selfEmpId);
                        return null;
                    }
                    if ("listEmployees".equals(name) && args != null && args.length == 1) {
                        var all = delegate.listEmployees((int) args[0]);
                        var mine = all.stream().filter(e -> e.id() == selfEmpId).toList();
                        if (!mine.isEmpty()) selfCodeHolder[0] = mine.get(0).maNhanVien();
                        return mine;
                    }
                    if ("getEmployeeDetail".equals(name) && args != null && args.length == 1) {
                        int reqId = (int) args[0];
                        if (reqId != selfEmpId) return null;
                        var detail = delegate.getEmployeeDetail(selfEmpId);
                        if (detail != null) selfCodeHolder[0] = detail.maNhanVien();
                        return detail;
                    }
                    if ("listSchedules".equals(name) && args != null && args.length == 3) {
                        return delegate.listSchedules((int) args[0], (int) args[1], (int) args[2]).stream()
                                .filter(s -> s.employeeId() == selfEmpId)
                                .toList();
                    }
                    if ("listAttendance".equals(name) && args != null && args.length == 3) {
                        String myCode = resolveSelfCode(delegate, selfEmpId, (int) args[0], selfCodeHolder);
                        if (myCode == null) return List.of();
                        return delegate.listAttendance((int) args[0], (int) args[1], (int) args[2]).stream()
                                .filter(a -> myCode.equalsIgnoreCase(a.maNhanVien()))
                                .toList();
                    }
                    if ("listPayroll".equals(name) && args != null && args.length == 1) {
                        String myCode = resolveSelfCode(delegate, selfEmpId, 1, selfCodeHolder);
                        if (myCode == null) return List.of();
                        return delegate.listPayroll((int) args[0]).stream()
                                .filter(p -> myCode.equalsIgnoreCase(p.maNhanVien()))
                                .toList();
                    }
                    if ("listPayrollPeriodSummaries".equals(name)) {
                        String myCode = resolveSelfCode(delegate, selfEmpId, 1, selfCodeHolder);
                        var summaries = delegate.listPayrollPeriodSummaries();
                        return summaries.stream().map(s -> {
                            var myLines = myCode == null ? List.<vn.clinicmanagement.application.hr.NhanSuLuongPort.PayrollRow>of()
                                    : delegate.listPayroll(s.id()).stream()
                                    .filter(p -> myCode.equalsIgnoreCase(p.maNhanVien())).toList();
                            java.math.BigDecimal myNet = myLines.stream()
                                    .map(vn.clinicmanagement.application.hr.NhanSuLuongPort.PayrollRow::netSalary)
                                    .filter(Objects::nonNull)
                                    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
                            return new vn.clinicmanagement.application.hr.NhanSuLuongPort.PayrollPeriodSummary(
                                    s.id(), s.name(), s.month(), s.year(), s.fromDate(), s.toDate(),
                                    s.closed(), myLines.size(), myNet);
                        }).toList();
                    }
                    return method.invoke(delegate, args);
                });
        return new NhanSuCompositionRoot.Services(
                base.createEmployee(), base.assignRoles(), base.updateStatus(),
                wrappedPort, null, null);
    }

    // Lấy mã nhân viên của tài khoản đang đăng nhập để lọc chấm công và tiền lương cá nhân
    private static String resolveSelfCode(vn.clinicmanagement.application.hr.NhanSuReadPort delegate,
                                          int selfEmpId, int facilityId, String[] holder) {
        if (holder[0] != null && !holder[0].isBlank()) return holder[0];
        var detail = delegate.getEmployeeDetail(selfEmpId);
        if (detail != null && detail.maNhanVien() != null && !detail.maNhanVien().isBlank()) {
            holder[0] = detail.maNhanVien();
            return holder[0];
        }
        var emps = delegate.listEmployees(facilityId);
        for (var e : emps) {
            if (e.id() == selfEmpId) {
                holder[0] = e.maNhanVien();
                return holder[0];
            }
        }
        return null;
    }

    // Xử lý guarded
    private void guarded(String actionCode, Runnable task) {
        var auth = KhamBenhPhienNguCanh.current();
        if (auth != null && !services.readPort().hasPermission(auth.roleCode(), "NHAN_SU", actionCode)) {
            if (!GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(this,
                        "Vai trò [" + auth.roleCode() + "] không được cấp quyền [" + actionCode + "] trên phân hệ Nhân Sự.",
                        "Không có quyền truy cập", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }
        task.run();
    }

    // Xuất đang hoạt động bảng file CSV
    private void exportActiveTableCsv() {
        if (activeSection == ViewSection.PAYROLL && !tienLuongPanel.ownsLoadedPayroll()) return;
        JTable target = switch (activeSection) {
            case SCHEDULES -> lichChamCongPanel.getTblSchedules();
            case ATTENDANCE -> lichChamCongPanel.getTblAttendance();
            case PAYROLL -> tienLuongPanel.getActiveTable();
            default -> hoSoPanel.getTable();
        };
        exportTableCsv(this, target, activeSection.name().toLowerCase(Locale.ROOT) + ".csv", lblStatus::setText);
    }
}
