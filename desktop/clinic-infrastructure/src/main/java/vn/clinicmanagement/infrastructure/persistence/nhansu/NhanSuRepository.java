package vn.clinicmanagement.infrastructure.persistence.nhansu;

import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository;
import vn.clinicmanagement.application.hr.interfaces.IPhanCongVaiTroNhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;
import vn.clinicmanagement.infrastructure.persistence.jdbc.SqlStringUtils;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Facade điều phối truy vấn & cập nhật SQL Server cho phân hệ Nhân sự, Chấm công và Tiền lương.
 * Mỗi nhóm nghiệp vụ được tách riêng sang repository chuyên trách cùng gói.
 */
public final class NhanSuRepository implements INhanSuRepository, IPhanCongVaiTroNhanVienRepository {
    private final JdbcConnectionProvider connections;
    private final NhanSuPhanQuyenQueryRepository cacQuyenThanhVien;
    private final NhanSuHoSoQueryRepository cacHoSo;
    private final NhanSuLichChamCongQueryRepository cacLichLamViecThanhVien;
    private final NhanSuLuongQueryRepository cacBangLuongThanhVien;

    public NhanSuRepository(JdbcConnectionProvider connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
        this.cacQuyenThanhVien = new NhanSuPhanQuyenQueryRepository(connections);
        this.cacHoSo = new NhanSuHoSoQueryRepository(connections, cacQuyenThanhVien);
        this.cacLichLamViecThanhVien = new NhanSuLichChamCongQueryRepository(connections);
        this.cacBangLuongThanhVien = new NhanSuLuongQueryRepository(connections);
    }

    private boolean exists(String sql, int id, int facility) {
        if (id <= 0 || facility <= 0) return false;
        try (var lease = connections.acquire(); var statement = lease.connection().prepareStatement(sql)) {
            statement.setInt(1, id); statement.setInt(2, facility);
            try (var rows = statement.executeQuery()) { return rows.next(); }
        } catch (SQLException ex) { throw new IllegalStateException("Không kiểm tra được phạm vi nhân sự.", ex); }
    }

    @Override public boolean isNhanVienTrongCoSo(int employee, int facility) {
        return exists("SELECT 1 FROM dbo.PhanQuyenCoSo WHERE maNhanVien=? AND maCoSo=? AND isDeleted=0", employee, facility);
    }

    @Override public boolean isLichTrongCoSo(int id, int facility, boolean attendance) {
        return exists(attendance
                ? "SELECT 1 FROM dbo.ChamCong cc JOIN dbo.LichLamViec ll ON ll.id=cc.maLichLamViec WHERE cc.id=? AND ll.maCoSo=? AND cc.isDeleted=0 AND ll.isDeleted=0"
                : "SELECT 1 FROM dbo.LichLamViec WHERE id=? AND maCoSo=? AND isDeleted=0", id, facility);
    }

    // --- Hồ sơ nhân viên, chức vụ, khoa phòng & mật khẩu ---
    @Override public List<EmployeeRow> getDanhSachNhanVien(int facilityId) { return cacHoSo.getDanhSachNhanVien(facilityId); }
    @Override public List<PositionOption> getDanhSachChucVu() { return cacHoSo.getDanhSachChucVu(); }
    @Override public List<DepartmentOption> getDanhSachKhoaPhong(int facilityId) { return cacHoSo.getDanhSachKhoa(facilityId); }
    @Override public EmployeeDetail getChiTietHoSoNhanVien(int employeeId) { return cacHoSo.getHoSoNhanVien(employeeId); }
    @Override public void saveChiTietHoSoNhanVien(EmployeeDetail detail, char[] newPassword, int actorId) {
        cacHoSo.saveHoSoNhanVien(detail, newPassword, null, actorId);
    }
    @Override public void saveChiTietHoSoNhanVien(EmployeeDetail detail, char[] newPassword, int facilityId, int actorId) {
        cacHoSo.saveHoSoNhanVien(detail, newPassword, facilityId, actorId);
    }
    @Override public void saveHoSoCoKiemTraVaiTro(EmployeeDetail detail, char[] password, int facilityId, int actorId, boolean allowRoleChanges) {
        cacHoSo.saveHoSoNhanVien(detail, password, facilityId, actorId, allowRoleChanges);
    }
    @Override public void savePhanCong(int employeeId, int facilityId, int actorId, List<Integer> oldRoles,
            List<Integer> oldDepartments, List<Integer> roles, List<Integer> departments, String reason) {
        cacQuyenThanhVien.savePhanCong(employeeId, facilityId, actorId, oldRoles, oldDepartments, roles, departments, reason);
    }
    @Override public void saveMaTranCoLichSu(int roleId, List<MatrixChange> changes, int facilityId, int actorId, String reason) {
        cacQuyenThanhVien.saveMaTranCoLichSu(roleId, changes, facilityId, actorId, reason);
    }
    @Override public void saveMaTranCoLichSu(int roleId, List<MatrixChange> changes, List<String> resolved,
            int facilityId, int actorId, String reason) {
        cacQuyenThanhVien.saveMaTranCoLichSu(roleId, changes, resolved, facilityId, actorId, reason);
    }
    @Override public List<PendingPermission> getChoChotPhanQuyen(int roleId) {
        return cacQuyenThanhVien.getChoChotPhanQuyen(roleId);
    }
    @Override public List<PermissionHistory> getLichSuPhanQuyen(int facilityId, String type, int page, int size) {
        return cacQuyenThanhVien.getLichSuPhanQuyen(facilityId, type, page, size);
    }
    @Override public int countNhanVienTheoVaiTro(int roleId) { return cacQuyenThanhVien.countNhanVienTheoVaiTro(roleId); }
    @Override public List<String> getTenKhoDuocGiao(int employeeId, int facilityId, int departmentId) {
        var kho = new vn.clinicmanagement.infrastructure.persistence.kho.tonkho.KhoRepository(connections);
        return kho.getKhoTheoCoSo(facilityId).stream()
                .filter(item -> kho.isKhoDuocGiao(item.getId(), facilityId, departmentId, employeeId))
                .map(vn.clinicmanagement.domain.inventory.Kho::getTenKho)
                .sorted().toList();
    }
    @Override public int createChiTietHoSoNhanVien(EmployeeDetail detail, char[] password, int facilityId, int actorId) {
        return cacHoSo.createHoSoNhanVien(detail, password, facilityId, actorId);
    }
    @Override public void resetMatKhauNhanVien(int employeeId, char[] newPassword, int actorId) {
        cacHoSo.resetMatKhau(employeeId, newPassword, actorId);
    }

    // --- Vai trò & ma trận phân quyền ---
    @Override public List<RoleOption> getDanhSachVaiTro() { return cacQuyenThanhVien.getVaiTroCauHinh(); }
    @Override public void thayDanhSachIdVaiTro(int employeeId, List<Integer> roleIds) { cacQuyenThanhVien.thayDanhSachIdVaiTro(employeeId, roleIds); }
    @Override public List<PermissionRow> getDanhSachQuyenVaiTro(int roleId) { return cacQuyenThanhVien.getQuyenTheoVaiTro(roleId); }
    @Override public void saveDanhSachQuyenVaiTro(int roleId, List<PermissionRow> perms, int actorId) {
        cacQuyenThanhVien.saveQuyenTheoVaiTro(roleId, perms, actorId);
    }
    @Override public boolean hasQuyenTrenChucNang(String roleName, String phanHe, String hanhDong) {
        return cacQuyenThanhVien.hasQuyen(roleName, phanHe, hanhDong);
    }

    // --- Ca trực, phòng, lịch làm việc & chấm công ---
    @Override public List<AttendanceRow> getBangChamCongTheoThang(int facilityId, int month, int year) {
        return cacLichLamViecThanhVien.getDanhSachChamCong(facilityId, month, year);
    }
    @Override public void recordVaoCaHoacRaCa(int employeeId, int facilityId, boolean checkOut, int actorId) {
        cacLichLamViecThanhVien.recordVaoHoacRaCa(employeeId, facilityId, checkOut, actorId, null);
    }
    @Override public List<INhanSuLichChamCongRepository.CaChamCong> getCaCoTheChamCong(int employeeId, int facilityId, boolean checkOut) {
        return cacLichLamViecThanhVien.getCaCoTheChamCong(employeeId, facilityId, checkOut);
    }
    @Override public void recordVaoCaHoacRaCa(int employeeId, int facilityId, boolean checkOut, int actorId, Integer scheduleId) {
        cacLichLamViecThanhVien.recordVaoHoacRaCa(employeeId, facilityId, checkOut, actorId, scheduleId);
    }
    @Override public void adjustBanGhiChamCong(int attendanceId, LocalDateTime checkIn, LocalDateTime checkOut, String status, int actorId) {
        cacLichLamViecThanhVien.adjustChamCong(attendanceId, checkIn, checkOut, status, actorId);
    }
    @Override public List<ShiftOption> getDanhSachCaTruc() { return cacLichLamViecThanhVien.getDanhSachCaLamViec(); }
    @Override public List<ShiftTypeOption> getDanhSachLoaiCaTruc() { return cacLichLamViecThanhVien.getDanhSachLoaiCa(); }
    @Override public List<ShiftDetail> getToanBoCaTruc() { return cacLichLamViecThanhVien.getToanBoCaLamViec(); }
    @Override public void saveCaTruc(ShiftDetail shift, int actorId) { cacLichLamViecThanhVien.saveCaLamViec(shift, actorId); }
    @Override public List<RoomOption> getDanhSachPhongKham(int facilityId) { return cacLichLamViecThanhVien.getDanhSachPhong(facilityId); }
    @Override public List<ScheduleRow> getDanhSachLichLamViec(int facilityId, int month, int year) {
        return cacLichLamViecThanhVien.getDanhSachLichTruc(facilityId, month, year);
    }
    @Override public void createLichLamViec(int employeeId, int shiftId, int facilityId, Integer departmentId, Integer roomId,
                                         LocalDate workDate, String note, int actorId) {
        cacLichLamViecThanhVien.createLichTruc(employeeId, shiftId, facilityId, departmentId, roomId, workDate, note, actorId);
    }
    @Override public int createLichLamViecHangLoat(int employeeId, int shiftId, int facilityId, Integer departmentId, Integer roomId,
                                             LocalDate fromDate, LocalDate toDate, boolean skipSundays, String note, int actorId) {
        return cacLichLamViecThanhVien.createLichTrucHangLoat(employeeId, shiftId, facilityId, departmentId, roomId, fromDate, toDate, skipSundays, note, actorId);
    }
    @Override public List<LocalDate> getNgayNghiPhep(int employeeId, LocalDate fromDate, LocalDate toDate) {
        return cacLichLamViecThanhVien.getNgayNghiPhep(employeeId, fromDate, toDate);
    }
    @Override public void deleteLichLamViec(int scheduleId, int actorId) { cacLichLamViecThanhVien.deleteLichTruc(scheduleId, actorId); }

    // --- Kỳ lương & bảng lương ---
    @Override public List<PayrollPeriodOption> getDanhSachKyLuong() { return cacBangLuongThanhVien.getDanhSachKyTinhLuong(); }
    @Override public List<PayrollPeriodSummary> getTongHopCacKyLuong() { return cacBangLuongThanhVien.getTomTatCacKyLuong(); }
    @Override public List<PayrollRow> getBangLuongTheoKy(int periodId) { return cacBangLuongThanhVien.getDanhSachBangLuong(periodId); }

    // --- Tiện ích đọc cột JDBC dùng chung trong gói ---
    static String text(ResultSet rs, String col) throws SQLException {
        String s = rs.getString(col);
        return s == null ? "" : s;
    }

    static BigDecimal money(ResultSet rs, String col) throws SQLException {
        return ResultSetReader.money(rs, col);
    }

    static LocalDateTime ts(ResultSet rs, String col) throws SQLException {
        return ResultSetReader.localDateTime(rs, col);
    }

    static String emptyToNull(String value) {
        return SqlStringUtils.trimToNull(value);
    }
}
