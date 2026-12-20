package vn.clinicmanagement.desktop.modules.catalog;

import vn.clinicmanagement.application.catalog.interfaces.IDanhMucRepository;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.components.CoKieuBang;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.cabinet.components.TuTrucThanhCongCu;
import vn.clinicmanagement.desktop.modules.catalog.components.DanhMucBieuTuong;
import vn.clinicmanagement.desktop.modules.catalog.components.DanhMucCayPanel;
import vn.clinicmanagement.application.catalog.service.DanhMucDuLieuDichVu;
import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocBieuTuong;
import vn.clinicmanagement.desktop.modules.print.catalog.DanhMucInHopThoai;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/** Phân hệ Quản Lý Danh Mục Dùng Chung. */
public class DanhMucManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Quản Lý Danh Mục";

    public static final String[] DANH_MUC_CAC_TEN = {
            "ICD-10 (Bệnh tật BYT)",
            "Dịch vụ Kỹ thuật & Viện phí",
            "Thuốc & Dược phẩm",
            "Phòng khám & Khoa phòng"
    };

    public static final String[][] COT_CAC_TIEU_DE = {
            {"Mã ICD-10", "Tên Bệnh Theo BYT", "Chương Bệnh / Mô Tả", "Trạng Thái"},
            {"Mã Dịch Vụ", "Tên Dịch Vụ", "Loại Dịch Vụ", "Đơn Giá (VNĐ)", "Giá BHYT (VNĐ)", "Trạng Thái"},
            {"Mã Thuốc", "Tên Thuốc / Mặt Hàng", "Hoạt Chất", "Hàm Lượng", "Đơn Vị", "Giá Bán (VNĐ)", "Trạng Thái"},
            {"Mã Phòng", "Tên Phòng Khám", "Tên Khoa", "Vị Trí", "Trạng Thái"}
    };

    private final DanhMucDuLieuDichVu duLieuDichVu;
    private final AtomicInteger tacVuDangChay = new AtomicInteger(0);
    private final AtomicLong khungHienThiPhienMocThoiGian = new AtomicLong(0);

    private DanhMucCayPanel cmpDanhMucChinhCay;
    private JComboBox<String> cmpDanhMucChinhDanhMuc;
    private JTextField txtDanhMucChinhTimKiem;
    private DefaultTableModel moHinhBang;
    private CoKieuBang cmpDanhMucChinhDieuKhien;
    private JLabel lblDanhMucChinhTrangThai;
    private JButton btnDanhMucChinhThem;
    private JButton btnDanhMucChinhSua;
    private JButton btnDanhMucChinhKhoa;
    private JButton btnDanhMucChinhLamMoi;
    private JButton btnDanhMucChinhIn;
    private JSplitPane splDanhMucChinh;

    private int chiSoHienTaiDanhMuc = 0;
    private boolean suDungCsdl = false;
    private boolean anHopThoai = false;
    private boolean dangChuyenDanhMuc = false;

    public DanhMucManHinh() {
        this(DanhMucCompositionRoot.getInstance(), !GraphicsEnvironment.isHeadless());
    }

    public DanhMucManHinh(DanhMucCompositionRoot.Services services) {
        this(services, !GraphicsEnvironment.isHeadless());
    }

    public DanhMucManHinh(DanhMucCompositionRoot.Services services, boolean useDatabase) {
        this(services, useDatabase ? DanhMucCompositionRoot.createDefaultCatalogPort() : null, useDatabase);
    }

    public DanhMucManHinh(DanhMucCompositionRoot.Services services, IDanhMucRepository catalogPort, boolean useDatabase) {
        super("catalog", TIEU_DE, "📑");
        Objects.requireNonNull(services, "services");
        this.suDungCsdl = useDatabase && !GraphicsEnvironment.isHeadless() && catalogPort != null;
        this.duLieuDichVu = DanhMucCompositionRoot.createDataService(services, catalogPort);
        initUI();
        selectDanhMucQuanLyNhom(0);
    }

    // Gán use database
    public void setUseDatabase(boolean useDatabase) {
        this.suDungCsdl = useDatabase && !GraphicsEnvironment.isHeadless();
    }

    // Kiểm tra xem có phải use database
    public boolean isUseDatabase() { return suDungCsdl; }
    // Gán suppress dialogs
    public void setSuppressDialogs(boolean suppressDialogs) { this.anHopThoai = suppressDialogs; }
    // Kiểm tra xem có phải suppress dialogs
    public boolean isSuppressDialogs() { return anHopThoai; }

    // Kiểm tra quyền thao tác danh mục theo phiên hiện tại.
    private boolean canManageCatalog() {
        return duLieuDichVu.coQuyen(vn.clinicmanagement.domain.common.enums.HanhDongQuyen.TAO)
                || duLieuDichVu.coQuyen(vn.clinicmanagement.domain.common.enums.HanhDongQuyen.SUA);
    }

    // Kiểm tra xem có phải hộp thoại allowed
    private boolean isModalDialogAllowed() {
        if (anHopThoai || GraphicsEnvironment.isHeadless()) return false;
        String surefire = System.getProperty("surefire.test.class.path");
        return surefire == null || surefire.isBlank();
    }

    // Kiểm tra xem có phải database allowed
    private boolean isDatabaseAllowed() {
        if (!suDungCsdl || GraphicsEnvironment.isHeadless()) return false;
        String surefire = System.getProperty("surefire.test.class.path");
        return surefire == null || surefire.isBlank();
    }

    // Khởi tạo bố cục các thành phần giao diện
    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        JPanel pnlDanhMucChinhCongCu = new JPanel(new BorderLayout());
        pnlDanhMucChinhCongCu.setPreferredSize(new Dimension(0, 58));
        pnlDanhMucChinhCongCu.setBackground(new Color(235, 241, 247));
        pnlDanhMucChinhCongCu.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(189, 202, 215)));

        JPanel pnlDanhMucChinhCongCuTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 2));
        pnlDanhMucChinhCongCuTrai.setOpaque(false);

        JButton btnDanhMucChinhTrinhDon = DanhMucBieuTuong.createRibbonButton("Menu", NhaThuocBieuTuong.createMenuIcon(), 54);
        btnDanhMucChinhTrinhDon.addActionListener(e -> {
            if (cmpDanhMucChinhCay != null && splDanhMucChinh != null) {
                boolean keTiepHienThi = cmpDanhMucChinhCay.toggleTreeVisibility();
                splDanhMucChinh.setDividerLocation(keTiepHienThi ? 260 : 0);
            }
        });

        btnDanhMucChinhLamMoi = DanhMucBieuTuong.createRibbonButton("Làm Mới", DanhMucBieuTuong.createRefreshIcon(), 68);
        btnDanhMucChinhThem = DanhMucBieuTuong.createRibbonButton("Thêm Mới", NhaThuocBieuTuong.createPlusIcon(), 76);
        btnDanhMucChinhSua = DanhMucBieuTuong.createRibbonButton("Sửa", DanhMucBieuTuong.createEditIcon(), 56);
        btnDanhMucChinhKhoa = DanhMucBieuTuong.createRibbonButton("Khóa", DanhMucBieuTuong.createLockIcon(), 58);
        btnDanhMucChinhIn = DanhMucBieuTuong.createRibbonButton("In Danh Mục", DanhMucBieuTuong.createPrintIcon(), 96);

        btnDanhMucChinhLamMoi.addActionListener(e -> refreshData());
        btnDanhMucChinhThem.addActionListener(e -> addDanhMucQuanLyMoi());
        btnDanhMucChinhSua.addActionListener(e -> suaDanhMucQuanLyDangChon());
        btnDanhMucChinhKhoa.addActionListener(e -> lockDanhMucQuanLyDangChon());
        btnDanhMucChinhIn.addActionListener(e -> printDanhMucQuanLyBangDangChon());

        boolean editable = canManageCatalog();
        btnDanhMucChinhThem.setVisible(editable);
        btnDanhMucChinhThem.setEnabled(editable);
        btnDanhMucChinhSua.setVisible(false);
        btnDanhMucChinhSua.setEnabled(false);
        btnDanhMucChinhKhoa.setVisible(editable);
        btnDanhMucChinhKhoa.setEnabled(editable);

        pnlDanhMucChinhCongCuTrai.add(btnDanhMucChinhTrinhDon);
        pnlDanhMucChinhCongCuTrai.add(btnDanhMucChinhLamMoi);
        pnlDanhMucChinhCongCuTrai.add(btnDanhMucChinhThem);
        pnlDanhMucChinhCongCuTrai.add(btnDanhMucChinhSua);
        pnlDanhMucChinhCongCuTrai.add(btnDanhMucChinhKhoa);
        pnlDanhMucChinhCongCuTrai.add(btnDanhMucChinhIn);
        pnlDanhMucChinhCongCu.add(pnlDanhMucChinhCongCuTrai, BorderLayout.WEST);
        add(pnlDanhMucChinhCongCu, BorderLayout.NORTH);

        cmpDanhMucChinhCay = new DanhMucCayPanel(DANH_MUC_CAC_TEN, this::selectDanhMucQuanLyNhom);
        cmpDanhMucChinhDanhMuc = new JComboBox<>(DANH_MUC_CAC_TEN);
        cmpDanhMucChinhDanhMuc.addActionListener(e -> {
            if (dangChuyenDanhMuc) return;
            int daChon = cmpDanhMucChinhDanhMuc.getSelectedIndex();
            if (daChon >= 0 && daChon != chiSoHienTaiDanhMuc) selectDanhMucQuanLyNhom(daChon);
        });

        JPanel pnlDanhMucChinhPhai = new JPanel(new BorderLayout());
        pnlDanhMucChinhPhai.setBackground(Color.WHITE);
        pnlDanhMucChinhPhai.add(buildSearchBar(), BorderLayout.NORTH);

        moHinhBang = new DefaultTableModel(COT_CAC_TIEU_DE[0], 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        cmpDanhMucChinhDieuKhien = new CoKieuBang(moHinhBang);
        cmpDanhMucChinhDieuKhien.setFillsViewportHeight(true);
        installTableContextMenu();

        JScrollPane scrDanhMucChinhBang = new JScrollPane(cmpDanhMucChinhDieuKhien);
        scrDanhMucChinhBang.setBorder(null);
        scrDanhMucChinhBang.getViewport().setBackground(Color.WHITE);
        pnlDanhMucChinhPhai.add(scrDanhMucChinhBang, BorderLayout.CENTER);

        splDanhMucChinh = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, cmpDanhMucChinhCay, pnlDanhMucChinhPhai);
        splDanhMucChinh.setDividerSize(2);
        splDanhMucChinh.setDividerLocation(260);
        splDanhMucChinh.setBorder(null);
        splDanhMucChinh.setContinuousLayout(true);
        splDanhMucChinh.setResizeWeight(0.1875);
        add(splDanhMucChinh, BorderLayout.CENTER);

        add(buildFooter(), BorderLayout.SOUTH);

        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control F"), "focusSearch");
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("meta F"), "focusSearch");
        getActionMap().put("focusSearch", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                txtDanhMucChinhTimKiem.requestFocusInWindow();
                txtDanhMucChinhTimKiem.selectAll();
            }
        });
    }

    // Dựng tìm kiếm thanh
    private JPanel buildSearchBar() {
        JPanel pnlDanhMucChinhTimKiem = new JPanel(new BorderLayout());
        pnlDanhMucChinhTimKiem.setBackground(new Color(255, 255, 204));
        pnlDanhMucChinhTimKiem.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(221, 227, 234)));
        pnlDanhMucChinhTimKiem.setPreferredSize(new Dimension(0, 26));

        txtDanhMucChinhTimKiem = new JTextField();
        txtDanhMucChinhTimKiem.setFont(UngDungPhongChu.THAN);
        txtDanhMucChinhTimKiem.setBackground(new Color(255, 255, 204));
        txtDanhMucChinhTimKiem.setBorder(new EmptyBorder(0, 10, 0, 5));
        txtDanhMucChinhTimKiem.putClientProperty("JTextField.placeholderText", "Tìm kiếm (Ctrl+F)");
        txtDanhMucChinhTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { triggerSearch(); }
            @Override public void removeUpdate(DocumentEvent e) { triggerSearch(); }
            @Override public void changedUpdate(DocumentEvent e) { triggerSearch(); }
        });

        JButton btnDanhMucChinhTim = new JButton(TuTrucThanhCongCu.scaled(NhaThuocBieuTuong.createSearchIcon(), 18));
        btnDanhMucChinhTim.setPreferredSize(new Dimension(28, 26));
        btnDanhMucChinhTim.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(222, 220, 170)));
        btnDanhMucChinhTim.setContentAreaFilled(false);
        btnDanhMucChinhTim.setFocusPainted(false);
        btnDanhMucChinhTim.addActionListener(e -> triggerSearch());

        pnlDanhMucChinhTimKiem.add(txtDanhMucChinhTimKiem, BorderLayout.CENTER);
        pnlDanhMucChinhTimKiem.add(btnDanhMucChinhTim, BorderLayout.EAST);
        return pnlDanhMucChinhTimKiem;
    }

    // Dựng phần chân
    private JPanel buildFooter() {
        JPanel pnlDanhMucChinhChanTrang = new JPanel(new BorderLayout());
        pnlDanhMucChinhChanTrang.setBackground(new Color(246, 248, 251));
        pnlDanhMucChinhChanTrang.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(211, 219, 228)),
                new EmptyBorder(0, 8, 0, 8)));
        pnlDanhMucChinhChanTrang.setPreferredSize(new Dimension(0, 24));
        lblDanhMucChinhTrangThai = new JLabel("Đang tải dữ liệu...");
        lblDanhMucChinhTrangThai.setFont(UngDungPhongChu.NHO);
        lblDanhMucChinhTrangThai.setForeground(new Color(71, 85, 105));
        pnlDanhMucChinhChanTrang.add(lblDanhMucChinhTrangThai, BorderLayout.CENTER);
        return pnlDanhMucChinhChanTrang;
    }

    // Cài đặt bảng ngữ cảnh menu
    private void installTableContextMenu() {
        JPopupMenu pumDanhMucChinhNguCanh = new JPopupMenu();
        JMenuItem mniDanhMucChinhThemMoi = new JMenuItem("Thêm Mới");
        JMenuItem mniDanhMucChinhSua = new JMenuItem("Sửa");
        JMenuItem mniDanhMucChinhKhoaMoKhoa = new JMenuItem("Khóa / Mở khóa");
        JMenuItem mniDanhMucChinhTrongDanhMuc = new JMenuItem("In Danh Mục");
        JMenuItem mniDanhMucChinhLamMoi = new JMenuItem("Làm Mới");

        mniDanhMucChinhThemMoi.addActionListener(e -> addDanhMucQuanLyMoi());
        mniDanhMucChinhSua.addActionListener(e -> suaDanhMucQuanLyDangChon());
        mniDanhMucChinhKhoaMoKhoa.addActionListener(e -> lockDanhMucQuanLyDangChon());
        mniDanhMucChinhTrongDanhMuc.addActionListener(e -> printDanhMucQuanLyBangDangChon());
        mniDanhMucChinhLamMoi.addActionListener(e -> refreshData());

        boolean editable = canManageCatalog();
        if (editable) {
            pumDanhMucChinhNguCanh.add(mniDanhMucChinhThemMoi);
            pumDanhMucChinhNguCanh.add(mniDanhMucChinhKhoaMoKhoa);
            pumDanhMucChinhNguCanh.addSeparator();
        }
        pumDanhMucChinhNguCanh.add(mniDanhMucChinhTrongDanhMuc);
        pumDanhMucChinhNguCanh.add(mniDanhMucChinhLamMoi);

        cmpDanhMucChinhDieuKhien.addMouseListener(new MouseAdapter() {
            // Thực hiện nếu đủ điều kiện hiện bật lên
            private void maybeShowPopup(MouseEvent e) {
                if (!e.isPopupTrigger()) return;
                int dong = cmpDanhMucChinhDieuKhien.rowAtPoint(e.getPoint());
                boolean canGhi = canManageCatalog();
                if (dong >= 0 && dong < cmpDanhMucChinhDieuKhien.getRowCount()) {
                    cmpDanhMucChinhDieuKhien.setRowSelectionInterval(dong, dong);
                    String trangThai = String.valueOf(moHinhBang.getValueAt(dong, moHinhBang.getColumnCount() - 1));
                    mniDanhMucChinhKhoaMoKhoa.setText("Hoạt động".equalsIgnoreCase(trangThai) ? "Khóa mục này" : "Mở khóa mục này");
                    mniDanhMucChinhSua.setEnabled(canGhi);
                    mniDanhMucChinhKhoaMoKhoa.setEnabled(canGhi);
                } else {
                    mniDanhMucChinhKhoaMoKhoa.setText("Khóa / Mở khóa");
                    mniDanhMucChinhSua.setEnabled(false);
                    mniDanhMucChinhKhoaMoKhoa.setEnabled(false);
                }
                mniDanhMucChinhThemMoi.setEnabled(canGhi);
                pumDanhMucChinhNguCanh.show(e.getComponent(), e.getX(), e.getY());
            }
            @Override public void mousePressed(MouseEvent e) { maybeShowPopup(e); }
            @Override public void mouseReleased(MouseEvent e) { maybeShowPopup(e); }
        });
    }

    // Xử lý sự kiện in được bấm
    private void printDanhMucQuanLyBangDangChon() {
        if (!isModalDialogAllowed()) return;
        List<Object[]> cacDong = new ArrayList<>();
        int cols = moHinhBang.getColumnCount();
        for (int r = 0; r < moHinhBang.getRowCount(); r++) {
            Object[] dong = new Object[cols];
            for (int c = 0; c < cols; c++) dong[c] = moHinhBang.getValueAt(r, c);
            cacDong.add(dong);
        }
        String kw = txtDanhMucChinhTimKiem != null ? txtDanhMucChinhTimKiem.getText().trim() : "";
        new DanhMucInHopThoai(SwingUtilities.getWindowAncestor(this), chiSoHienTaiDanhMuc, DANH_MUC_CAC_TEN[chiSoHienTaiDanhMuc], kw, cacDong).setVisible(true);
    }

    // Kích hoạt tìm kiếm
    private void triggerSearch() {
        loadDanhMucQuanLyDuLieu(txtDanhMucChinhTimKiem != null ? txtDanhMucChinhTimKiem.getText().trim() : "");
    }

    // Chọn nhóm danh mục
    public void selectDanhMucQuanLyNhom(int index) {
        if (index < 0 || index >= DANH_MUC_CAC_TEN.length || dangChuyenDanhMuc) return;
        dangChuyenDanhMuc = true;
        try {
            this.chiSoHienTaiDanhMuc = index;
            if (cmpDanhMucChinhCay != null) cmpDanhMucChinhCay.setSelectedCategory(index);
            if (cmpDanhMucChinhDanhMuc != null && cmpDanhMucChinhDanhMuc.getSelectedIndex() != index) {
                cmpDanhMucChinhDanhMuc.setSelectedIndex(index);
            }
            moHinhBang.setDataVector(new Object[0][0], COT_CAC_TIEU_DE[index]);
            if (btnDanhMucChinhThem != null) {
                btnDanhMucChinhThem.setText(switch (index) {
                    case 0 -> "➕ Thêm Mã Bệnh";
                    case 1 -> "➕ Thêm Dịch Vụ";
                    case 2 -> "➕ Thêm Thuốc Mới";
                    default -> "➕ Thêm Phòng Mới";
                });
            }
            if (txtDanhMucChinhTimKiem != null) txtDanhMucChinhTimKiem.setText("");
            loadDanhMucQuanLyDuLieu("");
        } finally {
            dangChuyenDanhMuc = false;
        }
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        triggerSearch();
    }

    // Tải dữ liệu bất đồng bộ
    public void loadDanhMucQuanLyDuLieu(String keyword) {
        final long mocThoiGian = khungHienThiPhienMocThoiGian.incrementAndGet();
        tacVuDangChay.incrementAndGet();
        final int danhMuc = this.chiSoHienTaiDanhMuc;
        if (lblDanhMucChinhTrangThai != null) {
            lblDanhMucChinhTrangThai.setText("Đang tra cứu dữ liệu " + DANH_MUC_CAC_TEN[danhMuc] + "...");
        }

        if (!isDatabaseAllowed()) {
            try {
                applyRows(duLieuDichVu.getDongDanhMucTheoLoai(danhMuc, keyword, false), danhMuc);
            } finally {
                tacVuDangChay.decrementAndGet();
            }
            return;
        }

        new SwingWorker<List<Object[]>, Void>() {
            @Override protected List<Object[]> doInBackground() { return duLieuDichVu.getDongDanhMucTheoLoai(danhMuc, keyword, true); }
            @Override protected void done() {
                tacVuDangChay.decrementAndGet();
                if (mocThoiGian != khungHienThiPhienMocThoiGian.get()) return;
                try {
                    applyRows(get(), danhMuc);
                } catch (Exception ex) {
                    if (lblDanhMucChinhTrangThai != null) lblDanhMucChinhTrangThai.setText("Lỗi khi tải dữ liệu: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Áp dụng các dòng
    private void applyRows(List<Object[]> rows, int category) {
        moHinhBang.setRowCount(0);
        for (Object[] dong : rows) moHinhBang.addRow(dong);
        if (lblDanhMucChinhTrangThai != null) {
            String hauTo = canManageCatalog() ? "" : " | Chế độ chỉ xem";
            lblDanhMucChinhTrangThai.setText("Tổng số: " + rows.size() + " bản ghi | Danh mục: " + DANH_MUC_CAC_TEN[category] + hauTo);
        }
    }

    // Thêm mới hồ sơ
    public boolean addNewRecord(String... params) {
        if (!canManageCatalog()) return false;
        boolean ok = duLieuDichVu.addBanGhiDanhMuc(chiSoHienTaiDanhMuc, suDungCsdl, params);
        if (ok) refreshData();
        return ok;
    }

    // Cập nhật đang chọn trạng thái
    public boolean updateSelectedStatus(boolean active) {
        if (!canManageCatalog()) return false;
        int dongDangChon = cmpDanhMucChinhDieuKhien.getSelectedRow();
        if (dongDangChon < 0) return false;
        String ma = String.valueOf(moHinhBang.getValueAt(dongDangChon, 0));
        if (!duLieuDichVu.updateTrangThaiBanGhiDanhMuc(chiSoHienTaiDanhMuc, ma, active, suDungCsdl)) return false;
        refreshData();
        return true;
    }

    // Xử lý sự kiện thêm mới được bấm
    private void addDanhMucQuanLyMoi() {
        if (!canManageCatalog() || !isModalDialogAllowed()) return;
        switch (chiSoHienTaiDanhMuc) {
            case 0 -> {
                String maICD = JOptionPane.showInputDialog(this, "Nhập Mã ICD-10 (VD: A00):", "Thêm Mã Bệnh ICD-10", JOptionPane.PLAIN_MESSAGE);
                if (maICD != null && !maICD.isBlank()) {
                    String tenBenh = JOptionPane.showInputDialog(this, "Nhập Tên Bệnh:", "Tên Bệnh BYT", JOptionPane.PLAIN_MESSAGE);
                    if (tenBenh != null && !tenBenh.isBlank()) addNewRecord(maICD, tenBenh, "");
                }
            }
            case 1 -> {
                String maDV = JOptionPane.showInputDialog(this, "Nhập Mã Dịch Vụ:", "Thêm Dịch Vụ Kỹ Thuật", JOptionPane.PLAIN_MESSAGE);
                if (maDV != null && !maDV.isBlank()) {
                    String tenDV = JOptionPane.showInputDialog(this, "Nhập Tên Dịch Vụ:", "Tên Dịch Vụ", JOptionPane.PLAIN_MESSAGE);
                    String donGia = JOptionPane.showInputDialog(this, "Nhập Đơn Giá (VNĐ):", "100000");
                    if (tenDV != null && !tenDV.isBlank()) {
                        addNewRecord(maDV, tenDV, "DICH_VU_KY_THUAT", donGia != null ? donGia : "0", "0");
                    }
                }
            }
            case 2 -> {
                String maThuoc = JOptionPane.showInputDialog(this, "Nhập Mã Thuốc (VD: MED-01):", "Thêm Thuốc Mới", JOptionPane.PLAIN_MESSAGE);
                if (maThuoc != null && !maThuoc.isBlank()) {
                    String tenThuoc = JOptionPane.showInputDialog(this, "Nhập Tên Biệt Dược / Thuốc:", "Tên Thuốc", JOptionPane.PLAIN_MESSAGE);
                    String hoatChat = JOptionPane.showInputDialog(this, "Nhập Hoạt Chất:", "Hoạt Chất", JOptionPane.PLAIN_MESSAGE);
                    String giaBan = JOptionPane.showInputDialog(this, "Nhập Giá Bán (VNĐ):", "5000");
                    if (tenThuoc != null && !tenThuoc.isBlank()) {
                        addNewRecord(maThuoc, tenThuoc, hoatChat != null ? hoatChat : "", "", "Viên", giaBan != null ? giaBan : "0");
                    }
                }
            }
            case 3 -> {
                String maPhong = JOptionPane.showInputDialog(this, "Nhập Mã Phòng (VD: PK-301):", "Thêm Phòng Khám", JOptionPane.PLAIN_MESSAGE);
                if (maPhong != null && !maPhong.isBlank()) {
                    String tenPhong = JOptionPane.showInputDialog(this, "Nhập Tên Phòng Khám:", "Tên Phòng", JOptionPane.PLAIN_MESSAGE);
                    String viTri = JOptionPane.showInputDialog(this, "Vị trí / Tầng:", "Tầng 1");
                    if (tenPhong != null && !tenPhong.isBlank()) {
                        addNewRecord(maPhong, tenPhong, "1", viTri != null ? viTri : "Tầng 1");
                    }
                }
            }
        }
    }

    // Xử lý sự kiện sửa được bấm
    private void suaDanhMucQuanLyDangChon() {
        if (!canManageCatalog() || !isModalDialogAllowed()) return;
        int dong = cmpDanhMucChinhDieuKhien.getSelectedRow();
        if (dong < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn dòng cần sửa trên bảng.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(this, "Tính năng chỉnh sửa chi tiết đang mở cho quản trị viên.", "Cập nhật", JOptionPane.INFORMATION_MESSAGE);
    }

    // Xử lý sự kiện khóa được bấm
    private void lockDanhMucQuanLyDangChon() {
        if (!canManageCatalog() || !isModalDialogAllowed()) return;
        int dong = cmpDanhMucChinhDieuKhien.getSelectedRow();
        if (dong < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn dòng cần khóa / mở khóa.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String trangThai = String.valueOf(moHinhBang.getValueAt(dong, moHinhBang.getColumnCount() - 1));
        updateSelectedStatus(!"Hoạt động".equalsIgnoreCase(trangThai));
    }

    // Lấy bảng
    public CoKieuBang getTable() { return cmpDanhMucChinhDieuKhien; }
    // Lấy bảng mô hình dữ liệu
    public DefaultTableModel getTableModel() { return moHinhBang; }
    // Lấy hiện tại nhóm danh mục
    public String getCurrentCategory() { return DANH_MUC_CAC_TEN[chiSoHienTaiDanhMuc]; }
    // Lấy hiện tại nhóm danh mục vị trí
    public int getCurrentCategoryIndex() { return chiSoHienTaiDanhMuc; }
    // Lấy tìm kiếm ô nhập
    public JTextField getSearchField() { return txtDanhMucChinhTimKiem; }
    // Lấy nhóm danh mục switcher
    public JComboBox<String> getCategorySwitcher() { return cmpDanhMucChinhDanhMuc; }
    // Lấy nút thêm
    public JButton getBtnAdd() { return btnDanhMucChinhThem; }
    // Lấy nút sửa
    public JButton getBtnEdit() { return btnDanhMucChinhSua; }
    // Lấy nút khóa
    public JButton getBtnLock() { return btnDanhMucChinhKhoa; }
    // Lấy nút làm mới
    public JButton getBtnRefresh() { return btnDanhMucChinhLamMoi; }
    // Lấy trong flight workers số lượng
    public int getInFlightWorkersCount() { return tacVuDangChay.get(); }

    // Tìm kiếm
    public void findDanhMucQuanLyTheoTuKhoa(String text) {
        if (txtDanhMucChinhTimKiem != null) txtDanhMucChinhTimKiem.setText(text);
        loadDanhMucQuanLyDuLieu(text);
    }
}
