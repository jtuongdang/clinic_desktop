package vn.clinicmanagement.application.billing.dto;

import java.math.BigDecimal;

public record HoaDonDongDTO(
        int id,
        String loaiMatHang,
        int idNguon,
        String moTa,
        BigDecimal soLuong,
        BigDecimal donGia,
        BigDecimal thanhTienDong,
        String loaiBenTra,
        BigDecimal giaBaoHiem,
        int tyLeMucHuong,
        BigDecimal soTienBaoHiem,
        BigDecimal soTienGiamGia,
        BigDecimal soTienBenhNhan
) {
    public HoaDonDongDTO(
            int id,
            String itemType,
            int sourceId,
            String description,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal
    ) {
        this(id, itemType, sourceId, description, quantity, unitPrice, lineTotal,
                "", BigDecimal.ZERO, 0, BigDecimal.ZERO, BigDecimal.ZERO,
                lineTotal != null ? lineTotal : BigDecimal.ZERO);
    }
}
