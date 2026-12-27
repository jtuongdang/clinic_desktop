package vn.clinicmanagement.application.billing.handler;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonHangDoiRepository;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

public final class HangDoiVienPhiHandler extends BoXuLyCoPhanQuyen {
    private final ITiepDonHangDoiRepository repository;

    public HangDoiVienPhiHandler(ITiepDonHangDoiRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    public List<TiepDonHangDoiMatHang> getHangDoi(LocalDate tu, LocalDate den, PhanQuyenNguCanh phien) {
        return phamViDuLieu(phien, "VIEN_PHI", HanhDongQuyen.XEM_HANG_DOI)
                .map(phamVi -> switch (phamVi) {
                    case CO_SO -> repository.getHangDoiVienPhiToanCoSo(tu, den, phien.idCoSo());
                    case KHOA_PHONG -> repository.getHangDoiTiepDon(tu, den, phien.idCoSo(), phien.idKhoa());
                    default -> List.<TiepDonHangDoiMatHang>of();
                }).orElseGet(List::of);
    }
}
