package vn.clinicmanagement.application.inventory.approve;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.Command;

import java.util.UUID;

public record ApproveKiemKeCommand(
        int idKiemKe,
        int idNguoiDuyet,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements Command<ApproveKiemKeBienNhan> {

    public ApproveKiemKeCommand(
            int stocktakeId, int approverId, PhanQuyenNguCanh authorizationContext) {
        this(stocktakeId, approverId, authorizationContext, taoTacNhanKiemToan(authorizationContext));
    }

    private static KiemToanTacNhanNguCanh taoTacNhanKiemToan(PhanQuyenNguCanh context) {
        return context != null && context.isValid()
                ? new KiemToanTacNhanNguCanh(
                        context.idNhanVien(),
                        context.idVaiTro(),
                        context.maVaiTro(),
                        context.idCoSo(),
                        context.idKhoa(),
                        null,
                        UUID.randomUUID())
                : null;
    }
}
