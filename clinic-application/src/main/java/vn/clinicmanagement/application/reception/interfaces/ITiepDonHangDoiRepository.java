package vn.clinicmanagement.application.reception.interfaces;

import vn.clinicmanagement.application.reception.queue.PhongKhamPhongHangDoiTongHop;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;
import vn.clinicmanagement.application.reception.queue.TiepDonLichSuKhamMatHang;

import vn.clinicmanagement.application.reception.register.TiepDonKhamGia;

import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Cổng lưu lượt khám tiếp đón và đọc hàng đợi tiếp đón hiện tại.
 */
public interface ITiepDonHangDoiRepository {
    LuotKham dangKyLuotKham(int patientId, int facilityId, int departmentId, int roomId,
                           String registrationType, String reason, DoiTuongKham payerType,
                           boolean priority, int createdBy);
    default LuotKham dangKyLuotKham(int patientId, int facilityId, int departmentId, int roomId,
                                   Integer serviceId, String registrationType, String reason,
                                   DoiTuongKham payerType, boolean priority, int createdBy) {
        return dangKyLuotKham(patientId, facilityId, departmentId, roomId,
                registrationType, reason, payerType, priority, createdBy);
    }
    /** Đọc giá đã chốt trong giao dịch đăng ký để lập hóa đơn theo giá lịch sử. */
    default Optional<TiepDonKhamGia> getGiaDichVuTiepDon(int visitId, int serviceId) {
        return Optional.empty();
    }
    List<TiepDonHangDoiMatHang> getHangDoiTiepDon(LocalDate date, int facilityId, int departmentId);
    /** Lấy hàng đợi theo khoảng ngày khám (fromDate..toDate) cho một khoa. */
    default List<TiepDonHangDoiMatHang> getHangDoiTiepDon(LocalDate fromDate, LocalDate toDate, int facilityId, int departmentId) {
        return getHangDoiTiepDon(fromDate != null ? fromDate : LocalDate.now(), facilityId, departmentId);
    }
    /** Lấy danh sách lượt khám trong ngày toàn cơ sở (phục vụ quầy Thu Ngân thu tập trung). */
    default List<TiepDonHangDoiMatHang> getHangDoiVienPhiToanCoSo(LocalDate date, int facilityId) {
        return List.of();
    }
    /** Lấy danh sách lượt khám theo khoảng ngày toàn cơ sở (phục vụ quầy Thu Ngân lọc động). */
    default List<TiepDonHangDoiMatHang> getHangDoiVienPhiToanCoSo(LocalDate fromDate, LocalDate toDate, int facilityId) {
        return getHangDoiVienPhiToanCoSo(fromDate != null ? fromDate : LocalDate.now(), facilityId);
    }
    List<PhongKhamPhongHangDoiTongHop> getTongHopPhongKhamTheoNgay(LocalDate date, int facilityId, int departmentId);
    /** Thống kê tất cả phòng khám trong cơ sở (phục vụ Lễ tân tiếp đón toàn cơ sở). */
    default List<PhongKhamPhongHangDoiTongHop> getTongHopPhongKhamToanCoSo(LocalDate date, int facilityId) {
        return List.of();
    }
    default List<TiepDonLichSuKhamMatHang> getLichSuLuotKhamBenhNhan(int patientId, int facilityId, int departmentId) {
        return List.of();
    }
}
