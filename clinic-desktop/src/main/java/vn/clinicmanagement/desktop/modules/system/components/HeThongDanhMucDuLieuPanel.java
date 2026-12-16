package vn.clinicmanagement.desktop.modules.system.components;

import vn.clinicmanagement.infrastructure.persistence.system.HeThongBangQuanTriRepository;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongBangQuanTriRepository.DepartmentRecord;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongBangQuanTriRepository.OptionItem;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongBangQuanTriRepository.RoomRecord;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongBangQuanTriRepository.WarehouseRecord;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Khung dữ liệu nội tuyến (hiển thị ngay bên dưới bảng chính, đồng bộ phong cách Báo Cáo)
 * cho các danh mục có bảng CSDL tương ứng.
 */
public final class HeThongDanhMucDuLieuPanel extends JPanel {

    private static final Color GRID = new Color(221, 227, 234);
    private static final Color HEADER_BG = new Color(234, 239, 245);
    private static final Color BLUE = new Color(0, 142, 255);

    private final String itemName;
    private final DefaultTableModel model;
    private final JTable table;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTextField txtSearch;
    private final JLabel lblStatus;

    public HeThongDanhMucDuLieuPanel(String itemName, Runnable onClose) {
        super(new BorderLayout());
        this.itemName = itemName;
        setBackground(Color.WHITE);

        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setBackground(new Color(235, 241, 247));
        top.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(189, 202, 215)),
                new EmptyBorder(4, 10, 4, 8)));

        JLabel lblTitle = new JLabel(itemName);
        lblTitle.setFont(UngDungPhongChu.BODY_BOLD);
        lblTitle.setForeground(new Color(35, 43, 53));

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        rightActions.setOpaque(false);
        txtSearch = new JTextField(20);
        txtSearch.setFont(UngDungPhongChu.SMALL);
        txtSearch.putClientProperty("JTextField.placeholderText", "Lọc nhanh...");

        JButton btnRefresh = new JButton("Làm mới");
        btnRefresh.setFont(UngDungPhongChu.SMALL);
        btnRefresh.setFocusPainted(false);
        btnRefresh.addActionListener(e -> loadDataAsync());

        JButton btnClose = new JButton("✕ Đóng");
        btnClose.setFont(UngDungPhongChu.SMALL);
        btnClose.setFocusPainted(false);
        btnClose.addActionListener(e -> onClose.run());

        if (isEditableEntity()) {
            JButton btnAdd = new JButton("+ Thêm");
            btnAdd.setFont(UngDungPhongChu.SMALL_BOLD);
            btnAdd.setFocusPainted(false);
            btnAdd.addActionListener(e -> onAddClicked());

            JButton btnEdit = new JButton("Sửa");
            btnEdit.setFont(UngDungPhongChu.SMALL);
            btnEdit.setFocusPainted(false);
            btnEdit.addActionListener(e -> onEditClicked());

            JButton btnToggle = new JButton("Khóa / Mở");
            btnToggle.setFont(UngDungPhongChu.SMALL);
            btnToggle.setFocusPainted(false);
            btnToggle.addActionListener(e -> onToggleActiveClicked());

            rightActions.add(btnAdd);
            rightActions.add(btnEdit);
            rightActions.add(btnToggle);
        }
        rightActions.add(new JLabel("Tìm:"));
        rightActions.add(txtSearch);
        rightActions.add(btnRefresh);
        rightActions.add(btnClose);
        top.add(lblTitle, BorderLayout.WEST);
        top.add(rightActions, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        model = new DefaultTableModel(columnsFor(itemName), 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setFont(UngDungPhongChu.BODY);
        table.setRowHeight(24);
        table.setShowGrid(true);
        table.setGridColor(GRID);
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(BLUE);
        table.setSelectionForeground(Color.WHITE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        if (isEditableEntity()) {
            table.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                        onEditClicked();
                    }
                }
            });
        }
        table.getTableHeader().setPreferredSize(new Dimension(0, 26));
        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, false, false, r, c);
                setFont(UngDungPhongChu.BODY_BOLD);
                setBackground(HEADER_BG);
                setForeground(new Color(35, 43, 53));
                setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 1, GRID), new EmptyBorder(0, 8, 0, 4)));
                return this;
            }
        });
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Color.WHITE);
        add(scroll, BorderLayout.CENTER);

        lblStatus = new JLabel("Đang tải dữ liệu...");
        lblStatus.setFont(UngDungPhongChu.SMALL);
        lblStatus.setBorder(new EmptyBorder(3, 10, 3, 10));
        add(lblStatus, BorderLayout.SOUTH);

        loadDataAsync();
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void applyFilter() {
        String text = txtSearch.getText();
        if (text == null || text.trim().isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(text.trim())));
        }
    }

    // Tải dữ liệu bất đồng bộ
    private void loadDataAsync() {
        lblStatus.setText("Đang tải dữ liệu...");
        new SwingWorker<List<Object[]>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<Object[]> doInBackground() throws Exception {
                return HeThongBangQuanTriRepository.loadCatalog(itemName);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    List<Object[]> rows = get();
                    model.setRowCount(0);
                    for (Object[] r : rows) model.addRow(r);
                    lblStatus.setText("Tổng số dòng: " + rows.size());
                } catch (Exception ex) {
                    lblStatus.setText("Không thể tải dữ liệu: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private boolean isDepartmentMode() {
        return "Danh Sách Khoa".equals(itemName);
    }

    private boolean isRoomMode() {
        return "Danh Sách Phòng".equals(itemName);
    }

    private boolean isWarehouseMode() {
        return "Danh Sách Phòng Lưu Thuốc".equals(itemName);
    }

    private boolean isEditableEntity() {
        return isDepartmentMode() || isRoomMode() || isWarehouseMode();
    }

    private Integer currentActorId() {
        int uid = NguoiDungPhien.getInstance().getUserId();
        return uid > 0 ? uid : null;
    }

    private int selectedEntityId() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return -1;
        int modelRow = table.convertRowIndexToModel(viewRow);
        try {
            return Integer.parseInt(Objects.toString(model.getValueAt(modelRow, 0), "").trim());
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    private boolean selectedEntityActive() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return true;
        int modelRow = table.convertRowIndexToModel(viewRow);
        String st = Objects.toString(model.getValueAt(modelRow, model.getColumnCount() - 1), "").trim();
        return "Hoạt động".equalsIgnoreCase(st) || "HOAT_DONG".equalsIgnoreCase(st);
    }

    private String selectedEntityName() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return "";
        int modelRow = table.convertRowIndexToModel(viewRow);
        return Objects.toString(model.getValueAt(modelRow, 1), "");
    }

    private void onAddClicked() {
        if (isDepartmentMode()) {
            openDepartmentForm(null);
        } else if (isRoomMode()) {
            openRoomForm(null);
        } else if (isWarehouseMode()) {
            openWarehouseForm(null);
        }
    }

    private void onEditClicked() {
        int id = selectedEntityId();
        if (id <= 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một dòng để sửa.", itemName, JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (isDepartmentMode()) {
            openDepartmentForm(id);
        } else if (isRoomMode()) {
            openRoomForm(id);
        } else if (isWarehouseMode()) {
            openWarehouseForm(id);
        }
    }

    private void onToggleActiveClicked() {
        int id = selectedEntityId();
        if (id <= 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một dòng để khóa / mở khóa.", itemName, JOptionPane.WARNING_MESSAGE);
            return;
        }
        boolean currentlyActive = selectedEntityActive();
        boolean nextActive = !currentlyActive;
        String label = isDepartmentMode() ? "Khoa" : (isRoomMode() ? "Phòng" : "Kho");
        String actionText = nextActive ? "mở hoạt động lại" : "ngừng hoạt động";
        int ans = JOptionPane.showConfirmDialog(this,
                "Bạn có chắc muốn " + actionText + " " + label + " \"" + selectedEntityName() + "\"?",
                itemName, JOptionPane.YES_NO_OPTION);
        if (ans != JOptionPane.YES_OPTION) return;

        Integer actorId = currentActorId();
        lblStatus.setText("Đang cập nhật trạng thái...");
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() {
                try {
                    if (isDepartmentMode()) HeThongBangQuanTriRepository.setDepartmentActive(id, nextActive, actorId);
                    else if (isRoomMode()) HeThongBangQuanTriRepository.setRoomActive(id, nextActive, actorId);
                    else HeThongBangQuanTriRepository.setWarehouseActive(id, nextActive, actorId);
                    return null;
                } catch (Exception ex) {
                    return ex.getMessage();
                }
            }

            @Override protected void done() {
                try {
                    String err = get();
                    if (err != null) {
                        lblStatus.setText("Lỗi cập nhật trạng thái.");
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuPanel.this,
                                "Không thể cập nhật trạng thái: " + err, itemName, JOptionPane.ERROR_MESSAGE);
                    } else {
                        loadDataAsync();
                    }
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    private void openDepartmentForm(Integer editId) {
        lblStatus.setText("Đang tải thông tin khoa...");
        new SwingWorker<Object[], Void>() {
            private String error;
            @Override protected Object[] doInBackground() {
                try {
                    List<OptionItem> facilities = HeThongBangQuanTriRepository.listFacilities();
                    DepartmentRecord rec = editId != null ? HeThongBangQuanTriRepository.findDepartment(editId) : null;
                    return new Object[]{facilities, rec};
                } catch (Exception ex) {
                    error = ex.getMessage();
                    return null;
                }
            }

            @Override protected void done() {
                try {
                    Object[] loaded = get();
                    if (error != null || loaded == null) {
                        lblStatus.setText("Không tải được danh sách cơ sở.");
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuPanel.this,
                                "Không tải được dữ liệu: " + Objects.toString(error, ""), itemName, JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    @SuppressWarnings("unchecked")
                    List<OptionItem> facilities = (List<OptionItem>) loaded[0];
                    DepartmentRecord rec = (DepartmentRecord) loaded[1];
                    if (facilities.isEmpty()) {
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuPanel.this,
                                "Chưa có Cơ Sở nào trong CSDL.", itemName, JOptionPane.WARNING_MESSAGE);
                        return;
                    }

                    JComboBox<OptionItem> cboFacility = new JComboBox<>(facilities.toArray(new OptionItem[0]));
                    int targetFacId = rec != null ? rec.facilityId() : NguoiDungPhien.getInstance().getFacilityId();
                    for (int i = 0; i < facilities.size(); i++) {
                        if (facilities.get(i).id() == targetFacId) {
                            cboFacility.setSelectedIndex(i);
                            break;
                        }
                    }
                    JTextField txtName = new JTextField(rec != null ? rec.name() : "", 26);
                    JTextField txtDesc = new JTextField(rec != null ? rec.description() : "", 26);
                    JCheckBox chkActive = new JCheckBox("Đang hoạt động", rec == null || rec.active());

                    JPanel form = new JPanel(new GridBagLayout());
                    GridBagConstraints gc = new GridBagConstraints();
                    gc.insets = new Insets(4, 4, 4, 4);
                    gc.anchor = GridBagConstraints.WEST;
                    gc.fill = GridBagConstraints.HORIZONTAL;
                    gc.gridx = 0; gc.gridy = 0; gc.weightx = 0; form.add(new JLabel("Cơ sở (*):"), gc);
                    gc.gridx = 1; gc.weightx = 1; form.add(cboFacility, gc);
                    gc.gridx = 0; gc.gridy = 1; gc.weightx = 0; form.add(new JLabel("Tên khoa (*):"), gc);
                    gc.gridx = 1; gc.weightx = 1; form.add(txtName, gc);
                    gc.gridx = 0; gc.gridy = 2; gc.weightx = 0; form.add(new JLabel("Mô tả:"), gc);
                    gc.gridx = 1; gc.weightx = 1; form.add(txtDesc, gc);
                    gc.gridx = 1; gc.gridy = 3; gc.weightx = 1; form.add(chkActive, gc);

                    String title = editId == null ? "Thêm Khoa Mới" : "Sửa Thông Tin Khoa #" + editId;
                    int ans = JOptionPane.showConfirmDialog(HeThongDanhMucDuLieuPanel.this, form, title,
                            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                    if (ans != JOptionPane.OK_OPTION) {
                        lblStatus.setText("Tổng số dòng: " + model.getRowCount());
                        return;
                    }
                    OptionItem selectedFac = (OptionItem) cboFacility.getSelectedItem();
                    int facId = selectedFac != null ? selectedFac.id() : 0;
                    String name = txtName.getText().trim();
                    String desc = txtDesc.getText().trim();
                    boolean active = chkActive.isSelected();
                    if (name.isEmpty()) {
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuPanel.this,
                                "Vui lòng nhập Tên Khoa.", title, JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    Integer actorId = currentActorId();
                    lblStatus.setText("Đang lưu Khoa vào CSDL...");
                    new SwingWorker<String, Void>() {
                        @Override protected String doInBackground() {
                            try {
                                HeThongBangQuanTriRepository.saveDepartment(editId, facId, name, desc, active, actorId);
                                return null;
                            } catch (Exception ex) {
                                return ex.getMessage();
                            }
                        }

                        @Override protected void done() {
                            try {
                                String err = get();
                                if (err != null) {
                                    lblStatus.setText("Lỗi lưu Khoa.");
                                    JOptionPane.showMessageDialog(HeThongDanhMucDuLieuPanel.this,
                                            "Không thể lưu Khoa: " + err, title, JOptionPane.ERROR_MESSAGE);
                                } else {
                                    loadDataAsync();
                                }
                            } catch (Exception ignored) {}
                        }
                    }.execute();
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    private void openRoomForm(Integer editId) {
        lblStatus.setText("Đang tải thông tin phòng...");
        new SwingWorker<Object[], Void>() {
            private String error;
            @Override protected Object[] doInBackground() {
                try {
                    List<OptionItem> departments = HeThongBangQuanTriRepository.listDepartments();
                    RoomRecord rec = editId != null ? HeThongBangQuanTriRepository.findRoom(editId) : null;
                    return new Object[]{departments, rec};
                } catch (Exception ex) {
                    error = ex.getMessage();
                    return null;
                }
            }

            @Override protected void done() {
                try {
                    Object[] loaded = get();
                    if (error != null || loaded == null) {
                        lblStatus.setText("Không tải được danh sách khoa.");
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuPanel.this,
                                "Không tải được dữ liệu: " + Objects.toString(error, ""), itemName, JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    @SuppressWarnings("unchecked")
                    List<OptionItem> departments = (List<OptionItem>) loaded[0];
                    RoomRecord rec = (RoomRecord) loaded[1];
                    if (departments.isEmpty()) {
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuPanel.this,
                                "Chưa có Khoa nào trong CSDL. Vui lòng tạo Khoa trước.", itemName, JOptionPane.WARNING_MESSAGE);
                        return;
                    }

                    JComboBox<OptionItem> cboDept = new JComboBox<>(departments.toArray(new OptionItem[0]));
                    int targetDeptId = rec != null ? rec.departmentId() : NguoiDungPhien.getInstance().getDepartmentId();
                    for (int i = 0; i < departments.size(); i++) {
                        if (departments.get(i).id() == targetDeptId) {
                            cboDept.setSelectedIndex(i);
                            break;
                        }
                    }
                    JTextField txtName = new JTextField(rec != null ? rec.name() : "", 26);
                    JTextField txtLoc = new JTextField(rec != null ? rec.location() : "", 26);
                    JCheckBox chkActive = new JCheckBox("Đang hoạt động", rec == null || rec.active());

                    JPanel form = new JPanel(new GridBagLayout());
                    GridBagConstraints gc = new GridBagConstraints();
                    gc.insets = new Insets(4, 4, 4, 4);
                    gc.anchor = GridBagConstraints.WEST;
                    gc.fill = GridBagConstraints.HORIZONTAL;
                    gc.gridx = 0; gc.gridy = 0; gc.weightx = 0; form.add(new JLabel("Khoa (*):"), gc);
                    gc.gridx = 1; gc.weightx = 1; form.add(cboDept, gc);
                    gc.gridx = 0; gc.gridy = 1; gc.weightx = 0; form.add(new JLabel("Tên phòng (*):"), gc);
                    gc.gridx = 1; gc.weightx = 1; form.add(txtName, gc);
                    gc.gridx = 0; gc.gridy = 2; gc.weightx = 0; form.add(new JLabel("Vị trí / Tầng:"), gc);
                    gc.gridx = 1; gc.weightx = 1; form.add(txtLoc, gc);
                    gc.gridx = 1; gc.gridy = 3; gc.weightx = 1; form.add(chkActive, gc);

                    String title = editId == null ? "Thêm Phòng Khám Mới" : "Sửa Thông Tin Phòng #" + editId;
                    int ans = JOptionPane.showConfirmDialog(HeThongDanhMucDuLieuPanel.this, form, title,
                            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                    if (ans != JOptionPane.OK_OPTION) {
                        lblStatus.setText("Tổng số dòng: " + model.getRowCount());
                        return;
                    }
                    OptionItem selectedDept = (OptionItem) cboDept.getSelectedItem();
                    int deptId = selectedDept != null ? selectedDept.id() : 0;
                    String name = txtName.getText().trim();
                    String loc = txtLoc.getText().trim();
                    boolean active = chkActive.isSelected();
                    if (name.isEmpty()) {
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuPanel.this,
                                "Vui lòng nhập Tên Phòng.", title, JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    Integer actorId = currentActorId();
                    lblStatus.setText("Đang lưu Phòng vào CSDL...");
                    new SwingWorker<String, Void>() {
                        @Override protected String doInBackground() {
                            try {
                                HeThongBangQuanTriRepository.saveRoom(editId, deptId, name, loc, active, actorId);
                                return null;
                            } catch (Exception ex) {
                                return ex.getMessage();
                            }
                        }

                        @Override protected void done() {
                            try {
                                String err = get();
                                if (err != null) {
                                    lblStatus.setText("Lỗi lưu Phòng.");
                                    JOptionPane.showMessageDialog(HeThongDanhMucDuLieuPanel.this,
                                            "Không thể lưu Phòng: " + err, title, JOptionPane.ERROR_MESSAGE);
                                } else {
                                    loadDataAsync();
                                }
                            } catch (Exception ignored) {}
                        }
                    }.execute();
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    private void openWarehouseForm(Integer editId) {
        lblStatus.setText("Đang tải thông tin kho...");
        new SwingWorker<Object[], Void>() {
            private String error;
            @Override protected Object[] doInBackground() {
                try {
                    List<OptionItem> facilities = HeThongBangQuanTriRepository.listFacilities();
                    List<OptionItem> employees = HeThongBangQuanTriRepository.listEmployees();
                    WarehouseRecord rec = editId != null ? HeThongBangQuanTriRepository.findWarehouse(editId) : null;
                    return new Object[]{facilities, employees, rec};
                } catch (Exception ex) {
                    error = ex.getMessage();
                    return null;
                }
            }

            @Override protected void done() {
                try {
                    Object[] loaded = get();
                    if (error != null || loaded == null) {
                        lblStatus.setText("Không tải được dữ liệu kho.");
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuPanel.this,
                                "Không tải được dữ liệu: " + Objects.toString(error, ""), itemName, JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    @SuppressWarnings("unchecked")
                    List<OptionItem> facilities = (List<OptionItem>) loaded[0];
                    @SuppressWarnings("unchecked")
                    List<OptionItem> employees = (List<OptionItem>) loaded[1];
                    WarehouseRecord rec = (WarehouseRecord) loaded[2];
                    if (facilities.isEmpty()) {
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuPanel.this,
                                "Chưa có Cơ Sở nào trong CSDL.", itemName, JOptionPane.WARNING_MESSAGE);
                        return;
                    }

                    JComboBox<OptionItem> cboFacility = new JComboBox<>(facilities.toArray(new OptionItem[0]));
                    int targetFacId = rec != null ? rec.facilityId() : NguoiDungPhien.getInstance().getFacilityId();
                    for (int i = 0; i < facilities.size(); i++) {
                        if (facilities.get(i).id() == targetFacId) {
                            cboFacility.setSelectedIndex(i);
                            break;
                        }
                    }

                    String[] defaultTypes = {"KHO_TONG", "TONG_HOP", "KHO_LE", "VAT_TU", "TU_TRUC", "TU_TRUC_CLS", "TU_TRUC_CAP_CUU"};
                    JComboBox<String> cboType = new JComboBox<>(defaultTypes);
                    cboType.setEditable(true);
                    cboType.setSelectedItem(rec != null && !rec.type().isBlank() ? rec.type() : "KHO_TONG");

                    JComboBox<OptionItem> cboManager = new JComboBox<>(employees.toArray(new OptionItem[0]));
                    if (rec != null && rec.managerId() != null) {
                        for (int i = 0; i < employees.size(); i++) {
                            if (employees.get(i).id() == rec.managerId()) {
                                cboManager.setSelectedIndex(i);
                                break;
                            }
                        }
                    }

                    JTextField txtName = new JTextField(rec != null ? rec.name() : "", 26);
                    JCheckBox chkActive = new JCheckBox("Đang hoạt động", rec == null || rec.active());

                    JPanel form = new JPanel(new GridBagLayout());
                    GridBagConstraints gc = new GridBagConstraints();
                    gc.insets = new Insets(4, 4, 4, 4);
                    gc.anchor = GridBagConstraints.WEST;
                    gc.fill = GridBagConstraints.HORIZONTAL;
                    gc.gridx = 0; gc.gridy = 0; gc.weightx = 0; form.add(new JLabel("Cơ sở (*):"), gc);
                    gc.gridx = 1; gc.weightx = 1; form.add(cboFacility, gc);
                    gc.gridx = 0; gc.gridy = 1; gc.weightx = 0; form.add(new JLabel("Tên kho (*):"), gc);
                    gc.gridx = 1; gc.weightx = 1; form.add(txtName, gc);
                    gc.gridx = 0; gc.gridy = 2; gc.weightx = 0; form.add(new JLabel("Loại kho (*):"), gc);
                    gc.gridx = 1; gc.weightx = 1; form.add(cboType, gc);
                    gc.gridx = 0; gc.gridy = 3; gc.weightx = 0; form.add(new JLabel("Người phụ trách:"), gc);
                    gc.gridx = 1; gc.weightx = 1; form.add(cboManager, gc);
                    gc.gridx = 1; gc.gridy = 4; gc.weightx = 1; form.add(chkActive, gc);

                    String title = editId == null ? "Thêm Kho / Tủ Trực Mới" : "Sửa Thông Tin Kho #" + editId;
                    int ans = JOptionPane.showConfirmDialog(HeThongDanhMucDuLieuPanel.this, form, title,
                            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                    if (ans != JOptionPane.OK_OPTION) {
                        lblStatus.setText("Tổng số dòng: " + model.getRowCount());
                        return;
                    }
                    OptionItem selectedFac = (OptionItem) cboFacility.getSelectedItem();
                    int facId = selectedFac != null ? selectedFac.id() : 0;
                    String name = txtName.getText().trim();
                    String type = Objects.toString(cboType.getEditor().getItem(), "KHO_LE").trim();
                    OptionItem selectedMgr = (OptionItem) cboManager.getSelectedItem();
                    Integer mgrId = selectedMgr != null && selectedMgr.id() > 0 ? selectedMgr.id() : null;
                    boolean active = chkActive.isSelected();
                    if (name.isEmpty()) {
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuPanel.this,
                                "Vui lòng nhập Tên Kho.", title, JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    Integer actorId = currentActorId();
                    lblStatus.setText("Đang lưu Kho vào CSDL...");
                    new SwingWorker<String, Void>() {
                        @Override protected String doInBackground() {
                            try {
                                HeThongBangQuanTriRepository.saveWarehouse(editId, facId, name, type, mgrId, active, actorId);
                                return null;
                            } catch (Exception ex) {
                                return ex.getMessage();
                            }
                        }

                        @Override protected void done() {
                            try {
                                String err = get();
                                if (err != null) {
                                    lblStatus.setText("Lỗi lưu Kho.");
                                    JOptionPane.showMessageDialog(HeThongDanhMucDuLieuPanel.this,
                                            "Không thể lưu Kho: " + err, title, JOptionPane.ERROR_MESSAGE);
                                } else {
                                    loadDataAsync();
                                }
                            } catch (Exception ignored) {}
                        }
                    }.execute();
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Xử lý các cột cho
    private static String[] columnsFor(String name) {
        return switch (name) {
            case "Danh Sách Cơ Sở Y Tế Phân Tán" ->
                    new String[]{"ID", "Tên Cơ Sở", "Loại Cơ Sở", "Địa Chỉ", "Điện Thoại", "Trạng Thái"};
            case "Danh Sách Khoa" ->
                    new String[]{"ID", "Tên Khoa", "Cơ Sở", "Trạng Thái"};
            case "Danh Sách Phòng" ->
                    new String[]{"ID", "Tên Phòng", "Khoa", "Vị Trí", "Trạng Thái"};
            case "Danh Sách Phòng Lưu Thuốc" ->
                    new String[]{"ID", "Tên Kho / Tủ Trực", "Loại Kho", "Cơ Sở", "Trạng Thái"};
            case "Danh Sách Thuốc Bán Lẻ" ->
                    new String[]{"ID", "Mã Thuốc", "Tên Thuốc", "Đơn Vị", "Giá Bán Mặc Định", "Trạng Thái"};
            default ->
                    new String[]{"ID", "Mã Hàng Hóa", "Tên Hàng Hóa", "Loại", "Đơn Vị", "Giá Bán Mặc Định", "Trạng Thái"};
        };
    }


}
