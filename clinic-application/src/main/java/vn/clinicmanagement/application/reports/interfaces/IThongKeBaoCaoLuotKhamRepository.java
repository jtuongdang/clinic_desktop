package vn.clinicmanagement.application.reports.interfaces;

import vn.clinicmanagement.domain.examination.LuotKham;

import java.time.LocalDate;
import java.util.List;

/**
 * Cổng giao tiếp nguồn dữ liệu lượt khám (Application Port).
 */
@FunctionalInterface
public interface IThongKeBaoCaoLuotKhamRepository {
    List<LuotKham> getLuotKhamTheoKhoangNgay(LocalDate fromDate, LocalDate toDate, Integer facilityId, Integer departmentId);
}
