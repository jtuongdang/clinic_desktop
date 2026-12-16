package vn.clinicmanagement.desktop.modules.system.views;

import vn.clinicmanagement.infrastructure.persistence.system.HeThongGiamSatChiTietRepository;

import vn.clinicmanagement.infrastructure.persistence.system.HeThongBangQuanTriRepository;

import vn.clinicmanagement.application.audit.KiemToanNhatKyDuLieu;
import vn.clinicmanagement.application.audit.get.GetKiemToanNhatKyQuery;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.KiemToanHoTro;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.IntSupplier;

/**
 * Giao diện 3 màn hình giám sát: Phiên Đăng Nhập, Phiên Thao Tác và Phiên Làm Việc.
 */
public final class HeThongGiamSatPhienView {

    private static final int MONITOR_PAGE_SIZE = 50;

    private final Component parent;
    private final JTable configTable;
    private final JTableHeader defaultHeader;
    private final JTextField txtSearch;
    private final AtomicInteger inFlightWorkers;
    private final IntSupplier activeCategorySupplier;
    private final BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> modelConsumer;
    private final BiConsumer<String, JComponent> inlineDetailOpener;
    private final Runnable inlineDetailCloser;

    private final JPanel monitorBar;
    private JLabel lblMonitorSummary;
    private JComboBox<String> cboMonitorRange;
    private JComboBox<String> cboMonitorFilter;
    private JButton btnPrevPage;
    private JButton btnNextPage;
    private JLabel lblPageInfo;

    private final List<KiemToanNhatKyDuLieu> displayedAuditLogs = new ArrayList<>();
    private DefaultTableModel currentModel;
    private int monitorPage = 0;
    private int monitorGeneration = 0;
    private boolean syncingMonitorControls = false;
    private Timer monitorSearchTimer;
    private String currentAuditActionFilter = null;
    private String currentAuditModeLabel = "";

    public HeThongGiamSatPhienView(
            Component parent,
            JTable configTable,
            JTableHeader defaultHeader,
            JTextField txtSearch,
            AtomicInteger inFlightWorkers,
            IntSupplier activeCategorySupplier,
            BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> modelConsumer,
            BiConsumer<String, JComponent> inlineDetailOpener,
            Runnable inlineDetailCloser) {
        this.parent = parent;
        this.configTable = configTable;
        this.defaultHeader = defaultHeader;
        this.txtSearch = txtSearch;
        this.inFlightWorkers = inFlightWorkers;
        this.activeCategorySupplier = activeCategorySupplier;
        this.modelConsumer = modelConsumer;
        this.inlineDetailOpener = inlineDetailOpener;
        this.inlineDetailCloser = inlineDetailCloser;
        this.monitorBar = buildMonitorBar();
    }

    // Lấy monitor thanh
    public JPanel getMonitorBar() {
        return monitorBar;
    }

    // Đặt lại trang
    public void resetPage() {
        monitorPage = 0;
    }

    // Xử lý lịch làm việc debounced tìm kiếm
    public void scheduleDebouncedSearch() {
        if (monitorSearchTimer == null) {
            monitorSearchTimer = new Timer(300, e -> {
                monitorPage = 0;
                executeAuditQuery();
            });
            monitorSearchTimer.setRepeats(false);
        }
        monitorSearchTimer.restart();
    }

    // Tải kiểm toán monitor khung hiển thị
    public void loadAuditMonitorView(String actionFilter, String modeLabel) {
        this.currentAuditActionFilter = actionFilter;
        this.currentAuditModeLabel = modeLabel;
        if (cboMonitorFilter != null) {
            syncingMonitorControls = true;
            cboMonitorFilter.setVisible(actionFilter == null);
            cboMonitorFilter.setSelectedIndex(0);
            syncingMonitorControls = false;
        }
        configTable.setTableHeader(defaultHeader);
        configTable.setShowGrid(true);
        configTable.setGridColor(new Color(230, 235, 240));

        String[] cols = {"ID", "Thời Gian", "Tài Khoản / Nhân Viên", "Vai Trò", "Mã Hành Động", "Loại Tài Nguyên", "Máy Trạm / IP", "Kết Quả / Chi Tiết"};
        currentModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        configTable.setModel(currentModel);
        configTable.setRowSorter(null);
        modelConsumer.accept(currentModel, null);
        configureMonitorColumns(new int[]{64, 142, 175, 90, 195, 115, 125, 220}, new int[]{0, 1, 3, 5});
        executeAuditQuery();
    }

    // Tải làm việc phiên làm việc monitor khung hiển thị
    public void loadWorkSessionMonitorView() {
        displayedAuditLogs.clear();
        configTable.setTableHeader(defaultHeader);
        configTable.setShowGrid(true);
        configTable.setGridColor(new Color(230, 235, 240));

        String[] cols = {"Loại Phiên", "Nhân Viên / Tài Khoản", "Vai Trò / Ca Trực", "Cơ Sở / Khoa", "Bắt Đầu", "Hoạt Động Cuối / Check-Out", "Trạng Thái"};
        currentModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        configTable.setModel(currentModel);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(currentModel);
        configTable.setRowSorter(sorter);
        modelConsumer.accept(currentModel, sorter);
        configureMonitorColumns(new int[]{120, 180, 150, 210, 140, 140, 140}, new int[]{0, 4, 5, 6});

        if (cboMonitorFilter != null) {
            syncingMonitorControls = true;
            cboMonitorFilter.setVisible(false);
            syncingMonitorControls = false;
        }
        if (btnPrevPage != null) btnPrevPage.setEnabled(false);
        if (btnNextPage != null) btnNextPage.setEnabled(false);
        if (lblPageInfo != null) lblPageInfo.setText("Trang 1");
        if (lblMonitorSummary != null) lblMonitorSummary.setText("Đang tải phiên làm việc...");

        NguoiDungPhien session = NguoiDungPhien.getInstance();
        DateTimeFormatter instantFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
                .withZone(ZoneId.systemDefault());
        if (session.isLoggedOn()) {
            currentModel.addRow(new Object[]{
                    "Phiên Máy Trạm",
                    Objects.toString(session.getFullName(), session.getUsername()),
                    Objects.toString(session.getRoleName(), session.getRoleCode()),
                    Objects.toString(vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current().facilityName(), "")
                            + " - " + Objects.toString(session.getDepartmentName(), ""),
                    session.getIssuedAt() != null ? instantFmt.format(session.getIssuedAt()) : "Đang mở",
                    session.getLastActivityAt() != null ? instantFmt.format(session.getLastActivityAt()) : "Hiện tại",
                    session.isLocked() ? "ĐANG KHÓA" : "ĐANG HOẠT ĐỘNG"
            });
        }

        inFlightWorkers.incrementAndGet();
        new SwingWorker<List<Object[]>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<Object[]> doInBackground() {
                return HeThongBangQuanTriRepository.loadAttendance();
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    for (Object[] r : get()) {
                        currentModel.addRow(r);
                    }
                    if (lblMonitorSummary != null) {
                        lblMonitorSummary.setText("Tổng phiên & ca làm việc hiển thị: " + currentModel.getRowCount());
                    }
                    if (currentModel.getRowCount() == 0) {
                        currentModel.addRow(new Object[]{"Phiên Làm Việc", "Chưa có phiên hoạt động", "", "", "", "", "OFFLINE"});
                    }
                } catch (Exception ignored) {
                } finally {
                    inFlightWorkers.decrementAndGet();
                }
            }
        }.execute();
    }

    // Hiển thị dòng chi tiết
    public void showRowDetail(int viewRow) {
        if (GraphicsEnvironment.isHeadless() || currentModel == null) return;
        int modelRow = configTable.convertRowIndexToModel(viewRow);
        StringBuilder sb = new StringBuilder();
        for (int c = 0; c < currentModel.getColumnCount(); c++) {
            sb.append(currentModel.getColumnName(c)).append(": ")
              .append(Objects.toString(configTable.getValueAt(viewRow, c), "")).append("\n");
        }
        KiemToanNhatKyDuLieu logEntry = (modelRow >= 0 && modelRow < displayedAuditLogs.size())
                ? displayedAuditLogs.get(modelRow) : null;
        if (logEntry != null) {
            if (logEntry.getResourceId() != null && !logEntry.getResourceId().isBlank()) {
                sb.append("Mã Đối Tượng (Resource ID): ").append(logEntry.getResourceId()).append("\n");
            }
            if (logEntry.getCorrelationId() != null && !logEntry.getCorrelationId().isBlank()) {
                sb.append("Correlation ID: ").append(logEntry.getCorrelationId()).append("\n");
            }
        }
        final String baseText = sb.toString();
        boolean hasResourceRef = logEntry != null
                && logEntry.getResourceType() != null && !logEntry.getResourceType().isBlank()
                && logEntry.getResourceId() != null && !logEntry.getResourceId().isBlank();

        JTextArea area = new JTextArea(
                hasResourceRef ? baseText + "\n--- Nội dung đối tượng liên quan ---\nĐang tải chi tiết..." : baseText);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(UngDungPhongChu.BODY);
        area.setBorder(new EmptyBorder(8, 10, 8, 10));

        JPanel detailPanel = new JPanel(new BorderLayout());
        detailPanel.setBackground(Color.WHITE);

        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(235, 241, 247));
        bar.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(189, 202, 215)),
                new EmptyBorder(4, 10, 4, 8)));
        JLabel lblTitle = new JLabel("Chi Tiết Bản Ghi Giám Sát");
        lblTitle.setFont(UngDungPhongChu.BODY_BOLD);
        JButton btnClose = new JButton("✕ Đóng");
        btnClose.setFont(UngDungPhongChu.SMALL);
        btnClose.setFocusPainted(false);
        btnClose.addActionListener(e -> inlineDetailCloser.run());
        bar.add(lblTitle, BorderLayout.WEST);
        bar.add(btnClose, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(null);
        detailPanel.add(bar, BorderLayout.NORTH);
        detailPanel.add(scroll, BorderLayout.CENTER);

        inlineDetailOpener.accept("Chi Tiết Bản Ghi Giám Sát", detailPanel);

        if (hasResourceRef) {
            final String rType = logEntry.getResourceType();
            final String rId = logEntry.getResourceId();
            new SwingWorker<String, Void>() {
                // Chạy tác vụ tải dữ liệu ở luồng nền
                @Override
                protected String doInBackground() {
                    return HeThongGiamSatChiTietRepository.loadResourceSummary(rType, rId);
                }

                // Cập nhật giao diện sau khi luồng nền hoàn tất
                @Override
                protected void done() {
                    try {
                        String detail = get();
                        if (detail != null && !detail.isBlank()) {
                            area.setText(baseText + "\n--- Nội dung đối tượng liên quan ---\n" + detail);
                        } else {
                            area.setText(baseText);
                        }
                        area.setCaretPosition(0);
                    } catch (Exception ignored) {
                        area.setText(baseText);
                    }
                }
            }.execute();
        }
    }

    // Dựng monitor thanh
    private JPanel buildMonitorBar() {
        JPanel bar = new JPanel(new BorderLayout(10, 0));
        bar.setBackground(new Color(246, 248, 251));
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(211, 219, 228)),
                new EmptyBorder(5, 10, 5, 10)
        ));
        bar.setVisible(false);

        lblMonitorSummary = new JLabel("Đang tải...");
        lblMonitorSummary.setFont(UngDungPhongChu.BODY_BOLD);
        lblMonitorSummary.setForeground(new Color(30, 41, 59));
        bar.add(lblMonitorSummary, BorderLayout.WEST);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        controls.setOpaque(false);

        cboMonitorRange = new JComboBox<>(new String[]{"7 ngày qua", "Hôm nay (24h)", "30 ngày qua", "Tất cả"});
        cboMonitorRange.setFont(UngDungPhongChu.SMALL);
        cboMonitorRange.addActionListener(e -> {
            if (syncingMonitorControls) return;
            monitorPage = 0;
            reloadCurrentMonitorView();
        });

        cboMonitorFilter = new JComboBox<>(new String[]{"Tất cả", "Chỉ lỗi / Thất bại", "Đăng nhập (AUTH)", "Kho & Tủ trực (INV)"});
        cboMonitorFilter.setFont(UngDungPhongChu.SMALL);
        cboMonitorFilter.addActionListener(e -> {
            if (syncingMonitorControls) return;
            monitorPage = 0;
            reloadCurrentMonitorView();
        });

        btnPrevPage = new JButton("« Trước");
        btnPrevPage.setFont(UngDungPhongChu.SMALL);
        btnPrevPage.setFocusPainted(false);
        btnPrevPage.addActionListener(e -> {
            if (monitorPage > 0) {
                monitorPage--;
                reloadCurrentMonitorView();
            }
        });

        lblPageInfo = new JLabel("Trang 1");
        lblPageInfo.setFont(UngDungPhongChu.SMALL_BOLD);
        lblPageInfo.setBorder(new EmptyBorder(0, 4, 0, 4));

        btnNextPage = new JButton("Sau »");
        btnNextPage.setFont(UngDungPhongChu.SMALL);
        btnNextPage.setFocusPainted(false);
        btnNextPage.addActionListener(e -> {
            monitorPage++;
            reloadCurrentMonitorView();
        });

        controls.add(new JLabel("Thời gian:"));
        controls.add(cboMonitorRange);
        controls.add(new JLabel("Lọc:"));
        controls.add(cboMonitorFilter);
        controls.add(btnPrevPage);
        controls.add(lblPageInfo);
        controls.add(btnNextPage);
        bar.add(controls, BorderLayout.EAST);
        return bar;
    }

    // Tải lại hiện tại monitor khung hiển thị
    private void reloadCurrentMonitorView() {
        int catIdx = activeCategorySupplier.getAsInt();
        if (catIdx == 3 || catIdx == 4) executeAuditQuery();
        else if (catIdx == 5) loadWorkSessionMonitorView();
    }

    // Thực thi kiểm toán truy vấn
    private void executeAuditQuery() {
        final int gen = ++monitorGeneration;
        final int page = monitorPage;
        final String roleCode = NguoiDungPhien.getInstance().getRoleCode();
        final String searchKw = txtSearch != null && !"Tìm kiếm (Ctrl+F)".equals(txtSearch.getText())
                ? txtSearch.getText().trim() : null;
        final LocalDateTime fromTime = resolveMonitorFromTime();
        final String selectedFilter = cboMonitorFilter != null && cboMonitorFilter.isVisible()
                ? String.valueOf(cboMonitorFilter.getSelectedItem()) : "Tất cả";
        final String effectiveAction = resolveActionFilter(currentAuditActionFilter, selectedFilter);

        if (lblMonitorSummary != null) lblMonitorSummary.setText("Đang tải dữ liệu...");
        if (lblPageInfo != null) lblPageInfo.setText("Trang " + (page + 1));
        if (btnPrevPage != null) btnPrevPage.setEnabled(page > 0);
        if (btnNextPage != null) btnNextPage.setEnabled(false);

        inFlightWorkers.incrementAndGet();
        new SwingWorker<KetQua<List<KiemToanNhatKyDuLieu>>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected KetQua<List<KiemToanNhatKyDuLieu>> doInBackground() {
                try {
                    var handler = KiemToanHoTro.createReadHandler();
                    var query = new GetKiemToanNhatKyQuery(
                            roleCode, searchKw, null, effectiveAction, fromTime, null, page, MONITOR_PAGE_SIZE);
                    return handler.handle(query);
                } catch (Exception ex) {
                    return KetQua.failure("AUDIT_ERROR", ex.getMessage());
                }
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    if (gen != monitorGeneration || currentModel == null) return;
                    var result = get();
                    currentModel.setRowCount(0);
                    displayedAuditLogs.clear();
                    if (result == null || result.isFailure()) {
                        String msg = result == null ? "Không đọc được nhật ký."
                                : result.getError().map(e -> e.message()).orElse("Không đủ quyền xem nhật ký.");
                        currentModel.addRow(new Object[]{"—", "—", msg, "", "", "", "", ""});
                        if (lblMonitorSummary != null) lblMonitorSummary.setText("Không có quyền hoặc lỗi truy vấn");
                        return;
                    }
                    List<KiemToanNhatKyDuLieu> logs = result.getValue().orElse(List.of());
                    boolean onlyErrors = "Chỉ lỗi / Thất bại".equals(selectedFilter);
                    DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
                    int okCount = 0;
                    int failCount = 0;
                    for (var log : logs) {
                        String rawAction = Objects.toString(log.getActionCode(), "");
                        String details = Objects.toString(log.getDetails(), "");
                        boolean isFail = rawAction.contains("FAILED") || details.contains("FAILURE") || details.contains("DENIED");
                        if (onlyErrors && !isFail) continue;
                        if (isFail) failCount++;
                        else okCount++;
                        displayedAuditLogs.add(log);
                        currentModel.addRow(new Object[]{
                                log.getId(),
                                log.getTimestamp() != null ? log.getTimestamp().format(fmt) : "",
                                Objects.toString(log.getActor(), ""),
                                Objects.toString(log.getActorRole(), ""),
                                formatActionLabel(rawAction),
                                Objects.toString(log.getResourceType(), ""),
                                Objects.toString(log.getIpAddress(), ""),
                                details.isBlank() ? (isFail ? "FAILURE" : "SUCCESS") : details
                        });
                    }
                    if (btnNextPage != null) btnNextPage.setEnabled(logs.size() >= MONITOR_PAGE_SIZE);
                    if (lblMonitorSummary != null) {
                        lblMonitorSummary.setText(String.format("Hiển thị %d dòng | Thành công: %d | Lỗi / Từ chối: %d",
                                currentModel.getRowCount(), okCount, failCount));
                    }
                    if (currentModel.getRowCount() == 0) {
                        currentModel.addRow(new Object[]{"—", "—", "Không có dữ liệu " + currentAuditModeLabel + " trong khoảng thời gian này", "", "", "", "", ""});
                    }
                } catch (Exception ignored) {
                } finally {
                    inFlightWorkers.decrementAndGet();
                }
            }
        }.execute();
    }

    // Xác định monitor từ thời gian
    private LocalDateTime resolveMonitorFromTime() {
        if (cboMonitorRange == null) return LocalDateTime.now().minusDays(7);
        return switch (cboMonitorRange.getSelectedIndex()) {
            case 0 -> LocalDateTime.now().minusDays(7);
            case 1 -> LocalDate.now().atStartOfDay();
            case 2 -> LocalDateTime.now().minusDays(30);
            default -> null;
        };
    }

    // Xác định thao tác bộ lọc
    private static String resolveActionFilter(String baseFilter, String selectedFilter) {
        if (baseFilter != null) return baseFilter;
        return switch (selectedFilter) {
            case "Đăng nhập (AUTH)" -> "AUTH_%";
            case "Kho & Tủ trực (INV)" -> "INV_%";
            default -> null;
        };
    }

    // Định dạng thao tác nhãn
    private static String formatActionLabel(String code) {
        return switch (code) {
            case "AUTH_LOGIN_SUCCESS" -> "Đăng nhập thành công";
            case "AUTH_LOGIN_FAILED" -> "Đăng nhập thất bại";
            case "AUTH_LOGOUT" -> "Đăng xuất";
            case "AUTH_SESSION_LOCKED" -> "Khóa phiên tự động";
            case "CATALOG_VIEW" -> "Xem danh mục";
            case "PATIENT_VIEW" -> "Xem hồ sơ bệnh nhân";
            case "RECEPTION_VIEW" -> "Xem đón tiếp";
            case "EXAMINATION_VIEW" -> "Xem khám bệnh";
            case "BILLING_VIEW" -> "Xem thu ngân";
            case "PHARMACY_VIEW" -> "Xem nhà thuốc";
            case "INVENTORY_VIEW" -> "Xem tủ trực / kho";
            case "SYSTEM_VIEW" -> "Xem cấu hình hệ thống";
            case "INV_ISSUE_CREATED" -> "Tạo phiếu xuất / nhập bù";
            case "INV_ISSUE_APPROVED" -> "Duyệt phiếu kho / tủ trực";
            case "INV_CABINET_SCOPE_UPDATED" -> "Cập nhật khoa quản lý tủ";
            default -> code;
        };
    }

    // Cấu hình monitor các cột
    private void configureMonitorColumns(int[] widths, int[] centerCols) {
        Set<Integer> centered = new HashSet<>();
        for (int c : centerCols) centered.add(c);
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(tbl, val, sel, foc, r, c);
                String text = Objects.toString(val, "");
                setHorizontalAlignment(centered.contains(c) ? SwingConstants.CENTER : SwingConstants.LEFT);
                setBorder(new EmptyBorder(0, 6, 0, 6));
                if (sel) return this;

                Color bg = (r % 2 == 0) ? Color.WHITE : new Color(248, 250, 252);
                Color fg = new Color(30, 41, 59);
                Font f = UngDungPhongChu.BODY;

                if (c == 4 || c == 6 || c == 7) {
                    String upper = text.toUpperCase(Locale.ROOT);
                    if (upper.contains("THẤT BẠI") || upper.contains("FAILED") || upper.contains("FAILURE")
                            || upper.contains("DENIED") || upper.contains("KHÓA") || upper.contains("VANG")) {
                        bg = new Color(254, 226, 226);
                        fg = new Color(185, 28, 28);
                        f = UngDungPhongChu.BODY_BOLD;
                    } else if (upper.contains("THÀNH CÔNG") || upper.contains("SUCCESS")
                            || upper.contains("ĐANG HOẠT ĐỘNG") || upper.contains("HOAN_THANH")) {
                        bg = new Color(220, 252, 231);
                        fg = new Color(21, 128, 61);
                        f = UngDungPhongChu.BODY_BOLD;
                    } else if (upper.contains("ĐANG TRONG CA") || upper.contains("PHIÊN MÁY TRẠM") || upper.contains("DANG_LAM")) {
                        bg = new Color(219, 234, 254);
                        fg = new Color(29, 78, 216);
                        f = UngDungPhongChu.BODY_BOLD;
                    }
                }
                setBackground(bg);
                setForeground(fg);
                setFont(f);
                return this;
            }
        };
        for (int i = 0; i < widths.length && i < configTable.getColumnModel().getColumnCount(); i++) {
            var col = configTable.getColumnModel().getColumn(i);
            col.setPreferredWidth(widths[i]);
            col.setCellRenderer(renderer);
        }
    }
}
