package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import vn.clinicmanagement.application.examination.handler.HangDoiKhamBenhHandler;
import vn.clinicmanagement.application.inventory.handler.DanhMucKhoHandler;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocHandler;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocBienNhan;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocCommand;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.examination.components.common.PhieuChiDinhDangKeKhung;
import vn.clinicmanagement.desktop.modules.examination.components.common.ChiDinhKhamBenhBieuTuong;
import vn.clinicmanagement.desktop.modules.examination.components.common.KhamBenhThanhPhanGiaoDien;
import vn.clinicmanagement.desktop.modules.examination.components.common.BoChonChanDoanIcd;
import vn.clinicmanagement.desktop.modules.examination.components.common.ChiDinhThongTinBenhNhanKhung;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.examination.ICD;
import vn.clinicmanagement.domain.inventory.Kho;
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
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Màn hình "ĐHC - Chỉ Định Vật Tư Y Tế": nạp danh mục vật tư thật từ `clinicDb` (`Item` + `TonKho`),
 * kê phiếu nháp qua `VatTuDangKeMoHinh` và lưu thật xuống CSDL qua `PrescribeThuocHandler`.
 */
public class ChiDinhVatTuYTeBieuMau extends JPanel {

    private static final DateTimeFormatter NGAY_GIO_DINH_DANG = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    public record SupplyCatalogItem(
            int itemId,
            String code,
            String name,
            String unit,
            String category,
            int warehouseId,
            String warehouseName,
            BigDecimal stockQty,
            BigDecimal price) {
    }

    public record SupplyDraftItem(
            int itemId,
            String code,
            String name,
            String unit,
            int warehouseId,
            String warehouseName,
            BigDecimal quantity,
            BigDecimal unitPrice) {
    }

    private final Window chuSoHuuCuaSoThanhVien;
    private final Runnable batDongHamGoiLai;
    private KhamBenhCompositionRoot.Services cacDichVuThanhVien;

    private final List<SupplyCatalogItem> tatCaVatTu = new ArrayList<>();
    private final List<SupplyCatalogItem> cacVatTuDaLoc = new ArrayList<>();
    private final VatTuDangKeMoHinh moHinhBanNhap = new VatTuDangKeMoHinh();
    private SupplyCatalogItem daChonVatTuPhanTu;

    private JTable tblKhamBenhChiDinhVatTuVatTu;
    private DefaultTableModel moHinhBang;
    private PhieuChiDinhDangKeKhung cmpKhamBenhChiDinhVatTuBanNhapChiDinhThe;
    private JTabbedPane tabKhamBenhChiDinhVatTuTheKhung;
    private JTree treKhamBenhChiDinhVatTuDanhMucCay;
    private DefaultTreeModel moHinhDanhMucCay;

    private ChiDinhThongTinBenhNhanKhung cmpKhamBenhChiDinhVatTuBenhNhanBangThongBao;
    private JLabel lblKhamBenhChiDinhVatTuPhieuNoiDung;
    private JLabel lblKhamBenhChiDinhVatTuTongChiPhiGiaTri;
    private JLabel lblKhamBenhChiDinhVatTuBHYTChiPhiGiaTri;
    private JLabel lblKhamBenhChiDinhVatTuBenhNhanChiPhiGiaTri;
    private JLabel lblKhamBenhChiDinhVatTuTamUngGiaTri;
    private JLabel lblKhamBenhChiDinhVatTuGiaTriConLai;

    private AdminPatientItem benhNhanThanhVien;
    private int hienTaiMaLuotKham = 0;
    private int hienTaiMaBacSi = 0;
    private int hienTaiMaCoSo = 1;
    private String daChonDanhMucBoLoc = null;

    private Consumer<List<Object[]>> batVatTuDaLuuHamGoiLai;
    private boolean anHopThoai = false;

    private JComboBox<String> cmpKhamBenhChiDinhVatTuPhieuNgay;
    private JComboBox<String> cmpKhamBenhChiDinhVatTuICD;
    private JComboBox<String> cmpKhamBenhChiDinhVatTuChanDoanDesc;
    private BoChonChanDoanIcd icdBoChon;
    private JComboBox<String> cmpKhamBenhChiDinhVatTuMucTen;
    private JTextField txtKhamBenhChiDinhVatTuUnit;
    private JTextField txtKhamBenhChiDinhVatTuStore;
    private JTextField txtKhamBenhChiDinhVatTuSoLuong;
    private JButton btnKhamBenhChiDinhVatTuLuu;
    private JButton btnKhamBenhChiDinhVatTuLuuVaDong;
    private JButton btnKhamBenhChiDinhVatTuDong;

    public ChiDinhVatTuYTeBieuMau() {
        this((Runnable) null, null);
    }

    public ChiDinhVatTuYTeBieuMau(Runnable onCloseCallback) {
        this(onCloseCallback, null);
    }

    public ChiDinhVatTuYTeBieuMau(Runnable onCloseCallback, KhamBenhCompositionRoot.Services services) {
        this(onCloseCallback, services, true);
    }

    public static ChiDinhVatTuYTeBieuMau createForWorkspace(Runnable onClose, KhamBenhCompositionRoot.Services services) {
        var form = new ChiDinhVatTuYTeBieuMau(onClose, services, false);
        KhamBenhPhienNguCanh.loadCatalog(form::readSupplies, form::loadSupplyCatalogItems);
        KhamBenhPhienNguCanh.loadCatalog(form::fetchIcdCatalogFromServices, form.icdBoChon::loadKhamBenhChonChanDoanDanhMucIcd);
        return form;
    }

    private ChiDinhVatTuYTeBieuMau(Runnable onCloseCallback, KhamBenhCompositionRoot.Services services, boolean loadCatalog) {
        this.chuSoHuuCuaSoThanhVien = null;
        this.batDongHamGoiLai = onCloseCallback;
        this.cacDichVuThanhVien = services;
        initPanel();
        if (loadCatalog) {
            loadKhamBenhChiDinhVatTuDanhMuc();
            loadIcdCatalog();
        }
    }

    public ChiDinhVatTuYTeBieuMau(Window ownerWindow) {
        this.chuSoHuuCuaSoThanhVien = ownerWindow;
        this.batDongHamGoiLai = () -> {
            if (ownerWindow != null) {
                ownerWindow.dispose();
            }
        };
        initPanel();
        loadKhamBenhChiDinhVatTuDanhMuc();
        loadIcdCatalog();
    }

    // Gán các dịch vụ
    public void setServices(KhamBenhCompositionRoot.Services services) {
        this.cacDichVuThanhVien = services;
        loadKhamBenhChiDinhVatTuDanhMuc();
        loadIcdCatalog();
    }

    // Gán lượt khám ngữ cảnh
    public void setVisitContext(int visitId, int doctorId, int facilityId) {
        this.hienTaiMaLuotKham = Math.max(visitId, 0);
        this.hienTaiMaBacSi = Math.max(doctorId, 0);
        this.hienTaiMaCoSo = facilityId > 0 ? facilityId : 1;
        deleteKhamBenhChiDinhVatTuNhap();
        if (cmpKhamBenhChiDinhVatTuPhieuNgay != null) {
            cmpKhamBenhChiDinhVatTuPhieuNgay.removeAllItems();
            cmpKhamBenhChiDinhVatTuPhieuNgay.addItem(LocalDateTime.now().format(NGAY_GIO_DINH_DANG));
        }
    }

    // Khởi tạo khung
    private void initPanel() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        add(buildHeaderSection(), BorderLayout.NORTH);
        add(buildBodySection(), BorderLayout.CENTER);
        add(buildFooterSection(), BorderLayout.SOUTH);
    }

    // Dựng phần đầu mục
    private JPanel buildHeaderSection() {
        JPanel pnlKhamBenhChiDinhVatTuTieuDe = new JPanel();
        pnlKhamBenhChiDinhVatTuTieuDe.setLayout(new BoxLayout(pnlKhamBenhChiDinhVatTuTieuDe, BoxLayout.Y_AXIS));
        pnlKhamBenhChiDinhVatTuTieuDe.setBackground(Color.WHITE);

        JPanel pnlKhamBenhChiDinhVatTuDongTren = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhVatTuDongTren.setBackground(new Color(246, 248, 252));
        pnlKhamBenhChiDinhVatTuDongTren.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 214, 226)));
        pnlKhamBenhChiDinhVatTuDongTren.setPreferredSize(new Dimension(1000, 52));

        JPanel pnlKhamBenhChiDinhVatTuTraiHanhDong = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        pnlKhamBenhChiDinhVatTuTraiHanhDong.setOpaque(false);
        pnlKhamBenhChiDinhVatTuTraiHanhDong.add(KhamBenhThanhPhanGiaoDien.createToolbarButton("Menu", "menu", false, false));
        pnlKhamBenhChiDinhVatTuTraiHanhDong.add(KhamBenhThanhPhanGiaoDien.createToolbarButton("Đơn Vật Tư Mẫu", "template", true, false));
        pnlKhamBenhChiDinhVatTuTraiHanhDong.add(KhamBenhThanhPhanGiaoDien.createToolbarButton("Ký Vật Tư", "sign", false, false));
        JButton btnKhamBenhChiDinhVatTuLamMoiDanhMuc = KhamBenhThanhPhanGiaoDien.createToolbarButton("Làm Mới Danh Mục", "history", false, false);
        btnKhamBenhChiDinhVatTuLamMoiDanhMuc.addActionListener(e -> loadKhamBenhChiDinhVatTuDanhMuc());
        pnlKhamBenhChiDinhVatTuTraiHanhDong.add(btnKhamBenhChiDinhVatTuLamMoiDanhMuc);
        if (batDongHamGoiLai != null) {
            JButton btnKhamBenhChiDinhVatTuQuayLai = KhamBenhThanhPhanGiaoDien.createToolbarButton("Quay lại", "menu", false, false);
            btnKhamBenhChiDinhVatTuQuayLai.addActionListener(e -> closeWithoutSaving());
            pnlKhamBenhChiDinhVatTuTraiHanhDong.add(btnKhamBenhChiDinhVatTuQuayLai);
        }
        pnlKhamBenhChiDinhVatTuDongTren.add(pnlKhamBenhChiDinhVatTuTraiHanhDong, BorderLayout.WEST);

        cmpKhamBenhChiDinhVatTuBenhNhanBangThongBao = new ChiDinhThongTinBenhNhanKhung("Chưa chọn bệnh nhân", "", "");
        pnlKhamBenhChiDinhVatTuDongTren.add(cmpKhamBenhChiDinhVatTuBenhNhanBangThongBao, BorderLayout.EAST);
        pnlKhamBenhChiDinhVatTuTieuDe.add(pnlKhamBenhChiDinhVatTuDongTren);

        JPanel pnlKhamBenhChiDinhVatTuDongNguCanh = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        pnlKhamBenhChiDinhVatTuDongNguCanh.setBackground(new Color(248, 250, 253));
        pnlKhamBenhChiDinhVatTuDongNguCanh.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(215, 222, 232)));

        JLabel lblKhamBenhChiDinhVatTuNgayYLenh = new JLabel("Ngày y lệnh:");
        lblKhamBenhChiDinhVatTuNgayYLenh.setFont(UngDungPhongChu.THAN);
        cmpKhamBenhChiDinhVatTuPhieuNgay = new JComboBox<>(new String[]{LocalDateTime.now().format(NGAY_GIO_DINH_DANG)});
        cmpKhamBenhChiDinhVatTuPhieuNgay.setFont(UngDungPhongChu.THAN);
        cmpKhamBenhChiDinhVatTuPhieuNgay.setPreferredSize(new Dimension(150, 24));
        cmpKhamBenhChiDinhVatTuPhieuNgay.setBackground(Color.WHITE);

        JLabel lblKhamBenhChiDinhVatTuChanDoan = new JLabel("Chẩn đoán:");
        lblKhamBenhChiDinhVatTuChanDoan.setFont(UngDungPhongChu.THAN);
        cmpKhamBenhChiDinhVatTuICD = new JComboBox<>(new String[]{""});
        cmpKhamBenhChiDinhVatTuICD.setEditable(true);
        cmpKhamBenhChiDinhVatTuICD.setFont(UngDungPhongChu.THAN);
        cmpKhamBenhChiDinhVatTuICD.setPreferredSize(new Dimension(85, 24));
        cmpKhamBenhChiDinhVatTuICD.setBackground(Color.WHITE);

        cmpKhamBenhChiDinhVatTuChanDoanDesc = new JComboBox<>(new String[]{""});
        cmpKhamBenhChiDinhVatTuChanDoanDesc.setEditable(true);
        cmpKhamBenhChiDinhVatTuChanDoanDesc.setFont(UngDungPhongChu.THAN);
        cmpKhamBenhChiDinhVatTuChanDoanDesc.setPreferredSize(new Dimension(420, 24));
        cmpKhamBenhChiDinhVatTuChanDoanDesc.setBackground(Color.WHITE);

        pnlKhamBenhChiDinhVatTuDongNguCanh.add(lblKhamBenhChiDinhVatTuNgayYLenh);
        pnlKhamBenhChiDinhVatTuDongNguCanh.add(cmpKhamBenhChiDinhVatTuPhieuNgay);
        pnlKhamBenhChiDinhVatTuDongNguCanh.add(Box.createHorizontalStrut(15));
        pnlKhamBenhChiDinhVatTuDongNguCanh.add(lblKhamBenhChiDinhVatTuChanDoan);
        pnlKhamBenhChiDinhVatTuDongNguCanh.add(cmpKhamBenhChiDinhVatTuICD);
        JButton btnKhamBenhChiDinhVatTuDuyetTepICDMa = KhamBenhThanhPhanGiaoDien.createMiniBrowseButton(24, 24);
        pnlKhamBenhChiDinhVatTuDongNguCanh.add(btnKhamBenhChiDinhVatTuDuyetTepICDMa);
        pnlKhamBenhChiDinhVatTuDongNguCanh.add(cmpKhamBenhChiDinhVatTuChanDoanDesc);
        JButton btnKhamBenhChiDinhVatTuDuyetTepICDMoTa = KhamBenhThanhPhanGiaoDien.createMiniBrowseButton(24, 24);
        pnlKhamBenhChiDinhVatTuDongNguCanh.add(btnKhamBenhChiDinhVatTuDuyetTepICDMoTa);
        icdBoChon = new BoChonChanDoanIcd(
                cmpKhamBenhChiDinhVatTuICD, btnKhamBenhChiDinhVatTuDuyetTepICDMa, cmpKhamBenhChiDinhVatTuChanDoanDesc, btnKhamBenhChiDinhVatTuDuyetTepICDMoTa,
                null, this);

        pnlKhamBenhChiDinhVatTuTieuDe.add(pnlKhamBenhChiDinhVatTuDongNguCanh);
        return pnlKhamBenhChiDinhVatTuTieuDe;
    }

    // Dựng phần nội dung mục
    private JPanel buildBodySection() {
        JPanel pnlKhamBenhChiDinhVatTuThan = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhVatTuThan.setBackground(Color.WHITE);

        tabKhamBenhChiDinhVatTuTheKhung = KhamBenhThanhPhanGiaoDien.createStyledOrderTabbedPane(true);
        tabKhamBenhChiDinhVatTuTheKhung.addTab("Danh Sách Vật Tư", buildSuppliesSplitView());
        cmpKhamBenhChiDinhVatTuBanNhapChiDinhThe = new PhieuChiDinhDangKeKhung(
                "Xóa vật tư đang chọn",
                new String[]{"STT", "Mã Vật Tư", "Tên Vật Tư", "Đơn Vị", "Tên Kho", "Số Lượng", "Đơn Giá", "Thành Tiền"},
                row -> {
                    moHinhBanNhap.removeAt(row);
                    refreshDraftTable();
                    updateOrderSummaryAndFinancials();
                });
        tabKhamBenhChiDinhVatTuTheKhung.addTab("Phiếu Đang Kê (0)", cmpKhamBenhChiDinhVatTuBanNhapChiDinhThe);

        pnlKhamBenhChiDinhVatTuThan.add(tabKhamBenhChiDinhVatTuTheKhung, BorderLayout.CENTER);
        return pnlKhamBenhChiDinhVatTuThan;
    }

    // Dựng vật tư y tế chia đôi khung hiển thị
    private JComponent buildSuppliesSplitView() {
        JSplitPane splKhamBenhChiDinhVatTuChia = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splKhamBenhChiDinhVatTuChia.setDividerLocation(210);
        splKhamBenhChiDinhVatTuChia.setDividerSize(3);
        splKhamBenhChiDinhVatTuChia.setBorder(null);

        splKhamBenhChiDinhVatTuChia.setLeftComponent(buildCategoryTreePanel());
        splKhamBenhChiDinhVatTuChia.setRightComponent(buildCatalogRightPanel());
        return splKhamBenhChiDinhVatTuChia;
    }

    // Dựng nhóm danh mục cây danh mục khung
    private JPanel buildCategoryTreePanel() {
        JPanel pnlKhamBenhChiDinhVatTuCay = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhVatTuCay.setBackground(Color.WHITE);
        pnlKhamBenhChiDinhVatTuCay.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(205, 214, 226)));

        JLabel lblKhamBenhChiDinhVatTuKhoNhomVatTu = new JLabel("Kho & Nhóm Vật Tư");
        lblKhamBenhChiDinhVatTuKhoNhomVatTu.setFont(UngDungPhongChu.THAN_DAM);
        lblKhamBenhChiDinhVatTuKhoNhomVatTu.setForeground(new Color(138, 21, 21));
        lblKhamBenhChiDinhVatTuKhoNhomVatTu.setBorder(new EmptyBorder(4, 6, 4, 4));
        pnlKhamBenhChiDinhVatTuCay.add(lblKhamBenhChiDinhVatTuKhoNhomVatTu, BorderLayout.NORTH);

        moHinhDanhMucCay = new DefaultTreeModel(new DefaultMutableTreeNode("Tất cả vật tư (0)"));
        treKhamBenhChiDinhVatTuDanhMucCay = new JTree(moHinhDanhMucCay);
        treKhamBenhChiDinhVatTuDanhMucCay.setFont(UngDungPhongChu.THAN);
        treKhamBenhChiDinhVatTuDanhMucCay.setRootVisible(true);
        treKhamBenhChiDinhVatTuDanhMucCay.setShowsRootHandles(true);
        treKhamBenhChiDinhVatTuDanhMucCay.setCellRenderer(new DefaultTreeCellRenderer() {
            // Hiển thị từng mục trên cây danh mục
            @Override
            public Component getTreeCellRendererComponent(JTree treKhamBenhChiDinhVatTuDanhMuc, Object value, boolean sel, boolean expanded, boolean leaf, int row, boolean hasFocus) {
                JLabel lblKhamBenhChiDinhVatTuThongTin = (JLabel) super.getTreeCellRendererComponent(treKhamBenhChiDinhVatTuDanhMuc, value, sel, expanded, leaf, row, hasFocus);
                lblKhamBenhChiDinhVatTuThongTin.setFont(UngDungPhongChu.THAN);
                lblKhamBenhChiDinhVatTuThongTin.setOpaque(sel);
                if (sel) {
                    lblKhamBenhChiDinhVatTuThongTin.setBackground(new Color(0, 120, 215));
                    lblKhamBenhChiDinhVatTuThongTin.setForeground(Color.WHITE);
                } else {
                    lblKhamBenhChiDinhVatTuThongTin.setForeground(Color.BLACK);
                }
                setIcon(null);
                return lblKhamBenhChiDinhVatTuThongTin;
            }
        });
        treKhamBenhChiDinhVatTuDanhMucCay.addTreeSelectionListener(e -> {
            DefaultMutableTreeNode nutCay = (DefaultMutableTreeNode) treKhamBenhChiDinhVatTuDanhMucCay.getLastSelectedPathComponent();
            if (nutCay == null) return;
            String nhan = String.valueOf(nutCay.getUserObject());
            if (nutCay.isRoot()) {
                daChonDanhMucBoLoc = null;
            } else {
                int dauNgoac = nhan.lastIndexOf(" (");
                daChonDanhMucBoLoc = dauNgoac > 0 ? nhan.substring(0, dauNgoac) : nhan;
            }
            refreshCatalogTable();
        });

        JScrollPane scrKhamBenhChiDinhVatTuCay = new JScrollPane(treKhamBenhChiDinhVatTuDanhMucCay);
        scrKhamBenhChiDinhVatTuCay.setBorder(BorderFactory.createEmptyBorder());
        scrKhamBenhChiDinhVatTuCay.getViewport().setBackground(Color.WHITE);
        pnlKhamBenhChiDinhVatTuCay.add(scrKhamBenhChiDinhVatTuCay, BorderLayout.CENTER);
        return pnlKhamBenhChiDinhVatTuCay;
    }

    // Dựng danh mục bên phải khung
    private JPanel buildCatalogRightPanel() {
        JPanel pnlKhamBenhChiDinhVatTuNoiDungPhai = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhVatTuNoiDungPhai.setBackground(Color.WHITE);
        pnlKhamBenhChiDinhVatTuNoiDungPhai.add(buildInputBar(), BorderLayout.NORTH);

        String[] cols = {"Mã Vật Tư", "Tên Vật Tư", "Đơn Vị", "Tên Kho", "Tồn Kho", "Giá viện phí", "Giá dịch vụ"};
        moHinhBang = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        tblKhamBenhChiDinhVatTuVatTu = new JTable(moHinhBang);
        tblKhamBenhChiDinhVatTuVatTu.setRowHeight(22);
        tblKhamBenhChiDinhVatTuVatTu.setFont(UngDungPhongChu.THAN);
        tblKhamBenhChiDinhVatTuVatTu.setShowGrid(true);
        tblKhamBenhChiDinhVatTuVatTu.setGridColor(new Color(225, 230, 238));
        tblKhamBenhChiDinhVatTuVatTu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblKhamBenhChiDinhVatTuVatTu.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int dong = tblKhamBenhChiDinhVatTuVatTu.getSelectedRow();
            if (dong >= 0 && dong < cacVatTuDaLoc.size()) {
                selectCatalogItem(cacVatTuDaLoc.get(dong));
            }
        });

        JTableHeader thdKhamBenhChiDinhVatTuTh = tblKhamBenhChiDinhVatTuVatTu.getTableHeader();
        thdKhamBenhChiDinhVatTuTh.setFont(UngDungPhongChu.NHO_DAM);
        thdKhamBenhChiDinhVatTuTh.setPreferredSize(new Dimension(800, 24));
        thdKhamBenhChiDinhVatTuTh.setBackground(new Color(242, 246, 252));
        thdKhamBenhChiDinhVatTuTh.setForeground(new Color(25, 30, 40));
        thdKhamBenhChiDinhVatTuTh.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(200, 210, 222)));

        tblKhamBenhChiDinhVatTuVatTu.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] cacDoRong = {85, 390, 65, 145, 75, 90, 90};
        for (int i = 0; i < cacDoRong.length; i++) {
            tblKhamBenhChiDinhVatTuVatTu.getColumnModel().getColumn(i).setPreferredWidth(cacDoRong[i]);
        }
        tblKhamBenhChiDinhVatTuVatTu.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblKhamBenhChiDinhVatTuBang, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel lblKhamBenhChiDinhVatTuThongTin3 = (JLabel) super.getTableCellRendererComponent(tblKhamBenhChiDinhVatTuBang, value, isSelected, hasFocus, row, column);
                lblKhamBenhChiDinhVatTuThongTin3.setOpaque(true);
                lblKhamBenhChiDinhVatTuThongTin3.setBackground(isSelected ? new Color(0, 120, 215) : (row % 2 == 0 ? Color.WHITE : new Color(249, 251, 254)));
                lblKhamBenhChiDinhVatTuThongTin3.setForeground(isSelected ? Color.WHITE : Color.BLACK);
                lblKhamBenhChiDinhVatTuThongTin3.setHorizontalAlignment(column == 2 ? SwingConstants.CENTER : (column >= 4 ? SwingConstants.RIGHT : SwingConstants.LEFT));
                return lblKhamBenhChiDinhVatTuThongTin3;
            }
        });

        JScrollPane scrKhamBenhChiDinhVatTuBang = new JScrollPane(tblKhamBenhChiDinhVatTuVatTu);
        scrKhamBenhChiDinhVatTuBang.setBorder(BorderFactory.createEmptyBorder());
        scrKhamBenhChiDinhVatTuBang.getViewport().setBackground(Color.WHITE);
        pnlKhamBenhChiDinhVatTuNoiDungPhai.add(scrKhamBenhChiDinhVatTuBang, BorderLayout.CENTER);

        JPanel pnlKhamBenhChiDinhVatTuChiDinhTrangThai = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
        pnlKhamBenhChiDinhVatTuChiDinhTrangThai.setBackground(Color.WHITE);
        pnlKhamBenhChiDinhVatTuChiDinhTrangThai.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(225, 230, 238)));
        JLabel lblKhamBenhChiDinhVatTuChiDinhDauSao = new JLabel("*");
        lblKhamBenhChiDinhVatTuChiDinhDauSao.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblKhamBenhChiDinhVatTuChiDinhDauSao.setForeground(new Color(0, 102, 204));
        lblKhamBenhChiDinhVatTuPhieuNoiDung = new JLabel("Chọn vật tư trong bảng và bấm OK (Ctrl+A) để thêm vào phiếu chỉ định.");
        lblKhamBenhChiDinhVatTuPhieuNoiDung.setFont(UngDungPhongChu.THAN_DAM);
        lblKhamBenhChiDinhVatTuPhieuNoiDung.setForeground(new Color(45, 50, 60));
        pnlKhamBenhChiDinhVatTuChiDinhTrangThai.add(lblKhamBenhChiDinhVatTuChiDinhDauSao);
        pnlKhamBenhChiDinhVatTuChiDinhTrangThai.add(lblKhamBenhChiDinhVatTuPhieuNoiDung);
        pnlKhamBenhChiDinhVatTuNoiDungPhai.add(pnlKhamBenhChiDinhVatTuChiDinhTrangThai, BorderLayout.SOUTH);

        return pnlKhamBenhChiDinhVatTuNoiDungPhai;
    }

    // Dựng ô nhập thanh
    private JPanel buildInputBar() {
        JPanel pnlKhamBenhChiDinhVatTuDauVao = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 4));
        pnlKhamBenhChiDinhVatTuDauVao.setBackground(new Color(248, 250, 253));
        pnlKhamBenhChiDinhVatTuDauVao.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(210, 218, 228)));

        cmpKhamBenhChiDinhVatTuMucTen = new JComboBox<>();
        cmpKhamBenhChiDinhVatTuMucTen.setFont(UngDungPhongChu.THAN);
        cmpKhamBenhChiDinhVatTuMucTen.setPreferredSize(new Dimension(260, 24));
        cmpKhamBenhChiDinhVatTuMucTen.setBackground(Color.WHITE);
        cmpKhamBenhChiDinhVatTuMucTen.setEditable(true);
        cmpKhamBenhChiDinhVatTuMucTen.addActionListener(e -> {
            if ("comboBoxChanged".equals(e.getActionCommand())) {
                String vanBan = cmpKhamBenhChiDinhVatTuMucTen.getSelectedItem() == null ? "" : cmpKhamBenhChiDinhVatTuMucTen.getSelectedItem().toString().trim();
                SupplyCatalogItem ketQuaKhop = findCatalogItemByLabelOrCode(vanBan);
                if (ketQuaKhop != null) selectCatalogItem(ketQuaKhop);
            }
        });

        JButton btnKhamBenhChiDinhVatTuBoLoc = KhamBenhThanhPhanGiaoDien.createMiniBrowseButton(24, 24);
        btnKhamBenhChiDinhVatTuBoLoc.setToolTipText("Lọc danh mục theo tên/mã vật tư đang nhập");
        btnKhamBenhChiDinhVatTuBoLoc.addActionListener(e -> refreshCatalogTable());

        txtKhamBenhChiDinhVatTuUnit = createReadOnlyField(60, SwingConstants.CENTER);
        txtKhamBenhChiDinhVatTuStore = createReadOnlyField(135, SwingConstants.LEFT);
        txtKhamBenhChiDinhVatTuSoLuong = new JTextField("1");
        txtKhamBenhChiDinhVatTuSoLuong.setFont(UngDungPhongChu.THAN_DAM);
        txtKhamBenhChiDinhVatTuSoLuong.setPreferredSize(new Dimension(50, 24));
        txtKhamBenhChiDinhVatTuSoLuong.setHorizontalAlignment(SwingConstants.CENTER);

        JButton btnKhamBenhChiDinhVatTuDongY = new JButton(" OK (Ctrl+A)", new ChiDinhKhamBenhBieuTuong.CheckmarkBlueIcon());
        btnKhamBenhChiDinhVatTuDongY.setFont(UngDungPhongChu.THAN_DAM);
        btnKhamBenhChiDinhVatTuDongY.setBackground(Color.WHITE);
        btnKhamBenhChiDinhVatTuDongY.setFocusPainted(false);
        btnKhamBenhChiDinhVatTuDongY.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhChiDinhVatTuDongY.setPreferredSize(new Dimension(125, 24));
        btnKhamBenhChiDinhVatTuDongY.setBorder(BorderFactory.createCompoundBorder(new LineBorder(new Color(180, 190, 205), 1), new EmptyBorder(1, 4, 1, 4)));
        btnKhamBenhChiDinhVatTuDongY.addActionListener(e -> applyKhamBenhChiDinhVatTuDaChon());

        pnlKhamBenhChiDinhVatTuDauVao.add(bodyLabel("Tên vật tư/Mã:"));
        pnlKhamBenhChiDinhVatTuDauVao.add(cmpKhamBenhChiDinhVatTuMucTen);
        pnlKhamBenhChiDinhVatTuDauVao.add(btnKhamBenhChiDinhVatTuBoLoc);
        pnlKhamBenhChiDinhVatTuDauVao.add(bodyLabel("Đơn vị:"));
        pnlKhamBenhChiDinhVatTuDauVao.add(txtKhamBenhChiDinhVatTuUnit);
        pnlKhamBenhChiDinhVatTuDauVao.add(bodyLabel("Tên kho:"));
        pnlKhamBenhChiDinhVatTuDauVao.add(txtKhamBenhChiDinhVatTuStore);
        pnlKhamBenhChiDinhVatTuDauVao.add(bodyLabel("Số lượng:"));
        pnlKhamBenhChiDinhVatTuDauVao.add(txtKhamBenhChiDinhVatTuSoLuong);
        pnlKhamBenhChiDinhVatTuDauVao.add(btnKhamBenhChiDinhVatTuDongY);
        return pnlKhamBenhChiDinhVatTuDauVao;
    }

    // Dựng phần chân mục
    private JPanel buildFooterSection() {
        JPanel pnlKhamBenhChiDinhVatTuChanTrang = new JPanel(new BorderLayout());
        pnlKhamBenhChiDinhVatTuChanTrang.setBackground(new Color(245, 248, 252));
        pnlKhamBenhChiDinhVatTuChanTrang.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(205, 214, 226)),
                new EmptyBorder(4, 10, 4, 10)));
        pnlKhamBenhChiDinhVatTuChanTrang.setPreferredSize(new Dimension(1000, 48));

        JPanel pnlKhamBenhChiDinhVatTuThongKe = new JPanel(new GridLayout(2, 4, 15, 2));
        pnlKhamBenhChiDinhVatTuThongKe.setOpaque(false);
        Color mauDo = new Color(185, 25, 25);
        Color xanhDuong = new Color(0, 45, 140);
        lblKhamBenhChiDinhVatTuTongChiPhiGiaTri = metricValueLabel(mauDo);
        lblKhamBenhChiDinhVatTuBHYTChiPhiGiaTri = metricValueLabel(mauDo);
        lblKhamBenhChiDinhVatTuBenhNhanChiPhiGiaTri = metricValueLabel(mauDo);
        lblKhamBenhChiDinhVatTuTamUngGiaTri = metricValueLabel(xanhDuong);
        lblKhamBenhChiDinhVatTuGiaTriConLai = metricValueLabel(xanhDuong);

        pnlKhamBenhChiDinhVatTuThongKe.add(KhamBenhThanhPhanGiaoDien.createMetricBox("Tổng chi phí:", lblKhamBenhChiDinhVatTuTongChiPhiGiaTri));
        pnlKhamBenhChiDinhVatTuThongKe.add(KhamBenhThanhPhanGiaoDien.createMetricBox("BHYT:", lblKhamBenhChiDinhVatTuBHYTChiPhiGiaTri));
        pnlKhamBenhChiDinhVatTuThongKe.add(KhamBenhThanhPhanGiaoDien.createMetricLabel("Nguồn khác:", "0", mauDo));
        pnlKhamBenhChiDinhVatTuThongKe.add(KhamBenhThanhPhanGiaoDien.createMetricBox("Bệnh nhân:", lblKhamBenhChiDinhVatTuBenhNhanChiPhiGiaTri));
        pnlKhamBenhChiDinhVatTuThongKe.add(KhamBenhThanhPhanGiaoDien.createMetricBox("Tạm ứng:", lblKhamBenhChiDinhVatTuTamUngGiaTri));
        pnlKhamBenhChiDinhVatTuThongKe.add(KhamBenhThanhPhanGiaoDien.createMetricLabel("Đã thu:", "0", xanhDuong));
        pnlKhamBenhChiDinhVatTuThongKe.add(KhamBenhThanhPhanGiaoDien.createMetricLabel("Miễn giảm:", "0", xanhDuong));
        pnlKhamBenhChiDinhVatTuThongKe.add(KhamBenhThanhPhanGiaoDien.createMetricBox("Còn dư:", lblKhamBenhChiDinhVatTuGiaTriConLai));
        pnlKhamBenhChiDinhVatTuChanTrang.add(pnlKhamBenhChiDinhVatTuThongKe, BorderLayout.CENTER);

        JPanel pnlKhamBenhChiDinhVatTuPhaiNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        pnlKhamBenhChiDinhVatTuPhaiNut.setOpaque(false);
        btnKhamBenhChiDinhVatTuLuu = KhamBenhThanhPhanGiaoDien.createFooterButton(" Lưu (Ctrl + S)",
                new ChiDinhKhamBenhBieuTuong.FloppyDiskIcon(new Color(125, 45, 135)), 140, null);
        btnKhamBenhChiDinhVatTuLuu.addActionListener(e -> executeSave(false));
        btnKhamBenhChiDinhVatTuLuuVaDong = KhamBenhThanhPhanGiaoDien.createFooterButton(" Lưu + Đóng",
                new ChiDinhKhamBenhBieuTuong.FloppyDiskIcon(new Color(40, 145, 75)), 115, null);
        btnKhamBenhChiDinhVatTuLuuVaDong.addActionListener(e -> executeSave(true));
        btnKhamBenhChiDinhVatTuDong = KhamBenhThanhPhanGiaoDien.createFooterButton(" Đóng",
                new ChiDinhKhamBenhBieuTuong.CloseCrossIcon(), 86, new Color(175, 30, 30));
        btnKhamBenhChiDinhVatTuDong.addActionListener(e -> closeWithoutSaving());

        pnlKhamBenhChiDinhVatTuPhaiNut.add(btnKhamBenhChiDinhVatTuLuu);
        pnlKhamBenhChiDinhVatTuPhaiNut.add(btnKhamBenhChiDinhVatTuLuuVaDong);
        pnlKhamBenhChiDinhVatTuPhaiNut.add(btnKhamBenhChiDinhVatTuDong);
        pnlKhamBenhChiDinhVatTuChanTrang.add(pnlKhamBenhChiDinhVatTuPhaiNut, BorderLayout.EAST);
        return pnlKhamBenhChiDinhVatTuChanTrang;
    }

    // Tải vật tư y tế từ database
    public void loadKhamBenhChiDinhVatTuDanhMuc() {
        loadSupplyCatalogItems(readSupplies());
    }

    private List<SupplyCatalogItem> readSupplies() {
        List<SupplyCatalogItem> daTai = new ArrayList<>();
        if (cacDichVuThanhVien != null && cacDichVuThanhVien.inventoryRepository() != null) {
            try {
                Map<Integer, String> khoCacTen = new LinkedHashMap<>();
                for (MatHang matHang : vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new DanhMucKhoHandler(cacDichVuThanhVien.inventoryRepository())).findMatHang("", true)) {
                    if (matHang == null || matHang.getLoaiItem() != LoaiMatHang.VAT_TU) continue;
                    int maKho = 4;
                    BigDecimal tongTonKho = BigDecimal.ZERO;
                    if (matHang.getTonKhos() != null && !matHang.getTonKhos().isEmpty()) {
                        maKho = matHang.getTonKhos().get(0).getMaKho();
                        for (TonKho tk : matHang.getTonKhos()) {
                            if (tk != null && tk.getSoLuongTon() != null) tongTonKho = tongTonKho.add(tk.getSoLuongTon());
                        }
                    }
                    String tenKho = khoCacTen.computeIfAbsent(maKho, id ->
                            vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new DanhMucKhoHandler(cacDichVuThanhVien.inventoryRepository())).findKhoTheoId(id).map(Kho::getTenKho).orElse("Kho Vật Tư Y Tế"));
                    String danhMuc = KhamBenhThanhPhanGiaoDien.safeText(matHang.getHoatChat(), "Vật tư y tế");
                    BigDecimal gia = matHang.getGiaBanMacDinh() != null ? matHang.getGiaBanMacDinh() : BigDecimal.ZERO;
                    daTai.add(new SupplyCatalogItem(
                            matHang.getId() != null ? matHang.getId() : 0,
                            safeText(matHang.getMaItem()), safeText(matHang.getTenItem()), safeText(matHang.getDonViCoBan()),
                            danhMuc, maKho, tenKho, tongTonKho, gia));
                }
            } catch (Exception ignored) {
            }
        }
        return daTai;
    }

    // Tải vật tư danh mục các mục
    public void loadSupplyCatalogItems(List<SupplyCatalogItem> items) {
        tatCaVatTu.clear();
        if (items != null) tatCaVatTu.addAll(items);
        daChonDanhMucBoLoc = null;
        rebuildCategoryTree();
        if (cmpKhamBenhChiDinhVatTuMucTen != null) {
            cmpKhamBenhChiDinhVatTuMucTen.removeAllItems();
            for (SupplyCatalogItem phanTu : tatCaVatTu) cmpKhamBenhChiDinhVatTuMucTen.addItem(phanTu.code() + " - " + phanTu.name());
        }
        refreshCatalogTable();
        if (!cacVatTuDaLoc.isEmpty()) {
            tblKhamBenhChiDinhVatTuVatTu.setRowSelectionInterval(0, 0);
            selectCatalogItem(cacVatTuDaLoc.get(0));
        } else {
            daChonVatTuPhanTu = null;
            if (txtKhamBenhChiDinhVatTuUnit != null) txtKhamBenhChiDinhVatTuUnit.setText("");
            if (txtKhamBenhChiDinhVatTuStore != null) txtKhamBenhChiDinhVatTuStore.setText("");
        }
    }

    // Dựng lại nhóm danh mục cây danh mục
    private void rebuildCategoryTree() {
        if (moHinhDanhMucCay == null || treKhamBenhChiDinhVatTuDanhMucCay == null) return;
        DefaultMutableTreeNode goc = new DefaultMutableTreeNode("Tất cả vật tư (" + tatCaVatTu.size() + ")");
        Map<String, Integer> nhomCacSoLuong = new LinkedHashMap<>();
        for (SupplyCatalogItem phanTu : tatCaVatTu) {
            nhomCacSoLuong.merge(KhamBenhThanhPhanGiaoDien.safeText(phanTu.category(), "Vật tư y tế"), 1, Integer::sum);
        }
        nhomCacSoLuong.forEach((k, v) -> goc.add(new DefaultMutableTreeNode(k + " (" + v + ")")));
        moHinhDanhMucCay.setRoot(goc);
        KhamBenhThanhPhanGiaoDien.expandAllNodes(treKhamBenhChiDinhVatTuDanhMucCay, 0, treKhamBenhChiDinhVatTuDanhMucCay.getRowCount());
    }

    // Làm mới danh mục bảng
    private void refreshCatalogTable() {
        if (moHinhBang == null) return;
        cacVatTuDaLoc.clear();
        moHinhBang.setRowCount(0);
        String keyword = cmpKhamBenhChiDinhVatTuMucTen != null && cmpKhamBenhChiDinhVatTuMucTen.getEditor() != null && cmpKhamBenhChiDinhVatTuMucTen.getEditor().getItem() != null
                ? cmpKhamBenhChiDinhVatTuMucTen.getEditor().getItem().toString().trim().toLowerCase(Locale.ROOT) : "";
        boolean apDungTuKhoa = !keyword.isEmpty() && findCatalogItemByLabelOrCode(keyword) == null;

        for (SupplyCatalogItem phanTu : tatCaVatTu) {
            if (daChonDanhMucBoLoc != null && !daChonDanhMucBoLoc.equalsIgnoreCase(phanTu.category())) continue;
            if (apDungTuKhoa && !phanTu.code().toLowerCase(Locale.ROOT).contains(keyword)
                    && !phanTu.name().toLowerCase(Locale.ROOT).contains(keyword)) continue;
            cacVatTuDaLoc.add(phanTu);
            String vanBanGia = KhamBenhThanhPhanGiaoDien.formatMoney(phanTu.price());
            moHinhBang.addRow(new Object[]{
                    phanTu.code(), phanTu.name(), phanTu.unit(), phanTu.warehouseName(),
                    phanTu.stockQty().stripTrailingZeros().toPlainString(), vanBanGia, vanBanGia});
        }
        for (int i = moHinhBang.getRowCount(); i < 15; i++) {
            moHinhBang.addRow(new Object[]{"", "", "", "", "", "", ""});
        }
    }

    // Tìm danh mục mục theo nhãn hoặc mã
    private SupplyCatalogItem findCatalogItemByLabelOrCode(String query) {
        if (query == null || query.isBlank()) return null;
        String q = query.trim();
        for (SupplyCatalogItem phanTu : tatCaVatTu) {
            if (phanTu.code().equalsIgnoreCase(q) || (phanTu.code() + " - " + phanTu.name()).equalsIgnoreCase(q) || phanTu.name().equalsIgnoreCase(q)) {
                return phanTu;
            }
        }
        return null;
    }

    // Chọn danh mục mục theo mã
    public void selectCatalogItemByCode(String code) {
        SupplyCatalogItem phanTu = findCatalogItemByLabelOrCode(code);
        if (phanTu != null) selectCatalogItem(phanTu);
    }

    // Chọn danh mục mục
    private void selectCatalogItem(SupplyCatalogItem item) {
        this.daChonVatTuPhanTu = item;
        if (item == null) return;
        if (cmpKhamBenhChiDinhVatTuMucTen != null) cmpKhamBenhChiDinhVatTuMucTen.setSelectedItem(item.code() + " - " + item.name());
        if (txtKhamBenhChiDinhVatTuUnit != null) txtKhamBenhChiDinhVatTuUnit.setText(item.unit());
        if (txtKhamBenhChiDinhVatTuStore != null) txtKhamBenhChiDinhVatTuStore.setText(item.warehouseName());
    }

    // Gán bệnh nhân
    public void setPatient(AdminPatientItem patient) {
        this.benhNhanThanhVien = patient;
        if (patient == null) return;
        if (patient.maLuotKhamThanhVien > 0) this.hienTaiMaLuotKham = patient.maLuotKhamThanhVien;
        deleteKhamBenhChiDinhVatTuNhap();
        if (cmpKhamBenhChiDinhVatTuBenhNhanBangThongBao != null) cmpKhamBenhChiDinhVatTuBenhNhanBangThongBao.bindPatient(patient);
        if (icdBoChon != null) {
            icdBoChon.setDiagnosis(patient.chanDoanThanhVien);
        }
        if (cmpKhamBenhChiDinhVatTuPhieuNgay != null) {
            cmpKhamBenhChiDinhVatTuPhieuNgay.removeAllItems();
            cmpKhamBenhChiDinhVatTuPhieuNgay.addItem(LocalDateTime.now().format(NGAY_GIO_DINH_DANG));
        }
        updateOrderSummaryAndFinancials();
    }

    // Gán khi vật tư y tế đã lưu hàm gọi lại
    public void setOnSuppliesSavedCallback(Consumer<List<Object[]>> callback) { this.batVatTuDaLuuHamGoiLai = callback; }
    // Gán suppress dialogs
    public void setSuppressDialogs(boolean suppressDialogs) { this.anHopThoai = suppressDialogs; }
    // Kiểm tra xem có phải suppress dialogs
    public boolean isSuppressDialogs() { return anHopThoai; }

    // Kiểm tra xem có phải hộp thoại allowed
    private boolean isModalDialogAllowed() {
        if (anHopThoai || GraphicsEnvironment.isHeadless()) return false;
        String surefire = System.getProperty("surefire.test.class.path");
        return surefire == null || surefire.isBlank();
    }

    // Thực thi lưu
    public void executeSave() { executeSave(false); }

    // Thực thi lưu
    public void executeSave(boolean andClose) {
        if (moHinhBanNhap.isEmpty() && daChonVatTuPhanTu != null) applyKhamBenhChiDinhVatTuDaChon();
        if (moHinhBanNhap.isEmpty()) {
            if (isModalDialogAllowed()) {
                JOptionPane.showMessageDialog(this,
                        "Vui lòng chọn vật tư và nhấn OK (Ctrl+A) để thêm vào phiếu trước khi lưu.",
                        "Phiếu Vật Tư Trống", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }

        List<Object[]> cacDongDaLuu = moHinhBanNhap.toCallbackRows();
        if (cacDichVuThanhVien == null || cacDichVuThanhVien.prescribeMedication() == null) {
            if (batVatTuDaLuuHamGoiLai != null) batVatTuDaLuuHamGoiLai.accept(cacDongDaLuu);
            if (andClose) navigateBack();
            return;
        }

        PhanQuyenNguCanh auth = KhamBenhPhienNguCanh.current();
        if (hienTaiMaLuotKham <= 0 || auth == null || !auth.isValid()) {
            if (isModalDialogAllowed()) {
                JOptionPane.showMessageDialog(this,
                        "Chưa có lượt khám hoặc phiên đăng nhập bác sĩ hợp lệ để lưu phiếu vật tư.",
                        "Không thể lưu phiếu vật tư", JOptionPane.ERROR_MESSAGE);
            }
            return;
        }

        PrescribeThuocCommand cmd = buildPrescribeCommand(auth);
        Integer maDaChonIcd = icdBoChon != null ? icdBoChon.getSelectedIcdId() : null;
        String vanBanChanDoan = icdBoChon != null ? icdBoChon.getDiagnosisTextOnly() : "";
        String chanDoanHienThi = icdBoChon != null ? icdBoChon.getDiagnosisDisplay() : "";
        String truocChanDoan = benhNhanThanhVien != null && benhNhanThanhVien.chanDoanThanhVien != null ? benhNhanThanhVien.chanDoanThanhVien : "";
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
                        String maPhieu = phieuThu != null ? "VT-" + phieuThu.idDonThuoc() : "VT-SUCCESS";
                        if (batVatTuDaLuuHamGoiLai != null) batVatTuDaLuuHamGoiLai.accept(cacDongDaLuu);
                        deleteKhamBenhChiDinhVatTuNhap();
                        if (isModalDialogAllowed()) {
                            JOptionPane.showMessageDialog(ChiDinhVatTuYTeBieuMau.this,
                                    "Đã lưu phiếu chỉ định vật tư vào CSDL thành công!\n▶ Mã phiếu: " + maPhieu,
                                    "Lưu Chỉ Định Vật Tư", JOptionPane.INFORMATION_MESSAGE);
                        }
                        if (andClose) navigateBack();
                    } else if (isModalDialogAllowed()) {
                        String err = res == null ? "Không nhận được kết quả từ hệ thống."
                                : res.getError().map(e -> e.thongDiep()).orElse("Không thể lưu phiếu vật tư.");
                        JOptionPane.showMessageDialog(ChiDinhVatTuYTeBieuMau.this, err, "Lỗi Nghiệp Vụ", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception ex) {
                    if (isModalDialogAllowed()) {
                        JOptionPane.showMessageDialog(ChiDinhVatTuYTeBieuMau.this,
                                "Lỗi khi lưu phiếu vật tư: " + ex.getMessage(), "Lỗi Hệ Thống", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }
        }.execute();
    }

    // Dựng prescribe lệnh xử lý
    public PrescribeThuocCommand buildPrescribeCommand(PhanQuyenNguCanh auth) {
        return moHinhBanNhap.buildPrescribeCommand(hienTaiMaLuotKham, hienTaiMaBacSi, hienTaiMaCoSo, auth);
    }

    // Áp dụng chỉ định vùng chọn
    private void applyKhamBenhChiDinhVatTuDaChon() {
        SupplyCatalogItem dich = daChonVatTuPhanTu;
        if (dich == null && tblKhamBenhChiDinhVatTuVatTu != null && tblKhamBenhChiDinhVatTuVatTu.getSelectedRow() >= 0 && tblKhamBenhChiDinhVatTuVatTu.getSelectedRow() < cacVatTuDaLoc.size()) {
            dich = cacVatTuDaLoc.get(tblKhamBenhChiDinhVatTuVatTu.getSelectedRow());
        }
        if (dich == null && !cacVatTuDaLoc.isEmpty()) dich = cacVatTuDaLoc.get(0);
        if (dich == null) {
            if (isModalDialogAllowed()) {
                JOptionPane.showMessageDialog(this, "Chưa có vật tư nào được chọn.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }
        confirmKhamBenhChiDinhVatTuNhap(dich, parsePositiveQty(txtKhamBenhChiDinhVatTuSoLuong != null ? txtKhamBenhChiDinhVatTuSoLuong.getText() : "1"));
    }

    // Xác nhận vật tư nháp
    public void confirmKhamBenhChiDinhVatTuNhap(SupplyCatalogItem item, BigDecimal qty) {
        moHinhBanNhap.addOrMerge(item, qty);
        if (txtKhamBenhChiDinhVatTuSoLuong != null) txtKhamBenhChiDinhVatTuSoLuong.setText("1");
        refreshDraftTable();
        updateOrderSummaryAndFinancials();
    }

    // Xóa trắng nháp vật tư y tế
    public void deleteKhamBenhChiDinhVatTuNhap() {
        moHinhBanNhap.clear();
        refreshDraftTable();
        updateOrderSummaryAndFinancials();
    }

    // Làm mới nháp bảng
    private void refreshDraftTable() {
        if (cmpKhamBenhChiDinhVatTuBanNhapChiDinhThe != null) cmpKhamBenhChiDinhVatTuBanNhapChiDinhThe.setRows(moHinhBanNhap.toDraftTableRows());
        if (tabKhamBenhChiDinhVatTuTheKhung != null && tabKhamBenhChiDinhVatTuTheKhung.getTabCount() > 1) {
            tabKhamBenhChiDinhVatTuTheKhung.setTitleAt(1, "Phiếu Đang Kê (" + moHinhBanNhap.size() + ")");
        }
    }

    // Cập nhật chỉ định tóm tắt và financials
    private void updateOrderSummaryAndFinancials() {
        if (lblKhamBenhChiDinhVatTuPhieuNoiDung != null) lblKhamBenhChiDinhVatTuPhieuNoiDung.setText(moHinhBanNhap.buildStatusSummaryText());
        VatTuDangKeMoHinh.FinancialSnapshot anhChup = moHinhBanNhap.calculateFinancials(benhNhanThanhVien);
        if (lblKhamBenhChiDinhVatTuTongChiPhiGiaTri != null) lblKhamBenhChiDinhVatTuTongChiPhiGiaTri.setText(KhamBenhThanhPhanGiaoDien.formatMoney(anhChup.total()));
        if (lblKhamBenhChiDinhVatTuBHYTChiPhiGiaTri != null) lblKhamBenhChiDinhVatTuBHYTChiPhiGiaTri.setText(KhamBenhThanhPhanGiaoDien.formatMoney(anhChup.bhyt()));
        if (lblKhamBenhChiDinhVatTuBenhNhanChiPhiGiaTri != null) lblKhamBenhChiDinhVatTuBenhNhanChiPhiGiaTri.setText(KhamBenhThanhPhanGiaoDien.formatMoney(anhChup.patient()));
        if (lblKhamBenhChiDinhVatTuTamUngGiaTri != null) lblKhamBenhChiDinhVatTuTamUngGiaTri.setText("0");
        if (lblKhamBenhChiDinhVatTuGiaTriConLai != null) lblKhamBenhChiDinhVatTuGiaTriConLai.setText("0");
    }

    // Đóng without saving
    public void closeWithoutSaving() {
        if (!moHinhBanNhap.isEmpty() && isModalDialogAllowed()) {
            int ketQua = JOptionPane.showConfirmDialog(this,
                    "Phiếu vật tư đang kê chưa được lưu. Bạn có chắc muốn đóng và quay lại màn hình Khám Bệnh?",
                    "Xác Nhận Đóng", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (ketQua != JOptionPane.YES_OPTION) return;
        }
        deleteKhamBenhChiDinhVatTuNhap();
        navigateBack();
    }

    // Điều hướng tới quay lại
    private void navigateBack() {
        if (batDongHamGoiLai != null) {
            batDongHamGoiLai.run();
        } else if (chuSoHuuCuaSoThanhVien != null) {
            chuSoHuuCuaSoThanhVien.dispose();
        }
    }

    // Phân tích dương số lượng
    private static BigDecimal parsePositiveQty(String raw) {
        if (raw == null || raw.isBlank()) return BigDecimal.ONE;
        BigDecimal val = KhamBenhThanhPhanGiaoDien.parseDecimalSafe(raw.replace(",", "."));
        return val.compareTo(BigDecimal.ZERO) > 0 ? val : BigDecimal.ONE;
    }

    // Xử lý phần nội dung nhãn
    private static JLabel bodyLabel(String text) {
        JLabel lblKhamBenhChiDinhVatTuThongTin2 = new JLabel(text);
        lblKhamBenhChiDinhVatTuThongTin2.setFont(UngDungPhongChu.THAN);
        return lblKhamBenhChiDinhVatTuThongTin2;
    }

    // Tạo read chỉ ô nhập
    private static JTextField createReadOnlyField(int width, int align) {
        JTextField txtKhamBenhChiDinhVatTuTf = new JTextField("");
        txtKhamBenhChiDinhVatTuTf.setFont(UngDungPhongChu.THAN);
        txtKhamBenhChiDinhVatTuTf.setPreferredSize(new Dimension(width, 24));
        txtKhamBenhChiDinhVatTuTf.setEditable(false);
        txtKhamBenhChiDinhVatTuTf.setBackground(Color.WHITE);
        txtKhamBenhChiDinhVatTuTf.setHorizontalAlignment(align);
        return txtKhamBenhChiDinhVatTuTf;
    }

    // Xử lý chỉ số giá trị nhãn
    private static JLabel metricValueLabel(Color color) {
        JLabel lblKhamBenhChiDinhVatTu0 = new JLabel("0");
        lblKhamBenhChiDinhVatTu0.setFont(UngDungPhongChu.THAN_DAM);
        lblKhamBenhChiDinhVatTu0.setForeground(color);
        return lblKhamBenhChiDinhVatTu0;
    }

    // Lấy giá trị an toàn nội dung chữ
    private static String safeText(String val) { return val == null ? "" : val; }

    // Lấy mã bệnh ICD danh mục từ các dịch vụ
    private List<ICD> fetchIcdCatalogFromServices() {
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

    // Lấy tất cả vật tư y tế
    public List<SupplyCatalogItem> getAllSupplies() { return List.copyOf(tatCaVatTu); }
    // Lấy nháp vật tư các mục
    public List<SupplyDraftItem> getDraftSupplyItems() { return moHinhBanNhap.snapshot(); }
    // Lấy nút lưu
    public JButton getBtnSave() { return btnKhamBenhChiDinhVatTuLuu; }
    // Lấy nút lưu và đóng
    public JButton getBtnSaveAndClose() { return btnKhamBenhChiDinhVatTuLuuVaDong; }
    // Lấy nút đóng
    public JButton getBtnClose() { return btnKhamBenhChiDinhVatTuDong; }
    // Lấy vật tư y tế bảng
    public JTable getSuppliesTable() { return tblKhamBenhChiDinhVatTuVatTu; }
    // Lấy bảng mô hình dữ liệu
    public DefaultTableModel getTableModel() { return moHinhBang; }
    // Lấy bệnh nhân
    public AdminPatientItem getPatient() { return benhNhanThanhVien; }
    // Lấy lbl tổng chi phí val
    public JLabel getLblTotalCostVal() { return lblKhamBenhChiDinhVatTuTongChiPhiGiaTri; }
    // Lấy txt số lượng
    public JTextField getTxtQty() { return txtKhamBenhChiDinhVatTuSoLuong; }
    // Lấy txt store
    public JTextField getTxtStore() { return txtKhamBenhChiDinhVatTuStore; }
    // Lấy mã bệnh ICD selector
    public BoChonChanDoanIcd getIcdSelector() { return icdBoChon; }
}
