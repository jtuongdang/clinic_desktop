package vn.clinicmanagement.application.cls.interfaces;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

public interface IThongTinChanDoanHinhAnhRepository {
    Map<Integer,ThongTinChanDoanHinhAnhRecord> getThongTinChanDoanHinhAnh(int maCoSo) throws SQLException;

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
}
