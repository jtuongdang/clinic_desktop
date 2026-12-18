package vn.clinicmanagement.application.hr.ports;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/** Cổng đọc/ghi ca trực, lịch làm việc và bảng chấm công nhân sự. */
public interface NhanSuLichChamCongPort {

    record ShiftOption(int id, String ten, LocalTime gioBatDau, LocalTime gioKetThuc) {
        @Override
        public String toString() {
            return ten + " (" + gioBatDau + " - " + gioKetThuc + ")";
        }
    }

    record ShiftTypeOption(int id, String ten) {
        @Override
        public String toString() {
            return ten;
        }
    }

    record ShiftDetail(int id, int idLoaiCaTruc, String tenLoaiCaTruc, String ten, LocalTime gioBatDau, LocalTime gioKetThuc, boolean dangHoatDong) {}

    record RoomOption(int id, int idKhoa, String ten) {
        @Override
        public String toString() {
            return ten;
        }
    }

    record ScheduleRow(
            int id,
            int idNhanVien,
            String maNhanVien,
            String tenNhanVien,
            int idCaTruc,
            String tenCaTruc,
            LocalTime gioBatDau,
            LocalTime gioKetThuc,
            String tenKhoa,
            String tenPhong,
            LocalDate ngayLamViec,
            String trangThai,
            String ghiChu
    ) {}

    record AttendanceRow(
            int id,
            String maNhanVien,
            String hoTen,
            LocalDate ngayLamViec,
            String tenCaTruc,
            LocalDateTime gioVao,
            LocalDateTime gioRa,
            String trangThai,
            BigDecimal soGioLam,
            BigDecimal soGioDiMuon
    ) {}

    List<AttendanceRow> layBangChamCongTheoThang(int facilityId, int month, int year);

    void ghiNhanVaoCaHoacRaCa(int employeeId, int facilityId, boolean checkOut, int actorId);

    default List<ShiftOption> layDanhSachCaTruc() { return List.of(); }

    default List<RoomOption> layDanhSachPhongKham(int facilityId) { return List.of(); }

    default List<ScheduleRow> layDanhSachLichLamViec(int facilityId, int month, int year) { return List.of(); }

    default void taoLichLamViec(int employeeId, int shiftId, int facilityId, Integer departmentId, Integer roomId,
                                LocalDate workDate, String note, int actorId) {}

    default void xoaLichLamViec(int scheduleId, int actorId) {}

    default void dieuChinhBanGhiChamCong(int attendanceId, LocalDateTime checkIn, LocalDateTime checkOut, String status, int actorId) {}

    default List<ShiftTypeOption> layDanhSachLoaiCaTruc() { return List.of(); }

    default List<ShiftDetail> layToanBoCaTruc() { return List.of(); }

    default void luuCaTruc(ShiftDetail shift, int actorId) {}

    default int taoLichLamViecHangLoat(int employeeId, int shiftId, int facilityId, Integer departmentId, Integer roomId,
                                    LocalDate fromDate, LocalDate toDate, boolean skipSundays, String note, int actorId) {
        int soLuong = 0;
        LocalDate d = fromDate;
        while (!d.isAfter(toDate)) {
            if (!skipSundays || d.getDayOfWeek() != DayOfWeek.SUNDAY) {
                taoLichLamViec(employeeId, shiftId, facilityId, departmentId, roomId, d, note, actorId);
                soLuong++;
            }
            d = d.plusDays(1);
        }
        return soLuong;
    }
}
