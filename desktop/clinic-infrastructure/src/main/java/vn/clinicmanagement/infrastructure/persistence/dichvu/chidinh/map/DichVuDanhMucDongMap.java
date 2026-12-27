package vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.map;

import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.record.DichVuDanhMucDongRecord;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class DichVuDanhMucDongMap {
    private DichVuDanhMucDongMap() {
    }

    public static DichVuDanhMucDongRecord tu(ResultSet dong) throws SQLException {
        BigDecimal gia = dong.getBigDecimal("donGia");
        BigDecimal giaBaoHiem = dong.getBigDecimal("giaBHYT");
        return new DichVuDanhMucDongRecord(
                dong.getInt("id"),
                dong.getString("maDichVu"),
                dong.getString("tenDichVu"),
                dong.getString("loaiDichVu"),
                dong.getString("nhomDichVu"),
                gia == null ? BigDecimal.ZERO : gia,
                giaBaoHiem == null ? BigDecimal.ZERO : giaBaoHiem);
    }
}
