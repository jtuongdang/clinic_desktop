package vn.clinicmanagement.application.attendance.audit;

import java.time.Instant;
import java.util.Objects;

/**
 * Bản ghi kiểm toán sự kiện điều chỉnh chấm công.
 */
public record ChamCongKiemToanNhapLieu(
        String hanhDong,
        int idNhanVienTacDong,
        int idChamCong,
        String lyDo,
        Instant mocThoiGian
) {
    public ChamCongKiemToanNhapLieu {
        Objects.requireNonNull(hanhDong, "action");
        Objects.requireNonNull(lyDo, "reason");
        if (mocThoiGian == null) {
            mocThoiGian = Instant.now();
        }
    }
}
