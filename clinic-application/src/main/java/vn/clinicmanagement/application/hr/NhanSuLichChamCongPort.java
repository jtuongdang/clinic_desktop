package vn.clinicmanagement.application.hr;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/** Cổng đọc/ghi ca trực, lịch làm việc và bảng chấm công nhân sự. */
public interface NhanSuLichChamCongPort {

    record ShiftOption(int id, String name, LocalTime startTime, LocalTime endTime) {
        @Override
        public String toString() {
            return name + " (" + startTime + " - " + endTime + ")";
        }
    }

    record ShiftTypeOption(int id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    record ShiftDetail(int id, int shiftTypeId, String shiftTypeName, String name, LocalTime startTime, LocalTime endTime, boolean active) {}

    record RoomOption(int id, int departmentId, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    record ScheduleRow(
            int id,
            int employeeId,
            String maNhanVien,
            String employeeName,
            int shiftId,
            String shiftName,
            LocalTime startTime,
            LocalTime endTime,
            String departmentName,
            String roomName,
            LocalDate workDate,
            String status,
            String note
    ) {}

    record AttendanceRow(
            int id,
            String maNhanVien,
            String fullName,
            LocalDate workDate,
            String shiftName,
            LocalDateTime checkIn,
            LocalDateTime checkOut,
            String status,
            BigDecimal hoursWorked,
            BigDecimal lateHours
    ) {}

    List<AttendanceRow> listAttendance(int facilityId, int month, int year);

    void recordCheckInOrOut(int employeeId, int facilityId, boolean checkOut, int actorId);

    default List<ShiftOption> listShifts() { return List.of(); }

    default List<RoomOption> listRooms(int facilityId) { return List.of(); }

    default List<ScheduleRow> listSchedules(int facilityId, int month, int year) { return List.of(); }

    default void createSchedule(int employeeId, int shiftId, int facilityId, Integer departmentId, Integer roomId,
                                LocalDate workDate, String note, int actorId) {}

    default void deleteSchedule(int scheduleId, int actorId) {}

    default void adjustAttendance(int attendanceId, LocalDateTime checkIn, LocalDateTime checkOut, String status, int actorId) {}

    default List<ShiftTypeOption> listShiftTypes() { return List.of(); }

    default List<ShiftDetail> listAllShifts() { return List.of(); }

    default void saveShift(ShiftDetail shift, int actorId) {}

    default int createScheduleBatch(int employeeId, int shiftId, int facilityId, Integer departmentId, Integer roomId,
                                    LocalDate fromDate, LocalDate toDate, boolean skipSundays, String note, int actorId) {
        int count = 0;
        LocalDate d = fromDate;
        while (!d.isAfter(toDate)) {
            if (!skipSundays || d.getDayOfWeek() != DayOfWeek.SUNDAY) {
                createSchedule(employeeId, shiftId, facilityId, departmentId, roomId, d, note, actorId);
                count++;
            }
            d = d.plusDays(1);
        }
        return count;
    }
}
