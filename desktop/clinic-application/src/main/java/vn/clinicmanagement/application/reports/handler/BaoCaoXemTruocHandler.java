package vn.clinicmanagement.application.reports.handler;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Objects;

import vn.clinicmanagement.application.reports.interfaces.IBaoCaoXemTruocRepository;
import vn.clinicmanagement.application.reports.interfaces.IBaoCaoXemTruocRepository.Bang;
import vn.clinicmanagement.application.reports.print.BaoCaoMau;

public final class BaoCaoXemTruocHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private final IBaoCaoXemTruocRepository duLieu;

    public BaoCaoXemTruocHandler(IBaoCaoXemTruocRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Lay du lieu xem truoc
    public Bang getDuLieuXemTruoc(BaoCaoMau mauBaoCao, LocalDate tuNgay, LocalDate denNgay) throws SQLException {
        var scope = nguCanhHienTai();
        if (mauBaoCao == null) throw new SecurityException("Thiếu mẫu báo cáo.");
        var module = switch(mauBaoCao.nguonDuLieu()) {
            case VIEN_PHI, LUOT_KHAM -> "BAO_CAO";
            case LICH_HEN -> "LICH_HEN";
            case DON_THUOC -> "DON_THUOC";
            case CAN_LAM_SANG -> "CAN_LAM_SANG";
        };
        var action = switch(mauBaoCao.nguonDuLieu()) {
            case VIEN_PHI -> vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_BAO_CAO_DOANH_THU;
            case LUOT_KHAM -> vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_BAO_CAO_LUOT_KHAM;
            default -> vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM;
        };
        var permission = phamViDuLieu(scope,module,action);
        if (permission.isEmpty() || permission.get() == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG)
            throw new SecurityException("Không có quyền xem báo cáo này.");
        return duLieu.getDuLieuXemTruoc(mauBaoCao, tuNgay, denNgay, scope.idCoSo(), permission.get() == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO ? 0 : scope.idKhoa());
    }

}
