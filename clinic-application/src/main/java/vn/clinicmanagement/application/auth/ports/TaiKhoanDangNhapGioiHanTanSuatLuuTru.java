package vn.clinicmanagement.application.auth.ports;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Cổng lưu trạng thái giới hạn tần suất đăng nhập trong phạm vi giao dịch.
 */
public interface TaiKhoanDangNhapGioiHanTanSuatLuuTru {
    Optional<Snapshot> khoaTaiKhoanDeCapNhat(int employeeId);

    void ghiNhanDangNhapThatBai(int employeeId, LocalDateTime windowStartedAt, int failureCount, int delaySeconds);

    void datLaiTrangThaiDangNhap(int employeeId);

    record Snapshot(
            LocalDateTime thoiDiemHienTaiCoSoDuLieu,
            LocalDateTime thoiDiemMoCuaSo,
            int soLanThatBai,
            LocalDateTime thoiDiemThatBaiGanNhat,
            int soGiayTre,
            LocalDateTime thoiDiemDuocPhepTiepTheo) {}
}
