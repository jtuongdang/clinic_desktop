package vn.clinicmanagement.application.reception.get;

import vn.clinicmanagement.application.reception.TiepDonReadKiemToan;

import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.authorization.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.common.QueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;

import java.util.List;

/** Đọc danh sách chọn phòng đang hoạt động sau khi kiểm tra quyền. */
public final class GetHoatDongTiepDonPhongHandler
        implements QueryHandler<GetHoatDongTiepDonPhongQuery, List<PhongKham>> {
    private final IPhongKhamRepository rooms;
    private final PhanQuyenDichVu authorization;
    private final KiemToanWriteConnection audit;

    public GetHoatDongTiepDonPhongHandler(IPhongKhamRepository rooms, PhanQuyenDichVu authorization,
                                          KiemToanWriteConnection audit) {
        this.rooms = rooms;
        this.authorization = authorization;
        this.audit = audit;
    }

    @Override
    public KetQua<List<PhongKham>> handle(GetHoatDongTiepDonPhongQuery query) {
        if (query == null) return KetQua.failure("ROOM_CATALOG_FAILED", "Không thể tải danh sách phòng khám.");
        PhanQuyenQuyetDinh decision = TiepDonReadKiemToan.evaluate(query.authorizationContext(),
                query.auditActorContext(), authorization, "CATALOG");
        if (!decision.allowed()) {
            TiepDonReadKiemToan.denied(audit, query.auditActorContext(), decision);
            return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép xem danh mục phòng trong phiên hiện tại.");
        }
        try {
            var ctx = query.authorizationContext();
            List<PhongKham> result;
            if ("RECEPTIONIST".equals(ctx.roleCode()) || "ADMIN".equals(ctx.roleCode())) {
                try {
                    result = rooms.getActiveRoomsByFacility(ctx.facilityId());
                } catch (UnsupportedOperationException ignored) {
                    result = null;
                }
                if (result == null || result.isEmpty()) {
                    result = rooms.getActiveRoomsInScope(ctx.facilityId(), ctx.departmentId());
                }
            } else {
                result = rooms.getActiveRoomsInScope(ctx.facilityId(), ctx.departmentId());
            }
            TiepDonReadKiemToan.success(audit, query.auditActorContext(), KiemToanHanhDongMa.CATALOG_VIEW);
            return KetQua.success(result);
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure("RECEPTION_GET_ACTIVE_ROOMS", "ROOM_CATALOG_FAILED",
                    correlationId(query), ex);
            return KetQua.failure("ROOM_CATALOG_FAILED", "Không thể tải danh sách phòng khám.");
        }
    }

    private static String correlationId(GetHoatDongTiepDonPhongQuery query) {
        return query.auditActorContext() == null || query.auditActorContext().correlationId() == null
                ? null : query.auditActorContext().correlationId().toString();
    }
}
