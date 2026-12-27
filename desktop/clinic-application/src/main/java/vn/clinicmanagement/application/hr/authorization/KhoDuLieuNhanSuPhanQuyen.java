package vn.clinicmanagement.application.hr.authorization;

import vn.clinicmanagement.application.hr.interfaces.IKiemTraQuyenQuanLyNhanSu;

import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import java.util.function.Supplier;

import java.util.Locale;

/** Đánh giá quyền nhân sự dựa trên các vai trò đang hoạt động hiện được phân công cho nhân viên. */
public final class KhoDuLieuNhanSuPhanQuyen implements IKiemTraQuyenQuanLyNhanSu {
    private final INhanVienRepository cacNhanVienThanhVien;
    private final PhanQuyenDichVu phanQuyen;
    private final Supplier<PhanQuyenNguCanh> nguCanhHienTai;

    public KhoDuLieuNhanSuPhanQuyen(INhanVienRepository employees) {
        this(employees, null, () -> null);
    }

    public KhoDuLieuNhanSuPhanQuyen(INhanVienRepository employees, PhanQuyenDichVu authorization,
                                    Supplier<PhanQuyenNguCanh> currentContext) {
        this.cacNhanVienThanhVien = employees;
        this.phanQuyen = authorization;
        this.nguCanhHienTai = currentContext;
    }

    @Override
    public boolean hasQuyen(int actorId, HanhDongQuyen action) {
        PhanQuyenNguCanh context = nguCanhHienTai.get();
        return context != null && context.idNhanVien() == actorId
                && KiemTraQuyen.isAuthorized(phanQuyen, context, "NHAN_SU", action);
    }

    @Override
    public boolean hasQuyenQuanLyNhanSu(int actorId) {
        return hasQuyen(actorId, HanhDongQuyen.SUA);
    }
}
