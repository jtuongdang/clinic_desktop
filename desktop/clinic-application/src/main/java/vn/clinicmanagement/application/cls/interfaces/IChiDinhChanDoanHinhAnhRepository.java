package vn.clinicmanagement.application.cls.interfaces;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public interface IChiDinhChanDoanHinhAnhRepository {
    List<ChiDinhChanDoanHinhAnhDongRecord> getDanhSachChiDinh(int maCoSo) throws SQLException;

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
}
