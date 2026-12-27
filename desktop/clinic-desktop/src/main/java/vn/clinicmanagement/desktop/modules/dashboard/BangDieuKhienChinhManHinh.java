package vn.clinicmanagement.desktop.modules.dashboard;

import vn.clinicmanagement.desktop.modules.system.dichvu.DanhSachDichVuKyThuatManHinh;

import vn.clinicmanagement.desktop.modules.hr.NhanSuManHinh;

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
import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import java.awt.event.*;
import java.util.Set;
import java.util.Objects;
import vn.clinicmanagement.desktop.modules.billing.DanhSachVienPhiManHinh;
import vn.clinicmanagement.desktop.modules.catalog.DanhMucManHinh;
import vn.clinicmanagement.desktop.modules.doctor.BacSiDieuTriManHinh;
import vn.clinicmanagement.desktop.modules.doctor.BacSiCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh;
import vn.clinicmanagement.desktop.modules.home.TrangChuChaoMungManHinh;
import vn.clinicmanagement.desktop.modules.paraclinical.ChanDoanHinhAnhVaThamDoManHinh;
import vn.clinicmanagement.desktop.modules.paraclinical.XetNghiemManHinh;
import vn.clinicmanagement.desktop.modules.paraclinical.LayMauBenhPhamManHinh;
import vn.clinicmanagement.desktop.modules.pharmacy.KhoNhaThuocManHinh;
import vn.clinicmanagement.desktop.modules.cabinet.TuTrucVatTuManHinh;
import vn.clinicmanagement.desktop.modules.cabinet.TuTrucCompositionRoot;
import vn.clinicmanagement.desktop.modules.reception.manhinh.DanhSachDonTiepManHinh;
import vn.clinicmanagement.desktop.modules.reception.manhinh.DanhSachBenhNhanManHinh;
import vn.clinicmanagement.desktop.modules.reception.manhinh.ChoTongHopManHinh;
import vn.clinicmanagement.desktop.modules.reception.manhinh.DangKyKhamBenhManHinh;
import vn.clinicmanagement.desktop.modules.reception.TiepDonCompositionRoot;
import vn.clinicmanagement.desktop.modules.reports.BaoCaoThongKeManHinh;
import vn.clinicmanagement.desktop.modules.system.QuanLyHeThongManHinh;
import vn.clinicmanagement.desktop.modules.system.HeThongCompositionRoot;

import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;

/**
 * Màn hình Dashboard trung tâm
 */
public class BangDieuKhienChinhManHinh extends JFrame {
    public static final String TIEU_DE = "PHẦN MỀM QUẢN LÝ PHÒNG KHÁM JTUONGTECH - 2026";

    private final KhongGianLamViecQuanLy boQuanLyKhongGianLamViec;
    private final Map<String, ThanhBangNut> thanhCongCuCacNutThanhVien = new HashMap<>();
    private final boolean laBacSi;

    private final DaHoanTatDangNhapPhien dangNhapPhienThanhVien;
    private final PhienVongDoiDichVu phienVongDoi;
    private final BangDieuKhienDieuHuongChinhSach dieuHuongThanhVien;
    private final PhienKhoaLopPhu cmpTrangChuBangDieuKhienChinhKhoaLopPhu;
    private final Timer phienBoGiamSat;
    private final AWTEventListener boGiamSatHoatDong;
    private final KeyEventDispatcher khoaCacKhoa;
    private SwingWorker<Boolean, Void> xacThucLaiTacVuNen;
    private boolean dangDong;
    private boolean chotLoiNhac;

    public BangDieuKhienChinhManHinh(DaHoanTatDangNhapPhien completed, Set<String> grants,
                              PhienVongDoiDichVu lifecycle) {
        this.dangNhapPhienThanhVien = Objects.requireNonNull(completed, "completed");
        this.phienVongDoi = Objects.requireNonNull(lifecycle, "lifecycle");
        var nguCanh = lifecycle.currentAuthorizationContext().orElseThrow(
                () -> new IllegalStateException("An active completed session is required."));
        if (nguCanh.idNhanVien() != completed.idNguoiDung() || nguCanh.idVaiTro() != completed.vaiTro().id()
                || !nguCanh.maVaiTro().equals(completed.vaiTro().ma())
                || nguCanh.idCoSo() != completed.phamViLamViec().idCoSo()
                || nguCanh.idKhoa() != completed.phamViLamViec().idKhoa()
                || !nguCanh.idPhien().equals(completed.maTuongQuan())) {
            throw new IllegalArgumentException("Dashboard context must match session completion.");
        }
        this.dieuHuongThanhVien = new BangDieuKhienDieuHuongChinhSach(grants);
        this.laBacSi = "DOCTOR".equals(completed.vaiTro().ma());

        if (laBacSi) {
            setTitle(TIEU_DE);
        } else {
            setTitle(TIEU_DE);
        }

        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setExtendedState(Frame.MAXIMIZED_BOTH);
        setMinimumSize(new Dimension(1200, 750));
        setLocationRelativeTo(null);

        // Content pane layout
        JPanel pnlTrangChuBangDieuKhienChinhGoc = new JPanel(new BorderLayout());
        setContentPane(pnlTrangChuBangDieuKhienChinhGoc);

        // Khung chứa thẻ ở giữa.
        CardLayout theBoCuc = new CardLayout();
        JPanel pnlTrangChuBangDieuKhienChinhGiua2 = new JPanel(theBoCuc);
        pnlTrangChuBangDieuKhienChinhGiua2.setBackground(Color.WHITE);
        pnlTrangChuBangDieuKhienChinhGoc.add(pnlTrangChuBangDieuKhienChinhGiua2, BorderLayout.CENTER);

        // Khu vực dưới (các thẻ và thanh trạng thái).
        JPanel pnlTrangChuBangDieuKhienChinhDuoi = new JPanel(new BorderLayout());

        JPanel pnlTrangChuBangDieuKhienChinhTheCatBo = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pnlTrangChuBangDieuKhienChinhTheCatBo.setBackground(new Color(216, 228, 242)); // Nền xanh xám nhạt của dải tab dưới chuẩn EHC
        pnlTrangChuBangDieuKhienChinhTheCatBo.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(185, 198, 214)));
        pnlTrangChuBangDieuKhienChinhTheCatBo.setPreferredSize(new Dimension(Integer.MAX_VALUE, 26));
        pnlTrangChuBangDieuKhienChinhDuoi.add(pnlTrangChuBangDieuKhienChinhTheCatBo, BorderLayout.NORTH);

        TrangThaiThanhDesktop cmpTrangChuBangDieuKhienChinhTrangThai = new TrangThaiThanhDesktop();
        pnlTrangChuBangDieuKhienChinhDuoi.add(cmpTrangChuBangDieuKhienChinhTrangThai, BorderLayout.SOUTH);

        pnlTrangChuBangDieuKhienChinhGoc.add(pnlTrangChuBangDieuKhienChinhDuoi, BorderLayout.SOUTH);

        // Khởi tạo WorkspaceManager
        this.boQuanLyKhongGianLamViec = new GuardedWorkspace(pnlTrangChuBangDieuKhienChinhGiua2, theBoCuc, pnlTrangChuBangDieuKhienChinhTheCatBo,
                phienVongDoi, dieuHuongThanhVien);

        // Top Ribbon: Xây dựng menu tương ứng theo vai trò Bác sĩ hoặc Admin
        JPanel pnlTrangChuBangDieuKhienChinhCongCu3 = laBacSi ? buildDoctorRibbonBar() : buildAdminRibbonBar();
        pnlTrangChuBangDieuKhienChinhGoc.add(pnlTrangChuBangDieuKhienChinhCongCu3, BorderLayout.NORTH);

        // Đồng bộ Ribbon khi chuyển đổi tab
        this.boQuanLyKhongGianLamViec.setOnTabActivatedListener(viewKey -> {
            for (Map.Entry<String, ThanhBangNut> banGhi : thanhCongCuCacNutThanhVien.entrySet()) {
                banGhi.getValue().setSelected(banGhi.getKey().equalsIgnoreCase("report-mgmt".equals(viewKey)?"reports":viewKey));
            }
        });

        // 1. Mặc định mở Trang Chủ
        openBangDieuKhienMucTheoQuyen("HOME", TrangChuChaoMungManHinh::new);

        cmpTrangChuBangDieuKhienChinhKhoaLopPhu = new PhienKhoaLopPhu(this::reauthenticate, () -> requestClose(false));
        setGlassPane(cmpTrangChuBangDieuKhienChinhKhoaLopPhu);
        cmpTrangChuBangDieuKhienChinhKhoaLopPhu.setVisible(false);
        phienBoGiamSat = new Timer(1000, e -> updateSessionLock());
        boGiamSatHoatDong = event -> {
            if (!(event.getSource() instanceof Component thanhPhan) || !belongsToDashboard(thanhPhan)) return;
            if (phienVongDoi.recordActivity() != PhienVongDoiDichVu.State.ACTIVE) updateSessionLock();
        };
        khoaCacKhoa = event -> {
            if (chotLoiNhac) return false;
            if (dangDong || phienVongDoi.evaluate() != PhienVongDoiDichVu.State.ACTIVE) {
                updateSessionLock();
                return !SwingUtilities.isDescendingFrom(event.getComponent(), cmpTrangChuBangDieuKhienChinhKhoaLopPhu);
            }
            return false;
        };
        Toolkit.getDefaultToolkit().addAWTEventListener(boGiamSatHoatDong,
                AWTEvent.KEY_EVENT_MASK | AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(khoaCacKhoa);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { requestCloseOrLogout(); }
        });
        phienBoGiamSat.start();
        updateSessionLock();
    }

    /**
     * Ribbon Menu dành riêng cho vai trò BÁC SĨ (Khớp 100% ảnh chụp phân hệ Bác sĩ)
     */
    private JPanel buildDoctorRibbonBar() {
        JPanel pnlTrangChuBangDieuKhienChinhCongCu2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 1, 1));
        pnlTrangChuBangDieuKhienChinhCongCu2.setBackground(GiaoDienHangSo.MAU_TRINH_DON_MAU_NEN);
        pnlTrangChuBangDieuKhienChinhCongCu2.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, GiaoDienHangSo.MAU_VIEN_THANH_VIEN));

        ThanhBangNut cmpTrangChuBangDieuKhienChinhTrangChu2 = guardedButton("Trang Chủ", "🏠", "home",
                k -> openBangDieuKhienMucTheoQuyen("HOME", TrangChuChaoMungManHinh::new));
        thanhCongCuCacNutThanhVien.put("home", cmpTrangChuBangDieuKhienChinhTrangChu2);

        ThanhBangNut cmpTrangChuBangDieuKhienChinhQuanLy2 = guardedButton("Quản Lý", "🛡", "management", null);
        cmpTrangChuBangDieuKhienChinhQuanLy2.setPopupMenu(buildManagementPopupMenu());
        thanhCongCuCacNutThanhVien.put("management", cmpTrangChuBangDieuKhienChinhQuanLy2);

        // Nút "Đón Tiếp" có Dropdown Menu 6 mục chuẩn theo ảnh chụp
        ThanhBangNut cmpTrangChuBangDieuKhienChinhTiepDon2 = guardedButton("Đón Tiếp", "📋", "reception", null);
        cmpTrangChuBangDieuKhienChinhTiepDon2.setPopupMenu(buildReceptionPopupMenu());
        thanhCongCuCacNutThanhVien.put("reception", cmpTrangChuBangDieuKhienChinhTiepDon2);

        // Nút "Khám Bệnh" dùng chung màn hình khám bệnh đầy đủ (KhamBenhManHinh) với Admin
        ThanhBangNut cmpTrangChuBangDieuKhienChinhKham2 = guardedButton(KhamBenhManHinh.TIEU_DE, "🩺", "examination",
                k -> openBangDieuKhienMucTheoQuyen("examination", this::createExaminationView));
        thanhCongCuCacNutThanhVien.put("examination", cmpTrangChuBangDieuKhienChinhKham2);

        ThanhBangNut cmpTrangChuBangDieuKhienChinhHeThong2 = guardedButton(QuanLyHeThongManHinh.TIEU_DE, "⚙️", "system",
                k -> openBangDieuKhienMucTheoQuyen("system", () -> new QuanLyHeThongManHinh(HeThongCompositionRoot.createDefault())));
        thanhCongCuCacNutThanhVien.put("system", cmpTrangChuBangDieuKhienChinhHeThong2);

        ThanhBangNut cmpTrangChuBangDieuKhienChinhDanhMuc = guardedButton(DanhMucManHinh.TIEU_DE, "📑", "catalog",
                k -> openBangDieuKhienMucTheoQuyen("catalog", DanhMucManHinh::new));
        thanhCongCuCacNutThanhVien.put("catalog", cmpTrangChuBangDieuKhienChinhDanhMuc);

        ThanhBangNut cmpTrangChuBangDieuKhienChinhNguoiDung2 = guardedButton(NhanSuManHinh.tieuDeTheoVaiTro(dangNhapPhienThanhVien.vaiTro().ma()), "👥", "user",
                k -> openBangDieuKhienMucTheoQuyen("user", NhanSuManHinh::new));

        ThanhBangNut cmpTrangChuBangDieuKhienChinhTroGiup = guardedButton("Trợ Giúp", "❓", "help", k -> {
            JOptionPane.showMessageDialog(this,
                    "Hướng dẫn sử dụng bàn khám Bác sĩ JTuongTech:\n" +
                    "- Chọn bệnh nhân từ hàng đợi bên trái để nạp bệnh án\n" +
                    "- Nhấn [In], [Dịch vụ], [Thuốc/VT] để xử trí lâm sàng\n" +
                    "- Nhấn [Thanh Toán] để kiểm tra bảng kê viện phí lượt khám",
                    "Trợ Giúp Khám Bệnh", JOptionPane.INFORMATION_MESSAGE);
        });

        ThanhBangNut cmpTrangChuBangDieuKhienChinhThoat = guardedButton("Đăng Xuất", "❌", "exit", null);
        cmpTrangChuBangDieuKhienChinhThoat.setPopupMenu(buildExitPopupMenu());

        pnlTrangChuBangDieuKhienChinhCongCu2.add(cmpTrangChuBangDieuKhienChinhTrangChu2);
        pnlTrangChuBangDieuKhienChinhCongCu2.add(cmpTrangChuBangDieuKhienChinhTiepDon2);
        pnlTrangChuBangDieuKhienChinhCongCu2.add(cmpTrangChuBangDieuKhienChinhKham2);
        pnlTrangChuBangDieuKhienChinhCongCu2.add(cmpTrangChuBangDieuKhienChinhHeThong2);
        pnlTrangChuBangDieuKhienChinhCongCu2.add(cmpTrangChuBangDieuKhienChinhDanhMuc);
        pnlTrangChuBangDieuKhienChinhCongCu2.add(cmpTrangChuBangDieuKhienChinhNguoiDung2);
        pnlTrangChuBangDieuKhienChinhCongCu2.add(cmpTrangChuBangDieuKhienChinhTroGiup);
        return buildRibbonContainer(pnlTrangChuBangDieuKhienChinhCongCu2, cmpTrangChuBangDieuKhienChinhThoat);
    }

    /** Các màn hình trong menu Đón Tiếp. */
    private JPopupMenu buildReceptionPopupMenu() {
        JPopupMenu pumTrangChuBangDieuKhienChinhTrinhDon = new JPopupMenu() {
            @Override public void show(Component invoker, int x, int y) {
                if (canNavigate("reception")) super.show(invoker, x, y);
            }
        };
        pumTrangChuBangDieuKhienChinhTrinhDon.setBackground(Color.WHITE);
        pumTrangChuBangDieuKhienChinhTrinhDon.setBorder(BorderFactory.createLineBorder(new Color(145, 155, 170), 1));

        String[] cacPhanTu = {
                DangKyKhamBenhManHinh.TIEU_DE,
                DanhSachDonTiepManHinh.TIEU_DE,
                DanhSachBenhNhanManHinh.TIEU_DE,
                ChoTongHopManHinh.TIEU_DE
        };

        for (String tieuDe : cacPhanTu) {
            JMenuItem mniTrangChuBangDieuKhienChinhMucTrinhDon2 = new JMenuItem(tieuDe);
            mniTrangChuBangDieuKhienChinhMucTrinhDon2.setFont(vn.clinicmanagement.desktop.core.config.UngDungPhongChu.THAN);
            mniTrangChuBangDieuKhienChinhMucTrinhDon2.setBackground(Color.WHITE);
            mniTrangChuBangDieuKhienChinhMucTrinhDon2.setForeground(new Color(25, 30, 40));
            mniTrangChuBangDieuKhienChinhMucTrinhDon2.setPreferredSize(new Dimension(195, 25));
            mniTrangChuBangDieuKhienChinhMucTrinhDon2.setBorder(BorderFactory.createEmptyBorder(2, 14, 2, 8));
            mniTrangChuBangDieuKhienChinhMucTrinhDon2.setCursor(new Cursor(Cursor.HAND_CURSOR));

            mniTrangChuBangDieuKhienChinhMucTrinhDon2.setEnabled(canNavigate("reception"));
            mniTrangChuBangDieuKhienChinhMucTrinhDon2.addActionListener(e -> {
                if (!canNavigate("reception")) return;
                switch (tieuDe) {
                    case DangKyKhamBenhManHinh.TIEU_DE:
                        openBangDieuKhienMucTheoQuyen("reception", () -> new DangKyKhamBenhManHinh(new TiepDonCompositionRoot(phienVongDoi), phienVongDoi));
                        break;
                    case DanhSachDonTiepManHinh.TIEU_DE:
                        openBangDieuKhienMucTheoQuyen("reception-list", DanhSachDonTiepManHinh::new);
                        break;
                    case DanhSachBenhNhanManHinh.TIEU_DE:
                        openBangDieuKhienMucTheoQuyen("reception-patients", DanhSachBenhNhanManHinh::new);
                        break;
                    case ChoTongHopManHinh.TIEU_DE:
                        openBangDieuKhienMucTheoQuyen("reception-waiting-board", ChoTongHopManHinh::new);
                        break;
                }
            });

            pumTrangChuBangDieuKhienChinhTrinhDon.add(mniTrangChuBangDieuKhienChinhMucTrinhDon2);
        }

        return pumTrangChuBangDieuKhienChinhTrinhDon;
    }

    // Dựng management bật lên menu
    private JPopupMenu buildManagementPopupMenu() {
        JPopupMenu pumTrangChuBangDieuKhienChinhTrinhDon2 = new JPopupMenu();
        pumTrangChuBangDieuKhienChinhTrinhDon2.setBackground(Color.WHITE);
        pumTrangChuBangDieuKhienChinhTrinhDon2.setBorder(BorderFactory.createLineBorder(new Color(160, 160, 155)));

        String[] cacPhanTu = {
                "Quản Lý Phòng Khám",
                "Quản Lý Doanh Thu",
                NhanSuManHinh.TIEU_DE_QUAN_LY
        };

        for (String tieuDe : cacPhanTu) {
            JMenuItem mniTrangChuBangDieuKhienChinhMucTrinhDon = new JMenuItem(tieuDe);
            mniTrangChuBangDieuKhienChinhMucTrinhDon.setFont(vn.clinicmanagement.desktop.core.config.UngDungPhongChu.THAN);
            mniTrangChuBangDieuKhienChinhMucTrinhDon.setBackground(Color.WHITE);
            mniTrangChuBangDieuKhienChinhMucTrinhDon.setForeground(Color.BLACK);
            mniTrangChuBangDieuKhienChinhMucTrinhDon.setBorder(BorderFactory.createEmptyBorder(5, 28, 5, 16));
            if ("Quản Lý Doanh Thu".equals(tieuDe)) {
                mniTrangChuBangDieuKhienChinhMucTrinhDon.addActionListener(e -> openBangDieuKhienMucTheoQuyen("revenue-management",
                        vn.clinicmanagement.desktop.modules.billing.doanhthu.QuanLyDoanhThuManHinh::new));
            } else if ("Quản Lý Phòng Khám".equals(tieuDe)) {
                mniTrangChuBangDieuKhienChinhMucTrinhDon.addActionListener(e -> openBangDieuKhienMucTheoQuyen("clinic-management",
                        vn.clinicmanagement.desktop.modules.billing.doanhthu.QuanLyPhongKhamManHinh::new));
            } else if (NhanSuManHinh.TIEU_DE_QUAN_LY.equals(tieuDe)) {
                mniTrangChuBangDieuKhienChinhMucTrinhDon.addActionListener(e -> openBangDieuKhienMucTheoQuyen("user",
                        NhanSuManHinh::new));
            } else {
                mniTrangChuBangDieuKhienChinhMucTrinhDon.addActionListener(e -> JOptionPane.showMessageDialog(
                        this,
                        "Chức năng \"" + tieuDe + "\" đang chờ mẫu giao diện để triển khai.",
                        tieuDe,
                        JOptionPane.INFORMATION_MESSAGE));
            }
            pumTrangChuBangDieuKhienChinhTrinhDon2.add(mniTrangChuBangDieuKhienChinhMucTrinhDon);
        }

        return pumTrangChuBangDieuKhienChinhTrinhDon2;
    }

    /**
     * Ribbon Menu dành cho Admin / Quản trị hệ thống tổng thể
     */
    private JPanel buildAdminRibbonBar() {
        JPanel pnlTrangChuBangDieuKhienChinhCongCu = new JPanel(new FlowLayout(FlowLayout.LEFT, 1, 1));
        pnlTrangChuBangDieuKhienChinhCongCu.setBackground(GiaoDienHangSo.MAU_TRINH_DON_MAU_NEN);
        pnlTrangChuBangDieuKhienChinhCongCu.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, GiaoDienHangSo.MAU_VIEN_THANH_VIEN));

        ThanhBangNut cmpTrangChuBangDieuKhienChinhTrangChu = guardedButton("Trang Chủ", "🏠", "home",
                k -> openBangDieuKhienMucTheoQuyen("HOME", TrangChuChaoMungManHinh::new));
        thanhCongCuCacNutThanhVien.put("home", cmpTrangChuBangDieuKhienChinhTrangChu);

        ThanhBangNut cmpTrangChuBangDieuKhienChinhQuanLy = guardedButton("Quản Lý", "🛡", "management", null);
        cmpTrangChuBangDieuKhienChinhQuanLy.setPopupMenu(buildManagementPopupMenu());
        thanhCongCuCacNutThanhVien.put("management", cmpTrangChuBangDieuKhienChinhQuanLy);

        ThanhBangNut cmpTrangChuBangDieuKhienChinhTiepDon = guardedButton("Đón Tiếp", "📋", "reception", null);
        cmpTrangChuBangDieuKhienChinhTiepDon.setPopupMenu(buildReceptionPopupMenu());
        thanhCongCuCacNutThanhVien.put("reception", cmpTrangChuBangDieuKhienChinhTiepDon);

        ThanhBangNut cmpTrangChuBangDieuKhienChinhKham = guardedButton(KhamBenhManHinh.TIEU_DE, "🩺", "examination",
                k -> openBangDieuKhienMucTheoQuyen("examination", this::createExaminationView));
        thanhCongCuCacNutThanhVien.put("examination", cmpTrangChuBangDieuKhienChinhKham);

        ThanhBangNut cmpTrangChuBangDieuKhienChinhVienPhi = guardedButton("Thu Ngân", "💳", "billing",
                k -> openBangDieuKhienMucTheoQuyen("billing", () -> {
                    TiepDonCompositionRoot tiepDon = new TiepDonCompositionRoot(phienVongDoi);
                    return new DanhSachVienPhiManHinh(tiepDon.getBillingServices(), phienVongDoi,
                            tiepDon.getBillingQueueRepository());
                }));
        thanhCongCuCacNutThanhVien.put("billing", cmpTrangChuBangDieuKhienChinhVienPhi);

        ThanhBangNut cmpTrangChuBangDieuKhienChinhBenhPham = guardedButton(LayMauBenhPhamManHinh.TIEU_DE, "🧪", "specimen",
                k -> openBangDieuKhienMucTheoQuyen("specimen", () -> LayMauBenhPhamManHinh.createLive(phienVongDoi)));
        thanhCongCuCacNutThanhVien.put("specimen", cmpTrangChuBangDieuKhienChinhBenhPham);

        ThanhBangNut cmpTrangChuBangDieuKhienChinhXetNghiemChiDinh = guardedButton(XetNghiemManHinh.TIEU_DE, "🔬", "lab",
                k -> openBangDieuKhienMucTheoQuyen("lab", () -> XetNghiemManHinh.createLive(phienVongDoi)));
        thanhCongCuCacNutThanhVien.put("lab", cmpTrangChuBangDieuKhienChinhXetNghiemChiDinh);

        ThanhBangNut cmpTrangChuBangDieuKhienChinhHinhAnh = guardedButton(ChanDoanHinhAnhVaThamDoManHinh.TIEU_DE, "📷", "paraclinical",
                k -> openBangDieuKhienMucTheoQuyen("paraclinical", () -> new ChanDoanHinhAnhVaThamDoManHinh(
                        vn.clinicmanagement.desktop.modules.paraclinical.CanLamSangCompositionRoot.createProduction(phienVongDoi))));
        thanhCongCuCacNutThanhVien.put("paraclinical", cmpTrangChuBangDieuKhienChinhHinhAnh);

        ThanhBangNut cmpTrangChuBangDieuKhienChinhNhaThuoc = guardedButton(KhoNhaThuocManHinh.TIEU_DE, "💊", "pharmacy",
                k -> openBangDieuKhienMucTheoQuyen("pharmacy", KhoNhaThuocManHinh::new));
        thanhCongCuCacNutThanhVien.put("pharmacy", cmpTrangChuBangDieuKhienChinhNhaThuoc);

        ThanhBangNut cmpTrangChuBangDieuKhienChinhTuTruc = guardedButton(TuTrucVatTuManHinh.TIEU_DE, "🗄", "cabinet",
                k -> openBangDieuKhienMucTheoQuyen("cabinet", () -> new TuTrucVatTuManHinh(TuTrucCompositionRoot.createProduction(phienVongDoi))));
        thanhCongCuCacNutThanhVien.put("cabinet", cmpTrangChuBangDieuKhienChinhTuTruc);

        ThanhBangNut cmpTrangChuBangDieuKhienChinhBaoCao = guardedButton("Báo Cáo", "📊", "reports",
                k -> openBangDieuKhienBaoCaoPhieu());
        thanhCongCuCacNutThanhVien.put("reports", cmpTrangChuBangDieuKhienChinhBaoCao);

        ThanhBangNut cmpTrangChuBangDieuKhienChinhHeThong = guardedButton(QuanLyHeThongManHinh.TIEU_DE, "⚙️", "system",
                k -> openBangDieuKhienMucTheoQuyen("system", () -> new QuanLyHeThongManHinh(HeThongCompositionRoot.createDefault())));
        thanhCongCuCacNutThanhVien.put("system", cmpTrangChuBangDieuKhienChinhHeThong);

        ThanhBangNut cmpTrangChuBangDieuKhienChinhDanhMuc2 = guardedButton(DanhMucManHinh.TIEU_DE, "📑", "catalog",
                k -> openBangDieuKhienMucTheoQuyen("catalog", DanhMucManHinh::new));
        thanhCongCuCacNutThanhVien.put("catalog", cmpTrangChuBangDieuKhienChinhDanhMuc2);

        ThanhBangNut cmpTrangChuBangDieuKhienChinhNguoiDung = guardedButton(NhanSuManHinh.tieuDeTheoVaiTro(dangNhapPhienThanhVien.vaiTro().ma()), "👤", "user",
                k -> openBangDieuKhienMucTheoQuyen("user", NhanSuManHinh::new));

        ThanhBangNut cmpTrangChuBangDieuKhienChinhThoat2 = guardedButton("Đăng Xuất", "🚪", "exit", null);
        cmpTrangChuBangDieuKhienChinhThoat2.setPopupMenu(buildExitPopupMenu());

        pnlTrangChuBangDieuKhienChinhCongCu.add(cmpTrangChuBangDieuKhienChinhTrangChu);
        pnlTrangChuBangDieuKhienChinhCongCu.add(cmpTrangChuBangDieuKhienChinhQuanLy);
        pnlTrangChuBangDieuKhienChinhCongCu.add(cmpTrangChuBangDieuKhienChinhTiepDon);
        pnlTrangChuBangDieuKhienChinhCongCu.add(cmpTrangChuBangDieuKhienChinhKham);
        pnlTrangChuBangDieuKhienChinhCongCu.add(cmpTrangChuBangDieuKhienChinhVienPhi);
        pnlTrangChuBangDieuKhienChinhCongCu.add(cmpTrangChuBangDieuKhienChinhBenhPham);
        pnlTrangChuBangDieuKhienChinhCongCu.add(cmpTrangChuBangDieuKhienChinhXetNghiemChiDinh);
        pnlTrangChuBangDieuKhienChinhCongCu.add(cmpTrangChuBangDieuKhienChinhHinhAnh);
        pnlTrangChuBangDieuKhienChinhCongCu.add(cmpTrangChuBangDieuKhienChinhNhaThuoc);
        pnlTrangChuBangDieuKhienChinhCongCu.add(cmpTrangChuBangDieuKhienChinhTuTruc);
        pnlTrangChuBangDieuKhienChinhCongCu.add(cmpTrangChuBangDieuKhienChinhBaoCao);
        pnlTrangChuBangDieuKhienChinhCongCu.add(cmpTrangChuBangDieuKhienChinhHeThong);
        pnlTrangChuBangDieuKhienChinhCongCu.add(cmpTrangChuBangDieuKhienChinhDanhMuc2);
        pnlTrangChuBangDieuKhienChinhCongCu.add(cmpTrangChuBangDieuKhienChinhNguoiDung);
        return buildRibbonContainer(pnlTrangChuBangDieuKhienChinhCongCu, cmpTrangChuBangDieuKhienChinhThoat2);
    }

    // Giữ nút đăng xuất luôn hiện; các phân hệ cuộn ngang khi cửa sổ không đủ rộng.
    static JPanel buildRibbonContainer(JPanel pnlTrangChuBangDieuKhienChinhThanhDieuKhien, ThanhBangNut cmpTrangChuBangDieuKhienChinhThoatNut) {
        JPanel pnlTrangChuBangDieuKhienChinhNoiDung = new JPanel(new BorderLayout());
        pnlTrangChuBangDieuKhienChinhNoiDung.setBackground(GiaoDienHangSo.MAU_TRINH_DON_MAU_NEN);
        pnlTrangChuBangDieuKhienChinhNoiDung.setBorder(pnlTrangChuBangDieuKhienChinhThanhDieuKhien.getBorder());
        pnlTrangChuBangDieuKhienChinhThanhDieuKhien.setBorder(null);

        JScrollPane scrTrangChuBangDieuKhienChinhPhanHe = new JScrollPane(pnlTrangChuBangDieuKhienChinhThanhDieuKhien,
                JScrollPane.VERTICAL_SCROLLBAR_NEVER, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrTrangChuBangDieuKhienChinhPhanHe.setBorder(null);
        scrTrangChuBangDieuKhienChinhPhanHe.setViewportBorder(null);
        scrTrangChuBangDieuKhienChinhPhanHe.getViewport().setBackground(GiaoDienHangSo.MAU_TRINH_DON_MAU_NEN);
        scrTrangChuBangDieuKhienChinhPhanHe.getHorizontalScrollBar().setUnitIncrement(32);
        // Dành đủ chiều cao cho cả hàng nút và thanh cuộn, tránh FlowLayout xuống hàng bị cắt.
        scrTrangChuBangDieuKhienChinhPhanHe.setPreferredSize(new Dimension(pnlTrangChuBangDieuKhienChinhThanhDieuKhien.getPreferredSize().width,
                pnlTrangChuBangDieuKhienChinhThanhDieuKhien.getPreferredSize().height + scrTrangChuBangDieuKhienChinhPhanHe.getHorizontalScrollBar().getPreferredSize().height));
        pnlTrangChuBangDieuKhienChinhNoiDung.add(scrTrangChuBangDieuKhienChinhPhanHe, BorderLayout.CENTER);

        JPanel pnlTrangChuBangDieuKhienChinhTaiKhoanHanhDong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 1, 1));
        pnlTrangChuBangDieuKhienChinhTaiKhoanHanhDong.setOpaque(false);
        pnlTrangChuBangDieuKhienChinhTaiKhoanHanhDong.add(cmpTrangChuBangDieuKhienChinhThoatNut);
        cmpTrangChuBangDieuKhienChinhThoatNut.setToolTipText("Đăng xuất tài khoản hoặc thoát phần mềm");
        pnlTrangChuBangDieuKhienChinhNoiDung.add(pnlTrangChuBangDieuKhienChinhTaiKhoanHanhDong, BorderLayout.EAST);
        return pnlTrangChuBangDieuKhienChinhNoiDung;
    }

    // Kiểm tra có được phép navigate
    private boolean canNavigate(String key) {
        return !dangDong && phienVongDoi.evaluate() == PhienVongDoiDichVu.State.ACTIVE
                && dieuHuongThanhVien.canOpen(key);
    }

    // Định dạng bác sĩ người dùng thông tin
    static String formatDoctorUserInfo(DaHoanTatDangNhapPhien loginSession) {
        return "Bác sĩ đang khám: " + loginSession.hoTen() + "\n" +
                "Cơ sở: " + vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn
                        .forFacility(loginSession.phamViLamViec().idCoSo()).facilityName() + "\n" +
                "Khoa phòng: " + loginSession.phamViLamViec().tenKhoa() + "\n" +
                "Vai trò: " + loginSession.vaiTro().ten();
    }

    // Định dạng nhân viên người dùng thông tin
    static String formatStaffUserInfo(DaHoanTatDangNhapPhien loginSession) {
        return "Thông tin người dùng: " + loginSession.hoTen() + "\n" +
                "Cơ sở: " + vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn
                        .forFacility(loginSession.phamViLamViec().idCoSo()).facilityName() + "\n" +
                "Khoa phòng: " + loginSession.phamViLamViec().tenKhoa() + "\n" +
                "Vai trò: " + loginSession.vaiTro().ten();
    }

    // Đồng bộ ribbon các nút bấm cho phiên làm việc trạng thái
    static void syncRibbonButtonsForSessionState(PhienVongDoiDichVu sessionLifecycle,
                                                 BangDieuKhienDieuHuongChinhSach navigation,
                                                 Map<String, ThanhBangNut> ribbonButtons) {
        boolean hoatDong = sessionLifecycle.evaluate() == PhienVongDoiDichVu.State.ACTIVE;
        for (var banGhi : ribbonButtons.entrySet()) {
            String khoa = banGhi.getKey();
            banGhi.getValue().setEnabled("exit".equals(khoa) || hoatDong && navigation.canOpen(khoa));
        }
    }

    // Đồng bộ khóa lớp phủ cho phiên làm việc trạng thái
    static void syncLockOverlayForSessionState(PhienVongDoiDichVu.State state,
                                              PhienKhoaLopPhu cmpTrangChuBangDieuKhienChinhKhoaOverlay) {
        if (state == PhienVongDoiDichVu.State.ACTIVE) {
            cmpTrangChuBangDieuKhienChinhKhoaOverlay.setVisible(false);
            return;
        }
        cmpTrangChuBangDieuKhienChinhKhoaOverlay.setAbsoluteExpiry(state == PhienVongDoiDichVu.State.LOCKED_ABSOLUTE);
        boolean vuaKhoa = !cmpTrangChuBangDieuKhienChinhKhoaOverlay.isVisible();
        cmpTrangChuBangDieuKhienChinhKhoaOverlay.setVisible(true);
        if (vuaKhoa) cmpTrangChuBangDieuKhienChinhKhoaOverlay.focusCredentials();
    }

    // Xử lý guarded nút bấm
    private ThanhBangNut guardedButton(String title, String icon, String key,
                                        java.util.function.Consumer<String> action) {
        ThanhBangNut cmpTrangChuBangDieuKhienChinhNut = new ThanhBangNut(title, icon, key, action == null ? null : selected -> {
            if ("exit".equals(key) || canNavigate(key)) action.accept(selected);
        });
        cmpTrangChuBangDieuKhienChinhNut.setEnabled("exit".equals(key) || canNavigate(key));
        cmpTrangChuBangDieuKhienChinhNut.setVisible("exit".equals(key) || dieuHuongThanhVien.canOpen(key));
        thanhCongCuCacNutThanhVien.putIfAbsent(key, cmpTrangChuBangDieuKhienChinhNut);
        return cmpTrangChuBangDieuKhienChinhNut;
    }

    // Mở báo cáo các phiếu
    private void openBangDieuKhienBaoCaoPhieu() {
        openBangDieuKhienMucTheoQuyen("reports", () -> vn.clinicmanagement.desktop.modules.reports.DanhSachBaoCaoManHinh.createLive(phienVongDoi));
    }

    // Tạo khám bệnh khung hiển thị
    private KhamBenhManHinh createExaminationView() {
        return new KhamBenhManHinh(
                vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot.createProduction(phienVongDoi),
                new TiepDonCompositionRoot(phienVongDoi).getPrintSlipHandler(),
                vn.clinicmanagement.desktop.modules.examination.BenhAnDienTuGhepNoi.create(phienVongDoi));
    }

    // Mở khám bệnh lượt khám
    private void openBangDieuKhienLuotKham(int visitId, java.time.LocalDate date, KhamBenhManHinh.MucLuotKham section) {
        if (!canNavigate("examination")) return;
        boQuanLyKhongGianLamViec.openOrActivate("examination", this::createExaminationView);
        if (boQuanLyKhongGianLamViec.getActiveView() instanceof KhamBenhManHinh cmpTrangChuBangDieuKhienChinhKhamBenh) {
            cmpTrangChuBangDieuKhienChinhKhamBenh.openKhamBenhLuotKham(visitId, date, section);
        }
    }

    // Mở guarded
    private void openBangDieuKhienMucTheoQuyen(String key, java.util.function.Supplier<CoSoManHinhDesktop> factory) {
        if (canNavigate(key)) boQuanLyKhongGianLamViec.openOrActivate(key, factory);
    }

    // Xử lý belongs đến tổng quan
    private boolean belongsToDashboard(Component component) {
        Window cuaSo = component instanceof Window w ? w : SwingUtilities.getWindowAncestor(component);
        while (cuaSo != null) {
            if (cuaSo == this) return true;
            cuaSo = cuaSo.getOwner();
        }
        return false;
    }

    // Cập nhật phiên làm việc khóa
    private void updateSessionLock() {
        if (dangDong) return;
        PhienVongDoiDichVu.State trangThai = phienVongDoi.evaluate();
        syncRibbonButtonsForSessionState(phienVongDoi, dieuHuongThanhVien, thanhCongCuCacNutThanhVien);
        if (trangThai != PhienVongDoiDichVu.State.ACTIVE) {
            MenuSelectionManager.defaultManager().clearSelectedPath();
            // Không có màn hình nghiệp vụ lâm sàng con nào được bật; đóng hộp thoại khung trước khi chặn thao tác nhập.
            if (!chotLoiNhac) for (Window owned : getOwnedWindows()) if (owned.isShowing()) owned.dispose();
        }
        syncLockOverlayForSessionState(trangThai, cmpTrangChuBangDieuKhienChinhKhoaLopPhu);
    }

    // Xử lý reauthenticate
    private void reauthenticate(PhienKhoaLopPhu.Credentials credentials) {
        if (dangDong || xacThucLaiTacVuNen != null) { credentials.clear(); return; }
        cmpTrangChuBangDieuKhienChinhKhoaLopPhu.setBusy(true);
        char[] biMat = credentials.password();
        AuthenticateNguoiDungCommand lenh = new AuthenticateNguoiDungCommand(credentials.username(), biMat);
        java.util.Arrays.fill(biMat, '\0');
        credentials.clear();
        xacThucLaiTacVuNen = new SwingWorker<>() {
            @Override protected Boolean doInBackground() {
                var ketQua = XacThucCompositionRoot.createHandler().handle(lenh);
                return phienVongDoi.reauthenticate(ketQua.isSuccess() ? ketQua.valueOrThrow() : null);
            }
            @Override protected void done() {
                if (dangDong) return;
                try {
                    if (!get()) cmpTrangChuBangDieuKhienChinhKhoaLopPhu.setMessage("Không thể tiếp tục: xác thực, phạm vi hoặc nhật ký phiên chưa hợp lệ.");
                    syncRibbonButtonsForSessionState(phienVongDoi, dieuHuongThanhVien, thanhCongCuCacNutThanhVien);
                    updateSessionLock();
                } catch (InterruptedException ex) {
                    MayTinhTacVuNenChanDoanLoi.restoreInterruptStatus();
                } catch (java.util.concurrent.ExecutionException | RuntimeException ex) {
                    MayTinhTacVuNenChanDoanLoi.logDashboardReauthenticationFailure(ex);
                    cmpTrangChuBangDieuKhienChinhKhoaLopPhu.setMessage("Không thể xác thực lúc này. Hãy thử lại.");
                } finally {
                    xacThucLaiTacVuNen = null;
                    cmpTrangChuBangDieuKhienChinhKhoaLopPhu.setBusy(false);
                }
            }
        };
        xacThucLaiTacVuNen.execute();
    }

    // Tạo menu đăng xuất hoặc thoát phần mềm cho nút Đăng Xuất
    private JPopupMenu buildExitPopupMenu() {
        JPopupMenu pumTrangChuBangDieuKhienChinhTrinhDon3 = new JPopupMenu();
        pumTrangChuBangDieuKhienChinhTrinhDon3.setBackground(Color.WHITE);
        pumTrangChuBangDieuKhienChinhTrinhDon3.setBorder(BorderFactory.createLineBorder(new Color(145, 155, 170), 1));

        JMenuItem mniTrangChuBangDieuKhienChinhDangDangNhap = new JMenuItem(
                "Đang đăng nhập: " + dangNhapPhienThanhVien.hoTen() + " (" + dangNhapPhienThanhVien.tenTaiKhoan() + ")");
        mniTrangChuBangDieuKhienChinhDangDangNhap.setFont(vn.clinicmanagement.desktop.core.config.UngDungPhongChu.NHO);
        mniTrangChuBangDieuKhienChinhDangDangNhap.setEnabled(false);
        mniTrangChuBangDieuKhienChinhDangDangNhap.setBackground(new Color(245, 248, 252));
        pumTrangChuBangDieuKhienChinhTrinhDon3.add(mniTrangChuBangDieuKhienChinhDangDangNhap);
        pumTrangChuBangDieuKhienChinhTrinhDon3.addSeparator();

        JMenuItem mniTrangChuBangDieuKhienChinhDangXuatDangNhapLai = new JMenuItem("Đăng Xuất (Đăng nhập lại)");
        mniTrangChuBangDieuKhienChinhDangXuatDangNhapLai.setFont(vn.clinicmanagement.desktop.core.config.UngDungPhongChu.THAN);
        mniTrangChuBangDieuKhienChinhDangXuatDangNhapLai.setBackground(Color.WHITE);
        mniTrangChuBangDieuKhienChinhDangXuatDangNhapLai.addActionListener(e -> requestLogout());
        pumTrangChuBangDieuKhienChinhTrinhDon3.add(mniTrangChuBangDieuKhienChinhDangXuatDangNhapLai);

        JMenuItem mniTrangChuBangDieuKhienChinhThoatPhanMem = new JMenuItem("Thoát Phần Mềm");
        mniTrangChuBangDieuKhienChinhThoatPhanMem.setFont(vn.clinicmanagement.desktop.core.config.UngDungPhongChu.THAN);
        mniTrangChuBangDieuKhienChinhThoatPhanMem.setForeground(new Color(180, 35, 24));
        mniTrangChuBangDieuKhienChinhThoatPhanMem.setBackground(Color.WHITE);
        mniTrangChuBangDieuKhienChinhThoatPhanMem.addActionListener(e -> requestClose(true));
        pumTrangChuBangDieuKhienChinhTrinhDon3.add(mniTrangChuBangDieuKhienChinhThoatPhanMem);

        return pumTrangChuBangDieuKhienChinhTrinhDon3;
    }

    // Hỏi xác nhận đăng xuất và quay lại màn hình đăng nhập
    private void requestLogout() {
        if (dangDong) return;
        chotLoiNhac = true;
        int cauTraLoi;
        try {
            cauTraLoi = JOptionPane.showConfirmDialog(this,
                    "Bạn muốn đăng xuất khỏi tài khoản " + dangNhapPhienThanhVien.hoTen()
                            + " và quay lại màn hình đăng nhập?\nCác bản nháp chưa lưu sẽ bị bỏ.",
                    "Xác nhận đăng xuất", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        } finally {
            chotLoiNhac = false;
        }
        if (cauTraLoi == JOptionPane.YES_OPTION) closeWorkspace(false);
    }

    // Hỏi chọn đăng xuất hoặc thoát phần mềm khi bấm nút đóng cửa sổ
    private void requestCloseOrLogout() {
        if (dangDong) return;
        chotLoiNhac = true;
        int luaChon;
        try {
            Object[] tuyChon = {"Đăng Xuất", "Thoát Phần Mềm", "Hủy"};
            luaChon = JOptionPane.showOptionDialog(this,
                    "Bạn muốn đăng xuất để đăng nhập tài khoản khác hay thoát hẳn phần mềm?\nCác bản nháp chưa lưu sẽ bị bỏ.",
                    "Kết Thúc Phiên Làm Việc",
                    JOptionPane.YES_NO_CANCEL_OPTION,
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    tuyChon,
                    tuyChon[0]);
        } finally {
            chotLoiNhac = false;
        }
        if (luaChon == 0) {
            closeWorkspace(false);
        } else if (luaChon == 1) {
            closeWorkspace(true);
        }
    }

    // Xử lý request đóng
    private void requestClose(boolean exit) {
        if (dangDong) return;
        chotLoiNhac = true;
        int cauTraLoi;
        try { cauTraLoi = JOptionPane.showConfirmDialog(this,
                "Đóng không gian làm việc sẽ bỏ các bản nháp chưa lưu. Tiếp tục?",
                "Xác nhận", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        } finally { chotLoiNhac = false; }
        if (cauTraLoi == JOptionPane.YES_OPTION) closeWorkspace(exit);
    }

    // Đóng workspace
    private void closeWorkspace(boolean exit) {
        if (dangDong) return;
        dangDong = true;
        DevUiInspector.deactivate();
        phienBoGiamSat.stop();
        Toolkit.getDefaultToolkit().removeAWTEventListener(boGiamSatHoatDong);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(khoaCacKhoa);
        phienVongDoi.clear();
        if (xacThucLaiTacVuNen != null) xacThucLaiTacVuNen.cancel(true);
        ((GuardedWorkspace) boQuanLyKhongGianLamViec).disposeViews();
        for (Window owned : getOwnedWindows()) owned.dispose();
        getContentPane().removeAll();
        setContentPane(new JPanel());
        super.dispose();
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                phienVongDoi.awaitPendingAudits(java.time.Duration.ofSeconds(3));
                return null;
            }
            @Override protected void done() {
                if (exit) {
                    System.exit(0);
                } else {
                    DangNhapBieuMau dangNhapBieuMau = new DangNhapBieuMau();
                    dangNhapBieuMau.setVisible(true);
                    dangNhapBieuMau.toFront();
                    dangNhapBieuMau.requestFocus();
                }
            }
        }.execute();
    }

    @Override public void dispose() {
        if (phienBoGiamSat == null) { super.dispose(); return; }
        closeWorkspace(false);
    }

    /** Chặn các điểm mở trực tiếp và callback của thẻ còn giữ mà không thay đổi bố cục không gian làm việc. */
    static final class GuardedWorkspace extends KhongGianLamViecQuanLy {
        private final PhienVongDoiDichVu vongDoiThanhVien;
        private final BangDieuKhienDieuHuongChinhSach dieuHuongThanhVien;
        private final JPanel pnlTrangChuBangDieuKhienChinhGiua3;
        private final JPanel pnlTrangChuBangDieuKhienChinhThe;
        private boolean daGiaiPhong;
        GuardedWorkspace(JPanel pnlTrangChuBangDieuKhienChinhGiua, CardLayout cards, JPanel pnlTrangChuBangDieuKhienChinhCacThe,
                         PhienVongDoiDichVu lifecycle, BangDieuKhienDieuHuongChinhSach navigation) {
            super(pnlTrangChuBangDieuKhienChinhGiua, cards, pnlTrangChuBangDieuKhienChinhCacThe);
            this.pnlTrangChuBangDieuKhienChinhGiua3 = pnlTrangChuBangDieuKhienChinhGiua;
            this.pnlTrangChuBangDieuKhienChinhThe = pnlTrangChuBangDieuKhienChinhCacThe;
            this.vongDoiThanhVien = lifecycle;
            this.dieuHuongThanhVien = navigation;
        }
        // Xử lý allowed
        private boolean allowed(String key) {
            return !daGiaiPhong && vongDoiThanhVien.evaluate() == PhienVongDoiDichVu.State.ACTIVE && dieuHuongThanhVien.canOpen(key);
        }
        private static final Set<Class<? extends CoSoManHinhDesktop>> DA_DUYET_CAC_KHUNG_HIEN_THI = Set.of(
                TrangChuChaoMungManHinh.class,
                DangKyKhamBenhManHinh.class,
                vn.clinicmanagement.desktop.modules.reception.manhinh.DanhSachDonTiepManHinh.class,
                vn.clinicmanagement.desktop.modules.reception.manhinh.DanhSachBenhNhanManHinh.class,
                vn.clinicmanagement.desktop.modules.reception.manhinh.ChoTongHopManHinh.class,
                BacSiDieuTriManHinh.class,
                KhamBenhManHinh.class,
                DanhSachVienPhiManHinh.class,
                vn.clinicmanagement.desktop.modules.billing.doanhthu.QuanLyDoanhThuManHinh.class,
                vn.clinicmanagement.desktop.modules.billing.doanhthu.QuanLyPhongKhamManHinh.class,
                BaoCaoThongKeManHinh.class,
                vn.clinicmanagement.desktop.modules.reports.DanhSachBaoCaoManHinh.class,
                vn.clinicmanagement.desktop.modules.reports.DanhMucMauBaoCaoManHinh.class,
                QuanLyHeThongManHinh.class,
                DanhMucManHinh.class,
                vn.clinicmanagement.desktop.modules.system.dichvu.DanhSachDichVuKyThuatManHinh.class,
                KhoNhaThuocManHinh.class,
                vn.clinicmanagement.desktop.modules.cabinet.TuTrucVatTuManHinh.class,
                ChanDoanHinhAnhVaThamDoManHinh.class,
                LayMauBenhPhamManHinh.class,
                XetNghiemManHinh.class,
                NhanSuManHinh.class
        );

        @Override public void openKhongGianLamViecManHinhTheoMaDieuHuong(CoSoManHinhDesktop cmpTrangChuBangDieuKhienChinhXem) {
            if (cmpTrangChuBangDieuKhienChinhXem != null && DA_DUYET_CAC_KHUNG_HIEN_THI.contains(cmpTrangChuBangDieuKhienChinhXem.getClass()) && allowed(cmpTrangChuBangDieuKhienChinhXem.getViewKey())) {
                super.openKhongGianLamViecManHinhTheoMaDieuHuong(cmpTrangChuBangDieuKhienChinhXem);
            }
        }
        @Override public void openOrActivate(String key, java.util.function.Supplier<CoSoManHinhDesktop> factory) {
            if (allowed(key)) super.openOrActivate(key, factory);
        }
        @Override public void activateView(String key) {
            if (allowed(key)) super.activateView(key);
        }
        @Override public void closeView(String key) {
            if (allowed(key)) super.closeView(key);
        }
        // Xử lý dispose views
        void disposeViews() {
            daGiaiPhong = true;
            for (Component thanhPhan : pnlTrangChuBangDieuKhienChinhGiua3.getComponents()) {
                if (thanhPhan instanceof CoSoManHinhDesktop cmpTrangChuBangDieuKhienChinhHienThi) cmpTrangChuBangDieuKhienChinhHienThi.onHide();
            }
            pnlTrangChuBangDieuKhienChinhGiua3.removeAll();
            pnlTrangChuBangDieuKhienChinhThe.removeAll();
        }
    }

    // Lấy workspace bộ quản lý
    public KhongGianLamViecQuanLy getWorkspaceManager() { return boQuanLyKhongGianLamViec; }
}
