package vn.clinicmanagement.desktop.modules.print.thungan.thanhtoan;

import vn.clinicmanagement.desktop.modules.billing.*;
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
import java.nio.file.*;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/**
 * Cửa sổ xem trước & in Phiếu Thanh Toán Thuốc (mẫu EHC NT_029_A4_PhieuThanhToanThuoc.doc).
 * Tự mở sau khi Thu Ngân thu tiền hóa đơn có đơn thuốc và có thể mở lại bằng nút In (F7).
 */
public final class PhieuThanhToanThuocXemTruocKhung extends JPanel {

    public record DrugBillLine(
            String name,
            String unit,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal total,
            BigDecimal insurancePay,
            BigDecimal patientPay) {}

    public record DrugBillData(
            String facilityName,
            String patientCode,
            String patientName,
            String birthYear,
            String gender,
            String address,
            String subjectLabel,
            String bhytNumber,
            LocalDate bhytExpiry,
            String departmentRoom,
            String diagnosis,
            LocalDateTime printedAt,
            List<DrugBillLine> lines,
            BigDecimal totalAmount,
            BigDecimal totalInsurance,
            BigDecimal totalPatient) {
        public DrugBillData {
            lines = lines != null ? List.copyOf(lines) : List.of();
            totalAmount = totalAmount != null ? totalAmount : BigDecimal.ZERO;
            totalInsurance = totalInsurance != null ? totalInsurance : BigDecimal.ZERO;
            totalPatient = totalPatient != null ? totalPatient : BigDecimal.ZERO;
        }
    }

    private static final DateTimeFormatter NGAY_GACH_CHEO = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DecimalFormat TIEN_DINH_DANG;
    static {
        DecimalFormatSymbols sym = new DecimalFormatSymbols(Locale.US);
        sym.setGroupingSeparator(',');
        sym.setDecimalSeparator('.');
        TIEN_DINH_DANG = new DecimalFormat("#,##0", sym);
    }

    private final DrugBillData duLieuThanhVien;
    private final DrugBillPrintable inDuocThanhVien;
    private final JComboBox<PrintService> cmpInThuNganPhieuThanhToanThuocMayIn = new JComboBox<>();
    private final JComboBox<MediaTray> cmpInThuNganPhieuThanhToanThuocKhay = new JComboBox<>();
    private final JSpinner spnInThuNganPhieuThanhToanThuocBanSao = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
    private final JCheckBox chkInThuNganPhieuThanhToanThuocInTuDong = new JCheckBox("In tự động");
    private final JCheckBox chkInThuNganPhieuThanhToanThuocInTiep = new JCheckBox("In tiếp");
    private final JCheckBox chkInThuNganPhieuThanhToanThuocIn2Mat = new JCheckBox("In 2 mặt");
    private final JCheckBox chkInThuNganPhieuThanhToanThuocIn5VaoKhayGiay = new JCheckBox("In A5 vào khay giấy A4");
    private final JComboBox<String> cmpInThuNganPhieuThanhToanThuocPhamVi = new JComboBox<>(new String[]{"In tất cả các trang", "Trang hiện tại", "Các trang chỉ định"});
    private final JTextField txtInThuNganPhieuThanhToanThuocTuoiBenhNhanKhoang = new JTextField();
    private final JComboBox<String> cmpInThuNganPhieuThanhToanThuocHuongGiay = new JComboBox<>(new String[]{"Chiều dọc", "Chiều ngang"});
    private final JComboBox<String> cmpInThuNganPhieuThanhToanThuocGiay = new JComboBox<>(new String[]{"A4 (210mm x 297mm)", "A5 (148mm x 210mm)"});
    private final JSpinner spnInThuNganPhieuThanhToanThuocTuoiBenhNhan = new JSpinner(new SpinnerNumberModel(1, 1, 1, 1));
    private final JSlider sldInThuNganPhieuThanhToanThuocThuPhong = new JSlider(40, 200, 100);
    private final JLabel lblInThuNganPhieuThanhToanThuoc100 = new JLabel("100%");
    private final PreviewPanel cmpInThuNganPhieuThanhToanThuocXemTruoc = new PreviewPanel();
    private final JButton btnInThuNganPhieuThanhToanThuocIn = new JButton("In", new PhieuInBieuTuong(false));
    private final JButton btnInThuNganPhieuThanhToanThuocPDF = new JButton("Pdf", new PhieuInBieuTuong(true));
    private PageFormat dinhDangDaChon;
    private boolean dangBanThanhVien;
    private boolean daDongThanhVien;
    private static boolean caiDatInTuDong;
    private static boolean caiDatGiuCuaSoMo;

    public PhieuThanhToanThuocXemTruocKhung(DrugBillData data) {
        this.duLieuThanhVien = Objects.requireNonNull(data, "data");
        this.inDuocThanhVien = new DrugBillPrintable(data);

        setLayout(new BorderLayout());
        setBackground(new Color(240, 240, 240));
        add(buildSidebar(), BorderLayout.WEST);

        JScrollPane scrInThuNganPhieuThanhToanThuocCuon = new JScrollPane(cmpInThuNganPhieuThanhToanThuocXemTruoc);
        scrInThuNganPhieuThanhToanThuocCuon.setBorder(null);
        scrInThuNganPhieuThanhToanThuocCuon.getVerticalScrollBar().setUnitIncrement(22);
        add(scrInThuNganPhieuThanhToanThuocCuon, BorderLayout.CENTER);
        add(buildBottomBar(), BorderLayout.SOUTH);

        btnInThuNganPhieuThanhToanThuocIn.addActionListener(e -> printPhieuThanhToanThuoc());
        btnInThuNganPhieuThanhToanThuocPDF.addActionListener(e -> issuePdfPhieuThanhToanThuoc());
        sldInThuNganPhieuThanhToanThuocThuPhong.addChangeListener(e -> updateXemTruocPhieuThanhToanThuoc());
        cmpInThuNganPhieuThanhToanThuocGiay.addActionListener(e -> { dinhDangDaChon = null; updateXemTruocPhieuThanhToanThuoc(); });
        cmpInThuNganPhieuThanhToanThuocHuongGiay.addActionListener(e -> { dinhDangDaChon = null; updateXemTruocPhieuThanhToanThuoc(); });
        chkInThuNganPhieuThanhToanThuocIn5VaoKhayGiay.addActionListener(e -> { dinhDangDaChon = null; updateXemTruocPhieuThanhToanThuoc(); });
        cmpInThuNganPhieuThanhToanThuocPhamVi.addActionListener(e -> txtInThuNganPhieuThanhToanThuocTuoiBenhNhanKhoang.setEnabled(cmpInThuNganPhieuThanhToanThuocPhamVi.getSelectedIndex() == 2));
        txtInThuNganPhieuThanhToanThuocTuoiBenhNhanKhoang.setEnabled(false);
        cmpInThuNganPhieuThanhToanThuocMayIn.addActionListener(e -> updatePrinterOptions());
        chkInThuNganPhieuThanhToanThuocInTuDong.setSelected(caiDatInTuDong);
        chkInThuNganPhieuThanhToanThuocInTiep.setSelected(caiDatGiuCuaSoMo);
        chkInThuNganPhieuThanhToanThuocInTuDong.addActionListener(e -> caiDatInTuDong = chkInThuNganPhieuThanhToanThuocInTuDong.isSelected());
        chkInThuNganPhieuThanhToanThuocInTiep.addActionListener(e -> caiDatGiuCuaSoMo = chkInThuNganPhieuThanhToanThuocInTiep.isSelected());

        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control P"), "print");
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("meta P"), "print");
        getActionMap().put("print", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { printPhieuThanhToanThuoc(); }
        });

        loadPrinters();
        updateXemTruocPhieuThanhToanThuoc();
    }

    // Hiển thị xem trước hộp thoại
    public static void openXemTruocPhieuThanhToanThuoc(Component parent, DrugBillData data) {
        if (GraphicsEnvironment.isHeadless() || data == null) return;
        Window chuSoHuu = parent != null ? SwingUtilities.getWindowAncestor(parent) : null;
        PhieuThanhToanThuocXemTruocKhung cmpInThuNganPhieuThanhToanThuocDieuKhien = new PhieuThanhToanThuocXemTruocKhung(data);
        JDialog hopThoai = new JDialog(chuSoHuu, "In — Phiếu thanh toán thuốc", Dialog.ModalityType.MODELESS);
        hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        hopThoai.setContentPane(cmpInThuNganPhieuThanhToanThuocDieuKhien);
        GraphicsConfiguration gc = chuSoHuu != null ? chuSoHuu.getGraphicsConfiguration() : null;
        Rectangle manHinh;
        if (gc != null) {
            Rectangle gioiHan = gc.getBounds();
            Insets le = Toolkit.getDefaultToolkit().getScreenInsets(gc);
            manHinh = new Rectangle(gioiHan.x + le.left, gioiHan.y + le.top,
                    gioiHan.width - le.left - le.right,
                    gioiHan.height - le.top - le.bottom);
        } else {
            manHinh = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        }
        hopThoai.setBounds(manHinh);
        hopThoai.setVisible(true);
        SwingUtilities.invokeLater(cmpInThuNganPhieuThanhToanThuocDieuKhien::updateXemTruocPhieuThanhToanThuoc);
    }

    // Dựng thanh bên
    private JPanel buildSidebar() {
        JPanel pnlInThuNganPhieuThanhToanThuocBen = new JPanel(null);
        pnlInThuNganPhieuThanhToanThuocBen.setPreferredSize(new Dimension(270, 680));
        pnlInThuNganPhieuThanhToanThuocBen.setBackground(new Color(248, 248, 248));
        pnlInThuNganPhieuThanhToanThuocBen.setBorder(new MatteBorder(0, 0, 0, 1, Color.GRAY));

        btnInThuNganPhieuThanhToanThuocIn.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInThuNganPhieuThanhToanThuocIn.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInThuNganPhieuThanhToanThuocIn.setFont(UngDungPhongChu.PHIEU_IN_NUT);
        btnInThuNganPhieuThanhToanThuocIn.setBorder(new LineBorder(new Color(95, 85, 185)));
        place(pnlInThuNganPhieuThanhToanThuocBen, btnInThuNganPhieuThanhToanThuocIn, 10, 8, 130, 108);

        place(pnlInThuNganPhieuThanhToanThuocBen, new JLabel("Bản in"), 149, 9, 54, 22);
        place(pnlInThuNganPhieuThanhToanThuocBen, spnInThuNganPhieuThanhToanThuocBanSao, 204, 7, 52, 26);
        place(pnlInThuNganPhieuThanhToanThuocBen, chkInThuNganPhieuThanhToanThuocInTuDong, 149, 42, 110, 26);
        place(pnlInThuNganPhieuThanhToanThuocBen, chkInThuNganPhieuThanhToanThuocInTiep, 149, 72, 110, 26);

        addLabel(pnlInThuNganPhieuThanhToanThuocBen, "Máy In", 8, 136, true);
        place(pnlInThuNganPhieuThanhToanThuocBen, cmpInThuNganPhieuThanhToanThuocMayIn, 8, 159, 248, 30);
        place(pnlInThuNganPhieuThanhToanThuocBen, cmpInThuNganPhieuThanhToanThuocKhay, 8, 192, 248, 28);

        JButton btnInThuNganPhieuThanhToanThuocCauHinhMayIn = new JButton("<html><u>Cấu hình máy in</u></html>");
        btnInThuNganPhieuThanhToanThuocCauHinhMayIn.setForeground(new Color(55, 50, 180));
        btnInThuNganPhieuThanhToanThuocCauHinhMayIn.setBorderPainted(false);
        btnInThuNganPhieuThanhToanThuocCauHinhMayIn.setContentAreaFilled(false);
        btnInThuNganPhieuThanhToanThuocCauHinhMayIn.setMargin(new Insets(0, 0, 0, 0));
        btnInThuNganPhieuThanhToanThuocCauHinhMayIn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnInThuNganPhieuThanhToanThuocCauHinhMayIn.addActionListener(e -> printerSettings());
        place(pnlInThuNganPhieuThanhToanThuocBen, btnInThuNganPhieuThanhToanThuocCauHinhMayIn, 134, 224, 122, 24);

        addLabel(pnlInThuNganPhieuThanhToanThuocBen, "Tùy Chọn", 8, 258, true);
        place(pnlInThuNganPhieuThanhToanThuocBen, cmpInThuNganPhieuThanhToanThuocPhamVi, 8, 282, 248, 30);
        addLabel(pnlInThuNganPhieuThanhToanThuocBen, "Trang in :", 8, 316, false);
        place(pnlInThuNganPhieuThanhToanThuocBen, txtInThuNganPhieuThanhToanThuocTuoiBenhNhanKhoang, 94, 313, 162, 28);
        place(pnlInThuNganPhieuThanhToanThuocBen, chkInThuNganPhieuThanhToanThuocIn2Mat, 94, 345, 162, 26);

        addLabel(pnlInThuNganPhieuThanhToanThuocBen, "Chiều giấy", 8, 379, false);
        place(pnlInThuNganPhieuThanhToanThuocBen, cmpInThuNganPhieuThanhToanThuocHuongGiay, 8, 402, 248, 30);
        addLabel(pnlInThuNganPhieuThanhToanThuocBen, "Khổ giấy", 8, 436, false);
        place(pnlInThuNganPhieuThanhToanThuocBen, cmpInThuNganPhieuThanhToanThuocGiay, 8, 459, 248, 30);
        place(pnlInThuNganPhieuThanhToanThuocBen, chkInThuNganPhieuThanhToanThuocIn5VaoKhayGiay, 8, 492, 250, 27);

        addLabel(pnlInThuNganPhieuThanhToanThuocBen, "Xuất File...", 8, 528, true);
        btnInThuNganPhieuThanhToanThuocPDF.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInThuNganPhieuThanhToanThuocPDF.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInThuNganPhieuThanhToanThuocPDF.setFont(UngDungPhongChu.PHIEU_IN_NUT);
        btnInThuNganPhieuThanhToanThuocPDF.setBorder(new LineBorder(new Color(95, 85, 185)));
        place(pnlInThuNganPhieuThanhToanThuocBen, btnInThuNganPhieuThanhToanThuocPDF, 8, 554, 120, 82);

        for (Component c : pnlInThuNganPhieuThanhToanThuocBen.getComponents()) {
            if (c != btnInThuNganPhieuThanhToanThuocIn && c != btnInThuNganPhieuThanhToanThuocPDF) {
                c.setFont(c instanceof JLabel && c.getFont().isBold() ? UngDungPhongChu.THAN_DAM : UngDungPhongChu.THAN);
            }
            if (c instanceof JComponent cmpInThuNganPhieuThanhToanThuocJc) {
                cmpInThuNganPhieuThanhToanThuocJc.setOpaque(!(c instanceof JCheckBox) && cmpInThuNganPhieuThanhToanThuocJc.isOpaque());
            }
        }
        btnInThuNganPhieuThanhToanThuocCauHinhMayIn.setFont(UngDungPhongChu.NHO);
        return pnlInThuNganPhieuThanhToanThuocBen;
    }

    // Dựng phía dưới thanh
    private JPanel buildBottomBar() {
        JPanel pnlInThuNganPhieuThanhToanThuocKhung2 = new JPanel(new BorderLayout());
        pnlInThuNganPhieuThanhToanThuocKhung2.setPreferredSize(new Dimension(1000, 54));
        pnlInThuNganPhieuThanhToanThuocKhung2.setBorder(new MatteBorder(1, 0, 0, 0, Color.GRAY));

        JPanel pnlInThuNganPhieuThanhToanThuocTrinhDon = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pnlInThuNganPhieuThanhToanThuocTrinhDon.setPreferredSize(new Dimension(270, 54));
        JButton btnInThuNganPhieuThanhToanThuocDong = new JButton(TiepDonBieuTuong.createMenuIcon());
        btnInThuNganPhieuThanhToanThuocDong.setToolTipText("Đóng cửa sổ xem trước");
        btnInThuNganPhieuThanhToanThuocDong.addActionListener(e -> close());
        pnlInThuNganPhieuThanhToanThuocTrinhDon.add(btnInThuNganPhieuThanhToanThuocDong);
        pnlInThuNganPhieuThanhToanThuocKhung2.add(pnlInThuNganPhieuThanhToanThuocTrinhDon, BorderLayout.WEST);

        JPanel pnlInThuNganPhieuThanhToanThuocTrang = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 12));
        JButton btnInThuNganPhieuThanhToanThuocTruoc = new JButton("◀");
        JButton btnInThuNganPhieuThanhToanThuocKeTiep = new JButton("▶");
        btnInThuNganPhieuThanhToanThuocTruoc.setEnabled(false);
        btnInThuNganPhieuThanhToanThuocKeTiep.setEnabled(false);
        pnlInThuNganPhieuThanhToanThuocTrang.add(btnInThuNganPhieuThanhToanThuocTruoc);
        pnlInThuNganPhieuThanhToanThuocTrang.add(spnInThuNganPhieuThanhToanThuocTuoiBenhNhan);
        pnlInThuNganPhieuThanhToanThuocTrang.add(new JLabel("/ 1"));
        pnlInThuNganPhieuThanhToanThuocTrang.add(btnInThuNganPhieuThanhToanThuocKeTiep);
        pnlInThuNganPhieuThanhToanThuocKhung2.add(pnlInThuNganPhieuThanhToanThuocTrang, BorderLayout.CENTER);

        JPanel pnlInThuNganPhieuThanhToanThuocTyLe = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnInThuNganPhieuThanhToanThuocTru = new JButton("−");
        JButton btnInThuNganPhieuThanhToanThuocCong = new JButton("+");
        btnInThuNganPhieuThanhToanThuocTru.addActionListener(e -> sldInThuNganPhieuThanhToanThuocThuPhong.setValue(sldInThuNganPhieuThanhToanThuocThuPhong.getValue() - 10));
        btnInThuNganPhieuThanhToanThuocCong.addActionListener(e -> sldInThuNganPhieuThanhToanThuocThuPhong.setValue(sldInThuNganPhieuThanhToanThuocThuPhong.getValue() + 10));
        sldInThuNganPhieuThanhToanThuocThuPhong.setPreferredSize(new Dimension(300, 24));
        pnlInThuNganPhieuThanhToanThuocTyLe.add(lblInThuNganPhieuThanhToanThuoc100);
        pnlInThuNganPhieuThanhToanThuocTyLe.add(btnInThuNganPhieuThanhToanThuocTru);
        pnlInThuNganPhieuThanhToanThuocTyLe.add(sldInThuNganPhieuThanhToanThuocThuPhong);
        pnlInThuNganPhieuThanhToanThuocTyLe.add(btnInThuNganPhieuThanhToanThuocCong);
        pnlInThuNganPhieuThanhToanThuocKhung2.add(pnlInThuNganPhieuThanhToanThuocTyLe, BorderLayout.EAST);
        return pnlInThuNganPhieuThanhToanThuocKhung2;
    }

    // Đặt vị trí
    private static void place(JPanel pnlInThuNganPhieuThanhToanThuocKhung3, Component c, int x, int y, int w, int h) {
        c.setBounds(x, y, w, h);
        pnlInThuNganPhieuThanhToanThuocKhung3.add(c);
    }

    // Thêm nhãn
    private static void addLabel(JPanel pnlInThuNganPhieuThanhToanThuocKhung, String text, int x, int y, boolean bold) {
        JLabel lblInThuNganPhieuThanhToanThuocThongTin = new JLabel(text);
        lblInThuNganPhieuThanhToanThuocThongTin.setFont(bold ? UngDungPhongChu.THAN_DAM : UngDungPhongChu.THAN);
        place(pnlInThuNganPhieuThanhToanThuocKhung, lblInThuNganPhieuThanhToanThuocThongTin, x, y, 206, 22);
    }

    // Tải danh sách máy in
    private void loadPrinters() {
        btnInThuNganPhieuThanhToanThuocIn.setEnabled(false);
        new SwingWorker<PrintService[], Void>() {
            @Override protected PrintService[] doInBackground() {
                return PrintServiceLookup.lookupPrintServices(null, null);
            }

            @Override protected void done() {
                try {
                    for (PrintService s : get()) cmpInThuNganPhieuThanhToanThuocMayIn.addItem(s);
                    cmpInThuNganPhieuThanhToanThuocMayIn.setRenderer(new DefaultListCellRenderer() {
                        @Override public Component getListCellRendererComponent(JList<?> lstInThuNganPhieuThanhToanThuocDanhSach, Object value,
                                                                                int index, boolean selected, boolean focus) {
                            return super.getListCellRendererComponent(lstInThuNganPhieuThanhToanThuocDanhSach,
                                    value instanceof PrintService s ? s.getName() : "Không có máy in", index, selected, focus);
                        }
                    });
                    PrintService def = PrintServiceLookup.lookupDefaultPrintService();
                    if (def != null) cmpInThuNganPhieuThanhToanThuocMayIn.setSelectedItem(def);
                    btnInThuNganPhieuThanhToanThuocIn.setEnabled(cmpInThuNganPhieuThanhToanThuocMayIn.getItemCount() > 0);
                    updatePrinterOptions();
                    if (chkInThuNganPhieuThanhToanThuocInTuDong.isSelected() && isShowing() && !daDongThanhVien && cmpInThuNganPhieuThanhToanThuocMayIn.getItemCount() > 0) {
                        printPhieuThanhToanThuoc();
                    }
                } catch (Exception ignored) {
                    btnInThuNganPhieuThanhToanThuocIn.setEnabled(false);
                }
            }
        }.execute();
    }

    // Cập nhật bộ in các tùy chọn
    private void updatePrinterOptions() {
        PrintService svc = (PrintService) cmpInThuNganPhieuThanhToanThuocMayIn.getSelectedItem();
        cmpInThuNganPhieuThanhToanThuocKhay.removeAllItems();
        cmpInThuNganPhieuThanhToanThuocKhay.addItem(null);
        if (svc != null) {
            Object vals = svc.getSupportedAttributeValues(Media.class, null, null);
            if (vals instanceof Media[] phuongTien) {
                for (Media m : phuongTien) if (m instanceof MediaTray t) cmpInThuNganPhieuThanhToanThuocKhay.addItem(t);
            }
        }
        cmpInThuNganPhieuThanhToanThuocKhay.setEnabled(cmpInThuNganPhieuThanhToanThuocKhay.getItemCount() > 1);
        chkInThuNganPhieuThanhToanThuocIn2Mat.setEnabled(svc != null && svc.isAttributeValueSupported(Sides.DUPLEX, null, null));
        if (!chkInThuNganPhieuThanhToanThuocIn2Mat.isEnabled()) chkInThuNganPhieuThanhToanThuocIn2Mat.setSelected(false);
    }

    // Xử lý dimensions
    private double[] dimensions() {
        if (dinhDangDaChon != null) return new double[]{dinhDangDaChon.getWidth(), dinhDangDaChon.getHeight()};
        boolean a4 = cmpInThuNganPhieuThanhToanThuocGiay.getSelectedIndex() == 0 || chkInThuNganPhieuThanhToanThuocIn5VaoKhayGiay.isSelected();
        double w = (a4 ? 210 : 148) / 25.4 * 72;
        double h = (a4 ? 297 : 210) / 25.4 * 72;
        return cmpInThuNganPhieuThanhToanThuocHuongGiay.getSelectedIndex() == 0 ? new double[]{w, h} : new double[]{h, w};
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
        PrintService svc = (PrintService) cmpInThuNganPhieuThanhToanThuocMayIn.getSelectedItem();
        try {
            if (svc != null) congViec.setPrintService(svc);
        } catch (PrinterException ignored) {}
        PageFormat keTiep = congViec.pageDialog(pageFormat());
        if (keTiep != null) {
            dinhDangDaChon = keTiep;
            updateXemTruocPhieuThanhToanThuoc();
        }
    }

    // Cập nhật xem trước
    private void updateXemTruocPhieuThanhToanThuoc() {
        lblInThuNganPhieuThanhToanThuoc100.setText(sldInThuNganPhieuThanhToanThuocThuPhong.getValue() + "%");
        double[] d = dimensions();
        double tyLe = previewScale(d);
        cmpInThuNganPhieuThanhToanThuocXemTruoc.setPreferredSize(new Dimension(
                (int) Math.ceil(d[0] * tyLe) + 48,
                (int) Math.ceil(d[1] * tyLe) + 48));
        cmpInThuNganPhieuThanhToanThuocXemTruoc.revalidate();
        cmpInThuNganPhieuThanhToanThuocXemTruoc.repaint();
    }

    // Xem trước scale
    private double previewScale(double[] pageDimensions) {
        double vuaKhung = 1.25;
        Container khungNhin = cmpInThuNganPhieuThanhToanThuocXemTruoc.getParent();
        if (khungNhin instanceof JViewport vptInThuNganPhieuThanhToanThuocHienThi) {
            Dimension phamVi = vptInThuNganPhieuThanhToanThuocHienThi.getExtentSize();
            if (phamVi.width > 0 && phamVi.height > 0) {
                double chieuRongVuaKhung = Math.max(1, phamVi.width - 48) / pageDimensions[0];
                double chieuCaoVuaKhung = Math.max(1, phamVi.height - 48) / pageDimensions[1];
                vuaKhung = Math.min(vuaKhung, Math.min(chieuRongVuaKhung, chieuCaoVuaKhung));
            }
        }
        return vuaKhung * sldInThuNganPhieuThanhToanThuocThuPhong.getValue() / 100.0;
    }

    // In document
    private void printPhieuThanhToanThuoc() {
        if (dangBanThanhVien) return;
        PrintService svc = (PrintService) cmpInThuNganPhieuThanhToanThuocMayIn.getSelectedItem();
        if (svc == null) {
            JOptionPane.showMessageDialog(this, "Không tìm thấy máy in khả dụng.", "In phiếu thanh toán thuốc", JOptionPane.WARNING_MESSAGE);
            return;
        }
        dangBanThanhVien = true;
        btnInThuNganPhieuThanhToanThuocIn.setEnabled(false);
        PageFormat fmt = pageFormat();
        PrintRequestAttributeSet attrs = new HashPrintRequestAttributeSet();
        attrs.add(new Copies((int) spnInThuNganPhieuThanhToanThuocBanSao.getValue()));
        if (chkInThuNganPhieuThanhToanThuocIn2Mat.isSelected()) attrs.add(Sides.DUPLEX);
        if (cmpInThuNganPhieuThanhToanThuocKhay.getSelectedItem() instanceof MediaTray khay2) attrs.add(khay2);

        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                PrinterJob congViec = PrinterJob.getPrinterJob();
                congViec.setPrintService(svc);
                congViec.setJobName("PhieuThanhToanThuoc_" + safeFileCode(duLieuThanhVien.patientCode()));
                Book datLich = new Book();
                datLich.append(inDuocThanhVien, fmt, 1);
                congViec.setPageable(datLich);
                congViec.print(attrs);
                return null;
            }

            @Override protected void done() {
                dangBanThanhVien = false;
                btnInThuNganPhieuThanhToanThuocIn.setEnabled(cmpInThuNganPhieuThanhToanThuocMayIn.getItemCount() > 0);
                try {
                    get();
                    if (!chkInThuNganPhieuThanhToanThuocInTiep.isSelected()) close();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(PhieuThanhToanThuocXemTruocKhung.this,
                            "Không thể in phiếu thanh toán thuốc: " + ex.getMessage(), "Lỗi in", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Xuất file PDF
    private void issuePdfPhieuThanhToanThuoc() {
        if (dangBanThanhVien) return;
        JFileChooser fchInThuNganPhieuThanhToanThuocBoChon = new JFileChooser();
        fchInThuNganPhieuThanhToanThuocBoChon.setSelectedFile(new java.io.File("NT_029_PhieuThanhToanThuoc_" + safeFileCode(duLieuThanhVien.patientCode()) + ".pdf"));
        if (fchInThuNganPhieuThanhToanThuocBoChon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path dich = fchInThuNganPhieuThanhToanThuocBoChon.getSelectedFile().toPath();
        if (!dich.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            dich = dich.resolveSibling(dich.getFileName() + ".pdf");
        }
        Path dest = dich;
        PageFormat fmt = pageFormat();
        dangBanThanhVien = true;
        btnInThuNganPhieuThanhToanThuocPDF.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                writePdf(inDuocThanhVien, dest, fmt);
                return null;
            }

            @Override protected void done() {
                dangBanThanhVien = false;
                btnInThuNganPhieuThanhToanThuocPDF.setEnabled(true);
                try {
                    get();
                    JOptionPane.showMessageDialog(PhieuThanhToanThuocXemTruocKhung.this,
                            "Đã xuất PDF thành công:\n" + dest.toAbsolutePath(),
                            "Xuất PDF", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(PhieuThanhToanThuocXemTruocKhung.this,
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
            double tyLe = previewScale(d);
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

    /** Bộ vẽ trang Phiếu Thanh Toán Thuốc A4 chuẩn EHC NT_029_A4_PhieuThanhToanThuoc.doc. */
    static final class DrugBillPrintable implements Printable {
        private final DrugBillData d;

        DrugBillPrintable(DrugBillData d) { this.d = d; }

        // Vẽ nội dung trang khi thực hiện in
        @Override
        public int print(Graphics graphics, PageFormat pf, int pageIndex) throws PrinterException {
            if (pageIndex > 0) return NO_SUCH_PAGE;
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Color.BLACK);

            double w = pf.getWidth();
            int trai = 36;
            int phai = (int) (w - 36);
            int noiDungChieuRong = phai - trai;

            Font coChan = new Font("Times New Roman", Font.PLAIN, 11);
            Font coChanDam = coChan.deriveFont(Font.BOLD);
            Font coChanNghieng = coChan.deriveFont(Font.ITALIC);
            Font tieuDeKieuChu = new Font("Times New Roman", Font.BOLD, 15);

            int y = 34;
            // Top header: Sở Y Tế / Cơ sở (left) + PID & Barcode (right)
            var coSo = vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current();
            g.setFont(coChan);
            g.drawString(coSo.upperGoverningBody(), trai, y);
            String fac = safe(d.facilityName()).isEmpty() ? coSo.upperFacilityName() : d.facilityName().toUpperCase(Locale.ROOT);
            g.drawString(fac, trai, y + 16);

            String chuoiMaBenhNhan = "PID: " + safe(d.patientCode());
            g.setFont(coChanDam);
            int pidW = g.getFontMetrics().stringWidth(chuoiMaBenhNhan);
            int thanhChieuRong = Math.max(115, pidW + 20);
            int thanhX = phai - thanhChieuRong;
            drawCentered(g, chuoiMaBenhNhan, thanhX + thanhChieuRong / 2, y);
            drawBarcode(g, safe(d.patientCode()), thanhX, y + 5, thanhChieuRong, 24);

            // Title
            y += 42;
            g.setFont(tieuDeKieuChu);
            drawCentered(g, "PHIẾU THANH TOÁN THUỐC", (int) (w / 2), y);

            // Patient details
            y += 28;
            g.setFont(coChan);
            g.drawString("- Họ tên người bệnh: ", trai, y);
            int lw = g.getFontMetrics().stringWidth("- Họ tên người bệnh: ");
            g.setFont(coChanDam);
            g.drawString(safe(d.patientName()).toUpperCase(Locale.ROOT), trai + lw, y);

            g.setFont(coChan);
            String chuoiNamSinhVaGioiTinh = "NS: " + safe(d.birthYear()) + "     " + safe(d.gender());
            g.drawString(chuoiNamSinhVaGioiTinh, (int) (w * 0.62), y);

            y += 17;
            g.drawString("- Địa chỉ: " + safe(d.address()), trai, y);

            y += 17;
            g.drawString("- Đối tượng: " + safe(d.subjectLabel()), trai, y);

            y += 17;
            String bhytDongChiTiet = "- Số thẻ BHYT: " + safe(d.bhytNumber());
            g.drawString(bhytDongChiTiet, trai, y);
            String vanBanHetHan = "- Hạn thẻ đến: " + (d.bhytExpiry() != null ? NGAY_GACH_CHEO.format(d.bhytExpiry()) : "");
            g.drawString(vanBanHetHan, (int) (w * 0.48), y);

            y += 17;
            g.drawString("- Khoa phòng: " + safe(d.departmentRoom()), trai, y);

            y += 17;
            g.drawString("- Chẩn đoán: " + clipText(g, safe(d.diagnosis()), noiDungChieuRong - 70), trai, y);

            // Table with 2-level header (exact NT_029 layout)
            y += 14;
            double[] cacTyLe = {0.39, 0.072, 0.083, 0.104, 0.13, 0.109, 0.112};
            int[] colW = new int[cacTyLe.length];
            int daDung = 0;
            for (int i = 0; i < cacTyLe.length - 1; i++) {
                colW[i] = (int) Math.round(noiDungChieuRong * cacTyLe[i]);
                daDung += colW[i];
            }
            colW[cacTyLe.length - 1] = noiDungChieuRong - daDung;

            int trenTieuDeChieuCao = 40;
            int phuTieuDeChieuCao = 40;
            int dayDuTieuDeChieuCao = trenTieuDeChieuCao + phuTieuDeChieuCao;
            int soDongChieuCao = 26;

            g.setFont(coChanDam.deriveFont(10f));
            int cx = trai;
            String[] duyNhatCacTieuDe = {"Tên thuốc", "Đơn\nvị\ntính", "Số\nlượng", "Đơn giá\n(đồng)", "Thành tiền\n(đồng)"};
            for (int i = 0; i < 5; i++) {
                g.drawRect(cx, y, colW[i], dayDuTieuDeChieuCao);
                drawMultilineCentered(g, duyNhatCacTieuDe[i], cx, y, colW[i], dayDuTieuDeChieuCao);
                cx += colW[i];
            }
            // Merged header: Nguồn thanh toán (đồng) -> BHYT | Người bệnh
            int srcW = colW[5] + colW[6];
            g.drawRect(cx, y, srcW, trenTieuDeChieuCao);
            drawMultilineCentered(g, "Nguồn thanh toán\n(đồng)", cx, y, srcW, trenTieuDeChieuCao);
            g.drawRect(cx, y + trenTieuDeChieuCao, colW[5], phuTieuDeChieuCao);
            drawMultilineCentered(g, "BHYT", cx, y + trenTieuDeChieuCao, colW[5], phuTieuDeChieuCao);
            g.drawRect(cx + colW[5], y + trenTieuDeChieuCao, colW[6], phuTieuDeChieuCao);
            drawMultilineCentered(g, "Người\nbệnh", cx + colW[5], y + trenTieuDeChieuCao, colW[6], phuTieuDeChieuCao);
            y += dayDuTieuDeChieuCao;

            // Column number row (1) .. (7)=(5)-(6)
            g.setFont(coChan.deriveFont(9.5f));
            String[] colNums = {"(1)", "(2)", "(3)", "(4)", "(5)=(3)x(4)", "(6)", "(7)=(5)-(6)"};
            cx = trai;
            for (int i = 0; i < colNums.length; i++) {
                g.drawRect(cx, y, colW[i], soDongChieuCao);
                drawMultilineCentered(g, colNums[i], cx, y, colW[i], soDongChieuCao);
                cx += colW[i];
            }
            y += soDongChieuCao;

            // Data rows
            int dongChieuCao = 24;
            g.setFont(coChan.deriveFont(10f));
            for (int i = 0; i < d.lines().size(); i++) {
                DrugBillLine dongChiTiet = d.lines().get(i);
                String[] vals = {
                        (i + 1) + ". " + safe(dongChiTiet.name()),
                        safe(dongChiTiet.unit()),
                        formatQty(dongChiTiet.quantity()),
                        TIEN_DINH_DANG.format(dongChiTiet.unitPrice()),
                        TIEN_DINH_DANG.format(dongChiTiet.total()),
                        TIEN_DINH_DANG.format(dongChiTiet.insurancePay()),
                        TIEN_DINH_DANG.format(dongChiTiet.patientPay())
                };
                cx = trai;
                for (int c = 0; c < vals.length; c++) {
                    g.drawRect(cx, y, colW[c], dongChieuCao);
                    if (c == 0) {
                        g.drawString(clipText(g, vals[c], colW[c] - 8), cx + 4, y + 17);
                    } else if (c == 1) {
                        drawCentered(g, clipText(g, vals[c], colW[c] - 4), cx + colW[c] / 2, y + 17);
                    } else {
                        drawRight(g, clipText(g, vals[c], colW[c] - 6), cx + colW[c] - 4, y + 17);
                    }
                    cx += colW[c];
                }
                y += dongChieuCao;
            }

            // Total row
            int nhanKhoang = colW[0] + colW[1] + colW[2] + colW[3];
            g.setFont(coChanDam.deriveFont(10.5f));
            g.drawRect(trai, y, nhanKhoang, dongChieuCao + 2);
            g.drawString("Tổng Tiền", trai + 5, y + 17);
            int giaoDich = trai + nhanKhoang;
            BigDecimal[] cacTong = {d.totalAmount(), d.totalInsurance(), d.totalPatient()};
            for (int i = 0; i < 3; i++) {
                g.drawRect(giaoDich, y, colW[4 + i], dongChieuCao + 2);
                drawRight(g, TIEN_DINH_DANG.format(cacTong[i]), giaoDich + colW[4 + i] - 4, y + 17);
                giaoDich += colW[4 + i];
            }
            y = Math.max(y + dongChieuCao + 28, (int) pf.getHeight() - 65);

            // Signature block bottom right
            LocalDateTime ts = d.printedAt() != null ? d.printedAt() : LocalDateTime.now();
            String ngayChuoi = String.format("%02d:%02d, ngày %02d tháng %02d năm %d",
                    ts.getHour(), ts.getMinute(), ts.getDayOfMonth(), ts.getMonthValue(), ts.getYear());
            int chuKyGiuaX = trai + (int) (noiDungChieuRong * 0.72);
            g.setFont(coChanNghieng);
            drawCentered(g, ngayChuoi, chuKyGiuaX, y);
            g.setFont(coChanDam);
            drawCentered(g, "BÁC SĨ CHỈ ĐỊNH", chuKyGiuaX, y + 20);

            g.dispose();
            return PAGE_EXISTS;
        }

        // Vẽ barcode
        private static void drawBarcode(Graphics2D g, String code, int x, int y, int w, int h) {
            String src = code.isEmpty() ? "00000000" : code;
            int soVach = 48;
            double buoc = (double) w / (soVach * 2);
            int maBam = src.hashCode();
            for (int i = 0; i < soVach; i++) {
                int ch = src.charAt(i % src.length());
                boolean rong = ((ch + i * 7 + maBam) & 3) == 0;
                int bx = x + (int) Math.round(i * buoc * 2);
                int bw = Math.max(1, (int) Math.round(rong ? buoc * 1.45 : buoc * 0.85));
                if (bx + bw <= x + w) {
                    g.fillRect(bx, y, bw, h);
                }
            }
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
        return c.isEmpty() ? "BenhNhan" : c;
    }

    // Định dạng số lượng
    private static String formatQty(BigDecimal v) {
        if (v == null) return "0";
        BigDecimal s = v.stripTrailingZeros();
        return s.scale() <= 0 ? TIEN_DINH_DANG.format(s) : s.toPlainString();
    }
}
