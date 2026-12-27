package vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.map;

import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.record.ThongTinChanDoanHinhAnhRecord;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Map;

public final class ThongTinChanDoanHinhAnhMap {
    private ThongTinChanDoanHinhAnhMap() {
    }

    public static void vao(Map<Integer, ThongTinChanDoanHinhAnhRecord> dich, ResultSet dong)
            throws SQLException {
        Timestamp ngayChiDinh = dong.getTimestamp("thoiGianChiDinh");
        Timestamp ngayThucHien = dong.getTimestamp("thoiGianThucHien");
        Timestamp ngayTraKetQua = dong.getTimestamp("thoiGianTraKetQua");

        dich.put(dong.getInt("id"), new ThongTinChanDoanHinhAnhRecord(
                dong.getString("maBenhNhanFormat"),
                dong.getString("gioiTinh"),
                dong.getDate("ngaySinh") == null ? null : dong.getDate("ngaySinh").toLocalDate(),
                dong.getString("diaChi"),
                dong.getString("doiTuongKham"),
                dong.getString("diagnosis"),
                dong.getString("maPhieuChiDinh"),
                dong.getString("soBarcode"),
                ngayChiDinh == null ? null : ngayChiDinh.toLocalDateTime(),
                ngayThucHien == null ? null : ngayThucHien.toLocalDateTime(),
                ngayTraKetQua == null ? null : ngayTraKetQua.toLocalDateTime(),
                dong.getString("tenKhoa"),
                dong.getString("tenPhong"),
                dong.getString("performer"),
                dong.getBigDecimal("soLuong"),
                dong.getString("ketQua"),
                dong.getString("ketLuan")));
    }
}
