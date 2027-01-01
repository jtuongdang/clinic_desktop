package vn.clinicmanagement.desktop.modules.print.inventory.tutruc;

import vn.clinicmanagement.application.cabinet.handler.TuTrucVatTuHandler;
import vn.clinicmanagement.desktop.core.print.PhieuInUi;
import vn.clinicmanagement.desktop.modules.cabinet.*;
import vn.clinicmanagement.desktop.modules.cabinet.components.TuTrucThanhCongCu;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.Bang;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.Kho;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.Phieu;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.*;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocBieuTuong;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/**
 * Màn hình toàn màn hình "PHIẾU NHẬP BÙ CƠ SỐ TỦ TRỰC" mở khi bấm Lưu
 * từ màn hình Nhập Xuất Bù Cơ Số Tủ Trực.
 */
public final class PhieuNhapBuCoSoTuTrucInHopThoai extends JDialog {
    private static final String TIEU_DE = "Phiếu nhập bù cơ số tủ trực";
    private static final Color LUOI = new Color(207, 210, 215);
    private static final Color DA_CHON = new Color(0, 145, 255);
    private static final Color XANH_DUONG_GIA_TRI = new Color(0, 70, 175);
    private static final Color TIEU_DE_DO_THANH_VIEN = new Color(175, 0, 0);
    private static final DateTimeFormatter THOI_GIAN_DINH_DANG = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final DecimalFormat DINH_DANG_SO = createNumFormat();

    private static final String[] CAC_COT = {
            "Trạng Thái", "STT", "Mã Vật Tư", "Tên Vật Tư", "SL Yêu Cầu", "SL Phát",
            "Đơn Giá", "VAT", "Thành Tiền", "SĐK", "Số Lô", "Đơn Vị", "Hạn Sử Dụng"
    };
    private static final int[] COT_CAC_DO_RONG = {85, 45, 95, 250, 80, 70, 80, 55, 90, 80, 75, 65, 95};

    record DongPhieuNhapBu(
            String status, int stt, String code, String name,
            BigDecimal reqQty, BigDecimal issuedQty, BigDecimal unitPrice,
            BigDecimal vat, BigDecimal totalAmount, String regNo,
            String batch, String unit, String expiry
    ) {}

    private final Kho banLeTuTruc;
    private final String tenDonViBanBuon;
    private final String maPhieuThanhVien;
    private final String vanBanDaTaoThoiGian;
    private final boolean pheDuyetCheDo;
    private final ITuTrucRepository duLieuThanhVien;
    private final Phieu phieuThanhVien;
    private final Runnable daLamMoi;
    private ChuyenKho chuyenThanhVien;
    private boolean dangBanThanhVien;
    private UUID khoaDangChoThaoTac;
    private int chuyenTaiTheHe;
    private final List<DongPhieuNhapBu> cacDongChiTietTatCa = new ArrayList<>();
    private List<DongPhieuNhapBu> daHienThi = List.of();

    private final JLabel lblInKhoPhieuNhapBuCoDaGuiYeuCau = new JLabel("Đã gửi yêu cầu");
    private final JLabel lblInKhoPhieuNhapBuCoDaDuyetNgayGiaTri = valueLabel();
    private final JLabel lblInKhoPhieuNhapBuCoGiaTriNguoiDuyet = valueLabel();
    private final JLabel lblInKhoPhieuNhapBuCoGiaTriNgayXuat = valueLabel();
    private final JLabel lblInKhoPhieuNhapBuCoGiaTriNguoiXuat = valueLabel();
    private final JPanel pnlInKhoPhieuNhapBuCoPhaiNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
    final JTextField txtInKhoPhieuNhapBuCoTimKiem = new JTextField() {
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) {
                g.setFont(getFont());
                g.setColor(new Color(102, 102, 81));
                g.drawString("Tìm kiếm (Ctrl+F)", 6,
                        (getHeight() - g.getFontMetrics().getHeight()) / 2 + g.getFontMetrics().getAscent());
            }
        }
    };
    final DefaultTableModel moHinhThanhVien = new DefaultTableModel(CAC_COT, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    final JTable tblInKhoPhieuNhapBuCo;

    public PhieuNhapBuCoSoTuTrucInHopThoai(
            Window owner,ITuTrucRepository data,Kho retailCabinet,Phieu ticket,Bang details,Runnable refreshed) {
        this(owner,
                data,
                retailCabinet,
                ticket == null ? "" : Objects.toString(ticket.viTri(), ""),
                ticket == null ? "" : Objects.toString(ticket.ma(), ""),
                ticket == null || ticket.thoiDiemTao() == null ? THOI_GIAN_DINH_DANG.format(LocalDateTime.now()) : THOI_GIAN_DINH_DANG.format(ticket.thoiDiemTao()),
                ticket == null ? "Đã gửi yêu cầu" : TuTrucVatTuManHinh.status(ticket),
                true,ticket,refreshed);
        buildLinesFromBang(details, lblInKhoPhieuNhapBuCoDaGuiYeuCau.getText());
        locDanhSachPhieuNhapBuTuTruc();
    }

    private PhieuNhapBuCoSoTuTrucInHopThoai(
            Window owner,ITuTrucRepository data,Kho retailCabinet,String wholesaleName,String ticketCode,
            String createdTimeText,String initialStatus,boolean approvalMode,Phieu ticket,Runnable refreshed) {
        super(owner, "In — " + TIEU_DE, ModalityType.MODELESS);
        this.banLeTuTruc = retailCabinet;
        this.duLieuThanhVien=data;
        this.phieuThanhVien=ticket;
        this.daLamMoi=refreshed==null?()->{}:refreshed;
        this.tenDonViBanBuon = wholesaleName;
        this.maPhieuThanhVien = (ticketCode == null || ticketCode.isBlank()) ? "—" : ticketCode;
        this.vanBanDaTaoThoiGian = createdTimeText;
        this.pheDuyetCheDo = approvalMode;
        this.lblInKhoPhieuNhapBuCoDaGuiYeuCau.setText(initialStatus);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);

        JPanel pnlInKhoPhieuNhapBuCoTren = new JPanel(new BorderLayout());
        pnlInKhoPhieuNhapBuCoTren.add(buildToolbar(), BorderLayout.NORTH);
        pnlInKhoPhieuNhapBuCoTren.add(buildInfoPanel(), BorderLayout.CENTER);
        add(pnlInKhoPhieuNhapBuCoTren, BorderLayout.NORTH);

        tblInKhoPhieuNhapBuCo = buildTable();
        JScrollPane scrInKhoPhieuNhapBuCoCuon = new JScrollPane(tblInKhoPhieuNhapBuCo,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrInKhoPhieuNhapBuCoCuon.setColumnHeaderView(tblInKhoPhieuNhapBuCo.getTableHeader());
        scrInKhoPhieuNhapBuCoCuon.setBorder(BorderFactory.createLineBorder(LUOI));
        scrInKhoPhieuNhapBuCoCuon.getViewport().setBackground(Color.WHITE);
        add(scrInKhoPhieuNhapBuCoCuon, BorderLayout.CENTER);

        add(buildFooter(), BorderLayout.SOUTH);

        txtInKhoPhieuNhapBuCoTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            // Cập nhật giao diện khi thêm chữ vào ô nhập
            public void insertUpdate(DocumentEvent e) { locDanhSachPhieuNhapBuTuTruc(); }
            // Cập nhật giao diện khi xóa chữ trong ô nhập
            public void removeUpdate(DocumentEvent e) { locDanhSachPhieuNhapBuTuTruc(); }
            // Cập nhật giao diện khi nội dung ô nhập thay đổi
            public void changedUpdate(DocumentEvent e) { locDanhSachPhieuNhapBuTuTruc(); }
        });

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("control F"), "find");
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("meta F"), "find");
        getRootPane().getActionMap().put("find", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            public void actionPerformed(ActionEvent e) {
                txtInKhoPhieuNhapBuCoTimKiem.requestFocusInWindow();
                txtInKhoPhieuNhapBuCoTimKiem.selectAll();
            }
        });
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "closeWindow");
        getRootPane().getActionMap().put("closeWindow", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            public void actionPerformed(ActionEvent e) { dispose(); }
        });
        if(data!=null&&ticket!=null)lamMoiPhieuNhapBuTuTruc();
    }

    // Dựng các dòng từ bang
    private void buildLinesFromBang(Bang details, String lineStatus) {
        if (details == null || details.cacDong() == null) return;
        int stt = 1;
        for (List<Object> r : details.cacDong()) {
            String ma = r.size() > 0 ? Objects.toString(r.get(0), "") : "";
            String ten = r.size() > 1 ? Objects.toString(r.get(1), "") : "";
            String donVi = r.size() > 2 ? Objects.toString(r.get(2), "") : "";
            String lo = r.size() > 3 ? Objects.toString(r.get(3), "") : "";
            String hanDung = r.size() > 4 ? Objects.toString(r.get(4), "") : "";
            BigDecimal qty = toBigDecimal(r.size() > 5 ? r.get(5) : null);
            BigDecimal gia = toBigDecimal(r.size() > 6 ? r.get(6) : null);
            BigDecimal soTien = toBigDecimal(r.size() > 7 ? r.get(7) : null);
            cacDongChiTietTatCa.add(new DongPhieuNhapBu(
                    lineStatus, stt++, ma, ten,
                    qty, qty, gia, BigDecimal.ZERO, soTien,
                    "", lo, donVi, hanDung));
        }
    }

    // Chuyển sang big decimal
    private static BigDecimal toBigDecimal(Object o) {
        if (o instanceof BigDecimal bd) return bd;
        if (o instanceof Number n) return new BigDecimal(n.toString());
        if (o == null) return BigDecimal.ZERO;
        try { return new BigDecimal(o.toString().trim().replace(",", "")); }
        catch (NumberFormatException ex) { return BigDecimal.ZERO; }
    }

    // Dựng thanh công cụ
    private JPanel buildToolbar() {
        JPanel pnlInKhoPhieuNhapBuCoKhung = new JPanel(new BorderLayout());
        pnlInKhoPhieuNhapBuCoKhung.setBackground(new Color(248, 248, 248));
        pnlInKhoPhieuNhapBuCoKhung.setBorder(new MatteBorder(0, 0, 1, 0, LUOI));
        pnlInKhoPhieuNhapBuCoKhung.setPreferredSize(new Dimension(100, 56));

        JPanel pnlInKhoPhieuNhapBuCoTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        pnlInKhoPhieuNhapBuCoTrai.setOpaque(false);

        JButton btnInKhoPhieuNhapBuCoThaoTac3 = new JButton(TuTrucThanhCongCu.scaled(NhaThuocBieuTuong.createMenuIcon(), 22));
        btnInKhoPhieuNhapBuCoThaoTac3.setPreferredSize(new Dimension(40, 48));
        btnInKhoPhieuNhapBuCoThaoTac3.setFocusPainted(false);
        btnInKhoPhieuNhapBuCoThaoTac3.setContentAreaFilled(false);
        btnInKhoPhieuNhapBuCoThaoTac3.setBorder(new EmptyBorder(2, 4, 2, 4));
        btnInKhoPhieuNhapBuCoThaoTac3.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JPopupMenu pumInKhoPhieuNhapBuCoHeThong = new JPopupMenu();
        JMenuItem mniInKhoPhieuNhapBuCoInPhieuNhapBu = new JMenuItem("In phiếu nhập bù");
        mniInKhoPhieuNhapBuCoInPhieuNhapBu.setFont(UngDungPhongChu.THAN);
        mniInKhoPhieuNhapBuCoInPhieuNhapBu.addActionListener(e -> printPhieuNhapBuTuTruc());
        JMenuItem mniInKhoPhieuNhapBuCoXuatPDF2 = new JMenuItem("Xuất PDF");
        mniInKhoPhieuNhapBuCoXuatPDF2.setFont(UngDungPhongChu.THAN);
        mniInKhoPhieuNhapBuCoXuatPDF2.addActionListener(e -> issuePdfPhieuNhapBuTuTruc());
        JMenuItem mniInKhoPhieuNhapBuCoDong = new JMenuItem("Đóng");
        mniInKhoPhieuNhapBuCoDong.setFont(UngDungPhongChu.THAN);
        mniInKhoPhieuNhapBuCoDong.addActionListener(e -> dispose());
        pumInKhoPhieuNhapBuCoHeThong.add(mniInKhoPhieuNhapBuCoInPhieuNhapBu);
        pumInKhoPhieuNhapBuCoHeThong.add(mniInKhoPhieuNhapBuCoXuatPDF2);
        pumInKhoPhieuNhapBuCoHeThong.add(excelMenuItem());
        pumInKhoPhieuNhapBuCoHeThong.addSeparator();
        pumInKhoPhieuNhapBuCoHeThong.add(mniInKhoPhieuNhapBuCoDong);
        btnInKhoPhieuNhapBuCoThaoTac3.addActionListener(e -> pumInKhoPhieuNhapBuCoHeThong.show(btnInKhoPhieuNhapBuCoThaoTac3, 0, btnInKhoPhieuNhapBuCoThaoTac3.getHeight()));

        JButton btnInKhoPhieuNhapBuCoIn = toolBtn("In ▾", printerIcon(), 54);
        JPopupMenu pumInKhoPhieuNhapBuCoIn = new JPopupMenu();
        JMenuItem mniInKhoPhieuNhapBuCoInPhieu = new JMenuItem("In phiếu");
        mniInKhoPhieuNhapBuCoInPhieu.setFont(UngDungPhongChu.THAN);
        mniInKhoPhieuNhapBuCoInPhieu.addActionListener(e -> printPhieuNhapBuTuTruc());
        JMenuItem mniInKhoPhieuNhapBuCoXuatPDF = new JMenuItem("Xuất PDF");
        mniInKhoPhieuNhapBuCoXuatPDF.setFont(UngDungPhongChu.THAN);
        mniInKhoPhieuNhapBuCoXuatPDF.addActionListener(e -> issuePdfPhieuNhapBuTuTruc());
        pumInKhoPhieuNhapBuCoIn.add(mniInKhoPhieuNhapBuCoInPhieu);
        pumInKhoPhieuNhapBuCoIn.add(mniInKhoPhieuNhapBuCoXuatPDF);
        pumInKhoPhieuNhapBuCoIn.add(excelMenuItem());
        btnInKhoPhieuNhapBuCoIn.addActionListener(e -> pumInKhoPhieuNhapBuCoIn.show(btnInKhoPhieuNhapBuCoIn, 0, btnInKhoPhieuNhapBuCoIn.getHeight()));

        JButton btnInKhoPhieuNhapBuCoLamMoi = toolBtn("Làm Mới", refreshIcon(20), 64);
        btnInKhoPhieuNhapBuCoLamMoi.addActionListener(e -> {if(duLieuThanhVien!=null&&phieuThanhVien!=null)lamMoiPhieuNhapBuTuTruc();else locDanhSachPhieuNhapBuTuTruc();});

        JButton btnInKhoPhieuNhapBuCoXemThongTinChiTiet = toolBtn("Xem Thông Tin Chi Tiết", detailIcon(), 138);
        btnInKhoPhieuNhapBuCoXemThongTinChiTiet.addActionListener(e -> hienThiThongTinPhieuNhapBuTuTrucDangChon());

        pnlInKhoPhieuNhapBuCoTrai.add(btnInKhoPhieuNhapBuCoThaoTac3);
        pnlInKhoPhieuNhapBuCoTrai.add(btnInKhoPhieuNhapBuCoIn);
        pnlInKhoPhieuNhapBuCoTrai.add(btnInKhoPhieuNhapBuCoLamMoi);
        pnlInKhoPhieuNhapBuCoTrai.add(btnInKhoPhieuNhapBuCoXemThongTinChiTiet);
        pnlInKhoPhieuNhapBuCoKhung.add(pnlInKhoPhieuNhapBuCoTrai, BorderLayout.WEST);

        JPanel pnlInKhoPhieuNhapBuCoPhai = new JPanel(new GridLayout(2, 1));
        pnlInKhoPhieuNhapBuCoPhai.setOpaque(false);
        pnlInKhoPhieuNhapBuCoPhai.setBorder(new EmptyBorder(4, 8, 4, 16));
        String vanBanTieuDe = pheDuyetCheDo
                ? "PHIẾU NHẬP BÙ CƠ SỐ TỦ TRỰC - " + maPhieuThanhVien
                : "PHIẾU NHẬP BÙ CƠ SỐ TỦ TRỰC  " + maPhieuThanhVien;
        JLabel lblInKhoPhieuNhapBuCoTieuDe = new JLabel(vanBanTieuDe, SwingConstants.RIGHT);
        lblInKhoPhieuNhapBuCoTieuDe.setFont(UngDungPhongChu.MUC);
        lblInKhoPhieuNhapBuCoTieuDe.setForeground(TIEU_DE_DO_THANH_VIEN);
        lblInKhoPhieuNhapBuCoDaGuiYeuCau.setFont(UngDungPhongChu.THAN);
        lblInKhoPhieuNhapBuCoDaGuiYeuCau.setForeground(TIEU_DE_DO_THANH_VIEN);
        lblInKhoPhieuNhapBuCoDaGuiYeuCau.setHorizontalAlignment(SwingConstants.RIGHT);
        pnlInKhoPhieuNhapBuCoPhai.add(lblInKhoPhieuNhapBuCoTieuDe);
        pnlInKhoPhieuNhapBuCoPhai.add(lblInKhoPhieuNhapBuCoDaGuiYeuCau);
        pnlInKhoPhieuNhapBuCoKhung.add(pnlInKhoPhieuNhapBuCoPhai, BorderLayout.EAST);

        return pnlInKhoPhieuNhapBuCoKhung;
    }

    // Dựng thông tin khung
    private JPanel buildInfoPanel() {
        JPanel pnlInKhoPhieuNhapBuCoNoiDung = new JPanel(new GridBagLayout());
        pnlInKhoPhieuNhapBuCoNoiDung.setBackground(new Color(248, 249, 251));
        pnlInKhoPhieuNhapBuCoNoiDung.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, LUOI),
                new EmptyBorder(6, 12, 6, 12)));

        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(2, 4, 2, 16);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;

        String nguoiDung = Objects.toString(NguoiDungPhien.getInstance().getFullName(), "").trim();
        if (nguoiDung.isEmpty()) nguoiDung = "Quản Trị Hệ Thống";
        String tenBanLe = banLeTuTruc == null ? "" : banLeTuTruc.ten();

        addField(pnlInKhoPhieuNhapBuCoNoiDung, gc, 0, 0, "Kho lẻ:", valueLabel(tenBanLe));
        addField(pnlInKhoPhieuNhapBuCoNoiDung, gc, 2, 0, "Ngày lập:", valueLabel(vanBanDaTaoThoiGian));
        addField(pnlInKhoPhieuNhapBuCoNoiDung, gc, 4, 0, "Người lập:", valueLabel(nguoiDung));

        addField(pnlInKhoPhieuNhapBuCoNoiDung, gc, 0, 1, "Ngày duyệt:", lblInKhoPhieuNhapBuCoDaDuyetNgayGiaTri);
        addField(pnlInKhoPhieuNhapBuCoNoiDung, gc, 2, 1, "Người duyệt:", lblInKhoPhieuNhapBuCoGiaTriNguoiDuyet);
        addField(pnlInKhoPhieuNhapBuCoNoiDung, gc, 4, 1, "Kho chẵn:", valueLabel(tenDonViBanBuon));

        addField(pnlInKhoPhieuNhapBuCoNoiDung, gc, 0, 2, "Ngày xuất:", lblInKhoPhieuNhapBuCoGiaTriNgayXuat);
        addField(pnlInKhoPhieuNhapBuCoNoiDung, gc, 2, 2, "Người xuất:", lblInKhoPhieuNhapBuCoGiaTriNguoiXuat);

        return pnlInKhoPhieuNhapBuCoNoiDung;
    }

    // Lấy giá trị nhãn
    private static JLabel valueLabel() {
        return valueLabel("");
    }

    // Lấy giá trị nhãn
    private static JLabel valueLabel(String value) {
        JLabel lblInKhoPhieuNhapBuCoGiaTri2 = new JLabel(value == null || value.isBlank() ? " " : value);
        lblInKhoPhieuNhapBuCoGiaTri2.setFont(UngDungPhongChu.THAN);
        lblInKhoPhieuNhapBuCoGiaTri2.setForeground(XANH_DUONG_GIA_TRI);
        lblInKhoPhieuNhapBuCoGiaTri2.setPreferredSize(new Dimension(170, 20));
        lblInKhoPhieuNhapBuCoGiaTri2.setBorder(new MatteBorder(0, 0, 1, 0, new Color(180, 185, 195)));
        return lblInKhoPhieuNhapBuCoGiaTri2;
    }

    // Thêm ô nhập
    private static void addField(JPanel pnlInKhoPhieuNhapBuCoKhung2, GridBagConstraints gc, int col, int row, String label, JLabel lblInKhoPhieuNhapBuCoGiaTri) {
        gc.gridx = col;
        gc.gridy = row;
        gc.weightx = 0;
        JLabel lblInKhoPhieuNhapBuCoThongTin = new JLabel(label);
        lblInKhoPhieuNhapBuCoThongTin.setFont(UngDungPhongChu.THAN);
        lblInKhoPhieuNhapBuCoThongTin.setPreferredSize(new Dimension(78, 20));
        pnlInKhoPhieuNhapBuCoKhung2.add(lblInKhoPhieuNhapBuCoThongTin, gc);

        gc.gridx = col + 1;
        gc.weightx = 1.0;
        pnlInKhoPhieuNhapBuCoKhung2.add(lblInKhoPhieuNhapBuCoGiaTri, gc);
    }

    // Dựng bảng
    private JTable buildTable() {
        JTable tblInKhoPhieuNhapBuCoDanhSach = new JTable(moHinhThanhVien) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int y = getRowCount() * getRowHeight();
                g.setColor(LUOI);
                for (int dongChiTiet = y; dongChiTiet < getHeight(); dongChiTiet += getRowHeight()) {
                    g.drawLine(0, dongChiTiet, getWidth(), dongChiTiet);
                }
                int x = 0;
                for (int c = 0; c < getColumnCount(); c++) {
                    x += getColumnModel().getColumn(c).getWidth();
                    g.drawLine(x - 1, y, x - 1, getHeight());
                }
            }
        };
        tblInKhoPhieuNhapBuCoDanhSach.setRowHeight(24);
        tblInKhoPhieuNhapBuCoDanhSach.setFont(UngDungPhongChu.THAN);
        tblInKhoPhieuNhapBuCoDanhSach.setGridColor(LUOI);
        tblInKhoPhieuNhapBuCoDanhSach.setShowGrid(true);
        tblInKhoPhieuNhapBuCoDanhSach.setIntercellSpacing(new Dimension(1, 1));
        tblInKhoPhieuNhapBuCoDanhSach.setFillsViewportHeight(true);
        tblInKhoPhieuNhapBuCoDanhSach.setBackground(Color.WHITE);
        tblInKhoPhieuNhapBuCoDanhSach.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblInKhoPhieuNhapBuCoDanhSach.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        tblInKhoPhieuNhapBuCoDanhSach.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        tblInKhoPhieuNhapBuCoDanhSach.getTableHeader().setPreferredSize(new Dimension(100, 28));
        tblInKhoPhieuNhapBuCoDanhSach.getTableHeader().setReorderingAllowed(false);
        tblInKhoPhieuNhapBuCoDanhSach.getTableHeader().setBackground(new Color(250, 250, 250));

        for (int i = 0; i < COT_CAC_DO_RONG.length; i++) {
            var col = tblInKhoPhieuNhapBuCoDanhSach.getColumnModel().getColumn(i);
            col.setPreferredWidth(COT_CAC_DO_RONG[i]);
            col.setWidth(COT_CAC_DO_RONG[i]);
        }

        tblInKhoPhieuNhapBuCoDanhSach.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblInKhoPhieuNhapBuCoDanhSach2, Object value, boolean selected,
                                                           boolean focus, int row, int column) {
                super.getTableCellRendererComponent(tblInKhoPhieuNhapBuCoDanhSach2, value, selected, false, row, column);
                setFont(UngDungPhongChu.THAN);
                setBorder(new EmptyBorder(0, 5, 0, 5));
                if (column == 1 || column == 9 || column == 10 || column == 11 || column == 12) {
                    setHorizontalAlignment(CENTER);
                } else if (column >= 4 && column <= 8) {
                    setHorizontalAlignment(RIGHT);
                } else {
                    setHorizontalAlignment(LEFT);
                }
                if (selected) {
                    setBackground(DA_CHON);
                    setForeground(Color.WHITE);
                } else {
                    setBackground(Color.WHITE);
                    setForeground(Color.BLACK);
                }
                return this;
            }
        });
        return tblInKhoPhieuNhapBuCoDanhSach;
    }

    // Dựng phần chân
    private JPanel buildFooter() {
        JPanel pnlInKhoPhieuNhapBuCoChanTrang = new JPanel(new BorderLayout());
        pnlInKhoPhieuNhapBuCoChanTrang.setBackground(new Color(245, 246, 248));
        pnlInKhoPhieuNhapBuCoChanTrang.setBorder(new MatteBorder(1, 0, 0, 0, LUOI));
        pnlInKhoPhieuNhapBuCoChanTrang.setPreferredSize(new Dimension(100, 36));

        JPanel pnlInKhoPhieuNhapBuCoTraiTimKiem = new JPanel(new BorderLayout());
        pnlInKhoPhieuNhapBuCoTraiTimKiem.setOpaque(false);
        pnlInKhoPhieuNhapBuCoTraiTimKiem.setBorder(new EmptyBorder(4, 6, 4, 6));
        pnlInKhoPhieuNhapBuCoTraiTimKiem.setPreferredSize(new Dimension(280, 28));
        txtInKhoPhieuNhapBuCoTimKiem.setFont(UngDungPhongChu.THAN);
        txtInKhoPhieuNhapBuCoTimKiem.setBackground(new Color(255, 255, 193));
        txtInKhoPhieuNhapBuCoTimKiem.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(172, 172, 151)),
                new EmptyBorder(0, 6, 0, 4)));
        JButton btnInKhoPhieuNhapBuCoTim = new JButton(TuTrucThanhCongCu.scaled(NhaThuocBieuTuong.createSearchIcon(), 16));
        btnInKhoPhieuNhapBuCoTim.setPreferredSize(new Dimension(26, 24));
        btnInKhoPhieuNhapBuCoTim.addActionListener(e -> locDanhSachPhieuNhapBuTuTruc());
        pnlInKhoPhieuNhapBuCoTraiTimKiem.add(txtInKhoPhieuNhapBuCoTimKiem, BorderLayout.CENTER);
        pnlInKhoPhieuNhapBuCoTraiTimKiem.add(btnInKhoPhieuNhapBuCoTim, BorderLayout.EAST);
        pnlInKhoPhieuNhapBuCoChanTrang.add(pnlInKhoPhieuNhapBuCoTraiTimKiem, BorderLayout.WEST);

        pnlInKhoPhieuNhapBuCoPhaiNut.setOpaque(false);
        rebuildRightButtons();
        pnlInKhoPhieuNhapBuCoChanTrang.add(pnlInKhoPhieuNhapBuCoPhaiNut, BorderLayout.EAST);

        return pnlInKhoPhieuNhapBuCoChanTrang;
    }

    // Dựng lại bên phải các nút bấm
    private void rebuildRightButtons() {
        pnlInKhoPhieuNhapBuCoPhaiNut.removeAll();
        if (duLieuThanhVien != null && chuyenThanhVien != null) {
            JButton btnInKhoPhieuNhapBuCoInPhieu = borderedFooterBtn("In Phiếu", printerIcon());
            btnInKhoPhieuNhapBuCoInPhieu.addActionListener(e -> printPhieuNhapBuTuTruc());pnlInKhoPhieuNhapBuCoPhaiNut.add(btnInKhoPhieuNhapBuCoInPhieu);
            if(Set.of("REQUESTED","PARTIALLY_APPROVED").contains(chuyenThanhVien.trangThai())){
                JButton btnInKhoPhieuNhapBuCoDuyet=footerActionBtn("Duyệt",arrowCircleIcon());btnInKhoPhieuNhapBuCoDuyet.addActionListener(e->approveTatCaPhieuNhapBuTuTruc());pnlInKhoPhieuNhapBuCoPhaiNut.add(btnInKhoPhieuNhapBuCoDuyet);
                JButton btnInKhoPhieuNhapBuCoDuyetDongChon=footerActionBtn("Duyệt dòng chọn",arrowCircleIcon());btnInKhoPhieuNhapBuCoDuyetDongChon.addActionListener(e->approveDongPhieuNhapBuTuTrucDangChon());pnlInKhoPhieuNhapBuCoPhaiNut.add(btnInKhoPhieuNhapBuCoDuyetDongChon);
                JButton btnInKhoPhieuNhapBuCoHuyYeuCau3=footerActionBtn("Hủy Yêu Cầu",redCrossIcon());btnInKhoPhieuNhapBuCoHuyYeuCau3.addActionListener(e->cancelPhieuNhapBuTuTruc());pnlInKhoPhieuNhapBuCoPhaiNut.add(btnInKhoPhieuNhapBuCoHuyYeuCau3);
            }else if(Set.of("APPROVED","PARTIALLY_ISSUED").contains(chuyenThanhVien.trangThai())){
                JButton btnInKhoPhieuNhapBuCoXuatKho=footerActionBtn("Xuất Kho (FEFO)",pinkCheckIcon());btnInKhoPhieuNhapBuCoXuatKho.addActionListener(e->issueKhoTheoPhieuNhapBuTuTruc());pnlInKhoPhieuNhapBuCoPhaiNut.add(btnInKhoPhieuNhapBuCoXuatKho);
                if("APPROVED".equals(chuyenThanhVien.trangThai())){JButton btnInKhoPhieuNhapBuCoHuyYeuCau=footerActionBtn("Hủy Yêu Cầu",redCrossIcon());btnInKhoPhieuNhapBuCoHuyYeuCau.addActionListener(e->cancelPhieuNhapBuTuTruc());pnlInKhoPhieuNhapBuCoPhaiNut.add(btnInKhoPhieuNhapBuCoHuyYeuCau);}
            }
            if(Set.of("ISSUED","PARTIALLY_ISSUED","PARTIALLY_RECEIVED").contains(chuyenThanhVien.trangThai())
                    &&chuyenThanhVien.cacLo().stream().anyMatch(l->l.daXuat().compareTo(l.daNhan())>0)){
                JButton btnInKhoPhieuNhapBuCoNhanVaoTu=footerActionBtn("Nhận vào tủ",pinkCheckIcon());btnInKhoPhieuNhapBuCoNhanVaoTu.addActionListener(e->receiveHangConLaiTheoPhieuNhapBuTuTruc());pnlInKhoPhieuNhapBuCoPhaiNut.add(btnInKhoPhieuNhapBuCoNhanVaoTu);
            }
            if("RECEIVED".equals(chuyenThanhVien.trangThai())){
                JButton btnInKhoPhieuNhapBuCoDaoPhieu=footerActionBtn("Đảo phiếu",redCrossIcon());btnInKhoPhieuNhapBuCoDaoPhieu.addActionListener(e->hoanTacChuyenKhoTuTruc());pnlInKhoPhieuNhapBuCoPhaiNut.add(btnInKhoPhieuNhapBuCoDaoPhieu);
            }
        } else if (!pheDuyetCheDo) {
            JButton btnInKhoPhieuNhapBuCoHuyYeuCau2 = footerActionBtn("Hủy Yêu Cầu", refreshIcon(18));
            btnInKhoPhieuNhapBuCoHuyYeuCau2.addActionListener(e -> cancelPhieuNhapBuTuTruc());
            pnlInKhoPhieuNhapBuCoPhaiNut.add(btnInKhoPhieuNhapBuCoHuyYeuCau2);
        }
        pnlInKhoPhieuNhapBuCoPhaiNut.revalidate();
        pnlInKhoPhieuNhapBuCoPhaiNut.repaint();
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void locDanhSachPhieuNhapBuTuTruc() {
        String q = TuTrucVatTuManHinh.normalize(txtInKhoPhieuNhapBuCoTimKiem.getText());
        daHienThi = cacDongChiTietTatCa.stream()
                .filter(l -> q.isEmpty() || TuTrucVatTuManHinh.normalize(
                        l.code() + " " + l.name() + " " + l.status() + " " + l.batch()).contains(q))
                .toList();
        moHinhThanhVien.setRowCount(0);
        for (DongPhieuNhapBu l : daHienThi) {
            moHinhThanhVien.addRow(new Object[]{
                    l.status(),
                    l.stt(),
                    l.code(),
                    l.name(),
                    DINH_DANG_SO.format(l.reqQty()),
                    DINH_DANG_SO.format(l.issuedQty()),
                    DINH_DANG_SO.format(l.unitPrice()),
                    DINH_DANG_SO.format(l.vat()),
                    DINH_DANG_SO.format(l.totalAmount()),
                    l.regNo(),
                    l.batch(),
                    l.unit(),
                    l.expiry()
            });
        }
    }

    // Hiển thị đang chọn thông tin
    private void hienThiThongTinPhieuNhapBuTuTrucDangChon() {
        int dong = tblInKhoPhieuNhapBuCo.getSelectedRow();
        if (dong < 0 || dong >= daHienThi.size()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một dòng vật tư để xem chi tiết.",
                    "Xem Thông Tin Chi Tiết", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        DongPhieuNhapBu phanTu = daHienThi.get(dong);
        JOptionPane.showMessageDialog(this,
                "Mã vật tư: " + phanTu.code() + "\nTên vật tư: " + phanTu.name()
                        + "\nTrạng thái: " + phanTu.status()
                        + "\nSL yêu cầu: " + DINH_DANG_SO.format(phanTu.reqQty()),
                "Thông Tin Chi Tiết", JOptionPane.INFORMATION_MESSAGE);
    }

    // Hủy request
    private void cancelPhieuNhapBuTuTruc() {
        if(chuyenThanhVien==null)return;
        int xacNhan=JOptionPane.showConfirmDialog(this,"Hủy yêu cầu chưa xuất " + maPhieuThanhVien + "?","Hủy Yêu Cầu",JOptionPane.YES_NO_OPTION);
        if(xacNhan==JOptionPane.YES_OPTION)sendYeuCauChuyenKhoTuTruc(()->new TuTrucVatTuHandler(duLieuThanhVien).cancelPhieuNhapBuTuTruc(command("Hủy yêu cầu")));
    }

    // Duyệt tất cả
    private void approveTatCaPhieuNhapBuTuTruc() {
        if(chuyenThanhVien==null)return;
        var cacDongChiTiet=chuyenThanhVien.cacDong().stream().map(l->new CapDuyet(l.id(),l.duocYeuCau())).toList();
        sendYeuCauChuyenKhoTuTruc(()->new TuTrucVatTuHandler(duLieuThanhVien).approvePhieuNhapBuTuTruc(new LenhDuyet(command("Duyệt phiếu"),cacDongChiTiet)));
    }
    // Duyệt đang chọn dòng
    private void approveDongPhieuNhapBuTuTrucDangChon(){
        int dong=tblInKhoPhieuNhapBuCo.getSelectedRow();if(chuyenThanhVien==null||dong<0||dong>=daHienThi.size()){
            JOptionPane.showMessageDialog(this,"Chọn dòng vật tư cần duyệt.","Duyệt dòng",JOptionPane.INFORMATION_MESSAGE);return;}
        DongPhieuNhapBu daHien=daHienThi.get(dong);int chiSo=daHien.stt()-1;if(chiSo<0||chiSo>=chuyenThanhVien.cacDong().size())return;
        var dongChiTiet=chuyenThanhVien.cacDong().get(chiSo);String giaTri=JOptionPane.showInputDialog(this,"Số lượng duyệt (tối đa "+DINH_DANG_SO.format(dongChiTiet.duocYeuCau())+"):",DINH_DANG_SO.format(dongChiTiet.duocYeuCau().subtract(dongChiTiet.daDuyet())));
        if(giaTri==null)return;
        try{BigDecimal soLuong=new BigDecimal(giaTri.trim().replace(",",""));if(soLuong.signum()<0||soLuong.compareTo(dongChiTiet.duocYeuCau())>0)throw new NumberFormatException();
            sendYeuCauChuyenKhoTuTruc(()->new TuTrucVatTuHandler(duLieuThanhVien).approvePhieuNhapBuTuTruc(new LenhDuyet(command("Duyệt một phần"),List.of(new CapDuyet(dongChiTiet.id(),soLuong)))));
        }catch(NumberFormatException ex){JOptionPane.showMessageDialog(this,"Số lượng duyệt không hợp lệ.","Duyệt dòng",JOptionPane.ERROR_MESSAGE);}
    }

    // Xuất tồn kho
    private void issueKhoTheoPhieuNhapBuTuTruc() {
        sendYeuCauChuyenKhoTuTruc(()->new TuTrucVatTuHandler(duLieuThanhVien).issueKhoTheoPhieuNhapBuTuTruc(new LenhXuat(command("Xuất kho FEFO"),List.of())));
    }

    // Xử lý lệnh xử lý
    private ThaoTac command(String reason){
        var nguCanh=KhamBenhPhienNguCanh.current();
        if(khoaDangChoThaoTac==null)khoaDangChoThaoTac=UUID.randomUUID();
        return new ThaoTac(phieuThanhVien.id(),chuyenThanhVien.phienBan(),khoaDangChoThaoTac,reason,nguCanh);
    }
    // Làm mới chuyển phòng khám
    private void lamMoiPhieuNhapBuTuTruc(){
        var nguCanh=KhamBenhPhienNguCanh.current();
        if(nguCanh==null||phieuThanhVien==null||!"Nhập bù".equalsIgnoreCase(phieuThanhVien.loai()))return;
        int theHe=++chuyenTaiTheHe;
        TuTrucVatTuManHinh.async(()->new TuTrucVatTuHandler(duLieuThanhVien).getThongTinPhieuChuyenKhoTuTruc(nguCanh,banLeTuTruc.id(),phieuThanhVien.id()),value->{
            if(theHe!=chuyenTaiTheHe||!TuTrucVatTuManHinh.current(nguCanh.idPhien().toString()))return;
            chuyenThanhVien=value;cacDongChiTietTatCa.clear();int stt=1;
            for(var dongChiTiet:value.cacDong()){
                String lo=value.cacLo().stream().filter(a->a.idDong()==dongChiTiet.id()).map(LoChuyenKho::lo).distinct().reduce((a,b)->a+", "+b).orElse("");
                cacDongChiTietTatCa.add(new DongPhieuNhapBu(statusText(value.trangThai()),stt++,dongChiTiet.ma(),dongChiTiet.ten(),dongChiTiet.duocYeuCau(),dongChiTiet.daXuat(),BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,"",lo,dongChiTiet.donVi(),""));
            }
            lblInKhoPhieuNhapBuCoDaGuiYeuCau.setText(statusText(value.trangThai()));locDanhSachPhieuNhapBuTuTruc();rebuildRightButtons();daLamMoi.run();
        },error->{if(theHe!=chuyenTaiTheHe||!TuTrucVatTuManHinh.current(nguCanh.idPhien().toString()))return;lblInKhoPhieuNhapBuCoDaGuiYeuCau.setText("Không tải được trạng thái chứng từ");pnlInKhoPhieuNhapBuCoPhaiNut.removeAll();pnlInKhoPhieuNhapBuCoPhaiNut.revalidate();pnlInKhoPhieuNhapBuCoPhaiNut.repaint();});
    }
    // Xử lý trạng thái nội dung chữ
    private static String statusText(String value){return switch(value){case "REQUESTED"->"Chờ duyệt";case "PARTIALLY_APPROVED"->"Duyệt một phần";case "APPROVED"->"Đã duyệt";case "PARTIALLY_ISSUED"->"Xuất một phần";case "ISSUED"->"Đã xuất kho";case "PARTIALLY_RECEIVED"->"Nhận một phần";case "RECEIVED"->"Đã nhập tủ";case "CANCELLED"->"Đã hủy";case "REVERSED"->"Đã đảo";default->value;};}
    // Tiếp nhận outstanding
    private void receiveHangConLaiTheoPhieuNhapBuTuTruc(){
        if(chuyenThanhVien==null)return;
        var cacPhanBo=new ArrayList<PhanBoNhan>();
        for(var lo2:chuyenThanhVien.cacLo()){
            BigDecimal conNo=lo2.daXuat().subtract(lo2.daNhan());if(conNo.signum()<=0)continue;
            String giaTri=JOptionPane.showInputDialog(this,"Lô "+lo2.lo()+" — số lượng thực nhận (tối đa "+DINH_DANG_SO.format(conNo)+"):",DINH_DANG_SO.format(conNo));
            if(giaTri==null)return;
            try{BigDecimal soLuong=new BigDecimal(giaTri.trim().replace(",",""));if(soLuong.signum()<0||soLuong.compareTo(conNo)>0)throw new NumberFormatException();
                String lyDo=null;if(soLuong.compareTo(conNo)<0){lyDo=JOptionPane.showInputDialog(this,"Lý do nhận thiếu/hỏng (bắt buộc):");if(lyDo==null)return;}
                cacPhanBo.add(new PhanBoNhan(lo2.id(),soLuong,lyDo));
            }catch(NumberFormatException ex){JOptionPane.showMessageDialog(this,"Số lượng nhận không hợp lệ.","Nhận vật tư",JOptionPane.ERROR_MESSAGE);return;}
        }
        if(cacPhanBo.isEmpty())return;
        sendYeuCauChuyenKhoTuTruc(()->new TuTrucVatTuHandler(duLieuThanhVien).confirmNhanVatTuTuTruc(new LenhNhan(command("Xác nhận số lượng nhận thực tế"),cacPhanBo)));
    }
    // Xử lý reverse chuyển phòng khám
    private void hoanTacChuyenKhoTuTruc(){
        if(chuyenThanhVien==null)return;
        String lyDo=JOptionPane.showInputDialog(this,"Lý do đảo phiếu (bắt buộc):","Đảo phiếu",JOptionPane.WARNING_MESSAGE);
        if(lyDo==null||lyDo.isBlank())return;
        sendYeuCauChuyenKhoTuTruc(()->new TuTrucVatTuHandler(duLieuThanhVien).reversePhieuNhapBuTuTruc(command(lyDo.trim())));
    }
    // Gửi chuyển phòng khám
    private void sendYeuCauChuyenKhoTuTruc(java.util.function.Supplier<vn.clinicmanagement.application.common.KetQua<ChuyenKho>> operation){
        var nguCanh=KhamBenhPhienNguCanh.current();if(dangBanThanhVien||duLieuThanhVien==null||nguCanh==null)return;
        String phien=nguCanh.idPhien().toString();dangBanThanhVien=true;setTransferButtonsEnabled(false);
        TuTrucVatTuManHinh.async(operation,result->{dangBanThanhVien=false;if(!TuTrucVatTuManHinh.current(phien))return;setTransferButtonsEnabled(true);
            if(result!=null&&result.isSuccess()){khoaDangChoThaoTac=null;lamMoiPhieuNhapBuTuTruc();}
            else {String thongBao=result==null?"Không nhận được kết quả từ máy chủ.":result.getError().map(e->e.thongDiep()).orElse("Thao tác chưa hoàn tất.");lblInKhoPhieuNhapBuCoDaGuiYeuCau.setText(thongBao);rebuildRightButtons();}
        },error->{dangBanThanhVien=false;if(!TuTrucVatTuManHinh.current(phien))return;setTransferButtonsEnabled(true);lblInKhoPhieuNhapBuCoDaGuiYeuCau.setText("Chưa xác nhận được kết quả. Tải lại chứng từ trước khi thử lại.");rebuildRightButtons();});
    }
    // Gán chuyển phòng khám các nút bấm cho phép thao tác
    private void setTransferButtonsEnabled(boolean enabled){for(Component c:pnlInKhoPhieuNhapBuCoPhaiNut.getComponents())c.setEnabled(enabled);}

    // Tạo chân trang thao tác nút
    private static JButton footerActionBtn(String text, Icon icon) {
        JButton btnInKhoPhieuNhapBuCoThaoTac2 = new JButton(text, icon);
        btnInKhoPhieuNhapBuCoThaoTac2.setFont(UngDungPhongChu.THAN);
        btnInKhoPhieuNhapBuCoThaoTac2.setFocusPainted(false);
        btnInKhoPhieuNhapBuCoThaoTac2.setContentAreaFilled(false);
        btnInKhoPhieuNhapBuCoThaoTac2.setBorder(new EmptyBorder(2, 6, 2, 6));
        btnInKhoPhieuNhapBuCoThaoTac2.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btnInKhoPhieuNhapBuCoThaoTac2;
    }

    // Xử lý bordered phần chân nút
    private static JButton borderedFooterBtn(String text, Icon icon) {
        JButton btnInKhoPhieuNhapBuCoThaoTac4 = new JButton(text, icon);
        btnInKhoPhieuNhapBuCoThaoTac4.setFont(UngDungPhongChu.THAN);
        btnInKhoPhieuNhapBuCoThaoTac4.setFocusPainted(false);
        btnInKhoPhieuNhapBuCoThaoTac4.setBackground(new Color(245, 246, 248));
        btnInKhoPhieuNhapBuCoThaoTac4.setBorder(BorderFactory.createCompoundBorder(
                new javax.swing.border.LineBorder(new Color(185, 188, 194)),
                new EmptyBorder(3, 10, 3, 10)));
        btnInKhoPhieuNhapBuCoThaoTac4.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btnInKhoPhieuNhapBuCoThaoTac4;
    }

    // Xử lý doc biểu tượng
    private static Icon readIcon() {
        return new Icon() {
            @Override public int getIconWidth() { return 16; }
            @Override public int getIconHeight() { return 16; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.translate(x, y);
                g.setColor(Color.WHITE);
                g.fillRect(2, 1, 11, 14);
                g.setColor(new Color(70, 120, 185));
                g.drawRect(2, 1, 11, 14);
                g.drawLine(4, 5, 10, 5);
                g.drawLine(4, 8, 10, 8);
                g.drawLine(4, 11, 8, 11);
                g.dispose();
            }
        };
    }

    // Xử lý pink kiểm tra biểu tượng
    private static Icon pinkCheckIcon() {
        return new Icon() {
            @Override public int getIconWidth() { return 16; }
            @Override public int getIconHeight() { return 16; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.translate(x, y);
                g.setColor(new Color(220, 45, 120));
                g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawPolyline(new int[]{2, 6, 14}, new int[]{9, 13, 3}, 3);
                g.dispose();
            }
        };
    }

    // Xử lý red cross biểu tượng
    private static Icon redCrossIcon() {
        return new Icon() {
            @Override public int getIconWidth() { return 16; }
            @Override public int getIconHeight() { return 16; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.translate(x, y);
                g.setColor(new Color(205, 45, 35));
                g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(3, 3, 13, 13);
                g.drawLine(13, 3, 3, 13);
                g.dispose();
            }
        };
    }

    // Xử lý arrow circle biểu tượng
    private static Icon arrowCircleIcon() {
        return new Icon() {
            @Override public int getIconWidth() { return 18; }
            @Override public int getIconHeight() { return 18; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.translate(x, y);
                g.setColor(new Color(0, 70, 140));
                g.setStroke(new BasicStroke(1.6f));
                g.drawOval(1, 1, 15, 15);
                g.drawLine(5, 9, 12, 9);
                g.drawPolyline(new int[]{9, 13, 9}, new int[]{6, 9, 12}, 3);
                g.dispose();
            }
        };
    }

    // In phiếu
    private void printPhieuNhapBuTuTruc() {
        try {
            tblInKhoPhieuNhapBuCo.print(JTable.PrintMode.FIT_WIDTH);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Không in được phiếu.", "In", JOptionPane.WARNING_MESSAGE);
        }
    }

    // Xử lý tool nút
    private void issuePdfPhieuNhapBuTuTruc() {
        PhieuInUi.exportTableAsPdf(this, tblInKhoPhieuNhapBuCo,
                "Phiếu nhập bù tủ trực", "PhieuNhapBuTuTruc");
    }

    private JMenuItem excelMenuItem() {
        JMenuItem mniInKhoPhieuNhapBuCoXuatExcel = new JMenuItem("Xuất Excel");
        mniInKhoPhieuNhapBuCoXuatExcel.setFont(UngDungPhongChu.THAN);
        mniInKhoPhieuNhapBuCoXuatExcel.addActionListener(e -> PhieuInUi.exportTableAsExcel(this, tblInKhoPhieuNhapBuCo,
                "Phiếu nhập bù tủ trực", "", "PhieuNhapBuTuTruc"));
        return mniInKhoPhieuNhapBuCoXuatExcel;
    }

    private static JButton toolBtn(String text, Icon icon, int width) {
        JButton btnInKhoPhieuNhapBuCoThaoTac = new JButton(text, icon);
        btnInKhoPhieuNhapBuCoThaoTac.setFont(UngDungPhongChu.NHO);
        btnInKhoPhieuNhapBuCoThaoTac.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInKhoPhieuNhapBuCoThaoTac.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInKhoPhieuNhapBuCoThaoTac.setIconTextGap(2);
        btnInKhoPhieuNhapBuCoThaoTac.setPreferredSize(new Dimension(width, 48));
        btnInKhoPhieuNhapBuCoThaoTac.setFocusPainted(false);
        btnInKhoPhieuNhapBuCoThaoTac.setContentAreaFilled(false);
        btnInKhoPhieuNhapBuCoThaoTac.setBorder(new EmptyBorder(2, 4, 2, 4));
        btnInKhoPhieuNhapBuCoThaoTac.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btnInKhoPhieuNhapBuCoThaoTac;
    }

    // Tạo num format
    private static DecimalFormat createNumFormat() {
        DecimalFormatSymbols sym = new DecimalFormatSymbols(Locale.forLanguageTag("vi-VN"));
        return new DecimalFormat("#,##0.###", sym);
    }

    // Làm mới biểu tượng
    private static Icon refreshIcon(int size) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.translate(x, y);
                g.setColor(new Color(0, 114, 198));
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int m = 2;
                int d = size - m * 2;
                g.drawArc(m, m, d, d, 30, 290);
                int ax = size - m - 2;
                int ay = m + 3;
                g.fillPolygon(new int[]{ax - 4, ax + 2, ax + 1}, new int[]{ay, ay - 3, ay + 4}, 3);
                g.dispose();
            }
        };
    }

    // Xử lý bộ in biểu tượng
    private static Icon printerIcon() {
        return new Icon() {
            @Override public int getIconWidth() { return 20; }
            @Override public int getIconHeight() { return 20; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.translate(x, y);
                g.setColor(new Color(90, 95, 105));
                g.drawRect(5, 2, 10, 5);
                g.setColor(new Color(70, 100, 140));
                g.fillRect(2, 7, 16, 7);
                g.setColor(Color.WHITE);
                g.fillRect(5, 11, 10, 6);
                g.setColor(new Color(90, 95, 105));
                g.drawRect(5, 11, 10, 6);
                g.dispose();
            }
        };
    }

    // Xử lý chi tiết biểu tượng
    private static Icon detailIcon() {
        return new Icon() {
            @Override public int getIconWidth() { return 20; }
            @Override public int getIconHeight() { return 20; }
            @Override public void paintIcon(Component c, Graphics gr, int x, int y) {
                Graphics2D g = (Graphics2D) gr.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.translate(x, y);
                g.setColor(new Color(45, 110, 175));
                g.fillOval(6, 2, 8, 8);
                g.fillRoundRect(3, 11, 14, 7, 6, 6);
                g.dispose();
            }
        };
    }
}
