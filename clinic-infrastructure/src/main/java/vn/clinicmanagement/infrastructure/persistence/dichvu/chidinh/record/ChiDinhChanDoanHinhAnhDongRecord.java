package vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.record;

import java.math.BigDecimal;

public record ChiDinhChanDoanHinhAnhDongRecord(
        int id,
        String patient,
        String service,
        String doctor,
        String status,
        boolean hasInvoice,
        String invoiceStatus,
        BigDecimal remaining) {
}
