package vn.clinicmanagement.application.authorization;

import vn.clinicmanagement.application.authorization.PhanQuyenQuyetDinh.ReasonCode;

import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Cổng ứng dụng mặc định từ chối, dùng để kiểm tra vai trò, phân công, phạm vi và ma trận quyền.
 */
public final class PhanQuyenDichVu {
    private final HoatDongPhienConnection activeSessionPort;
    private final INhanVienRepository employeeRepository;
    private final IHeThongRepository systemRepository;

    /** Khởi tạo bộ kiểm tra bằng nguồn phiên nhân viên và ma trận quyền */
    public PhanQuyenDichVu(HoatDongPhienConnection activeSessionPort,
                                INhanVienRepository employeeRepository,
                                IHeThongRepository systemRepository) {
        this.activeSessionPort = Objects.requireNonNull(activeSessionPort);
        this.employeeRepository = Objects.requireNonNull(employeeRepository);
        this.systemRepository = Objects.requireNonNull(systemRepository);
    }

    /** Đánh giá quyền theo phiên vai trò phân hệ hành động và phạm vi */
    public PhanQuyenQuyetDinh evaluate(PhanQuyenYeuCau request) {
        // INVALID_REQUEST yêu cầu thiếu hoặc có dữ liệu không hợp lệ
        if (request == null) return PhanQuyenQuyetDinh.deny(ReasonCode.INVALID_REQUEST);
        PhanQuyenNguCanh context = request.context();
        if (context == null || !context.isValid()) {
            // INVALID_CONTEXT thông tin phiên hoặc người dùng không hợp lệ
            return PhanQuyenQuyetDinh.deny(ReasonCode.INVALID_CONTEXT);
        }
        if (!DaDuyetVaiTroMa.isAllowed(context.roleCode())) {
            // ROLE_INVALID mã vai trò không được hệ thống chấp nhận
            return PhanQuyenQuyetDinh.deny(ReasonCode.ROLE_INVALID);
        }
        if (request.action() == null || request.targetFacilityId() <= 0 || request.targetDepartmentId() <= 0) {
            // INVALID_REQUEST thiếu hành động hoặc phạm vi đích không hợp lệ
            return PhanQuyenQuyetDinh.deny(ReasonCode.INVALID_REQUEST);
        }
        if (request.action() == HanhDongQuyen.AUDIT_READ) {
            // AUDIT_READ_DENIED quyền đọc kiểm toán được xử lý ở luồng riêng
            return PhanQuyenQuyetDinh.deny(ReasonCode.AUDIT_READ_DENIED);
        }
        String module = normalize(request.moduleCode());
        // MODULE_INVALID mã phân hệ trống hoặc không hợp lệ
        if (module == null) return PhanQuyenQuyetDinh.deny(ReasonCode.MODULE_INVALID);
        if (request.targetFacilityId() != context.facilityId()
                || request.targetDepartmentId() != context.departmentId()) {
            // TARGET_MISMATCH cơ sở hoặc khoa đích khác với phiên hiện tại
            return PhanQuyenQuyetDinh.deny(ReasonCode.TARGET_MISMATCH);
        }

        try {
            var assignment = checkActiveAssignment(context);
            // Trả lại kết quả từ chối nếu phiên hoặc phân công không hợp lệ
            if (!assignment.allowed()) return assignment;

            List<MaTranPhanQuyen> matrix = systemRepository.getMatrixByRoleId(context.roleId());
            // DEPENDENCY_FAILURE không lấy được ma trận quyền
            if (matrix == null) return PhanQuyenQuyetDinh.deny(ReasonCode.DEPENDENCY_FAILURE);
            List<MaTranPhanQuyen> matches = matrix.stream().filter(permission -> permission != null
                    && !permission.isDeleted()
                    && permission.getMaVaiTro() == context.roleId()
                    && request.action() == permission.getHanhDong()
                    && module.equals(normalize(permission.getPhanHe()))).toList();
            // PERMISSION_MISSING vai trò chưa được cấp quyền này
            if (matches.isEmpty()) return PhanQuyenQuyetDinh.deny(ReasonCode.PERMISSION_MISSING);
            // PERMISSION_AMBIGUOUS có nhiều quyền trùng nhau
            if (matches.size() != 1) return PhanQuyenQuyetDinh.deny(ReasonCode.PERMISSION_AMBIGUOUS);
            MaTranPhanQuyen grant = matches.get(0);
            // PERMISSION_DENIED quyền bị tắt hoặc phạm vi chưa được hỗ trợ
            if (!grant.isDuocPhep()) return PhanQuyenQuyetDinh.deny(ReasonCode.PERMISSION_DENIED);
            if (grant.getPhamViDuLieu() != PhamViDuLieu.KHOA_PHONG) {
                return PhanQuyenQuyetDinh.deny(ReasonCode.PERMISSION_DENIED);
            }
            // ALLOWED yêu cầu thỏa mãn mọi điều kiện phân quyền
            return PhanQuyenQuyetDinh.allow();
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure(
                    "AUTHORIZATION_EVALUATE", "DEPENDENCY_FAILURE", UUID.randomUUID().toString(), ex);
            // DEPENDENCY_FAILURE có lỗi khi kiểm tra phiên hoặc quyền
            return PhanQuyenQuyetDinh.deny(ReasonCode.DEPENDENCY_FAILURE);
        }
    }

    /** Kiểm tra phiên và phân công cho luồng có quy tắc vai trò trong nghiệp vụ. */
    public PhanQuyenQuyetDinh evaluateActiveAssignment(PhanQuyenNguCanh context) {
        if (context == null || !context.isValid()) {
            // INVALID_CONTEXT thông tin phiên hoặc người dùng không hợp lệ
            return PhanQuyenQuyetDinh.deny(ReasonCode.INVALID_CONTEXT);
        }
        if (!DaDuyetVaiTroMa.isAllowed(context.roleCode())) {
            // ROLE_INVALID mã vai trò không được hệ thống chấp nhận
            return PhanQuyenQuyetDinh.deny(ReasonCode.ROLE_INVALID);
        }
        try {
            // Trả kết quả kiểm tra phiên và phân công
            return checkActiveAssignment(context);
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure(
                    "AUTHORIZATION_EVALUATE", "DEPENDENCY_FAILURE", UUID.randomUUID().toString(), ex);
            // DEPENDENCY_FAILURE có lỗi khi kiểm tra phiên hoặc phân công
            return PhanQuyenQuyetDinh.deny(ReasonCode.DEPENDENCY_FAILURE);
        }
    }

    /** Kiểm tra phiên còn hiệu lực và nhân viên được gán đúng vai trò cùng phạm vi */
    private PhanQuyenQuyetDinh checkActiveAssignment(PhanQuyenNguCanh context) {
        Optional<HoatDongPhienConnection.ActiveSession> sessionResult = activeSessionPort.findActiveSession(context.sessionId());
        if (sessionResult == null || sessionResult.isEmpty()) {
            // SESSION_INVALID phiên không tồn tại hoặc không còn hoạt động
            return PhanQuyenQuyetDinh.deny(ReasonCode.SESSION_INVALID);
        }
        HoatDongPhienConnection.ActiveSession session = sessionResult.get();
        if (!session.active() || !session.unlocked() || !session.notExpired()
                || !Objects.equals(session.sessionId(), context.sessionId())
                || session.employeeId() != context.employeeId()
                || session.roleId() != context.roleId()
                || !sameCode(session.roleCode(), context.roleCode())
                || session.facilityId() != context.facilityId()
                || session.departmentId() != context.departmentId()) {
            // SESSION_INVALID phiên bị khóa hết hạn hoặc sai thông tin
            return PhanQuyenQuyetDinh.deny(ReasonCode.SESSION_INVALID);
        }

        Optional<NhanVien> employeeResult = employeeRepository.getById(context.employeeId());
        if (employeeResult == null || employeeResult.isEmpty()) {
            // EMPLOYEE_INVALID không tìm thấy nhân viên trong hệ thống
            return PhanQuyenQuyetDinh.deny(ReasonCode.EMPLOYEE_INVALID);
        }
        NhanVien employee = employeeResult.get();
        if (!employee.isHoatDong() || employee.isDeleted()
                || employee.getId() == null || employee.getId() != context.employeeId()) {
            // EMPLOYEE_INVALID nhân viên bị ngừng hoạt động hoặc sai mã
            return PhanQuyenQuyetDinh.deny(ReasonCode.EMPLOYEE_INVALID);
        }

        List<VaiTro> roles = employeeRepository.getAssignedRoles(context.employeeId());
        // DEPENDENCY_FAILURE không đọc được vai trò đã phân công
        if (roles == null) return PhanQuyenQuyetDinh.deny(ReasonCode.DEPENDENCY_FAILURE);
        long roleMatches = roles.stream().filter(role -> role != null && !role.isDeleted()
                && role.getId() != null && role.getId() == context.roleId()
                && sameCode(role.getTenVaiTro(), context.roleCode())).count();
        // ROLE_INVALID vai trò trong phiên không khớp phân công hiện tại
        if (roleMatches != 1) return PhanQuyenQuyetDinh.deny(ReasonCode.ROLE_INVALID);

        List<NhanVienWorkPhamVi> scopes = employeeRepository.getAssignedWorkScopes(context.employeeId());
        // DEPENDENCY_FAILURE không đọc được phạm vi đã phân công
        if (scopes == null) return PhanQuyenQuyetDinh.deny(ReasonCode.DEPENDENCY_FAILURE);
        long scopeMatches = scopes.stream().filter(scope -> scope != null
                && scope.maCoSo() == context.facilityId()
                && scope.maKhoa() == context.departmentId()).count();
        // SCOPE_INVALID nhân viên chưa được gán đúng cơ sở và khoa
        if (scopeMatches != 1) return PhanQuyenQuyetDinh.deny(ReasonCode.SCOPE_INVALID);
        // ALLOWED phiên vai trò và phạm vi phân công đều hợp lệ
        return PhanQuyenQuyetDinh.allow();
    }

    /** Chuẩn hóa mã bằng cách bỏ khoảng trắng và chuyển thành chữ hoa */
    private static String normalize(String value) {
        // Trả null nếu mã không có giá trị
        return value == null || value.isBlank() ? null : value.trim().toUpperCase(Locale.ROOT);
    }

    /** So sánh hai mã sau khi đã chuẩn hóa */
    private static boolean sameCode(String left, String right) {
        String normalizedLeft = normalize(left);
        String normalizedRight = normalize(right);
        // Trả true khi hai mã đều hợp lệ và giống nhau
        return normalizedLeft != null && normalizedLeft.equals(normalizedRight);
    }
}
