package vn.clinicmanagement.infrastructure.persistence.identity;

import vn.clinicmanagement.application.hr.NhanSuReadPort;
import vn.clinicmanagement.application.hr.NhanVienVaiTroPhanCong;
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
    private final NhanSuPhanQuyenQueryRepository permissions;
    private final NhanSuHoSoQueryRepository profiles;
    private final NhanSuLichChamCongQueryRepository schedules;
    private final NhanSuLuongQueryRepository payrolls;

    public NhanSuQueryRepository(JdbcConnectionProvider connections) {
        Objects.requireNonNull(connections, "connections");
        this.permissions = new NhanSuPhanQuyenQueryRepository(connections);
        this.profiles = new NhanSuHoSoQueryRepository(connections, permissions);
        this.schedules = new NhanSuLichChamCongQueryRepository(connections);
        this.payrolls = new NhanSuLuongQueryRepository(connections);
    }

    // --- Hồ sơ nhân viên, chức vụ, khoa phòng & mật khẩu ---
    @Override public List<EmployeeRow> listEmployees(int facilityId) { return profiles.listEmployees(facilityId); }
    @Override public List<PositionOption> listPositions() { return profiles.listPositions(); }
    @Override public List<DepartmentOption> listDepartments(int facilityId) { return profiles.listDepartments(facilityId); }
    @Override public EmployeeDetail getEmployeeDetail(int employeeId) { return profiles.getEmployeeDetail(employeeId); }
    @Override public void saveEmployeeDetail(EmployeeDetail detail, char[] newPassword, int actorId) {
        profiles.saveEmployeeDetail(detail, newPassword, null, actorId);
    }
    @Override public void saveEmployeeDetail(EmployeeDetail detail, char[] newPassword, int facilityId, int actorId) {
        profiles.saveEmployeeDetail(detail, newPassword, facilityId, actorId);
    }
    @Override public int createEmployeeDetail(EmployeeDetail detail, char[] password, int facilityId, int actorId) {
        return profiles.createEmployeeDetail(detail, password, facilityId, actorId);
    }
    @Override public void resetEmployeePassword(int employeeId, char[] newPassword, int actorId) {
        profiles.resetEmployeePassword(employeeId, newPassword, actorId);
    }

    // --- Vai trò & ma trận phân quyền ---
    @Override public List<RoleOption> listRoles() { return permissions.listRoles(); }
    @Override public void replaceRoleIds(int employeeId, List<Integer> roleIds) { permissions.replaceRoleIds(employeeId, roleIds); }
    @Override public List<PermissionRow> listRolePermissions(int roleId) { return permissions.listRolePermissions(roleId); }
    @Override public void saveRolePermissions(int roleId, List<PermissionRow> perms, int actorId) {
        permissions.saveRolePermissions(roleId, perms, actorId);
    }
    @Override public boolean hasPermission(String roleName, String phanHe, String hanhDong) {
        return permissions.hasPermission(roleName, phanHe, hanhDong);
    }

    // --- Ca trực, phòng, lịch làm việc & chấm công ---
    @Override public List<AttendanceRow> listAttendance(int facilityId, int month, int year) {
        return schedules.listAttendance(facilityId, month, year);
    }
    @Override public void recordCheckInOrOut(int employeeId, int facilityId, boolean checkOut, int actorId) {
        schedules.recordCheckInOrOut(employeeId, facilityId, checkOut, actorId);
    }
    @Override public void adjustAttendance(int attendanceId, LocalDateTime checkIn, LocalDateTime checkOut, String status, int actorId) {
        schedules.adjustAttendance(attendanceId, checkIn, checkOut, status, actorId);
    }
    @Override public List<ShiftOption> listShifts() { return schedules.listShifts(); }
    @Override public List<ShiftTypeOption> listShiftTypes() { return schedules.listShiftTypes(); }
    @Override public List<ShiftDetail> listAllShifts() { return schedules.listAllShifts(); }
    @Override public void saveShift(ShiftDetail shift, int actorId) { schedules.saveShift(shift, actorId); }
    @Override public List<RoomOption> listRooms(int facilityId) { return schedules.listRooms(facilityId); }
    @Override public List<ScheduleRow> listSchedules(int facilityId, int month, int year) {
        return schedules.listSchedules(facilityId, month, year);
    }
    @Override public void createSchedule(int employeeId, int shiftId, int facilityId, Integer departmentId, Integer roomId,
                                         LocalDate workDate, String note, int actorId) {
        schedules.createSchedule(employeeId, shiftId, facilityId, departmentId, roomId, workDate, note, actorId);
    }
    @Override public int createScheduleBatch(int employeeId, int shiftId, int facilityId, Integer departmentId, Integer roomId,
                                             LocalDate fromDate, LocalDate toDate, boolean skipSundays, String note, int actorId) {
        return schedules.createScheduleBatch(employeeId, shiftId, facilityId, departmentId, roomId, fromDate, toDate, skipSundays, note, actorId);
    }
    @Override public void deleteSchedule(int scheduleId, int actorId) { schedules.deleteSchedule(scheduleId, actorId); }

    // --- Kỳ lương & bảng lương ---
    @Override public List<PayrollPeriodOption> listPayrollPeriods() { return payrolls.listPayrollPeriods(); }
    @Override public List<PayrollPeriodSummary> listPayrollPeriodSummaries() { return payrolls.listPayrollPeriodSummaries(); }
    @Override public List<PayrollRow> listPayroll(int periodId) { return payrolls.listPayroll(periodId); }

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
