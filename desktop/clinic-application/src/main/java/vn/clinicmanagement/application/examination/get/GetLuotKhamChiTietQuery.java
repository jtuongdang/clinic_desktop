package vn.clinicmanagement.application.examination.get;

import vn.clinicmanagement.application.examination.dto.LuotKhamChiTietDTO;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQuery;

public record GetLuotKhamChiTietQuery(
        int idLuotKham,
        PhanQuyenNguCanh nguCanhPhien,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements IQuery<LuotKhamChiTietDTO> {

    public GetLuotKhamChiTietQuery(int visitId, PhanQuyenNguCanh sessionContext) {
        this(visitId, sessionContext, null);
    }

    public GetLuotKhamChiTietQuery(int visitId) {
        this(visitId, null, null);
    }
}
