package vn.clinicmanagement.application.cls;

import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamHandler;
import vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamQuery;
import vn.clinicmanagement.application.cls.request.YeuCauDichVuBienNhan;
import vn.clinicmanagement.application.cls.request.YeuCauDichVuCommand;
import vn.clinicmanagement.application.cls.request.YeuCauDichVuHandler;
import vn.clinicmanagement.application.common.KetQua;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

public final class LuuChiDinhDichVuHandler {
    private LuuChiDinhDichVuHandler() {}

    public record DongChiDinh(int serviceId, String code, String name, String serviceType, int quantity, BigDecimal unitPriceValue) {}

    public record SaveOrdersOutcome(
            int savedCount,
            List<DichVuYeuCauDuLieu> savedOrders,
            List<DichVuYeuCauDuLieu> refreshedOrders) {}

    public static KetQua<SaveOrdersOutcome> save(YeuCauDichVuHandler orderService,
            GetDichVuTheoLuotKhamHandler getServicesByVisit, ToIntFunction<String> lookupServiceId,
            int currentVisitId, int currentDoctorId, PhanQuyenNguCanh context, String doctorNotes,
            Integer performingRoomId, List<DongChiDinh> itemsToSave) {
        int savedCount = 0;
        List<DichVuYeuCauDuLieu> savedOrders = new ArrayList<>();
        for (DongChiDinh item : itemsToSave) {
            int resolvedServiceId = item.serviceId > 0 ? item.serviceId : lookupServiceId.applyAsInt(item.code);
            if (resolvedServiceId <= 0) {
                return KetQua.failure("SERVICE_NOT_FOUND",
                        "Dịch vụ [" + item.code + "] chưa có trong danh mục CSDL.");
            }
            BigDecimal qty = BigDecimal.valueOf(Math.max(1, item.quantity));
            var cmd = new YeuCauDichVuCommand(currentVisitId, resolvedServiceId, qty,
                    performingRoomId, doctorNotes, context, null);
            KetQua<YeuCauDichVuBienNhan> result = orderService.handle(cmd);
            if (result == null || !result.isSuccess()) {
                String msg = result == null ? "Không nhận được kết quả lưu."
                        : result.getError().map(e -> e.message()).orElse("Không thể lưu dịch vụ.");
                return KetQua.failure("SAVE_FAILED", msg);
            }
            YeuCauDichVuBienNhan receipt = result.getValue().orElse(null);
            int orderId = receipt != null ? receipt.orderId() : 0;
            LocalDateTime orderedAt = receipt != null && receipt.orderedAt() != null
                    ? receipt.orderedAt() : LocalDateTime.now();
            savedOrders.add(new DichVuYeuCauDuLieu(
                    orderId, currentVisitId, resolvedServiceId, item.code, item.name,
                    item.serviceType, currentDoctorId, qty,
                    item.unitPriceValue, "DA_CHI_DINH", null, null, null,
                    performingRoomId, null, orderedAt, null, null, List.of()));
            savedCount++;
        }

        List<DichVuYeuCauDuLieu> refreshedOrders = null;
        if (getServicesByVisit != null) {
            KiemToanTacNhanNguCanh actor = new KiemToanTacNhanNguCanh(
                    context.employeeId(), context.roleId(), context.roleCode(),
                    context.facilityId(), context.departmentId(),
                    "DESKTOP_UI", java.util.UUID.randomUUID());
            KetQua<List<DichVuYeuCauDuLieu>> refreshed = getServicesByVisit
                    .handle(new GetDichVuTheoLuotKhamQuery(currentVisitId, context, actor));
            if (refreshed != null && refreshed.isSuccess()) {
                refreshedOrders = refreshed.getValue().orElse(List.of());
            }
        }
        return KetQua.success(new SaveOrdersOutcome(savedCount, savedOrders, refreshedOrders));
    }
}
