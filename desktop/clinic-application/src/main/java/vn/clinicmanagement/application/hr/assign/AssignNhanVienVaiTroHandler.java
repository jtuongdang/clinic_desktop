package vn.clinicmanagement.application.hr.assign;

import vn.clinicmanagement.application.hr.audit.NhanSuKiemToanHanhDong;
import vn.clinicmanagement.application.hr.interfaces.IGhiNhatKyNhanSu;
import vn.clinicmanagement.application.hr.interfaces.IKiemTraQuyenQuanLyNhanSu;
import vn.clinicmanagement.application.hr.interfaces.IPhanCongVaiTroNhanVienRepository;

import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;

import java.util.HashSet;

public final class AssignNhanVienVaiTroHandler implements
        ICommandHandler<AssignNhanVienVaiTroCommand, AssignNhanVienVaiTroBienNhan> {
    private final INhanVienRepository cacNhanVienThanhVien;
    private final IPhanCongVaiTroNhanVienRepository vaiTroCacPhanCongThanhVien;
    private final IKiemTraQuyenQuanLyNhanSu phanQuyenThanhVien;
    private final IGhiNhatKyNhanSu kiemToanNhatKy;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;

    public AssignNhanVienVaiTroHandler(INhanVienRepository employees, IPhanCongVaiTroNhanVienRepository roleAssignments,
                                      IKiemTraQuyenQuanLyNhanSu authorization, IGhiNhatKyNhanSu auditLog,
                                      ITransactionBoundary transactions) {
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
            if (!phanQuyenThanhVien.hasQuyen(command.idTacNhan(), vn.clinicmanagement.domain.common.enums.HanhDongQuyen.SUA)) {
                return KetQua.failure("HR_FORBIDDEN", "Không có quyền quản lý nhân viên.");
            }
            NhanVien nhanVien = cacNhanVienThanhVien.findTheoId(command.idNhanVien()).orElse(null);
            if (nhanVien == null || nhanVien.isDeleted()) {
                return KetQua.failure("HR_EMPLOYEE_NOT_FOUND", "Không tìm thấy nhân viên.");
            }
            vaiTroCacPhanCongThanhVien.thayDanhSachIdVaiTro(nhanVien.getId(), command.dsIdVaiTro());
            nhanVien.markAsUpdated(command.idTacNhan());
            cacNhanVienThanhVien.capNhat(nhanVien);
            kiemToanNhatKy.recordNhatKyNhanSu(NhanSuKiemToanHanhDong.ROLE_ASSIGNMENT_CHANGED, command.idTacNhan(), nhanVien.getId());
            return KetQua.success(new AssignNhanVienVaiTroBienNhan(nhanVien.getId(), command.dsIdVaiTro()));
        });
    }
}
