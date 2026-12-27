package vn.clinicmanagement.desktop.modules.examination;

import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen;
import java.util.UUID;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong.ActiveSession;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;

/** Chỉ dùng danh tính của phiên đăng nhập hợp lệ, không tự thay bằng ID mặc định. */
public final class KhamBenhPhienNguCanh {
    private KhamBenhPhienNguCanh() {}
    // Tìm đang hoạt động phiên làm việc
    public static Optional<ActiveSession> findActiveSession(UUID sessionId) {
        return PhienVongDoiDichVu.findCurrentActiveSession(sessionId);
    }

    /** Chỉ đổ danh mục vào biểu mẫu của phiên đã yêu cầu. */
    public static <T> void loadCatalog(Callable<T> read, Consumer<T> apply) {
        var auth = current();
        if (auth == null) return;
        DocDuLieuNen.load(read, items -> {
            if (auth.equals(current())) apply.accept(items);
        }, error -> java.util.logging.Logger.getLogger(KhamBenhPhienNguCanh.class.getName())
                .warning("Không tải được danh mục chỉ định."));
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
