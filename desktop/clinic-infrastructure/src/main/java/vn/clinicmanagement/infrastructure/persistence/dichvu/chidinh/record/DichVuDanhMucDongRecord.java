package vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.record;

import java.math.BigDecimal;

public record DichVuDanhMucDongRecord(
        int id,
        String code,
        String name,
        String type,
        String group,
        BigDecimal price,
        BigDecimal insurancePrice) {
}
