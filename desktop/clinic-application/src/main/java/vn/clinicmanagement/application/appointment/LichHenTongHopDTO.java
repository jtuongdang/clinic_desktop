package vn.clinicmanagement.application.appointment;

import vn.clinicmanagement.domain.common.enums.TrangThaiLichHen;

import java.time.LocalDateTime;

/**
 * DTO tổng hợp thông tin lịch hẹn sắp tới.
 */
public record LichHenTongHopDTO(
        // Mã lịch hẹn
        int idLichHen,
        // Mã bác sĩ phụ trách
        int idBacSi,
        // Mã cơ sở khám
        int idCoSo,
        // Mã khoa phòng nếu có
        Integer idKhoa,
        // Thời gian bắt đầu lịch hẹn
        LocalDateTime gioBatDau,
        // Thời gian kết thúc lịch hẹn
        LocalDateTime gioKetThuc,
        // Trạng thái lịch hẹn
        String trangThai,
        // Lý do đặt lịch
        String lyDo,
        // Nguồn tiếp nhận lịch hẹn
        String nguonDatLich) {

    public LichHenTongHopDTO(
            int appointmentId,
            int doctorId,
            int facilityId,
            Integer departmentId,
            LocalDateTime startTime,
            LocalDateTime endTime,
            TrangThaiLichHen status,
            String reason,
            String bookingSource) {
        this(
                appointmentId,
                doctorId,
                facilityId,
                departmentId,
                startTime,
                endTime,
                status != null ? status.name() : null,
                reason,
                bookingSource);
    }
}
