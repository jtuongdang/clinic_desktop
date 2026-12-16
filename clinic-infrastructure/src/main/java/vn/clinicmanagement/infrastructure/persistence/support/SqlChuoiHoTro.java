package vn.clinicmanagement.infrastructure.persistence.support;

/**
 * Tiện ích chuẩn hóa chuỗi, escape LIKE cho SQL Server và giới hạn kích thước trang truy vấn.
 */
public final class SqlChuoiHoTro {
    private SqlChuoiHoTro() {}

    public static String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static String safeText(String value) {
        return value == null ? "" : value.trim();
    }

    public static String trimTo(String value, int maxLength) {
        if (value == null) return "";
        String trimmed = value.trim();
        return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) : trimmed;
    }

    public static String likeContains(String keyword) {
        if (keyword == null || keyword.isBlank()) return "%";
        String escaped = keyword.trim()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")
                .replace("[", "\\[");
        return "%" + escaped + "%";
    }

    public static int clampLimit(int requested, int defaultLimit, int maxLimit) {
        if (requested <= 0) return defaultLimit;
        return Math.min(requested, maxLimit);
    }
}
