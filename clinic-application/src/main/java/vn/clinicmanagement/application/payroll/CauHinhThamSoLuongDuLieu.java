package vn.clinicmanagement.application.payroll;

import java.math.BigDecimal;

/** Một dòng cấu hình tham số lương (mặc định chung hoặc theo vai trò/khoa). */
public record CauHinhThamSoLuongDuLieu(
        int id,
        Integer roleId,
        String roleName,
        Integer departmentId,
        String departmentName,
        BigDecimal examVisitRate,
        BigDecimal standardWorkDays,
        BigDecimal standardWorkHours,
        BigDecimal overtimeMultiplier,
        BigDecimal onCallShiftAllowance,
        BigDecimal perfectAttendanceBonus,
        BigDecimal socialInsuranceRate,
        boolean active
) {
    public static final BigDecimal DEFAULT_SOCIAL_INSURANCE_RATE = new BigDecimal("0.1050");
}
