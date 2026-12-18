package vn.clinicmanagement.application.attendance;

import vn.clinicmanagement.application.attendance.ports.ChamCongRepository;

import vn.clinicmanagement.domain.attendance.CaTruc;
import vn.clinicmanagement.domain.attendance.ChamCong;
import vn.clinicmanagement.domain.attendance.DieuChinhChamCong;
import vn.clinicmanagement.domain.attendance.LichLamViec;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Triển khai in-memory giả lập kho lưu trữ phục vụ 100% kiểm thử cách ly không chạm CSDL.
 */
public class InBoNhoChamCongRepository implements ChamCongRepository {

    public final Map<Integer, LichLamViec> cacLichLamViecThanhVien = new ConcurrentHashMap<>();
    public final Map<Integer, CaTruc> cacCaTruc = new ConcurrentHashMap<>();
    public final Map<Integer, ChamCong> cacLuotChamCongThanhVien = new ConcurrentHashMap<>();
    public final Map<Integer, DieuChinhChamCong> cacDieuChinhThanhVien = new ConcurrentHashMap<>();

    private final AtomicInteger lichLamViecIdBoDem = new AtomicInteger(100);
    private final AtomicInteger caTrucIdBoDem = new AtomicInteger(200);
    private final AtomicInteger chamCongIdBoDem = new AtomicInteger(300);
    private final AtomicInteger dieuChinhIdBoDem = new AtomicInteger(400);

    @Override
    public Optional<LichLamViec> getScheduleById(int scheduleId) {
        return Optional.ofNullable(cacLichLamViecThanhVien.get(scheduleId));
    }

    @Override
    public List<LichLamViec> getSchedulesByEmployeeAndDateRange(int employeeId, LocalDate fromDate, LocalDate toDate) {
        List<LichLamViec> ketQua = new ArrayList<>();
        for (LichLamViec s : cacLichLamViecThanhVien.values()) {
            if (s.getMaNhanVien() == employeeId && s.getNgayLamViec() != null) {
                if (!s.getNgayLamViec().isBefore(fromDate) && !s.getNgayLamViec().isAfter(toDate)) {
                    ketQua.add(s);
                }
            }
        }
        return ketQua;
    }

    @Override
    public void saveSchedule(LichLamViec schedule) {
        if (schedule.getId() == null || schedule.getId() <= 0) {
            schedule.setId(lichLamViecIdBoDem.incrementAndGet());
        }
        cacLichLamViecThanhVien.put(schedule.getId(), schedule);
    }

    @Override
    public Optional<CaTruc> getShiftById(int shiftId) {
        return Optional.ofNullable(cacCaTruc.get(shiftId));
    }

    @Override
    public void saveShift(CaTruc shift) {
        if (shift.getId() == null || shift.getId() <= 0) {
            shift.setId(caTrucIdBoDem.incrementAndGet());
        }
        cacCaTruc.put(shift.getId(), shift);
    }

    @Override
    public Optional<ChamCong> getAttendanceById(int attendanceId) {
        return Optional.ofNullable(cacLuotChamCongThanhVien.get(attendanceId));
    }

    @Override
    public Optional<ChamCong> getAttendanceByScheduleId(int scheduleId) {
        return cacLuotChamCongThanhVien.values().stream()
                .filter(a -> a.getMaLichLamViec() == scheduleId)
                .findFirst();
    }

    @Override
    public List<ChamCong> getAttendanceByEmployeeAndDateRange(int employeeId, LocalDate fromDate, LocalDate toDate) {
        List<ChamCong> ketQua = new ArrayList<>();
        for (ChamCong a : cacLuotChamCongThanhVien.values()) {
            LichLamViec sch = cacLichLamViecThanhVien.get(a.getMaLichLamViec());
            if (sch != null && sch.getMaNhanVien() == employeeId && sch.getNgayLamViec() != null) {
                if (!sch.getNgayLamViec().isBefore(fromDate) && !sch.getNgayLamViec().isAfter(toDate)) {
                    ketQua.add(a);
                }
            }
        }
        return ketQua;
    }

    @Override
    public ChamCong saveAttendance(ChamCong attendance) {
        if (attendance.getId() == null || attendance.getId() <= 0) {
            attendance.setId(chamCongIdBoDem.incrementAndGet());
        }
        cacLuotChamCongThanhVien.put(attendance.getId(), attendance);
        return attendance;
    }

    @Override
    public void saveAdjustment(DieuChinhChamCong adjustment) {
        if (adjustment.getId() == null || adjustment.getId() <= 0) {
            adjustment.setId(dieuChinhIdBoDem.incrementAndGet());
        }
        cacDieuChinhThanhVien.put(adjustment.getId(), adjustment);
    }

    @Override
    public List<DieuChinhChamCong> getAdjustmentsByAttendanceId(int attendanceId) {
        List<DieuChinhChamCong> ketQua = new ArrayList<>();
        for (DieuChinhChamCong d : cacDieuChinhThanhVien.values()) {
            if (d.getMaChamCong() == attendanceId) {
                ketQua.add(d);
            }
        }
        return ketQua;
    }
}
