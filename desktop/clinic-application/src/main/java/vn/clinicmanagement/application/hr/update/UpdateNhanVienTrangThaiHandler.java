package vn.clinicmanagement.application.hr.update;

import vn.clinicmanagement.application.hr.audit.NhanSuKiemToanHanhDong;
import vn.clinicmanagement.application.hr.interfaces.IGhiNhatKyNhanSu;
import vn.clinicmanagement.application.hr.interfaces.IKiemTraQuyenQuanLyNhanSu;

import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;

public final class UpdateNhanVienTrangThaiHandler implements
        ICommandHandler<UpdateNhanVienTrangThaiCommand, UpdateNhanVienTrangThaiBienNhan> {
    private final INhanVienRepository cacNhanVienThanhVien;
    private final IKiemTraQuyenQuanLyNhanSu phanQuyenThanhVien;
    private final IGhiNhatKyNhanSu kiemToanNhatKy;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;

    public UpdateNhanVienTrangThaiHandler(INhanVienRepository employees, IKiemTraQuyenQuanLyNhanSu authorization,
                                       IGhiNhatKyNhanSu auditLog, ITransactionBoundary transactions) {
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
            if (!phanQuyenThanhVien.hasQuyen(command.idTacNhan(), vn.clinicmanagement.domain.common.enums.HanhDongQuyen.SUA)) {
                return KetQua.failure("HR_FORBIDDEN", "Không có quyền quản lý nhân viên.");
            }
            NhanVien nhanVien = cacNhanVienThanhVien.findTheoId(command.idNhanVien()).orElse(null);
            if (nhanVien == null || nhanVien.isDeleted()) {
                return KetQua.failure("HR_EMPLOYEE_NOT_FOUND", "Không tìm thấy nhân viên.");
            }
            if (command.dangHoatDong()) nhanVien.openKhoaTaiKhoan();
            else nhanVien.lockTaiKhoan();
            nhanVien.markAsUpdated(command.idTacNhan());
            cacNhanVienThanhVien.capNhat(nhanVien);
            NhanSuKiemToanHanhDong hanhDong = command.dangHoatDong()
                    ? NhanSuKiemToanHanhDong.USER_UPDATED : NhanSuKiemToanHanhDong.USER_DEACTIVATED;
            kiemToanNhatKy.recordNhatKyNhanSu(hanhDong, command.idTacNhan(), nhanVien.getId());
            return KetQua.success(new UpdateNhanVienTrangThaiBienNhan(nhanVien.getId(), nhanVien.isHoatDong()));
        });
    }
}
