package vn.clinicmanagement.application.hr.interfaces;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/** Cổng đọc/ghi ca trực, lịch làm việc và bảng chấm công nhân sự. */
public interface INhanSuLichChamCongRepository extends INhanSuPhamViRepository {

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

    List<AttendanceRow> getBangChamCongTheoThang(int facilityId, int month, int year);

    void recordVaoCaHoacRaCa(int employeeId, int facilityId, boolean checkOut, int actorId);

    record CaChamCong(int idLich, String tenCa, LocalDate ngay, LocalTime batDau, LocalTime ketThuc) {
        @Override public String toString() {
            return tenCa + " (" + ngay + " " + batDau + " – " + ketThuc + ")";
        }
    }

    default List<CaChamCong> getCaCoTheChamCong(int employeeId, int facilityId, boolean checkOut) {
        return List.of();
    }

    default void recordVaoCaHoacRaCa(int employeeId, int facilityId, boolean checkOut, int actorId, Integer scheduleId) {
        if (scheduleId != null) throw new UnsupportedOperationException("Chưa hỗ trợ chọn ca.");
        recordVaoCaHoacRaCa(employeeId, facilityId, checkOut, actorId);
    }

    default List<ShiftOption> getDanhSachCaTruc() { return List.of(); }

    default List<RoomOption> getDanhSachPhongKham(int facilityId) { return List.of(); }

    default List<ScheduleRow> getDanhSachLichLamViec(int facilityId, int month, int year) { return List.of(); }

    default void createLichLamViec(int employeeId, int shiftId, int facilityId, Integer departmentId, Integer roomId,
                                LocalDate workDate, String note, int actorId) {}

    /** Ngày đã được duyệt nghỉ trong khoảng; xếp lịch hàng loạt bỏ qua các ngày này. */
    default List<LocalDate> getNgayNghiPhep(int employeeId, LocalDate fromDate, LocalDate toDate) { return List.of(); }

    default void deleteLichLamViec(int scheduleId, int actorId) {}

    default void adjustBanGhiChamCong(int attendanceId, LocalDateTime checkIn, LocalDateTime checkOut, String status, int actorId) {}

    default List<ShiftTypeOption> getDanhSachLoaiCaTruc() { return List.of(); }

    default List<ShiftDetail> getToanBoCaTruc() { return List.of(); }

    default void saveCaTruc(ShiftDetail shift, int actorId) {}

    default int createLichLamViecHangLoat(int employeeId, int shiftId, int facilityId, Integer departmentId, Integer roomId,
                                    LocalDate fromDate, LocalDate toDate, boolean skipSundays, String note, int actorId) {
        int soLuong = 0;
        LocalDate d = fromDate;
        while (!d.isAfter(toDate)) {
            if (!skipSundays || d.getDayOfWeek() != DayOfWeek.SUNDAY) {
                createLichLamViec(employeeId, shiftId, facilityId, departmentId, roomId, d, note, actorId);
                soLuong++;
            }
            d = d.plusDays(1);
        }
        return soLuong;
    }
}
