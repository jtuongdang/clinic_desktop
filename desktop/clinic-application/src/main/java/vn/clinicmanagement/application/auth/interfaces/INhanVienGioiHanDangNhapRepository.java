package vn.clinicmanagement.application.auth.interfaces;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Cổng lưu trạng thái giới hạn tần suất đăng nhập trong phạm vi giao dịch.
 */
public interface INhanVienGioiHanDangNhapRepository {
    Optional<Snapshot> lockTaiKhoanDeCapNhat(int employeeId);

    void recordDangNhapThatBai(int employeeId, LocalDateTime windowStartedAt, int failureCount, int delaySeconds);

    void resetTrangThaiDangNhap(int employeeId);

    record Snapshot(
            LocalDateTime thoiDiemHienTaiCoSoDuLieu,
            LocalDateTime thoiDiemMoCuaSo,
            int soLanThatBai,
            LocalDateTime thoiDiemThatBaiGanNhat,
            int soGiayTre,
            LocalDateTime thoiDiemDuocPhepTiepTheo) {}
}
