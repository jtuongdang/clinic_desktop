package vn.clinicmanagement.desktop.modules.pharmacy.nhacungcap;

import vn.clinicmanagement.application.inventory.handler.NhapNhaCungCapHandler;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository.*;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.print.inventory.nhathuoc.PhieuKhoNhaThuocXemTruocKhung;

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

import static vn.clinicmanagement.desktop.modules.pharmacy.nhacungcap.ThanhPhanNhapNhaCungCap.*;

/** Màn hình nhập nhà cung cấp kết nối CSDL (lưu tạm / nhập kho và cập nhật danh mục nhà cung cấp). */
public final class NhapThuocTuNhaCungCapBieuMau extends JPanel {
    private final IPhieuNhapNhaCungCapRepository dichVuThanhVien;
    private final Integer banDauMaKho;
    private final Runnable batDaLuu;
    private final PhanQuyenNguCanh xacThucThanhVien = KhamBenhPhienNguCanh.current();

    private final Map<String, JComponent> cacTruongThanhVien = new LinkedHashMap<>();
    private final List<ReceiptLine> cacDongChiTietThanhVien = new ArrayList<>();
    private final JTable tblNhaThuocNhapThuocTuNhaThuoc;
    private final NhapNhaCungCapThanhToanKhung cmpNhaThuocNhapThuocTuNhaToan;
    private final JButton btnNhaThuocNhapThuocTuNhaLuuBanNhap;
    private final JButton btnNhaThuocNhapThuocTuNhaNhapTonKho;
    private final JButton btnNhaThuocNhapThuocTuNhaInPhieuThu;
    private PhieuKhoNhaThuocXemTruocKhung.ReceiptPrintData cuoiDaLuuInDuLieu;
    private JButton btnNhaThuocNhapThuocTuNhaThemDongChiTiet;
    private JButton btnNhaThuocNhapThuocTuNhaGoBoDongChiTiet;
    private final JLabel lblNhaThuocNhapThuocTuNhaTongHoaDon;
    private final JLabel lblNhaThuocNhapThuocTuNhaDaTraHoaDon;
    private final JLabel lblNhaThuocNhapThuocTuNhaCongKhongHoaDon;
    private final JLabel lblNhaThuocNhapThuocTuNhaTrangThaiVien2;
    private JTextField txtNhaThuocNhapThuocTuNhaDocNgay;
    private JTextField txtNhaThuocNhapThuocTuNhaHoaDonNgay;
    private JTextField txtNhaThuocNhapThuocTuNhaHanDungNgay;
    private JTextField txtNhaThuocNhapThuocTuNhaHanDungThang;
    private JTextField txtNhaThuocNhapThuocTuNhaHanDungNam;
    private JPopupMenu pumNhaThuocNhapThuocTuNhaNhaCungCap;
    /** Nhận mục danh sách được chọn để nối màn hình danh mục. */
    private Consumer<String> nhaCungCapTrinhDonBoLangNghe;
    private final String tieuDeTieuDe;
    private boolean dangLuu;
    private boolean daGhiSoThanhVien;
    private boolean dangTaiLaiDanhMuc;
    private boolean dangChanSuKienHopChon;

    public NhapThuocTuNhaCungCapBieuMau() {
        this(null, null, null);
    }

    public NhapThuocTuNhaCungCapBieuMau(IPhieuNhapNhaCungCapRepository service, Integer initialWarehouseId, Runnable onSaved) {
        this(service, initialWarehouseId, onSaved, "NHẬP TỪ NHÀ CUNG CẤP");
    }

    public NhapThuocTuNhaCungCapBieuMau(IPhieuNhapNhaCungCapRepository service, Integer initialWarehouseId, Runnable onSaved, String headingTitle) {
        super(new BorderLayout());
        this.dichVuThanhVien = service;
        this.banDauMaKho = initialWarehouseId;
        this.batDaLuu = onSaved;
        this.tieuDeTieuDe = headingTitle != null && !headingTitle.isBlank() ? headingTitle.toUpperCase(Locale.ROOT) : "NHẬP TỪ NHÀ CUNG CẤP";
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(1240, 680));

        JPanel pnlNhaThuocNhapThuocTuNhaTren = new JPanel();
        pnlNhaThuocNhapThuocTuNhaTren.setOpaque(false);
        pnlNhaThuocNhapThuocTuNhaTren.setLayout(new BoxLayout(pnlNhaThuocNhapThuocTuNhaTren, BoxLayout.Y_AXIS));
        pnlNhaThuocNhapThuocTuNhaTren.add(buildHeading());
        pnlNhaThuocNhapThuocTuNhaTren.add(buildDocumentFields());
        pnlNhaThuocNhapThuocTuNhaTren.add(buildDrugFields());
        add(pnlNhaThuocNhapThuocTuNhaTren, BorderLayout.NORTH);

        tblNhaThuocNhapThuocTuNhaThuoc = table(new String[]{"STT", "Mã thuốc", "Tên thuốc", "Đơn Vị", "Số Lượng", "Giá Mua", "VAT(%)",
                        "Chiết Khấu(%)", "Giá Mua Thực", "Thành Tiền", "SĐK", "Số Lô", "Hạn Sử Dụng", "Giá Bán", "Giá Viện Phí", "Giá BHYT"},
                new int[]{43, 80, 186, 68, 69, 65, 57, 89, 87, 83, 46, 69, 91, 77, 89, 77});
        tblNhaThuocNhapThuocTuNhaThuoc.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) loadNhaThuocNhapHangDongDaChonVaoBieuMau();
            }
        });

        lblNhaThuocNhapThuocTuNhaTrangThaiVien2 = new JLabel(" ");
        lblNhaThuocNhapThuocTuNhaTrangThaiVien2.setFont(CHU);
        lblNhaThuocNhapThuocTuNhaTrangThaiVien2.setForeground(new Color(0, 95, 175));

        cmpNhaThuocNhapThuocTuNhaToan = new NhapNhaCungCapThanhToanKhung(
                service, xacThucThanhVien, this::computeBillTotal, this::sameSession,
                this::updateBillSummary, lblNhaThuocNhapThuocTuNhaTrangThaiVien2::setText, this::showInfo);

        JScrollPane scrNhaThuocNhapThuocTuNhaThuoc = scroll(tblNhaThuocNhapThuocTuNhaThuoc, true);
        JSplitPane splNhaThuocNhapThuocTuNhaThan = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, scrNhaThuocNhapThuocTuNhaThuoc, cmpNhaThuocNhapThuocTuNhaToan);
        splNhaThuocNhapThuocTuNhaThan.setBorder(new EmptyBorder(0, 4, 0, 2));
        splNhaThuocNhapThuocTuNhaThan.setDividerSize(4);
        splNhaThuocNhapThuocTuNhaThan.setResizeWeight(1);
        splNhaThuocNhapThuocTuNhaThan.setContinuousLayout(true);
        add(splNhaThuocNhapThuocTuNhaThan, BorderLayout.CENTER);
        splNhaThuocNhapThuocTuNhaThan.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent event) {
                splNhaThuocNhapThuocTuNhaThan.setDividerLocation(Math.max(360, splNhaThuocNhapThuocTuNhaThan.getWidth() - 280));
            }
        });

        JPanel pnlNhaThuocNhapThuocTuNhaChanTrang = new JPanel(new BorderLayout());
        pnlNhaThuocNhapThuocTuNhaChanTrang.setOpaque(false);
        pnlNhaThuocNhapThuocTuNhaChanTrang.setPreferredSize(new Dimension(100, 57));
        pnlNhaThuocNhapThuocTuNhaChanTrang.setBorder(new MatteBorder(1, 0, 0, 0, VIEN));
        JPanel pnlNhaThuocNhapThuocTuNhaTong = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 14));
        pnlNhaThuocNhapThuocTuNhaTong.setOpaque(false);
        JButton btnNhaThuocNhapThuocTuNhaChanTrang = button("", "menu");
        HienThiNhaCungCap.connectSupplierMenu(btnNhaThuocNhapThuocTuNhaChanTrang, pumNhaThuocNhapThuocTuNhaNhaCungCap);
        pnlNhaThuocNhapThuocTuNhaTong.add(btnNhaThuocNhapThuocTuNhaChanTrang);
        lblNhaThuocNhapThuocTuNhaTongHoaDon = amount(Color.RED);
        lblNhaThuocNhapThuocTuNhaDaTraHoaDon = amount(Color.BLUE);
        lblNhaThuocNhapThuocTuNhaCongKhongHoaDon = amount(Color.RED);
        pnlNhaThuocNhapThuocTuNhaTong.add(label("Tổng hóa đơn:"));
        pnlNhaThuocNhapThuocTuNhaTong.add(lblNhaThuocNhapThuocTuNhaTongHoaDon);
        pnlNhaThuocNhapThuocTuNhaTong.add(label("đã thanh toán:"));
        pnlNhaThuocNhapThuocTuNhaTong.add(lblNhaThuocNhapThuocTuNhaDaTraHoaDon);
        pnlNhaThuocNhapThuocTuNhaTong.add(label("Còn nợ:"));
        pnlNhaThuocNhapThuocTuNhaTong.add(lblNhaThuocNhapThuocTuNhaCongKhongHoaDon);
        pnlNhaThuocNhapThuocTuNhaTong.add(lblNhaThuocNhapThuocTuNhaTrangThaiVien2);
        pnlNhaThuocNhapThuocTuNhaChanTrang.add(pnlNhaThuocNhapThuocTuNhaTong, BorderLayout.CENTER);

        JPanel pnlNhaThuocNhapThuocTuNhaHanhDong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 10));
        pnlNhaThuocNhapThuocTuNhaHanhDong.setOpaque(false);
        btnNhaThuocNhapThuocTuNhaInPhieuThu = button("In Phiếu", "save");
        btnNhaThuocNhapThuocTuNhaInPhieuThu.setEnabled(false);
        btnNhaThuocNhapThuocTuNhaInPhieuThu.addActionListener(e -> openNhaThuocNhapHangXemTruocBanIn());
        btnNhaThuocNhapThuocTuNhaLuuBanNhap = button("Lưu Tạm", "save");
        btnNhaThuocNhapThuocTuNhaNhapTonKho = button("Nhập Kho", "check");
        btnNhaThuocNhapThuocTuNhaLuuBanNhap.addActionListener(e -> saveNhaThuocNhapHangPhieuNhap(false));
        btnNhaThuocNhapThuocTuNhaNhapTonKho.addActionListener(e -> saveNhaThuocNhapHangPhieuNhap(true));
        pnlNhaThuocNhapThuocTuNhaHanhDong.add(btnNhaThuocNhapThuocTuNhaInPhieuThu);
        pnlNhaThuocNhapThuocTuNhaHanhDong.add(btnNhaThuocNhapThuocTuNhaLuuBanNhap);
        pnlNhaThuocNhapThuocTuNhaHanhDong.add(btnNhaThuocNhapThuocTuNhaNhapTonKho);
        pnlNhaThuocNhapThuocTuNhaChanTrang.add(pnlNhaThuocNhapThuocTuNhaHanhDong, BorderLayout.EAST);
        add(pnlNhaThuocNhapThuocTuNhaChanTrang, BorderLayout.SOUTH);

        wireLiveInteractions();
        loadCatalogs();
    }

    // Dựng heading
    private JPanel buildHeading() {
        JPanel pnlNhaThuocNhapThuocTuNhaKhung = new JPanel(new BorderLayout());
        pnlNhaThuocNhapThuocTuNhaKhung.setBackground(Color.WHITE);
        pnlNhaThuocNhapThuocTuNhaKhung.setPreferredSize(new Dimension(1240, 44));
        pnlNhaThuocNhapThuocTuNhaKhung.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        pnlNhaThuocNhapThuocTuNhaKhung.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, VIEN), new EmptyBorder(4, 14, 4, 12)));
        JButton btnNhaThuocNhapThuocTuNhaTrinhDon = button("", "menu");
        pumNhaThuocNhapThuocTuNhaNhaCungCap = HienThiNhaCungCap.buildSupplierMenu(this, () -> nhaCungCapTrinhDonBoLangNghe, this::openNhaThuocNhapHangDanhMucNhaCungCap);
        HienThiNhaCungCap.connectSupplierMenu(btnNhaThuocNhapThuocTuNhaTrinhDon, pumNhaThuocNhapThuocTuNhaNhaCungCap);
        pnlNhaThuocNhapThuocTuNhaKhung.add(btnNhaThuocNhapThuocTuNhaTrinhDon, BorderLayout.WEST);
        JLabel lblNhaThuocNhapThuocTuNhaTieuDe = label(tieuDeTieuDe);
        lblNhaThuocNhapThuocTuNhaTieuDe.setFont(CHU.deriveFont(Font.BOLD, 20));
        lblNhaThuocNhapThuocTuNhaTieuDe.setForeground(new Color(157, 0, 0));
        pnlNhaThuocNhapThuocTuNhaKhung.add(lblNhaThuocNhapThuocTuNhaTieuDe, BorderLayout.EAST);
        return pnlNhaThuocNhapThuocTuNhaKhung;
    }

    /** Đăng ký màn hình sẽ mở khi chọn danh sách thuốc hoặc nhà cung cấp. */
    public void setOnSupplierMenuListener(Consumer<String> listener) {
        nhaCungCapTrinhDonBoLangNghe = listener;
    }

    // Lấy hàm cung cấp dữ liệu menu
    public JPopupMenu getSupplierMenu() { return pumNhaThuocNhapThuocTuNhaNhaCungCap; }

    // Dựng document các ô nhập
    private JPanel buildDocumentFields() {
        MauPanel cmpNhaThuocNhapThuocTuNhaDieuKhien2 = new MauPanel(88);
        cmpNhaThuocNhapThuocTuNhaDieuKhien2.setBorder(new MatteBorder(0, 0, 1, 0, VIEN));
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien2, "Kho thuốc:", combo("Nhà thuốc"), 8, 6, 84, 230, 23);
        txtNhaThuocNhapThuocTuNhaDocNgay = text(today());
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien2, "Ngày lập:", dateBox(txtNhaThuocNhapThuocTuNhaDocNgay), 332, 6, 82, 102, 23);
        txtNhaThuocNhapThuocTuNhaHoaDonNgay = text(today());
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien2, "Ngày HĐ:", dateBox(txtNhaThuocNhapThuocTuNhaHoaDonNgay), 524, 6, 70, 97, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien2, "Số HĐ:", text(""), 700, 6, 78, 91, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien2, "Mã phiếu:", text(""), 876, 6, 72, 91, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien2, "Tên NCC:", combo(""), 1045, 6, 80, 249, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien2, "Địa chỉ:", text(""), 8, 32, 84, 230, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien2, "Mã số thuế:", text(""), 332, 32, 82, 102, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien2, "Nội dung:", text(""), 524, 32, 70, 97, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien2, "Người lập:", text(NguoiDungPhien.getInstance().getFullName()), 700, 32, 78, 261, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien2, "Người giao:", text(""), 1045, 32, 80, 249, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien2, "Ngành khác:", combo(""), 8, 58, 84, 230, 23);
        return cmpNhaThuocNhapThuocTuNhaDieuKhien2;
    }

    // Dựng thuốc các ô nhập
    private JPanel buildDrugFields() {
        MauPanel cmpNhaThuocNhapThuocTuNhaDieuKhien5 = new MauPanel(191);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Tên thuốc:", combo(""), 8, 10, 84, 414, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Mã thuốc:", text(""), 514, 10, 86, 94, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Nồng độ:", text(""), 701, 10, 77, 148, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Hàm lượng:", text(""), 933, 10, 88, 83, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Nước SX:", text(""), 1117, 10, 82, 228, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Hãng SX:", text(""), 8, 36, 84, 250, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Phòng lưu:", combo(""), 357, 36, 89, 177, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "ĐV nhập:", combo(""), 8, 61, 84, 90, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "SL nhập:", number(), 194, 61, 64, 85, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Số lượng:", number(), 357, 61, 89, 85, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Đơn vị tính:", text(""), 544, 61, 79, 85, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Bảo quản:", text(""), 713, 61, 80, 166, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Giá mua:", number(), 8, 86, 84, 90, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "%VAT:", number(), 194, 86, 64, 85, 23);
        JTextField txtNhaThuocNhapThuocTuNhaGiamGia = number();
        txtNhaThuocNhapThuocTuNhaGiamGia.setLayout(new BorderLayout());
        JLabel lblNhaThuocNhapThuocTuNhaBoTinh = label("▦");
        lblNhaThuocNhapThuocTuNhaBoTinh.setForeground(new Color(0, 140, 220));
        lblNhaThuocNhapThuocTuNhaBoTinh.setBorder(new MatteBorder(0, 1, 0, 0, VIEN));
        txtNhaThuocNhapThuocTuNhaGiamGia.add(lblNhaThuocNhapThuocTuNhaBoTinh, BorderLayout.EAST);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Chiết khấu:", txtNhaThuocNhapThuocTuNhaGiamGia, 357, 86, 89, 85, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Giá thực:", number(), 544, 86, 79, 85, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Thành tiền:", number(), 713, 86, 80, 86, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "QĐ thầu:", text(""), 8, 110, 84, 90, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Giá thầu:", text(""), 194, 110, 64, 85, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Nhóm thuốc:", text(""), 357, 110, 89, 85, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Năm thầu:", text(""), 544, 110, 79, 85, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Nhà NK:", text(""), 713, 110, 80, 166, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Số ĐK:", text(""), 8, 134, 84, 90, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Số lô:", text(""), 194, 134, 64, 85, 23);
        JPanel pnlNhaThuocNhapThuocTuNhaHanDung = new JPanel(new GridLayout(1, 3, 1, 0));
        pnlNhaThuocNhapThuocTuNhaHanDung.setOpaque(false);
        txtNhaThuocNhapThuocTuNhaHanDungNgay = text("");
        txtNhaThuocNhapThuocTuNhaHanDungThang = text("");
        txtNhaThuocNhapThuocTuNhaHanDungNam = text("");
        pnlNhaThuocNhapThuocTuNhaHanDung.add(txtNhaThuocNhapThuocTuNhaHanDungNgay);
        pnlNhaThuocNhapThuocTuNhaHanDung.add(txtNhaThuocNhapThuocTuNhaHanDungThang);
        pnlNhaThuocNhapThuocTuNhaHanDung.add(txtNhaThuocNhapThuocTuNhaHanDungNam);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Hạn SD:", pnlNhaThuocNhapThuocTuNhaHanDung, 357, 134, 89, 85, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Giá bán:", number(), 544, 134, 79, 85, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Hết hạn thầu:", text(""), 713, 134, 80, 166, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Giá BHYT:", number(), 8, 159, 84, 90, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Giá VP:", number(), 194, 159, 64, 85, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Giá DV:", number(), 357, 159, 89, 85, 23);
        field(cmpNhaThuocNhapThuocTuNhaDieuKhien5, "Giá NNN:", number(), 544, 159, 79, 85, 23);
        JTextField txtNhaThuocNhapThuocTuNhaNgungHoatDong = text("");
        txtNhaThuocNhapThuocTuNhaNgungHoatDong.setEnabled(false);
        txtNhaThuocNhapThuocTuNhaNgungHoatDong.setBackground(new Color(209, 209, 209));
        cmpNhaThuocNhapThuocTuNhaDieuKhien5.place(txtNhaThuocNhapThuocTuNhaNgungHoatDong, 713, 159, 166, 22);

        btnNhaThuocNhapThuocTuNhaThemDongChiTiet = new JButton("Thêm Dòng (Ctrl+A)");
        btnNhaThuocNhapThuocTuNhaThemDongChiTiet.setFont(CHU);
        btnNhaThuocNhapThuocTuNhaThemDongChiTiet.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnNhaThuocNhapThuocTuNhaThemDongChiTiet.addActionListener(e -> addOrUpdateLine());
        cmpNhaThuocNhapThuocTuNhaDieuKhien5.place(btnNhaThuocNhapThuocTuNhaThemDongChiTiet, 900, 158, 160, 25);

        btnNhaThuocNhapThuocTuNhaGoBoDongChiTiet = new JButton("Xóa Dòng");
        btnNhaThuocNhapThuocTuNhaGoBoDongChiTiet.setFont(CHU);
        btnNhaThuocNhapThuocTuNhaGoBoDongChiTiet.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnNhaThuocNhapThuocTuNhaGoBoDongChiTiet.addActionListener(e -> removeSelectedLine());
        cmpNhaThuocNhapThuocTuNhaDieuKhien5.place(btnNhaThuocNhapThuocTuNhaGoBoDongChiTiet, 1068, 158, 105, 25);

        JButton btnNhaThuocNhapThuocTuNhaNhaCungCap = new JButton("+ Nhà Cung Cấp");
        btnNhaThuocNhapThuocTuNhaNhaCungCap.setFont(CHU);
        btnNhaThuocNhapThuocTuNhaNhaCungCap.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnNhaThuocNhapThuocTuNhaNhaCungCap.addActionListener(e -> openNhaThuocNhapHangDanhMucNhaCungCap());
        cmpNhaThuocNhapThuocTuNhaDieuKhien5.place(btnNhaThuocNhapThuocTuNhaNhaCungCap, 1180, 158, 135, 25);
        return cmpNhaThuocNhapThuocTuNhaDieuKhien5;
    }

    // Kết nối live interactions
    private void wireLiveInteractions() {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ctrl A"), "addLine");
        getActionMap().put("addLine", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { addOrUpdateLine(); }
        });
        comboBox("Tên NCC:").addActionListener(e -> {
            if (dangChanSuKienHopChon) return;
            Object sel = comboBox("Tên NCC:").getSelectedItem();
            if (sel instanceof Supplier s) {
                setText("Địa chỉ:", s.diaChi());
                setText("Mã số thuế:", s.maSoThue());
            }
        });
        comboBox("Tên thuốc:").addActionListener(e -> {
            if (dangChanSuKienHopChon) return;
            Object sel = comboBox("Tên thuốc:").getSelectedItem();
            if (sel instanceof DrugOption d) {
                setText("Mã thuốc:", d.ma());
                setText("Nồng độ:", d.nongDo());
                setText("Hàm lượng:", d.hamLuong());
                setText("Nước SX:", d.quocGia());
                setText("Hãng SX:", d.nhaSanXuat());
                setText("Đơn vị tính:", d.donVi());
                setText("Nhóm thuốc:", d.nhom());
                setText("Số ĐK:", d.dangKy());
                populateIntakeUnits(d, null);
                setText("Giá mua:", formatDecimal(d.donGiaVonMacDinh()));
                setText("Giá bán:", formatDecimal(d.donGiaMacDinh()));
                setText("SL nhập:", "1");
                syncBaseQuantityFromEntry();
                recalculateLineTotals();
            }
        });
        comboBox("ĐV nhập:").addActionListener(e -> {
            if (dangChanSuKienHopChon) return;
            Object thuocDangChon = comboBox("Tên thuốc:").getSelectedItem();
            if (thuocDangChon instanceof DrugOption d) {
                UnitOption u = selectedUnitOption(d);
                setText("Giá mua:", formatDecimal(d.donGiaVonMacDinh().multiply(u.tyLeQuyDoi())));
                syncBaseQuantityFromEntry();
                recalculateLineTotals();
            }
        });
        textField("SL nhập:").getDocument().addDocumentListener(readListener(() -> {
            syncBaseQuantityFromEntry();
            recalculateLineTotals();
        }));
        for (String khoa : List.of("Giá mua:", "%VAT:", "Chiết khấu:")) {
            textField(khoa).getDocument().addDocumentListener(readListener(this::recalculateLineTotals));
        }
        textField("Số lượng:").setEditable(false);
        textField("Đơn vị tính:").setEditable(false);
        textField("Giá thực:").setEditable(false);
        textField("Thành tiền:").setEditable(false);
        textField("Người lập:").setEditable(false);
    }

    // Tải catalogs
    private void loadCatalogs() {
        boolean coDichVu = dichVuThanhVien != null && vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.duocPhep(xacThucThanhVien, "KHO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM);
        btnNhaThuocNhapThuocTuNhaLuuBanNhap.setEnabled(coDichVu);
        btnNhaThuocNhapThuocTuNhaNhapTonKho.setEnabled(coDichVu);
        if (!coDichVu) {
            lblNhaThuocNhapThuocTuNhaTrangThaiVien2.setText(dichVuThanhVien == null ? "Chưa kết nối CSDL nhập kho." : "Cần tài khoản có quyền kho.");
            return;
        }
        dangTaiLaiDanhMuc = true;
        lblNhaThuocNhapThuocTuNhaTrangThaiVien2.setText("Đang tải danh mục kho / NCC / thuốc...");
        new SwingWorker<Object[], Void>() {
            @Override protected Object[] doInBackground() {
                return new Object[]{new NhapNhaCungCapHandler(dichVuThanhVien).getDanhSachKho(xacThucThanhVien), new NhapNhaCungCapHandler(dichVuThanhVien).getDanhSachNhaCungCap(xacThucThanhVien), new NhapNhaCungCapHandler(dichVuThanhVien).getDanhSachThuoc(xacThucThanhVien)};
            }

            @Override protected void done() {
                dangTaiLaiDanhMuc = false;
                if (!sameSession()) return;
                try {
                    Object[] res = get();
                    @SuppressWarnings("unchecked") List<Warehouse> wh = (List<Warehouse>) res[0];
                    @SuppressWarnings("unchecked") List<Supplier> nhaCungCap = (List<Supplier>) res[1];
                    @SuppressWarnings("unchecked") List<DrugOption> dr = (List<DrugOption>) res[2];
                    comboBox("Kho thuốc:").setModel(new DefaultComboBoxModel<>(wh.toArray()));
                    if (banDauMaKho != null) {
                        wh.stream().filter(w -> w.id() == banDauMaKho).findFirst()
                                .ifPresent(w -> comboBox("Kho thuốc:").setSelectedItem(w));
                    }
                    reloadSupplierCombo(nhaCungCap, null);
                    comboBox("Tên thuốc:").setModel(new DefaultComboBoxModel<>(dr.toArray()));
                    if (comboBox("Tên thuốc:").getItemCount() > 0) {
                        comboBox("Tên thuốc:").setSelectedIndex(0);
                    }
                    lblNhaThuocNhapThuocTuNhaTrangThaiVien2.setText(nhaCungCap.isEmpty()
                            ? "Chưa có Nhà Cung Cấp trong CSDL — bấm '+ Nhà Cung Cấp' để tạo."
                            : "Sẵn sàng nhập kho.");
                } catch (Exception ex) {
                    lblNhaThuocNhapThuocTuNhaTrangThaiVien2.setText("Lỗi tải danh mục nhập kho.");
                }
            }
        }.execute();
    }

    /** Nạp lại danh mục thuốc và nhà cung cấp khi quay lại từ màn hình danh mục mà không mất dữ liệu đang nhập. */
    public void refreshCatalogsPreservingSelection() {
        if (dichVuThanhVien == null || !vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.duocPhep(xacThucThanhVien, "KHO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM) || dangLuu || dangTaiLaiDanhMuc) return;
        dangTaiLaiDanhMuc = true;
        Integer maDaChonNhaCungCap = comboBox("Tên NCC:").getSelectedItem() instanceof Supplier s ? s.id() : null;
        Integer maDaChonThuoc = comboBox("Tên thuốc:").getSelectedItem() instanceof DrugOption d ? d.id() : null;
        new SwingWorker<Object[], Void>() {
            @Override protected Object[] doInBackground() {
                return new Object[]{new NhapNhaCungCapHandler(dichVuThanhVien).getDanhSachNhaCungCap(xacThucThanhVien), new NhapNhaCungCapHandler(dichVuThanhVien).getDanhSachThuoc(xacThucThanhVien)};
            }

            @Override protected void done() {
                dangTaiLaiDanhMuc = false;
                if (!sameSession()) return;
                try {
                    Object[] res = get();
                    @SuppressWarnings("unchecked") List<Supplier> nhaCungCap = (List<Supplier>) res[0];
                    @SuppressWarnings("unchecked") List<DrugOption> dr = (List<DrugOption>) res[1];
                    dangChanSuKienHopChon = true;
                    try {
                        JComboBox<Object> cmpNhaThuocNhapThuocTuNhaNhaCungCapHop = comboBox("Tên NCC:");
                        cmpNhaThuocNhapThuocTuNhaNhaCungCapHop.setModel(new DefaultComboBoxModel<>(nhaCungCap.toArray()));
                        if (maDaChonNhaCungCap != null) {
                            nhaCungCap.stream().filter(s -> s.id() == maDaChonNhaCungCap).findFirst().ifPresent(cmpNhaThuocNhapThuocTuNhaNhaCungCapHop::setSelectedItem);
                        } else if (!nhaCungCap.isEmpty()) {
                            cmpNhaThuocNhapThuocTuNhaNhaCungCapHop.setSelectedIndex(0);
                        }
                        if (cmpNhaThuocNhapThuocTuNhaNhaCungCapHop.getSelectedItem() instanceof Supplier s) {
                            setText("Địa chỉ:", s.diaChi());
                            setText("Mã số thuế:", s.maSoThue());
                        }

                        JComboBox<Object> cmpNhaThuocNhapThuocTuNhaThuocHop = comboBox("Tên thuốc:");
                        cmpNhaThuocNhapThuocTuNhaThuocHop.setModel(new DefaultComboBoxModel<>(dr.toArray()));
                        DrugOption matched = null;
                        if (maDaChonThuoc != null) {
                            for (DrugOption phanTu : dr) {
                                if (phanTu.id() == maDaChonThuoc) {
                                    matched = phanTu;
                                    break;
                                }
                            }
                        }
                        if (matched != null) {
                            cmpNhaThuocNhapThuocTuNhaThuocHop.setSelectedItem(matched);
                        } else if (!dr.isEmpty()) {
                            cmpNhaThuocNhapThuocTuNhaThuocHop.setSelectedIndex(0);
                        }
                    } finally {
                        dangChanSuKienHopChon = false;
                    }
                } catch (Exception ignored) {
                    // Giữ nguyên danh mục hiện có nếu tải nền gặp lỗi tạm thời.
                }
            }
        }.execute();
    }

    // Tải lại hàm cung cấp dữ liệu hộp chọn
    private void reloadSupplierCombo(List<Supplier> suppliers, Integer selectId) {
        JComboBox<Object> cmpNhaThuocNhapThuocTuNhaDieuKhien4 = comboBox("Tên NCC:");
        cmpNhaThuocNhapThuocTuNhaDieuKhien4.setModel(new DefaultComboBoxModel<>(suppliers.toArray()));
        if (selectId != null) {
            suppliers.stream().filter(s -> s.id() == selectId).findFirst().ifPresent(cmpNhaThuocNhapThuocTuNhaDieuKhien4::setSelectedItem);
        } else if (!suppliers.isEmpty()) {
            cmpNhaThuocNhapThuocTuNhaDieuKhien4.setSelectedIndex(0);
        }
    }

    // Đổ dữ liệu vào intake units
    private void populateIntakeUnits(DrugOption d, String selectUnit) {
        JComboBox<Object> cmpNhaThuocNhapThuocTuNhaDonViHop = comboBox("ĐV nhập:");
        boolean prev = dangChanSuKienHopChon;
        dangChanSuKienHopChon = true;
        try {
            List<UnitOption> cacDonVi = d.getDonViThuocKhaDung();
            cmpNhaThuocNhapThuocTuNhaDonViHop.setModel(new DefaultComboBoxModel<>(cacDonVi.toArray()));
            if (selectUnit != null && !selectUnit.isBlank()) {
                for (int i = 0; i < cacDonVi.size(); i++) {
                    if (cacDonVi.get(i).donVi().equalsIgnoreCase(selectUnit)) {
                        cmpNhaThuocNhapThuocTuNhaDonViHop.setSelectedIndex(i);
                        return;
                    }
                }
            }
            if (cmpNhaThuocNhapThuocTuNhaDonViHop.getItemCount() > 0) cmpNhaThuocNhapThuocTuNhaDonViHop.setSelectedIndex(0);
        } finally {
            dangChanSuKienHopChon = prev;
        }
    }

    // Xử lý đang chọn đơn vị tính tùy chọn
    private UnitOption selectedUnitOption(DrugOption d) {
        Object sel = comboBox("ĐV nhập:").getSelectedItem();
        if (sel instanceof UnitOption u) return u;
        return new UnitOption(d.donVi(), BigDecimal.ONE, d.donGiaMacDinh(), true);
    }

    // Đồng bộ base số lượng từ entry
    private void syncBaseQuantityFromEntry() {
        Object thuocDangChon = comboBox("Tên thuốc:").getSelectedItem();
        BigDecimal tyLe = thuocDangChon instanceof DrugOption d ? selectedUnitOption(d).tyLeQuyDoi() : BigDecimal.ONE;
        try {
            BigDecimal banGhiSoLuong = parseDecimal(textField("SL nhập:").getText());
            String formatted = formatDecimal(banGhiSoLuong.multiply(tyLe));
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
            BigDecimal chiPhi = parseDecimal(textField("Giá mua:").getText());
            BigDecimal vat = parseDecimal(textField("%VAT:").getText());
            BigDecimal giamGia2 = parseDecimal(textField("Chiết khấu:").getText());
            ReceiptLine xemTruoc = new ReceiptLine(1, "", "", "", "L", LocalDate.now().plusDays(1),
                    qty, chiPhi, vat, giamGia2, BigDecimal.ZERO);
            setText("Giá thực:", formatDecimal(xemTruoc.realUnitCost()));
            setText("Thành tiền:", formatDecimal(xemTruoc.calculateThanhTienDongNhap()));
        } catch (NumberFormatException ignored) {
            setText("Giá thực:", "0");
            setText("Thành tiền:", "0");
        }
    }

    // Thêm hoặc cập nhật dòng
    private void addOrUpdateLine() {
        if (dangLuu || daGhiSoThanhVien) return;
        Object sel = comboBox("Tên thuốc:").getSelectedItem();
        if (!(sel instanceof DrugOption thuoc)) {
            showInfo("Vui lòng chọn thuốc từ danh mục.");
            return;
        }
        String lo = textField("Số lô:").getText().trim();
        if (lo.isEmpty()) {
            showInfo("Vui lòng nhập Số lô.");
            textField("Số lô:").requestFocusInWindow();
            return;
        }
        LocalDate hanDung;
        try {
            hanDung = parseExpiry();
        } catch (IllegalArgumentException ex) {
            showInfo(ex.getMessage());
            return;
        }
        BigDecimal qty, chiPhi, vat, giamGia2, ban;
        try {
            qty = parseDecimal(textField("SL nhập:").getText());
            chiPhi = parseDecimal(textField("Giá mua:").getText());
            vat = parseDecimal(textField("%VAT:").getText());
            giamGia2 = parseDecimal(textField("Chiết khấu:").getText());
            ban = parseDecimal(textField("Giá bán:").getText());
        } catch (NumberFormatException ex) {
            showInfo("Số lượng, giá hoặc VAT/chiết khấu không hợp lệ.");
            return;
        }
        if (qty.signum() <= 0) {
            showInfo("Số lượng phải lớn hơn 0.");
            return;
        }
        UnitOption donViTuyChon = selectedUnitOption(thuoc);
        ReceiptLine dongChiTiet = new ReceiptLine(thuoc.id(), thuoc.ma(), thuoc.ten(), donViTuyChon.donVi(),
                lo, hanDung, qty, chiPhi, vat, giamGia2, ban, donViTuyChon.tyLeQuyDoi());
        int idx = -1;
        for (int i = 0; i < cacDongChiTietThanhVien.size(); i++) {
            if (cacDongChiTietThanhVien.get(i).idMatHang() == thuoc.id() && cacDongChiTietThanhVien.get(i).lo().equalsIgnoreCase(lo)) {
                idx = i;
                break;
            }
        }
        if (idx >= 0) cacDongChiTietThanhVien.set(idx, dongChiTiet);
        else cacDongChiTietThanhVien.add(dongChiTiet);
        redrawDrugTable();
        deleteNhaThuocNhapHangTruongMatHang();
    }

    // Tải đang chọn dòng đến biểu mẫu
    private void loadNhaThuocNhapHangDongDaChonVaoBieuMau() {
        int dong = tblNhaThuocNhapThuocTuNhaThuoc.getSelectedRow();
        if (dong < 0 || dong >= cacDongChiTietThanhVien.size() || dangLuu || daGhiSoThanhVien) return;
        ReceiptLine l = cacDongChiTietThanhVien.get(dong);
        JComboBox<Object> cmpNhaThuocNhapThuocTuNhaDieuKhien3 = comboBox("Tên thuốc:");
        DrugOption matched = null;
        for (int i = 0; i < cmpNhaThuocNhapThuocTuNhaDieuKhien3.getItemCount(); i++) {
            if (cmpNhaThuocNhapThuocTuNhaDieuKhien3.getItemAt(i) instanceof DrugOption d && d.id() == l.idMatHang()) {
                cmpNhaThuocNhapThuocTuNhaDieuKhien3.setSelectedIndex(i);
                matched = d;
                break;
            }
        }
        if (matched != null) populateIntakeUnits(matched, l.donVi());
        setText("Số lô:", l.lo());
        txtNhaThuocNhapThuocTuNhaHanDungNgay.setText(String.format("%02d", l.hanSuDung().getDayOfMonth()));
        txtNhaThuocNhapThuocTuNhaHanDungThang.setText(String.format("%02d", l.hanSuDung().getMonthValue()));
        txtNhaThuocNhapThuocTuNhaHanDungNam.setText(String.valueOf(l.hanSuDung().getYear()));
        setText("SL nhập:", formatDecimal(l.soLuong()));
        syncBaseQuantityFromEntry();
        setText("Giá mua:", formatDecimal(l.donGiaVon()));
        setText("%VAT:", formatDecimal(l.phanTramVAT()));
        setText("Chiết khấu:", formatDecimal(l.phanTramGiamGia()));
        setText("Giá bán:", formatDecimal(l.giaBan()));
        recalculateLineTotals();
    }

    // Xóa đang chọn dòng
    private void removeSelectedLine() {
        int dong = tblNhaThuocNhapThuocTuNhaThuoc.getSelectedRow();
        if (dong < 0 || dong >= cacDongChiTietThanhVien.size() || dangLuu || daGhiSoThanhVien) return;
        cacDongChiTietThanhVien.remove(dong);
        redrawDrugTable();
    }

    // Xóa trắng thuốc entry các ô nhập
    private void deleteNhaThuocNhapHangTruongMatHang() {
        setText("Số lô:", "");
        txtNhaThuocNhapThuocTuNhaHanDungNgay.setText("");
        txtNhaThuocNhapThuocTuNhaHanDungThang.setText("");
        txtNhaThuocNhapThuocTuNhaHanDungNam.setText("");
        setText("SL nhập:", "0");
        setText("Số lượng:", "0");
        setText("Giá thực:", "0");
        setText("Thành tiền:", "0");
    }

    // Xử lý redraw thuốc bảng
    private void redrawDrugTable() {
        DefaultTableModel moHinh = (DefaultTableModel) tblNhaThuocNhapThuocTuNhaThuoc.getModel();
        moHinh.setRowCount(0);
        for (int i = 0; i < cacDongChiTietThanhVien.size(); i++) {
            ReceiptLine l = cacDongChiTietThanhVien.get(i);
            moHinh.addRow(new Object[]{
                    i + 1, l.maMatHang(), l.tenMatHang(), l.donVi(),
                    formatDecimal(l.soLuong()), formatDecimal(l.donGiaVon()),
                    formatDecimal(l.phanTramVAT()), formatDecimal(l.phanTramGiamGia()),
                    formatDecimal(l.realUnitCost()), TIEN_DINH_DANG.format(l.calculateThanhTienDongNhap()),
                    textField("Số ĐK:").getText(), l.lo(), NGAY_DINH_DANG.format(l.hanSuDung()),
                    formatDecimal(l.giaBan()), formatDecimal(l.giaBan()), formatDecimal(l.giaBan())
            });
        }
        updateBillSummary();
    }

    // Tính toán tính tiền tổng
    private BigDecimal computeBillTotal() {
        BigDecimal tong = BigDecimal.ZERO;
        for (ReceiptLine l : cacDongChiTietThanhVien) tong = tong.add(l.calculateThanhTienDongNhap());
        return tong;
    }

    // Cập nhật tính tiền tóm tắt
    private void updateBillSummary() {
        BigDecimal tong = computeBillTotal();
        BigDecimal paid = cmpNhaThuocNhapThuocTuNhaToan.computePaidTotal();
        BigDecimal congNo = tong.subtract(paid).max(BigDecimal.ZERO);
        lblNhaThuocNhapThuocTuNhaTongHoaDon.setText(TIEN_DINH_DANG.format(tong) + "đ");
        lblNhaThuocNhapThuocTuNhaDaTraHoaDon.setText(TIEN_DINH_DANG.format(paid) + "đ");
        lblNhaThuocNhapThuocTuNhaCongKhongHoaDon.setText(TIEN_DINH_DANG.format(congNo) + "đ");
    }

    // Gửi phiếu thu
    private void saveNhaThuocNhapHangPhieuNhap(boolean postStock) {
        if (dangLuu || daGhiSoThanhVien || dichVuThanhVien == null) return;
        if (!sameSession()) return;
        if (!(comboBox("Kho thuốc:").getSelectedItem() instanceof Warehouse wh)) {
            showInfo("Vui lòng chọn Kho thuốc.");
            return;
        }
        if (!(comboBox("Tên NCC:").getSelectedItem() instanceof Supplier nhaCungCap)) {
            showInfo("Vui lòng chọn hoặc tạo Nhà cung cấp trước.");
            openNhaThuocNhapHangDanhMucNhaCungCap();
            return;
        }
        if (cacDongChiTietThanhVien.isEmpty()) {
            showInfo("Vui lòng thêm ít nhất 1 dòng thuốc vào bảng trước khi lưu.");
            return;
        }
        LocalDate ngayDoc, ngayHoaDon;
        try {
            ngayDoc = LocalDate.parse(txtNhaThuocNhapThuocTuNhaDocNgay.getText().trim(), NGAY_DINH_DANG);
            ngayHoaDon = LocalDate.parse(txtNhaThuocNhapThuocTuNhaHoaDonNgay.getText().trim(), NGAY_DINH_DANG);
        } catch (DateTimeException ex) {
            showInfo("Ngày lập / Ngày HĐ phải có dạng dd/MM/yyyy.");
            return;
        }

        String ghiChu = textField("Nội dung:").getText().trim();
        String ghiChuThanhToan = cmpNhaThuocNhapThuocTuNhaToan.getNoteText();
        if (!ghiChuThanhToan.isEmpty()) {
            ghiChu = ghiChu.isEmpty() ? ghiChuThanhToan : ghiChu + " - " + ghiChuThanhToan;
        }
        DraftReceipt banNhap = new DraftReceipt(
                textField("Mã phiếu:").getText().trim(),
                wh.id(), nhaCungCap.id(), ngayDoc, ngayHoaDon,
                textField("Số HĐ:").getText().trim(),
                textField("Người giao:").getText().trim(),
                ghiChu, cacDongChiTietThanhVien, postStock);
        try {
            banNhap.checkPhieuNhapNhaCungCap();
        } catch (IllegalArgumentException ex) {
            showInfo(ex.getMessage());
            return;
        }

        dangLuu = true;
        setActionsEnabled(false);
        lblNhaThuocNhapThuocTuNhaTrangThaiVien2.setText(postStock ? "Đang nhập kho..." : "Đang lưu tạm...");
        new SwingWorker<KetQua<String>, Void>() {
            @Override protected KetQua<String> doInBackground() {
                return new NhapNhaCungCapHandler(dichVuThanhVien).savePhieuNhapNhaCungCap(banNhap, xacThucThanhVien);
            }

            @Override protected void done() {
                dangLuu = false;
                try {
                    KetQua<String> ketQua = get();
                    if (ketQua.isFailure()) {
                        lblNhaThuocNhapThuocTuNhaTrangThaiVien2.setText(ketQua.getError().orElseThrow().thongDiep());
                        setActionsEnabled(true);
                        showInfo(ketQua.getError().orElseThrow().thongDiep());
                    } else {
                        String ma = ketQua.valueOrThrow();
                        setText("Mã phiếu:", ma);
                        daGhiSoThanhVien = postStock;
                        setActionsEnabled(!daGhiSoThanhVien);
                        cuoiDaLuuInDuLieu = buildPrintData(ma, wh, nhaCungCap, ngayDoc, ngayHoaDon, banNhap);
                        btnNhaThuocNhapThuocTuNhaInPhieuThu.setEnabled(true);
                        lblNhaThuocNhapThuocTuNhaTrangThaiVien2.setText((postStock ? "Đã nhập kho: " : "Đã lưu tạm: ") + ma);
                        cmpNhaThuocNhapThuocTuNhaToan.onReceiptSaved(ma);
                        if (batDaLuu != null) batDaLuu.run();
                        if (!GraphicsEnvironment.isHeadless()) {
                            if (postStock) {
                                PhieuKhoNhaThuocXemTruocKhung.openXemTruocPhieuKhoNhaThuoc(NhapThuocTuNhaCungCapBieuMau.this, cuoiDaLuuInDuLieu);
                            } else {
                                JOptionPane.showMessageDialog(NhapThuocTuNhaCungCapBieuMau.this,
                                        "Đã lưu tạm phiếu nhập!\nMã phiếu: " + ma,
                                        "Nhập Từ Nhà Cung Cấp", JOptionPane.INFORMATION_MESSAGE);
                            }
                        }
                    }
                } catch (Exception ex) {
                    setActionsEnabled(true);
                    lblNhaThuocNhapThuocTuNhaTrangThaiVien2.setText("Lỗi khi lưu phiếu nhập kho.");
                    showInfo("Không thể lưu phiếu nhập kho: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Mở in xem trước
    private void openNhaThuocNhapHangXemTruocBanIn() {
        if (cuoiDaLuuInDuLieu == null) {
            showInfo("Vui lòng Lưu Tạm hoặc Nhập Kho trước khi in phiếu.");
            return;
        }
        PhieuKhoNhaThuocXemTruocKhung.openXemTruocPhieuKhoNhaThuoc(this, cuoiDaLuuInDuLieu);
    }

    // Dựng in dữ liệu
    private PhieuKhoNhaThuocXemTruocKhung.ReceiptPrintData buildPrintData(
            String code, Warehouse wh, Supplier sup, LocalDate docDate, LocalDate invDate, DraftReceipt draft) {
        Map<Integer, String> nguonGocTheoMaMatHang = new HashMap<>();
        JComboBox<Object> cmpNhaThuocNhapThuocTuNhaThuocHop2 = comboBox("Tên thuốc:");
        for (int i = 0; i < cmpNhaThuocNhapThuocTuNhaThuocHop2.getItemCount(); i++) {
            if (cmpNhaThuocNhapThuocTuNhaThuocHop2.getItemAt(i) instanceof DrugOption d) {
                nguonGocTheoMaMatHang.put(d.id(), d.quocGia() != null ? d.quocGia() : "");
            }
        }
        List<PhieuKhoNhaThuocXemTruocKhung.LineData> cacDongChiTietIn = new ArrayList<>();
        for (ReceiptLine l : draft.cacDong()) {
            cacDongChiTietIn.add(new PhieuKhoNhaThuocXemTruocKhung.LineData(
                    l.tenMatHang(), l.donVi(), nguonGocTheoMaMatHang.getOrDefault(l.idMatHang(), ""),
                    l.lo(), l.hanSuDung(), l.soLuong(), l.realUnitCost(), l.calculateThanhTienDongNhap()));
        }
        return new PhieuKhoNhaThuocXemTruocKhung.ReceiptPrintData(
                wh != null ? wh.ten() : "NHÀ THUỐC", code, docDate,
                sup != null ? sup.ten() : "", draft.soHoaDon(), invDate,
                textField("Người lập:").getText().trim(), cacDongChiTietIn, draft.calculateTongTienPhieuNhap());
    }

    /** Mở hộp thoại xem và thêm nhanh Nhà Cung Cấp vào CSDL. */
    public void openNhaThuocNhapHangDanhMucNhaCungCap() {
        HienThiNhaCungCap.showDialog(this, dichVuThanhVien, xacThucThanhVien, this::reloadSupplierCombo);
    }

    // Phân tích hạn sử dụng
    private LocalDate parseExpiry() {
        String d = txtNhaThuocNhapThuocTuNhaHanDungNgay.getText().trim();
        String m = txtNhaThuocNhapThuocTuNhaHanDungThang.getText().trim();
        String y = txtNhaThuocNhapThuocTuNhaHanDungNam.getText().trim();
        if (d.isEmpty() || m.isEmpty() || y.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ Hạn sử dụng (Ngày / Tháng / Năm).");
        }
        try {
            if (d.length() == 1) d = "0" + d;
            if (m.length() == 1) m = "0" + m;
            if (y.length() == 2) y = "20" + y;
            return LocalDate.parse(d + "/" + m + "/" + y, NGAY_DINH_DANG);
        } catch (DateTimeException ex) {
            throw new IllegalArgumentException("Hạn sử dụng không hợp lệ (nhập dd / MM / yyyy).");
        }
    }

    // Gán các thao tác cho phép thao tác
    private void setActionsEnabled(boolean enabled) {
        btnNhaThuocNhapThuocTuNhaLuuBanNhap.setEnabled(enabled && dichVuThanhVien != null);
        btnNhaThuocNhapThuocTuNhaNhapTonKho.setEnabled(enabled && dichVuThanhVien != null);
        if (btnNhaThuocNhapThuocTuNhaThemDongChiTiet != null) btnNhaThuocNhapThuocTuNhaThemDongChiTiet.setEnabled(enabled);
        if (btnNhaThuocNhapThuocTuNhaGoBoDongChiTiet != null) btnNhaThuocNhapThuocTuNhaGoBoDongChiTiet.setEnabled(enabled);
    }

    // Xử lý same phiên làm việc
    private boolean sameSession() {
        if (xacThucThanhVien != null && xacThucThanhVien.equals(KhamBenhPhienNguCanh.current())) return true;
        showInfo("Phiên làm việc đã thay đổi. Vui lòng mở lại màn hình.");
        return false;
    }

    // Xử lý hộp chọn hộp
    @SuppressWarnings("unchecked")
    private JComboBox<Object> comboBox(String key) { return (JComboBox<Object>) cacTruongThanhVien.get(key); }
    // Xử lý chuỗi hiển thị ô nhập
    private JTextField textField(String key) { return (JTextField) cacTruongThanhVien.get(key); }
    // Gán nội dung chữ
    private void setText(String key, String value) { textField(key).setText(Objects.toString(value, "")); }

    // Hiển thị thông tin
    private void showInfo(String msg) {
        if (!GraphicsEnvironment.isHeadless()) {
            JOptionPane.showMessageDialog(this, msg, "Nhập Từ Nhà Cung Cấp", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    /** Đặt nhãn và ô nhập theo tọa độ tham chiếu, co giãn chiều ngang cùng cửa sổ. */
    private void field(MauPanel cmpNhaThuocNhapThuocTuNhaDieuKhien, String name, JComponent cmpNhaThuocNhapThuocTuNhaThanhPhan, int x, int y, int labelWidth, int width, int height) {
        cmpNhaThuocNhapThuocTuNhaDieuKhien.place(label(name), x, y, labelWidth, height);
        cmpNhaThuocNhapThuocTuNhaDieuKhien.place(cmpNhaThuocNhapThuocTuNhaThanhPhan, x + labelWidth, y, width, height);
        cacTruongThanhVien.put(name, cmpNhaThuocNhapThuocTuNhaThanhPhan);
    }

    // Lấy thuốc bảng
    public JTable getDrugTable() { return tblNhaThuocNhapThuocTuNhaThuoc; }
    // Lấy thanh toán bảng
    public JTable getPaymentTable() { return cmpNhaThuocNhapThuocTuNhaToan.getPaymentTable(); }
}
