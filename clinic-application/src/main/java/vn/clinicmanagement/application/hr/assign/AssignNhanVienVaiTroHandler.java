package vn.clinicmanagement.application.hr.assign;

import vn.clinicmanagement.application.hr.audit.NhanSuKiemToanHanhDong;
import vn.clinicmanagement.application.hr.audit.NhanSuKiemToanNhatKy;
import vn.clinicmanagement.application.hr.authorization.NhanSuPhanQuyen;
import vn.clinicmanagement.application.hr.ports.NhanVienVaiTroPhanCong;

import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;

import java.util.HashSet;

public final class AssignNhanVienVaiTroHandler implements
        CommandHandler<AssignNhanVienVaiTroCommand, AssignNhanVienVaiTroBienNhan> {
    private final INhanVienRepository cacNhanVienThanhVien;
    private final NhanVienVaiTroPhanCong vaiTroCacPhanCongThanhVien;
    private final NhanSuPhanQuyen phanQuyenThanhVien;
    private final NhanSuKiemToanNhatKy kiemToanNhatKy;
    private final TransactionBoundary quanLyGiaoDichThanhVien;

    public AssignNhanVienVaiTroHandler(INhanVienRepository employees, NhanVienVaiTroPhanCong roleAssignments,
                                      NhanSuPhanQuyen authorization, NhanSuKiemToanNhatKy auditLog,
                                      TransactionBoundary transactions) {
        this.cacNhanVienThanhVien = employees;
        this.vaiTroCacPhanCongThanhVien = roleAssignments;
        this.phanQuyenThanhVien = authorization;
        this.kiemToanNhatKy = auditLog;
        this.quanLyGiaoDichThanhVien = transactions;
    }

    @Override
    public KetQua<AssignNhanVienVaiTroBienNhan> handle(AssignNhanVienVaiTroCommand command) {
        if (command == null || command.idTacNhan() <= 0 || command.idNhanVien() <= 0
                || command.dsIdVaiTro().stream().anyMatch(id -> id == null || id <= 0)
                || new HashSet<>(command.dsIdVaiTro()).size() != command.dsIdVaiTro().size()) {
            return KetQua.failure("HR_INVALID", "Thông tin phân quyền nhân viên không hợp lệ.");
        }
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            if (!phanQuyenThanhVien.coQuyenQuanLyNhanSu(command.idTacNhan())) {
                return KetQua.failure("HR_FORBIDDEN", "Không có quyền quản lý nhân viên.");
            }
            NhanVien nhanVien = cacNhanVienThanhVien.getById(command.idNhanVien()).orElse(null);
            if (nhanVien == null || nhanVien.isDeleted()) {
                return KetQua.failure("HR_EMPLOYEE_NOT_FOUND", "Không tìm thấy nhân viên.");
            }
            vaiTroCacPhanCongThanhVien.replaceRoleIds(nhanVien.getId(), command.dsIdVaiTro());
            nhanVien.markAsUpdated(command.idTacNhan());
            cacNhanVienThanhVien.update(nhanVien);
            kiemToanNhatKy.ghiNhatKyNhanSu(NhanSuKiemToanHanhDong.ROLE_ASSIGNMENT_CHANGED, command.idTacNhan(), nhanVien.getId());
            return KetQua.success(new AssignNhanVienVaiTroBienNhan(nhanVien.getId(), command.dsIdVaiTro()));
        });
    }
}
