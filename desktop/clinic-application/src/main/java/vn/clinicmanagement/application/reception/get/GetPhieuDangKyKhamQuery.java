package vn.clinicmanagement.application.reception.get;

import vn.clinicmanagement.application.reception.print.PhieuDangKyKhamDTO;
import vn.clinicmanagement.application.common.interfaces.IQuery;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
/** Yêu cầu đọc phiếu, định danh bằng lượt khám thay vì nội dung đang gõ trên form. */
public record GetPhieuDangKyKhamQuery(int idLuotKham, PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan,
        vn.clinicmanagement.domain.common.enums.HanhDongQuyen hanhDong) implements IQuery<PhieuDangKyKhamDTO> {
    public GetPhieuDangKyKhamQuery(int visitId, PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        this(visitId, context, actor, vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM);
    }
}
