package vn.clinicmanagement.application.billing.handler;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

import vn.clinicmanagement.application.billing.interfaces.IHoaDonDieuChinhRepository;

public final class HoaDonDieuChinhHandler {
    private final IHoaDonDieuChinhRepository duLieu;

    public HoaDonDieuChinhHandler(IHoaDonDieuChinhRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Ap dung giam gia dong hoa don
    public void applyGiamGiaDongHoaDon(int maHoaDon, int maDongHoaDon, BigDecimal soTienGiam, int maNhanVien) {
        duLieu.applyGiamGiaDongHoaDon(maHoaDon, maDongHoaDon, soTienGiam, maNhanVien);
    }

    // Cap nhat gia dong hoa don
    public void updateGiaDongHoaDon(int maHoaDon, int maDongHoaDon, BigDecimal donGiaMoi, int maNhanVien) {
        duLieu.updateGiaDongHoaDon(maHoaDon, maDongHoaDon, donGiaMoi, maNhanVien);
    }

    // Huy dong hoa don
    public void cancelDongHoaDon(int maHoaDon, int maDongHoaDon, int maNhanVien) {
        duLieu.cancelDongHoaDon(maHoaDon, maDongHoaDon, maNhanVien);
    }

    // Kiem tra the bao hiem
    public String checkTheBaoHiem(int maBenhNhan) {
        return duLieu.checkTheBaoHiem(maBenhNhan);
    }

    // Lay lich su hoa don
    public List<Object[]> getLichSuHoaDon(int maHoaDon) {
        return duLieu.getLichSuHoaDon(maHoaDon);
    }

    // Tinh lai hoa don
    public void recalculateHoaDon(int maHoaDon, int maNhanVien) {
        duLieu.recalculateHoaDon(maHoaDon, maNhanVien);
    }

}
