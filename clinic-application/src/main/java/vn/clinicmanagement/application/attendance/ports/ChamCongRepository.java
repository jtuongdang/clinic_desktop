package vn.clinicmanagement.application.attendance.ports;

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
public interface ChamCongRepository {
    Optional<LichLamViec> layLichLamViecTheoMa(int scheduleId);
    List<LichLamViec> layLichLamViecCuaNhanVienTheoKhoangNgay(int employeeId, LocalDate fromDate, LocalDate toDate);
    void luuLichLamViec(LichLamViec schedule);

    Optional<CaTruc> layCaTrucTheoMa(int shiftId);
    void luuCaTruc(CaTruc shift);

    Optional<ChamCong> layBanGhiChamCongTheoMa(int attendanceId);
    Optional<ChamCong> layBanGhiChamCongTheoLichLamViec(int scheduleId);
    List<ChamCong> layChamCongCuaNhanVienTheoKhoangNgay(int employeeId, LocalDate fromDate, LocalDate toDate);
    ChamCong luuBanGhiChamCong(ChamCong attendance);

    void luuDieuChinhChamCong(DieuChinhChamCong adjustment);
    List<DieuChinhChamCong> layDieuChinhTheoBanGhiChamCong(int attendanceId);
}
