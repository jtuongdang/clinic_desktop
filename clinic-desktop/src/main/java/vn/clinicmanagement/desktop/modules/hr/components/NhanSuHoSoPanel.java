package vn.clinicmanagement.desktop.modules.hr.components;

import vn.clinicmanagement.application.hr.NhanSuHoSoPort.EmployeeDetail;
import vn.clinicmanagement.application.hr.NhanSuHoSoPort.EmployeeRow;
import vn.clinicmanagement.application.hr.NhanSuHoSoPort.RoleOption;
import vn.clinicmanagement.application.hr.assign.AssignNhanVienVaiTroCommand;
import vn.clinicmanagement.application.hr.update.UpdateNhanVienTrangThaiCommand;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.hr.dialogs.CapNhatNhanVienHopThoai;
import vn.clinicmanagement.desktop.modules.hr.dialogs.MaTranPhanQuyenHopThoai;
import vn.clinicmanagement.desktop.modules.hr.NhanSuCompositionRoot;
import vn.clinicmanagement.desktop.modules.hr.components.NhanSuBangHoTro.ViewSection;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import static vn.clinicmanagement.desktop.modules.hr.components.NhanSuBangHoTro.*;

/**
 * Panel quản lý danh sách hồ sơ nhân viên, phân quyền và thao tác tài khoản.
 */
public final class NhanSuHoSoPanel extends JPanel {
    private final NhanSuCompositionRoot.Services services;
    private final DefaultTableModel empModel = readOnlyModel(new String[]{
            "STT", "Mã NV", "Họ và tên", "Tài khoản", "Chức vụ", "SĐT", "Email", "Vai trò", "Khoa phòng", "Trạng thái"});
    private final JTable tblEmployees = createStyledTable(empModel);

    private List<EmployeeRow> allEmployees = List.of();
    private List<EmployeeRow> displayedEmployees = List.of();
    private final NhanSuHoSoXemNhanhPanel previewPanel;
    private int previewGeneration;

    private final Consumer<String> onStatus;
    private final BiConsumer<Integer, Long> onEmployeeCounts;
    private final Runnable onScheduleNeeded;
    private final BiConsumer<Integer, Boolean> onRecordAttendanceForEmp;
    private final Runnable onEmployeesReloaded;

    public NhanSuHoSoPanel(
            NhanSuCompositionRoot.Services services,
            Consumer<String> onStatus,
            BiConsumer<Integer, Long> onEmployeeCounts,
            Runnable onScheduleNeeded,
            BiConsumer<Integer, Boolean> onRecordAttendanceForEmp,
            Runnable onEmployeesReloaded) {
        super(new BorderLayout());
        this.services = Objects.requireNonNull(services, "services");
        this.onStatus = onStatus;
        this.onEmployeeCounts = onEmployeeCounts;
        this.onScheduleNeeded = onScheduleNeeded;
        this.onRecordAttendanceForEmp = onRecordAttendanceForEmp;
        this.onEmployeesReloaded = onEmployeesReloaded;

        JPopupMenu empMenu = new JPopupMenu();
        addMenuItem(empMenu, "Cập Nhật Hồ Sơ Chi Tiết", this::editSelectedEmployee);
        addMenuItem(empMenu, "Phân Vai Trò", this::openAssignRolesDialog);
        addMenuItem(empMenu, "Đặt Lại Mật Khẩu", this::openResetPasswordDialog);
        addMenuItem(empMenu, "Xếp Lịch Làm Việc", () -> {
            if (onScheduleNeeded != null) onScheduleNeeded.run();
        });
        empMenu.addSeparator();
        addMenuItem(empMenu, "Check-in Hôm Nay", () -> triggerAttendanceForSelected(false));
        addMenuItem(empMenu, "Check-out Hôm Nay", () -> triggerAttendanceForSelected(true));
        empMenu.addSeparator();
        addMenuItem(empMenu, "Khóa / Mở Khóa Tài Khoản", this::toggleSelectedEmployeeStatus);
        tblEmployees.setComponentPopupMenu(empMenu);

        tblEmployees.addMouseListener(new java.awt.event.MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    int viewRow = tblEmployees.rowAtPoint(e.getPoint());
                    if (viewRow < 0) viewRow = tblEmployees.getSelectedRow();
                    if (viewRow >= 0) {
                        int modelRow = tblEmployees.convertRowIndexToModel(viewRow);
                        if (modelRow >= 0 && modelRow < displayedEmployees.size()) {
                            openEditEmployeeDialog(displayedEmployees.get(modelRow).id());
                        }
                    }
                }
            }
        });

        previewPanel = new NhanSuHoSoXemNhanhPanel(
                this::editSelectedEmployee,
                this::openResetPasswordDialog,
                this::toggleSelectedEmployeeStatus);

        tblEmployees.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadPreviewForSelected();
        });

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, scrollOf(tblEmployees), previewPanel);
        split.setBorder(null);
        split.setDividerSize(4);
        split.setResizeWeight(0.73);
        split.setContinuousLayout(true);
        add(split, BorderLayout.CENTER);
    }

    // Tải xem trước cho đang chọn
    private void loadPreviewForSelected() {
        int viewRow = tblEmployees.getSelectedRow();
        if (viewRow < 0) {
            previewPanel.showEmpty();
            return;
        }
        int modelRow = tblEmployees.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= displayedEmployees.size()) {
            previewPanel.showEmpty();
            return;
        }
        EmployeeRow row = displayedEmployees.get(modelRow);
        int token = ++previewGeneration;
        previewPanel.showLoading(row);
        new SwingWorker<EmployeeDetail, Void>() {
            @Override protected EmployeeDetail doInBackground() {
                return services.readPort().getEmployeeDetail(row.id());
            }

            @Override protected void done() {
                if (token != previewGeneration) return;
                try {
                    previewPanel.showDetail(row, get());
                } catch (Exception ex) {
                    previewPanel.showDetail(row, null);
                }
            }
        }.execute();
    }

    // Lấy bảng
    public JTable getTable() { return tblEmployees; }
    // Lấy tất cả employees
    public List<EmployeeRow> getAllEmployees() { return allEmployees; }

    // Lấy đang chọn nhân viên mã định danh
    public Integer getSelectedEmployeeId() {
        int viewRow = tblEmployees.getSelectedRow();
        if (viewRow < 0) return null;
        int modelRow = tblEmployees.convertRowIndexToModel(viewRow);
        if (modelRow >= 0 && modelRow < displayedEmployees.size()) {
            return displayedEmployees.get(modelRow).id();
        }
        return null;
    }

    // Tải employees
    public void loadEmployees(ViewSection activeSection, String kw, String selectedDept) {
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) return;
        new SwingWorker<List<EmployeeRow>, Void>() {
            @Override protected List<EmployeeRow> doInBackground() { return services.readPort().listEmployees(auth.facilityId()); }
            @Override protected void done() {
                try {
                    allEmployees = get();
                    if (onEmployeeCounts != null) {
                        onEmployeeCounts.accept(allEmployees.size(), allEmployees.stream().filter(EmployeeRow::active).count());
                    }
                    filterEmployees(activeSection, kw, selectedDept);
                    if (onStatus != null) onStatus.accept("Đã tải " + allEmployees.size() + " nhân viên.");
                } catch (Exception ex) {
                    if (onStatus != null) onStatus.accept("Không thể tải danh sách nhân viên: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Lọc employees
    public void filterEmployees(ViewSection activeSection, String kw, String selectedDept) {
        Integer previousSelectedId = getSelectedEmployeeId();
        empModel.setRowCount(0);
        List<EmployeeRow> filtered = new ArrayList<>();
        int stt = 1;
        for (EmployeeRow e : allEmployees) {
            if (activeSection == ViewSection.ACTIVE_EMPLOYEES && !e.active()) continue;
            if (activeSection == ViewSection.LOCKED_EMPLOYEES && e.active()) continue;
            if (selectedDept != null && !"Tất cả khoa".equals(selectedDept) && !e.departments().contains(selectedDept)) continue;
            String hay = (e.maNhanVien() + " " + e.fullName() + " " + e.username() + " " + e.roles() + " " + e.departments()).toLowerCase(Locale.ROOT);
            if (!kw.isBlank() && !hay.contains(kw)) continue;
            filtered.add(e);
            empModel.addRow(new Object[]{
                    stt++, e.maNhanVien(), e.fullName(), e.username(), e.positionName(),
                    e.phone(), e.email(), e.roles(), e.departments(),
                    e.active() ? "Đang hoạt động" : "Đã khóa"
            });
        }
        displayedEmployees = List.copyOf(filtered);
        if (!displayedEmployees.isEmpty()) {
            int targetModelRow = 0;
            if (previousSelectedId != null) {
                for (int i = 0; i < displayedEmployees.size(); i++) {
                    if (displayedEmployees.get(i).id() == previousSelectedId) {
                        targetModelRow = i;
                        break;
                    }
                }
            }
            int targetViewRow = tblEmployees.convertRowIndexToView(targetModelRow);
            if (targetViewRow < 0) targetViewRow = 0;
            tblEmployees.setRowSelectionInterval(targetViewRow, targetViewRow);
            loadPreviewForSelected();
        } else {
            previewPanel.showEmpty();
        }
    }

    // Mở tạo nhân viên hộp thoại
    public void openCreateEmployeeDialog(Runnable afterSave) {
        if (GraphicsEnvironment.isHeadless()) return;
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) return;
        CapNhatNhanVienHopThoai.showCreateDialog(
                this,
                services.readPort(),
                auth.facilityId(),
                auth.employeeId(),
                () -> {
                    if (afterSave != null) afterSave.run();
                    if (onStatus != null) onStatus.accept("Đã thêm nhân viên mới.");
                });
    }

    // Sửa đang chọn nhân viên
    public void editSelectedEmployee() {
        if (GraphicsEnvironment.isHeadless()) return;
        Integer id = getSelectedEmployeeId();
        if (id == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một nhân viên trong bảng.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        openEditEmployeeDialog(id);
    }

    // Mở sửa nhân viên hộp thoại
    public void openEditEmployeeDialog(int employeeId) {
        if (GraphicsEnvironment.isHeadless()) return;
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) return;
        CapNhatNhanVienHopThoai.showDialog(
                this,
                services.readPort(),
                employeeId,
                auth.facilityId(),
                auth.employeeId(),
                onEmployeesReloaded);
    }

    // Tạo nhân viên sửa khung
    public CapNhatNhanVienHopThoai createEmployeeEditPanel(int employeeId) {
        var auth = KhamBenhPhienNguCanh.current();
        int facilityId = auth != null ? auth.facilityId() : 1;
        int actorId = auth != null ? auth.employeeId() : 1;
        return new CapNhatNhanVienHopThoai(
                services.readPort(),
                employeeId,
                facilityId,
                actorId,
                onEmployeesReloaded);
    }

    // Mở assign roles hộp thoại
    public void openAssignRolesDialog() {
        if (GraphicsEnvironment.isHeadless()) return;
        int viewRow = tblEmployees.getSelectedRow();
        var auth = KhamBenhPhienNguCanh.current();
        if (viewRow < 0 || auth == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một nhân viên trong bảng.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int row = tblEmployees.convertRowIndexToModel(viewRow);
        if (row < 0 || row >= displayedEmployees.size()) return;
        EmployeeRow emp = displayedEmployees.get(row);
        List<RoleOption> roles = services.readPort().listRoles();
        List<JCheckBox> checks = new ArrayList<>();
        JPanel p = new JPanel(new GridLayout(0, 1, 4, 4));
        p.add(new JLabel("Chọn vai trò cho: " + emp.fullName()));
        for (RoleOption r : roles) {
            JCheckBox cb = new JCheckBox(r.toString(), emp.roles().contains(r.name()));
            cb.putClientProperty("roleId", r.id());
            checks.add(cb);
            p.add(cb);
        }
        if (JOptionPane.showConfirmDialog(this, p, "Phân Vai Trò Nhân Viên", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        List<Integer> roleIds = new ArrayList<>();
        for (JCheckBox cb : checks) if (cb.isSelected()) roleIds.add((Integer) cb.getClientProperty("roleId"));
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() {
                var res = services.assignRoles().handle(new AssignNhanVienVaiTroCommand(auth.employeeId(), emp.id(), roleIds));
                return res.isSuccess() ? null : res.getError().map(err -> err.message()).orElse("Không thể phân vai trò.");
            }
            @Override protected void done() {
                try {
                    String err = get();
                    if (err != null) JOptionPane.showMessageDialog(NhanSuHoSoPanel.this, err, "Lỗi", JOptionPane.ERROR_MESSAGE);
                    else if (onEmployeesReloaded != null) onEmployeesReloaded.run();
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Mở đặt lại password hộp thoại
    public void openResetPasswordDialog() {
        if (GraphicsEnvironment.isHeadless()) return;
        var auth = KhamBenhPhienNguCanh.current();
        int viewRow = tblEmployees.getSelectedRow();
        if (auth == null || viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một nhân viên trong bảng.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int modelRow = tblEmployees.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= displayedEmployees.size()) return;
        EmployeeRow emp = displayedEmployees.get(modelRow);
        JPasswordField pf = new JPasswordField(16);
        JPanel p = new JPanel(new GridLayout(0, 1, 4, 4));
        p.add(new JLabel("Nhập mật khẩu mới cho " + emp.fullName() + " (tối thiểu 6 ký tự):"));
        p.add(pf);
        if (JOptionPane.showConfirmDialog(this, p, "Đặt Lại Mật Khẩu", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        char[] pw = pf.getPassword();
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() {
                try { services.readPort().resetEmployeePassword(emp.id(), pw, auth.employeeId()); return null; }
                catch (Exception ex) { return ex.getMessage(); }
            }
            @Override protected void done() {
                Arrays.fill(pw, '\0');
                try {
                    String err = get();
                    if (err != null) JOptionPane.showMessageDialog(NhanSuHoSoPanel.this, err, "Lỗi", JOptionPane.ERROR_MESSAGE);
                    else if (onStatus != null) onStatus.accept("Đã đặt lại mật khẩu cho " + emp.fullName());
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Mở phân quyền matrix hộp thoại
    public void openPermissionMatrixDialog() {
        if (GraphicsEnvironment.isHeadless()) return;
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) return;
        MaTranPhanQuyenHopThoai.showDialog(this, services.readPort(), auth.employeeId());
    }

    // Bật tắt đang chọn nhân viên trạng thái
    public void toggleSelectedEmployeeStatus() {
        if (GraphicsEnvironment.isHeadless()) return;
        int viewRow = tblEmployees.getSelectedRow();
        var auth = KhamBenhPhienNguCanh.current();
        if (viewRow < 0 || auth == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một nhân viên trong bảng.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int row = tblEmployees.convertRowIndexToModel(viewRow);
        if (row < 0 || row >= displayedEmployees.size()) return;
        EmployeeRow emp = displayedEmployees.get(row);
        boolean nextActive = !emp.active();
        if (JOptionPane.showConfirmDialog(this, (nextActive ? "Mở khóa" : "Khóa") + " tài khoản " + emp.fullName() + "?",
                "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() {
                var res = services.updateStatus().handle(new UpdateNhanVienTrangThaiCommand(auth.employeeId(), emp.id(), nextActive));
                return res.isSuccess() ? null : res.getError().map(err -> err.message()).orElse("Không thể cập nhật trạng thái.");
            }
            @Override protected void done() {
                try {
                    String err = get();
                    if (err != null) JOptionPane.showMessageDialog(NhanSuHoSoPanel.this, err, "Lỗi", JOptionPane.ERROR_MESSAGE);
                    else if (onEmployeesReloaded != null) onEmployeesReloaded.run();
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Kích hoạt chấm công cho đang chọn
    private void triggerAttendanceForSelected(boolean checkOut) {
        Integer empId = getSelectedEmployeeId();
        if (empId != null && onRecordAttendanceForEmp != null) {
            onRecordAttendanceForEmp.accept(empId, checkOut);
        }
    }
}
