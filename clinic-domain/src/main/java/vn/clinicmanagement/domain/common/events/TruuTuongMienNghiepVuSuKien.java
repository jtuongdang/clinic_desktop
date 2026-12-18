package vn.clinicmanagement.domain.common.events;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.UUID;

public abstract class TruuTuongMienNghiepVuSuKien implements IMienNghiepVuSuKien {
    private final UUID maSuKienThanhVien = UUID.randomUUID();
    private final LocalDateTime thoiDiemXayRa;

    protected TruuTuongMienNghiepVuSuKien() {
        this(Clock.systemUTC());
    }

    protected TruuTuongMienNghiepVuSuKien(Clock clock) {
        Clock suKienDongHo = Objects.requireNonNull(clock, "clock must not be null");
        this.thoiDiemXayRa = LocalDateTime.ofInstant(suKienDongHo.instant(), ZoneOffset.UTC);
    }

    @Override
    public UUID getEventId() { return maSuKienThanhVien; }
    @Override
    public LocalDateTime getOccurredOn() { return thoiDiemXayRa; }
}
