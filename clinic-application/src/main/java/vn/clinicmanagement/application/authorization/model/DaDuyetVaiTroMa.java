package vn.clinicmanagement.application.authorization.model;

import java.util.Locale;
import java.util.Set;

/** Kiểm tra định dạng mã vai trò. Phân công hiện hành được xác minh khi đánh giá quyền. */
public final class DaDuyetVaiTroMa {
    public static final Set<String> DUOC_PHEP = Set.of(
            "ADMIN", "DOCTOR", "RECEPTIONIST", "PHARMACIST", "CASHIER", "LAB_TECH");

    private DaDuyetVaiTroMa() {}

    public static boolean isAllowed(String roleCode) {
        String normalized = normalize(roleCode);
        return normalized != null && normalized.matches("[A-Z][A-Z0-9_]{0,49}");
    }

    public static String normalize(String roleCode) {
        return roleCode == null || roleCode.isBlank() ? null : roleCode.trim().toUpperCase(Locale.ROOT);
    }
}
