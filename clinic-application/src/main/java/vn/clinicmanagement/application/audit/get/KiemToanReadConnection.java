package vn.clinicmanagement.application.audit.get;

import java.time.LocalDateTime;
import java.util.List;

/** Cong doc nhat ky kiem toan cho tang ung dung. */
public interface KiemToanReadConnection {

    // Tim nhat ky theo bo loc va phan trang.
    List<KiemToanNhatKyDTO> timNhatKyKiemToan(
            String actor,
            String resourceType,
            String actionCode,
            LocalDateTime fromTime,
            LocalDateTime toTime,
            int page,
            int size
    );

    // Tim nhat ky voi phan trang mac dinh.
    default List<KiemToanNhatKyDTO> timNhatKyKiemToan(
            String actor,
            String resourceType,
            String actionCode,
            LocalDateTime fromTime,
            LocalDateTime toTime
    ) {
        return timNhatKyKiemToan(actor, resourceType, actionCode, fromTime, toTime, 0, 50);
    }

    // Tim nhat ky theo doi tuong truy van.
    default List<KiemToanNhatKyDTO> layNhatKyKiemToan(GetKiemToanNhatKyQuery query) {
        if (query == null) {
            return List.of();
        }
        return timNhatKyKiemToan(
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
