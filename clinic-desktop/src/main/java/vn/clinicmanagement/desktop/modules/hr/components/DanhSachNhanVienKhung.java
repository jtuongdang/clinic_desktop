package vn.clinicmanagement.desktop.modules.hr.components;

import vn.clinicmanagement.application.hr.ports.NhanSuHoSoPort.EmployeeDetail;
import vn.clinicmanagement.application.hr.ports.NhanSuHoSoPort.EmployeeRow;
import vn.clinicmanagement.application.hr.ports.NhanSuHoSoPort.RoleOption;
import vn.clinicmanagement.application.hr.assign.AssignNhanVienVaiTroCommand;
import vn.clinicmanagement.application.hr.update.UpdateNhanVienTrangThaiCommand;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.hr.dialogs.HoSoNhanVienBieuMau;
import vn.clinicmanagement.desktop.modules.hr.dialogs.MaTranPhanQuyenVaiTroBieuMau;
import vn.clinicmanagement.desktop.modules.hr.NhanSuCompositionRoot;
import vn.clinicmanagement.desktop.modules.hr.components.NhanSuBangHoTro.ViewSection;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import static vn.clinicmanagement.desktop.modules.hr.components.NhanSuBangHoTro.*;

/**
 * Panel quản lý danh sách hồ sơ nhân viên, phân quyền và thao tác tài khoản.
 */
public final class DanhSachNhanVienKhung extends JPanel {
    private final NhanSuCompositionRoot.Services cacDichVuThanhVien;
    private final DefaultTableModel moHinhNhanVien = readOnlyModel(new String[]{
            "STT", "Mã NV", "Họ và tên", "Tài khoản", "Chức vụ", "SĐT", "Email", "Vai trò", "Khoa phòng", "Trạng thái"});
    private final JTable tblNhanSuDanhSachNhanVien = createStyledTable(moHinhNhanVien);

    private List<EmployeeRow> tatCaCacNhanVienThanhVien = List.of();
    private List<EmployeeRow> daHienThiCacNhanVien = List.of();
    private final HoSoNhanVienXemNhanhKhung cmpNhanSuDanhSachNhanVienXemTruoc;
    private int xemTruocTheHe;

    private final Consumer<String> trangThaiBat;
    private final BiConsumer<Integer, Long> batNhanVienCacSoLuong;
    private final Runnable khiCanXepLich;
    private final BiConsumer<Integer, Boolean> khiGhiChamCongNhanVien;
    private final Runnable batCacNhanVienDaTaiLai;

    public DanhSachNhanVienKhung(
            NhanSuCompositionRoot.Services services,
            Consumer<String> onStatus,
            BiConsumer<Integer, Long> onEmployeeCounts,
            Runnable onScheduleNeeded,
            BiConsumer<Integer, Boolean> onRecordAttendanceForEmp,
            Runnable onEmployeesReloaded) {
        super(new BorderLayout());
        this.cacDichVuThanhVien = Objects.requireNonNull(services, "services");
        this.trangThaiBat = onStatus;
        this.batNhanVienCacSoLuong = onEmployeeCounts;
        this.khiCanXepLich = onScheduleNeeded;
        this.khiGhiChamCongNhanVien = onRecordAttendanceForEmp;
        this.batCacNhanVienDaTaiLai = onEmployeesReloaded;

        JPopupMenu pumNhanSuDanhSachNhanVien = new JPopupMenu();
        addMenuItem(pumNhanSuDanhSachNhanVien, HoSoNhanVienBieuMau.TIEU_DE_CAP_NHAT, this::editSelectedEmployee);
        addMenuItem(pumNhanSuDanhSachNhanVien, "Phân Vai Trò", this::moNhanSuPhanCongVaiTroNhanVien);
        addMenuItem(pumNhanSuDanhSachNhanVien, "Đặt Lại Mật Khẩu", this::moNhanSuDatLaiMatKhauNhanVien);
        addMenuItem(pumNhanSuDanhSachNhanVien, "Xếp Lịch Làm Việc", () -> {
            if (onScheduleNeeded != null) onScheduleNeeded.run();
        });
        pumNhanSuDanhSachNhanVien.addSeparator();
        addMenuItem(pumNhanSuDanhSachNhanVien, "Check-in Hôm Nay", () -> triggerAttendanceForSelected(false));
        addMenuItem(pumNhanSuDanhSachNhanVien, "Check-out Hôm Nay", () -> triggerAttendanceForSelected(true));
        pumNhanSuDanhSachNhanVien.addSeparator();
        addMenuItem(pumNhanSuDanhSachNhanVien, "Khóa / Mở Khóa Tài Khoản", this::toggleSelectedEmployeeStatus);
        tblNhanSuDanhSachNhanVien.setComponentPopupMenu(pumNhanSuDanhSachNhanVien);

        tblNhanSuDanhSachNhanVien.addMouseListener(new java.awt.event.MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    int dongHienThi = tblNhanSuDanhSachNhanVien.rowAtPoint(e.getPoint());
                    if (dongHienThi < 0) dongHienThi = tblNhanSuDanhSachNhanVien.getSelectedRow();
                    if (dongHienThi >= 0) {
                        int dongMoHinh = tblNhanSuDanhSachNhanVien.convertRowIndexToModel(dongHienThi);
                        if (dongMoHinh >= 0 && dongMoHinh < daHienThiCacNhanVien.size()) {
                            moNhanSuSuaHoSoNhanVien(daHienThiCacNhanVien.get(dongMoHinh).id());
                        }
                    }
                }
            }
        });

        cmpNhanSuDanhSachNhanVienXemTruoc = new HoSoNhanVienXemNhanhKhung(
                this::editSelectedEmployee,
                this::moNhanSuDatLaiMatKhauNhanVien,
                this::toggleSelectedEmployeeStatus);

        tblNhanSuDanhSachNhanVien.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) taiNhanSuHoSoNhanVienDangChon();
        });

        JSplitPane splNhanSuDanhSachNhanVienTach = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, scrollOf(tblNhanSuDanhSachNhanVien), cmpNhanSuDanhSachNhanVienXemTruoc);
        splNhanSuDanhSachNhanVienTach.setBorder(null);
        splNhanSuDanhSachNhanVienTach.setDividerSize(4);
        splNhanSuDanhSachNhanVienTach.setResizeWeight(0.73);
        splNhanSuDanhSachNhanVienTach.setContinuousLayout(true);
        add(splNhanSuDanhSachNhanVienTach, BorderLayout.CENTER);
    }

    // Tải xem trước cho đang chọn
    private void taiNhanSuHoSoNhanVienDangChon() {
        int dongHienThi = tblNhanSuDanhSachNhanVien.getSelectedRow();
        if (dongHienThi < 0) {
            cmpNhanSuDanhSachNhanVienXemTruoc.showEmpty();
            return;
        }
        int dongMoHinh = tblNhanSuDanhSachNhanVien.convertRowIndexToModel(dongHienThi);
        if (dongMoHinh < 0 || dongMoHinh >= daHienThiCacNhanVien.size()) {
            cmpNhanSuDanhSachNhanVienXemTruoc.showEmpty();
            return;
        }
        EmployeeRow dong = daHienThiCacNhanVien.get(dongMoHinh);
        int maXacThuc = ++xemTruocTheHe;
        cmpNhanSuDanhSachNhanVienXemTruoc.showLoading(dong);
        new SwingWorker<EmployeeDetail, Void>() {
            @Override protected EmployeeDetail doInBackground() {
                return cacDichVuThanhVien.readPort().layChiTietHoSoNhanVien(dong.id());
            }

            @Override protected void done() {
                if (maXacThuc != xemTruocTheHe) return;
                try {
                    cmpNhanSuDanhSachNhanVienXemTruoc.showDetail(dong, get());
                } catch (Exception ex) {
                    cmpNhanSuDanhSachNhanVienXemTruoc.showDetail(dong, null);
                }
            }
        }.execute();
    }

    // Lấy bảng
    public JTable getTable() { return tblNhanSuDanhSachNhanVien; }
    // Lấy tất cả employees
    public List<EmployeeRow> getAllEmployees() { return tatCaCacNhanVienThanhVien; }

    // Lấy đang chọn nhân viên mã định danh
    public Integer getSelectedEmployeeId() {
        int dongHienThi = tblNhanSuDanhSachNhanVien.getSelectedRow();
        if (dongHienThi < 0) return null;
        int dongMoHinh = tblNhanSuDanhSachNhanVien.convertRowIndexToModel(dongHienThi);
        if (dongMoHinh >= 0 && dongMoHinh < daHienThiCacNhanVien.size()) {
            return daHienThiCacNhanVien.get(dongMoHinh).id();
        }
        return null;
    }

    // Tải employees
    public void taiNhanSuDanhSachNhanVien(ViewSection activeSection, String kw, String selectedDept) {
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) return;
        new SwingWorker<List<EmployeeRow>, Void>() {
            @Override protected List<EmployeeRow> doInBackground() { return cacDichVuThanhVien.readPort().layDanhSachNhanVien(auth.idCoSo()); }
            @Override protected void done() {
                try {
                    tatCaCacNhanVienThanhVien = get();
                    if (batNhanVienCacSoLuong != null) {
                        batNhanVienCacSoLuong.accept(tatCaCacNhanVienThanhVien.size(), tatCaCacNhanVienThanhVien.stream().filter(EmployeeRow::dangHoatDong).count());
                    }
                    locNhanSuDanhSachNhanVien(activeSection, kw, selectedDept);
                    if (trangThaiBat != null) trangThaiBat.accept("Đã tải " + tatCaCacNhanVienThanhVien.size() + " nhân viên.");
                } catch (Exception ex) {
                    if (trangThaiBat != null) trangThaiBat.accept("Không thể tải danh sách nhân viên: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Lọc employees
    public void locNhanSuDanhSachNhanVien(ViewSection activeSection, String kw, String selectedDept) {
        Integer truocMaDangChon = getSelectedEmployeeId();
        moHinhNhanVien.setRowCount(0);
        List<EmployeeRow> filtered = new ArrayList<>();
        int stt = 1;
        for (EmployeeRow e : tatCaCacNhanVienThanhVien) {
            if (activeSection == ViewSection.ACTIVE_EMPLOYEES && !e.dangHoatDong()) continue;
            if (activeSection == ViewSection.LOCKED_EMPLOYEES && e.dangHoatDong()) continue;
            if (selectedDept != null && !"Tất cả khoa".equals(selectedDept) && !e.khoa().contains(selectedDept)) continue;
            String vanBanTimKiem = (e.maNhanVien() + " " + e.hoTen() + " " + e.tenTaiKhoan() + " " + e.cacVaiTro() + " " + e.khoa()).toLowerCase(Locale.ROOT);
            if (!kw.isBlank() && !vanBanTimKiem.contains(kw)) continue;
            filtered.add(e);
            moHinhNhanVien.addRow(new Object[]{
                    stt++, e.maNhanVien(), e.hoTen(), e.tenTaiKhoan(), e.tenChucVu(),
                    e.soDienThoai(), e.thuDienTu(), e.cacVaiTro(), e.khoa(),
                    e.dangHoatDong() ? "Đang hoạt động" : "Đã khóa"
            });
        }
        daHienThiCacNhanVien = List.copyOf(filtered);
        if (!daHienThiCacNhanVien.isEmpty()) {
            int dichDongMoHinh = 0;
            if (truocMaDangChon != null) {
                for (int i = 0; i < daHienThiCacNhanVien.size(); i++) {
                    if (daHienThiCacNhanVien.get(i).id() == truocMaDangChon) {
                        dichDongMoHinh = i;
                        break;
                    }
                }
            }
            int dichDongHienThi = tblNhanSuDanhSachNhanVien.convertRowIndexToView(dichDongMoHinh);
            if (dichDongHienThi < 0) dichDongHienThi = 0;
            tblNhanSuDanhSachNhanVien.setRowSelectionInterval(dichDongHienThi, dichDongHienThi);
            taiNhanSuHoSoNhanVienDangChon();
        } else {
            cmpNhanSuDanhSachNhanVienXemTruoc.showEmpty();
        }
    }

    // Mở tạo nhân viên hộp thoại
    public void moNhanSuTaoHoSoNhanVien(Runnable afterSave) {
        if (GraphicsEnvironment.isHeadless()) return;
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) return;
        HoSoNhanVienBieuMau.moNhanSuTaoHoSoNhanVienHopThoai(
                this,
                cacDichVuThanhVien.readPort(),
                auth.idCoSo(),
                auth.idNhanVien(),
                () -> {
                    if (afterSave != null) afterSave.run();
                    if (trangThaiBat != null) trangThaiBat.accept("Đã thêm nhân viên mới.");
                });
    }

    // Sửa đang chọn nhân viên
    public void editSelectedEmployee() {
        if (GraphicsEnvironment.isHeadless()) return;
        Integer id = getSelectedEmployeeId();
        if (id == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một nhân viên trong bảng.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        moNhanSuSuaHoSoNhanVien(id);
    }

    // Mở sửa nhân viên hộp thoại
    public void moNhanSuSuaHoSoNhanVien(int employeeId) {
        if (GraphicsEnvironment.isHeadless()) return;
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) return;
        HoSoNhanVienBieuMau.moNhanSuHoSoNhanVienHopThoai(
                this,
                cacDichVuThanhVien.readPort(),
                employeeId,
                auth.idCoSo(),
                auth.idNhanVien(),
                batCacNhanVienDaTaiLai);
    }

    // Tạo nhân viên sửa khung
    public HoSoNhanVienBieuMau createEmployeeEditPanel(int employeeId) {
        var auth = KhamBenhPhienNguCanh.current();
        int maCoSo = auth != null ? auth.idCoSo() : 1;
        int maNguoiThucHien = auth != null ? auth.idNhanVien() : 1;
        return new HoSoNhanVienBieuMau(
                cacDichVuThanhVien.readPort(),
                employeeId,
                maCoSo,
                maNguoiThucHien,
                batCacNhanVienDaTaiLai);
    }

    // Mở assign roles hộp thoại
    public void moNhanSuPhanCongVaiTroNhanVien() {
        if (GraphicsEnvironment.isHeadless()) return;
        int dongHienThi = tblNhanSuDanhSachNhanVien.getSelectedRow();
        var auth = KhamBenhPhienNguCanh.current();
        if (dongHienThi < 0 || auth == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một nhân viên trong bảng.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int dong = tblNhanSuDanhSachNhanVien.convertRowIndexToModel(dongHienThi);
        if (dong < 0 || dong >= daHienThiCacNhanVien.size()) return;
        EmployeeRow emp = daHienThiCacNhanVien.get(dong);
        List<RoleOption> cacVaiTro = cacDichVuThanhVien.readPort().layDanhSachVaiTro();
        List<JCheckBox> cacKiemTra = new ArrayList<>();
        JPanel pnlNhanSuDanhSachNhanVienKhung2 = new JPanel(new GridLayout(0, 1, 4, 4));
        pnlNhanSuDanhSachNhanVienKhung2.add(new JLabel("Chọn vai trò cho: " + emp.hoTen()));
        for (RoleOption r : cacVaiTro) {
            JCheckBox chkNhanSuDanhSachNhanVienLuaChon2 = new JCheckBox(r.toString(), emp.cacVaiTro().contains(r.ten()));
            chkNhanSuDanhSachNhanVienLuaChon2.putClientProperty("roleId", r.id());
            cacKiemTra.add(chkNhanSuDanhSachNhanVienLuaChon2);
            pnlNhanSuDanhSachNhanVienKhung2.add(chkNhanSuDanhSachNhanVienLuaChon2);
        }
        if (JOptionPane.showConfirmDialog(this, pnlNhanSuDanhSachNhanVienKhung2, "Phân Vai Trò Nhân Viên", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        List<Integer> vaiTroCacMa = new ArrayList<>();
        for (JCheckBox chkNhanSuDanhSachNhanVienLuaChon : cacKiemTra) if (chkNhanSuDanhSachNhanVienLuaChon.isSelected()) vaiTroCacMa.add((Integer) chkNhanSuDanhSachNhanVienLuaChon.getClientProperty("roleId"));
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() {
                var res = cacDichVuThanhVien.assignRoles().handle(new AssignNhanVienVaiTroCommand(auth.idNhanVien(), emp.id(), vaiTroCacMa));
                return res.isSuccess() ? null : res.getError().map(err -> err.thongDiep()).orElse("Không thể phân vai trò.");
            }
            @Override protected void done() {
                try {
                    String err = get();
                    if (err != null) JOptionPane.showMessageDialog(DanhSachNhanVienKhung.this, err, "Lỗi", JOptionPane.ERROR_MESSAGE);
                    else if (batCacNhanVienDaTaiLai != null) batCacNhanVienDaTaiLai.run();
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Mở đặt lại password hộp thoại
    public void moNhanSuDatLaiMatKhauNhanVien() {
        if (GraphicsEnvironment.isHeadless()) return;
        var auth = KhamBenhPhienNguCanh.current();
        int dongHienThi = tblNhanSuDanhSachNhanVien.getSelectedRow();
        if (auth == null || dongHienThi < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một nhân viên trong bảng.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int dongMoHinh = tblNhanSuDanhSachNhanVien.convertRowIndexToModel(dongHienThi);
        if (dongMoHinh < 0 || dongMoHinh >= daHienThiCacNhanVien.size()) return;
        EmployeeRow emp = daHienThiCacNhanVien.get(dongMoHinh);
        JPasswordField pwdNhanSuDanhSachNhanVienPf = new JPasswordField(16);
        JPanel pnlNhanSuDanhSachNhanVienKhung = new JPanel(new GridLayout(0, 1, 4, 4));
        pnlNhanSuDanhSachNhanVienKhung.add(new JLabel("Nhập mật khẩu mới cho " + emp.hoTen() + " (tối thiểu 6 ký tự):"));
        pnlNhanSuDanhSachNhanVienKhung.add(pwdNhanSuDanhSachNhanVienPf);
        if (JOptionPane.showConfirmDialog(this, pnlNhanSuDanhSachNhanVienKhung, "Đặt Lại Mật Khẩu", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        char[] pw = pwdNhanSuDanhSachNhanVienPf.getPassword();
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() {
                try { cacDichVuThanhVien.readPort().datLaiMatKhauNhanVien(emp.id(), pw, auth.idNhanVien()); return null; }
                catch (Exception ex) { return ex.getMessage(); }
            }
            @Override protected void done() {
                Arrays.fill(pw, '\0');
                try {
                    String err = get();
                    if (err != null) JOptionPane.showMessageDialog(DanhSachNhanVienKhung.this, err, "Lỗi", JOptionPane.ERROR_MESSAGE);
                    else if (trangThaiBat != null) trangThaiBat.accept("Đã đặt lại mật khẩu cho " + emp.hoTen());
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Mở phân quyền matrix hộp thoại
    public void moNhanSuMaTranPhanQuyenNhanVien() {
        if (GraphicsEnvironment.isHeadless()) return;
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) return;
        MaTranPhanQuyenVaiTroBieuMau.moNhanSuMaTranPhanQuyenHopThoai(this, cacDichVuThanhVien.readPort(), auth.idNhanVien());
    }

    // Bật tắt đang chọn nhân viên trạng thái
    public void toggleSelectedEmployeeStatus() {
        if (GraphicsEnvironment.isHeadless()) return;
        int dongHienThi = tblNhanSuDanhSachNhanVien.getSelectedRow();
        var auth = KhamBenhPhienNguCanh.current();
        if (dongHienThi < 0 || auth == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một nhân viên trong bảng.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int dong = tblNhanSuDanhSachNhanVien.convertRowIndexToModel(dongHienThi);
        if (dong < 0 || dong >= daHienThiCacNhanVien.size()) return;
        EmployeeRow emp = daHienThiCacNhanVien.get(dong);
        boolean keTiepHoatDong = !emp.dangHoatDong();
        if (JOptionPane.showConfirmDialog(this, (keTiepHoatDong ? "Mở khóa" : "Khóa") + " tài khoản " + emp.hoTen() + "?",
                "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() {
                var res = cacDichVuThanhVien.updateStatus().handle(new UpdateNhanVienTrangThaiCommand(auth.idNhanVien(), emp.id(), keTiepHoatDong));
                return res.isSuccess() ? null : res.getError().map(err -> err.thongDiep()).orElse("Không thể cập nhật trạng thái.");
            }
            @Override protected void done() {
                try {
                    String err = get();
                    if (err != null) JOptionPane.showMessageDialog(DanhSachNhanVienKhung.this, err, "Lỗi", JOptionPane.ERROR_MESSAGE);
                    else if (batCacNhanVienDaTaiLai != null) batCacNhanVienDaTaiLai.run();
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Kích hoạt chấm công cho đang chọn
    private void triggerAttendanceForSelected(boolean checkOut) {
        Integer empId = getSelectedEmployeeId();
        if (empId != null && khiGhiChamCongNhanVien != null) {
            khiGhiChamCongNhanVien.accept(empId, checkOut);
        }
    }
}
