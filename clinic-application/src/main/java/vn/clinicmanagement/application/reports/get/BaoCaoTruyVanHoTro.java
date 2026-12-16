package vn.clinicmanagement.application.reports.get;

import vn.clinicmanagement.application.common.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.common.support.HandlerQuyenHoTro;
import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Set;

/**
 * Tiện ích dùng chung cho các handler báo cáo (kiểm tra vai trò, ghi kiểm toán, tính tỷ lệ phần trăm).
 */
final class BaoCaoTruyVanHoTro {
    private BaoCaoTruyVanHoTro() {}

    static boolean isRoleAllowed(String role, Set<String> allowedRoles) {
        return HandlerQuyenHoTro.isRoleAllowed(role, allowedRoles);
    }

    static double calcPercent(BigDecimal part, BigDecimal total) {
        if (total == null || total.compareTo(BigDecimal.ZERO) <= 0
                || part == null || part.compareTo(BigDecimal.ZERO) <= 0) {
            return 0.0;
        }
        return part.multiply(new BigDecimal("100"))
                .divide(total, 2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    static double calcRate(long completed, long total) {
        return total > 0
                ? BigDecimal.valueOf(completed * 100.0 / total).setScale(2, RoundingMode.HALF_UP).doubleValue()
                : 0.0;
    }

    static void logAudit(KiemToanWriteConnection auditWritePort, KiemToanTacNhanNguCanh ctx,
                         KiemToanTaiNguyenLoai resourceType, Integer resourceId,
                         KiemToanKetQua outcome, KiemToanLyDoMa reasonCode) {
        KiemToanHanhDongMa action = outcome == KiemToanKetQua.SUCCESS
                ? KiemToanHanhDongMa.CATALOG_VIEW : KiemToanHanhDongMa.AUTH_ACCESS_DENIED;
        HandlerKiemToanHoTro.appendIndependent(auditWritePort, ctx, action, resourceType, resourceId, outcome, reasonCode);
    }
}
