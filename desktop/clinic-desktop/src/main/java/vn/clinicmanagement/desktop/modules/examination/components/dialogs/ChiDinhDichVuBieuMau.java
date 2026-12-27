package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import vn.clinicmanagement.application.examination.handler.HangDoiKhamBenhHandler;
import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.domain.facility.PhongKham;

import vn.clinicmanagement.application.cls.request.LuuChiDinhDichVuHandler.SaveOrdersOutcome;

import vn.clinicmanagement.application.cls.request.LuuChiDinhDichVuHandler.DongChiDinh;

import vn.clinicmanagement.application.cls.pricing.ChiPhiChiDinhDichVu;
import vn.clinicmanagement.application.cls.request.LuuChiDinhDichVuHandler;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.ClinicalOrderData;

import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.DanhMucDichVuRepository;

import vn.clinicmanagement.desktop.modules.examination.components.menus.DichVuNguCanhMenu;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauBienNhan;
import vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauCommand;
import vn.clinicmanagement.application.cls.dto.DichVuYeuCauDTO;
import vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamQuery;
import vn.clinicmanagement.application.cls.request.YeuCauDichVuCommand;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhCanLamSangInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhCanLamSangXemTruocKhung;

/**
 * Giao diện màn hình: "ĐHC - Chỉ Định Dịch Vụ"
 * Chuyển hướng khi nhấn nút [Dịch Vụ] hoặc [Chỉ Định] từ bàn khám.
 * Tải danh mục dịch vụ cận lâm sàng (Xét nghiệm, CĐHA, DV kỹ thuật khác) trực tiếp từ CSDL `DanhMucDichVu`
 * theo phân loại `loaiDichVu` và `nhomDichVu`.
 */
public class ChiDinhDichVuBieuMau extends JPanel {

    private static final String TIM_KIEM_CHO_TRONG = "Tìm Kiếm (Ctrl+F)";
    private static final DateTimeFormatter CHI_DINH_THOI_GIAN_BO_DINH_DANG = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final DecimalFormat DINH_DANG_TIEN;
    static {
        DecimalFormatSymbols cacKyHieu = DecimalFormatSymbols.getInstance(Locale.US);
        cacKyHieu.setGroupingSeparator(',');
        DINH_DANG_TIEN = new DecimalFormat("#,##0", cacKyHieu);
    }

    public static class ServiceItem {
        public int maDichVuThanhVien;
        public String loaiDichVuThanhVien;
        public String danhMucThanhVien;
        public String maThanhVien;
        public String pd;
        public String tenThanhVien;
        public int soLuongThanhVien2;
        public BigDecimal giaTriBhytGia;
        public BigDecimal giaTriDonGia;
        public String giaBhyt;
        public String giaVienPhi;
        public String giaDichVu;
        public String canNop;
        public String doiTuong;
        public String phongThucHien;
        public boolean laDaChonThanhVien;

        public ServiceItem(String category, String code, String pd, String name, int quantity,
                           String giaBhyt, String giaVienPhi, String giaDichVu, String canNop,
                           String doiTuong, String phongThucHien, boolean isSelected) {
            this(0, "XET_NGHIEM", category, code, pd, name, quantity,
                    parseAmount(giaBhyt), parseAmount(giaVienPhi),
                    giaBhyt, giaVienPhi, giaDichVu, canNop, doiTuong, phongThucHien, isSelected);
        }

        public ServiceItem(int serviceId, String serviceType, String category, String code, String pd, String name,
                           int quantity, BigDecimal bhytPriceValue, BigDecimal unitPriceValue,
                           String giaBhyt, String giaVienPhi, String giaDichVu, String canNop,
                           String doiTuong, String phongThucHien, boolean isSelected) {
            this.maDichVuThanhVien = serviceId;
            this.loaiDichVuThanhVien = serviceType != null && !serviceType.isBlank() ? serviceType : "XET_NGHIEM";
            this.danhMucThanhVien = category != null && !category.isBlank() ? category : "Khác";
            this.maThanhVien = code != null ? code : "";
            this.pd = pd != null ? pd : "";
            this.tenThanhVien = name != null ? name : "";
            this.soLuongThanhVien2 = quantity;
            this.giaTriBhytGia = bhytPriceValue != null ? bhytPriceValue : BigDecimal.ZERO;
            this.giaTriDonGia = unitPriceValue != null ? unitPriceValue : BigDecimal.ZERO;
            this.giaBhyt = giaBhyt != null ? giaBhyt : "0";
            this.giaVienPhi = giaVienPhi != null ? giaVienPhi : "0";
            this.giaDichVu = giaDichVu != null ? giaDichVu : "0";
            this.canNop = canNop != null ? canNop : "0";
            this.doiTuong = doiTuong != null ? doiTuong : "";
            this.phongThucHien = phongThucHien != null ? phongThucHien : "";
            this.laDaChonThanhVien = isSelected;
        }
    }

    private enum CategoryLevel { ALL, TYPE, GROUP }

    private static final class CategoryNodeData {
        final CategoryLevel mucThanhVien;
        final String loaiDichVuThanhVien;
        final String tenNhomThanhVien;
        final String nhanThanhVien;

        CategoryNodeData(CategoryLevel level, String serviceType, String groupName, int count) {
            this.mucThanhVien = level;
            this.loaiDichVuThanhVien = serviceType;
            this.tenNhomThanhVien = groupName;
            String tenCoSo = switch (level) {
                case ALL -> "Dịch vụ cận lâm sàng";
                case TYPE -> serviceTypeDisplayName(serviceType);
                case GROUP -> groupName;
            };
            this.nhanThanhVien = tenCoSo + " (" + count + ")";
        }

        // Chuyển đối tượng thành chuỗi hiển thị
        @Override
        public String toString() {
            return nhanThanhVien;
        }
    }

    private final Window chuSoHuuCuaSoThanhVien;
    private final Runnable batDongHamGoiLai;
    private final KhamBenhCompositionRoot.Services cacDichVuThanhVien;
    private int hienTaiMaLuotKham = 0;
    private long lanTaiChiDinh;
    private int hienTaiMaBacSi = 0;
    private int hienTaiMaCoSo = 0;
    private boolean hienTaiBenhNhanCoBhyt = false;
    private int tyLeHienTaiBenhNhanBhyt = 0;

    private JTable tblKhamBenhChiDinhDichVuDichVu;
    private DefaultTableModel moHinhBang;
    private JCheckBox chkKhamBenhChiDinhDichVuInCLS;
    private String maHoatDongDaChonDichVu;
    private JLabel lblKhamBenhChiDinhDichVuLiqui;
    private JLabel lblKhamBenhChiDinhDichVuAmh;

    private final List<ServiceItem> tatCaCacDichVu = new ArrayList<>();
    private final List<ServiceItem> cacDichVuDaLocHienTai = new ArrayList<>();
    private final List<ServiceItem> daChonCacDichVu = new ArrayList<>();
    private JTree treKhamBenhChiDinhDichVuDanhMucCay;
    private DefaultTreeModel moHinhDanhMucCay;
    private JLabel lblKhamBenhChiDinhDichVuTatCaCategories;
    private JTextField txtKhamBenhChiDinhDichVuTimKiem;
    private CategoryNodeData hienTaiDanhMucNutCay;
    private JPanel pnlKhamBenhChiDinhDichVuDaChon;

    private JLabel lblKhamBenhChiDinhDichVuThongTinBenhNhan;
    private JLabel lblKhamBenhChiDinhDichVuThongTinLuotKham;
    private JLabel lblKhamBenhChiDinhDichVuThongTinDiaChi;
    private JLabel lblKhamBenhChiDinhDichVuThongTinHuyHieu;
    private JTextField txtKhamBenhChiDinhDichVuPhieuNgay;
    private JTextField txtKhamBenhChiDinhDichVuICDMa;
    private JTextField txtKhamBenhChiDinhDichVuICDTen;
    private JComboBox<String> cmpKhamBenhChiDinhDichVuPhieuBacSi;
    private JComboBox<PerformingRoom> cmpKhamBenhChiDinhDichVuDangThucHienPhong;
    private SwingWorker<List<PhongKham>, Void> cacPhongBoTai;
    private boolean dangLuuCacChiDinh;

    private record PerformingRoom(Integer id, String label) {
        @Override public String toString() { return label; }
    }
    private static final PerformingRoom LUOT_KHAM_KHOA = new PerformingRoom(null, "Khoa của lượt khám");
    private JTextField txtKhamBenhChiDinhDichVuPhieuGhiChu;

    private JLabel lblKhamBenhChiDinhDichVuChiPhi;
    private JLabel lblKhamBenhChiDinhDichVuBHYT;
    private JLabel lblKhamBenhChiDinhDichVuBenhNhan;
    private JLabel lblKhamBenhChiDinhDichVuTamUng;
    private JLabel lblKhamBenhChiDinhDichVuDaThu;
    private JLabel lblKhamBenhChiDinhDichVuConDu;
    private String hienTaiDanhMucBoLoc = "Tất cả";
    private boolean uuTienChanDoanHinhAnhDanhMuc;

    private KhamBenhManHinh.AdminPatientItem hienTaiBenhNhan;
    private DefaultTableModel daChiDinhMoHinhBang;
    private JTable tblKhamBenhChiDinhDichVuDaChiDinhDichVu;
    private final List<DichVuYeuCauDTO> daChiDinhLuotKhamCacDichVu = new ArrayList<>();

    public ChiDinhDichVuBieuMau() {
        this((Runnable) null, resolveDefaultServices(), true);
    }

    public ChiDinhDichVuBieuMau(Runnable onCloseCallback) {
        this(onCloseCallback, resolveDefaultServices(), true);
    }

    public ChiDinhDichVuBieuMau(Runnable onCloseCallback, KhamBenhCompositionRoot.Services services) {
        this(onCloseCallback, services, true);
    }

    public ChiDinhDichVuBieuMau(Runnable onCloseCallback, KhamBenhCompositionRoot.Services services, boolean loadFromDb) {
        this.chuSoHuuCuaSoThanhVien = null;
        this.batDongHamGoiLai = onCloseCallback;
        this.cacDichVuThanhVien = services != null ? services : resolveDefaultServices();
        initPanel(loadFromDb);
    }

    public static ChiDinhDichVuBieuMau createForWorkspace(Runnable onClose, KhamBenhCompositionRoot.Services services) {
        var form = new ChiDinhDichVuBieuMau(onClose, services, false);
        KhamBenhPhienNguCanh.loadCatalog(form::readServices, items -> {
            form.loadCatalogItems(items);
            if (!form.daChiDinhLuotKhamCacDichVu.isEmpty()) {
                form.applyOrderedVisitServices(List.copyOf(form.daChiDinhLuotKhamCacDichVu));
            }
        });
        return form;
    }

    public ChiDinhDichVuBieuMau(Window ownerWindow) {
        this(ownerWindow, resolveDefaultServices());
    }

    public ChiDinhDichVuBieuMau(Window ownerWindow, KhamBenhCompositionRoot.Services services) {
        this.chuSoHuuCuaSoThanhVien = ownerWindow;
        this.batDongHamGoiLai = () -> {
            if (ownerWindow != null) {
                ownerWindow.dispose();
            }
        };
        this.cacDichVuThanhVien = services != null ? services : resolveDefaultServices();
        initPanel(true);
    }

    // Xác định mặc định các dịch vụ
    private static KhamBenhCompositionRoot.Services resolveDefaultServices() {
        try {
            return KhamBenhCompositionRoot.createDefault();
        } catch (Exception ex) {
            return null;
        }
    }

    // Gán lượt khám ngữ cảnh
    public void setVisitContext(int visitId, int doctorId, int facilityId) {
        setVisitContext(visitId, doctorId, facilityId, true);
    }

    public void setVisitContext(int visitId, int doctorId, int facilityId, boolean loadOrders) {
        boolean luotKhamDaDoi = this.hienTaiMaLuotKham != visitId || this.hienTaiMaCoSo != facilityId;
        this.hienTaiMaLuotKham = visitId;
        this.hienTaiMaBacSi = doctorId;
        this.hienTaiMaCoSo = facilityId;
        if (luotKhamDaDoi) {
            ++lanTaiChiDinh;
            applyOrderedVisitServices(List.of());
            deleteKhamBenhChiDinhDichVuDaChon();
            resetPerformingRooms();
        }
        if (loadOrders) refreshOrderedServicesForVisit();
    }

    // Đặt lại performing các phòng khám
    private void resetPerformingRooms() {
        if (cacPhongBoTai != null) cacPhongBoTai.cancel(true);
        cacPhongBoTai = null;
        cmpKhamBenhChiDinhDichVuDangThucHienPhong.removeAllItems();
        cmpKhamBenhChiDinhDichVuDangThucHienPhong.addItem(LUOT_KHAM_KHOA);
        cmpKhamBenhChiDinhDichVuDangThucHienPhong.setToolTipText(null);
    }

    /** Nạp phòng thực hiện theo cơ sở hiện tại khi mở màn chỉ định. */
    public void loadPerformingRooms(PhanQuyenNguCanh context) {
        resetPerformingRooms();
        if (context == null || hienTaiMaLuotKham <= 0 || hienTaiMaCoSo != context.idCoSo()
                || cacDichVuThanhVien == null || cacDichVuThanhVien.examQueue() == null) return;
        int luotKham = hienTaiMaLuotKham;
        cmpKhamBenhChiDinhDichVuDangThucHienPhong.setToolTipText("Đang tải phòng thực hiện…");
        cacPhongBoTai = new SwingWorker<>() {
            @Override protected List<PhongKham> doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVuThanhVien.examQueue())).getDanhSachPhongKhamDangHoatDong(context.idCoSo());
            }

            @Override protected void done() {
                if (this != cacPhongBoTai || isCancelled()) return;
                cacPhongBoTai = null;
                if (luotKham != hienTaiMaLuotKham || !context.equals(KhamBenhPhienNguCanh.current())) return;
                try {
                    for (var phong : get()) {
                        String nhan = phong.getKhoa() == null ? phong.getTenPhong()
                                : phong.getKhoa().getTenKhoa() + " — " + phong.getTenPhong();
                        cmpKhamBenhChiDinhDichVuDangThucHienPhong.addItem(new PerformingRoom(phong.getId(), nhan));
                    }
                    cmpKhamBenhChiDinhDichVuDangThucHienPhong.setToolTipText(null);
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException error) {
                    cmpKhamBenhChiDinhDichVuDangThucHienPhong.setToolTipText("Không tải được phòng thực hiện. Mở lại màn chỉ định để thử lại.");
                }
            }
        };
        cacPhongBoTai.execute();
    }

    // Xử lý performing phòng khám mã định danh
    private Integer performingRoomId() {
        return cmpKhamBenhChiDinhDichVuDangThucHienPhong.getSelectedItem() instanceof PerformingRoom phong ? phong.id() : null;
    }

    /** Cập nhật thông tin hành chính bệnh nhân & y lệnh từ hàng đợi bàn khám. */
    public void setPatientContext(KhamBenhManHinh.AdminPatientItem patient) {
        this.hienTaiBenhNhan = patient;
        if (patient == null) {
            return;
        }
        if (patient.maLuotKhamThanhVien > 0 && this.hienTaiMaLuotKham != patient.maLuotKhamThanhVien) {
            this.hienTaiMaLuotKham = patient.maLuotKhamThanhVien;
            deleteKhamBenhChiDinhDichVuDaChon();
            resetPerformingRooms();
            refreshOrderedServicesForVisit();
        }
        String nhanDoiTuong = patient.loaiYeuCauThanhVien != null && !patient.loaiYeuCauThanhVien.isBlank()
                ? patient.loaiYeuCauThanhVien : "Viện phí";
        this.hienTaiBenhNhanCoBhyt = nhanDoiTuong.toUpperCase(Locale.ROOT).contains("BHYT")
                || nhanDoiTuong.toUpperCase(Locale.ROOT).contains("BH");
        this.tyLeHienTaiBenhNhanBhyt = patient.tyLeBhytThanhVien > 0 ? patient.tyLeBhytThanhVien : (hienTaiBenhNhanCoBhyt ? 80 : 0);

        if (lblKhamBenhChiDinhDichVuThongTinBenhNhan != null) {
            String tuoiPhan = (patient.namSinhThanhVien != null && !patient.namSinhThanhVien.isBlank() ? patient.namSinhThanhVien : "")
                    + (patient.hangDoiTuoi != null && !patient.hangDoiTuoi.isBlank() ? " (" + patient.hangDoiTuoi + " tuổi)" : "");
            lblKhamBenhChiDinhDichVuThongTinBenhNhan.setText(String.format("%s | %s%s | %s",
                    safeText(patient.tenThanhVien, "--"),
                    safeText(patient.maThanhVien, "--"),
                    tuoiPhan.isBlank() ? "" : " | " + tuoiPhan,
                    safeText(patient.gioiTinhThanhVien, "--")));
        }
        if (lblKhamBenhChiDinhDichVuThongTinLuotKham != null) {
            lblKhamBenhChiDinhDichVuThongTinLuotKham.setText("Mã VP : " + safeText(patient.maHoaDonThanhVien, "--") + " | " + nhanDoiTuong);
        }
        if (lblKhamBenhChiDinhDichVuThongTinDiaChi != null) {
            String addr = patient.bangThongBaoDiaChi != null && !patient.bangThongBaoDiaChi.isBlank()
                    ? patient.bangThongBaoDiaChi : patient.diaChiThanhVien;
            lblKhamBenhChiDinhDichVuThongTinDiaChi.setText(safeText(addr, "--"));
        }
        if (lblKhamBenhChiDinhDichVuThongTinHuyHieu != null) {
            String huyHieuHtml = hienTaiBenhNhanCoBhyt
                    ? "<html><center><font color='#005A9E'><b>BHYT<br>" + tyLeHienTaiBenhNhanBhyt + "%</b></font></center></html>"
                    : "<html><center><font color='#800000'><b>Viện<br>phí</b></font></center></html>";
            lblKhamBenhChiDinhDichVuThongTinHuyHieu.setText(huyHieuHtml);
        }
        if (txtKhamBenhChiDinhDichVuPhieuNgay != null) {
            String vanBanNgay = patient.ngayNhapVien != null && !patient.ngayNhapVien.isBlank()
                    ? patient.ngayNhapVien : LocalDateTime.now().format(CHI_DINH_THOI_GIAN_BO_DINH_DANG);
            txtKhamBenhChiDinhDichVuPhieuNgay.setText(vanBanNgay);
        }
        if (cmpKhamBenhChiDinhDichVuPhieuBacSi != null) {
            String tenDoc = patient.bacSiThanhVien != null && !patient.bacSiThanhVien.isBlank()
                    ? patient.bacSiThanhVien : defaultOperatorLabel();
            cmpKhamBenhChiDinhDichVuPhieuBacSi.setModel(new DefaultComboBoxModel<>(new String[]{tenDoc}));
        }
        if (txtKhamBenhChiDinhDichVuICDMa != null && txtKhamBenhChiDinhDichVuICDTen != null) {
            applyDiagnosisText(patient.chanDoanThanhVien);
        }
        if (txtKhamBenhChiDinhDichVuPhieuGhiChu != null) {
            txtKhamBenhChiDinhDichVuPhieuGhiChu.setText("");
        }
        updateFinancialTotals();
    }

    // Khởi tạo khung
    private void initPanel(boolean loadFromDb) {
        if (loadFromDb) {
            loadCatalogItems(readServices());
        }

        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        // 1. THANH CÔNG CỤ PHỤ + BANNER THÔNG TIN BỆNH NHÂN + HÀNG Y LỆNH
        add(buildHeaderSection(), BorderLayout.NORTH);

        // 2. PHẦN THÂN CHÍNH: DẢI TAB + CÂY DANH MỤC + BẢNG DỊCH VỤ + DẢI DỊCH VỤ ĐÃ CHỌN
        add(buildBodySection(), BorderLayout.CENTER);

        // 3. THANH TÀI CHÍNH & CỤM NÚT LƯU CHÂN TRANG
        add(buildFooterSection(), BorderLayout.SOUTH);
        updateFinancialTotals();
    }

    // Dựng phần đầu mục
    private JPanel buildHeaderSection() {
        JPanel pnlKhamBenhChiDinhDichVuTieuDe = new JPanel();
        pnlKhamBenhChiDinhDichVuTieuDe.setLayout(new BoxLayout(pnlKhamBenhChiDinhDichVuTieuDe, BoxLayout.Y_AXIS));
        pnlKhamBenhChiDinhDichVuTieuDe.setBackground(Color.WHITE);

        // Hàng 1: Sub-Toolbar công cụ + Banner bệnh nhân góc phải
        JPanel pnlKhamBenhChiDinhDichVuDongTren = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhDichVuDongTren.setBackground(new Color(246, 248, 252));
        pnlKhamBenhChiDinhDichVuDongTren.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 214, 226)));
        pnlKhamBenhChiDinhDichVuDongTren.setPreferredSize(new Dimension(1000, 48));

        // Nút công cụ bên trái
        JPanel pnlKhamBenhChiDinhDichVuTraiHanhDong = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 3));
        pnlKhamBenhChiDinhDichVuTraiHanhDong.setOpaque(false);

        pnlKhamBenhChiDinhDichVuTraiHanhDong.add(createSubToolbarButton("Menu", "menu", false));
        pnlKhamBenhChiDinhDichVuTraiHanhDong.add(createSubToolbarButton("Mẫu Chỉ Định", "template", true));
        pnlKhamBenhChiDinhDichVuTraiHanhDong.add(createSubToolbarButton("Phiếu Chỉ Định Dịch Vụ", "refresh", true));
        pnlKhamBenhChiDinhDichVuTraiHanhDong.add(createSubToolbarButton("Sử Dụng Phác Đồ", "protocol", true));
        if (batDongHamGoiLai != null) {
            JButton btnKhamBenhChiDinhDichVuQuayLai = createSubToolbarButton("Quay lại", "menu", false);
            btnKhamBenhChiDinhDichVuQuayLai.addActionListener(e -> batDongHamGoiLai.run());
            pnlKhamBenhChiDinhDichVuTraiHanhDong.add(btnKhamBenhChiDinhDichVuQuayLai);
        }

        // Banner bệnh nhân bên phải
        JPanel pnlKhamBenhChiDinhDichVuPhaiBangThongBao = new JPanel(new BorderLayout(8, 0));
        pnlKhamBenhChiDinhDichVuPhaiBangThongBao.setOpaque(false);
        pnlKhamBenhChiDinhDichVuPhaiBangThongBao.setBorder(new EmptyBorder(2, 6, 2, 10));

        JPanel pnlKhamBenhChiDinhDichVuVanBanBangThongBao = new JPanel();
        pnlKhamBenhChiDinhDichVuVanBanBangThongBao.setLayout(new BoxLayout(pnlKhamBenhChiDinhDichVuVanBanBangThongBao, BoxLayout.Y_AXIS));
        pnlKhamBenhChiDinhDichVuVanBanBangThongBao.setOpaque(false);

        lblKhamBenhChiDinhDichVuThongTinBenhNhan = new JLabel("Chưa chọn bệnh nhân | -- | --");
        lblKhamBenhChiDinhDichVuThongTinBenhNhan.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhChiDinhDichVuThongTinBenhNhan.setForeground(new Color(130, 0, 0));

        lblKhamBenhChiDinhDichVuThongTinLuotKham = new JLabel("Mã VP : -- | Viện phí");
        lblKhamBenhChiDinhDichVuThongTinLuotKham.setFont(UngDungPhongChu.NHO);
        lblKhamBenhChiDinhDichVuThongTinLuotKham.setForeground(new Color(130, 0, 0));

        lblKhamBenhChiDinhDichVuThongTinDiaChi = new JLabel("--");
        lblKhamBenhChiDinhDichVuThongTinDiaChi.setFont(UngDungPhongChu.NHO);
        lblKhamBenhChiDinhDichVuThongTinDiaChi.setForeground(new Color(80, 85, 95));

        pnlKhamBenhChiDinhDichVuVanBanBangThongBao.add(lblKhamBenhChiDinhDichVuThongTinBenhNhan);
        pnlKhamBenhChiDinhDichVuVanBanBangThongBao.add(lblKhamBenhChiDinhDichVuThongTinLuotKham);
        pnlKhamBenhChiDinhDichVuVanBanBangThongBao.add(lblKhamBenhChiDinhDichVuThongTinDiaChi);

        lblKhamBenhChiDinhDichVuThongTinHuyHieu = new JLabel("<html><center><font color='#800000'><b>Viện<br>phí</b></font></center></html>");
        lblKhamBenhChiDinhDichVuThongTinHuyHieu.setFont(UngDungPhongChu.NHO);
        lblKhamBenhChiDinhDichVuThongTinHuyHieu.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(180, 50, 50), 1),
                new EmptyBorder(2, 6, 2, 6)
        ));
        lblKhamBenhChiDinhDichVuThongTinHuyHieu.setBackground(new Color(255, 245, 245));
        lblKhamBenhChiDinhDichVuThongTinHuyHieu.setOpaque(true);

        pnlKhamBenhChiDinhDichVuPhaiBangThongBao.add(pnlKhamBenhChiDinhDichVuVanBanBangThongBao, BorderLayout.CENTER);
        pnlKhamBenhChiDinhDichVuPhaiBangThongBao.add(lblKhamBenhChiDinhDichVuThongTinHuyHieu, BorderLayout.EAST);

        pnlKhamBenhChiDinhDichVuDongTren.add(pnlKhamBenhChiDinhDichVuTraiHanhDong, BorderLayout.WEST);
        pnlKhamBenhChiDinhDichVuDongTren.add(pnlKhamBenhChiDinhDichVuPhaiBangThongBao, BorderLayout.EAST);
        pnlKhamBenhChiDinhDichVuTieuDe.add(pnlKhamBenhChiDinhDichVuDongTren);

        // Hàng 2: Form thông tin y lệnh & chẩn đoán
        pnlKhamBenhChiDinhDichVuTieuDe.add(buildOrderFormPanel());

        return pnlKhamBenhChiDinhDichVuTieuDe;
    }

    // Dựng chỉ định biểu mẫu khung
    private JPanel buildOrderFormPanel() {
        JPanel pnlKhamBenhChiDinhDichVuBieuMau = new JPanel(new GridBagLayout());
        pnlKhamBenhChiDinhDichVuBieuMau.setBackground(new Color(248, 250, 253));
        pnlKhamBenhChiDinhDichVuBieuMau.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(215, 222, 232)),
                new EmptyBorder(4, 8, 4, 8)
        ));

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(2, 3, 2, 3);

        // Hàng 1
        // Ngày y lệnh
        c.gridx = 0; c.gridy = 0; c.weightx = 0;
        JLabel lblKhamBenhChiDinhDichVuNgayYLenh = new JLabel("Ngày y lệnh:");
        lblKhamBenhChiDinhDichVuNgayYLenh.setFont(UngDungPhongChu.NHO);
        pnlKhamBenhChiDinhDichVuBieuMau.add(lblKhamBenhChiDinhDichVuNgayYLenh, c);

        c.gridx = 1; c.gridy = 0; c.weightx = 0;
        txtKhamBenhChiDinhDichVuPhieuNgay = new JTextField(LocalDateTime.now().format(CHI_DINH_THOI_GIAN_BO_DINH_DANG), 12);
        txtKhamBenhChiDinhDichVuPhieuNgay.setFont(UngDungPhongChu.NHO);
        txtKhamBenhChiDinhDichVuPhieuNgay.setPreferredSize(new Dimension(130, 22));
        pnlKhamBenhChiDinhDichVuBieuMau.add(txtKhamBenhChiDinhDichVuPhieuNgay, c);

        // Chẩn đoán
        c.gridx = 2; c.gridy = 0; c.weightx = 0;
        JLabel lblKhamBenhChiDinhDichVuChanDoan = new JLabel("Chẩn đoán:");
        lblKhamBenhChiDinhDichVuChanDoan.setFont(UngDungPhongChu.NHO);
        pnlKhamBenhChiDinhDichVuBieuMau.add(lblKhamBenhChiDinhDichVuChanDoan, c);

        c.gridx = 3; c.gridy = 0; c.weightx = 0.6;
        JPanel pnlKhamBenhChiDinhDichVuChanDoan = new JPanel(new BorderLayout(2, 0));
        pnlKhamBenhChiDinhDichVuChanDoan.setOpaque(false);

        txtKhamBenhChiDinhDichVuICDMa = new JTextField("", 4);
        txtKhamBenhChiDinhDichVuICDMa.setFont(UngDungPhongChu.NHO);
        txtKhamBenhChiDinhDichVuICDMa.setPreferredSize(new Dimension(45, 22));

        JButton btnKhamBenhChiDinhDichVuICDDauCham1 = new JButton("...");
        btnKhamBenhChiDinhDichVuICDDauCham1.setFont(new Font("Segoe UI", Font.BOLD, 10));
        btnKhamBenhChiDinhDichVuICDDauCham1.setPreferredSize(new Dimension(20, 22));
        btnKhamBenhChiDinhDichVuICDDauCham1.setMargin(new Insets(0, 0, 0, 0));

        txtKhamBenhChiDinhDichVuICDTen = new JTextField("", 18);
        txtKhamBenhChiDinhDichVuICDTen.setFont(UngDungPhongChu.NHO);

        JButton btnKhamBenhChiDinhDichVuICDDauCham2 = new JButton("...");
        btnKhamBenhChiDinhDichVuICDDauCham2.setFont(new Font("Segoe UI", Font.BOLD, 10));
        btnKhamBenhChiDinhDichVuICDDauCham2.setPreferredSize(new Dimension(20, 22));
        btnKhamBenhChiDinhDichVuICDDauCham2.setMargin(new Insets(0, 0, 0, 0));

        JPanel pnlKhamBenhChiDinhDichVuTraiICD = new JPanel(new BorderLayout(2, 0));
        pnlKhamBenhChiDinhDichVuTraiICD.setOpaque(false);
        pnlKhamBenhChiDinhDichVuTraiICD.add(txtKhamBenhChiDinhDichVuICDMa, BorderLayout.WEST);
        pnlKhamBenhChiDinhDichVuTraiICD.add(btnKhamBenhChiDinhDichVuICDDauCham1, BorderLayout.EAST);

        JPanel pnlKhamBenhChiDinhDichVuPhaiICD = new JPanel(new BorderLayout(2, 0));
        pnlKhamBenhChiDinhDichVuPhaiICD.setOpaque(false);
        pnlKhamBenhChiDinhDichVuPhaiICD.add(txtKhamBenhChiDinhDichVuICDTen, BorderLayout.CENTER);
        pnlKhamBenhChiDinhDichVuPhaiICD.add(btnKhamBenhChiDinhDichVuICDDauCham2, BorderLayout.EAST);

        pnlKhamBenhChiDinhDichVuChanDoan.add(pnlKhamBenhChiDinhDichVuTraiICD, BorderLayout.WEST);
        pnlKhamBenhChiDinhDichVuChanDoan.add(pnlKhamBenhChiDinhDichVuPhaiICD, BorderLayout.CENTER);
        pnlKhamBenhChiDinhDichVuBieuMau.add(pnlKhamBenhChiDinhDichVuChanDoan, c);

        // Link Bệnh kèm theo
        c.gridx = 4; c.gridy = 0; c.weightx = 0;
        JLabel lblKhamBenhChiDinhDichVuBenhKemTheo = new JLabel("<html><u><font color='#0066CC'>Bệnh kèm theo</font></u></html>");
        lblKhamBenhChiDinhDichVuBenhKemTheo.setFont(UngDungPhongChu.NHO);
        lblKhamBenhChiDinhDichVuBenhKemTheo.setCursor(new Cursor(Cursor.HAND_CURSOR));
        pnlKhamBenhChiDinhDichVuBieuMau.add(lblKhamBenhChiDinhDichVuBenhKemTheo, c);

        // Checkbox Cấp cứu
        c.gridx = 5; c.gridy = 0; c.weightx = 0;
        JCheckBox chkKhamBenhChiDinhDichVuCapCuu = new JCheckBox("Cấp cứu");
        chkKhamBenhChiDinhDichVuCapCuu.setFont(UngDungPhongChu.NHO);
        chkKhamBenhChiDinhDichVuCapCuu.setForeground(new Color(180, 20, 20));
        chkKhamBenhChiDinhDichVuCapCuu.setOpaque(false);
        pnlKhamBenhChiDinhDichVuBieuMau.add(chkKhamBenhChiDinhDichVuCapCuu, c);

        // Hàng 2
        // Người y lệnh
        c.gridx = 0; c.gridy = 1; c.weightx = 0;
        JLabel lblKhamBenhChiDinhDichVuNguoiYLenh = new JLabel("Người y lệnh:");
        lblKhamBenhChiDinhDichVuNguoiYLenh.setFont(UngDungPhongChu.NHO);
        pnlKhamBenhChiDinhDichVuBieuMau.add(lblKhamBenhChiDinhDichVuNguoiYLenh, c);

        c.gridx = 1; c.gridy = 1; c.weightx = 0;
        cmpKhamBenhChiDinhDichVuPhieuBacSi = new JComboBox<>(new String[]{defaultOperatorLabel()});
        cmpKhamBenhChiDinhDichVuPhieuBacSi.setFont(UngDungPhongChu.NHO);
        cmpKhamBenhChiDinhDichVuPhieuBacSi.setPreferredSize(new Dimension(130, 22));
        cmpKhamBenhChiDinhDichVuPhieuBacSi.setBackground(Color.WHITE);
        pnlKhamBenhChiDinhDichVuBieuMau.add(cmpKhamBenhChiDinhDichVuPhieuBacSi, c);

        // Ghi chú
        c.gridx = 2; c.gridy = 1; c.weightx = 0;
        JLabel lblKhamBenhChiDinhDichVuGhiChu = new JLabel("Ghi chú:");
        lblKhamBenhChiDinhDichVuGhiChu.setFont(UngDungPhongChu.NHO);
        pnlKhamBenhChiDinhDichVuBieuMau.add(lblKhamBenhChiDinhDichVuGhiChu, c);

        c.gridx = 3; c.gridy = 1; c.weightx = 0.6;
        txtKhamBenhChiDinhDichVuPhieuGhiChu = new JTextField();
        txtKhamBenhChiDinhDichVuPhieuGhiChu.setFont(UngDungPhongChu.NHO);
        txtKhamBenhChiDinhDichVuPhieuGhiChu.setPreferredSize(new Dimension(200, 22));
        pnlKhamBenhChiDinhDichVuBieuMau.add(txtKhamBenhChiDinhDichVuPhieuGhiChu, c);

        // Phiếu điều trị
        c.gridx = 4; c.gridy = 1; c.weightx = 0;
        JPanel pnlKhamBenhChiDinhDichVuPhieuDieuTri = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        pnlKhamBenhChiDinhDichVuPhieuDieuTri.setOpaque(false);
        JLabel lblKhamBenhChiDinhDichVuPhieuDieuTri = new JLabel("Phiếu điều trị:");
        lblKhamBenhChiDinhDichVuPhieuDieuTri.setFont(UngDungPhongChu.NHO);
        JComboBox<String> cmpKhamBenhChiDinhDichVuPhieu = new JComboBox<>(new String[]{""});
        cmpKhamBenhChiDinhDichVuPhieu.setPreferredSize(new Dimension(75, 22));
        cmpKhamBenhChiDinhDichVuPhieu.setBackground(Color.WHITE);
        pnlKhamBenhChiDinhDichVuPhieuDieuTri.add(lblKhamBenhChiDinhDichVuPhieuDieuTri);
        pnlKhamBenhChiDinhDichVuPhieuDieuTri.add(cmpKhamBenhChiDinhDichVuPhieu);
        pnlKhamBenhChiDinhDichVuBieuMau.add(pnlKhamBenhChiDinhDichVuPhieuDieuTri, c);

        // Link Thêm phiếu điều trị
        c.gridx = 5; c.gridy = 1; c.weightx = 0;
        JLabel lblKhamBenhChiDinhDichVuThemPhieuDieuTri = new JLabel("<html><u><font color='#0066CC'>Thêm phiếu điều trị</font></u></html>");
        lblKhamBenhChiDinhDichVuThemPhieuDieuTri.setFont(UngDungPhongChu.NHO);
        lblKhamBenhChiDinhDichVuThemPhieuDieuTri.setCursor(new Cursor(Cursor.HAND_CURSOR));
        pnlKhamBenhChiDinhDichVuBieuMau.add(lblKhamBenhChiDinhDichVuThemPhieuDieuTri, c);

        c.gridx = 0; c.gridy = 2; c.weightx = 0;
        JLabel lblKhamBenhChiDinhDichVuPhongThucHien = new JLabel("Phòng thực hiện:");
        lblKhamBenhChiDinhDichVuPhongThucHien.setFont(UngDungPhongChu.NHO);
        pnlKhamBenhChiDinhDichVuBieuMau.add(lblKhamBenhChiDinhDichVuPhongThucHien, c);

        c.gridx = 1; c.gridwidth = 3;
        cmpKhamBenhChiDinhDichVuDangThucHienPhong = new JComboBox<>(new PerformingRoom[]{LUOT_KHAM_KHOA});
        cmpKhamBenhChiDinhDichVuDangThucHienPhong.setName("examination.service.performingRoom");
        cmpKhamBenhChiDinhDichVuDangThucHienPhong.setFont(UngDungPhongChu.NHO);
        lblKhamBenhChiDinhDichVuPhongThucHien.setLabelFor(cmpKhamBenhChiDinhDichVuDangThucHienPhong);
        pnlKhamBenhChiDinhDichVuBieuMau.add(cmpKhamBenhChiDinhDichVuDangThucHienPhong, c);

        return pnlKhamBenhChiDinhDichVuBieuMau;
    }

    // Dựng phần nội dung mục
    private JPanel buildBodySection() {
        JPanel pnlKhamBenhChiDinhDichVuThan = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhDichVuThan.setBackground(Color.WHITE);

        // Dải Tab phụ: [Danh Sách Dịch Vụ] | [Phiếu Chỉ Định]
        JTabbedPane tabKhamBenhChiDinhDichVuTheKhung = new JTabbedPane();
        tabKhamBenhChiDinhDichVuTheKhung.setFont(UngDungPhongChu.NHO_DAM);
        tabKhamBenhChiDinhDichVuTheKhung.setBackground(new Color(230, 238, 248));
        tabKhamBenhChiDinhDichVuTheKhung.setUI(new BasicTabbedPaneUI() {
            // Cài đặt defaults
            @Override
            protected void installDefaults() {
                super.installDefaults();
                tabAreaInsets = new Insets(2, 4, 0, 4);
                contentBorderInsets = new Insets(1, 0, 0, 0);
                tabInsets = new Insets(3, 10, 3, 10);
            }
        });

        // Tab Danh Sách Dịch Vụ
        JPanel pnlKhamBenhChiDinhDichVuNoiDungDichVuThe = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhDichVuNoiDungDichVuThe.setBackground(Color.WHITE);

        JSplitPane splKhamBenhChiDinhDichVuChia = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splKhamBenhChiDinhDichVuChia.setDividerLocation(195);
        splKhamBenhChiDinhDichVuChia.setDividerSize(4);
        splKhamBenhChiDinhDichVuChia.setBorder(BorderFactory.createEmptyBorder());

        // Cột trái: Cây danh mục dịch vụ
        splKhamBenhChiDinhDichVuChia.setLeftComponent(buildCategoryTreePanel());

        // Cột phải: Bảng danh mục dịch vụ + dải dịch vụ đã chọn bên dưới
        splKhamBenhChiDinhDichVuChia.setRightComponent(buildServiceListPanel());

        pnlKhamBenhChiDinhDichVuNoiDungDichVuThe.add(splKhamBenhChiDinhDichVuChia, BorderLayout.CENTER);

        tabKhamBenhChiDinhDichVuTheKhung.addTab("Danh Sách Dịch Vụ", pnlKhamBenhChiDinhDichVuNoiDungDichVuThe);
        tabKhamBenhChiDinhDichVuTheKhung.addTab("Phiếu Chỉ Định", buildOrderedServicesTabPanel());

        tabKhamBenhChiDinhDichVuTheKhung.addChangeListener(e -> {
            if (tabKhamBenhChiDinhDichVuTheKhung.getSelectedIndex() == 1) {
                refreshOrderedServicesForVisit();
            }
        });

        pnlKhamBenhChiDinhDichVuThan.add(tabKhamBenhChiDinhDichVuTheKhung, BorderLayout.CENTER);
        return pnlKhamBenhChiDinhDichVuThan;
    }

    // Dựng ordered các dịch vụ thẻ khung
    private JPanel buildOrderedServicesTabPanel() {
        JPanel pnlKhamBenhChiDinhDichVuNoiDung3 = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhDichVuNoiDung3.setBackground(Color.WHITE);

        JPanel pnlKhamBenhChiDinhDichVuCongCu = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        pnlKhamBenhChiDinhDichVuCongCu.setBackground(new Color(245, 248, 252));
        pnlKhamBenhChiDinhDichVuCongCu.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(210, 218, 228)));

        JButton btnKhamBenhChiDinhDichVuLamMoiPhieu = new JButton("Làm mới phiếu");
        btnKhamBenhChiDinhDichVuLamMoiPhieu.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhChiDinhDichVuLamMoiPhieu.setBackground(Color.WHITE);
        btnKhamBenhChiDinhDichVuLamMoiPhieu.setFocusPainted(false);
        btnKhamBenhChiDinhDichVuLamMoiPhieu.addActionListener(e -> refreshOrderedServicesForVisit());

        JButton btnKhamBenhChiDinhDichVuXemTrongPhieuChiDinh = new JButton("Xem / In Phiếu Chỉ Định", new SaveAndPrintIcon());
        btnKhamBenhChiDinhDichVuXemTrongPhieuChiDinh.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhChiDinhDichVuXemTrongPhieuChiDinh.setBackground(Color.WHITE);
        btnKhamBenhChiDinhDichVuXemTrongPhieuChiDinh.setFocusPainted(false);
        btnKhamBenhChiDinhDichVuXemTrongPhieuChiDinh.addActionListener(e -> openKhamBenhChiDinhDichVuXemTruocBanIn());

        JButton btnKhamBenhChiDinhDichVuHuyChiDinhDaChon = new JButton("Hủy Chỉ Định Đã Chọn");
        btnKhamBenhChiDinhDichVuHuyChiDinhDaChon.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhChiDinhDichVuHuyChiDinhDaChon.setForeground(new Color(185, 25, 25));
        btnKhamBenhChiDinhDichVuHuyChiDinhDaChon.setBackground(Color.WHITE);
        btnKhamBenhChiDinhDichVuHuyChiDinhDaChon.setFocusPainted(false);
        btnKhamBenhChiDinhDichVuHuyChiDinhDaChon.addActionListener(e -> cancelKhamBenhChiDinhDichVuDaChon());

        pnlKhamBenhChiDinhDichVuCongCu.add(btnKhamBenhChiDinhDichVuLamMoiPhieu);
        pnlKhamBenhChiDinhDichVuCongCu.add(btnKhamBenhChiDinhDichVuXemTrongPhieuChiDinh);
        pnlKhamBenhChiDinhDichVuCongCu.add(btnKhamBenhChiDinhDichVuHuyChiDinhDaChon);
        pnlKhamBenhChiDinhDichVuNoiDung3.add(pnlKhamBenhChiDinhDichVuCongCu, BorderLayout.NORTH);

        String[] cols = {
                "Mã Chỉ Định", "Mã Dịch Vụ", "Tên Dịch Vụ", "Nhóm Dịch Vụ",
                "SL", "Đơn Giá", "Thành Tiền", "Trạng Thái", "Thời Gian Chỉ Định"
        };
        daChiDinhMoHinhBang = new DefaultTableModel(cols, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        tblKhamBenhChiDinhDichVuDaChiDinhDichVu = new JTable(daChiDinhMoHinhBang);
        tblKhamBenhChiDinhDichVuDaChiDinhDichVu.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        tblKhamBenhChiDinhDichVuDaChiDinhDichVu.setFont(UngDungPhongChu.NHO);
        tblKhamBenhChiDinhDichVuDaChiDinhDichVu.setRowHeight(22);
        tblKhamBenhChiDinhDichVuDaChiDinhDichVu.setShowGrid(true);
        tblKhamBenhChiDinhDichVuDaChiDinhDichVu.setGridColor(new Color(230, 235, 243));
        tblKhamBenhChiDinhDichVuDaChiDinhDichVu.getTableHeader().setFont(UngDungPhongChu.NHO_DAM);
        tblKhamBenhChiDinhDichVuDaChiDinhDichVu.getTableHeader().setBackground(new Color(242, 246, 252));
        tblKhamBenhChiDinhDichVuDaChiDinhDichVu.getColumnModel().getColumn(0).setPreferredWidth(85);
        tblKhamBenhChiDinhDichVuDaChiDinhDichVu.getColumnModel().getColumn(1).setPreferredWidth(100);
        tblKhamBenhChiDinhDichVuDaChiDinhDichVu.getColumnModel().getColumn(2).setPreferredWidth(290);
        tblKhamBenhChiDinhDichVuDaChiDinhDichVu.getColumnModel().getColumn(3).setPreferredWidth(120);
        tblKhamBenhChiDinhDichVuDaChiDinhDichVu.getColumnModel().getColumn(4).setPreferredWidth(45);
        tblKhamBenhChiDinhDichVuDaChiDinhDichVu.getColumnModel().getColumn(5).setPreferredWidth(90);
        tblKhamBenhChiDinhDichVuDaChiDinhDichVu.getColumnModel().getColumn(6).setPreferredWidth(95);
        tblKhamBenhChiDinhDichVuDaChiDinhDichVu.getColumnModel().getColumn(7).setPreferredWidth(110);
        tblKhamBenhChiDinhDichVuDaChiDinhDichVu.getColumnModel().getColumn(8).setPreferredWidth(130);

        JScrollPane scrKhamBenhChiDinhDichVuCuon = new JScrollPane(tblKhamBenhChiDinhDichVuDaChiDinhDichVu);
        scrKhamBenhChiDinhDichVuCuon.setBorder(BorderFactory.createEmptyBorder());
        pnlKhamBenhChiDinhDichVuNoiDung3.add(scrKhamBenhChiDinhDichVuCuon, BorderLayout.CENTER);
        return pnlKhamBenhChiDinhDichVuNoiDung3;
    }

    /** Tải danh sách chỉ định cận lâm sàng đã lưu của lượt khám hiện tại để hiển thị trên tab Phiếu Chỉ Định. */
    public void refreshOrderedServicesForVisit() {
        long generation = ++lanTaiChiDinh;
        if (daChiDinhMoHinhBang == null) {
            return;
        }
        if (cacDichVuThanhVien == null || cacDichVuThanhVien.getServicesByVisit() == null || hienTaiMaLuotKham <= 0) {
            applyOrderedVisitServices(List.of());
            return;
        }
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) {
            applyOrderedVisitServices(List.of());
            return;
        }
        int maLuotKham = hienTaiMaLuotKham;
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(
                auth.idNhanVien(), auth.idVaiTro(), auth.maVaiTro(), auth.idCoSo(),
                auth.idKhoa(), "DESKTOP_UI", java.util.UUID.randomUUID());
        SwingWorker<KetQua<List<DichVuYeuCauDTO>>, Void> tacVuNen = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected KetQua<List<DichVuYeuCauDTO>> doInBackground() {
                return cacDichVuThanhVien.getServicesByVisit().handle(new GetDichVuTheoLuotKhamQuery(maLuotKham, auth, nguoiThucHien));
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                if (generation != lanTaiChiDinh || maLuotKham != hienTaiMaLuotKham
                        || !auth.equals(KhamBenhPhienNguCanh.current())) {
                    return;
                }
                try {
                    KetQua<List<DichVuYeuCauDTO>> res = get();
                    if (res != null && res.isSuccess()) {
                        applyOrderedVisitServices(res.getValue().orElse(List.of()));
                    } else {
                        applyOrderedVisitServices(List.of());
                    }
                } catch (Exception ignored) {
                    applyOrderedVisitServices(List.of());
                }
            }
        };
        tacVuNen.execute();
    }

    /** Đổ danh sách chỉ định đã lưu lên bảng tab `Phiếu Chỉ Định` (hỗ trợ cả unit test). */
    public void applyOrderedVisitServices(List<DichVuYeuCauDTO> orders) {
        daChiDinhLuotKhamCacDichVu.clear();
        if (daChiDinhMoHinhBang == null) {
            return;
        }
        daChiDinhMoHinhBang.setRowCount(0);
        if (orders == null) {
            return;
        }
        Map<Integer, String> anhXaNhom = buildServiceGroupMap();
        for (DichVuYeuCauDTO o : orders) {
            if (o == null || "DA_HUY".equalsIgnoreCase(safeText(o.trangThai(), ""))) {
                continue;
            }
            String loaiChuanHoa = normalizeServiceType(o.loaiDichVu());
            if ("KHAM_BENH".equals(loaiChuanHoa)) {
                continue;
            }
            daChiDinhLuotKhamCacDichVu.add(o);
            BigDecimal qty = o.soLuong() != null ? o.soLuong() : BigDecimal.ONE;
            BigDecimal donGia2 = o.donGia() != null ? o.donGia() : BigDecimal.ZERO;
            BigDecimal thanhTien = donGia2.multiply(qty);
            String tenNhom = anhXaNhom.getOrDefault(o.idDichVu(), serviceTypeDisplayName(loaiChuanHoa));
            String daChiDinhTaiChuoi = o.thoiDiemChiDinh() != null ? o.thoiDiemChiDinh().format(CHI_DINH_THOI_GIAN_BO_DINH_DANG) : "";
            daChiDinhMoHinhBang.addRow(new Object[]{
                    "CLS-" + o.idChiDinh(),
                    safeText(o.maDichVu(), ""),
                    safeText(o.tenDichVu(), ""),
                    tenNhom,
                    qty.stripTrailingZeros().toPlainString(),
                    formatMoney(donGia2),
                    formatMoney(thanhTien),
                    formatOrderedStatus(o.trangThai()),
                    daChiDinhTaiChuoi
            });
        }
    }

    // Xử lý hủy đang chọn ordered các dịch vụ
    private void cancelKhamBenhChiDinhDichVuDaChon() {
        if (tblKhamBenhChiDinhDichVuDaChiDinhDichVu == null) {
            return;
        }
        int[] cacDongDaChon = tblKhamBenhChiDinhDichVuDaChiDinhDichVu.getSelectedRows();
        if (cacDongDaChon == null || cacDongDaChon.length == 0) {
            JOptionPane.showMessageDialog(this,
                    "Vui lòng chọn ít nhất 1 chỉ định trên bảng để hủy.",
                    "Chưa chọn chỉ định", JOptionPane.WARNING_MESSAGE);
            return;
        }
        List<DichVuYeuCauDTO> cacDich = new ArrayList<>();
        for (int r : cacDongDaChon) {
            if (r >= 0 && r < daChiDinhLuotKhamCacDichVu.size()) {
                cacDich.add(daChiDinhLuotKhamCacDichVu.get(r));
            }
        }
        if (cacDich.isEmpty()) {
            return;
        }
        int xacNhan = JOptionPane.showConfirmDialog(this,
                "Bạn có chắc chắn muốn hủy " + cacDich.size() + " chỉ định dịch vụ đã chọn không?\n"
                        + "(Sau khi hủy, bạn có thể sang tab Danh Sách Dịch Vụ để tích chọn lại.)",
                "Xác Nhận Hủy Chỉ Định", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (xacNhan != JOptionPane.YES_OPTION) {
            return;
        }
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null || cacDichVuThanhVien == null || cacDichVuThanhVien.cancelServiceOrder() == null) {
            JOptionPane.showMessageDialog(this,
                    "Phiên làm việc không hợp lệ hoặc dịch vụ hủy chưa sẵn sàng.",
                    "Không thể hủy", JOptionPane.ERROR_MESSAGE);
            return;
        }
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(
                auth.idNhanVien(), auth.idVaiTro(), auth.maVaiTro(), auth.idCoSo(),
                auth.idKhoa(), "DESKTOP_UI", java.util.UUID.randomUUID());

        new SwingWorker<List<String>, Void>() {
            private int soLuongDaHuyThanhVien = 0;

            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<String> doInBackground() {
                List<String> cacLoi = new ArrayList<>();
                for (DichVuYeuCauDTO chiDinh : cacDich) {
                    CancelDichVuYeuCauCommand cmd = new CancelDichVuYeuCauCommand(
                            chiDinh.idChiDinh(), "Hủy để thay đổi chỉ định từ màn hình dịch vụ", auth, nguoiThucHien);
                    KetQua<CancelDichVuYeuCauBienNhan> res = cacDichVuThanhVien.cancelServiceOrder().handle(cmd);
                    if (res != null && res.isSuccess()) {
                        soLuongDaHuyThanhVien++;
                    } else {
                        String msg = res == null ? "Không nhận được kết quả"
                                : res.getError().map(e -> e.thongDiep()).orElse("Không thể hủy");
                        cacLoi.add(safeText(chiDinh.tenDichVu(), "CLS-" + chiDinh.idChiDinh()) + ": " + msg);
                    }
                }
                return cacLoi;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    List<String> cacLoi = get();
                    refreshOrderedServicesForVisit();
                    if (soLuongDaHuyThanhVien > 0 && cacLoi.isEmpty()) {
                        JOptionPane.showMessageDialog(ChiDinhDichVuBieuMau.this,
                                "Đã hủy " + soLuongDaHuyThanhVien + " chỉ định dịch vụ thành công.",
                                "Hủy Chỉ Định", JOptionPane.INFORMATION_MESSAGE);
                    } else if (soLuongDaHuyThanhVien > 0) {
                        JOptionPane.showMessageDialog(ChiDinhDichVuBieuMau.this,
                                "Đã hủy " + soLuongDaHuyThanhVien + " dịch vụ.\nMột số dịch vụ không thể hủy:\n"
                                        + String.join("\n", cacLoi),
                                "Hủy Một Phần", JOptionPane.WARNING_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(ChiDinhDichVuBieuMau.this,
                                cacLoi.isEmpty() ? "Không thể hủy chỉ định đã chọn." : String.join("\n", cacLoi),
                                "Không thể hủy", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ChiDinhDichVuBieuMau.this,
                            "Hủy chỉ định thất bại.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Mở ordered các dịch vụ in xem trước
    private void openKhamBenhChiDinhDichVuXemTruocBanIn() {
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        ClinicalOrderData duLieu =
                PhieuChiDinhCanLamSangXemTruocKhung.fromVisitOrders(
                        hienTaiBenhNhan, daChiDinhLuotKhamCacDichVu, buildServiceGroupMap());
        new PhieuChiDinhCanLamSangInHopThoai(chuSoHuu, duLieu).setVisible(true);
    }

    // Dựng dịch vụ nhóm bản đồ dữ liệu
    private Map<Integer, String> buildServiceGroupMap() {
        Map<Integer, String> anhXa = new LinkedHashMap<>();
        for (ServiceItem phanTu : tatCaCacDichVu) {
            if (phanTu.maDichVuThanhVien > 0 && phanTu.danhMucThanhVien != null && !phanTu.danhMucThanhVien.isBlank()) {
                anhXa.put(phanTu.maDichVuThanhVien, phanTu.danhMucThanhVien);
            }
        }
        return anhXa;
    }

    // Định dạng ordered trạng thái
    private static String formatOrderedStatus(String status) {
        if (status == null || status.isBlank()) {
            return "Đang chờ";
        }
        return switch (status.trim().toUpperCase(Locale.ROOT)) {
            case "DA_CHI_DINH" -> "Đã chỉ định";
            case "DA_TIEP_NHAN" -> "Đã tiếp nhận";
            case "CHO_KET_QUA" -> "Chờ kết quả";
            case "DA_CO_KET_QUA" -> "Đã có kết quả";
            case "DA_HUY" -> "Đã hủy";
            default -> status.trim();
        };
    }

    // Lấy ordered các dịch vụ dòng số lượng
    public int getOrderedServicesRowCount() {
        return daChiDinhMoHinhBang != null ? daChiDinhMoHinhBang.getRowCount() : 0;
    }

    // Khởi tạo master các dịch vụ
    private List<ServiceItem> readServices() {
        List<ServiceItem> daTai = new ArrayList<>();
        try {
            for (var dong : UngDungHandlerFactory.getDanhMucDichVuHandler().getDanhMuc()) {
                BigDecimal donGia = dong.price();
                BigDecimal giaBHYT = dong.insurancePrice();
                String loaiDichVu = dong.type();
                String nhomDichVu = dong.group();
                String giaDaDinhDang = formatMoney(donGia);
                String formattedBhyt = formatMoney(giaBHYT);
                daTai.add(new ServiceItem(
                        dong.id(),
                        loaiDichVu,
                        nhomDichVu,
                        dong.code(),
                        "",
                        dong.name(),
                        0,
                        giaBHYT,
                        donGia,
                        formattedBhyt,
                        giaDaDinhDang,
                        giaDaDinhDang,
                        giaDaDinhDang,
                        "",
                        serviceTypeRoomName(loaiDichVu),
                        false));
            }
        } catch (Exception ex) {
            // Danh mục rỗng và thao tác lưu sẽ báo lỗi nếu không kết nối được CSDL.
        }
        return daTai;
    }

    /** Nạp trực tiếp danh sách dịch vụ vào cây nhóm & bảng (hỗ trợ cả JDBC và unit test). */
    public void loadCatalogItems(List<ServiceItem> items) {
        tatCaCacDichVu.clear();
        cacDichVuDaLocHienTai.clear();
        daChonCacDichVu.clear();
        if (items != null) {
            tatCaCacDichVu.addAll(items);
        }
        rebuildCategoryTreeModel();
        locKhamBenhChiDinhDichVuTheoBoLoc();
        rebuildSelectedBar();
        updateFinancialTotals();
    }

    // Dựng nhóm danh mục cây danh mục khung
    private JPanel buildCategoryTreePanel() {
        JPanel pnlKhamBenhChiDinhDichVuNoiDung2 = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhDichVuNoiDung2.setBackground(Color.WHITE);
        pnlKhamBenhChiDinhDichVuNoiDung2.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(210, 218, 228)));

        // Hàng tiêu đề chọn "Tất cả dịch vụ (N)" màu xanh dương
        JPanel pnlKhamBenhChiDinhDichVuTren = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhDichVuTren.setBackground(new Color(0, 120, 215));
        pnlKhamBenhChiDinhDichVuTren.setPreferredSize(new Dimension(195, 24));
        pnlKhamBenhChiDinhDichVuTren.setBorder(new EmptyBorder(3, 8, 3, 6));
        pnlKhamBenhChiDinhDichVuTren.setCursor(new Cursor(Cursor.HAND_CURSOR));

        lblKhamBenhChiDinhDichVuTatCaCategories = new JLabel("Tất cả dịch vụ (" + tatCaCacDichVu.size() + ")");
        lblKhamBenhChiDinhDichVuTatCaCategories.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhChiDinhDichVuTatCaCategories.setForeground(Color.WHITE);
        pnlKhamBenhChiDinhDichVuTren.add(lblKhamBenhChiDinhDichVuTatCaCategories, BorderLayout.WEST);

        pnlKhamBenhChiDinhDichVuTren.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                if (treKhamBenhChiDinhDichVuDanhMucCay != null) {
                    treKhamBenhChiDinhDichVuDanhMucCay.clearSelection();
                }
                hienTaiDanhMucNutCay = null;
                locKhamBenhChiDinhDichVuTheoDanhMuc("Tất cả");
            }
        });

        pnlKhamBenhChiDinhDichVuNoiDung2.add(pnlKhamBenhChiDinhDichVuTren, BorderLayout.NORTH);

        moHinhDanhMucCay = new DefaultTreeModel(new DefaultMutableTreeNode("Đang tải..."));
        treKhamBenhChiDinhDichVuDanhMucCay = new JTree(moHinhDanhMucCay);
        treKhamBenhChiDinhDichVuDanhMucCay.setFont(UngDungPhongChu.NHO);
        treKhamBenhChiDinhDichVuDanhMucCay.setRootVisible(true);
        treKhamBenhChiDinhDichVuDanhMucCay.setRowHeight(21);

        DefaultTreeCellRenderer rdrKhamBenhChiDinhDichVuBoVe = new DefaultTreeCellRenderer();
        rdrKhamBenhChiDinhDichVuBoVe.setLeafIcon(null);
        rdrKhamBenhChiDinhDichVuBoVe.setOpenIcon(null);
        rdrKhamBenhChiDinhDichVuBoVe.setClosedIcon(null);
        rdrKhamBenhChiDinhDichVuBoVe.setBackgroundSelectionColor(new Color(0, 120, 215));
        rdrKhamBenhChiDinhDichVuBoVe.setTextSelectionColor(Color.WHITE);
        rdrKhamBenhChiDinhDichVuBoVe.setBorderSelectionColor(new Color(0, 120, 215));
        treKhamBenhChiDinhDichVuDanhMucCay.setCellRenderer(rdrKhamBenhChiDinhDichVuBoVe);

        treKhamBenhChiDinhDichVuDanhMucCay.addTreeSelectionListener(e -> {
            DefaultMutableTreeNode nutCay = (DefaultMutableTreeNode) treKhamBenhChiDinhDichVuDanhMucCay.getLastSelectedPathComponent();
            if (nutCay != null) {
                Object nguoiDungDoiTuong = nutCay.getUserObject();
                if (nguoiDungDoiTuong instanceof CategoryNodeData duLieu) {
                    hienTaiDanhMucNutCay = duLieu;
                    this.hienTaiDanhMucBoLoc = duLieu.nhanThanhVien;
                    locKhamBenhChiDinhDichVuTheoBoLoc();
                } else if (nguoiDungDoiTuong != null) {
                    hienTaiDanhMucNutCay = null;
                    locKhamBenhChiDinhDichVuTheoDanhMuc(nguoiDungDoiTuong.toString());
                }
            }
        });

        rebuildCategoryTreeModel();

        JScrollPane scrKhamBenhChiDinhDichVuCuon2 = new JScrollPane(treKhamBenhChiDinhDichVuDanhMucCay);
        scrKhamBenhChiDinhDichVuCuon2.setBorder(BorderFactory.createEmptyBorder());
        pnlKhamBenhChiDinhDichVuNoiDung2.add(scrKhamBenhChiDinhDichVuCuon2, BorderLayout.CENTER);

        return pnlKhamBenhChiDinhDichVuNoiDung2;
    }

    // Xử lý prefer chẩn đoán hình ảnh nhóm danh mục
    public void preferImagingCategory(boolean preferImagingCategory) {
        this.uuTienChanDoanHinhAnhDanhMuc = preferImagingCategory;
        rebuildCategoryTreeModel();
        locKhamBenhChiDinhDichVuTheoBoLoc();
    }

    // Dựng lại nhóm danh mục cây danh mục mô hình dữ liệu
    private void rebuildCategoryTreeModel() {
        if (lblKhamBenhChiDinhDichVuTatCaCategories != null) {
            lblKhamBenhChiDinhDichVuTatCaCategories.setText("Tất cả dịch vụ (" + tatCaCacDichVu.size() + ")");
        }
        if (moHinhDanhMucCay == null || treKhamBenhChiDinhDichVuDanhMucCay == null) {
            return;
        }

        DefaultMutableTreeNode goc = new DefaultMutableTreeNode(
                new CategoryNodeData(CategoryLevel.ALL, null, null, tatCaCacDichVu.size()));

        Map<String, Map<String, Integer>> daNhomCacSoLuong = new LinkedHashMap<>();
        Map<String, Integer> loaiCacSoLuong = new LinkedHashMap<>();
        for (ServiceItem phanTu : tatCaCacDichVu) {
            String khoaLoai = normalizeServiceType(phanTu.loaiDichVuThanhVien);
            String khoaNhom = phanTu.danhMucThanhVien != null && !phanTu.danhMucThanhVien.isBlank() ? phanTu.danhMucThanhVien : "Khác";
            loaiCacSoLuong.merge(khoaLoai, 1, Integer::sum);
            daNhomCacSoLuong.computeIfAbsent(khoaLoai, k -> new LinkedHashMap<>())
                    .merge(khoaNhom, 1, Integer::sum);
        }

        TreePath macDinhLuaChon = new TreePath(goc.getPath());
        boolean dauTienNhomDaChon = false;
        TreePath chanDoanHinhAnhLuaChon = null;

        for (Map.Entry<String, Map<String, Integer>> loaiBanGhi : daNhomCacSoLuong.entrySet()) {
            String khoaLoai = loaiBanGhi.getKey();
            int tongLoai = loaiCacSoLuong.getOrDefault(khoaLoai, 0);
            DefaultMutableTreeNode loaiNutCay = new DefaultMutableTreeNode(
                    new CategoryNodeData(CategoryLevel.TYPE, khoaLoai, null, tongLoai));
            goc.add(loaiNutCay);
            if ("CDHA".equals(khoaLoai)) chanDoanHinhAnhLuaChon = new TreePath(loaiNutCay.getPath());

            for (Map.Entry<String, Integer> nhomBanGhi : loaiBanGhi.getValue().entrySet()) {
                DefaultMutableTreeNode nhomNutCay = new DefaultMutableTreeNode(
                        new CategoryNodeData(CategoryLevel.GROUP, khoaLoai, nhomBanGhi.getKey(), nhomBanGhi.getValue()));
                loaiNutCay.add(nhomNutCay);
                if (!dauTienNhomDaChon) {
                    macDinhLuaChon = new TreePath(nhomNutCay.getPath());
                    dauTienNhomDaChon = true;
                }
            }
        }

        if (uuTienChanDoanHinhAnhDanhMuc && chanDoanHinhAnhLuaChon != null) macDinhLuaChon = chanDoanHinhAnhLuaChon;
        moHinhDanhMucCay.setRoot(goc);
        moHinhDanhMucCay.reload();
        for (int i = 0; i < treKhamBenhChiDinhDichVuDanhMucCay.getRowCount(); i++) {
            treKhamBenhChiDinhDichVuDanhMucCay.expandRow(i);
        }
        treKhamBenhChiDinhDichVuDanhMucCay.setSelectionPath(macDinhLuaChon);
        DefaultMutableTreeNode daChonNutCay = (DefaultMutableTreeNode) macDinhLuaChon.getLastPathComponent();
        if (daChonNutCay != null && daChonNutCay.getUserObject() instanceof CategoryNodeData duLieu) {
            hienTaiDanhMucNutCay = duLieu;
            hienTaiDanhMucBoLoc = duLieu.nhanThanhVien;
        } else {
            hienTaiDanhMucNutCay = null;
            hienTaiDanhMucBoLoc = "Tất cả";
        }
    }

    // Dựng dịch vụ danh sách khung
    private JPanel buildServiceListPanel() {
        JPanel pnlKhamBenhChiDinhDichVuNoiDung = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhDichVuNoiDung.setBackground(Color.WHITE);

        // Hàng Tìm Kiếm (Ctrl+F) phía trên bảng danh mục
        JPanel pnlKhamBenhChiDinhDichVuTimKiem = new JPanel(new BorderLayout(4, 0));
        pnlKhamBenhChiDinhDichVuTimKiem.setBackground(Color.WHITE);
        pnlKhamBenhChiDinhDichVuTimKiem.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(210, 218, 228)),
                new EmptyBorder(3, 8, 3, 8)
        ));
        pnlKhamBenhChiDinhDichVuTimKiem.setPreferredSize(new Dimension(800, 26));

        txtKhamBenhChiDinhDichVuTimKiem = new JTextField(TIM_KIEM_CHO_TRONG);
        txtKhamBenhChiDinhDichVuTimKiem.setFont(UngDungPhongChu.NHO);
        txtKhamBenhChiDinhDichVuTimKiem.setForeground(new Color(115, 120, 130));
        txtKhamBenhChiDinhDichVuTimKiem.setBorder(BorderFactory.createEmptyBorder());
        txtKhamBenhChiDinhDichVuTimKiem.addFocusListener(new FocusAdapter() {
            // Xử lý khi ô nhập nhận tiêu điểm
            @Override
            public void focusGained(FocusEvent e) {
                if (TIM_KIEM_CHO_TRONG.equals(txtKhamBenhChiDinhDichVuTimKiem.getText())) {
                    txtKhamBenhChiDinhDichVuTimKiem.setText("");
                    txtKhamBenhChiDinhDichVuTimKiem.setForeground(new Color(25, 30, 40));
                }
            }

            // Xử lý khi ô nhập mất tiêu điểm
            @Override
            public void focusLost(FocusEvent e) {
                if (txtKhamBenhChiDinhDichVuTimKiem.getText().trim().isEmpty()) {
                    txtKhamBenhChiDinhDichVuTimKiem.setText(TIM_KIEM_CHO_TRONG);
                    txtKhamBenhChiDinhDichVuTimKiem.setForeground(new Color(115, 120, 130));
                }
            }
        });
        txtKhamBenhChiDinhDichVuTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { locKhamBenhChiDinhDichVuTheoBoLoc(); }
            @Override public void removeUpdate(DocumentEvent e) { locKhamBenhChiDinhDichVuTheoBoLoc(); }
            @Override public void changedUpdate(DocumentEvent e) { locKhamBenhChiDinhDichVuTheoBoLoc(); }
        });

        JLabel lblKhamBenhChiDinhDichVuTimKiemBieuTuong = new JLabel("🔍");
        lblKhamBenhChiDinhDichVuTimKiemBieuTuong.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblKhamBenhChiDinhDichVuTimKiemBieuTuong.setCursor(new Cursor(Cursor.HAND_CURSOR));

        pnlKhamBenhChiDinhDichVuTimKiem.add(txtKhamBenhChiDinhDichVuTimKiem, BorderLayout.CENTER);
        pnlKhamBenhChiDinhDichVuTimKiem.add(lblKhamBenhChiDinhDichVuTimKiemBieuTuong, BorderLayout.EAST);
        pnlKhamBenhChiDinhDichVuNoiDung.add(pnlKhamBenhChiDinhDichVuTimKiem, BorderLayout.NORTH);

        // Bảng danh mục dịch vụ 10 cột khớp 100% ảnh chụp
        String[] cols = {
                "Mã Dịch Vụ", "PD", "Tên Dịch Vụ", "SL", "Giá BHYT",
                "Giá Viện Phí", "Giá Dịch Vụ", "Cần nộp", "Đối Tượng", "Phòng Thực Hiện"
        };

        moHinhBang = new DefaultTableModel(cols, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        tblKhamBenhChiDinhDichVuDichVu = new JTable(moHinhBang);
        tblKhamBenhChiDinhDichVuDichVu.setFont(UngDungPhongChu.NHO);
        tblKhamBenhChiDinhDichVuDichVu.setRowHeight(21);
        tblKhamBenhChiDinhDichVuDichVu.setShowGrid(true);
        tblKhamBenhChiDinhDichVuDichVu.setGridColor(new Color(230, 235, 243));
        tblKhamBenhChiDinhDichVuDichVu.setSelectionBackground(new Color(254, 235, 235));
        tblKhamBenhChiDinhDichVuDichVu.setSelectionForeground(new Color(185, 25, 25));

        JTableHeader thdKhamBenhChiDinhDichVuTieuDe = tblKhamBenhChiDinhDichVuDichVu.getTableHeader();
        thdKhamBenhChiDinhDichVuTieuDe.setFont(UngDungPhongChu.NHO_DAM);
        thdKhamBenhChiDinhDichVuTieuDe.setBackground(new Color(242, 246, 252));
        thdKhamBenhChiDinhDichVuTieuDe.setForeground(new Color(30, 35, 45));
        thdKhamBenhChiDinhDichVuTieuDe.setPreferredSize(new Dimension(800, 24));
        thdKhamBenhChiDinhDichVuTieuDe.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 214, 226)));

        // Custom Renderer: Hỗ trợ hiển thị checkbox và đổi màu đỏ toàn dòng khi dịch vụ được chọn
        DefaultTableCellRenderer rdrKhamBenhChiDinhDichVuChungBoVe = new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblKhamBenhChiDinhDichVuBang, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int col) {
                JLabel lblKhamBenhChiDinhDichVuThongTin2 = (JLabel) super.getTableCellRendererComponent(tblKhamBenhChiDinhDichVuBang, value, isSelected, hasFocus, row, col);
                lblKhamBenhChiDinhDichVuThongTin2.setFont(UngDungPhongChu.NHO);

                boolean laDaKiemTra = false;
                if (row >= 0 && row < cacDichVuDaLocHienTai.size()) {
                    laDaKiemTra = cacDichVuDaLocHienTai.get(row).laDaChonThanhVien;
                }

                if (laDaKiemTra) {
                    lblKhamBenhChiDinhDichVuThongTin2.setForeground(new Color(185, 25, 25)); // Toàn bộ chữ màu đỏ tươi chuẩn ảnh mẫu
                    if (isSelected) {
                        lblKhamBenhChiDinhDichVuThongTin2.setBackground(new Color(254, 235, 235));
                    } else {
                        lblKhamBenhChiDinhDichVuThongTin2.setBackground(new Color(255, 248, 248));
                    }
                } else {
                    if (isSelected) {
                        lblKhamBenhChiDinhDichVuThongTin2.setBackground(new Color(214, 232, 255));
                        lblKhamBenhChiDinhDichVuThongTin2.setForeground(new Color(15, 20, 25));
                    } else {
                        lblKhamBenhChiDinhDichVuThongTin2.setBackground(Color.WHITE);
                        lblKhamBenhChiDinhDichVuThongTin2.setForeground(new Color(30, 35, 45));
                    }
                }

                if (col == 0) {
                    lblKhamBenhChiDinhDichVuThongTin2.setText((laDaKiemTra ? "  ☑ " : "  ☐ ") + (value != null ? value.toString() : ""));
                    lblKhamBenhChiDinhDichVuThongTin2.setHorizontalAlignment(SwingConstants.LEFT);
                } else if (col == 1 || col == 3 || col == 8) {
                    lblKhamBenhChiDinhDichVuThongTin2.setHorizontalAlignment(SwingConstants.CENTER);
                } else if (col >= 4 && col <= 7) {
                    lblKhamBenhChiDinhDichVuThongTin2.setHorizontalAlignment(SwingConstants.RIGHT);
                } else {
                    lblKhamBenhChiDinhDichVuThongTin2.setHorizontalAlignment(SwingConstants.LEFT);
                }

                return lblKhamBenhChiDinhDichVuThongTin2;
            }
        };

        for (int i = 0; i < tblKhamBenhChiDinhDichVuDichVu.getColumnCount(); i++) {
            tblKhamBenhChiDinhDichVuDichVu.getColumnModel().getColumn(i).setCellRenderer(rdrKhamBenhChiDinhDichVuChungBoVe);
        }

        tblKhamBenhChiDinhDichVuDichVu.getColumnModel().getColumn(0).setPreferredWidth(105);
        tblKhamBenhChiDinhDichVuDichVu.getColumnModel().getColumn(1).setPreferredWidth(35);
        tblKhamBenhChiDinhDichVuDichVu.getColumnModel().getColumn(1).setMaxWidth(40);
        tblKhamBenhChiDinhDichVuDichVu.getColumnModel().getColumn(2).setPreferredWidth(310);
        tblKhamBenhChiDinhDichVuDichVu.getColumnModel().getColumn(3).setPreferredWidth(35);
        tblKhamBenhChiDinhDichVuDichVu.getColumnModel().getColumn(3).setMaxWidth(45);
        tblKhamBenhChiDinhDichVuDichVu.getColumnModel().getColumn(4).setPreferredWidth(70);
        tblKhamBenhChiDinhDichVuDichVu.getColumnModel().getColumn(5).setPreferredWidth(80);
        tblKhamBenhChiDinhDichVuDichVu.getColumnModel().getColumn(6).setPreferredWidth(70);
        tblKhamBenhChiDinhDichVuDichVu.getColumnModel().getColumn(7).setPreferredWidth(60);
        tblKhamBenhChiDinhDichVuDichVu.getColumnModel().getColumn(8).setPreferredWidth(65);
        tblKhamBenhChiDinhDichVuDichVu.getColumnModel().getColumn(9).setPreferredWidth(150);

        // Bắt sự kiện click chuột: click chọn dịch vụ -> thêm vào dải bên dưới, click chuột phải -> mở menu
        tblKhamBenhChiDinhDichVuDichVu.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    int r = tblKhamBenhChiDinhDichVuDichVu.rowAtPoint(e.getPoint());
                    if (r >= 0 && r < cacDichVuDaLocHienTai.size()) {
                        ServiceItem phanTu = cacDichVuDaLocHienTai.get(r);
                        toggleServiceSelection(phanTu);
                    }
                }
            }

            // Xử lý khi người dùng giữ chuột
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.isPopupTrigger() || SwingUtilities.isRightMouseButton(e)) {
                    xuLyKhamBenhChiDinhDichVuNhanPhai(e);
                }
            }

            // Xử lý khi người dùng thả chuột
            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.isPopupTrigger() || SwingUtilities.isRightMouseButton(e)) {
                    xuLyKhamBenhChiDinhDichVuNhanPhai(e);
                }
            }
        });

        JScrollPane scrKhamBenhChiDinhDichVuCuon3 = new JScrollPane(tblKhamBenhChiDinhDichVuDichVu);
        scrKhamBenhChiDinhDichVuCuon3.setBorder(BorderFactory.createEmptyBorder());
        pnlKhamBenhChiDinhDichVuNoiDung.add(scrKhamBenhChiDinhDichVuCuon3, BorderLayout.CENTER);

        // Dải dịch vụ đã chọn bên dưới bảng: hiển thị động các dịch vụ đã chọn
        pnlKhamBenhChiDinhDichVuDaChon = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 4));
        pnlKhamBenhChiDinhDichVuDaChon.setBackground(Color.WHITE);
        pnlKhamBenhChiDinhDichVuDaChon.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(215, 222, 232)));

        // Nạp dữ liệu ban đầu theo node mặc định của cây danh mục
        locKhamBenhChiDinhDichVuTheoBoLoc();
        rebuildSelectedBar();

        pnlKhamBenhChiDinhDichVuNoiDung.add(pnlKhamBenhChiDinhDichVuDaChon, BorderLayout.SOUTH);

        return pnlKhamBenhChiDinhDichVuNoiDung;
    }

    // Lọc các dịch vụ theo nhóm danh mục
    public void locKhamBenhChiDinhDichVuTheoDanhMuc(String categoryName) {
        String daChuanHoaBoLoc = categoryName != null ? categoryName.trim() : "Tất cả";
        this.hienTaiDanhMucBoLoc = daChuanHoaBoLoc;
        if ("Tất cả".equalsIgnoreCase(daChuanHoaBoLoc)
                || daChuanHoaBoLoc.startsWith("Tất cả dịch vụ")
                || daChuanHoaBoLoc.startsWith("Dịch vụ cận lâm sàng")) {
            this.hienTaiDanhMucNutCay = null;
        } else {
            this.hienTaiDanhMucNutCay = findMatchingCategoryNode(daChuanHoaBoLoc);
        }
        locKhamBenhChiDinhDichVuTheoBoLoc();
    }

    /** Áp dụng đồng thời bộ lọc cây danh mục bên trái và từ khóa tìm kiếm trên bảng dịch vụ. */
    public void locKhamBenhChiDinhDichVuTheoBoLoc() {
        cacDichVuDaLocHienTai.clear();
        String truyVan = activeSearchQuery();

        for (ServiceItem phanTu : tatCaCacDichVu) {
            if (!matchesCategory(phanTu)) {
                continue;
            }
            if (!truyVan.isEmpty() && !matchesSearch(phanTu, truyVan)) {
                continue;
            }
            cacDichVuDaLocHienTai.add(phanTu);
        }

        refreshTableRows();
    }

    // Tìm matching nhóm danh mục mục cây
    private CategoryNodeData findMatchingCategoryNode(String rawCategoryName) {
        String tenDaLamSach = stripCountSuffix(rawCategoryName);
        for (ServiceItem phanTu : tatCaCacDichVu) {
            if (tenDaLamSach.equalsIgnoreCase(phanTu.danhMucThanhVien)) {
                return new CategoryNodeData(CategoryLevel.GROUP, normalizeServiceType(phanTu.loaiDichVuThanhVien), phanTu.danhMucThanhVien, 0);
            }
            String loaiHienThi = serviceTypeDisplayName(normalizeServiceType(phanTu.loaiDichVuThanhVien));
            if (tenDaLamSach.equalsIgnoreCase(loaiHienThi) || tenDaLamSach.equalsIgnoreCase(normalizeServiceType(phanTu.loaiDichVuThanhVien))) {
                return new CategoryNodeData(CategoryLevel.TYPE, normalizeServiceType(phanTu.loaiDichVuThanhVien), null, 0);
            }
        }
        return new CategoryNodeData(CategoryLevel.GROUP, null, tenDaLamSach, 0);
    }

    // Xử lý matches nhóm danh mục
    private boolean matchesCategory(ServiceItem item) {
        if (hienTaiDanhMucNutCay != null) {
            return switch (hienTaiDanhMucNutCay.mucThanhVien) {
                case ALL -> true;
                case TYPE -> normalizeServiceType(item.loaiDichVuThanhVien).equalsIgnoreCase(hienTaiDanhMucNutCay.loaiDichVuThanhVien);
                case GROUP -> (hienTaiDanhMucNutCay.loaiDichVuThanhVien == null
                        || normalizeServiceType(item.loaiDichVuThanhVien).equalsIgnoreCase(hienTaiDanhMucNutCay.loaiDichVuThanhVien))
                        && item.danhMucThanhVien.equalsIgnoreCase(hienTaiDanhMucNutCay.tenNhomThanhVien);
            };
        }
        if (hienTaiDanhMucBoLoc == null || hienTaiDanhMucBoLoc.isBlank()
                || "Tất cả".equalsIgnoreCase(hienTaiDanhMucBoLoc)
                || hienTaiDanhMucBoLoc.startsWith("Tất cả dịch vụ")
                || hienTaiDanhMucBoLoc.startsWith("Dịch vụ cận lâm sàng")) {
            return true;
        }
        String daLamSachBoLoc = stripCountSuffix(hienTaiDanhMucBoLoc);
        return item.danhMucThanhVien.equalsIgnoreCase(daLamSachBoLoc)
                || normalizeServiceType(item.loaiDichVuThanhVien).equalsIgnoreCase(daLamSachBoLoc)
                || serviceTypeDisplayName(normalizeServiceType(item.loaiDichVuThanhVien)).equalsIgnoreCase(daLamSachBoLoc);
    }

    // Xử lý matches tìm kiếm
    private boolean matchesSearch(ServiceItem item, String query) {
        return item.maThanhVien.toLowerCase(Locale.ROOT).contains(query)
                || item.tenThanhVien.toLowerCase(Locale.ROOT).contains(query)
                || item.danhMucThanhVien.toLowerCase(Locale.ROOT).contains(query);
    }

    // Xử lý đang hoạt động tìm kiếm truy vấn
    private String activeSearchQuery() {
        if (txtKhamBenhChiDinhDichVuTimKiem == null) {
            return "";
        }
        String vanBan = txtKhamBenhChiDinhDichVuTimKiem.getText();
        if (vanBan == null || vanBan.isBlank() || TIM_KIEM_CHO_TRONG.equals(vanBan.trim())) {
            return "";
        }
        return vanBan.trim().toLowerCase(Locale.ROOT);
    }

    // Xử lý strip số lượng suffix
    private static String stripCountSuffix(String text) {
        if (text == null) {
            return "";
        }
        int idx = text.lastIndexOf(" (");
        if (idx > 0 && text.endsWith(")")) {
            return text.substring(0, idx).trim();
        }
        return text.trim();
    }

    // Làm mới bảng các dòng
    private void refreshTableRows() {
        if (moHinhBang == null) return;
        moHinhBang.setRowCount(0);

        int chiSoDongDangChon = -1;
        for (int i = 0; i < cacDichVuDaLocHienTai.size(); i++) {
            ServiceItem phanTu = cacDichVuDaLocHienTai.get(i);
            moHinhBang.addRow(new Object[]{
                    phanTu.maThanhVien,
                    phanTu.pd,
                    phanTu.tenThanhVien,
                    String.valueOf(phanTu.soLuongThanhVien2),
                    phanTu.giaBhyt,
                    phanTu.giaVienPhi,
                    phanTu.giaDichVu,
                    phanTu.canNop,
                    phanTu.doiTuong,
                    phanTu.phongThucHien
            });
            if (phanTu.laDaChonThanhVien && phanTu.maThanhVien.equals(maHoatDongDaChonDichVu)) {
                chiSoDongDangChon = i;
            }
        }

        if (chiSoDongDangChon >= 0) {
            tblKhamBenhChiDinhDichVuDichVu.setRowSelectionInterval(chiSoDongDangChon, chiSoDongDangChon);
        } else if (tblKhamBenhChiDinhDichVuDichVu.getRowCount() > 0) {
            for (int i = 0; i < cacDichVuDaLocHienTai.size(); i++) {
                if (cacDichVuDaLocHienTai.get(i).laDaChonThanhVien) {
                    tblKhamBenhChiDinhDichVuDichVu.setRowSelectionInterval(i, i);
                    break;
                }
            }
        }
        tblKhamBenhChiDinhDichVuDichVu.repaint();
    }

    // Bật tắt dịch vụ vùng chọn
    public void toggleServiceSelection(ServiceItem item) {
        if (item == null) {
            return;
        }
        item.laDaChonThanhVien = !item.laDaChonThanhVien;
        if (item.laDaChonThanhVien) {
            item.soLuongThanhVien2 = Math.max(1, item.soLuongThanhVien2);
            item.doiTuong = hienTaiBenhNhanCoBhyt ? "BHYT" : "Thu phí";
            BigDecimal phaiTra = calculatePayableUnitPrice(item);
            item.canNop = formatMoney(phaiTra.multiply(BigDecimal.valueOf(item.soLuongThanhVien2)));
            maHoatDongDaChonDichVu = item.maThanhVien;
            if (!daChonCacDichVu.contains(item)) {
                daChonCacDichVu.add(item);
            }
        } else {
            item.soLuongThanhVien2 = 0;
            item.doiTuong = "";
            item.canNop = item.giaDichVu;
            daChonCacDichVu.remove(item);
            if (item.maThanhVien.equals(maHoatDongDaChonDichVu)) {
                maHoatDongDaChonDichVu = daChonCacDichVu.isEmpty() ? null
                        : daChonCacDichVu.get(daChonCacDichVu.size() - 1).maThanhVien;
            }
        }
        refreshTableRows();
        rebuildSelectedBar();
        updateFinancialTotals();
    }

    // Dựng lại đang chọn thanh
    private void rebuildSelectedBar() {
        if (pnlKhamBenhChiDinhDichVuDaChon == null) return;
        pnlKhamBenhChiDinhDichVuDaChon.removeAll();

        for (ServiceItem phanTu : daChonCacDichVu) {
            JLabel lblKhamBenhChiDinhDichVuThongTin = new JLabel("✳ " + phanTu.tenThanhVien);
            lblKhamBenhChiDinhDichVuThongTin.setFont(UngDungPhongChu.NHO_DAM);
            lblKhamBenhChiDinhDichVuThongTin.setForeground(new Color(0, 110, 210));
            lblKhamBenhChiDinhDichVuThongTin.setCursor(new Cursor(Cursor.HAND_CURSOR));

            lblKhamBenhChiDinhDichVuThongTin.addMouseListener(new MouseAdapter() {
                // Xử lý khi người dùng nhấn chuột
                @Override
                public void mouseClicked(MouseEvent e) {
                    selectVaSuaKhamBenhChiDinhDichVu(phanTu.maThanhVien, lblKhamBenhChiDinhDichVuThongTin);
                }

                // Xử lý khi người dùng giữ chuột
                @Override
                public void mousePressed(MouseEvent e) {
                    if (e.isPopupTrigger() || SwingUtilities.isRightMouseButton(e)) {
                        selectVaSuaKhamBenhChiDinhDichVu(phanTu.maThanhVien, lblKhamBenhChiDinhDichVuThongTin);
                    }
                }

                // Xử lý khi người dùng thả chuột
                @Override
                public void mouseReleased(MouseEvent e) {
                    if (e.isPopupTrigger() || SwingUtilities.isRightMouseButton(e)) {
                        selectVaSuaKhamBenhChiDinhDichVu(phanTu.maThanhVien, lblKhamBenhChiDinhDichVuThongTin);
                    }
                }

                // Xử lý khi chuột đi vào vùng giao diện
                @Override
                public void mouseEntered(MouseEvent e) {
                    lblKhamBenhChiDinhDichVuThongTin.setForeground(new Color(0, 60, 170));
                }

                // Xử lý khi chuột rời khỏi vùng giao diện
                @Override
                public void mouseExited(MouseEvent e) {
                    lblKhamBenhChiDinhDichVuThongTin.setForeground(new Color(0, 110, 210));
                }
            });

            pnlKhamBenhChiDinhDichVuDaChon.add(lblKhamBenhChiDinhDichVuThongTin);

            if ("DV_LIQUI".equals(phanTu.maThanhVien)) {
                lblKhamBenhChiDinhDichVuLiqui = lblKhamBenhChiDinhDichVuThongTin;
            } else if ("DV_KCBLC012".equals(phanTu.maThanhVien)) {
                lblKhamBenhChiDinhDichVuAmh = lblKhamBenhChiDinhDichVuThongTin;
            }
        }

        pnlKhamBenhChiDinhDichVuDaChon.revalidate();
        pnlKhamBenhChiDinhDichVuDaChon.repaint();
    }

    // Cập nhật financial totals
    private void updateFinancialTotals() {
        if (lblKhamBenhChiDinhDichVuChiPhi == null || lblKhamBenhChiDinhDichVuBenhNhan == null || lblKhamBenhChiDinhDichVuConDu == null) return;

        var cacDongChiTiet = daChonCacDichVu.stream()
                .map(item -> new ChiPhiChiDinhDichVu.Dong(item.giaTriDonGia, item.giaTriBhytGia, item.soLuongThanhVien2))
                .toList();
        var cacTong = ChiPhiChiDinhDichVu.calculateTongChiPhiChiDinhDichVu(cacDongChiTiet, hienTaiBenhNhanCoBhyt, tyLeHienTaiBenhNhanBhyt);
        BigDecimal tongChiPhi = cacTong.chiPhi();
        BigDecimal tongBhytDuocChiTra = cacTong.baoHiem();
        BigDecimal benhNhanPhaiTra = cacTong.benhNhan();

        lblKhamBenhChiDinhDichVuChiPhi.setText("<html>Tổng chi phí: <font color='#CC0000'><b>" + formatMoney(tongChiPhi) + "</b></font></html>");
        if (lblKhamBenhChiDinhDichVuBHYT != null) {
            lblKhamBenhChiDinhDichVuBHYT.setText("BHYT: " + formatMoney(tongBhytDuocChiTra));
        }
        lblKhamBenhChiDinhDichVuBenhNhan.setText("<html>Bệnh nhân: <font color='#CC0000'><b>" + formatMoney(benhNhanPhaiTra) + "</b></font></html>");
        if (lblKhamBenhChiDinhDichVuTamUng != null) {
            lblKhamBenhChiDinhDichVuTamUng.setText("<html>Tạm ứng: <font color='#0044CC'><b>0</b></font></html>");
        }
        if (lblKhamBenhChiDinhDichVuDaThu != null) {
            lblKhamBenhChiDinhDichVuDaThu.setText("<html>Đã thu: <font color='#0044CC'><b>0</b></font></html>");
        }
        lblKhamBenhChiDinhDichVuConDu.setText("<html>Còn phải thu: <font color='#0044CC'><b>" + formatMoney(benhNhanPhaiTra) + "</b></font></html>");
    }

    // Xử lý dòng bên phải bấm chuột
    private void xuLyKhamBenhChiDinhDichVuNhanPhai(MouseEvent e) {
        int r = tblKhamBenhChiDinhDichVuDichVu.rowAtPoint(e.getPoint());
        if (r >= 0 && r < cacDichVuDaLocHienTai.size()) {
            tblKhamBenhChiDinhDichVuDichVu.setRowSelectionInterval(r, r);
            ServiceItem phanTu = cacDichVuDaLocHienTai.get(r);
            DichVuNguCanhMenu cmpKhamBenhChiDinhDichVuTrinhDon = new DichVuNguCanhMenu(phanTu.maThanhVien, phanTu.tenThanhVien, () -> {
                int ketQua = JOptionPane.showConfirmDialog(this,
                        "Bạn có chắc chắn muốn xóa dịch vụ [" + phanTu.maThanhVien + " - " + phanTu.tenThanhVien + "] không?",
                        "Xác Nhận Xóa Dịch Vụ", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (ketQua == JOptionPane.YES_OPTION) {
                    JOptionPane.showMessageDialog(this, "Đã xóa dịch vụ thành công!");
                    toggleServiceSelection(phanTu);
                }
            });
            cmpKhamBenhChiDinhDichVuTrinhDon.show(tblKhamBenhChiDinhDichVuDichVu, e.getX(), e.getY());
        }
    }

    // Dựng phần chân mục
    private JPanel buildFooterSection() {
        JPanel pnlKhamBenhChiDinhDichVuChanTrang = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhDichVuChanTrang.setBackground(new Color(248, 250, 253));
        pnlKhamBenhChiDinhDichVuChanTrang.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(205, 214, 226)));
        pnlKhamBenhChiDinhDichVuChanTrang.setPreferredSize(new Dimension(1000, 48));

        // Bên trái: Thông tin tài chính 2 dòng
        JPanel pnlKhamBenhChiDinhDichVuTaiChinh = new JPanel();
        pnlKhamBenhChiDinhDichVuTaiChinh.setLayout(new BoxLayout(pnlKhamBenhChiDinhDichVuTaiChinh, BoxLayout.Y_AXIS));
        pnlKhamBenhChiDinhDichVuTaiChinh.setOpaque(false);
        pnlKhamBenhChiDinhDichVuTaiChinh.setBorder(new EmptyBorder(4, 10, 4, 10));

        // Dòng 1: Tổng chi phí | BHYT | Miễn giảm DV | Nguồn khác | Bệnh nhân
        JPanel pnlKhamBenhChiDinhDichVuDongChiTiet1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 1));
        pnlKhamBenhChiDinhDichVuDongChiTiet1.setOpaque(false);

        lblKhamBenhChiDinhDichVuChiPhi = new JLabel("<html>Tổng chi phí: <font color='#CC0000'><b>0</b></font></html>");
        lblKhamBenhChiDinhDichVuChiPhi.setFont(UngDungPhongChu.NHO);

        lblKhamBenhChiDinhDichVuBHYT = new JLabel("BHYT: 0");
        lblKhamBenhChiDinhDichVuBHYT.setFont(UngDungPhongChu.NHO);

        JLabel lblKhamBenhChiDinhDichVuMienGiam0 = new JLabel("Miễn giảm DV: 0");
        lblKhamBenhChiDinhDichVuMienGiam0.setFont(UngDungPhongChu.NHO);

        JLabel lblKhamBenhChiDinhDichVuNguonKhac0 = new JLabel("Nguồn khác: 0");
        lblKhamBenhChiDinhDichVuNguonKhac0.setFont(UngDungPhongChu.NHO);

        lblKhamBenhChiDinhDichVuBenhNhan = new JLabel("<html>Bệnh nhân: <font color='#CC0000'><b>0</b></font></html>");
        lblKhamBenhChiDinhDichVuBenhNhan.setFont(UngDungPhongChu.NHO);

        pnlKhamBenhChiDinhDichVuDongChiTiet1.add(lblKhamBenhChiDinhDichVuChiPhi);
        pnlKhamBenhChiDinhDichVuDongChiTiet1.add(lblKhamBenhChiDinhDichVuBHYT);
        pnlKhamBenhChiDinhDichVuDongChiTiet1.add(lblKhamBenhChiDinhDichVuMienGiam0);
        pnlKhamBenhChiDinhDichVuDongChiTiet1.add(lblKhamBenhChiDinhDichVuNguonKhac0);
        pnlKhamBenhChiDinhDichVuDongChiTiet1.add(lblKhamBenhChiDinhDichVuBenhNhan);

        // Dòng 2: Tạm ứng | Đã thu | Miễn giảm HĐ | Còn phải thu
        JPanel pnlKhamBenhChiDinhDichVuDongChiTiet2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 1));
        pnlKhamBenhChiDinhDichVuDongChiTiet2.setOpaque(false);

        lblKhamBenhChiDinhDichVuTamUng = new JLabel("<html>Tạm ứng: <font color='#0044CC'><b>0</b></font></html>");
        lblKhamBenhChiDinhDichVuTamUng.setFont(UngDungPhongChu.NHO);

        lblKhamBenhChiDinhDichVuDaThu = new JLabel("<html>Đã thu: <font color='#0044CC'><b>0</b></font></html>");
        lblKhamBenhChiDinhDichVuDaThu.setFont(UngDungPhongChu.NHO);

        JLabel lblKhamBenhChiDinhDichVuMienGiam02 = new JLabel("Miễn giảm HĐ: 0");
        lblKhamBenhChiDinhDichVuMienGiam02.setFont(UngDungPhongChu.NHO);

        lblKhamBenhChiDinhDichVuConDu = new JLabel("<html>Còn phải thu: <font color='#0044CC'><b>0</b></font></html>");
        lblKhamBenhChiDinhDichVuConDu.setFont(UngDungPhongChu.NHO);

        pnlKhamBenhChiDinhDichVuDongChiTiet2.add(lblKhamBenhChiDinhDichVuTamUng);
        pnlKhamBenhChiDinhDichVuDongChiTiet2.add(lblKhamBenhChiDinhDichVuDaThu);
        pnlKhamBenhChiDinhDichVuDongChiTiet2.add(lblKhamBenhChiDinhDichVuMienGiam02);
        pnlKhamBenhChiDinhDichVuDongChiTiet2.add(lblKhamBenhChiDinhDichVuConDu);

        pnlKhamBenhChiDinhDichVuTaiChinh.add(pnlKhamBenhChiDinhDichVuDongChiTiet1);
        pnlKhamBenhChiDinhDichVuTaiChinh.add(pnlKhamBenhChiDinhDichVuDongChiTiet2);

        // Bên phải: Checkbox [✓] In phiếu thực hiện CLS + [💾 Lưu (Ctrl + S)] + [💾🖨 Lưu + In]
        JPanel pnlKhamBenhChiDinhDichVuPhaiHanhDong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        pnlKhamBenhChiDinhDichVuPhaiHanhDong.setOpaque(false);

        chkKhamBenhChiDinhDichVuInCLS = new JCheckBox("<html>In phiếu<br>thực hiện CLS</html>", true);
        chkKhamBenhChiDinhDichVuInCLS.setFont(UngDungPhongChu.NHO);
        chkKhamBenhChiDinhDichVuInCLS.setOpaque(false);

        JButton btnKhamBenhChiDinhDichVuLuu = new JButton(" Lưu (Ctrl + S)", new FloppyDiskIcon());
        btnKhamBenhChiDinhDichVuLuu.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhChiDinhDichVuLuu.setForeground(new Color(25, 30, 40));
        btnKhamBenhChiDinhDichVuLuu.setBackground(Color.WHITE);
        btnKhamBenhChiDinhDichVuLuu.setFocusPainted(false);
        btnKhamBenhChiDinhDichVuLuu.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhChiDinhDichVuLuu.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(4, 10, 4, 10)
        ));
        btnKhamBenhChiDinhDichVuLuu.addActionListener(e -> saveVaDongKhamBenhChiDinhDichVu(false));

        JButton btnKhamBenhChiDinhDichVuLuuTrong = new JButton(" Lưu + In", new SaveAndPrintIcon());
        btnKhamBenhChiDinhDichVuLuuTrong.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhChiDinhDichVuLuuTrong.setForeground(new Color(25, 30, 40));
        btnKhamBenhChiDinhDichVuLuuTrong.setBackground(Color.WHITE);
        btnKhamBenhChiDinhDichVuLuuTrong.setFocusPainted(false);
        btnKhamBenhChiDinhDichVuLuuTrong.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhChiDinhDichVuLuuTrong.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(4, 10, 4, 10)
        ));
        btnKhamBenhChiDinhDichVuLuuTrong.addActionListener(e -> saveVaDongKhamBenhChiDinhDichVu(true));

        pnlKhamBenhChiDinhDichVuPhaiHanhDong.add(chkKhamBenhChiDinhDichVuInCLS);
        pnlKhamBenhChiDinhDichVuPhaiHanhDong.add(btnKhamBenhChiDinhDichVuLuu);
        pnlKhamBenhChiDinhDichVuPhaiHanhDong.add(btnKhamBenhChiDinhDichVuLuuTrong);

        pnlKhamBenhChiDinhDichVuChanTrang.add(pnlKhamBenhChiDinhDichVuTaiChinh, BorderLayout.WEST);
        pnlKhamBenhChiDinhDichVuChanTrang.add(pnlKhamBenhChiDinhDichVuPhaiHanhDong, BorderLayout.EAST);

        return pnlKhamBenhChiDinhDichVuChanTrang;
    }

    // Xử lý lưu và đóng
    private void saveVaDongKhamBenhChiDinhDichVu(boolean printAfterSave) {
        if (dangLuuCacChiDinh || cacPhongBoTai != null) return;
        if (cacDichVuThanhVien == null || cacDichVuThanhVien.orderService() == null || hienTaiMaLuotKham <= 0) {
            JOptionPane.showMessageDialog(this, "Chưa có lượt khám hoặc dịch vụ lưu hợp lệ.",
                    "Không thể lưu", JOptionPane.ERROR_MESSAGE);
            return;
        }
        List<ServiceItem> cacPhanTuToLuu = resolveItemsToSave();
        if (cacPhanTuToLuu.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn ít nhất một dịch vụ cần chỉ định.",
                    "Thiếu dịch vụ", JOptionPane.WARNING_MESSAGE);
            return;
        }
        var nguCanh = KhamBenhPhienNguCanh.current();
        if (nguCanh == null) {
            JOptionPane.showMessageDialog(this, "Phiên làm việc không hợp lệ. Vui lòng đăng nhập lại.",
                    "Không thể lưu", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String bacSiCacGhiChu = buildOrderNotes();
        int daLuuMaLuotKham = hienTaiMaLuotKham;
        int daLuuMaBacSi = hienTaiMaBacSi;
        Integer phong = performingRoomId();
        dangLuuCacChiDinh = true;

        SwingWorker<KetQua<SaveOrdersOutcome>, Void> tacVuNen = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected KetQua<SaveOrdersOutcome> doInBackground() {
                var cacChiDinh = cacPhanTuToLuu.stream()
                        .map(item -> new DongChiDinh(item.maDichVuThanhVien, item.maThanhVien, item.tenThanhVien, item.loaiDichVuThanhVien,
                                item.soLuongThanhVien2, item.giaTriDonGia))
                        .toList();
                return LuuChiDinhDichVuHandler.save(cacDichVuThanhVien.orderService(), cacDichVuThanhVien.getServicesByVisit(),
                        UngDungHandlerFactory.getDanhMucDichVuHandler()::findIdDichVuTheoMa, daLuuMaLuotKham, daLuuMaBacSi,
                        nguCanh, bacSiCacGhiChu, phong, cacChiDinh);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                dangLuuCacChiDinh = false;
                if (daLuuMaLuotKham != hienTaiMaLuotKham || !nguCanh.equals(KhamBenhPhienNguCanh.current())) return;
                try {
                    KetQua<SaveOrdersOutcome> ketQua2 = get();
                    if (ketQua2 == null || !ketQua2.isSuccess()) {
                        JOptionPane.showMessageDialog(ChiDinhDichVuBieuMau.this,
                                ketQua2 == null ? "Không nhận được kết quả lưu."
                                        : ketQua2.getError().map(error -> error.thongDiep()).orElse("Không thể lưu dịch vụ."),
                                "Không thể lưu dịch vụ", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    SaveOrdersOutcome ketQua3 = ketQua2.getValue().orElseThrow();
                    deleteKhamBenhChiDinhDichVuDaChon();
                    if (ketQua3.cacChiDinhDaTaiLai() != null) {
                        applyOrderedVisitServices(ketQua3.cacChiDinhDaTaiLai());
                    } else {
                        refreshOrderedServicesForVisit();
                    }
                    JOptionPane.showMessageDialog(ChiDinhDichVuBieuMau.this,
                            "Đã lưu " + ketQua3.soBanDaLuu() + " chỉ định dịch vụ.", "Chỉ định dịch vụ",
                            JOptionPane.INFORMATION_MESSAGE);
                    if (printAfterSave) {
                        List<DichVuYeuCauDTO> inCacChiDinh = ketQua3.cacChiDinhDaTaiLai() != null
                                ? new ArrayList<>(daChiDinhLuotKhamCacDichVu)
                                : mergeOrdersForPrint(daChiDinhLuotKhamCacDichVu, ketQua3.cacChiDinhDaLuu());
                        Window chuSoHuu = SwingUtilities.getWindowAncestor(ChiDinhDichVuBieuMau.this);
                        var inDuLieu = PhieuChiDinhCanLamSangXemTruocKhung.fromVisitOrders(
                                hienTaiBenhNhan, inCacChiDinh, buildServiceGroupMap());
                        new PhieuChiDinhCanLamSangInHopThoai(chuSoHuu, inDuLieu).setVisible(true);
                    }
                    if (batDongHamGoiLai != null) batDongHamGoiLai.run();
                    else if (chuSoHuuCuaSoThanhVien != null) chuSoHuuCuaSoThanhVien.dispose();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ChiDinhDichVuBieuMau.this,
                            "Lưu dịch vụ thất bại.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        tacVuNen.execute();
    }

    /** Gộp danh sách chỉ định hiện có và danh sách vừa lưu, không lặp cùng `orderId`. */
    static List<DichVuYeuCauDTO> mergeOrdersForPrint(
            List<DichVuYeuCauDTO> persistedOrders,
            List<DichVuYeuCauDTO> justOrdered) {
        List<DichVuYeuCauDTO> merged = new ArrayList<>();
        java.util.Set<Integer> daXemCacMa = new java.util.HashSet<>();
        if (persistedOrders != null) {
            for (DichVuYeuCauDTO chiDinh : persistedOrders) {
                if (chiDinh == null) continue;
                if (chiDinh.idChiDinh() > 0 && !daXemCacMa.add(chiDinh.idChiDinh())) continue;
                merged.add(chiDinh);
            }
        }
        if (justOrdered != null) {
            for (DichVuYeuCauDTO chiDinh : justOrdered) {
                if (chiDinh == null) continue;
                if (chiDinh.idChiDinh() > 0 && !daXemCacMa.add(chiDinh.idChiDinh())) continue;
                merged.add(chiDinh);
            }
        }
        return merged;
    }

    /** Lấy danh sách dịch vụ cần lưu (ưu tiên các dòng đã tích ☑, fallback dòng đang chọn trên bảng). */
    public List<ServiceItem> resolveItemsToSave() {
        if (!daChonCacDichVu.isEmpty()) {
            return new ArrayList<>(daChonCacDichVu);
        }
        int dong = tblKhamBenhChiDinhDichVuDichVu != null ? tblKhamBenhChiDinhDichVuDichVu.getSelectedRow() : -1;
        if (dong >= 0 && dong < cacDichVuDaLocHienTai.size()) {
            return List.of(cacDichVuDaLocHienTai.get(dong));
        }
        return List.of();
    }

    /** Xây dựng danh sách lệnh chỉ định cho unit test và thao tác lưu. */
    public List<YeuCauDichVuCommand> buildOrderCommands(
            vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh context) {
        List<YeuCauDichVuCommand> cacLenh = new ArrayList<>();
        String cacGhiChu = buildOrderNotes();
        for (ServiceItem phanTu : resolveItemsToSave()) {
            if (phanTu.maDichVuThanhVien > 0) {
                cacLenh.add(new YeuCauDichVuCommand(
                        hienTaiMaLuotKham,
                        phanTu.maDichVuThanhVien,
                        BigDecimal.valueOf(Math.max(1, phanTu.soLuongThanhVien2)),
                        performingRoomId(),
                        cacGhiChu,
                        context,
                        null));
            }
        }
        return cacLenh;
    }

    // Dựng chỉ định ghi chú
    private String buildOrderNotes() {
        String ghiChu = txtKhamBenhChiDinhDichVuPhieuGhiChu != null ? txtKhamBenhChiDinhDichVuPhieuGhiChu.getText().trim() : "";
        return !ghiChu.isEmpty() ? ghiChu : "Chỉ định dịch vụ kỹ thuật từ bàn khám";
    }

    // Xóa trắng đang chọn các dịch vụ
    private void deleteKhamBenhChiDinhDichVuDaChon() {
        for (ServiceItem phanTu : tatCaCacDichVu) {
            phanTu.laDaChonThanhVien = false;
            phanTu.soLuongThanhVien2 = 0;
            phanTu.doiTuong = "";
            phanTu.canNop = phanTu.giaDichVu;
        }
        daChonCacDichVu.clear();
        maHoatDongDaChonDichVu = null;
        refreshTableRows();
        rebuildSelectedBar();
        updateFinancialTotals();
    }

    // Tính toán payable đơn vị tính đơn giá
    private BigDecimal calculatePayableUnitPrice(ServiceItem item) {
        return ChiPhiChiDinhDichVu.calculateTienBenhNhanMoiDonViDichVu(
                item.giaTriDonGia, item.giaTriBhytGia, hienTaiBenhNhanCoBhyt, tyLeHienTaiBenhNhanBhyt);
    }

    // Áp dụng chẩn đoán nội dung chữ
    private void applyDiagnosisText(String diagnosis) {
        String tho = diagnosis != null ? diagnosis.trim() : "";
        if (tho.isEmpty()) {
            txtKhamBenhChiDinhDichVuICDMa.setText("");
            txtKhamBenhChiDinhDichVuICDTen.setText("");
            return;
        }
        int sep = tho.indexOf(" - ");
        if (sep > 0) {
            txtKhamBenhChiDinhDichVuICDMa.setText(tho.substring(0, sep).trim());
            txtKhamBenhChiDinhDichVuICDTen.setText(tho.substring(sep + 3).trim());
        } else {
            txtKhamBenhChiDinhDichVuICDMa.setText("");
            txtKhamBenhChiDinhDichVuICDTen.setText(tho);
        }
    }

    // Lấy giá trị mặc định operator nhãn
    private static String defaultOperatorLabel() {
        var nguCanh2 = KhamBenhPhienNguCanh.current();
        if (nguCanh2 != null && nguCanh2.idNhanVien() > 0) {
            return (nguCanh2.maVaiTro() != null ? nguCanh2.maVaiTro() : "NV") + " #" + nguCanh2.idNhanVien();
        }
        return "Bác sĩ khám";
    }

    // Chuẩn hóa dịch vụ loại
    private static String normalizeServiceType(String rawType) {
        if (rawType == null || rawType.isBlank()) {
            return "XET_NGHIEM";
        }
        return switch (rawType.trim().toUpperCase(Locale.ROOT)) {
            case "CDHA", "CHAN_DOAN_HINH_ANH" -> "CDHA";
            case "DVKHAC", "DICH_VU_KY_THUAT" -> "DVKHAC";
            case "KHAM_BENH", "KHAM" -> "KHAM_BENH";
            default -> "XET_NGHIEM";
        };
    }

    // Xử lý dịch vụ loại display tên
    private static String serviceTypeDisplayName(String serviceType) {
        return switch (normalizeServiceType(serviceType)) {
            case "CDHA" -> "Chẩn đoán hình ảnh";
            case "DVKHAC" -> "Dịch vụ kỹ thuật khác";
            case "KHAM_BENH" -> "Khám bệnh";
            default -> "Xét nghiệm";
        };
    }

    // Xử lý dịch vụ loại phòng khám tên
    private static String serviceTypeRoomName(String serviceType) {
        return switch (normalizeServiceType(serviceType)) {
            case "CDHA" -> "Phòng CĐHA";
            case "DVKHAC" -> "Phòng Thủ thuật";
            case "KHAM_BENH" -> "Phòng Khám";
            default -> "Phòng Xét nghiệm";
        };
    }

    // Phân tích số tiền
    private static BigDecimal parseAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(raw.replace(",", "").trim());
        } catch (NumberFormatException ex) {
            return BigDecimal.ZERO;
        }
    }

    // Định dạng tiền
    private static synchronized String formatMoney(BigDecimal value) {
        if (value == null) {
            return "0";
        }
        return DINH_DANG_TIEN.format(value);
    }

    // Lấy giá trị an toàn nội dung chữ
    private static String safeText(String val, String fallback) {
        return val != null && !val.isBlank() ? val.trim() : fallback;
    }

    // Lấy nhóm danh mục cây danh mục
    public JTree getCategoryTree() {
        return treKhamBenhChiDinhDichVuDanhMucCay;
    }

    // Lấy hiện tại filtered các dịch vụ
    public List<ServiceItem> getCurrentFilteredServices() {
        return List.copyOf(cacDichVuDaLocHienTai);
    }

    // Lấy đang chọn các dịch vụ
    public List<ServiceItem> getSelectedServices() {
        return List.copyOf(daChonCacDichVu);
    }

    // Lấy tìm kiếm ô nhập
    public JTextField getSearchField() {
        return txtKhamBenhChiDinhDichVuTimKiem;
    }

    // Lấy dải tiêu đề bệnh nhân nội dung chữ
    public String getBannerPatientText() {
        return lblKhamBenhChiDinhDichVuThongTinBenhNhan != null ? lblKhamBenhChiDinhDichVuThongTinBenhNhan.getText() : "";
    }

    // Lấy tổng chi phí nhãn nội dung chữ
    public String getTotalCostLabelText() {
        return lblKhamBenhChiDinhDichVuChiPhi != null ? lblKhamBenhChiDinhDichVuChiPhi.getText() : "";
    }

    // Lấy dịch vụ bảng
    public JTable getServiceTable() {
        return tblKhamBenhChiDinhDichVuDichVu;
    }

    // Chọn và sửa dịch vụ
    public void selectVaSuaKhamBenhChiDinhDichVu(String code, JComponent cmpKhamBenhChiDinhDichVuAnchor) {
        this.maHoatDongDaChonDichVu = code;

        // Cuộn tới dòng dịch vụ nếu đang hiển thị trên bảng
        for (int r = 0; r < moHinhBang.getRowCount(); r++) {
            Object val = moHinhBang.getValueAt(r, 0);
            if (code != null && code.equals(val)) {
                tblKhamBenhChiDinhDichVuDichVu.setRowSelectionInterval(r, r);
                tblKhamBenhChiDinhDichVuDichVu.scrollRectToVisible(tblKhamBenhChiDinhDichVuDichVu.getCellRect(r, 0, true));
                break;
            }
        }
        tblKhamBenhChiDinhDichVuDichVu.repaint();

        String tenDichVu = "Dịch vụ " + code;
        ServiceItem dichPhanTu = null;
        for (ServiceItem it : tatCaCacDichVu) {
            if (it.maThanhVien.equals(code)) {
                tenDichVu = it.tenThanhVien;
                dichPhanTu = it;
                break;
            }
        }
        final ServiceItem cuoiPhanTu = dichPhanTu;

        DichVuNguCanhMenu cmpKhamBenhChiDinhDichVuTrinhDon2 = new DichVuNguCanhMenu(code, tenDichVu, () -> {
            int ketQua = JOptionPane.showConfirmDialog(this,
                    "Bạn có chắc chắn muốn xóa dịch vụ [" + code + " - " + (cuoiPhanTu != null ? cuoiPhanTu.tenThanhVien : "") + "] không?",
                    "Xác Nhận Xóa Dịch Vụ", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ketQua == JOptionPane.YES_OPTION) {
                JOptionPane.showMessageDialog(this, "Đã xóa dịch vụ thành công!");
                if (cuoiPhanTu != null) {
                    toggleServiceSelection(cuoiPhanTu);
                }
            }
        });

        if (cmpKhamBenhChiDinhDichVuAnchor != null && cmpKhamBenhChiDinhDichVuAnchor.isShowing()) {
            int cuaSoBatLenY = -cmpKhamBenhChiDinhDichVuTrinhDon2.getPreferredSize().height - 2;
            cmpKhamBenhChiDinhDichVuTrinhDon2.show(cmpKhamBenhChiDinhDichVuAnchor, 0, cuaSoBatLenY);
        }
    }

    // Lấy mục amh
    public JLabel getItemAmh() {
        return lblKhamBenhChiDinhDichVuAmh;
    }

    // Lấy mục liqui
    public JLabel getItemLiqui() {
        return lblKhamBenhChiDinhDichVuLiqui;
    }

    // Tạo phụ thanh công cụ nút bấm
    private JButton createSubToolbarButton(String text, String type, boolean hasDropdown) {
        String nhan = hasDropdown ? text + " ▾" : text;
        Icon bieuTuong;
        switch (type) {
            case "menu":
                bieuTuong = new HamburgerIcon();
                break;
            case "template":
                bieuTuong = new TemplateTagIcon();
                break;
            case "refresh":
                bieuTuong = new ClockRefreshIcon();
                break;
            case "protocol":
                bieuTuong = new ProtocolCheckIcon();
                break;
            default:
                bieuTuong = new TemplateTagIcon();
                break;
        }

        JButton btnKhamBenhChiDinhDichVuThaoTac = new JButton(nhan, bieuTuong);
        btnKhamBenhChiDinhDichVuThaoTac.setFont(UngDungPhongChu.NHO);
        btnKhamBenhChiDinhDichVuThaoTac.setForeground(new Color(30, 35, 45));
        btnKhamBenhChiDinhDichVuThaoTac.setFocusPainted(false);
        btnKhamBenhChiDinhDichVuThaoTac.setContentAreaFilled(false);
        btnKhamBenhChiDinhDichVuThaoTac.setBorder(new EmptyBorder(4, 6, 4, 6));
        btnKhamBenhChiDinhDichVuThaoTac.setCursor(new Cursor(Cursor.HAND_CURSOR));

        btnKhamBenhChiDinhDichVuThaoTac.addMouseListener(new MouseAdapter() {
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                btnKhamBenhChiDinhDichVuThaoTac.setContentAreaFilled(true);
                btnKhamBenhChiDinhDichVuThaoTac.setBackground(new Color(225, 235, 248));
            }
            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                btnKhamBenhChiDinhDichVuThaoTac.setContentAreaFilled(false);
            }
        });

        return btnKhamBenhChiDinhDichVuThaoTac;
    }

    // =========================================================================
    // VECTOR ICONS
    // =========================================================================

    public static class HamburgerIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 14; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0, 102, 204));
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 1, y + 2, x + 15, y + 2);
            g2.drawLine(x + 1, y + 7, x + 15, y + 7);
            g2.drawLine(x + 1, y + 12, x + 15, y + 12);
            g2.dispose();
        }
    }

    public static class TemplateTagIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 15; }
        @Override public int getIconHeight() { return 15; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0, 102, 204));
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawRoundRect(x + 2, y + 2, 11, 11, 3, 3);
            g2.drawLine(x + 2, y + 6, x + 13, y + 6);
            g2.dispose();
        }
    }

    public static class ClockRefreshIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 15; }
        @Override public int getIconHeight() { return 15; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0, 102, 204));
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawOval(x + 1, y + 1, 12, 12);
            g2.drawLine(x + 7, y + 4, x + 7, y + 7);
            g2.drawLine(x + 7, y + 7, x + 10, y + 7);
            g2.dispose();
        }
    }

    public static class ProtocolCheckIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 15; }
        @Override public int getIconHeight() { return 15; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0, 102, 204));
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawRect(x + 1, y + 1, 12, 12);
            g2.drawLine(x + 4, y + 4, x + 10, y + 4);
            g2.drawLine(x + 4, y + 7, x + 10, y + 7);
            g2.drawLine(x + 4, y + 10, x + 8, y + 10);
            g2.dispose();
        }
    }

    public static class FloppyDiskIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(40, 150, 70));
            g2.fillRoundRect(x + 1, y + 1, 14, 14, 2, 2);
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 4, y + 2, 8, 5);
            g2.fillRect(x + 3, y + 9, 10, 5);
            g2.setColor(new Color(40, 150, 70));
            g2.fillRect(x + 8, y + 2, 2, 4);
            g2.dispose();
        }
    }

    public static class SaveAndPrintIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(140, 70, 160));
            g2.fillRoundRect(x + 1, y + 1, 14, 14, 2, 2);
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 4, y + 2, 8, 5);
            g2.fillRect(x + 3, y + 9, 10, 5);
            g2.dispose();
        }
    }
}
