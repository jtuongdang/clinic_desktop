package vn.clinicmanagement.domain.inventory.valueobjects;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Value Object bất biến biểu diễn số lô và hạn sử dụng của tồn kho dược/vật tư. */
public record ThongTinLoHang(String soLo, LocalDate hanSuDung) implements Serializable {
    public ThongTinLoHang {
        soLo = soLo != null ? soLo.trim() : "";
    }

    public boolean isDaHetHanTai(LocalDate date) {
        return date != null && hanSuDung != null && hanSuDung.isBefore(date);
    }

    public boolean sapHetHanTrongSoNgay(LocalDate date, int thresholdDays) {
        if (date == null || hanSuDung == null || isDaHetHanTai(date)) return false;
        return ChronoUnit.DAYS.between(date, hanSuDung) <= thresholdDays;
    }
}
