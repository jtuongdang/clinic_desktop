package vn.clinicmanagement.application.facility.handler;

import java.util.Objects;

import vn.clinicmanagement.application.facility.interfaces.IThongTinCoSoInRepository;
import vn.clinicmanagement.application.facility.interfaces.IThongTinCoSoInRepository.CoSo;

public final class ThongTinCoSoInHandler {
    private final IThongTinCoSoInRepository duLieu;

    public ThongTinCoSoInHandler(IThongTinCoSoInRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Lay thong tin co so in
    public CoSo getThongTinCoSoIn(int maCoSo) {
        return duLieu.getThongTinCoSoIn(maCoSo);
    }

}
