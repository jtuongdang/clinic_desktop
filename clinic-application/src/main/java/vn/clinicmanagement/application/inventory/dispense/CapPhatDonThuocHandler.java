package vn.clinicmanagement.application.inventory.dispense;

import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.prescription.approve.ApproveDonThuocCommand;
import vn.clinicmanagement.application.prescription.approve.ApproveDonThuocHandler;

public final class CapPhatDonThuocHandler {
    private CapPhatDonThuocHandler() {}

    public static KetQua<DispenseDonThuocBienNhan> dispense(ApproveDonThuocHandler approve,
            DispenseDonThuocHandler dispense, ApproveDonThuocCommand approval, DispenseDonThuocCommand command) {
        if (approval != null) {
            var result = approve.handle(approval);
            if (result.isFailure()) {
                var error = result.getError().orElseThrow();
                return KetQua.failure(error.code(), error.message());
            }
        }
        return dispense.handle(command);
    }
}
