package vn.clinicmanagement.application.reception.queue;

import vn.clinicmanagement.application.reception.register.TiepDonKhamGia;

import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Cổng lưu lượt khám tiếp đón và đọc hàng đợi tiếp đón hiện tại.
 */
public interface TiepDonHangDoiConnection {
    LuotKham registerVisit(int patientId, int facilityId, int departmentId, int roomId,
                           String registrationType, String reason, DoiTuongKham payerType,
                           boolean priority, int createdBy);
    default LuotKham registerVisit(int patientId, int facilityId, int departmentId, int roomId,
                                   Integer serviceId, String registrationType, String reason,
                                   DoiTuongKham payerType, boolean priority, int createdBy) {
        return registerVisit(patientId, facilityId, departmentId, roomId,
                registrationType, reason, payerType, priority, createdBy);
    }
    /** Đọc giá đã chốt trong giao dịch đăng ký để lập hóa đơn theo giá lịch sử. */
    default Optional<TiepDonKhamGia> layGiaDichVuTiepDon(int visitId, int serviceId) {
        return Optional.empty();
    }
    List<TiepDonHangDoiMatHang> layHangDoiTiepDon(LocalDate date, int facilityId, int departmentId);
    /** Lấy hàng đợi theo khoảng ngày khám (fromDate..toDate) cho một khoa. */
    default List<TiepDonHangDoiMatHang> layHangDoiTiepDon(LocalDate fromDate, LocalDate toDate, int facilityId, int departmentId) {
        return layHangDoiTiepDon(fromDate != null ? fromDate : LocalDate.now(), facilityId, departmentId);
    }
    /** Lấy danh sách lượt khám trong ngày toàn cơ sở (phục vụ quầy Thu Ngân thu tập trung). */
    default List<TiepDonHangDoiMatHang> layHangDoiVienPhiToanCoSo(LocalDate date, int facilityId) {
        return List.of();
    }
    /** Lấy danh sách lượt khám theo khoảng ngày toàn cơ sở (phục vụ quầy Thu Ngân lọc động). */
    default List<TiepDonHangDoiMatHang> layHangDoiVienPhiToanCoSo(LocalDate fromDate, LocalDate toDate, int facilityId) {
        return layHangDoiVienPhiToanCoSo(fromDate != null ? fromDate : LocalDate.now(), facilityId);
    }
    List<PhongKhamPhongHangDoiTongHop> layTongHopPhongKhamTheoNgay(LocalDate date, int facilityId, int departmentId);
    /** Thống kê tất cả phòng khám trong cơ sở (phục vụ Lễ tân tiếp đón toàn cơ sở). */
    default List<PhongKhamPhongHangDoiTongHop> layTongHopPhongKhamToanCoSo(LocalDate date, int facilityId) {
        return List.of();
    }
    default List<TiepDonLichSuKhamMatHang> layLichSuLuotKhamBenhNhan(int patientId, int facilityId, int departmentId) {
        return List.of();
    }
}
