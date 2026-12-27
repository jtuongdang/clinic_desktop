package vn.clinicmanagement.desktop.modules.system;
import vn.clinicmanagement.desktop.modules.system.views.ThamSoHeThongDieuKhien;
import vn.clinicmanagement.desktop.modules.system.views.CauHinhThamSoLuongDieuKhien;
import vn.clinicmanagement.desktop.modules.system.views.MaTranPhanQuyenDieuKhien;
import vn.clinicmanagement.desktop.modules.system.views.GiamSatPhienDieuKhien;
import vn.clinicmanagement.desktop.modules.system.views.DanhMucQuanTriDieuKhien;
import vn.clinicmanagement.desktop.modules.system.components.HeThongCayDieuHuongKhung;

import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.paraclinical.components.LayMauBieuTuong;
import vn.clinicmanagement.desktop.modules.reports.components.BaoCaoBieuTuong;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/**
 * Phân hệ Quản Lý Hệ Thống & Cấu Hình Tham Số / Ma Trận Phân Quyền (HD-INTEG-04).
 * Đồng bộ bố cục, toolbar 58px, bảng màu, lưới bảng và khung chi tiết nội tuyến với màn hình Báo Cáo.
 */
public class QuanLyHeThongManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Quản Lý Hệ Thống";

    private static final Color THANH_CONG_CU_MAU_NEN = new Color(235, 241, 247);
    private static final Color THANH_CONG_CU_VIEN = new Color(189, 202, 215);
    private static final Color TIEU_DE_MAU_NEN = new Color(234, 239, 245);
    private static final Color LUOI = new Color(221, 227, 234);
    private static final Color XANH_DUONG = new Color(0, 142, 255);

    private final IHeThongRepository heThongKhoLuuTruThanhVien;
    private final Runnable dichVuDanhSachBoMo;
    private final AtomicInteger tacVuDangChay = new AtomicInteger(0);
    private SwingWorker<Boolean, Void> kiemTraQuyen;

    private JTextField txtHeThongQuanLyHeThongTimKiem;
    private JTable tblHeThongQuanLyHeThongCauHinh;
    private DefaultTableModel moHinhBang;
    private TableRowSorter<DefaultTableModel> dongBoSapXep;
    private JList<String> cmpHeThongQuanLyHeThongDanhMuc;
    private boolean dangDongBoChonDanhMuc;
    private JPanel pnlHeThongQuanLyHeThongThamSoCongCu;
    private JButton btnHeThongQuanLyHeThongLuuThamSo;
    private JButton btnHeThongQuanLyHeThongSuaThamSo;
    private JButton btnHeThongQuanLyHeThongLamMoiThamSo;
    private JButton btnHeThongQuanLyHeThongMoDaChon;
    private JButton btnHeThongQuanLyHeThongThuGonChiTiet;
    private JLabel lblHeThongQuanLyHeThongChanTrangTrangThai;
    private final JLabel lblHeThongQuanLyHeThongTieuDeMuc = new JLabel(TIEU_DE);
    private JTableHeader thdHeThongQuanLyHeThongTieuDeMacDinh;

    private final JPanel pnlHeThongQuanLyHeThongPhai = new JPanel(new BorderLayout());
    private final JPanel pnlHeThongQuanLyHeThongChinhDanhMucVung = new JPanel(new BorderLayout());
    private JSplitPane splHeThongQuanLyHeThongChiTietTach;
    private int cuoiChiTietVachNgan = -1;

    private List<String> hoatDongCayPhanTuBoLoc = List.of();
    private HeThongCayDieuHuongKhung cmpHeThongQuanLyHeThongDieuHuongCay;
    private GiamSatPhienDieuKhien boGiamSatKhungHienThi;
    private MaTranPhanQuyenDieuKhien quyenKhungHienThi;
    private ThamSoHeThongDieuKhien thamSoKhungHienThi;
    private CauHinhThamSoLuongDieuKhien bangLuongChinhSachKhungHienThi;
    private DanhMucQuanTriDieuKhien khungQuanLy;

    public QuanLyHeThongManHinh() {
        this(HeThongCompositionRoot.createDefault());
    }

    public QuanLyHeThongManHinh(IHeThongRepository systemRepository) {
        this(systemRepository, null);
    }

    public QuanLyHeThongManHinh(IHeThongRepository systemRepository, Runnable serviceListOpener) {
        super("system", TIEU_DE, "⚙️");
        this.dichVuDanhSachBoMo = serviceListOpener;
        this.heThongKhoLuuTruThanhVien = systemRepository != null ? systemRepository : HeThongCompositionRoot.createDefault();
        buildUI();
    }

    // Dựng các thành phần hiển thị trên giao diện
    private void buildUI() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        pnlHeThongQuanLyHeThongThamSoCongCu = buildTopToolbar();
        add(pnlHeThongQuanLyHeThongThamSoCongCu, BorderLayout.NORTH);

        String[] cacDanhMuc = {
                HeThongTieuDe.THAM_SO,
                HeThongTieuDe.DANH_MUC,
                HeThongTieuDe.MA_TRAN_QUYEN,
                HeThongTieuDe.PHIEN_DANG_NHAP,
                HeThongTieuDe.PHIEN_THAO_TAC,
                HeThongTieuDe.PHIEN_LAM_VIEC,
                HeThongTieuDe.THAM_SO_LUONG
        };
        cmpHeThongQuanLyHeThongDanhMuc = new JList<>(cacDanhMuc);
        cmpHeThongQuanLyHeThongDieuHuongCay = new HeThongCayDieuHuongKhung(
                DanhMucQuanTriDieuKhien.DU_LIEU_QUAN_LY_THO.length,
                this::selectHeThongDanhMucCay);
        JScrollPane scrHeThongQuanLyHeThongBaoLai = new JScrollPane(cmpHeThongQuanLyHeThongDieuHuongCay);
        scrHeThongQuanLyHeThongBaoLai.setBorder(BorderFactory.createEmptyBorder());
        scrHeThongQuanLyHeThongBaoLai.getViewport().setBackground(Color.WHITE);
        scrHeThongQuanLyHeThongBaoLai.setMinimumSize(new Dimension(220, 0));

        moHinhBang = new DefaultTableModel();
        tblHeThongQuanLyHeThongCauHinh = new JTable(moHinhBang) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D matVe = (Graphics2D) graphics.create();
                matVe.setColor(LUOI);
                int batDau = getRowCount() * getRowHeight();
                for (int y = batDau; y < getHeight(); y += getRowHeight()) {
                    matVe.drawLine(0, y, getWidth(), y);
                }
                int x = 0;
                for (int col = 0; col < getColumnCount(); col++) {
                    x += getColumnModel().getColumn(col).getWidth();
                    matVe.drawLine(x, batDau, x, getHeight());
                }
                matVe.dispose();
            }
        };
        tblHeThongQuanLyHeThongCauHinh.setFont(UngDungPhongChu.THAN);
        tblHeThongQuanLyHeThongCauHinh.setRowHeight(24);
        tblHeThongQuanLyHeThongCauHinh.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblHeThongQuanLyHeThongCauHinh.setShowGrid(true);
        tblHeThongQuanLyHeThongCauHinh.setGridColor(LUOI);
        tblHeThongQuanLyHeThongCauHinh.setIntercellSpacing(new Dimension(1, 1));
        tblHeThongQuanLyHeThongCauHinh.setFillsViewportHeight(true);
        tblHeThongQuanLyHeThongCauHinh.setSelectionBackground(XANH_DUONG);
        tblHeThongQuanLyHeThongCauHinh.setSelectionForeground(Color.WHITE);

        thdHeThongQuanLyHeThongTieuDeMacDinh = tblHeThongQuanLyHeThongCauHinh.getTableHeader();
        thdHeThongQuanLyHeThongTieuDeMacDinh.setReorderingAllowed(false);
        thdHeThongQuanLyHeThongTieuDeMacDinh.setPreferredSize(new Dimension(0, 26));
        thdHeThongQuanLyHeThongTieuDeMacDinh.setDefaultRenderer(new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblHeThongQuanLyHeThongDanhSach, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(tblHeThongQuanLyHeThongDanhSach, v, false, false, r, c);
                setFont(UngDungPhongChu.THAN_DAM);
                setBackground(TIEU_DE_MAU_NEN);
                setForeground(new Color(35, 43, 53));
                setBorder(BorderFactory.createCompoundBorder(
                        new MatteBorder(0, 0, 1, 1, LUOI),
                        new EmptyBorder(0, 8, 0, 4)));
                return this;
            }
        });

        dongBoSapXep = new TableRowSorter<>(moHinhBang);
        tblHeThongQuanLyHeThongCauHinh.setRowSorter(dongBoSapXep);

        initSubViews();

        JPanel pnlHeThongQuanLyHeThongPhaiPhiaTren = new JPanel(new BorderLayout());
        pnlHeThongQuanLyHeThongPhaiPhiaTren.setBackground(Color.WHITE);
        pnlHeThongQuanLyHeThongPhaiPhiaTren.add(buildSearchBar(), BorderLayout.NORTH);
        pnlHeThongQuanLyHeThongPhaiPhiaTren.add(bangLuongChinhSachKhungHienThi.getStatusPanel(), BorderLayout.CENTER);
        pnlHeThongQuanLyHeThongPhaiPhiaTren.add(boGiamSatKhungHienThi.getMonitorBar(), BorderLayout.SOUTH);
        pnlHeThongQuanLyHeThongChinhDanhMucVung.add(pnlHeThongQuanLyHeThongPhaiPhiaTren, BorderLayout.NORTH);

        attachTableInteractions();

        JScrollPane scrHeThongQuanLyHeThongCuon = new JScrollPane(tblHeThongQuanLyHeThongCauHinh);
        scrHeThongQuanLyHeThongCuon.setBorder(BorderFactory.createEmptyBorder());
        scrHeThongQuanLyHeThongCuon.getViewport().setBackground(Color.WHITE);
        pnlHeThongQuanLyHeThongChinhDanhMucVung.setMinimumSize(new Dimension(0, 120));
        pnlHeThongQuanLyHeThongChinhDanhMucVung.add(scrHeThongQuanLyHeThongCuon, BorderLayout.CENTER);

        pnlHeThongQuanLyHeThongPhai.setMinimumSize(new Dimension());
        pnlHeThongQuanLyHeThongPhai.add(pnlHeThongQuanLyHeThongChinhDanhMucVung, BorderLayout.CENTER);

        JSplitPane splHeThongQuanLyHeThongChia = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, scrHeThongQuanLyHeThongBaoLai, pnlHeThongQuanLyHeThongPhai);
        splHeThongQuanLyHeThongChia.setDividerLocation(240);
        splHeThongQuanLyHeThongChia.setDividerSize(2);
        splHeThongQuanLyHeThongChia.setBorder(null);
        splHeThongQuanLyHeThongChia.setContinuousLayout(true);
        splHeThongQuanLyHeThongChia.setResizeWeight(0.1875);
        add(splHeThongQuanLyHeThongChia, BorderLayout.CENTER);

        add(buildFooter(), BorderLayout.SOUTH);

        cmpHeThongQuanLyHeThongDanhMuc.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || dangDongBoChonDanhMuc) return;
            int idx = cmpHeThongQuanLyHeThongDanhMuc.getSelectedIndex();
            String khoa = switch (idx) {
                case 0 -> "CAT_0";
                case 2 -> "CAT_2";
                case 3 -> "CAT_2_LOGIN";
                case 4 -> "CAT_2_ACTION";
                case 5 -> "CAT_2_WORK";
                case 6 -> "CAT_6";
                default -> "CAT_1_ALL";
            };
            selectHeThongDanhMucCay(khoa, idx, List.of());
        });

        cmpHeThongQuanLyHeThongDanhMuc.setSelectedIndex(coQuyenHeThong() ? 1 : 3);
    }

    // Khởi tạo phụ views
    private void initSubViews() {
        boGiamSatKhungHienThi = new GiamSatPhienDieuKhien(
                this, tblHeThongQuanLyHeThongCauHinh, thdHeThongQuanLyHeThongTieuDeMacDinh, txtHeThongQuanLyHeThongTimKiem, tacVuDangChay,
                () -> cmpHeThongQuanLyHeThongDanhMuc != null ? cmpHeThongQuanLyHeThongDanhMuc.getSelectedIndex() : -1,
                this::xuLyHeThongThayTheMoHinhManHinhCon,
                this::hienThiHeThongChiTietTaiCho,
                this::hideInlineDetail);
        quyenKhungHienThi = new MaTranPhanQuyenDieuKhien(
                heThongKhoLuuTruThanhVien, tblHeThongQuanLyHeThongCauHinh, thdHeThongQuanLyHeThongTieuDeMacDinh, tacVuDangChay, this::xuLyHeThongThayTheMoHinhManHinhCon);
        thamSoKhungHienThi = new ThamSoHeThongDieuKhien(
                this, heThongKhoLuuTruThanhVien, tblHeThongQuanLyHeThongCauHinh, thdHeThongQuanLyHeThongTieuDeMacDinh, tacVuDangChay, this::xuLyHeThongThayTheMoHinhManHinhCon);
        bangLuongChinhSachKhungHienThi = new CauHinhThamSoLuongDieuKhien(
                this, tblHeThongQuanLyHeThongCauHinh, thdHeThongQuanLyHeThongTieuDeMacDinh, tacVuDangChay, this::xuLyHeThongThayTheMoHinhManHinhCon, this::xuLyHeThongTrangThaiThamSoLuong);
        khungQuanLy = new DanhMucQuanTriDieuKhien(
                this, dichVuDanhSachBoMo, tblHeThongQuanLyHeThongCauHinh, thdHeThongQuanLyHeThongTieuDeMacDinh, this::xuLyHeThongThayTheMoHinhManHinhCon,
                this::hienThiHeThongChiTietTaiCho, this::hideInlineDetail);
    }

    private void xuLyHeThongTrangThaiThamSoLuong(CauHinhThamSoLuongDieuKhien.LoadState state) {
        if (cmpHeThongQuanLyHeThongDanhMuc == null || cmpHeThongQuanLyHeThongDanhMuc.getSelectedIndex() != 6) return;
        boolean khaDung = state.status() == CauHinhThamSoLuongDieuKhien.LoadStatus.READY
                || state.status() == CauHinhThamSoLuongDieuKhien.LoadStatus.EMPTY;
        btnHeThongQuanLyHeThongSuaThamSo.setEnabled(khaDung);
        btnHeThongQuanLyHeThongLuuThamSo.setEnabled(state.status() == CauHinhThamSoLuongDieuKhien.LoadStatus.READY);
        if (lblHeThongQuanLyHeThongChanTrangTrangThai != null) lblHeThongQuanLyHeThongChanTrangTrangThai.setText(state.message());
    }

    // Xử lý sự kiện phụ khung hiển thị mô hình dữ liệu replaced
    private void xuLyHeThongThayTheMoHinhManHinhCon(DefaultTableModel model, TableRowSorter<DefaultTableModel> sorter) {
        this.moHinhBang = model;
        this.dongBoSapXep = sorter;
    }

    // Dựng nổi bật thanh công cụ
    private JPanel buildTopToolbar() {
        JPanel pnlHeThongQuanLyHeThongCongCu = new JPanel(new BorderLayout());
        pnlHeThongQuanLyHeThongCongCu.setBackground(THANH_CONG_CU_MAU_NEN);
        pnlHeThongQuanLyHeThongCongCu.setBorder(new MatteBorder(0, 0, 1, 0, THANH_CONG_CU_VIEN));
        pnlHeThongQuanLyHeThongCongCu.setPreferredSize(new Dimension(0, 58));

        JPanel pnlHeThongQuanLyHeThongCongCuTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 2));
        pnlHeThongQuanLyHeThongCongCuTrai.setOpaque(false);

        btnHeThongQuanLyHeThongLamMoiThamSo = toolbarButton(BaoCaoBieuTuong.Kind.REFRESH, "Làm Mới", 74);
        btnHeThongQuanLyHeThongLamMoiThamSo.addActionListener(e -> refreshData());

        btnHeThongQuanLyHeThongMoDaChon = toolbarButton(BaoCaoBieuTuong.Kind.LIST, "Mở Chi Tiết", 86);
        btnHeThongQuanLyHeThongMoDaChon.addActionListener(e -> openHeThongMucDangChon());

        btnHeThongQuanLyHeThongThuGonChiTiet = toolbarButton(BaoCaoBieuTuong.Kind.UP, "Thu Gọn", 74);
        btnHeThongQuanLyHeThongThuGonChiTiet.setVisible(false);
        btnHeThongQuanLyHeThongThuGonChiTiet.addActionListener(e -> hideInlineDetail());

        pnlHeThongQuanLyHeThongCongCuTrai.add(btnHeThongQuanLyHeThongLamMoiThamSo);
        pnlHeThongQuanLyHeThongCongCuTrai.add(btnHeThongQuanLyHeThongMoDaChon);
        pnlHeThongQuanLyHeThongCongCuTrai.add(btnHeThongQuanLyHeThongThuGonChiTiet);

        JPanel pnlHeThongQuanLyHeThongCongCuPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 6));
        pnlHeThongQuanLyHeThongCongCuPhai.setOpaque(false);
        pnlHeThongQuanLyHeThongCongCuPhai.setBorder(new EmptyBorder(0, 0, 0, 8));

        btnHeThongQuanLyHeThongSuaThamSo = flatParamButton(LayMauBieuTuong.Kind.FORMULA, "Sửa Giá Trị", false);
        btnHeThongQuanLyHeThongSuaThamSo.addActionListener(e -> {
            if (cmpHeThongQuanLyHeThongDanhMuc != null && cmpHeThongQuanLyHeThongDanhMuc.getSelectedIndex() == 6) {
                bangLuongChinhSachKhungHienThi.suaHeThongThamSoLuongDaChon();
            } else {
                thamSoKhungHienThi.suaHeThongThamSoDaChon();
            }
        });

        btnHeThongQuanLyHeThongLuuThamSo = flatParamButton(LayMauBieuTuong.Kind.SAVE, "Lưu Cấu Hình", true);
        btnHeThongQuanLyHeThongLuuThamSo.addActionListener(e -> {
            if (cmpHeThongQuanLyHeThongDanhMuc != null && cmpHeThongQuanLyHeThongDanhMuc.getSelectedIndex() == 6) {
                bangLuongChinhSachKhungHienThi.saveHeThongThamSoLuongDaChon();
            } else {
                thamSoKhungHienThi.saveHeThongThamSoDaChon();
            }
        });

        lblHeThongQuanLyHeThongTieuDeMuc.setFont(UngDungPhongChu.MUC);
        lblHeThongQuanLyHeThongTieuDeMuc.setForeground(new Color(139, 20, 20));
        lblHeThongQuanLyHeThongTieuDeMuc.setBorder(new EmptyBorder(0, 10, 0, 4));

        pnlHeThongQuanLyHeThongCongCuPhai.add(btnHeThongQuanLyHeThongSuaThamSo);
        pnlHeThongQuanLyHeThongCongCuPhai.add(btnHeThongQuanLyHeThongLuuThamSo);
        pnlHeThongQuanLyHeThongCongCuPhai.add(lblHeThongQuanLyHeThongTieuDeMuc);

        pnlHeThongQuanLyHeThongCongCu.add(pnlHeThongQuanLyHeThongCongCuTrai, BorderLayout.WEST);
        pnlHeThongQuanLyHeThongCongCu.add(pnlHeThongQuanLyHeThongCongCuPhai, BorderLayout.EAST);
        return pnlHeThongQuanLyHeThongCongCu;
    }

    // Xử lý thanh công cụ nút bấm
    private static JButton toolbarButton(BaoCaoBieuTuong.Kind kind, String text, int width) {
        JButton btnHeThongQuanLyHeThongThaoTac2 = new JButton(text, new BaoCaoBieuTuong(kind, 22));
        btnHeThongQuanLyHeThongThaoTac2.setFont(UngDungPhongChu.NHO);
        btnHeThongQuanLyHeThongThaoTac2.setForeground(new Color(35, 43, 53));
        btnHeThongQuanLyHeThongThaoTac2.setHorizontalTextPosition(SwingConstants.CENTER);
        btnHeThongQuanLyHeThongThaoTac2.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnHeThongQuanLyHeThongThaoTac2.setIconTextGap(3);
        btnHeThongQuanLyHeThongThaoTac2.setFocusPainted(false);
        btnHeThongQuanLyHeThongThaoTac2.setContentAreaFilled(false);
        btnHeThongQuanLyHeThongThaoTac2.setBorder(new EmptyBorder(4, 6, 4, 6));
        btnHeThongQuanLyHeThongThaoTac2.setPreferredSize(new Dimension(width, 52));
        btnHeThongQuanLyHeThongThaoTac2.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnHeThongQuanLyHeThongThaoTac2.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { btnHeThongQuanLyHeThongThaoTac2.setOpaque(true); btnHeThongQuanLyHeThongThaoTac2.setBackground(new Color(220, 232, 245)); }
            @Override public void mouseExited(MouseEvent e) { btnHeThongQuanLyHeThongThaoTac2.setOpaque(false); btnHeThongQuanLyHeThongThaoTac2.setBackground(null); }
        });
        return btnHeThongQuanLyHeThongThaoTac2;
    }

    // Dựng tìm kiếm thanh
    private JPanel buildSearchBar() {
        JPanel pnlHeThongQuanLyHeThongTimKiem = new JPanel(new BorderLayout());
        pnlHeThongQuanLyHeThongTimKiem.setBackground(new Color(255, 255, 204));
        pnlHeThongQuanLyHeThongTimKiem.setBorder(new MatteBorder(0, 0, 1, 0, LUOI));
        pnlHeThongQuanLyHeThongTimKiem.setPreferredSize(new Dimension(0, 26));

        txtHeThongQuanLyHeThongTimKiem = new JTextField("Tìm kiếm (Ctrl+F)");
        txtHeThongQuanLyHeThongTimKiem.setFont(UngDungPhongChu.THAN);
        txtHeThongQuanLyHeThongTimKiem.setForeground(new Color(120, 120, 120));
        txtHeThongQuanLyHeThongTimKiem.setBackground(new Color(255, 255, 204));
        txtHeThongQuanLyHeThongTimKiem.setBorder(new EmptyBorder(0, 10, 0, 5));
        txtHeThongQuanLyHeThongTimKiem.addFocusListener(new FocusAdapter() {
            // Xử lý khi ô nhập nhận tiêu điểm
            @Override
            public void focusGained(FocusEvent e) {
                if ("Tìm kiếm (Ctrl+F)".equals(txtHeThongQuanLyHeThongTimKiem.getText())) {
                    txtHeThongQuanLyHeThongTimKiem.setText("");
                    txtHeThongQuanLyHeThongTimKiem.setForeground(Color.BLACK);
                }
            }

            // Xử lý khi ô nhập mất tiêu điểm
            @Override
            public void focusLost(FocusEvent e) {
                if (txtHeThongQuanLyHeThongTimKiem.getText().trim().isEmpty()) {
                    txtHeThongQuanLyHeThongTimKiem.setText("Tìm kiếm (Ctrl+F)");
                    txtHeThongQuanLyHeThongTimKiem.setForeground(new Color(120, 120, 120));
                }
            }
        });
        txtHeThongQuanLyHeThongTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { locHeThongTheoBoLoc(); }
            @Override public void removeUpdate(DocumentEvent e) { locHeThongTheoBoLoc(); }
            @Override public void changedUpdate(DocumentEvent e) { locHeThongTheoBoLoc(); }
        });

        JButton btnHeThongQuanLyHeThongTimKiemBieuTuong = new JButton(new BaoCaoBieuTuong(BaoCaoBieuTuong.Kind.SEARCH, 16));
        btnHeThongQuanLyHeThongTimKiemBieuTuong.setPreferredSize(new Dimension(28, 26));
        btnHeThongQuanLyHeThongTimKiemBieuTuong.setBorder(new MatteBorder(0, 1, 0, 0, new Color(222, 220, 170)));
        btnHeThongQuanLyHeThongTimKiemBieuTuong.setContentAreaFilled(false);
        btnHeThongQuanLyHeThongTimKiemBieuTuong.setFocusPainted(false);
        btnHeThongQuanLyHeThongTimKiemBieuTuong.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnHeThongQuanLyHeThongTimKiemBieuTuong.addActionListener(e -> locHeThongTheoBoLoc());

        pnlHeThongQuanLyHeThongTimKiem.add(txtHeThongQuanLyHeThongTimKiem, BorderLayout.CENTER);
        pnlHeThongQuanLyHeThongTimKiem.add(btnHeThongQuanLyHeThongTimKiemBieuTuong, BorderLayout.EAST);
        return pnlHeThongQuanLyHeThongTimKiem;
    }

    // Dựng phần chân
    private JPanel buildFooter() {
        JPanel pnlHeThongQuanLyHeThongChanTrang = new JPanel(new BorderLayout());
        pnlHeThongQuanLyHeThongChanTrang.setBackground(new Color(246, 248, 251));
        pnlHeThongQuanLyHeThongChanTrang.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(211, 219, 228)),
                new EmptyBorder(0, 8, 0, 8)));
        pnlHeThongQuanLyHeThongChanTrang.setPreferredSize(new Dimension(0, 24));
        lblHeThongQuanLyHeThongChanTrangTrangThai = new JLabel("Sẵn sàng");
        lblHeThongQuanLyHeThongChanTrangTrangThai.setFont(UngDungPhongChu.NHO);
        lblHeThongQuanLyHeThongChanTrangTrangThai.setForeground(new Color(70, 80, 95));
        pnlHeThongQuanLyHeThongChanTrang.add(lblHeThongQuanLyHeThongChanTrangTrangThai, BorderLayout.CENTER);
        return pnlHeThongQuanLyHeThongChanTrang;
    }

    // Hiển thị nội tuyến chi tiết
    private void hienThiHeThongChiTietTaiCho(String title, JComponent cmpHeThongQuanLyHeThongChiTietKhung) {
        if (splHeThongQuanLyHeThongChiTietTach != null) {
            cuoiChiTietVachNgan = splHeThongQuanLyHeThongChiTietTach.getDividerLocation();
            splHeThongQuanLyHeThongChiTietTach.setTopComponent(null);
            splHeThongQuanLyHeThongChiTietTach.setBottomComponent(null);
        }
        pnlHeThongQuanLyHeThongPhai.removeAll();
        cmpHeThongQuanLyHeThongChiTietKhung.setMinimumSize(new Dimension(0, 210));
        splHeThongQuanLyHeThongChiTietTach = new JSplitPane(JSplitPane.VERTICAL_SPLIT, pnlHeThongQuanLyHeThongChinhDanhMucVung, cmpHeThongQuanLyHeThongChiTietKhung);
        splHeThongQuanLyHeThongChiTietTach.setBorder(null);
        splHeThongQuanLyHeThongChiTietTach.setDividerSize(2);
        splHeThongQuanLyHeThongChiTietTach.setResizeWeight(0.38);
        splHeThongQuanLyHeThongChiTietTach.setContinuousLayout(true);
        int banDau = cuoiChiTietVachNgan >= 0 ? cuoiChiTietVachNgan
                : Math.max(150, Math.min(250, (int) (pnlHeThongQuanLyHeThongPhai.getHeight() * 0.38)));
        splHeThongQuanLyHeThongChiTietTach.setDividerLocation(banDau);
        pnlHeThongQuanLyHeThongPhai.add(splHeThongQuanLyHeThongChiTietTach, BorderLayout.CENTER);
        if (btnHeThongQuanLyHeThongThuGonChiTiet != null) btnHeThongQuanLyHeThongThuGonChiTiet.setVisible(true);
        if (lblHeThongQuanLyHeThongChanTrangTrangThai != null) lblHeThongQuanLyHeThongChanTrangTrangThai.setText("Đang xem chi tiết: " + title);
        pnlHeThongQuanLyHeThongPhai.revalidate();
        pnlHeThongQuanLyHeThongPhai.repaint();
    }

    // Ẩn nội tuyến chi tiết
    private void hideInlineDetail() {
        if (splHeThongQuanLyHeThongChiTietTach == null) return;
        cuoiChiTietVachNgan = splHeThongQuanLyHeThongChiTietTach.getDividerLocation();
        splHeThongQuanLyHeThongChiTietTach.setTopComponent(null);
        splHeThongQuanLyHeThongChiTietTach.setBottomComponent(null);
        pnlHeThongQuanLyHeThongPhai.removeAll();
        pnlHeThongQuanLyHeThongPhai.add(pnlHeThongQuanLyHeThongChinhDanhMucVung, BorderLayout.CENTER);
        splHeThongQuanLyHeThongChiTietTach = null;
        if (btnHeThongQuanLyHeThongThuGonChiTiet != null) btnHeThongQuanLyHeThongThuGonChiTiet.setVisible(false);
        if (lblHeThongQuanLyHeThongChanTrangTrangThai != null) lblHeThongQuanLyHeThongChanTrangTrangThai.setText("Sẵn sàng");
        pnlHeThongQuanLyHeThongPhai.revalidate();
        pnlHeThongQuanLyHeThongPhai.repaint();
    }

    // Gắn bảng interactions
    private void attachTableInteractions() {
        tblHeThongQuanLyHeThongCauHinh.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                if (cmpHeThongQuanLyHeThongDanhMuc != null && cmpHeThongQuanLyHeThongDanhMuc.getSelectedIndex() == 2 && quyenKhungHienThi.xuLyHeThongMaTranPhanQuyenNhanVaoBang(e)) {
                    return;
                }
                if (e.getClickCount() == 2) {
                    openHeThongMucDangChon();
                }
            }
        });

        tblHeThongQuanLyHeThongCauHinh.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "openManagementItem");
        tblHeThongQuanLyHeThongCauHinh.getActionMap().put("openManagementItem", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            @Override
            public void actionPerformed(ActionEvent e) {
                openHeThongMucDangChon();
            }
        });
    }

    // Mở hiện tại vùng chọn
    private void openHeThongMucDangChon() {
        int dongDangChon = tblHeThongQuanLyHeThongCauHinh.getSelectedRow();
        if (dongDangChon < 0 || dongDangChon >= moHinhBang.getRowCount()) return;
        int catIdx = cmpHeThongQuanLyHeThongDanhMuc != null ? cmpHeThongQuanLyHeThongDanhMuc.getSelectedIndex() : -1;
        if (catIdx == 3 || catIdx == 4 || catIdx == 5) {
            boGiamSatKhungHienThi.openHeThongGiamSatChiTietDong(dongDangChon);
            return;
        }
        String tenMatHang = Objects.toString(tblHeThongQuanLyHeThongCauHinh.getValueAt(dongDangChon, 0), "");
        if (openHeThongMucQuanLy(tenMatHang)) return;
        if (catIdx == 0) {
            thamSoKhungHienThi.suaHeThongThamSoDaChon();
        } else if (catIdx == 6) {
            bangLuongChinhSachKhungHienThi.suaHeThongThamSoLuongDaChon();
        }
    }

    // Chọn cây danh mục nhóm danh mục
    private void selectHeThongDanhMucCay(String treeKey, int categoryIndex, List<String> itemFilter) {
        if (cmpHeThongQuanLyHeThongDieuHuongCay != null) cmpHeThongQuanLyHeThongDieuHuongCay.highlightKey(treeKey);
        dangDongBoChonDanhMuc = true;
        try {
            hoatDongCayPhanTuBoLoc = itemFilter != null ? itemFilter : List.of();
            if (cmpHeThongQuanLyHeThongDanhMuc != null && cmpHeThongQuanLyHeThongDanhMuc.getSelectedIndex() != categoryIndex) {
                cmpHeThongQuanLyHeThongDanhMuc.setSelectedIndex(categoryIndex);
            }
            loadHeThongDanhMucDangMo(categoryIndex);
        } finally {
            dangDongBoChonDanhMuc = false;
        }
    }

    /** Opens the selected management screen using the visible item name, including after filtering. */
    public boolean openHeThongMucQuanLy(String name) {
        if (cmpHeThongQuanLyHeThongDanhMuc.getSelectedIndex() != 1) return false;
        return khungQuanLy.openHeThongDanhMucQuanTriMucDaChon(name);
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void locHeThongTheoBoLoc() {
        int catIdx = cmpHeThongQuanLyHeThongDanhMuc != null ? cmpHeThongQuanLyHeThongDanhMuc.getSelectedIndex() : -1;
        if (catIdx == 3 || catIdx == 4) {
            boGiamSatKhungHienThi.scheduleDebouncedSearch();
            return;
        }
        if (dongBoSapXep == null) return;
        String vanBan = txtHeThongQuanLyHeThongTimKiem.getText();
        if (vanBan == null || vanBan.trim().isEmpty() || "Tìm kiếm (Ctrl+F)".equals(vanBan)) {
            dongBoSapXep.setRowFilter(null);
        } else {
            dongBoSapXep.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(vanBan.trim())));
        }
    }

    /**
     * Tải giao diện tương ứng theo danh mục được chọn.
     */
    private boolean coQuyenHeThong() {
        return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.duocPhep(
                vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current(),
                "HE_THONG", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM);
    }

    private boolean coQuyenKiemToan() {
        return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.duocPhep(
                vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current(),
                "KIEM_TOAN", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.AUDIT_READ);
    }

    public void loadHeThongDanhMucDangMo(int index) {
        huyKiemTraQuyen();
        hienThiDanhMuc(index, coQuyenDanhMuc(index));
    }

    private boolean coQuyenDanhMuc(int index) {
        return index == 3 || index == 4 ? coQuyenKiemToan() : coQuyenHeThong();
    }

    private void hienThiDanhMuc(int index, boolean allowed) {
        if (!allowed) {
            hideInlineDetail();
            if (lblHeThongQuanLyHeThongChanTrangTrangThai != null)
                lblHeThongQuanLyHeThongChanTrangTrangThai.setText("Không có quyền xem mục này.");
            return;
        }
        hideInlineDetail();
        ListModel<String> cacMuc = cmpHeThongQuanLyHeThongDanhMuc.getModel();
        lblHeThongQuanLyHeThongTieuDeMuc.setText(index >= 0 && index < cacMuc.getSize() ? cacMuc.getElementAt(index) : HeThongTieuDe.DANH_MUC);
        if (index != 6) bangLuongChinhSachKhungHienThi.deactivate();
        tblHeThongQuanLyHeThongCauHinh.setEnabled(true);
        btnHeThongQuanLyHeThongSuaThamSo.setEnabled(true);
        btnHeThongQuanLyHeThongLuuThamSo.setEnabled(true);
        boolean laBoGiamSat = index == 3 || index == 4 || index == 5;
        if (boGiamSatKhungHienThi != null) boGiamSatKhungHienThi.getMonitorBar().setVisible(laBoGiamSat);
        tblHeThongQuanLyHeThongCauHinh.setRowHeight(laBoGiamSat ? 28 : 24);
        if (index == 0) {
            setParameterButtonsVisible(true, true);
            thamSoKhungHienThi.loadHeThongThamSoHeThong();
            if (lblHeThongQuanLyHeThongChanTrangTrangThai != null) lblHeThongQuanLyHeThongChanTrangTrangThai.setText(HeThongTieuDe.THAM_SO + " — Nhấp đúp hoặc chọn Sửa Giá Trị để cập nhật");
        } else if (index == 6) {
            setParameterButtonsVisible(true, true);
            bangLuongChinhSachKhungHienThi.loadHeThongCauHinhThamSoLuong();
        } else if (index == 2) {
            setParameterButtonsVisible(false, true);
            quyenKhungHienThi.loadHeThongMaTranPhanQuyen();
            if (lblHeThongQuanLyHeThongChanTrangTrangThai != null) lblHeThongQuanLyHeThongChanTrangTrangThai.setText(HeThongTieuDe.MA_TRAN_QUYEN + " — Nhấp vào nhóm phân hệ để thu gọn / mở rộng");
        } else if (index == 3) {
            setParameterButtonsVisible(false, true);
            boGiamSatKhungHienThi.resetPage();
            boGiamSatKhungHienThi.loadHeThongGiamSatNhatKy("AUTH_%", "Phiên Đăng Nhập");
            if (lblHeThongQuanLyHeThongChanTrangTrangThai != null) lblHeThongQuanLyHeThongChanTrangTrangThai.setText(HeThongTieuDe.PHIEN_DANG_NHAP + " — Nhấp đúp dòng để xem chi tiết");
        } else if (index == 4) {
            setParameterButtonsVisible(false, true);
            boGiamSatKhungHienThi.resetPage();
            boGiamSatKhungHienThi.loadHeThongGiamSatNhatKy(null, "Phiên Thao Tác");
            if (lblHeThongQuanLyHeThongChanTrangTrangThai != null) lblHeThongQuanLyHeThongChanTrangTrangThai.setText(HeThongTieuDe.PHIEN_THAO_TAC + " — Nhấp đúp dòng để xem chi tiết & đối tượng liên quan");
        } else if (index == 5) {
            setParameterButtonsVisible(false, true);
            boGiamSatKhungHienThi.resetPage();
            boGiamSatKhungHienThi.loadHeThongGiamSatPhienLamViec();
            if (lblHeThongQuanLyHeThongChanTrangTrangThai != null) lblHeThongQuanLyHeThongChanTrangTrangThai.setText(HeThongTieuDe.PHIEN_LAM_VIEC + " — Nhấp đúp dòng để xem chi tiết");
        } else {
            setParameterButtonsVisible(false, true);
            khungQuanLy.loadHeThongDanhMucQuanTri(hoatDongCayPhanTuBoLoc);
            if (lblHeThongQuanLyHeThongChanTrangTrangThai != null) lblHeThongQuanLyHeThongChanTrangTrangThai.setText(HeThongTieuDe.DANH_MUC + " — Nhấp đúp hoặc nhấn Enter để mở danh mục");
        }
    }

    // Gán parameter các nút bấm hiển thị
    private void setParameterButtonsVisible(boolean editableParams, boolean showToolbar) {
        if (btnHeThongQuanLyHeThongSuaThamSo != null) btnHeThongQuanLyHeThongSuaThamSo.setVisible(editableParams);
        if (btnHeThongQuanLyHeThongLuuThamSo != null) btnHeThongQuanLyHeThongLuuThamSo.setVisible(editableParams);
        if (btnHeThongQuanLyHeThongMoDaChon != null) btnHeThongQuanLyHeThongMoDaChon.setVisible(!editableParams);
        if (pnlHeThongQuanLyHeThongThamSoCongCu != null) pnlHeThongQuanLyHeThongThamSoCongCu.setVisible(showToolbar);
    }

    // Xử lý flat param nút bấm
    private static JButton flatParamButton(LayMauBieuTuong.Kind kind, String text, boolean bold) {
        JButton btnHeThongQuanLyHeThongThaoTac = new JButton(text, new LayMauBieuTuong(kind, 20));
        btnHeThongQuanLyHeThongThaoTac.setFont(bold ? UngDungPhongChu.THAN_DAM : UngDungPhongChu.THAN);
        btnHeThongQuanLyHeThongThaoTac.setForeground(new Color(30, 40, 52));
        btnHeThongQuanLyHeThongThaoTac.setFocusPainted(false);
        btnHeThongQuanLyHeThongThaoTac.setContentAreaFilled(false);
        btnHeThongQuanLyHeThongThaoTac.setBorder(new EmptyBorder(4, 10, 4, 10));
        btnHeThongQuanLyHeThongThaoTac.setIconTextGap(6);
        btnHeThongQuanLyHeThongThaoTac.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnHeThongQuanLyHeThongThaoTac.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                btnHeThongQuanLyHeThongThaoTac.setOpaque(true);
                btnHeThongQuanLyHeThongThaoTac.setBackground(new Color(220, 232, 245));
            }

            @Override public void mouseExited(MouseEvent e) {
                btnHeThongQuanLyHeThongThaoTac.setOpaque(false);
                btnHeThongQuanLyHeThongThaoTac.setBackground(null);
            }
        });
        return btnHeThongQuanLyHeThongThaoTac;
    }

    /**
     * Cập nhật tham số hệ thống qua Clean Architecture repository và cập nhật giao diện.
     */
    public void saveHeThongThamSoDangChon(String key, String newValue) {
        thamSoKhungHienThi.saveHeThongThamSoCauHinh(key, newValue);
    }

    // Xử lý sự kiện hiện
    @Override
    public void onShow() {
        huyKiemTraQuyen();
        var auth = KhamBenhPhienNguCanh.current();
        int index = cmpHeThongQuanLyHeThongDanhMuc.getSelectedIndex();
        kiemTraQuyen = DocDuLieuNen.load(() -> coQuyenDanhMuc(index), allowed -> {
            if (Objects.equals(auth, KhamBenhPhienNguCanh.current())) hienThiDanhMuc(index, allowed);
        }, error -> hienThiDanhMuc(index, false));
    }

    @Override
    public void onHide() {
        huyKiemTraQuyen();
    }

    private void huyKiemTraQuyen() {
        if (kiemTraQuyen != null) kiemTraQuyen.cancel(true);
        kiemTraQuyen = null;
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        if (cmpHeThongQuanLyHeThongDanhMuc != null) {
            loadHeThongDanhMucDangMo(cmpHeThongQuanLyHeThongDanhMuc.getSelectedIndex());
        }
    }

    // Getters phục vụ kiểm thử và tương tác ngoại vi
    public JTable getTable() { return tblHeThongQuanLyHeThongCauHinh; }
    // Lấy bảng mô hình dữ liệu
    public DefaultTableModel getTableModel() { return moHinhBang; }
    // Lấy nhóm danh mục danh sách
    public JList<String> getCategoryList() { return cmpHeThongQuanLyHeThongDanhMuc; }
    // Lấy tìm kiếm ô nhập
    public JTextField getSearchField() { return txtHeThongQuanLyHeThongTimKiem; }
    // Lấy hệ thống kho dữ liệu
    public IHeThongRepository getSystemRepository() { return heThongKhoLuuTruThanhVien; }
    // Lấy nút lưu parameter
    public JButton getBtnSaveParameter() { return btnHeThongQuanLyHeThongLuuThamSo; }
    // Lấy nút sửa parameter
    public JButton getBtnEditParameter() { return btnHeThongQuanLyHeThongSuaThamSo; }
    // Lấy trong flight workers số lượng
    public int getInFlightWorkersCount() { return tacVuDangChay.get(); }

    /**
     * Giữ tương thích với các bài kiểm thử gọi {@code QuanLyHeThongManHinh.InMemorySystemRepository}.
     */
    public static final class InMemorySystemRepository extends HeThongBoNhoRepository {
    }
}
