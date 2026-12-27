package vn.clinicmanagement.application.reception.handler;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonHangDoiRepository;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;
import vn.clinicmanagement.application.reception.queue.TiepDonLichSuKhamMatHang;

// Dieu phoi hang doi tiep don voi nguon du lieu hien tai
public final class HangDoiTiepDonHandler {
    private final ITiepDonHangDoiRepository duLieu;

    public HangDoiTiepDonHandler(ITiepDonHangDoiRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    public List<TiepDonHangDoiMatHang> getHangDoiTiepDon(LocalDate tuNgay, LocalDate denNgay, int maCoSo, int maKhoa) {
        return duLieu.getHangDoiTiepDon(tuNgay, denNgay, maCoSo, maKhoa);
    }

    public List<TiepDonHangDoiMatHang> getHangDoiVienPhiToanCoSo(LocalDate tuNgay, LocalDate denNgay, int maCoSo) {
        return duLieu.getHangDoiVienPhiToanCoSo(tuNgay, denNgay, maCoSo);
    }

    public List<TiepDonLichSuKhamMatHang> getLichSuLuotKhamBenhNhan(int maBenhNhan, int maCoSo, int maKhoa) {
        return duLieu.getLichSuLuotKhamBenhNhan(maBenhNhan, maCoSo, maKhoa);
    }
}
