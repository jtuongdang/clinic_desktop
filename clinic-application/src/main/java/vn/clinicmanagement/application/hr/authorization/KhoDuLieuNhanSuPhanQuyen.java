package vn.clinicmanagement.application.hr.authorization;

import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;

import java.util.Locale;

/** Đánh giá quyền nhân sự dựa trên các vai trò đang hoạt động hiện được phân công cho nhân viên. */
public final class KhoDuLieuNhanSuPhanQuyen implements NhanSuPhanQuyen {
    private final INhanVienRepository cacNhanVienThanhVien;

    public KhoDuLieuNhanSuPhanQuyen(INhanVienRepository employees) {
        this.cacNhanVienThanhVien = employees;
    }

    @Override
    public boolean coQuyenQuanLyNhanSu(int actorId) {
        if (actorId <= 0) return false;
        NhanVien nguoiThucHien = cacNhanVienThanhVien.getById(actorId).orElse(null);
        if (nguoiThucHien == null || nguoiThucHien.isDeleted() || !nguoiThucHien.isHoatDong()) return false;
        return cacNhanVienThanhVien.getRoleNames(actorId).stream()
                .filter(role -> role != null)
                .map(role -> role.trim().toUpperCase(Locale.ROOT))
                .anyMatch(role -> role.equals("ADMIN") || role.equals("HR_ADMIN"));
    }
}
