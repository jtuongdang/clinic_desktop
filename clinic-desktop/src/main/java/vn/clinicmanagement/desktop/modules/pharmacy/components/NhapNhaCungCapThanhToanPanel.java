package vn.clinicmanagement.desktop.modules.pharmacy.components;

import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.receive.NhapNhaCungCap;
import vn.clinicmanagement.application.inventory.receive.NhapNhaCungCap.SupplierPayment;

import javax.swing.*;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static vn.clinicmanagement.desktop.modules.pharmacy.components.NhapNhaCungCapUiHoTro.*;

/** Khối quản lý phiếu chi thanh toán và công nợ nhà cung cấp nằm bên phải màn hình nhập kho. */
final class NhapNhaCungCapThanhToanPanel extends JPanel {
    private final NhapNhaCungCap service;
    private final PhanQuyenNguCanh auth;
    private final Supplier<BigDecimal> billTotalSupplier;
    private final BooleanSupplier sessionChecker;
    private final Runnable onSummaryChanged;
    private final Consumer<String> statusConsumer;
    private final Consumer<String> infoConsumer;

    private final List<SupplierPayment> payments = new ArrayList<>();
    private final JTable paymentTable;
    private final JLabel paymentCodeLabel;
    private final JComboBox<Object> payTypeCombo;
    private final JTextField paymentAmountField;
    private final JTextArea noteArea;
    private final JButton addPaymentBtn;
    private final JButton savePaymentBtn;
    private final JButton cancelPaymentEditBtn;
    private final JButton voidPaymentBtn;

    private String savedReceiptCode;
    private boolean editingPayment;

    NhapNhaCungCapThanhToanPanel(NhapNhaCungCap service,
                                 PhanQuyenNguCanh auth,
                                 Supplier<BigDecimal> billTotalSupplier,
                                 BooleanSupplier sessionChecker,
                                 Runnable onSummaryChanged,
                                 Consumer<String> statusConsumer,
                                 Consumer<String> infoConsumer) {
        super(new BorderLayout());
        this.service = service;
        this.auth = auth;
        this.billTotalSupplier = billTotalSupplier;
        this.sessionChecker = sessionChecker;
        this.onSummaryChanged = onSummaryChanged;
        this.statusConsumer = statusConsumer;
        this.infoConsumer = infoConsumer;

        setBackground(Color.WHITE);
        setMinimumSize(new Dimension(245, 200));

        paymentTable = table(new String[]{"Mã Phiếu", "Ngày Thu", "Số Tiền"}, new int[]{97, 95, 100});
        MauPanel input = new MauPanel(213, 296);
        JLabel title = label("Thanh Toán Hóa Đơn");
        title.setHorizontalAlignment(SwingConstants.CENTER);
        title.setBorder(new MatteBorder(1, 0, 1, 0, VIEN));
        input.place(title, 0, 0, 296, 25);
        input.place(label("Số phiếu:"), 2, 28, 76, 21);
        paymentCodeLabel = new JLabel("(Chưa lưu phiếu)");
        paymentCodeLabel.setFont(CHU.deriveFont(Font.BOLD));
        paymentCodeLabel.setForeground(new Color(0, 95, 175));
        input.place(paymentCodeLabel, 79, 28, 213, 21);

        payTypeCombo = combo("Tiền mặt");
        payTypeCombo.addItem("Chuyển khoản");
        payTypeCombo.addItem("Công nợ");
        input.place(label("Loại phiếu:"), 2, 49, 77, 23);
        input.place(payTypeCombo, 79, 49, 213, 23);

        paymentAmountField = number();
        paymentAmountField.setEditable(false);
        input.place(label("Số tiền:"), 2, 73, 77, 23);
        input.place(paymentAmountField, 79, 73, 213, 23);

        noteArea = new JTextArea();
        noteArea.setFont(CHU);
        noteArea.setLineWrap(true);
        noteArea.setWrapStyleWord(true);
        input.place(label("Ghi chú:"), 2, 112, 76, 42);
        input.place(new JScrollPane(noteArea), 79, 98, 213, 85);

        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        tools.setOpaque(false);
        addPaymentBtn = paymentButton("Thêm", "plus");
        savePaymentBtn = paymentButton("Lưu", "save");
        cancelPaymentEditBtn = paymentButton("Hủy", "cancel");
        voidPaymentBtn = paymentButton("Hủy Phiếu", "cancel");
        savePaymentBtn.setEnabled(false);
        cancelPaymentEditBtn.setEnabled(false);
        voidPaymentBtn.setEnabled(false);
        addPaymentBtn.addActionListener(e -> beginAddPayment());
        savePaymentBtn.addActionListener(e -> savePayment());
        cancelPaymentEditBtn.addActionListener(e -> cancelPaymentEdit());
        voidPaymentBtn.addActionListener(e -> voidSelectedPayment());
        tools.add(addPaymentBtn);
        tools.add(savePaymentBtn);
        tools.add(cancelPaymentEditBtn);
        tools.add(voidPaymentBtn);
        input.place(tools, 4, 191, 290, 22);
        add(input, BorderLayout.NORTH);

        paymentTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updatePaymentButtons();
        });
        add(scroll(paymentTable, false), BorderLayout.CENTER);
    }

    // Lấy thanh toán bảng
    JTable getPaymentTable() {
        return paymentTable;
    }

    // Lấy ghi chú nội dung chữ
    String getNoteText() {
        return noteArea.getText().trim();
    }

    // Tính toán đã thu tổng
    BigDecimal computePaidTotal() {
        BigDecimal paid = BigDecimal.ZERO;
        for (SupplierPayment p : payments) {
            if (p.isActive() && p.amount() != null) paid = paid.add(p.amount());
        }
        return paid;
    }

    // Xử lý sự kiện phiếu thu đã lưu
    void onReceiptSaved(String code) {
        this.savedReceiptCode = code;
        paymentCodeLabel.setText(code);
        reloadPayments();
        updatePaymentButtons();
    }

    // Xử lý begin thêm thanh toán
    private void beginAddPayment() {
        if (service == null || !NhapNhaCungCap.permitted(auth)) return;
        if (savedReceiptCode == null || savedReceiptCode.isBlank()) {
            infoConsumer.accept("Vui lòng bấm Lưu Tạm hoặc Nhập Kho trước khi tạo phiếu thanh toán.");
            return;
        }
        BigDecimal remaining = billTotalSupplier.get().subtract(computePaidTotal()).max(BigDecimal.ZERO);
        if (remaining.signum() <= 0) {
            infoConsumer.accept("Hóa đơn này đã thanh toán đủ.");
            return;
        }
        editingPayment = true;
        paymentAmountField.setEditable(true);
        paymentAmountField.setText(formatDecimal(remaining));
        paymentAmountField.requestFocusInWindow();
        paymentAmountField.selectAll();
        updatePaymentButtons();
    }

    // Hủy thanh toán sửa
    private void cancelPaymentEdit() {
        editingPayment = false;
        paymentAmountField.setEditable(false);
        paymentAmountField.setText("0");
        noteArea.setText("");
        updatePaymentButtons();
    }

    // Lưu thanh toán
    private void savePayment() {
        if (!editingPayment || service == null || savedReceiptCode == null) return;
        if (!sessionChecker.getAsBoolean()) return;
        BigDecimal amount;
        try {
            amount = parseDecimal(paymentAmountField.getText());
        } catch (NumberFormatException ex) {
            infoConsumer.accept("Số tiền thanh toán không hợp lệ.");
            return;
        }
        if (amount.signum() <= 0) {
            infoConsumer.accept("Số tiền thanh toán phải lớn hơn 0.");
            return;
        }
        String type = Objects.toString(payTypeCombo.getSelectedItem(), "Tiền mặt");
        String note = noteArea.getText().trim();
        savePaymentBtn.setEnabled(false);
        statusConsumer.accept("Đang lưu phiếu thanh toán...");
        new SwingWorker<KetQua<SupplierPayment>, Void>() {
            @Override protected KetQua<SupplierPayment> doInBackground() {
                return service.addPayment(savedReceiptCode, type, amount, note, auth);
            }

            @Override protected void done() {
                if (!sessionChecker.getAsBoolean()) return;
                try {
                    KetQua<SupplierPayment> res = get();
                    if (res.isFailure()) {
                        savePaymentBtn.setEnabled(true);
                        String msg = res.getError().orElseThrow().message();
                        statusConsumer.accept(msg);
                        infoConsumer.accept(msg);
                    } else {
                        SupplierPayment created = res.valueOrThrow();
                        cancelPaymentEdit();
                        statusConsumer.accept("Đã thanh toán: " + created.paymentCode());
                        reloadPayments();
                    }
                } catch (Exception ex) {
                    savePaymentBtn.setEnabled(true);
                    statusConsumer.accept("Lỗi lưu thanh toán.");
                    infoConsumer.accept("Không thể lưu thanh toán: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Hủy bỏ đang chọn thanh toán
    private void voidSelectedPayment() {
        int row = paymentTable.getSelectedRow();
        if (row < 0 || row >= payments.size() || service == null) return;
        if (!sessionChecker.getAsBoolean()) return;
        SupplierPayment selected = payments.get(row);
        if (!selected.isActive()) {
            infoConsumer.accept("Phiếu thanh toán này đã bị hủy trước đó.");
            return;
        }
        if (!GraphicsEnvironment.isHeadless()) {
            int ans = JOptionPane.showConfirmDialog(this,
                    "Hủy phiếu thanh toán " + selected.paymentCode() + " (" + MONEY_FMT.format(selected.amount()) + "đ)?",
                    "Xác nhận hủy phiếu", JOptionPane.YES_NO_OPTION);
            if (ans != JOptionPane.YES_OPTION) return;
        }
        voidPaymentBtn.setEnabled(false);
        statusConsumer.accept("Đang hủy phiếu thanh toán...");
        new SwingWorker<KetQua<Void>, Void>() {
            @Override protected KetQua<Void> doInBackground() {
                return service.cancelPayment(selected.id(), auth);
            }

            @Override protected void done() {
                if (!sessionChecker.getAsBoolean()) return;
                try {
                    KetQua<Void> res = get();
                    if (res.isFailure()) {
                        String msg = res.getError().orElseThrow().message();
                        statusConsumer.accept(msg);
                        infoConsumer.accept(msg);
                        updatePaymentButtons();
                    } else {
                        statusConsumer.accept("Đã hủy phiếu thanh toán: " + selected.paymentCode());
                        reloadPayments();
                    }
                } catch (Exception ex) {
                    statusConsumer.accept("Lỗi hủy phiếu thanh toán.");
                    infoConsumer.accept("Không thể hủy phiếu thanh toán: " + ex.getMessage());
                    updatePaymentButtons();
                }
            }
        }.execute();
    }

    // Tải lại thanh toán
    private void reloadPayments() {
        if (service == null || savedReceiptCode == null || savedReceiptCode.isBlank()) return;
        new SwingWorker<List<SupplierPayment>, Void>() {
            @Override protected List<SupplierPayment> doInBackground() {
                return service.payments(savedReceiptCode, auth);
            }

            @Override protected void done() {
                if (!sessionChecker.getAsBoolean()) return;
                try {
                    payments.clear();
                    payments.addAll(get());
                    redrawPaymentTable();
                    onSummaryChanged.run();
                    updatePaymentButtons();
                } catch (Exception ex) {
                    statusConsumer.accept("Không tải được dữ liệu thanh toán từ CSDL.");
                }
            }
        }.execute();
    }

    // Xử lý redraw thanh toán bảng
    private void redrawPaymentTable() {
        DefaultTableModel model = (DefaultTableModel) paymentTable.getModel();
        model.setRowCount(0);
        DateTimeFormatter payDateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        for (SupplierPayment p : payments) {
            String code = p.isActive() ? p.paymentCode() : p.paymentCode() + " (Hủy)";
            String date = p.paidAt() != null ? payDateFmt.format(p.paidAt()) : "";
            String amt = MONEY_FMT.format(p.amount()) + "đ";
            model.addRow(new Object[]{code, date, amt});
        }
    }

    // Cập nhật thanh toán các nút bấm
    private void updatePaymentButtons() {
        boolean canUse = service != null && NhapNhaCungCap.permitted(auth) && savedReceiptCode != null;
        addPaymentBtn.setEnabled(!editingPayment && service != null);
        savePaymentBtn.setEnabled(editingPayment && canUse);
        cancelPaymentEditBtn.setEnabled(editingPayment);
        int row = paymentTable.getSelectedRow();
        boolean activeSelected = row >= 0 && row < payments.size() && payments.get(row).isActive();
        voidPaymentBtn.setEnabled(!editingPayment && canUse && activeSelected);
    }
}
