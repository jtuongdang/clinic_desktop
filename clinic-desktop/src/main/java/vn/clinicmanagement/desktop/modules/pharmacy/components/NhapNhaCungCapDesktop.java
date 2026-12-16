package vn.clinicmanagement.desktop.modules.pharmacy.components;

import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.receive.NhapNhaCungCap;
import vn.clinicmanagement.application.inventory.receive.NhapNhaCungCap.*;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.print.pharmacy.PhieuNhapNhaCungCapInDesktop;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

import static vn.clinicmanagement.desktop.modules.pharmacy.components.NhapNhaCungCapUiHoTro.*;

/** Màn hình nhập nhà cung cấp kết nối CSDL (lưu tạm / nhập kho và cập nhật danh mục nhà cung cấp). */
public final class NhapNhaCungCapDesktop extends JPanel {
    private final NhapNhaCungCap service;
    private final Integer initialWarehouseId;
    private final Runnable onSaved;
    private final PhanQuyenNguCanh auth = KhamBenhPhienNguCanh.current();

    private final Map<String, JComponent> fields = new LinkedHashMap<>();
    private final List<ReceiptLine> lines = new ArrayList<>();
    private final JTable drugTable;
    private final NhapNhaCungCapThanhToanPanel paymentPanel;
    private final JButton saveDraft;
    private final JButton importStock;
    private final JButton printReceiptBtn;
    private PhieuNhapNhaCungCapInDesktop.ReceiptPrintData lastSavedPrintData;
    private JButton addLineBtn;
    private JButton removeLineBtn;
    private final JLabel totalBillLabel;
    private final JLabel paidBillLabel;
    private final JLabel debtBillLabel;
    private final JLabel statusLabel;
    private JTextField docDateField;
    private JTextField invoiceDateField;
    private JTextField expiryDayField;
    private JTextField expiryMonthField;
    private JTextField expiryYearField;
    private JPopupMenu supplierMenu;
    /** Nhận mục danh sách được chọn để nối màn hình danh mục. */
    private Consumer<String> supplierMenuListener;
    private final String headingTitle;
    private boolean saving;
    private boolean posted;
    private boolean reloadingCatalogs;
    private boolean suppressingComboEvents;

    public NhapNhaCungCapDesktop() {
        this(null, null, null);
    }

    public NhapNhaCungCapDesktop(NhapNhaCungCap service, Integer initialWarehouseId, Runnable onSaved) {
        this(service, initialWarehouseId, onSaved, "NHẬP TỪ NHÀ CUNG CẤP");
    }

    public NhapNhaCungCapDesktop(NhapNhaCungCap service, Integer initialWarehouseId, Runnable onSaved, String headingTitle) {
        super(new BorderLayout());
        this.service = service;
        this.initialWarehouseId = initialWarehouseId;
        this.onSaved = onSaved;
        this.headingTitle = headingTitle != null && !headingTitle.isBlank() ? headingTitle.toUpperCase(Locale.ROOT) : "NHẬP TỪ NHÀ CUNG CẤP";
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(1240, 680));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(buildHeading());
        top.add(buildDocumentFields());
        top.add(buildDrugFields());
        add(top, BorderLayout.NORTH);

        drugTable = table(new String[]{"STT", "Mã thuốc", "Tên thuốc", "Đơn Vị", "Số Lượng", "Giá Mua", "VAT(%)",
                        "Chiết Khấu(%)", "Giá Mua Thực", "Thành Tiền", "SĐK", "Số Lô", "Hạn Sử Dụng", "Giá Bán", "Giá Viện Phí", "Giá BHYT"},
                new int[]{43, 80, 186, 68, 69, 65, 57, 89, 87, 83, 46, 69, 91, 77, 89, 77});
        drugTable.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) loadSelectedRowToForm();
            }
        });

        statusLabel = new JLabel(" ");
        statusLabel.setFont(CHU);
        statusLabel.setForeground(new Color(0, 95, 175));

        paymentPanel = new NhapNhaCungCapThanhToanPanel(
                service, auth, this::computeBillTotal, this::sameSession,
                this::updateBillSummary, statusLabel::setText, this::showInfo);

        JScrollPane drugs = scroll(drugTable, true);
        JSplitPane body = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, drugs, paymentPanel);
        body.setBorder(new EmptyBorder(0, 4, 0, 2));
        body.setDividerSize(4);
        body.setResizeWeight(1);
        body.setContinuousLayout(true);
        add(body, BorderLayout.CENTER);
        body.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent event) {
                body.setDividerLocation(Math.max(360, body.getWidth() - 280));
            }
        });

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setPreferredSize(new Dimension(100, 57));
        footer.setBorder(new MatteBorder(1, 0, 0, 0, VIEN));
        JPanel totals = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 14));
        totals.setOpaque(false);
        JButton footerMenu = button("", "menu");
        NhaCungCapDanhMucHopThoai.connectSupplierMenu(footerMenu, supplierMenu);
        totals.add(footerMenu);
        totalBillLabel = amount(Color.RED);
        paidBillLabel = amount(Color.BLUE);
        debtBillLabel = amount(Color.RED);
        totals.add(label("Tổng hóa đơn:"));
        totals.add(totalBillLabel);
        totals.add(label("đã thanh toán:"));
        totals.add(paidBillLabel);
        totals.add(label("Còn nợ:"));
        totals.add(debtBillLabel);
        totals.add(statusLabel);
        footer.add(totals, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 10));
        actions.setOpaque(false);
        printReceiptBtn = button("In Phiếu", "save");
        printReceiptBtn.setEnabled(false);
        printReceiptBtn.addActionListener(e -> openPrintPreview());
        saveDraft = button("Lưu Tạm", "save");
        importStock = button("Nhập Kho", "check");
        saveDraft.addActionListener(e -> submitReceipt(false));
        importStock.addActionListener(e -> submitReceipt(true));
        actions.add(printReceiptBtn);
        actions.add(saveDraft);
        actions.add(importStock);
        footer.add(actions, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        wireLiveInteractions();
        loadCatalogs();
    }

    // Dựng heading
    private JPanel buildHeading() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setPreferredSize(new Dimension(1240, 44));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        p.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, VIEN), new EmptyBorder(4, 14, 4, 12)));
        JButton menu = button("", "menu");
        supplierMenu = NhaCungCapDanhMucHopThoai.buildSupplierMenu(this, () -> supplierMenuListener, this::openSupplierDirectoryDialog);
        NhaCungCapDanhMucHopThoai.connectSupplierMenu(menu, supplierMenu);
        p.add(menu, BorderLayout.WEST);
        JLabel title = label(headingTitle);
        title.setFont(CHU.deriveFont(Font.BOLD, 20));
        title.setForeground(new Color(157, 0, 0));
        p.add(title, BorderLayout.EAST);
        return p;
    }

    /** Đăng ký màn hình sẽ mở khi chọn danh sách thuốc hoặc nhà cung cấp. */
    public void setOnSupplierMenuListener(Consumer<String> listener) {
        supplierMenuListener = listener;
    }

    // Lấy hàm cung cấp dữ liệu menu
    public JPopupMenu getSupplierMenu() { return supplierMenu; }

    // Dựng document các ô nhập
    private JPanel buildDocumentFields() {
        MauPanel p = new MauPanel(88);
        p.setBorder(new MatteBorder(0, 0, 1, 0, VIEN));
        field(p, "Kho thuốc:", combo("Nhà thuốc"), 8, 6, 84, 230, 23);
        docDateField = text(today());
        field(p, "Ngày lập:", dateBox(docDateField), 332, 6, 82, 102, 23);
        invoiceDateField = text(today());
        field(p, "Ngày HĐ:", dateBox(invoiceDateField), 524, 6, 70, 97, 23);
        field(p, "Số HĐ:", text(""), 700, 6, 78, 91, 23);
        field(p, "Mã phiếu:", text(""), 876, 6, 72, 91, 23);
        field(p, "Tên NCC:", combo(""), 1045, 6, 80, 249, 23);
        field(p, "Địa chỉ:", text(""), 8, 32, 84, 230, 23);
        field(p, "Mã số thuế:", text(""), 332, 32, 82, 102, 23);
        field(p, "Nội dung:", text(""), 524, 32, 70, 97, 23);
        field(p, "Người lập:", text(NguoiDungPhien.getInstance().getFullName()), 700, 32, 78, 261, 23);
        field(p, "Người giao:", text(""), 1045, 32, 80, 249, 23);
        field(p, "Ngành khác:", combo(""), 8, 58, 84, 230, 23);
        return p;
    }

    // Dựng thuốc các ô nhập
    private JPanel buildDrugFields() {
        MauPanel p = new MauPanel(191);
        field(p, "Tên thuốc:", combo(""), 8, 10, 84, 414, 23);
        field(p, "Mã thuốc:", text(""), 514, 10, 86, 94, 23);
        field(p, "Nồng độ:", text(""), 701, 10, 77, 148, 23);
        field(p, "Hàm lượng:", text(""), 933, 10, 88, 83, 23);
        field(p, "Nước SX:", text(""), 1117, 10, 82, 228, 23);
        field(p, "Hãng SX:", text(""), 8, 36, 84, 250, 23);
        field(p, "Phòng lưu:", combo(""), 357, 36, 89, 177, 23);
        field(p, "ĐV nhập:", combo(""), 8, 61, 84, 90, 23);
        field(p, "SL nhập:", number(), 194, 61, 64, 85, 23);
        field(p, "Số lượng:", number(), 357, 61, 89, 85, 23);
        field(p, "Đơn vị tính:", text(""), 544, 61, 79, 85, 23);
        field(p, "Bảo quản:", text(""), 713, 61, 80, 166, 23);
        field(p, "Giá mua:", number(), 8, 86, 84, 90, 23);
        field(p, "%VAT:", number(), 194, 86, 64, 85, 23);
        JTextField discount = number();
        discount.setLayout(new BorderLayout());
        JLabel calculator = label("▦");
        calculator.setForeground(new Color(0, 140, 220));
        calculator.setBorder(new MatteBorder(0, 1, 0, 0, VIEN));
        discount.add(calculator, BorderLayout.EAST);
        field(p, "Chiết khấu:", discount, 357, 86, 89, 85, 23);
        field(p, "Giá thực:", number(), 544, 86, 79, 85, 23);
        field(p, "Thành tiền:", number(), 713, 86, 80, 86, 23);
        field(p, "QĐ thầu:", text(""), 8, 110, 84, 90, 23);
        field(p, "Giá thầu:", text(""), 194, 110, 64, 85, 23);
        field(p, "Nhóm thuốc:", text(""), 357, 110, 89, 85, 23);
        field(p, "Năm thầu:", text(""), 544, 110, 79, 85, 23);
        field(p, "Nhà NK:", text(""), 713, 110, 80, 166, 23);
        field(p, "Số ĐK:", text(""), 8, 134, 84, 90, 23);
        field(p, "Số lô:", text(""), 194, 134, 64, 85, 23);
        JPanel expiry = new JPanel(new GridLayout(1, 3, 1, 0));
        expiry.setOpaque(false);
        expiryDayField = text("");
        expiryMonthField = text("");
        expiryYearField = text("");
        expiry.add(expiryDayField);
        expiry.add(expiryMonthField);
        expiry.add(expiryYearField);
        field(p, "Hạn SD:", expiry, 357, 134, 89, 85, 23);
        field(p, "Giá bán:", number(), 544, 134, 79, 85, 23);
        field(p, "Hết hạn thầu:", text(""), 713, 134, 80, 166, 23);
        field(p, "Giá BHYT:", number(), 8, 159, 84, 90, 23);
        field(p, "Giá VP:", number(), 194, 159, 64, 85, 23);
        field(p, "Giá DV:", number(), 357, 159, 89, 85, 23);
        field(p, "Giá NNN:", number(), 544, 159, 79, 85, 23);
        JTextField inactive = text("");
        inactive.setEnabled(false);
        inactive.setBackground(new Color(209, 209, 209));
        p.place(inactive, 713, 159, 166, 22);

        addLineBtn = new JButton("Thêm Dòng (Ctrl+A)");
        addLineBtn.setFont(CHU);
        addLineBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addLineBtn.addActionListener(e -> addOrUpdateLine());
        p.place(addLineBtn, 900, 158, 160, 25);

        removeLineBtn = new JButton("Xóa Dòng");
        removeLineBtn.setFont(CHU);
        removeLineBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        removeLineBtn.addActionListener(e -> removeSelectedLine());
        p.place(removeLineBtn, 1068, 158, 105, 25);

        JButton addNccBtn = new JButton("+ Nhà Cung Cấp");
        addNccBtn.setFont(CHU);
        addNccBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addNccBtn.addActionListener(e -> openSupplierDirectoryDialog());
        p.place(addNccBtn, 1180, 158, 135, 25);
        return p;
    }

    // Kết nối live interactions
    private void wireLiveInteractions() {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ctrl A"), "addLine");
        getActionMap().put("addLine", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { addOrUpdateLine(); }
        });
        comboBox("Tên NCC:").addActionListener(e -> {
            if (suppressingComboEvents) return;
            Object sel = comboBox("Tên NCC:").getSelectedItem();
            if (sel instanceof Supplier s) {
                setText("Địa chỉ:", s.address());
                setText("Mã số thuế:", s.taxCode());
            }
        });
        comboBox("Tên thuốc:").addActionListener(e -> {
            if (suppressingComboEvents) return;
            Object sel = comboBox("Tên thuốc:").getSelectedItem();
            if (sel instanceof DrugOption d) {
                setText("Mã thuốc:", d.code());
                setText("Nồng độ:", d.concentration());
                setText("Hàm lượng:", d.strength());
                setText("Nước SX:", d.country());
                setText("Hãng SX:", d.maker());
                setText("Đơn vị tính:", d.unit());
                setText("Nhóm thuốc:", d.group());
                setText("Số ĐK:", d.registration());
                populateIntakeUnits(d, null);
                setText("Giá mua:", formatDecimal(d.defaultCost()));
                setText("Giá bán:", formatDecimal(d.defaultPrice()));
                setText("SL nhập:", "1");
                syncBaseQuantityFromEntry();
                recalculateLineTotals();
            }
        });
        comboBox("ĐV nhập:").addActionListener(e -> {
            if (suppressingComboEvents) return;
            Object drugSel = comboBox("Tên thuốc:").getSelectedItem();
            if (drugSel instanceof DrugOption d) {
                UnitOption u = selectedUnitOption(d);
                setText("Giá mua:", formatDecimal(d.defaultCost().multiply(u.ratio())));
                syncBaseQuantityFromEntry();
                recalculateLineTotals();
            }
        });
        textField("SL nhập:").getDocument().addDocumentListener(docListener(() -> {
            syncBaseQuantityFromEntry();
            recalculateLineTotals();
        }));
        for (String key : List.of("Giá mua:", "%VAT:", "Chiết khấu:")) {
            textField(key).getDocument().addDocumentListener(docListener(this::recalculateLineTotals));
        }
        textField("Số lượng:").setEditable(false);
        textField("Đơn vị tính:").setEditable(false);
        textField("Giá thực:").setEditable(false);
        textField("Thành tiền:").setEditable(false);
        textField("Người lập:").setEditable(false);
    }

    // Tải catalogs
    private void loadCatalogs() {
        boolean hasService = service != null && NhapNhaCungCap.permitted(auth);
        saveDraft.setEnabled(hasService);
        importStock.setEnabled(hasService);
        if (!hasService) {
            statusLabel.setText(service == null ? "Chưa kết nối CSDL nhập kho." : "Cần tài khoản có quyền kho.");
            return;
        }
        reloadingCatalogs = true;
        statusLabel.setText("Đang tải danh mục kho / NCC / thuốc...");
        new SwingWorker<Object[], Void>() {
            @Override protected Object[] doInBackground() {
                return new Object[]{service.warehouses(auth), service.suppliers(auth), service.drugs(auth)};
            }

            @Override protected void done() {
                reloadingCatalogs = false;
                if (!sameSession()) return;
                try {
                    Object[] res = get();
                    @SuppressWarnings("unchecked") List<Warehouse> wh = (List<Warehouse>) res[0];
                    @SuppressWarnings("unchecked") List<Supplier> sup = (List<Supplier>) res[1];
                    @SuppressWarnings("unchecked") List<DrugOption> dr = (List<DrugOption>) res[2];
                    comboBox("Kho thuốc:").setModel(new DefaultComboBoxModel<>(wh.toArray()));
                    if (initialWarehouseId != null) {
                        wh.stream().filter(w -> w.id() == initialWarehouseId).findFirst()
                                .ifPresent(w -> comboBox("Kho thuốc:").setSelectedItem(w));
                    }
                    reloadSupplierCombo(sup, null);
                    comboBox("Tên thuốc:").setModel(new DefaultComboBoxModel<>(dr.toArray()));
                    if (comboBox("Tên thuốc:").getItemCount() > 0) {
                        comboBox("Tên thuốc:").setSelectedIndex(0);
                    }
                    statusLabel.setText(sup.isEmpty()
                            ? "Chưa có Nhà Cung Cấp trong CSDL — bấm '+ Nhà Cung Cấp' để tạo."
                            : "Sẵn sàng nhập kho.");
                } catch (Exception ex) {
                    statusLabel.setText("Lỗi tải danh mục nhập kho.");
                }
            }
        }.execute();
    }

    /** Nạp lại danh mục thuốc và nhà cung cấp khi quay lại từ màn hình danh mục mà không mất dữ liệu đang nhập. */
    public void refreshCatalogsPreservingSelection() {
        if (service == null || !NhapNhaCungCap.permitted(auth) || saving || reloadingCatalogs) return;
        reloadingCatalogs = true;
        Integer selectedSupplierId = comboBox("Tên NCC:").getSelectedItem() instanceof Supplier s ? s.id() : null;
        Integer selectedDrugId = comboBox("Tên thuốc:").getSelectedItem() instanceof DrugOption d ? d.id() : null;
        new SwingWorker<Object[], Void>() {
            @Override protected Object[] doInBackground() {
                return new Object[]{service.suppliers(auth), service.drugs(auth)};
            }

            @Override protected void done() {
                reloadingCatalogs = false;
                if (!sameSession()) return;
                try {
                    Object[] res = get();
                    @SuppressWarnings("unchecked") List<Supplier> sup = (List<Supplier>) res[0];
                    @SuppressWarnings("unchecked") List<DrugOption> dr = (List<DrugOption>) res[1];
                    suppressingComboEvents = true;
                    try {
                        JComboBox<Object> supplierBox = comboBox("Tên NCC:");
                        supplierBox.setModel(new DefaultComboBoxModel<>(sup.toArray()));
                        if (selectedSupplierId != null) {
                            sup.stream().filter(s -> s.id() == selectedSupplierId).findFirst().ifPresent(supplierBox::setSelectedItem);
                        } else if (!sup.isEmpty()) {
                            supplierBox.setSelectedIndex(0);
                        }
                        if (supplierBox.getSelectedItem() instanceof Supplier s) {
                            setText("Địa chỉ:", s.address());
                            setText("Mã số thuế:", s.taxCode());
                        }

                        JComboBox<Object> drugBox = comboBox("Tên thuốc:");
                        drugBox.setModel(new DefaultComboBoxModel<>(dr.toArray()));
                        DrugOption matched = null;
                        if (selectedDrugId != null) {
                            for (DrugOption item : dr) {
                                if (item.id() == selectedDrugId) {
                                    matched = item;
                                    break;
                                }
                            }
                        }
                        if (matched != null) {
                            drugBox.setSelectedItem(matched);
                        } else if (!dr.isEmpty()) {
                            drugBox.setSelectedIndex(0);
                        }
                    } finally {
                        suppressingComboEvents = false;
                    }
                } catch (Exception ignored) {
                    // Giữ nguyên danh mục hiện có nếu tải nền gặp lỗi tạm thời.
                }
            }
        }.execute();
    }

    // Tải lại hàm cung cấp dữ liệu hộp chọn
    private void reloadSupplierCombo(List<Supplier> suppliers, Integer selectId) {
        JComboBox<Object> box = comboBox("Tên NCC:");
        box.setModel(new DefaultComboBoxModel<>(suppliers.toArray()));
        if (selectId != null) {
            suppliers.stream().filter(s -> s.id() == selectId).findFirst().ifPresent(box::setSelectedItem);
        } else if (!suppliers.isEmpty()) {
            box.setSelectedIndex(0);
        }
    }

    // Đổ dữ liệu vào intake units
    private void populateIntakeUnits(DrugOption d, String selectUnit) {
        JComboBox<Object> unitBox = comboBox("ĐV nhập:");
        boolean prev = suppressingComboEvents;
        suppressingComboEvents = true;
        try {
            List<UnitOption> units = d.availableUnits();
            unitBox.setModel(new DefaultComboBoxModel<>(units.toArray()));
            if (selectUnit != null && !selectUnit.isBlank()) {
                for (int i = 0; i < units.size(); i++) {
                    if (units.get(i).unit().equalsIgnoreCase(selectUnit)) {
                        unitBox.setSelectedIndex(i);
                        return;
                    }
                }
            }
            if (unitBox.getItemCount() > 0) unitBox.setSelectedIndex(0);
        } finally {
            suppressingComboEvents = prev;
        }
    }

    // Xử lý đang chọn đơn vị tính tùy chọn
    private UnitOption selectedUnitOption(DrugOption d) {
        Object sel = comboBox("ĐV nhập:").getSelectedItem();
        if (sel instanceof UnitOption u) return u;
        return new UnitOption(d.unit(), BigDecimal.ONE, d.defaultPrice(), true);
    }

    // Đồng bộ base số lượng từ entry
    private void syncBaseQuantityFromEntry() {
        Object drugSel = comboBox("Tên thuốc:").getSelectedItem();
        BigDecimal ratio = drugSel instanceof DrugOption d ? selectedUnitOption(d).ratio() : BigDecimal.ONE;
        try {
            BigDecimal entryQty = parseDecimal(textField("SL nhập:").getText());
            String formatted = formatDecimal(entryQty.multiply(ratio));
            if (!Objects.equals(textField("Số lượng:").getText(), formatted)) {
                textField("Số lượng:").setText(formatted);
            }
        } catch (NumberFormatException ignored) {
            if (!Objects.equals(textField("Số lượng:").getText(), "0")) {
                textField("Số lượng:").setText("0");
            }
        }
    }

    // Tính lại dòng totals
    private void recalculateLineTotals() {
        try {
            BigDecimal qty = parseDecimal(textField("SL nhập:").getText());
            BigDecimal cost = parseDecimal(textField("Giá mua:").getText());
            BigDecimal vat = parseDecimal(textField("%VAT:").getText());
            BigDecimal disc = parseDecimal(textField("Chiết khấu:").getText());
            ReceiptLine preview = new ReceiptLine(1, "", "", "", "L", LocalDate.now().plusDays(1),
                    qty, cost, vat, disc, BigDecimal.ZERO);
            setText("Giá thực:", formatDecimal(preview.realUnitCost()));
            setText("Thành tiền:", formatDecimal(preview.amount()));
        } catch (NumberFormatException ignored) {
            setText("Giá thực:", "0");
            setText("Thành tiền:", "0");
        }
    }

    // Thêm hoặc cập nhật dòng
    private void addOrUpdateLine() {
        if (saving || posted) return;
        Object sel = comboBox("Tên thuốc:").getSelectedItem();
        if (!(sel instanceof DrugOption drug)) {
            showInfo("Vui lòng chọn thuốc từ danh mục.");
            return;
        }
        String batch = textField("Số lô:").getText().trim();
        if (batch.isEmpty()) {
            showInfo("Vui lòng nhập Số lô.");
            textField("Số lô:").requestFocusInWindow();
            return;
        }
        LocalDate expiry;
        try {
            expiry = parseExpiry();
        } catch (IllegalArgumentException ex) {
            showInfo(ex.getMessage());
            return;
        }
        BigDecimal qty, cost, vat, disc, sell;
        try {
            qty = parseDecimal(textField("SL nhập:").getText());
            cost = parseDecimal(textField("Giá mua:").getText());
            vat = parseDecimal(textField("%VAT:").getText());
            disc = parseDecimal(textField("Chiết khấu:").getText());
            sell = parseDecimal(textField("Giá bán:").getText());
        } catch (NumberFormatException ex) {
            showInfo("Số lượng, giá hoặc VAT/chiết khấu không hợp lệ.");
            return;
        }
        if (qty.signum() <= 0) {
            showInfo("Số lượng phải lớn hơn 0.");
            return;
        }
        UnitOption unitOpt = selectedUnitOption(drug);
        ReceiptLine line = new ReceiptLine(drug.id(), drug.code(), drug.name(), unitOpt.unit(),
                batch, expiry, qty, cost, vat, disc, sell, unitOpt.ratio());
        int idx = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).itemId() == drug.id() && lines.get(i).batch().equalsIgnoreCase(batch)) {
                idx = i;
                break;
            }
        }
        if (idx >= 0) lines.set(idx, line);
        else lines.add(line);
        redrawDrugTable();
        clearDrugEntryInputs();
    }

    // Tải đang chọn dòng đến biểu mẫu
    private void loadSelectedRowToForm() {
        int row = drugTable.getSelectedRow();
        if (row < 0 || row >= lines.size() || saving || posted) return;
        ReceiptLine l = lines.get(row);
        JComboBox<Object> box = comboBox("Tên thuốc:");
        DrugOption matched = null;
        for (int i = 0; i < box.getItemCount(); i++) {
            if (box.getItemAt(i) instanceof DrugOption d && d.id() == l.itemId()) {
                box.setSelectedIndex(i);
                matched = d;
                break;
            }
        }
        if (matched != null) populateIntakeUnits(matched, l.unit());
        setText("Số lô:", l.batch());
        expiryDayField.setText(String.format("%02d", l.expiry().getDayOfMonth()));
        expiryMonthField.setText(String.format("%02d", l.expiry().getMonthValue()));
        expiryYearField.setText(String.valueOf(l.expiry().getYear()));
        setText("SL nhập:", formatDecimal(l.quantity()));
        syncBaseQuantityFromEntry();
        setText("Giá mua:", formatDecimal(l.unitCost()));
        setText("%VAT:", formatDecimal(l.vatPercent()));
        setText("Chiết khấu:", formatDecimal(l.discountPercent()));
        setText("Giá bán:", formatDecimal(l.sellPrice()));
        recalculateLineTotals();
    }

    // Xóa đang chọn dòng
    private void removeSelectedLine() {
        int row = drugTable.getSelectedRow();
        if (row < 0 || row >= lines.size() || saving || posted) return;
        lines.remove(row);
        redrawDrugTable();
    }

    // Xóa trắng thuốc entry các ô nhập
    private void clearDrugEntryInputs() {
        setText("Số lô:", "");
        expiryDayField.setText("");
        expiryMonthField.setText("");
        expiryYearField.setText("");
        setText("SL nhập:", "0");
        setText("Số lượng:", "0");
        setText("Giá thực:", "0");
        setText("Thành tiền:", "0");
    }

    // Xử lý redraw thuốc bảng
    private void redrawDrugTable() {
        DefaultTableModel model = (DefaultTableModel) drugTable.getModel();
        model.setRowCount(0);
        for (int i = 0; i < lines.size(); i++) {
            ReceiptLine l = lines.get(i);
            model.addRow(new Object[]{
                    i + 1, l.itemCode(), l.itemName(), l.unit(),
                    formatDecimal(l.quantity()), formatDecimal(l.unitCost()),
                    formatDecimal(l.vatPercent()), formatDecimal(l.discountPercent()),
                    formatDecimal(l.realUnitCost()), MONEY_FMT.format(l.amount()),
                    textField("Số ĐK:").getText(), l.batch(), DATE_FMT.format(l.expiry()),
                    formatDecimal(l.sellPrice()), formatDecimal(l.sellPrice()), formatDecimal(l.sellPrice())
            });
        }
        updateBillSummary();
    }

    // Tính toán tính tiền tổng
    private BigDecimal computeBillTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (ReceiptLine l : lines) total = total.add(l.amount());
        return total;
    }

    // Cập nhật tính tiền tóm tắt
    private void updateBillSummary() {
        BigDecimal total = computeBillTotal();
        BigDecimal paid = paymentPanel.computePaidTotal();
        BigDecimal debt = total.subtract(paid).max(BigDecimal.ZERO);
        totalBillLabel.setText(MONEY_FMT.format(total) + "đ");
        paidBillLabel.setText(MONEY_FMT.format(paid) + "đ");
        debtBillLabel.setText(MONEY_FMT.format(debt) + "đ");
    }

    // Gửi phiếu thu
    private void submitReceipt(boolean postStock) {
        if (saving || posted || service == null) return;
        if (!sameSession()) return;
        if (!(comboBox("Kho thuốc:").getSelectedItem() instanceof Warehouse wh)) {
            showInfo("Vui lòng chọn Kho thuốc.");
            return;
        }
        if (!(comboBox("Tên NCC:").getSelectedItem() instanceof Supplier sup)) {
            showInfo("Vui lòng chọn hoặc tạo Nhà cung cấp trước.");
            openSupplierDirectoryDialog();
            return;
        }
        if (lines.isEmpty()) {
            showInfo("Vui lòng thêm ít nhất 1 dòng thuốc vào bảng trước khi lưu.");
            return;
        }
        LocalDate docDate, invDate;
        try {
            docDate = LocalDate.parse(docDateField.getText().trim(), DATE_FMT);
            invDate = LocalDate.parse(invoiceDateField.getText().trim(), DATE_FMT);
        } catch (DateTimeException ex) {
            showInfo("Ngày lập / Ngày HĐ phải có dạng dd/MM/yyyy.");
            return;
        }

        String note = textField("Nội dung:").getText().trim();
        String payNote = paymentPanel.getNoteText();
        if (!payNote.isEmpty()) {
            note = note.isEmpty() ? payNote : note + " - " + payNote;
        }
        DraftReceipt draft = new DraftReceipt(
                textField("Mã phiếu:").getText().trim(),
                wh.id(), sup.id(), docDate, invDate,
                textField("Số HĐ:").getText().trim(),
                textField("Người giao:").getText().trim(),
                note, lines, postStock);
        try {
            draft.validate();
        } catch (IllegalArgumentException ex) {
            showInfo(ex.getMessage());
            return;
        }

        saving = true;
        setActionsEnabled(false);
        statusLabel.setText(postStock ? "Đang nhập kho..." : "Đang lưu tạm...");
        new SwingWorker<KetQua<String>, Void>() {
            @Override protected KetQua<String> doInBackground() {
                return service.save(draft, auth);
            }

            @Override protected void done() {
                saving = false;
                try {
                    KetQua<String> result = get();
                    if (result.isFailure()) {
                        statusLabel.setText(result.getError().orElseThrow().message());
                        setActionsEnabled(true);
                        showInfo(result.getError().orElseThrow().message());
                    } else {
                        String code = result.valueOrThrow();
                        setText("Mã phiếu:", code);
                        posted = postStock;
                        setActionsEnabled(!posted);
                        lastSavedPrintData = buildPrintData(code, wh, sup, docDate, invDate, draft);
                        printReceiptBtn.setEnabled(true);
                        statusLabel.setText((postStock ? "Đã nhập kho: " : "Đã lưu tạm: ") + code);
                        paymentPanel.onReceiptSaved(code);
                        if (onSaved != null) onSaved.run();
                        if (!GraphicsEnvironment.isHeadless()) {
                            if (postStock) {
                                PhieuNhapNhaCungCapInDesktop.showPreviewDialog(NhapNhaCungCapDesktop.this, lastSavedPrintData);
                            } else {
                                JOptionPane.showMessageDialog(NhapNhaCungCapDesktop.this,
                                        "Đã lưu tạm phiếu nhập!\nMã phiếu: " + code,
                                        "Nhập Từ Nhà Cung Cấp", JOptionPane.INFORMATION_MESSAGE);
                            }
                        }
                    }
                } catch (Exception ex) {
                    setActionsEnabled(true);
                    statusLabel.setText("Lỗi khi lưu phiếu nhập kho.");
                    showInfo("Không thể lưu phiếu nhập kho: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Mở in xem trước
    private void openPrintPreview() {
        if (lastSavedPrintData == null) {
            showInfo("Vui lòng Lưu Tạm hoặc Nhập Kho trước khi in phiếu.");
            return;
        }
        PhieuNhapNhaCungCapInDesktop.showPreviewDialog(this, lastSavedPrintData);
    }

    // Dựng in dữ liệu
    private PhieuNhapNhaCungCapInDesktop.ReceiptPrintData buildPrintData(
            String code, Warehouse wh, Supplier sup, LocalDate docDate, LocalDate invDate, DraftReceipt draft) {
        Map<Integer, String> originByItemId = new HashMap<>();
        JComboBox<Object> drugBox = comboBox("Tên thuốc:");
        for (int i = 0; i < drugBox.getItemCount(); i++) {
            if (drugBox.getItemAt(i) instanceof DrugOption d) {
                originByItemId.put(d.id(), d.country() != null ? d.country() : "");
            }
        }
        List<PhieuNhapNhaCungCapInDesktop.LineData> printLines = new ArrayList<>();
        for (ReceiptLine l : draft.lines()) {
            printLines.add(new PhieuNhapNhaCungCapInDesktop.LineData(
                    l.itemName(), l.unit(), originByItemId.getOrDefault(l.itemId(), ""),
                    l.batch(), l.expiry(), l.quantity(), l.realUnitCost(), l.amount()));
        }
        return new PhieuNhapNhaCungCapInDesktop.ReceiptPrintData(
                wh != null ? wh.name() : "NHÀ THUỐC", code, docDate,
                sup != null ? sup.name() : "", draft.invoiceNumber(), invDate,
                textField("Người lập:").getText().trim(), printLines, draft.total());
    }

    /** Mở hộp thoại xem và thêm nhanh Nhà Cung Cấp vào CSDL. */
    public void openSupplierDirectoryDialog() {
        NhaCungCapDanhMucHopThoai.showDialog(this, service, auth, this::reloadSupplierCombo);
    }

    // Phân tích hạn sử dụng
    private LocalDate parseExpiry() {
        String d = expiryDayField.getText().trim();
        String m = expiryMonthField.getText().trim();
        String y = expiryYearField.getText().trim();
        if (d.isEmpty() || m.isEmpty() || y.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ Hạn sử dụng (Ngày / Tháng / Năm).");
        }
        try {
            if (d.length() == 1) d = "0" + d;
            if (m.length() == 1) m = "0" + m;
            if (y.length() == 2) y = "20" + y;
            return LocalDate.parse(d + "/" + m + "/" + y, DATE_FMT);
        } catch (DateTimeException ex) {
            throw new IllegalArgumentException("Hạn sử dụng không hợp lệ (nhập dd / MM / yyyy).");
        }
    }

    // Gán các thao tác cho phép thao tác
    private void setActionsEnabled(boolean enabled) {
        saveDraft.setEnabled(enabled && service != null);
        importStock.setEnabled(enabled && service != null);
        if (addLineBtn != null) addLineBtn.setEnabled(enabled);
        if (removeLineBtn != null) removeLineBtn.setEnabled(enabled);
    }

    // Xử lý same phiên làm việc
    private boolean sameSession() {
        if (auth != null && auth.equals(KhamBenhPhienNguCanh.current())) return true;
        showInfo("Phiên làm việc đã thay đổi. Vui lòng mở lại màn hình.");
        return false;
    }

    // Xử lý hộp chọn hộp
    @SuppressWarnings("unchecked")
    private JComboBox<Object> comboBox(String key) { return (JComboBox<Object>) fields.get(key); }
    // Xử lý chuỗi hiển thị ô nhập
    private JTextField textField(String key) { return (JTextField) fields.get(key); }
    // Gán nội dung chữ
    private void setText(String key, String value) { textField(key).setText(Objects.toString(value, "")); }

    // Hiển thị thông tin
    private void showInfo(String msg) {
        if (!GraphicsEnvironment.isHeadless()) {
            JOptionPane.showMessageDialog(this, msg, "Nhập Từ Nhà Cung Cấp", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    /** Đặt nhãn và ô nhập theo tọa độ tham chiếu, co giãn chiều ngang cùng cửa sổ. */
    private void field(MauPanel p, String name, JComponent control, int x, int y, int labelWidth, int width, int height) {
        p.place(label(name), x, y, labelWidth, height);
        p.place(control, x + labelWidth, y, width, height);
        fields.put(name, control);
    }

    // Lấy thuốc bảng
    public JTable getDrugTable() { return drugTable; }
    // Lấy thanh toán bảng
    public JTable getPaymentTable() { return paymentPanel.getPaymentTable(); }
}
