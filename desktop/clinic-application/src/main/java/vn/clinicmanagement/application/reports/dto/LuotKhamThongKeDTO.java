package vn.clinicmanagement.application.reports.dto;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * DTO tổng hợp thống kê lượt khám bệnh và phân bố khoa/phòng (RPT-01).
 * Cung cấp tỷ lệ hoàn tất, phân bố theo khoa phòng và theo trạng thái.
 */
public class LuotKhamThongKeDTO {

    private final LocalDate tuNgayThanhVien;
    private final LocalDate denNgayThanhVien;
    private final long tongCacLuotKhamThanhVien;
    private final long daHoanTatCacLuotKham;
    private final long dangChoCacLuotKham;
    private final long inTienDoCacLuotKham;
    private final long daHuyCacLuotKham;
    private final double tyLeHoanTatThanhVien;
    private final Map<String, Long> khoaBangChiTietThanhVien;
    private final Map<String, Long> trangThaiBangChiTietThanhVien;
    private final List<LuotKhamThongKeMatHangDTO> cacPhanTuThanhVien;

    public LuotKhamThongKeDTO(LocalDate fromDate, LocalDate toDate,
                              long totalVisits, long completedVisits,
                              long waitingVisits, long inProgressVisits,
                              long cancelledVisits, double completionRate,
                              Map<String, Long> departmentBreakdown,
                              Map<String, Long> statusBreakdown,
                              List<LuotKhamThongKeMatHangDTO> items) {
        this.tuNgayThanhVien = fromDate;
        this.denNgayThanhVien = toDate;
        this.tongCacLuotKhamThanhVien = totalVisits;
        this.daHoanTatCacLuotKham = completedVisits;
        this.dangChoCacLuotKham = waitingVisits;
        this.inTienDoCacLuotKham = inProgressVisits;
        this.daHuyCacLuotKham = cancelledVisits;
        this.tyLeHoanTatThanhVien = completionRate;
        this.khoaBangChiTietThanhVien = departmentBreakdown != null ? Map.copyOf(departmentBreakdown) : Map.of();
        this.trangThaiBangChiTietThanhVien = statusBreakdown != null ? Map.copyOf(statusBreakdown) : Map.of();
        this.cacPhanTuThanhVien = items != null ? List.copyOf(items) : List.of();
    }

    public LocalDate getFromDate() { return tuNgayThanhVien; }
    public LocalDate fromDate() { return tuNgayThanhVien; }

    public LocalDate getToDate() { return denNgayThanhVien; }
    public LocalDate toDate() { return denNgayThanhVien; }

    public long getTotalVisits() { return tongCacLuotKhamThanhVien; }
    public long totalVisits() { return tongCacLuotKhamThanhVien; }

    public long getCompletedVisits() { return daHoanTatCacLuotKham; }
    public long completedVisits() { return daHoanTatCacLuotKham; }

    public long getWaitingVisits() { return dangChoCacLuotKham; }
    public long waitingVisits() { return dangChoCacLuotKham; }

    public long getInProgressVisits() { return inTienDoCacLuotKham; }
    public long printProgressVisits() { return inTienDoCacLuotKham; }

    public long getCancelledVisits() { return daHuyCacLuotKham; }
    public long cancelledVisits() { return daHuyCacLuotKham; }

    public double getCompletionRate() { return tyLeHoanTatThanhVien; }
    public double completionRate() { return tyLeHoanTatThanhVien; }

    public Map<String, Long> getDepartmentBreakdown() { return khoaBangChiTietThanhVien; }
    public Map<String, Long> departmentBreakdown() { return khoaBangChiTietThanhVien; }

    public Map<String, Long> getStatusBreakdown() { return trangThaiBangChiTietThanhVien; }
    public Map<String, Long> statusBreakdown() { return trangThaiBangChiTietThanhVien; }

    public List<LuotKhamThongKeMatHangDTO> getItems() { return cacPhanTuThanhVien; }
    public List<LuotKhamThongKeMatHangDTO> items() { return cacPhanTuThanhVien; }
}
