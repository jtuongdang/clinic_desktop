package vn.clinicmanagement.application.examination.cancel;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;

public record CancelLuotKhamCommand(
        int idLuotKham,
        String lyDoHuy,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements ICommand<CancelLuotKhamBienNhan> {
}
