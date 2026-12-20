package vn.clinicmanagement.application.attendance.interfaces;

import vn.clinicmanagement.application.attendance.audit.ChamCongKiemToanNhapLieu;

import java.time.Instant;

/**
 * Cổng ghi nhận nhật ký kiểm toán cho phân hệ Chấm công & Ca trực.
 */
public interface IChamCongKiemToanWriter {
    void recordNhatKyChamCong(ChamCongKiemToanNhapLieu entry);

    default void recordNhatKyChamCong(String action, int actorEmployeeId, int attendanceId, String reason) {
        recordNhatKyChamCong(new ChamCongKiemToanNhapLieu(action, actorEmployeeId, attendanceId, reason, Instant.now()));
    }
}
