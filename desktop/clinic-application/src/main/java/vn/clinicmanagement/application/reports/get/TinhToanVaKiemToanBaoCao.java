package vn.clinicmanagement.application.reports.get;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;

import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Set;

/**
 * Tiện ích dùng chung cho các handler báo cáo (kiểm tra vai trò, ghi kiểm toán, tính tỷ lệ phần trăm).
 */
final class TinhToanVaKiemToanBaoCao {
    static boolean khopCoSo(Integer coSo, PhanQuyenNguCanh auth) {
        return auth != null && (coSo == null || coSo == 0 || coSo == auth.idCoSo());
    }

    static Integer khoaBaoCao(PhamViDuLieu scope, PhanQuyenNguCanh auth, Integer khoaYeuCau) {
        if (scope == PhamViDuLieu.KHOA_PHONG) return auth.idKhoa();
        return khoaYeuCau != null && khoaYeuCau > 0 ? khoaYeuCau : null;
    }

    private TinhToanVaKiemToanBaoCao() {}

    static boolean vaiTroDuocPhepThucHien(String role, Set<String> allowedRoles) {
        return KiemTraQuyen.isRoleAllowed(role, allowedRoles);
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

    static void logAudit(IKiemToanWriteRepository auditWritePort, KiemToanTacNhanNguCanh ctx,
                         KiemToanTaiNguyenLoai resourceType, Integer resourceId,
                         KiemToanKetQua outcome, KiemToanLyDoMa reasonCode) {
        KiemToanHanhDongMa hanhDong = outcome == KiemToanKetQua.SUCCESS
                ? KiemToanHanhDongMa.CATALOG_VIEW : KiemToanHanhDongMa.AUTH_ACCESS_DENIED;
        GhiNhatKyKiemToan.appendIndependent(auditWritePort, ctx, hanhDong, resourceType, resourceId, outcome, reasonCode);
    }
}
