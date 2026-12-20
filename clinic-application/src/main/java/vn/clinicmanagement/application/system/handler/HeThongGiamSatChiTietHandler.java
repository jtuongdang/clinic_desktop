package vn.clinicmanagement.application.system.handler;

import java.util.Objects;

import vn.clinicmanagement.application.system.interfaces.IHeThongGiamSatChiTietRepository;

public final class HeThongGiamSatChiTietHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private final IHeThongGiamSatChiTietRepository duLieu;

    public HeThongGiamSatChiTietHandler(IHeThongGiamSatChiTietRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Lay tom tat ban ghi giam sat
    public String getTomTatBanGhiGiamSat(String loaiTaiNguyen, String maTaiNguyen) {
        var auth = yeuCauQuyen("KIEM_TOAN", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.AUDIT_READ);
        return duLieu.getTrongPhamVi(loaiTaiNguyen, maTaiNguyen, auth.idCoSo(), khoaTheoPhamVi(auth, "KIEM_TOAN", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.AUDIT_READ));
    }

}
