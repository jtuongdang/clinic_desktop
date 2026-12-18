package vn.clinicmanagement.desktop.modules.examination;

import java.util.Optional;
import java.util.UUID;
import vn.clinicmanagement.application.authorization.ports.HoatDongPhienConnection.ActiveSession;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

/** Chỉ dùng danh tính của phiên đăng nhập hợp lệ, không tự thay bằng ID mặc định. */
public final class KhamBenhPhienNguCanh {
    private KhamBenhPhienNguCanh() {}
    // Tìm đang hoạt động phiên làm việc
    public static Optional<ActiveSession> findActiveSession(UUID sessionId) {
        var nguCanh = current();
        if (nguCanh == null || !nguCanh.idPhien().equals(sessionId)) return Optional.empty();
        return Optional.of(new ActiveSession(sessionId, nguCanh.idNhanVien(), nguCanh.idVaiTro(), nguCanh.maVaiTro(),
                nguCanh.idCoSo(), nguCanh.idKhoa(), true, true, true));
    }

    // Lấy thông tin hiện tại
    public static PhanQuyenNguCanh current() {
        NguoiDungPhien phien = NguoiDungPhien.getInstance();
        if (!phien.isLoggedOn() || phien.isLocked() || phien.getSessionId() == null) return null;
        try {
            var nguCanh = new PhanQuyenNguCanh(phien.getUserId(), phien.getRoleId(),
                    phien.getRoleCode(), phien.getFacilityId(), phien.getDepartmentId(),
                    UUID.fromString(phien.getSessionId()));
            return nguCanh.isValid() ? nguCanh : null;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
