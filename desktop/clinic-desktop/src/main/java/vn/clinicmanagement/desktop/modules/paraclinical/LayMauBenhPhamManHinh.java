package vn.clinicmanagement.desktop.modules.paraclinical;
import vn.clinicmanagement.desktop.modules.paraclinical.support.XetNghiemDuLieuNguon;
import vn.clinicmanagement.desktop.modules.paraclinical.dialogs.KetQuaCanLamSangHopThoai;

import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.infrastructure.persistence.dichvu.xetnghiem.XetNghiemRepository;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.application.cls.dto.PhieuXetNghiem;
import vn.clinicmanagement.application.cls.handler.XetNghiemHandler;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.ClinicalOrderData;
import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.OrderItem;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhCanLamSangInHopThoai;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.desktop.modules.paraclinical.components.LayMauBoCuc;
import vn.clinicmanagement.desktop.modules.paraclinical.components.LayMauBieuTuong;
import static vn.clinicmanagement.desktop.modules.paraclinical.components.LayMauBieuTuong.Kind.*;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.awt.print.PrinterException;
import java.math.BigDecimal;
import java.text.MessageFormat;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.*;
import java.util.List;

/**
 * Màn hình Lấy Mẫu Bệnh Phẩm, theo dõi phiếu và thông tin lấy mẫu.
 * Kết nối trực tiếp SQL Server (ChiDinhDichVu, DanhMucDichVu, LuotKham, BenhNhan, BaoHiem, ChanDoan)
 * và đấu nối KetQuaCanLamSangHopThoai để nhập/trả kết quả xét nghiệm.
 */
public final class LayMauBenhPhamManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Lấy Mẫu Bệnh Phẩm";

    private static final ZoneId NGHIEP_VU_MUI_GIO = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter NGAY_NGAN = DateTimeFormatter.ofPattern("dd-MM-yy");
    private static final DateTimeFormatter NGAY_DAU_VAO = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final Color XANH_DUONG_LIEN_KET = new Color(0, 0, 210);
    private static final Color DO_RUOU = new Color(145, 18, 18);
    private static final Color CHON_XANH_DUONG = new Color(0, 157, 250);
    private static final Color THANH_CONG_CU_MAU_NEN = new Color(249, 249, 249);
    private static final Color VIEN_XAM = new Color(170, 170, 170);

    private final CanLamSangCompositionRoot.Services cacDichVuThanhVien;
    private final XetNghiemHandler boXuLyXetNghiem;
    private final List<PhieuXetNghiem> tatCaCacChiDinhThanhVien = new ArrayList<>();
    private final List<PhieuXetNghiem> cacChiDinhDaLoc = new ArrayList<>();
    private LocalDate tuNgayThanhVien = LocalDate.now(NGHIEP_VU_MUI_GIO);
    private LocalDate denNgayThanhVien = LocalDate.now(NGHIEP_VU_MUI_GIO);
    private String daChonPhongBoLoc = null;
    private String nhanhTuKhoa = "";
    private PhieuXetNghiem daChonChiDinh;
    private SwingWorker<List<PhieuXetNghiem>, Void> tacVuTaiPhieu;
    private long lanTaiPhieu;

    // Toolbar controls
    private JComboBox<String> cmpCanLamSangLayMauBenhPhamNgayLoai;
    private JComboBox<String> cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc;
    private JCheckBox chkCanLamSangLayMauBenhPhamNgoaiTru;
    private JCheckBox chkCanLamSangLayMauBenhPhamNoiTru;
    private JLabel lblCanLamSangLayMauBenhPhamBenhNhanDong1;
    private JLabel lblCanLamSangLayMauBenhPhamBenhNhanDong2;
    private JLabel lblCanLamSangLayMauBenhPhamBenhNhanDong3;
    private JLabel lblCanLamSangLayMauBenhPhamBHYTHuyHieu;
    private JLabel lblCanLamSangLayMauBenhPhamBHYTTyLe;

    // Left queue controls
    private JButton btnCanLamSangLayMauBenhPhamBoLocTuyChon;
    private JLabel lblCanLamSangLayMauBenhPhamHangDoiBoLocTieuDe;
    private String doiTuongBoLocCheDo = "ALL";
    private JLabel lblCanLamSangLayMauBenhPhamNgayKhoang;
    private JPanel pnlCanLamSangLayMauBenhPhamNhanhTimKiem;
    private JTextField txtCanLamSangLayMauBenhPhamNhanhTimKiem;
    private DefaultTableModel moHinhHangDoiThanhVien;
    private JTable tblCanLamSangLayMauBenhPhamHangDoi;
    private JLabel lblCanLamSangLayMauBenhPhamPhongBoLoc;

    // Right detail controls
    private final JLabel lblCanLamSangLayMauBenhPhamPhieuMa = dottedValue(XANH_DUONG_LIEN_KET);
    private final JLabel lblCanLamSangLayMauBenhPhamMaVach = dottedValue(new Color(205, 18, 18));
    private final JLabel lblCanLamSangLayMauBenhPhamChanDoan = dottedValue(XANH_DUONG_LIEN_KET);
    private final JLabel lblCanLamSangLayMauBenhPhamOrderedAt = dottedValue(XANH_DUONG_LIEN_KET);
    private final JLabel lblCanLamSangLayMauBenhPhamOrderedTheo = dottedValue(XANH_DUONG_LIEN_KET);
    private final JLabel lblCanLamSangLayMauBenhPhamPhieuPlace = dottedValue(XANH_DUONG_LIEN_KET);
    private final JLabel lblCanLamSangLayMauBenhPhamThuBatDau = dottedValue(XANH_DUONG_LIEN_KET);
    private final JLabel lblCanLamSangLayMauBenhPhamNguoiLayMau = dottedValue(XANH_DUONG_LIEN_KET);
    private final JLabel lblCanLamSangLayMauBenhPhamThuPlace = dottedValue(XANH_DUONG_LIEN_KET);
    private final JLabel lblCanLamSangLayMauBenhPhamThuKetThuc = dottedValue(XANH_DUONG_LIEN_KET);
    private final JLabel lblCanLamSangLayMauBenhPhamKetQuaAt = dottedValue(XANH_DUONG_LIEN_KET);
    private final JLabel lblCanLamSangLayMauBenhPhamKetQuaTheo = dottedValue(XANH_DUONG_LIEN_KET);

    private JLabel lblCanLamSangLayMauBenhPhamNhomDauTrang;
    private DefaultTableModel moHinhChiTietThanhVien;
    private JTable tblCanLamSangLayMauBenhPhamChiTiet;
    private JLabel lblCanLamSangLayMauBenhPhamDuoiTrangThai;
    private JButton btnCanLamSangLayMauBenhPhamThuHoacKetQua;
    private JButton btnCanLamSangLayMauBenhPhamInPhieu;

    public LayMauBenhPhamManHinh() {
        this(GraphicsEnvironment.isHeadless() || System.getProperty("surefire.test.class.path") != null
                ? CanLamSangCompositionRoot.createDefault() : CanLamSangCompositionRoot.createProduction());
    }

    // Tạo live
    public static LayMauBenhPhamManHinh createLive(PhienVongDoiDichVu lifecycle) {
        return new LayMauBenhPhamManHinh(CanLamSangCompositionRoot.createProduction(lifecycle),
                XetNghiemDuLieuNguon.create(true, lifecycle));
    }

    public LayMauBenhPhamManHinh(CanLamSangCompositionRoot.Services services) {
        this(services, XetNghiemDuLieuNguon.repository());
    }

    private LayMauBenhPhamManHinh(CanLamSangCompositionRoot.Services services, XetNghiemRepository specimens) {
        this(services, vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(
                UngDungHandlerFactory.createXetNghiemHandler(Objects.requireNonNull(specimens))));
    }

    LayMauBenhPhamManHinh(CanLamSangCompositionRoot.Services services, XetNghiemHandler handler) {
        super("specimen", TIEU_DE, "");
        this.cacDichVuThanhVien = services != null ? services : CanLamSangCompositionRoot.createDefault();
        this.boXuLyXetNghiem = Objects.requireNonNull(handler);
        buildUI();
        bindShortcuts();
    }

    private JSplitPane splCanLamSangLayMauBenhPhamKhongGianLamViec;
    private JPanel pnlCanLamSangLayMauBenhPhamCongCu;
    private JPanel pnlCanLamSangLayMauBenhPhamSieuDuLieu;
    private JPanel pnlCanLamSangLayMauBenhPhamNgayCatBo;
    private JPanel pnlCanLamSangLayMauBenhPhamChanTrangHangDoi;
    private JPanel pnlCanLamSangLayMauBenhPhamChanTrangHanhDong;
    private JPanel pnlCanLamSangLayMauBenhPhamTieuDe;
    private JScrollPane scrCanLamSangLayMauBenhPhamHangDoiKhungCuon;
    private double uiTyLe = 1;

    // Dựng các thành phần hiển thị trên giao diện
    private void buildUI() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        pnlCanLamSangLayMauBenhPhamCongCu = buildToolbar();
        add(pnlCanLamSangLayMauBenhPhamCongCu, BorderLayout.NORTH);
        splCanLamSangLayMauBenhPhamKhongGianLamViec = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildLeftQueue(), buildRightDetail());
        splCanLamSangLayMauBenhPhamKhongGianLamViec.setDividerSize(3);
        splCanLamSangLayMauBenhPhamKhongGianLamViec.setContinuousLayout(true);
        splCanLamSangLayMauBenhPhamKhongGianLamViec.setBorder(null);
        splCanLamSangLayMauBenhPhamKhongGianLamViec.setResizeWeight(0.21);
        splCanLamSangLayMauBenhPhamKhongGianLamViec.getLeftComponent().setMinimumSize(new Dimension(240, 0));
        splCanLamSangLayMauBenhPhamKhongGianLamViec.getRightComponent().setMinimumSize(new Dimension(480, 0));
        add(splCanLamSangLayMauBenhPhamKhongGianLamViec, BorderLayout.CENTER);
    }

    @Override public void doLayout() {
        super.doLayout();
        if (splCanLamSangLayMauBenhPhamKhongGianLamViec != null) {
            int dich = Math.max(265, Math.min(310, (int) Math.round(getWidth() * 0.215)));
            splCanLamSangLayMauBenhPhamKhongGianLamViec.setDividerLocation(dich);
        }
    }

    // Dựng thanh công cụ
    private JPanel buildToolbar() {
        JPanel pnlCanLamSangLayMauBenhPhamKhung = new JPanel(null) {
            @Override public void doLayout() {
                int w = getWidth();
                int huyHieuChieuRong = 62;
                int bangThongBaoX = 592;
                int bangThongBaoChieuRong = Math.max(120, w - bangThongBaoX - huyHieuChieuRong - 8);
                if (lblCanLamSangLayMauBenhPhamBenhNhanDong1 != null) lblCanLamSangLayMauBenhPhamBenhNhanDong1.setBounds(bangThongBaoX, 3, bangThongBaoChieuRong, 18);
                if (lblCanLamSangLayMauBenhPhamBenhNhanDong2 != null) lblCanLamSangLayMauBenhPhamBenhNhanDong2.setBounds(bangThongBaoX, 21, bangThongBaoChieuRong, 17);
                if (lblCanLamSangLayMauBenhPhamBenhNhanDong3 != null) lblCanLamSangLayMauBenhPhamBenhNhanDong3.setBounds(bangThongBaoX, 38, bangThongBaoChieuRong, 17);
                if (getComponentCount() > 0) {
                    Component cuoi = getComponent(getComponentCount() - 1);
                    cuoi.setBounds(w - huyHieuChieuRong, 0, huyHieuChieuRong, getHeight() - 1);
                }
            }
        };
        pnlCanLamSangLayMauBenhPhamKhung.setOpaque(true);
        pnlCanLamSangLayMauBenhPhamKhung.setBackground(THANH_CONG_CU_MAU_NEN);
        pnlCanLamSangLayMauBenhPhamKhung.setPreferredSize(new Dimension(980, 58));
        pnlCanLamSangLayMauBenhPhamKhung.setBorder(new MatteBorder(0, 0, 1, 0, VIEN_XAM));

        JButton btnCanLamSangLayMauBenhPhamTrinhDon = iconTopBtn(MENU, "Menu");
        JPopupMenu pumCanLamSangLayMauBenhPhamTrinhDon = new JPopupMenu();
        JMenuItem mniCanLamSangLayMauBenhPhamLamMoiDanhSach = new JMenuItem("Làm mới danh sách");
        mniCanLamSangLayMauBenhPhamLamMoiDanhSach.addActionListener(e -> refreshData());
        JMenuItem mniCanLamSangLayMauBenhPhamXemPhieuHomNay = new JMenuItem("Xem phiếu hôm nay");
        mniCanLamSangLayMauBenhPhamXemPhieuHomNay.addActionListener(e -> datLayMauBenhPhamKhoangNgay(LocalDate.now(NGHIEP_VU_MUI_GIO), LocalDate.now(NGHIEP_VU_MUI_GIO)));
        JMenuItem mniCanLamSangLayMauBenhPhamXem7NgayGanNgay = new JMenuItem("Xem 7 ngày gần đây");
        mniCanLamSangLayMauBenhPhamXem7NgayGanNgay.addActionListener(e -> datLayMauBenhPhamKhoangNgay(LocalDate.now(NGHIEP_VU_MUI_GIO).minusDays(6), LocalDate.now(NGHIEP_VU_MUI_GIO)));
        JMenuItem mniCanLamSangLayMauBenhPhamInPhieuChiDinh3 = new JMenuItem("In Phiếu Chỉ Định (F3)");
        mniCanLamSangLayMauBenhPhamInPhieuChiDinh3.addActionListener(e -> printLayMauBenhPhamPhieuChiDinh());
        pumCanLamSangLayMauBenhPhamTrinhDon.add(mniCanLamSangLayMauBenhPhamLamMoiDanhSach); pumCanLamSangLayMauBenhPhamTrinhDon.add(mniCanLamSangLayMauBenhPhamXemPhieuHomNay); pumCanLamSangLayMauBenhPhamTrinhDon.add(mniCanLamSangLayMauBenhPhamXem7NgayGanNgay); pumCanLamSangLayMauBenhPhamTrinhDon.addSeparator(); pumCanLamSangLayMauBenhPhamTrinhDon.add(mniCanLamSangLayMauBenhPhamInPhieuChiDinh3);
        btnCanLamSangLayMauBenhPhamTrinhDon.addActionListener(e -> pumCanLamSangLayMauBenhPhamTrinhDon.show(btnCanLamSangLayMauBenhPhamTrinhDon, 0, btnCanLamSangLayMauBenhPhamTrinhDon.getHeight()));
        btnCanLamSangLayMauBenhPhamTrinhDon.setBounds(4, 3, 48, 52);
        pnlCanLamSangLayMauBenhPhamKhung.add(btnCanLamSangLayMauBenhPhamTrinhDon);

        JButton btnCanLamSangLayMauBenhPhamIn = iconTopBtn(PRINT, "In");
        btnCanLamSangLayMauBenhPhamIn.addActionListener(e -> printLayMauBenhPhamPhieuChiDinh());
        btnCanLamSangLayMauBenhPhamIn.setBounds(54, 3, 44, 52);
        pnlCanLamSangLayMauBenhPhamKhung.add(btnCanLamSangLayMauBenhPhamIn);

        JLabel lblCanLamSangLayMauBenhPhamTimTheo = textLabel("Tìm theo");
        lblCanLamSangLayMauBenhPhamTimTheo.setFont(UngDungPhongChu.NHO);
        lblCanLamSangLayMauBenhPhamTimTheo.setBounds(106, 5, 62, 22);
        pnlCanLamSangLayMauBenhPhamKhung.add(lblCanLamSangLayMauBenhPhamTimTheo);

        JLabel lblCanLamSangLayMauBenhPhamTrangThai = textLabel("Trạng thái");
        lblCanLamSangLayMauBenhPhamTrangThai.setFont(UngDungPhongChu.NHO);
        lblCanLamSangLayMauBenhPhamTrangThai.setBounds(106, 30, 62, 22);
        pnlCanLamSangLayMauBenhPhamKhung.add(lblCanLamSangLayMauBenhPhamTrangThai);

        cmpCanLamSangLayMauBenhPhamNgayLoai = new JComboBox<>(new String[]{"Ngày y lệnh", "Ngày lấy mẫu", "Ngày trả kết quả"});
        cmpCanLamSangLayMauBenhPhamNgayLoai.setFont(UngDungPhongChu.NHO);
        cmpCanLamSangLayMauBenhPhamNgayLoai.addActionListener(e -> refreshData());
        cmpCanLamSangLayMauBenhPhamNgayLoai.setBounds(170, 5, 148, 23);
        pnlCanLamSangLayMauBenhPhamKhung.add(cmpCanLamSangLayMauBenhPhamNgayLoai);

        cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc = new JComboBox<>(new String[]{"(Tất cả phiếu)", "Đang chờ", "Đã lấy mẫu", "Đã có kết quả", "Đã hủy"});
        cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc.setFont(UngDungPhongChu.NHO);
        cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc.addActionListener(e -> locLayMauBenhPhamTheoBoLoc());
        cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc.setBounds(170, 30, 148, 23);
        pnlCanLamSangLayMauBenhPhamKhung.add(cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc);

        chkCanLamSangLayMauBenhPhamNgoaiTru = new JCheckBox("Ngoại trú", true);
        chkCanLamSangLayMauBenhPhamNoiTru = new JCheckBox("Nội trú", true);
        for (JCheckBox chkCanLamSangLayMauBenhPhamKiemTra : List.of(chkCanLamSangLayMauBenhPhamNgoaiTru, chkCanLamSangLayMauBenhPhamNoiTru)) {
            chkCanLamSangLayMauBenhPhamKiemTra.setOpaque(false);
            chkCanLamSangLayMauBenhPhamKiemTra.setFont(UngDungPhongChu.NHO);
            chkCanLamSangLayMauBenhPhamKiemTra.setMargin(new Insets(0, 0, 0, 0));
            chkCanLamSangLayMauBenhPhamKiemTra.setIconTextGap(3);
            chkCanLamSangLayMauBenhPhamKiemTra.addActionListener(e -> locLayMauBenhPhamTheoBoLoc());
        }
        chkCanLamSangLayMauBenhPhamNgoaiTru.setBounds(324, 5, 80, 22);
        chkCanLamSangLayMauBenhPhamNoiTru.setBounds(324, 30, 80, 22);
        pnlCanLamSangLayMauBenhPhamKhung.add(chkCanLamSangLayMauBenhPhamNgoaiTru);
        pnlCanLamSangLayMauBenhPhamKhung.add(chkCanLamSangLayMauBenhPhamNoiTru);

        JButton btnCanLamSangLayMauBenhPhamLamMoi = iconTopBtn(REFRESH, "Làm Mới");
        btnCanLamSangLayMauBenhPhamLamMoi.addActionListener(e -> refreshData());
        btnCanLamSangLayMauBenhPhamLamMoi.setBounds(406, 3, 58, 52);
        pnlCanLamSangLayMauBenhPhamKhung.add(btnCanLamSangLayMauBenhPhamLamMoi);

        JButton btnCanLamSangLayMauBenhPhamTimKiem = iconTopBtn(SEARCH, "Tìm Kiếm");
        btnCanLamSangLayMauBenhPhamTimKiem.addActionListener(e -> toggleQuickSearch());
        btnCanLamSangLayMauBenhPhamTimKiem.setBounds(466, 3, 60, 52);
        pnlCanLamSangLayMauBenhPhamKhung.add(btnCanLamSangLayMauBenhPhamTimKiem);

        JButton btnCanLamSangLayMauBenhPhamManHinh = iconTopBtn(LIST, "Màn Hình");
        btnCanLamSangLayMauBenhPhamManHinh.addActionListener(e -> {
            if (daChonChiDinh != null) openLayMauBenhPhamNhapKetQuaDongDaChon();
            else JOptionPane.showMessageDialog(this, "Vui lòng chọn một phiếu xét nghiệm.");
        });
        btnCanLamSangLayMauBenhPhamManHinh.setBounds(528, 3, 62, 52);
        pnlCanLamSangLayMauBenhPhamKhung.add(btnCanLamSangLayMauBenhPhamManHinh);

        lblCanLamSangLayMauBenhPhamBenhNhanDong1 = bannerLabel(UngDungPhongChu.LAY_MAU_BANG_THONG_BAO);
        lblCanLamSangLayMauBenhPhamBenhNhanDong2 = bannerLabel(UngDungPhongChu.NHO);
        lblCanLamSangLayMauBenhPhamBenhNhanDong3 = bannerLabel(UngDungPhongChu.NHO);
        pnlCanLamSangLayMauBenhPhamKhung.add(lblCanLamSangLayMauBenhPhamBenhNhanDong1);
        pnlCanLamSangLayMauBenhPhamKhung.add(lblCanLamSangLayMauBenhPhamBenhNhanDong2);
        pnlCanLamSangLayMauBenhPhamKhung.add(lblCanLamSangLayMauBenhPhamBenhNhanDong3);

        lblCanLamSangLayMauBenhPhamBHYTHuyHieu = bannerLabel(UngDungPhongChu.THAN_DAM);
        lblCanLamSangLayMauBenhPhamBHYTHuyHieu.setForeground(Color.RED);
        lblCanLamSangLayMauBenhPhamBHYTHuyHieu.setHorizontalAlignment(SwingConstants.CENTER);
        lblCanLamSangLayMauBenhPhamBHYTTyLe = bannerLabel(UngDungPhongChu.THAN_DAM);
        lblCanLamSangLayMauBenhPhamBHYTTyLe.setForeground(XANH_DUONG_LIEN_KET);
        lblCanLamSangLayMauBenhPhamBHYTTyLe.setHorizontalAlignment(SwingConstants.CENTER);
        JPanel pnlCanLamSangLayMauBenhPhamHuyHieu = new JPanel(new GridLayout(2, 1));
        pnlCanLamSangLayMauBenhPhamHuyHieu.setOpaque(false);
        pnlCanLamSangLayMauBenhPhamHuyHieu.setBorder(new MatteBorder(0, 1, 0, 0, VIEN_XAM));
        pnlCanLamSangLayMauBenhPhamHuyHieu.add(lblCanLamSangLayMauBenhPhamBHYTHuyHieu);
        pnlCanLamSangLayMauBenhPhamHuyHieu.add(lblCanLamSangLayMauBenhPhamBHYTTyLe);
        pnlCanLamSangLayMauBenhPhamKhung.add(pnlCanLamSangLayMauBenhPhamHuyHieu);
        return pnlCanLamSangLayMauBenhPhamKhung;
    }

    // Xử lý chuỗi hiển thị nhãn
    private static JLabel textLabel(String text) {
        JLabel lblCanLamSangLayMauBenhPhamThongTin3 = new JLabel(text); lblCanLamSangLayMauBenhPhamThongTin3.setFont(UngDungPhongChu.LAY_MAU); return lblCanLamSangLayMauBenhPhamThongTin3;
    }

    // Xử lý dải tiêu đề nhãn
    private static JLabel bannerLabel(Font font) {
        JLabel lblCanLamSangLayMauBenhPhamThongTin4 = new JLabel(" ", SwingConstants.RIGHT);
        lblCanLamSangLayMauBenhPhamThongTin4.setFont(font); lblCanLamSangLayMauBenhPhamThongTin4.setForeground(DO_RUOU); return lblCanLamSangLayMauBenhPhamThongTin4;
    }

    // Dựng bên trái hàng chờ khám
    private JPanel buildLeftQueue() {
        JPanel pnlCanLamSangLayMauBenhPhamNoiDung2 = new JPanel(new BorderLayout());
        pnlCanLamSangLayMauBenhPhamNoiDung2.setBackground(Color.WHITE);
        pnlCanLamSangLayMauBenhPhamNgayCatBo = new JPanel(new BorderLayout());
        pnlCanLamSangLayMauBenhPhamNgayCatBo.setBackground(new Color(255, 255, 207));
        pnlCanLamSangLayMauBenhPhamNgayCatBo.setBorder(new MatteBorder(0, 0, 1, 0, VIEN_XAM));
        pnlCanLamSangLayMauBenhPhamNgayCatBo.setPreferredSize(new Dimension(265, 25));
        lblCanLamSangLayMauBenhPhamNgayKhoang = textLabel("");
        lblCanLamSangLayMauBenhPhamNgayKhoang.setFont(UngDungPhongChu.NHO);
        lblCanLamSangLayMauBenhPhamNgayKhoang.setBorder(new EmptyBorder(0, 6, 0, 0));
        lblCanLamSangLayMauBenhPhamNgayKhoang.setForeground(new Color(90, 83, 54));
        lblCanLamSangLayMauBenhPhamNgayKhoang.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblCanLamSangLayMauBenhPhamNgayKhoang.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { openLayMauBenhPhamChonKhoangNgay(pnlCanLamSangLayMauBenhPhamNgayCatBo); }
        });
        JLabel lblCanLamSangLayMauBenhPhamTimKiem = new JLabel(new LayMauBieuTuong(SEARCH, 16));
        lblCanLamSangLayMauBenhPhamTimKiem.setBorder(new EmptyBorder(0, 6, 0, 6));
        lblCanLamSangLayMauBenhPhamTimKiem.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblCanLamSangLayMauBenhPhamTimKiem.setToolTipText("Tìm nhanh theo barcode, tên hoặc mã bệnh nhân");
        lblCanLamSangLayMauBenhPhamTimKiem.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { toggleQuickSearch(); }
        });
        pnlCanLamSangLayMauBenhPhamNgayCatBo.add(lblCanLamSangLayMauBenhPhamNgayKhoang); pnlCanLamSangLayMauBenhPhamNgayCatBo.add(lblCanLamSangLayMauBenhPhamTimKiem, BorderLayout.EAST);
        pnlCanLamSangLayMauBenhPhamNhanhTimKiem = new JPanel(new BorderLayout(4, 0));
        pnlCanLamSangLayMauBenhPhamNhanhTimKiem.setPreferredSize(new Dimension(265, 25));
        txtCanLamSangLayMauBenhPhamNhanhTimKiem = new JTextField(); txtCanLamSangLayMauBenhPhamNhanhTimKiem.setFont(UngDungPhongChu.NHO);
        txtCanLamSangLayMauBenhPhamNhanhTimKiem.putClientProperty("JTextField.placeholderText", "Barcode, tên BN, mã BN...");
        txtCanLamSangLayMauBenhPhamNhanhTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { findLayMauBenhPhamTheoTuKhoa(); }
            @Override public void removeUpdate(DocumentEvent e) { findLayMauBenhPhamTheoTuKhoa(); }
            @Override public void changedUpdate(DocumentEvent e) { findLayMauBenhPhamTheoTuKhoa(); }
        });
        JButton btnCanLamSangLayMauBenhPhamXoa = new JButton("×");
        btnCanLamSangLayMauBenhPhamXoa.setFont(UngDungPhongChu.NHO);
        btnCanLamSangLayMauBenhPhamXoa.setMargin(new Insets(0, 4, 0, 4));
        btnCanLamSangLayMauBenhPhamXoa.addActionListener(e -> { txtCanLamSangLayMauBenhPhamNhanhTimKiem.setText(""); pnlCanLamSangLayMauBenhPhamNhanhTimKiem.setVisible(false); revalidate(); });
        pnlCanLamSangLayMauBenhPhamNhanhTimKiem.add(txtCanLamSangLayMauBenhPhamNhanhTimKiem); pnlCanLamSangLayMauBenhPhamNhanhTimKiem.add(btnCanLamSangLayMauBenhPhamXoa, BorderLayout.EAST);
        pnlCanLamSangLayMauBenhPhamNhanhTimKiem.setVisible(false);
        JPanel pnlCanLamSangLayMauBenhPhamTuyChonTieuDe = new JPanel(new BorderLayout(0, 0));
        pnlCanLamSangLayMauBenhPhamTuyChonTieuDe.setBackground(new Color(235, 241, 248));
        pnlCanLamSangLayMauBenhPhamTuyChonTieuDe.setBorder(new MatteBorder(0, 0, 1, 0, new Color(195, 206, 220)));
        pnlCanLamSangLayMauBenhPhamTuyChonTieuDe.setPreferredSize(new Dimension(265, 28));
        pnlCanLamSangLayMauBenhPhamTuyChonTieuDe.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

        btnCanLamSangLayMauBenhPhamBoLocTuyChon = new JButton("◀ Tùy Chọn ▾");
        btnCanLamSangLayMauBenhPhamBoLocTuyChon.setName("lab.filterOptions");
        btnCanLamSangLayMauBenhPhamBoLocTuyChon.setFont(UngDungPhongChu.NHO_DAM);
        btnCanLamSangLayMauBenhPhamBoLocTuyChon.setForeground(new Color(28, 78, 138));
        btnCanLamSangLayMauBenhPhamBoLocTuyChon.setBackground(new Color(235, 241, 248));
        btnCanLamSangLayMauBenhPhamBoLocTuyChon.setFocusPainted(false);
        btnCanLamSangLayMauBenhPhamBoLocTuyChon.setBorderPainted(false);
        btnCanLamSangLayMauBenhPhamBoLocTuyChon.setContentAreaFilled(true);
        btnCanLamSangLayMauBenhPhamBoLocTuyChon.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 0, 1, new Color(195, 206, 220)),
                new EmptyBorder(2, 8, 2, 8)));
        btnCanLamSangLayMauBenhPhamBoLocTuyChon.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnCanLamSangLayMauBenhPhamBoLocTuyChon.setToolTipText("Lọc hàng đợi CLS theo trạng thái phiếu và đối tượng");
        btnCanLamSangLayMauBenhPhamBoLocTuyChon.addActionListener(e -> openLayMauBenhPhamTuyChonLocXetNghiem(btnCanLamSangLayMauBenhPhamBoLocTuyChon));

        lblCanLamSangLayMauBenhPhamHangDoiBoLocTieuDe = new JLabel("Tất cả phiếu (0)", SwingConstants.CENTER);
        lblCanLamSangLayMauBenhPhamHangDoiBoLocTieuDe.setFont(UngDungPhongChu.NHO_DAM);
        lblCanLamSangLayMauBenhPhamHangDoiBoLocTieuDe.setForeground(new Color(30, 41, 59));
        lblCanLamSangLayMauBenhPhamHangDoiBoLocTieuDe.setOpaque(true);
        lblCanLamSangLayMauBenhPhamHangDoiBoLocTieuDe.setBackground(new Color(252, 244, 214));
        lblCanLamSangLayMauBenhPhamHangDoiBoLocTieuDe.setBorder(new EmptyBorder(2, 6, 2, 6));

        pnlCanLamSangLayMauBenhPhamTuyChonTieuDe.add(btnCanLamSangLayMauBenhPhamBoLocTuyChon, BorderLayout.WEST);
        pnlCanLamSangLayMauBenhPhamTuyChonTieuDe.add(lblCanLamSangLayMauBenhPhamHangDoiBoLocTieuDe, BorderLayout.CENTER);

        JPanel pnlCanLamSangLayMauBenhPhamPhiaTren = new JPanel();
        pnlCanLamSangLayMauBenhPhamPhiaTren.setLayout(new BoxLayout(pnlCanLamSangLayMauBenhPhamPhiaTren, BoxLayout.Y_AXIS));
        pnlCanLamSangLayMauBenhPhamPhiaTren.add(pnlCanLamSangLayMauBenhPhamTuyChonTieuDe);
        pnlCanLamSangLayMauBenhPhamPhiaTren.add(pnlCanLamSangLayMauBenhPhamNgayCatBo);
        pnlCanLamSangLayMauBenhPhamPhiaTren.add(pnlCanLamSangLayMauBenhPhamNhanhTimKiem);
        pnlCanLamSangLayMauBenhPhamNoiDung2.add(pnlCanLamSangLayMauBenhPhamPhiaTren, BorderLayout.NORTH);
        moHinhHangDoiThanhVien = new DefaultTableModel(new String[]{"", "Barcode", "Tên Bệnh Nhân", "STT"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblCanLamSangLayMauBenhPhamHangDoi = new JTable(moHinhHangDoiThanhVien);
        configureTable(tblCanLamSangLayMauBenhPhamHangDoi);
        tblCanLamSangLayMauBenhPhamHangDoi.setRowHeight(40);
        tblCanLamSangLayMauBenhPhamHangDoi.getTableHeader().setPreferredSize(new Dimension(265, 24));
        int[] doRongCotHangDoi = {22, 62, 152, 34};
        int[] qMax = {26, 72, Integer.MAX_VALUE, 42};
        for (int i = 0; i < doRongCotHangDoi.length; i++) {
            var col = tblCanLamSangLayMauBenhPhamHangDoi.getColumnModel().getColumn(i);
            col.setPreferredWidth(doRongCotHangDoi[i]);
            col.setMaxWidth(qMax[i]);
        }
        tblCanLamSangLayMauBenhPhamHangDoi.getColumnModel().getColumn(0).setCellRenderer(new StatusCellRenderer());
        tblCanLamSangLayMauBenhPhamHangDoi.getColumnModel().getColumn(1).setCellRenderer(new BarcodeCellRenderer());
        tblCanLamSangLayMauBenhPhamHangDoi.getColumnModel().getColumn(2).setCellRenderer(new PatientQueueCellRenderer());
        DefaultTableCellRenderer rdrCanLamSangLayMauBenhPhamSo = new DefaultTableCellRenderer();
        rdrCanLamSangLayMauBenhPhamSo.setHorizontalAlignment(SwingConstants.CENTER);
        tblCanLamSangLayMauBenhPhamHangDoi.getColumnModel().getColumn(3).setCellRenderer(rdrCanLamSangLayMauBenhPhamSo);
        tblCanLamSangLayMauBenhPhamHangDoi.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int dong = tblCanLamSangLayMauBenhPhamHangDoi.getSelectedRow();
                selectLayMauBenhPhamChiDinh(dong >= 0 && dong < cacChiDinhDaLoc.size() ? cacChiDinhDaLoc.get(dong) : null);
            }
        });
        JScrollPane scrCanLamSangLayMauBenhPhamCuon2 = new JScrollPane(tblCanLamSangLayMauBenhPhamHangDoi); scrCanLamSangLayMauBenhPhamHangDoiKhungCuon = scrCanLamSangLayMauBenhPhamCuon2;
        scrCanLamSangLayMauBenhPhamCuon2.setBorder(null); scrCanLamSangLayMauBenhPhamCuon2.setColumnHeaderView(tblCanLamSangLayMauBenhPhamHangDoi.getTableHeader());
        scrCanLamSangLayMauBenhPhamCuon2.getViewport().setBackground(Color.WHITE);
        scrCanLamSangLayMauBenhPhamCuon2.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        scrCanLamSangLayMauBenhPhamCuon2.getVerticalScrollBar().setPreferredSize(new Dimension(14, 0));
        pnlCanLamSangLayMauBenhPhamNoiDung2.add(scrCanLamSangLayMauBenhPhamCuon2);
        pnlCanLamSangLayMauBenhPhamChanTrangHangDoi = new JPanel(new BorderLayout()); pnlCanLamSangLayMauBenhPhamChanTrangHangDoi.setBackground(Color.WHITE);
        pnlCanLamSangLayMauBenhPhamChanTrangHangDoi.setPreferredSize(new Dimension(265, 24));
        pnlCanLamSangLayMauBenhPhamChanTrangHangDoi.setBorder(new MatteBorder(1, 0, 0, 0, VIEN_XAM));
        lblCanLamSangLayMauBenhPhamPhongBoLoc = textLabel("(Tất cả phòng lấy mẫu bệnh phẩm)");
        lblCanLamSangLayMauBenhPhamPhongBoLoc.setFont(UngDungPhongChu.NHO);
        lblCanLamSangLayMauBenhPhamPhongBoLoc.setForeground(Color.RED); lblCanLamSangLayMauBenhPhamPhongBoLoc.setBorder(new EmptyBorder(0, 6, 0, 0));
        lblCanLamSangLayMauBenhPhamPhongBoLoc.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblCanLamSangLayMauBenhPhamPhongBoLoc.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { openLayMauBenhPhamLocTheoPhong(pnlCanLamSangLayMauBenhPhamChanTrangHangDoi); }
        });
        pnlCanLamSangLayMauBenhPhamChanTrangHangDoi.add(lblCanLamSangLayMauBenhPhamPhongBoLoc); pnlCanLamSangLayMauBenhPhamNoiDung2.add(pnlCanLamSangLayMauBenhPhamChanTrangHangDoi, BorderLayout.SOUTH);
        updateDateRangeLabel(); return pnlCanLamSangLayMauBenhPhamNoiDung2;
    }

    // Cấu hình bảng
    private static void configureTable(JTable tblCanLamSangLayMauBenhPhamBang2) {
        tblCanLamSangLayMauBenhPhamBang2.setFont(UngDungPhongChu.NHO);
        tblCanLamSangLayMauBenhPhamBang2.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblCanLamSangLayMauBenhPhamBang2.setSelectionBackground(CHON_XANH_DUONG); tblCanLamSangLayMauBenhPhamBang2.setSelectionForeground(Color.WHITE);
        tblCanLamSangLayMauBenhPhamBang2.setShowHorizontalLines(true); tblCanLamSangLayMauBenhPhamBang2.setShowVerticalLines(true);
        tblCanLamSangLayMauBenhPhamBang2.setGridColor(new Color(235, 238, 242));
        tblCanLamSangLayMauBenhPhamBang2.setIntercellSpacing(new Dimension(1, 1));
        tblCanLamSangLayMauBenhPhamBang2.getTableHeader().setFont(UngDungPhongChu.NHO_DAM);
        tblCanLamSangLayMauBenhPhamBang2.getTableHeader().setBackground(Color.WHITE);
        tblCanLamSangLayMauBenhPhamBang2.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer rdrCanLamSangLayMauBenhPhamTieuDe = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tblCanLamSangLayMauBenhPhamNguoiPhuTrach, Object value, boolean selected, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(tblCanLamSangLayMauBenhPhamNguoiPhuTrach, value, false, false, row, col);
                setFont(tblCanLamSangLayMauBenhPhamNguoiPhuTrach.getTableHeader().getFont()); setBackground(Color.WHITE);
                setForeground(Color.BLACK); setHorizontalAlignment(SwingConstants.LEFT);
                setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 1, new Color(220, 220, 220)), new EmptyBorder(0, 6, 0, 2)));
                return this;
            }
        };
        tblCanLamSangLayMauBenhPhamBang2.getTableHeader().setDefaultRenderer(rdrCanLamSangLayMauBenhPhamTieuDe);
    }

    // Dựng bên phải chi tiết
    private JPanel buildRightDetail() {
        JPanel pnlCanLamSangLayMauBenhPhamNoiDung = new JPanel(new BorderLayout()); pnlCanLamSangLayMauBenhPhamNoiDung.setBackground(Color.WHITE);
        LayMauBoCuc cmpCanLamSangLayMauBenhPhamSieuDuLieu = new LayMauBoCuc(1164, 185);
        pnlCanLamSangLayMauBenhPhamSieuDuLieu = cmpCanLamSangLayMauBenhPhamSieuDuLieu;
        cmpCanLamSangLayMauBenhPhamSieuDuLieu.setPreferredSize(new Dimension(700, 114));
        cmpCanLamSangLayMauBenhPhamSieuDuLieu.setBorder(new MatteBorder(0, 0, 1, 0, VIEN_XAM));
        lblCanLamSangLayMauBenhPhamMaVach.setFont(UngDungPhongChu.LAY_MAU_MA_VACH);
        JLabel[] cacGiaTri = {lblCanLamSangLayMauBenhPhamPhieuMa, lblCanLamSangLayMauBenhPhamMaVach, lblCanLamSangLayMauBenhPhamChanDoan, lblCanLamSangLayMauBenhPhamOrderedAt, lblCanLamSangLayMauBenhPhamOrderedTheo, lblCanLamSangLayMauBenhPhamPhieuPlace,
                lblCanLamSangLayMauBenhPhamThuBatDau, lblCanLamSangLayMauBenhPhamNguoiLayMau, lblCanLamSangLayMauBenhPhamThuPlace, lblCanLamSangLayMauBenhPhamThuKetThuc, lblCanLamSangLayMauBenhPhamKetQuaAt, lblCanLamSangLayMauBenhPhamKetQuaTheo};
        String[] cacChuThich = {"Số phiếu chỉ định :", "Barcode :", "Chẩn đoán :", "Ngày chỉ định :", "Người chỉ định :", "Nơi chỉ định :",
                "Bắt đầu lấy mẫu :", "Người lấy mẫu :", "Nơi lấy mẫu :", "Kết thúc lấy mẫu :", "Trả kết quả :", "Người trả kết quả :"};
        int[] xs = {8, 392, 756}, cacDoRong = {371, 350, 376}, nhanCacDoRong = {152, 144, 124};
        for (int i = 0; i < cacGiaTri.length; i++) {
            int dong = i < 9 ? i / 3 : i == 9 ? 3 : 4;
            int col = i < 9 ? i % 3 : i == 11 ? 1 : 0;
            LayMauBoCuc cmpCanLamSangLayMauBenhPhamO2 = new LayMauBoCuc(cacDoRong[col], 34);
            int chieuRongNhan = i == 11 ? 164 : nhanCacDoRong[col];
            JLabel lblCanLamSangLayMauBenhPhamChuThich = textLabel(cacChuThich[i]); lblCanLamSangLayMauBenhPhamChuThich.setFont(UngDungPhongChu.LAY_MAU_CHU_THICH);
            cmpCanLamSangLayMauBenhPhamO2.place(lblCanLamSangLayMauBenhPhamChuThich, 0, 0, chieuRongNhan, 34);
            cmpCanLamSangLayMauBenhPhamO2.place(cacGiaTri[i], chieuRongNhan, 0, cacDoRong[col] - chieuRongNhan, 30);
            cmpCanLamSangLayMauBenhPhamSieuDuLieu.place(cmpCanLamSangLayMauBenhPhamO2, xs[col], 4 + dong * 34, cacDoRong[col], 34);
        }
        pnlCanLamSangLayMauBenhPhamNoiDung.add(cmpCanLamSangLayMauBenhPhamSieuDuLieu, BorderLayout.NORTH);
        moHinhChiTietThanhVien = new DefaultTableModel(new String[]{"Tên Xét Nghiệm", "Số Lượng", "Loại Bệnh Phẩm", "Ghi Chú (Chỉ Định)"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblCanLamSangLayMauBenhPhamChiTiet = new JTable(moHinhChiTietThanhVien); configureTable(tblCanLamSangLayMauBenhPhamChiTiet);
        tblCanLamSangLayMauBenhPhamChiTiet.setFont(UngDungPhongChu.THAN);
        tblCanLamSangLayMauBenhPhamChiTiet.setRowHeight(25);
        int[] doRongCotChiTiet = {430, 80, 190, 230};
        for (int i = 0; i < doRongCotChiTiet.length; i++) {
            tblCanLamSangLayMauBenhPhamChiTiet.getColumnModel().getColumn(i).setPreferredWidth(doRongCotChiTiet[i]);
        }
        tblCanLamSangLayMauBenhPhamChiTiet.setShowHorizontalLines(false); tblCanLamSangLayMauBenhPhamChiTiet.setShowVerticalLines(false);
        DefaultTableCellRenderer rdrCanLamSangLayMauBenhPhamSoLuong = new DefaultTableCellRenderer(); rdrCanLamSangLayMauBenhPhamSoLuong.setHorizontalAlignment(SwingConstants.CENTER);
        tblCanLamSangLayMauBenhPhamChiTiet.getColumnModel().getColumn(1).setCellRenderer(rdrCanLamSangLayMauBenhPhamSoLuong);
        tblCanLamSangLayMauBenhPhamChiTiet.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && daChonChiDinh != null) xuLyLayMauBenhPhamTacVuChinh();
            }
        });
        JScrollPane scrCanLamSangLayMauBenhPhamCuon = new JScrollPane(tblCanLamSangLayMauBenhPhamChiTiet);
        scrCanLamSangLayMauBenhPhamCuon.setBorder(new EmptyBorder(0, 20, 0, 0));
        scrCanLamSangLayMauBenhPhamCuon.setColumnHeaderView(null); scrCanLamSangLayMauBenhPhamCuon.getViewport().setBackground(Color.WHITE);
        LayMauBoCuc cmpCanLamSangLayMauBenhPhamTieuDe2 = new LayMauBoCuc(1164, 75); pnlCanLamSangLayMauBenhPhamTieuDe = cmpCanLamSangLayMauBenhPhamTieuDe2;
        cmpCanLamSangLayMauBenhPhamTieuDe2.setPreferredSize(new Dimension(700, 46));
        cmpCanLamSangLayMauBenhPhamTieuDe2.place(tblCanLamSangLayMauBenhPhamChiTiet.getTableHeader(), 20, 0, 1144, 42);
        lblCanLamSangLayMauBenhPhamNhomDauTrang = textLabel("XÉT NGHIỆM, Trạng thái : —"); lblCanLamSangLayMauBenhPhamNhomDauTrang.setForeground(XANH_DUONG_LIEN_KET);
        lblCanLamSangLayMauBenhPhamNhomDauTrang.setFont(UngDungPhongChu.THAN);
        lblCanLamSangLayMauBenhPhamNhomDauTrang.setBorder(new EmptyBorder(0, 12, 0, 20));
        cmpCanLamSangLayMauBenhPhamTieuDe2.place(lblCanLamSangLayMauBenhPhamNhomDauTrang, 0, 43, 1133, 30);
        JLabel lblCanLamSangLayMauBenhPhamMuiTenThuGon = textLabel("⌃"); lblCanLamSangLayMauBenhPhamMuiTenThuGon.setForeground(XANH_DUONG_LIEN_KET);
        cmpCanLamSangLayMauBenhPhamTieuDe2.place(lblCanLamSangLayMauBenhPhamMuiTenThuGon, 1138, 43, 24, 30);
        JPanel pnlCanLamSangLayMauBenhPhamGiua = new JPanel(new BorderLayout()); pnlCanLamSangLayMauBenhPhamGiua.setBackground(Color.WHITE);
        pnlCanLamSangLayMauBenhPhamGiua.setBorder(new MatteBorder(0, 0, 1, 1, VIEN_XAM));
        pnlCanLamSangLayMauBenhPhamGiua.add(cmpCanLamSangLayMauBenhPhamTieuDe2, BorderLayout.NORTH); pnlCanLamSangLayMauBenhPhamGiua.add(scrCanLamSangLayMauBenhPhamCuon); pnlCanLamSangLayMauBenhPhamNoiDung.add(pnlCanLamSangLayMauBenhPhamGiua);

        JPanel pnlCanLamSangLayMauBenhPhamChanTrang = new JPanel(new BorderLayout()); pnlCanLamSangLayMauBenhPhamChanTrangHanhDong = pnlCanLamSangLayMauBenhPhamChanTrang;
        pnlCanLamSangLayMauBenhPhamChanTrang.setOpaque(true); pnlCanLamSangLayMauBenhPhamChanTrang.setBackground(THANH_CONG_CU_MAU_NEN);
        pnlCanLamSangLayMauBenhPhamChanTrang.setPreferredSize(new Dimension(700, 48));
        pnlCanLamSangLayMauBenhPhamChanTrang.setBorder(new EmptyBorder(5, 10, 5, 10));
        lblCanLamSangLayMauBenhPhamDuoiTrangThai = textLabel("Chọn phiếu xét nghiệm để lấy mẫu hoặc trả kết quả.");
        lblCanLamSangLayMauBenhPhamDuoiTrangThai.setFont(UngDungPhongChu.NHO);
        lblCanLamSangLayMauBenhPhamDuoiTrangThai.setVisible(false);
        lblCanLamSangLayMauBenhPhamDuoiTrangThai.addPropertyChangeListener("text", e -> {
            String thongBao = String.valueOf(e.getNewValue());
            lblCanLamSangLayMauBenhPhamDuoiTrangThai.setVisible(thongBao.startsWith("Không tải") || thongBao.startsWith("Không thể") || thongBao.startsWith("Đang "));
            pnlCanLamSangLayMauBenhPhamChanTrang.setToolTipText(thongBao);
            if (btnCanLamSangLayMauBenhPhamThuHoacKetQua != null) btnCanLamSangLayMauBenhPhamThuHoacKetQua.setToolTipText(String.valueOf(e.getNewValue()));
        });
        pnlCanLamSangLayMauBenhPhamChanTrang.add(lblCanLamSangLayMauBenhPhamDuoiTrangThai, BorderLayout.CENTER);
        JPanel pnlCanLamSangLayMauBenhPhamHanhDong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        pnlCanLamSangLayMauBenhPhamHanhDong.setOpaque(false);
        btnCanLamSangLayMauBenhPhamThuHoacKetQua = new JButton("Lấy Mẫu", new LayMauBieuTuong(COLLECT, 22));
        btnCanLamSangLayMauBenhPhamThuHoacKetQua.setFont(UngDungPhongChu.THAN);
        btnCanLamSangLayMauBenhPhamThuHoacKetQua.setPreferredSize(new Dimension(112, 36));
        btnCanLamSangLayMauBenhPhamThuHoacKetQua.setBackground(new Color(255, 231, 157));
        btnCanLamSangLayMauBenhPhamThuHoacKetQua.setBorder(BorderFactory.createLineBorder(new Color(241, 190, 74)));
        btnCanLamSangLayMauBenhPhamThuHoacKetQua.setFocusPainted(false); btnCanLamSangLayMauBenhPhamThuHoacKetQua.setEnabled(false);
        btnCanLamSangLayMauBenhPhamThuHoacKetQua.addActionListener(e -> xuLyLayMauBenhPhamTacVuChinh());
        btnCanLamSangLayMauBenhPhamInPhieu = new JButton("<html><center>Phiếu Chỉ Định<br>(F3)</center></html>", new LayMauBieuTuong(PRINT, 22));
        btnCanLamSangLayMauBenhPhamInPhieu.setFont(UngDungPhongChu.NHO); btnCanLamSangLayMauBenhPhamInPhieu.setContentAreaFilled(false);
        btnCanLamSangLayMauBenhPhamInPhieu.setPreferredSize(new Dimension(132, 36));
        btnCanLamSangLayMauBenhPhamInPhieu.setBorder(new EmptyBorder(0, 0, 0, 0)); btnCanLamSangLayMauBenhPhamInPhieu.setEnabled(false);
        btnCanLamSangLayMauBenhPhamInPhieu.addActionListener(e -> printLayMauBenhPhamPhieuChiDinh());
        pnlCanLamSangLayMauBenhPhamHanhDong.add(btnCanLamSangLayMauBenhPhamThuHoacKetQua);
        pnlCanLamSangLayMauBenhPhamHanhDong.add(btnCanLamSangLayMauBenhPhamInPhieu);
        pnlCanLamSangLayMauBenhPhamChanTrang.add(pnlCanLamSangLayMauBenhPhamHanhDong, BorderLayout.EAST);
        pnlCanLamSangLayMauBenhPhamNoiDung.add(pnlCanLamSangLayMauBenhPhamChanTrang, BorderLayout.SOUTH); return pnlCanLamSangLayMauBenhPhamNoiDung;
    }

    // Gắn kết các phím tắt
    private void bindShortcuts() {
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("F3"), "printOrder");
        getActionMap().put("printOrder", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { printLayMauBenhPhamPhieuChiDinh(); }
        });
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("F5"), "refreshLab");
        getActionMap().put("refreshLab", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { refreshData(); }
        });
    }

    // Xử lý sự kiện hiện
    @Override
    public void onShow() {
        refreshData();
    }

    @Override
    public void onHide() {
        lanTaiPhieu++;
        if (tacVuTaiPhieu != null) tacVuTaiPhieu.cancel(true);
        tacVuTaiPhieu = null;
    }

    // Moi lan tai chi nhan ket qua cua bo loc va phien hien tai.
    @Override
    public void refreshData() {
        long lanTai = ++lanTaiPhieu;
        if (tacVuTaiPhieu != null) tacVuTaiPhieu.cancel(true);
        tacVuTaiPhieu = null;
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null || !auth.isValid()) {
            tatCaCacChiDinhThanhVien.clear();
            locLayMauBenhPhamTheoBoLoc();
            return;
        }
        LocalDate batDau = tuNgayThanhVien;
        LocalDate ketThuc = denNgayThanhVien;
        int ngayLoaiChiSo = cmpCanLamSangLayMauBenhPhamNgayLoai != null ? cmpCanLamSangLayMauBenhPhamNgayLoai.getSelectedIndex() : 0;
        Integer maUuTien = daChonChiDinh != null ? daChonChiDinh.idChiDinh() : null;
        lblCanLamSangLayMauBenhPhamDuoiTrangThai.setText("Đang tải danh sách phiếu xét nghiệm...");
        lblCanLamSangLayMauBenhPhamHangDoiBoLocTieuDe.setText("Đang tải phiếu…");

        tacVuTaiPhieu = new SwingWorker<>() {
            @Override protected List<PhieuXetNghiem> doInBackground() {
                return boXuLyXetNghiem.getDanhSachPhieuXetNghiem(auth, batDau, ketThuc, ngayLoaiChiSo);
            }

            @Override protected void done() {
                if (lanTai != lanTaiPhieu || isCancelled()) return;
                try {
                    var cacPhieu = get();
                    tatCaCacChiDinhThanhVien.clear();
                    if (auth.equals(KhamBenhPhienNguCanh.current())) tatCaCacChiDinhThanhVien.addAll(cacPhieu);
                    locLayMauBenhPhamTheoBoLoc(maUuTien);
                } catch (CancellationException ex) {
                    // Lan tai da duoc thay the.
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    tatCaCacChiDinhThanhVien.clear();
                    locLayMauBenhPhamTheoBoLoc();
                    lblCanLamSangLayMauBenhPhamHangDoiBoLocTieuDe.setText("Không thể tải phiếu");
                    var lyDo = ex.getCause() != null ? ex.getCause() : ex;
                    lblCanLamSangLayMauBenhPhamDuoiTrangThai.setText("Không tải được danh sách xét nghiệm: " + lyDo.getMessage());
                } finally {
                    if (tacVuTaiPhieu == this) tacVuTaiPhieu = null;
                }
            }
        };
        tacVuTaiPhieu.execute();
    }

    // Lọc danh sách theo các điều kiện đang chọn
    private void locLayMauBenhPhamTheoBoLoc() {
        locLayMauBenhPhamTheoBoLoc(daChonChiDinh != null ? daChonChiDinh.idChiDinh() : null);
    }

    // Lọc danh sách theo các điều kiện đang chọn
    private void locLayMauBenhPhamTheoBoLoc(Integer preferredOrderId) {
        cacChiDinhDaLoc.clear();
        int trangThaiChiSo = cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc != null ? cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc.getSelectedIndex() : 0;
        boolean hienThiDauRa = chkCanLamSangLayMauBenhPhamNgoaiTru == null || chkCanLamSangLayMauBenhPhamNgoaiTru.isSelected();
        boolean hienThiIn = chkCanLamSangLayMauBenhPhamNoiTru == null || chkCanLamSangLayMauBenhPhamNoiTru.isSelected();

        for (PhieuXetNghiem phanTu : tatCaCacChiDinhThanhVien) {
            if (phanTu.isInpatient() && !hienThiIn) continue;
            if (!phanTu.isInpatient() && !hienThiDauRa) continue;
            if ("BHYT".equals(doiTuongBoLocCheDo) && !phanTu.isBhyt()) continue;
            if ("VP".equals(doiTuongBoLocCheDo) && phanTu.isBhyt()) continue;
            TrangThaiChiDinhDichVu st = phanTu.statusEnum();
            if (trangThaiChiSo == 1 && !st.isWaitingForCollection()) continue;
            if (trangThaiChiSo == 2 && !(st.isSampleCollectedWaitingExec() || st.isExecuting() || st.isApproved())) continue;
            if (trangThaiChiSo == 3 && !st.isResultReleased()) continue;
            if (trangThaiChiSo == 4 && !st.isCancelled()) continue;
            if (daChonPhongBoLoc != null && !daChonPhongBoLoc.equalsIgnoreCase(phanTu.tenPhong())) continue;
            if (!nhanhTuKhoa.isEmpty()) {
                String vanBanTimKiem = (phanTu.maVach() + " " + phanTu.maChiDinh() + " " + phanTu.tenBenhNhan()
                        + " " + phanTu.maBenhNhan() + " " + phanTu.tenDichVu()).toLowerCase(Locale.ROOT);
                if (!vanBanTimKiem.contains(nhanhTuKhoa)) continue;
            }
            cacChiDinhDaLoc.add(phanTu);
        }

        moHinhHangDoiThanhVien.setRowCount(0);
        int dongChon = -1;
        for (int i = 0; i < cacChiDinhDaLoc.size(); i++) {
            PhieuXetNghiem it = cacChiDinhDaLoc.get(i);
            moHinhHangDoiThanhVien.addRow(new Object[]{it, it, it, it.soThuTu() > 0 ? it.soThuTu() : (i + 1)});
            if (preferredOrderId != null && preferredOrderId == it.idChiDinh()) {
                dongChon = i;
            }
        }
        updateDateRangeLabel();
        if (lblCanLamSangLayMauBenhPhamHangDoiBoLocTieuDe != null) {
            String tieuDeNgan = switch (trangThaiChiSo) {
                case 1 -> "Chờ lấy mẫu";
                case 2 -> "Đã lấy mẫu";
                case 3 -> "Đã có kết quả";
                case 4 -> "Đã hủy";
                default -> "Tất cả phiếu";
            };
            lblCanLamSangLayMauBenhPhamHangDoiBoLocTieuDe.setText(tieuDeNgan + " (" + cacChiDinhDaLoc.size() + ")");
        }
        if (cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc != null) {
            String coSo = "(Tất cả phiếu) - " + tatCaCacChiDinhThanhVien.size();
            DefaultComboBoxModel<String> m = (DefaultComboBoxModel<String>) cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc.getModel();
            if (!coSo.equals(m.getElementAt(0))) {
                int prev = cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc.getSelectedIndex();
                cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc.setModel(new DefaultComboBoxModel<>(new String[]{
                        coSo,
                        TrangThaiChiDinhDichVu.CHO_THUC_HIEN.getDescription(),
                        TrangThaiChiDinhDichVu.DA_LAY_MAU.getDescription(),
                        TrangThaiChiDinhDichVu.DA_CO_KET_QUA.getDescription(),
                        TrangThaiChiDinhDichVu.DA_HUY.getDescription()
                }));
                cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc.setSelectedIndex(Math.max(0, prev));
            }
        }

        if (dongChon >= 0) {
            tblCanLamSangLayMauBenhPhamHangDoi.setRowSelectionInterval(dongChon, dongChon);
        } else if (!cacChiDinhDaLoc.isEmpty()) {
            tblCanLamSangLayMauBenhPhamHangDoi.setRowSelectionInterval(0, 0);
        } else {
            selectLayMauBenhPhamChiDinh(null);
        }
    }

    // Chọn chỉ định
    private void selectLayMauBenhPhamChiDinh(PhieuXetNghiem item) {
        this.daChonChiDinh = item;
        if (item == null) {
            lblCanLamSangLayMauBenhPhamBenhNhanDong1.setText(" ");
            lblCanLamSangLayMauBenhPhamBenhNhanDong2.setText(" ");
            lblCanLamSangLayMauBenhPhamBenhNhanDong3.setText(" ");
            lblCanLamSangLayMauBenhPhamBHYTHuyHieu.setText(" ");
            lblCanLamSangLayMauBenhPhamBHYTTyLe.setText(" ");
            for (JLabel lblCanLamSangLayMauBenhPhamThongTin2 : List.of(lblCanLamSangLayMauBenhPhamPhieuMa, lblCanLamSangLayMauBenhPhamMaVach, lblCanLamSangLayMauBenhPhamChanDoan, lblCanLamSangLayMauBenhPhamOrderedAt, lblCanLamSangLayMauBenhPhamOrderedTheo,
                    lblCanLamSangLayMauBenhPhamPhieuPlace, lblCanLamSangLayMauBenhPhamThuBatDau, lblCanLamSangLayMauBenhPhamNguoiLayMau, lblCanLamSangLayMauBenhPhamThuPlace, lblCanLamSangLayMauBenhPhamThuKetThuc, lblCanLamSangLayMauBenhPhamKetQuaAt, lblCanLamSangLayMauBenhPhamKetQuaTheo)) {
                lblCanLamSangLayMauBenhPhamThongTin2.setText(" ");
            }
            lblCanLamSangLayMauBenhPhamNhomDauTrang.setText("XÉT NGHIỆM, Trạng thái : —");
            moHinhChiTietThanhVien.setRowCount(0);
            btnCanLamSangLayMauBenhPhamThuHoacKetQua.setEnabled(false);
            btnCanLamSangLayMauBenhPhamInPhieu.setEnabled(false);
            lblCanLamSangLayMauBenhPhamDuoiTrangThai.setText("Không có phiếu xét nghiệm nào trong khoảng ngày đã chọn.");
            return;
        }

        int nam = item.ngaySinh() != null ? item.ngaySinh().getYear() : 0;
        int tuoi = nam > 0 ? Math.max(0, LocalDate.now(NGHIEP_VU_MUI_GIO).getYear() - nam) : 0;
        String gioiTinhChuoi = "M".equalsIgnoreCase(item.gioiTinh()) ? "Nam" : ("F".equalsIgnoreCase(item.gioiTinh()) ? "Nữ" : item.gioiTinh());
        lblCanLamSangLayMauBenhPhamBenhNhanDong1.setText(item.tenBenhNhan().toUpperCase(Locale.ROOT)
                + " | " + item.maBenhNhan()
                + (nam > 0 ? " | " + nam + " (" + tuoi + " tuổi)" : "")
                + (gioiTinhChuoi.isBlank() ? "" : " | " + gioiTinhChuoi));
        String bhytInfo = item.soTheBHYT().isBlank() ? "Viện phí" : item.soTheBHYT();
        lblCanLamSangLayMauBenhPhamBenhNhanDong2.setText("Mã VP: " + item.idLuotKham() + " | " + bhytInfo);
        lblCanLamSangLayMauBenhPhamBenhNhanDong3.setText(item.diaChi().isBlank() ? " " : item.diaChi());
        lblCanLamSangLayMauBenhPhamBHYTHuyHieu.setText(item.isBhyt() ? "BHYT" : "VP");
        lblCanLamSangLayMauBenhPhamBHYTTyLe.setText(item.isBhyt() ? (item.tyLeBHYT() > 0 ? item.tyLeBHYT() + "%" : "80%") : "");

        lblCanLamSangLayMauBenhPhamPhieuMa.setText(item.maChiDinh());
        lblCanLamSangLayMauBenhPhamMaVach.setText(item.maVach());
        lblCanLamSangLayMauBenhPhamChanDoan.setText(blankDash(item.chanDoan()));
        lblCanLamSangLayMauBenhPhamOrderedAt.setText(item.thoiDiemChiDinh() != null ? DINH_DANG_NGAY_GIO.format(item.thoiDiemChiDinh()) : " ");
        lblCanLamSangLayMauBenhPhamOrderedTheo.setText(blankDash(item.tenNguoiChiDinh()));
        lblCanLamSangLayMauBenhPhamPhieuPlace.setText(blankDash(item.tenKhoa()));
        lblCanLamSangLayMauBenhPhamThuBatDau.setText(item.thoiDiemThuMau() != null ? DINH_DANG_NGAY_GIO.format(item.thoiDiemThuMau()) : " ");
        String boThu = item.tenNguoiThuMau() != null && !item.tenNguoiThuMau().isBlank()
                ? item.tenNguoiThuMau() : item.tenNguoiThucHien();
        lblCanLamSangLayMauBenhPhamNguoiLayMau.setText(item.thoiDiemThuMau() != null ? blankDash(boThu) : " ");
        String viTri = item.noiLayMau() != null && !item.noiLayMau().isBlank()
                ? item.noiLayMau() : item.tenPhong();
        lblCanLamSangLayMauBenhPhamThuPlace.setText(blankDash(viTri));
        LocalDateTime ketThucTai = item.thoiDiemKetThucLayMau() != null ? item.thoiDiemKetThucLayMau() : item.thoiDiemCoKetQua();
        lblCanLamSangLayMauBenhPhamThuKetThuc.setText(ketThucTai != null ? DINH_DANG_NGAY_GIO.format(ketThucTai) : " ");
        lblCanLamSangLayMauBenhPhamKetQuaAt.setText(item.thoiDiemCoKetQua() != null ? DINH_DANG_NGAY_GIO.format(item.thoiDiemCoKetQua()) : " ");
        lblCanLamSangLayMauBenhPhamKetQuaTheo.setText(item.thoiDiemCoKetQua() != null ? blankDash(item.tenNguoiThucHien()) : " ");

        String nhanTrangThai2 = item.statusEnum().getDescription();
        String grp = item.tenNhomXetNghiem() != null && !item.tenNhomXetNghiem().isBlank()
                ? " " + item.tenNhomXetNghiem().toUpperCase(Locale.ROOT) : "";
        lblCanLamSangLayMauBenhPhamNhomDauTrang.setText("XÉT NGHIỆM" + grp + ", Trạng thái : " + nhanTrangThai2);

        moHinhChiTietThanhVien.setRowCount(0);
        if (item.xetNghiem() != null && !item.xetNghiem().isEmpty()) {
            for (var dongChiTiet : item.xetNghiem()) {
                moHinhChiTietThanhVien.addRow(new Object[]{
                        dongChiTiet.tenDichVu(),
                        dongChiTiet.soLuong().stripTrailingZeros().toPlainString(),
                        dongChiTiet.loaiBenhPham().isBlank() ? "Máu hóa sinh, miễn dịch" : dongChiTiet.loaiBenhPham(),
                        dongChiTiet.ghiChu().isBlank() ? dongChiTiet.ketQuaDangChu() : dongChiTiet.ghiChu()
                });
            }
        } else {
            moHinhChiTietThanhVien.addRow(new Object[]{
                    item.tenDichVu(),
                    item.soLuong().stripTrailingZeros().toPlainString(),
                    item.loaiBenhPham().isBlank() ? "Máu / Bệnh phẩm" : item.loaiBenhPham(),
                    item.ketLuanDangChu().isBlank() ? item.ketQuaDangChu() : item.ketLuanDangChu()
            });
        }
        if (moHinhChiTietThanhVien.getRowCount() > 0) {
            tblCanLamSangLayMauBenhPhamChiTiet.setRowSelectionInterval(0, 0);
        }

        btnCanLamSangLayMauBenhPhamInPhieu.setEnabled(true);
        boolean canThu = item.statusEnum().isWaitingForCollection();
        btnCanLamSangLayMauBenhPhamThuHoacKetQua.setText("Lấy Mẫu");
        btnCanLamSangLayMauBenhPhamThuHoacKetQua.setBackground(new Color(255, 231, 157));
        btnCanLamSangLayMauBenhPhamThuHoacKetQua.setEnabled(canThu);
        lblCanLamSangLayMauBenhPhamDuoiTrangThai.setText("Phiếu " + item.maChiDinh() + " | Barcode: " + item.maVach() + " | Trạng thái: " + nhanTrangThai2);
    }

    // Xử lý chính thao tác
    private void xuLyLayMauBenhPhamTacVuChinh() {
        if (daChonChiDinh == null) return;
        if (daChonChiDinh.statusEnum().isWaitingForCollection()) {
            markSampleCollected(daChonChiDinh);
        } else if (!GraphicsEnvironment.isHeadless()) {
            JOptionPane.showMessageDialog(this,
                    "Phiếu " + daChonChiDinh.maChiDinh() + " (Barcode " + daChonChiDinh.maVach() + ") đã được lấy mẫu.\n"
                            + "Vui lòng chuyển sang tab [Xét Nghiệm] để nhập và trả kết quả xét nghiệm.",
                    "Lấy Mẫu Bệnh Phẩm", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    // Đánh dấu mẫu collected
    private void markSampleCollected(PhieuXetNghiem item) {
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null || !auth.isValid()) return;
        if (!item.daThanhToan()) {
            int cauTraLoi = JOptionPane.showConfirmDialog(this,
                    "Lượt khám của bệnh nhân " + item.tenBenhNhan() + " còn khoản viện phí chưa thanh toán hết tại Thu Ngân.\n"
                            + "Bạn vẫn muốn tiến hành lấy mẫu cho phiếu " + item.maChiDinh() + " (" + item.maVach() + ")?",
                    "Cảnh Báo Viện Phí", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (cauTraLoi != JOptionPane.YES_OPTION) return;
        } else {
            int xacNhan = JOptionPane.showConfirmDialog(this,
                    "Xác nhận bắt đầu lấy mẫu cho phiếu " + item.maChiDinh() + " - Barcode " + item.maVach()
                            + " (" + item.tenBenhNhan() + ")?",
                    "Lấy Mẫu Bệnh Phẩm", JOptionPane.YES_NO_OPTION);
            if (xacNhan != JOptionPane.YES_OPTION) return;
        }

        btnCanLamSangLayMauBenhPhamThuHoacKetQua.setEnabled(false);
        lblCanLamSangLayMauBenhPhamDuoiTrangThai.setText("Đang ghi nhận lấy mẫu...");
        new SwingWorker<Boolean, Void>() {
            @Override protected Boolean doInBackground() throws Exception {
                return boXuLyXetNghiem.markDaLayMau(
                        item.idLuotKham(), item.maVach(), item.idChiDinh(), auth);
            }

            @Override protected void done() {
                if (!auth.equals(KhamBenhPhienNguCanh.current())) return;
                try {
                    if (Boolean.TRUE.equals(get())) {
                        lblCanLamSangLayMauBenhPhamDuoiTrangThai.setText("Đã lấy mẫu thành công cho phiếu " + item.maChiDinh() + " (Đã chuyển sang màn hình Xét Nghiệm).");
                        refreshData();
                    } else {
                        btnCanLamSangLayMauBenhPhamThuHoacKetQua.setEnabled(true);
                        JOptionPane.showMessageDialog(LayMauBenhPhamManHinh.this,
                                "Phiếu không còn ở trạng thái Đang chờ.", "Lấy Mẫu", JOptionPane.WARNING_MESSAGE);
                        refreshData();
                    }
                } catch (Exception ex) {
                    btnCanLamSangLayMauBenhPhamThuHoacKetQua.setEnabled(true);
                    JOptionPane.showMessageDialog(LayMauBenhPhamManHinh.this,
                            "Không thể cập nhật trạng thái lấy mẫu: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Mở đang chọn dòng kết quả hộp thoại
    private void openLayMauBenhPhamNhapKetQuaDongDaChon() {
        if (daChonChiDinh == null) return;
        int dong = tblCanLamSangLayMauBenhPhamChiTiet != null ? tblCanLamSangLayMauBenhPhamChiTiet.getSelectedRow() : -1;
        if (daChonChiDinh.xetNghiem() != null && dong >= 0 && dong < daChonChiDinh.xetNghiem().size()) {
            var dongChiTiet = daChonChiDinh.xetNghiem().get(dong);
            openLayMauBenhPhamNhapKetQua(dongChiTiet.idChiDinh(), daChonChiDinh.tenBenhNhan(), dongChiTiet.tenDichVu());
            return;
        }
        openLayMauBenhPhamNhapKetQua(daChonChiDinh);
    }

    // Mở kết quả entry hộp thoại
    private void openLayMauBenhPhamNhapKetQua(PhieuXetNghiem item) {
        if (item == null) return;
        openLayMauBenhPhamNhapKetQua(item.idChiDinh(), item.tenBenhNhan(), item.tenDichVu());
    }

    // Mở kết quả entry hộp thoại
    private void openLayMauBenhPhamNhapKetQua(int orderId, String patientName, String serviceName) {
        if (GraphicsEnvironment.isHeadless()) return;
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        var hopThoai = new KetQuaCanLamSangHopThoai(
                chuSoHuu instanceof Frame f ? f : null,
                orderId,
                patientName,
                serviceName,
                cacDichVuThanhVien,
                this::refreshData);
        hopThoai.setVisible(true);
    }

    // In chỉ định phiếu
    private void printLayMauBenhPhamPhieuChiDinh() {
        if (GraphicsEnvironment.isHeadless() || daChonChiDinh == null) return;
        PhieuXetNghiem o = daChonChiDinh;
        int nam = o.ngaySinh() != null ? o.ngaySinh().getYear() : 0;
        int tuoi = nam > 0 ? Math.max(0, LocalDate.now(NGHIEP_VU_MUI_GIO).getYear() - nam) : 0;
        String gioiTinhChuoi = "M".equalsIgnoreCase(o.gioiTinh()) ? "Nam" : ("F".equalsIgnoreCase(o.gioiTinh()) ? "Nữ" : o.gioiTinh());
        String nhom = "PHÒNG XÉT NGHIỆM";
        String nhomPhu = o.tenNhomXetNghiem() != null && !o.tenNhomXetNghiem().isBlank() ? o.tenNhomXetNghiem() : "Xét nghiệm";
        String viTri2 = o.noiLayMau() != null && !o.noiLayMau().isBlank() ? o.noiLayMau() : o.tenPhong();
        String performed = o.statusEnum().isResultReleased() ? "✓" : "";
        String hangDoiNo = o.soThuTu() > 0 ? String.valueOf(o.soThuTu()) : "";

        List<OrderItem> cacPhanTu = new ArrayList<>();
        if (o.xetNghiem() != null && !o.xetNghiem().isEmpty()) {
            for (var dongChiTiet : o.xetNghiem()) {
                String qty = dongChiTiet.soLuong() != null ? dongChiTiet.soLuong().stripTrailingZeros().toPlainString() : "1";
                String ghiChu = dongChiTiet.ghiChu() != null && !dongChiTiet.ghiChu().isBlank() ? dongChiTiet.ghiChu() : dongChiTiet.loaiBenhPham();
                cacPhanTu.add(new OrderItem(nhom, dongChiTiet.tenDichVu(), qty, "Lần", ghiChu,
                        nhom, nhomPhu, hangDoiNo, o.maVach(), viTri2, performed));
            }
        } else {
            String qty = o.soLuong() != null ? o.soLuong().stripTrailingZeros().toPlainString() : "1";
            String ghiChu = o.ketLuanDangChu() != null && !o.ketLuanDangChu().isBlank() ? o.ketLuanDangChu() : o.loaiBenhPham();
            cacPhanTu.add(new OrderItem(nhom, o.tenDichVu(), qty, "Lần", ghiChu,
                    nhom, nhomPhu, hangDoiNo, o.maVach(), viTri2, performed));
        }

        ClinicalOrderData duLieu = new ClinicalOrderData(
                o.maBenhNhan(),
                o.tenBenhNhan(),
                nam > 0 ? String.valueOf(nam) : "",
                tuoi > 0 ? tuoi + " tuổi" : "",
                gioiTinhChuoi,
                o.soTheBHYT().isBlank() ? "Viện phí" : o.soTheBHYT(),
                "",
                o.diaChi(),
                o.tenKhoa(),
                o.chanDoan(),
                "BA-" + o.idLuotKham(),
                o.maBenhNhan(),
                "VP-" + o.idLuotKham(),
                o.isBhyt() ? "BHYT" : "Viện phí",
                o.thoiDiemChiDinh() != null ? DINH_DANG_NGAY_GIO.format(o.thoiDiemChiDinh()) : "",
                cacPhanTu
        );
        new PhieuChiDinhCanLamSangInHopThoai(SwingUtilities.getWindowAncestor(this), duLieu).setVisible(true);
    }

    // Hiển thị ngày khoảng thời gian menu
    private void openLayMauBenhPhamChonKhoangNgay(Component invoker) {
        JPopupMenu pumCanLamSangLayMauBenhPhamTrinhDon4 = new JPopupMenu();
        LocalDate homNay = LocalDate.now(NGHIEP_VU_MUI_GIO);
        JMenuItem mniCanLamSangLayMauBenhPhamHomNay = new JMenuItem("Hôm nay (" + homNay.format(NGAY_NGAN) + ")");
        mniCanLamSangLayMauBenhPhamHomNay.addActionListener(e -> datLayMauBenhPhamKhoangNgay(homNay, homNay));
        pumCanLamSangLayMauBenhPhamTrinhDon4.add(mniCanLamSangLayMauBenhPhamHomNay);

        LocalDate homQua = homNay.minusDays(1);
        JMenuItem mniCanLamSangLayMauBenhPhamHomQua = new JMenuItem("Hôm qua (" + homQua.format(NGAY_NGAN) + ")");
        mniCanLamSangLayMauBenhPhamHomQua.addActionListener(e -> datLayMauBenhPhamKhoangNgay(homQua, homQua));
        pumCanLamSangLayMauBenhPhamTrinhDon4.add(mniCanLamSangLayMauBenhPhamHomQua);

        JMenuItem mniCanLamSangLayMauBenhPham7NgayGanNgay = new JMenuItem("7 ngày gần đây");
        mniCanLamSangLayMauBenhPham7NgayGanNgay.addActionListener(e -> datLayMauBenhPhamKhoangNgay(homNay.minusDays(6), homNay));
        pumCanLamSangLayMauBenhPhamTrinhDon4.add(mniCanLamSangLayMauBenhPham7NgayGanNgay);

        JMenuItem mniCanLamSangLayMauBenhPham30NgayGanNgay = new JMenuItem("30 ngày gần đây");
        mniCanLamSangLayMauBenhPham30NgayGanNgay.addActionListener(e -> datLayMauBenhPhamKhoangNgay(homNay.minusDays(29), homNay));
        pumCanLamSangLayMauBenhPhamTrinhDon4.add(mniCanLamSangLayMauBenhPham30NgayGanNgay);

        pumCanLamSangLayMauBenhPhamTrinhDon4.addSeparator();
        JMenuItem mniCanLamSangLayMauBenhPhamChonKhoangNgay = new JMenuItem("Chọn khoảng ngày...");
        mniCanLamSangLayMauBenhPhamChonKhoangNgay.addActionListener(e -> promptCustomDateRange());
        pumCanLamSangLayMauBenhPhamTrinhDon4.add(mniCanLamSangLayMauBenhPhamChonKhoangNgay);
        pumCanLamSangLayMauBenhPhamTrinhDon4.show(invoker, 0, invoker.getHeight());
    }

    // Hỏi xác nhận tùy chỉnh ngày khoảng thời gian
    private void promptCustomDateRange() {
        if (GraphicsEnvironment.isHeadless()) return;
        JTextField txtCanLamSangLayMauBenhPhamTu = new JTextField(tuNgayThanhVien.format(NGAY_DAU_VAO), 12);
        JTextField txtCanLamSangLayMauBenhPhamDen = new JTextField(denNgayThanhVien.format(NGAY_DAU_VAO), 12);
        JPanel pnlCanLamSangLayMauBenhPhamKhung2 = new JPanel(new GridLayout(2, 2, 6, 6));
        pnlCanLamSangLayMauBenhPhamKhung2.add(new JLabel("Từ ngày (dd/MM/yyyy):")); pnlCanLamSangLayMauBenhPhamKhung2.add(txtCanLamSangLayMauBenhPhamTu);
        pnlCanLamSangLayMauBenhPhamKhung2.add(new JLabel("Đến ngày (dd/MM/yyyy):")); pnlCanLamSangLayMauBenhPhamKhung2.add(txtCanLamSangLayMauBenhPhamDen);
        if (JOptionPane.showConfirmDialog(this, pnlCanLamSangLayMauBenhPhamKhung2, "Lọc Phiếu Xét Nghiệm Theo Ngày",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            datLayMauBenhPhamKhoangNgay(LocalDate.parse(txtCanLamSangLayMauBenhPhamTu.getText().trim(), NGAY_DAU_VAO),
                    LocalDate.parse(txtCanLamSangLayMauBenhPhamDen.getText().trim(), NGAY_DAU_VAO));
        } catch (DateTimeException ex) {
            JOptionPane.showMessageDialog(this, "Ngày không hợp lệ (nhập dd/MM/yyyy).", "Lọc Ngày", JOptionPane.WARNING_MESSAGE);
        }
    }

    // Gán ngày khoảng thời gian
    public void datLayMauBenhPhamKhoangNgay(LocalDate from, LocalDate to) {
        LocalDate homNay = LocalDate.now(NGHIEP_VU_MUI_GIO);
        LocalDate s = from != null ? from : homNay;
        LocalDate e = to != null ? to : s;
        if (s.isAfter(e)) { LocalDate tmp = s; s = e; e = tmp; }
        this.tuNgayThanhVien = s;
        this.denNgayThanhVien = e;
        updateDateRangeLabel();
        refreshData();
    }

    // Hiển thị popup Tùy Chọn lọc hàng đợi CLS giống Khám Bệnh & Thu Ngân
    private void openLayMauBenhPhamTuyChonLocXetNghiem(Component invoker) {
        JPopupMenu pumCanLamSangLayMauBenhPhamTrinhDon3 = new JPopupMenu();
        int hienTaiTrangThaiChiSo = cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc != null ? cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc.getSelectedIndex() : 0;

        JMenuItem mniCanLamSangLayMauBenhPhamTrangThaiPhieuCLS = new JMenuItem("Trạng thái phiếu CLS");
        mniCanLamSangLayMauBenhPhamTrangThaiPhieuCLS.setEnabled(false);
        mniCanLamSangLayMauBenhPhamTrangThaiPhieuCLS.setFont(UngDungPhongChu.NHO_DAM);
        pumCanLamSangLayMauBenhPhamTrinhDon3.add(mniCanLamSangLayMauBenhPhamTrangThaiPhieuCLS);

        ButtonGroup nhomTrangThai = new ButtonGroup();
        String[] trangThaiCacNhan = {"Tất cả phiếu", "Chờ lấy mẫu", "Đã lấy mẫu", "Đã có kết quả", "Đã hủy"};
        for (int i = 0; i < trangThaiCacNhan.length; i++) {
            final int idx = i;
            JRadioButtonMenuItem mniCanLamSangLayMauBenhPhamPhanTu2 = new JRadioButtonMenuItem(trangThaiCacNhan[i], hienTaiTrangThaiChiSo == idx);
            mniCanLamSangLayMauBenhPhamPhanTu2.setFont(UngDungPhongChu.NHO);
            mniCanLamSangLayMauBenhPhamPhanTu2.addActionListener(e -> {
                if (cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc != null && idx < cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc.getItemCount()) {
                    cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc.setSelectedIndex(idx);
                } else {
                    locLayMauBenhPhamTheoBoLoc();
                }
            });
            nhomTrangThai.add(mniCanLamSangLayMauBenhPhamPhanTu2);
            pumCanLamSangLayMauBenhPhamTrinhDon3.add(mniCanLamSangLayMauBenhPhamPhanTu2);
        }

        pumCanLamSangLayMauBenhPhamTrinhDon3.addSeparator();
        JMenuItem mniCanLamSangLayMauBenhPhamDoiTuong = new JMenuItem("Đối tượng");
        mniCanLamSangLayMauBenhPhamDoiTuong.setEnabled(false);
        mniCanLamSangLayMauBenhPhamDoiTuong.setFont(UngDungPhongChu.NHO_DAM);
        pumCanLamSangLayMauBenhPhamTrinhDon3.add(mniCanLamSangLayMauBenhPhamDoiTuong);

        ButtonGroup nhomDoiTuong = new ButtonGroup();
        String[][] tuyChonDoiTuong = {
                {"Tất cả đối tượng", "ALL"},
                {"BHYT", "BHYT"},
                {"Viện phí", "VP"}
        };
        for (String[] opt : tuyChonDoiTuong) {
            JRadioButtonMenuItem mniCanLamSangLayMauBenhPhamPhanTu = new JRadioButtonMenuItem(opt[0], opt[1].equals(doiTuongBoLocCheDo));
            mniCanLamSangLayMauBenhPhamPhanTu.setFont(UngDungPhongChu.NHO);
            mniCanLamSangLayMauBenhPhamPhanTu.addActionListener(e -> {
                doiTuongBoLocCheDo = opt[1];
                locLayMauBenhPhamTheoBoLoc();
            });
            nhomDoiTuong.add(mniCanLamSangLayMauBenhPhamPhanTu);
            pumCanLamSangLayMauBenhPhamTrinhDon3.add(mniCanLamSangLayMauBenhPhamPhanTu);
        }

        pumCanLamSangLayMauBenhPhamTrinhDon3.addSeparator();
        JMenuItem mniCanLamSangLayMauBenhPhamDatLaiBoLocMac = new JMenuItem("Đặt lại bộ lọc (Mặc định)");
        mniCanLamSangLayMauBenhPhamDatLaiBoLocMac.setFont(UngDungPhongChu.NHO_DAM);
        mniCanLamSangLayMauBenhPhamDatLaiBoLocMac.addActionListener(e -> {
            doiTuongBoLocCheDo = "ALL";
            daChonPhongBoLoc = null;
            if (lblCanLamSangLayMauBenhPhamPhongBoLoc != null) lblCanLamSangLayMauBenhPhamPhongBoLoc.setText("(Tất cả phòng lấy mẫu bệnh phẩm)");
            if (chkCanLamSangLayMauBenhPhamNgoaiTru != null) chkCanLamSangLayMauBenhPhamNgoaiTru.setSelected(true);
            if (chkCanLamSangLayMauBenhPhamNoiTru != null) chkCanLamSangLayMauBenhPhamNoiTru.setSelected(true);
            if (txtCanLamSangLayMauBenhPhamNhanhTimKiem != null) txtCanLamSangLayMauBenhPhamNhanhTimKiem.setText("");
            if (cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc != null && cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc.getItemCount() > 0) cmpCanLamSangLayMauBenhPhamTrangThaiBoLoc.setSelectedIndex(0);
            locLayMauBenhPhamTheoBoLoc();
        });
        pumCanLamSangLayMauBenhPhamTrinhDon3.add(mniCanLamSangLayMauBenhPhamDatLaiBoLocMac);

        pumCanLamSangLayMauBenhPhamTrinhDon3.show(invoker, 0, invoker.getHeight());
    }

    // Hiển thị phòng khám bộ lọc menu
    private void openLayMauBenhPhamLocTheoPhong(Component invoker) {
        JPopupMenu pumCanLamSangLayMauBenhPhamTrinhDon2 = new JPopupMenu();
        JMenuItem mniCanLamSangLayMauBenhPhamTatCaPhongLayMau = new JMenuItem("(Tất cả phòng lấy mẫu bệnh phẩm)");
        mniCanLamSangLayMauBenhPhamTatCaPhongLayMau.addActionListener(e -> {
            daChonPhongBoLoc = null;
            lblCanLamSangLayMauBenhPhamPhongBoLoc.setText("(Tất cả phòng lấy mẫu bệnh phẩm)");
            locLayMauBenhPhamTheoBoLoc();
        });
        pumCanLamSangLayMauBenhPhamTrinhDon2.add(mniCanLamSangLayMauBenhPhamTatCaPhongLayMau);
        Set<String> cacPhong = new TreeSet<>();
        for (PhieuXetNghiem it : tatCaCacChiDinhThanhVien) {
            if (!it.tenPhong().isBlank()) cacPhong.add(it.tenPhong());
        }
        if (!cacPhong.isEmpty()) pumCanLamSangLayMauBenhPhamTrinhDon2.addSeparator();
        for (String r : cacPhong) {
            JMenuItem mniCanLamSangLayMauBenhPhamMucTrinhDon = new JMenuItem(r);
            mniCanLamSangLayMauBenhPhamMucTrinhDon.addActionListener(e -> {
                daChonPhongBoLoc = r;
                lblCanLamSangLayMauBenhPhamPhongBoLoc.setText(r);
                locLayMauBenhPhamTheoBoLoc();
            });
            pumCanLamSangLayMauBenhPhamTrinhDon2.add(mniCanLamSangLayMauBenhPhamMucTrinhDon);
        }
        pumCanLamSangLayMauBenhPhamTrinhDon2.show(invoker, 0, -pumCanLamSangLayMauBenhPhamTrinhDon2.getPreferredSize().height);
    }

    // Bật tắt nhanh tìm kiếm
    private void toggleQuickSearch() {
        boolean hienThi = !pnlCanLamSangLayMauBenhPhamNhanhTimKiem.isVisible();
        pnlCanLamSangLayMauBenhPhamNhanhTimKiem.setVisible(hienThi);
        if (hienThi) txtCanLamSangLayMauBenhPhamNhanhTimKiem.requestFocusInWindow();
        else txtCanLamSangLayMauBenhPhamNhanhTimKiem.setText("");
        revalidate();
    }

    // Xử lý sự kiện nhanh tìm kiếm thay đổi
    private void findLayMauBenhPhamTheoTuKhoa() {
        nhanhTuKhoa = txtCanLamSangLayMauBenhPhamNhanhTimKiem.getText() == null ? "" : txtCanLamSangLayMauBenhPhamNhanhTimKiem.getText().trim().toLowerCase(Locale.ROOT);
        locLayMauBenhPhamTheoBoLoc();
    }

    // Cập nhật ngày khoảng thời gian nhãn
    private void updateDateRangeLabel() {
        long bh = cacChiDinhDaLoc.stream().filter(PhieuXetNghiem::isBhyt).count();
        long vp = cacChiDinhDaLoc.size() - bh;
        lblCanLamSangLayMauBenhPhamNgayKhoang.setText(tuNgayThanhVien.format(NGAY_NGAN) + " >> " + denNgayThanhVien.format(NGAY_NGAN) + " - BH(" + bh + ") VP(" + vp + ")");
    }

    // Xử lý biểu tượng nổi bật nút
    private static JButton iconTopBtn(LayMauBieuTuong.Kind kind, String text) {
        JButton btnCanLamSangLayMauBenhPhamThaoTac = new JButton(text, new LayMauBieuTuong(kind, 22));
        btnCanLamSangLayMauBenhPhamThaoTac.setFont(UngDungPhongChu.NHO);
        btnCanLamSangLayMauBenhPhamThaoTac.setHorizontalTextPosition(SwingConstants.CENTER);
        btnCanLamSangLayMauBenhPhamThaoTac.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnCanLamSangLayMauBenhPhamThaoTac.setIconTextGap(2); btnCanLamSangLayMauBenhPhamThaoTac.setFocusPainted(false);
        btnCanLamSangLayMauBenhPhamThaoTac.setContentAreaFilled(false); btnCanLamSangLayMauBenhPhamThaoTac.setBorder(new EmptyBorder(0, 0, 0, 0));
        btnCanLamSangLayMauBenhPhamThaoTac.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); return btnCanLamSangLayMauBenhPhamThaoTac;
    }

    // Xử lý dotted giá trị
    private static JLabel dottedValue(Color foreground) {
        JLabel lblCanLamSangLayMauBenhPhamThongTin = new JLabel(" "); lblCanLamSangLayMauBenhPhamThongTin.setFont(UngDungPhongChu.LAY_MAU);
        lblCanLamSangLayMauBenhPhamThongTin.setForeground(foreground);
        // Only the baseline is painted, leaving the metadata cells visually open.
        lblCanLamSangLayMauBenhPhamThongTin.setBorder(new javax.swing.border.AbstractBorder() {
            @Override public Insets getBorderInsets(Component c) { return new Insets(0, 0, 1, 0); }
            @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
                g.setColor(new Color(145, 145, 145));
                for (int i = x; i < x + w; i += 2) g.drawLine(i, y + h - 1, i, y + h - 1);
            }
        });
        return lblCanLamSangLayMauBenhPhamThongTin;
    }

    // Xử lý trống gạch nối
    private static String blankDash(String s) {
        return s == null || s.isBlank() ? " " : s.trim();
    }

    private static final class StatusCellRenderer extends DefaultTableCellRenderer {
        private Color mauDauCham;
        @Override public Component getTableCellRendererComponent(JTable tblCanLamSangLayMauBenhPhamBang, Object value, boolean selected, boolean focus, int row, int col) {
            super.getTableCellRendererComponent(tblCanLamSangLayMauBenhPhamBang, "", selected, false, row, col);
            setBackground(Color.WHITE);
            mauDauCham = selected ? null : new Color(143, 0, 177);
            if (!selected && value instanceof PhieuXetNghiem phanTu) {
                mauDauCham = switch (phanTu.statusEnum()) {
                    case DA_CO_KET_QUA -> new Color(0, 148, 50);
                    case DA_LAY_MAU, DANG_THUC_HIEN, CHO_KET_QUA, DA_DUYET_KET_QUA -> CHON_XANH_DUONG;
                    case DA_HUY -> new Color(180, 45, 45);
                    default -> new Color(143, 0, 177);
                };
            }
            return this;
        }
        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (mauDauCham == null) return;
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(mauDauCham); int d = Math.max(8, (int) (getWidth() * .72));
            g.fillOval((getWidth() - d) / 2, (getHeight() - d) / 2, d, d); g.dispose();
        }
    }

    private static final class BarcodeCellRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable tblCanLamSangLayMauBenhPhamBang3, Object value, boolean selected, boolean focus, int row, int col) {
            super.getTableCellRendererComponent(tblCanLamSangLayMauBenhPhamBang3, value instanceof PhieuXetNghiem phanTu ? phanTu.maVach() : "", selected, false, row, col);
            setFont(tblCanLamSangLayMauBenhPhamBang3.getFont()); setHorizontalAlignment(SwingConstants.CENTER);
            setBackground(selected ? CHON_XANH_DUONG : row % 2 == 0 ? Color.WHITE : new Color(248, 248, 248));
            return this;
        }
    }

    private static final class PatientQueueCellRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable tblCanLamSangLayMauBenhPhamBang4, Object value, boolean selected, boolean focus, int row, int col) {
            super.getTableCellRendererComponent(tblCanLamSangLayMauBenhPhamBang4, "", selected, false, row, col);
            if (value instanceof PhieuXetNghiem phanTu) {
                String ten = html(phanTu.tenBenhNhan().toUpperCase(Locale.ROOT));
                setText("<html><b>" + ten + "</b><br>" + html(phanTu.maBenhNhan() + " - " + phanTu.shortSubjectTag()) + "</html>");
            }
            setFont(tblCanLamSangLayMauBenhPhamBang4.getFont());
            setBackground(selected ? CHON_XANH_DUONG : row % 2 == 0 ? Color.WHITE : new Color(248, 248, 248));
            setBorder(new EmptyBorder(0, Math.max(3, tblCanLamSangLayMauBenhPhamBang4.getRowHeight() / 8), 0, 0)); return this;
        }
        // Xử lý nội dung HTML
        private static String html(String text) { return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }
    }
}
