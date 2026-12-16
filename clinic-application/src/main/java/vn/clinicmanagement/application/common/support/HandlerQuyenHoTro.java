package vn.clinicmanagement.application.common.support;

import vn.clinicmanagement.application.audit.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.PhanQuyenYeuCau;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import java.util.Objects;
import java.util.Set;

/**
 * Tiện ích dùng chung để kiểm tra bối cảnh phiên, vai trò, quyền phân hệ và trả kết quả từ chối có kiểm toán.
 */
public final class HandlerQuyenHoTro {
    private HandlerQuyenHoTro() {}

    public static boolean isValid(PhanQuyenNguCanh context) {
        return context != null && context.isValid();
    }

    public static boolean isRoleAllowed(String roleCode, Set<String> allowedRoles) {
        return roleCode != null && !roleCode.isBlank() && allowedRoles != null
                && allowedRoles.contains(roleCode.trim().toUpperCase(java.util.Locale.ROOT));
    }

    public static boolean hasAnyRole(PhanQuyenNguCanh context, Set<String> allowedRoles) {
        return isValid(context) && isRoleAllowed(context.roleCode(), allowedRoles);
    }

    /** Check the record itself; a valid role or a visible queue is not a data-scope boundary. */
    public static boolean isVisitInScope(PhanQuyenNguCanh context,
            vn.clinicmanagement.domain.examination.LuotKham visit) {
        return isValid(context) && visit != null && !visit.isDeleted()
                && visit.getMaCoSo() == context.facilityId()
                && (isRoleAllowed(context.roleCode(), Set.of("ADMIN", "RECEPTIONIST"))
                    || visit.getMaKhoa() == context.departmentId());
    }

    public static boolean isSameActor(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return isValid(context) && actor != null
                && context.employeeId() == actor.employeeId()
                && context.roleId() == actor.roleId()
                && Objects.equals(context.roleCode(), actor.roleCode())
                && context.facilityId() == actor.facilityId()
                && context.departmentId() == actor.departmentId();
    }

    public static boolean isAuthorized(
            PhanQuyenDichVu authorization, PhanQuyenNguCanh context, String module, HanhDongQuyen action) {
        if (authorization == null || !isValid(context)) return false;
        return authorization.evaluate(new PhanQuyenYeuCau(
                context, module, action, context.facilityId(), context.departmentId())).allowed();
    }

    public static <T> KetQua<T> deny(
            KiemToanWriteConnection audit, PhanQuyenNguCanh auth, KiemToanTacNhanNguCanh actor,
            KiemToanTaiNguyenLoai resourceType, Integer resourceId, KiemToanLyDoMa reasonCode,
            String errorCode, String message) {
        HandlerKiemToanHoTro.appendDenied(audit, auth, actor, resourceType, resourceId, reasonCode);
        return KetQua.failure(errorCode, message);
    }

    public static <T> KetQua<T> deny(
            KiemToanWriteConnection audit, PhanQuyenNguCanh auth, KiemToanTacNhanNguCanh actor,
            String errorCode, String message) {
        return deny(audit, auth, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN, errorCode, message);
    }
}
