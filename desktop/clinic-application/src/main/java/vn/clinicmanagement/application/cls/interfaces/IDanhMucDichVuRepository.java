package vn.clinicmanagement.application.cls.interfaces;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public interface IDanhMucDichVuRepository {
    int findIdDichVuTheoMa(String maDichVu);
    List<DichVuDanhMucDongRecord> getDanhMuc() throws SQLException;

    public record DichVuDanhMucDongRecord(
            int id,
            String code,
            String name,
            String type,
            String group,
            BigDecimal price,
            BigDecimal insurancePrice) {
    }
}
