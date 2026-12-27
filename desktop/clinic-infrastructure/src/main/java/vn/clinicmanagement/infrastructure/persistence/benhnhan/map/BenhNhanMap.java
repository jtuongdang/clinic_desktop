package vn.clinicmanagement.infrastructure.persistence.benhnhan.map;

import vn.clinicmanagement.domain.common.enums.GioiTinh;
import vn.clinicmanagement.domain.patient.BenhNhan;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

public final class BenhNhanMap {
    private BenhNhanMap() {
    }

    public static BenhNhan readDongBenhNhan(ResultSet rs) throws SQLException {
        BenhNhan benhNhan = new BenhNhan();
        benhNhan.setId(rs.getInt("id"));
        benhNhan.setMaBenhNhanFormat(rs.getString("maBenhNhanFormat"));
        benhNhan.setHo(rs.getString("ho"));
        benhNhan.setTen(rs.getString("ten"));
        benhNhan.setNgaySinh(localDate(rs, "ngaySinh"));
        String gioiTinh2 = rs.getString("gioiTinh");
        if (gioiTinh2 != null) {
            try { benhNhan.setGioiTinh(GioiTinh.valueOf(gioiTinh2.trim().toUpperCase(Locale.ROOT))); }
            catch (IllegalArgumentException ignored) { benhNhan.setGioiTinh(GioiTinh.O); }
        }
        benhNhan.setDienThoai(rs.getString("dienThoai"));
        benhNhan.setEmail(rs.getString("email"));
        benhNhan.setSoCCCD(rs.getString("soCCCD"));
        benhNhan.setDiaChi(rs.getString("diaChi"));
        benhNhan.setSoNhaThonPho(rs.getString("soNhaThonPho"));
        benhNhan.setNoiSinh(rs.getString("noiSinh"));
        benhNhan.setNgayCapCCCD(localDate(rs, "ngayCapCCCD"));
        benhNhan.setNoiCapCCCD(rs.getString("noiCapCCCD"));
        benhNhan.setNoiLamViec(rs.getString("noiLamViec"));
        benhNhan.setNgheNghiep(rs.getString("ngheNghiep"));
        benhNhan.setDanToc(rs.getString("danToc"));
        benhNhan.setQuocTich(rs.getString("quocTich"));
        benhNhan.setMaTinh(rs.getString("maTinh"));
        benhNhan.setMaHuyen(rs.getString("maHuyen"));
        benhNhan.setMaXa(rs.getString("maXa"));
        benhNhan.setNguoiLienHeTen(rs.getString("nguoiLienHeTen"));
        benhNhan.setNguoiLienHeDienThoai(rs.getString("nguoiLienHeDienThoai"));
        benhNhan.setVersion(rs.getLong("version"));
        benhNhan.setCreatedAt(localDateTime(rs, "createdAt"));
        benhNhan.setCreatedBy((Integer) rs.getObject("createdBy"));
        benhNhan.setUpdatedAt(localDateTime(rs, "updatedAt"));
        benhNhan.setUpdatedBy((Integer) rs.getObject("updatedBy"));
        benhNhan.setDeleted(rs.getBoolean("isDeleted"));
        benhNhan.setDeletedAt(localDateTime(rs, "deletedAt"));
        benhNhan.setDeletedBy((Integer) rs.getObject("deletedBy"));
        return benhNhan;
    }
 
    private static LocalDate localDate(ResultSet rs, String column) throws SQLException {
        java.sql.Date value = rs.getDate(column);
        return value == null ? null : value.toLocalDate();
    }

    private static LocalDateTime localDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime();
    }
}
