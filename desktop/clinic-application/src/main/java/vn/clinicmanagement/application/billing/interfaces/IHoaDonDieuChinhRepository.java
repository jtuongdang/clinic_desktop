package vn.clinicmanagement.application.billing.interfaces;

import java.math.BigDecimal;
import java.util.List;

public interface IHoaDonDieuChinhRepository {
    void applyGiamGiaDongHoaDon(int maHoaDon, int maDongHoaDon, BigDecimal soTienGiam, int maNhanVien);
    void updateGiaDongHoaDon(int maHoaDon, int maDongHoaDon, BigDecimal donGiaMoi, int maNhanVien);
    void cancelDongHoaDon(int maHoaDon, int maDongHoaDon, int maNhanVien);
    String checkTheBaoHiem(int maBenhNhan);
    List<Object[]> getLichSuHoaDon(int maHoaDon);
    void recalculateHoaDon(int maHoaDon, int maNhanVien);
}
