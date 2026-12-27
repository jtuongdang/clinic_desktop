package vn.clinicmanagement.application.examination.update;

import java.time.LocalDateTime;

public record UpdateEMRLamSangRecordBienNhan(
        int idLuotKham,
        boolean hoSoDienTuDaKhoa,
        LocalDateTime thoiDiemCapNhat
) {}
