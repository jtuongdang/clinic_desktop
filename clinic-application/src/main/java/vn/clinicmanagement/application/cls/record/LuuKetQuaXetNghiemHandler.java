package vn.clinicmanagement.application.cls.record;

import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.XetNghiemKetQuaMatHangDauVao;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.TieuHaoDichVuCongKetNoi.SoLuongThucTe;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class LuuKetQuaXetNghiemHandler {
    private LuuKetQuaXetNghiemHandler() {}

    public interface TrangThaiMau {
        void markApprovedStatusAfterApprove(int orderId, int employeeId);
        void keepExecutingStatusAfterDraftSave(int orderId, int employeeId);
        void ensureSpecimenTimestampsOnResult(int orderId, int employeeId);
    }

    public record KetQuaLuu(int savedCount, List<String> notices) {}

    public static KetQua<RecordDichVuKetQuaBienNhan> saveResult(RecordDichVuKetQuaHandler handler,
            TrangThaiMau statusStore, RecordDichVuKetQuaCommand command, int employeeId) {
        var result = handler.handle(command);
        if (result != null && result.isSuccess()) statusStore.ensureSpecimenTimestampsOnResult(command.orderId(), employeeId);
        return result;
    }

    public static KetQuaLuu saveBatch(RecordDichVuKetQuaHandler handler, TrangThaiMau statusStore,
            Map<Integer, List<XetNghiemKetQuaMatHangDauVao>> itemsByOrder, Map<Integer, String> noteByOrder,
            String conclusionInput, PhanQuyenNguCanh auth, boolean approveFinal,
            Map<Integer, List<SoLuongThucTe>> actualByOrder, Map<Integer, UUID> consumptionOperationKeys) {
        List<String> notices = new ArrayList<>();
        int savedCount = 0;
        KiemToanTacNhanNguCanh audit = new KiemToanTacNhanNguCanh(
                auth.employeeId(), auth.roleId(), auth.roleCode(),
                auth.facilityId(), auth.departmentId(), "DESKTOP", UUID.randomUUID());
        for (var entry : itemsByOrder.entrySet()) {
            int ordId = entry.getKey();
            List<XetNghiemKetQuaMatHangDauVao> items = entry.getValue();
            String conclusion = !conclusionInput.isEmpty()
                    ? conclusionInput
                    : noteByOrder.getOrDefault(ordId, "");
            RecordDichVuKetQuaCommand cmd = new RecordDichVuKetQuaCommand(
                    ordId, "", conclusion, "", items, auth, audit,actualByOrder.getOrDefault(ordId,List.of()),
                    consumptionOperationKeys.computeIfAbsent(ordId,ignored->UUID.randomUUID()), approveFinal);
            var res = handler.handle(cmd);
            if (res != null && res.isSuccess()) {
                if (approveFinal) {
                    String consumptionStatus = res.getValue().map(RecordDichVuKetQuaBienNhan::consumptionStatus).orElse("");
                    if ("PENDING".equals(consumptionStatus)) notices.add("CLS-" + ordId + ": tiêu hao chờ bổ sung tồn tủ trực.");
                    if ("NO_DEFINITION".equals(consumptionStatus)) notices.add("CLS-" + ordId + ": chưa có định mức tiêu hao.");
                    if ("NOT_TRIGGERED".equals(consumptionStatus)) notices.add("CLS-" + ordId + ": cấu hình thời điểm cũ chưa hỗ trợ trừ kho.");
                    statusStore.markApprovedStatusAfterApprove(ordId, auth.employeeId());
                } else {
                    statusStore.keepExecutingStatusAfterDraftSave(ordId, auth.employeeId());
                }
                savedCount++;
            } else {
                notices.add("CLS-" + ordId + ": " + (res == null ? "Không lưu được kết quả." :
                        res.getError().map(e -> e.message()).orElse("Không lưu được kết quả.")));
            }
        }
        return new KetQuaLuu(savedCount, List.copyOf(notices));
    }
}
