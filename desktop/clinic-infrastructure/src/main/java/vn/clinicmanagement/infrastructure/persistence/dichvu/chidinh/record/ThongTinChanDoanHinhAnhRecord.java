package vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.record;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ThongTinChanDoanHinhAnhRecord(
        String patientCode,
        String gender,
        LocalDate birthDate,
        String address,
        String subject,
        String diagnosis,
        String orderCode,
        String barcode,
        LocalDateTime orderedAt,
        LocalDateTime performedAt,
        LocalDateTime releasedAt,
        String department,
        String room,
        String performer,
        BigDecimal quantity,
        String summary,
        String conclusion) {
}
