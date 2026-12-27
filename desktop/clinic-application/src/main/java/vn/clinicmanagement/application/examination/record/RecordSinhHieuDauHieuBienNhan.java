package vn.clinicmanagement.application.examination.record;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RecordSinhHieuDauHieuBienNhan(int idLuotKham, BigDecimal bmi, LocalDateTime thoiDiemGhiNhan) {}
