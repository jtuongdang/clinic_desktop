package vn.clinicmanagement.domain.attendance;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Quy tắc xác định thời gian ca và khoảng cho phép chấm công. */
public final class QuyTacChamCongTheoCa {
    public static final Duration CHO_PHEP_VAO_SOM = Duration.ofMinutes(60);
    public static final Duration CHO_PHEP_RA_MUON = Duration.ofMinutes(30);

    private QuyTacChamCongTheoCa() {}

    public static LocalDateTime ketThuc(LocalDate ngay, LocalTime batDau, LocalTime ketThuc) {
        LocalDate ngayKetThuc = ketThuc.isAfter(batDau) ? ngay : ngay.plusDays(1);
        return ngayKetThuc.atTime(ketThuc);
    }

    public static boolean duocCheckIn(LocalDate ngay, LocalTime batDau, LocalTime ketThuc, LocalDateTime hienTai) {
        return !hienTai.isBefore(ngay.atTime(batDau).minus(CHO_PHEP_VAO_SOM))
                && hienTai.isBefore(ketThuc(ngay, batDau, ketThuc));
    }

    public static boolean thieuCheckOut(LocalDate ngay, LocalTime batDau, LocalTime ketThuc,
                                          LocalDateTime gioVao, LocalDateTime gioRa, LocalDateTime hienTai) {
        return gioVao != null && gioRa == null
                && hienTai.isAfter(ketThuc(ngay, batDau, ketThuc).plus(CHO_PHEP_RA_MUON));
    }

    public static boolean duocCheckOut(LocalDate ngay, LocalTime batDau, LocalTime ketThuc,
                                       LocalDateTime gioVao, LocalDateTime gioRa, LocalDateTime hienTai) {
        return gioVao != null && gioRa == null && !hienTai.isBefore(gioVao)
                && !thieuCheckOut(ngay, batDau, ketThuc, gioVao, gioRa, hienTai);
    }
}
