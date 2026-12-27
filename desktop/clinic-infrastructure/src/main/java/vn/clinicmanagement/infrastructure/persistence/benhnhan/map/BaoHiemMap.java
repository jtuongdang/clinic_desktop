package vn.clinicmanagement.infrastructure.persistence.benhnhan.map;

import vn.clinicmanagement.domain.common.enums.LoaiBaoHiem;
import vn.clinicmanagement.domain.patient.BaoHiem;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

public final class BaoHiemMap {
    private BaoHiemMap() {
    }

    public static BaoHiem readDongBaoHiem(ResultSet rs) throws SQLException {
        BaoHiem the = new BaoHiem();
        the.setId(rs.getInt("id"));
        the.setMaBenhNhan(rs.getInt("maBenhNhan"));
        String loai = rs.getString("loaiBaoHiem");
        if (loai != null) {
            try { the.setLoaiBaoHiem(LoaiBaoHiem.valueOf(loai.trim().toUpperCase(Locale.ROOT))); }
            catch (IllegalArgumentException ignored) { the.setLoaiBaoHiem(LoaiBaoHiem.KHAC); }
        }
        the.setSoBaoHiem(rs.getString("soBaoHiem"));
        the.setNgayBatDau(localDate(rs, "ngayBatDau"));
        the.setNgayHetHan(localDate(rs, "ngayHetHan"));
        the.setMucHuong(rs.getInt("mucHuong"));
        the.setMaNoiSong(rs.getString("maNoiSong"));
        the.setMaNoiDangKyKCB(rs.getString("maNoiDangKyKCB"));
        the.setNoiDangKyKCB(rs.getString("noiDangKyKCB"));
        the.setDiaChiThe(rs.getString("diaChiThe"));
        the.setDungTuyen(rs.getBoolean("dungTuyen"));
        the.setCoGiayKhaiSinh(rs.getBoolean("coGiayKhaiSinh"));
        the.setKhongGiuThe(rs.getBoolean("khongGiuThe"));
        the.setMienCungChiTra(rs.getBoolean("mienCungChiTra"));
        the.setNgayMienCungChiTra(localDate(rs, "ngayMienCungChiTra"));
        the.setNgayDu5NamLienTuc(localDate(rs, "ngayDu5NamLienTuc"));
        the.setVersion(rs.getLong("version"));
        the.setCreatedAt(localDateTime(rs, "createdAt"));
        the.setCreatedBy((Integer) rs.getObject("createdBy"));
        the.setUpdatedAt(localDateTime(rs, "updatedAt"));
        the.setUpdatedBy((Integer) rs.getObject("updatedBy"));
        the.setDeleted(rs.getBoolean("isDeleted"));
        the.setDeletedAt(localDateTime(rs, "deletedAt"));
        the.setDeletedBy((Integer) rs.getObject("deletedBy"));
        return the;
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
