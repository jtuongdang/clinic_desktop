package vn.clinicmanagement.application.hr.update;

import vn.clinicmanagement.application.hr.audit.NhanSuKiemToanHanhDong;
import vn.clinicmanagement.application.hr.audit.NhanSuKiemToanNhatKy;
import vn.clinicmanagement.application.hr.authorization.NhanSuPhanQuyen;

import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;

public final class UpdateNhanVienTrangThaiHandler implements
        CommandHandler<UpdateNhanVienTrangThaiCommand, UpdateNhanVienTrangThaiBienNhan> {
    private final INhanVienRepository cacNhanVienThanhVien;
    private final NhanSuPhanQuyen phanQuyenThanhVien;
    private final NhanSuKiemToanNhatKy kiemToanNhatKy;
    private final TransactionBoundary quanLyGiaoDichThanhVien;

    public UpdateNhanVienTrangThaiHandler(INhanVienRepository employees, NhanSuPhanQuyen authorization,
                                       NhanSuKiemToanNhatKy auditLog, TransactionBoundary transactions) {
        this.cacNhanVienThanhVien = employees;
        this.phanQuyenThanhVien = authorization;
        this.kiemToanNhatKy = auditLog;
        this.quanLyGiaoDichThanhVien = transactions;
    }

    @Override
    public KetQua<UpdateNhanVienTrangThaiBienNhan> handle(UpdateNhanVienTrangThaiCommand command) {
        if (command == null || command.idTacNhan() <= 0 || command.idNhanVien() <= 0) {
            return KetQua.failure("HR_INVALID", "Thông tin cập nhật nhân viên không hợp lệ.");
        }
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            if (!phanQuyenThanhVien.coQuyenQuanLyNhanSu(command.idTacNhan())) {
                return KetQua.failure("HR_FORBIDDEN", "Không có quyền quản lý nhân viên.");
            }
            NhanVien nhanVien = cacNhanVienThanhVien.getById(command.idNhanVien()).orElse(null);
            if (nhanVien == null || nhanVien.isDeleted()) {
                return KetQua.failure("HR_EMPLOYEE_NOT_FOUND", "Không tìm thấy nhân viên.");
            }
            if (command.dangHoatDong()) nhanVien.moKhoaTaiKhoan();
            else nhanVien.khoaTaiKhoan();
            nhanVien.markAsUpdated(command.idTacNhan());
            cacNhanVienThanhVien.update(nhanVien);
            NhanSuKiemToanHanhDong hanhDong = command.dangHoatDong()
                    ? NhanSuKiemToanHanhDong.USER_UPDATED : NhanSuKiemToanHanhDong.USER_DEACTIVATED;
            kiemToanNhatKy.ghiNhatKyNhanSu(hanhDong, command.idTacNhan(), nhanVien.getId());
            return KetQua.success(new UpdateNhanVienTrangThaiBienNhan(nhanVien.getId(), nhanVien.isHoatDong()));
        });
    }
}
