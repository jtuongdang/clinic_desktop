package vn.clinicmanagement.desktop.modules.hr.dialogs;

import java.awt.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;
import vn.clinicmanagement.application.hr.handler.QuyenVaiTroNhanSuHandler;
import vn.clinicmanagement.application.hr.handler.PhanCongNhanVienHandler;
import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.RoleOption;
import vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.PermissionRow;
import vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.MatrixChange;
import vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.PendingPermission;
import vn.clinicmanagement.domain.common.enums.*;
import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop;
import vn.clinicmanagement.desktop.core.audit.NhatKyKiemToanDesktop;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;

/** Quản trị ma trận vai trò và phân công nhân viên. */
public class MaTranPhanQuyenVaiTroBieuMau extends JPanel {
    public static final String TIEU_DE = "Quản lý phân quyền và phân công";
    private final INhanSuRepository data;
    private final int actor;
    private final JComboBox<RoleOption> roles = new JComboBox<>();
    private final JTextField search = new JTextField(22);
    private final JComboBox<String> filter = new JComboBox<>(new String[]{"Tất cả", "Được cấp", "Chưa cấp", "Cần chốt"});
    private final JLabel status = new JLabel("Đang tải vai trò…");
    private final JButton save = new JButton("Lưu ma trận");
    private final JButton reset = new JButton("Hủy thay đổi");
    private final PhanCongNhanVienBieuMau assignmentPanel;
    private final MatrixModel model = new MatrixModel();
    private final JTable table = new JTable(model) {
        @Override public String getToolTipText(java.awt.event.MouseEvent event) {
            int row = rowAtPoint(event.getPoint());
            if (row >= 0) {
                PendingPermission pending = model.rows.get(convertRowIndexToModel(row)).pending;
                if (pending != null) return pending.note();
            }
            return super.getToolTipText(event);
        }

        @Override public TableCellEditor getCellEditor(int row, int column) {
            if (convertColumnIndexToModel(column) == 3) {
                Row item = model.rows.get(convertRowIndexToModel(row));
                JComboBox<PhamViDuLieu> choices = new JComboBox<>(item.scopes.toArray(PhamViDuLieu[]::new));
                choices.setRenderer(scopeRenderer());
                return new DefaultCellEditor(choices);
            }
            return super.getCellEditor(row, column);
        }
    };
    private final TableRowSorter<MatrixModel> sorter = new TableRowSorter<>(model);
    private RoleOption loaded;
    private boolean changing;
    private boolean busy;
    private int affected;

    public MaTranPhanQuyenVaiTroBieuMau(INhanSuRepository data, int actor) {
        this(data, actor, 0);
    }

    private MaTranPhanQuyenVaiTroBieuMau(INhanSuRepository data, int actor, int employeeId) {
        super(new BorderLayout(0, 8));
        this.data = data;
        this.actor = actor;
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Ma trận vai trò", matrixPanel());
        assignmentPanel = new PhanCongNhanVienBieuMau(data, employeeId);
        // Nếu có employeeId, mở thẳng tab phân công nhân viên
        tabs.addTab("Phân công nhân viên", assignmentPanel);
        tabs.addTab("Tra cứu quyền", new TraCuuQuyenBieuMau(data));
        tabs.addTab("Lịch sử", new LichSuPhanQuyenBieuMau(data));
        if (employeeId > 0) tabs.setSelectedComponent(assignmentPanel);
        add(tabs, BorderLayout.CENTER);
        loadRoles();
    }

    private JPanel matrixPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 4, 4, 4));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Vai trò"));
        roles.setPreferredSize(new Dimension(220, 28));
        roles.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean selected, boolean focus) {
                Object label = value instanceof RoleOption r ? PhanQuyenNhanSuGiaoDien.role(r.ma(), r.ten()) : value;
                return super.getListCellRendererComponent(list, label, index, selected, focus);
            }
        });
        roles.addActionListener(e -> selectRole());
        top.add(roles);
        top.add(new JLabel("Tìm chức năng"));
        top.add(search);
        top.add(filter);
        panel.add(top, BorderLayout.NORTH);
        table.setRowHeight(27);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(false);
        table.setRowSorter(sorter);
        table.getColumnModel().getColumn(2).setMaxWidth(110);
        table.getColumnModel().getColumn(4).setMaxWidth(135);
        table.getColumnModel().getColumn(5).setMaxWidth(100);
        table.setToolTipText("Với dòng cần chốt, đánh dấu Chốt rồi chọn có cấp quyền hay không.");
        table.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override protected void setValue(Object value) {
                setText(value instanceof PhamViDuLieu s ? s.getDescription() : String.valueOf(value));
            }
        });
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel bottom = new JPanel(new BorderLayout(8, 4));
        bottom.add(status, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        buttons.add(reset);
        buttons.add(save);
        bottom.add(buttons, BorderLayout.EAST);
        save.setEnabled(false);
        reset.setEnabled(false);
        save.addActionListener(e -> save());
        reset.addActionListener(e -> { if (loaded != null) load(loaded); });
        model.addTableModelListener(e -> updateButtons());
        search.getDocument().addDocumentListener(new DocumentListener() {
            private void change() { filterRows(); }
            public void insertUpdate(DocumentEvent e) { change(); }
            public void removeUpdate(DocumentEvent e) { change(); }
            public void changedUpdate(DocumentEvent e) { change(); }
        });
        filter.addActionListener(e -> filterRows());
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private void filterRows() {
        String q = search.getText().trim().toLowerCase(Locale.ROOT);
        int state = filter.getSelectedIndex();
        sorter.setRowFilter(new RowFilter<MatrixModel, Integer>() {
            @Override public boolean include(Entry<? extends MatrixModel, ? extends Integer> entry) {
                Row r = model.rows.get(entry.getIdentifier());
                boolean matchesState = switch (state) {
                    case 1 -> r.granted;
                    case 2 -> !r.granted && r.pending == null;
                    case 3 -> r.pending != null;
                    default -> true;
                };
                return matchesState
                        && (r.moduleLabel + " " + r.action.getDescription() + " " + r.module + " " + r.action.ma())
                        .toLowerCase(Locale.ROOT).contains(q);
            }
        });
    }

    private void loadRoles() {
        busy = true;
        PhanQuyenNhanSuGiaoDien.background(this, () -> PhanQuyenDesktop.gan(new PhanCongNhanVienHandler(data)).roles(),
                list -> {
                    changing = true;
                    try { for (RoleOption r : list) roles.addItem(r); }
                    finally { changing = false; }
                }, () -> {
                    busy = false;
                    if (roles.getSelectedItem() instanceof RoleOption r) load(r);
                    else status.setText("Không có vai trò để hiển thị.");
                });
    }

    private void selectRole() {
        if (changing || busy || !(roles.getSelectedItem() instanceof RoleOption next) || next.equals(loaded)) return;
        if (table.isEditing()) table.getCellEditor().stopCellEditing();
        if (model.dirty() && JOptionPane.showConfirmDialog(this, "Bỏ các thay đổi chưa lưu của vai trò hiện tại?",
                "Chuyển vai trò", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            changing = true;
            try { roles.setSelectedItem(loaded); } finally { changing = false; }
            return;
        }
        load(next);
    }

    private record Loaded(List<PermissionRow> rows, Set<String> catalog, List<PendingPermission> pending, int affected) {}
    private void load(RoleOption role) {
        busy = true;
        roles.setEnabled(false);
        table.setEnabled(false);
        updateButtons();
        status.setText("Đang tải ma trận…");
        List<RoleOption> allRoles = new ArrayList<>();
        for (int i = 0; i < roles.getItemCount(); i++) allRoles.add(roles.getItemAt(i));
        PhanQuyenNhanSuGiaoDien.background(this, () -> {
            var handler = PhanQuyenDesktop.gan(new QuyenVaiTroNhanSuHandler(data));
            List<PermissionRow> selected = handler.getDanhSachQuyenVaiTro(role.id());
            Set<String> catalog = new HashSet<>();
            for (RoleOption option : allRoles) {
                List<PermissionRow> rows = option.id() == role.id() ? selected : handler.getDanhSachQuyenVaiTro(option.id());
                for (PermissionRow row : rows) catalog.add(MaPhanHeQuyen.chuanHoa(row.phanHe())
                        + "::" + HanhDongQuyen.tuMa(row.hanhDong()).ma());
            }
            var pending = handler.getChoChot(role.id());
            pending.forEach(item -> catalog.add(item.key()));
            return new Loaded(selected, catalog, pending, handler.countNhanVienTheoVaiTro(role.id()));
        }, result -> {
            model.replace(result.rows(), result.catalog(), result.pending());
            loaded = role;
            affected = result.affected();
            status.setText("Vai trò dùng chung · " + affected + " nhân viên được gán trên hệ thống");
        }, () -> {
            busy = false;
            roles.setEnabled(true);
            table.setEnabled(true);
            if (loaded != role && loaded != null) {
                changing = true;
                try { roles.setSelectedItem(loaded); } finally { changing = false; }
            }
            updateButtons();
        });
    }

    private void updateButtons() {
        boolean dirty = !busy && loaded != null && model.dirty();
        save.setEnabled(dirty);
        reset.setEnabled(dirty);
    }

    private void save() {
        if (busy || loaded == null) return;
        if (table.isEditing() && !table.getCellEditor().stopCellEditing()) return;
        RoleOption role = loaded;
        List<MatrixChange> changes = model.changes(role.id());
        List<String> resolved = model.pendingDecisions();
        if (changes.isEmpty()) return;
        String summary = changes.size() + " quyền thay đổi"
                + (resolved.isEmpty() ? "" : ", gồm " + resolved.size() + " quyết định chốt")
                + ". Vai trò dùng chung, có thể ảnh hưởng "
                + affected + " nhân viên trên toàn hệ thống.\nBạn có muốn lưu?";
        if (JOptionPane.showConfirmDialog(this, summary, "Xác nhận thay đổi", JOptionPane.YES_NO_OPTION)
                != JOptionPane.YES_OPTION) return;
        String reason = PhanQuyenNhanSuGiaoDien.reason(this);
        if (reason == null) return;
        busy = true;
        roles.setEnabled(false);
        table.setEnabled(false);
        updateButtons();
        boolean[] saved = {false};
        PhanQuyenNhanSuGiaoDien.background(this, () -> {
            PhanQuyenDesktop.gan(new QuyenVaiTroNhanSuHandler(data))
                    .saveMaTranCoLichSu(role.id(), changes, resolved, reason, actor);
            NhatKyKiemToanDesktop.logAction(KiemToanHanhDongMa.PERMISSION_MATRIX_UPDATED,
                    KiemToanTaiNguyenLoai.PERMISSION_MATRIX, role.id());
            return true;
        }, ok -> { saved[0] = true; load(role); }, () -> {
            if (!saved[0]) {
                busy = false;
                roles.setEnabled(true);
                table.setEnabled(true);
            }
            updateButtons();
        });
    }

    private static ListCellRenderer<? super PhamViDuLieu> scopeRenderer() {
        return new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list,
                        value instanceof PhamViDuLieu s ? s.getDescription() : value, index, selected, focus);
            }
        };
    }

    private static final class Row {
        final String module, moduleLabel;
        final HanhDongQuyen action;
        final List<PhamViDuLieu> scopes;
        final PermissionRow original;
        final PendingPermission pending;
        final PhamViDuLieu initialScope;
        boolean granted;
        boolean resolved;
        PhamViDuLieu scope;
        Row(String module, HanhDongQuyen action, PermissionRow original, List<PhamViDuLieu> scopes,
                PendingPermission pending) {
            this.module = module;
            this.moduleLabel = PhanQuyenNhanSuGiaoDien.module(module);
            this.action = action;
            this.original = original;
            this.pending = pending;
            this.scopes = scopes;
            PhamViDuLieu existing = null;
            if (original != null) {
                try { existing = PhamViDuLieu.valueOf(original.phamViDuLieu()); }
                catch (RuntimeException ignored) {}
            }
            initialScope = scopes.contains(existing) ? existing : scopes.get(0);
            scope = initialScope;
            granted = original != null && original.duocPhep();
        }
        boolean dirty() { return resolved || granted != (original != null && original.duocPhep()) || scope != initialScope; }
    }

    static final class MatrixModel extends AbstractTableModel {
        final List<Row> rows = new ArrayList<>();
        final String[] headers = {"Phân hệ", "Hành động", "Được phép", "Phạm vi dữ liệu", "Trạng thái", "Chốt"};
        void replace(List<PermissionRow> saved, Set<String> catalog) {
            replace(saved, catalog, List.of());
        }
        void replace(List<PermissionRow> saved, Set<String> catalog, List<PendingPermission> pending) {
            Map<String, PermissionRow> existing = new HashMap<>();
            Map<String, PendingPermission> pendingByKey = new HashMap<>();
            pending.forEach(item -> pendingByKey.put(item.key(), item));
            for (PermissionRow p : saved) {
                try {
                    String module = MaPhanHeQuyen.chuanHoa(p.phanHe());
                    String action = HanhDongQuyen.tuMa(p.hanhDong()).ma();
                    if (existing.put(module + "::" + action, p) != null)
                        throw new IllegalStateException("Ma trận có quyền trùng. Cần kiểm tra dữ liệu.");
                } catch (IllegalArgumentException ex) {
                    throw new IllegalStateException("Ma trận có mã quyền chưa được hỗ trợ.", ex);
                }
            }
            rows.clear();
            for (MaPhanHeQuyen m : MaPhanHeQuyen.values()) {
                for (HanhDongQuyen a : HanhDongQuyen.values()) {
                    if (!a.apDungCho(m.ma()) || !catalog.contains(m.ma() + "::" + a.ma())) continue;
                    List<PhamViDuLieu> scopes = new ArrayList<>();
                    for (PhamViDuLieu s : List.of(PhamViDuLieu.KHOA_PHONG, PhamViDuLieu.CO_SO,
                            PhamViDuLieu.PHAN_CONG, PhamViDuLieu.CA_NHAN, PhamViDuLieu.KHO_DUOC_GIAO)) {
                        if (a.hoTroPhamVi(m.ma(), s)) scopes.add(s);
                    }
                    String key = m.ma() + "::" + a.ma();
                    if (!scopes.isEmpty()) rows.add(new Row(m.ma(), a, existing.get(key), scopes, pendingByKey.get(key)));
                }
            }
            fireTableDataChanged();
        }
        boolean dirty() { return rows.stream().anyMatch(Row::dirty); }
        List<MatrixChange> changes(int roleId) {
            return rows.stream().filter(Row::dirty).map(r -> new MatrixChange(r.original, new PermissionRow(r.original == null ? 0 : r.original.id(),
                    roleId, r.original == null ? r.module : r.original.phanHe(),
                    r.original == null ? r.action.ma() : r.original.hanhDong(), r.scope.name(), r.granted))).toList();
        }
        public int getRowCount() { return rows.size(); }
        List<String> pendingDecisions() {
            return rows.stream().filter(r -> r.resolved).map(r -> r.pending.key()).toList();
        }
        public int getColumnCount() { return headers.length; }
        public String getColumnName(int c) { return headers[c]; }
        public Class<?> getColumnClass(int c) {
            return c == 2 || c == 5 ? Boolean.class : c == 3 ? PhamViDuLieu.class : String.class;
        }
        public Object getValueAt(int r, int c) {
            Row x = rows.get(r);
            return switch (c) {
                case 0 -> x.moduleLabel;
                case 1 -> x.action.getDescription();
                case 2 -> x.granted;
                case 3 -> x.scope;
                case 4 -> x.pending != null && !x.resolved ? "Cần chốt" : x.granted ? "Được cấp" : "Chưa cấp";
                default -> x.pending == null ? null : x.resolved;
            };
        }
        public boolean isCellEditable(int r, int c) {
            Row row = rows.get(r);
            if (c == 5) return row.pending != null;
            if (row.pending != null && !row.resolved) return false;
            return c == 2 || (c == 3 && row.scopes.size() > 1);
        }
        public void setValueAt(Object value, int r, int c) {
            if (!isCellEditable(r, c)) return;
            Row x = rows.get(r);
            if (c == 2 && value instanceof Boolean b) x.granted = b;
            if (c == 3 && value instanceof PhamViDuLieu s && x.scopes.contains(s)) x.scope = s;
            if (c == 5 && value instanceof Boolean b) {
                x.resolved = b;
                if (!b) {
                    x.granted = x.original != null && x.original.duocPhep();
                    x.scope = x.initialScope;
                }
            }
            fireTableRowsUpdated(r, r);
        }
    }

    public static void openNhanSuMaTranPhanQuyenHopThoai(Component parent, INhanSuRepository data, int actor) {
        openNhanSuMaTranPhanQuyenHopThoai(parent, data, actor, 0);
    }

    public static void openNhanSuMaTranPhanQuyenHopThoai(Component parent, INhanSuRepository data, int actor, int employeeId) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, TIEU_DE, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        var panel = new MaTranPhanQuyenVaiTroBieuMau(data, actor, employeeId);
        dialog.setContentPane(panel);
        dialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent event) {
                if (panel.busy || panel.assignmentPanel.isBusy()) {
                    JOptionPane.showMessageDialog(dialog, "Vui lòng chờ thao tác hoàn tất.");
                    return;
                }
                if (panel.table.isEditing()) panel.table.getCellEditor().stopCellEditing();
                if ((panel.model.dirty() || panel.assignmentPanel.hasChanges())
                        && JOptionPane.showConfirmDialog(dialog, "Bỏ thay đổi chưa lưu?", "Đóng cửa sổ",
                        JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
                dialog.dispose();
            }
        });
        dialog.setSize(1080, 700);
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }
}
