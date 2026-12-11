package vn.clinicmanagement.application.cls;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public final class ChiPhiChiDinhDichVu {
    private ChiPhiChiDinhDichVu() {}

    public record Dong(BigDecimal price, BigDecimal insurancePrice, int quantity) {}
    public record Tong(BigDecimal cost, BigDecimal insurance, BigDecimal patient) {}

    public static Tong calculate(List<Dong> lines, boolean insured, int coverageRate) {
        BigDecimal cost = BigDecimal.ZERO;
        BigDecimal insurance = BigDecimal.ZERO;
        for (Dong line : lines) {
            BigDecimal quantity = BigDecimal.valueOf(Math.max(1, line.quantity()));
            cost = cost.add(amount(line.price()).multiply(quantity));
            if (insured && hasInsurancePrice(line.insurancePrice())) {
                BigDecimal covered = coverage(line.insurancePrice(), coverageRate);
                BigDecimal capped = line.price() == null ? covered : covered.min(line.price());
                insurance = insurance.add(capped.multiply(quantity));
            }
        }
        return new Tong(cost, insurance, cost.subtract(insurance).max(BigDecimal.ZERO));
    }

    public static BigDecimal payablePerUnit(BigDecimal price, BigDecimal insurancePrice, boolean insured,
                                           int coverageRate) {
        BigDecimal fullPrice = amount(price);
        if (!insured || !hasInsurancePrice(insurancePrice)) return fullPrice;
        BigDecimal covered = coverage(insurancePrice, coverageRate).min(fullPrice);
        return fullPrice.subtract(covered).max(BigDecimal.ZERO);
    }

    private static boolean hasInsurancePrice(BigDecimal value) {
        return value != null && value.signum() > 0;
    }

    private static BigDecimal coverage(BigDecimal insurancePrice, int coverageRate) {
        return insurancePrice.multiply(BigDecimal.valueOf(coverageRate))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
    }

    private static BigDecimal amount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
