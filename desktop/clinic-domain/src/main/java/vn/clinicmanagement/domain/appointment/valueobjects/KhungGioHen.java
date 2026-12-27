package vn.clinicmanagement.domain.appointment.valueobjects;

import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDateTime;

/** Value Object bất biến biểu diễn khung giờ lịch hẹn khám bệnh. */
public record KhungGioHen(LocalDateTime batDau, LocalDateTime ketThuc) implements Serializable {
    public KhungGioHen {
        if (batDau != null && ketThuc != null && !ketThuc.isAfter(batDau)) {
            throw new IllegalArgumentException("Thời gian kết thúc lịch hẹn phải sau thời gian bắt đầu.");
        }
    }

    public long thoiLuongPhut() {
        if (batDau == null || ketThuc == null) return 0L;
        return Duration.between(batDau, ketThuc).toMinutes();
    }

    public boolean hasTrungVoi(KhungGioHen other) {
        if (other == null || batDau == null || ketThuc == null || other.batDau == null || other.ketThuc == null) {
            return false;
        }
        return batDau.isBefore(other.ketThuc) && other.batDau.isBefore(ketThuc);
    }
}
