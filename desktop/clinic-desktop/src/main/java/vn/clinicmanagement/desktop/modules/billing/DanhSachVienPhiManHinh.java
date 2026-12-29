package vn.clinicmanagement.desktop.modules.billing;

import vn.clinicmanagement.application.billing.interfaces.IBaoCaoDoanhThuVienPhiRepository;
import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository;
import vn.clinicmanagement.desktop.modules.billing.dialogs.DanhSachPhieuThuKhung;

import vn.clinicmanagement.application.billing.handler.ThongTinVienPhiHandler;
import vn.clinicmanagement.application.billing.handler.HangDoiVienPhiHandler;
import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.desktop.modules.print.thungan.thanhtoan.PhieuThanhToanThuocXemTruocKhung;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.billing.get.GetHoaDonTheoLuotKhamQuery;
import vn.clinicmanagement.application.billing.get.GetBenhNhanCongNoQuery;
import vn.clinicmanagement.application.billing.dto.HoaDonDTO;
import vn.clinicmanagement.application.billing.dto.HoaDonDongDTO;
import vn.clinicmanagement.application.billing.dto.BienNhanDTO;
import vn.clinicmanagement.application.billing.dto.BienNhanHoanTraDTO;
import vn.clinicmanagement.application.billing.dto.BenhNhanCongNoDTO;
import vn.clinicmanagement.application.billing.record.RecordThanhToanCommand;
import vn.clinicmanagement.application.billing.record.RecordThanhToanBienNhan;
import vn.clinicmanagement.application.billing.refund.RecordHoanTraBienNhan;
import vn.clinicmanagement.application.billing.refund.RecordHoanTraCommand;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.desktop.modules.billing.mapper.AnhXaThongTinVienPhi;
import vn.clinicmanagement.desktop.modules.billing.dialogs.VienPhiMenuDialog;
import vn.clinicmanagement.desktop.modules.billing.print.InPhieuVienPhi;
import static vn.clinicmanagement.desktop.modules.billing.components.VienPhiHoaDonUi.*;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.components.CoKieuBang;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.config.GiaoDienHangSo;
import vn.clinicmanagement.desktop.core.diagnostics.MayTinhTacVuNenChanDoanLoi;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonHangDoiRepository;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.DateTimeException;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Phân hệ Quản Lý Viện Phí & Hóa Đơn (Billing & Invoicing)
 * Thiết kế chuẩn EHC HIS, tối ưu cho màn hình 13-inch và đồng bộ phong cách hệ thống.
 * Đấu nối xử lý bất đồng bộ qua SwingWorker tới các use case nghiệp vụ Billing.
 */
public class DanhSachVienPhiManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Danh Sách Viện Phí";

    private final DecimalFormat dinhDangTienTe = new DecimalFormat("#,##0 'VNĐ'");
    private final DateTimeFormatter ngayBoDinhDang = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final VienPhiCompositionRoot.Services cacDichVuThanhVien;
    private final PhienVongDoiDichVu phienVongDoiDichVu;
    private final ITiepDonHangDoiRepository vienPhiHangDoiKhoLuuTru;
    private final List<SwingWorker<?, ?>> tacVuDangChay = new CopyOnWriteArrayList<>();
    private final AtomicLong lamMoiTrinhTu = new AtomicLong();
    private final AtomicLong khungHienThiPhienMocThoiGian = new AtomicLong();

    private final List<Integer> hoatDongLuotKhamCacMa = new ArrayList<>();
    private final List<HoaDonDTO> hienTaiCacHoaDon = new ArrayList<>();
    private List<BenhNhanCongNoDTO> moiNhatBenhNhanCacKhoanNo = new ArrayList<>();

    private DefaultTableModel hoaDonMoHinhBang;
    private DefaultTableModel chiTietMoHinhBang;
    private CoKieuBang cmpThuNganDanhSachVienPhiHoaDon;
    private CoKieuBang cmpThuNganDanhSachVienPhiChiTiet;
    private JTextField txtThuNganDanhSachVienPhiTimKiem;
    private JComboBox<String> cmpThuNganDanhSachVienPhiBoLocTrangThai;
    private JButton btnThuNganDanhSachVienPhiBoLocTuyChon;
    private JLabel lblThuNganDanhSachVienPhiHangDoiBoLocTieuDe;
    private JLabel lblThuNganDanhSachVienPhiTongTien;
    private JLabel lblThuNganDanhSachVienPhiDaThuTien;
    private JLabel lblThuNganDanhSachVienPhiChuaThuTien;
    private JSplitPane splThuNganDanhSachVienPhiGiuaKhungChia;
    private JButton btnThuNganDanhSachVienPhiThu;
    private boolean thanhToanDangCho;
    private RecordThanhToanCommand chuaChacChanThanhToan;
    private JButton btnThuNganDanhSachVienPhiInPhieu;
    private JButton btnThuNganDanhSachVienPhiLamMoi;

    public DanhSachVienPhiManHinh() {
        this(resolveDefaultServices(), null);
    }

    public DanhSachVienPhiManHinh(VienPhiCompositionRoot.Services services) {
        this(services, null);
    }

    public DanhSachVienPhiManHinh(VienPhiCompositionRoot.Services services, PhienVongDoiDichVu sessionLifecycleService) {
        this(services, sessionLifecycleService, null);
    }

    public DanhSachVienPhiManHinh(VienPhiCompositionRoot.Services services,
                                PhienVongDoiDichVu sessionLifecycleService,
                                ITiepDonHangDoiRepository billingQueueRepository) {
        super("billing", TIEU_DE, "💳");
        this.cacDichVuThanhVien = services;
        this.phienVongDoiDichVu = sessionLifecycleService;
        this.vienPhiHangDoiKhoLuuTru = billingQueueRepository != null ? billingQueueRepository
                : services != null && services.screenRead() != null
                ? new vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi.TiepDonHangDoiRepository(
                    new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider(
                        new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy())) : null;
        buildUI();
    }

    // Xác định mặc định các dịch vụ
    private static VienPhiCompositionRoot.Services resolveDefaultServices() {
        try {
            if (GraphicsEnvironment.isHeadless() || System.getProperty("surefire.test.class.path") != null)
                return VienPhiCompositionRoot.createDefault();
            var giaoDich = new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy();
            var nhaCungCap = new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider(giaoDich);
            var kiemToan = new vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository(nhaCungCap,
                    vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection::getConnection);
            return VienPhiCompositionRoot.create(new vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.HoaDonRepository(nhaCungCap),
                    new vn.clinicmanagement.infrastructure.persistence.khambenh.LuotKhamRepository(nhaCungCap),kiemToan,giaoDich)
                    .withScreenRead(new vn.clinicmanagement.infrastructure.persistence.vienphi.thanhtoan.ThongTinVienPhiTheoLuotKhamRepository(nhaCungCap));
        } catch (Exception ex) {
            return null;
        }
    }

    // Kích thước tham chiếu: phần nội dung ảnh thiết kế rộng 1672, cao 778 điểm.
    private static final Color MAU_NEN = new Color(249, 249, 249);
    private static final Color MAU_LUOI = new Color(226, 226, 226);
    private static final Font CHU_MAU = UngDungPhongChu.THAN;
    private static final ZoneId NGHIEP_VU_MUI_GIO = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter NGAN_NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/yy");
    private static final DateTimeFormatter DAU_VAO_NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private LocalDate boLocTuNgay = LocalDate.now(NGHIEP_VU_MUI_GIO);
    private LocalDate boLocDenNgay = LocalDate.now(NGHIEP_VU_MUI_GIO);
    private final List<HoaDonDTO> daHienThiTatCaHoaDon = new ArrayList<>();
    private final List<HoaDonDTO> daHienThiCacHoaDon = new ArrayList<>();
    private final vn.clinicmanagement.desktop.core.components.ThanhPhanTrang thanhPhanTrangHoaDon =
            new vn.clinicmanagement.desktop.core.components.ThanhPhanTrang(50, true);
    private final Map<Integer, String> benhNhanCacTenTheoMaLuotKham = new ConcurrentHashMap<>();
    private JLabel lblThuNganDanhSachVienPhiBaoHiemTien, lblThuNganDanhSachVienPhiTamUngTien, lblThuNganDanhSachVienPhiGiamGiaTien, lblThuNganDanhSachVienPhiBenhNhanTien;
    private JLabel lblThuNganDanhSachVienPhiKhoang;
    private JTextField txtThuNganDanhSachVienPhiDichVuTimKiem;
    private final Map<Integer,IThongTinVienPhiTheoLuotKhamRepository.ThongTin> cacChiTietLuotKham = new ConcurrentHashMap<>();
    private final Map<String,JLabel> thongTinCacGiaTri = new java.util.LinkedHashMap<>();
    private final DefaultListModel<String> phieuThuMoHinhDanhSach = new DefaultListModel<>();
    private JList<String> cmpThuNganDanhSachVienPhiPhieuThu;
    private List<BienNhanDTO> daChonCacPhieuThu = List.of();
    private List<BienNhanHoanTraDTO> daChonCacPhieuHoanTra = List.of();
    private JTextField txtThuNganDanhSachVienPhiSoTienToan, txtThuNganDanhSachVienPhiToanGhiChu;
    private JComboBox<PhuongThucThanhToan> cmpThuNganDanhSachVienPhiToanPhuongThuc;
    private JLabel lblThuNganDanhSachVienPhiBenhNhanTieuDe, lblThuNganDanhSachVienPhiSoTienThucTe, lblThuNganDanhSachVienPhiPhieuGiamGiaLoai, lblThuNganDanhSachVienPhiHoanTienTongHop;
    private JButton btnThuNganDanhSachVienPhiHoanTien;
    private boolean dangDienPhieuThu;
    private JPanel pnlThuNganDanhSachVienPhiChanTrang;
    private JCheckBox chkThuNganDanhSachVienPhiCoBaoHiemBoLoc, chkThuNganDanhSachVienPhiPhiBoLoc, chkThuNganDanhSachVienPhiNgoaiTruBoLoc, chkThuNganDanhSachVienPhiNoiTruBoLoc;
    private JComboBox<String> cmpThuNganDanhSachVienPhiBanGhiBoLoc, cmpThuNganDanhSachVienPhiNgayBoLoc;
    private boolean dangDienCacBoLoc;


    /** Dựng bàn thu ngân theo bố cục ảnh: bệnh nhân trái, dịch vụ và thông tin phải. */
    private void buildUI() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        JPanel pnlThuNganDanhSachVienPhiTieuDe = new JPanel(new BorderLayout());
        pnlThuNganDanhSachVienPhiTieuDe.add(buildToolbar(), BorderLayout.NORTH);
        pnlThuNganDanhSachVienPhiTieuDe.add(buildSearchStrip(), BorderLayout.SOUTH);
        add(pnlThuNganDanhSachVienPhiTieuDe, BorderLayout.NORTH);

        JPanel pnlThuNganDanhSachVienPhiChinh = new JPanel(new BorderLayout()) {
            @Override public void doLayout() {
                if (pnlThuNganDanhSachVienPhiChanTrang != null) pnlThuNganDanhSachVienPhiChanTrang.setPreferredSize(new Dimension(500,(int)Math.round(getHeight()*.397)));
                super.doLayout();
            }
        };
        pnlThuNganDanhSachVienPhiChinh.add(buildInvoiceDetailSection(), BorderLayout.CENTER);
        pnlThuNganDanhSachVienPhiChanTrang = buildSummaryFooter();
        pnlThuNganDanhSachVienPhiChinh.add(pnlThuNganDanhSachVienPhiChanTrang, BorderLayout.SOUTH);
        JPanel pnlThuNganDanhSachVienPhiPhai = new JPanel(new BorderLayout()) {
            @Override public void doLayout() {
                cmpThuNganDanhSachVienPhiPhieuThu.getParent().getParent().setPreferredSize(new Dimension((int)Math.round(getWidth()*.127),100));
                super.doLayout();
            }
        };
        cmpThuNganDanhSachVienPhiPhieuThu = new JList<>(phieuThuMoHinhDanhSach);
        cmpThuNganDanhSachVienPhiPhieuThu.setFont(CHU_MAU.deriveFont(Font.BOLD));
        cmpThuNganDanhSachVienPhiPhieuThu.setSelectionBackground(new Color(0,145,255)); cmpThuNganDanhSachVienPhiPhieuThu.setSelectionForeground(Color.WHITE);
        cmpThuNganDanhSachVienPhiPhieuThu.addListSelectionListener(e -> { if (!e.getValueIsAdjusting() && !dangDienPhieuThu) hienThiThuNganDanhSachVienPhiPhieuThuDaChon(); });
        JScrollPane scrThuNganDanhSachVienPhiPhieuThu = new JScrollPane(cmpThuNganDanhSachVienPhiPhieuThu);
        scrThuNganDanhSachVienPhiPhieuThu.setBorder(new LineBorder(Color.LIGHT_GRAY)); scrThuNganDanhSachVienPhiPhieuThu.setPreferredSize(new Dimension(158,100));
        pnlThuNganDanhSachVienPhiPhai.add(pnlThuNganDanhSachVienPhiChinh,BorderLayout.CENTER); pnlThuNganDanhSachVienPhiPhai.add(scrThuNganDanhSachVienPhiPhieuThu,BorderLayout.EAST);
        splThuNganDanhSachVienPhiGiuaKhungChia = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,buildInvoiceListSection(),pnlThuNganDanhSachVienPhiPhai);
        splThuNganDanhSachVienPhiGiuaKhungChia.setBorder(BorderFactory.createEmptyBorder());splThuNganDanhSachVienPhiGiuaKhungChia.setDividerSize(2);
        splThuNganDanhSachVienPhiGiuaKhungChia.setContinuousLayout(true);splThuNganDanhSachVienPhiGiuaKhungChia.setResizeWeight(.22);
        add(splThuNganDanhSachVienPhiGiuaKhungChia,BorderLayout.CENTER);
        addComponentListener(new java.awt.event.ComponentAdapter(){
            @Override public void componentResized(java.awt.event.ComponentEvent e){splThuNganDanhSachVienPhiGiuaKhungChia.setDividerLocation((int)Math.round(getWidth()*.22));}
        });
        setupKeyboardShortcuts();
        refreshData();
    }

    @Override public void doLayout(){
        super.doLayout();
        if(splThuNganDanhSachVienPhiGiuaKhungChia!=null)splThuNganDanhSachVienPhiGiuaKhungChia.setDividerLocation((int)Math.round(getWidth()*.22));
    }

    // Thiết lập keyboard các phím tắt
    private void setupKeyboardShortcuts() {
        InputMap anhXaDauVao = getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        ActionMap bangHanhDong = getActionMap();

        anhXaDauVao.put(KeyStroke.getKeyStroke("F2"), "actionCollectPayment");
        bangHanhDong.put("actionCollectPayment", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            @Override
            public void actionPerformed(ActionEvent e) {
                xuLyThuNganDanhSachVienPhiThanhToanTheoHinhThuc();
            }
        });

        anhXaDauVao.put(KeyStroke.getKeyStroke("F7"), "actionOpenBillingSlip");
        bangHanhDong.put("actionOpenBillingSlip", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            @Override
            public void actionPerformed(ActionEvent e) {
                openThuNganDanhSachVienPhiPhieuThanhToan();
            }
        });
    }

    private VienPhiMenu cmpThuNganDanhSachVienPhiCuaSoBatLen;
    private String daChonKhoaBoLoc = "";
    private IBaoCaoDoanhThuVienPhiRepository phieuThuCongDoc;

    // Lấy menu bật lên
    public VienPhiMenu getMenuPopup() {
        return cmpThuNganDanhSachVienPhiCuaSoBatLen;
    }

    // Gán phiếu thu read cổng kết nối
    public void setReceiptReadPort(IBaoCaoDoanhThuVienPhiRepository receiptReadPort) {
        this.phieuThuCongDoc = receiptReadPort;
    }

    // Tạo phiếu thu danh sách khung
    public DanhSachPhieuThuKhung createReceiptListPanel() {
        var cong = phieuThuCongDoc != null ? phieuThuCongDoc
                : (GraphicsEnvironment.isHeadless() || System.getProperty("surefire.test.class.path") != null
                ? null
                : new vn.clinicmanagement.infrastructure.persistence.vienphi.doanhthu.BaoCaoDoanhThuVienPhiRepository(
                        new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider(
                                new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy())));
        java.time.LocalDateTime tu = boLocTuNgay != null ? boLocTuNgay.atStartOfDay() : LocalDate.now(NGHIEP_VU_MUI_GIO).atStartOfDay();
        java.time.LocalDateTime to = boLocDenNgay != null ? boLocDenNgay.atTime(23, 59) : LocalDate.now(NGHIEP_VU_MUI_GIO).atTime(23, 59);
        return new DanhSachPhieuThuKhung(cong, tu, to);
    }

    /** Thanh công cụ hai hàng theo thiết kế gốc. */
    private JPanel buildToolbar() {
        JPanel pnlThuNganDanhSachVienPhiCongCu = new JPanel(null){
            @Override public void doLayout(){super.doLayout();if(lblThuNganDanhSachVienPhiBenhNhanTieuDe!=null)lblThuNganDanhSachVienPhiBenhNhanTieuDe.setBounds(820,5,Math.max(0,getWidth()-830),62);}
        };
        pnlThuNganDanhSachVienPhiCongCu.setBackground(MAU_NEN);
        // Keep room for the third filter row; y=48 plus the 25px checkbox height.
        pnlThuNganDanhSachVienPhiCongCu.setPreferredSize(new Dimension(900, 76));
        pnlThuNganDanhSachVienPhiCongCu.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(186, 186, 186)));
        JButton btnThuNganDanhSachVienPhiTrinhDon = toolbarButton("Menu", "menu");
        btnThuNganDanhSachVienPhiTrinhDon.setBounds(4, 8, 60, 57);
        btnThuNganDanhSachVienPhiThu = new JButton("Thu tiền (F2)");
        btnThuNganDanhSachVienPhiThu.addActionListener(e -> xuLyThuNganDanhSachVienPhiThanhToanTheoHinhThuc());
        cmpThuNganDanhSachVienPhiBoLocTrangThai = new JComboBox<>(new String[]{
                "Tất cả hóa đơn", "Chưa thanh toán", "Thanh toán một phần",
                "Đã thanh toán", "Có hoàn trả", "Đã hủy", "Miễn giảm / BHYT"
        });
        cmpThuNganDanhSachVienPhiBoLocTrangThai.addActionListener(e -> locThuNganDanhSachVienPhiTheoBoLoc());
        cmpThuNganDanhSachVienPhiCuaSoBatLen = new VienPhiMenu(this::xuLyThuNganDanhSachVienPhiMucTrinhDon);
        btnThuNganDanhSachVienPhiTrinhDon.addActionListener(e -> {
            if (cmpThuNganDanhSachVienPhiCuaSoBatLen.isVisible()) cmpThuNganDanhSachVienPhiCuaSoBatLen.setVisible(false);
            else if (btnThuNganDanhSachVienPhiTrinhDon.isShowing()) cmpThuNganDanhSachVienPhiCuaSoBatLen.show(btnThuNganDanhSachVienPhiTrinhDon, 0, btnThuNganDanhSachVienPhiTrinhDon.getHeight());
        });
        pnlThuNganDanhSachVienPhiCongCu.add(btnThuNganDanhSachVienPhiTrinhDon);
        btnThuNganDanhSachVienPhiInPhieu = toolbarButton("In", "print");
        btnThuNganDanhSachVienPhiInPhieu.setBounds(60, 4, 55, 65);
        btnThuNganDanhSachVienPhiInPhieu.addActionListener(e -> openThuNganDanhSachVienPhiPhieuThanhToan());
        pnlThuNganDanhSachVienPhiCongCu.add(btnThuNganDanhSachVienPhiInPhieu);

        JLabel lblThuNganDanhSachVienPhiTimTheo = label("Tìm theo"); lblThuNganDanhSachVienPhiTimTheo.setVisible(false); lblThuNganDanhSachVienPhiTimTheo.setBounds(0,0,0,0); pnlThuNganDanhSachVienPhiCongCu.add(lblThuNganDanhSachVienPhiTimTheo);
        JComboBox<String> cmpThuNganDanhSachVienPhiLoaiNgay = combo("Ngày vào viện", "Ngày ra viện", "Ngày lập hóa đơn");cmpThuNganDanhSachVienPhiNgayBoLoc=cmpThuNganDanhSachVienPhiLoaiNgay;
        cmpThuNganDanhSachVienPhiNgayBoLoc.addActionListener(e->locThuNganDanhSachVienPhiTheoBoLoc());
        cmpThuNganDanhSachVienPhiLoaiNgay.setBounds(122, 4, 212, 29); pnlThuNganDanhSachVienPhiCongCu.add(cmpThuNganDanhSachVienPhiLoaiNgay);
        JLabel lblThuNganDanhSachVienPhiBenhAn = label("Bệnh án"); lblThuNganDanhSachVienPhiBenhAn.setVisible(false); lblThuNganDanhSachVienPhiBenhAn.setBounds(0,0,0,0); pnlThuNganDanhSachVienPhiCongCu.add(lblThuNganDanhSachVienPhiBenhAn);
        JComboBox<String> cmpThuNganDanhSachVienPhiBanGhi = combo("(Tất cả bệnh án)");cmpThuNganDanhSachVienPhiBanGhiBoLoc=cmpThuNganDanhSachVienPhiBanGhi;
        cmpThuNganDanhSachVienPhiBanGhiBoLoc.addActionListener(e->{if(!dangDienCacBoLoc)locThuNganDanhSachVienPhiTheoBoLoc();});
        cmpThuNganDanhSachVienPhiBanGhi.setBounds(122, 37, 212, 30); pnlThuNganDanhSachVienPhiCongCu.add(cmpThuNganDanhSachVienPhiBanGhi);
        chkThuNganDanhSachVienPhiCoBaoHiemBoLoc=check("BHYT");chkThuNganDanhSachVienPhiCoBaoHiemBoLoc.setBounds(340,3,88,25);pnlThuNganDanhSachVienPhiCongCu.add(chkThuNganDanhSachVienPhiCoBaoHiemBoLoc);
        chkThuNganDanhSachVienPhiPhiBoLoc=check("Viện phí");chkThuNganDanhSachVienPhiPhiBoLoc.setBounds(340,29,95,25);pnlThuNganDanhSachVienPhiCongCu.add(chkThuNganDanhSachVienPhiPhiBoLoc);
        JCheckBox chkThuNganDanhSachVienPhiKhamBenh=check("Khám bệnh");chkThuNganDanhSachVienPhiKhamBenh.setBounds(435,1,112,25);chkThuNganDanhSachVienPhiKhamBenh.addActionListener(e->chkThuNganDanhSachVienPhiKhamBenh.setSelected(true));pnlThuNganDanhSachVienPhiCongCu.add(chkThuNganDanhSachVienPhiKhamBenh);
        JCheckBox chkThuNganDanhSachVienPhiNgoaiTru = check("Ngoại trú");chkThuNganDanhSachVienPhiNgoaiTruBoLoc=chkThuNganDanhSachVienPhiNgoaiTru; chkThuNganDanhSachVienPhiNgoaiTru.setBounds(435, 25, 102, 25); pnlThuNganDanhSachVienPhiCongCu.add(chkThuNganDanhSachVienPhiNgoaiTru);
        JCheckBox chkThuNganDanhSachVienPhiNoiTru = check("Nội trú");chkThuNganDanhSachVienPhiNoiTruBoLoc=chkThuNganDanhSachVienPhiNoiTru;
        for(var chkThuNganDanhSachVienPhiBoLoc:java.util.List.of(chkThuNganDanhSachVienPhiCoBaoHiemBoLoc,chkThuNganDanhSachVienPhiPhiBoLoc,chkThuNganDanhSachVienPhiNgoaiTruBoLoc,chkThuNganDanhSachVienPhiNoiTruBoLoc))chkThuNganDanhSachVienPhiBoLoc.addActionListener(e->locThuNganDanhSachVienPhiTheoBoLoc()); chkThuNganDanhSachVienPhiNoiTru.setBounds(435, 48, 102, 25); pnlThuNganDanhSachVienPhiCongCu.add(chkThuNganDanhSachVienPhiNoiTru);
        btnThuNganDanhSachVienPhiLamMoi = toolbarButton("Làm Mới", "refresh");
        btnThuNganDanhSachVienPhiLamMoi.setBounds(540, 4, 78, 65); btnThuNganDanhSachVienPhiLamMoi.addActionListener(e -> onShow()); pnlThuNganDanhSachVienPhiCongCu.add(btnThuNganDanhSachVienPhiLamMoi);
        JButton btnThuNganDanhSachVienPhiTimKiem = toolbarButton("Tìm Kiếm", "search");
        btnThuNganDanhSachVienPhiTimKiem.setBounds(625, 4, 85, 65);
        btnThuNganDanhSachVienPhiTimKiem.addActionListener(e -> {
            if (GraphicsEnvironment.isHeadless()) return;
            String giaTri = JOptionPane.showInputDialog(this, "Mã lượt khám / bệnh nhân:", txtThuNganDanhSachVienPhiTimKiem.getText());
            if (giaTri != null) { txtThuNganDanhSachVienPhiTimKiem.setText(giaTri); findThuNganDanhSachVienPhiTheoTuKhoa(); }
        });
        pnlThuNganDanhSachVienPhiCongCu.add(btnThuNganDanhSachVienPhiTimKiem);
        JButton btnThuNganDanhSachVienPhiThanhToan = toolbarButton("Thanh Toán", "checked");
        btnThuNganDanhSachVienPhiThanhToan.setBounds(720,4,95,65); btnThuNganDanhSachVienPhiThanhToan.addActionListener(e -> xuLyThuNganDanhSachVienPhiThanhToanTuThanhCongCu());pnlThuNganDanhSachVienPhiCongCu.add(btnThuNganDanhSachVienPhiThanhToan);
        lblThuNganDanhSachVienPhiBenhNhanTieuDe = label("");lblThuNganDanhSachVienPhiBenhNhanTieuDe.setForeground(new Color(140,0,0));
        lblThuNganDanhSachVienPhiBenhNhanTieuDe.setHorizontalAlignment(SwingConstants.RIGHT);
        pnlThuNganDanhSachVienPhiCongCu.add(lblThuNganDanhSachVienPhiBenhNhanTieuDe);
        pnlThuNganDanhSachVienPhiCongCu.addComponentListener(new java.awt.event.ComponentAdapter(){
            @Override public void componentResized(java.awt.event.ComponentEvent e){lblThuNganDanhSachVienPhiBenhNhanTieuDe.setBounds(820,5,Math.max(0,pnlThuNganDanhSachVienPhiCongCu.getWidth()-830),62);}
        });
        txtThuNganDanhSachVienPhiTimKiem = new JTextField();
        return pnlThuNganDanhSachVienPhiCongCu;
    }

    /** Dải tìm kiếm vàng nhạt chạy ngang cả hai bảng. */
    private JPanel buildSearchStrip() {
        JPanel pnlThuNganDanhSachVienPhiCatBo = new JPanel(new BorderLayout(0, 0)) {
            @Override public void doLayout() {
                if (getComponentCount() > 0) getComponent(0).setPreferredSize(
                        new Dimension((int) Math.round(getWidth() * .22), 32));
                super.doLayout();
            }
        };
        pnlThuNganDanhSachVienPhiCatBo.setPreferredSize(new Dimension(100, 28));
        pnlThuNganDanhSachVienPhiCatBo.setBackground(new Color(255, 255, 207));
        pnlThuNganDanhSachVienPhiCatBo.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(186, 186, 186)));
        JPanel pnlThuNganDanhSachVienPhiKhoang = new JPanel(new BorderLayout()); pnlThuNganDanhSachVienPhiKhoang.setOpaque(false);
        JButton btnThuNganDanhSachVienPhiTimBenhNhan = smallSearchButton(); btnThuNganDanhSachVienPhiTimBenhNhan.addActionListener(e -> findThuNganDanhSachVienPhiTheoTuKhoa());
        pnlThuNganDanhSachVienPhiKhoang.add(txtThuNganDanhSachVienPhiTimKiem,BorderLayout.CENTER);
        txtThuNganDanhSachVienPhiTimKiem.setBorder(new EmptyBorder(0,4,0,0));txtThuNganDanhSachVienPhiTimKiem.setFont(CHU_MAU);txtThuNganDanhSachVienPhiTimKiem.setOpaque(false);
        txtThuNganDanhSachVienPhiTimKiem.putClientProperty("JTextField.placeholderText", "Tìm tên, mã BN, mã lượt...");
        txtThuNganDanhSachVienPhiTimKiem.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){
            // Cập nhật giao diện khi thêm chữ vào ô nhập
            public void insertUpdate(javax.swing.event.DocumentEvent e){locThuNganDanhSachVienPhiTheoBoLoc();}
            // Cập nhật giao diện khi xóa chữ trong ô nhập
            public void removeUpdate(javax.swing.event.DocumentEvent e){locThuNganDanhSachVienPhiTheoBoLoc();}
            // Cập nhật giao diện khi nội dung ô nhập thay đổi
            public void changedUpdate(javax.swing.event.DocumentEvent e){locThuNganDanhSachVienPhiTheoBoLoc();}
        });
        pnlThuNganDanhSachVienPhiKhoang.add(btnThuNganDanhSachVienPhiTimBenhNhan, BorderLayout.EAST);
        pnlThuNganDanhSachVienPhiCatBo.add(pnlThuNganDanhSachVienPhiKhoang, BorderLayout.WEST);
        txtThuNganDanhSachVienPhiDichVuTimKiem = new JTextField(); txtThuNganDanhSachVienPhiDichVuTimKiem.setFont(CHU_MAU);
        txtThuNganDanhSachVienPhiDichVuTimKiem.setBorder(new EmptyBorder(0, 8, 0, 0));
        txtThuNganDanhSachVienPhiDichVuTimKiem.setOpaque(false); txtThuNganDanhSachVienPhiDichVuTimKiem.putClientProperty("JTextField.placeholderText", "Tìm kiếm dịch vụ");
        txtThuNganDanhSachVienPhiDichVuTimKiem.setUI(new javax.swing.plaf.basic.BasicTextFieldUI() {
            @Override protected void paintSafely(Graphics g) {
                super.paintSafely(g);
                if (txtThuNganDanhSachVienPhiDichVuTimKiem.getText().isEmpty() && !txtThuNganDanhSachVienPhiDichVuTimKiem.isFocusOwner()) {
                    g.setColor(Color.BLACK); g.setFont(CHU_MAU);
                    g.drawString("Tìm kiếm dịch vụ", 8, (txtThuNganDanhSachVienPhiDichVuTimKiem.getHeight() + g.getFontMetrics().getAscent()) / 2 - 2);
                }
            }
        });
        txtThuNganDanhSachVienPhiDichVuTimKiem.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            // Cập nhật giao diện khi thêm chữ vào ô nhập
            public void insertUpdate(javax.swing.event.DocumentEvent e) { locThuNganDanhSachVienPhiDichVuTheoHoaDon(); }
            // Cập nhật giao diện khi xóa chữ trong ô nhập
            public void removeUpdate(javax.swing.event.DocumentEvent e) { locThuNganDanhSachVienPhiDichVuTheoHoaDon(); }
            // Cập nhật giao diện khi nội dung ô nhập thay đổi
            public void changedUpdate(javax.swing.event.DocumentEvent e) { locThuNganDanhSachVienPhiDichVuTheoHoaDon(); }
        });
        pnlThuNganDanhSachVienPhiCatBo.add(txtThuNganDanhSachVienPhiDichVuTimKiem, BorderLayout.CENTER);
        JButton btnThuNganDanhSachVienPhiTimDichVu = smallSearchButton(); btnThuNganDanhSachVienPhiTimDichVu.addActionListener(e -> locThuNganDanhSachVienPhiDichVuTheoHoaDon());
        pnlThuNganDanhSachVienPhiCatBo.add(btnThuNganDanhSachVienPhiTimDichVu, BorderLayout.EAST);
        pnlThuNganDanhSachVienPhiCatBo.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                pnlThuNganDanhSachVienPhiKhoang.setPreferredSize(new Dimension((int) (pnlThuNganDanhSachVienPhiCatBo.getWidth() * .22) + 8, 24)); pnlThuNganDanhSachVienPhiCatBo.revalidate();
            }
        });
        return pnlThuNganDanhSachVienPhiCatBo;
    }

    /** Giữ mô hình hóa đơn hiện có; hai cột nhìn thấy là tên người bệnh và tuổi. */
    private JPanel buildInvoiceListSection() {
        String[] cacCot = {"STT", "Số Phiếu Thu", "Mã BN", "Tên Bệnh Nhân", "Ngày Lập", "Đối Tượng",
                "Tổng Tiền", "BHYT Chi Trả", "BN Cần Trả", "Đã Thu", "Còn Nợ", "Trạng Thái", "Tuổi"};
        hoaDonMoHinhBang = readOnlyModel(cacCot);
        cmpThuNganDanhSachVienPhiHoaDon = designTable(hoaDonMoHinhBang);
        for (int i = cmpThuNganDanhSachVienPhiHoaDon.getColumnCount() - 1; i >= 0; i--) {
            int moHinh = cmpThuNganDanhSachVienPhiHoaDon.getColumnModel().getColumn(i).getModelIndex();
            if (moHinh != 3 && moHinh != 12) cmpThuNganDanhSachVienPhiHoaDon.removeColumn(cmpThuNganDanhSachVienPhiHoaDon.getColumnModel().getColumn(i));
        }
        cmpThuNganDanhSachVienPhiHoaDon.getColumnModel().getColumn(0).setPreferredWidth(268);
        cmpThuNganDanhSachVienPhiHoaDon.getColumnModel().getColumn(1).setPreferredWidth(66);
        cmpThuNganDanhSachVienPhiHoaDon.getColumnModel().getColumn(1).setMaxWidth(66);
        cmpThuNganDanhSachVienPhiHoaDon.setRowHeight(38);
        cmpThuNganDanhSachVienPhiHoaDon.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable tblThuNganDanhSachVienPhiDanhSach2,Object v,boolean selected,boolean focus,int row,int col){
                super.getTableCellRendererComponent(tblThuNganDanhSachVienPhiDanhSach2,v,selected,focus,row,col);
                if(row<daHienThiCacHoaDon.size()){
                    var inv=daHienThiCacHoaDon.get(row);var info=cacChiTietLuotKham.get(inv.idLuotKham());
                    String ten=String.valueOf(v).replace("&","&amp;").replace("<","&lt;");
                    String huyHieu = buildInvoiceStatusBadgeHtml(inv, selected);
                    setText("<html><b>"+ten+"</b><br>"+(info==null?inv.idBenhNhan():info.maBenhNhan())+" - "+hoaDonMoHinhBang.getValueAt(row,5)+huyHieu+"</html>");
                }return this;
            }
        });
        cmpThuNganDanhSachVienPhiHoaDon.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        cmpThuNganDanhSachVienPhiHoaDon.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadThuNganDanhSachVienPhiChiTietHoaDonDaChon();
        });
        JPanel pnlThuNganDanhSachVienPhiChua = new JPanel(new BorderLayout());
        pnlThuNganDanhSachVienPhiChua.setMinimumSize(new Dimension(150, 100));

        JPanel pnlThuNganDanhSachVienPhiNTieuDeNganXep = new JPanel();
        pnlThuNganDanhSachVienPhiNTieuDeNganXep.setLayout(new BoxLayout(pnlThuNganDanhSachVienPhiNTieuDeNganXep, BoxLayout.Y_AXIS));

        JPanel pnlThuNganDanhSachVienPhiTuyChonTieuDe = new JPanel(new BorderLayout(0, 0));
        pnlThuNganDanhSachVienPhiTuyChonTieuDe.setBackground(new Color(235, 241, 248));
        pnlThuNganDanhSachVienPhiTuyChonTieuDe.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(195, 206, 220)));
        pnlThuNganDanhSachVienPhiTuyChonTieuDe.setPreferredSize(new Dimension(150, 28));
        pnlThuNganDanhSachVienPhiTuyChonTieuDe.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

        btnThuNganDanhSachVienPhiBoLocTuyChon = new JButton("◀ Tùy Chọn ▾");
        btnThuNganDanhSachVienPhiBoLocTuyChon.setName("billing.filterOptions");
        btnThuNganDanhSachVienPhiBoLocTuyChon.setFont(UngDungPhongChu.NHO_DAM);
        btnThuNganDanhSachVienPhiBoLocTuyChon.setForeground(new Color(28, 78, 138));
        btnThuNganDanhSachVienPhiBoLocTuyChon.setBackground(new Color(235, 241, 248));
        btnThuNganDanhSachVienPhiBoLocTuyChon.setFocusPainted(false);
        btnThuNganDanhSachVienPhiBoLocTuyChon.setBorderPainted(false);
        btnThuNganDanhSachVienPhiBoLocTuyChon.setContentAreaFilled(true);
        btnThuNganDanhSachVienPhiBoLocTuyChon.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(195, 206, 220)),
                new EmptyBorder(2, 8, 2, 8)));
        btnThuNganDanhSachVienPhiBoLocTuyChon.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnThuNganDanhSachVienPhiBoLocTuyChon.setToolTipText("Lọc danh sách hóa đơn theo trạng thái thu và đối tượng");
        btnThuNganDanhSachVienPhiBoLocTuyChon.addActionListener(e -> openBoLocThuNganDanhSachVienPhi(btnThuNganDanhSachVienPhiBoLocTuyChon));

        lblThuNganDanhSachVienPhiHangDoiBoLocTieuDe = new JLabel("Tất cả hóa đơn (0)", SwingConstants.CENTER);
        lblThuNganDanhSachVienPhiHangDoiBoLocTieuDe.setFont(UngDungPhongChu.NHO_DAM);
        lblThuNganDanhSachVienPhiHangDoiBoLocTieuDe.setForeground(new Color(30, 41, 59));
        lblThuNganDanhSachVienPhiHangDoiBoLocTieuDe.setOpaque(true);
        lblThuNganDanhSachVienPhiHangDoiBoLocTieuDe.setBackground(new Color(252, 244, 214));
        lblThuNganDanhSachVienPhiHangDoiBoLocTieuDe.setBorder(new EmptyBorder(2, 6, 2, 6));

        pnlThuNganDanhSachVienPhiTuyChonTieuDe.add(btnThuNganDanhSachVienPhiBoLocTuyChon, BorderLayout.WEST);
        pnlThuNganDanhSachVienPhiTuyChonTieuDe.add(lblThuNganDanhSachVienPhiHangDoiBoLocTieuDe, BorderLayout.CENTER);

        JPanel pnlThuNganDanhSachVienPhiNgayKhoang = new JPanel(new BorderLayout(4, 0));
        pnlThuNganDanhSachVienPhiNgayKhoang.setBackground(new Color(255, 255, 208));
        pnlThuNganDanhSachVienPhiNgayKhoang.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(195, 205, 185)),
                new EmptyBorder(2, 6, 2, 6)));
        pnlThuNganDanhSachVienPhiNgayKhoang.setPreferredSize(new Dimension(150, 24));
        pnlThuNganDanhSachVienPhiNgayKhoang.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        lblThuNganDanhSachVienPhiKhoang = label(boLocTuNgay.format(NGAN_NGAY_DINH_DANG) + " >> " + boLocDenNgay.format(NGAN_NGAY_DINH_DANG) + " - BH(0) VP(0)");
        lblThuNganDanhSachVienPhiKhoang.setFont(UngDungPhongChu.NHO);
        lblThuNganDanhSachVienPhiKhoang.setForeground(new Color(20, 20, 20));
        lblThuNganDanhSachVienPhiKhoang.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblThuNganDanhSachVienPhiKhoang.setToolTipText("Bấm để chọn khoảng ngày khám (Hôm nay, Hôm qua, 7 ngày, 30 ngày, Tùy chọn...)");
        JLabel lblThuNganDanhSachVienPhiThaGoiY = label("▾");
        lblThuNganDanhSachVienPhiThaGoiY.setFont(UngDungPhongChu.NHO);
        lblThuNganDanhSachVienPhiThaGoiY.setForeground(new Color(80, 80, 80));
        lblThuNganDanhSachVienPhiThaGoiY.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        var trinhDonMoKhoang = new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                openChonKhoangNgayThuNganDanhSachVienPhi(pnlThuNganDanhSachVienPhiNgayKhoang);
            }
        };
        lblThuNganDanhSachVienPhiKhoang.addMouseListener(trinhDonMoKhoang);
        lblThuNganDanhSachVienPhiThaGoiY.addMouseListener(trinhDonMoKhoang);
        pnlThuNganDanhSachVienPhiNgayKhoang.add(lblThuNganDanhSachVienPhiKhoang, BorderLayout.CENTER);
        pnlThuNganDanhSachVienPhiNgayKhoang.add(lblThuNganDanhSachVienPhiThaGoiY, BorderLayout.EAST);

        pnlThuNganDanhSachVienPhiNTieuDeNganXep.add(pnlThuNganDanhSachVienPhiTuyChonTieuDe);
        pnlThuNganDanhSachVienPhiNTieuDeNganXep.add(pnlThuNganDanhSachVienPhiNgayKhoang);
        pnlThuNganDanhSachVienPhiChua.add(pnlThuNganDanhSachVienPhiNTieuDeNganXep, BorderLayout.NORTH);
        pnlThuNganDanhSachVienPhiChua.add(tableScroll(cmpThuNganDanhSachVienPhiHoaDon, false), BorderLayout.CENTER);
        thanhPhanTrangHoaDon.setOnPageChange((page, size) -> renderCurrentInvoicePage(selectedInvoice()));
        pnlThuNganDanhSachVienPhiChua.add(thanhPhanTrangHoaDon, BorderLayout.SOUTH);
        return pnlThuNganDanhSachVienPhiChua;
    }

    // Tạo nhãn trạng thái nhỏ bên cạnh đối tượng trên danh sách hóa đơn
    private String buildInvoiceStatusBadgeHtml(HoaDonDTO inv, boolean selected) {
        if (inv == null) return "";
        String nhan;
        String mau;
        if (inv.trangThai() == TrangThaiHoaDon.DA_HUY) {
            nhan = "Đã hủy";
            mau = selected ? "#FFD6D6" : "#B91C1C";
        } else if (inv.trangThai() == TrangThaiHoaDon.THANH_TOAN_MOT_PHAN) {
            nhan = "Thu 1 phần";
            mau = selected ? "#DBEAFE" : "#1D4ED8";
        } else if (inv.trangThai() == TrangThaiHoaDon.DA_THANH_TOAN
                && (inv.soTienConLai() == null || inv.soTienConLai().signum() <= 0)) {
            if (inv.soTienHoanTien() != null && inv.soTienHoanTien().signum() > 0) {
                nhan = "Đã hoàn";
                mau = selected ? "#EDE9FE" : "#6D28D9";
            } else {
                nhan = "Đã thu";
                mau = selected ? "#D1FAE5" : "#15803D";
            }
        } else {
            nhan = "Chờ thu";
            mau = selected ? "#FEF3C7" : "#C2410C";
        }
        return " <font color='" + mau + "'><b>• " + nhan + "</b></font>";
    }

    // Hiển thị popup Tùy Chọn lọc hóa đơn giống màn hình Khám Bệnh
    private void openBoLocThuNganDanhSachVienPhi(Component invoker) {
        JPopupMenu pumThuNganDanhSachVienPhiTrinhDon2 = new JPopupMenu();
        String trangThaiHienTai = cmpThuNganDanhSachVienPhiBoLocTrangThai != null && cmpThuNganDanhSachVienPhiBoLocTrangThai.getSelectedItem() != null
                ? String.valueOf(cmpThuNganDanhSachVienPhiBoLocTrangThai.getSelectedItem())
                : "Tất cả hóa đơn";

        JMenuItem mniThuNganDanhSachVienPhiTrangThaiHoaDon = new JMenuItem("Trạng thái hóa đơn");
        mniThuNganDanhSachVienPhiTrangThaiHoaDon.setEnabled(false);
        mniThuNganDanhSachVienPhiTrangThaiHoaDon.setFont(UngDungPhongChu.NHO_DAM);
        pumThuNganDanhSachVienPhiTrinhDon2.add(mniThuNganDanhSachVienPhiTrangThaiHoaDon);

        ButtonGroup nhomTrangThai = new ButtonGroup();
        String[][] tuyChonTrangThai = {
                {"Tất cả hóa đơn", "Tất cả hóa đơn"},
                {"Chờ thu / Còn nợ", "Chưa thanh toán"},
                {"Thanh toán một phần", "Thanh toán một phần"},
                {"Đã thu xong", "Đã thanh toán"},
                {"Có hoàn trả", "Có hoàn trả"},
                {"Đã hủy", "Đã hủy"}
        };
        for (String[] opt : tuyChonTrangThai) {
            JRadioButtonMenuItem mniThuNganDanhSachVienPhiPhanTu = new JRadioButtonMenuItem(opt[0], opt[1].equals(trangThaiHienTai));
            mniThuNganDanhSachVienPhiPhanTu.setFont(UngDungPhongChu.NHO);
            mniThuNganDanhSachVienPhiPhanTu.addActionListener(e -> {
                if (cmpThuNganDanhSachVienPhiBoLocTrangThai != null) cmpThuNganDanhSachVienPhiBoLocTrangThai.setSelectedItem(opt[1]);
                else locThuNganDanhSachVienPhiTheoBoLoc();
            });
            nhomTrangThai.add(mniThuNganDanhSachVienPhiPhanTu);
            pumThuNganDanhSachVienPhiTrinhDon2.add(mniThuNganDanhSachVienPhiPhanTu);
        }

        pumThuNganDanhSachVienPhiTrinhDon2.addSeparator();
        JMenuItem mniThuNganDanhSachVienPhiDoiTuong = new JMenuItem("Đối tượng");
        mniThuNganDanhSachVienPhiDoiTuong.setEnabled(false);
        mniThuNganDanhSachVienPhiDoiTuong.setFont(UngDungPhongChu.NHO_DAM);
        pumThuNganDanhSachVienPhiTrinhDon2.add(mniThuNganDanhSachVienPhiDoiTuong);

        boolean baoHiem = chkThuNganDanhSachVienPhiCoBaoHiemBoLoc == null || chkThuNganDanhSachVienPhiCoBaoHiemBoLoc.isSelected();
        boolean phi = chkThuNganDanhSachVienPhiPhiBoLoc == null || chkThuNganDanhSachVienPhiPhiBoLoc.isSelected();
        ButtonGroup nhomDoiTuong = new ButtonGroup();

        JRadioButtonMenuItem mniThuNganDanhSachVienPhiTatCaDoiTuong = new JRadioButtonMenuItem("Tất cả đối tượng", baoHiem && phi);
        mniThuNganDanhSachVienPhiTatCaDoiTuong.setFont(UngDungPhongChu.NHO);
        mniThuNganDanhSachVienPhiTatCaDoiTuong.addActionListener(e -> {
            if (chkThuNganDanhSachVienPhiCoBaoHiemBoLoc != null) chkThuNganDanhSachVienPhiCoBaoHiemBoLoc.setSelected(true);
            if (chkThuNganDanhSachVienPhiPhiBoLoc != null) chkThuNganDanhSachVienPhiPhiBoLoc.setSelected(true);
            locThuNganDanhSachVienPhiTheoBoLoc();
        });
        nhomDoiTuong.add(mniThuNganDanhSachVienPhiTatCaDoiTuong);
        pumThuNganDanhSachVienPhiTrinhDon2.add(mniThuNganDanhSachVienPhiTatCaDoiTuong);

        JRadioButtonMenuItem mniThuNganDanhSachVienPhiBHYT = new JRadioButtonMenuItem("BHYT", baoHiem && !phi);
        mniThuNganDanhSachVienPhiBHYT.setFont(UngDungPhongChu.NHO);
        mniThuNganDanhSachVienPhiBHYT.addActionListener(e -> {
            if (chkThuNganDanhSachVienPhiCoBaoHiemBoLoc != null) chkThuNganDanhSachVienPhiCoBaoHiemBoLoc.setSelected(true);
            if (chkThuNganDanhSachVienPhiPhiBoLoc != null) chkThuNganDanhSachVienPhiPhiBoLoc.setSelected(false);
            locThuNganDanhSachVienPhiTheoBoLoc();
        });
        nhomDoiTuong.add(mniThuNganDanhSachVienPhiBHYT);
        pumThuNganDanhSachVienPhiTrinhDon2.add(mniThuNganDanhSachVienPhiBHYT);

        JRadioButtonMenuItem mniThuNganDanhSachVienPhiVienPhi = new JRadioButtonMenuItem("Viện phí", !baoHiem && phi);
        mniThuNganDanhSachVienPhiVienPhi.setFont(UngDungPhongChu.NHO);
        mniThuNganDanhSachVienPhiVienPhi.addActionListener(e -> {
            if (chkThuNganDanhSachVienPhiCoBaoHiemBoLoc != null) chkThuNganDanhSachVienPhiCoBaoHiemBoLoc.setSelected(false);
            if (chkThuNganDanhSachVienPhiPhiBoLoc != null) chkThuNganDanhSachVienPhiPhiBoLoc.setSelected(true);
            locThuNganDanhSachVienPhiTheoBoLoc();
        });
        nhomDoiTuong.add(mniThuNganDanhSachVienPhiVienPhi);
        pumThuNganDanhSachVienPhiTrinhDon2.add(mniThuNganDanhSachVienPhiVienPhi);

        pumThuNganDanhSachVienPhiTrinhDon2.addSeparator();
        JMenuItem mniThuNganDanhSachVienPhiDatLaiBoLocMac = new JMenuItem("Đặt lại bộ lọc (Mặc định)");
        mniThuNganDanhSachVienPhiDatLaiBoLocMac.setFont(UngDungPhongChu.NHO_DAM);
        mniThuNganDanhSachVienPhiDatLaiBoLocMac.addActionListener(e -> {
            if (cmpThuNganDanhSachVienPhiBoLocTrangThai != null) cmpThuNganDanhSachVienPhiBoLocTrangThai.setSelectedItem("Tất cả hóa đơn");
            if (chkThuNganDanhSachVienPhiCoBaoHiemBoLoc != null) chkThuNganDanhSachVienPhiCoBaoHiemBoLoc.setSelected(true);
            if (chkThuNganDanhSachVienPhiPhiBoLoc != null) chkThuNganDanhSachVienPhiPhiBoLoc.setSelected(true);
            if (chkThuNganDanhSachVienPhiNgoaiTruBoLoc != null) chkThuNganDanhSachVienPhiNgoaiTruBoLoc.setSelected(true);
            if (chkThuNganDanhSachVienPhiNoiTruBoLoc != null) chkThuNganDanhSachVienPhiNoiTruBoLoc.setSelected(true);
            if (cmpThuNganDanhSachVienPhiBanGhiBoLoc != null && cmpThuNganDanhSachVienPhiBanGhiBoLoc.getItemCount() > 0) cmpThuNganDanhSachVienPhiBanGhiBoLoc.setSelectedIndex(0);
            if (txtThuNganDanhSachVienPhiTimKiem != null) txtThuNganDanhSachVienPhiTimKiem.setText("");
            locThuNganDanhSachVienPhiTheoBoLoc();
        });
        pumThuNganDanhSachVienPhiTrinhDon2.add(mniThuNganDanhSachVienPhiDatLaiBoLocMac);

        pumThuNganDanhSachVienPhiTrinhDon2.show(invoker, 0, invoker.getHeight());
    }

    // Hiển thị ngày khoảng thời gian menu
    private void openChonKhoangNgayThuNganDanhSachVienPhi(Component invoker) {
        JPopupMenu pumThuNganDanhSachVienPhiTrinhDon = new JPopupMenu();
        LocalDate homNay = LocalDate.now(NGHIEP_VU_MUI_GIO);

        JMenuItem mniThuNganDanhSachVienPhiHomNay = new JMenuItem("Hôm nay (" + homNay.format(NGAN_NGAY_DINH_DANG) + ")");
        mniThuNganDanhSachVienPhiHomNay.addActionListener(e -> datKhoangNgayThuNganDanhSachVienPhi(homNay, homNay));
        pumThuNganDanhSachVienPhiTrinhDon.add(mniThuNganDanhSachVienPhiHomNay);

        LocalDate homQua = homNay.minusDays(1);
        JMenuItem mniThuNganDanhSachVienPhiHomQua = new JMenuItem("Hôm qua (" + homQua.format(NGAN_NGAY_DINH_DANG) + ")");
        mniThuNganDanhSachVienPhiHomQua.addActionListener(e -> datKhoangNgayThuNganDanhSachVienPhi(homQua, homQua));
        pumThuNganDanhSachVienPhiTrinhDon.add(mniThuNganDanhSachVienPhiHomQua);

        JMenuItem mniThuNganDanhSachVienPhi7NgayGanNgay = new JMenuItem("7 ngày gần đây");
        mniThuNganDanhSachVienPhi7NgayGanNgay.addActionListener(e -> datKhoangNgayThuNganDanhSachVienPhi(homNay.minusDays(6), homNay));
        pumThuNganDanhSachVienPhiTrinhDon.add(mniThuNganDanhSachVienPhi7NgayGanNgay);

        JMenuItem mniThuNganDanhSachVienPhi30NgayGanNgay = new JMenuItem("30 ngày gần đây");
        mniThuNganDanhSachVienPhi30NgayGanNgay.addActionListener(e -> datKhoangNgayThuNganDanhSachVienPhi(homNay.minusDays(29), homNay));
        pumThuNganDanhSachVienPhiTrinhDon.add(mniThuNganDanhSachVienPhi30NgayGanNgay);

        pumThuNganDanhSachVienPhiTrinhDon.addSeparator();
        JMenuItem mniThuNganDanhSachVienPhiChonKhoangNgay = new JMenuItem("Chọn khoảng ngày...");
        mniThuNganDanhSachVienPhiChonKhoangNgay.addActionListener(e -> promptCustomDateRange());
        pumThuNganDanhSachVienPhiTrinhDon.add(mniThuNganDanhSachVienPhiChonKhoangNgay);

        pumThuNganDanhSachVienPhiTrinhDon.show(invoker, 0, invoker.getHeight());
    }

    // Hỏi xác nhận tùy chỉnh ngày khoảng thời gian
    private void promptCustomDateRange() {
        if (GraphicsEnvironment.isHeadless()) return;
        JTextField txtThuNganDanhSachVienPhiTu = new JTextField(boLocTuNgay.format(DAU_VAO_NGAY_DINH_DANG), 12);
        JTextField txtThuNganDanhSachVienPhiDen = new JTextField(boLocDenNgay.format(DAU_VAO_NGAY_DINH_DANG), 12);
        JPanel pnlThuNganDanhSachVienPhiKhung = new JPanel(new GridLayout(2, 2, 6, 6));
        pnlThuNganDanhSachVienPhiKhung.add(new JLabel("Từ ngày (dd/MM/yyyy):"));
        pnlThuNganDanhSachVienPhiKhung.add(txtThuNganDanhSachVienPhiTu);
        pnlThuNganDanhSachVienPhiKhung.add(new JLabel("Đến ngày (dd/MM/yyyy):"));
        pnlThuNganDanhSachVienPhiKhung.add(txtThuNganDanhSachVienPhiDen);
        int opt = JOptionPane.showConfirmDialog(this, pnlThuNganDanhSachVienPhiKhung, "Lọc Danh Sách Viện Phí Theo Ngày",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (opt != JOptionPane.OK_OPTION) return;
        try {
            LocalDate batDau = LocalDate.parse(txtThuNganDanhSachVienPhiTu.getText().trim(), DAU_VAO_NGAY_DINH_DANG);
            LocalDate ketThuc = LocalDate.parse(txtThuNganDanhSachVienPhiDen.getText().trim(), DAU_VAO_NGAY_DINH_DANG);
            datKhoangNgayThuNganDanhSachVienPhi(batDau, ketThuc);
        } catch (DateTimeException ex) {
            showMessage("Ngày không hợp lệ. Vui lòng nhập theo định dạng dd/MM/yyyy.",
                    "Lọc Viện Phí", JOptionPane.WARNING_MESSAGE);
        }
    }

    // Gán ngày khoảng thời gian
    public void datKhoangNgayThuNganDanhSachVienPhi(LocalDate from, LocalDate to) {
        LocalDate homNay = LocalDate.now(NGHIEP_VU_MUI_GIO);
        LocalDate batDau = from != null ? from : homNay;
        LocalDate ketThuc = to != null ? to : batDau;
        if (batDau.isAfter(ketThuc)) {
            LocalDate tmp = batDau;
            batDau = ketThuc;
            ketThuc = tmp;
        }
        this.boLocTuNgay = batDau;
        this.boLocDenNgay = ketThuc;
        updateSummaryCounters();
        onShow();
    }

    /** Bảng dịch vụ với độ rộng cột đo theo ảnh mẫu. */
    private JPanel buildInvoiceDetailSection() {
        chiTietMoHinhBang = readOnlyModel(new String[]{"Tên Dịch Vụ", "Đơn Vị", "Đối Tượng", "Số Lượng", "Đơn Giá",
                "Tỷ Lệ TT", "Thành Tiền", "BHYT Trả", "Tỷ Lệ BHTT", "BN Trả"});
        cmpThuNganDanhSachVienPhiChiTiet = designTable(chiTietMoHinhBang);
        cmpThuNganDanhSachVienPhiChiTiet.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        for (int chiSo : new int[]{8,7}) cmpThuNganDanhSachVienPhiChiTiet.removeColumn(cmpThuNganDanhSachVienPhiChiTiet.getColumnModel().getColumn(chiSo));
        int[] cacDoRong = {300,64,96,50,82,60,92,90};
        for (int i = 0; i < cacDoRong.length; i++) {
            cmpThuNganDanhSachVienPhiChiTiet.getColumnModel().getColumn(i).setPreferredWidth(cacDoRong[i]);
            cmpThuNganDanhSachVienPhiChiTiet.getColumnModel().getColumn(i).setWidth(cacDoRong[i]);
            if (i > 2) {
                DefaultTableCellRenderer rdrThuNganDanhSachVienPhiNumeric = new DefaultTableCellRenderer(); rdrThuNganDanhSachVienPhiNumeric.setHorizontalAlignment(SwingConstants.RIGHT);
                cmpThuNganDanhSachVienPhiChiTiet.getColumnModel().getColumn(i).setCellRenderer(rdrThuNganDanhSachVienPhiNumeric);
            }
        }
        cmpThuNganDanhSachVienPhiChiTiet.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable tblThuNganDanhSachVienPhiDanhSach,Object value,boolean selected,boolean focus,int row,int col){
                super.getTableCellRendererComponent(tblThuNganDanhSachVienPhiDanhSach,value,selected,focus,row,col);
                var hoaDon=selectedInvoice();
                int dongMoHinh=row>=0&&row<tblThuNganDanhSachVienPhiDanhSach.getRowCount()?tblThuNganDanhSachVienPhiDanhSach.convertRowIndexToModel(row):-1;
                int truocDongMoHinh=row>0?tblThuNganDanhSachVienPhiDanhSach.convertRowIndexToModel(row-1):-1;
                if(hoaDon!=null && dongMoHinh>=0 && dongMoHinh<hoaDon.cacDong().size()){
                    var dongChiTiet=hoaDon.cacDong().get(dongMoHinh);String nhom=resolveDepartment(dongChiTiet.loaiMatHang());
                    String vanBan=Objects.toString(value,"").replace("&","&amp;").replace("<","&lt;");
                    boolean dauTien=row==0||truocDongMoHinh<0||truocDongMoHinh>=hoaDon.cacDong().size()
                            ||!Objects.equals(hoaDon.cacDong().get(truocDongMoHinh).loaiMatHang(),dongChiTiet.loaiMatHang());
                    setText(dauTien?"<html><font color='#0039ac'>"+nhom+"</font><br>✓ "+vanBan+"</html>":"✓ "+vanBan);
                }return this;
            }
        });
        String[] cacTieuDe={"Tên Dịch Vụ","Đơn Vị","Đối Tượng","SL","Đơn Giá","% TT","Thành Tiền","BN Trả"};
        for(int i=0;i<cacTieuDe.length;i++)cmpThuNganDanhSachVienPhiChiTiet.getColumnModel().getColumn(i).setHeaderValue(cacTieuDe[i]);
        JPanel pnlThuNganDanhSachVienPhiChua2 = new JPanel(new BorderLayout()); pnlThuNganDanhSachVienPhiChua2.add(tableScroll(cmpThuNganDanhSachVienPhiChiTiet, false));
        return pnlThuNganDanhSachVienPhiChua2;
    }

    /** Hai hàng số tiền và bốn hàng thông tin người bệnh nằm dưới bảng dịch vụ. */
    private JPanel buildSummaryFooter() {
        JPanel pnlThuNganDanhSachVienPhiChanTrang2 = new JPanel(new BorderLayout());pnlThuNganDanhSachVienPhiChanTrang2.setBackground(MAU_NEN);
        pnlThuNganDanhSachVienPhiChanTrang2.setBorder(new LineBorder(Color.GRAY));pnlThuNganDanhSachVienPhiChanTrang2.setPreferredSize(new Dimension(900,210));
        JPanel pnlThuNganDanhSachVienPhiTong = new JPanel(new java.awt.GridLayout(2,4,6,0));pnlThuNganDanhSachVienPhiTong.setOpaque(false);pnlThuNganDanhSachVienPhiTong.setPreferredSize(new Dimension(900,42));
        lblThuNganDanhSachVienPhiTongTien=money(Color.RED);lblThuNganDanhSachVienPhiBaoHiemTien=money(Color.RED);lblThuNganDanhSachVienPhiGiamGiaTien=money(Color.RED);lblThuNganDanhSachVienPhiBenhNhanTien=money(Color.RED);
        lblThuNganDanhSachVienPhiTamUngTien=money(Color.BLUE);lblThuNganDanhSachVienPhiDaThuTien=money(Color.BLUE);lblThuNganDanhSachVienPhiChuaThuTien=money(Color.RED);
        pnlThuNganDanhSachVienPhiTong.add(metric("Tổng chi phí:",lblThuNganDanhSachVienPhiTongTien));pnlThuNganDanhSachVienPhiTong.add(metric("BHYT:",lblThuNganDanhSachVienPhiBaoHiemTien));
        pnlThuNganDanhSachVienPhiTong.add(metric("Miễn giảm dịch vụ:",lblThuNganDanhSachVienPhiGiamGiaTien));pnlThuNganDanhSachVienPhiTong.add(metric("Bệnh nhân:",lblThuNganDanhSachVienPhiBenhNhanTien));
        pnlThuNganDanhSachVienPhiTong.add(metric("Tạm ứng:",lblThuNganDanhSachVienPhiTamUngTien));pnlThuNganDanhSachVienPhiTong.add(metric("Đã thu:",lblThuNganDanhSachVienPhiDaThuTien));
        lblThuNganDanhSachVienPhiHoanTienTongHop=money(new Color(180,0,0));
        pnlThuNganDanhSachVienPhiTong.add(metric("Hoàn trả:",lblThuNganDanhSachVienPhiHoanTienTongHop));pnlThuNganDanhSachVienPhiTong.add(metric("Còn nợ:",lblThuNganDanhSachVienPhiChuaThuTien));
        pnlThuNganDanhSachVienPhiChanTrang2.add(pnlThuNganDanhSachVienPhiTong,BorderLayout.NORTH);
        JPanel pnlThuNganDanhSachVienPhiBieuMau = new JPanel(new java.awt.GridLayout(5,3,8,0));pnlThuNganDanhSachVienPhiBieuMau.setOpaque(false);
        for(String khoa2:new String[]{"Khoa phòng:","Đối tượng:","Trạng thái:","Ngày vào viện:","Ngày ra viện:","Số ngày điều trị:","Số phiếu:","Người thu:","Ngày thu:"}){
            JLabel lblThuNganDanhSachVienPhiGiaTri=label("");lblThuNganDanhSachVienPhiGiaTri.setForeground(Color.BLUE);thongTinCacGiaTri.put(khoa2,lblThuNganDanhSachVienPhiGiaTri);
            JPanel pnlThuNganDanhSachVienPhiO22=new JPanel(new BorderLayout(5,0));pnlThuNganDanhSachVienPhiO22.setOpaque(false);pnlThuNganDanhSachVienPhiO22.add(label(khoa2),BorderLayout.WEST);pnlThuNganDanhSachVienPhiO22.add(lblThuNganDanhSachVienPhiGiaTri,BorderLayout.CENTER);
            pnlThuNganDanhSachVienPhiO22.setBorder(BorderFactory.createMatteBorder(0,0,1,0,Color.LIGHT_GRAY));pnlThuNganDanhSachVienPhiBieuMau.add(pnlThuNganDanhSachVienPhiO22);
        }
        lblThuNganDanhSachVienPhiPhieuGiamGiaLoai=label("Thu tiền");lblThuNganDanhSachVienPhiPhieuGiamGiaLoai.setForeground(Color.BLUE);
        pnlThuNganDanhSachVienPhiBieuMau.add(metric("Loại phiếu:",lblThuNganDanhSachVienPhiPhieuGiamGiaLoai));
        txtThuNganDanhSachVienPhiSoTienToan=new JTextField();txtThuNganDanhSachVienPhiSoTienToan.setFont(CHU_MAU);pnlThuNganDanhSachVienPhiBieuMau.add(inputCell("Số tiền:",txtThuNganDanhSachVienPhiSoTienToan));
        lblThuNganDanhSachVienPhiSoTienThucTe=money(Color.RED);
        txtThuNganDanhSachVienPhiSoTienToan.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){
            // Cập nhật
            private void update(){try{lblThuNganDanhSachVienPhiSoTienThucTe.setText(formatDesignMoney(new BigDecimal(txtThuNganDanhSachVienPhiSoTienToan.getText().trim())));}catch(NumberFormatException ex){lblThuNganDanhSachVienPhiSoTienThucTe.setText("—");}}
            // Cập nhật giao diện khi thêm chữ vào ô nhập
            public void insertUpdate(javax.swing.event.DocumentEvent e){update();}public void removeUpdate(javax.swing.event.DocumentEvent e){update();}public void changedUpdate(javax.swing.event.DocumentEvent e){update();}
        });
        pnlThuNganDanhSachVienPhiBieuMau.add(metric("Số tiền thực thu:",lblThuNganDanhSachVienPhiSoTienThucTe));
        cmpThuNganDanhSachVienPhiToanPhuongThuc=new JComboBox<>(new PhuongThucThanhToan[]{PhuongThucThanhToan.TIEN_MAT,PhuongThucThanhToan.CHUYEN_KHOAN,PhuongThucThanhToan.THE});cmpThuNganDanhSachVienPhiToanPhuongThuc.setFont(CHU_MAU);cmpThuNganDanhSachVienPhiToanPhuongThuc.setRenderer(new DefaultListCellRenderer(){
            @Override public Component getListCellRendererComponent(JList<?> lstThuNganDanhSachVienPhiDanhSach,Object value,int index,boolean selected,boolean focus){
                Object label = value instanceof PhuongThucThanhToan phuongThuc
                        ? (phuongThuc == PhuongThucThanhToan.CHUYEN_KHOAN ? "VNPay-QR (Chuyển khoản)" : phuongThuc.getDescription())
                        : value;
                return super.getListCellRendererComponent(lstThuNganDanhSachVienPhiDanhSach,label,index,selected,focus);
            }
        });pnlThuNganDanhSachVienPhiBieuMau.add(inputCell("Hình thức:",cmpThuNganDanhSachVienPhiToanPhuongThuc));
        txtThuNganDanhSachVienPhiToanGhiChu=new JTextField("Thu tiền tại quầy thu ngân");txtThuNganDanhSachVienPhiToanGhiChu.setFont(CHU_MAU);pnlThuNganDanhSachVienPhiBieuMau.add(inputCell("Nội dung thu:",txtThuNganDanhSachVienPhiToanGhiChu));
        pnlThuNganDanhSachVienPhiBieuMau.add(label(""));pnlThuNganDanhSachVienPhiChanTrang2.add(pnlThuNganDanhSachVienPhiBieuMau,BorderLayout.CENTER);
        JPanel pnlThuNganDanhSachVienPhiNut=new JPanel(new FlowLayout(FlowLayout.RIGHT,18,6));pnlThuNganDanhSachVienPhiNut.setOpaque(false);pnlThuNganDanhSachVienPhiNut.setPreferredSize(new Dimension(600,44));
        btnThuNganDanhSachVienPhiThu=new JButton("Thanh Toán (F2)");btnThuNganDanhSachVienPhiThu.setFont(CHU_MAU.deriveFont(Font.BOLD));btnThuNganDanhSachVienPhiThu.setForeground(new Color(0,90,175));btnThuNganDanhSachVienPhiThu.addActionListener(e->xuLyThuNganDanhSachVienPhiThanhToanTheoHinhThuc());pnlThuNganDanhSachVienPhiNut.add(btnThuNganDanhSachVienPhiThu);
        btnThuNganDanhSachVienPhiHoanTien=new JButton("↩  Hoàn Tiền (F4)");btnThuNganDanhSachVienPhiHoanTien.setFont(CHU_MAU);btnThuNganDanhSachVienPhiHoanTien.setEnabled(false);btnThuNganDanhSachVienPhiHoanTien.addActionListener(e->xuLyThuNganDanhSachVienPhiHoanTien());pnlThuNganDanhSachVienPhiNut.add(btnThuNganDanhSachVienPhiHoanTien);
        JButton btnThuNganDanhSachVienPhiLapPhieuMoi3=new JButton("↻  Lập Phiếu Mới (F3)");btnThuNganDanhSachVienPhiLapPhieuMoi3.setFont(CHU_MAU);btnThuNganDanhSachVienPhiLapPhieuMoi3.setToolTipText("Thoát xem phiếu cũ và đặt lại form thu tiền về mặc định");btnThuNganDanhSachVienPhiLapPhieuMoi3.addActionListener(e->createThuNganDanhSachVienPhiPhieuThanhToanMoi());pnlThuNganDanhSachVienPhiNut.add(btnThuNganDanhSachVienPhiLapPhieuMoi3);pnlThuNganDanhSachVienPhiChanTrang2.add(pnlThuNganDanhSachVienPhiNut,BorderLayout.SOUTH);
        getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("F3"),"cancelPayment");
        getActionMap().put("cancelPayment",new AbstractAction(){public void actionPerformed(ActionEvent e){createThuNganDanhSachVienPhiPhieuThanhToanMoi();}});
        getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("F4"),"issueRefund");
        getActionMap().put("issueRefund",new AbstractAction(){public void actionPerformed(ActionEvent e){xuLyThuNganDanhSachVienPhiHoanTien();}});
        return pnlThuNganDanhSachVienPhiChanTrang2;
    }
    // Xử lý ô nhập ô
    private static JPanel inputCell(String text,JComponent cmpThuNganDanhSachVienPhiTruong){JPanel pnlThuNganDanhSachVienPhiO2=new JPanel(new BorderLayout(6,0));pnlThuNganDanhSachVienPhiO2.setOpaque(false);pnlThuNganDanhSachVienPhiO2.add(label(text),BorderLayout.WEST);pnlThuNganDanhSachVienPhiO2.add(cmpThuNganDanhSachVienPhiTruong,BorderLayout.CENTER);return pnlThuNganDanhSachVienPhiO2;}
    // Gán thông tin
    private void setInfo(String key,String value){if(thongTinCacGiaTri.containsKey(key)){thongTinCacGiaTri.get(key).setText(value==null?"":value);thongTinCacGiaTri.get(key).setToolTipText(value);}}
    // Xử lý đang chọn hóa đơn
    private HoaDonDTO selectedInvoice(){int dong=cmpThuNganDanhSachVienPhiHoaDon.getSelectedRow();return dong>=0&&dong<daHienThiCacHoaDon.size()?daHienThiCacHoaDon.get(dong):null;}
    // Điều phối thanh toán dựa theo hình thức đang chọn trên form (Tiền mặt -> thu trực tiếp, VNPay-QR -> mở mã QR)
    private void xuLyThuNganDanhSachVienPhiThanhToanTheoHinhThuc() {
        if (thanhToanDangCho || (cmpThuNganDanhSachVienPhiPhieuThu != null
                && cmpThuNganDanhSachVienPhiPhieuThu.getSelectedIndex() >= 0)) return;
        PhuongThucThanhToan hinhThuc = cmpThuNganDanhSachVienPhiToanPhuongThuc != null
                && cmpThuNganDanhSachVienPhiToanPhuongThuc.getSelectedItem() instanceof PhuongThucThanhToan pm
                ? pm
                : PhuongThucThanhToan.TIEN_MAT;
        if (hinhThuc == PhuongThucThanhToan.CHUYEN_KHOAN && chuaChacChanThanhToan == null) {
            xuLyThuNganDanhSachVienPhiVnPayQr();
        } else {
            xuLyThuNganDanhSachVienPhiThuTien();
        }
    }

    // Mở hộp thoại VNPay-QR mô phỏng và tự động gạch nợ khi thanh toán thành công
    private void xuLyThuNganDanhSachVienPhiVnPayQr() {
        var hoaDon = selectedInvoice();
        if (hoaDon == null || hoaDon.id() <= 0) {
            showMessage("Vui lòng chọn hóa đơn cần thanh toán QR VNPay.", "QR VNPay", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        BigDecimal soTien = null;
        try {
            if (txtThuNganDanhSachVienPhiSoTienToan != null && !txtThuNganDanhSachVienPhiSoTienToan.getText().trim().isEmpty()) {
                soTien = new BigDecimal(txtThuNganDanhSachVienPhiSoTienToan.getText().trim());
            }
        } catch (NumberFormatException ignored) {
        }
        BigDecimal soTienConLai = hoaDon.soTienConLai();
        if (soTienConLai == null || soTienConLai.signum() <= 0) {
            showMessage("Hóa đơn này đã thanh toán đủ (Còn nợ: 0đ).", "QR VNPay", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (soTien == null || soTien.signum() <= 0) {
            soTien = soTienConLai;
        }
        if (soTien.compareTo(soTienConLai) > 0 || soTien.stripTrailingZeros().scale() > 2) {
            showMessage("Số tiền thanh toán không được vượt quá số tiền còn nợ và chỉ có tối đa hai chữ số thập phân.",
                    "QR VNPay", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String noiDung = txtThuNganDanhSachVienPhiToanGhiChu != null && !txtThuNganDanhSachVienPhiToanGhiChu.getText().trim().isEmpty()
                ? txtThuNganDanhSachVienPhiToanGhiChu.getText().trim()
                : ("Thanh toán viện phí HĐ #" + hoaDon.id());
        final BigDecimal soTienChot = soTien;
        String tenHienThi = hoaDon.soHoaDon() != null && !hoaDon.soHoaDon().isBlank()
                ? ("HĐ " + hoaDon.soHoaDon() + " (BN #" + hoaDon.idBenhNhan() + ")")
                : ("Bệnh nhân #" + hoaDon.idBenhNhan());
        var dialog = new vn.clinicmanagement.desktop.modules.billing.dialogs.VnPayQrHopThoai(
                SwingUtilities.getWindowAncestor(this),
                hoaDon.id(),
                soTienChot,
                noiDung,
                tenHienThi,
                result -> {
                    if (txtThuNganDanhSachVienPhiSoTienToan != null) {
                        txtThuNganDanhSachVienPhiSoTienToan.setText(soTienChot.stripTrailingZeros().toPlainString());
                    }
                    if (cmpThuNganDanhSachVienPhiToanPhuongThuc != null) {
                        cmpThuNganDanhSachVienPhiToanPhuongThuc.setSelectedItem(PhuongThucThanhToan.CHUYEN_KHOAN);
                    }
                    if (txtThuNganDanhSachVienPhiToanGhiChu != null) {
                        txtThuNganDanhSachVienPhiToanGhiChu.setText(
                                "VNPay-QR | " + result.txnRef() + " | GD: " + result.transactionNo());
                    }
                    xuLyThuNganDanhSachVienPhiThuTien();
                });
        dialog.setVisible(true);
    }

    // Xử lý thanh công cụ thanh toán thao tác
    private void xuLyThuNganDanhSachVienPhiThanhToanTuThanhCongCu() {
        var hoaDon = selectedInvoice();
        if (hoaDon == null) {
            showMessage("Vui lòng chọn bệnh nhân / hóa đơn cần thanh toán.", "Thanh Toán", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (cmpThuNganDanhSachVienPhiPhieuThu != null && cmpThuNganDanhSachVienPhiPhieuThu.getSelectedIndex() >= 0) {
            createThuNganDanhSachVienPhiPhieuThanhToanMoi();
            if (txtThuNganDanhSachVienPhiSoTienToan != null && txtThuNganDanhSachVienPhiSoTienToan.isEditable()) {
                txtThuNganDanhSachVienPhiSoTienToan.requestFocusInWindow();
                txtThuNganDanhSachVienPhiSoTienToan.selectAll();
            }
            return;
        }
        if (btnThuNganDanhSachVienPhiThu != null && btnThuNganDanhSachVienPhiThu.isEnabled()) {
            xuLyThuNganDanhSachVienPhiThanhToanTheoHinhThuc();
            return;
        }
        if (btnThuNganDanhSachVienPhiHoanTien != null && btnThuNganDanhSachVienPhiHoanTien.isEnabled()) {
            xuLyThuNganDanhSachVienPhiHoanTien();
            return;
        }
        showMessage("Hóa đơn này đã thanh toán đủ (Còn nợ: 0đ).", "Thanh Toán", JOptionPane.INFORMATION_MESSAGE);
    }

    // Tạo mới thanh toán
    private void createThuNganDanhSachVienPhiPhieuThanhToanMoi(){
        dangDienPhieuThu=true;cmpThuNganDanhSachVienPhiPhieuThu.clearSelection();dangDienPhieuThu=false;
        var hoaDon=selectedInvoice();if(txtThuNganDanhSachVienPhiSoTienToan==null)return;
        txtThuNganDanhSachVienPhiSoTienToan.setEditable(!thanhToanDangCho);txtThuNganDanhSachVienPhiToanGhiChu.setEditable(!thanhToanDangCho);cmpThuNganDanhSachVienPhiToanPhuongThuc.setEnabled(!thanhToanDangCho);
        BigDecimal dangChoHoanTra=hoaDon!=null&&hoaDon.soTienChoHoan()!=null?hoaDon.soTienChoHoan():BigDecimal.ZERO;
        BigDecimal remaining=hoaDon!=null&&hoaDon.soTienConLai()!=null?hoaDon.soTienConLai():BigDecimal.ZERO;
        if(dangChoHoanTra.signum()>0&&remaining.signum()==0){
            if(lblThuNganDanhSachVienPhiPhieuGiamGiaLoai!=null){lblThuNganDanhSachVienPhiPhieuGiamGiaLoai.setText("Hoàn tiền");lblThuNganDanhSachVienPhiPhieuGiamGiaLoai.setForeground(new Color(180,0,0));}
            txtThuNganDanhSachVienPhiSoTienToan.setText(dangChoHoanTra.toPlainString());
            txtThuNganDanhSachVienPhiToanGhiChu.setText("Hoàn tiền chênh lệch đối tượng/dịch vụ");
            lblThuNganDanhSachVienPhiSoTienThucTe.setText(formatDesignMoney(dangChoHoanTra));
        }else{
            if(lblThuNganDanhSachVienPhiPhieuGiamGiaLoai!=null){lblThuNganDanhSachVienPhiPhieuGiamGiaLoai.setText("Thu tiền");lblThuNganDanhSachVienPhiPhieuGiamGiaLoai.setForeground(Color.BLUE);}
            txtThuNganDanhSachVienPhiSoTienToan.setText(hoaDon==null?"":remaining.toPlainString());
            txtThuNganDanhSachVienPhiToanGhiChu.setText("Thu tiền tại quầy thu ngân");
            lblThuNganDanhSachVienPhiSoTienThucTe.setText(hoaDon==null?"0đ":formatDesignMoney(remaining));
        }
        btnThuNganDanhSachVienPhiThu.setEnabled(!thanhToanDangCho&&hoaDon!=null&&remaining.signum()>0);
        if(btnThuNganDanhSachVienPhiHoanTien!=null)btnThuNganDanhSachVienPhiHoanTien.setEnabled(!thanhToanDangCho&&hoaDon!=null&&dangChoHoanTra.signum()>0);
        setInfo("Số phiếu:","Tạo mới khi lưu");setInfo("Người thu:",NguoiDungPhien.getInstance().getFullName());setInfo("Ngày thu:","");
    }
    // Hiển thị đang chọn phiếu thu
    private void hienThiThuNganDanhSachVienPhiPhieuThuDaChon(){
        int chiSo=cmpThuNganDanhSachVienPhiPhieuThu.getSelectedIndex();if(chiSo<0)return;
        var inv=selectedInvoice();var info=inv==null?null:cacChiTietLuotKham.get(inv.idLuotKham());
        if(chiSo<daChonCacPhieuThu.size()){
            var phieuThu=daChonCacPhieuThu.get(chiSo);
            if(lblThuNganDanhSachVienPhiPhieuGiamGiaLoai!=null){lblThuNganDanhSachVienPhiPhieuGiamGiaLoai.setText("Thu tiền");lblThuNganDanhSachVienPhiPhieuGiamGiaLoai.setForeground(Color.BLUE);}
            txtThuNganDanhSachVienPhiSoTienToan.setText(phieuThu.soTien().toPlainString());txtThuNganDanhSachVienPhiSoTienToan.setEditable(false);txtThuNganDanhSachVienPhiToanGhiChu.setText(phieuThu.ghiChu());txtThuNganDanhSachVienPhiToanGhiChu.setEditable(false);
            cmpThuNganDanhSachVienPhiToanPhuongThuc.setSelectedItem(phieuThu.phuongThucThanhToan());cmpThuNganDanhSachVienPhiToanPhuongThuc.setEnabled(false);btnThuNganDanhSachVienPhiThu.setEnabled(false);if(btnThuNganDanhSachVienPhiHoanTien!=null)btnThuNganDanhSachVienPhiHoanTien.setEnabled(false);
            setInfo("Số phiếu:","PT-"+phieuThu.id());setInfo("Người thu:",info==null?String.valueOf(phieuThu.idThuNgan()):info.nguoiLayMau().getOrDefault(phieuThu.idThuNgan(),String.valueOf(phieuThu.idThuNgan())));
            setInfo("Ngày thu:",phieuThu.thoiDiemThanhToan()==null?"":phieuThu.thoiDiemThanhToan().format(ngayBoDinhDang));lblThuNganDanhSachVienPhiSoTienThucTe.setText(formatDesignMoney(phieuThu.soTien()));
        }else if(chiSo-daChonCacPhieuThu.size()<daChonCacPhieuHoanTra.size()){
            var hoanTra=daChonCacPhieuHoanTra.get(chiSo-daChonCacPhieuThu.size());
            if(lblThuNganDanhSachVienPhiPhieuGiamGiaLoai!=null){lblThuNganDanhSachVienPhiPhieuGiamGiaLoai.setText("Hoàn tiền");lblThuNganDanhSachVienPhiPhieuGiamGiaLoai.setForeground(new Color(180,0,0));}
            txtThuNganDanhSachVienPhiSoTienToan.setText(hoanTra.soTien().toPlainString());txtThuNganDanhSachVienPhiSoTienToan.setEditable(false);txtThuNganDanhSachVienPhiToanGhiChu.setText(hoanTra.lyDo());txtThuNganDanhSachVienPhiToanGhiChu.setEditable(false);
            cmpThuNganDanhSachVienPhiToanPhuongThuc.setSelectedItem(hoanTra.phuongThucThanhToan());cmpThuNganDanhSachVienPhiToanPhuongThuc.setEnabled(false);btnThuNganDanhSachVienPhiThu.setEnabled(false);if(btnThuNganDanhSachVienPhiHoanTien!=null)btnThuNganDanhSachVienPhiHoanTien.setEnabled(false);
            setInfo("Số phiếu:","HT-"+hoanTra.id());setInfo("Người thu:",info==null?String.valueOf(hoanTra.idThuNgan()):info.nguoiLayMau().getOrDefault(hoanTra.idThuNgan(),String.valueOf(hoanTra.idThuNgan())));
            setInfo("Ngày thu:",hoanTra.thoiDiemHoanTien()==null?"":hoanTra.thoiDiemHoanTien().format(ngayBoDinhDang));lblThuNganDanhSachVienPhiSoTienThucTe.setText("-"+formatDesignMoney(hoanTra.soTien()));
        }
    }

    // Lọc dịch vụ các dòng
    private void locThuNganDanhSachVienPhiDichVuTheoHoaDon() {
        if (cmpThuNganDanhSachVienPhiChiTiet == null || txtThuNganDanhSachVienPhiDichVuTimKiem == null) return;
        var boSapXep = new javax.swing.table.TableRowSorter<DefaultTableModel>(chiTietMoHinhBang);
        String keyword = txtThuNganDanhSachVienPhiDichVuTimKiem.getText().trim();
        if (!keyword.isEmpty()) boSapXep.setRowFilter(RowFilter.regexFilter("(?iu)" + java.util.regex.Pattern.quote(keyword), 0));
        cmpThuNganDanhSachVienPhiChiTiet.setRowSorter(boSapXep);
        updateDetailRowHeights();
    }

    // Cập nhật chi tiết dòng heights
    private void updateDetailRowHeights() {
        var hoaDon = selectedInvoice();
        if (cmpThuNganDanhSachVienPhiChiTiet == null || hoaDon == null || hoaDon.cacDong() == null) return;
        int soLuongKhungHienThi = cmpThuNganDanhSachVienPhiChiTiet.getRowCount();
        for (int dongHienThi = 0; dongHienThi < soLuongKhungHienThi; dongHienThi++) {
            int dongMoHinh = cmpThuNganDanhSachVienPhiChiTiet.convertRowIndexToModel(dongHienThi);
            int truocDongMoHinh = dongHienThi > 0 ? cmpThuNganDanhSachVienPhiChiTiet.convertRowIndexToModel(dongHienThi - 1) : -1;
            if (dongMoHinh < 0 || dongMoHinh >= hoaDon.cacDong().size()) continue;
            boolean dauTien = dongHienThi == 0 || truocDongMoHinh < 0 || truocDongMoHinh >= hoaDon.cacDong().size()
                    || !Objects.equals(hoaDon.cacDong().get(truocDongMoHinh).loaiMatHang(),
                            hoaDon.cacDong().get(dongMoHinh).loaiMatHang());
            cmpThuNganDanhSachVienPhiChiTiet.setRowHeight(dongHienThi, dauTien ? 38 : 24);
        }
    }

    // Xử lý collect thanh toán
    public void xuLyThuNganDanhSachVienPhiThuTien() {
        if (thanhToanDangCho || cmpThuNganDanhSachVienPhiPhieuThu != null && cmpThuNganDanhSachVienPhiPhieuThu.getSelectedIndex()>=0) return;
        int dong = cmpThuNganDanhSachVienPhiHoaDon.getSelectedRow();
        if (dong < 0) {
            showMessage("Vui lòng chọn một phiếu thu từ danh sách để thực hiện thu tiền!",
                    "Chưa Chọn Hóa Đơn", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String ma = (String) hoaDonMoHinhBang.getValueAt(dong, 1);
        String ten = (String) hoaDonMoHinhBang.getValueAt(dong, 3);
        String chuaThanhToanChuoi = (String) hoaDonMoHinhBang.getValueAt(dong, 10);

        if (chuaChacChanThanhToan == null && ("0 VNĐ".equals(chuaThanhToanChuoi) || "0".equals(chuaThanhToanChuoi))) {
            showMessage("Hóa đơn " + ma + " của bệnh nhân " + ten + " đã được thanh toán đầy đủ!",
                    "Thông Báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        if (cacDichVuThanhVien == null || cacDichVuThanhVien.recordPayment() == null) {
            showMessage("Chưa kết nối nghiệp vụ lưu phiếu thu. Hệ thống chưa ghi nhận thanh toán.",
                    "Chưa kết nối thu ngân", JOptionPane.ERROR_MESSAGE);
            return;
        }

        PhanQuyenNguCanh phanQuyenNguCanh = currentAuthorizationContext();
        KiemToanTacNhanNguCanh kiemToanNguCanh = currentAuditActorContext();
        if (phanQuyenNguCanh == null) {
            showMessage("Phiên làm việc không hợp lệ hoặc đã hết hạn.", "Lỗi Xác Thực", JOptionPane.ERROR_MESSAGE);
            return;
        }

        HoaDonDTO hienTaiHoaDon = dong < daHienThiCacHoaDon.size() ? daHienThiCacHoaDon.get(dong) : null;
        int maHoaDon = hienTaiHoaDon != null ? hienTaiHoaDon.id() : 0;
        if (hienTaiHoaDon == null || maHoaDon <= 0) return;
        RecordThanhToanCommand thanhToanLenh;
        if (chuaChacChanThanhToan != null) {
            if (chuaChacChanThanhToan.idHoaDon() != maHoaDon
                    || chuaChacChanThanhToan.nguCanhPhanQuyen().idNhanVien() != phanQuyenNguCanh.idNhanVien()
                    || chuaChacChanThanhToan.nguCanhPhanQuyen().idCoSo() != phanQuyenNguCanh.idCoSo()) {
                showMessage("Có giao dịch chưa xác định kết quả. Vui lòng kiểm tra lịch sử phiếu thu của hóa đơn trước đó.",
                        "Kiểm tra giao dịch", JOptionPane.WARNING_MESSAGE);
                return;
            }
            thanhToanLenh = new RecordThanhToanCommand(maHoaDon, chuaChacChanThanhToan.soTien(),
                    chuaChacChanThanhToan.phuongThucThanhToan(), chuaChacChanThanhToan.ngayDenHanNo(), chuaChacChanThanhToan.ghiChu(),
                    phanQuyenNguCanh, kiemToanNguCanh, chuaChacChanThanhToan.idYeuCau());
        } else {
            BigDecimal soTienDaNhap = requestPaymentAmount(hienTaiHoaDon.soTienConLai());
            if (soTienDaNhap == null) return;
            thanhToanLenh = new RecordThanhToanCommand(maHoaDon, soTienDaNhap,
                    (PhuongThucThanhToan)cmpThuNganDanhSachVienPhiToanPhuongThuc.getSelectedItem(), null, txtThuNganDanhSachVienPhiToanGhiChu.getText().trim(), phanQuyenNguCanh, kiemToanNguCanh);
        }
        final BigDecimal soTienToThanhToan = thanhToanLenh.soTien();
        final long thanhToanMocThoiGian = khungHienThiPhienMocThoiGian.get();
        chuaChacChanThanhToan = thanhToanLenh;
        thanhToanDangCho = true;
        btnThuNganDanhSachVienPhiThu.setEnabled(false);

        SwingWorker<KetQua<RecordThanhToanBienNhan>, Void> tacVuNen = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected KetQua<RecordThanhToanBienNhan> doInBackground() {
                return cacDichVuThanhVien.recordPayment().handle(thanhToanLenh);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    if (isCancelled()) return;
                    KetQua<RecordThanhToanBienNhan> ketQua = get();
                    if (ketQua != null && ketQua.isSuccess()) {
                        chuaChacChanThanhToan = null;
                        if (thanhToanMocThoiGian != khungHienThiPhienMocThoiGian.get()) return;
                        RecordThanhToanBienNhan phieuThu = ketQua.getValue().orElse(null);
                        applyReceiptToDisplayedInvoice(dong, hienTaiHoaDon, phieuThu, soTienToThanhToan, thanhToanLenh);
                        updateSummaryCounters();
                        String daChonBoLoc = cmpThuNganDanhSachVienPhiBoLocTrangThai != null ? (String) cmpThuNganDanhSachVienPhiBoLocTrangThai.getSelectedItem() : null;
                        if ("Chưa thanh toán".equals(daChonBoLoc)) {
                            locThuNganDanhSachVienPhiTheoBoLoc();
                        }
                        showMessage("Thu tiền thành công cho hóa đơn: " + ma, "Thành Công", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        if (ketQua != null && !ketQua.getErrorCode().orElse("").startsWith("TRANSACTION")) {
                            chuaChacChanThanhToan = null;
                        }
                        if (thanhToanMocThoiGian != khungHienThiPhienMocThoiGian.get()) return;
                        String loiThongBao = ketQua != null && ketQua.getError().isPresent()
                                ? ketQua.getError().get().thongDiep()
                                : "Thu tiền thất bại.";
                        showMessage(loiThongBao, "Lỗi Thu Viện Phí", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (InterruptedException ex) {
                    MayTinhTacVuNenChanDoanLoi.restoreInterruptStatus();
                } catch (CancellationException ex) {
                    // Normal worker cancellation
                } catch (ExecutionException ex) {
                    showMessage("Lỗi hệ thống khi thu tiền: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                } finally {
                    thanhToanDangCho = false;
                    createThuNganDanhSachVienPhiPhieuThanhToanMoi();
                    refreshData();
                }
            }
        };

        // A refresh may cancel reads, but must never interrupt a payment commit.
        tacVuNen.execute();
    }

    // Áp dụng phiếu thu đến displayed hóa đơn
    private void applyReceiptToDisplayedInvoice(int row, HoaDonDTO fallbackInvoice,
                                                RecordThanhToanBienNhan receipt, BigDecimal amountPaidThisTime, RecordThanhToanCommand command) {
        row = -1;
        if (fallbackInvoice != null) {
            for (int i = 0; i < daHienThiCacHoaDon.size(); i++) {
                if (daHienThiCacHoaDon.get(i).id() == fallbackInvoice.id()) { row = i; break; }
            }
        }
        HoaDonDTO dich = row >= 0 ? daHienThiCacHoaDon.get(row) : fallbackInvoice;
        if (dich != null) {
            BigDecimal keTiepDaTra = receipt != null && receipt.tongSoTienDaThanhToan() != null
                    ? receipt.tongSoTienDaThanhToan()
                    : safeMoney(dich.soTienDaThanhToan()).add(safeMoney(amountPaidThisTime));
            BigDecimal keTiepConLai = receipt != null && receipt.noConLai() != null
                    ? receipt.noConLai()
                    : safeMoney(dich.soTienBenhNhanDaTra()).subtract(keTiepDaTra).max(BigDecimal.ZERO);
            TrangThaiHoaDon trangThaiKeTiep = receipt != null && receipt.trangThaiHoaDon() != null
                    ? receipt.trangThaiHoaDon()
                    : (keTiepConLai.signum() == 0 ? TrangThaiHoaDon.DA_THANH_TOAN : TrangThaiHoaDon.THANH_TOAN_MOT_PHAN);

            List<BienNhanDTO> keTiepCacPhieuThu = new ArrayList<>(dich.cacPhieuThu() != null ? dich.cacPhieuThu() : List.of());
            if (receipt != null && receipt.idPhieuThu() > 0
                    && keTiepCacPhieuThu.stream().noneMatch(item -> item.id() == receipt.idPhieuThu())) {
                keTiepCacPhieuThu.add(new BienNhanDTO(
                        receipt.idPhieuThu(),
                        dich.id(),
                        safeMoney(receipt.soTienThanhToanLanNay()),
                        receipt.thoiDiemThanhToan(),
                        command.phuongThucThanhToan(), command.nguCanhPhanQuyen().idNhanVien(), command.ghiChu()
                ));
            }
            HoaDonDTO updated = new HoaDonDTO(
                    dich.id(), dich.soHoaDon(), dich.idLuotKham(), dich.idBenhNhan(), dich.idCoSo(),
                    dich.ngayHoaDon(), dich.tongSoTien(), dich.soTienBaoHiemDaTra(),
                    dich.soTienTamUng(), dich.soTienGiamGia(), dich.phanTramGiamGia(),
                    dich.lyDoGiamGia(), dich.soTienBenhNhanDaTra(), keTiepDaTra, keTiepConLai,
                    trangThaiKeTiep, dich.ghiChu(), dich.cacDong(), List.copyOf(keTiepCacPhieuThu),
                    dich.soTienGiamGiaDichVu(), dich.soTienHoanTien(),
                    keTiepDaTra.subtract(safeMoney(dich.soTienBenhNhanDaTra())).max(BigDecimal.ZERO),
                    dich.cacKhoanHoanTien()
            );
            if (row >= 0 && row < daHienThiCacHoaDon.size()) {
                daHienThiCacHoaDon.set(row, updated);
            }
            for (int i = 0; i < hienTaiCacHoaDon.size(); i++) {
                if (hienTaiCacHoaDon.get(i).id() == updated.id()) {
                    hienTaiCacHoaDon.set(i, updated);
                    break;
                }
            }
            if (row >= 0 && row < hoaDonMoHinhBang.getRowCount()) {
                hoaDonMoHinhBang.setValueAt(dinhDangTienTe.format(keTiepDaTra), row, 9);
                hoaDonMoHinhBang.setValueAt(dinhDangTienTe.format(keTiepConLai), row, 10);
                hoaDonMoHinhBang.setValueAt(formatStatus(trangThaiKeTiep), row, 11);
            }
        } else if (row >= 0 && row < hoaDonMoHinhBang.getRowCount()) {
            hoaDonMoHinhBang.setValueAt(hoaDonMoHinhBang.getValueAt(row, 8), row, 9);
            hoaDonMoHinhBang.setValueAt("0 VNĐ", row, 10);
            hoaDonMoHinhBang.setValueAt("Đã thanh toán", row, 11);
        }
    }

    // Lấy nút hoàn tiền
    public JButton getBtnRefund() { return btnThuNganDanhSachVienPhiHoanTien; }

    /** Chi hoàn tiền thừa cho bệnh nhân qua `RecordHoanTraHandler` và tạo chứng từ `PhieuHoanTra`. */
    public void xuLyThuNganDanhSachVienPhiHoanTien() {
        if (thanhToanDangCho) return;
        if (cacDichVuThanhVien == null || cacDichVuThanhVien.recordRefund() == null) {
            showMessage("Chức năng chi hoàn tiền chưa được cấu hình.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int dong = cmpThuNganDanhSachVienPhiHoaDon.getSelectedRow();
        if (dong < 0) {
            showMessage("Vui lòng chọn một hóa đơn để chi hoàn tiền!", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        HoaDonDTO hienTaiHoaDon = dong < daHienThiCacHoaDon.size() ? daHienThiCacHoaDon.get(dong) : null;
        if (hienTaiHoaDon == null || hienTaiHoaDon.id() <= 0) return;
        BigDecimal dangChoHoanTra = safeMoney(hienTaiHoaDon.soTienChoHoan());
        if (dangChoHoanTra.signum() <= 0) {
            showMessage("Hóa đơn này không có khoản tiền dư cần hoàn trả.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        PhanQuyenNguCanh phanQuyenNguCanh = currentAuthorizationContext();
        KiemToanTacNhanNguCanh kiemToanNguCanh = currentAuditActorContext();
        if (phanQuyenNguCanh == null) {
            showMessage("Phiên làm việc không hợp lệ hoặc đã hết hạn.", "Lỗi Xác Thực", JOptionPane.ERROR_MESSAGE);
            return;
        }

        BigDecimal soTienToHoanTra = dangChoHoanTra;
        if (txtThuNganDanhSachVienPhiSoTienToan != null && !txtThuNganDanhSachVienPhiSoTienToan.getText().trim().isEmpty()) {
            try {
                BigDecimal typed = new BigDecimal(txtThuNganDanhSachVienPhiSoTienToan.getText().trim());
                if (typed.signum() <= 0 || typed.compareTo(dangChoHoanTra) > 0 || typed.stripTrailingZeros().scale() > 2) {
                    throw new NumberFormatException();
                }
                soTienToHoanTra = typed;
            } catch (NumberFormatException ex) {
                showMessage("Số tiền hoàn không hợp lệ hoặc vượt quá số tiền cần hoàn.", "Kiểm tra số tiền", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }
        String lyDo = txtThuNganDanhSachVienPhiToanGhiChu != null && !txtThuNganDanhSachVienPhiToanGhiChu.getText().trim().isEmpty()
                ? txtThuNganDanhSachVienPhiToanGhiChu.getText().trim()
                : "Hoàn tiền chênh lệch đối tượng/dịch vụ";
        PhuongThucThanhToan phuongThuc = cmpThuNganDanhSachVienPhiToanPhuongThuc != null && cmpThuNganDanhSachVienPhiToanPhuongThuc.getSelectedItem() instanceof PhuongThucThanhToan m
                ? m
                : PhuongThucThanhToan.TIEN_MAT;

        RecordHoanTraCommand hoanTraLenh = new RecordHoanTraCommand(
                hienTaiHoaDon.id(), soTienToHoanTra, phuongThuc, lyDo, phanQuyenNguCanh, kiemToanNguCanh);
        final long hoanTraMocThoiGian = khungHienThiPhienMocThoiGian.get();
        thanhToanDangCho = true;
        if (btnThuNganDanhSachVienPhiThu != null) btnThuNganDanhSachVienPhiThu.setEnabled(false);
        if (btnThuNganDanhSachVienPhiHoanTien != null) btnThuNganDanhSachVienPhiHoanTien.setEnabled(false);

        SwingWorker<KetQua<RecordHoanTraBienNhan>, Void> tacVuNen = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected KetQua<RecordHoanTraBienNhan> doInBackground() {
                return cacDichVuThanhVien.recordRefund().handle(hoanTraLenh);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    if (isCancelled()) return;
                    KetQua<RecordHoanTraBienNhan> ketQua = get();
                    if (ketQua != null && ketQua.isSuccess()) {
                        if (hoanTraMocThoiGian != khungHienThiPhienMocThoiGian.get()) return;
                        RecordHoanTraBienNhan phieuThu = ketQua.getValue().orElse(null);
                        applyRefundToDisplayedInvoice(dong, hienTaiHoaDon, phieuThu, hoanTraLenh);
                        loadThuNganDanhSachVienPhiChiTietHoaDonDaChon();
                        updateSummaryCounters();
                        showMessage("Đã chi hoàn trả " + dinhDangTienTe.format(hoanTraLenh.soTien())
                                + " cho hóa đơn: " + hienTaiHoaDon.soHoaDon(), "Hoàn Tiền Thành Công", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        if (hoanTraMocThoiGian != khungHienThiPhienMocThoiGian.get()) return;
                        String loiThongBao = ketQua != null && ketQua.getError().isPresent()
                                ? ketQua.getError().get().thongDiep()
                                : "Chi hoàn tiền thất bại.";
                        showMessage(loiThongBao, "Lỗi Hoàn Tiền", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (InterruptedException ex) {
                    MayTinhTacVuNenChanDoanLoi.restoreInterruptStatus();
                } catch (CancellationException ex) {
                    // Normal cancellation
                } catch (ExecutionException ex) {
                    showMessage("Lỗi hệ thống khi hoàn tiền: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                } finally {
                    thanhToanDangCho = false;
                    tacVuDangChay.remove(this);
                    createThuNganDanhSachVienPhiPhieuThanhToanMoi();
                }
            }
        };
        tacVuDangChay.add(tacVuNen);
        tacVuNen.execute();
    }

    // Áp dụng hoàn tiền đến displayed hóa đơn
    private void applyRefundToDisplayedInvoice(int selectedRow, HoaDonDTO fallbackInvoice,
                                               RecordHoanTraBienNhan receipt, RecordHoanTraCommand command) {
        int dong = selectedRow;
        if (fallbackInvoice != null && (dong < 0 || dong >= daHienThiCacHoaDon.size()
                || daHienThiCacHoaDon.get(dong).id() != fallbackInvoice.id())) {
            dong = -1;
            for (int i = 0; i < daHienThiCacHoaDon.size(); i++) {
                if (daHienThiCacHoaDon.get(i).id() == fallbackInvoice.id()) { dong = i; break; }
            }
        }
        HoaDonDTO dich = dong >= 0 ? daHienThiCacHoaDon.get(dong) : fallbackInvoice;
        if (dich == null) return;

        BigDecimal keTiepDaTra = receipt != null && receipt.soTienThucThu() != null
                ? receipt.soTienThucThu()
                : safeMoney(dich.soTienDaThanhToan()).subtract(safeMoney(command.soTien())).max(BigDecimal.ZERO);
        BigDecimal keTiepDaHoanTra = receipt != null && receipt.tongSoTienDaHoan() != null
                ? receipt.tongSoTienDaHoan()
                : safeMoney(dich.soTienHoanTien()).add(safeMoney(command.soTien()));
        BigDecimal keTiepDangCho = receipt != null && receipt.soTienChoHoan() != null
                ? receipt.soTienChoHoan()
                : keTiepDaTra.subtract(safeMoney(dich.soTienBenhNhanDaTra())).max(BigDecimal.ZERO);
        BigDecimal keTiepConLai = receipt != null && receipt.soTienConLai() != null
                ? receipt.soTienConLai()
                : safeMoney(dich.soTienBenhNhanDaTra()).subtract(keTiepDaTra).max(BigDecimal.ZERO);
        TrangThaiHoaDon trangThaiKeTiep = receipt != null && receipt.trangThaiHoaDon() != null
                ? receipt.trangThaiHoaDon()
                : dich.trangThai();

        List<BienNhanHoanTraDTO> keTiepCacPhieuHoanTra = new ArrayList<>(dich.cacKhoanHoanTien() != null ? dich.cacKhoanHoanTien() : List.of());
        if (receipt != null && receipt.idHoanTien() > 0
                && keTiepCacPhieuHoanTra.stream().noneMatch(item -> item.id() == receipt.idHoanTien())) {
            keTiepCacPhieuHoanTra.add(new BienNhanHoanTraDTO(
                    receipt.idHoanTien(),
                    dich.id(),
                    safeMoney(receipt.soTienDaHoan()),
                    receipt.thoiDiemHoanTien(),
                    command.phuongThucThanhToan(),
                    command.nguCanhPhanQuyen().idNhanVien(),
                    command.lyDo()
            ));
        }
        HoaDonDTO updated = new HoaDonDTO(
                dich.id(), dich.soHoaDon(), dich.idLuotKham(), dich.idBenhNhan(), dich.idCoSo(),
                dich.ngayHoaDon(), dich.tongSoTien(), dich.soTienBaoHiemDaTra(),
                dich.soTienTamUng(), dich.soTienGiamGia(), dich.phanTramGiamGia(),
                dich.lyDoGiamGia(), dich.soTienBenhNhanDaTra(), keTiepDaTra, keTiepConLai,
                trangThaiKeTiep, dich.ghiChu(), dich.cacDong(), dich.cacPhieuThu(),
                dich.soTienGiamGiaDichVu(), keTiepDaHoanTra, keTiepDangCho, List.copyOf(keTiepCacPhieuHoanTra)
        );
        if (dong >= 0 && dong < daHienThiCacHoaDon.size()) {
            daHienThiCacHoaDon.set(dong, updated);
        }
        for (int i = 0; i < hienTaiCacHoaDon.size(); i++) {
            if (hienTaiCacHoaDon.get(i).id() == updated.id()) {
                hienTaiCacHoaDon.set(i, updated);
                break;
            }
        }
        if (dong >= 0 && dong < hoaDonMoHinhBang.getRowCount()) {
            hoaDonMoHinhBang.setValueAt(dinhDangTienTe.format(keTiepDaTra), dong, 9);
            hoaDonMoHinhBang.setValueAt(dinhDangTienTe.format(keTiepConLai), dong, 10);
            hoaDonMoHinhBang.setValueAt(formatStatus(trangThaiKeTiep), dong, 11);
        }
    }

    // Xử lý request thanh toán số tiền
    protected BigDecimal requestPaymentAmount(BigDecimal remaining) {
        if (txtThuNganDanhSachVienPhiSoTienToan != null) {
            try {
                BigDecimal soTien=new BigDecimal(txtThuNganDanhSachVienPhiSoTienToan.getText().trim());
                if(soTien.signum()<=0||soTien.compareTo(remaining)>0||soTien.stripTrailingZeros().scale()>2)throw new NumberFormatException();
                return soTien;
            }catch(NumberFormatException ex){showMessage("Số tiền không hợp lệ hoặc vượt quá số còn nợ.","Kiểm tra số tiền",JOptionPane.WARNING_MESSAGE);return null;}
        }
        if (!isModalDialogAllowed()) return remaining;
        String dauVao = JOptionPane.showInputDialog(this,
                "Số tiền thu lần này (VNĐ), tối đa " + dinhDangTienTe.format(remaining)
                        + "\nNhập số, không dùng dấu phân cách hàng nghìn:", remaining.toPlainString());
        if (dauVao == null) return null;
        try {
            BigDecimal soTien = new BigDecimal(dauVao.trim());
            if (soTien.signum() <= 0 || soTien.compareTo(remaining) > 0
                    || soTien.stripTrailingZeros().scale() > 2) throw new NumberFormatException();
            int daXacNhan = JOptionPane.showConfirmDialog(this,
                    "Xác nhận thu " + dinhDangTienTe.format(soTien) + "?", "Thu viện phí", JOptionPane.YES_NO_OPTION);
            return daXacNhan == JOptionPane.YES_OPTION ? soTien : null;
        } catch (NumberFormatException ex) {
            showMessage("Số tiền không hợp lệ hoặc vượt quá số còn nợ.", "Kiểm tra số tiền", JOptionPane.WARNING_MESSAGE);
            return null;
        }
    }

    // Hiển thị phiếu thu lịch sử
    private void openThuNganDanhSachVienPhiLichSuPhieuThu() {
        InPhieuVienPhi.showReceiptHistory(this, createReceiptListPanel());
    }

    // Hiển thị menu chọn mẫu in viện phí (đầy đủ 01/KCCB hoặc riêng phiếu thuốc)
    private void openThuNganDanhSachVienPhiPhieuThanhToan() {
        if (!PhanQuyenDesktop.coQuyenToanCoSo(currentAuthorizationContext(), "VIEN_PHI", HanhDongQuyen.IN_BIEN_NHAN)) {
            showMessage("Tài khoản không có quyền in biên nhận.", "Phân quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        HoaDonDTO hoaDon = selectedInvoice();
        if (hoaDon == null) {
            showMessage("Vui lòng chọn một hóa đơn để in.", "Chưa Chọn Hóa Đơn", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (GraphicsEnvironment.isHeadless() || btnThuNganDanhSachVienPhiInPhieu == null || !btnThuNganDanhSachVienPhiInPhieu.isShowing()) {
            InPhieuVienPhi.openBillingSlip(this, hoaDon, cacChiTietLuotKham, benhNhanCacTenTheoMaLuotKham);
            return;
        }
        JPopupMenu pumThuNganDanhSachVienPhiTrong = new JPopupMenu();

        // 1. Phiếu thu tiền (lấy phiếu đang chọn hoặc phiếu thu mới nhất của hóa đơn)
        var phieuThuChon = resolveSelectedOrLatestReceipt();
        JMenuItem mniInPhieuThu = new JMenuItem("Phiếu thu tiền (Biên lai thu tiền)");
        mniInPhieuThu.setFont(UngDungPhongChu.THAN_DAM);
        mniInPhieuThu.setEnabled(phieuThuChon != null);
        if (phieuThuChon == null) {
            mniInPhieuThu.setToolTipText("Hóa đơn này chưa có phiếu thu tiền.");
        } else {
            String nguoiThu = thongTinCacGiaTri.containsKey("Người thu:") ? thongTinCacGiaTri.get("Người thu:").getText() : "";
            mniInPhieuThu.addActionListener(e ->
                    InPhieuVienPhi.openPaymentReceipt(this, hoaDon, phieuThuChon, nguoiThu, cacChiTietLuotKham, benhNhanCacTenTheoMaLuotKham));
        }
        pumThuNganDanhSachVienPhiTrong.add(mniInPhieuThu);

        // 2. Phiếu hoàn tiền (nếu có)
        var phieuHoanChon = resolveSelectedOrLatestRefund();
        JMenuItem mniInPhieuHoan = new JMenuItem("Phiếu hoàn tiền");
        mniInPhieuHoan.setFont(UngDungPhongChu.THAN);
        mniInPhieuHoan.setEnabled(phieuHoanChon != null);
        if (phieuHoanChon == null) {
            mniInPhieuHoan.setToolTipText("Hóa đơn này chưa có phiếu hoàn tiền.");
        } else {
            String nguoiThu = thongTinCacGiaTri.containsKey("Người thu:") ? thongTinCacGiaTri.get("Người thu:").getText() : "";
            mniInPhieuHoan.addActionListener(e ->
                    InPhieuVienPhi.openRefundReceipt(this, hoaDon, phieuHoanChon, nguoiThu, cacChiTietLuotKham, benhNhanCacTenTheoMaLuotKham));
        }
        pumThuNganDanhSachVienPhiTrong.add(mniInPhieuHoan);
        pumThuNganDanhSachVienPhiTrong.addSeparator();

        // 3. Bảng kê chi phí đầy đủ (Mẫu 01/KCCB)
        JMenuItem mniThuNganDanhSachVienPhiBangKeChiPhiDayDu = new JMenuItem("Bảng kê chi phí đầy đủ (Mẫu 01/KCCB)");
        mniThuNganDanhSachVienPhiBangKeChiPhiDayDu.setFont(UngDungPhongChu.THAN);
        mniThuNganDanhSachVienPhiBangKeChiPhiDayDu.addActionListener(e ->
                InPhieuVienPhi.openBillingSlip(this, hoaDon, cacChiTietLuotKham, benhNhanCacTenTheoMaLuotKham));
        pumThuNganDanhSachVienPhiTrong.add(mniThuNganDanhSachVienPhiBangKeChiPhiDayDu);

        // 4. Phiếu thanh toán thuốc
        JMenuItem mniThuNganDanhSachVienPhiPhieuThanhToanThuocRieng = new JMenuItem("Phiếu thanh toán thuốc (riêng phần thuốc)");
        mniThuNganDanhSachVienPhiPhieuThanhToanThuocRieng.setFont(UngDungPhongChu.THAN);
        boolean coCacThuoc = InPhieuVienPhi.hasDrugLines(hoaDon);
        mniThuNganDanhSachVienPhiPhieuThanhToanThuocRieng.setEnabled(coCacThuoc);
        if (!coCacThuoc) {
            mniThuNganDanhSachVienPhiPhieuThanhToanThuocRieng.setToolTipText("Hóa đơn này không có mục thuốc.");
        }
        mniThuNganDanhSachVienPhiPhieuThanhToanThuocRieng.addActionListener(e ->
                InPhieuVienPhi.openDrugPaymentBill(this, hoaDon, cacChiTietLuotKham, benhNhanCacTenTheoMaLuotKham));
        pumThuNganDanhSachVienPhiTrong.add(mniThuNganDanhSachVienPhiPhieuThanhToanThuocRieng);

        pumThuNganDanhSachVienPhiTrong.show(btnThuNganDanhSachVienPhiInPhieu, 0, btnThuNganDanhSachVienPhiInPhieu.getHeight());
    }

    private BienNhanDTO resolveSelectedOrLatestReceipt() {
        if (daChonCacPhieuThu == null || daChonCacPhieuThu.isEmpty()) return null;
        int idx = cmpThuNganDanhSachVienPhiPhieuThu != null ? cmpThuNganDanhSachVienPhiPhieuThu.getSelectedIndex() : -1;
        if (idx >= 0 && idx < daChonCacPhieuThu.size()) return daChonCacPhieuThu.get(idx);
        return daChonCacPhieuThu.get(daChonCacPhieuThu.size() - 1);
    }

    private BienNhanHoanTraDTO resolveSelectedOrLatestRefund() {
        if (daChonCacPhieuHoanTra == null || daChonCacPhieuHoanTra.isEmpty()) return null;
        int idx = cmpThuNganDanhSachVienPhiPhieuThu != null ? cmpThuNganDanhSachVienPhiPhieuThu.getSelectedIndex() : -1;
        int offset = daChonCacPhieuThu != null ? daChonCacPhieuThu.size() : 0;
        if (idx >= offset && (idx - offset) < daChonCacPhieuHoanTra.size()) {
            return daChonCacPhieuHoanTra.get(idx - offset);
        }
        return daChonCacPhieuHoanTra.get(daChonCacPhieuHoanTra.size() - 1);
    }

    // Tải đang chọn hóa đơn chi tiết
    private void loadThuNganDanhSachVienPhiChiTietHoaDonDaChon() {
        chiTietMoHinhBang.setRowCount(0);
        updateSummaryCounters();
        int dong = cmpThuNganDanhSachVienPhiHoaDon.getSelectedRow();
        if (dong < 0 || dong >= daHienThiCacHoaDon.size()) {
            if(cmpThuNganDanhSachVienPhiPhieuThu!=null){dangDienPhieuThu=true;phieuThuMoHinhDanhSach.clear();daChonCacPhieuThu=List.of();daChonCacPhieuHoanTra=List.of();dangDienPhieuThu=false;createThuNganDanhSachVienPhiPhieuThanhToanMoi();}
            for(var lblThuNganDanhSachVienPhiThongTin:thongTinCacGiaTri.values())lblThuNganDanhSachVienPhiThongTin.setText("");if(lblThuNganDanhSachVienPhiBenhNhanTieuDe!=null)lblThuNganDanhSachVienPhiBenhNhanTieuDe.setText("");
            return;
        }

        HoaDonDTO hoaDon = daHienThiCacHoaDon.get(dong);
        if (hoaDon == null) return;
        dangDienPhieuThu=true;phieuThuMoHinhDanhSach.clear();
        daChonCacPhieuThu=hoaDon.cacPhieuThu()==null?List.of():hoaDon.cacPhieuThu();
        daChonCacPhieuHoanTra=hoaDon.cacKhoanHoanTien()==null?List.of():hoaDon.cacKhoanHoanTien();
        for(var phieuThu:daChonCacPhieuThu)phieuThuMoHinhDanhSach.addElement("<html>"+(phieuThu.thoiDiemThanhToan()==null?"":phieuThu.thoiDiemThanhToan().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))+"<br>(+) "+dinhDangTienTe.format(phieuThu.soTien())+"</html>");
        for(var hoanTra:daChonCacPhieuHoanTra)phieuThuMoHinhDanhSach.addElement("<html><font color='#c00000'>"+(hoanTra.thoiDiemHoanTien()==null?"":hoanTra.thoiDiemHoanTien().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))+"<br>(-) "+dinhDangTienTe.format(hoanTra.soTien())+"</font></html>");
        dangDienPhieuThu=false;createThuNganDanhSachVienPhiPhieuThanhToanMoi();
        var info=cacChiTietLuotKham.get(hoaDon.idLuotKham());
        if(info!=null){
            setInfo("Khoa phòng:",info.khoa()+" > "+Objects.toString(info.phong(),""));setInfo("Đối tượng:","BHYT".equals(info.doiTuong())?"BHYT":"Viện phí");setInfo("Trạng thái:",switch(Objects.toString(info.trangThaiLuotKham(),"")){case "DANG_KHAM"->"Đang khám bệnh";case "CHO_KHAM"->"Chờ khám";case "CHO_CLS"->"Chờ CLS";case "HOAN_THANH"->"Hoàn thành";case "DA_HUY"->"Đã hủy";default->Objects.toString(info.trangThaiLuotKham(),"");});
            setInfo("Ngày vào viện:",info.thoiDiemNhapVien()==null?"":info.thoiDiemNhapVien().format(ngayBoDinhDang));setInfo("Ngày ra viện:",info.thoiDiemXuatVien()==null?"":info.thoiDiemXuatVien().format(ngayBoDinhDang));
            setInfo("Số ngày điều trị:",info.thoiDiemNhapVien()==null?"":String.valueOf(Math.max(1,java.time.temporal.ChronoUnit.DAYS.between(info.thoiDiemNhapVien().toLocalDate(),(info.thoiDiemXuatVien()==null?java.time.LocalDateTime.now():info.thoiDiemXuatVien()).toLocalDate())+1)));
            lblThuNganDanhSachVienPhiBenhNhanTieuDe.setText("<html>"+info.tenBenhNhan()+" | "+info.maBenhNhan()+" | "+ageFor(hoaDon.idLuotKham())+" tuổi | "+("M".equals(info.gioiTinh())?"Nam":"F".equals(info.gioiTinh())?"Nữ":"")+"<br>"+Objects.toString(info.diaChi(),"")+" | "+Objects.toString(info.soDienThoai(),"")+"</html>");
        }else{for(String khoa2:thongTinCacGiaTri.keySet())if(!khoa2.equals("Số phiếu:")&&!khoa2.equals("Người thu:"))setInfo(khoa2,"");lblThuNganDanhSachVienPhiBenhNhanTieuDe.setText("");}

        List<HoaDonDongDTO> cacDongChiTiet = hoaDon.cacDong();
        if (cacDongChiTiet != null) {
            int stt = 1;
            for (HoaDonDongDTO dongChiTiet : cacDongChiTiet) {
                if (dongChiTiet == null) continue;
                String dept = resolveDepartment(dongChiTiet.loaiMatHang());
                String uom = resolveUom(dongChiTiet.loaiMatHang());
                String qtyStr = dongChiTiet.soLuong() != null ? dongChiTiet.soLuong().stripTrailingZeros().toPlainString() : "1";
                String giaChuoi = dongChiTiet.donGia() != null ? new DecimalFormat("#,##0.##").format(dongChiTiet.donGia()) : "0";
                String tongChuoi = dongChiTiet.thanhTienDong() != null ? new DecimalFormat("#,##0.##").format(dongChiTiet.thanhTienDong()) : "0";
                String thoBenChiTra = dongChiTiet.loaiBenTra() != null ? dongChiTiet.loaiBenTra().trim().toUpperCase(java.util.Locale.ROOT) : "";
                String dongChiTietDoiTuong = switch (thoBenChiTra) {
                    case "BHYT" -> "BHYT";
                    case "BHYT_DICH_VU" -> "BHYT + DV";
                    case "MIEN_PHI" -> "Miễn phí";
                    case "THU_PHI" -> "Thu phí";
                    default -> "";
                };
                String tyLeChuoi = "MIEN_PHI".equals(thoBenChiTra) ? "0%"
                        : (dongChiTiet.tyLeMucHuong() > 0 ? (100 - dongChiTiet.tyLeMucHuong()) + "%" : "100%");
                BigDecimal tienBenhNhanTra = dongChiTiet.soTienBenhNhan() != null ? dongChiTiet.soTienBenhNhan() : dongChiTiet.thanhTienDong();
                String chuoiTienBenhNhanTra = !thoBenChiTra.isEmpty() && tienBenhNhanTra != null
                        ? new DecimalFormat("#,##0.##").format(tienBenhNhanTra)
                        : (hoaDon.soTienBaoHiemDaTra().signum() == 0 && hoaDon.soTienGiamGia().signum() == 0 && hoaDon.soTienTamUng().signum() == 0 ? tongChuoi : "—");

                chiTietMoHinhBang.addRow(new Object[]{
                        dongChiTiet.moTa() != null ? dongChiTiet.moTa() : "", uom, dongChiTietDoiTuong, qtyStr,
                        giaChuoi, tyLeChuoi, tongChuoi, "", "", chuoiTienBenhNhanTra
                });
            }
        }

        updateDetailRowHeights();
        // Tải thông tin công nợ của bệnh nhân qua SwingWorker
        if (hoaDon.idBenhNhan() > 0) {
            loadThuNganDanhSachVienPhiCongNoBenhNhanDaChon(hoaDon.idBenhNhan());
        }
    }

    // Xác định khoa phòng
    private String resolveDepartment(String itemType) { return AnhXaThongTinVienPhi.resolveDepartment(itemType); }
    // Xác định uom
    private String resolveUom(String itemType) { return AnhXaThongTinVienPhi.resolveUom(itemType); }

    // Tải bệnh nhân công nợ
    public void loadThuNganDanhSachVienPhiCongNoBenhNhanDaChon(int patientId) {
        if (cacDichVuThanhVien == null || cacDichVuThanhVien.patientDebt() == null || patientId <= 0) return;
        PhanQuyenNguCanh auth = currentAuthorizationContext();
        KiemToanTacNhanNguCanh kiemToan = currentAuditActorContext();
        if (auth == null) return;

        SwingWorker<KetQua<List<BenhNhanCongNoDTO>>, Void> tacVuNen = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected KetQua<List<BenhNhanCongNoDTO>> doInBackground() {
                GetBenhNhanCongNoQuery truyVan = new GetBenhNhanCongNoQuery(patientId, auth, kiemToan);
                return cacDichVuThanhVien.patientDebt().handle(truyVan);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    if (isCancelled()) return;
                    KetQua<List<BenhNhanCongNoDTO>> ketQua = get();
                    if (ketQua != null && ketQua.isSuccess()) {
                        moiNhatBenhNhanCacKhoanNo = ketQua.getValue().orElse(List.of());
                    }
                } catch (InterruptedException ex) {
                    MayTinhTacVuNenChanDoanLoi.restoreInterruptStatus();
                } catch (CancellationException ignored) {
                } catch (ExecutionException ignored) {
                } finally {
                    tacVuDangChay.remove(this);
                }
            }
        };

        tacVuDangChay.add(tacVuNen);
        tacVuNen.execute();
    }

    // Cập nhật tóm tắt counters
    private void updateSummaryCounters() {
        int dong = cmpThuNganDanhSachVienPhiHoaDon != null ? cmpThuNganDanhSachVienPhiHoaDon.getSelectedRow() : -1;
        HoaDonDTO hoaDon = dong >= 0 && dong < daHienThiCacHoaDon.size() ? daHienThiCacHoaDon.get(dong) : null;
        lblThuNganDanhSachVienPhiTongTien.setText(formatDesignMoney(hoaDon == null ? null : hoaDon.tongSoTien()));
        lblThuNganDanhSachVienPhiDaThuTien.setText(formatDesignMoney(hoaDon == null ? null : hoaDon.soTienDaThanhToan()));
        lblThuNganDanhSachVienPhiChuaThuTien.setText(formatDesignMoney(hoaDon == null ? null : hoaDon.soTienConLai()));
        lblThuNganDanhSachVienPhiBaoHiemTien.setText(formatDesignMoney(hoaDon == null ? null : hoaDon.soTienBaoHiemDaTra()));
        lblThuNganDanhSachVienPhiTamUngTien.setText(formatDesignMoney(hoaDon == null ? null : hoaDon.soTienTamUng()));
        BigDecimal tongGiamGia = hoaDon == null
                ? BigDecimal.ZERO
                : safeMoney(hoaDon.soTienGiamGia()).add(safeMoney(hoaDon.soTienGiamGiaDichVu()));
        lblThuNganDanhSachVienPhiGiamGiaTien.setText(formatDesignMoney(tongGiamGia));
        lblThuNganDanhSachVienPhiBenhNhanTien.setText(formatDesignMoney(hoaDon == null ? null : hoaDon.soTienBenhNhanDaTra()));
        if (lblThuNganDanhSachVienPhiHoanTienTongHop != null) {
            BigDecimal dangChoHoanTra = hoaDon == null ? BigDecimal.ZERO : safeMoney(hoaDon.soTienChoHoan());
            BigDecimal refunded = hoaDon == null ? BigDecimal.ZERO : safeMoney(hoaDon.soTienHoanTien());
            if (dangChoHoanTra.signum() > 0) {
                lblThuNganDanhSachVienPhiHoanTienTongHop.setText("Cần hoàn: " + formatDesignMoney(dangChoHoanTra));
            } else {
                lblThuNganDanhSachVienPhiHoanTienTongHop.setText(formatDesignMoney(refunded));
            }
        }
        long coBaoHiem = daHienThiCacHoaDon.stream().filter(i -> i.soTienBaoHiemDaTra() != null && i.soTienBaoHiemDaTra().signum() > 0).count();
        if (lblThuNganDanhSachVienPhiKhoang != null) {
            String tuVanBan = boLocTuNgay.format(NGAN_NGAY_DINH_DANG);
            String toVanBan = boLocDenNgay.format(NGAN_NGAY_DINH_DANG);
            lblThuNganDanhSachVienPhiKhoang.setText(tuVanBan + " >> " + toVanBan + " - BH(" + coBaoHiem + ") VP(" + (daHienThiCacHoaDon.size()-coBaoHiem) + ")");
        }
    }

    // Định dạng design tiền
    private String formatDesignMoney(BigDecimal amount) {
        return new DecimalFormat("#,##0'đ'").format(amount == null ? BigDecimal.ZERO : amount);
    }

    // Xử lý sự kiện tìm kiếm triggered
    private void findThuNganDanhSachVienPhiTheoTuKhoa() {
        String keyword = txtThuNganDanhSachVienPhiTimKiem != null ? txtThuNganDanhSachVienPhiTimKiem.getText().trim() : "";
        if (!keyword.isEmpty()) {
            try {
                int maLuotKhamHoacBenhNhan = Integer.parseInt(keyword);
                loadInvoiceByVisit(maLuotKhamHoacBenhNhan);
                return;
            } catch (NumberFormatException ignored) {
            }
        }
        locThuNganDanhSachVienPhiTheoBoLoc();
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void locThuNganDanhSachVienPhiTheoBoLoc() {
        String daChonBoLoc = cmpThuNganDanhSachVienPhiBoLocTrangThai != null ? (String) cmpThuNganDanhSachVienPhiBoLocTrangThai.getSelectedItem() : "Tất cả hóa đơn";
        boolean hienThiCoBaoHiem = chkThuNganDanhSachVienPhiCoBaoHiemBoLoc == null || chkThuNganDanhSachVienPhiCoBaoHiemBoLoc.isSelected();
        boolean hienThiPhi = chkThuNganDanhSachVienPhiPhiBoLoc == null || chkThuNganDanhSachVienPhiPhiBoLoc.isSelected();
        boolean hienThiNgoaiTru = chkThuNganDanhSachVienPhiNgoaiTruBoLoc == null || chkThuNganDanhSachVienPhiNgoaiTruBoLoc.isSelected();
        boolean hienThiNoiTru = chkThuNganDanhSachVienPhiNoiTruBoLoc == null || chkThuNganDanhSachVienPhiNoiTruBoLoc.isSelected();
        String daChonBanGhi = (cmpThuNganDanhSachVienPhiBanGhiBoLoc != null && cmpThuNganDanhSachVienPhiBanGhiBoLoc.getSelectedIndex() > 0)
                ? (String) cmpThuNganDanhSachVienPhiBanGhiBoLoc.getSelectedItem() : null;

        List<HoaDonDTO> filtered = new ArrayList<>();
        for (HoaDonDTO inv : hienTaiCacHoaDon) {
            if (inv == null) continue;
            String vanBanTrangThai = formatStatus(inv.trangThai());
            if ("Chưa thanh toán".equals(daChonBoLoc)) {
                boolean chuaThanhToan = "Chưa thanh toán".equals(vanBanTrangThai)
                        || "Thanh toán một phần".equals(vanBanTrangThai)
                        || (inv.soTienConLai() != null && inv.soTienConLai().signum() > 0);
                if (!chuaThanhToan || inv.trangThai() == TrangThaiHoaDon.DA_HUY) continue;
            } else if ("Thanh toán một phần".equals(daChonBoLoc)) {
                if (inv.trangThai() != TrangThaiHoaDon.THANH_TOAN_MOT_PHAN) continue;
            } else if ("Đã thanh toán".equals(daChonBoLoc)) {
                boolean dayDuDaTra = inv.trangThai() == TrangThaiHoaDon.DA_THANH_TOAN
                        && (inv.soTienConLai() == null || inv.soTienConLai().signum() <= 0);
                if (!dayDuDaTra) continue;
            } else if ("Có hoàn trả".equals(daChonBoLoc)) {
                boolean coHoanTra = (inv.soTienHoanTien() != null && inv.soTienHoanTien().signum() > 0)
                        || (inv.cacKhoanHoanTien() != null && !inv.cacKhoanHoanTien().isEmpty());
                if (!coHoanTra) continue;
            } else if ("Đã hủy".equals(daChonBoLoc)) {
                if (inv.trangThai() != TrangThaiHoaDon.DA_HUY) continue;
            } else if ("Miễn giảm / BHYT".equals(daChonBoLoc)
                    && (inv.soTienBaoHiemDaTra() == null || inv.soTienBaoHiemDaTra().compareTo(BigDecimal.ZERO) <= 0)) {
                continue;
            }

            var info = cacChiTietLuotKham.get(inv.idLuotKham());
            boolean laCoBaoHiem = (inv.soTienBaoHiemDaTra() != null && inv.soTienBaoHiemDaTra().compareTo(BigDecimal.ZERO) > 0)
                    || (info != null && "BHYT".equalsIgnoreCase(info.doiTuong()));
            if ((laCoBaoHiem && !hienThiCoBaoHiem) || (!laCoBaoHiem && !hienThiPhi)) {
                continue;
            }

            if (info != null && info.dieuTri() != null && !info.dieuTri().isBlank()) {
                boolean laNoiTru = "NOI_TRU".equalsIgnoreCase(info.dieuTri().trim());
                if ((laNoiTru && !hienThiNoiTru) || (!laNoiTru && !hienThiNgoaiTru)) {
                    continue;
                }
            }

            if (daChonBanGhi != null && (info == null || !daChonBanGhi.equals(info.loaiDangKy()))) {
                continue;
            }
            filtered.add(inv);
        }
        renderInvoices(filtered);
    }

    // Hiển thị danh sách hóa đơn
    private void renderInvoices(List<HoaDonDTO> invoices) {
        var truoc = selectedInvoice();
        cmpThuNganDanhSachVienPhiHoaDon.clearSelection();
        daHienThiTatCaHoaDon.clear();
        if (invoices != null) for (HoaDonDTO hoaDon : invoices) if (hoaDon != null) {
            String keyword=txtThuNganDanhSachVienPhiTimKiem==null?"":txtThuNganDanhSachVienPhiTimKiem.getText().trim().toLowerCase(java.util.Locale.ROOT);
            String ten=benhNhanCacTenTheoMaLuotKham.getOrDefault(hoaDon.idLuotKham(),"");
            var info=cacChiTietLuotKham.get(hoaDon.idLuotKham());
            if (!daChonKhoaBoLoc.isEmpty()
                    && (info == null || !daChonKhoaBoLoc.equals(info.khoa()))) continue;
            if(info!=null&&cmpThuNganDanhSachVienPhiNgayBoLoc!=null&&cmpThuNganDanhSachVienPhiNgayBoLoc.getSelectedIndex()==1&&
                    (info.thoiDiemXuatVien()==null||!info.thoiDiemXuatVien().toLocalDate().equals(LocalDate.now())))continue;
            if(chkThuNganDanhSachVienPhiCoBaoHiemBoLoc!=null){
                boolean coBaoHiem=info!=null ? "BHYT".equals(info.doiTuong()) : hoaDon.soTienBaoHiemDaTra().signum()>0;
                if(coBaoHiem&&!chkThuNganDanhSachVienPhiCoBaoHiemBoLoc.isSelected()||!coBaoHiem&&!chkThuNganDanhSachVienPhiPhiBoLoc.isSelected())continue;
                if(info!=null){
                    if("NOI_TRU".equals(info.dieuTri())&&!chkThuNganDanhSachVienPhiNoiTruBoLoc.isSelected()||!"NOI_TRU".equals(info.dieuTri())&&!chkThuNganDanhSachVienPhiNgoaiTruBoLoc.isSelected())continue;
                    if(cmpThuNganDanhSachVienPhiBanGhiBoLoc.getSelectedIndex()>0&&!Objects.equals(cmpThuNganDanhSachVienPhiBanGhiBoLoc.getSelectedItem(),info.loaiDangKy()))continue;
                }
            }
            if(keyword.isEmpty()||(ten+" "+hoaDon.idBenhNhan()+" "+hoaDon.idLuotKham()+" "+(info==null?"":info.maBenhNhan())).toLowerCase(java.util.Locale.ROOT).contains(keyword))daHienThiTatCaHoaDon.add(hoaDon);
        }

        if (lblThuNganDanhSachVienPhiHangDoiBoLocTieuDe != null) {
            String hoatDong = cmpThuNganDanhSachVienPhiBoLocTrangThai != null && cmpThuNganDanhSachVienPhiBoLocTrangThai.getSelectedItem() != null
                    ? String.valueOf(cmpThuNganDanhSachVienPhiBoLocTrangThai.getSelectedItem())
                    : "Tất cả hóa đơn";
            String tieuDeNgan = switch (hoatDong) {
                case "Chưa thanh toán" -> "Chờ thu";
                case "Thanh toán một phần" -> "Thu 1 phần";
                case "Đã thanh toán" -> "Đã thu xong";
                case "Có hoàn trả" -> "Có hoàn trả";
                case "Đã hủy" -> "Đã hủy";
                default -> "Tất cả hóa đơn";
            };
            lblThuNganDanhSachVienPhiHangDoiBoLocTieuDe.setText(tieuDeNgan + " (" + daHienThiTatCaHoaDon.size() + ")");
        }

        thanhPhanTrangHoaDon.update(thanhPhanTrangHoaDon.getPageIndex(), thanhPhanTrangHoaDon.getPageSize(), daHienThiTatCaHoaDon.size());
        renderCurrentInvoicePage(truoc);
    }

    private void renderCurrentInvoicePage(HoaDonDTO truoc) {
        daHienThiCacHoaDon.clear();
        daHienThiCacHoaDon.addAll(vn.clinicmanagement.desktop.core.components.ThanhPhanTrang.slice(
                daHienThiTatCaHoaDon, thanhPhanTrangHoaDon.getPageIndex(), thanhPhanTrangHoaDon.getPageSize()));
        hoaDonMoHinhBang.setRowCount(0);
        chiTietMoHinhBang.setRowCount(0);

        if (daHienThiCacHoaDon.isEmpty()) {
            updateSummaryCounters();
            return;
        }

        int stt = thanhPhanTrangHoaDon.getOffset() + 1;
        for (HoaDonDTO inv : List.copyOf(daHienThiCacHoaDon)) {
            if (inv == null) continue;
            String ngayChuoi = inv.ngayHoaDon() != null ? inv.ngayHoaDon().format(ngayBoDinhDang) : "";
            String doiTuong = (inv.soTienBaoHiemDaTra() != null && inv.soTienBaoHiemDaTra().compareTo(BigDecimal.ZERO) > 0)
                    ? "BHYT" : "Viện Phí";
            String tongChuoi = inv.tongSoTien() != null ? dinhDangTienTe.format(inv.tongSoTien()) : "0 VNĐ";
            String bhytStr = inv.soTienBaoHiemDaTra() != null ? dinhDangTienTe.format(inv.soTienBaoHiemDaTra()) : "0 VNĐ";
            String copayStr = inv.soTienBenhNhanDaTra() != null ? dinhDangTienTe.format(inv.soTienBenhNhanDaTra()) : "0 VNĐ";
            String paidStr = inv.soTienDaThanhToan() != null ? dinhDangTienTe.format(inv.soTienDaThanhToan()) : "0 VNĐ";
            String congNoChuoi = inv.soTienConLai() != null ? dinhDangTienTe.format(inv.soTienConLai()) : "0 VNĐ";
            String trangThaiChuoi = formatStatus(inv.trangThai());

            String benhNhanHienThi = benhNhanCacTenTheoMaLuotKham.getOrDefault(
                    inv.idLuotKham(), "Bệnh nhân " + inv.idBenhNhan());
            hoaDonMoHinhBang.addRow(new Object[]{
                    String.valueOf(stt++),
                    inv.soHoaDon() != null ? inv.soHoaDon() : "",
                    String.valueOf(inv.idBenhNhan()),
                    benhNhanHienThi,
                    ngayChuoi,
                    doiTuong,
                    tongChuoi,
                    bhytStr,
                    copayStr,
                    paidStr,
                    congNoChuoi,
                    trangThaiChuoi,
                    ageFor(inv.idLuotKham())
            });
        }

        if (hoaDonMoHinhBang.getRowCount() > 0) {
            int dongDangChon=0;
            if(truoc!=null)for(int i=0;i<daHienThiCacHoaDon.size();i++)if(daHienThiCacHoaDon.get(i).id()==truoc.id()){dongDangChon=i;break;}
            cmpThuNganDanhSachVienPhiHoaDon.setRowSelectionInterval(dongDangChon, dongDangChon);
            loadThuNganDanhSachVienPhiChiTietHoaDonDaChon();
        }

        updateSummaryCounters();
    }

    // Xử lý tuổi cho
    private String ageFor(int visitId){var info=cacChiTietLuotKham.get(visitId);if(info==null||info.ngaySinh()==null)return "";var homNay=LocalDate.now();long cacThang=java.time.temporal.ChronoUnit.MONTHS.between(info.ngaySinh(),homNay);return cacThang<24?cacThang+" TH":String.valueOf(java.time.Period.between(info.ngaySinh(),homNay).getYears());}

    // Định dạng trạng thái
    private String formatStatus(TrangThaiHoaDon status) { return AnhXaThongTinVienPhi.formatStatus(status); }

    // Gán lượt khám ids
    public void setVisitIds(List<Integer> visitIds) {
        this.hoatDongLuotKhamCacMa.clear();
        if (visitIds != null) {
            this.hoatDongLuotKhamCacMa.addAll(visitIds);
        }
        refreshData();
    }

    // Tải hóa đơn theo lượt khám
    public void loadInvoiceByVisit(int visitId) {
        setVisitIds(List.of(visitId));
    }

    // Xử lý sự kiện hiện
    @Override
    public void onShow() {
        if (vienPhiHangDoiKhoLuuTru != null) {
            PhanQuyenNguCanh auth = currentAuthorizationContext();
            if (auth == null) {
                setVisitIds(List.of());
                return;
            }
            cancelInFlightWorkers();
            long mocThoiGian = khungHienThiPhienMocThoiGian.get();
            LocalDate tu = boLocTuNgay != null ? boLocTuNgay : LocalDate.now(NGHIEP_VU_MUI_GIO);
            LocalDate to = boLocDenNgay != null ? boLocDenNgay : tu;
            var hangDoi = PhanQuyenDesktop.gan(new HangDoiVienPhiHandler(vienPhiHangDoiKhoLuuTru));
            if (lblThuNganDanhSachVienPhiHangDoiBoLocTieuDe != null)
                lblThuNganDanhSachVienPhiHangDoiBoLocTieuDe.setText("Đang tải danh sách…");
            SwingWorker<List<TiepDonHangDoiMatHang>, Void> hangDoiTacVuNen = new SwingWorker<>() {
                // Chạy tác vụ tải dữ liệu ở luồng nền
                @Override
                protected List<TiepDonHangDoiMatHang> doInBackground() {
                    return hangDoi.getHangDoi(tu, to, auth);
                }

                // Cập nhật giao diện sau khi luồng nền hoàn tất
                @Override
                protected void done() {
                    try {
                        if (isCancelled() || mocThoiGian != khungHienThiPhienMocThoiGian.get()) return;
                        List<TiepDonHangDoiMatHang> cacDong = get();
                        benhNhanCacTenTheoMaLuotKham.clear();
                        List<Integer> luotKhamCacMa = new ArrayList<>();
                        if (cacDong != null) {
                            for (TiepDonHangDoiMatHang phanTu : cacDong) {
                                if (phanTu == null) continue;
                                luotKhamCacMa.add(phanTu.idLuotKham());
                                if (phanTu.tenBenhNhan() != null && !phanTu.tenBenhNhan().isBlank()) {
                                    benhNhanCacTenTheoMaLuotKham.put(phanTu.idLuotKham(), phanTu.tenBenhNhan().trim());
                                }
                            }
                        }
                        setVisitIds(luotKhamCacMa);
                    } catch (InterruptedException ex) {
                        MayTinhTacVuNenChanDoanLoi.restoreInterruptStatus();
                    } catch (CancellationException ignored) {
                    } catch (ExecutionException ex) {
                        setVisitIds(List.of());
                        showMessage("Không thể tải lượt khám trong ngày để lập danh sách viện phí.",
                                "Lỗi tải dữ liệu", JOptionPane.ERROR_MESSAGE);
                    } finally {
                        tacVuDangChay.remove(this);
                    }
                }
            };
            tacVuDangChay.add(hangDoiTacVuNen);
            hangDoiTacVuNen.execute();
            return;
        }
        refreshData();
    }

    private record TienDoTaiHoaDon(List<HoaDonDTO> hoaDon, int daDoc, int tong) {}

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        cancelInFlightWorkers();

        if (cacDichVuThanhVien == null || cacDichVuThanhVien.getInvoiceByVisit() == null || hoatDongLuotKhamCacMa.isEmpty()) {
            hienTaiCacHoaDon.clear();
            daHienThiCacHoaDon.clear();
            hoaDonMoHinhBang.setRowCount(0);
            chiTietMoHinhBang.setRowCount(0);
            updateSummaryCounters();
            return;
        }

        PhanQuyenNguCanh phanQuyenNguCanh = currentAuthorizationContext();
        KiemToanTacNhanNguCanh kiemToanNguCanh = currentAuditActorContext();
        if (phanQuyenNguCanh == null) {
            hienTaiCacHoaDon.clear();
            daHienThiCacHoaDon.clear();
            hoaDonMoHinhBang.setRowCount(0);
            chiTietMoHinhBang.setRowCount(0);
            updateSummaryCounters();
            return;
        }

        long mocThoiGian = khungHienThiPhienMocThoiGian.get();
        long trinhTu = lamMoiTrinhTu.incrementAndGet();
        List<Integer> dichCacLuotKham = new ArrayList<>(hoatDongLuotKhamCacMa);

        if (lblThuNganDanhSachVienPhiHangDoiBoLocTieuDe != null)
            lblThuNganDanhSachVienPhiHangDoiBoLocTieuDe.setText("Đang tải hóa đơn…");
        SwingWorker<List<HoaDonDTO>, TienDoTaiHoaDon> tacVuNen = new SwingWorker<>() {
            @Override
            protected List<HoaDonDTO> doInBackground() {
                List<HoaDonDTO> daTai = new ArrayList<>();
                int daDoc=0;
                for (int viTri = 0; viTri < dichCacLuotKham.size();) {
                    if (isCancelled()) return daTai;
                    int den = Math.min(dichCacLuotKham.size(), viTri + (viTri == 0 ? 25 : 100));
                    var nhom = dichCacLuotKham.subList(viTri, den);
                    if (cacDichVuThanhVien.screenRead() != null) {
                        var ketQuaNhom = cacDichVuThanhVien.getInvoiceByVisit().taiDanhSach(
                                nhom, phanQuyenNguCanh, kiemToanNguCanh, cacDichVuThanhVien.screenRead());
                        if (ketQuaNhom.isFailure())
                            throw new IllegalStateException(ketQuaNhom.getError().orElseThrow().thongDiep());
                        var cacDong = ketQuaNhom.valueOrThrow();
                        if (isCancelled()) return daTai;
                        if (cacDong.isPresent()) {
                            for (var dong : cacDong.get()) {
                                var invoice = dong.hoaDon();
                                var info = dong.thongTin();
                                if (info != null) {
                                    cacChiTietLuotKham.put(invoice.idLuotKham(), info);
                                    if (info.tenBenhNhan() != null && !info.tenBenhNhan().isBlank())
                                        benhNhanCacTenTheoMaLuotKham.put(invoice.idLuotKham(), info.tenBenhNhan().trim());
                                }
                                daTai.add(invoice);
                            }
                            daDoc += nhom.size();
                            publish(new TienDoTaiHoaDon(List.copyOf(daTai), daDoc, dichCacLuotKham.size()));
                            viTri = den;
                            continue;
                        }
                    }
                    for (int maLuotKham : nhom) {
                        if (isCancelled()) return daTai;
                        GetHoaDonTheoLuotKhamQuery truyVan = new GetHoaDonTheoLuotKhamQuery(maLuotKham, phanQuyenNguCanh, kiemToanNguCanh);
                        KetQua<HoaDonDTO> ketQua = cacDichVuThanhVien.getInvoiceByVisit().handle(truyVan);
                        if (ketQua == null) throw new IllegalStateException("Không nhận được kết quả tải hóa đơn.");
                        if (ketQua.isFailure() && !"INVOICE_NOT_FOUND".equals(ketQua.getErrorCode().orElse("")))
                            throw new IllegalStateException(ketQua.getError().orElseThrow().thongDiep());
                        if (ketQua.isSuccess()) {
                            var invoice=ketQua.valueOrThrow();
                            if (cacDichVuThanhVien.screenRead() != null) {
                                new ThongTinVienPhiHandler(cacDichVuThanhVien.screenRead())
                                        .getHoaDonTheoLuotKham(maLuotKham, phanQuyenNguCanh.idCoSo()).ifPresent(info -> {
                                    cacChiTietLuotKham.put(maLuotKham, info);
                                    if (info.tenBenhNhan() != null && !info.tenBenhNhan().isBlank())
                                        benhNhanCacTenTheoMaLuotKham.put(maLuotKham, info.tenBenhNhan().trim());
                                });
                            }
                            daTai.add(invoice);
                        }
                        daDoc++;
                        if (daTai.size()==1 || daDoc%10==0 || daDoc==dichCacLuotKham.size())
                            publish(new TienDoTaiHoaDon(List.copyOf(daTai),daDoc,dichCacLuotKham.size()));
                    }
                    viTri = den;
                }
                return daTai;
            }

            @Override protected void process(List<TienDoTaiHoaDon> cacMoc) {
                if (isCancelled() || mocThoiGian != khungHienThiPhienMocThoiGian.get()
                        || trinhTu != lamMoiTrinhTu.get() || cacMoc.isEmpty()) return;
                var tienDo=cacMoc.get(cacMoc.size()-1);
                hienTaiCacHoaDon.clear();hienTaiCacHoaDon.addAll(tienDo.hoaDon());
                locThuNganDanhSachVienPhiTheoBoLoc();
                lblThuNganDanhSachVienPhiHangDoiBoLocTieuDe.setText("Đang tải "+tienDo.daDoc()+"/"+tienDo.tong()+" lượt");
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    if (mocThoiGian != khungHienThiPhienMocThoiGian.get() || trinhTu != lamMoiTrinhTu.get() || isCancelled()) {
                        return;
                    }
                    List<HoaDonDTO> cacHoaDon = get();
                    hienTaiCacHoaDon.clear();
                    if (cacHoaDon != null) {
                        hienTaiCacHoaDon.addAll(cacHoaDon);
                    }
                    if(cmpThuNganDanhSachVienPhiBanGhiBoLoc!=null){
                        dangDienCacBoLoc=true;Object daChon=cmpThuNganDanhSachVienPhiBanGhiBoLoc.getSelectedItem();cmpThuNganDanhSachVienPhiBanGhiBoLoc.removeAllItems();cmpThuNganDanhSachVienPhiBanGhiBoLoc.addItem("(Tất cả bệnh án) - "+hienTaiCacHoaDon.size());
                        hienTaiCacHoaDon.stream().map(i->cacChiTietLuotKham.get(i.idLuotKham())).filter(Objects::nonNull).map(i->i.loaiDangKy()).filter(Objects::nonNull).distinct().forEach(cmpThuNganDanhSachVienPhiBanGhiBoLoc::addItem);
                        if(daChon!=null)for(int i=1;i<cmpThuNganDanhSachVienPhiBanGhiBoLoc.getItemCount();i++)if(daChon.equals(cmpThuNganDanhSachVienPhiBanGhiBoLoc.getItemAt(i)))cmpThuNganDanhSachVienPhiBanGhiBoLoc.setSelectedIndex(i);
                        dangDienCacBoLoc=false;
                    }
                    locThuNganDanhSachVienPhiTheoBoLoc();
                } catch (InterruptedException ex) {
                    MayTinhTacVuNenChanDoanLoi.restoreInterruptStatus();
                } catch (CancellationException ex) {
                    // Normal worker cancellation
                } catch (ExecutionException ex) {
                    hienTaiCacHoaDon.clear();
                    daHienThiCacHoaDon.clear();
                    hoaDonMoHinhBang.setRowCount(0);
                    chiTietMoHinhBang.setRowCount(0);
                    loadThuNganDanhSachVienPhiChiTietHoaDonDaChon();
                    if (lblThuNganDanhSachVienPhiHangDoiBoLocTieuDe != null)
                        lblThuNganDanhSachVienPhiHangDoiBoLocTieuDe.setText("Không thể tải hóa đơn");
                    String lyDo=ex.getCause()!=null?ex.getCause().getMessage():ex.getMessage();
                    showMessage("Không thể tải viện phí. "+lyDo,"Lỗi tải dữ liệu",JOptionPane.ERROR_MESSAGE);
                } finally {
                    tacVuDangChay.remove(this);
                }
            }
        };

        tacVuDangChay.add(tacVuNen);
        tacVuNen.execute();
    }

    // Hủy trong flight workers
    public void cancelInFlightWorkers() {
        for (SwingWorker<?, ?> tacVuNen : tacVuDangChay) {
            tacVuNen.cancel(true);
        }
        tacVuDangChay.clear();
    }

    // Lấy trong flight workers số lượng
    public int getInFlightWorkersCount() {
        return tacVuDangChay.size() + (thanhToanDangCho ? 1 : 0);
    }

    // Lấy các dịch vụ
    public VienPhiCompositionRoot.Services getServices() {
        return cacDichVuThanhVien;
    }

    // Lấy hóa đơn bảng
    public CoKieuBang getInvoiceTable() {
        return cmpThuNganDanhSachVienPhiHoaDon;
    }

    // Lấy chi tiết bảng
    public CoKieuBang getDetailTable() {
        return cmpThuNganDanhSachVienPhiChiTiet;
    }

    // Lấy hóa đơn bảng mô hình dữ liệu
    public DefaultTableModel getInvoiceTableModel() {
        return hoaDonMoHinhBang;
    }

    // Lấy chi tiết bảng mô hình dữ liệu
    public DefaultTableModel getDetailTableModel() {
        return chiTietMoHinhBang;
    }

    // Lấy ở giữa chia đôi khung
    public JSplitPane getCenterSplitPane() {
        return splThuNganDanhSachVienPhiGiuaKhungChia;
    }

    // Lấy nút collect
    public JButton getBtnCollect() {
        return btnThuNganDanhSachVienPhiThu;
    }

    // Lấy nút in phiếu
    public JButton getBtnPrintSlip() {
        return btnThuNganDanhSachVienPhiInPhieu;
    }

    // Lấy nút làm mới
    public JButton getBtnRefresh() {
        return btnThuNganDanhSachVienPhiLamMoi;
    }

    // Lấy thanh công cụ
    public JPanel getToolbar() {
        Component phiaTren = ((BorderLayout) getLayout()).getLayoutComponent(BorderLayout.NORTH);
        return phiaTren instanceof JPanel pnlThuNganDanhSachVienPhiKhung2 ? pnlThuNganDanhSachVienPhiKhung2 : null;
    }

    // Lấy txt tìm kiếm
    public JTextField getTxtSearch() {
        return txtThuNganDanhSachVienPhiTimKiem;
    }

    // Lấy cbo bộ lọc trạng thái
    public JComboBox<String> getCboFilterStatus() {
        return cmpThuNganDanhSachVienPhiBoLocTrangThai;
    }

    // Lấy lbl tổng số tiền
    public JLabel getLblTotalAmount() {
        return lblThuNganDanhSachVienPhiTongTien;
    }

    // Lấy lbl đã thu số tiền
    public JLabel getLblPaidAmount() {
        return lblThuNganDanhSachVienPhiDaThuTien;
    }

    // Lấy lbl chưa thanh toán số tiền
    public JLabel getLblUnpaidAmount() {
        return lblThuNganDanhSachVienPhiChuaThuTien;
    }

    // Lấy hiện tại danh sách hóa đơn
    public List<HoaDonDTO> getCurrentInvoices() {
        return hienTaiCacHoaDon;
    }

    // Lấy displayed danh sách hóa đơn
    public List<HoaDonDTO> getDisplayedInvoices() {
        return List.copyOf(daHienThiCacHoaDon);
    }

    // Lấy mới nhất bệnh nhân debts
    public List<BenhNhanCongNoDTO> getLatestPatientDebts() {
        return moiNhatBenhNhanCacKhoanNo;
    }

    // Phân tích tiền tệ
    private BigDecimal parseCurrency(String str) {
        if (str == null) return BigDecimal.ZERO;
        String cacChuSo = str.replaceAll("[^0-9]", "");
        return cacChuSo.isEmpty() ? BigDecimal.ZERO : new BigDecimal(cacChuSo);
    }

    // Kiểm tra xem có phải hộp thoại allowed
    private static boolean isModalDialogAllowed() {
        if (GraphicsEnvironment.isHeadless()) return false;
        return System.getProperty("surefire.test.class.path") == null;
    }

    // Hiển thị thông báo
    private void showMessage(String message, String title, int type) {
        if (!isModalDialogAllowed()) {
            return;
        }
        JOptionPane.showMessageDialog(this, message, title, type);
    }

    // Lấy thông tin hiện tại authorization ngữ cảnh
    private PhanQuyenNguCanh currentAuthorizationContext() {
        if (phienVongDoiDichVu != null) {
            return phienVongDoiDichVu.currentAuthorizationContext().orElse(null);
        }
        return vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
    }

    // Lấy thông tin hiện tại kiểm toán actor ngữ cảnh
    private KiemToanTacNhanNguCanh currentAuditActorContext() {
        if (phienVongDoiDichVu != null) {
            return phienVongDoiDichVu.currentAuditActorContext().orElse(null);
        }
        PhanQuyenNguCanh nguCanh = currentAuthorizationContext();
        if (nguCanh == null) return null;
        String mayTram = NguoiDungPhien.getInstance().getWorkstationId();
        return new KiemToanTacNhanNguCanh(nguCanh.idNhanVien(), nguCanh.idVaiTro(), nguCanh.maVaiTro(),
                nguCanh.idCoSo(), nguCanh.idKhoa(),
                mayTram != null && !mayTram.isBlank() ? mayTram : "DESKTOP", UUID.randomUUID());
    }

    // Xử lý menu vùng chọn
    private void xuLyThuNganDanhSachVienPhiMucTrinhDon(VienPhiMenu.MucMenu item) {
        switch (item) {
            case TONG_HOP_HOA_DON -> VienPhiMenuDialog.openThuNganMenuTomTatHoaDonDaTai(this, hienTaiCacHoaDon);
            case TUY_CHON -> VienPhiMenuDialog.openThuNganMenuTuyChonVienPhi(this, cmpThuNganDanhSachVienPhiBoLocTrangThai, this::promptCustomDateRange);
            case DANH_SACH_PHIEU_THU -> openThuNganDanhSachVienPhiLichSuPhieuThu();
            case LOC_KHOA_PHONG -> VienPhiMenuDialog.openThuNganMenuLocTheoKhoa(this, cacChiTietLuotKham,
                    daChonKhoaBoLoc, this::locThuNganDanhSachVienPhiTheoKhoa);
            case HOA_DON_CON_NO -> VienPhiMenuDialog.openThuNganMenuHoaDonChuaThanhToan(this, hienTaiCacHoaDon, benhNhanCacTenTheoMaLuotKham);
        }
    }

    void locThuNganDanhSachVienPhiTheoKhoa(String department) {
        daChonKhoaBoLoc = Objects.toString(department, "");
        locThuNganDanhSachVienPhiTheoBoLoc();
    }
}
