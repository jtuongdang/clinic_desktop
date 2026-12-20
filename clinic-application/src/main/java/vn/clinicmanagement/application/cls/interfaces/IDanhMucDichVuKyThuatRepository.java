package vn.clinicmanagement.application.cls.interfaces;

import java.math.BigDecimal;
import java.sql.SQLException;

public interface IDanhMucDichVuKyThuatRepository {
    void updateGiaDichVu(int id, BigDecimal donGia, BigDecimal giaBaoHiem) throws SQLException;
    void addDichVu(String ma, String ten, String loai, BigDecimal donGia, BigDecimal giaBaoHiem) throws SQLException;
}
