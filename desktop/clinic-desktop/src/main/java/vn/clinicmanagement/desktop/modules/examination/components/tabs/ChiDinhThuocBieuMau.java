package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import vn.clinicmanagement.application.examination.handler.HangDoiKhamBenhHandler;
import vn.clinicmanagement.application.inventory.handler.DanhMucKhoHandler;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocBienNhan;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocCommand;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.examination.components.common.PhieuChiDinhDangKeKhung;
import vn.clinicmanagement.desktop.modules.examination.components.common.ChiDinhKhamBenhBieuTuong;
import vn.clinicmanagement.desktop.modules.examination.components.common.KhamBenhThanhPhanGiaoDien;
import vn.clinicmanagement.desktop.modules.examination.components.common.BoChonChanDoanIcd;
import vn.clinicmanagement.desktop.modules.examination.components.common.ChiDinhThongTinBenhNhanKhung;
import vn.clinicmanagement.desktop.modules.print.khambenh.donthuoc.DonThuocInHopThoai;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.TonKho;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Giao diện màn hình: "ĐHC - Chỉ Định Thuốc"
 * Tải danh mục thuốc & tồn kho thật từ CSDL, hỗ trợ autocomplete (`GoiYDonThuoc`)
 * và lưu đơn thuốc nháp qua `DonThuocDangKeMoHinh`.
 */
public class ChiDinhThuocBieuMau extends JPanel {

    private static final DateTimeFormatter CHI_DINH_THOI_GIAN_BO_DINH_DANG = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    public static class MedicineSearchItem {
        public final int maMatHangThanhVien;
        public final String loaiPhanTuThanhVien;
        public final String maThanhVien;
        public final String tenThanhVien;
        public final String hienThiChuoi;
        public final String donViThanhVien;
        public final String dongGoi;
        public final String tonKhoThanhVien2;
        public final BigDecimal giaTriTonKho;
        public final String giaThanhVien;
        public final BigDecimal giaTriGia;
        public final String tuyenThanhVien;
        public final String hdsd;
        public final String hoatChatThanhVien;
        public final String bietDuocThanhVien;
        public final String maBhytThanhVien;
        public final String maAtcThanhVien;
        public final String maVachThanhVien;

        public MedicineSearchItem(String code, String name, String unit, String pack, String stock, String price, String route, String hdsd) {
            this(0, "THUOC", code, name, unit, pack,
                    KhamBenhThanhPhanGiaoDien.parseDecimalSafe(stock), stock,
                    KhamBenhThanhPhanGiaoDien.parseDecimalSafe(price), price, route, hdsd,
                    "", "", "", "", "");
        }

        public MedicineSearchItem(
                int itemId, String itemType, String code, String name, String unit, String pack,
                BigDecimal stockValue, String stock, BigDecimal priceValue, String price,
                String route, String hdsd) {
            this(itemId, itemType, code, name, unit, pack, stockValue, stock, priceValue, price, route, hdsd,
                    "", "", "", "", "");
        }

        public MedicineSearchItem(
                int itemId, String itemType, String code, String name, String unit, String pack,
                BigDecimal stockValue, String stock, BigDecimal priceValue, String price,
                String route, String hdsd,
                String hoatChat, String bietDuoc, String maBhyt, String maAtc, String maVach) {
            this.maMatHangThanhVien = itemId;
            this.loaiPhanTuThanhVien = itemType != null && !itemType.isBlank() ? itemType : "THUOC";
            this.maThanhVien = code != null ? code : "";
            this.tenThanhVien = name != null ? name : "";
            this.hienThiChuoi = this.maThanhVien + " - " + this.tenThanhVien;
            this.donViThanhVien = unit != null ? unit : "";
            this.dongGoi = pack != null ? pack : "";
            this.giaTriTonKho = stockValue != null ? stockValue : BigDecimal.ZERO;
            this.tonKhoThanhVien2 = stock != null ? stock : KhamBenhThanhPhanGiaoDien.formatMoney(this.giaTriTonKho);
            this.giaTriGia = priceValue != null ? priceValue : BigDecimal.ZERO;
            this.giaThanhVien = price != null ? price : KhamBenhThanhPhanGiaoDien.formatMoney(this.giaTriGia);
            this.tuyenThanhVien = route != null && !route.isBlank() ? route : "Uống";
            this.hdsd = hdsd != null ? hdsd : "";
            this.hoatChatThanhVien = hoatChat != null ? hoatChat : "";
            this.bietDuocThanhVien = bietDuoc != null ? bietDuoc : "";
            this.maBhytThanhVien = maBhyt != null ? maBhyt : "";
            this.maAtcThanhVien = maAtc != null ? maAtc : "";
            this.maVachThanhVien = maVach != null ? maVach : "";
        }

        @Override public String toString() { return hienThiChuoi; }
    }

    public static final class PrescribedDraftItem {
        public final int maMatHangThanhVien;
        public final String maThanhVien;
        public final String tenThanhVien;
        public final String donViThanhVien;
        public final BigDecimal soLuongThanhVien2;
        public final BigDecimal donGiaThanhVien;
        public final String tuyenThanhVien;
        public final String tongHopLieuLuong;
        public final String tanSuatThanhVien;
        public final Integer soNgayThanhVien;
        public final BigDecimal buoiSangThanhVien;
        public final BigDecimal buoiTruaThanhVien;
        public final BigDecimal buoiChieuThanhVien;
        public final BigDecimal demThanhVien;
        public final String hdsd;

        public PrescribedDraftItem(int itemId, String code, String name, String unit,
                                   BigDecimal quantity, BigDecimal unitPrice, String route,
                                   String dosageSummary, String frequency, Integer days,
                                   BigDecimal morning, BigDecimal noon, BigDecimal afternoon, BigDecimal night,
                                   String hdsd) {
            this.maMatHangThanhVien = itemId;
            this.maThanhVien = code;
            this.tenThanhVien = name;
            this.donViThanhVien = unit;
            this.soLuongThanhVien2 = quantity;
            this.donGiaThanhVien = unitPrice;
            this.tuyenThanhVien = route;
            this.tongHopLieuLuong = dosageSummary;
            this.tanSuatThanhVien = frequency;
            this.soNgayThanhVien = days;
            this.buoiSangThanhVien = morning;
            this.buoiTruaThanhVien = noon;
            this.buoiChieuThanhVien = afternoon;
            this.demThanhVien = night;
            this.hdsd = hdsd;
        }
    }

    private final Runnable batDongHamGoiLai;
    private final KhamBenhCompositionRoot.Services cacDichVuThanhVien;
    private int hienTaiMaLuotKham = 0;
    private int hienTaiMaBacSi = 0;
    private int hienTaiMaCoSo = 1;
    private KhamBenhManHinh.AdminPatientItem hienTaiBenhNhan;

    private JTable tblKhamBenhChiDinhThuocThuoc;
    private DefaultTableModel moHinhBang;
    private JTabbedPane tabKhamBenhChiDinhThuocChinhThe;
    private PhieuChiDinhDangKeKhung cmpKhamBenhChiDinhThuocBanNhapChiDinhThe;
    private JTree treKhamBenhChiDinhThuocDanhMucCay;
    private DefaultTreeModel moHinhDanhMucCay;
    private String hoatDongLoaiBoLoc = "ALL";
    private final List<MedicineSearchItem> tatCaCacThuoc = new ArrayList<>();
    private final List<MedicineSearchItem> cacThuocDaLoc = new ArrayList<>();
    private final DonThuocDangKeMoHinh moHinhBanNhap = new DonThuocDangKeMoHinh();
    private MedicineSearchItem daChonThuocPhanTu;

    private ChiDinhThongTinBenhNhanKhung cmpKhamBenhChiDinhThuocBenhNhanBangThongBao;
    private JComboBox<String> cmpKhamBenhChiDinhThuocPhieuNgay;
    private JComboBox<String> cmpKhamBenhChiDinhThuocICDMa;
    private JComboBox<String> cmpKhamBenhChiDinhThuocICDTen;
    private BoChonChanDoanIcd icdBoChon;
    private JTextField txtKhamBenhChiDinhThuocPhieuBacSi;
    private JTextField txtKhamBenhChiDinhThuocBacSiAdvice;

    private JTextField txtKhamBenhChiDinhThuocThuocTen;
    private JTextField txtKhamBenhChiDinhThuocKho;
    private JTextField txtKhamBenhChiDinhThuocPack;
    private JTextField txtKhamBenhChiDinhThuocUnit;
    private JTextField txtKhamBenhChiDinhThuocSoLuong;
    private JTextField txtKhamBenhChiDinhThuocTuyen;
    private JTextField txtKhamBenhChiDinhThuocHdsd;
    private JTextField txtKhamBenhChiDinhThuocDays;
    private JTextField txtKhamBenhChiDinhThuocMorning;
    private JTextField txtKhamBenhChiDinhThuocNoon;
    private JTextField txtKhamBenhChiDinhThuocAfternoon;
    private JTextField txtKhamBenhChiDinhThuocNight;
    private JButton btnKhamBenhChiDinhThuocDongY;
    private JPanel pnlKhamBenhChiDinhThuocChiDinhTrangThai;
    private JLabel lblKhamBenhChiDinhThuocPhieuStar;
    private GoiYDonThuoc goiYTuDongHoTro;

    private JLabel lblKhamBenhChiDinhThuocGiaTriTienDon;
    private JLabel lblKhamBenhChiDinhThuocGiaTriTongChiPhi;
    private JLabel lblKhamBenhChiDinhThuocGiaTriBHYT;
    private JLabel lblKhamBenhChiDinhThuocGiaTriNguonKhac;
    private JLabel lblKhamBenhChiDinhThuocGiaTriBenhNhan;
    private JLabel lblKhamBenhChiDinhThuocGiaTriTamUng;
    private JLabel lblKhamBenhChiDinhThuocGiaTriDaThu;
    private JLabel lblKhamBenhChiDinhThuocGiaTriMienGiam;
    private JLabel lblKhamBenhChiDinhThuocGiaTriConDu;

    public ChiDinhThuocBieuMau() { this(null, resolveDefaultServices(), true); }
    public ChiDinhThuocBieuMau(Runnable onCloseCallback) { this(onCloseCallback, resolveDefaultServices(), true); }
    public ChiDinhThuocBieuMau(Runnable onCloseCallback, KhamBenhCompositionRoot.Services services) { this(onCloseCallback, services, true); }

    public ChiDinhThuocBieuMau(Runnable onCloseCallback, KhamBenhCompositionRoot.Services services, boolean loadCatalog) {
        this(onCloseCallback, services, loadCatalog, true);
    }

    public static ChiDinhThuocBieuMau createForWorkspace(Runnable onClose, KhamBenhCompositionRoot.Services services) {
        var form = new ChiDinhThuocBieuMau(onClose, services, false, false);
        KhamBenhPhienNguCanh.loadCatalog(form::readMedicines, form::loadKhamBenhChiDinhThuocDanhMucThuoc);
        KhamBenhPhienNguCanh.loadCatalog(form::fetchIcdCatalogFromServices, form.icdBoChon::loadKhamBenhChonChanDoanDanhMucIcd);
        return form;
    }

    private ChiDinhThuocBieuMau(Runnable onCloseCallback, KhamBenhCompositionRoot.Services services,
                                 boolean loadCatalog, boolean loadIcd) {
        this.batDongHamGoiLai = onCloseCallback;
        this.cacDichVuThanhVien = services != null ? services : resolveDefaultServices();
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        add(buildHeaderSection(), BorderLayout.NORTH);
        add(buildBodySection(), BorderLayout.CENTER);
        add(buildFooterSection(), BorderLayout.SOUTH);

        if (loadCatalog) loadKhamBenhChiDinhThuocDanhMucThuoc(readMedicines());
        if (loadIcd) loadIcdCatalog();
        updateFinancialSummary();
    }

    // Xác định mặc định các dịch vụ
    private static KhamBenhCompositionRoot.Services resolveDefaultServices() {
        try { return KhamBenhCompositionRoot.createDefault(); } catch (Exception ex) { return null; }
    }

    // Gán lượt khám ngữ cảnh
    public void setVisitContext(int visitId, int doctorId, int facilityId) {
        boolean luotKhamDaDoi = this.hienTaiMaLuotKham != visitId;
        this.hienTaiMaLuotKham = visitId;
        this.hienTaiMaBacSi = doctorId;
        this.hienTaiMaCoSo = facilityId > 0 ? facilityId : 1;
        if (luotKhamDaDoi) deleteKhamBenhChiDinhThuocDonNhap();
    }

    // Gán bệnh nhân ngữ cảnh
    public void setPatientContext(KhamBenhManHinh.AdminPatientItem patient) {
        this.hienTaiBenhNhan = patient;
        if (patient == null) return;
        if (patient.maLuotKhamThanhVien > 0 && this.hienTaiMaLuotKham != patient.maLuotKhamThanhVien) {
            this.hienTaiMaLuotKham = patient.maLuotKhamThanhVien;
            deleteKhamBenhChiDinhThuocDonNhap();
        }
        if (cmpKhamBenhChiDinhThuocBenhNhanBangThongBao != null) cmpKhamBenhChiDinhThuocBenhNhanBangThongBao.bindPatient(patient);
        if (cmpKhamBenhChiDinhThuocPhieuNgay != null) {
            String ngayGiaTri = patient.ngayNhapVien != null && !patient.ngayNhapVien.isBlank()
                    ? patient.ngayNhapVien : LocalDateTime.now().format(CHI_DINH_THOI_GIAN_BO_DINH_DANG);
            cmpKhamBenhChiDinhThuocPhieuNgay.setModel(new DefaultComboBoxModel<>(new String[]{ngayGiaTri}));
        }
        if (txtKhamBenhChiDinhThuocPhieuBacSi != null) {
            txtKhamBenhChiDinhThuocPhieuBacSi.setText(KhamBenhThanhPhanGiaoDien.safeText(patient.bacSiThanhVien, defaultDoctorLabel()));
        }
        if (icdBoChon != null) {
            icdBoChon.setDiagnosis(patient.chanDoanThanhVien);
        }
    }

    // Khởi tạo thuốc danh mục
    private List<MedicineSearchItem> readMedicines() {
        List<MedicineSearchItem> daTai = new ArrayList<>();
        if (cacDichVuThanhVien != null && cacDichVuThanhVien.inventoryRepository() != null) {
            try {
                for (MatHang matHang : vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new DanhMucKhoHandler(cacDichVuThanhVien.inventoryRepository())).findMatHang("", true)) {
                    if (matHang == null) continue;
                    BigDecimal tongTonKho = BigDecimal.ZERO;
                    if (matHang.getTonKhos() != null) {
                        for (TonKho tk : matHang.getTonKhos()) {
                            if (tk != null && tk.getSoLuongTon() != null) tongTonKho = tongTonKho.add(tk.getSoLuongTon());
                        }
                    }
                    BigDecimal giaGiaTri = matHang.getGiaBanMacDinh() != null ? matHang.getGiaBanMacDinh() : BigDecimal.ZERO;
                    String maLoai = matHang.getLoaiItem() != null ? matHang.getLoaiItem().name() : LoaiMatHang.THUOC.name();
                    String macDinhTuyen = matHang.getDuongDung() != null && !matHang.getDuongDung().isBlank()
                            ? matHang.getDuongDung()
                            : (matHang.getDangBaoChe() != null && matHang.getDangBaoChe().toLowerCase(Locale.ROOT).contains("bôi")
                                    ? "Dùng ngoài" : "Uống");
                    daTai.add(new MedicineSearchItem(
                            matHang.getId() != null ? matHang.getId() : 0, maLoai, matHang.getMaItem(), matHang.getTenItem(),
                            matHang.getDonViCoBan(), matHang.getQuyCachDongGoi(), tongTonKho,
                            KhamBenhThanhPhanGiaoDien.formatMoney(tongTonKho), giaGiaTri,
                            KhamBenhThanhPhanGiaoDien.formatMoney(giaGiaTri), macDinhTuyen,
                            matHang.getHuongDan(), matHang.getHoatChat(), matHang.getBietDuoc(),
                            matHang.getMaThuocBHYT(), matHang.getMaATC(), matHang.getMaVach()));
                }
            } catch (Exception ignored) {
            }
        }
        return daTai;
    }

    // Tải thuốc danh mục các mục
    public void loadKhamBenhChiDinhThuocDanhMucThuoc(List<MedicineSearchItem> items) {
        tatCaCacThuoc.clear();
        if (items != null) tatCaCacThuoc.addAll(items);
        rebuildCategoryTree();
        locKhamBenhChiDinhThuocTheoLoai();
    }

    // Dựng phần đầu mục
    private JPanel buildHeaderSection() {
        JPanel pnlKhamBenhChiDinhThuocTieuDe = new JPanel();
        pnlKhamBenhChiDinhThuocTieuDe.setLayout(new BoxLayout(pnlKhamBenhChiDinhThuocTieuDe, BoxLayout.Y_AXIS));
        pnlKhamBenhChiDinhThuocTieuDe.setBackground(Color.WHITE);

        JPanel pnlKhamBenhChiDinhThuocDongTren = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhThuocDongTren.setBackground(new Color(246, 248, 252));
        pnlKhamBenhChiDinhThuocDongTren.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 214, 226)));
        pnlKhamBenhChiDinhThuocDongTren.setPreferredSize(new Dimension(1000, 52));

        JPanel pnlKhamBenhChiDinhThuocTraiHanhDong = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        pnlKhamBenhChiDinhThuocTraiHanhDong.setOpaque(false);
        pnlKhamBenhChiDinhThuocTraiHanhDong.add(KhamBenhThanhPhanGiaoDien.createToolbarButton("Menu", "menu", false, true));
        pnlKhamBenhChiDinhThuocTraiHanhDong.add(KhamBenhThanhPhanGiaoDien.createToolbarButton("Đơn Thuốc Mẫu", "template", true, true));
        pnlKhamBenhChiDinhThuocTraiHanhDong.add(KhamBenhThanhPhanGiaoDien.createToolbarButton("Đơn Thuốc Cũ", "history", false, true));
        if (batDongHamGoiLai != null) {
            JButton btnKhamBenhChiDinhThuocQuayLai = KhamBenhThanhPhanGiaoDien.createToolbarButton("Quay lại", "menu", false, true);
            btnKhamBenhChiDinhThuocQuayLai.addActionListener(e -> closeWithoutSaving());
            pnlKhamBenhChiDinhThuocTraiHanhDong.add(btnKhamBenhChiDinhThuocQuayLai);
        }
        pnlKhamBenhChiDinhThuocDongTren.add(pnlKhamBenhChiDinhThuocTraiHanhDong, BorderLayout.WEST);

        cmpKhamBenhChiDinhThuocBenhNhanBangThongBao = new ChiDinhThongTinBenhNhanKhung("Chưa chọn bệnh nhân | -- | --", "Mã VP : -- | Viện phí", "--");
        pnlKhamBenhChiDinhThuocDongTren.add(cmpKhamBenhChiDinhThuocBenhNhanBangThongBao, BorderLayout.EAST);

        pnlKhamBenhChiDinhThuocTieuDe.add(pnlKhamBenhChiDinhThuocDongTren);
        pnlKhamBenhChiDinhThuocTieuDe.add(buildOrderInfoGrid());
        return pnlKhamBenhChiDinhThuocTieuDe;
    }

    // Dựng chỉ định thông tin lưới
    private JPanel buildOrderInfoGrid() {
        JPanel pnlKhamBenhChiDinhThuocKhung = new JPanel(new GridBagLayout());
        pnlKhamBenhChiDinhThuocKhung.setBackground(new Color(248, 250, 254));
        pnlKhamBenhChiDinhThuocKhung.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 214, 226)),
                new EmptyBorder(4, 12, 4, 12)));

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(2, 4, 2, 4);

        c.gridy = 0;
        c.gridx = 0; pnlKhamBenhChiDinhThuocKhung.add(createFieldLabel("Ngày y lệnh:"), c);
        cmpKhamBenhChiDinhThuocPhieuNgay = createDropdown(LocalDateTime.now().format(CHI_DINH_THOI_GIAN_BO_DINH_DANG), 140);
        c.gridx = 1; pnlKhamBenhChiDinhThuocKhung.add(cmpKhamBenhChiDinhThuocPhieuNgay, c);
        c.gridx = 2; pnlKhamBenhChiDinhThuocKhung.add(createFieldLabel("Chẩn đoán:"), c);
        cmpKhamBenhChiDinhThuocICDMa = createDropdown("", 65);
        c.gridx = 3; pnlKhamBenhChiDinhThuocKhung.add(cmpKhamBenhChiDinhThuocICDMa, c);
        JButton btnKhamBenhChiDinhThuocDuyetTepICDMa = KhamBenhThanhPhanGiaoDien.createMiniBrowseButton(22, 23);
        c.gridx = 4; pnlKhamBenhChiDinhThuocKhung.add(btnKhamBenhChiDinhThuocDuyetTepICDMa, c);
        cmpKhamBenhChiDinhThuocICDTen = createDropdown("", 320);
        c.gridx = 5; pnlKhamBenhChiDinhThuocKhung.add(cmpKhamBenhChiDinhThuocICDTen, c);
        JButton btnKhamBenhChiDinhThuocDuyetTepICDTen = KhamBenhThanhPhanGiaoDien.createMiniBrowseButton(22, 23);
        c.gridx = 6; pnlKhamBenhChiDinhThuocKhung.add(btnKhamBenhChiDinhThuocDuyetTepICDTen, c);
        icdBoChon = new BoChonChanDoanIcd(
                cmpKhamBenhChiDinhThuocICDMa, btnKhamBenhChiDinhThuocDuyetTepICDMa, cmpKhamBenhChiDinhThuocICDTen, btnKhamBenhChiDinhThuocDuyetTepICDTen,
                null, this);

        JLabel lblKhamBenhChiDinhThuocBenhKemTheo = new JLabel("Bệnh kèm theo");
        lblKhamBenhChiDinhThuocBenhKemTheo.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhChiDinhThuocBenhKemTheo.setForeground(new Color(0, 75, 180));
        c.gridx = 7; c.gridwidth = 3; pnlKhamBenhChiDinhThuocKhung.add(lblKhamBenhChiDinhThuocBenhKemTheo, c);

        c.gridwidth = 1; c.gridy = 1;
        c.gridx = 0; pnlKhamBenhChiDinhThuocKhung.add(createFieldLabel("Bác sĩ điều trị:"), c);
        txtKhamBenhChiDinhThuocPhieuBacSi = new JTextField(defaultDoctorLabel());
        txtKhamBenhChiDinhThuocPhieuBacSi.setFont(UngDungPhongChu.NHO);
        txtKhamBenhChiDinhThuocPhieuBacSi.setPreferredSize(new Dimension(140, 23));
        c.gridx = 1; pnlKhamBenhChiDinhThuocKhung.add(txtKhamBenhChiDinhThuocPhieuBacSi, c);
        c.gridx = 2; pnlKhamBenhChiDinhThuocKhung.add(createFieldLabel("Ngày tái khám:"), c);
        c.gridx = 3; pnlKhamBenhChiDinhThuocKhung.add(createDropdown("", 65), c);

        JPanel pnlKhamBenhChiDinhThuocSoNgayDungThuoc = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        pnlKhamBenhChiDinhThuocSoNgayDungThuoc.setOpaque(false);
        pnlKhamBenhChiDinhThuocSoNgayDungThuoc.add(new JLabel("Sau:"));
        JTextField txtKhamBenhChiDinhThuocSoNgaySau = new JTextField("0");
        txtKhamBenhChiDinhThuocSoNgaySau.setPreferredSize(new Dimension(30, 22));
        txtKhamBenhChiDinhThuocSoNgaySau.setHorizontalAlignment(SwingConstants.CENTER);
        pnlKhamBenhChiDinhThuocSoNgayDungThuoc.add(txtKhamBenhChiDinhThuocSoNgaySau);
        JLabel lblKhamBenhChiDinhThuocNgay = new JLabel("ngày");
        lblKhamBenhChiDinhThuocNgay.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhChiDinhThuocNgay.setForeground(new Color(180, 25, 25));
        pnlKhamBenhChiDinhThuocSoNgayDungThuoc.add(lblKhamBenhChiDinhThuocNgay);
        c.gridx = 4; c.gridwidth = 2; pnlKhamBenhChiDinhThuocKhung.add(pnlKhamBenhChiDinhThuocSoNgayDungThuoc, c);

        c.gridwidth = 1;
        c.gridx = 6; pnlKhamBenhChiDinhThuocKhung.add(createFieldLabel("Lời dặn BS:"), c);
        txtKhamBenhChiDinhThuocBacSiAdvice = new JTextField();
        txtKhamBenhChiDinhThuocBacSiAdvice.setPreferredSize(new Dimension(280, 23));
        c.gridx = 7; pnlKhamBenhChiDinhThuocKhung.add(txtKhamBenhChiDinhThuocBacSiAdvice, c);
        c.gridx = 8; pnlKhamBenhChiDinhThuocKhung.add(KhamBenhThanhPhanGiaoDien.createMiniBrowseButton(22, 23), c);

        c.gridy = 2;
        c.gridx = 0; pnlKhamBenhChiDinhThuocKhung.add(createFieldLabel("Đợt dùng thuốc:"), c);
        JTextField txtKhamBenhChiDinhThuocDauCham = new JTextField("0");
        txtKhamBenhChiDinhThuocDauCham.setPreferredSize(new Dimension(140, 23));
        txtKhamBenhChiDinhThuocDauCham.setHorizontalAlignment(SwingConstants.CENTER);
        c.gridx = 1; pnlKhamBenhChiDinhThuocKhung.add(txtKhamBenhChiDinhThuocDauCham, c);
        c.gridx = 2; pnlKhamBenhChiDinhThuocKhung.add(createFieldLabel("Từ ngày:"), c);
        c.gridx = 3; pnlKhamBenhChiDinhThuocKhung.add(createDropdown("//", 65), c);
        c.gridx = 4; pnlKhamBenhChiDinhThuocKhung.add(createFieldLabel("Đến:"), c);
        c.gridx = 5; pnlKhamBenhChiDinhThuocKhung.add(createDropdown("//", 120), c);
        return pnlKhamBenhChiDinhThuocKhung;
    }

    // Dựng phần nội dung mục
    private JPanel buildBodySection() {
        JPanel pnlKhamBenhChiDinhThuocThan = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhThuocThan.setBackground(Color.WHITE);

        tabKhamBenhChiDinhThuocChinhThe = KhamBenhThanhPhanGiaoDien.createStyledOrderTabbedPane(false);
        tabKhamBenhChiDinhThuocChinhThe.addTab("Danh Sách Thuốc", buildDrugListContent());
        cmpKhamBenhChiDinhThuocBanNhapChiDinhThe = new PhieuChiDinhDangKeKhung(
                "Xóa thuốc đang chọn",
                new String[]{"STT", "Mã Thuốc", "Tên Thuốc", "Đơn Vị", "SL", "Đơn Giá", "Thành Tiền", "Đường Dùng", "HDSD"},
                row -> removeDraftItemAt(row));
        tabKhamBenhChiDinhThuocChinhThe.addTab("Đơn Đang Kê (0)", cmpKhamBenhChiDinhThuocBanNhapChiDinhThe);

        JPanel pnlKhamBenhChiDinhThuocTheTieuDe = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhThuocTheTieuDe.setBackground(Color.WHITE);
        JPanel pnlKhamBenhChiDinhThuocPNotif = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        pnlKhamBenhChiDinhThuocPNotif.setOpaque(false);
        JLabel lblKhamBenhChiDinhThuocThongBao0 = new JLabel("Thông báo (0)", new ChiDinhKhamBenhBieuTuong.EnvelopeIcon(), SwingConstants.RIGHT);
        lblKhamBenhChiDinhThuocThongBao0.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhChiDinhThuocThongBao0.setForeground(new Color(0, 75, 175));
        pnlKhamBenhChiDinhThuocPNotif.add(lblKhamBenhChiDinhThuocThongBao0);
        pnlKhamBenhChiDinhThuocPNotif.add(new JLabel(new ChiDinhKhamBenhBieuTuong.PauseBarsIcon()));

        pnlKhamBenhChiDinhThuocTheTieuDe.add(tabKhamBenhChiDinhThuocChinhThe, BorderLayout.CENTER);
        pnlKhamBenhChiDinhThuocTheTieuDe.add(pnlKhamBenhChiDinhThuocPNotif, BorderLayout.EAST);
        pnlKhamBenhChiDinhThuocThan.add(pnlKhamBenhChiDinhThuocTheTieuDe, BorderLayout.CENTER);
        return pnlKhamBenhChiDinhThuocThan;
    }

    // Dựng thuốc danh sách nội dung
    private JComponent buildDrugListContent() {
        JSplitPane splKhamBenhChiDinhThuocChia = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splKhamBenhChiDinhThuocChia.setDividerLocation(200);
        splKhamBenhChiDinhThuocChia.setDividerSize(4);
        splKhamBenhChiDinhThuocChia.setBorder(null);

        splKhamBenhChiDinhThuocChia.setLeftComponent(buildTreePanel());
        splKhamBenhChiDinhThuocChia.setRightComponent(buildCatalogRightPanel());
        return splKhamBenhChiDinhThuocChia;
    }

    // Dựng cây danh mục khung
    private JPanel buildTreePanel() {
        JPanel pnlKhamBenhChiDinhThuocCay = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhThuocCay.setBackground(Color.WHITE);
        pnlKhamBenhChiDinhThuocCay.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(205, 214, 226)));

        JLabel lblKhamBenhChiDinhThuocNhaThuoc = new JLabel("Nhà thuốc");
        lblKhamBenhChiDinhThuocNhaThuoc.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhChiDinhThuocNhaThuoc.setForeground(new Color(135, 20, 20));
        lblKhamBenhChiDinhThuocNhaThuoc.setBorder(new EmptyBorder(4, 6, 4, 6));
        pnlKhamBenhChiDinhThuocCay.add(lblKhamBenhChiDinhThuocNhaThuoc, BorderLayout.NORTH);

        moHinhDanhMucCay = new DefaultTreeModel(new DefaultMutableTreeNode("Tất Cả Thuốc (0)"));
        treKhamBenhChiDinhThuocDanhMucCay = new JTree(moHinhDanhMucCay);
        treKhamBenhChiDinhThuocDanhMucCay.setFont(UngDungPhongChu.NHO_DAM);
        treKhamBenhChiDinhThuocDanhMucCay.setRootVisible(true);
        treKhamBenhChiDinhThuocDanhMucCay.setRowHeight(22);
        treKhamBenhChiDinhThuocDanhMucCay.setCellRenderer(new DefaultTreeCellRenderer() {
            // Hiển thị từng mục trên cây danh mục
            @Override
            public Component getTreeCellRendererComponent(JTree treKhamBenhChiDinhThuocDanhMuc, Object value, boolean sel, boolean exp, boolean leaf, int row, boolean hasFocus) {
                JLabel lblKhamBenhChiDinhThuocThongTin3 = (JLabel) super.getTreeCellRendererComponent(treKhamBenhChiDinhThuocDanhMuc, value, sel, exp, leaf, row, hasFocus);
                lblKhamBenhChiDinhThuocThongTin3.setFont(UngDungPhongChu.NHO_DAM);
                lblKhamBenhChiDinhThuocThongTin3.setOpaque(sel);
                if (sel) {
                    lblKhamBenhChiDinhThuocThongTin3.setBackground(new Color(0, 120, 215));
                    lblKhamBenhChiDinhThuocThongTin3.setForeground(Color.WHITE);
                } else {
                    lblKhamBenhChiDinhThuocThongTin3.setForeground(new Color(25, 25, 25));
                }
                return lblKhamBenhChiDinhThuocThongTin3;
            }
        });
        treKhamBenhChiDinhThuocDanhMucCay.addTreeSelectionListener(e -> {
            DefaultMutableTreeNode nutCay = (DefaultMutableTreeNode) treKhamBenhChiDinhThuocDanhMucCay.getLastSelectedPathComponent();
            if (nutCay == null) return;
            String nhan = String.valueOf(nutCay.getUserObject());
            hoatDongLoaiBoLoc = nhan.startsWith("Thuốc") ? "THUOC" : (nhan.startsWith("Vật Tư") ? "VAT_TU" : "ALL");
            locKhamBenhChiDinhThuocTheoLoai();
        });

        JScrollPane scrKhamBenhChiDinhThuocCay = new JScrollPane(treKhamBenhChiDinhThuocDanhMucCay);
        scrKhamBenhChiDinhThuocCay.setBorder(BorderFactory.createEmptyBorder());
        scrKhamBenhChiDinhThuocCay.getViewport().setBackground(Color.WHITE);
        pnlKhamBenhChiDinhThuocCay.add(scrKhamBenhChiDinhThuocCay, BorderLayout.CENTER);
        return pnlKhamBenhChiDinhThuocCay;
    }

    // Dựng danh mục bên phải khung
    private JPanel buildCatalogRightPanel() {
        JPanel pnlKhamBenhChiDinhThuocNoiDungPhai = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhThuocNoiDungPhai.setBackground(Color.WHITE);

        JButton btnKhamBenhChiDinhThuocDuyetTepThuoc = KhamBenhThanhPhanGiaoDien.createMiniBrowseButton(22, 23);
        pnlKhamBenhChiDinhThuocNoiDungPhai.add(buildEntryPanel(btnKhamBenhChiDinhThuocDuyetTepThuoc), BorderLayout.NORTH);
        goiYTuDongHoTro = new GoiYDonThuoc(txtKhamBenhChiDinhThuocThuocTen, btnKhamBenhChiDinhThuocDuyetTepThuoc, tatCaCacThuoc, this::selectKhamBenhChiDinhThuocMatHang);

        String[] cols = {"Tên Thuốc", "Đơn Vị", "Quy Cách", "Tồn kho", "Giá Bán BV", "Đối Tượng"};
        moHinhBang = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblKhamBenhChiDinhThuocThuoc = new JTable(moHinhBang);
        tblKhamBenhChiDinhThuocThuoc.setFont(UngDungPhongChu.NHO);
        tblKhamBenhChiDinhThuocThuoc.setRowHeight(21);
        tblKhamBenhChiDinhThuocThuoc.setGridColor(new Color(230, 235, 243));
        tblKhamBenhChiDinhThuocThuoc.setSelectionBackground(new Color(214, 232, 255));
        tblKhamBenhChiDinhThuocThuoc.setSelectionForeground(new Color(15, 20, 25));
        tblKhamBenhChiDinhThuocThuoc.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                int r = tblKhamBenhChiDinhThuocThuoc.getSelectedRow();
                if (r >= 0 && r < cacThuocDaLoc.size()) selectKhamBenhChiDinhThuocMatHang(cacThuocDaLoc.get(r));
            }
        });

        JTableHeader thdKhamBenhChiDinhThuocTieuDe = tblKhamBenhChiDinhThuocThuoc.getTableHeader();
        thdKhamBenhChiDinhThuocTieuDe.setFont(UngDungPhongChu.NHO_DAM);
        thdKhamBenhChiDinhThuocTieuDe.setBackground(new Color(242, 246, 252));
        thdKhamBenhChiDinhThuocTieuDe.setForeground(new Color(30, 35, 45));
        thdKhamBenhChiDinhThuocTieuDe.setPreferredSize(new Dimension(100, 24));

        DefaultTableCellRenderer rdrKhamBenhChiDinhThuocGiuaVe = new DefaultTableCellRenderer();
        rdrKhamBenhChiDinhThuocGiuaVe.setHorizontalAlignment(SwingConstants.CENTER);
        DefaultTableCellRenderer rdrKhamBenhChiDinhThuocPhaiVe = new DefaultTableCellRenderer();
        rdrKhamBenhChiDinhThuocPhaiVe.setHorizontalAlignment(SwingConstants.RIGHT);

        int[] cacDoRong = {280, 60, 100, 65, 85, 75};
        for (int i = 0; i < cacDoRong.length; i++) tblKhamBenhChiDinhThuocThuoc.getColumnModel().getColumn(i).setPreferredWidth(cacDoRong[i]);
        tblKhamBenhChiDinhThuocThuoc.getColumnModel().getColumn(1).setCellRenderer(rdrKhamBenhChiDinhThuocGiuaVe);
        tblKhamBenhChiDinhThuocThuoc.getColumnModel().getColumn(3).setCellRenderer(rdrKhamBenhChiDinhThuocPhaiVe);
        tblKhamBenhChiDinhThuocThuoc.getColumnModel().getColumn(4).setCellRenderer(rdrKhamBenhChiDinhThuocPhaiVe);
        tblKhamBenhChiDinhThuocThuoc.getColumnModel().getColumn(5).setCellRenderer(rdrKhamBenhChiDinhThuocGiuaVe);

        JScrollPane scrKhamBenhChiDinhThuocBang = new JScrollPane(tblKhamBenhChiDinhThuocThuoc);
        scrKhamBenhChiDinhThuocBang.setBorder(BorderFactory.createEmptyBorder());
        scrKhamBenhChiDinhThuocBang.getViewport().setBackground(Color.WHITE);
        pnlKhamBenhChiDinhThuocNoiDungPhai.add(scrKhamBenhChiDinhThuocBang, BorderLayout.CENTER);

        pnlKhamBenhChiDinhThuocChiDinhTrangThai = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhThuocChiDinhTrangThai.setBackground(new Color(0, 120, 215));
        pnlKhamBenhChiDinhThuocChiDinhTrangThai.setPreferredSize(new Dimension(800, 22));
        pnlKhamBenhChiDinhThuocChiDinhTrangThai.setBorder(BorderFactory.createEmptyBorder(1, 6, 1, 6));
        lblKhamBenhChiDinhThuocPhieuStar = new JLabel("", new ChiDinhKhamBenhBieuTuong.StarVectorIcon(), SwingConstants.LEFT);
        lblKhamBenhChiDinhThuocPhieuStar.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhChiDinhThuocPhieuStar.setForeground(Color.WHITE);
        pnlKhamBenhChiDinhThuocChiDinhTrangThai.add(lblKhamBenhChiDinhThuocPhieuStar, BorderLayout.CENTER);
        pnlKhamBenhChiDinhThuocChiDinhTrangThai.setVisible(false);
        pnlKhamBenhChiDinhThuocNoiDungPhai.add(pnlKhamBenhChiDinhThuocChiDinhTrangThai, BorderLayout.SOUTH);

        return pnlKhamBenhChiDinhThuocNoiDungPhai;
    }

    // Dựng entry khung
    private JPanel buildEntryPanel(JButton btnKhamBenhChiDinhThuocBrowseThuoc) {
        JPanel pnlKhamBenhChiDinhThuocBanGhi = new JPanel(new GridBagLayout());
        pnlKhamBenhChiDinhThuocBanGhi.setBackground(new Color(248, 250, 253));
        pnlKhamBenhChiDinhThuocBanGhi.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(210, 218, 228)),
                new EmptyBorder(4, 6, 4, 6)));

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(2, 3, 2, 3);

        c.gridy = 0; c.gridx = 0; pnlKhamBenhChiDinhThuocBanGhi.add(createFieldLabel("Tên thuốc:"), c);
        JPanel pnlKhamBenhChiDinhThuocTenThuoc = new JPanel(new BorderLayout(2, 0));
        pnlKhamBenhChiDinhThuocTenThuoc.setOpaque(false);
        txtKhamBenhChiDinhThuocThuocTen = new JTextField();
        txtKhamBenhChiDinhThuocThuocTen.setFont(UngDungPhongChu.THAN);
        txtKhamBenhChiDinhThuocThuocTen.setPreferredSize(new Dimension(320, 23));
        txtKhamBenhChiDinhThuocThuocTen.setBackground(Color.WHITE);
        pnlKhamBenhChiDinhThuocTenThuoc.add(txtKhamBenhChiDinhThuocThuocTen, BorderLayout.CENTER);
        pnlKhamBenhChiDinhThuocTenThuoc.add(btnKhamBenhChiDinhThuocBrowseThuoc, BorderLayout.EAST);
        c.gridx = 1; c.gridwidth = 4; pnlKhamBenhChiDinhThuocBanGhi.add(pnlKhamBenhChiDinhThuocTenThuoc, c);

        c.gridwidth = 1;
        c.gridx = 5; pnlKhamBenhChiDinhThuocBanGhi.add(createFieldLabel("Tồn kho:"), c);
        txtKhamBenhChiDinhThuocKho = new JTextField("0");
        txtKhamBenhChiDinhThuocKho.setPreferredSize(new Dimension(55, 23));
        txtKhamBenhChiDinhThuocKho.setEditable(false);
        txtKhamBenhChiDinhThuocKho.setBackground(Color.WHITE);
        txtKhamBenhChiDinhThuocKho.setHorizontalAlignment(SwingConstants.CENTER);
        c.gridx = 6; pnlKhamBenhChiDinhThuocBanGhi.add(txtKhamBenhChiDinhThuocKho, c);
        c.gridx = 7; pnlKhamBenhChiDinhThuocBanGhi.add(createFieldLabel("Đóng gói:"), c);
        txtKhamBenhChiDinhThuocPack = new JTextField();
        txtKhamBenhChiDinhThuocPack.setPreferredSize(new Dimension(70, 23));
        c.gridx = 8; c.gridwidth = 2; pnlKhamBenhChiDinhThuocBanGhi.add(txtKhamBenhChiDinhThuocPack, c);

        c.gridwidth = 1; c.gridy = 1;
        c.gridx = 0; pnlKhamBenhChiDinhThuocBanGhi.add(createFieldLabel("Đơn vị:"), c);
        txtKhamBenhChiDinhThuocUnit = new JTextField();
        txtKhamBenhChiDinhThuocUnit.setPreferredSize(new Dimension(65, 23));
        c.gridx = 1; pnlKhamBenhChiDinhThuocBanGhi.add(txtKhamBenhChiDinhThuocUnit, c);
        c.gridx = 2; pnlKhamBenhChiDinhThuocBanGhi.add(createFieldLabel("Số lượng:"), c);
        txtKhamBenhChiDinhThuocSoLuong = new JTextField("0");
        txtKhamBenhChiDinhThuocSoLuong.setFont(UngDungPhongChu.THAN_DAM);
        txtKhamBenhChiDinhThuocSoLuong.setPreferredSize(new Dimension(45, 23));
        txtKhamBenhChiDinhThuocSoLuong.setHorizontalAlignment(SwingConstants.CENTER);
        c.gridx = 3; pnlKhamBenhChiDinhThuocBanGhi.add(txtKhamBenhChiDinhThuocSoLuong, c);

        c.gridx = 4; pnlKhamBenhChiDinhThuocBanGhi.add(createFieldLabel("Đường dùng:"), c);
        JPanel pnlKhamBenhChiDinhThuocDuongDungThuoc = new JPanel(new BorderLayout(2, 0));
        pnlKhamBenhChiDinhThuocDuongDungThuoc.setOpaque(false);
        txtKhamBenhChiDinhThuocTuyen = new JTextField();
        txtKhamBenhChiDinhThuocTuyen.setPreferredSize(new Dimension(120, 23));
        pnlKhamBenhChiDinhThuocDuongDungThuoc.add(txtKhamBenhChiDinhThuocTuyen, BorderLayout.CENTER);
        pnlKhamBenhChiDinhThuocDuongDungThuoc.add(KhamBenhThanhPhanGiaoDien.createMiniBrowseButton(22, 23), BorderLayout.EAST);
        c.gridx = 5; c.gridwidth = 2; pnlKhamBenhChiDinhThuocBanGhi.add(pnlKhamBenhChiDinhThuocDuongDungThuoc, c);

        c.gridwidth = 1; c.gridx = 7; pnlKhamBenhChiDinhThuocBanGhi.add(createFieldLabel("HDSD:"), c);
        JPanel pnlKhamBenhChiDinhThuocPHdsd = new JPanel(new BorderLayout(2, 0));
        pnlKhamBenhChiDinhThuocPHdsd.setOpaque(false);
        txtKhamBenhChiDinhThuocHdsd = new JTextField();
        txtKhamBenhChiDinhThuocHdsd.setPreferredSize(new Dimension(280, 23));
        pnlKhamBenhChiDinhThuocPHdsd.add(txtKhamBenhChiDinhThuocHdsd, BorderLayout.CENTER);
        pnlKhamBenhChiDinhThuocPHdsd.add(KhamBenhThanhPhanGiaoDien.createMiniBrowseButton(22, 23), BorderLayout.EAST);
        c.gridx = 8; c.gridwidth = 2; pnlKhamBenhChiDinhThuocBanGhi.add(pnlKhamBenhChiDinhThuocPHdsd, c);

        c.gridwidth = 1; c.gridy = 2;
        c.gridx = 0; pnlKhamBenhChiDinhThuocBanGhi.add(createFieldLabel("Ngày dùng:"), c);
        txtKhamBenhChiDinhThuocDays = new JTextField("0");
        txtKhamBenhChiDinhThuocDays.setPreferredSize(new Dimension(65, 23));
        txtKhamBenhChiDinhThuocDays.setHorizontalAlignment(SwingConstants.CENTER);
        c.gridx = 1; pnlKhamBenhChiDinhThuocBanGhi.add(txtKhamBenhChiDinhThuocDays, c);

        JPanel pnlKhamBenhChiDinhThuocLanDungThuoc = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        pnlKhamBenhChiDinhThuocLanDungThuoc.setOpaque(false);
        txtKhamBenhChiDinhThuocMorning = new JTextField(); txtKhamBenhChiDinhThuocMorning.setPreferredSize(new Dimension(40, 23));
        txtKhamBenhChiDinhThuocNoon = new JTextField(); txtKhamBenhChiDinhThuocNoon.setPreferredSize(new Dimension(40, 23));
        txtKhamBenhChiDinhThuocAfternoon = new JTextField(); txtKhamBenhChiDinhThuocAfternoon.setPreferredSize(new Dimension(40, 23));
        txtKhamBenhChiDinhThuocNight = new JTextField(); txtKhamBenhChiDinhThuocNight.setPreferredSize(new Dimension(40, 23));
        pnlKhamBenhChiDinhThuocLanDungThuoc.add(new JLabel("Sáng:")); pnlKhamBenhChiDinhThuocLanDungThuoc.add(txtKhamBenhChiDinhThuocMorning);
        pnlKhamBenhChiDinhThuocLanDungThuoc.add(new JLabel("Trưa:")); pnlKhamBenhChiDinhThuocLanDungThuoc.add(txtKhamBenhChiDinhThuocNoon);
        pnlKhamBenhChiDinhThuocLanDungThuoc.add(new JLabel("Chiều:")); pnlKhamBenhChiDinhThuocLanDungThuoc.add(txtKhamBenhChiDinhThuocAfternoon);
        pnlKhamBenhChiDinhThuocLanDungThuoc.add(new JLabel("Tối:")); pnlKhamBenhChiDinhThuocLanDungThuoc.add(txtKhamBenhChiDinhThuocNight);
        c.gridx = 2; c.gridwidth = 5; pnlKhamBenhChiDinhThuocBanGhi.add(pnlKhamBenhChiDinhThuocLanDungThuoc, c);

        JPanel pnlKhamBenhChiDinhThuocNutDongY = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        pnlKhamBenhChiDinhThuocNutDongY.setOpaque(false);
        btnKhamBenhChiDinhThuocDongY = new JButton(" OK (Ctrl+A)", new ChiDinhKhamBenhBieuTuong.CheckmarkBlueIcon(new Color(160, 165, 175)));
        btnKhamBenhChiDinhThuocDongY.setFont(UngDungPhongChu.THAN_DAM);
        btnKhamBenhChiDinhThuocDongY.setBackground(new Color(238, 241, 246));
        btnKhamBenhChiDinhThuocDongY.setForeground(new Color(150, 155, 165));
        btnKhamBenhChiDinhThuocDongY.setOpaque(true);
        btnKhamBenhChiDinhThuocDongY.setFocusPainted(false);
        btnKhamBenhChiDinhThuocDongY.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhChiDinhThuocDongY.setPreferredSize(new Dimension(115, 24));
        btnKhamBenhChiDinhThuocDongY.setBorder(BorderFactory.createCompoundBorder(new LineBorder(new Color(205, 212, 222), 1), new EmptyBorder(1, 4, 1, 4)));
        btnKhamBenhChiDinhThuocDongY.addActionListener(e -> confirmKhamBenhChiDinhThuoc());

        pnlKhamBenhChiDinhThuocNutDongY.add(btnKhamBenhChiDinhThuocDongY);
        c.gridwidth = 3; c.gridx = 7; pnlKhamBenhChiDinhThuocBanGhi.add(pnlKhamBenhChiDinhThuocNutDongY, c);
        return pnlKhamBenhChiDinhThuocBanGhi;
    }

    // Chọn thuốc mục
    private void selectKhamBenhChiDinhThuocMatHang(MedicineSearchItem item) {
        if (item == null) return;
        this.daChonThuocPhanTu = item;
        goiYTuDongHoTro.setDrugTextProgrammatically(item.tenThanhVien);
        txtKhamBenhChiDinhThuocThuocTen.setBackground(Color.WHITE);
        goiYTuDongHoTro.hidePopup();

        txtKhamBenhChiDinhThuocUnit.setText(item.donViThanhVien);
        txtKhamBenhChiDinhThuocPack.setText(item.dongGoi);
        txtKhamBenhChiDinhThuocTuyen.setText(item.tuyenThanhVien);
        txtKhamBenhChiDinhThuocHdsd.setText(item.hdsd != null && !item.hdsd.isBlank() ? item.hdsd : "Uống theo chỉ định bác sĩ");
        txtKhamBenhChiDinhThuocKho.setText(item.tonKhoThanhVien2 != null ? item.tonKhoThanhVien2 : "0");
        if (txtKhamBenhChiDinhThuocSoLuong.getText().trim().isEmpty() || "0".equals(txtKhamBenhChiDinhThuocSoLuong.getText().trim())) txtKhamBenhChiDinhThuocSoLuong.setText("10");
        if (txtKhamBenhChiDinhThuocDays.getText().trim().isEmpty() || "0".equals(txtKhamBenhChiDinhThuocDays.getText().trim())) txtKhamBenhChiDinhThuocDays.setText("5");

        txtKhamBenhChiDinhThuocHdsd.setBackground(new Color(255, 255, 224));
        txtKhamBenhChiDinhThuocSoLuong.requestFocusInWindow();
        txtKhamBenhChiDinhThuocSoLuong.selectAll();
        setOkButtonHighlighted(true);
    }

    // Gán ok nút bấm highlighted
    public void setOkButtonHighlighted(boolean highlight) {
        if (btnKhamBenhChiDinhThuocDongY == null) return;
        btnKhamBenhChiDinhThuocDongY.setEnabled(highlight);
        btnKhamBenhChiDinhThuocDongY.setBackground(highlight ? new Color(255, 241, 168) : new Color(238, 241, 246));
        btnKhamBenhChiDinhThuocDongY.setForeground(highlight ? new Color(20, 20, 20) : new Color(150, 155, 165));
        btnKhamBenhChiDinhThuocDongY.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(highlight ? new Color(212, 163, 0) : new Color(205, 212, 222), 1),
                new EmptyBorder(1, 4, 1, 4)));
        btnKhamBenhChiDinhThuocDongY.setIcon(new ChiDinhKhamBenhBieuTuong.CheckmarkBlueIcon(
                highlight ? new Color(0, 140, 60) : new Color(160, 165, 175)));
        btnKhamBenhChiDinhThuocDongY.repaint();
    }

    // Xử lý sự kiện xác nhận thuốc chỉ định
    private void confirmKhamBenhChiDinhThuoc() {
        String ten = txtKhamBenhChiDinhThuocThuocTen.getText().trim();
        if (ten.isEmpty()) return;
        MedicineSearchItem matched = daChonThuocPhanTu;
        if (matched == null || !matched.tenThanhVien.equalsIgnoreCase(ten)) {
            for (MedicineSearchItem ungVien : tatCaCacThuoc) {
                if (ungVien.tenThanhVien.equalsIgnoreCase(ten) || ungVien.maThanhVien.equalsIgnoreCase(ten)) {
                    matched = ungVien;
                    break;
                }
            }
        }
        if (matched == null || matched.maMatHangThanhVien <= 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn thuốc hợp lệ từ danh mục CSDL trước khi bấm OK.",
                    "Thuốc chưa hợp lệ", JOptionPane.WARNING_MESSAGE);
            return;
        }

        BigDecimal buoiSang = KhamBenhThanhPhanGiaoDien.parseDecimalSafe(txtKhamBenhChiDinhThuocMorning.getText());
        BigDecimal buoiTrua = KhamBenhThanhPhanGiaoDien.parseDecimalSafe(txtKhamBenhChiDinhThuocNoon.getText());
        BigDecimal buoiChieu = KhamBenhThanhPhanGiaoDien.parseDecimalSafe(txtKhamBenhChiDinhThuocAfternoon.getText());
        BigDecimal dem = KhamBenhThanhPhanGiaoDien.parseDecimalSafe(txtKhamBenhChiDinhThuocNight.getText());
        int soNgay = (int) Math.max(0, KhamBenhThanhPhanGiaoDien.parseDecimalSafe(txtKhamBenhChiDinhThuocDays.getText()).longValue());

        BigDecimal qty = KhamBenhThanhPhanGiaoDien.parseDecimalSafe(txtKhamBenhChiDinhThuocSoLuong.getText());
        if (qty.compareTo(BigDecimal.ZERO) <= 0 && soNgay > 0) {
            qty = buoiSang.add(buoiTrua).add(buoiChieu).add(dem).multiply(BigDecimal.valueOf(soNgay));
        }
        if (qty.compareTo(BigDecimal.ZERO) <= 0) {
            JOptionPane.showMessageDialog(this, "Số lượng thuốc kê phải lớn hơn 0.", "Thiếu số lượng", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String tuyen = !txtKhamBenhChiDinhThuocTuyen.getText().trim().isEmpty() ? txtKhamBenhChiDinhThuocTuyen.getText().trim() : matched.tuyenThanhVien;
        String hdsd = !txtKhamBenhChiDinhThuocHdsd.getText().trim().isEmpty() ? txtKhamBenhChiDinhThuocHdsd.getText().trim() : "Uống theo chỉ định bác sĩ";
        PrescribedDraftItem banNhap = new PrescribedDraftItem(
                matched.maMatHangThanhVien, matched.maThanhVien, matched.tenThanhVien,
                !txtKhamBenhChiDinhThuocUnit.getText().trim().isEmpty() ? txtKhamBenhChiDinhThuocUnit.getText().trim() : matched.donViThanhVien,
                qty, matched.giaTriGia, tuyen,
                buildDosageSummary(buoiSang, buoiTrua, buoiChieu, dem, matched.donViThanhVien),
                soNgay > 0 ? soNgay + " ngày" : "Theo đơn", soNgay > 0 ? soNgay : null,
                buoiSang, buoiTrua, buoiChieu, dem, hdsd);

        moHinhBanNhap.addOrReplace(banNhap);
        syncDraftUi();
        resetDrugEntryFields();
    }

    // Xóa nháp mục tại
    public void removeDraftItemAt(int index) {
        moHinhBanNhap.removeAt(index);
        syncDraftUi();
    }

    // Đặt lại thuốc entry các ô nhập
    private void resetDrugEntryFields() {
        daChonThuocPhanTu = null;
        goiYTuDongHoTro.setDrugTextProgrammatically("");
        txtKhamBenhChiDinhThuocThuocTen.setBackground(Color.WHITE);
        txtKhamBenhChiDinhThuocUnit.setText("");
        txtKhamBenhChiDinhThuocPack.setText("");
        txtKhamBenhChiDinhThuocKho.setText("0");
        txtKhamBenhChiDinhThuocSoLuong.setText("0");
        txtKhamBenhChiDinhThuocTuyen.setText("");
        txtKhamBenhChiDinhThuocHdsd.setText("");
        txtKhamBenhChiDinhThuocHdsd.setBackground(Color.WHITE);
        txtKhamBenhChiDinhThuocDays.setText("0");
        txtKhamBenhChiDinhThuocMorning.setText("");
        txtKhamBenhChiDinhThuocNoon.setText("");
        txtKhamBenhChiDinhThuocAfternoon.setText("");
        txtKhamBenhChiDinhThuocNight.setText("");
        setOkButtonHighlighted(false);
    }

    // Hiển thị tìm kiếm trạng thái
    public void showSearchState(String query) { goiYTuDongHoTro.populateForSearchDemo(query); }

    // Hiển thị đang chọn thuốc minh họa trạng thái
    public void showSelectedMedicineDemoState(String code) {
        for (MedicineSearchItem phanTu : tatCaCacThuoc) {
            if (phanTu.maThanhVien.equals(code)) { selectKhamBenhChiDinhThuocMatHang(phanTu); break; }
        }
    }

    // Hiển thị prescribed sau khi ok minh họa trạng thái
    public void showPrescribedAfterOkDemoState() { confirmKhamBenhChiDinhThuoc(); }
    // Lấy suggest bật lên
    public JPopupMenu getSuggestPopup() { return goiYTuDongHoTro.getSuggestPopup(); }

    // Dựng phần chân mục
    private JPanel buildFooterSection() {
        JPanel pnlKhamBenhChiDinhThuocChanTrang = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhThuocChanTrang.setBackground(new Color(245, 248, 252));
        pnlKhamBenhChiDinhThuocChanTrang.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(205, 214, 226)),
                new EmptyBorder(4, 10, 4, 10)));
        pnlKhamBenhChiDinhThuocChanTrang.setPreferredSize(new Dimension(1000, 48));

        JPanel pnlKhamBenhChiDinhThuocThongKe = new JPanel(new GridLayout(2, 5, 10, 2));
        pnlKhamBenhChiDinhThuocThongKe.setOpaque(false);
        Color mauDo = new Color(185, 25, 25);
        Color xanhDam = new Color(0, 45, 140);
        lblKhamBenhChiDinhThuocGiaTriTienDon = metricValue("0", mauDo);
        lblKhamBenhChiDinhThuocGiaTriTongChiPhi = metricValue("0", mauDo);
        lblKhamBenhChiDinhThuocGiaTriBHYT = metricValue("0", mauDo);
        lblKhamBenhChiDinhThuocGiaTriNguonKhac = metricValue("0", mauDo);
        lblKhamBenhChiDinhThuocGiaTriBenhNhan = metricValue("0", mauDo);
        lblKhamBenhChiDinhThuocGiaTriTamUng = metricValue("0", xanhDam);
        lblKhamBenhChiDinhThuocGiaTriDaThu = metricValue("0", xanhDam);
        lblKhamBenhChiDinhThuocGiaTriMienGiam = metricValue("0", xanhDam);
        lblKhamBenhChiDinhThuocGiaTriConDu = metricValue("0", xanhDam);

        pnlKhamBenhChiDinhThuocThongKe.add(KhamBenhThanhPhanGiaoDien.createMetricBox("Tiền đơn", lblKhamBenhChiDinhThuocGiaTriTienDon));
        pnlKhamBenhChiDinhThuocThongKe.add(KhamBenhThanhPhanGiaoDien.createMetricBox("Tổng chi phí:", lblKhamBenhChiDinhThuocGiaTriTongChiPhi));
        pnlKhamBenhChiDinhThuocThongKe.add(KhamBenhThanhPhanGiaoDien.createMetricBox("BHYT:", lblKhamBenhChiDinhThuocGiaTriBHYT));
        pnlKhamBenhChiDinhThuocThongKe.add(KhamBenhThanhPhanGiaoDien.createMetricBox("Nguồn khác:", lblKhamBenhChiDinhThuocGiaTriNguonKhac));
        pnlKhamBenhChiDinhThuocThongKe.add(KhamBenhThanhPhanGiaoDien.createMetricBox("Bệnh nhân:", lblKhamBenhChiDinhThuocGiaTriBenhNhan));
        pnlKhamBenhChiDinhThuocThongKe.add(new JLabel(""));
        pnlKhamBenhChiDinhThuocThongKe.add(KhamBenhThanhPhanGiaoDien.createMetricBox("Tạm ứng:", lblKhamBenhChiDinhThuocGiaTriTamUng));
        pnlKhamBenhChiDinhThuocThongKe.add(KhamBenhThanhPhanGiaoDien.createMetricBox("Đã thu:", lblKhamBenhChiDinhThuocGiaTriDaThu));
        pnlKhamBenhChiDinhThuocThongKe.add(KhamBenhThanhPhanGiaoDien.createMetricBox("Miễn giảm:", lblKhamBenhChiDinhThuocGiaTriMienGiam));
        pnlKhamBenhChiDinhThuocThongKe.add(KhamBenhThanhPhanGiaoDien.createMetricBox("Còn dư:", lblKhamBenhChiDinhThuocGiaTriConDu));
        pnlKhamBenhChiDinhThuocChanTrang.add(pnlKhamBenhChiDinhThuocThongKe, BorderLayout.CENTER);

        JPanel pnlKhamBenhChiDinhThuocPhaiNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        pnlKhamBenhChiDinhThuocPhaiNut.setOpaque(false);
        JButton btnKhamBenhChiDinhThuocTrong = KhamBenhThanhPhanGiaoDien.createFooterButton(" In (Ctrl + P) ▾",
                new ChiDinhKhamBenhBieuTuong.SuppliesToolbarIcon("print"), 140, null);
        btnKhamBenhChiDinhThuocTrong.addActionListener(e -> openKhamBenhChiDinhThuocXemTruocBanIn());
        JButton btnKhamBenhChiDinhThuocLuu = KhamBenhThanhPhanGiaoDien.createFooterButton(" Lưu (Ctrl + S)",
                new ChiDinhKhamBenhBieuTuong.FloppyDiskIcon(new Color(125, 45, 135)), 135, null);
        btnKhamBenhChiDinhThuocLuu.addActionListener(e -> saveKhamBenhChiDinhThuocDonThuoc(false));
        JButton btnKhamBenhChiDinhThuocLuuDong = KhamBenhThanhPhanGiaoDien.createFooterButton(" Lưu + Đóng",
                new ChiDinhKhamBenhBieuTuong.FloppyDiskIcon(new Color(40, 145, 75)), 125, null);
        btnKhamBenhChiDinhThuocLuuDong.addActionListener(e -> saveKhamBenhChiDinhThuocDonThuoc(true));
        JButton btnKhamBenhChiDinhThuocDong = KhamBenhThanhPhanGiaoDien.createFooterButton(" Đóng",
                new ChiDinhKhamBenhBieuTuong.CloseCrossIcon(), 86, new Color(175, 30, 30));
        btnKhamBenhChiDinhThuocDong.addActionListener(e -> closeWithoutSaving());

        pnlKhamBenhChiDinhThuocPhaiNut.add(btnKhamBenhChiDinhThuocTrong);
        pnlKhamBenhChiDinhThuocPhaiNut.add(btnKhamBenhChiDinhThuocLuu);
        pnlKhamBenhChiDinhThuocPhaiNut.add(btnKhamBenhChiDinhThuocLuuDong);
        pnlKhamBenhChiDinhThuocPhaiNut.add(btnKhamBenhChiDinhThuocDong);
        pnlKhamBenhChiDinhThuocChanTrang.add(pnlKhamBenhChiDinhThuocPhaiNut, BorderLayout.EAST);
        return pnlKhamBenhChiDinhThuocChanTrang;
    }

    // Đóng without saving
    public void closeWithoutSaving() {
        if (!moHinhBanNhap.isEmpty() && !GraphicsEnvironment.isHeadless()
                && (System.getProperty("surefire.test.class.path") == null
                || System.getProperty("surefire.test.class.path").isBlank())) {
            int ketQua = JOptionPane.showConfirmDialog(this,
                    "Đơn thuốc đang kê chưa được lưu. Bạn có chắc muốn đóng và quay lại màn hình Khám Bệnh?",
                    "Xác Nhận Đóng", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (ketQua != JOptionPane.YES_OPTION) return;
        }
        deleteKhamBenhChiDinhThuocDonNhap();
        if (batDongHamGoiLai != null) batDongHamGoiLai.run();
    }

    // Xử lý lưu đơn thuốc
    private void saveKhamBenhChiDinhThuocDonThuoc(boolean andClose) {
        if (cacDichVuThanhVien == null || cacDichVuThanhVien.prescribeMedication() == null || hienTaiMaLuotKham <= 0
                || hienTaiMaBacSi <= 0 || hienTaiMaCoSo <= 0 || KhamBenhPhienNguCanh.current() == null) {
            JOptionPane.showMessageDialog(this,
                    "Chưa có lượt khám, bác sĩ hoặc phiên làm việc hợp lệ để kê đơn.",
                    "Không thể lưu đơn thuốc", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (daChonThuocPhanTu != null && !txtKhamBenhChiDinhThuocThuocTen.getText().trim().isEmpty()) confirmKhamBenhChiDinhThuoc();
        if (moHinhBanNhap.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn thuốc và bấm OK để thêm vào đơn trước khi lưu.",
                    "Đơn thuốc trống", JOptionPane.WARNING_MESSAGE);
            return;
        }

        PrescribeThuocCommand cmd = buildPrescribeCommand(KhamBenhPhienNguCanh.current());
        Integer maDaChonIcd = icdBoChon != null ? icdBoChon.getSelectedIcdId() : null;
        String vanBanChanDoan = icdBoChon != null ? icdBoChon.getDiagnosisTextOnly() : "";
        String chanDoanHienThi = icdBoChon != null ? icdBoChon.getDiagnosisDisplay() : "";
        String truocChanDoan = hienTaiBenhNhan != null && hienTaiBenhNhan.chanDoanThanhVien != null ? hienTaiBenhNhan.chanDoanThanhVien : "";
        guiKhamBenhChiDinhThuocDonThuoc(cmd, maDaChonIcd, vanBanChanDoan, chanDoanHienThi, truocChanDoan, andClose);
    }

    // Gửi đơn; nếu có cảnh báo thuốc thì chỉ gửi lại khi bác sĩ xác nhận
    private void guiKhamBenhChiDinhThuocDonThuoc(PrescribeThuocCommand cmd, Integer maDaChonIcd, String vanBanChanDoan,
            String chanDoanHienThi, String truocChanDoan, boolean andClose) {
        new SwingWorker<KetQua<PrescribeThuocBienNhan>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected KetQua<PrescribeThuocBienNhan> doInBackground() {
                return KhamBenhCompositionRoot.prescribeWithAutoStart(
                        cacDichVuThanhVien, cmd, maDaChonIcd, vanBanChanDoan, chanDoanHienThi, truocChanDoan);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    KetQua<PrescribeThuocBienNhan> res = get();
                    if (res != null && res.isSuccess()) {
                        PrescribeThuocBienNhan phieuThu = res.getValue().orElse(null);
                        String ma = phieuThu != null ? "DT-" + phieuThu.idDonThuoc() : "DT-SUCCESS";
                        deleteKhamBenhChiDinhThuocDonNhap();
                        JOptionPane.showMessageDialog(ChiDinhThuocBieuMau.this,
                                "Đã lưu đơn thuốc vào CSDL thành công!\n▶ Mã đơn: " + ma,
                                "Kê Đơn Thuốc Thành Công", JOptionPane.INFORMATION_MESSAGE);
                        if (andClose && batDongHamGoiLai != null) batDongHamGoiLai.run();
                    } else if (KhamBenhCompositionRoot.laCanhBaoThuoc(res)) {
                        if (KhamBenhCompositionRoot.xacNhanCanhBaoThuoc(ChiDinhThuocBieuMau.this, res)) {
                            guiKhamBenhChiDinhThuocDonThuoc(cmd.daXacNhanCanhBao(), maDaChonIcd, vanBanChanDoan, chanDoanHienThi, truocChanDoan, andClose);
                        }
                    } else {
                        String errMsg = (res != null && res.getError().isPresent()) ? res.getError().get().thongDiep() : "Lỗi không xác định";
                        JOptionPane.showMessageDialog(ChiDinhThuocBieuMau.this, "Không thể lưu đơn thuốc: " + errMsg,
                                "Lỗi Nghiệp Vụ", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ChiDinhThuocBieuMau.this, "Lỗi khi thực thi giao dịch: " + ex.getMessage(),
                            "Lỗi Hệ Thống", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Dựng prescribe lệnh xử lý
    public PrescribeThuocCommand buildPrescribeCommand(PhanQuyenNguCanh auth) {
        String loiDan = txtKhamBenhChiDinhThuocBacSiAdvice != null ? txtKhamBenhChiDinhThuocBacSiAdvice.getText() : "";
        return moHinhBanNhap.buildPrescribeCommand(hienTaiMaLuotKham, hienTaiMaBacSi, hienTaiMaCoSo, loiDan, auth);
    }

    // Dựng lại nhóm danh mục cây danh mục
    private void rebuildCategoryTree() {
        if (moHinhDanhMucCay == null) return;
        int soLuongThuoc = 0;
        int soLuongVatTu = 0;
        for (MedicineSearchItem m : tatCaCacThuoc) {
            if ("VAT_TU".equalsIgnoreCase(m.loaiPhanTuThanhVien)) soLuongVatTu++; else soLuongThuoc++;
        }
        DefaultMutableTreeNode goc = new DefaultMutableTreeNode("Tất Cả Thuốc (" + tatCaCacThuoc.size() + ")");
        goc.add(new DefaultMutableTreeNode("Thuốc (" + soLuongThuoc + ")"));
        if (soLuongVatTu > 0) goc.add(new DefaultMutableTreeNode("Vật Tư (" + soLuongVatTu + ")"));
        moHinhDanhMucCay.setRoot(goc);
        KhamBenhThanhPhanGiaoDien.expandAllNodes(treKhamBenhChiDinhThuocDanhMucCay, 0, treKhamBenhChiDinhThuocDanhMucCay.getRowCount());
    }

    // Áp dụng loại bộ lọc
    private void locKhamBenhChiDinhThuocTheoLoai() {
        if (moHinhBang == null) return;
        cacThuocDaLoc.clear();
        moHinhBang.setRowCount(0);
        for (MedicineSearchItem m : tatCaCacThuoc) {
            if ("ALL".equals(hoatDongLoaiBoLoc) || hoatDongLoaiBoLoc.equalsIgnoreCase(m.loaiPhanTuThanhVien)) {
                cacThuocDaLoc.add(m);
                moHinhBang.addRow(new Object[]{m.tenThanhVien, m.donViThanhVien, m.dongGoi, m.tonKhoThanhVien2, m.giaThanhVien, ""});
            }
        }
    }

    // Đồng bộ nháp giao diện
    private void syncDraftUi() {
        refreshDraftTable();
        updateFinancialSummary();
        if (tabKhamBenhChiDinhThuocChinhThe != null && tabKhamBenhChiDinhThuocChinhThe.getTabCount() > 1) {
            tabKhamBenhChiDinhThuocChinhThe.setTitleAt(1, "Đơn Đang Kê (" + moHinhBanNhap.size() + ")");
        }
        if (pnlKhamBenhChiDinhThuocChiDinhTrangThai != null && lblKhamBenhChiDinhThuocPhieuStar != null) {
            if (moHinhBanNhap.isEmpty()) {
                pnlKhamBenhChiDinhThuocChiDinhTrangThai.setVisible(false);
                lblKhamBenhChiDinhThuocPhieuStar.setText("");
            } else {
                pnlKhamBenhChiDinhThuocChiDinhTrangThai.setVisible(true);
                lblKhamBenhChiDinhThuocPhieuStar.setIcon(new ChiDinhKhamBenhBieuTuong.StarVectorIcon());
                lblKhamBenhChiDinhThuocPhieuStar.setText(moHinhBanNhap.buildStatusSummaryText());
            }
        }
    }

    // Làm mới nháp bảng
    private void refreshDraftTable() {
        if (cmpKhamBenhChiDinhThuocBanNhapChiDinhThe != null) cmpKhamBenhChiDinhThuocBanNhapChiDinhThe.setRows(moHinhBanNhap.toTableRows());
    }

    // Xóa trắng nháp đơn thuốc
    private void deleteKhamBenhChiDinhThuocDonNhap() {
        moHinhBanNhap.clear();
        syncDraftUi();
        resetDrugEntryFields();
    }

    // Kiểm tra xem có phải chỉ định trạng thái thanh hiển thị
    public boolean isOrderStatusBarVisible() { return pnlKhamBenhChiDinhThuocChiDinhTrangThai != null && pnlKhamBenhChiDinhThuocChiDinhTrangThai.isVisible(); }
    // Lấy chỉ định trạng thái nội dung chữ
    public String getOrderStatusText() { return lblKhamBenhChiDinhThuocPhieuStar != null ? lblKhamBenhChiDinhThuocPhieuStar.getText() : ""; }

    // Cập nhật financial tóm tắt
    private void updateFinancialSummary() {
        String formatted = KhamBenhThanhPhanGiaoDien.formatMoney(moHinhBanNhap.calculateTotal());
        if (lblKhamBenhChiDinhThuocGiaTriTienDon != null) lblKhamBenhChiDinhThuocGiaTriTienDon.setText(formatted);
        if (lblKhamBenhChiDinhThuocGiaTriTongChiPhi != null) lblKhamBenhChiDinhThuocGiaTriTongChiPhi.setText(formatted);
        if (lblKhamBenhChiDinhThuocGiaTriBenhNhan != null) lblKhamBenhChiDinhThuocGiaTriBenhNhan.setText(formatted);
        if (lblKhamBenhChiDinhThuocGiaTriBHYT != null) lblKhamBenhChiDinhThuocGiaTriBHYT.setText("0");
        if (lblKhamBenhChiDinhThuocGiaTriNguonKhac != null) lblKhamBenhChiDinhThuocGiaTriNguonKhac.setText("0");
        if (lblKhamBenhChiDinhThuocGiaTriTamUng != null) lblKhamBenhChiDinhThuocGiaTriTamUng.setText("0");
        if (lblKhamBenhChiDinhThuocGiaTriDaThu != null) lblKhamBenhChiDinhThuocGiaTriDaThu.setText("0");
        if (lblKhamBenhChiDinhThuocGiaTriMienGiam != null) lblKhamBenhChiDinhThuocGiaTriMienGiam.setText("0");
        if (lblKhamBenhChiDinhThuocGiaTriConDu != null) lblKhamBenhChiDinhThuocGiaTriConDu.setText(formatted);
    }

    // Mở nháp in xem trước
    private void openKhamBenhChiDinhThuocXemTruocBanIn() {
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        String bacSi = txtKhamBenhChiDinhThuocPhieuBacSi != null ? txtKhamBenhChiDinhThuocPhieuBacSi.getText().trim() : defaultDoctorLabel();
        String diag = icdBoChon != null ? icdBoChon.getDiagnosisDisplay() : "";
        new DonThuocInHopThoai(chuSoHuu, moHinhBanNhap.buildPrintData(hienTaiBenhNhan, diag, bacSi)).setVisible(true);
    }

    // Lấy mã bệnh ICD danh mục từ các dịch vụ
    private List<vn.clinicmanagement.domain.examination.ICD> fetchIcdCatalogFromServices() {
        if (cacDichVuThanhVien == null || cacDichVuThanhVien.examQueue() == null) return List.of();
        try {
            return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVuThanhVien.examQueue())).findDanhMucChanDoanIcd("");
        } catch (Exception ignored) {
            return List.of();
        }
    }

    // Tải mã bệnh ICD danh mục
    private void loadIcdCatalog() {
        if (icdBoChon != null) {
            icdBoChon.loadKhamBenhChonChanDoanDanhMucIcd(fetchIcdCatalogFromServices());
        }
    }

    // Lấy mã bệnh ICD selector
    public BoChonChanDoanIcd getIcdSelector() {
        return icdBoChon;
    }

    // Dựng liều dùng tóm tắt
    private static String buildDosageSummary(BigDecimal m, BigDecimal n, BigDecimal a, BigDecimal ni, String unit) {
        StringBuilder sb = new StringBuilder();
        if (m.signum() > 0) sb.append("Sáng ").append(m.stripTrailingZeros().toPlainString());
        if (n.signum() > 0) sb.append(sb.isEmpty() ? "" : ", ").append("Trưa ").append(n.stripTrailingZeros().toPlainString());
        if (a.signum() > 0) sb.append(sb.isEmpty() ? "" : ", ").append("Chiều ").append(a.stripTrailingZeros().toPlainString());
        if (ni.signum() > 0) sb.append(sb.isEmpty() ? "" : ", ").append("Tối ").append(ni.stripTrailingZeros().toPlainString());
        return sb.isEmpty() ? "Theo chỉ định" : sb + " " + (unit != null ? unit : "");
    }

    // Lấy giá trị mặc định bác sĩ nhãn
    private static String defaultDoctorLabel() {
        var nguCanh = KhamBenhPhienNguCanh.current();
        return (nguCanh != null && nguCanh.idNhanVien() > 0)
                ? (nguCanh.maVaiTro() != null ? nguCanh.maVaiTro() : "BS") + " #" + nguCanh.idNhanVien()
                : "Bác sĩ điều trị";
    }

    // Lấy danh mục dòng số lượng
    public int getCatalogRowCount() { return moHinhBang != null ? moHinhBang.getRowCount() : 0; }
    // Lấy nháp mục số lượng
    public int getDraftItemCount() { return moHinhBanNhap.size(); }
    // Lấy dải tiêu đề bệnh nhân nội dung chữ
    public String getBannerPatientText() { return cmpKhamBenhChiDinhThuocBenhNhanBangThongBao != null ? cmpKhamBenhChiDinhThuocBenhNhanBangThongBao.getLine1Text() : ""; }
    // Lấy tien don nội dung chữ
    public String getTienDonText() { return lblKhamBenhChiDinhThuocGiaTriTienDon != null ? lblKhamBenhChiDinhThuocGiaTriTienDon.getText() : ""; }
    // Lấy tong chi phi nội dung chữ
    public String getTongChiPhiText() { return lblKhamBenhChiDinhThuocGiaTriTongChiPhi != null ? lblKhamBenhChiDinhThuocGiaTriTongChiPhi.getText() : ""; }

    // Tạo ô nhập nhãn
    private static JLabel createFieldLabel(String text) {
        JLabel lblKhamBenhChiDinhThuocThongTin = new JLabel(text);
        lblKhamBenhChiDinhThuocThongTin.setFont(UngDungPhongChu.NHO);
        lblKhamBenhChiDinhThuocThongTin.setForeground(new Color(30, 35, 45));
        return lblKhamBenhChiDinhThuocThongTin;
    }

    // Tạo hộp chọn
    private static JComboBox<String> createDropdown(String defaultVal, int width) {
        JComboBox<String> cmpKhamBenhChiDinhThuocLuaChon = new JComboBox<>(new String[]{defaultVal});
        cmpKhamBenhChiDinhThuocLuaChon.setFont(UngDungPhongChu.NHO);
        cmpKhamBenhChiDinhThuocLuaChon.setBackground(Color.WHITE);
        cmpKhamBenhChiDinhThuocLuaChon.setPreferredSize(new Dimension(width, 23));
        return cmpKhamBenhChiDinhThuocLuaChon;
    }

    // Xử lý chỉ số giá trị
    private static JLabel metricValue(String text, Color color) {
        JLabel lblKhamBenhChiDinhThuocThongTin2 = new JLabel(text);
        lblKhamBenhChiDinhThuocThongTin2.setFont(UngDungPhongChu.THAN_DAM);
        lblKhamBenhChiDinhThuocThongTin2.setForeground(color);
        return lblKhamBenhChiDinhThuocThongTin2;
    }
}
