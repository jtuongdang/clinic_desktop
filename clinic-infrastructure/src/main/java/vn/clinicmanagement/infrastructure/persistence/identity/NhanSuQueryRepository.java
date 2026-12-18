package vn.clinicmanagement.infrastructure.persistence.identity;

import vn.clinicmanagement.application.hr.ports.NhanSuReadPort;
import vn.clinicmanagement.application.hr.ports.NhanVienVaiTroPhanCong;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.support.ResultSetDocHoTro;
import vn.clinicmanagement.infrastructure.persistence.support.SqlChuoiHoTro;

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
public final class NhanSuQueryRepository implements NhanSuReadPort, NhanVienVaiTroPhanCong {
    private final NhanSuPhanQuyenQueryRepository cacQuyenThanhVien;
    private final NhanSuHoSoQueryRepository cacHoSo;
    private final NhanSuLichChamCongQueryRepository cacLichLamViecThanhVien;
    private final NhanSuLuongQueryRepository cacBangLuongThanhVien;

    public NhanSuQueryRepository(JdbcConnectionProvider connections) {
        Objects.requireNonNull(connections, "connections");
        this.cacQuyenThanhVien = new NhanSuPhanQuyenQueryRepository(connections);
        this.cacHoSo = new NhanSuHoSoQueryRepository(connections, cacQuyenThanhVien);
        this.cacLichLamViecThanhVien = new NhanSuLichChamCongQueryRepository(connections);
        this.cacBangLuongThanhVien = new NhanSuLuongQueryRepository(connections);
    }

    // --- Hồ sơ nhân viên, chức vụ, khoa phòng & mật khẩu ---
    @Override public List<EmployeeRow> layDanhSachNhanVien(int facilityId) { return cacHoSo.listEmployees(facilityId); }
    @Override public List<PositionOption> layDanhSachChucVu() { return cacHoSo.listPositions(); }
    @Override public List<DepartmentOption> layDanhSachKhoaPhong(int facilityId) { return cacHoSo.listDepartments(facilityId); }
    @Override public EmployeeDetail layChiTietHoSoNhanVien(int employeeId) { return cacHoSo.getEmployeeDetail(employeeId); }
    @Override public void luuChiTietHoSoNhanVien(EmployeeDetail detail, char[] newPassword, int actorId) {
        cacHoSo.saveEmployeeDetail(detail, newPassword, null, actorId);
    }
    @Override public void luuChiTietHoSoNhanVien(EmployeeDetail detail, char[] newPassword, int facilityId, int actorId) {
        cacHoSo.saveEmployeeDetail(detail, newPassword, facilityId, actorId);
    }
    @Override public int taoChiTietHoSoNhanVien(EmployeeDetail detail, char[] password, int facilityId, int actorId) {
        return cacHoSo.createEmployeeDetail(detail, password, facilityId, actorId);
    }
    @Override public void datLaiMatKhauNhanVien(int employeeId, char[] newPassword, int actorId) {
        cacHoSo.resetEmployeePassword(employeeId, newPassword, actorId);
    }

    // --- Vai trò & ma trận phân quyền ---
    @Override public List<RoleOption> layDanhSachVaiTro() { return cacQuyenThanhVien.listRoles(); }
    @Override public void replaceRoleIds(int employeeId, List<Integer> roleIds) { cacQuyenThanhVien.replaceRoleIds(employeeId, roleIds); }
    @Override public List<PermissionRow> layDanhSachQuyenVaiTro(int roleId) { return cacQuyenThanhVien.listRolePermissions(roleId); }
    @Override public void luuDanhSachQuyenVaiTro(int roleId, List<PermissionRow> perms, int actorId) {
        cacQuyenThanhVien.saveRolePermissions(roleId, perms, actorId);
    }
    @Override public boolean coQuyenTrenChucNang(String roleName, String phanHe, String hanhDong) {
        return cacQuyenThanhVien.hasPermission(roleName, phanHe, hanhDong);
    }

    // --- Ca trực, phòng, lịch làm việc & chấm công ---
    @Override public List<AttendanceRow> layBangChamCongTheoThang(int facilityId, int month, int year) {
        return cacLichLamViecThanhVien.listAttendance(facilityId, month, year);
    }
    @Override public void ghiNhanVaoCaHoacRaCa(int employeeId, int facilityId, boolean checkOut, int actorId) {
        cacLichLamViecThanhVien.recordCheckInOrOut(employeeId, facilityId, checkOut, actorId);
    }
    @Override public void dieuChinhBanGhiChamCong(int attendanceId, LocalDateTime checkIn, LocalDateTime checkOut, String status, int actorId) {
        cacLichLamViecThanhVien.adjustAttendance(attendanceId, checkIn, checkOut, status, actorId);
    }
    @Override public List<ShiftOption> layDanhSachCaTruc() { return cacLichLamViecThanhVien.listShifts(); }
    @Override public List<ShiftTypeOption> layDanhSachLoaiCaTruc() { return cacLichLamViecThanhVien.listShiftTypes(); }
    @Override public List<ShiftDetail> layToanBoCaTruc() { return cacLichLamViecThanhVien.listAllShifts(); }
    @Override public void luuCaTruc(ShiftDetail shift, int actorId) { cacLichLamViecThanhVien.saveShift(shift, actorId); }
    @Override public List<RoomOption> layDanhSachPhongKham(int facilityId) { return cacLichLamViecThanhVien.listRooms(facilityId); }
    @Override public List<ScheduleRow> layDanhSachLichLamViec(int facilityId, int month, int year) {
        return cacLichLamViecThanhVien.listSchedules(facilityId, month, year);
    }
    @Override public void taoLichLamViec(int employeeId, int shiftId, int facilityId, Integer departmentId, Integer roomId,
                                         LocalDate workDate, String note, int actorId) {
        cacLichLamViecThanhVien.createSchedule(employeeId, shiftId, facilityId, departmentId, roomId, workDate, note, actorId);
    }
    @Override public int taoLichLamViecHangLoat(int employeeId, int shiftId, int facilityId, Integer departmentId, Integer roomId,
                                             LocalDate fromDate, LocalDate toDate, boolean skipSundays, String note, int actorId) {
        return cacLichLamViecThanhVien.createScheduleBatch(employeeId, shiftId, facilityId, departmentId, roomId, fromDate, toDate, skipSundays, note, actorId);
    }
    @Override public void xoaLichLamViec(int scheduleId, int actorId) { cacLichLamViecThanhVien.deleteSchedule(scheduleId, actorId); }

    // --- Kỳ lương & bảng lương ---
    @Override public List<PayrollPeriodOption> layDanhSachKyLuong() { return cacBangLuongThanhVien.listPayrollPeriods(); }
    @Override public List<PayrollPeriodSummary> layTongHopCacKyLuong() { return cacBangLuongThanhVien.listPayrollPeriodSummaries(); }
    @Override public List<PayrollRow> layBangLuongTheoKy(int periodId) { return cacBangLuongThanhVien.listPayroll(periodId); }

    // --- Tiện ích đọc cột JDBC dùng chung trong gói ---
    static String text(ResultSet rs, String col) throws SQLException {
        String s = rs.getString(col);
        return s == null ? "" : s;
    }

    static BigDecimal money(ResultSet rs, String col) throws SQLException {
        return ResultSetDocHoTro.money(rs, col);
    }

    static LocalDateTime ts(ResultSet rs, String col) throws SQLException {
        return ResultSetDocHoTro.localDateTime(rs, col);
    }

    static String emptyToNull(String value) {
        return SqlChuoiHoTro.trimToNull(value);
    }
}
