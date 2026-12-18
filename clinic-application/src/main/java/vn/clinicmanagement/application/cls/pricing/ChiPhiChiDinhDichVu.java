package vn.clinicmanagement.application.cls.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public final class ChiPhiChiDinhDichVu {
    private ChiPhiChiDinhDichVu() {}

    public record Dong(BigDecimal gia, BigDecimal giaBaoHiem, int soLuong) {}
    public record Tong(BigDecimal chiPhi, BigDecimal baoHiem, BigDecimal benhNhan) {}

    public static Tong tinhTongChiPhiChiDinhDichVu(List<Dong> lines, boolean insured, int coverageRate) {
        BigDecimal chiPhi = BigDecimal.ZERO;
        BigDecimal baoHiem = BigDecimal.ZERO;
        for (Dong dongChiTiet : lines) {
            BigDecimal soLuong = BigDecimal.valueOf(Math.max(1, dongChiTiet.soLuong()));
            chiPhi = chiPhi.add(laySoTienHoacKhong(dongChiTiet.gia()).multiply(soLuong));
            if (insured && coGiaBaoHiem(dongChiTiet.giaBaoHiem())) {
                BigDecimal duocChiTra = tinhMucBaoHiemChiTra(dongChiTiet.giaBaoHiem(), coverageRate);
                BigDecimal soTienGioiHanTheoGiaDichVu = dongChiTiet.gia() == null ? duocChiTra : duocChiTra.min(dongChiTiet.gia());
                baoHiem = baoHiem.add(soTienGioiHanTheoGiaDichVu.multiply(soLuong));
            }
        }
        return new Tong(chiPhi, baoHiem, chiPhi.subtract(baoHiem).max(BigDecimal.ZERO));
    }

    public static BigDecimal tinhTienBenhNhanMoiDonViDichVu(BigDecimal price, BigDecimal insurancePrice, boolean insured,
                                           int coverageRate) {
        BigDecimal giaDayDu = laySoTienHoacKhong(price);
        if (!insured || !coGiaBaoHiem(insurancePrice)) return giaDayDu;
        BigDecimal duocChiTra = tinhMucBaoHiemChiTra(insurancePrice, coverageRate).min(giaDayDu);
        return giaDayDu.subtract(duocChiTra).max(BigDecimal.ZERO);
    }

    private static boolean coGiaBaoHiem(BigDecimal value) {
        return value != null && value.signum() > 0;
    }

    private static BigDecimal tinhMucBaoHiemChiTra(BigDecimal insurancePrice, int coverageRate) {
        return insurancePrice.multiply(BigDecimal.valueOf(coverageRate))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
    }

    private static BigDecimal laySoTienHoacKhong(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
