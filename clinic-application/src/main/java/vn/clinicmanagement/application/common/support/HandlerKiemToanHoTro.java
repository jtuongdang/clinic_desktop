package vn.clinicmanagement.application.common.support;

import vn.clinicmanagement.application.audit.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;

import java.time.Instant;
import java.util.UUID;

/**
 * Tiện ích dùng chung để dựng và ghi bản ghi kiểm toán cho các handler tầng ứng dụng.
 */
public final class HandlerKiemToanHoTro {
    private HandlerKiemToanHoTro() {}

    public static HeThongKiemToanNhapLieu buildEntry(
            PhanQuyenNguCanh auth, KiemToanTacNhanNguCanh actor,
            KiemToanHanhDongMa action, KiemToanTaiNguyenLoai resourceType, Integer resourceId,
            KiemToanKetQua outcome, KiemToanLyDoMa reasonCode) {
        boolean validAuth = auth != null && auth.isValid();
        Integer employeeId = validAuth ? Integer.valueOf(auth.employeeId())
                : (actor != null ? Integer.valueOf(actor.employeeId()) : null);
        Integer roleId = validAuth ? Integer.valueOf(auth.roleId())
                : (actor != null ? Integer.valueOf(actor.roleId()) : null);
        String rawRole = validAuth ? auth.roleCode() : (actor != null ? actor.roleCode() : null);
        String roleCode = rawRole != null ? rawRole.trim().toUpperCase(java.util.Locale.ROOT) : null;
        Integer facilityId = validAuth ? Integer.valueOf(auth.facilityId())
                : (actor != null ? Integer.valueOf(actor.facilityId()) : null);
        Integer departmentId = validAuth ? Integer.valueOf(auth.departmentId())
                : (actor != null ? Integer.valueOf(actor.departmentId()) : null);
        String workstationId = actor != null ? actor.workstationId() : null;
        UUID correlationId = actor != null && actor.correlationId() != null
                ? actor.correlationId()
                : (auth != null && auth.sessionId() != null ? auth.sessionId() : UUID.randomUUID());
        return new HeThongKiemToanNhapLieu(
                employeeId, roleId, roleCode, facilityId, departmentId,
                action, resourceType, resourceId, outcome, reasonCode,
                Instant.now(), workstationId, correlationId);
    }

    public static void appendSuccess(
            KiemToanWriteConnection audit, PhanQuyenNguCanh auth, KiemToanTacNhanNguCanh actor,
            KiemToanHanhDongMa action, KiemToanTaiNguyenLoai resourceType, Integer resourceId) {
        if (audit == null) return;
        audit.appendInCurrentTransaction(buildEntry(
                auth, actor, action, resourceType, resourceId, KiemToanKetQua.SUCCESS, null));
    }

    public static void appendSuccess(
            KiemToanWriteConnection audit, KiemToanTacNhanNguCanh actor,
            KiemToanHanhDongMa action, KiemToanTaiNguyenLoai resourceType, Integer resourceId) {
        if (audit == null || actor == null) return;
        appendSuccess(audit, null, actor, action, resourceType, resourceId);
    }

    public static void appendIndependent(
            KiemToanWriteConnection audit, PhanQuyenNguCanh auth, KiemToanTacNhanNguCanh actor,
            KiemToanHanhDongMa action, KiemToanTaiNguyenLoai resourceType, Integer resourceId,
            KiemToanKetQua outcome, KiemToanLyDoMa reasonCode) {
        if (audit == null) return;
        try {
            audit.appendIndependently(buildEntry(
                    auth, actor, action, resourceType, resourceId, outcome, reasonCode));
        } catch (RuntimeException ignored) {
            // Lỗi kho kiểm toán độc lập không làm gián đoạn phản hồi từ chối/chỉ đọc an toàn.
        }
    }

    public static void appendIndependent(
            KiemToanWriteConnection audit, KiemToanTacNhanNguCanh actor,
            KiemToanHanhDongMa action, KiemToanTaiNguyenLoai resourceType, Integer resourceId,
            KiemToanKetQua outcome, KiemToanLyDoMa reasonCode) {
        if (audit == null || actor == null) return;
        appendIndependent(audit, null, actor, action, resourceType, resourceId, outcome, reasonCode);
    }

    public static void appendDenied(
            KiemToanWriteConnection audit, PhanQuyenNguCanh auth, KiemToanTacNhanNguCanh actor,
            KiemToanTaiNguyenLoai resourceType, Integer resourceId, KiemToanLyDoMa reasonCode) {
        appendIndependent(audit, auth, actor, KiemToanHanhDongMa.AUTH_ACCESS_DENIED,
                resourceType, resourceId, KiemToanKetQua.DENIED,
                reasonCode != null ? reasonCode : KiemToanLyDoMa.AUTH_FORBIDDEN);
    }

    /** Ghi kiểm toán theo kết quả: SUCCESS ghi trong giao dịch hiện tại, DENIED ghi độc lập. */
    public static void appendByOutcome(
            KiemToanWriteConnection audit, KiemToanTacNhanNguCanh actor,
            KiemToanHanhDongMa action, KiemToanTaiNguyenLoai resourceTypeIfPositive, int id,
            KiemToanKetQua outcome, KiemToanLyDoMa reasonCode) {
        if (audit == null || actor == null) return;
        KiemToanTaiNguyenLoai type = id > 0 ? resourceTypeIfPositive : null;
        Integer resId = id > 0 ? id : null;
        HeThongKiemToanNhapLieu entry = buildEntry(null, actor, action, type, resId, outcome, reasonCode);
        if (outcome == KiemToanKetQua.SUCCESS) {
            audit.appendInCurrentTransaction(entry);
        } else {
            audit.appendIndependently(entry);
        }
    }

    /** Ghi kiểm toán độc lập cho truy vấn đọc có tài nguyên tùy chọn (id > 0). */
    public static void appendIndependentOptional(
            KiemToanWriteConnection audit, KiemToanTacNhanNguCanh actor,
            KiemToanHanhDongMa action, KiemToanTaiNguyenLoai resourceTypeIfPositive, int id,
            KiemToanKetQua outcome, KiemToanLyDoMa reasonCode) {
        if (audit == null || actor == null) return;
        KiemToanTaiNguyenLoai type = id > 0 ? resourceTypeIfPositive : null;
        Integer resId = id > 0 ? id : null;
        audit.appendIndependently(buildEntry(null, actor, action, type, resId, outcome, reasonCode));
    }
}
