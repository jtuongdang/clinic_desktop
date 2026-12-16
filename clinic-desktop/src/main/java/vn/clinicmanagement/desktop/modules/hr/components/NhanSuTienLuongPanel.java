package vn.clinicmanagement.desktop.modules.hr.components;

import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.hr.NhanSuReadPort;
import vn.clinicmanagement.application.payroll.CauHinhThamSoLuongHandler;
import vn.clinicmanagement.application.payroll.GhiKyLuongHandler;
import vn.clinicmanagement.application.hr.NhanSuLichChamCongPort.AttendanceRow;
import vn.clinicmanagement.application.hr.NhanSuLuongPort.*;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.hr.dialogs.CauHinhThamSoLuongHopThoai;
import vn.clinicmanagement.desktop.modules.print.hr.PhieuLuongInHopThoai;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static vn.clinicmanagement.desktop.modules.hr.components.NhanSuBangHoTro.*;

/**
 * Panel quản lý 2 cấp cho Tiền Lương: Danh sách Kỳ Lương -> Chi tiết Bảng Lương từng nhân viên,
 * xem chấm công trong kỳ, điều chỉnh dòng lương và in phiếu lương cá nhân / toàn kỳ.
 */
public final class NhanSuTienLuongPanel extends JPanel {
    private final NhanSuReadPort readPort;
    private final GhiKyLuongHandler payroll;
    private final CauHinhThamSoLuongHandler payrollPolicy;
    private final JComboBox<PayrollPeriodOption> cboPeriod;
    private final Consumer<String> onStatus;
    private final Consumer<String> onSectionTitle;
    private final Consumer<String> onTotalPayrollText;
    private final BiConsumer<Integer, Integer> onOpenAttendanceMatrix;

    private final DefaultTableModel payPeriodModel = readOnlyModel(new String[]{
            "STT", "Tên kỳ lương", "Tháng/Năm", "Từ ngày", "Đến ngày", "Số nhân viên", "Tổng quỹ lương", "Trạng thái"});
    private final DefaultTableModel payModel = readOnlyModel(new String[]{
            "STT", "Mã NV", "Nhân viên", "Chức vụ", "Lương cơ bản", "Hệ số", "Phụ cấp", "Thù lao khám", "Khấu trừ", "Thực lĩnh"});
    private final JTable tblPayrollPeriods = createStyledTable(payPeriodModel);
    private final JTable tblPayroll = createStyledTable(payModel);
    private final CardLayout payrollCards = new CardLayout();
    private final JLabel lblPayrollDetailHeader = new JLabel("CHI TIẾT BẢNG LƯƠNG");

    private List<PayrollPeriodSummary> allPayrollPeriods = List.of();
    private List<PayrollPeriodSummary> displayedPayrollPeriods = List.of();
    private List<PayrollRow> allPayroll = List.of();
    private List<PayrollRow> displayedPayroll = List.of();
    private boolean viewingPayrollDetail;
    private boolean writingPayroll;
    private boolean loadingPeriodOptions;
    private int payrollLinesRequest;
    private int payrollPeriodsRequest;
    private Integer loadedPayrollPeriodId;
    private PhanQuyenNguCanh loadedPayrollActor;
    private String lastKw = "";

    public NhanSuTienLuongPanel(
            NhanSuReadPort readPort,
            GhiKyLuongHandler payroll,
            JComboBox<PayrollPeriodOption> cboPeriod,
            Consumer<String> onStatus,
            Consumer<String> onSectionTitle,
            Consumer<String> onTotalPayrollText,
            BiConsumer<Integer, Integer> onOpenAttendanceMatrix) {
        this(readPort, payroll, null, cboPeriod, onStatus, onSectionTitle, onTotalPayrollText, onOpenAttendanceMatrix);
    }

    public NhanSuTienLuongPanel(
            NhanSuReadPort readPort,
            GhiKyLuongHandler payroll,
            CauHinhThamSoLuongHandler payrollPolicy,
            JComboBox<PayrollPeriodOption> cboPeriod,
            Consumer<String> onStatus,
            Consumer<String> onSectionTitle,
            Consumer<String> onTotalPayrollText,
            BiConsumer<Integer, Integer> onOpenAttendanceMatrix) {
        this.readPort = Objects.requireNonNull(readPort, "readPort");
        this.payroll = payroll;
        this.payrollPolicy = payrollPolicy;
        this.cboPeriod = Objects.requireNonNull(cboPeriod, "cboPeriod");
        this.onStatus = onStatus;
        this.onSectionTitle = onSectionTitle;
        this.onTotalPayrollText = onTotalPayrollText;
        this.onOpenAttendanceMatrix = onOpenAttendanceMatrix;
        setLayout(payrollCards);
        buildViews();
    }

    // Dựng views
    private void buildViews() {
        JPanel periodsPane = new JPanel(new BorderLayout());
        periodsPane.setBackground(Color.WHITE);
        JLabel hint = new JLabel("Chọn kỳ lương và nhấp đúp để mở bảng lương chi tiết từng nhân viên");
        hint.setFont(UngDungPhongChu.SMALL);
        hint.setForeground(new Color(65, 80, 95));
        hint.setBackground(new Color(245, 248, 252));
        hint.setOpaque(true);
        hint.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(220, 228, 238)),
                new EmptyBorder(4, 8, 4, 8)));
        periodsPane.add(hint, BorderLayout.NORTH);
        periodsPane.add(scrollOf(tblPayrollPeriods), BorderLayout.CENTER);

        JPopupMenu periodMenu = new JPopupMenu();
        addMenuItem(periodMenu, "Xem Chi Tiết Bảng Lương", this::openSelectedPayrollPeriodDetail);
        addMenuItem(periodMenu, "In Bảng Lương Toàn Kỳ", this::showPeriodPayrollPrintDialog);
        addMenuItem(periodMenu, "Chốt Kỳ Lương", this::lockPayroll);
        addMenuItem(periodMenu, "Mở Khóa Kỳ Lương", this::reopenPayroll);
        tblPayrollPeriods.setComponentPopupMenu(periodMenu);
        tblPayrollPeriods.addMouseListener(new java.awt.event.MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    openSelectedPayrollPeriodDetail();
                }
            }
        });

        JPanel detailPane = new JPanel(new BorderLayout());
        detailPane.setBackground(Color.WHITE);
        JPanel detailBar = new JPanel(new BorderLayout());
        detailBar.setBackground(new Color(245, 248, 252));
        detailBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(220, 228, 238)));

        JPanel detailLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        detailLeft.setOpaque(false);
        JButton btnBack = new JButton("← Quay lại DS Kỳ Lương");
        btnBack.setFont(UngDungPhongChu.BODY_BOLD);
        btnBack.setFocusPainted(false);
        btnBack.addActionListener(e -> showPayrollPeriodsOverview(lastKw));
        lblPayrollDetailHeader.setFont(UngDungPhongChu.BODY_BOLD);
        lblPayrollDetailHeader.setForeground(new Color(10, 86, 179));
        detailLeft.add(btnBack);
        detailLeft.add(lblPayrollDetailHeader);
        detailBar.add(detailLeft, BorderLayout.WEST);

        JPanel detailRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        detailRight.setOpaque(false);
        JButton btnViewAttDetail = new JButton("Xem Chi Tiết Chấm Công");
        btnViewAttDetail.setFont(UngDungPhongChu.BODY_BOLD);
        btnViewAttDetail.setFocusPainted(false);
        btnViewAttDetail.addActionListener(e -> showPayrollEmployeeAttendanceDialog());
        JButton btnOpenAttMatrix = new JButton("Ma Trận Chấm Công");
        btnOpenAttMatrix.setFont(UngDungPhongChu.BODY);
        btnOpenAttMatrix.setFocusPainted(false);
        btnOpenAttMatrix.addActionListener(e -> {
            PayrollPeriodOption p = resolveTargetPeriod();
            if (p != null && onOpenAttendanceMatrix != null) {
                onOpenAttendanceMatrix.accept(p.month(), p.year());
            }
        });
        JButton btnPrintPeriod = new JButton("In Bảng Lương Toàn Kỳ");
        btnPrintPeriod.setFont(UngDungPhongChu.BODY_BOLD);
        btnPrintPeriod.setForeground(new Color(18, 92, 166));
        btnPrintPeriod.setFocusPainted(false);
        btnPrintPeriod.addActionListener(e -> showPeriodPayrollPrintDialog());
        detailRight.add(btnViewAttDetail);
        detailRight.add(btnOpenAttMatrix);
        detailRight.add(btnPrintPeriod);
        detailBar.add(detailRight, BorderLayout.EAST);

        JPopupMenu payMenu = new JPopupMenu();
        addMenuItem(payMenu, "Xem Chi Tiết Chấm Công Kỳ Này", this::showPayrollEmployeeAttendanceDialog);
        addMenuItem(payMenu, "Điều Chỉnh Thù Lao / Khấu Trừ / Phụ Cấp", this::openAdjustPayrollLineDialog);
        addMenuItem(payMenu, "Xem / In Phiếu Lương Cá Nhân", this::showPayslipDialog);
        tblPayroll.setComponentPopupMenu(payMenu);
        tblPayroll.addMouseListener(new java.awt.event.MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    openAdjustPayrollLineDialog();
                }
            }
        });

        detailPane.add(detailBar, BorderLayout.NORTH);
        detailPane.add(scrollOf(tblPayroll), BorderLayout.CENTER);

        add(periodsPane, "PERIODS");
        add(detailPane, "DETAIL");
        payrollCards.show(this, "PERIODS");
    }

    // Lấy tbl bảng lương periods
    public JTable getTblPayrollPeriods() { return tblPayrollPeriods; }
    // Lấy tbl bảng lương
    public JTable getTblPayroll() { return tblPayroll; }
    // Lấy đang hoạt động bảng
    public JTable getActiveTable() { return viewingPayrollDetail ? tblPayroll : tblPayrollPeriods; }

    // Hiển thị bảng lương periods tổng quan
    public void showPayrollPeriodsOverview(String kw) {
        this.lastKw = kw;
        viewingPayrollDetail = false;
        payrollCards.show(this, "PERIODS");
        if (onSectionTitle != null) onSectionTitle.accept("DANH SÁCH KỲ LƯƠNG");
        if (!canShowPayroll()) {
            clearPayrollData();
            showPayrollMessage("Chỉ quản trị viên có phiên hợp lệ được xem kỳ lương.", false);
            return;
        }
        if (!ownsLoadedPayroll()) {
            clearPayrollData();
            loadPayrollPeriods(kw);
        }
        renderPayrollPeriods(kw);
    }

    // Lọc danh sách theo điều kiện đang chọn
    public void applyFilter(String kw) {
        this.lastKw = kw;
        if (viewingPayrollDetail) renderPayroll(kw);
        else renderPayrollPeriods(kw);
    }

    // Mở đang chọn bảng lương kỳ chi tiết
    public void openSelectedPayrollPeriodDetail() {
        int viewRow = tblPayrollPeriods.getSelectedRow();
        if (viewRow < 0) {
            if (!GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn một kỳ lương.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            }
            return;
        }
        int modelRow = tblPayrollPeriods.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= displayedPayrollPeriods.size()) return;
        PayrollPeriodSummary summary = displayedPayrollPeriods.get(modelRow);
        for (int i = 0; i < cboPeriod.getItemCount(); i++) {
            PayrollPeriodOption opt = cboPeriod.getItemAt(i);
            if (opt.id() == summary.id()) {
                cboPeriod.setSelectedIndex(i);
                break;
            }
        }
        viewingPayrollDetail = true;
        updateDetailHeader(summary);
        if (onSectionTitle != null) onSectionTitle.accept("CHI TIẾT BẢNG LƯƠNG - " + summary.name().toUpperCase(Locale.ROOT));
        payrollCards.show(this, "DETAIL");
        loadPayrollLines(lastKw);
    }

    // Cập nhật chi tiết phần đầu
    private void updateDetailHeader(PayrollPeriodSummary summary) {
        lblPayrollDetailHeader.setText(summary.name() + (summary.closed() ? " (Đã chốt)" : " (Đang mở)")
                + "  •  Tổng quỹ: " + MONEY_FMT.format(summary.totalNetSalary()) + "đ");
    }

    // Tải bảng lương periods
    public void loadPayrollPeriods(String kw) {
        loadPayrollPeriods(kw, null);
    }

    // Tải bảng lương periods
    private void loadPayrollPeriods(String kw, Integer preferredPeriod) {
        this.lastKw = kw;
        if (!canShowPayroll()) {
            clearPayrollData();
            return;
        }
        var actor = KhamBenhPhienNguCanh.current();
        int request = ++payrollPeriodsRequest;
        new SwingWorker<List<PayrollPeriodSummary>, Void>() {
            @Override protected List<PayrollPeriodSummary> doInBackground() {
                return canReadPayroll(actor) ? readPort.listPayrollPeriodSummaries() : List.of();
            }

            @Override protected void done() {
                if (request != payrollPeriodsRequest) return;
                if (!isSameViewSession(actor)) {
                    clearPayrollData();
                    return;
                }
                try {
                    allPayrollPeriods = get();
                    loadedPayrollActor = actor;
                    Integer selectedId = preferredPeriod;
                    if (selectedId == null && cboPeriod.getSelectedItem() instanceof PayrollPeriodOption p) {
                        selectedId = p.id();
                    }
                    loadingPeriodOptions = true;
                    try {
                        cboPeriod.removeAllItems();
                        int selectedIndex = 0;
                        for (int i = 0; i < allPayrollPeriods.size(); i++) {
                            PayrollPeriodSummary summary = allPayrollPeriods.get(i);
                            cboPeriod.addItem(new PayrollPeriodOption(
                                    summary.id(), summary.name(), summary.month(), summary.year(), summary.closed()));
                            if (Objects.equals(selectedId, summary.id())) selectedIndex = i;
                        }
                        if (cboPeriod.getItemCount() > 0) cboPeriod.setSelectedIndex(selectedIndex);
                    } finally {
                        loadingPeriodOptions = false;
                    }
                    renderPayrollPeriods(lastKw);
                    if (preferredPeriod != null && !viewingPayrollDetail) {
                        for (int i = 0; i < displayedPayrollPeriods.size(); i++) {
                            if (displayedPayrollPeriods.get(i).id() == preferredPeriod) {
                                int viewRow = tblPayrollPeriods.convertRowIndexToView(i);
                                if (viewRow >= 0) tblPayrollPeriods.setRowSelectionInterval(viewRow, viewRow);
                                break;
                            }
                        }
                    }
                    loadPayrollLines(lastKw);
                } catch (Exception ex) {
                    if (onStatus != null) onStatus.accept("Không thể tải kỳ lương: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Tải bảng lương các dòng
    public void loadPayrollLines(String kw) {
        this.lastKw = kw;
        if (loadingPeriodOptions) return;
        if (!canShowPayroll() || !ownsLoadedPayroll()) {
            clearPayrollData();
            return;
        }
        var actor = KhamBenhPhienNguCanh.current();
        int request = ++payrollLinesRequest;
        loadedPayrollPeriodId = null;
        allPayroll = List.of();
        renderPayroll(lastKw);
        if (!(cboPeriod.getSelectedItem() instanceof PayrollPeriodOption period)) {
            if (onTotalPayrollText != null) onTotalPayrollText.accept("0đ");
            return;
        }
        allPayrollPeriods.stream().filter(s -> s.id() == period.id()).findFirst().ifPresent(this::updateDetailHeader);
        new SwingWorker<List<PayrollRow>, Void>() {
            @Override protected List<PayrollRow> doInBackground() {
                return canReadPayroll(actor) ? readPort.listPayroll(period.id()) : List.of();
            }
            @Override protected void done() {
                if (request != payrollLinesRequest) return;
                if (!isSameViewSession(actor)) {
                    clearPayrollData();
                    return;
                }
                try {
                    allPayroll = get();
                    loadedPayrollPeriodId = period.id();
                    BigDecimal sum = allPayroll.stream().map(PayrollRow::netSalary).reduce(BigDecimal.ZERO, BigDecimal::add);
                    if (onTotalPayrollText != null) onTotalPayrollText.accept(MONEY_FMT.format(sum) + "đ");
                    renderPayroll(lastKw);
                } catch (Exception ex) {
                    if (onStatus != null) onStatus.accept("Không thể tải chi tiết lương: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Kiểm tra có được phép hiện bảng lương
    public boolean canShowPayroll() {
        return payroll == null || GhiKyLuongHandler.isAdministrator(KhamBenhPhienNguCanh.current());
    }

    // Xử lý owns loaded bảng lương
    public boolean ownsLoadedPayroll() {
        return isSameViewSession(loadedPayrollActor);
    }

    // Kiểm tra có được phép read bảng lương
    private boolean canReadPayroll(PhanQuyenNguCanh actor) {
        return payroll == null || payroll.canAccess(actor);
    }

    // Kiểm tra xem có phải same khung hiển thị phiên làm việc
    private boolean isSameViewSession(PhanQuyenNguCanh actor) {
        return payroll == null || actor != null && actor.equals(KhamBenhPhienNguCanh.current());
    }

    // Xóa trắng bảng lương dữ liệu
    private void clearPayrollData() {
        payrollPeriodsRequest++;
        payrollLinesRequest++;
        loadedPayrollActor = null;
        loadedPayrollPeriodId = null;
        allPayrollPeriods = List.of();
        allPayroll = List.of();
        renderPayrollPeriods(lastKw);
        renderPayroll(lastKw);
        loadingPeriodOptions = true;
        try {
            cboPeriod.removeAllItems();
        } finally {
            loadingPeriodOptions = false;
        }
        if (onTotalPayrollText != null) onTotalPayrollText.accept("0đ");
    }

    // Hiển thị bảng lương periods
    private void renderPayrollPeriods(String kw) {
        payPeriodModel.setRowCount(0);
        List<PayrollPeriodSummary> filtered = new ArrayList<>();
        int stt = 1;
        for (PayrollPeriodSummary s : allPayrollPeriods) {
            String hay = (s.name() + " " + s.month() + "/" + s.year() + " " + (s.closed() ? "đã chốt" : "đang mở")).toLowerCase(Locale.ROOT);
            if (!kw.isBlank() && !hay.contains(kw)) continue;
            filtered.add(s);
            payPeriodModel.addRow(new Object[]{
                    stt++,
                    s.name(),
                    String.format("%02d/%d", s.month(), s.year()),
                    s.fromDate() != null ? s.fromDate().format(DATE_FMT) : "",
                    s.toDate() != null ? s.toDate().format(DATE_FMT) : "",
                    s.employeeCount(),
                    MONEY_FMT.format(s.totalNetSalary()) + "đ",
                    s.closed() ? "Đã chốt" : "Đang mở"
            });
        }
        displayedPayrollPeriods = List.copyOf(filtered);
    }

    // Hiển thị bảng lương
    private void renderPayroll(String kw) {
        payModel.setRowCount(0);
        List<PayrollRow> filtered = new ArrayList<>();
        int stt = 1;
        for (PayrollRow r : allPayroll) {
            String hay = (r.maNhanVien() + " " + r.fullName() + " " + r.positionName()).toLowerCase(Locale.ROOT);
            if (!kw.isBlank() && !hay.contains(kw)) continue;
            filtered.add(r);
            payModel.addRow(new Object[]{
                    stt++, r.maNhanVien(), r.fullName(), r.positionName(),
                    MONEY_FMT.format(r.baseSalary()), r.factor(),
                    MONEY_FMT.format(r.allowance()), MONEY_FMT.format(r.examCommission()),
                    MONEY_FMT.format(r.deduction()), MONEY_FMT.format(r.netSalary())
            });
        }
        displayedPayroll = List.copyOf(filtered);
    }

    // Tính toán bảng lương
    public void calculatePayroll(int month, int year) {
        var actor = payrollActor();
        if (actor == null || writingPayroll) return;
        if (!GraphicsEnvironment.isHeadless() && JOptionPane.showConfirmDialog(this,
                "Tính lại bảng lương tháng " + month + "/" + year + "?",
                "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        submitPayroll(actor, () -> payroll.calculate(month, year, actor),
                "Đã tính lương tháng " + month + "/" + year + ".", null);
    }

    // Khóa bảng lương
    public void lockPayroll() {
        changePeriodState(true);
    }

    // Xử lý reopen bảng lương
    public void reopenPayroll() {
        changePeriodState(false);
    }

    // Thay đổi kỳ trạng thái
    private void changePeriodState(boolean closed) {
        var actor = payrollActor();
        if (actor == null || writingPayroll) return;
        PayrollPeriodOption period = resolveTargetPeriod();
        if (period == null || period.closed() == closed) {
            showPayrollMessage(period == null ? "Vui lòng chọn kỳ lương."
                    : closed ? "Kỳ lương đã được chốt." : "Kỳ lương đang mở.", true);
            return;
        }
        String action = closed ? "Chốt kỳ lương " : "Mở khóa kỳ lương ";
        if (!GraphicsEnvironment.isHeadless() && JOptionPane.showConfirmDialog(this, action + period.name() + "?",
                "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        submitPayroll(actor, () -> payroll.setClosed(period.id(), closed, actor),
                closed ? "Đã chốt kỳ lương " + period.name() : "Đã mở khóa kỳ lương " + period.name(), period.id());
    }

    // Mở adjust bảng lương dòng hộp thoại
    public void openAdjustPayrollLineDialog() {
        var actor = payrollActor();
        if (actor == null || writingPayroll || GraphicsEnvironment.isHeadless()) return;
        PayrollPeriodOption period = resolveTargetPeriod();
        int viewRow = tblPayroll.getSelectedRow();
        if (period == null || !Objects.equals(loadedPayrollPeriodId, period.id()) || viewRow < 0) {
            showPayrollMessage("Vui lòng chọn một dòng lương.", true);
            return;
        }
        if (period.closed()) {
            showPayrollMessage("Kỳ lương đã chốt, không thể điều chỉnh.", true);
            return;
        }
        int modelRow = tblPayroll.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= displayedPayroll.size()) return;
        PayrollRow row = displayedPayroll.get(modelRow);

        JTextField txtAllow = new JTextField(row.manualAllowance() ? row.allowance().toPlainString() : "", 14);
        JTextField txtComm = new JTextField(row.manualCommission() ? row.examCommission().toPlainString() : "", 14);
        JTextField txtDed = new JTextField(row.deduction().toPlainString(), 14);
        txtAllow.setToolTipText("Để trống để lấy phụ cấp từ hồ sơ nhân viên");
        txtComm.setToolTipText("Để trống để lấy thù lao theo lượt khám trong tháng");

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 6));
        form.add(new JLabel("Nhân viên")); form.add(new JLabel(row.maNhanVien() + " - " + row.fullName()));
        form.add(new JLabel("Lương cơ bản × hệ số")); form.add(new JLabel(MONEY_FMT.format(row.baseSalary()) + " × " + row.factor()));
        form.add(new JLabel("Phụ cấp ghi tay (đ)")); form.add(txtAllow);
        form.add(new JLabel("Thù lao khám ghi tay (đ)")); form.add(txtComm);
        form.add(new JLabel("Khấu trừ (đ)")); form.add(txtDed);
        form.add(new JLabel("Phụ cấp/thù lao để trống sẽ tính tự động."));
        form.add(new JLabel("Dùng dấu chấm cho phần thập phân."));

        if (JOptionPane.showConfirmDialog(this, form, "Điều chỉnh dòng lương", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            BigDecimal allowance = parseAmount(txtAllow);
            BigDecimal commission = parseAmount(txtComm);
            BigDecimal deduction = parseAmount(txtDed);
            submitPayroll(actor, () -> payroll.adjust(row.id(), allowance, commission, deduction, actor),
                    "Đã cập nhật dòng lương của " + row.fullName(), period.id());
        } catch (NumberFormatException ex) {
            showPayrollMessage("Số tiền không hợp lệ.", true);
        }
    }

    // Xử lý bảng lương actor
    private PhanQuyenNguCanh payrollActor() {
        var actor = KhamBenhPhienNguCanh.current();
        if (payroll == null || !GhiKyLuongHandler.isAdministrator(actor)) {
            showPayrollMessage("Chỉ quản trị viên có phiên hợp lệ được ghi kỳ lương.", true);
            return null;
        }
        return actor;
    }

    // Phân tích số tiền
    private static BigDecimal parseAmount(JTextField field) {
        String value = field.getText().strip();
        if (value.isEmpty()) return null;
        if (!value.matches("(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+)(?:[.][0-9]{1,2})?")) {
            throw new NumberFormatException("Số tiền không hợp lệ");
        }
        return new BigDecimal(value.replace(",", ""));
    }

    // Gửi bảng lương
    private void submitPayroll(PhanQuyenNguCanh actor, Supplier<KetQua<Integer>> action,
                               String success, Integer selectedPeriod) {
        if (writingPayroll) return;
        writingPayroll = true;
        new SwingWorker<KetQua<Integer>, Void>() {
            @Override protected KetQua<Integer> doInBackground() { return action.get(); }
            @Override protected void done() {
                writingPayroll = false;
                if (!actor.equals(KhamBenhPhienNguCanh.current())) return;
                try {
                    var result = get();
                    if (result.isFailure()) {
                        showPayrollMessage(result.getError().orElseThrow().message(), true);
                        return;
                    }
                    loadPayrollPeriods(lastKw, selectedPeriod == null ? result.valueOrThrow() : selectedPeriod);
                    showPayrollMessage(success, false);
                } catch (Exception ex) {
                    showPayrollMessage("Không thể hoàn tất thao tác kỳ lương.", true);
                }
            }
        }.execute();
    }

    // Hiển thị bảng lương thông báo
    private void showPayrollMessage(String message, boolean error) {
        if (onStatus != null) onStatus.accept(message);
        if (error && !GraphicsEnvironment.isHeadless()) {
            JOptionPane.showMessageDialog(this, message, "Kỳ lương", JOptionPane.WARNING_MESSAGE);
        }
    }

    // Hiển thị bảng lương nhân viên chấm công hộp thoại
    public void showPayrollEmployeeAttendanceDialog() {
        if (GraphicsEnvironment.isHeadless() || !ownsLoadedPayroll()) return;
        var auth = KhamBenhPhienNguCanh.current();
        PayrollPeriodOption period = resolveTargetPeriod();
        if (auth == null || period == null) return;

        PayrollRow selectedEmp = null;
        int viewRow = tblPayroll.getSelectedRow();
        if (viewRow >= 0) {
            int modelRow = tblPayroll.convertRowIndexToModel(viewRow);
            if (modelRow >= 0 && modelRow < displayedPayroll.size()) selectedEmp = displayedPayroll.get(modelRow);
        }
        final PayrollRow targetEmp = selectedEmp;
        String title = targetEmp != null
                ? "Chi Tiết Chấm Công - " + targetEmp.fullName() + " (" + period.month() + "/" + period.year() + ")"
                : "Chi Tiết Chấm Công Toàn Bộ Nhân Viên (" + period.month() + "/" + period.year() + ")";

        DefaultTableModel m = readOnlyModel(new String[]{
                "STT", "Mã NV", "Nhân viên", "Ngày", "Ca trực", "Giờ vào", "Giờ ra", "Số giờ làm", "Đi muộn", "Trạng thái"});
        JTable tbl = createStyledTable(m);
        JLabel lblSummary = new JLabel("Đang tải dữ liệu chấm công...");
        lblSummary.setFont(UngDungPhongChu.BODY_BOLD);
        lblSummary.setForeground(new Color(10, 86, 179));
        lblSummary.setBorder(new EmptyBorder(6, 10, 6, 10));

        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout());
        dialog.add(lblSummary, BorderLayout.NORTH);
        dialog.add(scrollOf(tbl), BorderLayout.CENTER);
        JButton btnClose = new JButton("Đóng");
        btnClose.addActionListener(e -> dialog.dispose());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        south.add(btnClose);
        dialog.add(south, BorderLayout.SOUTH);
        dialog.setSize(900, 480);
        dialog.setLocationRelativeTo(this);

        new SwingWorker<List<AttendanceRow>, Void>() {
            @Override protected List<AttendanceRow> doInBackground() {
                return canReadPayroll(auth) ? readPort.listAttendance(auth.facilityId(), period.month(), period.year()) : null;
            }
            @Override protected void done() {
                if (!dialog.isDisplayable()) return;
                if (!isSameViewSession(auth)) {
                    dialog.dispose();
                    return;
                }
                try {
                    List<AttendanceRow> rows = get();
                    if (rows == null) {
                        lblSummary.setText("Phiên hiện tại không có quyền xem chấm công từ kỳ lương.");
                        return;
                    }
                    int stt = 1, onTime = 0, late = 0, early = 0;
                    BigDecimal totalHours = BigDecimal.ZERO, totalLate = BigDecimal.ZERO;
                    for (AttendanceRow r : rows) {
                        if (targetEmp != null && !targetEmp.maNhanVien().equals(r.maNhanVien())) continue;
                        m.addRow(new Object[]{
                                stt++, r.maNhanVien(), r.fullName(),
                                r.workDate() != null ? r.workDate().format(DATE_FMT) : "",
                                r.shiftName(),
                                r.checkIn() != null ? r.checkIn().format(DT_FMT) : "",
                                r.checkOut() != null ? r.checkOut().format(DT_FMT) : "",
                                r.hoursWorked(), r.lateHours(), r.status()
                        });
                        if ("DUNG_GIO".equals(r.status())) onTime++;
                        if ("DI_MUON".equals(r.status()) || "DI_MUON_VE_SOM".equals(r.status())) late++;
                        if ("VE_SOM".equals(r.status()) || "DI_MUON_VE_SOM".equals(r.status())) early++;
                        if (r.hoursWorked() != null) totalHours = totalHours.add(r.hoursWorked());
                        if (r.lateHours() != null) totalLate = totalLate.add(r.lateHours());
                    }
                    lblSummary.setText("Tổng ngày công: " + (stt - 1)
                            + "  |  Đúng giờ: " + onTime
                            + "  |  Đi muộn: " + late
                            + "  |  Về sớm: " + early
                            + "  |  Tổng giờ làm: " + totalHours + "h"
                            + "  |  Tổng giờ muộn: " + totalLate + "h");
                } catch (Exception ex) {
                    lblSummary.setText("Lỗi tải chấm công: " + ex.getMessage());
                }
            }
        }.execute();

        dialog.setVisible(true);
    }

    // Hiển thị kỳ bảng lương in hộp thoại
    public void showPeriodPayrollPrintDialog() {
        if (GraphicsEnvironment.isHeadless() || !ownsLoadedPayroll()) return;
        var actor = KhamBenhPhienNguCanh.current();
        PayrollPeriodOption period = resolveTargetPeriod();
        if (period == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một kỳ lương để in.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        new SwingWorker<List<PayrollRow>, Void>() {
            @Override protected List<PayrollRow> doInBackground() {
                return canReadPayroll(actor) ? readPort.listPayroll(period.id()) : List.of();
            }
            @Override protected void done() {
                if (!isSameViewSession(actor)) return;
                try {
                    List<PayrollRow> rows = get();
                    if (rows.isEmpty()) {
                        JOptionPane.showMessageDialog(NhanSuTienLuongPanel.this, "Kỳ lương này chưa có dữ liệu nhân viên.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                        return;
                    }
                    PhieuLuongInHopThoai.showPeriodSummaryDialog(
                            SwingUtilities.getWindowAncestor(NhanSuTienLuongPanel.this),
                            period.toString(),
                            rows);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(NhanSuTienLuongPanel.this, "Không tải được bảng lương: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Hiển thị payslip hộp thoại
    public void showPayslipDialog() {
        if (GraphicsEnvironment.isHeadless() || !ownsLoadedPayroll()) return;
        int viewRow = tblPayroll.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một nhân viên trong bảng lương.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int modelRow = tblPayroll.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= displayedPayroll.size()) return;
        PayrollRow r = displayedPayroll.get(modelRow);
        PayrollPeriodOption period = resolveTargetPeriod();
        String periodName = period != null ? period.toString() : "";
        var auth = KhamBenhPhienNguCanh.current();
        new SwingWorker<BigDecimal[], Void>() {
            @Override protected BigDecimal[] doInBackground() {
                if (!canReadPayroll(auth)) return null;
                int days = 0;
                BigDecimal hours = BigDecimal.ZERO;
                if (auth != null && period != null) {
                    for (AttendanceRow a : readPort.listAttendance(auth.facilityId(), period.month(), period.year())) {
                        if (r.maNhanVien().equals(a.maNhanVien())) {
                            days++;
                            if (a.hoursWorked() != null) hours = hours.add(a.hoursWorked());
                        }
                    }
                }
                return new BigDecimal[]{BigDecimal.valueOf(days), hours};
            }
            @Override protected void done() {
                if (!isSameViewSession(auth)) return;
                try {
                    BigDecimal[] result = get();
                    if (result == null) return;
                    PhieuLuongInHopThoai.showDialog(SwingUtilities.getWindowAncestor(NhanSuTienLuongPanel.this),
                            r, periodName, result[0].intValue(), result[1]);
                } catch (Exception ex) {
                    showPayrollMessage("Không thể tải dữ liệu cho phiếu lương.", true);
                }
            }
        }.execute();
    }

    // Mở bảng lương chính sách hộp thoại
    public void openPayrollPolicyDialog() {
        if (payrollPolicy == null) {
            showPayrollMessage("Cấu hình tham số lương chưa được kết nối trong phiên hiện tại.", true);
            return;
        }
        if (GraphicsEnvironment.isHeadless()) return;
        new CauHinhThamSoLuongHopThoai(SwingUtilities.getWindowAncestor(this), payrollPolicy, readPort).setVisible(true);
    }

    // Xác định đích kỳ
    private PayrollPeriodOption resolveTargetPeriod() {
        if (!viewingPayrollDetail) {
            int viewRow = tblPayrollPeriods.getSelectedRow();
            if (viewRow >= 0) {
                int modelRow = tblPayrollPeriods.convertRowIndexToModel(viewRow);
                if (modelRow >= 0 && modelRow < displayedPayrollPeriods.size()) {
                    PayrollPeriodSummary s = displayedPayrollPeriods.get(modelRow);
                    return new PayrollPeriodOption(s.id(), s.name(), s.month(), s.year(), s.closed());
                }
            }
        }
        return cboPeriod.getSelectedItem() instanceof PayrollPeriodOption p ? p : null;
    }
}
