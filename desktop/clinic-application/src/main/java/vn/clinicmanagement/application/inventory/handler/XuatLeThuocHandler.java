package vn.clinicmanagement.application.inventory.handler;

import java.util.List;
import java.util.Objects;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuXuatLeRepository;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuXuatLeRepository.Lot;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuXuatLeRepository.Ticket;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuXuatLeRepository.Warehouse;

// Dieu phoi xuat le thuoc voi nguon du lieu hien tai
public final class XuatLeThuocHandler {
    private final IPhieuXuatLeRepository duLieu;

    public XuatLeThuocHandler(IPhieuXuatLeRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    public List<Warehouse> getDanhSachKho(PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.getDanhSachKho(nguCanhPhanQuyen);
    }

    public List<Lot> getDanhSachLoTon(int maKho, PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.getDanhSachLoTon(maKho, nguCanhPhanQuyen);
    }



    public KetQua<String> savePhieuXuatLe(Ticket phieu, PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.savePhieuXuatLe(phieu, nguCanhPhanQuyen);
    }
}
