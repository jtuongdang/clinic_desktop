package vn.clinicmanagement.application.cls.cancel;

import java.time.LocalDateTime;

public record CancelDichVuYeuCauBienNhan(
        int idChiDinh,
        int idLuotKham,
        String trangThai,
        int nguoiHuy,
        String lyDo,
        LocalDateTime thoiDiemHuy
) {}
