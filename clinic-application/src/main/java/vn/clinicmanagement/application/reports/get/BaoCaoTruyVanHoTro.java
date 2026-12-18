package vn.clinicmanagement.application.reports.get;

import vn.clinicmanagement.application.audit.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.common.support.HandlerQuyenHoTro;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Set;

/**
 * Tiện ích dùng chung cho các handler báo cáo (kiểm tra vai trò, ghi kiểm toán, tính tỷ lệ phần trăm).
 */
final class BaoCaoTruyVanHoTro {
    private BaoCaoTruyVanHoTro() {}

    static boolean vaiTroDuocPhepThucHien(String role, Set<String> allowedRoles) {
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
        KiemToanHanhDongMa hanhDong = outcome == KiemToanKetQua.SUCCESS
                ? KiemToanHanhDongMa.CATALOG_VIEW : KiemToanHanhDongMa.AUTH_ACCESS_DENIED;
        HandlerKiemToanHoTro.appendIndependent(auditWritePort, ctx, hanhDong, resourceType, resourceId, outcome, reasonCode);
    }
}
