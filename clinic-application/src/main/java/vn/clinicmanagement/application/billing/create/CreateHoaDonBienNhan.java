package vn.clinicmanagement.application.billing.create;

import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CreateHoaDonBienNhan(
        int idHoaDon,
        String soHoaDon,
        int idLuotKham,
        int idBenhNhan,
        int idCoSo,
        LocalDateTime ngayHoaDon,
        BigDecimal tongSoTien,
        BigDecimal soTienBaoHiemDaTra,
        BigDecimal soTienTamUng,
        BigDecimal soTienGiamGia,
        BigDecimal soTienBenhNhanDaTra,
        BigDecimal soTienDaThanhToan,
        TrangThaiHoaDon trangThai
) {}
