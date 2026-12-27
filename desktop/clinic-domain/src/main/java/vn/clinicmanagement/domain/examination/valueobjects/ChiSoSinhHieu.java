package vn.clinicmanagement.domain.examination.valueobjects;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Value Object bất biến gom nhóm các chỉ số sinh hiệu và tự tính BMI / cảnh báo lâm sàng. */
public record ChiSoSinhHieu(
        Integer mach,
        BigDecimal nhietDo,
        Integer huyetApTamThu,
        Integer huyetApTamTruong,
        Integer nhipTho,
        BigDecimal canNang,
        BigDecimal chieuCao,
        BigDecimal bmi,
        BigDecimal spo2
) implements Serializable {
    private static final BigDecimal NGUONG_SOT = new BigDecimal("37.5");
    private static final BigDecimal NGUONG_SPO2_THAP = new BigDecimal("95");

    public static BigDecimal calculateBmi(BigDecimal canNangKg, BigDecimal chieuCaoCm) {
        if (canNangKg == null || chieuCaoCm == null || chieuCaoCm.signum() <= 0) {
            return null;
        }
        BigDecimal chieuCaoInSoMet = chieuCaoCm.movePointLeft(2);
        return canNangKg.divide(chieuCaoInSoMet.multiply(chieuCaoInSoMet), 2, RoundingMode.HALF_UP);
    }

    public boolean isSot() {
        return nhietDo != null && nhietDo.compareTo(NGUONG_SOT) >= 0;
    }

    public boolean isHaOxyMau() {
        return spo2 != null && spo2.compareTo(NGUONG_SPO2_THAP) < 0;
    }

    public boolean isTangHuyetAp() {
        return (huyetApTamThu != null && huyetApTamThu >= 140)
                || (huyetApTamTruong != null && huyetApTamTruong >= 90);
    }
}
