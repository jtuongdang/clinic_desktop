package vn.clinicmanagement.application.hr.create;

import vn.clinicmanagement.application.hr.audit.NhanSuKiemToanHanhDong;
import vn.clinicmanagement.application.hr.audit.NhanSuKiemToanNhatKy;
import vn.clinicmanagement.application.hr.authorization.NhanSuPhanQuyen;
import vn.clinicmanagement.application.hr.security.NhanVienMatKhauBoBam;

import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;

import java.util.Locale;

public final class CreateNhanVienHandler
        implements CommandHandler<CreateNhanVienCommand, CreateNhanVienBienNhan> {
    private final INhanVienRepository cacNhanVienThanhVien;
    private final NhanVienMatKhauBoBam matKhauBoBam;
    private final NhanSuPhanQuyen phanQuyenThanhVien;
    private final NhanSuKiemToanNhatKy kiemToanNhatKy;
    private final TransactionBoundary quanLyGiaoDichThanhVien;

    public CreateNhanVienHandler(INhanVienRepository employees, NhanVienMatKhauBoBam passwordHasher,
                                 NhanSuPhanQuyen authorization, NhanSuKiemToanNhatKy auditLog,
                                 TransactionBoundary transactions) {
        this.cacNhanVienThanhVien = employees;
        this.matKhauBoBam = passwordHasher;
        this.phanQuyenThanhVien = authorization;
        this.kiemToanNhatKy = auditLog;
        this.quanLyGiaoDichThanhVien = transactions;
    }

    @Override
    public KetQua<CreateNhanVienBienNhan> handle(CreateNhanVienCommand command) {
        if (command == null) return KetQua.failure("HR_INVALID", "Thông tin nhân viên không hợp lệ.");
        char[] matKhau = command.passwordCopy();
        try {
            if (command.actorId() <= 0 || command.maNhanVien().isBlank() || command.ho().isBlank()
                    || command.ten().isBlank() || command.username().isBlank() || matKhau.length == 0) {
                return KetQua.failure("HR_INVALID", "Thông tin bắt buộc của nhân viên chưa đầy đủ.");
            }
            return quanLyGiaoDichThanhVien.inTransaction(() -> {
                if (!phanQuyenThanhVien.coQuyenQuanLyNhanSu(command.actorId())) {
                    return KetQua.failure("HR_FORBIDDEN", "Không có quyền quản lý nhân viên.");
                }
                if (cacNhanVienThanhVien.getByMaNhanVien(command.maNhanVien()).isPresent()) {
                    return KetQua.failure("HR_DUPLICATE_EMPLOYEE_CODE", "Mã nhân viên đã tồn tại.");
                }
                String daChuanHoaTenNguoiDung = command.username().toLowerCase(Locale.ROOT);
                if (cacNhanVienThanhVien.usernameExists(daChuanHoaTenNguoiDung)) {
                    return KetQua.failure("HR_DUPLICATE_USERNAME", "Tên đăng nhập đã tồn tại.");
                }

                NhanVien nhanVien = new NhanVien();
                nhanVien.setMaNhanVien(command.maNhanVien());
                nhanVien.setHo(command.ho());
                nhanVien.setTen(command.ten());
                nhanVien.setSoDienThoai(command.soDienThoai());
                nhanVien.setEmail(command.email().isBlank() ? null : command.email());
                nhanVien.setMaChucVu(command.maChucVu());
                nhanVien.setUsername(daChuanHoaTenNguoiDung);
                nhanVien.setPasswordHash(matKhauBoBam.bamMatKhauNhanVien(matKhau));
                nhanVien.setHoatDong(true);
                nhanVien.setCreatedBy(command.actorId());

                cacNhanVienThanhVien.add(nhanVien);
                if (nhanVien.getId() == null) {
                    throw new IllegalStateException("Kho lưu trữ không cấp ID cho nhân viên mới.");
                }
                kiemToanNhatKy.ghiNhatKyNhanSu(NhanSuKiemToanHanhDong.USER_CREATED, command.actorId(), nhanVien.getId());
                return KetQua.success(new CreateNhanVienBienNhan(
                        nhanVien.getId(), nhanVien.getMaNhanVien(), nhanVien.getUsername()));
            });
        } finally {
            java.util.Arrays.fill(matKhau, '\0');
            command.close();
        }
    }
}
