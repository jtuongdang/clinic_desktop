package vn.clinicmanagement.web.security;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;

import java.util.UUID;

/**
 * Phiên làm việc nhân viên HIS được giải mã từ JWT ở phía server.
 * Không bao giờ nhận trực tiếp từ body request của client.
 */
public record HisSessionPrincipal(
        int userId,
        String username,
        String fullName,
        int roleId,
        String roleCode,
        String roleName,
        int facilityId,
        String facilityName,
        int departmentId,
        String departmentName,
        String sessionId,
        long exp) {

    public PhanQuyenNguCanh toPhanQuyenNguCanh() {
        return new PhanQuyenNguCanh(
                userId,
                roleId,
                roleCode,
                facilityId,
                departmentId,
                UUID.fromString(sessionId));
    }

    public KiemToanTacNhanNguCanh toKiemToanTacNhanNguCanh() {
        return new KiemToanTacNhanNguCanh(
                userId,
                roleId,
                roleCode,
                facilityId,
                departmentId,
                "WEB-HIS",
                UUID.fromString(sessionId));
    }
}
