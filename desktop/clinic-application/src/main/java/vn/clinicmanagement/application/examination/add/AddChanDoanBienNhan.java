package vn.clinicmanagement.application.examination.add;

import java.time.LocalDateTime;

public record AddChanDoanBienNhan(
        int idLuotKham,
        String chanDoanDangChu,
        boolean laChinh,
        String loaiChanDoan,
        LocalDateTime thoiDiemThem) {
}
