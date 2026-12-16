package vn.clinicmanagement.application.hr.update;

import vn.clinicmanagement.application.hr.NhanSuKiemToanHanhDong;
import vn.clinicmanagement.application.hr.NhanSuKiemToanNhatKy;
import vn.clinicmanagement.application.hr.NhanSuPhanQuyen;

import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;

public final class UpdateNhanVienTrangThaiHandler implements
        CommandHandler<UpdateNhanVienTrangThaiCommand, UpdateNhanVienTrangThaiBienNhan> {
    private final INhanVienRepository employees;
    private final NhanSuPhanQuyen authorization;
    private final NhanSuKiemToanNhatKy auditLog;
    private final TransactionBoundary transactions;

    public UpdateNhanVienTrangThaiHandler(INhanVienRepository employees, NhanSuPhanQuyen authorization,
                                       NhanSuKiemToanNhatKy auditLog, TransactionBoundary transactions) {
        this.employees = employees;
        this.authorization = authorization;
        this.auditLog = auditLog;
        this.transactions = transactions;
    }

    @Override
    public KetQua<UpdateNhanVienTrangThaiBienNhan> handle(UpdateNhanVienTrangThaiCommand command) {
        if (command == null || command.actorId() <= 0 || command.employeeId() <= 0) {
            return KetQua.failure("HR_INVALID", "Thông tin cập nhật nhân viên không hợp lệ.");
        }
        return transactions.inTransaction(() -> {
            if (!authorization.canManageEmployees(command.actorId())) {
                return KetQua.failure("HR_FORBIDDEN", "Không có quyền quản lý nhân viên.");
            }
            NhanVien employee = employees.getById(command.employeeId()).orElse(null);
            if (employee == null || employee.isDeleted()) {
                return KetQua.failure("HR_EMPLOYEE_NOT_FOUND", "Không tìm thấy nhân viên.");
            }
            if (command.active()) employee.moKhoaTaiKhoan();
            else employee.khoaTaiKhoan();
            employee.markAsUpdated(command.actorId());
            employees.update(employee);
            NhanSuKiemToanHanhDong action = command.active()
                    ? NhanSuKiemToanHanhDong.USER_UPDATED : NhanSuKiemToanHanhDong.USER_DEACTIVATED;
            auditLog.append(action, command.actorId(), employee.getId());
            return KetQua.success(new UpdateNhanVienTrangThaiBienNhan(employee.getId(), employee.isHoatDong()));
        });
    }
}
