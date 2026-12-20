package vn.clinicmanagement.application.billing.payer;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;

import java.math.BigDecimal;

public record ChangeChiTietHoaDonDoiTuongCommand(
        int idHoaDon,
        int idDong,
        String loaiBenTraDichDen,
        BigDecimal giaDichVuDuPhong,
        BigDecimal giaBaoHiemDuPhong,
        Integer tyLeMucHuongGhiDe,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan
) implements ICommand<ChangeChiTietHoaDonDoiTuongBienNhan> {
    public ChangeChiTietHoaDonDoiTuongCommand(
            int invoiceId,
            int lineId,
            String targetPayerType,
            PhanQuyenNguCanh authorizationContext,
            KiemToanTacNhanNguCanh auditActorContext
    ) {
        this(invoiceId, lineId, targetPayerType, null, null, null, authorizationContext, auditActorContext);
    }
}
