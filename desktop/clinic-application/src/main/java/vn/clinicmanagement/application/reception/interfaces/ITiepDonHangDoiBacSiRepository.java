package vn.clinicmanagement.application.reception.interfaces;

import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;

import java.time.LocalDate;
import java.util.List;

/**
 * Cổng đọc hàng đợi nhóm bác sĩ đang hoạt động.
 */
public interface ITiepDonHangDoiBacSiRepository {
    List<TiepDonHangDoiMatHang> getHangDoiBacSiDangHoatDong(LocalDate date, int facilityId, int departmentId);

    /**
     * Đọc hàng đợi bác sĩ đang hoạt động kèm các lượt khám tồn đọng chưa hoàn thành từ tối đa {@code carryOverDays} ngày trước đó.
     */
    default List<TiepDonHangDoiMatHang> getHangDoiBacSiKemLuotTon(LocalDate date, int facilityId,
                                                                         int departmentId, int carryOverDays) {
        return getHangDoiBacSiDangHoatDong(date, facilityId, departmentId);
    }
}
