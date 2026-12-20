package vn.clinicmanagement.infrastructure.persistence.benhnhan.map;

import vn.clinicmanagement.domain.common.enums.LoaiTienSu;
import vn.clinicmanagement.domain.patient.TienSuBenh;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Locale;

public final class TienSuBenhMap {
    private TienSuBenhMap() {
    }

    public static TienSuBenh readDongTienSuBenh(ResultSet result) throws SQLException {
        TienSuBenh lichSu = new TienSuBenh();
        lichSu.setId(result.getInt("id"));
        lichSu.setMaBenhNhan(result.getInt("maBenhNhan"));
        String danhMuc = result.getString("loaiTienSu");
        lichSu.setLoaiTienSu(LoaiTienSu.valueOf(danhMuc.trim().toUpperCase(Locale.ROOT)));
        lichSu.setMoTa(result.getString("moTa"));
        lichSu.setOwnershipScope((Integer) result.getObject("maCoSo"), (Integer) result.getObject("maKhoa"));
        lichSu.setVersion(result.getLong("version"));
        lichSu.setCreatedAt(localDateTime(result, "createdAt"));
        lichSu.setCreatedBy((Integer) result.getObject("createdBy"));
        lichSu.setUpdatedAt(localDateTime(result, "updatedAt"));
        lichSu.setUpdatedBy((Integer) result.getObject("updatedBy"));
        lichSu.setDeleted(result.getBoolean("isDeleted"));
        lichSu.setDeletedAt(localDateTime(result, "deletedAt"));
        lichSu.setDeletedBy((Integer) result.getObject("deletedBy"));
        return lichSu;
    }
 
    private static java.time.LocalDateTime localDateTime(ResultSet result, String column) throws SQLException {
        Timestamp value = result.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime();
    }
}
