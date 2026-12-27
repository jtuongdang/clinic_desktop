package vn.clinicmanagement.application.prescription.handler;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.domain.repositories.IDonThuocRepository;


public final class DonThuocTraCuuHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private final IDonThuocRepository repository;
    private final vn.clinicmanagement.domain.repositories.IKhoRepository kho;

    public DonThuocTraCuuHandler(IDonThuocRepository repository) {
        this(repository, null);
    }
    public DonThuocTraCuuHandler(IDonThuocRepository repository, vn.clinicmanagement.domain.repositories.IKhoRepository kho) {
        this.repository = Objects.requireNonNull(repository, "repository"); this.kho = kho;
    }

    public List<DonThuoc> getTatCaDonThuoc() {
        return repository.getTatCa().stream().filter(this::duocXem).toList();
    }

    public Optional<DonThuoc> findDonThuocTheoId(int maDonThuoc) {
        return repository.findTheoId(maDonThuoc).filter(this::duocXem);
    }
    private boolean duocXem(DonThuoc rx) {
        var c = nguCanhHienTai();
        var scope = phamViDuLieu(c, "DON_THUOC", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM);
        if (scope.isEmpty() || rx == null || rx.isDeleted() || rx.getMaCoSo() != c.idCoSo()) return false;
        if (scope.get() == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO) return true;
        if ("DOCTOR".equals(c.maVaiTro())) return java.util.Objects.equals(rx.getMaBacSi(), c.idNhanVien());
        return kho != null && rx.getMaKhoXuat() != null
                && kho.isKhoDuocGiao(rx.getMaKhoXuat(), c.idCoSo(), c.idKhoa(), c.idNhanVien());
    }
}
