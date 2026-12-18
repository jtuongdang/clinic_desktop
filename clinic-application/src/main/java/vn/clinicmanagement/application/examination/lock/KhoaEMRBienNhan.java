package vn.clinicmanagement.application.examination.lock;

import java.time.LocalDateTime;

public record KhoaEMRBienNhan(
        int idLuotKham,
        boolean hoSoDienTuDaKhoa,
        LocalDateTime thoiDiemKhoa,
        Integer nguoiKhoa,
        String chuKy) {
}
