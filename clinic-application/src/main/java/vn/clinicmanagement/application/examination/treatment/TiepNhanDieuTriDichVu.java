package vn.clinicmanagement.application.examination.treatment;

import vn.clinicmanagement.application.examination.interfaces.ITiepNhanDieuTriRepository;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;

import java.util.List;
import java.util.function.BiPredicate;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

public final class TiepNhanDieuTriDichVu {
    private final ITiepNhanDieuTriRepository khoLuuTruThanhVien;
    private final BiPredicate<PhanQuyenNguCanh, HanhDongQuyen> hoatDongPhanCong;

    public TiepNhanDieuTriDichVu(ITiepNhanDieuTriRepository repository, BiPredicate<PhanQuyenNguCanh, HanhDongQuyen> activeAssignment) {
        this.khoLuuTruThanhVien = repository;
        this.hoatDongPhanCong = activeAssignment;
    }

    public KetQua<List<ITiepNhanDieuTriRepository.ChiDinh>> getDanhSachTiepNhanDieuTri(PhanQuyenNguCanh scope) {
        if (scope == null || !hoatDongPhanCong.test(scope, HanhDongQuyen.XEM)) return denied();
        return KetQua.success(khoLuuTruThanhVien.getDanhSachTiepNhanDieuTri(scope));
    }

    public KetQua<ITiepNhanDieuTriRepository.DaTiepNhan> accept(int sourceVisitId, Integer roomId, PhanQuyenNguCanh scope) {
        if (scope == null || !hoatDongPhanCong.test(scope, HanhDongQuyen.DUYET)) return denied();
        if (sourceVisitId <= 0 || (roomId != null && roomId <= 0)) {
            return KetQua.failure("INVALID_INTAKE", "Thông tin tiếp nhận chưa hợp lệ.");
        }
        return khoLuuTruThanhVien.tiepNhanDieuTri(sourceVisitId, roomId, scope);
    }

    private static <T> KetQua<T> denied() {
        return KetQua.failure("AUTHORIZATION_DENIED", "Phiên làm việc không có quyền tiếp nhận tại khoa này.");
    }
}
