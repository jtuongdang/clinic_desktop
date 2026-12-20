package vn.clinicmanagement.application.inventory.handler;

import java.util.List;
import java.util.Objects;

import vn.clinicmanagement.application.inventory.interfaces.INhaThuocPhieuRepository;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocPhieuRepository.Phieu;

public final class NhaThuocPhieuDocHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private final INhaThuocPhieuRepository duLieu;

    public NhaThuocPhieuDocHandler(INhaThuocPhieuRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Lay danh sach phieu kho nha thuoc
    public List<Phieu> getDanhSachPhieuKhoNhaThuoc() {
        var c=nguCanhHienTai();
        return duLieu.getDanhSachPhieuKhoNhaThuoc().stream().filter(p -> p != null && khoTrongPhamVi(c,p.warehouseId(),"KHO",vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM)).toList();
    }

}
