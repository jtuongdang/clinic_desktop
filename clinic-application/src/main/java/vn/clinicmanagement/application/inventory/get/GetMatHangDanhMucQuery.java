package vn.clinicmanagement.application.inventory.get;

import vn.clinicmanagement.application.inventory.dto.MatHangTongHopDTO;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.Query;

import java.util.List;
import java.util.UUID;

public record GetMatHangDanhMucQuery(
        String tuKhoa,
        Boolean chiDangHoatDong,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements Query<List<MatHangTongHopDTO>> {

    public GetMatHangDanhMucQuery(String keyword, Boolean activeOnly, PhanQuyenNguCanh authorizationContext) {
        this(keyword, activeOnly, authorizationContext, taoTacNhanKiemToan(authorizationContext));
    }

    private static KiemToanTacNhanNguCanh taoTacNhanKiemToan(PhanQuyenNguCanh context) {
        return context != null && context.isValid()
                ? new KiemToanTacNhanNguCanh(context.idNhanVien(), context.idVaiTro(), context.maVaiTro(),
                        context.idCoSo(), context.idKhoa(), null, UUID.randomUUID())
                : null;
    }
}
