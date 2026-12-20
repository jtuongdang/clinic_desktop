package vn.clinicmanagement.domain.attendance.repository;

import vn.clinicmanagement.domain.attendance.CaTruc;
import vn.clinicmanagement.domain.attendance.ChamCong;
import vn.clinicmanagement.domain.attendance.DieuChinhChamCong;
import vn.clinicmanagement.domain.attendance.LichLamViec;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Khế ước lưu trữ và truy vấn dữ liệu ca trực, lịch làm việc và chấm công.
 */
public interface IChamCongRepository {
    Optional<LichLamViec> getLichLamViecTheoMa(int scheduleId);
    List<LichLamViec> getLichLamViecCuaNhanVienTheoKhoangNgay(int employeeId, LocalDate fromDate, LocalDate toDate);
    void saveLichLamViec(LichLamViec schedule);

    Optional<CaTruc> getCaTrucTheoMa(int shiftId);
    void saveCaTruc(CaTruc shift);

    Optional<ChamCong> getBanGhiChamCongTheoMa(int attendanceId);
    Optional<ChamCong> getBanGhiChamCongTheoLichLamViec(int scheduleId);
    List<ChamCong> getChamCongCuaNhanVienTheoKhoangNgay(int employeeId, LocalDate fromDate, LocalDate toDate);
    ChamCong saveBanGhiChamCong(ChamCong attendance);

    void saveDieuChinhChamCong(DieuChinhChamCong adjustment);
    List<DieuChinhChamCong> getDieuChinhTheoBanGhiChamCong(int attendanceId);
}
