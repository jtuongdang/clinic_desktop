package vn.clinicmanagement.application.reports.handler;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import vn.clinicmanagement.application.reports.interfaces.IThongKeBaoCaoMoRongRepository;

// Dieu phoi thong ke mo rong voi nguon du lieu hien tai
public final class ThongKeMoRongHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private final IThongKeBaoCaoMoRongRepository duLieu;

    public ThongKeMoRongHandler(IThongKeBaoCaoMoRongRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    public List<Object[]> getThongKeChanDoanIcd10(LocalDate tuNgay, LocalDate denNgay, int maCoSo, Integer maKhoa) {
        var scope = yeuCauQuyen("BAO_CAO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_BAO_CAO_LUOT_KHAM);
        if (maCoSo != scope.idCoSo() || (!coQuyenToanCoSo(scope, "BAO_CAO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_BAO_CAO_LUOT_KHAM) && !Objects.equals(maKhoa, scope.idKhoa())))
            throw new SecurityException("Phạm vi báo cáo không hợp lệ.");
        return duLieu.getThongKeChanDoanIcd10(tuNgay, denNgay, maCoSo, coQuyenToanCoSo(scope, "BAO_CAO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_BAO_CAO_LUOT_KHAM) ? null : maKhoa);
    }

    public List<Object[]> getThongKeNangSuatBacSi(LocalDate tuNgay, LocalDate denNgay, int maCoSo, Integer maKhoa) {
        var scope = yeuCauQuyen("BAO_CAO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_BAO_CAO_LUOT_KHAM);
        if (maCoSo != scope.idCoSo() || (!coQuyenToanCoSo(scope, "BAO_CAO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_BAO_CAO_LUOT_KHAM) && !Objects.equals(maKhoa, scope.idKhoa())))
            throw new SecurityException("Phạm vi báo cáo không hợp lệ.");
        return duLieu.getThongKeNangSuatBacSi(tuNgay, denNgay, maCoSo, coQuyenToanCoSo(scope, "BAO_CAO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_BAO_CAO_LUOT_KHAM) ? null : maKhoa);
    }
}
