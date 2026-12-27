package vn.clinicmanagement.application.inventory.handler;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import vn.clinicmanagement.domain.inventory.Kho;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.repositories.IKhoRepository;


public final class DanhMucKhoHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private final IKhoRepository repository;

    public DanhMucKhoHandler(IKhoRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    public List<MatHang> findMatHang(String tuKhoa, Boolean hoatDong) {
        yeuCauQuyen("DANH_MUC", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM);
        return repository.findMatHang(tuKhoa, hoatDong);
    }

    public Optional<Kho> findKhoTheoId(int maKho) {
        var c=nguCanhHienTai();
        if (!isWarehouseInScope(c,repository,maKho,"KHO",vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM)) return Optional.empty();
        return repository.findKhoTheoId(maKho);
    }
}
