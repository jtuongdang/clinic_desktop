package vn.clinicmanagement.application.audit.interfaces;

import vn.clinicmanagement.application.audit.get.GetKiemToanNhatKyQuery;
import vn.clinicmanagement.application.audit.get.KiemToanNhatKyDTO;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;

import java.time.LocalDateTime;
import java.util.List;

/** Cong doc nhat ky kiem toan cho tang ung dung. */
public interface IKiemToanReadRepository {
    default List<KiemToanNhatKyDTO> findTrongPhamVi(PhanQuyenNguCanh context, String actor,
            String resourceType, String actionCode, LocalDateTime fromTime, LocalDateTime toTime, int page, int size) {
        throw new UnsupportedOperationException("Nguồn đọc kiểm toán chưa hỗ trợ phạm vi.");
    }

    default List<KiemToanNhatKyDTO> findTrongCoSo(PhanQuyenNguCanh context, String actor,
            String resourceType, String actionCode, LocalDateTime fromTime, LocalDateTime toTime, int page, int size) {
        throw new UnsupportedOperationException("Nguồn đọc kiểm toán chưa hỗ trợ toàn cơ sở.");
    }

    // Tim nhat ky theo bo loc va phan trang.
    List<KiemToanNhatKyDTO> findNhatKyKiemToan(
            String actor,
            String resourceType,
            String actionCode,
            LocalDateTime fromTime,
            LocalDateTime toTime,
            int page,
            int size
    );

    // Tim nhat ky voi phan trang mac dinh.
    default List<KiemToanNhatKyDTO> findNhatKyKiemToan(
            String actor,
            String resourceType,
            String actionCode,
            LocalDateTime fromTime,
            LocalDateTime toTime
    ) {
        return findNhatKyKiemToan(actor, resourceType, actionCode, fromTime, toTime, 0, 50);
    }

    // Tim nhat ky theo doi tuong truy van.
    default List<KiemToanNhatKyDTO> getNhatKyKiemToan(GetKiemToanNhatKyQuery query) {
        if (query == null) {
            return List.of();
        }
        return findNhatKyKiemToan(
                query.getActor(),
                query.getResourceType(),
                query.getActionCode(),
                query.getFromTime(),
                query.getToTime(),
                query.getPage(),
                query.getPageSize()
        );
    }
}
