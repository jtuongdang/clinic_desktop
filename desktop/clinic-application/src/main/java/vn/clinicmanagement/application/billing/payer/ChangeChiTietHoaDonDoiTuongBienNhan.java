package vn.clinicmanagement.application.billing.payer;

import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;

import java.math.BigDecimal;

public record ChangeChiTietHoaDonDoiTuongBienNhan(
        int idHoaDon,
        int idDong,
        String loaiBenTraTruoc,
        String loaiBenTraHienTai,
        BigDecimal tongSoTien,
        BigDecimal soTienBaoHiemDaTra,
        BigDecimal soTienGiamGiaDichVu,
        BigDecimal soTienBenhNhanDaTra,
        BigDecimal soTienDaThanhToan,
        BigDecimal soTienConLai,
        BigDecimal soTienChoHoan,
        TrangThaiHoaDon trangThaiHoaDon
) {}
