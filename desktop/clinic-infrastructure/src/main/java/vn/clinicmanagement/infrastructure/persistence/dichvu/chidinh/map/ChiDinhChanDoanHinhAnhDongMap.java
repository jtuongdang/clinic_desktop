package vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.map;

import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.record.ChiDinhChanDoanHinhAnhDongRecord;

import java.sql.ResultSet;
import java.sql.SQLException;

public final class ChiDinhChanDoanHinhAnhDongMap {
    private ChiDinhChanDoanHinhAnhDongMap() {
    }

    public static ChiDinhChanDoanHinhAnhDongRecord tu(ResultSet dong) throws SQLException {
        return new ChiDinhChanDoanHinhAnhDongRecord(
                dong.getInt("id"),
                dong.getString("tenBenhNhan"),
                dong.getString("tenDichVu"),
                dong.getString("bacSiChiDinh"),
                dong.getString("trangThai"),
                dong.getObject("invoiceId") != null,
                dong.getString("invoiceStatus"),
                dong.getBigDecimal("remaining"));
    }
}
