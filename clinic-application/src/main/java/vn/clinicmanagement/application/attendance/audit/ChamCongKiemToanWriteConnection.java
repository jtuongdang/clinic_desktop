package vn.clinicmanagement.application.attendance.audit;

import java.time.Instant;

/**
 * Cổng ghi nhận nhật ký kiểm toán cho phân hệ Chấm công & Ca trực.
 */
public interface ChamCongKiemToanWriteConnection {
    void ghiNhatKyChamCong(ChamCongKiemToanNhapLieu entry);

    default void ghiNhatKyChamCong(String action, int actorEmployeeId, int attendanceId, String reason) {
        ghiNhatKyChamCong(new ChamCongKiemToanNhapLieu(action, actorEmployeeId, attendanceId, reason, Instant.now()));
    }
}
