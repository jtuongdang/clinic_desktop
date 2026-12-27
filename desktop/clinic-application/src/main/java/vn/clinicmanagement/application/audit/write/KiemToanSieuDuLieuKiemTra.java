package vn.clinicmanagement.application.audit.write;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;

import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;

/** Kiem tra tinh hop le cua sieu du lieu kiem toan */
final class KiemToanSieuDuLieuKiemTra {
    // Mau kiem tra ma vai tro da chuan hoa.
    private static final Pattern MA_VAI_TRO = Pattern.compile("[A-Z][A-Z0-9_]{0,49}");
    // Mau kiem tra ma may tram hop le.
    private static final Pattern MA_MAY_TRAM = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:-]{0,99}");

    // Khong cho tao doi tuong kiem tra.
    private KiemToanSieuDuLieuKiemTra() {
    }

    // Kiem tra cac truong va rang buoc cua sieu du lieu kiem toan.
    static void checkSieuDuLieuKiemToan(
            Integer actorEmployeeId,
            Integer roleId,
            String roleCode,
            Integer facilityId,
            Integer departmentId,
            KiemToanHanhDongMa actionCode,
            KiemToanTaiNguyenLoai resourceType,
            Integer resourceId,
            KiemToanKetQua outcome,
            Instant occurredAtUtc,
            String workstationId,
            UUID correlationId) {
        requestSoDuongNeuCo(actorEmployeeId, "actorEmployeeId");
        requestSoDuongNeuCo(roleId, "roleId");
        requestSoDuongNeuCo(facilityId, "facilityId");
        requestSoDuongNeuCo(departmentId, "departmentId");
        if ((roleId == null) != (roleCode == null)) {
            throw new IllegalArgumentException("Role ID and role code must both be present or both be absent.");
        }
        if (roleCode != null && !MA_VAI_TRO.matcher(roleCode).matches()) {
            throw new IllegalArgumentException("roleCode must be a normalized role code.");
        }
        if (actionCode == null) throw new IllegalArgumentException("actionCode is required.");
        if ((resourceType == null) != (resourceId == null)) {
            throw new IllegalArgumentException("Resource type and resource ID must both be present or absent.");
        }
        requestSoDuongNeuCo(resourceId, "resourceId");
        if (outcome == null) throw new IllegalArgumentException("outcome is required.");
        if (occurredAtUtc == null) throw new IllegalArgumentException("occurredAtUtc is required.");
        if (workstationId != null && !MA_MAY_TRAM.matcher(workstationId).matches()) {
            throw new IllegalArgumentException("workstationId must be a bounded identifier.");
        }
        if (correlationId == null) throw new IllegalArgumentException("correlationId is required.");
    }

    // Dam bao gia tri neu co phai la so duong.
    private static void requestSoDuongNeuCo(Integer value, String fieldName) {
        if (value != null && value <= 0) {
            throw new IllegalArgumentException(fieldName + " must be positive when present.");
        }
    }
}
