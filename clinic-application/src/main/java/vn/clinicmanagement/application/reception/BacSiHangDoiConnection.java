package vn.clinicmanagement.application.reception;

import java.time.LocalDate;
import java.util.List;

/**
 * Cổng đọc hàng đợi nhóm bác sĩ đang hoạt động.
 */
public interface BacSiHangDoiConnection {
    List<TiepDonHangDoiMatHang> getActiveDoctorQueue(LocalDate date, int facilityId, int departmentId);

    /**
     * Đọc hàng đợi bác sĩ đang hoạt động kèm các lượt khám tồn đọng chưa hoàn thành từ tối đa {@code carryOverDays} ngày trước đó.
     */
    default List<TiepDonHangDoiMatHang> getActiveDoctorQueueWithCarryOver(LocalDate date, int facilityId,
                                                                         int departmentId, int carryOverDays) {
        return getActiveDoctorQueue(date, facilityId, departmentId);
    }
}
