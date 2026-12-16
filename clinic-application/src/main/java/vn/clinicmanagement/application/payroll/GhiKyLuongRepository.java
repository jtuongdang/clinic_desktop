package vn.clinicmanagement.application.payroll;

import vn.clinicmanagement.application.common.KetQua;

import java.math.BigDecimal;
import java.time.YearMonth;

/** Ghi bảng lương theo tháng trong giao dịch do lớp ứng dụng quản lý. */
public interface GhiKyLuongRepository {
    KetQua<Integer> calculate(YearMonth month, int actorId);
    KetQua<Integer> setClosed(int periodId, boolean closed, int actorId);
    KetQua<Integer> adjust(int lineId, BigDecimal allowanceOverride, BigDecimal commissionOverride,
                           BigDecimal deduction, int actorId);
}
