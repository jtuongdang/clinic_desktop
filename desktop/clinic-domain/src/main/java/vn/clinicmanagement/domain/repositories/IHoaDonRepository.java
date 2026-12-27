package vn.clinicmanagement.domain.repositories;

import vn.clinicmanagement.domain.billing.CongNoBenhNhan;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuHoanTra;
import vn.clinicmanagement.domain.billing.PhieuThu;

import java.util.List;
import java.util.Optional;

public interface IHoaDonRepository extends IRepository<HoaDon> {
    Optional<HoaDon> findTheoSoHoaDon(String soHoaDon);
    Optional<HoaDon> getHoaDonTheoLuotKham(int maLuotKham);
    List<HoaDon> getHoaDonTheoBenhNhan(int maBenhNhan);
    HoaDon luu(HoaDon hoaDon);
    void savePhieuThu(PhieuThu phieuThu);
    List<PhieuThu> getPhieuThuTheoHoaDon(int maHoaDon);
    default void savePhieuHoanTra(PhieuHoanTra phieuHoanTra) {
        throw new UnsupportedOperationException("savePhieuHoanTra");
    }
    default List<PhieuHoanTra> getPhieuHoanTraTheoHoaDon(int maHoaDon) {
        return List.of();
    }
    void saveCongNo(CongNoBenhNhan congNo);
    Optional<CongNoBenhNhan> findCongNoTheoHoaDon(int maHoaDon);
    List<CongNoBenhNhan> getCongNoTheoBenhNhan(int maBenhNhan);
}
