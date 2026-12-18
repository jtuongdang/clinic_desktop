package vn.clinicmanagement.application.inventory.dispense;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.Command;

import java.util.UUID;

public record DispenseDonThuocCommand(
        int idDonThuoc,
        int idDuocSi,
        int idKho,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements Command<DispenseDonThuocBienNhan> {

    public DispenseDonThuocCommand(
            int prescriptionId,
            int pharmacistId,
            int warehouseId,
            PhanQuyenNguCanh authorizationContext) {
        this(prescriptionId, pharmacistId, warehouseId, authorizationContext, taoTacNhanKiemToan(authorizationContext));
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
