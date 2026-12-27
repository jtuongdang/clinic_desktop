package vn.clinicmanagement.desktop.modules.hr.components;

import vn.clinicmanagement.desktop.modules.hr.dialogs.HoSoNhanVienBieuMau;

import vn.clinicmanagement.desktop.modules.hr.dialogs.MaTranPhanQuyenVaiTroBieuMau;

import vn.clinicmanagement.desktop.modules.hr.dialogs.DanhMucCaTrucBieuMau;

import vn.clinicmanagement.application.hr.interfaces.INhanSuLuongRepository.PayrollPeriodOption;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.hr.components.NhanSuTableUi.ViewSection;
import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocBieuTuong;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static vn.clinicmanagement.desktop.modules.hr.components.NhanSuTableUi.addMenuItem;

/**
 * Thanh công cụ trên cùng của phân hệ Quản Lý Nhân Sự với 4 nhóm menu xổ xuống và bộ lọc nhanh.
 */
public final class NhanSuThanhCongCu extends JPanel {

    public record Actions(
            Runnable onCreateEmployee,
            Runnable onEditSelectedEmployee,
            Runnable onAssignRoles,
            Runnable onResetPassword,
            Runnable onOpenPermissionMatrix,
            Runnable onToggleEmployeeStatus,
            Runnable onOpenScheduleDialog,
            Runnable onManageShifts,
            Runnable onCheckIn,
            Runnable onCheckOut,
            Runnable onAdjustAttendance,
            Runnable onPrintMatrix,
            Supplier<JPopupMenu> payrollMenu,
            Runnable onExportCsv,
            Consumer<ViewSection> onSwitchSection,
            Runnable onFilterChanged,
            Runnable onMonthYearChanged,
            Consumer<String> onQuickSearch,
            Runnable onReloadAll
    ) {}

    private final JButton btnNhanSuChinhTienLuong = createToolbarButton("Tiền Lương ▾", NhaThuocBieuTuong.createReportIcon(), 90);
    private final JPanel pnlNhanSuChinhKhoaBoLoc = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
    private final JPanel pnlNhanSuChinhNgayBoLoc = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
    private final JPanel pnlNhanSuChinhKyBoLoc = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
    private final JTextField txtNhanSuChinhNhanhTimKiem = new JTextField(14);
    private final JComboBox<Integer> cmpNhanSuChinhThang = new JComboBox<>();
    private final JComboBox<Integer> cmpNhanSuChinhNam = new JComboBox<>();
    private final JComboBox<PayrollPeriodOption> cmpNhanSuChinhKy = new JComboBox<>();
    private final JComboBox<String> cmpNhanSuChinhKhoaBoLoc = new JComboBox<>();

    public NhanSuThanhCongCu(Actions actions) {
        super(new BorderLayout());
        setPreferredSize(new Dimension(1100, 58));
        setBackground(new Color(235, 241, 247));
        setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(189, 202, 215)));

        LocalDate homNay = LocalDate.now();
        for (int m = 1; m <= 12; m++) cmpNhanSuChinhThang.addItem(m);
        cmpNhanSuChinhThang.setSelectedItem(homNay.getMonthValue());
        for (int y = homNay.getYear() - 2; y <= homNay.getYear() + 1; y++) cmpNhanSuChinhNam.addItem(y);
        cmpNhanSuChinhNam.setSelectedItem(homNay.getYear());

        JPanel pnlNhanSuChinhTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pnlNhanSuChinhTrai.setOpaque(false);

        JButton btnNhanSuChinhHoSo = createToolbarButton("Hồ Sơ NV ▾", NhaThuocBieuTuong.createPlusIcon(), 84);
        JButton btnNhanSuChinhChamCong = createToolbarButton("Chấm Công ▾", NhaThuocBieuTuong.createListIcon(), 90);
        JButton btnNhanSuChinhDanhSach = createToolbarButton("Danh Sách ▾", NhaThuocBieuTuong.createMenuIcon(), 88);

        JPopupMenu pumNhanSuChinhHoSo = new JPopupMenu();
        addMenuItem(pumNhanSuChinhHoSo, HoSoNhanVienBieuMau.TIEU_DE_THEM, actions.onCreateEmployee());
        addMenuItem(pumNhanSuChinhHoSo, "Cập Nhật Nhân Viên Đang Chọn", actions.onEditSelectedEmployee());
        addMenuItem(pumNhanSuChinhHoSo, "Phân Vai Trò", actions.onAssignRoles());
        addMenuItem(pumNhanSuChinhHoSo, "Đặt Lại Mật Khẩu", actions.onResetPassword());
        addMenuItem(pumNhanSuChinhHoSo, MaTranPhanQuyenVaiTroBieuMau.TIEU_DE, actions.onOpenPermissionMatrix());
        pumNhanSuChinhHoSo.addSeparator();
        addMenuItem(pumNhanSuChinhHoSo, "Khóa / Mở Khóa Tài Khoản", actions.onToggleEmployeeStatus());
        btnNhanSuChinhHoSo.addActionListener(e -> pumNhanSuChinhHoSo.show(btnNhanSuChinhHoSo, 0, btnNhanSuChinhHoSo.getHeight()));

        JPopupMenu pumNhanSuChinhChamCong = new JPopupMenu();
        addMenuItem(pumNhanSuChinhChamCong, "Xếp Lịch Làm Việc / Hàng Loạt", actions.onOpenScheduleDialog());
        addMenuItem(pumNhanSuChinhChamCong, DanhMucCaTrucBieuMau.TIEU_DE, actions.onManageShifts());
        pumNhanSuChinhChamCong.addSeparator();
        addMenuItem(pumNhanSuChinhChamCong, "Check-in Nhân Viên", actions.onCheckIn());
        addMenuItem(pumNhanSuChinhChamCong, "Check-out Nhân Viên", actions.onCheckOut());
        addMenuItem(pumNhanSuChinhChamCong, "Điều Chỉnh Giờ Công", actions.onAdjustAttendance());
        pumNhanSuChinhChamCong.addSeparator();
        addMenuItem(pumNhanSuChinhChamCong, "In Lịch Làm Việc / Chấm Công", actions.onPrintMatrix());
        addMenuItem(pumNhanSuChinhChamCong, "Xem " + ViewSection.SCHEDULES.nhanThanhVien, () -> actions.onSwitchSection().accept(ViewSection.SCHEDULES));
        addMenuItem(pumNhanSuChinhChamCong, "Xem " + ViewSection.ATTENDANCE.nhanThanhVien, () -> actions.onSwitchSection().accept(ViewSection.ATTENDANCE));
        btnNhanSuChinhChamCong.addActionListener(e -> pumNhanSuChinhChamCong.show(btnNhanSuChinhChamCong, 0, btnNhanSuChinhChamCong.getHeight()));

        btnNhanSuChinhTienLuong.addActionListener(e -> {
            JPopupMenu pumNhanSuChinhTrinhDon = actions.payrollMenu().get();
            if (pumNhanSuChinhTrinhDon.getComponentCount() > 0) pumNhanSuChinhTrinhDon.show(btnNhanSuChinhTienLuong, 0, btnNhanSuChinhTienLuong.getHeight());
        });

        JPopupMenu pumNhanSuChinhDanhSach = new JPopupMenu();
        addMenuItem(pumNhanSuChinhDanhSach, ViewSection.ALL_EMPLOYEES.nhanThanhVien, () -> actions.onSwitchSection().accept(ViewSection.ALL_EMPLOYEES));
        addMenuItem(pumNhanSuChinhDanhSach, "Nhân Sự Đang Hoạt Động", () -> actions.onSwitchSection().accept(ViewSection.ACTIVE_EMPLOYEES));
        addMenuItem(pumNhanSuChinhDanhSach, "Nhân Sự Đã Khóa", () -> actions.onSwitchSection().accept(ViewSection.LOCKED_EMPLOYEES));
        addMenuItem(pumNhanSuChinhDanhSach, ViewSection.SCHEDULES.nhanThanhVien, () -> actions.onSwitchSection().accept(ViewSection.SCHEDULES));
        addMenuItem(pumNhanSuChinhDanhSach, ViewSection.ATTENDANCE.nhanThanhVien, () -> actions.onSwitchSection().accept(ViewSection.ATTENDANCE));
        pumNhanSuChinhDanhSach.addSeparator();
        addMenuItem(pumNhanSuChinhDanhSach, "Xuất CSV Bảng Hiện Tại", actions.onExportCsv());
        btnNhanSuChinhDanhSach.addActionListener(e -> pumNhanSuChinhDanhSach.show(btnNhanSuChinhDanhSach, 0, btnNhanSuChinhDanhSach.getHeight()));

        pnlNhanSuChinhTrai.add(btnNhanSuChinhHoSo);
        pnlNhanSuChinhTrai.add(btnNhanSuChinhChamCong);
        pnlNhanSuChinhTrai.add(btnNhanSuChinhTienLuong);
        pnlNhanSuChinhTrai.add(btnNhanSuChinhDanhSach);
        add(pnlNhanSuChinhTrai, BorderLayout.WEST);

        JPanel pnlNhanSuChinhPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 14));
        pnlNhanSuChinhPhai.setOpaque(false);
        pnlNhanSuChinhPhai.setBorder(new EmptyBorder(0, 4, 0, 8));

        pnlNhanSuChinhKhoaBoLoc.setOpaque(false);
        pnlNhanSuChinhPhai.add(pnlNhanSuChinhKhoaBoLoc);
        pnlNhanSuChinhKhoaBoLoc.add(new JLabel("Khoa:"));
        cmpNhanSuChinhKhoaBoLoc.addItem("Tất cả khoa");
        cmpNhanSuChinhKhoaBoLoc.setPreferredSize(new Dimension(130, 24));
        cmpNhanSuChinhKhoaBoLoc.addActionListener(e -> actions.onFilterChanged().run());
        pnlNhanSuChinhKhoaBoLoc.add(cmpNhanSuChinhKhoaBoLoc);

        pnlNhanSuChinhNgayBoLoc.setOpaque(false);
        pnlNhanSuChinhPhai.add(pnlNhanSuChinhNgayBoLoc);
        pnlNhanSuChinhNgayBoLoc.add(new JLabel("Tháng:"));
        cmpNhanSuChinhThang.setPreferredSize(new Dimension(56, 24));
        cmpNhanSuChinhThang.addActionListener(e -> actions.onMonthYearChanged().run());
        pnlNhanSuChinhNgayBoLoc.add(cmpNhanSuChinhThang);

        pnlNhanSuChinhNgayBoLoc.add(new JLabel("Năm:"));
        cmpNhanSuChinhNam.setPreferredSize(new Dimension(68, 24));
        cmpNhanSuChinhNam.addActionListener(e -> actions.onMonthYearChanged().run());
        pnlNhanSuChinhNgayBoLoc.add(cmpNhanSuChinhNam);

        pnlNhanSuChinhKyBoLoc.setOpaque(false);
        pnlNhanSuChinhPhai.add(pnlNhanSuChinhKyBoLoc);
        pnlNhanSuChinhKyBoLoc.add(new JLabel("Kỳ đang chọn:"));
        cmpNhanSuChinhKy.setPreferredSize(new Dimension(170, 24));
        pnlNhanSuChinhKyBoLoc.add(cmpNhanSuChinhKy);

        pnlNhanSuChinhPhai.add(new JLabel("Tìm:"));
        txtNhanSuChinhNhanhTimKiem.setPreferredSize(new Dimension(115, 24));
        txtNhanSuChinhNhanhTimKiem.addActionListener(e -> actions.onQuickSearch().accept(txtNhanSuChinhNhanhTimKiem.getText()));
        pnlNhanSuChinhPhai.add(txtNhanSuChinhNhanhTimKiem);

        JButton btnNhanSuChinhTimKiem = new JButton("Tìm Kiếm");
        btnNhanSuChinhTimKiem.setFont(UngDungPhongChu.THAN_DAM);
        btnNhanSuChinhTimKiem.addActionListener(e -> actions.onReloadAll().run());
        pnlNhanSuChinhPhai.add(btnNhanSuChinhTimKiem);
        add(pnlNhanSuChinhPhai, BorderLayout.EAST);
        setSection(ViewSection.ALL_EMPLOYEES);
    }

    public void setSection(ViewSection section) {
        boolean bangLuong = section == ViewSection.PAYROLL;
        btnNhanSuChinhTienLuong.setVisible(bangLuong);
        pnlNhanSuChinhKyBoLoc.setVisible(bangLuong);
        pnlNhanSuChinhKhoaBoLoc.setVisible(!bangLuong);
        pnlNhanSuChinhNgayBoLoc.setVisible(section == ViewSection.SCHEDULES || section == ViewSection.ATTENDANCE);
        revalidate();
        repaint();
    }

    // Lấy cbo tháng
    public JComboBox<Integer> getCboMonth() { return cmpNhanSuChinhThang; }
    // Lấy cbo năm
    public JComboBox<Integer> getCboYear() { return cmpNhanSuChinhNam; }
    // Lấy cbo kỳ
    public JComboBox<PayrollPeriodOption> getCboPeriod() { return cmpNhanSuChinhKy; }
    // Lấy cbo khoa bộ lọc
    public JComboBox<String> getCboDeptFilter() { return cmpNhanSuChinhKhoaBoLoc; }

    // Xử lý đang chọn tháng
    public int selectedMonth() {
        return cmpNhanSuChinhThang.getSelectedItem() instanceof Integer m ? m : LocalDate.now().getMonthValue();
    }

    // Xử lý đang chọn năm
    public int selectedYear() {
        return cmpNhanSuChinhNam.getSelectedItem() instanceof Integer y ? y : LocalDate.now().getYear();
    }

    // Tạo thanh công cụ nút bấm
    private static JButton createToolbarButton(String text, Icon icon, int width) {
        JButton btnNhanSuChinhThaoTac = new JButton(text, icon);
        btnNhanSuChinhThaoTac.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnNhanSuChinhThaoTac.setHorizontalTextPosition(SwingConstants.CENTER);
        btnNhanSuChinhThaoTac.setFont(UngDungPhongChu.NHO);
        btnNhanSuChinhThaoTac.setForeground(new Color(20, 30, 45));
        btnNhanSuChinhThaoTac.setPreferredSize(new Dimension(width, 54));
        btnNhanSuChinhThaoTac.setContentAreaFilled(false);
        btnNhanSuChinhThaoTac.setFocusPainted(false);
        btnNhanSuChinhThaoTac.setBorder(new EmptyBorder(3, 4, 3, 4));
        btnNhanSuChinhThaoTac.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btnNhanSuChinhThaoTac;
    }
}
