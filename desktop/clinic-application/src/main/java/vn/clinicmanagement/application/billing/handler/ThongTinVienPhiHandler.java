package vn.clinicmanagement.application.billing.handler;

import java.util.Objects;
import java.util.Optional;
import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository;
import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository.ThongTin;

// Dieu phoi thong tin vien phi voi nguon du lieu hien tai
public final class ThongTinVienPhiHandler {
    private final IThongTinVienPhiTheoLuotKhamRepository duLieu;

    public ThongTinVienPhiHandler(IThongTinVienPhiTheoLuotKhamRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    public Optional<ThongTin> getHoaDonTheoLuotKham(int maLuotKham, int maCoSo) {
        return duLieu.getHoaDonTheoLuotKham(maLuotKham, maCoSo);
    }
}
