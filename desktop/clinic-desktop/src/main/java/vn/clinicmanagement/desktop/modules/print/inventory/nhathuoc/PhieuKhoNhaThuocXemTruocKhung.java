package vn.clinicmanagement.desktop.modules.print.inventory.nhathuoc;




import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.reception.giaodien.TiepDonBieuTuong;
import vn.clinicmanagement.desktop.core.print.PhieuInBieuTuong;
import vn.clinicmanagement.desktop.core.print.XuatPdfDichVu;

import javax.print.*;
import javax.print.attribute.*;
import javax.print.attribute.standard.*;
import javax.swing.*;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.print.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.*;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/**
 * Cửa sổ xem trước & in Phiếu Nhập Nhà Cung Cấp (mẫu EHC TH_001_A4_PhieuNhapNhaCungCap).
 * Hỗ trợ in trực tiếp qua PrinterJob, xuất PDF 300 dpi (giữ nguyên dấu tiếng Việt).
 */
public final class PhieuKhoNhaThuocXemTruocKhung extends JPanel {

    public record LineData(
            String name,
            String unit,
            String origin,
            String batch,
            LocalDate expiry,
            BigDecimal quantity,
            BigDecimal unitPriceWithVat,
            BigDecimal amount) {}

    public record ReceiptPrintData(
            String warehouseName,
            String receiptCode,
            LocalDate docDate,
            String supplierName,
            String invoiceNumber,
            LocalDate invoiceDate,
            String creatorName,
            List<LineData> lines,
            BigDecimal totalAmount) {
        public ReceiptPrintData {
            lines = lines != null ? List.copyOf(lines) : List.of();
            totalAmount = totalAmount != null ? totalAmount : BigDecimal.ZERO;
        }
    }

    private static final DateTimeFormatter NGAY_GACH_CHEO = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter NGAY_DAU_GACH = DateTimeFormatter.ofPattern("dd - MM - yyyy");
    private static final DecimalFormat TIEN_DINH_DANG;
    static {
        DecimalFormatSymbols sym = new DecimalFormatSymbols(Locale.US);
        sym.setGroupingSeparator(',');
        sym.setDecimalSeparator('.');
        TIEN_DINH_DANG = new DecimalFormat("#,##0", sym);
    }

    private final ReceiptPrintData duLieuThanhVien;
    private final String tieuDeTaiLieu;
    private final String nhanDoiTac;
    private final ReceiptPrintable inDuocThanhVien;
    private final JComboBox<PrintService> cmpInKhoPhieuKhoNhaThuocMayIn = new JComboBox<>();
    private final JComboBox<MediaTray> cmpInKhoPhieuKhoNhaThuocKhay = new JComboBox<>();
    private final JSpinner spnInKhoPhieuKhoNhaThuocBanSao = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
    private final JCheckBox chkInKhoPhieuKhoNhaThuocInTuDong = new JCheckBox("In tự động");
    private final JCheckBox chkInKhoPhieuKhoNhaThuocInTiep = new JCheckBox("In tiếp");
    private final JCheckBox chkInKhoPhieuKhoNhaThuocIn2Mat = new JCheckBox("In 2 mặt");
    private final JCheckBox chkInKhoPhieuKhoNhaThuocIn5VaoKhayGiay = new JCheckBox("In A5 vào khay giấy A4");
    private final JComboBox<String> cmpInKhoPhieuKhoNhaThuocPhamVi = new JComboBox<>(new String[]{"In tất cả các trang", "Trang hiện tại", "Các trang chỉ định"});
    private final JTextField txtInKhoPhieuKhoNhaThuocTuoiBenhNhanKhoang = new JTextField();
    private final JComboBox<String> cmpInKhoPhieuKhoNhaThuocHuongGiay = new JComboBox<>(new String[]{"Chiều dọc", "Chiều ngang"});
    private final JComboBox<String> cmpInKhoPhieuKhoNhaThuocGiay = new JComboBox<>(new String[]{"A4 (210mm x 297mm)", "A5 (148mm x 210mm)"});
    private final JSpinner spnInKhoPhieuKhoNhaThuocTuoiBenhNhan;
    private final JSlider sldInKhoPhieuKhoNhaThuocThuPhong = new JSlider(40, 200, 100);
    private final JLabel lblInKhoPhieuKhoNhaThuoc100 = new JLabel("100%");
    private final PreviewPanel cmpInKhoPhieuKhoNhaThuocXemTruoc = new PreviewPanel();
    private final JButton btnInKhoPhieuKhoNhaThuocIn = new JButton("In", new PhieuInBieuTuong(false));
    private final JButton btnInKhoPhieuKhoNhaThuocPDF = new JButton("Pdf", new PhieuInBieuTuong(true));
    private PageFormat dinhDangDaChon;
    private boolean dangBanThanhVien;
    private boolean daDongThanhVien;
    private static boolean caiDatInTuDong;
    private static boolean caiDatGiuCuaSoMo;

    public PhieuKhoNhaThuocXemTruocKhung(ReceiptPrintData data) {
        this(data, "PHIẾU NHẬP", "Nhà cung cấp: ");
    }

    public PhieuKhoNhaThuocXemTruocKhung(ReceiptPrintData data, String documentTitle, String partnerLabel) {
        this.duLieuThanhVien = Objects.requireNonNull(data, "data");
        this.tieuDeTaiLieu = documentTitle != null && !documentTitle.isBlank() ? documentTitle : "PHIẾU NHẬP";
        this.nhanDoiTac = partnerLabel != null && !partnerLabel.isBlank() ? partnerLabel : "Nhà cung cấp: ";
        this.inDuocThanhVien = new ReceiptPrintable(data, this.tieuDeTaiLieu, this.nhanDoiTac);
        this.spnInKhoPhieuKhoNhaThuocTuoiBenhNhan = new JSpinner(new SpinnerNumberModel(1, 1, 1, 1));

        setLayout(new BorderLayout());
        setBackground(new Color(240, 240, 240));
        add(buildSidebar(), BorderLayout.WEST);

        JScrollPane scrInKhoPhieuKhoNhaThuocCuon = new JScrollPane(cmpInKhoPhieuKhoNhaThuocXemTruoc);
        scrInKhoPhieuKhoNhaThuocCuon.setBorder(null);
        scrInKhoPhieuKhoNhaThuocCuon.getVerticalScrollBar().setUnitIncrement(22);
        add(scrInKhoPhieuKhoNhaThuocCuon, BorderLayout.CENTER);
        add(buildBottomBar(), BorderLayout.SOUTH);

        btnInKhoPhieuKhoNhaThuocIn.addActionListener(e -> printPhieuKhoNhaThuoc());
        btnInKhoPhieuKhoNhaThuocPDF.addActionListener(e -> issuePdfPhieuKhoNhaThuoc());
        sldInKhoPhieuKhoNhaThuocThuPhong.addChangeListener(e -> updateXemTruocPhieuKhoNhaThuoc());
        cmpInKhoPhieuKhoNhaThuocGiay.addActionListener(e -> { dinhDangDaChon = null; updateXemTruocPhieuKhoNhaThuoc(); });
        cmpInKhoPhieuKhoNhaThuocHuongGiay.addActionListener(e -> { dinhDangDaChon = null; updateXemTruocPhieuKhoNhaThuoc(); });
        chkInKhoPhieuKhoNhaThuocIn5VaoKhayGiay.addActionListener(e -> { dinhDangDaChon = null; updateXemTruocPhieuKhoNhaThuoc(); });
        cmpInKhoPhieuKhoNhaThuocPhamVi.addActionListener(e -> txtInKhoPhieuKhoNhaThuocTuoiBenhNhanKhoang.setEnabled(cmpInKhoPhieuKhoNhaThuocPhamVi.getSelectedIndex() == 2));
        txtInKhoPhieuKhoNhaThuocTuoiBenhNhanKhoang.setEnabled(false);
        cmpInKhoPhieuKhoNhaThuocMayIn.addActionListener(e -> updatePrinterOptions());
        chkInKhoPhieuKhoNhaThuocInTuDong.setSelected(caiDatInTuDong);
        chkInKhoPhieuKhoNhaThuocInTiep.setSelected(caiDatGiuCuaSoMo);
        chkInKhoPhieuKhoNhaThuocInTuDong.addActionListener(e -> caiDatInTuDong = chkInKhoPhieuKhoNhaThuocInTuDong.isSelected());
        chkInKhoPhieuKhoNhaThuocInTiep.addActionListener(e -> caiDatGiuCuaSoMo = chkInKhoPhieuKhoNhaThuocInTiep.isSelected());

        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control P"), "print");
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("meta P"), "print");
        getActionMap().put("print", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { printPhieuKhoNhaThuoc(); }
        });

        loadPrinters();
        updateXemTruocPhieuKhoNhaThuoc();
    }

    // Hiển thị xem trước hộp thoại
    public static void openXemTruocPhieuKhoNhaThuoc(Component parent, ReceiptPrintData data) {
        openXemTruocPhieuKhoNhaThuoc(parent, data, "PHIẾU NHẬP", "Nhà cung cấp: ", "In — Phiếu nhập từ nhà cung cấp");
    }

    // Hiển thị xem trước hộp thoại
    public static void openXemTruocPhieuKhoNhaThuoc(Component parent, ReceiptPrintData data, String documentTitle, String partnerLabel, String dialogTitle) {
        if (GraphicsEnvironment.isHeadless() || data == null) return;
        Window chuSoHuu = parent != null ? SwingUtilities.getWindowAncestor(parent) : null;
        PhieuKhoNhaThuocXemTruocKhung cmpInKhoPhieuKhoNhaThuocDieuKhien = new PhieuKhoNhaThuocXemTruocKhung(data, documentTitle, partnerLabel);
        JDialog hopThoai = new JDialog(chuSoHuu, dialogTitle != null && !dialogTitle.isBlank() ? dialogTitle : "In — Phiếu nhập từ nhà cung cấp", Dialog.ModalityType.MODELESS);
        hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        hopThoai.setContentPane(cmpInKhoPhieuKhoNhaThuocDieuKhien);
        hopThoai.setSize(1120, 740);
        hopThoai.setMinimumSize(new Dimension(900, 600));
        hopThoai.setLocationRelativeTo(chuSoHuu);
        hopThoai.setVisible(true);
    }

    // Dựng thanh bên
    private JPanel buildSidebar() {
        JPanel pnlInKhoPhieuKhoNhaThuocBen = new JPanel(null);
        pnlInKhoPhieuKhoNhaThuocBen.setPreferredSize(new Dimension(222, 680));
        pnlInKhoPhieuKhoNhaThuocBen.setBackground(new Color(248, 248, 248));
        pnlInKhoPhieuKhoNhaThuocBen.setBorder(new MatteBorder(0, 0, 0, 1, Color.GRAY));

        btnInKhoPhieuKhoNhaThuocIn.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInKhoPhieuKhoNhaThuocIn.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInKhoPhieuKhoNhaThuocIn.setFont(UngDungPhongChu.PHIEU_IN_NUT);
        btnInKhoPhieuKhoNhaThuocIn.setBorder(new LineBorder(new Color(95, 85, 185)));
        place(pnlInKhoPhieuKhoNhaThuocBen, btnInKhoPhieuKhoNhaThuocIn, 6, 7, 110, 86);

        place(pnlInKhoPhieuKhoNhaThuocBen, new JLabel("Bản in"), 122, 9, 44, 22);
        place(pnlInKhoPhieuKhoNhaThuocBen, spnInKhoPhieuKhoNhaThuocBanSao, 168, 7, 46, 24);
        place(pnlInKhoPhieuKhoNhaThuocBen, chkInKhoPhieuKhoNhaThuocInTuDong, 122, 42, 96, 24);
        place(pnlInKhoPhieuKhoNhaThuocBen, chkInKhoPhieuKhoNhaThuocInTiep, 122, 68, 96, 24);

        addLabel(pnlInKhoPhieuKhoNhaThuocBen, "Máy In", 6, 104, true);
        place(pnlInKhoPhieuKhoNhaThuocBen, cmpInKhoPhieuKhoNhaThuocMayIn, 6, 128, 208, 24);
        place(pnlInKhoPhieuKhoNhaThuocBen, cmpInKhoPhieuKhoNhaThuocKhay, 6, 155, 208, 23);

        JButton btnInKhoPhieuKhoNhaThuocCauHinhMayIn = new JButton("<html><u>Cấu hình máy in</u></html>");
        btnInKhoPhieuKhoNhaThuocCauHinhMayIn.setForeground(new Color(55, 50, 180));
        btnInKhoPhieuKhoNhaThuocCauHinhMayIn.setBorderPainted(false);
        btnInKhoPhieuKhoNhaThuocCauHinhMayIn.setContentAreaFilled(false);
        btnInKhoPhieuKhoNhaThuocCauHinhMayIn.setMargin(new Insets(0, 0, 0, 0));
        btnInKhoPhieuKhoNhaThuocCauHinhMayIn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnInKhoPhieuKhoNhaThuocCauHinhMayIn.addActionListener(e -> printerSettings());
        place(pnlInKhoPhieuKhoNhaThuocBen, btnInKhoPhieuKhoNhaThuocCauHinhMayIn, 100, 182, 114, 22);

        addLabel(pnlInKhoPhieuKhoNhaThuocBen, "Tùy Chọn", 6, 214, true);
        place(pnlInKhoPhieuKhoNhaThuocBen, cmpInKhoPhieuKhoNhaThuocPhamVi, 6, 238, 208, 24);
        addLabel(pnlInKhoPhieuKhoNhaThuocBen, "Trang in :", 6, 268, false);
        place(pnlInKhoPhieuKhoNhaThuocBen, txtInKhoPhieuKhoNhaThuocTuoiBenhNhanKhoang, 78, 265, 136, 24);
        place(pnlInKhoPhieuKhoNhaThuocBen, chkInKhoPhieuKhoNhaThuocIn2Mat, 78, 294, 136, 23);

        addLabel(pnlInKhoPhieuKhoNhaThuocBen, "Chiều giấy", 6, 322, false);
        place(pnlInKhoPhieuKhoNhaThuocBen, cmpInKhoPhieuKhoNhaThuocHuongGiay, 6, 345, 208, 24);
        addLabel(pnlInKhoPhieuKhoNhaThuocBen, "Khổ giấy", 6, 376, false);
        place(pnlInKhoPhieuKhoNhaThuocBen, cmpInKhoPhieuKhoNhaThuocGiay, 6, 399, 208, 24);
        place(pnlInKhoPhieuKhoNhaThuocBen, chkInKhoPhieuKhoNhaThuocIn5VaoKhayGiay, 6, 428, 210, 23);

        addLabel(pnlInKhoPhieuKhoNhaThuocBen, "Xuất File...", 6, 462, true);
        btnInKhoPhieuKhoNhaThuocPDF.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInKhoPhieuKhoNhaThuocPDF.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInKhoPhieuKhoNhaThuocPDF.setFont(UngDungPhongChu.PHIEU_IN_NUT);
        btnInKhoPhieuKhoNhaThuocPDF.setBorder(new LineBorder(new Color(95, 85, 185)));
        place(pnlInKhoPhieuKhoNhaThuocBen, btnInKhoPhieuKhoNhaThuocPDF, 6, 490, 98, 66);


        for (Component c : pnlInKhoPhieuKhoNhaThuocBen.getComponents()) {
            if (c != btnInKhoPhieuKhoNhaThuocPDF) {
                c.setFont(c instanceof JLabel && c.getFont().isBold() ? UngDungPhongChu.THAN_DAM : UngDungPhongChu.THAN);
            }
            if (c instanceof JComponent cmpInKhoPhieuKhoNhaThuocJc) {
                cmpInKhoPhieuKhoNhaThuocJc.setOpaque(!(c instanceof JCheckBox) && cmpInKhoPhieuKhoNhaThuocJc.isOpaque());
            }
        }
        btnInKhoPhieuKhoNhaThuocCauHinhMayIn.setFont(UngDungPhongChu.NHO);
        return pnlInKhoPhieuKhoNhaThuocBen;
    }

    // Dựng phía dưới thanh
    private JPanel buildBottomBar() {
        JPanel pnlInKhoPhieuKhoNhaThuocKhung2 = new JPanel(new BorderLayout());
        pnlInKhoPhieuKhoNhaThuocKhung2.setPreferredSize(new Dimension(1000, 40));
        pnlInKhoPhieuKhoNhaThuocKhung2.setBorder(new MatteBorder(1, 0, 0, 0, Color.GRAY));

        JPanel pnlInKhoPhieuKhoNhaThuocTrinhDon = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pnlInKhoPhieuKhoNhaThuocTrinhDon.setPreferredSize(new Dimension(222, 40));
        JButton btnInKhoPhieuKhoNhaThuocDong = new JButton(TiepDonBieuTuong.createMenuIcon());
        btnInKhoPhieuKhoNhaThuocDong.setToolTipText("Đóng cửa sổ xem trước");
        btnInKhoPhieuKhoNhaThuocDong.addActionListener(e -> close());
        pnlInKhoPhieuKhoNhaThuocTrinhDon.add(btnInKhoPhieuKhoNhaThuocDong);
        pnlInKhoPhieuKhoNhaThuocKhung2.add(pnlInKhoPhieuKhoNhaThuocTrinhDon, BorderLayout.WEST);

        JPanel pnlInKhoPhieuKhoNhaThuocTrang = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        JButton btnInKhoPhieuKhoNhaThuocTruoc = new JButton("◀");
        JButton btnInKhoPhieuKhoNhaThuocKeTiep = new JButton("▶");
        btnInKhoPhieuKhoNhaThuocTruoc.setEnabled(false);
        btnInKhoPhieuKhoNhaThuocKeTiep.setEnabled(false);
        pnlInKhoPhieuKhoNhaThuocTrang.add(btnInKhoPhieuKhoNhaThuocTruoc);
        pnlInKhoPhieuKhoNhaThuocTrang.add(spnInKhoPhieuKhoNhaThuocTuoiBenhNhan);
        pnlInKhoPhieuKhoNhaThuocTrang.add(new JLabel("/ 1"));
        pnlInKhoPhieuKhoNhaThuocTrang.add(btnInKhoPhieuKhoNhaThuocKeTiep);
        pnlInKhoPhieuKhoNhaThuocKhung2.add(pnlInKhoPhieuKhoNhaThuocTrang, BorderLayout.CENTER);

        JPanel pnlInKhoPhieuKhoNhaThuocTyLe = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnInKhoPhieuKhoNhaThuocTru = new JButton("−");
        JButton btnInKhoPhieuKhoNhaThuocCong = new JButton("+");
        btnInKhoPhieuKhoNhaThuocTru.addActionListener(e -> sldInKhoPhieuKhoNhaThuocThuPhong.setValue(sldInKhoPhieuKhoNhaThuocThuPhong.getValue() - 10));
        btnInKhoPhieuKhoNhaThuocCong.addActionListener(e -> sldInKhoPhieuKhoNhaThuocThuPhong.setValue(sldInKhoPhieuKhoNhaThuocThuPhong.getValue() + 10));
        sldInKhoPhieuKhoNhaThuocThuPhong.setPreferredSize(new Dimension(220, 24));
        pnlInKhoPhieuKhoNhaThuocTyLe.add(lblInKhoPhieuKhoNhaThuoc100);
        pnlInKhoPhieuKhoNhaThuocTyLe.add(btnInKhoPhieuKhoNhaThuocTru);
        pnlInKhoPhieuKhoNhaThuocTyLe.add(sldInKhoPhieuKhoNhaThuocThuPhong);
        pnlInKhoPhieuKhoNhaThuocTyLe.add(btnInKhoPhieuKhoNhaThuocCong);
        pnlInKhoPhieuKhoNhaThuocKhung2.add(pnlInKhoPhieuKhoNhaThuocTyLe, BorderLayout.EAST);
        return pnlInKhoPhieuKhoNhaThuocKhung2;
    }

    // Đặt vị trí
    private static void place(JPanel pnlInKhoPhieuKhoNhaThuocKhung, Component c, int x, int y, int w, int h) {
        c.setBounds(x, y, w, h);
        pnlInKhoPhieuKhoNhaThuocKhung.add(c);
    }

    // Thêm nhãn
    private static void addLabel(JPanel pnlInKhoPhieuKhoNhaThuocKhung3, String text, int x, int y, boolean bold) {
        JLabel lblInKhoPhieuKhoNhaThuocThongTin = new JLabel(text);
        lblInKhoPhieuKhoNhaThuocThongTin.setFont(bold ? UngDungPhongChu.THAN_DAM : UngDungPhongChu.THAN);
        place(pnlInKhoPhieuKhoNhaThuocKhung3, lblInKhoPhieuKhoNhaThuocThongTin, x, y, 206, 22);
    }

    // Tải danh sách máy in
    private void loadPrinters() {
        btnInKhoPhieuKhoNhaThuocIn.setEnabled(false);
        new SwingWorker<PrintService[], Void>() {
            @Override protected PrintService[] doInBackground() {
                return PrintServiceLookup.lookupPrintServices(null, null);
            }

            @Override protected void done() {
                try {
                    for (PrintService s : get()) cmpInKhoPhieuKhoNhaThuocMayIn.addItem(s);
                    cmpInKhoPhieuKhoNhaThuocMayIn.setRenderer(new DefaultListCellRenderer() {
                        @Override public Component getListCellRendererComponent(JList<?> lstInKhoPhieuKhoNhaThuocDanhSach, Object value,
                                                                                int index, boolean selected, boolean focus) {
                            return super.getListCellRendererComponent(lstInKhoPhieuKhoNhaThuocDanhSach,
                                    value instanceof PrintService s ? s.getName() : "Không có máy in", index, selected, focus);
                        }
                    });
                    PrintService def = PrintServiceLookup.lookupDefaultPrintService();
                    if (def != null) cmpInKhoPhieuKhoNhaThuocMayIn.setSelectedItem(def);
                    btnInKhoPhieuKhoNhaThuocIn.setEnabled(cmpInKhoPhieuKhoNhaThuocMayIn.getItemCount() > 0);
                    updatePrinterOptions();
                    if (chkInKhoPhieuKhoNhaThuocInTuDong.isSelected() && isShowing() && !daDongThanhVien && cmpInKhoPhieuKhoNhaThuocMayIn.getItemCount() > 0) {
                        printPhieuKhoNhaThuoc();
                    }
                } catch (Exception ignored) {
                    btnInKhoPhieuKhoNhaThuocIn.setEnabled(false);
                }
            }
        }.execute();
    }

    // Cập nhật bộ in các tùy chọn
    private void updatePrinterOptions() {
        PrintService svc = (PrintService) cmpInKhoPhieuKhoNhaThuocMayIn.getSelectedItem();
        cmpInKhoPhieuKhoNhaThuocKhay.removeAllItems();
        cmpInKhoPhieuKhoNhaThuocKhay.addItem(null);
        if (svc != null) {
            Object vals = svc.getSupportedAttributeValues(Media.class, null, null);
            if (vals instanceof Media[] phuongTien) {
                for (Media m : phuongTien) if (m instanceof MediaTray t) cmpInKhoPhieuKhoNhaThuocKhay.addItem(t);
            }
        }
        cmpInKhoPhieuKhoNhaThuocKhay.setEnabled(cmpInKhoPhieuKhoNhaThuocKhay.getItemCount() > 1);
        chkInKhoPhieuKhoNhaThuocIn2Mat.setEnabled(svc != null && svc.isAttributeValueSupported(Sides.DUPLEX, null, null));
        if (!chkInKhoPhieuKhoNhaThuocIn2Mat.isEnabled()) chkInKhoPhieuKhoNhaThuocIn2Mat.setSelected(false);
    }

    // Xử lý dimensions
    private double[] dimensions() {
        if (dinhDangDaChon != null) return new double[]{dinhDangDaChon.getWidth(), dinhDangDaChon.getHeight()};
        boolean a4 = cmpInKhoPhieuKhoNhaThuocGiay.getSelectedIndex() == 0 || chkInKhoPhieuKhoNhaThuocIn5VaoKhayGiay.isSelected();
        double w = (a4 ? 210 : 148) / 25.4 * 72;
        double h = (a4 ? 297 : 210) / 25.4 * 72;
        return cmpInKhoPhieuKhoNhaThuocHuongGiay.getSelectedIndex() == 0 ? new double[]{w, h} : new double[]{h, w};
    }

    // Xử lý trang format
    private PageFormat pageFormat() {
        if (dinhDangDaChon != null) return (PageFormat) dinhDangDaChon.clone();
        double[] d = dimensions();
        Paper trangTinh = new Paper();
        trangTinh.setSize(d[0], d[1]);
        trangTinh.setImageableArea(0, 0, d[0], d[1]);
        PageFormat fmt = new PageFormat();
        fmt.setPaper(trangTinh);
        return fmt;
    }

    // Xử lý bộ in cài đặt
    private void printerSettings() {
        PrinterJob congViec = PrinterJob.getPrinterJob();
        PrintService svc = (PrintService) cmpInKhoPhieuKhoNhaThuocMayIn.getSelectedItem();
        try {
            if (svc != null) congViec.setPrintService(svc);
        } catch (PrinterException ignored) {}
        PageFormat keTiep = congViec.pageDialog(pageFormat());
        if (keTiep != null) {
            dinhDangDaChon = keTiep;
            updateXemTruocPhieuKhoNhaThuoc();
        }
    }

    // Cập nhật xem trước
    private void updateXemTruocPhieuKhoNhaThuoc() {
        lblInKhoPhieuKhoNhaThuoc100.setText(sldInKhoPhieuKhoNhaThuocThuPhong.getValue() + "%");
        double[] d = dimensions();
        double tyLe = 1.25 * sldInKhoPhieuKhoNhaThuocThuPhong.getValue() / 100.0;
        cmpInKhoPhieuKhoNhaThuocXemTruoc.setPreferredSize(new Dimension(
                (int) Math.ceil(d[0] * tyLe) + 48,
                (int) Math.ceil(d[1] * tyLe) + 48));
        cmpInKhoPhieuKhoNhaThuocXemTruoc.revalidate();
        cmpInKhoPhieuKhoNhaThuocXemTruoc.repaint();
    }

    // In document
    private void printPhieuKhoNhaThuoc() {
        if (dangBanThanhVien) return;
        PrintService svc = (PrintService) cmpInKhoPhieuKhoNhaThuocMayIn.getSelectedItem();
        if (svc == null) {
            JOptionPane.showMessageDialog(this, "Không tìm thấy máy in khả dụng.", "In phiếu nhập", JOptionPane.WARNING_MESSAGE);
            return;
        }
        dangBanThanhVien = true;
        btnInKhoPhieuKhoNhaThuocIn.setEnabled(false);
        PageFormat fmt = pageFormat();
        int soLuongBanSao = (int) spnInKhoPhieuKhoNhaThuocBanSao.getValue();
        PrintRequestAttributeSet attrs = new HashPrintRequestAttributeSet();
        attrs.add(new Copies(soLuongBanSao));
        if (chkInKhoPhieuKhoNhaThuocIn2Mat.isSelected()) attrs.add(Sides.DUPLEX);
        if (cmpInKhoPhieuKhoNhaThuocKhay.getSelectedItem() instanceof MediaTray khay2) attrs.add(khay2);

        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                PrinterJob congViec = PrinterJob.getPrinterJob();
                congViec.setPrintService(svc);
                congViec.setJobName("PhieuNhap_" + duLieuThanhVien.receiptCode());
                Book datLich = new Book();
                datLich.append(inDuocThanhVien, fmt, 1);
                congViec.setPageable(datLich);
                congViec.print(attrs);
                return null;
            }

            @Override protected void done() {
                dangBanThanhVien = false;
                btnInKhoPhieuKhoNhaThuocIn.setEnabled(cmpInKhoPhieuKhoNhaThuocMayIn.getItemCount() > 0);
                try {
                    get();
                    if (!chkInKhoPhieuKhoNhaThuocInTiep.isSelected()) close();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(PhieuKhoNhaThuocXemTruocKhung.this,
                            "Không thể in phiếu nhập: " + ex.getMessage(), "Lỗi in", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Xuất file PDF
    private void issuePdfPhieuKhoNhaThuoc() {
        if (dangBanThanhVien) return;
        JFileChooser fchInKhoPhieuKhoNhaThuocBoChon = new JFileChooser();
        fchInKhoPhieuKhoNhaThuocBoChon.setSelectedFile(new java.io.File("PhieuNhap_" + safeFileCode(duLieuThanhVien.receiptCode()) + ".pdf"));
        if (fchInKhoPhieuKhoNhaThuocBoChon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path dich = fchInKhoPhieuKhoNhaThuocBoChon.getSelectedFile().toPath();
        if (!dich.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            dich = dich.resolveSibling(dich.getFileName() + ".pdf");
        }
        Path dest = dich;
        PageFormat fmt = pageFormat();
        dangBanThanhVien = true;
        btnInKhoPhieuKhoNhaThuocPDF.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                writePdf(inDuocThanhVien, dest, fmt);
                return null;
            }

            @Override protected void done() {
                dangBanThanhVien = false;
                btnInKhoPhieuKhoNhaThuocPDF.setEnabled(true);
                try {
                    get();
                    JOptionPane.showMessageDialog(PhieuKhoNhaThuocXemTruocKhung.this,
                            "Đã xuất PDF thành công:\n" + dest.toAbsolutePath(),
                            "Xuất PDF", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(PhieuKhoNhaThuocXemTruocKhung.this,
                            "Không thể xuất PDF: " + ex.getMessage(), "Lỗi xuất PDF", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Đóng dữ liệu giao diện
    private void close() {
        daDongThanhVien = true;
        Window w = SwingUtilities.getWindowAncestor(this);
        if (w != null) w.dispose();
    }

    private final class PreviewPanel extends JPanel {
        PreviewPanel() { setBackground(new Color(225, 225, 225)); }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            double[] d = dimensions();
            double tyLe = 1.25 * sldInKhoPhieuKhoNhaThuocThuPhong.getValue() / 100.0;
            int w = (int) Math.round(d[0] * tyLe);
            int h = (int) Math.round(d[1] * tyLe);
            int x = Math.max(20, (getWidth() - w) / 2);
            int y = 20;
            g2.setColor(new Color(170, 170, 170));
            g2.fillRect(x + 3, y + 3, w, h);
            g2.setColor(Color.WHITE);
            g2.fillRect(x, y, w, h);
            g2.setColor(Color.GRAY);
            g2.drawRect(x, y, w, h);
            g2.translate(x, y);
            g2.scale(tyLe, tyLe);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            try {
                inDuocThanhVien.print(g2, pageFormat(), 0);
            } catch (PrinterException ignored) {}
            g2.dispose();
        }
    }

    /** Bộ vẽ trang Phiếu Nhập A4 chuẩn EHC TH_001_A4_PhieuNhapNhaCungCap. */
    static final class ReceiptPrintable implements Printable {
        private final ReceiptPrintData d;
        private final String tieuDeTaiLieu;
        private final String nhanDoiTac;

        ReceiptPrintable(ReceiptPrintData d) {
            this(d, "PHIẾU NHẬP", "Nhà cung cấp: ");
        }

        ReceiptPrintable(ReceiptPrintData d, String documentTitle, String partnerLabel) {
            this.d = d;
            this.tieuDeTaiLieu = documentTitle;
            this.nhanDoiTac = partnerLabel;
        }

        // Vẽ nội dung trang khi thực hiện in
        @Override
        public int print(Graphics graphics, PageFormat pf, int pageIndex) throws PrinterException {
            if (pageIndex > 0) return NO_SUCH_PAGE;
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Color.BLACK);

            double w = pf.getWidth();
            double le = 36;
            double noiDungChieuRong = w - le * 2;
            int trai = (int) le;
            int phai = (int) (w - le);

            Font coChan = new Font("Times New Roman", Font.PLAIN, 10);
            Font coChanDam = coChan.deriveFont(Font.BOLD);
            Font coChanNghieng = coChan.deriveFont(Font.ITALIC);
            Font tieuDeKieuChu = new Font("Times New Roman", Font.BOLD, 16);
            Font tieuDeKieuChu2 = new Font("Times New Roman", Font.BOLD, 11);

            int y = 38;
            // Header row: Warehouse | Quốc hiệu | Số & Ngày lập
            g.setFont(coChan);
            String wh = d.warehouseName() != null && !d.warehouseName().isBlank()
                    ? d.warehouseName().toUpperCase(Locale.ROOT) : "NHÀ THUỐC";
            drawCentered(g, wh, trai + 75, y);

            g.setFont(tieuDeKieuChu2);
            drawCentered(g, "CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM", (int) (w / 2), y);
            g.setFont(coChan);
            drawCentered(g, "Độc lập – Tự do – Hạnh phúc", (int) (w / 2), y + 15);

            g.setFont(coChanNghieng);
            String vanBanSo = "Số: " + safe(d.receiptCode());
            String vanBanNgay = "Ngày lập: " + (d.docDate() != null ? NGAY_GACH_CHEO.format(d.docDate()) : "");
            g.drawString(vanBanSo, phai - g.getFontMetrics().stringWidth(vanBanSo), y);
            g.drawString(vanBanNgay, phai - g.getFontMetrics().stringWidth(vanBanNgay), y + 15);

            // Title
            y += 40;
            g.setFont(tieuDeKieuChu);
            drawCentered(g, tieuDeTaiLieu, (int) (w / 2), y);

            // Supplier & Invoice meta
            y += 28;
            g.setFont(coChanDam);
            g.drawString(nhanDoiTac, trai, y);
            int nhaCungCapNhanChieuRong = g.getFontMetrics().stringWidth(nhanDoiTac);
            g.setFont(coChan);
            g.drawString(safe(d.supplierName()), trai + nhaCungCapNhanChieuRong, y);

            String invNo = safe(d.invoiceNumber());
            String ngayHoaDon = d.invoiceDate() != null ? NGAY_DAU_GACH.format(d.invoiceDate()) : "";
            int hoaDonKhoiX = (int) (w * 0.56);
            g.setFont(coChanDam);
            g.drawString("Số HĐ: ", hoaDonKhoiX, y);
            int soHdW = g.getFontMetrics().stringWidth("Số HĐ: ");
            g.setFont(coChan);
            g.drawString(invNo, hoaDonKhoiX + soHdW, y);

            int hoaDonNgayX = (int) (w * 0.72);
            g.setFont(coChanDam);
            g.drawString("Ngày HĐ: ", hoaDonNgayX, y);
            int ngHdW = g.getFontMetrics().stringWidth("Ngày HĐ: ");
            g.setFont(coChan);
            g.drawString(ngayHoaDon, hoaDonNgayX + ngHdW, y);

            // Table
            y += 18;
            double[] cacTyLe = {0.055, 0.255, 0.08, 0.095, 0.085, 0.095, 0.09, 0.115, 0.13};
            int[] colW = new int[cacTyLe.length];
            int daDung = 0;
            for (int i = 0; i < cacTyLe.length - 1; i++) {
                colW[i] = (int) Math.round(noiDungChieuRong * cacTyLe[i]);
                daDung += colW[i];
            }
            colW[cacTyLe.length - 1] = (int) noiDungChieuRong - daDung;

            String[] cacTieuDe = {"STT", "Tên thuốc, vật tư", "Đơn vị", "Nơi sản\nxuất", "Số lô", "Hạn\ndùng", "Số\nlượng", "Đơn giá\n(đã VAT)", "Thành tiền"};
            int hdrH = 28;
            g.setFont(coChanDam.deriveFont(9.5f));
            int cx = trai;
            for (int i = 0; i < cacTieuDe.length; i++) {
                g.drawRect(cx, y, colW[i], hdrH);
                drawMultilineCentered(g, cacTieuDe[i], cx, y, colW[i], hdrH);
                cx += colW[i];
            }
            y += hdrH;

            g.setFont(coChan.deriveFont(9.5f));
            int dongChieuCao = 19;
            for (int i = 0; i < d.lines().size(); i++) {
                LineData dongChiTiet = d.lines().get(i);
                String[] vals = {
                        String.valueOf(i + 1),
                        safe(dongChiTiet.name()),
                        safe(dongChiTiet.unit()),
                        safe(dongChiTiet.origin()),
                        safe(dongChiTiet.batch()),
                        dongChiTiet.expiry() != null ? NGAY_GACH_CHEO.format(dongChiTiet.expiry()) : "",
                        formatQty(dongChiTiet.quantity()),
                        TIEN_DINH_DANG.format(dongChiTiet.unitPriceWithVat()),
                        TIEN_DINH_DANG.format(dongChiTiet.amount())
                };
                cx = trai;
                for (int c = 0; c < vals.length; c++) {
                    g.drawRect(cx, y, colW[c], dongChieuCao);
                    if (c == 0 || c == 2 || c == 4 || c == 5) {
                        drawCentered(g, clipText(g, vals[c], colW[c] - 4), cx + colW[c] / 2, y + 13);
                    } else if (c >= 6) {
                        drawRight(g, clipText(g, vals[c], colW[c] - 6), cx + colW[c] - 4, y + 13);
                    } else {
                        g.drawString(clipText(g, vals[c], colW[c] - 6), cx + 4, y + 13);
                    }
                    cx += colW[c];
                }
                y += dongChieuCao;
            }

            // Total row inside table
            int nhanKhoang = 0;
            for (int i = 0; i < colW.length - 1; i++) nhanKhoang += colW[i];
            g.drawRect(trai, y, nhanKhoang, dongChieuCao);
            g.drawRect(trai + nhanKhoang, y, colW[colW.length - 1], dongChieuCao);
            g.setFont(coChan.deriveFont(9.5f));
            drawRight(g, "Tổng tiền", trai + nhanKhoang - 6, y + 13);
            drawRight(g, TIEN_DINH_DANG.format(d.totalAmount()), phai - 4, y + 13);
            y += dongChieuCao + 18;

            // Summary lines
            g.setFont(coChan);
            g.drawString("Cộng khoản: ", trai, y);
            int w1 = g.getFontMetrics().stringWidth("Cộng khoản: ");
            g.setFont(coChanDam);
            g.drawString(d.lines().size() + " khoản", trai + w1, y);

            y += 16;
            g.setFont(coChan);
            g.drawString("Tổng tiền: ", trai, y);
            int w2 = g.getFontMetrics().stringWidth("Tổng tiền: ");
            g.setFont(coChanDam.deriveFont(Font.BOLD | Font.ITALIC));
            String cacTu = numberToVietnameseWords(d.totalAmount());
            g.drawString(TIEN_DINH_DANG.format(d.totalAmount()) + " đ - " + cacTu, trai + w2, y);

            // Signature date & 4 columns
            y += 22;
            LocalDate ngayKy = d.docDate() != null ? d.docDate() : LocalDate.now();
            g.setFont(coChanNghieng);
            String ngayThangTiengViet = String.format("Ngày %02d tháng %02d năm %d",
                    ngayKy.getDayOfMonth(), ngayKy.getMonthValue(), ngayKy.getYear());
            drawRight(g, ngayThangTiengViet, phai - 18, y);

            y += 16;
            String[] cacVaiTro = {"Người lập phiếu", "Người nhận", "Kế Toán", "Phụ trách chuyên môn"};
            int chuKyChieuRong = (int) (noiDungChieuRong / 4.0);
            for (int i = 0; i < cacVaiTro.length; i++) {
                int giuaX = trai + chuKyChieuRong * i + chuKyChieuRong / 2;
                g.setFont(coChanDam);
                drawCentered(g, cacVaiTro[i], giuaX, y);
                g.setFont(coChan);
                drawCentered(g, "(Ký, họ tên)", giuaX, y + 13);
            }

            if (d.creatorName() != null && !d.creatorName().isBlank()) {
                g.setFont(coChanDam);
                drawCentered(g, d.creatorName().trim(), trai + chuKyChieuRong / 2, y + 72);
            }

            g.dispose();
            return PAGE_EXISTS;
        }

        // Vẽ căn giữa
        private static void drawCentered(Graphics2D g, String s, int cx, int y) {
            int sw = g.getFontMetrics().stringWidth(s);
            g.drawString(s, cx - sw / 2, y);
        }

        // Vẽ bên phải
        private static void drawRight(Graphics2D g, String s, int rx, int y) {
            int sw = g.getFontMetrics().stringWidth(s);
            g.drawString(s, rx - sw, y);
        }

        // Vẽ multiline căn giữa
        private static void drawMultilineCentered(Graphics2D g, String text, int x, int y, int w, int h) {
            String[] cacDongChiTiet = text.split("\n");
            FontMetrics fm = g.getFontMetrics();
            int tongChieuCao = cacDongChiTiet.length * fm.getHeight();
            int batDauY = y + (h - tongChieuCao) / 2 + fm.getAscent();
            for (int i = 0; i < cacDongChiTiet.length; i++) {
                drawCentered(g, cacDongChiTiet[i], x + w / 2, batDauY + i * fm.getHeight());
            }
        }

        // Xử lý clip nội dung chữ
        private static String clipText(Graphics2D g, String text, int maxW) {
            if (text == null) return "";
            FontMetrics fm = g.getFontMetrics();
            if (fm.stringWidth(text) <= maxW) return text;
            String s = text;
            while (s.length() > 1 && fm.stringWidth(s + "…") > maxW) {
                s = s.substring(0, s.length() - 1);
            }
            return s + "…";
        }
    }

    // Ghi file PDF
    private static void writePdf(Printable doc, Path dest, PageFormat fmt) throws IOException {
        XuatPdfDichVu.recordTrangIn(doc, 1, dest, new int[]{0}, fmt);
    }

    // Lấy giá trị an toàn
    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    // Lấy giá trị an toàn tệp tin mã
    private static String safeFileCode(String code) {
        String c = safe(code).replaceAll("[^A-Za-z0-9_-]", "_");
        return c.isEmpty() ? "PhieuNhap" : c;
    }

    // Định dạng số lượng
    private static String formatQty(BigDecimal v) {
        if (v == null) return "0";
        BigDecimal s = v.stripTrailingZeros();
        return s.scale() <= 0 ? TIEN_DINH_DANG.format(s) : s.toPlainString();
    }

    /** Đọc số tiền sang chữ tiếng Việt (vd: 1,000,000 -> "Một triệu đồng."). */
    public static String numberToVietnameseWords(BigDecimal amount) {
        if (amount == null) return "Không đồng.";
        long n = amount.setScale(0, RoundingMode.HALF_UP).longValue();
        if (n == 0) return "Không đồng.";
        boolean neg = n < 0;
        if (neg) n = -n;
        String[] cacDonVi = {"", " nghìn", " triệu", " tỷ", " nghìn tỷ"};
        List<String> cacNhom = new ArrayList<>();
        int u = 0;
        while (n > 0) {
            int g = (int) (n % 1000);
            if (g > 0) {
                boolean dayDu = n >= 1000;
                cacNhom.add(0, readTriple(g, dayDu) + cacDonVi[Math.min(u, cacDonVi.length - 1)]);
            }
            n /= 1000;
            u++;
        }
        String joined = String.join(" ", cacNhom).replaceAll("\\s+", " ").trim();
        if (joined.isEmpty()) return "Không đồng.";
        String ketQua = (neg ? "Âm " : "") + Character.toUpperCase(joined.charAt(0)) + joined.substring(1) + " đồng.";
        return ketQua;
    }

    // Đọc triple
    private static String readTriple(int n, boolean full) {
        String[] d = {"không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín"};
        int h = n / 100, t = (n / 10) % 10, o = n % 10;
        StringBuilder sb = new StringBuilder();
        if (h > 0 || full) {
            sb.append(d[h]).append(" trăm");
            if (t == 0 && o > 0) sb.append(" lẻ");
        }
        if (t > 1) {
            sb.append(sb.length() > 0 ? " " : "").append(d[t]).append(" mươi");
            if (o == 1) sb.append(" mốt");
            else if (o == 5) sb.append(" lăm");
            else if (o > 0) sb.append(" ").append(d[o]);
        } else if (t == 1) {
            sb.append(sb.length() > 0 ? " " : "").append("mười");
            if (o == 5) sb.append(" lăm");
            else if (o > 0) sb.append(" ").append(d[o]);
        } else if (o > 0) {
            sb.append(sb.length() > 0 ? " " : "").append(d[o]);
        }
        return sb.toString();
    }
}
