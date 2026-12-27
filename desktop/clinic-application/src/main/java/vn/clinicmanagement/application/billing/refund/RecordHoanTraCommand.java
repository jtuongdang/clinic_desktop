package vn.clinicmanagement.application.billing.refund;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;

import java.math.BigDecimal;
import java.util.UUID;

public record RecordHoanTraCommand(
        int idHoaDon,
        BigDecimal soTien,
        PhuongThucThanhToan phuongThucThanhToan,
        String lyDo,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan,
        UUID idYeuCau
) implements ICommand<RecordHoanTraBienNhan> {
    public RecordHoanTraCommand(
            int invoiceId,
            BigDecimal amount,
            PhuongThucThanhToan paymentMethod,
            String reason,
            PhanQuyenNguCanh authorizationContext,
            KiemToanTacNhanNguCanh auditActorContext
    ) {
        this(invoiceId, amount, paymentMethod, reason, authorizationContext, auditActorContext, UUID.randomUUID());
    }
}
