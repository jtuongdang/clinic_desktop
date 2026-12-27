package vn.clinicmanagement.application.inventory.dispense;

import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.prescription.approve.ApproveDonThuocCommand;
import vn.clinicmanagement.application.prescription.approve.ApproveDonThuocHandler;

public final class CapPhatDonThuocHandler {
    private CapPhatDonThuocHandler() {}

    public static KetQua<DispenseDonThuocBienNhan> dispense(ApproveDonThuocHandler approve,
            DispenseDonThuocHandler dispense, ApproveDonThuocCommand approval, DispenseDonThuocCommand command) {
        if (approval != null) {
            var ketQua = approve.handle(approval);
            if (ketQua.isFailure()) {
                var loi = ketQua.getError().orElseThrow();
                return KetQua.failure(loi.ma(), loi.thongDiep());
            }
        }
        return dispense.handle(command);
    }
}
