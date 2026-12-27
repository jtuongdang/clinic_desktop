package vn.clinicmanagement.application.reception.queue;

import java.util.List;

public record TiepDonHangDoiAnhChup(List<TiepDonHangDoiMatHang> hangDoi,
                                     List<PhongKhamPhongHangDoiTongHop> phong) {
    public TiepDonHangDoiAnhChup {
        hangDoi = hangDoi == null ? List.of() : List.copyOf(hangDoi);
        phong = phong == null ? List.of() : List.copyOf(phong);
    }
}
