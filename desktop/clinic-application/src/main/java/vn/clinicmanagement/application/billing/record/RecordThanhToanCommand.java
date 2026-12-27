package vn.clinicmanagement.application.billing.record;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RecordThanhToanCommand(
        int idHoaDon,
        BigDecimal soTien,
        PhuongThucThanhToan phuongThucThanhToan,
        LocalDate ngayDenHanNo,
        String ghiChu,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan,
        java.util.UUID idYeuCau
) implements ICommand<RecordThanhToanBienNhan> {
    public RecordThanhToanCommand(int invoiceId, BigDecimal amount, PhuongThucThanhToan paymentMethod,
            LocalDate debtDueDate, String notes, PhanQuyenNguCanh authorizationContext,
            KiemToanTacNhanNguCanh auditActorContext) {
        this(invoiceId, amount, paymentMethod, debtDueDate, notes, authorizationContext,
                auditActorContext, java.util.UUID.randomUUID());
    }
}
