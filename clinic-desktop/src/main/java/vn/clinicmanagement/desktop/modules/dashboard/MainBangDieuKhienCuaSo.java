package vn.clinicmanagement.desktop.modules.dashboard;

import vn.clinicmanagement.desktop.core.components.ThanhBangNut;
import vn.clinicmanagement.desktop.core.components.TrangThaiThanhDesktop;
import vn.clinicmanagement.desktop.core.config.GiaoDienHangSo;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.core.session.PhienKhoaLopPhu;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.modules.auth.XacThucCompositionRoot;
import vn.clinicmanagement.desktop.modules.auth.DangNhapBieuMau;
import vn.clinicmanagement.desktop.core.diagnostics.DevUiInspector;
import vn.clinicmanagement.desktop.core.diagnostics.MayTinhTacVuNenChanDoanLoi;
import vn.clinicmanagement.application.auth.authenticate.AuthenticateNguoiDungCommand;
import vn.clinicmanagement.application.auth.DaHoanTatDangNhapPhien;
import java.awt.event.*;
import java.util.Set;
import java.util.Objects;
import vn.clinicmanagement.desktop.modules.billing.VienPhiHoaDonDesktop;
import vn.clinicmanagement.desktop.modules.catalog.DanhMucDesktop;
import vn.clinicmanagement.desktop.modules.doctor.BacSiTramDesktop;
import vn.clinicmanagement.desktop.modules.doctor.BacSiCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhDesktop;
import vn.clinicmanagement.desktop.modules.home.TrangChuChaoMungDesktop;
import vn.clinicmanagement.desktop.modules.paraclinical.ChanDoanHinhAnhDesktop;
import vn.clinicmanagement.desktop.modules.pharmacy.NhaThuocDispenseDesktop;
import vn.clinicmanagement.desktop.modules.reception.TiepDonDesktop;
import vn.clinicmanagement.desktop.modules.reception.TiepDonCompositionRoot;
import vn.clinicmanagement.desktop.modules.reports.PhongKhamBaoCaoDesktop;
import vn.clinicmanagement.desktop.modules.system.HeThongCauHinhDesktop;

import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;

/**
 * Màn hình Dashboard trung tâm (EHC Hospital Shell)
 * Tự động chuyển đổi giao diện chuyên biệt theo quyền:
 * - Quyền BÁC SĨ (Doctor Station): Giao diện chuyên sâu Điều Trị / Khám Bệnh theo đúng ảnh mẫu
 * - Quyền QUẢN TRỊ VIÊN (Admin): Vỏ điều phối tổng thể hệ thống (dành cho thiết kế sau)
 */
public class MainBangDieuKhienCuaSo extends JFrame {

    private final KhongGianLamViecQuanLy workspaceManager;
    private final Map<String, ThanhBangNut> ribbonButtons = new HashMap<>();
    private final boolean isDoctor;

    private final DaHoanTatDangNhapPhien loginSession;
    private final PhienVongDoiDichVu sessionLifecycle;
    private final BangDieuKhienDieuHuongChinhSach navigation;
    private final PhienKhoaLopPhu lockOverlay;
    private final Timer sessionMonitor;
    private final AWTEventListener activityMonitor;
    private final KeyEventDispatcher lockKeys;
    private SwingWorker<Boolean, Void> reauthenticationWorker;
    private boolean closing;
    private boolean closingPrompt;

    public MainBangDieuKhienCuaSo(DaHoanTatDangNhapPhien completed, Set<String> grants,
                              PhienVongDoiDichVu lifecycle) {
        this.loginSession = Objects.requireNonNull(completed, "completed");
        this.sessionLifecycle = Objects.requireNonNull(lifecycle, "lifecycle");
        var context = lifecycle.currentAuthorizationContext().orElseThrow(
                () -> new IllegalStateException("An active completed session is required."));
        if (context.employeeId() != completed.userId() || context.roleId() != completed.role().id()
                || !context.roleCode().equals(completed.role().code())
                || context.facilityId() != completed.workScope().facilityId()
                || context.departmentId() != completed.workScope().departmentId()
                || !context.sessionId().equals(completed.correlationId())) {
            throw new IllegalArgumentException("Dashboard context must match session completion.");
        }
        this.navigation = new BangDieuKhienDieuHuongChinhSach(grants);
        this.isDoctor = "DOCTOR".equals(completed.role().code());

        if (isDoctor) {
            setTitle("PHẦN MỀM QUẢN LÝ PHÒNG KHÁM JTUONGTECH - 2026.1.0");
        } else {
            setTitle("PHẦN MỀM QUẢN LÝ PHÒNG KHÁM JTUONGTECH - 2026.1.0");
        }

        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setExtendedState(Frame.MAXIMIZED_BOTH);
        setMinimumSize(new Dimension(1200, 750));
        setLocationRelativeTo(null);

        // Content pane layout
        JPanel rootPanel = new JPanel(new BorderLayout());
        setContentPane(rootPanel);

        // Khung chứa thẻ ở giữa.
        CardLayout cardLayout = new CardLayout();
        JPanel centerContainer = new JPanel(cardLayout);
        centerContainer.setBackground(Color.WHITE);
        rootPanel.add(centerContainer, BorderLayout.CENTER);

        // Khu vực dưới (các thẻ và thanh trạng thái).
        JPanel bottomContainer = new JPanel(new BorderLayout());

        JPanel tabStripPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tabStripPanel.setBackground(new Color(216, 228, 242)); // Nền xanh xám nhạt của dải tab dưới chuẩn EHC
        tabStripPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(185, 198, 214)));
        tabStripPanel.setPreferredSize(new Dimension(Integer.MAX_VALUE, 26));
        bottomContainer.add(tabStripPanel, BorderLayout.NORTH);

        TrangThaiThanhDesktop statusBar = new TrangThaiThanhDesktop();
        bottomContainer.add(statusBar, BorderLayout.SOUTH);

        rootPanel.add(bottomContainer, BorderLayout.SOUTH);

        // Khởi tạo WorkspaceManager
        this.workspaceManager = new GuardedWorkspace(centerContainer, cardLayout, tabStripPanel,
                sessionLifecycle, navigation);

        // Top Ribbon: Xây dựng menu tương ứng theo vai trò Bác sĩ hoặc Admin
        JPanel ribbonBar = isDoctor ? buildDoctorRibbonBar() : buildAdminRibbonBar();
        rootPanel.add(ribbonBar, BorderLayout.NORTH);

        // Đồng bộ Ribbon khi chuyển đổi tab
        this.workspaceManager.setOnTabActivatedListener(viewKey -> {
            for (Map.Entry<String, ThanhBangNut> entry : ribbonButtons.entrySet()) {
                entry.getValue().setSelected(entry.getKey().equalsIgnoreCase("report-mgmt".equals(viewKey)?"reports":viewKey));
            }
        });

        // 1. Mặc định mở Trang Chủ
        openGuarded("home", TrangChuChaoMungDesktop::new);

        lockOverlay = new PhienKhoaLopPhu(this::reauthenticate, () -> requestClose(false));
        setGlassPane(lockOverlay);
        lockOverlay.setVisible(false);
        sessionMonitor = new Timer(1000, e -> updateSessionLock());
        activityMonitor = event -> {
            if (!(event.getSource() instanceof Component component) || !belongsToDashboard(component)) return;
            if (sessionLifecycle.recordActivity() != PhienVongDoiDichVu.State.ACTIVE) updateSessionLock();
        };
        lockKeys = event -> {
            if (closingPrompt) return false;
            if (closing || sessionLifecycle.evaluate() != PhienVongDoiDichVu.State.ACTIVE) {
                updateSessionLock();
                return !SwingUtilities.isDescendingFrom(event.getComponent(), lockOverlay);
            }
            return false;
        };
        Toolkit.getDefaultToolkit().addAWTEventListener(activityMonitor,
                AWTEvent.KEY_EVENT_MASK | AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(lockKeys);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { requestCloseOrLogout(); }
        });
        sessionMonitor.start();
        updateSessionLock();
    }

    /**
     * Ribbon Menu dành riêng cho vai trò BÁC SĨ (Khớp 100% ảnh chụp phân hệ Bác sĩ)
     */
    private JPanel buildDoctorRibbonBar() {
        JPanel ribbon = new JPanel(new FlowLayout(FlowLayout.LEFT, 1, 1));
        ribbon.setBackground(GiaoDienHangSo.COLOR_MENU_BG);
        ribbon.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, GiaoDienHangSo.COLOR_BORDER));

        ThanhBangNut btnHome = guardedButton("Trang Chủ", "🏠", "home",
                k -> openGuarded("home", TrangChuChaoMungDesktop::new));
        ribbonButtons.put("home", btnHome);

        ThanhBangNut btnManage = guardedButton("Quản Lý", "🛡", "management", null);
        btnManage.setPopupMenu(buildManagementPopupMenu());
        ribbonButtons.put("management", btnManage);

        // Nút "Đón Tiếp" có Dropdown Menu 6 mục chuẩn theo ảnh chụp
        ThanhBangNut btnReception = guardedButton("Đón Tiếp", "📋", "reception", null);
        btnReception.setPopupMenu(buildReceptionPopupMenu());
        ribbonButtons.put("reception", btnReception);

        // Nút "Khám Bệnh" dùng chung màn hình khám bệnh đầy đủ (KhamBenhDesktop) với Admin
        ThanhBangNut btnExam = guardedButton("Khám Bệnh", "🩺", "examination",
                k -> openGuarded("examination", this::createExaminationView));
        ribbonButtons.put("examination", btnExam);

        ThanhBangNut btnSystem = guardedButton("Hệ Thống", "⚙️", "system",
                k -> openGuarded("system", HeThongCauHinhDesktop::new));
        ribbonButtons.put("system", btnSystem);

        ThanhBangNut btnCatalog = guardedButton("Danh Mục", "📑", "catalog",
                k -> openGuarded("catalog", DanhMucDesktop::new));
        ribbonButtons.put("catalog", btnCatalog);

        ThanhBangNut btnUser = guardedButton("Người Dùng", "👥", "user",
                k -> openGuarded("user", vn.clinicmanagement.desktop.modules.hr.NhanSuDesktop::new));

        ThanhBangNut btnHelp = guardedButton("Trợ Giúp", "❓", "help", k -> {
            JOptionPane.showMessageDialog(this,
                    "Hướng dẫn sử dụng bàn khám Bác sĩ JTuongTech:\n" +
                    "- Chọn bệnh nhân từ hàng đợi bên trái để nạp bệnh án\n" +
                    "- Nhấn [In], [Dịch vụ], [Thuốc/VT] để xử trí lâm sàng\n" +
                    "- Nhấn [Thanh Toán] để kiểm tra bảng kê viện phí lượt khám",
                    "Trợ Giúp Khám Bệnh", JOptionPane.INFORMATION_MESSAGE);
        });

        ThanhBangNut btnExit = guardedButton("Đăng Xuất", "❌", "exit", null);
        btnExit.setPopupMenu(buildExitPopupMenu());

        ribbon.add(btnHome);
        ribbon.add(btnReception);
        ribbon.add(btnExam);
        ribbon.add(btnSystem);
        ribbon.add(btnCatalog);
        ribbon.add(btnUser);
        ribbon.add(btnHelp);
        return buildRibbonContainer(ribbon, btnExit);
    }

    /**
     * Menu Dropdown 6 mục chuẩn dưới nút "Đón Tiếp" (Khớp 100% ảnh chụp mẫu):
     * 1. Đăng Ký Khám Bệnh
     * 2. Danh Sách Đón Tiếp
     * 3. Danh Sách Bệnh Nhân
     * 4. Màn Hình Chờ Tổng Hợp
     * 5. Kiosk Đăng Ký Khám
     * 6. Kiosk Đánh Giá Chất Lượng
     */
    private JPopupMenu buildReceptionPopupMenu() {
        JPopupMenu menu = new JPopupMenu() {
            @Override public void show(Component invoker, int x, int y) {
                if (canNavigate("reception")) super.show(invoker, x, y);
            }
        };
        menu.setBackground(Color.WHITE);
        menu.setBorder(BorderFactory.createLineBorder(new Color(145, 155, 170), 1));

        String[] items = {
                "Đăng Ký Khám Bệnh",
                "Danh Sách Đón Tiếp",
                "Danh Sách Bệnh Nhân",
                "Màn Hình Chờ Tổng Hợp"
        };

        for (String title : items) {
            JMenuItem mi = new JMenuItem(title);
            mi.setFont(vn.clinicmanagement.desktop.core.config.UngDungPhongChu.BODY);
            mi.setBackground(Color.WHITE);
            mi.setForeground(new Color(25, 30, 40));
            mi.setPreferredSize(new Dimension(195, 25));
            mi.setBorder(BorderFactory.createEmptyBorder(2, 14, 2, 8));
            mi.setCursor(new Cursor(Cursor.HAND_CURSOR));

            mi.setEnabled(canNavigate("reception"));
            mi.addActionListener(e -> {
                if (!canNavigate("reception")) return;
                switch (title) {
                    case "Đăng Ký Khám Bệnh":
                        openGuarded("reception", () -> new TiepDonDesktop(new TiepDonCompositionRoot(sessionLifecycle), sessionLifecycle));
                        break;
                    case "Danh Sách Đón Tiếp":
                        openGuarded("reception", vn.clinicmanagement.desktop.modules.reception.TiepDonDanhSachDesktop::new);
                        break;
                    case "Danh Sách Bệnh Nhân":
                        openGuarded("reception", vn.clinicmanagement.desktop.modules.reception.TiepDonDanhBaBenhNhanDesktop::new);
                        break;
                    case "Màn Hình Chờ Tổng Hợp":
                        openGuarded("reception", vn.clinicmanagement.desktop.modules.reception.TiepDonManHinhChoTongHop::new);
                        break;
                }
            });

            menu.add(mi);
        }

        return menu;
    }

    // Dựng management bật lên menu
    private JPopupMenu buildManagementPopupMenu() {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(Color.WHITE);
        menu.setBorder(BorderFactory.createLineBorder(new Color(160, 160, 155)));

        String[] items = {
                "Quản Lý Phòng Khám",
                "Quản Lý Doanh Thu",
                "Quản Lý Nhân Sự"
        };

        for (String title : items) {
            JMenuItem mi = new JMenuItem(title);
            mi.setFont(vn.clinicmanagement.desktop.core.config.UngDungPhongChu.BODY);
            mi.setBackground(Color.WHITE);
            mi.setForeground(Color.BLACK);
            mi.setBorder(BorderFactory.createEmptyBorder(5, 28, 5, 16));
            if ("Quản Lý Doanh Thu".equals(title)) {
                mi.addActionListener(e -> openGuarded("management",
                        vn.clinicmanagement.desktop.modules.billing.revenue.QuanLyDoanhThuDesktop::new));
            } else if ("Quản Lý Phòng Khám".equals(title)) {
                mi.addActionListener(e -> openGuarded("management",
                        vn.clinicmanagement.desktop.modules.billing.revenue.QuanLyPhongKhamDesktop::new));
            } else if ("Quản Lý Nhân Sự".equals(title)) {
                mi.addActionListener(e -> openGuarded("user",
                        vn.clinicmanagement.desktop.modules.hr.NhanSuDesktop::new));
            } else {
                mi.addActionListener(e -> JOptionPane.showMessageDialog(
                        this,
                        "Chức năng \"" + title + "\" đang chờ mẫu giao diện để triển khai.",
                        title,
                        JOptionPane.INFORMATION_MESSAGE));
            }
            menu.add(mi);
        }

        return menu;
    }

    /**
     * Ribbon Menu dành cho Admin / Quản trị hệ thống tổng thể (Dành để thiết kế sau)
     */
    private JPanel buildAdminRibbonBar() {
        JPanel ribbon = new JPanel(new FlowLayout(FlowLayout.LEFT, 1, 1));
        ribbon.setBackground(GiaoDienHangSo.COLOR_MENU_BG);
        ribbon.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, GiaoDienHangSo.COLOR_BORDER));

        ThanhBangNut btnHome = guardedButton("Trang Chủ", "🏠", "home",
                k -> openGuarded("home", TrangChuChaoMungDesktop::new));
        ribbonButtons.put("home", btnHome);

        ThanhBangNut btnManage = guardedButton("Quản Lý", "🛡", "management", null);
        btnManage.setPopupMenu(buildManagementPopupMenu());
        ribbonButtons.put("management", btnManage);

        ThanhBangNut btnReception = guardedButton("Đón Tiếp", "📋", "reception", null);
        btnReception.setPopupMenu(buildReceptionPopupMenu());
        ribbonButtons.put("reception", btnReception);

        ThanhBangNut btnExam = guardedButton("Khám Bệnh", "🩺", "examination",
                k -> openGuarded("examination", this::createExaminationView));
        ribbonButtons.put("examination", btnExam);

        ThanhBangNut btnBilling = guardedButton("Thu Ngân", "💳", "billing",
                k -> openGuarded("billing", () -> {
                    TiepDonCompositionRoot reception = new TiepDonCompositionRoot(sessionLifecycle);
                    return new VienPhiHoaDonDesktop(reception.getBillingServices(), sessionLifecycle,
                            reception.getBillingQueueRepository());
                }));
        ribbonButtons.put("billing", btnBilling);

        ThanhBangNut btnSpecimen = guardedButton("Lấy Mẫu Bệnh Phẩm", "🧪", "specimen",
                k -> openGuarded("specimen", () -> vn.clinicmanagement.desktop.modules.paraclinical.XetNghiemDesktop.createLive(sessionLifecycle)));
        ribbonButtons.put("specimen", btnSpecimen);

        ThanhBangNut btnLabOrders = guardedButton("Xét Nghiệm", "🔬", "lab",
                k -> openGuarded("lab", () -> vn.clinicmanagement.desktop.modules.paraclinical.XetNghiemKetQuaDesktop.createLive(sessionLifecycle)));
        ribbonButtons.put("lab", btnLabOrders);

        ThanhBangNut btnImaging = guardedButton("CĐHA & Thăm Dò", "📷", "paraclinical",
                k -> openGuarded("paraclinical", () -> new vn.clinicmanagement.desktop.modules.paraclinical.ChanDoanHinhAnhDesktop(
                        vn.clinicmanagement.desktop.modules.paraclinical.CanLamSangCompositionRoot.createProduction(sessionLifecycle))));
        ribbonButtons.put("paraclinical", btnImaging);

        ThanhBangNut btnPharmacy = guardedButton("Nhà Thuốc", "💊", "pharmacy",
                k -> openGuarded("pharmacy", NhaThuocDispenseDesktop::new));
        ribbonButtons.put("pharmacy", btnPharmacy);

        ThanhBangNut btnCabinet = guardedButton("Tủ Trực Vật Tư", "🗄", "cabinet",
                k -> openGuarded("cabinet", () -> new vn.clinicmanagement.desktop.modules.cabinet.TuTrucVatTuDesktop(sessionLifecycle)));
        ribbonButtons.put("cabinet", btnCabinet);

        ThanhBangNut btnReport = guardedButton("Báo Cáo", "📊", "reports",
                k -> openReportTickets());
        ribbonButtons.put("reports", btnReport);

        ThanhBangNut btnSystem = guardedButton("Hệ Thống", "⚙️", "system",
                k -> openGuarded("system", HeThongCauHinhDesktop::new));
        ribbonButtons.put("system", btnSystem);

        ThanhBangNut btnCatalog = guardedButton("Danh Mục", "📑", "catalog",
                k -> openGuarded("catalog", DanhMucDesktop::new));
        ribbonButtons.put("catalog", btnCatalog);

        ThanhBangNut btnUser = guardedButton("Người Dùng", "👤", "user",
                k -> openGuarded("user", vn.clinicmanagement.desktop.modules.hr.NhanSuDesktop::new));

        ThanhBangNut btnExit = guardedButton("Đăng Xuất", "🚪", "exit", null);
        btnExit.setPopupMenu(buildExitPopupMenu());

        ribbon.add(btnHome);
        ribbon.add(btnManage);
        ribbon.add(btnReception);
        ribbon.add(btnExam);
        ribbon.add(btnBilling);
        ribbon.add(btnSpecimen);
        ribbon.add(btnLabOrders);
        ribbon.add(btnImaging);
        ribbon.add(btnPharmacy);
        ribbon.add(btnCabinet);
        ribbon.add(btnReport);
        ribbon.add(btnSystem);
        ribbon.add(btnCatalog);
        ribbon.add(btnUser);
        return buildRibbonContainer(ribbon, btnExit);
    }

    // Giữ nút đăng xuất luôn hiện; các phân hệ cuộn ngang khi cửa sổ không đủ rộng.
    static JPanel buildRibbonContainer(JPanel ribbon, ThanhBangNut exitButton) {
        JPanel container = new JPanel(new BorderLayout());
        container.setBackground(GiaoDienHangSo.COLOR_MENU_BG);
        container.setBorder(ribbon.getBorder());
        ribbon.setBorder(null);

        JScrollPane modules = new JScrollPane(ribbon,
                JScrollPane.VERTICAL_SCROLLBAR_NEVER, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        modules.setBorder(null);
        modules.setViewportBorder(null);
        modules.getViewport().setBackground(GiaoDienHangSo.COLOR_MENU_BG);
        modules.getHorizontalScrollBar().setUnitIncrement(32);
        // Dành đủ chiều cao cho cả hàng nút và thanh cuộn, tránh FlowLayout xuống hàng bị cắt.
        modules.setPreferredSize(new Dimension(ribbon.getPreferredSize().width,
                ribbon.getPreferredSize().height + modules.getHorizontalScrollBar().getPreferredSize().height));
        container.add(modules, BorderLayout.CENTER);

        JPanel accountActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 1, 1));
        accountActions.setOpaque(false);
        accountActions.add(exitButton);
        exitButton.setToolTipText("Đăng xuất tài khoản hoặc thoát phần mềm");
        container.add(accountActions, BorderLayout.EAST);
        return container;
    }

    // Kiểm tra có được phép navigate
    private boolean canNavigate(String key) {
        return !closing && sessionLifecycle.evaluate() == PhienVongDoiDichVu.State.ACTIVE
                && navigation.canOpen(key);
    }

    // Định dạng bác sĩ người dùng thông tin
    static String formatDoctorUserInfo(DaHoanTatDangNhapPhien loginSession) {
        return "Bác sĩ đang khám: " + loginSession.fullName() + "\n" +
                "Cơ sở: " + vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn
                        .forFacility(loginSession.workScope().facilityId()).facilityName() + "\n" +
                "Khoa phòng: " + loginSession.workScope().departmentName() + "\n" +
                "Vai trò: " + loginSession.role().name();
    }

    // Định dạng nhân viên người dùng thông tin
    static String formatStaffUserInfo(DaHoanTatDangNhapPhien loginSession) {
        return "Thông tin người dùng: " + loginSession.fullName() + "\n" +
                "Cơ sở: " + vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn
                        .forFacility(loginSession.workScope().facilityId()).facilityName() + "\n" +
                "Khoa phòng: " + loginSession.workScope().departmentName() + "\n" +
                "Vai trò: " + loginSession.role().name();
    }

    // Đồng bộ ribbon các nút bấm cho phiên làm việc trạng thái
    static void syncRibbonButtonsForSessionState(PhienVongDoiDichVu sessionLifecycle,
                                                 BangDieuKhienDieuHuongChinhSach navigation,
                                                 Map<String, ThanhBangNut> ribbonButtons) {
        boolean active = sessionLifecycle.evaluate() == PhienVongDoiDichVu.State.ACTIVE;
        for (var entry : ribbonButtons.entrySet()) {
            String key = entry.getKey();
            entry.getValue().setEnabled("exit".equals(key) || active && navigation.canOpen(key));
        }
    }

    // Đồng bộ khóa lớp phủ cho phiên làm việc trạng thái
    static void syncLockOverlayForSessionState(PhienVongDoiDichVu.State state,
                                              PhienKhoaLopPhu lockOverlay) {
        if (state == PhienVongDoiDichVu.State.ACTIVE) {
            lockOverlay.setVisible(false);
            return;
        }
        lockOverlay.setAbsoluteExpiry(state == PhienVongDoiDichVu.State.LOCKED_ABSOLUTE);
        boolean newlyLocked = !lockOverlay.isVisible();
        lockOverlay.setVisible(true);
        if (newlyLocked) lockOverlay.focusCredentials();
    }

    // Xử lý guarded nút bấm
    private ThanhBangNut guardedButton(String title, String icon, String key,
                                        java.util.function.Consumer<String> action) {
        ThanhBangNut button = new ThanhBangNut(title, icon, key, action == null ? null : selected -> {
            if ("exit".equals(key) || canNavigate(key)) action.accept(selected);
        });
        button.setEnabled("exit".equals(key) || canNavigate(key));
        button.setVisible("exit".equals(key) || navigation.canOpen(key));
        ribbonButtons.putIfAbsent(key, button);
        return button;
    }

    // Mở báo cáo các phiếu
    private void openReportTickets() {
        openGuarded("reports", () -> vn.clinicmanagement.desktop.modules.reports.DanhSachBaoCaoDesktop.createLive(sessionLifecycle));
    }

    // Tạo khám bệnh khung hiển thị
    private KhamBenhDesktop createExaminationView() {
        return new KhamBenhDesktop(
                vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot.createProduction(sessionLifecycle),
                new TiepDonCompositionRoot(sessionLifecycle).getPrintSlipHandler(),
                vn.clinicmanagement.desktop.modules.examination.BenhAnDienTuGhepNoi.create(sessionLifecycle));
    }

    // Mở khám bệnh lượt khám
    private void openExaminationVisit(int visitId, java.time.LocalDate date, KhamBenhDesktop.MucLuotKham section) {
        if (!canNavigate("examination")) return;
        if (workspaceManager.isViewOpen("examination")) {
            workspaceManager.activateView("examination");
        } else {
            workspaceManager.openView(createExaminationView());
        }
        if (workspaceManager.getActiveView() instanceof KhamBenhDesktop examination) {
            examination.openVisit(visitId, date, section);
        }
    }

    // Mở guarded
    private void openGuarded(String key, java.util.function.Supplier<CoSoManHinhDesktop> factory) {
        if (canNavigate(key)) workspaceManager.openView(factory.get());
    }

    // Xử lý belongs đến tổng quan
    private boolean belongsToDashboard(Component component) {
        Window window = component instanceof Window w ? w : SwingUtilities.getWindowAncestor(component);
        while (window != null) {
            if (window == this) return true;
            window = window.getOwner();
        }
        return false;
    }

    // Cập nhật phiên làm việc khóa
    private void updateSessionLock() {
        if (closing) return;
        PhienVongDoiDichVu.State state = sessionLifecycle.evaluate();
        syncRibbonButtonsForSessionState(sessionLifecycle, navigation, ribbonButtons);
        if (state != PhienVongDoiDichVu.State.ACTIVE) {
            MenuSelectionManager.defaultManager().clearSelectedPath();
            // Không có màn hình nghiệp vụ lâm sàng con nào được bật; đóng hộp thoại khung trước khi chặn thao tác nhập.
            if (!closingPrompt) for (Window owned : getOwnedWindows()) if (owned.isShowing()) owned.dispose();
        }
        syncLockOverlayForSessionState(state, lockOverlay);
    }

    // Xử lý reauthenticate
    private void reauthenticate(PhienKhoaLopPhu.Credentials credentials) {
        if (closing || reauthenticationWorker != null) { credentials.clear(); return; }
        lockOverlay.setBusy(true);
        char[] secret = credentials.password();
        AuthenticateNguoiDungCommand command = new AuthenticateNguoiDungCommand(credentials.username(), secret);
        java.util.Arrays.fill(secret, '\0');
        credentials.clear();
        reauthenticationWorker = new SwingWorker<>() {
            @Override protected Boolean doInBackground() {
                var result = XacThucCompositionRoot.createHandler().handle(command);
                return sessionLifecycle.reauthenticate(result.isSuccess() ? result.valueOrThrow() : null);
            }
            @Override protected void done() {
                if (closing) return;
                try {
                    if (!get()) lockOverlay.setMessage("Không thể tiếp tục: xác thực, phạm vi hoặc nhật ký phiên chưa hợp lệ.");
                    syncRibbonButtonsForSessionState(sessionLifecycle, navigation, ribbonButtons);
                    updateSessionLock();
                } catch (InterruptedException ex) {
                    MayTinhTacVuNenChanDoanLoi.restoreInterruptStatus();
                } catch (java.util.concurrent.ExecutionException | RuntimeException ex) {
                    MayTinhTacVuNenChanDoanLoi.logDashboardReauthenticationFailure(ex);
                    lockOverlay.setMessage("Không thể xác thực lúc này. Hãy thử lại.");
                } finally {
                    reauthenticationWorker = null;
                    lockOverlay.setBusy(false);
                }
            }
        };
        reauthenticationWorker.execute();
    }

    // Tạo menu đăng xuất hoặc thoát phần mềm cho nút Đăng Xuất
    private JPopupMenu buildExitPopupMenu() {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(Color.WHITE);
        menu.setBorder(BorderFactory.createLineBorder(new Color(145, 155, 170), 1));

        JMenuItem accountInfo = new JMenuItem(
                "Đang đăng nhập: " + loginSession.fullName() + " (" + loginSession.username() + ")");
        accountInfo.setFont(vn.clinicmanagement.desktop.core.config.UngDungPhongChu.SMALL);
        accountInfo.setEnabled(false);
        accountInfo.setBackground(new Color(245, 248, 252));
        menu.add(accountInfo);
        menu.addSeparator();

        JMenuItem miLogout = new JMenuItem("Đăng Xuất (Đăng nhập lại)");
        miLogout.setFont(vn.clinicmanagement.desktop.core.config.UngDungPhongChu.BODY);
        miLogout.setBackground(Color.WHITE);
        miLogout.addActionListener(e -> requestLogout());
        menu.add(miLogout);

        JMenuItem miExit = new JMenuItem("Thoát Phần Mềm");
        miExit.setFont(vn.clinicmanagement.desktop.core.config.UngDungPhongChu.BODY);
        miExit.setForeground(new Color(180, 35, 24));
        miExit.setBackground(Color.WHITE);
        miExit.addActionListener(e -> requestClose(true));
        menu.add(miExit);

        return menu;
    }

    // Hỏi xác nhận đăng xuất và quay lại màn hình đăng nhập
    private void requestLogout() {
        if (closing) return;
        closingPrompt = true;
        int answer;
        try {
            answer = JOptionPane.showConfirmDialog(this,
                    "Bạn muốn đăng xuất khỏi tài khoản " + loginSession.fullName()
                            + " và quay lại màn hình đăng nhập?\nCác bản nháp chưa lưu sẽ bị bỏ.",
                    "Xác nhận đăng xuất", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        } finally {
            closingPrompt = false;
        }
        if (answer == JOptionPane.YES_OPTION) closeWorkspace(false);
    }

    // Hỏi chọn đăng xuất hoặc thoát phần mềm khi bấm nút đóng cửa sổ
    private void requestCloseOrLogout() {
        if (closing) return;
        closingPrompt = true;
        int choice;
        try {
            Object[] options = {"Đăng Xuất", "Thoát Phần Mềm", "Hủy"};
            choice = JOptionPane.showOptionDialog(this,
                    "Bạn muốn đăng xuất để đăng nhập tài khoản khác hay thoát hẳn phần mềm?\nCác bản nháp chưa lưu sẽ bị bỏ.",
                    "Kết Thúc Phiên Làm Việc",
                    JOptionPane.YES_NO_CANCEL_OPTION,
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    options,
                    options[0]);
        } finally {
            closingPrompt = false;
        }
        if (choice == 0) {
            closeWorkspace(false);
        } else if (choice == 1) {
            closeWorkspace(true);
        }
    }

    // Xử lý request đóng
    private void requestClose(boolean exit) {
        if (closing) return;
        closingPrompt = true;
        int answer;
        try { answer = JOptionPane.showConfirmDialog(this,
                "Đóng không gian làm việc sẽ bỏ các bản nháp chưa lưu. Tiếp tục?",
                "Xác nhận", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        } finally { closingPrompt = false; }
        if (answer == JOptionPane.YES_OPTION) closeWorkspace(exit);
    }

    // Đóng workspace
    private void closeWorkspace(boolean exit) {
        if (closing) return;
        closing = true;
        DevUiInspector.deactivate();
        sessionMonitor.stop();
        Toolkit.getDefaultToolkit().removeAWTEventListener(activityMonitor);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(lockKeys);
        sessionLifecycle.clear();
        if (reauthenticationWorker != null) reauthenticationWorker.cancel(true);
        ((GuardedWorkspace) workspaceManager).disposeViews();
        for (Window owned : getOwnedWindows()) owned.dispose();
        getContentPane().removeAll();
        setContentPane(new JPanel());
        super.dispose();
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                sessionLifecycle.awaitPendingAudits(java.time.Duration.ofSeconds(3));
                return null;
            }
            @Override protected void done() {
                if (exit) {
                    System.exit(0);
                } else {
                    DangNhapBieuMau loginForm = new DangNhapBieuMau();
                    loginForm.setVisible(true);
                    loginForm.toFront();
                    loginForm.requestFocus();
                }
            }
        }.execute();
    }

    @Override public void dispose() {
        if (sessionMonitor == null) { super.dispose(); return; }
        closeWorkspace(false);
    }

    /** Chặn các điểm mở trực tiếp và callback của thẻ còn giữ mà không thay đổi bố cục không gian làm việc. */
    static final class GuardedWorkspace extends KhongGianLamViecQuanLy {
        private final PhienVongDoiDichVu lifecycle;
        private final BangDieuKhienDieuHuongChinhSach navigation;
        private final JPanel center;
        private final JPanel tabs;
        private boolean disposed;
        GuardedWorkspace(JPanel center, CardLayout cards, JPanel tabs,
                         PhienVongDoiDichVu lifecycle, BangDieuKhienDieuHuongChinhSach navigation) {
            super(center, cards, tabs);
            this.center = center;
            this.tabs = tabs;
            this.lifecycle = lifecycle;
            this.navigation = navigation;
        }
        // Xử lý allowed
        private boolean allowed(String key) {
            return !disposed && lifecycle.evaluate() == PhienVongDoiDichVu.State.ACTIVE && navigation.canOpen(key);
        }
        private static final Set<Class<? extends CoSoManHinhDesktop>> APPROVED_VIEWS = Set.of(
                TrangChuChaoMungDesktop.class,
                TiepDonDesktop.class,
                vn.clinicmanagement.desktop.modules.reception.TiepDonDanhSachDesktop.class,
                vn.clinicmanagement.desktop.modules.reception.TiepDonDanhBaBenhNhanDesktop.class,
                vn.clinicmanagement.desktop.modules.reception.TiepDonManHinhChoTongHop.class,
                BacSiTramDesktop.class,
                KhamBenhDesktop.class,
                VienPhiHoaDonDesktop.class,
                vn.clinicmanagement.desktop.modules.billing.revenue.QuanLyDoanhThuDesktop.class,
                vn.clinicmanagement.desktop.modules.billing.revenue.QuanLyPhongKhamDesktop.class,
                PhongKhamBaoCaoDesktop.class,
                vn.clinicmanagement.desktop.modules.reports.DanhSachBaoCaoDesktop.class,
                vn.clinicmanagement.desktop.modules.reports.DanhMucMauBaoCaoDesktop.class,
                HeThongCauHinhDesktop.class,
                DanhMucDesktop.class,
                vn.clinicmanagement.desktop.modules.system.services.DanhSachDichVuKyThuatDesktop.class,
                NhaThuocDispenseDesktop.class,
                vn.clinicmanagement.desktop.modules.cabinet.TuTrucVatTuDesktop.class,
                ChanDoanHinhAnhDesktop.class,
                vn.clinicmanagement.desktop.modules.paraclinical.XetNghiemDesktop.class,
                vn.clinicmanagement.desktop.modules.paraclinical.XetNghiemKetQuaDesktop.class,
                vn.clinicmanagement.desktop.modules.hr.NhanSuDesktop.class
        );

        @Override public void openView(CoSoManHinhDesktop view) {
            if (view != null && APPROVED_VIEWS.contains(view.getClass()) && allowed(view.getViewKey())) {
                super.openView(view);
            }
        }
        @Override public void activateView(String key) {
            if (allowed(key)) super.activateView(key);
        }
        @Override public void closeView(String key) {
            if (allowed(key)) super.closeView(key);
        }
        // Xử lý dispose views
        void disposeViews() {
            disposed = true;
            for (Component component : center.getComponents()) {
                if (component instanceof CoSoManHinhDesktop view) view.onHide();
            }
            center.removeAll();
            tabs.removeAll();
        }
    }

    // Lấy workspace bộ quản lý
    public KhongGianLamViecQuanLy getWorkspaceManager() { return workspaceManager; }
}
