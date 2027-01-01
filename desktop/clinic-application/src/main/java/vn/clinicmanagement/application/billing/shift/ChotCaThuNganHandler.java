package vn.clinicmanagement.application.billing.shift;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.billing.shift.IChotCaThuNganRepository.*;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** Thu ngân đếm tiền cuối ca và chốt các phiếu của chính mình; quản trị xem được biên bản của mọi người. */
public final class ChotCaThuNganHandler extends BoXuLyCoPhanQuyen {
    private static final String PHAN_HE = "VIEN_PHI";
    private final IChotCaThuNganRepository duLieu;

    public ChotCaThuNganHandler(IChotCaThuNganRepository duLieu) { this.duLieu = Objects.requireNonNull(duLieu); }

    private PhanQuyenNguCanh thuNgan() {
        var phien = nguCanhHienTai();
        if (phamViDuLieu(phien, PHAN_HE, HanhDongQuyen.GHI_NHAN_THANH_TOAN).isEmpty()) throw new SecurityException("Tài khoản không có quyền thu viện phí.");
        return phien;
    }

    public List<NgayChuaChot> getNgayChuaChot() {
        var phien = thuNgan();
        return duLieu.getNgayChuaChot(phien.idCoSo(), phien.idNhanVien());
    }

    public List<BienBan> getBienBan(LocalDate tu, LocalDate den) {
        var phien = thuNgan();
        return duLieu.getBienBan(phien.idCoSo(), "ADMIN".equals(phien.maVaiTro()) ? null : phien.idNhanVien(), tu, den);
    }

    public BienBan chot(LocalDate ngay, int soPhieuDaXem, BigDecimal tienMatThucDem, String ghiChu) {
        var phien = thuNgan();
        if (ngay == null) throw new IllegalArgumentException("Cần chọn ngày chốt.");
        if (tienMatThucDem == null || tienMatThucDem.signum() < 0) throw new IllegalArgumentException("Cần nhập số tiền mặt đã đếm.");
        if (ghiChu != null && ghiChu.length() > 500) throw new IllegalArgumentException("Ghi chú tối đa 500 ký tự.");
        return duLieu.chot(phien.idCoSo(), phien.idNhanVien(), ngay, soPhieuDaXem, tienMatThucDem, ghiChu == null ? "" : ghiChu.trim());
    }
}
