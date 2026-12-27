package vn.clinicmanagement.application.billing.handler;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import vn.clinicmanagement.application.billing.interfaces.IDuLieuThanhToanDichVuRepository;
import vn.clinicmanagement.application.billing.interfaces.IDuLieuThanhToanDichVuRepository.NguonDong;
import vn.clinicmanagement.application.billing.interfaces.IDuLieuThanhToanDichVuRepository.ThongTinBaoHiemBenhNhan;

// Dieu phoi du lieu thanh toan voi nguon du lieu hien tai
public final class DuLieuThanhToanHandler {
    private final IDuLieuThanhToanDichVuRepository duLieu;

    public DuLieuThanhToanHandler(IDuLieuThanhToanDichVuRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    public Optional<ThongTinBaoHiemBenhNhan> getBaoHiemDangHoatDongCuaBenhNhan(int maBenhNhan) {
        return duLieu.getBaoHiemDangHoatDongCuaBenhNhan(maBenhNhan);
    }

    public Map<Integer,NguonDong> getHoaDonTheoMa(int maHoaDon, int maLuotKham, int maCoSo) {
        return duLieu.getHoaDonTheoMa(maHoaDon, maLuotKham, maCoSo);
    }
}
