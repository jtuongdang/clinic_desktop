package vn.clinicmanagement.application.examination.treatment;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;

import java.util.List;
import java.util.function.Predicate;

public final class TiepNhanDieuTriDichVu {
    private final TiepNhanDieuTriConnection khoLuuTruThanhVien;
    private final Predicate<PhanQuyenNguCanh> hoatDongPhanCong;

    public TiepNhanDieuTriDichVu(TiepNhanDieuTriConnection repository, Predicate<PhanQuyenNguCanh> activeAssignment) {
        this.khoLuuTruThanhVien = repository;
        this.hoatDongPhanCong = activeAssignment;
    }

    public static boolean eligibleRole(PhanQuyenNguCanh scope) {
        return scope != null && scope.isValid()
                && ("DOCTOR".equals(scope.maVaiTro()) || "ADMIN".equals(scope.maVaiTro()));
    }

    public KetQua<List<TiepNhanDieuTriConnection.ChiDinh>> layDanhSachTiepNhanDieuTri(PhanQuyenNguCanh scope) {
        if (!eligibleRole(scope) || !hoatDongPhanCong.test(scope)) return denied();
        return KetQua.success(khoLuuTruThanhVien.layDanhSachTiepNhanDieuTri(scope));
    }

    public KetQua<TiepNhanDieuTriConnection.DaTiepNhan> accept(int sourceVisitId, Integer roomId, PhanQuyenNguCanh scope) {
        if (!eligibleRole(scope) || !hoatDongPhanCong.test(scope)) return denied();
        if (sourceVisitId <= 0 || (roomId != null && roomId <= 0)) {
            return KetQua.failure("INVALID_INTAKE", "Thông tin tiếp nhận chưa hợp lệ.");
        }
        return khoLuuTruThanhVien.accept(sourceVisitId, roomId, scope);
    }

    private static <T> KetQua<T> denied() {
        return KetQua.failure("AUTHORIZATION_DENIED", "Phiên làm việc không có quyền tiếp nhận tại khoa này.");
    }
}
