package vn.clinicmanagement.desktop.modules.system.views;

import vn.clinicmanagement.application.hr.NhanSuReadPort;
import vn.clinicmanagement.application.payroll.CauHinhThamSoLuongDuLieu;
import vn.clinicmanagement.application.payroll.CauHinhThamSoLuongHandler;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.hr.dialogs.CauHinhThamSoLuongHopThoai;
import vn.clinicmanagement.desktop.modules.hr.NhanSuCompositionRoot;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;

/**
 * Giao diện Cấu Hình Tham Số Lương trong phân hệ Quản Lý Hệ Thống
 * (đồng bộ bảng lưới, tìm kiếm và thanh công cụ với Tham Số Cấu Hình).
 */
public final class HeThongThamSoLuongView {
    private static final NumberFormat MONEY_FMT = NumberFormat.getNumberInstance(Locale.US);

    private final Component parent;
    private final JTable configTable;
    private final JTableHeader defaultHeader;
    private final AtomicInteger inFlightWorkers;
    private final BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> modelConsumer;

    private DefaultTableModel currentModel;
    private List<CauHinhThamSoLuongDuLieu> policies = List.of();
    private CauHinhThamSoLuongHandler handler;
    private NhanSuReadPort readPort;

    public HeThongThamSoLuongView(
            Component parent,
            JTable configTable,
            JTableHeader defaultHeader,
            AtomicInteger inFlightWorkers,
            BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> modelConsumer) {
        this.parent = parent;
        this.configTable = configTable;
        this.defaultHeader = defaultHeader;
        this.inFlightWorkers = inFlightWorkers;
        this.modelConsumer = modelConsumer;
    }

    // Đảm bảo các dịch vụ
    private void ensureServices() {
        if (handler != null && readPort != null) return;
        try {
            var services = NhanSuCompositionRoot.createProduction();
            handler = services.payrollPolicy();
            readPort = services.readPort();
        } catch (Throwable ignored) {}
    }

    // Tải khung hiển thị
    public void loadView() {
        configTable.setTableHeader(defaultHeader);
        configTable.setShowGrid(true);
        configTable.setGridColor(new Color(230, 235, 240));

        String[] cols = {
                "Vai Trò", "Khoa", "Đơn Giá Khám (đ)", "Công Chuẩn", "Giờ Chuẩn",
                "Hệ Số OT", "Phụ Cấp Trực (đ)", "Chuyên Cần (đ)", "BHXH (%)", "Trạng Thái"
        };
        currentModel = new DefaultTableModel(cols, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int row, int column) {
                return column >= 2 && column <= 8;
            }
        };
        configTable.setModel(currentModel);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(currentModel);
        configTable.setRowSorter(sorter);
        modelConsumer.accept(currentModel, sorter);

        DefaultTableCellRenderer boldRenderer = new DefaultTableCellRenderer();
        boldRenderer.setFont(UngDungPhongChu.BODY_BOLD);
        configTable.getColumnModel().getColumn(0).setCellRenderer(boldRenderer);
        for (int c = 1; c < cols.length; c++) {
            configTable.getColumnModel().getColumn(c).setCellRenderer(new DefaultTableCellRenderer());
        }

        ensureServices();
        if (handler == null) {
            policies = List.of();
            return;
        }

        inFlightWorkers.incrementAndGet();
        new SwingWorker<List<CauHinhThamSoLuongDuLieu>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<CauHinhThamSoLuongDuLieu> doInBackground() {
                try {
                    return handler.listAll();
                } catch (Exception ex) {
                    return List.of();
                }
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    List<CauHinhThamSoLuongDuLieu> list = get();
                    policies = list == null ? List.of() : list;
                    currentModel.setRowCount(0);
                    for (CauHinhThamSoLuongDuLieu p : policies) {
                        BigDecimal pct = p.socialInsuranceRate().multiply(BigDecimal.valueOf(100)).stripTrailingZeros();
                        currentModel.addRow(new Object[]{
                                p.roleName(),
                                p.departmentName(),
                                MONEY_FMT.format(p.examVisitRate()),
                                p.standardWorkDays().stripTrailingZeros().toPlainString(),
                                p.standardWorkHours().stripTrailingZeros().toPlainString(),
                                p.overtimeMultiplier().stripTrailingZeros().toPlainString(),
                                MONEY_FMT.format(p.onCallShiftAllowance()),
                                MONEY_FMT.format(p.perfectAttendanceBonus()),
                                pct.toPlainString(),
                                p.active() ? "Đang áp dụng" : "Tạm dừng"
                        });
                    }
                } catch (Exception ignored) {
                } finally {
                    inFlightWorkers.decrementAndGet();
                }
            }
        }.execute();
    }

    // Xử lý sự kiện sửa được bấm
    public void onEditClicked() {
        ensureServices();
        if (handler == null || readPort == null || GraphicsEnvironment.isHeadless()) return;
        Window owner = SwingUtilities.getWindowAncestor(parent);
        new CauHinhThamSoLuongHopThoai(owner, handler, readPort).setVisible(true);
        loadView();
    }

    // Xử lý sự kiện lưu được bấm
    public void onSaveClicked() {
        if (currentModel == null) return;
        ensureServices();
        if (handler == null) return;
        if (configTable.isEditing()) {
            configTable.getCellEditor().stopCellEditing();
        }
        int viewRow = configTable.getSelectedRow();
        if (viewRow < 0) {
            if (parent.isShowing() && !GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(parent, "Vui lòng chọn một dòng cấu hình lương để lưu.",
                        "Thông Báo", JOptionPane.INFORMATION_MESSAGE);
            }
            return;
        }
        int modelRow = configTable.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= policies.size()) return;
        var origin = policies.get(modelRow);
        try {
            var updated = new CauHinhThamSoLuongDuLieu(
                    origin.id(),
                    origin.roleId(), origin.roleName(),
                    origin.departmentId(), origin.departmentName(),
                    parseNumber(currentModel.getValueAt(modelRow, 2)),
                    parseNumber(currentModel.getValueAt(modelRow, 3)),
                    parseNumber(currentModel.getValueAt(modelRow, 4)),
                    parseNumber(currentModel.getValueAt(modelRow, 5)),
                    parseNumber(currentModel.getValueAt(modelRow, 6)),
                    parseNumber(currentModel.getValueAt(modelRow, 7)),
                    parseNumber(currentModel.getValueAt(modelRow, 8))
                            .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP),
                    origin.active()
            );
            var actor = KhamBenhPhienNguCanh.current();
            var result = handler.save(updated, actor);
            if (result.isFailure()) {
                if (!GraphicsEnvironment.isHeadless()) {
                    JOptionPane.showMessageDialog(parent, result.getError().orElseThrow().message(),
                            "Không thể lưu cấu hình lương", JOptionPane.WARNING_MESSAGE);
                }
                return;
            }
            if (!GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(parent, "Đã lưu cấu hình tham số lương thành công!",
                        "Thành Công", JOptionPane.INFORMATION_MESSAGE);
            }
            loadView();
        } catch (IllegalArgumentException ex) {
            if (!GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(parent, ex.getMessage(),
                        "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    // Phân tích số
    private static BigDecimal parseNumber(Object raw) {
        String s = Objects.toString(raw, "").trim().replace(",", "").replace("%", "");
        if (s.isEmpty()) throw new IllegalArgumentException("Giá trị số không được để trống.");
        try {
            return new BigDecimal(s);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Giá trị số không hợp lệ: " + raw);
        }
    }
}
