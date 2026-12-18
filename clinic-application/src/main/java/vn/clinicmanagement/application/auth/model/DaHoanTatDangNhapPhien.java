package vn.clinicmanagement.application.auth.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Ngữ cảnh đăng nhập bất biến, chỉ được tạo sau khi vai trò, phạm vi, thời điểm đăng nhập gần nhất và ghi kiểm toán đều thành công.
 */
public record DaHoanTatDangNhapPhien(
        int idNguoiDung,
        String tenTaiKhoan,
        String hoTen,
        DaXacThucNguoiDung.RoleChoice vaiTro,
        DaXacThucNguoiDung.WorkScopeChoice phamViLamViec,
        UUID maTuongQuan,
        Instant thoiDiemDangNhapUTC) {

    public DaHoanTatDangNhapPhien {
        if (idNguoiDung <= 0) throw new IllegalArgumentException("userId must be positive.");
        Objects.requireNonNull(tenTaiKhoan, "username");
        Objects.requireNonNull(hoTen, "fullName");
        Objects.requireNonNull(vaiTro, "role");
        Objects.requireNonNull(phamViLamViec, "workScope");
        Objects.requireNonNull(maTuongQuan, "correlationId");
        Objects.requireNonNull(thoiDiemDangNhapUTC, "loginAtUtc");
    }
}
