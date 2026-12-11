package vn.clinicmanagement.desktop.modules.system;

import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;
import vn.clinicmanagement.desktop.core.session.KiemToanHoTro;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.ThamSoHeThong;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;

/**
 * Giao diện Cấu Hình Tham Số Hệ Thống.
 */
final class HeThongThamSoView {

    private final Component parent;
    private final IHeThongRepository systemRepository;
    private final JTable configTable;
    private final JTableHeader defaultHeader;
    private final AtomicInteger inFlightWorkers;
    private final BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> modelConsumer;

    private DefaultTableModel currentModel;

    HeThongThamSoView(
            Component parent,
            IHeThongRepository systemRepository,
            JTable configTable,
            JTableHeader defaultHeader,
            AtomicInteger inFlightWorkers,
            BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> modelConsumer) {
        this.parent = parent;
        this.systemRepository = systemRepository;
        this.configTable = configTable;
        this.defaultHeader = defaultHeader;
        this.inFlightWorkers = inFlightWorkers;
        this.modelConsumer = modelConsumer;
    }

    void loadView() {
        configTable.setTableHeader(defaultHeader);
        configTable.setShowGrid(true);
        configTable.setGridColor(new Color(230, 235, 240));

        String[] cols = {"Mã Tham Số", "Tên Tham Số", "Giá Trị Cấu Hình", "Mô Tả"};
        currentModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 2;
            }
        };
        configTable.setModel(currentModel);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(currentModel);
        configTable.setRowSorter(sorter);
        modelConsumer.accept(currentModel, sorter);

        DefaultTableCellRenderer boldRenderer = new DefaultTableCellRenderer();
        boldRenderer.setFont(UngDungPhongChu.BODY_BOLD);
        configTable.getColumnModel().getColumn(0).setCellRenderer(boldRenderer);
        configTable.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer());

        inFlightWorkers.incrementAndGet();
        new SwingWorker<List<ThamSoHeThong>, Void>() {
            @Override
            protected List<ThamSoHeThong> doInBackground() {
                try {
                    return systemRepository.getAllSystemParameters();
                } catch (Exception ex) {
                    return List.of();
                }
            }

            @Override
            protected void done() {
                try {
                    List<ThamSoHeThong> list = get();
                    if (list == null) list = List.of();
                    currentModel.setRowCount(0);
                    for (ThamSoHeThong p : list) {
                        currentModel.addRow(new Object[]{
                                p.getMaThamSo(),
                                p.getTenThamSo(),
                                p.getGiaTri(),
                                p.getMoTa() != null ? p.getMoTa() : ""
                        });
                    }
                } catch (Exception ignored) {
                } finally {
                    inFlightWorkers.decrementAndGet();
                }
            }
        }.execute();
    }

    void onEditClicked() {
        int row = configTable.getSelectedRow();
        if (row < 0) {
            if (parent.isShowing() && !GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(parent, "Vui lòng chọn một tham số để chỉnh sửa.", "Thông Báo", JOptionPane.INFORMATION_MESSAGE);
            }
            return;
        }
        String key = Objects.toString(configTable.getValueAt(row, 0), "");
        String currentVal = Objects.toString(configTable.getValueAt(row, 2), "");

        if (!GraphicsEnvironment.isHeadless()) {
            String newVal = JOptionPane.showInputDialog(parent, "Nhập giá trị mới cho tham số " + key + ":", currentVal);
            if (newVal != null) {
                saveParameter(key, newVal.trim());
            }
        }
    }

    void onSaveClicked() {
        if (currentModel == null) return;
        if (configTable.isEditing()) {
            configTable.getCellEditor().stopCellEditing();
        }
        int row = configTable.getSelectedRow();
        if (row >= 0 && row < currentModel.getRowCount()) {
            String key = Objects.toString(configTable.getValueAt(row, 0), "");
            String val = Objects.toString(configTable.getValueAt(row, 2), "");
            saveParameter(key, val);
        } else {
            for (int r = 0; r < currentModel.getRowCount(); r++) {
                String k = Objects.toString(currentModel.getValueAt(r, 0), "");
                String v = Objects.toString(currentModel.getValueAt(r, 2), "");
                saveParameter(k, v);
            }
        }
    }

    void saveParameter(String key, String newValue) {
        if (key == null || key.isBlank()) return;
        int updatedBy = 1;
        try {
            NguoiDungPhien session = NguoiDungPhien.getInstance();
            if (session != null && session.getUserId() > 0) {
                updatedBy = session.getUserId();
            }
        } catch (Exception ignored) {}

        try {
            systemRepository.updateSystemParameter(key, newValue, updatedBy);
            ThongTinCoSoIn.clearCache();
            KiemToanHoTro.logAction(
                    KiemToanHanhDongMa.SYSTEM_PARAM_UPDATED,
                    KiemToanTaiNguyenLoai.SYSTEM_PARAMETER,
                    null);
        } catch (Exception ex) {
            if (parent.isShowing() && !GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(parent,
                        "Không thể lưu tham số " + key + ": " + ex.getMessage(),
                        "Lỗi Lưu Cấu Hình", JOptionPane.ERROR_MESSAGE);
            }
            return;
        }

        if (currentModel != null) {
            for (int i = 0; i < currentModel.getRowCount(); i++) {
                if (key.equals(currentModel.getValueAt(i, 0))) {
                    currentModel.setValueAt(newValue, i, 2);
                    break;
                }
            }
        }

        if (parent.isShowing() && !GraphicsEnvironment.isHeadless()) {
            JOptionPane.showMessageDialog(parent,
                    "Cập nhật tham số " + key + " thành công!",
                    "Cấu Hình Hệ Thống", JOptionPane.INFORMATION_MESSAGE);
        }
    }
}
