package vn.clinicmanagement.application.examination.transfer;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;
import vn.clinicmanagement.domain.examination.TransferLyDoMa;

import java.util.UUID;

public record TransferLuotKhamCommand(
        int idLuotKham,
        int idPhongDichDen,
        TransferLyDoMa maLyDo,
        String ghiChuChuyen,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements ICommand<TransferLuotKhamBienNhan> {

    public TransferLuotKhamCommand(int visitId, int destinationRoomId, TransferLyDoMa reasonCode,
                                String transferNote, PhanQuyenNguCanh authorizationContext) {
        this(visitId, destinationRoomId, reasonCode, transferNote, authorizationContext,
                authorizationContext != null && authorizationContext.isValid()
                        ? new KiemToanTacNhanNguCanh(
                                authorizationContext.idNhanVien(),
                                authorizationContext.idVaiTro(),
                                authorizationContext.maVaiTro(),
                                authorizationContext.idCoSo(),
                                authorizationContext.idKhoa(),
                                null,
                                UUID.randomUUID())
                        : null);
    }

    public TransferLuotKhamCommand(int visitId, int destinationRoomId, TransferLyDoMa reasonCode,
                                PhanQuyenNguCanh authorizationContext) {
        this(visitId, destinationRoomId, reasonCode, null, authorizationContext);
    }

    public PhanQuyenNguCanh context() {
        return nguCanhPhanQuyen;
    }

    public String note() {
        return ghiChuChuyen;
    }
}
