package vn.clinicmanagement.desktop.modules.system.views;
import vn.clinicmanagement.desktop.modules.system.components.HeThongCayDieuHuongPanel;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;

/**
 * Giao diện Ma Trận Phân Quyền theo nhóm phân hệ (có thể đóng/mở từng nhóm).
 */
public final class HeThongPhanQuyenView {

    private final IHeThongRepository systemRepository;
    private final JTable configTable;
    private final JTableHeader defaultHeader;
    private final AtomicInteger inFlightWorkers;
    private final BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> modelConsumer;

    private final Set<String> collapsedPermissionModules = new HashSet<>();
    private final List<String> permissionRowGroupKeys = new ArrayList<>();
    private List<MaTranPhanQuyen> loadedPermissionMatrix = List.of();
    private DefaultTableModel currentModel;

    public HeThongPhanQuyenView(
            IHeThongRepository systemRepository,
            JTable configTable,
            JTableHeader defaultHeader,
            AtomicInteger inFlightWorkers,
            BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> modelConsumer) {
        this.systemRepository = systemRepository;
        this.configTable = configTable;
        this.defaultHeader = defaultHeader;
        this.inFlightWorkers = inFlightWorkers;
        this.modelConsumer = modelConsumer;
    }

    // Xử lý bảng bấm chuột
    public boolean handleTableClick(MouseEvent e) {
        int viewRow = configTable.rowAtPoint(e.getPoint());
        if (viewRow < 0) return false;
        int modelRow = configTable.convertRowIndexToModel(viewRow);
        if (modelRow >= 0 && modelRow < permissionRowGroupKeys.size()) {
            String groupKey = permissionRowGroupKeys.get(modelRow);
            if (groupKey != null && (e.getClickCount() == 2 || e.getX() < 28)) {
                if (!collapsedPermissionModules.add(groupKey)) {
                    collapsedPermissionModules.remove(groupKey);
                }
                rebuildTable();
                return true;
            }
        }
        return false;
    }

    // Tải khung hiển thị
    public void loadView() {
        configTable.setTableHeader(defaultHeader);
        configTable.setShowGrid(true);
        configTable.setGridColor(new Color(221, 227, 234));

        String[] cols = {"Phân Hệ", "Hành Động", "Phạm Vi Dữ Liệu", "Được Phép"};
        currentModel = new DefaultTableModel(cols, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        configTable.setModel(currentModel);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(currentModel);
        configTable.setRowSorter(sorter);
        modelConsumer.accept(currentModel, sorter);

        DefaultTableCellRenderer groupedRenderer = new DefaultTableCellRenderer() {
            private boolean isGroupRow;
            private boolean isExpanded;
            private int colIndex;

            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
                int modelRow = table.convertRowIndexToModel(row);
                String groupKey = (modelRow >= 0 && modelRow < permissionRowGroupKeys.size())
                        ? permissionRowGroupKeys.get(modelRow) : null;
                isGroupRow = groupKey != null;
                isExpanded = isGroupRow && !collapsedPermissionModules.contains(groupKey);
                colIndex = column;

                setFont(isGroupRow ? UngDungPhongChu.BODY_BOLD : UngDungPhongChu.BODY);
                setHorizontalAlignment(column >= 2 ? SwingConstants.CENTER : SwingConstants.LEFT);
                setBorder(new EmptyBorder(0, column == 0 ? (isGroupRow ? 22 : 44) : 8, 0, 6));

                if (isSelected) {
                    setBackground(HeThongCayDieuHuongPanel.TREE_BLUE);
                    setForeground(Color.WHITE);
                } else if (isGroupRow) {
                    setBackground(new Color(240, 245, 252));
                    setForeground(new Color(20, 40, 75));
                } else {
                    setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                    if (column == 3) {
                        String txt = Objects.toString(value, "");
                        setForeground("Được phép".equals(txt) ? new Color(21, 101, 61) : new Color(180, 35, 24));
                    } else {
                        setForeground(Color.BLACK);
                    }
                }
                return this;
            }

            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                if (colIndex != 0) return;
                Graphics2D g = (Graphics2D) graphics.create();
                int center = getHeight() / 2;
                if (isGroupRow) {
                    int x = 6, size = 10;
                    g.setColor(Color.WHITE);
                    g.fillRect(x, center - size / 2, size, size);
                    g.setColor(new Color(50, 90, 235));
                    g.drawRect(x, center - size / 2, size, size);
                    g.drawLine(x + 2, center, x + size - 2, center);
                    if (!isExpanded) {
                        g.drawLine(x + size / 2, center - size / 2 + 2, x + size / 2, center + size / 2 - 2);
                    }
                } else {
                    g.setColor(HeThongCayDieuHuongPanel.TREE_LINE);
                    g.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{1, 2}, 0));
                    int parentX = 11;
                    g.drawLine(parentX, 0, parentX, getHeight());
                    g.drawLine(parentX, center, 36, center);
                }
                g.dispose();
            }
        };

        for (int c = 0; c < 4; c++) {
            configTable.getColumnModel().getColumn(c).setCellRenderer(groupedRenderer);
        }

        inFlightWorkers.incrementAndGet();
        new SwingWorker<List<MaTranPhanQuyen>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<MaTranPhanQuyen> doInBackground() {
                try {
                    int roleId = 1;
                    try {
                        NguoiDungPhien session = NguoiDungPhien.getInstance();
                        if (session != null && session.getRoleId() > 0) roleId = session.getRoleId();
                    } catch (Exception ignored) {}
                    return systemRepository.getMatrixByRoleId(roleId);
                } catch (Exception ex) {
                    return List.of();
                }
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    List<MaTranPhanQuyen> list = get();
                    if (list == null) list = List.of();
                    loadedPermissionMatrix = List.copyOf(list);
                    rebuildTable();
                } catch (Exception ignored) {
                } finally {
                    inFlightWorkers.decrementAndGet();
                }
            }
        }.execute();
    }

    // Dựng lại bảng
    public void rebuildTable() {
        if (currentModel == null) return;
        currentModel.setRowCount(0);
        permissionRowGroupKeys.clear();
        Map<String, List<MaTranPhanQuyen>> grouped = new LinkedHashMap<>();
        for (MaTranPhanQuyen m : loadedPermissionMatrix) {
            String module = m.getPhanHe() != null && !m.getPhanHe().isBlank() ? m.getPhanHe() : "Khác";
            grouped.computeIfAbsent(module, ignored -> new ArrayList<>()).add(m);
        }
        grouped.forEach((module, items) -> {
            long allowedCount = items.stream().filter(MaTranPhanQuyen::isDuocPhep).count();
            currentModel.addRow(new Object[]{
                    module + " (" + items.size() + " quyền)",
                    "—",
                    "—",
                    allowedCount + "/" + items.size() + " bật"
            });
            permissionRowGroupKeys.add(module);
            if (!collapsedPermissionModules.contains(module)) {
                for (MaTranPhanQuyen m : items) {
                    currentModel.addRow(new Object[]{
                            module,
                            m.getHanhDong() != null ? m.getHanhDong().name() : "XEM",
                            m.getPhamViDuLieu() != null ? m.getPhamViDuLieu().name() : "KHOA_PHONG",
                            m.isDuocPhep() ? "Được phép" : "Bị cấm"
                    });
                    permissionRowGroupKeys.add(null);
                }
            }
        });
    }
}
