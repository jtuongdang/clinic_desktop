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
    private static final BigDecimal FEVER_THRESHOLD = new BigDecimal("37.5");
    private static final BigDecimal LOW_SPO2_THRESHOLD = new BigDecimal("95");

    public static BigDecimal tinhBmi(BigDecimal canNangKg, BigDecimal chieuCaoCm) {
        if (canNangKg == null || chieuCaoCm == null || chieuCaoCm.signum() <= 0) {
            return null;
        }
        BigDecimal heightInMeters = chieuCaoCm.movePointLeft(2);
        return canNangKg.divide(heightInMeters.multiply(heightInMeters), 2, RoundingMode.HALF_UP);
    }

    public boolean laSot() {
        return nhietDo != null && nhietDo.compareTo(FEVER_THRESHOLD) >= 0;
    }

    public boolean laHaOxyMau() {
        return spo2 != null && spo2.compareTo(LOW_SPO2_THRESHOLD) < 0;
    }

    public boolean laTangHuyetAp() {
        return (huyetApTamThu != null && huyetApTamThu >= 140)
                || (huyetApTamTruong != null && huyetApTamTruong >= 90);
    }
}
