package vn.clinicmanagement.infrastructure.persistence.support;

import vn.clinicmanagement.domain.common.BaseEntity;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Tiện ích đọc dữ liệu an toàn từ ResultSet (ngày giờ, số nullable, tiền tệ, enum và audit BaseEntity).
 */
public final class ResultSetDocHoTro {
    private ResultSetDocHoTro() {}

    public static LocalDateTime localDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp ts = rs.getTimestamp(column);
        return ts == null ? null : ts.toLocalDateTime();
    }

    public static LocalDate localDate(ResultSet rs, String column) throws SQLException {
        Date d = rs.getDate(column);
        return d == null ? null : d.toLocalDate();
    }

    public static LocalTime localTime(ResultSet rs, String column) throws SQLException {
        Time t = rs.getTime(column);
        return t == null ? null : t.toLocalTime();
    }

    public static Integer nullableInt(ResultSet rs, String column) throws SQLException {
        Object val = rs.getObject(column);
        return val instanceof Number n ? n.intValue() : null;
    }

    public static Long nullableLong(ResultSet rs, String column) throws SQLException {
        Object val = rs.getObject(column);
        return val instanceof Number n ? n.longValue() : null;
    }

    public static String text(ResultSet rs, String column) throws SQLException {
        String s = rs.getString(column);
        return s == null ? "" : s.trim();
    }

    public static BigDecimal money(ResultSet rs, String column) throws SQLException {
        BigDecimal v = rs.getBigDecimal(column);
        return v == null ? BigDecimal.ZERO : v;
    }

    public static BigDecimal money(ResultSet rs, int columnIndex) throws SQLException {
        BigDecimal v = rs.getBigDecimal(columnIndex);
        return v == null ? BigDecimal.ZERO : v;
    }

    public static <E extends Enum<E>> E enumValue(
            ResultSet rs, String column, Class<E> enumType, E defaultValue) throws SQLException {
        String raw = rs.getString(column);
        if (raw == null || raw.isBlank()) return defaultValue;
        try {
            return Enum.valueOf(enumType, raw.trim());
        } catch (IllegalArgumentException ex) {
            return defaultValue;
        }
    }

    public static void mapBaseAudit(ResultSet rs, BaseEntity<?> entity) throws SQLException {
        entity.setVersion(rs.getLong("version"));
        entity.setCreatedAt(localDateTime(rs, "createdAt"));
        Integer createdBy = nullableInt(rs, "createdBy");
        if (createdBy != null && createdBy > 0) entity.setCreatedBy(createdBy);
        entity.setUpdatedAt(localDateTime(rs, "updatedAt"));
        Integer updatedBy = nullableInt(rs, "updatedBy");
        if (updatedBy != null && updatedBy > 0) entity.setUpdatedBy(updatedBy);
        entity.setDeleted(rs.getBoolean("isDeleted"));
        entity.setDeletedAt(localDateTime(rs, "deletedAt"));
        Integer deletedBy = nullableInt(rs, "deletedBy");
        if (deletedBy != null && deletedBy > 0) entity.setDeletedBy(deletedBy);
    }
}
