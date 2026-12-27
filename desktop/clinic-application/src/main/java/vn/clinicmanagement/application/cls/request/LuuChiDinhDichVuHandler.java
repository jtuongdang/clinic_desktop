package vn.clinicmanagement.application.cls.request;

import vn.clinicmanagement.application.cls.dto.DichVuYeuCauDTO;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamHandler;
import vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamQuery;
import vn.clinicmanagement.application.common.KetQua;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

public final class LuuChiDinhDichVuHandler {
    private LuuChiDinhDichVuHandler() {}

    public record DongChiDinh(int idDichVu, String ma, String ten, String loaiDichVu, int soLuong, BigDecimal donGiaTri) {}

    public record SaveOrdersOutcome(
            int soBanDaLuu,
            List<DichVuYeuCauDTO> cacChiDinhDaLuu,
            List<DichVuYeuCauDTO> cacChiDinhDaTaiLai) {}

    public static KetQua<SaveOrdersOutcome> save(YeuCauDichVuHandler orderService,
            GetDichVuTheoLuotKhamHandler getServicesByVisit, ToIntFunction<String> lookupServiceId,
            int currentVisitId, int currentDoctorId, PhanQuyenNguCanh context, String doctorNotes,
            Integer performingRoomId, List<DongChiDinh> itemsToSave) {
        int soLuongDaLuu = 0;
        List<DichVuYeuCauDTO> daLuuCacChiDinh = new ArrayList<>();
        for (DongChiDinh phanTu : itemsToSave) {
            int daXacDinhMaDichVu = phanTu.idDichVu > 0 ? phanTu.idDichVu : lookupServiceId.applyAsInt(phanTu.ma);
            if (daXacDinhMaDichVu <= 0) {
                return KetQua.failure("SERVICE_NOT_FOUND",
                        "Dịch vụ [" + phanTu.ma + "] chưa có trong danh mục CSDL.");
            }
            BigDecimal qty = BigDecimal.valueOf(Math.max(1, phanTu.soLuong));
            var cmd = new YeuCauDichVuCommand(currentVisitId, daXacDinhMaDichVu, qty,
                    performingRoomId, doctorNotes, context, null);
            KetQua<YeuCauDichVuBienNhan> ketQua = orderService.handle(cmd);
            if (ketQua == null || !ketQua.isSuccess()) {
                String msg = ketQua == null ? "Không nhận được kết quả lưu."
                        : ketQua.getError().map(e -> e.thongDiep()).orElse("Không thể lưu dịch vụ.");
                return KetQua.failure("SAVE_FAILED", msg);
            }
            YeuCauDichVuBienNhan phieuThu = ketQua.getValue().orElse(null);
            int maChiDinh = phieuThu != null ? phieuThu.idChiDinh() : 0;
            LocalDateTime daChiDinhTai = phieuThu != null && phieuThu.thoiDiemChiDinh() != null
                    ? phieuThu.thoiDiemChiDinh() : LocalDateTime.now();
            daLuuCacChiDinh.add(new DichVuYeuCauDTO(
                    maChiDinh, currentVisitId, daXacDinhMaDichVu, phanTu.ma, phanTu.ten,
                    phanTu.loaiDichVu, currentDoctorId, qty,
                    phanTu.donGiaTri, "DA_CHI_DINH", null, null, null,
                    performingRoomId, null, daChiDinhTai, null, null, List.of()));
            soLuongDaLuu++;
        }

        List<DichVuYeuCauDTO> cacChiDinhDaLamMoi = null;
        if (getServicesByVisit != null) {
            KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(
                    context.idNhanVien(), context.idVaiTro(), context.maVaiTro(),
                    context.idCoSo(), context.idKhoa(),
                    "DESKTOP_UI", java.util.UUID.randomUUID());
            KetQua<List<DichVuYeuCauDTO>> refreshed = getServicesByVisit
                    .handle(new GetDichVuTheoLuotKhamQuery(currentVisitId, context, nguoiThucHien));
            if (refreshed != null && refreshed.isSuccess()) {
                cacChiDinhDaLamMoi = refreshed.getValue().orElse(List.of());
            }
        }
        return KetQua.success(new SaveOrdersOutcome(soLuongDaLuu, daLuuCacChiDinh, cacChiDinhDaLamMoi));
    }
}
