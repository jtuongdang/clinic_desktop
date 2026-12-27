package vn.clinicmanagement.application.payroll.dto;

import java.math.BigDecimal;

/** Một dòng cấu hình tham số lương (mặc định chung hoặc theo vai trò/khoa). */
public record CauHinhThamSoLuongDTO(
        int id,
        Integer idVaiTro,
        String tenVaiTro,
        Integer idKhoa,
        String tenKhoa,
        BigDecimal tyLeKhamLuot,
        BigDecimal soNgayCongChuan,
        BigDecimal soGioCongChuan,
        BigDecimal heSoTangCa,
        BigDecimal phuCapCaTruc,
        BigDecimal thuongChuyenCan,
        BigDecimal tyLeBaoHiemXaHoi,
        boolean dangHoatDong
) {
    public static final BigDecimal TY_LE_BAO_HIEM_XA_HOI_MAC_DINH = new BigDecimal("0.1050");
}
