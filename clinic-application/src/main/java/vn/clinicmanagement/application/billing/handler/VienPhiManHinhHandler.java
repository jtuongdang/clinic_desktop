package vn.clinicmanagement.application.billing.handler;

import java.util.Objects;
import java.util.Optional;

import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository;
import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository.ThongTin;

public final class VienPhiManHinhHandler {
    private final IThongTinVienPhiTheoLuotKhamRepository duLieu;

    public VienPhiManHinhHandler(IThongTinVienPhiTheoLuotKhamRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Lay hoa don theo luot kham
    public Optional<ThongTin> getHoaDonTheoLuotKham(int maLuotKham, int maCoSo) {
        return duLieu.getHoaDonTheoLuotKham(maLuotKham, maCoSo);
    }

}
