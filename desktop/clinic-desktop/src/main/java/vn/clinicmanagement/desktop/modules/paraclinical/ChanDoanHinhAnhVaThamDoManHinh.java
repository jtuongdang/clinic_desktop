package vn.clinicmanagement.desktop.modules.paraclinical;
import vn.clinicmanagement.desktop.modules.paraclinical.dialogs.KetQuaCanLamSangHopThoai;

import vn.clinicmanagement.application.cls.handler.ChiDinhCanLamSangHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaCommand;
import vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaBienNhan;
import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.ChiDinhChanDoanHinhAnhRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.ThongTinChanDoanHinhAnhRepository;
import vn.clinicmanagement.application.cls.interfaces.IThongTinChanDoanHinhAnhRepository.ThongTinChanDoanHinhAnhRecord;

import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.components.CoKieuBang;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.config.GiaoDienHangSo;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Phân hệ Cận Lâm Sàng & Chẩn Đoán Hình Ảnh (HD-INTEG-03).
 * Nâng cấp từ bảng tĩnh sang phân hệ điều hành cận lâm sàng hoàn chỉnh:
 * - Tiếp nhận chỉ định cận lâm sàng theo y lệnh bác sĩ.
 * - Bộ lọc nâng cao: Tìm kiếm bệnh nhân / mã chỉ định, lọc theo trạng thái phiếu.
 * - Mở hộp thoại nhập kết quả CLS (ParaclinicalResultEntryDialog) cập nhật vào CSDL.
 * - Đấu nối Clean Architecture qua ParaclinicalCompositionRoot.Services.
 */
public class ChanDoanHinhAnhVaThamDoManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "CĐHA & Thăm Dò";

    public static class ParaclinicalOrderRow {
        public final int id;
        public final String tenBenhNhanThanhVien;
        public final String tenDichVuThanhVien;
        public final String tenBacSiThanhVien;
        public final String trangThaiThanhVien2;
        public final String trangThaiHienThiThanhVien;
        public final String trangThaiThanhToan;

        public ParaclinicalOrderRow(int id, String patientName, String serviceName,
                                   String doctorName, String status, String statusDisplay) {
            this(id, patientName, serviceName, doctorName, status, statusDisplay, "Chưa có thông tin");
        }

        public ParaclinicalOrderRow(int id, String patientName, String serviceName,
                String doctorName, String status, String statusDisplay, String paymentStatus) {
            this.trangThaiThanhToan = paymentStatus;
            this.id = id;
            this.tenBenhNhanThanhVien = patientName;
            this.tenDichVuThanhVien = serviceName;
            this.tenBacSiThanhVien = doctorName;
            this.trangThaiThanhVien2 = status;
            this.trangThaiHienThiThanhVien = statusDisplay;
        }
    }

    private final vn.clinicmanagement.application.cls.handler.DanhSachChanDoanHinhAnhHandler boTaiDanhSach;
    private SwingWorker<?, ?> tacVuTai, tacVuLichSu;
    private long lanTaiLichSu;
    private boolean dangDienBang, dangTai;
    private vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh phienDaTai;
    private final CanLamSangCompositionRoot.Services cacDichVuThanhVien;
    private final List<ParaclinicalOrderRow> tatCaCacChiDinhThanhVien = new ArrayList<>();
    private final List<ParaclinicalOrderRow> tatCaDaLocChiDinh = new ArrayList<>();
    private final List<ParaclinicalOrderRow> daHienThiCacChiDinh = new ArrayList<>();
    private final vn.clinicmanagement.desktop.core.components.ThanhPhanTrang thanhPhanTrangCDHA =
            new vn.clinicmanagement.desktop.core.components.ThanhPhanTrang(50, true);

    private static final class BangDanhSach extends DefaultTableModel {
        BangDanhSach(String[] cot) { super(cot, 0); }
        @Override public boolean isCellEditable(int row, int column) { return false; }
        @SuppressWarnings({"rawtypes", "unchecked"})
        void thayDong(List<Object[]> dong) {
            java.util.Vector<java.util.Vector> duLieu = new java.util.Vector<>();
            for (Object[] hang : dong) duLieu.add(new java.util.Vector<>(java.util.Arrays.asList(hang)));
            dataVector = duLieu;
            fireTableDataChanged();
        }
    }
    private BangDanhSach moHinhBang;
    private CoKieuBang cmpCanLamSangChanDoanHinhAnhDieuKhien;
    private JTextField txtCanLamSangChanDoanHinhAnhTimKiem;
    private JComboBox<String> cmpCanLamSangChanDoanHinhAnhTrangThaiBoLoc;
    private JButton btnCanLamSangChanDoanHinhAnhNhapKetQua;
    private JButton btnCanLamSangChanDoanHinhAnhLamMoi;
    private JLabel lblCanLamSangChanDoanHinhAnhSoLuongHangDoi;
    private JLabel lblCanLamSangChanDoanHinhAnhGiaTriBenhNhan;
    private JLabel lblCanLamSangChanDoanHinhAnhGiaTriDichVu;
    private JLabel lblCanLamSangChanDoanHinhAnhGiaTriBacSi;
    private JLabel lblCanLamSangChanDoanHinhAnhGiaTriTrangThai;
    private JLabel lblCanLamSangChanDoanHinhAnhGiaTriToan;
    private DefaultTableModel moHinhChiTietThanhVien;
    private java.util.Map<Integer, ThongTinChanDoanHinhAnhRecord> thongTinChanDoanHinhAnh = java.util.Map.of();
    private JLabel lblCanLamSangChanDoanHinhAnhBenhNhanBangThongBao, lblCanLamSangChanDoanHinhAnhGiaTriChanDoan, lblCanLamSangChanDoanHinhAnhGiaTriMaVach, lblCanLamSangChanDoanHinhAnhGiaTriDaThucHien, lblCanLamSangChanDoanHinhAnhGiaTriDaTra;
    private JTextArea txaCanLamSangChanDoanHinhAnhTongHop;
    private JTextField txtCanLamSangChanDoanHinhAnhKetLuan;
    private JButton btnCanLamSangChanDoanHinhAnhLuuBanNhap, btnCanLamSangChanDoanHinhAnhKetQuaIn, btnCanLamSangChanDoanHinhAnhLichSu, btnCanLamSangChanDoanHinhAnhAnhKetQua;
    private JSplitPane splCanLamSangChanDoanHinhAnhKhongGianLamViec;
    private long taiTheHeThanhVien;
    private boolean dangBanThanhVien;
    private Integer maChiDinhDangSua;
    private String tongHopDaTai = "", daTaiKetLuan = "";
    private record EditorDraft(String summary, String conclusion) {}
    private final java.util.Map<Integer, EditorDraft> cacBanNhap = new java.util.HashMap<>();
    private java.time.LocalDate tuNgayThanhVien = java.time.LocalDate.now().minusDays(29), denNgayThanhVien = java.time.LocalDate.now();
    private JComboBox<String> cmpCanLamSangChanDoanHinhAnhLoaiNgay;
    private JLabel lblCanLamSangChanDoanHinhAnhKhoangNgay;
    private static final java.time.format.DateTimeFormatter THOI_GIAN = java.time.format.DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    public ChanDoanHinhAnhVaThamDoManHinh() {
        this(GraphicsEnvironment.isHeadless() || System.getProperty("surefire.test.class.path") != null
                ? CanLamSangCompositionRoot.createDefault() : CanLamSangCompositionRoot.createProduction());
    }

    public ChanDoanHinhAnhVaThamDoManHinh(CanLamSangCompositionRoot.Services services) {
        this(services, GraphicsEnvironment.isHeadless() || System.getProperty("surefire.test.class.path") != null
                ? null : vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(
                        UngDungHandlerFactory.createDanhSachChanDoanHinhAnhHandler()));
    }

    ChanDoanHinhAnhVaThamDoManHinh(CanLamSangCompositionRoot.Services services,
            vn.clinicmanagement.application.cls.handler.DanhSachChanDoanHinhAnhHandler boTaiDanhSach) {
        super("paraclinical", TIEU_DE, "🔬");
        this.boTaiDanhSach = boTaiDanhSach;
        this.cacDichVuThanhVien = services != null ? services : CanLamSangCompositionRoot.createDefault();
        initUI();
    }

    // Khởi tạo bố cục các thành phần giao diện
    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(GiaoDienHangSo.BANG_DIEU_KHIEN_MAU_NEN);
        JPanel pnlCanLamSangChanDoanHinhAnhCongCu = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        pnlCanLamSangChanDoanHinhAnhCongCu.setBackground(new Color(249, 249, 249));
        pnlCanLamSangChanDoanHinhAnhCongCu.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(185, 185, 185)));
        txtCanLamSangChanDoanHinhAnhTimKiem = new JTextField(20);
        txtCanLamSangChanDoanHinhAnhTimKiem.setFont(UngDungPhongChu.THAN);
        txtCanLamSangChanDoanHinhAnhTimKiem.putClientProperty("JTextField.placeholderText", "Mã phiếu, bệnh nhân, dịch vụ");
        txtCanLamSangChanDoanHinhAnhTimKiem.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { locCDHATheoBoLoc(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { locCDHATheoBoLoc(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { locCDHATheoBoLoc(); }
        });
        cmpCanLamSangChanDoanHinhAnhTrangThaiBoLoc = new JComboBox<>(new String[]{"Tất cả phiếu", "Chờ thực hiện", "Đang thực hiện", "Đã có kết quả", "Đã hủy"});
        cmpCanLamSangChanDoanHinhAnhTrangThaiBoLoc.setFont(UngDungPhongChu.THAN);
        cmpCanLamSangChanDoanHinhAnhTrangThaiBoLoc.addActionListener(e -> locCDHATheoBoLoc());
        btnCanLamSangChanDoanHinhAnhLamMoi = new JButton("Làm Mới");
        btnCanLamSangChanDoanHinhAnhLamMoi.setFont(UngDungPhongChu.THAN);
        btnCanLamSangChanDoanHinhAnhLamMoi.addActionListener(e -> refreshData());
        btnCanLamSangChanDoanHinhAnhNhapKetQua = new JButton("Nhập Kết Quả / Trả Kết Quả");
        btnCanLamSangChanDoanHinhAnhNhapKetQua.setFont(UngDungPhongChu.THAN_DAM);
        btnCanLamSangChanDoanHinhAnhNhapKetQua.setForeground(new Color(18, 92, 166));
        btnCanLamSangChanDoanHinhAnhNhapKetQua.addActionListener(e -> openCDHANhapKetQuaChiDinhDaChon());
        JButton btnCanLamSangChanDoanHinhAnhTrinhDon = tool("Menu", "MENU", true);
        JPopupMenu pumCanLamSangChanDoanHinhAnhTuyChon = new JPopupMenu();
        JMenuItem mniCanLamSangChanDoanHinhAnhTatCaPhieu = new JMenuItem("Tất cả phiếu");
        mniCanLamSangChanDoanHinhAnhTatCaPhieu.addActionListener(e -> { txtCanLamSangChanDoanHinhAnhTimKiem.setText(""); cmpCanLamSangChanDoanHinhAnhTrangThaiBoLoc.setSelectedIndex(0); locCDHATheoBoLoc(); });
        pumCanLamSangChanDoanHinhAnhTuyChon.add(mniCanLamSangChanDoanHinhAnhTatCaPhieu);
        btnCanLamSangChanDoanHinhAnhTrinhDon.addActionListener(e -> pumCanLamSangChanDoanHinhAnhTuyChon.show(btnCanLamSangChanDoanHinhAnhTrinhDon, 0, btnCanLamSangChanDoanHinhAnhTrinhDon.getHeight()));
        JButton btnCanLamSangChanDoanHinhAnhTimKiem = tool("Tìm Kiếm", "SEARCH", true);
        btnCanLamSangChanDoanHinhAnhTimKiem.addActionListener(e -> txtCanLamSangChanDoanHinhAnhTimKiem.requestFocusInWindow());
        btnCanLamSangChanDoanHinhAnhLamMoi.setIcon(icon("REFRESH", 30));
        pnlCanLamSangChanDoanHinhAnhCongCu.add(btnCanLamSangChanDoanHinhAnhTrinhDon);
        cmpCanLamSangChanDoanHinhAnhLoaiNgay = new JComboBox<>(new String[]{"Ngày y lệnh", "Ngày trả kết quả"});
        cmpCanLamSangChanDoanHinhAnhLoaiNgay.setFont(UngDungPhongChu.THAN);
        cmpCanLamSangChanDoanHinhAnhLoaiNgay.addActionListener(e -> doiKhoangTai());
        JPanel pnlCanLamSangChanDoanHinhAnhBoLoc = new JPanel(new GridLayout(2, 1, 0, 3)); pnlCanLamSangChanDoanHinhAnhBoLoc.setOpaque(false);
        pnlCanLamSangChanDoanHinhAnhBoLoc.add(cmpCanLamSangChanDoanHinhAnhLoaiNgay); pnlCanLamSangChanDoanHinhAnhBoLoc.add(cmpCanLamSangChanDoanHinhAnhTrangThaiBoLoc);
        pnlCanLamSangChanDoanHinhAnhCongCu.add(pnlCanLamSangChanDoanHinhAnhBoLoc);
        pnlCanLamSangChanDoanHinhAnhCongCu.add(btnCanLamSangChanDoanHinhAnhLamMoi);
        pnlCanLamSangChanDoanHinhAnhCongCu.add(btnCanLamSangChanDoanHinhAnhTimKiem);
        lblCanLamSangChanDoanHinhAnhBenhNhanBangThongBao = new JLabel(" ", SwingConstants.RIGHT);
        lblCanLamSangChanDoanHinhAnhBenhNhanBangThongBao.setFont(UngDungPhongChu.THAN_DAM);
        lblCanLamSangChanDoanHinhAnhBenhNhanBangThongBao.setForeground(new Color(128, 0, 0));
        JPanel pnlCanLamSangChanDoanHinhAnhTren = new JPanel(new BorderLayout());
        pnlCanLamSangChanDoanHinhAnhTren.setBackground(new Color(249, 249, 249));
        pnlCanLamSangChanDoanHinhAnhTren.add(pnlCanLamSangChanDoanHinhAnhCongCu, BorderLayout.WEST);
        pnlCanLamSangChanDoanHinhAnhTren.add(lblCanLamSangChanDoanHinhAnhBenhNhanBangThongBao, BorderLayout.CENTER);
        pnlCanLamSangChanDoanHinhAnhTren.setBorder(new EmptyBorder(0, 0, 0, 12));
        pnlCanLamSangChanDoanHinhAnhCongCu.setName("imaging.toolbar");
        add(pnlCanLamSangChanDoanHinhAnhTren, BorderLayout.NORTH);

        // Hàng đợi bên trái, thông tin và dịch vụ của phiếu đang chọn bên phải.
        String[] cols = {"Mã phiếu", "Bệnh nhân", "Dịch vụ", "Trạng thái"};
        moHinhBang = new BangDanhSach(cols);

        cmpCanLamSangChanDoanHinhAnhDieuKhien = new CoKieuBang(moHinhBang);
        cmpCanLamSangChanDoanHinhAnhDieuKhien.setRowHeight(28);
        cmpCanLamSangChanDoanHinhAnhDieuKhien.setFont(UngDungPhongChu.THAN);
        cmpCanLamSangChanDoanHinhAnhDieuKhien.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        cmpCanLamSangChanDoanHinhAnhDieuKhien.setFillsViewportHeight(true);
        cmpCanLamSangChanDoanHinhAnhDieuKhien.setShowGrid(true);
        cmpCanLamSangChanDoanHinhAnhDieuKhien.setGridColor(new Color(220, 222, 226));

        // Renderer cho cột Trạng Thái với badge màu
        cmpCanLamSangChanDoanHinhAnhDieuKhien.getColumnModel().getColumn(3).setCellRenderer(new ParaclinicalStatusCellRenderer());
        cmpCanLamSangChanDoanHinhAnhDieuKhien.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && !dangDienBang && !dangTai) openCDHAChiDinhDangChon();
        });

        // Xử lý Double Click và Context Menu
        cmpCanLamSangChanDoanHinhAnhDieuKhien.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    openCDHANhapKetQuaChiDinhDaChon();
                }
            }

            // Xử lý khi người dùng giữ chuột
            @Override
            public void mousePressed(MouseEvent e) {
                maybeShowContextMenu(e);
            }

            // Xử lý khi người dùng thả chuột
            @Override
            public void mouseReleased(MouseEvent e) {
                maybeShowContextMenu(e);
            }
        });

        JPanel pnlCanLamSangChanDoanHinhAnhTrai = new JPanel(new BorderLayout());
        pnlCanLamSangChanDoanHinhAnhTrai.setMinimumSize(new Dimension(280, 0));
        lblCanLamSangChanDoanHinhAnhSoLuongHangDoi = new JLabel("Tất cả phiếu (0)", SwingConstants.CENTER);
        lblCanLamSangChanDoanHinhAnhSoLuongHangDoi.setFont(UngDungPhongChu.THAN_DAM);
        lblCanLamSangChanDoanHinhAnhSoLuongHangDoi.setOpaque(true);
        lblCanLamSangChanDoanHinhAnhSoLuongHangDoi.setBackground(new Color(252, 244, 214));
        lblCanLamSangChanDoanHinhAnhSoLuongHangDoi.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(195, 206, 220)));
        JPanel pnlCanLamSangChanDoanHinhAnhTieuDeHangDoi = new JPanel(new BorderLayout());
        pnlCanLamSangChanDoanHinhAnhTieuDeHangDoi.add(lblCanLamSangChanDoanHinhAnhSoLuongHangDoi, BorderLayout.NORTH);
        txtCanLamSangChanDoanHinhAnhTimKiem.setBackground(new Color(255, 255, 216));
        lblCanLamSangChanDoanHinhAnhKhoangNgay = new JLabel(); updateCDHAKhoangNgay();
        lblCanLamSangChanDoanHinhAnhKhoangNgay.setOpaque(true); lblCanLamSangChanDoanHinhAnhKhoangNgay.setBackground(new Color(255, 255, 207));
        lblCanLamSangChanDoanHinhAnhKhoangNgay.setFont(UngDungPhongChu.THAN);
        lblCanLamSangChanDoanHinhAnhKhoangNgay.setBorder(new EmptyBorder(5, 6, 5, 6));
        lblCanLamSangChanDoanHinhAnhKhoangNgay.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblCanLamSangChanDoanHinhAnhKhoangNgay.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { chooseDateRange(); }
        });
        pnlCanLamSangChanDoanHinhAnhTieuDeHangDoi.add(lblCanLamSangChanDoanHinhAnhKhoangNgay, BorderLayout.CENTER);
        pnlCanLamSangChanDoanHinhAnhTieuDeHangDoi.add(txtCanLamSangChanDoanHinhAnhTimKiem, BorderLayout.SOUTH);
        pnlCanLamSangChanDoanHinhAnhTrai.add(pnlCanLamSangChanDoanHinhAnhTieuDeHangDoi, BorderLayout.NORTH);
        pnlCanLamSangChanDoanHinhAnhTrai.setPreferredSize(new Dimension(350, 600));
        JScrollPane scrCanLamSangChanDoanHinhAnhBang = new JScrollPane(cmpCanLamSangChanDoanHinhAnhDieuKhien);
        scrCanLamSangChanDoanHinhAnhBang.setBorder(BorderFactory.createEmptyBorder());
        scrCanLamSangChanDoanHinhAnhBang.getViewport().setBackground(Color.WHITE);
        pnlCanLamSangChanDoanHinhAnhTrai.add(scrCanLamSangChanDoanHinhAnhBang, BorderLayout.CENTER);
        thanhPhanTrangCDHA.setOnPageChange((p, s) -> renderCDHACurrentPage(selectedOrder()));
        pnlCanLamSangChanDoanHinhAnhTrai.add(thanhPhanTrangCDHA, BorderLayout.SOUTH);

        JPanel pnlCanLamSangChanDoanHinhAnhPhai = buildOrderDetailPanel();
        JSplitPane splCanLamSangChanDoanHinhAnhTach = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, pnlCanLamSangChanDoanHinhAnhTrai, pnlCanLamSangChanDoanHinhAnhPhai);
        splCanLamSangChanDoanHinhAnhTach.setBorder(null);
        splCanLamSangChanDoanHinhAnhTach.setDividerSize(3);
        splCanLamSangChanDoanHinhAnhTach.setResizeWeight(0.245);
        splCanLamSangChanDoanHinhAnhTach.setDividerLocation(350);
        splCanLamSangChanDoanHinhAnhKhongGianLamViec = splCanLamSangChanDoanHinhAnhTach;
        add(splCanLamSangChanDoanHinhAnhTach, BorderLayout.CENTER);

        refreshData();
    }

    private JPanel buildOrderDetailPanel() {
        JPanel pnlCanLamSangChanDoanHinhAnhNoiDung = new JPanel(new BorderLayout());
        pnlCanLamSangChanDoanHinhAnhNoiDung.setBackground(Color.WHITE);
        pnlCanLamSangChanDoanHinhAnhNoiDung.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(195, 206, 220)));

        JPanel pnlCanLamSangChanDoanHinhAnhSieuDuLieu = new JPanel(new GridBagLayout());
        pnlCanLamSangChanDoanHinhAnhSieuDuLieu.setBackground(Color.WHITE);
        pnlCanLamSangChanDoanHinhAnhSieuDuLieu.setBorder(new EmptyBorder(10, 12, 10, 12));
        lblCanLamSangChanDoanHinhAnhGiaTriDichVu = addMetadataPair(pnlCanLamSangChanDoanHinhAnhSieuDuLieu, "Mã phiếu chỉ định:");
        lblCanLamSangChanDoanHinhAnhGiaTriMaVach = addMetadataPair(pnlCanLamSangChanDoanHinhAnhSieuDuLieu, "Barcode:");
        lblCanLamSangChanDoanHinhAnhGiaTriChanDoan = addMetadataPair(pnlCanLamSangChanDoanHinhAnhSieuDuLieu, "Chẩn đoán:");
        lblCanLamSangChanDoanHinhAnhGiaTriBacSi = addMetadataPair(pnlCanLamSangChanDoanHinhAnhSieuDuLieu, "Thông tin chỉ định:");
        lblCanLamSangChanDoanHinhAnhGiaTriDaThucHien = addMetadataPair(pnlCanLamSangChanDoanHinhAnhSieuDuLieu, "Thông tin thực hiện:");
        lblCanLamSangChanDoanHinhAnhGiaTriDaTra = addMetadataPair(pnlCanLamSangChanDoanHinhAnhSieuDuLieu, "Thông tin trả kết quả:");
        lblCanLamSangChanDoanHinhAnhGiaTriTrangThai = addMetadataPair(pnlCanLamSangChanDoanHinhAnhSieuDuLieu, "Trạng thái:");
        lblCanLamSangChanDoanHinhAnhGiaTriToan = addMetadataPair(pnlCanLamSangChanDoanHinhAnhSieuDuLieu, "Viện phí:");
        lblCanLamSangChanDoanHinhAnhGiaTriBenhNhan = lblCanLamSangChanDoanHinhAnhBenhNhanBangThongBao;
        pnlCanLamSangChanDoanHinhAnhNoiDung.add(pnlCanLamSangChanDoanHinhAnhSieuDuLieu, BorderLayout.NORTH);

        moHinhChiTietThanhVien = new DefaultTableModel(new String[]{"Tên dịch vụ CĐHA", "SL", "Mô tả / Kết quả", "Người thực hiện", "Trạng thái"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable tblCanLamSangChanDoanHinhAnhChiTiet = new CoKieuBang(moHinhChiTietThanhVien);
        tblCanLamSangChanDoanHinhAnhChiTiet.setRowHeight(32);
        tblCanLamSangChanDoanHinhAnhChiTiet.setFont(UngDungPhongChu.THAN);
        tblCanLamSangChanDoanHinhAnhChiTiet.setFillsViewportHeight(true);
        tblCanLamSangChanDoanHinhAnhChiTiet.setShowGrid(false);
        JScrollPane scrCanLamSangChanDoanHinhAnhChiTietKhungCuon = new JScrollPane(tblCanLamSangChanDoanHinhAnhChiTiet);
        scrCanLamSangChanDoanHinhAnhChiTietKhungCuon.getViewport().setBackground(Color.WHITE);
        txaCanLamSangChanDoanHinhAnhTongHop = new JTextArea(5, 30);
        txaCanLamSangChanDoanHinhAnhTongHop.setFont(UngDungPhongChu.THAN);
        txaCanLamSangChanDoanHinhAnhTongHop.setLineWrap(true); txaCanLamSangChanDoanHinhAnhTongHop.setWrapStyleWord(true);
        JPanel pnlCanLamSangChanDoanHinhAnhMoTa = new JPanel(new BorderLayout());
        pnlCanLamSangChanDoanHinhAnhMoTa.setBackground(Color.WHITE);
        pnlCanLamSangChanDoanHinhAnhMoTa.add(new JLabel("Mô tả hình ảnh:"), BorderLayout.NORTH);
        pnlCanLamSangChanDoanHinhAnhMoTa.add(new JScrollPane(txaCanLamSangChanDoanHinhAnhTongHop));
        JPanel pnlCanLamSangChanDoanHinhAnhNoiDung2 = new JPanel(new BorderLayout());
        pnlCanLamSangChanDoanHinhAnhNoiDung2.add(scrCanLamSangChanDoanHinhAnhChiTietKhungCuon);
        pnlCanLamSangChanDoanHinhAnhNoiDung2.add(pnlCanLamSangChanDoanHinhAnhMoTa, BorderLayout.SOUTH);
        pnlCanLamSangChanDoanHinhAnhNoiDung.add(pnlCanLamSangChanDoanHinhAnhNoiDung2);

        txtCanLamSangChanDoanHinhAnhKetLuan = new JTextField(); txtCanLamSangChanDoanHinhAnhKetLuan.setFont(UngDungPhongChu.THAN);
        JPanel pnlCanLamSangChanDoanHinhAnhChanTrang = new JPanel(new BorderLayout(4, 4));
        pnlCanLamSangChanDoanHinhAnhChanTrang.setBackground(new Color(249, 249, 249));
        pnlCanLamSangChanDoanHinhAnhChanTrang.setBorder(new EmptyBorder(6, 8, 6, 8));
        JPanel pnlCanLamSangChanDoanHinhAnhDongKetLuan = new JPanel(new BorderLayout(8, 0));
        pnlCanLamSangChanDoanHinhAnhDongKetLuan.setOpaque(false);
        pnlCanLamSangChanDoanHinhAnhDongKetLuan.add(new JLabel("Kết luận:"), BorderLayout.WEST);
        pnlCanLamSangChanDoanHinhAnhDongKetLuan.add(txtCanLamSangChanDoanHinhAnhKetLuan);
        pnlCanLamSangChanDoanHinhAnhChanTrang.add(pnlCanLamSangChanDoanHinhAnhDongKetLuan, BorderLayout.NORTH);
        JPanel pnlCanLamSangChanDoanHinhAnhHanhDong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 2));
        pnlCanLamSangChanDoanHinhAnhHanhDong.setOpaque(false);
        btnCanLamSangChanDoanHinhAnhLichSu = tool("Lịch Sử", "HISTORY", false);
        btnCanLamSangChanDoanHinhAnhLichSu.addActionListener(e -> openCDHALichSuChiDinh());
        btnCanLamSangChanDoanHinhAnhAnhKetQua = tool("Ảnh Kết Quả", "EXPAND", false);
        btnCanLamSangChanDoanHinhAnhAnhKetQua.addActionListener(e -> {
            var ord = selectedOrder();
            if (ord != null) {
                vn.clinicmanagement.desktop.modules.paraclinical.support.AnhKetQuaCdhaHopThoai.moTheoChiDinh(
                        this, ord.id, ord.tenBenhNhanThanhVien + " · " + ord.tenDichVuThanhVien,
                        (aiSummary, aiConclusion) -> {
                            if (!Objects.equals(maChiDinhDangSua, ord.id) || !txaCanLamSangChanDoanHinhAnhTongHop.isEditable()) {
                                return false;
                            }
                            boolean daChen = false;
                            String curMoTa = txaCanLamSangChanDoanHinhAnhTongHop.getText().trim();
                            if (aiSummary != null && !aiSummary.isBlank() && !curMoTa.contains("[Hỗ trợ AI X-quang ngực")) {
                                curMoTa = curMoTa.isEmpty() ? aiSummary : (curMoTa + "\n\n" + aiSummary);
                                txaCanLamSangChanDoanHinhAnhTongHop.setText(curMoTa);
                                daChen = true;
                            }
                            String curKetLuan = txtCanLamSangChanDoanHinhAnhKetLuan.getText().trim();
                            if (curKetLuan.isEmpty() && aiConclusion != null && !aiConclusion.isBlank()) {
                                curKetLuan = aiConclusion;
                                txtCanLamSangChanDoanHinhAnhKetLuan.setText(curKetLuan);
                                daChen = true;
                            }
                            cacBanNhap.put(ord.id, new EditorDraft(
                                    txaCanLamSangChanDoanHinhAnhTongHop.getText(),
                                    txtCanLamSangChanDoanHinhAnhKetLuan.getText()));
                            return daChen;
                        });
            }
        });
        JButton btnCanLamSangChanDoanHinhAnhPhongDen = tool("Phóng To", "EXPAND", false);
        btnCanLamSangChanDoanHinhAnhPhongDen.addActionListener(e -> {
            boolean hienThi = splCanLamSangChanDoanHinhAnhKhongGianLamViec.getLeftComponent().isVisible();
            splCanLamSangChanDoanHinhAnhKhongGianLamViec.getLeftComponent().setVisible(!hienThi);
            if (!hienThi) splCanLamSangChanDoanHinhAnhKhongGianLamViec.setDividerLocation(350);
            btnCanLamSangChanDoanHinhAnhPhongDen.setText(hienThi ? "Thu Nhỏ" : "Phóng To");
            revalidate();
        });
        btnCanLamSangChanDoanHinhAnhLuuBanNhap = tool("Lưu", "SAVE", false);
        btnCanLamSangChanDoanHinhAnhLuuBanNhap.addActionListener(e -> saveCDHABanNhapKetQua());
        btnCanLamSangChanDoanHinhAnhNhapKetQua.setIcon(icon("COLLECT", 28));
        btnCanLamSangChanDoanHinhAnhKetQuaIn = tool("In Kết Quả (F3)", "PRINT", false);
        btnCanLamSangChanDoanHinhAnhKetQuaIn.addActionListener(e -> printCDHAChiDinhDangChon());
        for (JButton btnCanLamSangChanDoanHinhAnhThaoTac2 : List.of(btnCanLamSangChanDoanHinhAnhLichSu, btnCanLamSangChanDoanHinhAnhAnhKetQua, btnCanLamSangChanDoanHinhAnhPhongDen, btnCanLamSangChanDoanHinhAnhLuuBanNhap, btnCanLamSangChanDoanHinhAnhNhapKetQua, btnCanLamSangChanDoanHinhAnhKetQuaIn)) pnlCanLamSangChanDoanHinhAnhHanhDong.add(btnCanLamSangChanDoanHinhAnhThaoTac2);
        pnlCanLamSangChanDoanHinhAnhChanTrang.add(pnlCanLamSangChanDoanHinhAnhHanhDong, BorderLayout.SOUTH);
        pnlCanLamSangChanDoanHinhAnhNoiDung.add(pnlCanLamSangChanDoanHinhAnhChanTrang, BorderLayout.SOUTH);
        shortcut("F5", this::refreshData);
        shortcut("F2", this::saveCDHABanNhapKetQua);
        shortcut("F3", this::printCDHAChiDinhDangChon);
        deleteCDHAChiDinhDangChon();
        return pnlCanLamSangChanDoanHinhAnhNoiDung;
    }

    private JLabel addMetadataPair(JPanel pnlCanLamSangChanDoanHinhAnhKhung, String title) {
        JLabel lblCanLamSangChanDoanHinhAnhThongTin2 = new JLabel(" ");
        lblCanLamSangChanDoanHinhAnhThongTin2.setFont(UngDungPhongChu.THAN_DAM);
        lblCanLamSangChanDoanHinhAnhThongTin2.setForeground(new Color(0, 68, 170));
        JLabel lblCanLamSangChanDoanHinhAnhTieuDe = new JLabel(title); lblCanLamSangChanDoanHinhAnhTieuDe.setFont(UngDungPhongChu.THAN);
        int dong = pnlCanLamSangChanDoanHinhAnhKhung.getComponentCount() / 2;
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = dong; c.gridx = 0; c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 0, 4, 12);
        pnlCanLamSangChanDoanHinhAnhKhung.add(lblCanLamSangChanDoanHinhAnhTieuDe, c);
        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        lblCanLamSangChanDoanHinhAnhThongTin2.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(220, 222, 226)));
        pnlCanLamSangChanDoanHinhAnhKhung.add(lblCanLamSangChanDoanHinhAnhThongTin2, c);
        return lblCanLamSangChanDoanHinhAnhThongTin2;
    }

    private void doiKhoangTai() {
        if (boTaiDanhSach != null) refreshData();
        else locCDHATheoBoLoc();
    }

    private boolean coPhienDaTai() {
        return boTaiDanhSach == null || phienDaTai != null && Objects.equals(phienDaTai,
                vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current());
    }

    private void openCDHAChiDinhDangChon() {
        if (dangBanThanhVien) return;
        if (!coPhienDaTai()) { deleteCDHAChiDinhDangChon(); return; }
        rememberDraft();
        int dong = cmpCanLamSangChanDoanHinhAnhDieuKhien.getSelectedRow();
        if (dong < 0 || dong >= daHienThiCacChiDinh.size()) {
            deleteCDHAChiDinhDangChon();
            return;
        }
        ParaclinicalOrderRow chiDinh = daHienThiCacChiDinh.get(cmpCanLamSangChanDoanHinhAnhDieuKhien.convertRowIndexToModel(dong));
        if (!Objects.equals(maChiDinhDangSua, chiDinh.id)) huyLichSu();
        var info = thongTinChanDoanHinhAnh.get(chiDinh.id);
        lblCanLamSangChanDoanHinhAnhGiaTriBenhNhan.setText(chiDinh.tenBenhNhanThanhVien + (info == null ? "" : " | " + text(info.patientCode())
                + " | " + text(info.gender()) + " | " + (info.birthDate() == null ? "" : info.birthDate())
                + " | " + text(info.subject()) + " | " + text(info.address())));
        lblCanLamSangChanDoanHinhAnhGiaTriDichVu.setText(info == null || text(info.orderCode()).isBlank() ? "CLS-" + chiDinh.id : info.orderCode());
        lblCanLamSangChanDoanHinhAnhGiaTriMaVach.setText(info == null ? "—" : text(info.barcode()));
        lblCanLamSangChanDoanHinhAnhGiaTriChanDoan.setText(info == null ? "—" : text(info.diagnosis()));
        lblCanLamSangChanDoanHinhAnhGiaTriBacSi.setText(chiDinh.tenBacSiThanhVien + (info == null ? "" : " lúc " + time(info.orderedAt()) + " tại " + text(info.department())));
        lblCanLamSangChanDoanHinhAnhGiaTriDaThucHien.setText(info == null || info.performedAt() == null ? "Chưa thực hiện" : text(info.performer()) + " lúc " + time(info.performedAt()) + " tại " + text(info.room()));
        lblCanLamSangChanDoanHinhAnhGiaTriDaTra.setText(info == null || info.releasedAt() == null ? "Chưa trả kết quả" : text(info.performer()) + " lúc " + time(info.releasedAt()));
        lblCanLamSangChanDoanHinhAnhGiaTriTrangThai.setText(chiDinh.trangThaiHienThiThanhVien);
        lblCanLamSangChanDoanHinhAnhGiaTriToan.setText(chiDinh.trangThaiThanhToan);
        maChiDinhDangSua = chiDinh.id;
        tongHopDaTai = info == null ? "" : text(info.summary());
        daTaiKetLuan = info == null ? "" : text(info.conclusion());
        if ("Đã có kết quả".equals(chiDinh.trangThaiHienThiThanhVien) || "DA_HUY".equalsIgnoreCase(chiDinh.trangThaiThanhVien2)) cacBanNhap.remove(chiDinh.id);
        EditorDraft banNhap = cacBanNhap.get(chiDinh.id);
        txaCanLamSangChanDoanHinhAnhTongHop.setText(banNhap == null ? tongHopDaTai : banNhap.summary());
        txtCanLamSangChanDoanHinhAnhKetLuan.setText(banNhap == null ? daTaiKetLuan : banNhap.conclusion());
        moHinhChiTietThanhVien.setRowCount(0);
        moHinhChiTietThanhVien.addRow(new Object[]{chiDinh.tenDichVuThanhVien, info == null ? "" : info.quantity(),
                info == null ? "" : text(info.summary()), info == null ? "" : text(info.performer()), chiDinh.trangThaiHienThiThanhVien});
        boolean completed = "Đã có kết quả".equals(chiDinh.trangThaiHienThiThanhVien);
        boolean editable = !dangBanThanhVien && !completed && !"DA_HUY".equalsIgnoreCase(chiDinh.trangThaiThanhVien2);
        txaCanLamSangChanDoanHinhAnhTongHop.setEditable(editable); txtCanLamSangChanDoanHinhAnhKetLuan.setEditable(editable);
        btnCanLamSangChanDoanHinhAnhLuuBanNhap.setEnabled(editable);
        btnCanLamSangChanDoanHinhAnhNhapKetQua.setEnabled(!dangBanThanhVien && !"DA_HUY".equalsIgnoreCase(chiDinh.trangThaiThanhVien2));
        btnCanLamSangChanDoanHinhAnhNhapKetQua.setText(completed ? "Xem Kết Quả" : "Trả Kết Quả");
        btnCanLamSangChanDoanHinhAnhKetQuaIn.setEnabled(completed); btnCanLamSangChanDoanHinhAnhLichSu.setEnabled(true); btnCanLamSangChanDoanHinhAnhAnhKetQua.setEnabled(true);
    }

    private void rememberDraft() {
        if (maChiDinhDangSua == null || txaCanLamSangChanDoanHinhAnhTongHop == null || !txaCanLamSangChanDoanHinhAnhTongHop.isEditable()) return;
        if (!txaCanLamSangChanDoanHinhAnhTongHop.getText().equals(tongHopDaTai) || !txtCanLamSangChanDoanHinhAnhKetLuan.getText().equals(daTaiKetLuan))
            cacBanNhap.put(maChiDinhDangSua, new EditorDraft(txaCanLamSangChanDoanHinhAnhTongHop.getText(), txtCanLamSangChanDoanHinhAnhKetLuan.getText()));
        else cacBanNhap.remove(maChiDinhDangSua);
    }
    private void deleteCDHAChiDinhDangChon() {
        if (lblCanLamSangChanDoanHinhAnhGiaTriBenhNhan == null) return;
        rememberDraft(); maChiDinhDangSua = null;
        for (JLabel lblCanLamSangChanDoanHinhAnhThongTin3 : List.of(lblCanLamSangChanDoanHinhAnhGiaTriBenhNhan, lblCanLamSangChanDoanHinhAnhGiaTriDichVu, lblCanLamSangChanDoanHinhAnhGiaTriBacSi, lblCanLamSangChanDoanHinhAnhGiaTriTrangThai, lblCanLamSangChanDoanHinhAnhGiaTriToan,
                lblCanLamSangChanDoanHinhAnhGiaTriMaVach, lblCanLamSangChanDoanHinhAnhGiaTriChanDoan, lblCanLamSangChanDoanHinhAnhGiaTriDaThucHien, lblCanLamSangChanDoanHinhAnhGiaTriDaTra)) lblCanLamSangChanDoanHinhAnhThongTin3.setText(" ");
        if (moHinhChiTietThanhVien != null) moHinhChiTietThanhVien.setRowCount(0);
        txaCanLamSangChanDoanHinhAnhTongHop.setText(""); txtCanLamSangChanDoanHinhAnhKetLuan.setText("");
        txaCanLamSangChanDoanHinhAnhTongHop.setEditable(false); txtCanLamSangChanDoanHinhAnhKetLuan.setEditable(false);
        for (JButton btnCanLamSangChanDoanHinhAnhThaoTac3 : List.of(btnCanLamSangChanDoanHinhAnhNhapKetQua, btnCanLamSangChanDoanHinhAnhLuuBanNhap, btnCanLamSangChanDoanHinhAnhLichSu, btnCanLamSangChanDoanHinhAnhAnhKetQua, btnCanLamSangChanDoanHinhAnhKetQuaIn)) btnCanLamSangChanDoanHinhAnhThaoTac3.setEnabled(false);
    }

    private static String text(String value) { return value == null ? "" : value; }
    private static String time(java.time.LocalDateTime value) { return value == null ? "—" : THOI_GIAN.format(value); }
    private static Icon icon(String name, int size) {
        return new vn.clinicmanagement.desktop.modules.paraclinical.components.LayMauBieuTuong(
                vn.clinicmanagement.desktop.modules.paraclinical.components.LayMauBieuTuong.Kind.valueOf(name), size);
    }
    private JButton tool(String title, String kind, boolean vertical) {
        JButton btnCanLamSangChanDoanHinhAnhThaoTac = new JButton(title, icon(kind, vertical ? 30 : 26));
        btnCanLamSangChanDoanHinhAnhThaoTac.setFont(UngDungPhongChu.THAN);
        btnCanLamSangChanDoanHinhAnhThaoTac.setFocusPainted(false); btnCanLamSangChanDoanHinhAnhThaoTac.setContentAreaFilled(false); btnCanLamSangChanDoanHinhAnhThaoTac.setBorderPainted(false);
        if (vertical) { btnCanLamSangChanDoanHinhAnhThaoTac.setHorizontalTextPosition(SwingConstants.CENTER); btnCanLamSangChanDoanHinhAnhThaoTac.setVerticalTextPosition(SwingConstants.BOTTOM); }
        return btnCanLamSangChanDoanHinhAnhThaoTac;
    }
    private void shortcut(String stroke, Runnable action) {
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(stroke), stroke);
        getActionMap().put(stroke, new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { action.run(); }
        });
    }
    private ParaclinicalOrderRow selectedOrder() {
        int chiSo = cmpCanLamSangChanDoanHinhAnhDieuKhien.getSelectedRow();
        if (chiSo < 0) return null;
        int chiSoMoHinh = cmpCanLamSangChanDoanHinhAnhDieuKhien.convertRowIndexToModel(chiSo);
        return chiSoMoHinh < 0 || chiSoMoHinh >= daHienThiCacChiDinh.size() ? null : daHienThiCacChiDinh.get(chiSoMoHinh);
    }
    private void updateCDHAKhoangNgay() {
        var dinhDang = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yy");
        lblCanLamSangChanDoanHinhAnhKhoangNgay.setText(tuNgayThanhVien.format(dinhDang) + " >> " + denNgayThanhVien.format(dinhDang) + "  ▾");
    }
    private void chooseDateRange() {
        var muiGio = java.time.ZoneId.systemDefault();
        JSpinner spnCanLamSangChanDoanHinhAnhTu = new JSpinner(new SpinnerDateModel(java.util.Date.from(tuNgayThanhVien.atStartOfDay(muiGio).toInstant()), null, null, java.util.Calendar.DAY_OF_MONTH));
        JSpinner spnCanLamSangChanDoanHinhAnhDen = new JSpinner(new SpinnerDateModel(java.util.Date.from(denNgayThanhVien.atStartOfDay(muiGio).toInstant()), null, null, java.util.Calendar.DAY_OF_MONTH));
        spnCanLamSangChanDoanHinhAnhTu.setEditor(new JSpinner.DateEditor(spnCanLamSangChanDoanHinhAnhTu, "dd/MM/yyyy"));
        spnCanLamSangChanDoanHinhAnhDen.setEditor(new JSpinner.DateEditor(spnCanLamSangChanDoanHinhAnhDen, "dd/MM/yyyy"));
        JPanel pnlCanLamSangChanDoanHinhAnhBieuMau = new JPanel(new GridLayout(2, 2, 8, 8));
        pnlCanLamSangChanDoanHinhAnhBieuMau.add(new JLabel("Từ ngày")); pnlCanLamSangChanDoanHinhAnhBieuMau.add(spnCanLamSangChanDoanHinhAnhTu); pnlCanLamSangChanDoanHinhAnhBieuMau.add(new JLabel("Đến ngày")); pnlCanLamSangChanDoanHinhAnhBieuMau.add(spnCanLamSangChanDoanHinhAnhDen);
        if (JOptionPane.showConfirmDialog(this, pnlCanLamSangChanDoanHinhAnhBieuMau, "Khoảng ngày CĐHA", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try { spnCanLamSangChanDoanHinhAnhTu.commitEdit(); spnCanLamSangChanDoanHinhAnhDen.commitEdit(); } catch (java.text.ParseException ex) {
            JOptionPane.showMessageDialog(this, "Ngày không hợp lệ."); return;
        }
        var batDau = ((java.util.Date) spnCanLamSangChanDoanHinhAnhTu.getValue()).toInstant().atZone(muiGio).toLocalDate();
        var ketThuc = ((java.util.Date) spnCanLamSangChanDoanHinhAnhDen.getValue()).toInstant().atZone(muiGio).toLocalDate();
        if (batDau.isAfter(ketThuc)) { JOptionPane.showMessageDialog(this, "Từ ngày phải trước hoặc bằng đến ngày."); return; }
        tuNgayThanhVien = batDau; denNgayThanhVien = ketThuc; updateCDHAKhoangNgay(); doiKhoangTai();
    }
    private void openCDHALichSuChiDinh() {
        var daChon = selectedOrder();
        if (daChon == null || dangTai) return;
        var info = thongTinChanDoanHinhAnh.get(daChon.id);
        String ma = info == null ? null : info.patientCode();
        if (boTaiDanhSach == null) {
            hienThiLichSu(daChon, ma, tatCaCacChiDinhThanhVien, thongTinChanDoanHinhAnh);
            return;
        }
        var auth = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        if (ma == null || ma.isBlank() || !Objects.equals(auth, phienDaTai)) return;
        huyLichSu();
        long lanTai = lanTaiLichSu;
        tacVuLichSu = new SwingWorker<List<vn.clinicmanagement.application.cls.interfaces.IDanhSachChanDoanHinhAnhRepository.Dong>, Void>() {
            @Override protected List<vn.clinicmanagement.application.cls.interfaces.IDanhSachChanDoanHinhAnhRepository.Dong> doInBackground() throws Exception {
                return boTaiDanhSach.docDanhSach(auth, null, null, false, ma);
            }
            @Override protected void done() {
                if (isCancelled() || lanTai != lanTaiLichSu || selectedOrder() == null
                        || selectedOrder().id != daChon.id
                        || !Objects.equals(auth, vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current())) return;
                try {
                    var cacDong = get();
                    var cacChiDinh = new ArrayList<ParaclinicalOrderRow>();
                    var cacThongTin = new java.util.HashMap<Integer, ThongTinChanDoanHinhAnhRecord>();
                    for (var dong : cacDong) {
                        var cd = dong.chiDinh();
                        cacChiDinh.add(new ParaclinicalOrderRow(cd.id(), cd.patient(), cd.service(), cd.doctor(),
                                cd.status(), formatStatus(cd.status())));
                        if (dong.thongTin() != null) cacThongTin.put(cd.id(), dong.thongTin());
                    }
                    hienThiLichSu(daChon, ma, cacChiDinh, cacThongTin);
                } catch (java.util.concurrent.CancellationException ex) {
                    // Da thay bang yeu cau moi.
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException ex) {
                    if (isModalDialogAllowed()) JOptionPane.showMessageDialog(ChanDoanHinhAnhVaThamDoManHinh.this,
                            "Không tải được lịch sử CĐHA.", "Lỗi tải dữ liệu", JOptionPane.ERROR_MESSAGE);
                } finally { if (tacVuLichSu == this) tacVuLichSu = null; }
            }
        };
        tacVuLichSu.execute();
    }

    private void hienThiLichSu(ParaclinicalOrderRow daChon, String ma, List<ParaclinicalOrderRow> cacChiDinh,
                               java.util.Map<Integer, ThongTinChanDoanHinhAnhRecord> cacThongTin) {
        if (!isModalDialogAllowed()) return;
        DefaultTableModel moHinh = new DefaultTableModel(new String[]{"Mã phiếu", "Dịch vụ", "Ngày chỉ định", "Kết luận", "Trạng thái"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (var chiDinh : cacChiDinh) {
            var info = cacThongTin.get(chiDinh.id);
            if (info != null && ma != null && ma.equals(info.patientCode()))
                moHinh.addRow(new Object[]{info.orderCode(), chiDinh.tenDichVuThanhVien, time(info.orderedAt()), info.conclusion(), chiDinh.trangThaiHienThiThanhVien});
        }
        JOptionPane.showMessageDialog(this, new JScrollPane(new JTable(moHinh)), "Lịch sử CĐHA — " + daChon.tenBenhNhanThanhVien, JOptionPane.PLAIN_MESSAGE);
    }
    private void printCDHAChiDinhDangChon() {
        var chiDinh = selectedOrder();
        if (dangTai || !coPhienDaTai() || chiDinh == null || !btnCanLamSangChanDoanHinhAnhKetQuaIn.isEnabled()) return;
        var phieu = vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuKetQuaCdhaIn.tao(
                lblCanLamSangChanDoanHinhAnhBenhNhanBangThongBao.getText(), lblCanLamSangChanDoanHinhAnhGiaTriDichVu.getText(),
                lblCanLamSangChanDoanHinhAnhGiaTriChanDoan.getText(), chiDinh.tenDichVuThanhVien, txaCanLamSangChanDoanHinhAnhTongHop.getText(),
                txtCanLamSangChanDoanHinhAnhKetLuan.getText(), lblCanLamSangChanDoanHinhAnhGiaTriDaTra.getText());
        vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan.openDialog(this, "In — Kết quả chẩn đoán hình ảnh",
                phieu.trangIn(), phieu.soTrang(), "KetQuaCDHA", "KetQuaCDHA_" + chiDinh.id + ".pdf", false);
    }
    private void saveCDHABanNhapKetQua() { saveCDHABanNhapKetQua(null); }
    private void saveCDHABanNhapKetQua(Runnable afterSaved) {
        var chiDinh = selectedOrder();
        var auth = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        if (dangTai || !coPhienDaTai() || chiDinh == null || auth == null || !btnCanLamSangChanDoanHinhAnhLuuBanNhap.isEnabled()) return;
        String moTa = txaCanLamSangChanDoanHinhAnhTongHop.getText().trim(), noiDungKetQua = txtCanLamSangChanDoanHinhAnhKetLuan.getText().trim();
        dangBanThanhVien = true; btnCanLamSangChanDoanHinhAnhLuuBanNhap.setEnabled(false); btnCanLamSangChanDoanHinhAnhNhapKetQua.setEnabled(false);
        cmpCanLamSangChanDoanHinhAnhDieuKhien.setEnabled(false); txaCanLamSangChanDoanHinhAnhTongHop.setEditable(false); txtCanLamSangChanDoanHinhAnhKetLuan.setEditable(false);
        var nguoiThucHien = new KiemToanTacNhanNguCanh(auth.idNhanVien(), auth.idVaiTro(), auth.maVaiTro(), auth.idCoSo(), auth.idKhoa(), "DESKTOP", java.util.UUID.randomUUID());
        new SwingWorker<KetQua<RecordDichVuKetQuaBienNhan>, Void>() {
            @Override protected KetQua<RecordDichVuKetQuaBienNhan> doInBackground() {
                var truoc = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ChiDinhCanLamSangHandler(cacDichVuThanhVien.serviceRepository())).findChiDinhTheoId(chiDinh.id).orElseThrow();
                return cacDichVuThanhVien.recordResult().handle(new RecordDichVuKetQuaCommand(chiDinh.id, moTa, noiDungKetQua,
                        truoc.getDanhSachHinhAnhUrl(), List.of(), auth, nguoiThucHien, List.of(), java.util.UUID.randomUUID(), false));
            }
            @Override protected void done() {
                dangBanThanhVien = false;
                cmpCanLamSangChanDoanHinhAnhDieuKhien.setEnabled(true);
                if (!auth.equals(vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current())) return;
                try {
                    var ketQua = get();
                    if (ketQua.isFailure()) throw new IllegalStateException(ketQua.getError().orElseThrow().thongDiep());
                    cacBanNhap.remove(chiDinh.id);
                    if (Objects.equals(maChiDinhDangSua, chiDinh.id)) {
                        tongHopDaTai = moTa; daTaiKetLuan = noiDungKetQua;
                    }
                    refreshData();
                    if (afterSaved != null) afterSaved.run();
                } catch (Exception ex) {
                    txaCanLamSangChanDoanHinhAnhTongHop.setEditable(true); txtCanLamSangChanDoanHinhAnhKetLuan.setEditable(true);
                    btnCanLamSangChanDoanHinhAnhLuuBanNhap.setEnabled(true); btnCanLamSangChanDoanHinhAnhNhapKetQua.setEnabled(true);
                    lblCanLamSangChanDoanHinhAnhGiaTriToan.setToolTipText("Không lưu được: " + ex.getMessage());
                    if (isModalDialogAllowed()) JOptionPane.showMessageDialog(ChanDoanHinhAnhVaThamDoManHinh.this, "Không lưu được: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Lấy các dịch vụ
    public CanLamSangCompositionRoot.Services getServices() {
        return cacDichVuThanhVien;
    }

    // Lấy bảng
    public CoKieuBang getTable() {
        return cmpCanLamSangChanDoanHinhAnhDieuKhien;
    }

    // Lấy bảng mô hình dữ liệu
    public DefaultTableModel getTableModel() {
        return moHinhBang;
    }

    // Lấy txt tìm kiếm
    public JTextField getTxtSearch() {
        return txtCanLamSangChanDoanHinhAnhTimKiem;
    }

    // Lấy cbo trạng thái bộ lọc
    public JComboBox<String> getCboStatusFilter() {
        return cmpCanLamSangChanDoanHinhAnhTrangThaiBoLoc;
    }

    // Lấy nút enter kết quả
    public JButton getBtnEnterResult() {
        return btnCanLamSangChanDoanHinhAnhNhapKetQua;
    }

    // Lấy nút làm mới
    public JButton getBtnRefresh() {
        return btnCanLamSangChanDoanHinhAnhLamMoi;
    }

    // Lấy tất cả các chỉ định
    public List<ParaclinicalOrderRow> getAllOrders() {
        return tatCaCacChiDinhThanhVien;
    }

    // Lấy displayed các chỉ định
    public List<ParaclinicalOrderRow> getDisplayedOrders() {
        return daHienThiCacChiDinh;
    }

    // Kiểm tra xem có phải hộp thoại allowed
    private boolean isModalDialogAllowed() {
        if (GraphicsEnvironment.isHeadless()) return false;
        String surefire = System.getProperty("surefire.test.class.path");
        return surefire == null || surefire.isBlank();
    }

    // Kiểm tra xem có phải database allowed
    private boolean isDatabaseAllowed() {
        if (GraphicsEnvironment.isHeadless()) return false;
        String surefire = System.getProperty("surefire.test.class.path");
        return surefire == null || surefire.isBlank();
    }

    // Mở kết quả entry hộp thoại cho đang chọn
    public void openCDHANhapKetQuaChiDinhDaChon() {
        if (dangTai || !coPhienDaTai()) return;
        int daChon = cmpCanLamSangChanDoanHinhAnhDieuKhien.getSelectedRow();
        if (daChon >= 0) daChon = cmpCanLamSangChanDoanHinhAnhDieuKhien.convertRowIndexToModel(daChon);
        if (daChon < 0 || daChon >= daHienThiCacChiDinh.size()) {
            if (isModalDialogAllowed()) {
                JOptionPane.showMessageDialog(this,
                        "Vui lòng chọn một phiếu chỉ định để nhập kết quả.",
                        "Thông báo",
                        JOptionPane.WARNING_MESSAGE);
            }
            return;
        }

        ParaclinicalOrderRow dong = daHienThiCacChiDinh.get(daChon);
        if ("DA_HUY".equalsIgnoreCase(dong.trangThaiThanhVien2)) {
            if (isModalDialogAllowed()) {
                JOptionPane.showMessageDialog(this,
                        "Chỉ định CLS-" + dong.id + " đã bị hủy, không thể nhập kết quả.",
                        "Thông báo",
                        JOptionPane.WARNING_MESSAGE);
            }
            return;
        }
        var info = thongTinChanDoanHinhAnh.get(dong.id);
        if (btnCanLamSangChanDoanHinhAnhLuuBanNhap.isEnabled() && (!txaCanLamSangChanDoanHinhAnhTongHop.getText().equals(info == null ? "" : text(info.summary()))
                || !txtCanLamSangChanDoanHinhAnhKetLuan.getText().equals(info == null ? "" : text(info.conclusion())))) {
            saveCDHABanNhapKetQua(() -> openCDHAKetQuaChiDinh(dong));
            return;
        }
        openCDHAKetQuaChiDinh(dong);
    }

    private void openCDHAKetQuaChiDinh(ParaclinicalOrderRow row) {
        if (!isModalDialogAllowed()) return;
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        KetQuaCanLamSangHopThoai hopThoai = new KetQuaCanLamSangHopThoai(
                chuSoHuu,
                row.id,
                row.tenBenhNhanThanhVien,
                row.tenDichVuThanhVien,
                cacDichVuThanhVien,
                this::refreshData,
                true
        );
        if (isModalDialogAllowed()) {
            hopThoai.setVisible(true);
        }
    }

    // Thực hiện nếu đủ điều kiện hiện ngữ cảnh menu
    private void maybeShowContextMenu(MouseEvent e) {
        if (dangTai || !coPhienDaTai() || !e.isPopupTrigger()) return;
        int dong = cmpCanLamSangChanDoanHinhAnhDieuKhien.rowAtPoint(e.getPoint());
        if (dong >= 0 && dong < daHienThiCacChiDinh.size()) {
            cmpCanLamSangChanDoanHinhAnhDieuKhien.setRowSelectionInterval(dong, dong);
            ParaclinicalOrderRow chiDinh = daHienThiCacChiDinh.get(dong);

            JPopupMenu pumCanLamSangChanDoanHinhAnhTrinhDon = new JPopupMenu();
            boolean isCompleted = "DA_CO_KET_QUA".equalsIgnoreCase(chiDinh.trangThaiThanhVien2) || "HOAN_THANH".equalsIgnoreCase(chiDinh.trangThaiThanhVien2);
            boolean isCancelled = "DA_HUY".equalsIgnoreCase(chiDinh.trangThaiThanhVien2);
            JMenuItem mniCanLamSangChanDoanHinhAnhXemKetQua = new JMenuItem((isCompleted ? "🔍 Xem Kết Quả (CLS-" : "🔬 Nhập Kết Quả (CLS-") + chiDinh.id + ")");
            mniCanLamSangChanDoanHinhAnhXemKetQua.setEnabled(!isCancelled);
            mniCanLamSangChanDoanHinhAnhXemKetQua.addActionListener(ev -> openCDHANhapKetQuaChiDinhDaChon());
            pumCanLamSangChanDoanHinhAnhTrinhDon.add(mniCanLamSangChanDoanHinhAnhXemKetQua);

            JMenuItem mniCanLamSangChanDoanHinhAnhXemThongTin = new JMenuItem("📄 Xem Thông Tin");
            mniCanLamSangChanDoanHinhAnhXemThongTin.addActionListener(ev -> {
                if (!GraphicsEnvironment.isHeadless()) {
                    JOptionPane.showMessageDialog(this,
                            "Mã chỉ định: CLS-" + chiDinh.id + "\nBệnh nhân: " + chiDinh.tenBenhNhanThanhVien +
                                    "\nDịch vụ: " + chiDinh.tenDichVuThanhVien + "\nTrạng thái: " + chiDinh.trangThaiHienThiThanhVien,
                            "Thông Tin Chỉ Định",
                            JOptionPane.INFORMATION_MESSAGE);
                }
            });
            pumCanLamSangChanDoanHinhAnhTrinhDon.add(mniCanLamSangChanDoanHinhAnhXemThongTin);

            pumCanLamSangChanDoanHinhAnhTrinhDon.show(e.getComponent(), e.getX(), e.getY());
        }
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void locCDHATheoBoLoc() {
        if (dangBanThanhVien) return;
        locCDHATheoBoLoc(selectedOrder());
    }

    private void locCDHATheoBoLoc(ParaclinicalOrderRow truoc) {
        tatCaDaLocChiDinh.clear();

        String kw = txtCanLamSangChanDoanHinhAnhTimKiem != null ? txtCanLamSangChanDoanHinhAnhTimKiem.getText().trim().toLowerCase(java.util.Locale.ROOT) : "";
        String trangThaiBoLoc = cmpCanLamSangChanDoanHinhAnhTrangThaiBoLoc != null ? (String) cmpCanLamSangChanDoanHinhAnhTrangThaiBoLoc.getSelectedItem() : "Tất cả phiếu";

        for (ParaclinicalOrderRow r : tatCaCacChiDinhThanhVien) {
            var sieuDuLieu = thongTinChanDoanHinhAnh.get(r.id);
            if (sieuDuLieu != null) {
                var timestamp = cmpCanLamSangChanDoanHinhAnhLoaiNgay.getSelectedIndex() == 1 ? sieuDuLieu.releasedAt() : sieuDuLieu.orderedAt();
                if (timestamp == null && cmpCanLamSangChanDoanHinhAnhLoaiNgay.getSelectedIndex() == 1) continue;
                if (timestamp != null && (timestamp.toLocalDate().isBefore(tuNgayThanhVien) || timestamp.toLocalDate().isAfter(denNgayThanhVien))) continue;
            }
            if (trangThaiBoLoc != null && !"Tất cả phiếu".equals(trangThaiBoLoc)) {
                if (!trangThaiBoLoc.equalsIgnoreCase(r.trangThaiHienThiThanhVien) && !trangThaiBoLoc.equalsIgnoreCase(r.trangThaiThanhVien2)) {
                    continue;
                }
            }
            if (!kw.isEmpty()) {
                String idStr = "cls-" + r.id;
                boolean ketQuaKhop = idStr.contains(kw)
                        || sieuDuLieu != null && (text(sieuDuLieu.patientCode()).toLowerCase(java.util.Locale.ROOT).contains(kw)
                        || text(sieuDuLieu.barcode()).toLowerCase(java.util.Locale.ROOT).contains(kw)
                        || text(sieuDuLieu.orderCode()).toLowerCase(java.util.Locale.ROOT).contains(kw))
                        || (r.tenBenhNhanThanhVien != null && r.tenBenhNhanThanhVien.toLowerCase(java.util.Locale.ROOT).contains(kw))
                        || (r.tenDichVuThanhVien != null && r.tenDichVuThanhVien.toLowerCase(java.util.Locale.ROOT).contains(kw))
                        || (r.tenBacSiThanhVien != null && r.tenBacSiThanhVien.toLowerCase(java.util.Locale.ROOT).contains(kw));
                if (!ketQuaKhop) continue;
            }
            tatCaDaLocChiDinh.add(r);
        }
        if (lblCanLamSangChanDoanHinhAnhSoLuongHangDoi != null) lblCanLamSangChanDoanHinhAnhSoLuongHangDoi.setText(trangThaiBoLoc + " (" + tatCaDaLocChiDinh.size() + ")");
        int trang = thanhPhanTrangCDHA.getPageIndex();
        int kichThuoc = thanhPhanTrangCDHA.getPageSize();
        // Sau khi trả kết quả, phiếu có thể chuyển sang trang khác.
        if (truoc != null) {
            for (int i = 0; i < tatCaDaLocChiDinh.size(); i++) {
                if (tatCaDaLocChiDinh.get(i).id == truoc.id) {
                    trang = i / kichThuoc + 1;
                    break;
                }
            }
        }
        thanhPhanTrangCDHA.update(trang, kichThuoc, tatCaDaLocChiDinh.size());
        renderCDHACurrentPage(truoc);
    }

    private void renderCDHACurrentPage(ParaclinicalOrderRow truoc) {
        dangDienBang = true;
        try {
            var cacDong = new ArrayList<Object[]>();
            daHienThiCacChiDinh.clear();
            for (ParaclinicalOrderRow r : vn.clinicmanagement.desktop.core.components.ThanhPhanTrang.slice(
                    tatCaDaLocChiDinh, thanhPhanTrangCDHA.getPageIndex(), thanhPhanTrangCDHA.getPageSize())) {
                daHienThiCacChiDinh.add(r);
                cacDong.add(new Object[]{
                        "CLS-" + r.id,
                        r.tenBenhNhanThanhVien,
                        r.tenDichVuThanhVien,
                        r.trangThaiHienThiThanhVien
                });
            }
            moHinhBang.thayDong(cacDong);
            if (!daHienThiCacChiDinh.isEmpty()) {
                int chiSo = 0;
                for (int i = 0; i < daHienThiCacChiDinh.size(); i++) if (truoc != null && daHienThiCacChiDinh.get(i).id == truoc.id) chiSo = i;
                int dong = cmpCanLamSangChanDoanHinhAnhDieuKhien.convertRowIndexToView(chiSo);
                if (dong >= 0) {
                    cmpCanLamSangChanDoanHinhAnhDieuKhien.setRowSelectionInterval(dong, dong);
                    cmpCanLamSangChanDoanHinhAnhDieuKhien.scrollRectToVisible(
                            cmpCanLamSangChanDoanHinhAnhDieuKhien.getCellRect(dong, 0, true));
                }
            } else {
                deleteCDHAChiDinhDangChon();
            }
        } finally { dangDienBang = false; }
        if (!dangTai && !daHienThiCacChiDinh.isEmpty()) {
            var dangChon = selectedOrder();
            if (boTaiDanhSach == null || dangChon == null || !Objects.equals(maChiDinhDangSua, dangChon.id))
                openCDHAChiDinhDangChon();
        }
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        if (dangBanThanhVien) return;
        if (boTaiDanhSach != null) { taiDanhSachToiUu(); return; }
        long theHe = ++taiTheHeThanhVien;
        var phien = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        SwingWorker<List<ParaclinicalOrderRow>, Void> tacVuNen = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            private java.util.Map<Integer, ThongTinChanDoanHinhAnhRecord> daTaiThongTin = java.util.Map.of();
            protected List<ParaclinicalOrderRow> doInBackground() {
                List<ParaclinicalOrderRow> danhSach = new ArrayList<>();

                if (isDatabaseAllowed()) {
                    var nguCanh = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
                    if (nguCanh == null) return danhSach;
                    try {
                        daTaiThongTin = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getThongTinChanDoanHinhAnhHandler()).getThongTinChanDoanHinhAnh(nguCanh.idCoSo());
                        for (var dong : vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getChiDinhChanDoanHinhAnhHandler()).getDanhSachChiDinh(nguCanh.idCoSo())) {
                            String trangThaiTho = dong.status();
                            danhSach.add(new ParaclinicalOrderRow(dong.id(), dong.patient(), dong.service(), dong.doctor(),
                                    trangThaiTho != null ? trangThaiTho : "CHO_THUC_HIEN", formatStatus(trangThaiTho),
                                    formatPaymentStatus(dong.hasInvoice(), dong.invoiceStatus(), dong.remaining())));
                        }
                        return danhSach;
                    } catch (Exception ex) {
                        throw new IllegalStateException("Không thể tải danh sách CLS từ cơ sở dữ liệu.", ex);
                    }
                }

                // Chỉ nạp dữ liệu từ repository nếu đang chạy test/in-memory (không tạo bệnh nhân ảo)
                if (danhSach.isEmpty() && cacDichVuThanhVien != null && cacDichVuThanhVien.serviceRepository() != null) {
                    List<ChiDinhDichVu> cacChiDinh = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ChiDinhCanLamSangHandler(cacDichVuThanhVien.serviceRepository())).getTatCaChiDinh();
                    daTaiThongTin = new java.util.HashMap<>();
                    for (ChiDinhDichVu cd : cacChiDinh) {
                        String maTrangThaiGoc = cd.getTrangThai() != null ? cd.getTrangThai().name() : "CHO_THUC_HIEN";
                        daTaiThongTin.put(cd.getId(), new ThongTinChanDoanHinhAnhRecord(null, null, null,
                                null, null, null, null, null, cd.getThoiGianChiDinh(), cd.getThoiGianThucHien(),
                                cd.getThoiGianTraKetQua(), null, null, cd.getBacSiThucHien() == null ? "" : cd.getBacSiThucHien().toString(),
                                cd.getSoLuong(), cd.getKetQua(), cd.getKetLuan()));
                        danhSach.add(new ParaclinicalOrderRow(
                                cd.getId() != null ? cd.getId() : 1,
                                "Lượt khám #" + cd.getMaLuotKham(),
                                "Dịch vụ #" + cd.getMaDichVu(),
                                "Bác sĩ #" + cd.getMaBacSiChiDinh(),
                                maTrangThaiGoc,
                                formatStatus(maTrangThaiGoc)
                        ));
                    }
                }
                return danhSach;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                if (theHe != taiTheHeThanhVien || !Objects.equals(phien, vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current())) return;
                try {
                    thongTinChanDoanHinhAnh = daTaiThongTin;
                    List<ParaclinicalOrderRow> res = get();
                    tatCaCacChiDinhThanhVien.clear();
                    tatCaCacChiDinhThanhVien.addAll(res);
                    locCDHATheoBoLoc();
                } catch (Exception ex) {
                    tatCaCacChiDinhThanhVien.clear();
                    locCDHATheoBoLoc();
                    if (isModalDialogAllowed()) JOptionPane.showMessageDialog(ChanDoanHinhAnhVaThamDoManHinh.this,
                            "Không thể tải danh sách CLS. Vui lòng thử Làm mới.", "Lỗi tải dữ liệu", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        tacVuNen.execute();
    }

    private void taiDanhSachToiUu() {
        long theHe = ++taiTheHeThanhVien;
        if (tacVuTai != null) tacVuTai.cancel(true);
        huyLichSu();
        rememberDraft();
        var auth = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        // Khong cho thao tac tren du lieu cua phien truoc trong luc tai.
        dangTai = true;
        var giuChon = Objects.equals(phienDaTai, auth) ? selectedOrder() : null;
        deleteCDHAChiDinhDangChon();
        if (!Objects.equals(phienDaTai, auth)) {
            cacBanNhap.clear();
            thongTinChanDoanHinhAnh = java.util.Map.of();
            tatCaCacChiDinhThanhVien.clear();
            locCDHATheoBoLoc();
        }
        if (auth == null || !auth.isValid()) {
            dangTai = false; phienDaTai = null; tacVuTai = null;
            tatCaCacChiDinhThanhVien.clear(); thongTinChanDoanHinhAnh = java.util.Map.of();
            locCDHATheoBoLoc(); return;
        }
        var tu = tuNgayThanhVien;
        var den = denNgayThanhVien;
        boolean tra = cmpCanLamSangChanDoanHinhAnhLoaiNgay.getSelectedIndex() == 1;
        lblCanLamSangChanDoanHinhAnhSoLuongHangDoi.setText("Đang tải phiếu CĐHA...");
        tacVuTai = new SwingWorker<List<vn.clinicmanagement.application.cls.interfaces.IDanhSachChanDoanHinhAnhRepository.Dong>, Void>() {
            @Override protected List<vn.clinicmanagement.application.cls.interfaces.IDanhSachChanDoanHinhAnhRepository.Dong> doInBackground() throws Exception {
                return boTaiDanhSach.docDanhSach(auth, tu, den, tra, null);
            }
            @Override protected void done() {
                if (isCancelled() || theHe != taiTheHeThanhVien) return;
                try {
                    var ketQua = get();
                    tatCaCacChiDinhThanhVien.clear();
                    var thongTin = new java.util.HashMap<Integer, ThongTinChanDoanHinhAnhRecord>();
                    if (Objects.equals(auth, vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current())) {
                        for (var dong : ketQua) {
                            var cd = dong.chiDinh();
                            tatCaCacChiDinhThanhVien.add(new ParaclinicalOrderRow(cd.id(), cd.patient(), cd.service(), cd.doctor(),
                                    cd.status() == null ? "CHO_THUC_HIEN" : cd.status(), formatStatus(cd.status()),
                                    formatPaymentStatus(cd.hasInvoice(), cd.invoiceStatus(), cd.remaining())));
                            if (dong.thongTin() != null) thongTin.put(cd.id(), dong.thongTin());
                        }
                        phienDaTai = auth;
                    } else { phienDaTai = null; cacBanNhap.clear(); }
                    thongTinChanDoanHinhAnh = thongTin;
                    dangTai = false;
                    locCDHATheoBoLoc(giuChon);
                } catch (java.util.concurrent.CancellationException ex) {
                    // Da thay bang lan tai moi.
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException ex) {
                    tatCaCacChiDinhThanhVien.clear(); thongTinChanDoanHinhAnh = java.util.Map.of();
                    dangTai = false; locCDHATheoBoLoc();
                    lblCanLamSangChanDoanHinhAnhSoLuongHangDoi.setText("Không tải được phiếu CĐHA. Bấm Làm Mới để thử lại.");
                } finally {
                    if (tacVuTai == this) { tacVuTai = null; dangTai = false; }
                }
            }
        };
        tacVuTai.execute();
    }

    private void huyLichSu() {
        lanTaiLichSu++;
        if (tacVuLichSu != null) tacVuLichSu.cancel(true);
        tacVuLichSu = null;
    }

    @Override public void onHide() {
        taiTheHeThanhVien++;
        if (tacVuTai != null) tacVuTai.cancel(true);
        tacVuTai = null; huyLichSu(); dangTai = false;
    }

    // Định dạng thanh toán trạng thái
    static String formatPaymentStatus(boolean hasInvoice, String status, java.math.BigDecimal remaining) {
        if (!hasInvoice) return "Chưa có hóa đơn";
        if ("DA_HUY".equals(status)) return "Hóa đơn đã hủy";
        if (remaining == null) return "Chưa có thông tin";
        if (remaining.signum() <= 0) return "Đã thu đủ";
        return "Còn nợ " + new java.text.DecimalFormat("#,##0.##").format(remaining) + " VNĐ";
    }

    // Định dạng trạng thái
    private static String formatStatus(String raw) {
        if (raw == null || raw.isBlank()) return "Chờ thực hiện";
        if ("HOAN_THANH".equalsIgnoreCase(raw.trim())) return "Đã có kết quả";
        TrangThaiChiDinhDichVu st = TrangThaiChiDinhDichVu.fromCode(raw);
        if (st.isResultReleased()) return "Đã có kết quả";
        if (st.isExecuting() || st.isApproved() || st == TrangThaiChiDinhDichVu.DA_LAY_MAU) return "Đang thực hiện";
        if (st.isCancelled()) return TrangThaiChiDinhDichVu.DA_HUY.getDescription();
        return "Chờ thực hiện";
    }

    /**
     * CellRenderer đặc biệt cho cột Trạng Thái Chỉ Định CLS.
     */
    private static class ParaclinicalStatusCellRenderer extends DefaultTableCellRenderer {
        // Hiển thị nội dung từng ô trong bảng
        @Override
        public Component getTableCellRendererComponent(JTable tblCanLamSangChanDoanHinhAnhBang, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel lblCanLamSangChanDoanHinhAnhThongTin = (JLabel) super.getTableCellRendererComponent(tblCanLamSangChanDoanHinhAnhBang, value, isSelected, hasFocus, row, column);
            lblCanLamSangChanDoanHinhAnhThongTin.setHorizontalAlignment(SwingConstants.CENTER);
            lblCanLamSangChanDoanHinhAnhThongTin.setFont(UngDungPhongChu.THAN_DAM);

            String vanBan = value != null ? value.toString() : "";
            if (!isSelected) {
                if ("Đã có kết quả".equalsIgnoreCase(vanBan)) {
                    lblCanLamSangChanDoanHinhAnhThongTin.setForeground(new Color(25, 120, 50));
                } else if ("Đang thực hiện".equalsIgnoreCase(vanBan)) {
                    lblCanLamSangChanDoanHinhAnhThongTin.setForeground(new Color(16, 104, 188));
                } else if ("Chờ thực hiện".equalsIgnoreCase(vanBan)) {
                    lblCanLamSangChanDoanHinhAnhThongTin.setForeground(new Color(185, 110, 0));
                } else if ("Đã hủy".equalsIgnoreCase(vanBan)) {
                    lblCanLamSangChanDoanHinhAnhThongTin.setForeground(new Color(120, 120, 120));
                }
            }
            return lblCanLamSangChanDoanHinhAnhThongTin;
        }
    }
}
