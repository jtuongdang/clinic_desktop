package vn.clinicmanagement.desktop.modules.paraclinical;

import vn.clinicmanagement.application.cls.record.LuuKetQuaXetNghiemHandler;

import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.XetNghiemKetQuaMatHangDauVao;
import vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaBienNhan;
import vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaCommand;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.service.ThietLapThucHienDichVu;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.font.TextAttribute;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Hộp thoại Nhập Kết Quả Cận Lâm Sàng & Kết Luận Chuyên Khoa.
 * Giao diện kết hợp đồng bộ giữa "Tùy Chọn Báo Cáo" (nền sáng xám nhạt #F5F5F5, tiêu đề đỏ đậm,
 * khung nhóm TitledBorder mảnh, liên kết thao tác nhanh màu xanh gạch chân, nút phẳng sắc nét không dùng icon emoji)
 * và "Đón Tiếp" (bảng lưới chuẩn y tế kẻ ô toàn khung, hàng gọn 22px, ô nhập viền mảnh rõ nét).
 */
public class CanLamSangKetQuaNhapLieuHopThoai extends JDialog {

    private static final Color BG_DIALOG = new Color(245, 245, 245);
    private static final Color BORDER_GROUP = new Color(195, 198, 204);
    private static final Color BORDER_INPUT = new Color(175, 182, 190);
    private static final Color GRID_COLOR = new Color(225, 230, 235);
    private static final Color HEADER_BG = new Color(242, 245, 249);
    private static final Color SELECT_BG = new Color(210, 232, 252);
    private static final Color TITLE_RED = new Color(180, 0, 0);
    private static final Color LINK_BLUE = new Color(0, 78, 178);

    private final int orderId;
    private final String patientName;
    private final String serviceName;
    private final CanLamSangGhepNoiGoc.Services services;
    private final Runnable onSavedCallback;

    private DefaultTableModel tableModel;
    private JTable table;
    private JTextArea txtSummary;
    private JTextArea txtConclusion;
    private JButton btnSave;
    private JButton btnCancel;
    private JButton btnAddRow;
    private JButton btnDeleteRow;
    private final List<JLabel> presetLinks = new ArrayList<>();
    private boolean readOnlyMode = false;
    private ThietLapThucHienDichVu executionSettings = ThietLapThucHienDichVu.MAC_DINH;
    private String existingImageAttachments = "";
    private final UUID consumptionOperationKey = UUID.randomUUID();

    public CanLamSangKetQuaNhapLieuHopThoai(int orderId, String patientName, String serviceName,
                                            CanLamSangGhepNoiGoc.Services services) {
        this(null, orderId, patientName, serviceName, services, null);
    }

    public CanLamSangKetQuaNhapLieuHopThoai(Window owner, int orderId, String patientName, String serviceName,
                                            CanLamSangGhepNoiGoc.Services services, Runnable onSavedCallback) {
        super(owner, "EHC - Nhập Kết Quả Cận Lâm Sàng (CLS-" + orderId + ")", ModalityType.MODELESS);
        this.orderId = orderId;
        this.patientName = patientName != null ? patientName : "Bệnh nhân";
        this.serviceName = serviceName != null ? serviceName : "Dịch vụ cận lâm sàng";
        this.services = services != null ? services : CanLamSangGhepNoiGoc.createDefault();
        this.onSavedCallback = onSavedCallback;

        initUI();
    }

    private void initUI() {
        setSize(840, 580);
        setMinimumSize(new Dimension(760, 520));
        setLocationRelativeTo(getOwner());
        setLayout(new BorderLayout(0, 4));
        getContentPane().setBackground(BG_DIALOG);

        // --- 1. ĐẦU TRANG: TIÊU ĐỀ ĐỎ ĐẬM CHUẨN "TÙY CHỌN BÁO CÁO" + DÒNG THÔNG TIN ĐÓN TIẾP ---
        JPanel headerPanel = new JPanel(new BorderLayout(0, 4));
        headerPanel.setOpaque(false);
        headerPanel.setBorder(new EmptyBorder(8, 12, 2, 12));

        JLabel lblTitle = new JLabel("NHẬP KẾT QUẢ CẬN LÂM SÀNG");
        lblTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        lblTitle.setForeground(TITLE_RED);

        JPanel infoStrip = new JPanel(new GridBagLayout());
        infoStrip.setBackground(Color.WHITE);
        infoStrip.setBorder(new CompoundBorder(
                new LineBorder(BORDER_GROUP, 1),
                new EmptyBorder(5, 10, 5, 10)));
        GridBagConstraints ig = new GridBagConstraints();
        ig.insets = new Insets(1, 0, 1, 16);
        ig.anchor = GridBagConstraints.WEST;

        ig.gridx = 0; ig.gridy = 0;
        infoStrip.add(metaPair("Mã chỉ định:", "CLS-" + orderId, TITLE_RED), ig);
        ig.gridx = 1;
        infoStrip.add(metaPair("Người bệnh:", patientName.toUpperCase(), new Color(20, 30, 45)), ig);
        ig.gridx = 2; ig.weightx = 1.0; ig.fill = GridBagConstraints.HORIZONTAL; ig.insets = new Insets(1, 0, 1, 0);
        infoStrip.add(metaPair("Dịch vụ:", serviceName, new Color(16, 72, 135)), ig);

        headerPanel.add(lblTitle, BorderLayout.NORTH);
        headerPanel.add(infoStrip, BorderLayout.CENTER);
        add(headerPanel, BorderLayout.NORTH);

        // --- 2. THÂN GIỮA: 2 KHUNG NHÓM TITLED BORDER MẢNH ĐỒNG BỘ ---
        JPanel body = new JPanel(new BorderLayout(0, 6));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(2, 10, 4, 10));

        body.add(buildIndicesGroupPanel(), BorderLayout.CENTER);
        body.add(buildConclusionGroupPanel(), BorderLayout.SOUTH);
        add(body, BorderLayout.CENTER);

        // --- 3. CHÂN TRANG: NÚT PHẲNG SẮC NÉT KHÔNG DÙNG ICON EMOJI ---
        add(buildFooterPanel(), BorderLayout.SOUTH);

        loadExistingFromRepository();
    }

    private JPanel buildIndicesGroupPanel() {
        JPanel group = new JPanel(new BorderLayout(0, 5));
        group.setOpaque(false);
        group.setBorder( createGroupBorder("Chi tiết các chỉ số đo nghiệm") );

        // Thanh liên kết nạp mẫu nhanh (bên trái) + nút dòng (bên phải) — không dùng bất kỳ icon nào
        JPanel topBar = new JPanel(new BorderLayout(8, 0));
        topBar.setOpaque(false);
        topBar.setBorder(new EmptyBorder(0, 4, 2, 4));

        JPanel quickLinks = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 2));
        quickLinks.setOpaque(false);
        JLabel lblQuick = new JLabel("Mẫu kết quả nhanh:");
        lblQuick.setFont(UngDungPhongChu.BODY);
        lblQuick.setForeground(new Color(70, 75, 85));
        quickLinks.add(lblQuick);
        quickLinks.add(createActionLink("Mức bình thường", () -> applyQuickPreset(0)));
        quickLinks.add(createActionLink("Bất thường nhẹ", () -> applyQuickPreset(1)));
        quickLinks.add(createActionLink("Bất thường nặng", () -> applyQuickPreset(2)));

        JPanel rowButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        rowButtons.setOpaque(false);
        btnAddRow = createFlatButton("Thêm chỉ số", new Color(25, 35, 45), false);
        btnAddRow.addActionListener(e -> tableModel.addRow(new Object[]{"", "", "", "", "Bình thường"}));

        btnDeleteRow = createFlatButton("Xóa chỉ số", new Color(155, 30, 25), false);
        btnDeleteRow.addActionListener(e -> {
            int selected = table.getSelectedRow();
            if (selected >= 0 && selected < tableModel.getRowCount()) {
                tableModel.removeRow(selected);
            } else if (tableModel.getRowCount() > 0) {
                tableModel.removeRow(tableModel.getRowCount() - 1);
            }
        });
        rowButtons.add(btnAddRow);
        rowButtons.add(btnDeleteRow);

        topBar.add(quickLinks, BorderLayout.WEST);
        topBar.add(rowButtons, BorderLayout.EAST);
        group.add(topBar, BorderLayout.NORTH);

        // Bảng chỉ số kiểu lưới y tế Đón Tiếp (kẻ ô toàn khung, hàng 22px, không lệch pha)
        String[] cols = {"Tên Chỉ Số", "Kết Quả", "Khoảng Tham Chiếu", "Đơn Vị", "Đánh Giá"};
        tableModel = new DefaultTableModel(cols, 0);

        table = new JTable(tableModel) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int rh = getRowHeight();
                int usedH = getRowCount() * rh;
                int viewH = getHeight();
                if (usedH < viewH) {
                    g.setColor(GRID_COLOR);
                    for (int y = usedH; y < viewH; y += rh) {
                        g.drawLine(0, y, getWidth(), y);
                    }
                    int x = 0;
                    for (int c = 0; c < getColumnCount(); c++) {
                        x += getColumnModel().getColumn(c).getWidth();
                        g.drawLine(x - 1, usedH, x - 1, viewH);
                    }
                }
            }
        };
        table.setRowHeight(22);
        table.setFont(UngDungPhongChu.BODY);
        table.setShowGrid(true);
        table.setGridColor(GRID_COLOR);
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(SELECT_BG);
        table.setSelectionForeground(Color.BLACK);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(0, 24));
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, false, false, r, c);
                setFont(UngDungPhongChu.BODY_BOLD);
                setBackground(HEADER_BG);
                setForeground(new Color(30, 40, 52));
                setHorizontalAlignment(c == 0 ? SwingConstants.LEFT : SwingConstants.CENTER);
                setBorder(new CompoundBorder(
                        new MatteBorder(0, 0, 1, 1, GRID_COLOR),
                        new EmptyBorder(0, 6, 0, 6)));
                return this;
            }
        });

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, s, false, r, c);
                setHorizontalAlignment(c == 0 ? SwingConstants.LEFT : SwingConstants.CENTER);
                setBorder(new EmptyBorder(0, 6, 0, 6));
                if (!s) {
                    setBackground(r % 2 == 0 ? Color.WHITE : new Color(249, 251, 253));
                    if (c == 4) {
                        String text = Objects.toString(v, "");
                        if (text.contains("nặng") || text.contains("Nguy hiểm") || text.contains("Dương tính")) {
                            setForeground(new Color(180, 24, 24));
                            setFont(UngDungPhongChu.BODY_BOLD);
                        } else if (text.contains("nhẹ") || text.contains("Bất thường")) {
                            setForeground(new Color(175, 92, 10));
                            setFont(UngDungPhongChu.BODY_BOLD);
                        } else if (text.contains("Bình thường") || text.contains("Âm tính")) {
                            setForeground(new Color(18, 112, 54));
                            setFont(UngDungPhongChu.BODY);
                        } else {
                            setForeground(Color.BLACK);
                            setFont(UngDungPhongChu.BODY);
                        }
                    } else {
                        setForeground(new Color(22, 28, 36));
                        setFont(c == 1 ? UngDungPhongChu.BODY_BOLD : UngDungPhongChu.BODY);
                    }
                } else {
                    setForeground(Color.BLACK);
                    setFont(c == 1 ? UngDungPhongChu.BODY_BOLD : UngDungPhongChu.BODY);
                }
                return this;
            }
        };
        for (int c = 0; c < cols.length; c++) {
            table.getColumnModel().getColumn(c).setCellRenderer(cellRenderer);
        }
        int[] widths = {245, 95, 145, 85, 165};
        for (int c = 0; c < widths.length; c++) {
            table.getColumnModel().getColumn(c).setPreferredWidth(widths[c]);
        }

        // Dropdown chọn nhanh mức độ đánh giá trên cột 4 (Đánh Giá)
        JComboBox<String> cboEval = new JComboBox<>(XetNghiemChiSoMau.EVALUATION_OPTIONS);
        cboEval.setEditable(true);
        cboEval.setFont(UngDungPhongChu.BODY);
        table.getColumnModel().getColumn(4).setCellEditor(new DefaultCellEditor(cboEval));

        // Tự động tính lại Đánh Giá khi KTV gõ giá trị vào cột Kết Quả (cột 1)
        final boolean[] autoEvaluating = {false};
        tableModel.addTableModelListener(ev -> {
            if (autoEvaluating[0] || ev.getType() != javax.swing.event.TableModelEvent.UPDATE) return;
            if (ev.getColumn() == 1 && ev.getFirstRow() >= 0 && ev.getFirstRow() < tableModel.getRowCount()) {
                int r = ev.getFirstRow();
                String val = Objects.toString(tableModel.getValueAt(r, 1), "");
                String ref = Objects.toString(tableModel.getValueAt(r, 2), "");
                String autoEval = XetNghiemChiSoMau.evaluateResult(val, ref);
                if (!autoEval.isEmpty()) {
                    autoEvaluating[0] = true;
                    try { tableModel.setValueAt(autoEval, r, 4); }
                    finally { autoEvaluating[0] = false; }
                }
            }
        });

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setColumnHeaderView(table.getTableHeader());
        tableScroll.setBorder(new LineBorder(BORDER_INPUT, 1));
        tableScroll.getViewport().setBackground(Color.WHITE);
        JPanel scrollWrap = new JPanel(new BorderLayout());
        scrollWrap.setOpaque(false);
        scrollWrap.setBorder(new EmptyBorder(0, 4, 4, 4));
        scrollWrap.add(tableScroll, BorderLayout.CENTER);
        group.add(scrollWrap, BorderLayout.CENTER);

        return group;
    }

    private JPanel buildConclusionGroupPanel() {
        JPanel group = new JPanel(new GridBagLayout());
        group.setOpaque(false);
        group.setBorder(createGroupBorder("Nhận xét diễn biến & Kết luận chuyên khoa"));

        txtSummary = createCleanTextArea(2);
        txtConclusion = createCleanTextArea(2);

        JScrollPane spSummary = new JScrollPane(txtSummary);
        spSummary.setBorder(new LineBorder(BORDER_INPUT, 1));
        spSummary.setPreferredSize(new Dimension(0, 46));

        JScrollPane spConclusion = new JScrollPane(txtConclusion);
        spConclusion.setBorder(new LineBorder(BORDER_INPUT, 1));
        spConclusion.setPreferredSize(new Dimension(0, 42));

        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(3, 6, 3, 6);
        gc.anchor = GridBagConstraints.NORTHWEST;

        JLabel l1 = new JLabel("Mô tả / Diễn biến:");
        l1.setFont(UngDungPhongChu.BODY);
        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;
        group.add(l1, gc);

        gc.gridx = 1; gc.weightx = 1.0; gc.fill = GridBagConstraints.HORIZONTAL;
        group.add(spSummary, gc);

        JLabel l2 = new JLabel("Kết luận chuyên khoa:");
        l2.setFont(UngDungPhongChu.BODY);
        gc.gridx = 0; gc.gridy = 1; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;
        group.add(l2, gc);

        gc.gridx = 1; gc.weightx = 1.0; gc.fill = GridBagConstraints.HORIZONTAL;
        group.add(spConclusion, gc);

        return group;
    }

    private JPanel buildFooterPanel() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(BG_DIALOG);
        footer.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(215, 218, 224)),
                new EmptyBorder(6, 12, 8, 12)));

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);

        btnSave = createFlatButton("Lưu và trả kết quả", new Color(18, 102, 46), true);
        btnSave.setPreferredSize(new Dimension(150, 28));
        btnSave.addActionListener(e -> saveResult());

        btnCancel = createFlatButton("Đóng", new Color(35, 40, 48), false);
        btnCancel.setPreferredSize(new Dimension(86, 28));
        btnCancel.addActionListener(e -> dispose());

        right.add(btnSave);
        right.add(btnCancel);

        footer.add(right, BorderLayout.EAST);
        return footer;
    }

    private void applyQuickPreset(int level) {
        if (readOnlyMode) return;
        if (table.isEditing() && table.getCellEditor() != null) {
            table.getCellEditor().stopCellEditing();
        }
        tableModel.setRowCount(0);
        for (Object[] defaultRow : XetNghiemChiSoMau.defaultRowsFor(
                serviceName, executionSettings.thamChieuXetNghiem(), executionSettings.donViXetNghiem())) {
            String name = Objects.toString(defaultRow[0], "");
            String normalVal = Objects.toString(defaultRow[1], "");
            String ref = Objects.toString(defaultRow[2], "");
            String unit = Objects.toString(defaultRow[3], "");
            String val = XetNghiemChiSoMau.sampleValueForLevel(ref, normalVal, level);
            String eval = level == 0 ? Objects.toString(defaultRow[4], "Bình thường")
                    : XetNghiemChiSoMau.evaluateResult(val, ref);
            tableModel.addRow(new Object[]{name, val, ref, unit, eval});
        }
        if (level == 0) {
            txtSummary.setText("Các chỉ số xét nghiệm trong giới hạn bình thường.");
            txtConclusion.setText("Bình thường");
        } else if (level == 1) {
            txtSummary.setText("Một số chỉ số biến động nhẹ ngoài khoảng tham chiếu, cần đối chiếu lâm sàng.");
            txtConclusion.setText("Bất thường nhẹ - Cần theo dõi");
        } else {
            txtSummary.setText("Chỉ số vượt ngưỡng cảnh báo đáng kể, đề nghị bác sĩ lâm sàng đánh giá ngay.");
            txtConclusion.setText("Bất thường nặng - Cần xử trí");
        }
    }

    private static TitledBorder createGroupBorder(String title) {
        return BorderFactory.createTitledBorder(
                new LineBorder(BORDER_GROUP, 1),
                title, TitledBorder.LEFT, TitledBorder.TOP,
                UngDungPhongChu.SMALL, new Color(65, 70, 80));
    }

    private static JPanel metaPair(String caption, String value, Color valueColor) {
        JPanel p = new JPanel(new BorderLayout(5, 0));
        p.setOpaque(false);
        JLabel l1 = new JLabel(caption);
        l1.setFont(UngDungPhongChu.BODY);
        l1.setForeground(new Color(85, 92, 102));
        JLabel l2 = new JLabel(value);
        l2.setFont(UngDungPhongChu.BODY_BOLD);
        l2.setForeground(valueColor);
        l2.setToolTipText(value);
        p.add(l1, BorderLayout.WEST);
        p.add(l2, BorderLayout.CENTER);
        return p;
    }

    private JLabel createActionLink(String text, Runnable action) {
        JLabel link = new JLabel(text);
        Map<TextAttribute, Object> attrs = new HashMap<>(UngDungPhongChu.BODY.getAttributes());
        attrs.put(TextAttribute.UNDERLINE, TextAttribute.UNDERLINE_ON);
        link.setFont(UngDungPhongChu.BODY.deriveFont(attrs));
        link.setForeground(LINK_BLUE);
        link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        link.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (link.isEnabled()) action.run();
            }
        });
        presetLinks.add(link);
        return link;
    }

    private static JButton createFlatButton(String text, Color fg, boolean bold) {
        JButton b = new JButton(text);
        b.setFont(bold ? UngDungPhongChu.BODY_BOLD : UngDungPhongChu.BODY);
        b.setForeground(fg);
        b.setBackground(Color.WHITE);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new CompoundBorder(
                new LineBorder(new Color(182, 188, 196), 1),
                new EmptyBorder(3, 10, 3, 10)));
        return b;
    }

    private static JTextArea createCleanTextArea(int rows) {
        JTextArea area = new JTextArea(rows, 20);
        area.setFont(UngDungPhongChu.BODY);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(new EmptyBorder(3, 6, 3, 6));
        return area;
    }

    private void loadExistingFromRepository() {
        btnSave.setEnabled(false);
        if (orderId <= 0) return;
        try {
            var orderOpt = services.serviceRepository().getById(orderId);
            if (orderOpt.isEmpty()) {
                btnSave.setToolTipText("Không tìm thấy chỉ định dịch vụ.");
                return;
            }
            executionSettings = services.serviceRepository().getExecutionSettings(orderId);
            orderOpt.ifPresent(order -> {
                existingImageAttachments = Objects.toString(order.getDanhSachHinhAnhUrl(), "");
                if (order.getKetQua() != null && !order.getKetQua().isBlank()) {
                    txtSummary.setText(order.getKetQua());
                }
                if (order.getKetLuan() != null && !order.getKetLuan().isBlank()) {
                    txtConclusion.setText(order.getKetLuan());
                }
                if (order.getTrangThai() == TrangThaiChiDinhDichVu.DA_CO_KET_QUA
                        || order.getTrangThai() == TrangThaiChiDinhDichVu.DA_HUY) {
                    applyReadOnlyMode(order.getTrangThai());
                }
            });
            var existingLines = services.serviceRepository().getKetQuaByChiDinh(orderId);
            if (existingLines != null && !existingLines.isEmpty()) {
                tableModel.setRowCount(0);
                for (var line : existingLines) {
                    tableModel.addRow(new Object[]{
                            Objects.toString(line.getTenChiSo(), ""),
                            Objects.toString(line.getGiaTri(), ""),
                            Objects.toString(line.getKhoangThamChieu(), ""),
                            Objects.toString(line.getDonViDo(), ""),
                            Objects.toString(line.getDanhGia(), "")
                    });
                }
            }
            if (tableModel.getRowCount() == 0 && !readOnlyMode) {
                for (Object[] defaultRow : XetNghiemChiSoMau.defaultRowsFor(
                        serviceName, executionSettings.thamChieuXetNghiem(), executionSettings.donViXetNghiem())) {
                    tableModel.addRow(defaultRow);
                }
                if (txtSummary.getText().isBlank()) txtSummary.setText("Các chỉ số xét nghiệm trong giới hạn bình thường.");
                if (txtConclusion.getText().isBlank()) txtConclusion.setText("Bình thường");
            }
            btnSave.setEnabled(!readOnlyMode);
        } catch (RuntimeException ex) {
            btnSave.setToolTipText("Không tải được cấu hình hoặc kết quả. Mở lại chỉ định để thử lại.");
            btnSave.setText("Không tải được chỉ định");
        }
    }

    static void showConfiguration(Component parent, ThietLapThucHienDichVu settings) {
        if (GraphicsEnvironment.isHeadless()) return;
        var entries = new ArrayList<String>();
        addSetting(entries, "Đơn vị xét nghiệm", settings.donViXetNghiem());
        addSetting(entries, "Thông tin tham chiếu", settings.thamChieuXetNghiem());
        addSetting(entries, "Hướng dẫn nhập và trả kết quả", settings.huongDanTraKetQua());
        addSetting(entries, "Mẫu nội dung", settings.mauNoiDungKetQua());
        addSetting(entries, "Mẫu kết luận", settings.mauKetLuan());
        var text = new JTextArea(entries.isEmpty() ? "Dịch vụ chưa có nội dung cấu hình CLS."
                : String.join("\n\n", entries), 12, 54);
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setCaretPosition(0);
        JOptionPane.showMessageDialog(parent, new JScrollPane(text), "Cấu hình CLS", JOptionPane.PLAIN_MESSAGE);
    }

    private static void addSetting(List<String> entries, String title, String value) {
        if (!value.isBlank()) entries.add(title + "\n" + value);
    }

    private void applyReadOnlyMode(TrangThaiChiDinhDichVu status) {
        this.readOnlyMode = true;
        setTitle("EHC - Xem Kết Quả Cận Lâm Sàng (CLS-" + orderId + " - Chỉ đọc)");
        if (table != null) table.setEnabled(false);
        if (txtSummary != null) txtSummary.setEditable(false);
        if (txtConclusion != null) txtConclusion.setEditable(false);
        if (btnAddRow != null) btnAddRow.setEnabled(false);
        if (btnDeleteRow != null) btnDeleteRow.setEnabled(false);
        for (JLabel link : presetLinks) link.setEnabled(false);
        if (btnSave != null) {
            btnSave.setEnabled(false);
            btnSave.setText(status == TrangThaiChiDinhDichVu.DA_HUY ? "Đã hủy" : "Đã trả kết quả");
        }
    }

    public void saveResult() {
        if (readOnlyMode || !btnSave.isEnabled()) return;
        if (table != null && table.isEditing() && table.getCellEditor() != null) {
            table.getCellEditor().stopCellEditing();
        }
        btnSave.setEnabled(false);

        List<XetNghiemKetQuaMatHangDauVao> items = new ArrayList<>();
        for (int r = 0; r < tableModel.getRowCount(); r++) {
            String name = Objects.toString(tableModel.getValueAt(r, 0), "");
            String val = Objects.toString(tableModel.getValueAt(r, 1), "");
            String ref = Objects.toString(tableModel.getValueAt(r, 2), "");
            String unit = Objects.toString(tableModel.getValueAt(r, 3), "");
            String eval = Objects.toString(tableModel.getValueAt(r, 4), "");
            if (!name.isBlank() && !val.isBlank()) items.add(new XetNghiemKetQuaMatHangDauVao(name, val, unit, ref, eval));
        }

        if (items.isEmpty() && txtSummary.getText().isBlank() && txtConclusion.getText().isBlank()) {
            btnSave.setEnabled(true);
            if (isShowing()) JOptionPane.showMessageDialog(this, "Nhập kết quả trước khi lưu.");
            return;
        }

        PhanQuyenNguCanh auth = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        if (auth == null) {
            btnSave.setEnabled(true);
            if (isShowing()) JOptionPane.showMessageDialog(this, "Phiên làm việc không hợp lệ. Vui lòng đăng nhập lại.");
            return;
        }
        KiemToanTacNhanNguCanh audit = new KiemToanTacNhanNguCanh(auth.employeeId(), auth.roleId(),
                auth.roleCode(), auth.facilityId(), auth.departmentId(), "DESKTOP", UUID.randomUUID());

        new SwingWorker<List<vn.clinicmanagement.application.inventory.TieuHaoDichVuCongKetNoi.CauHinh>, Void>() {
            protected List<vn.clinicmanagement.application.inventory.TieuHaoDichVuCongKetNoi.CauHinh> doInBackground() {
                return services.recordResult().getConsumptionDefinition(auth, orderId);
            }
            protected void done() {
                try {
                    List<vn.clinicmanagement.application.inventory.TieuHaoDichVuCongKetNoi.CauHinh> definition = get();
                    var actual = TieuHaoDichVuNhapLieu.ask(CanLamSangKetQuaNhapLieuHopThoai.this, definition);
                    if (actual == null) {
                        btnSave.setEnabled(true);
                        return;
                    }
                    persistResult(items, auth, audit, actual);
                } catch (Exception ex) {
                    btnSave.setEnabled(true);
                    if (isShowing()) JOptionPane.showMessageDialog(CanLamSangKetQuaNhapLieuHopThoai.this,
                            "Không tải được định mức tiêu hao: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void persistResult(List<XetNghiemKetQuaMatHangDauVao> items, PhanQuyenNguCanh auth, KiemToanTacNhanNguCanh audit,
                               List<vn.clinicmanagement.application.inventory.TieuHaoDichVuCongKetNoi.SoLuongThucTe> actual) {
        RecordDichVuKetQuaCommand cmd = new RecordDichVuKetQuaCommand(orderId, txtSummary.getText().trim(),
                txtConclusion.getText().trim(), existingImageAttachments, items, auth, audit, actual, consumptionOperationKey, true);
        new SwingWorker<KetQua<RecordDichVuKetQuaBienNhan>, Void>() {
            protected KetQua<RecordDichVuKetQuaBienNhan> doInBackground() {
                return LuuKetQuaXetNghiemHandler.saveResult(
                        services.recordResult(), XetNghiemDuLieuNguon.repository(), cmd, auth.employeeId());
            }
            protected void done() {
                btnSave.setEnabled(true);
                try {
                    var result = get();
                    if (result != null && result.isSuccess()) {
                        String status = result.getValue().map(RecordDichVuKetQuaBienNhan::consumptionStatus).orElse("PENDING");
                        String consumptionMessage = switch (status) {
                            case "POSTED" -> " Đã ghi tiêu hao vào kho tủ trực.";
                            case "PENDING" -> " Tiêu hao đang chờ do kho thiếu tồn.";
                            case "NO_DEFINITION" -> " Chưa có định mức tiêu hao cho dịch vụ.";
                            case "NOT_TRIGGERED" -> " Định mức của dịch vụ này dùng thời điểm kê khác.";
                            default -> "";
                        };
                        if (isShowing() && !GraphicsEnvironment.isHeadless()) JOptionPane.showMessageDialog(
                                CanLamSangKetQuaNhapLieuHopThoai.this,
                                "Đã lưu kết quả CLS-" + orderId + " thành công." + consumptionMessage,
                                "Thành Công", JOptionPane.INFORMATION_MESSAGE);
                        if (onSavedCallback != null) onSavedCallback.run();
                        dispose();
                    } else {
                        String message = result == null ? "Lỗi không xác định." : result.getError().map(e -> e.message()).orElse("Lỗi không xác định.");
                        if (isShowing() && !GraphicsEnvironment.isHeadless()) JOptionPane.showMessageDialog(
                                CanLamSangKetQuaNhapLieuHopThoai.this,
                                "Không thể lưu kết quả: " + message, "Thông Báo Lỗi", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception ex) {
                    if (isShowing() && !GraphicsEnvironment.isHeadless()) JOptionPane.showMessageDialog(
                            CanLamSangKetQuaNhapLieuHopThoai.this,
                            "Lỗi hệ thống: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    public int getOrderId() { return orderId; }
    public String getPatientName() { return patientName; }
    public String getServiceName() { return serviceName; }
    public JButton getBtnSave() { return btnSave; }
    public JButton getBtnCancel() { return btnCancel; }
    public JButton getBtnAddRow() { return btnAddRow; }
    public JButton getBtnDeleteRow() { return btnDeleteRow; }
    public JTextArea getTxtSummary() { return txtSummary; }
    public JTextArea getTxtDescription() { return txtSummary; }
    public JTextArea getTxtConclusion() { return txtConclusion; }
    public DefaultTableModel getTableModel() { return tableModel; }
    public JTable getTable() { return table; }
}
