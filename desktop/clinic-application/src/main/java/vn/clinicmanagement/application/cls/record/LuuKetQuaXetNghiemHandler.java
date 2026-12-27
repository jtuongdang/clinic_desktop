package vn.clinicmanagement.application.cls.record;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.inventory.interfaces.ITieuHaoDichVuRepository.SoLuongThucTe;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class LuuKetQuaXetNghiemHandler {
    private LuuKetQuaXetNghiemHandler() {}

    public record KetQuaLuu(int soBanDaLuu, List<String> thongBao) {}

    public static KetQuaLuu saveBatch(RecordDichVuKetQuaHandler handler,
            Map<Integer, List<XetNghiemKetQuaMatHangDauVao>> itemsByOrder, Map<Integer, String> noteByOrder,
            String conclusionInput, PhanQuyenNguCanh auth, boolean approveFinal,
            Map<Integer, List<SoLuongThucTe>> actualByOrder, Map<Integer, UUID> consumptionOperationKeys) {
        List<String> cacThongBao = new ArrayList<>();
        int soLuongDaLuu = 0;
        KiemToanTacNhanNguCanh kiemToan = new KiemToanTacNhanNguCanh(
                auth.idNhanVien(), auth.idVaiTro(), auth.maVaiTro(),
                auth.idCoSo(), auth.idKhoa(), "DESKTOP", UUID.randomUUID());
        for (var banGhi : itemsByOrder.entrySet()) {
            int ordId = banGhi.getKey();
            List<XetNghiemKetQuaMatHangDauVao> cacPhanTu = banGhi.getValue();
            String ketLuan = !conclusionInput.isEmpty()
                    ? conclusionInput
                    : noteByOrder.getOrDefault(ordId, "");
            RecordDichVuKetQuaCommand cmd = new RecordDichVuKetQuaCommand(
                    ordId, "", ketLuan, "", cacPhanTu, auth, kiemToan,actualByOrder.getOrDefault(ordId,List.of()),
                    consumptionOperationKeys.computeIfAbsent(ordId,ignored->UUID.randomUUID()), approveFinal);
            var res = handler.handle(cmd);
            if (res != null && res.isSuccess()) {
                if (approveFinal) {
                    String trangThaiTieuHao = res.getValue().map(RecordDichVuKetQuaBienNhan::trangThaiTieuHao).orElse("");
                    if ("PENDING".equals(trangThaiTieuHao)) cacThongBao.add("CLS-" + ordId + ": tiêu hao chờ bổ sung tồn tủ trực.");
                    if ("NO_DEFINITION".equals(trangThaiTieuHao)) cacThongBao.add("CLS-" + ordId + ": chưa có định mức tiêu hao.");
                    if ("NOT_TRIGGERED".equals(trangThaiTieuHao)) cacThongBao.add("CLS-" + ordId + ": cấu hình thời điểm cũ chưa hỗ trợ trừ kho.");
                }
                soLuongDaLuu++;
            } else {
                cacThongBao.add("CLS-" + ordId + ": " + (res == null ? "Không lưu được kết quả." :
                        res.getError().map(e -> e.thongDiep()).orElse("Không lưu được kết quả.")));
            }
        }
        return new KetQuaLuu(soLuongDaLuu, List.copyOf(cacThongBao));
    }
}
