package vn.clinicmanagement.desktop.modules.cabinet;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.DieuChinhTon;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.Kho;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.Lo;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.LoaiDieuChinh;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Hộp thoại lập phiếu Trả Vật Tư Về Kho Tổng / Xuất Hủy Tủ Trực theo chuẩn phiếu kho HIS
 * (kết hợp bố cục Xuất thuốc cho khách mua lẻ & Nhập từ nhà cung cấp).
 */
public final class DieuChinhTuTrucHopThoai extends JDialog {
    private static final Color NEN_NHAP = new Color(248, 250, 252);
    private static final Color NEN_READONLY = new Color(241, 244, 248);
    private static final Color NEN_TON_KHO = new Color(252, 224, 228);
    private static final Color NEN_CHON_VT = new Color(255, 252, 232);
    private static final Color VIEN = new Color(204, 212, 222);
    private static final Color TIEU_DE_DO = new Color(139, 20, 20);
    private static final DateTimeFormatter FMT_NGAY_GIO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FMT_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DecimalFormat FMT_TIEN = new DecimalFormat("#,##0");

    private static final String[] CAC_COT = {
            "STT", "Mã VT", "Tên Vật Tư / Thuốc", "Loại", "Đơn Vị",
            "Số Lô", "Hạn Sử Dụng", "SĐK", "Tồn Hiện Tại", "Số Lượng",
            "Đơn Giá Vốn", "Thành Tiền", "Ghi Chú"
    };
    private static final int[] DO_RONG_COT = {44, 92, 250, 76, 68, 92, 92, 92, 86, 80, 96, 108, 160};

    private record DongPhieu(Lo lo, BigDecimal soLuong, String ghiChu) {
        BigDecimal thanhTien() {
            BigDecimal gia = lo.donGiaVon() != null ? lo.donGiaVon() : BigDecimal.ZERO;
            return gia.multiply(soLuong);
        }
    }

    private final boolean returning;
    private final Kho cabinet;
    private final PhanQuyenNguCanh context;
    private final List<DongPhieu> cacDong = new ArrayList<>();
    private List<DieuChinhTon> ketQua = List.of();

    // Header fields
    private final JComboBox<Kho> cboKhoNhan;
    private final JTextField txtNgayLap = readonlyField(FMT_NGAY_GIO.format(LocalDateTime.now()));
    private final JTextField txtNguoiLap;
    private final JTextField txtMaPhieu = readonlyField("(Tự động sinh khi lưu)");
    private final JTextField txtLyDoChung;

    // Item entry strip
    private final JComboBox<Lo> cboVatTuLo;
    private final JTextField txtMaVt = readonlyField("");
    private final JTextField txtTonKho = readonlyField("0");
    private final JTextField txtLoaiVt = readonlyField("");
    private final JTextField txtDonVi = readonlyField("");
    private final JTextField txtSoLo = readonlyField("");
    private final JTextField txtHanSd = readonlyField("");
    private final JTextField txtSoDk = readonlyField("");
    private final JTextField txtDonGiaVon = readonlyField("0");
    private final JTextField txtSoLuong = new JTextField("1");
    private final JTextField txtThanhTien = readonlyField("0");
    private final JTextField txtGhiChuDong = new JTextField();

    // Table & footer
    private final DefaultTableModel moHinhBang;
    private final JTable tblChiTiet;
    private final JLabel lblTongMatHang = new JLabel("Tổng mặt hàng: 0");
    private final JLabel lblTongSoLuong = new JLabel("Tổng SL: 0");
    private final JLabel lblTongGiaTri = new JLabel("0đ");
    private final JLabel lblThongBao = new JLabel("Sẵn sàng lập phiếu.");

    public static List<DieuChinhTon> open(
            Window owner,
            String title,
            Kho cabinet,
            PhanQuyenNguCanh context,
            boolean returning,
            List<Lo> lots,
            List<Kho> destinations) {
        DieuChinhTuTrucHopThoai dlg = new DieuChinhTuTrucHopThoai(owner, title, cabinet, context, returning, lots, destinations);
        dlg.setVisible(true);
        return dlg.ketQua;
    }

    private DieuChinhTuTrucHopThoai(
            Window owner,
            String title,
            Kho cabinet,
            PhanQuyenNguCanh context,
            boolean returning,
            List<Lo> lots,
            List<Kho> destinations) {
        super(owner, "JTuongTech - " + title + " — " + actorName(), ModalityType.APPLICATION_MODAL);
        this.returning = returning;
        this.cabinet = cabinet;
        this.context = context;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(1080, 640));
        setSize(new Dimension(1260, 720));
        setLocationRelativeTo(owner);

        this.cboKhoNhan = TuTrucVatTuManHinh.returnWarehousePicker(destinations);
        this.cboKhoNhan.setFont(UngDungPhongChu.THAN);
        this.txtNguoiLap = readonlyField(actorName());
        this.txtLyDoChung = new JTextField(returning ? "Hoàn trả vật tư dư về kho tổng" : "Xuất hủy vật tư hỏng / hết hạn");
        this.txtLyDoChung.setFont(UngDungPhongChu.THAN);

        this.cboVatTuLo = new JComboBox<>(lots.toArray(Lo[]::new));
        this.cboVatTuLo.setFont(UngDungPhongChu.THAN);
        this.cboVatTuLo.setBackground(NEN_CHON_VT);
        this.cboVatTuLo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof Lo lo) {
                    String hsd = lo.hanSuDung() != null ? " | HSD " + FMT_NGAY.format(lo.hanSuDung()) : "";
                    setText(lo.ma() + " - " + lo.ten() + " | Lô " + safe(lo.lo()) + hsd
                            + " | Tồn " + fmtQty(lo.soLuong()));
                }
                return this;
            }
        });

        this.txtTonKho.setBackground(NEN_TON_KHO);
        this.txtTonKho.setForeground(new Color(95, 25, 130));
        this.txtTonKho.setFont(UngDungPhongChu.THAN_DAM);
        this.txtTonKho.setHorizontalAlignment(SwingConstants.CENTER);
        this.txtDonGiaVon.setHorizontalAlignment(SwingConstants.RIGHT);
        this.txtThanhTien.setHorizontalAlignment(SwingConstants.RIGHT);
        this.txtSoLuong.setFont(UngDungPhongChu.THAN_DAM);
        this.txtSoLuong.setHorizontalAlignment(SwingConstants.RIGHT);
        this.txtGhiChuDong.setFont(UngDungPhongChu.THAN);

        this.moHinhBang = new DefaultTableModel(CAC_COT, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        this.tblChiTiet = new JTable(moHinhBang);
        configureTable();

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);

        JPanel topStack = new JPanel();
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));
        topStack.setBackground(Color.WHITE);
        topStack.add(buildTitleBar(title));
        topStack.add(buildGeneralInfoPanel());
        topStack.add(buildItemEntryPanel());
        root.add(topStack, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(tblChiTiet);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, VIEN));
        scroll.getViewport().setBackground(Color.WHITE);
        root.add(scroll, BorderLayout.CENTER);

        root.add(buildFooterBar(), BorderLayout.SOUTH);
        setContentPane(root);

        cboVatTuLo.addActionListener(e -> syncSelectedLot());
        txtSoLuong.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updateLineAmount(); }
            @Override public void removeUpdate(DocumentEvent e) { updateLineAmount(); }
            @Override public void changedUpdate(DocumentEvent e) { updateLineAmount(); }
        });
        txtSoLuong.addActionListener(e -> addOrUpdateCurrentLine());
        txtGhiChuDong.addActionListener(e -> addOrUpdateCurrentLine());

        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(e -> addOrUpdateCurrentLine(),
                KeyStroke.getKeyStroke(KeyEvent.VK_A, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(e -> addOrUpdateCurrentLine(),
                KeyStroke.getKeyStroke(KeyEvent.VK_A, KeyEvent.CTRL_DOWN_MASK),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(e -> confirmAndSave(),
                KeyStroke.getKeyStroke(KeyEvent.VK_F8, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(e -> confirmAndSave(),
                KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        syncSelectedLot();
        updateTotals();
    }

    private JPanel buildTitleBar(String title) {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, VIEN),
                new EmptyBorder(6, 12, 6, 14)));

        JButton btnMenu = new JButton("☰");
        btnMenu.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.BOLD, 18));
        btnMenu.setForeground(new Color(28, 115, 200));
        btnMenu.setContentAreaFilled(false);
        btnMenu.setBorderPainted(false);
        btnMenu.setFocusPainted(false);
        btnMenu.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JPopupMenu menu = new JPopupMenu();
        JMenuItem miClearLine = new JMenuItem("Làm mới dòng nhập");
        miClearLine.addActionListener(e -> { txtSoLuong.setText("1"); txtGhiChuDong.setText(""); syncSelectedLot(); });
        JMenuItem miClearAll = new JMenuItem("Xóa toàn bộ bảng chi tiết");
        miClearAll.addActionListener(e -> { cacDong.clear(); refreshTable(); });
        JMenuItem miClose = new JMenuItem("Đóng (Esc)");
        miClose.addActionListener(e -> dispose());
        menu.add(miClearLine);
        menu.add(miClearAll);
        menu.addSeparator();
        menu.add(miClose);
        btnMenu.addActionListener(e -> menu.show(btnMenu, 0, btnMenu.getHeight()));
        bar.add(btnMenu, BorderLayout.WEST);

        JLabel lblTitle = new JLabel(title.toUpperCase(), SwingConstants.RIGHT);
        lblTitle.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.BOLD, 18));
        lblTitle.setForeground(TIEU_DE_DO);
        bar.add(lblTitle, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildGeneralInfoPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(NEN_NHAP);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, VIEN),
                new EmptyBorder(8, 12, 8, 12)));

        JTextField txtTuTruc = readonlyField(cabinet.ten());
        JTextField txtLoaiPhieu = readonlyField(returning ? "Trả vật tư về kho tổng" : "Xuất hủy / hỏng tủ trực");

        // Row 0
        addPair(panel, 0, 0, "Tủ trực:", txtTuTruc, 1.3);
        if (returning) {
            addPair(panel, 2, 0, "Kho nhận (*):", cboKhoNhan, 1.4);
        } else {
            addPair(panel, 2, 0, "Loại phiếu:", txtLoaiPhieu, 1.4);
        }
        addPair(panel, 4, 0, "Ngày lập:", txtNgayLap, 0.8);
        addPair(panel, 6, 0, "Người lập:", txtNguoiLap, 1.1);

        // Row 1
        addPair(panel, 0, 1, "Mã phiếu:", txtMaPhieu, 1.3);
        GridBagConstraints lc = baseGbc(2, 1);
        lc.weightx = 0;
        panel.add(fieldLabel("Lý do / Ghi chú:"), lc);
        GridBagConstraints fc = baseGbc(3, 1);
        fc.gridwidth = 5;
        fc.weightx = 3.3;
        fc.fill = GridBagConstraints.HORIZONTAL;
        txtLyDoChung.setPreferredSize(new Dimension(120, 26));
        panel.add(txtLyDoChung, fc);

        return panel;
    }

    private JPanel buildItemEntryPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(new EmptyBorder(8, 12, 8, 12));

        // Row 0: Vật tư / Lô (wide), Mã VT, Tồn kho (pink), Loại
        GridBagConstraints lc0 = baseGbc(0, 0);
        panel.add(fieldLabel("Vật tư / Lô (*):"), lc0);
        GridBagConstraints fc0 = baseGbc(1, 0);
        fc0.gridwidth = 3;
        fc0.weightx = 2.8;
        fc0.fill = GridBagConstraints.HORIZONTAL;
        cboVatTuLo.setPreferredSize(new Dimension(280, 27));
        panel.add(cboVatTuLo, fc0);

        addPair(panel, 4, 0, "Mã VT:", txtMaVt, 0.8);
        addPair(panel, 6, 0, "Tồn kho:", txtTonKho, 0.65);
        addPair(panel, 8, 0, "Loại:", txtLoaiVt, 0.75);

        // Row 1: Đơn vị, Số lô, Hạn SD, Số ĐK, Đơn giá vốn
        addPair(panel, 0, 1, "Đơn vị:", txtDonVi, 0.7);
        addPair(panel, 2, 1, "Số lô:", txtSoLo, 0.9);
        addPair(panel, 4, 1, "Hạn SD:", txtHanSd, 0.8);
        addPair(panel, 6, 1, "Số ĐK:", txtSoDk, 0.85);
        addPair(panel, 8, 1, "Đơn giá vốn:", txtDonGiaVon, 0.85);

        // Row 2: Số lượng, Thành tiền, Ghi chú dòng, Thêm dòng, Xóa dòng
        addPair(panel, 0, 2, "Số lượng (*):", txtSoLuong, 0.7);
        addPair(panel, 2, 2, "Thành tiền:", txtThanhTien, 0.9);
        addPair(panel, 4, 2, "Ghi chú dòng:", txtGhiChuDong, 1.5);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        btnRow.setOpaque(false);
        JButton btnThem = actionBtn("+ Thêm Dòng (Ctrl+A)", new Color(240, 246, 255), new Color(29, 78, 216));
        btnThem.addActionListener(e -> addOrUpdateCurrentLine());
        JButton btnXoa = actionBtn("Xóa Dòng", new Color(254, 242, 242), new Color(185, 28, 28));
        btnXoa.addActionListener(e -> removeSelectedLine());
        btnRow.add(btnThem);
        btnRow.add(btnXoa);

        GridBagConstraints bc = baseGbc(6, 2);
        bc.gridwidth = 4;
        bc.weightx = 1.6;
        bc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(btnRow, bc);

        return panel;
    }

    private JPanel buildFooterBar() {
        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setBackground(new Color(245, 247, 250));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, VIEN),
                new EmptyBorder(8, 14, 8, 14)));

        JPanel stats = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 4));
        stats.setOpaque(false);
        lblTongMatHang.setFont(UngDungPhongChu.THAN_DAM);
        lblTongSoLuong.setFont(UngDungPhongChu.THAN_DAM);
        JLabel lblGiaTriNhan = new JLabel("Tổng giá trị vốn:");
        lblGiaTriNhan.setFont(UngDungPhongChu.THAN);
        lblTongGiaTri.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.BOLD, 15));
        lblTongGiaTri.setForeground(new Color(185, 28, 28));
        lblThongBao.setFont(UngDungPhongChu.NHO);
        lblThongBao.setForeground(new Color(71, 85, 105));

        stats.add(lblTongMatHang);
        stats.add(lblTongSoLuong);
        stats.add(lblGiaTriNhan);
        stats.add(lblTongGiaTri);
        stats.add(lblThongBao);
        footer.add(stats, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton btnHuy = new JButton("Hủy (Esc)");
        btnHuy.setFont(UngDungPhongChu.THAN);
        btnHuy.setPreferredSize(new Dimension(108, 34));
        btnHuy.setFocusPainted(false);
        btnHuy.addActionListener(e -> dispose());

        JButton btnLuu = new JButton(returning ? "Lưu & Trả Kho (F8)" : "Lưu & Xuất Hủy (F8)");
        btnLuu.setFont(UngDungPhongChu.THAN_DAM);
        btnLuu.setPreferredSize(new Dimension(180, 34));
        btnLuu.setFocusPainted(false);
        btnLuu.setOpaque(true);
        btnLuu.setBorderPainted(false);
        btnLuu.setBackground(returning ? new Color(29, 78, 216) : new Color(185, 28, 28));
        btnLuu.setForeground(Color.WHITE);
        btnLuu.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnLuu.addActionListener(e -> confirmAndSave());

        actions.add(btnHuy);
        actions.add(btnLuu);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    private void configureTable() {
        tblChiTiet.setFont(UngDungPhongChu.THAN);
        tblChiTiet.setRowHeight(25);
        tblChiTiet.setGridColor(new Color(224, 229, 236));
        tblChiTiet.setShowGrid(true);
        tblChiTiet.setFillsViewportHeight(true);
        tblChiTiet.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblChiTiet.setSelectionBackground(new Color(214, 232, 255));
        tblChiTiet.setSelectionForeground(Color.BLACK);
        tblChiTiet.getTableHeader().setFont(UngDungPhongChu.NHO_DAM);
        tblChiTiet.getTableHeader().setPreferredSize(new Dimension(0, 28));
        tblChiTiet.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer right = new DefaultTableCellRenderer();
        right.setHorizontalAlignment(SwingConstants.RIGHT);
        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);

        for (int i = 0; i < DO_RONG_COT.length; i++) {
            tblChiTiet.getColumnModel().getColumn(i).setPreferredWidth(DO_RONG_COT[i]);
        }
        tblChiTiet.getColumnModel().getColumn(0).setCellRenderer(center);
        tblChiTiet.getColumnModel().getColumn(4).setCellRenderer(center);
        tblChiTiet.getColumnModel().getColumn(6).setCellRenderer(center);
        tblChiTiet.getColumnModel().getColumn(8).setCellRenderer(right);
        tblChiTiet.getColumnModel().getColumn(9).setCellRenderer(right);
        tblChiTiet.getColumnModel().getColumn(10).setCellRenderer(right);
        tblChiTiet.getColumnModel().getColumn(11).setCellRenderer(right);

        tblChiTiet.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = tblChiTiet.getSelectedRow();
            if (row >= 0 && row < cacDong.size()) {
                DongPhieu d = cacDong.get(row);
                cboVatTuLo.setSelectedItem(d.lo());
                txtSoLuong.setText(fmtQty(d.soLuong()));
                txtGhiChuDong.setText(d.ghiChu());
            }
        });
    }

    private void syncSelectedLot() {
        Lo lo = (Lo) cboVatTuLo.getSelectedItem();
        if (lo == null) {
            txtMaVt.setText("");
            txtTonKho.setText("0");
            txtLoaiVt.setText("");
            txtDonVi.setText("");
            txtSoLo.setText("");
            txtHanSd.setText("");
            txtSoDk.setText("");
            txtDonGiaVon.setText("0");
            txtThanhTien.setText("0");
            return;
        }
        txtMaVt.setText(safe(lo.ma()));
        txtTonKho.setText(fmtQty(lo.soLuong()));
        txtLoaiVt.setText(formatItemType(lo));
        txtDonVi.setText(safe(lo.donVi()));
        txtSoLo.setText(safe(lo.lo()));
        txtHanSd.setText(lo.hanSuDung() != null ? FMT_NGAY.format(lo.hanSuDung()) : "");
        if (lo.hanSuDung() != null && lo.hanSuDung().isBefore(LocalDate.now())) {
            txtHanSd.setForeground(new Color(185, 28, 28));
        } else if (lo.hanSuDung() != null && !lo.hanSuDung().isAfter(LocalDate.now().plusDays(90))) {
            txtHanSd.setForeground(new Color(180, 83, 9));
        } else {
            txtHanSd.setForeground(Color.BLACK);
        }
        txtSoDk.setText(safe(lo.soDangKy()));
        BigDecimal gia = lo.donGiaVon() != null ? lo.donGiaVon() : BigDecimal.ZERO;
        txtDonGiaVon.setText(FMT_TIEN.format(gia));
        updateLineAmount();
    }

    private void updateLineAmount() {
        Lo lo = (Lo) cboVatTuLo.getSelectedItem();
        if (lo == null) {
            txtThanhTien.setText("0");
            return;
        }
        try {
            BigDecimal sl = TuTrucVatTuManHinh.parseAdjustmentQuantity(txtSoLuong.getText());
            BigDecimal gia = lo.donGiaVon() != null ? lo.donGiaVon() : BigDecimal.ZERO;
            txtThanhTien.setText(FMT_TIEN.format(gia.multiply(sl)));
        } catch (NumberFormatException ex) {
            txtThanhTien.setText("0");
        }
    }

    private boolean addOrUpdateCurrentLine() {
        Lo lo = (Lo) cboVatTuLo.getSelectedItem();
        if (lo == null) {
            showStatus("Vui lòng chọn vật tư / lô.", true);
            return false;
        }
        BigDecimal sl;
        try {
            sl = TuTrucVatTuManHinh.parseAdjustmentQuantity(txtSoLuong.getText());
        } catch (NumberFormatException ex) {
            showStatus("Nhập số lượng dương, tối đa 4 chữ số thập phân.", true);
            txtSoLuong.requestFocusInWindow();
            txtSoLuong.selectAll();
            return false;
        }
        if (lo.soLuong() != null && sl.compareTo(lo.soLuong()) > 0) {
            showStatus("Số lượng (" + fmtQty(sl) + ") vượt quá tồn khả dụng (" + fmtQty(lo.soLuong()) + ").", true);
            txtSoLuong.requestFocusInWindow();
            txtSoLuong.selectAll();
            return false;
        }
        String ghiChu = txtGhiChuDong.getText().strip();
        if (ghiChu.isEmpty()) ghiChu = txtLyDoChung.getText().strip();

        int existingIdx = -1;
        for (int i = 0; i < cacDong.size(); i++) {
            if (cacDong.get(i).lo().id() == lo.id()) {
                existingIdx = i;
                break;
            }
        }
        if (existingIdx >= 0) {
            cacDong.set(existingIdx, new DongPhieu(lo, sl, ghiChu));
            showStatus("Đã cập nhật dòng " + lo.ma() + " (Lô " + safe(lo.lo()) + ").", false);
        } else {
            cacDong.add(new DongPhieu(lo, sl, ghiChu));
            showStatus("Đã thêm " + lo.ma() + " vào phiếu.", false);
        }
        refreshTable();
        txtSoLuong.setText("1");
        txtGhiChuDong.setText("");
        return true;
    }

    private void removeSelectedLine() {
        int row = tblChiTiet.getSelectedRow();
        if (row < 0 || row >= cacDong.size()) {
            showStatus("Chọn một dòng trong bảng để xóa.", true);
            return;
        }
        cacDong.remove(row);
        refreshTable();
        showStatus("Đã xóa dòng khỏi phiếu.", false);
    }

    private void refreshTable() {
        moHinhBang.setRowCount(0);
        for (int i = 0; i < cacDong.size(); i++) {
            DongPhieu d = cacDong.get(i);
            Lo lo = d.lo();
            BigDecimal gia = lo.donGiaVon() != null ? lo.donGiaVon() : BigDecimal.ZERO;
            moHinhBang.addRow(new Object[]{
                    i + 1,
                    safe(lo.ma()),
                    safe(lo.ten()),
                    formatItemType(lo),
                    safe(lo.donVi()),
                    safe(lo.lo()),
                    lo.hanSuDung() != null ? FMT_NGAY.format(lo.hanSuDung()) : "",
                    safe(lo.soDangKy()),
                    fmtQty(lo.soLuong()),
                    fmtQty(d.soLuong()),
                    FMT_TIEN.format(gia),
                    FMT_TIEN.format(d.thanhTien()),
                    d.ghiChu()
            });
        }
        updateTotals();
    }

    private void updateTotals() {
        BigDecimal tongSl = BigDecimal.ZERO;
        BigDecimal tongTien = BigDecimal.ZERO;
        for (DongPhieu d : cacDong) {
            tongSl = tongSl.add(d.soLuong());
            tongTien = tongTien.add(d.thanhTien());
        }
        lblTongMatHang.setText("Tổng mặt hàng: " + cacDong.size());
        lblTongSoLuong.setText("Tổng SL: " + fmtQty(tongSl));
        lblTongGiaTri.setText(FMT_TIEN.format(tongTien) + "đ");
    }

    private void confirmAndSave() {
        Kho dich = returning ? (Kho) cboKhoNhan.getSelectedItem() : null;
        if (returning && dich == null) {
            showStatus("Vui lòng chọn kho nhận trong cơ sở hiện tại.", true);
            cboKhoNhan.requestFocusInWindow();
            return;
        }
        if (cacDong.isEmpty()) {
            if (!addOrUpdateCurrentLine()) return;
        }
        List<DieuChinhTon> commands = new ArrayList<>();
        LoaiDieuChinh loai = returning ? LoaiDieuChinh.TRA_KHO_TONG : LoaiDieuChinh.XUAT_HUY;
        String lyDoChung = txtLyDoChung.getText().strip();
        for (DongPhieu d : cacDong) {
            String note = d.ghiChu().isBlank() ? lyDoChung : d.ghiChu();
            commands.add(new DieuChinhTon(context, loai, cabinet.id(), d.lo().id(),
                    dich == null ? null : dich.id(), d.soLuong(), note));
        }
        this.ketQua = List.copyOf(commands);
        dispose();
    }

    private void showStatus(String msg, boolean error) {
        lblThongBao.setText(msg);
        lblThongBao.setForeground(error ? new Color(185, 28, 28) : new Color(21, 128, 61));
    }

    private static void addPair(JPanel panel, int col, int row, String label, JComponent field, double weightX) {
        GridBagConstraints lc = baseGbc(col, row);
        lc.weightx = 0;
        panel.add(fieldLabel(label), lc);
        GridBagConstraints fc = baseGbc(col + 1, row);
        fc.weightx = weightX;
        fc.fill = GridBagConstraints.HORIZONTAL;
        field.setPreferredSize(new Dimension(90, 26));
        panel.add(field, fc);
    }

    private static GridBagConstraints baseGbc(int x, int y) {
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = x;
        gc.gridy = y;
        gc.insets = new Insets(3, 4, 3, 6);
        gc.anchor = GridBagConstraints.WEST;
        return gc;
    }

    private static JLabel fieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UngDungPhongChu.NHO_DAM);
        lbl.setForeground(new Color(45, 55, 72));
        return lbl;
    }

    private static JTextField readonlyField(String text) {
        JTextField tf = new JTextField(text);
        tf.setFont(UngDungPhongChu.THAN);
        tf.setEditable(false);
        tf.setBackground(NEN_READONLY);
        tf.setForeground(new Color(30, 41, 59));
        return tf;
    }

    private static JButton actionBtn(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setFont(UngDungPhongChu.NHO_DAM);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setOpaque(true);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(fg.brighter()),
                new EmptyBorder(4, 10, 4, 10)));
        return b;
    }

    private static String actorName() {
        String name = NguoiDungPhien.getInstance().getFullName();
        return (name == null || name.isBlank()) ? "Nhân viên tủ trực" : name;
    }

    private static String formatItemType(Lo lo) {
        var nhom = lo.phanLoaiTonKho();
        if (nhom == null) return safe(lo.loaiMatHang());
        return switch (nhom) {
            case THUOC -> "Thuốc";
            case HOA_CHAT -> "Hóa chất";
            case VAT_TU -> "Vật tư";
        };
    }

    private static String fmtQty(BigDecimal v) {
        return v == null ? "0" : v.stripTrailingZeros().toPlainString();
    }

    private static String safe(String s) {
        return Objects.toString(s, "").trim();
    }
}
