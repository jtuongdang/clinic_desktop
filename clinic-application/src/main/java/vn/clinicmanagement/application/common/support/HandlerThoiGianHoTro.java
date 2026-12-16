package vn.clinicmanagement.application.common.support;

import java.time.LocalDate;

/**
 * Tiện ích chuẩn hóa và kiểm tra khoảng thời gian truy vấn báo cáo/lịch/chấm công.
 */
public final class HandlerThoiGianHoTro {
    private HandlerThoiGianHoTro() {}

    public static LocalDate resolveFromDate(LocalDate fromDate) {
        return fromDate != null ? fromDate : LocalDate.now().withDayOfMonth(1);
    }

    public static LocalDate resolveToDate(LocalDate toDate) {
        return toDate != null ? toDate : LocalDate.now();
    }

    public static boolean isInvalidRange(LocalDate fromDate, LocalDate toDate) {
        return fromDate != null && toDate != null && fromDate.isAfter(toDate);
    }
}
