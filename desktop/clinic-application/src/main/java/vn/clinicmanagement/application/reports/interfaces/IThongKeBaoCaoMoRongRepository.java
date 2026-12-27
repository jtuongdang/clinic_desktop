package vn.clinicmanagement.application.reports.interfaces;

import java.time.LocalDate;
import java.util.List;

/**
 * Nguồn dữ liệu thống kê mở rộng cho Báo Cáo Thống Kê:
 * - Tỷ lệ bệnh tật theo nhóm ICD-10
 * - Hiệu suất phục vụ theo bác sĩ
 * Mỗi phần tử Object[] tương ứng 7 cột bảng báo cáo:
 * {STT, Chỉ tiêu/Hạng mục, Đơn vị tính, Kỳ trước, Kỳ này, Tăng/Giảm (%), Ghi chú}
 */
public interface IThongKeBaoCaoMoRongRepository {
    List<Object[]> getThongKeChanDoanIcd10(LocalDate fromDate, LocalDate toDate, int facilityId, Integer deptId);

    List<Object[]> getThongKeNangSuatBacSi(LocalDate fromDate, LocalDate toDate, int facilityId, Integer deptId);
}
