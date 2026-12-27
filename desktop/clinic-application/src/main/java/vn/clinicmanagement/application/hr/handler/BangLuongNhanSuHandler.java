package vn.clinicmanagement.application.hr.handler;

import java.util.List;
import java.util.Objects;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLuongRepository;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLuongRepository.PayrollPeriodSummary;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLuongRepository.PayrollRow;

// Dieu phoi bang luong nhan su voi nguon du lieu hien tai
public final class BangLuongNhanSuHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private void read() {
        if (duLieu instanceof vn.clinicmanagement.application.hr.interfaces.INhanSuCaNhanRepository
                && phamViDuLieu(nguCanhHienTai(), "NHAN_SU",
                        vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_DU_LIEU_CA_NHAN).isPresent()) return;
        yeuCauQuyen("NHAN_SU", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_LUONG);
    }
    private final INhanSuLuongRepository duLieu;

    public BangLuongNhanSuHandler(INhanSuLuongRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    public List<PayrollRow> getBangLuongTheoKy(int maKyLuong) {
        read();
        return duLieu.getBangLuongTheoKy(maKyLuong);
    }

    public List<PayrollPeriodSummary> getTongHopCacKyLuong() {
        read();
        return duLieu.getTongHopCacKyLuong();
    }
}
