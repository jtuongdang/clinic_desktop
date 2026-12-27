package vn.clinicmanagement.application.cls.cancel;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;

public record CancelDichVuYeuCauCommand(
        int idChiDinh,
        String lyDo,
        PhanQuyenNguCanh nguCanhPhien,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan
) implements ICommand<CancelDichVuYeuCauBienNhan> {}
