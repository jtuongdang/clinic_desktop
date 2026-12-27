package vn.clinicmanagement.desktop.modules.hr;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLuongRepository;
import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.desktop.modules.hr.dialogs.HoSoNhanVienBieuMau;

import vn.clinicmanagement.application.hr.handler.HoSoNhanSuHandler;
import vn.clinicmanagement.application.hr.handler.BangLuongNhanSuHandler;
import vn.clinicmanagement.application.hr.handler.QuyenVaiTroNhanSuHandler;
import vn.clinicmanagement.application.hr.handler.LichLamViecChamCongHandler;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.DepartmentOption;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.hr.components.*;
import vn.clinicmanagement.desktop.modules.hr.components.NhanSuTableUi.ViewSection;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import static vn.clinicmanagement.desktop.modules.hr.components.NhanSuTableUi.exportTableCsv;

/**
 * Màn hình Quản Lý Nhân Sự, Chấm Công & Tiền Lương (theo kiến trúc điều phối các panel con).
 */
public class NhanSuManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE_QUAN_LY = "Quản Lý Nhân Sự";
    private static final String TIEU_DE_CA_NHAN = "Cá Nhân & Chấm Công";
    private static final String TIM_KIEM_CHO_TRONG = "Tìm kiếm (Ctrl+F)";

    private final NhanSuCompositionRoot.Services cacDichVuThanhVien;
    private final boolean banThanDuyNhatCheDo;
    private final int banThanMaNhanVien;
    private ViewSection hoatDongMuc = ViewSection.ALL_EMPLOYEES;

    private NhanSuThanhCongCu cmpNhanSuChinhCongCu;
    private final NhanSuCayDanhMucKhung cmpNhanSuChinhCay;
    private final DanhSachNhanVienKhung cmpNhanSuChinhHoSo;
    private final LichLamViecVaChamCongDieuKhien bangLichChamCong;
    private KyLuongVaBangLuongKhung cmpNhanSuChinhTienLuong;

    private final JTextField txtNhanSuChinhTimKiem = new JTextField(TIM_KIEM_CHO_TRONG);
    private final JLabel lblNhanSuChinhMucTieuDe = new JLabel(ViewSection.ALL_EMPLOYEES.nhanThanhVien.toUpperCase(Locale.ROOT));
    private final JLabel lblNhanSuChinhSanSang = new JLabel("Sẵn sàng.");
    private final CardLayout bangCacThe = new CardLayout();
    private final JPanel pnlNhanSuChinhBangThe = new JPanel(bangCacThe);

    public NhanSuManHinh() {
        this(GraphicsEnvironment.isHeadless() || System.getProperty("surefire.test.class.path") != null
                ? NhanSuCompositionRoot.createDefault()
                : NhanSuCompositionRoot.createProduction());
    }

    public NhanSuManHinh(NhanSuCompositionRoot.Services rawServices) {
        this(rawServices, KhamBenhPhienNguCanh.current());
    }

    private NhanSuManHinh(NhanSuCompositionRoot.Services services, PhanQuyenNguCanh auth) {
        this(services, auth, coQuyenXemNhanSu(auth));
    }

    private NhanSuManHinh(NhanSuCompositionRoot.Services rawServices, PhanQuyenNguCanh auth, boolean xemNhanSu) {
        super("user", xemNhanSu ? TIEU_DE_QUAN_LY : TIEU_DE_CA_NHAN, "👥");
        Objects.requireNonNull(rawServices, "services");
        this.banThanDuyNhatCheDo = !xemNhanSu;
        this.banThanMaNhanVien = this.banThanDuyNhatCheDo && auth != null ? auth.idNhanVien() : 0;
        this.cacDichVuThanhVien = this.banThanDuyNhatCheDo ? wrapSelfOnlyServices(rawServices, this.banThanMaNhanVien) : rawServices;
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        this.cmpNhanSuChinhCay = new NhanSuCayDanhMucKhung(getViewTitle(), this::switchSection);

        this.cmpNhanSuChinhHoSo = new DanhSachNhanVienKhung(
                this.cacDichVuThanhVien,
                lblNhanSuChinhSanSang::setText,
                (total, active) -> {
                    cmpNhanSuChinhCay.setTotalEmployees(total);
                    cmpNhanSuChinhCay.setActiveEmployees(active);
                },
                () -> guarded("QUAN_LY_LICH_TRUC", this::openNhanSuLichLamViecNhanVienDaChon),
                (empId, checkOut) -> recordAttendanceFor(empId, checkOut),
                this::loadLaiNhanSuDanhSachNhanVien
        );

        this.bangLichChamCong = new LichLamViecVaChamCongDieuKhien(
                this.cacDichVuThanhVien.readPort(),
                cmpNhanSuChinhHoSo::getAllEmployees,
                lblNhanSuChinhSanSang::setText,
                cmpNhanSuChinhCay::setAttendanceCount,
                () -> switchSection(ViewSection.SCHEDULES)
        );

        this.cmpNhanSuChinhCongCu = new NhanSuThanhCongCu(new NhanSuThanhCongCu.Actions(
                () -> guarded("TAO", () -> cmpNhanSuChinhHoSo.openNhanSuTaoHoSoNhanVien(this::loadLaiNhanSuDanhSachNhanVien)),
                () -> guarded("SUA", cmpNhanSuChinhHoSo::editSelectedEmployee),
                () -> guarded("SUA", cmpNhanSuChinhHoSo::openNhanSuPhanCongVaiTroNhanVien),
                () -> guarded("SUA", cmpNhanSuChinhHoSo::openNhanSuDatLaiMatKhauNhanVien),
                cmpNhanSuChinhHoSo::openNhanSuMaTranPhanQuyenNhanVien,
                () -> guarded("SUA", cmpNhanSuChinhHoSo::toggleSelectedEmployeeStatus),
                () -> guarded("QUAN_LY_LICH_TRUC", this::openNhanSuLichLamViecNhanVienDaChon),
                () -> guarded("QUAN_LY_LICH_TRUC", bangLichChamCong::openNhanSuDanhMucCaTruc),
                () -> recordAttendanceFor(null, false),
                () -> recordAttendanceFor(null, true),
                () -> guarded("QUAN_LY_CHAM_CONG", bangLichChamCong::openNhanSuHopThoaiDieuChinhChamCong),
                () -> guarded("IN", () -> bangLichChamCong.printNhanSuLichLamViecVaCaTruc(hoatDongMuc == ViewSection.ATTENDANCE)),
                () -> cmpNhanSuChinhTienLuong.buildPayrollMenu(hoatDongMuc == ViewSection.PAYROLL),
                () -> guarded("XUAT_TEP", this::issueNhanSuBangDangMoCsv),
                this::switchSection,
                this::locNhanSuManHinhTheoBoLoc,
                this::xuLyNhanSuThayDoiThangNam,
                kw -> {
                    txtNhanSuChinhTimKiem.setForeground(Color.BLACK);
                    txtNhanSuChinhTimKiem.setText(kw);
                    locNhanSuManHinhTheoBoLoc();
                },
                this::loadLaiNhanSuManHinhToanBo
        ));

        var dichVuLuong = auth != null && !vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.duocPhep(
                auth, "NHAN_SU", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_LUONG)
                ? wrapSelfOnlyServices(rawServices, auth.idNhanVien()) : this.cacDichVuThanhVien;
        this.cmpNhanSuChinhTienLuong = new KyLuongVaBangLuongKhung(
                dichVuLuong.readPort(),
                this.cacDichVuThanhVien.payroll(),
                this.cacDichVuThanhVien.payrollPolicy(),
                cmpNhanSuChinhCongCu.getCboPeriod(),
                lblNhanSuChinhSanSang::setText,
                lblNhanSuChinhMucTieuDe::setText,
                cmpNhanSuChinhCay::setTotalPayrollText,
                (m, y) -> {
                    cmpNhanSuChinhCongCu.getCboMonth().setSelectedItem(m);
                    cmpNhanSuChinhCongCu.getCboYear().setSelectedItem(y);
                    xuLyNhanSuThayDoiThangNam();
                    switchSection(ViewSection.ATTENDANCE);
                }
        );

        add(cmpNhanSuChinhCongCu, BorderLayout.NORTH);

        JSplitPane splNhanSuChinhChia = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, cmpNhanSuChinhCay, buildRightTablePanel());
        splNhanSuChinhChia.setDividerLocation(245);
        splNhanSuChinhChia.setDividerSize(4);
        splNhanSuChinhChia.setBorder(null);
        add(splNhanSuChinhChia, BorderLayout.CENTER);

        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("control F"), "focus-search");
        getActionMap().put("focus-search", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                txtNhanSuChinhTimKiem.requestFocusInWindow();
                txtNhanSuChinhTimKiem.selectAll();
            }
        });

        loadLaiNhanSuManHinhToanBo();
    }

    // Lấy tbl employees
    public JTable getTblEmployees() { return cmpNhanSuChinhHoSo.getTable(); }
    // Lấy tbl schedules
    public JTable getTblSchedules() { return bangLichChamCong.getTblSchedules(); }
    // Lấy tbl chấm công
    public JTable getTblAttendance() { return bangLichChamCong.getTblAttendance(); }
    // Lấy tbl bảng lương periods
    public JTable getTblPayrollPeriods() { return cmpNhanSuChinhTienLuong.getTblPayrollPeriods(); }
    // Lấy tbl bảng lương
    public JTable getTblPayroll() { return cmpNhanSuChinhTienLuong.getTblPayroll(); }

    // Tạo nhân viên sửa khung
    public HoSoNhanVienBieuMau createEmployeeEditPanel(int employeeId) {
        return cmpNhanSuChinhHoSo.createEmployeeEditPanel(employeeId);
    }

    // Dựng bên phải bảng khung
    private JPanel buildRightTablePanel() {
        JPanel pnlNhanSuChinhPhai = new JPanel(new BorderLayout(0, 0));
        pnlNhanSuChinhPhai.setBackground(Color.WHITE);

        JPanel pnlNhanSuChinhPhiaTren = new JPanel(new BorderLayout(0, 2));
        pnlNhanSuChinhPhiaTren.setBackground(Color.WHITE);
        lblNhanSuChinhMucTieuDe.setFont(UngDungPhongChu.THAN_DAM);
        lblNhanSuChinhMucTieuDe.setForeground(new Color(10, 86, 179));
        lblNhanSuChinhMucTieuDe.setBorder(new EmptyBorder(5, 8, 4, 8));
        pnlNhanSuChinhPhiaTren.add(lblNhanSuChinhMucTieuDe, BorderLayout.NORTH);

        JPanel pnlNhanSuChinhTimKiem = new JPanel(new BorderLayout(5, 0));
        pnlNhanSuChinhTimKiem.setBackground(new Color(255, 255, 204));
        pnlNhanSuChinhTimKiem.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 215, 180), 1),
                new EmptyBorder(3, 8, 3, 8)));
        txtNhanSuChinhTimKiem.setFont(UngDungPhongChu.THAN);
        txtNhanSuChinhTimKiem.setForeground(new Color(120, 120, 120));
        txtNhanSuChinhTimKiem.setBackground(new Color(255, 255, 204));
        txtNhanSuChinhTimKiem.setBorder(null);
        txtNhanSuChinhTimKiem.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) {
                if (TIM_KIEM_CHO_TRONG.equals(txtNhanSuChinhTimKiem.getText())) {
                    txtNhanSuChinhTimKiem.setText("");
                    txtNhanSuChinhTimKiem.setForeground(Color.BLACK);
                }
            }
            @Override public void focusLost(java.awt.event.FocusEvent e) {
                if (txtNhanSuChinhTimKiem.getText().trim().isEmpty()) {
                    txtNhanSuChinhTimKiem.setText(TIM_KIEM_CHO_TRONG);
                    txtNhanSuChinhTimKiem.setForeground(new Color(120, 120, 120));
                }
            }
        });
        txtNhanSuChinhTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { locNhanSuManHinhTheoBoLoc(); }
            @Override public void removeUpdate(DocumentEvent e) { locNhanSuManHinhTheoBoLoc(); }
            @Override public void changedUpdate(DocumentEvent e) { locNhanSuManHinhTheoBoLoc(); }
        });
        pnlNhanSuChinhTimKiem.add(txtNhanSuChinhTimKiem, BorderLayout.CENTER);
        pnlNhanSuChinhTimKiem.add(new JLabel("🔍"), BorderLayout.EAST);
        pnlNhanSuChinhPhiaTren.add(pnlNhanSuChinhTimKiem, BorderLayout.SOUTH);
        pnlNhanSuChinhPhai.add(pnlNhanSuChinhPhiaTren, BorderLayout.NORTH);

        pnlNhanSuChinhBangThe.add(cmpNhanSuChinhHoSo, "EMPLOYEES");
        pnlNhanSuChinhBangThe.add(bangLichChamCong.getSchedulesView(), "SCHEDULES");
        pnlNhanSuChinhBangThe.add(bangLichChamCong.getAttendanceView(), "ATTENDANCE");
        pnlNhanSuChinhBangThe.add(cmpNhanSuChinhTienLuong, "PAYROLL");
        pnlNhanSuChinhPhai.add(pnlNhanSuChinhBangThe, BorderLayout.CENTER);

        lblNhanSuChinhSanSang.setFont(UngDungPhongChu.THAN);
        lblNhanSuChinhSanSang.setForeground(new Color(70, 85, 100));
        lblNhanSuChinhSanSang.setBorder(new EmptyBorder(4, 8, 4, 8));
        pnlNhanSuChinhPhai.add(lblNhanSuChinhSanSang, BorderLayout.SOUTH);
        return pnlNhanSuChinhPhai;
    }

    // Chuyển mục
    private void switchSection(ViewSection section) {
        hoatDongMuc = section;
        cmpNhanSuChinhCongCu.setSection(section);
        lblNhanSuChinhMucTieuDe.setText(section.nhanThanhVien.toUpperCase(Locale.ROOT));
        switch (section) {
            case ALL_EMPLOYEES, ACTIVE_EMPLOYEES, LOCKED_EMPLOYEES -> {
                bangCacThe.show(pnlNhanSuChinhBangThe, "EMPLOYEES");
                cmpNhanSuChinhHoSo.locNhanSuDanhSachNhanVien(hoatDongMuc, findNhanSuManHinhTheoTuKhoa(), selectedDept());
            }
            case SCHEDULES -> {
                bangCacThe.show(pnlNhanSuChinhBangThe, "SCHEDULES");
                bangLichChamCong.renderSchedules(cmpNhanSuChinhCongCu.selectedMonth(), cmpNhanSuChinhCongCu.selectedYear(), findNhanSuManHinhTheoTuKhoa(), selectedDept());
            }
            case ATTENDANCE -> {
                bangCacThe.show(pnlNhanSuChinhBangThe, "ATTENDANCE");
                bangLichChamCong.renderAttendance(cmpNhanSuChinhCongCu.selectedMonth(), cmpNhanSuChinhCongCu.selectedYear(), findNhanSuManHinhTheoTuKhoa(), selectedDept());
            }
            case PAYROLL -> {
                bangCacThe.show(pnlNhanSuChinhBangThe, "PAYROLL");
                cmpNhanSuChinhTienLuong.hienThiNhanSuTongQuanKyLuong(findNhanSuManHinhTheoTuKhoa());
            }
        }
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void locNhanSuManHinhTheoBoLoc() {
        String kw = findNhanSuManHinhTheoTuKhoa();
        String dept = selectedDept();
        switch (hoatDongMuc) {
            case ALL_EMPLOYEES, ACTIVE_EMPLOYEES, LOCKED_EMPLOYEES -> cmpNhanSuChinhHoSo.locNhanSuDanhSachNhanVien(hoatDongMuc, kw, dept);
            case SCHEDULES -> bangLichChamCong.renderSchedules(cmpNhanSuChinhCongCu.selectedMonth(), cmpNhanSuChinhCongCu.selectedYear(), kw, dept);
            case ATTENDANCE -> bangLichChamCong.renderAttendance(cmpNhanSuChinhCongCu.selectedMonth(), cmpNhanSuChinhCongCu.selectedYear(), kw, dept);
            case PAYROLL -> cmpNhanSuChinhTienLuong.locNhanSuKyLuongTheoBoLoc(kw);
        }
    }

    // Tìm kiếm từ khóa
    private String findNhanSuManHinhTheoTuKhoa() {
        String s = txtNhanSuChinhTimKiem.getText().trim();
        return TIM_KIEM_CHO_TRONG.equals(s) ? "" : s.toLowerCase(Locale.ROOT);
    }

    // Xử lý đang chọn khoa
    private String selectedDept() {
        return Objects.toString(cmpNhanSuChinhCongCu.getCboDeptFilter().getSelectedItem(), "Tất cả khoa");
    }

    @Override public void onShow() { loadLaiNhanSuManHinhToanBo(); }
    @Override public void refreshData() { loadLaiNhanSuManHinhToanBo(); }

    // Tải lại tất cả
    public void loadLaiNhanSuManHinhToanBo() {
        loadNhanSuDanhSachKhoaBoLoc();
        loadLaiNhanSuDanhSachNhanVien();
        xuLyNhanSuThayDoiThangNam();
        cmpNhanSuChinhTienLuong.loadNhanSuKyLuongDanhSachKyLuong(findNhanSuManHinhTheoTuKhoa());
    }

    // Tải lại employees chỉ
    private void loadLaiNhanSuDanhSachNhanVien() {
        cmpNhanSuChinhHoSo.loadNhanSuDanhSachNhanVien(hoatDongMuc, findNhanSuManHinhTheoTuKhoa(), selectedDept());
    }

    // Xử lý sự kiện tháng năm thay đổi
    private void xuLyNhanSuThayDoiThangNam() {
        int m = cmpNhanSuChinhCongCu.selectedMonth();
        int y = cmpNhanSuChinhCongCu.selectedYear();
        bangLichChamCong.loadNhanSuLichLamViecTheoThang(m, y, findNhanSuManHinhTheoTuKhoa(), selectedDept());
        bangLichChamCong.loadNhanSuBangChamCongTheoThang(m, y, findNhanSuManHinhTheoTuKhoa(), selectedDept());
    }

    // Tải departments bộ lọc
    private void loadNhanSuDanhSachKhoaBoLoc() {
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) return;
        new SwingWorker<List<DepartmentOption>, Void>() {
            @Override protected List<DepartmentOption> doInBackground() { return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HoSoNhanSuHandler(cacDichVuThanhVien.readPort())).getDanhSachKhoaPhong(auth.idCoSo()); }
            @Override protected void done() {
                try {
                    JComboBox<String> cmpNhanSuChinhDieuKhien = cmpNhanSuChinhCongCu.getCboDeptFilter();
                    String hienTai = Objects.toString(cmpNhanSuChinhDieuKhien.getSelectedItem(), "Tất cả khoa");
                    cmpNhanSuChinhDieuKhien.removeAllItems();
                    cmpNhanSuChinhDieuKhien.addItem("Tất cả khoa");
                    for (DepartmentOption d : get()) cmpNhanSuChinhDieuKhien.addItem(d.ten());
                    cmpNhanSuChinhDieuKhien.setSelectedItem(hienTai);
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Mở lịch làm việc cho đang chọn
    private void openNhanSuLichLamViecNhanVienDaChon() {
        ViewSection yeuCauMuc = hoatDongMuc;
        bangLichChamCong.openNhanSuLichTrucChinhSua(cmpNhanSuChinhHoSo.getSelectedEmployeeId(), LocalDate.now(),
                () -> isShowing() && hoatDongMuc == yeuCauMuc);
    }

    // Ghi nhận chấm công cho nhân viên (chế độ cá nhân luôn chấm công cho chính mình)
    private void recordAttendanceFor(Integer empId, boolean checkOut) {
        Integer maDich = banThanDuyNhatCheDo ? banThanMaNhanVien : empId;
        bangLichChamCong.recordAttendance(maDich, checkOut);
    }

    private static boolean coQuyenXemNhanSu(PhanQuyenNguCanh auth) {
        return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.duocPhep(
                auth, "NHAN_SU", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM);
    }

    public static String tieuDeTheoVaiTro(String roleCode) {
        return coQuyenXemNhanSu(KhamBenhPhienNguCanh.current()) ? TIEU_DE_QUAN_LY : TIEU_DE_CA_NHAN;
    }

    // Bọc cổng đọc nhân sự chỉ cho phép xem dữ liệu và tự chấm công của chính nhân viên đang đăng nhập
    private static NhanSuCompositionRoot.Services wrapSelfOnlyServices(
            NhanSuCompositionRoot.Services base, int selfEmpId) {
        var doiTuongUyQuyen = base.readPort();
        final String[] banThanMaBoChua = new String[]{null};
        var congDaBao = (INhanSuRepository) java.lang.reflect.Proxy.newProxyInstance(
                INhanSuRepository.class.getClassLoader(),
                new Class<?>[]{vn.clinicmanagement.application.hr.interfaces.INhanSuCaNhanRepository.class},
                (proxy, method, args) -> {
                    String ten = method.getName();
                    var session = KhamBenhPhienNguCanh.current();
                    if (session == null || session.idNhanVien() != selfEmpId)
                        throw new SecurityException("Phiên cá nhân không hợp lệ.");
                    if (java.util.Set.of("getDanhSachNhanVien", "getDanhSachLichLamViec", "getBangChamCongTheoThang",
                            "getDanhSachKhoaPhong", "getDanhSachPhongKham").contains(ten)
                            && (args == null || (int) args[0] != session.idCoSo()))
                        throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
                    if ("recordVaoCaHoacRaCa".equals(ten) && (args == null || (int) args[1] != session.idCoSo()))
                        throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
                    if ("hasQuyenTrenChucNang".equals(ten)) {
                        String hanhDong = args != null && args.length >= 3 ? String.valueOf(args[2]) : "";
                        return "XEM".equalsIgnoreCase(hanhDong) || "IN".equalsIgnoreCase(hanhDong)
                                || "XUAT_TEP".equalsIgnoreCase(hanhDong);
                    }
                    if ("getCaCoTheChamCong".equals(ten) && args != null && args.length >= 3) {
                        if ((int) args[1] != session.idCoSo()) throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
                        return doiTuongUyQuyen.getCaCoTheChamCong(selfEmpId, (int) args[1], (boolean) args[2]);
                    }
                    if ("recordVaoCaHoacRaCa".equals(ten) && args != null && args.length >= 4) {
                        if (args.length >= 5) doiTuongUyQuyen.recordVaoCaHoacRaCa(selfEmpId, (int) args[1],
                                (boolean) args[2], selfEmpId, (Integer) args[4]);
                        else doiTuongUyQuyen.recordVaoCaHoacRaCa(selfEmpId, (int) args[1], (boolean) args[2], selfEmpId);
                        return null;
                    }
                    if (java.util.Set.of("createLichLamViec", "createLichLamViecHangLoat", "deleteLichLamViec",
                            "adjustBanGhiChamCong", "saveCaTruc").contains(ten)) {
                        throw new SecurityException("Chế độ cá nhân không có quyền sửa lịch trực hoặc điều chỉnh giờ công.");
                    }
                    if ("getDanhSachNhanVien".equals(ten) && args != null && args.length == 1) {
                        var tatCa = doiTuongUyQuyen.getDanhSachNhanVien((int) args[0]);
                        var cuaToi = tatCa.stream().filter(e -> e.id() == selfEmpId).toList();
                        if (!cuaToi.isEmpty()) banThanMaBoChua[0] = cuaToi.get(0).maNhanVien();
                        return cuaToi;
                    }
                    if ("getChiTietHoSoNhanVien".equals(ten) && args != null && args.length == 1) {
                        int reqId = (int) args[0];
                        if (reqId != selfEmpId) return null;
                        var chiTiet = doiTuongUyQuyen.getChiTietHoSoNhanVien(selfEmpId);
                        if (chiTiet != null) banThanMaBoChua[0] = chiTiet.maNhanVien();
                        return chiTiet;
                    }
                    if ("getDanhSachLichLamViec".equals(ten) && args != null && args.length == 3) {
                        return doiTuongUyQuyen.getDanhSachLichLamViec((int) args[0], (int) args[1], (int) args[2]).stream()
                                .filter(s -> s.idNhanVien() == selfEmpId)
                                .toList();
                    }
                    if ("getBangChamCongTheoThang".equals(ten) && args != null && args.length == 3) {
                        String maCuaToi = resolveSelfCode(doiTuongUyQuyen, selfEmpId, (int) args[0], banThanMaBoChua);
                        if (maCuaToi == null) return List.of();
                        return doiTuongUyQuyen.getBangChamCongTheoThang((int) args[0], (int) args[1], (int) args[2]).stream()
                                .filter(a -> maCuaToi.equalsIgnoreCase(a.maNhanVien()))
                                .toList();
                    }
                    if ("getBangLuongTheoKy".equals(ten) && args != null && args.length == 1) {
                        String maCuaToi = resolveSelfCode(doiTuongUyQuyen, selfEmpId, session.idCoSo(), banThanMaBoChua);
                        if (maCuaToi == null) return List.of();
                        return doiTuongUyQuyen.getBangLuongTheoKy((int) args[0]).stream()
                                .filter(p -> maCuaToi.equalsIgnoreCase(p.maNhanVien()))
                                .toList();
                    }
                    if ("getTongHopCacKyLuong".equals(ten)) {
                        String maCuaToi = resolveSelfCode(doiTuongUyQuyen, selfEmpId, session.idCoSo(), banThanMaBoChua);
                        var cacTongHop = doiTuongUyQuyen.getTongHopCacKyLuong();
                        return cacTongHop.stream().map(s -> {
                            var cacDongChiTietCuaToi = maCuaToi == null ? List.<INhanSuLuongRepository.PayrollRow>of()
                                    : doiTuongUyQuyen.getBangLuongTheoKy(s.id()).stream()
                                    .filter(p -> maCuaToi.equalsIgnoreCase(p.maNhanVien())).toList();
                            java.math.BigDecimal cuaToiThucLinh = cacDongChiTietCuaToi.stream()
                                    .map(INhanSuLuongRepository.PayrollRow::luongThucLanh)
                                    .filter(Objects::nonNull)
                                    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
                            return new INhanSuLuongRepository.PayrollPeriodSummary(
                                    s.id(), s.ten(), s.thang(), s.nam(), s.ngayBatDau(), s.ngayKetThuc(),
                                    s.daChot(), cacDongChiTietCuaToi.size(), cuaToiThucLinh);
                        }).toList();
                    }
                    var current = KhamBenhPhienNguCanh.current();
                    if (current == null || current.idNhanVien() != selfEmpId)
                        throw new SecurityException("Phiên cá nhân không hợp lệ.");
                    if (java.util.Set.of("getDanhSachKhoaPhong", "getDanhSachPhongKham").contains(ten)
                            && (args == null || (int) args[0] != current.idCoSo()))
                        throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
                    if (java.util.Set.of("getDanhSachChucVu", "getDanhSachVaiTro", "getDanhSachKhoaPhong",
                            "getDanhSachCaTruc", "getDanhSachLoaiCaTruc", "getDanhSachPhongKham", "getToanBoCaTruc").contains(ten))
                        return method.invoke(doiTuongUyQuyen, args);
                    throw new SecurityException("Thao tác không thuộc phạm vi cá nhân.");
                });
        return new NhanSuCompositionRoot.Services(
                base.createEmployee(), base.assignRoles(), base.updateStatus(),
                congDaBao, null, null);
    }

    // Lấy mã nhân viên của tài khoản đang đăng nhập để lọc chấm công và tiền lương cá nhân
    private static String resolveSelfCode(INhanSuRepository delegate,
                                          int selfEmpId, int facilityId, String[] holder) {
        if (holder[0] != null && !holder[0].isBlank()) return holder[0];
        var chiTiet = delegate.getChiTietHoSoNhanVien(selfEmpId);
        if (chiTiet != null && chiTiet.maNhanVien() != null && !chiTiet.maNhanVien().isBlank()) {
            holder[0] = chiTiet.maNhanVien();
            return holder[0];
        }
        var emps = delegate.getDanhSachNhanVien(facilityId);
        for (var e : emps) {
            if (e.id() == selfEmpId) {
                holder[0] = e.maNhanVien();
                return holder[0];
            }
        }
        return null;
    }

    // Xử lý guarded
    private void guarded(String actionCode, Runnable task) {
        var auth = KhamBenhPhienNguCanh.current();
        boolean allowed;
        try {
            allowed = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.coQuyenTheoPhamVi(auth, "NHAN_SU",
                    vn.clinicmanagement.domain.common.enums.HanhDongQuyen.tuMa(actionCode));
        } catch (IllegalArgumentException ex) {
            allowed = false;
        }
        if (!allowed) {
            if (!GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(this,
                        "Tài khoản không được cấp quyền [" + actionCode + "] trên phân hệ Nhân Sự.",
                        "Không có quyền truy cập", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }
        task.run();
    }

    // Xuất đang hoạt động bảng file CSV
    private void issueNhanSuBangDangMoCsv() {
        if (hoatDongMuc == ViewSection.PAYROLL && !cmpNhanSuChinhTienLuong.ownsLoadedPayroll()) return;
        JTable tblNhanSuChinhDich = switch (hoatDongMuc) {
            case SCHEDULES -> bangLichChamCong.getTblSchedules();
            case ATTENDANCE -> bangLichChamCong.getTblAttendance();
            case PAYROLL -> cmpNhanSuChinhTienLuong.getActiveTable();
            default -> cmpNhanSuChinhHoSo.getTable();
        };
        exportTableCsv(this, tblNhanSuChinhDich, hoatDongMuc.name().toLowerCase(Locale.ROOT) + ".csv", lblNhanSuChinhSanSang::setText);
    }
}
