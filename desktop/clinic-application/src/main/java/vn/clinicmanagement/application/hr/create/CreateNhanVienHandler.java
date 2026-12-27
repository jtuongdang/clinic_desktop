package vn.clinicmanagement.application.hr.create;

import vn.clinicmanagement.application.hr.audit.NhanSuKiemToanHanhDong;
import vn.clinicmanagement.application.hr.interfaces.IGhiNhatKyNhanSu;
import vn.clinicmanagement.application.hr.interfaces.IKiemTraQuyenQuanLyNhanSu;
import vn.clinicmanagement.application.hr.interfaces.IBamMatKhauNhanVien;

import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;

import java.util.Locale;

public final class CreateNhanVienHandler
        implements ICommandHandler<CreateNhanVienCommand, CreateNhanVienBienNhan> {
    private final INhanVienRepository cacNhanVienThanhVien;
    private final IBamMatKhauNhanVien matKhauBoBam;
    private final IKiemTraQuyenQuanLyNhanSu phanQuyenThanhVien;
    private final IGhiNhatKyNhanSu kiemToanNhatKy;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;

    public CreateNhanVienHandler(INhanVienRepository employees, IBamMatKhauNhanVien passwordHasher,
                                 IKiemTraQuyenQuanLyNhanSu authorization, IGhiNhatKyNhanSu auditLog,
                                 ITransactionBoundary transactions) {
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
                if (!phanQuyenThanhVien.hasQuyen(command.actorId(), vn.clinicmanagement.domain.common.enums.HanhDongQuyen.TAO)) {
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

                cacNhanVienThanhVien.them(nhanVien);
                if (nhanVien.getId() == null) {
                    throw new IllegalStateException("Kho lưu trữ không cấp ID cho nhân viên mới.");
                }
                kiemToanNhatKy.recordNhatKyNhanSu(NhanSuKiemToanHanhDong.USER_CREATED, command.actorId(), nhanVien.getId());
                return KetQua.success(new CreateNhanVienBienNhan(
                        nhanVien.getId(), nhanVien.getMaNhanVien(), nhanVien.getUsername()));
            });
        } finally {
            java.util.Arrays.fill(matKhau, '\0');
            command.close();
        }
    }
}
