package vn.clinicmanagement.domain.repositories;

import vn.clinicmanagement.domain.inventory.DonDatHang;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.Kho;
import vn.clinicmanagement.domain.inventory.PhieuNhapKho;
import vn.clinicmanagement.domain.inventory.PhieuXuatKho;
import vn.clinicmanagement.domain.inventory.KiemKe;
import vn.clinicmanagement.domain.inventory.TonKho;

import java.util.List;
import java.util.Optional;

public interface IKhoRepository {
    Optional<MatHang> findMatHangTheoId(int id);
    Optional<MatHang> findMatHangTheoMa(String code);
    MatHang saveMatHang(MatHang item);
    List<MatHang> findMatHang(String keyword, Boolean hoatDong);

    Optional<Kho> findKhoTheoId(int id);
    default java.util.List<vn.clinicmanagement.domain.inventory.Kho> getKhoTheoCoSo(int facilityId) { return java.util.List.of(); }
    default boolean isKhoDuocGiao(int warehouseId, int facilityId, int departmentId, int employeeId) {
        return false;
    }
    List<TonKho> getDanhSachLoConTon(int maKho, int maItem);
    List<TonKho> getDanhSachLoTheoKho(int maKho);
    Optional<TonKho> findLoTheoId(int id);
    TonKho saveTonKho(TonKho tonKho);

    PhieuNhapKho savePhieuNhapKho(PhieuNhapKho phieuNhapKho);
    Optional<PhieuNhapKho> findPhieuNhapKhoTheoId(int id);

    PhieuXuatKho savePhieuXuatKho(PhieuXuatKho phieuXuatKho);
    Optional<PhieuXuatKho> findPhieuXuatKhoTheoId(int id);

    DonDatHang saveYeuCauMuaHang(DonDatHang donDatHang);
    Optional<DonDatHang> findYeuCauMuaHangTheoId(int id);

    KiemKe savePhieuKiemKe(KiemKe stocktake);
    Optional<KiemKe> findPhieuKiemKeTheoId(int id);
}
