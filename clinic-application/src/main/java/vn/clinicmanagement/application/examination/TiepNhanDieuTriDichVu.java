package vn.clinicmanagement.application.examination;

import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;

import java.util.List;
import java.util.function.Predicate;

public final class TiepNhanDieuTriDichVu {
    private final TiepNhanDieuTriConnection repository;
    private final Predicate<PhanQuyenNguCanh> activeAssignment;

    public TiepNhanDieuTriDichVu(TiepNhanDieuTriConnection repository, Predicate<PhanQuyenNguCanh> activeAssignment) {
        this.repository = repository;
        this.activeAssignment = activeAssignment;
    }

    public static boolean eligibleRole(PhanQuyenNguCanh scope) {
        return scope != null && scope.isValid()
                && ("DOCTOR".equals(scope.roleCode()) || "ADMIN".equals(scope.roleCode()));
    }

    public KetQua<List<TiepNhanDieuTriConnection.ChiDinh>> list(PhanQuyenNguCanh scope) {
        if (!eligibleRole(scope) || !activeAssignment.test(scope)) return denied();
        return KetQua.success(repository.list(scope));
    }

    public KetQua<TiepNhanDieuTriConnection.DaTiepNhan> accept(int sourceVisitId, Integer roomId, PhanQuyenNguCanh scope) {
        if (!eligibleRole(scope) || !activeAssignment.test(scope)) return denied();
        if (sourceVisitId <= 0 || (roomId != null && roomId <= 0)) {
            return KetQua.failure("INVALID_INTAKE", "Thông tin tiếp nhận chưa hợp lệ.");
        }
        return repository.accept(sourceVisitId, roomId, scope);
    }

    private static <T> KetQua<T> denied() {
        return KetQua.failure("AUTHORIZATION_DENIED", "Phiên làm việc không có quyền tiếp nhận tại khoa này.");
    }
}
