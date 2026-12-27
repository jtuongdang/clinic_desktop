package vn.clinicmanagement.application.auth.complete;

import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;

import vn.clinicmanagement.application.common.interfaces.ICommand;

import java.util.UUID;

/**
 * Lệnh hoàn tất đăng nhập sau khi người dùng chọn một vai trò và một phạm vi làm việc đã được phân công.
 */
public record CompleteDangNhapPhienCommand(
        DaXacThucNguoiDung nguoiDungDaXacThuc,
        DaXacThucNguoiDung.RoleChoice vaiTroDuocChon,
        DaXacThucNguoiDung.WorkScopeChoice phamViLamViecDuocChon,
        String idMayTram,
        UUID maTuongQuan) implements ICommand<DaHoanTatDangNhapPhien> {

    public CompleteDangNhapPhienCommand(
            DaXacThucNguoiDung authenticatedUser,
            DaXacThucNguoiDung.RoleChoice selectedRole,
            DaXacThucNguoiDung.WorkScopeChoice selectedWorkScope) {
        this(authenticatedUser, selectedRole, selectedWorkScope, null, null);
    }
}
