package vn.clinicmanagement.application.reports;

import vn.clinicmanagement.application.billing.HoaDonDongDuLieu;
import vn.clinicmanagement.application.billing.HoaDonDuLieu;
import vn.clinicmanagement.application.billing.VienPhiManHinhReadConnection;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.*;

public final class PhieuInVienPhiDuLieu {
    private static final ThreadLocal<DecimalFormat> MONEY_FMT = ThreadLocal.withInitial(() -> new DecimalFormat("#,##0"));

    private PhieuInVienPhiDuLieu() {}

    public record CostRow(
            String content,
            String unit,
            String quantity,
            String unitPriceBv,
            String unitPriceBh,
            String servicePayRate,
            String totalBv,
            String bhPayRate,
            String totalBh,
            String bhytFundPaid,
            String patientCoPay,
            String otherPaid,
            String patientSelfPay,
            boolean bold,
            int indent
    ) {}

    public record BillingSlipData(
            String patientName,
            String patientCode,
            String birthYear,
            String age,
            String gender,
            String feeCode,
            String bhytCode,
            String daysLeft,
            String address,
            String bhytPercent,
            BigDecimal totalAmount,
            BigDecimal bhytAmount,
            BigDecimal patientAmount,
            String departmentName,
            String departmentCode,
            String bhytValidRange,
            String bhytFacilityName,
            String bhytFacilityCode,
            String arrivalTimeText,
            String endTimeText,
            String diagnosisCode,
            String diagnosisText,
            boolean inRoute,
            List<CostRow> costRows
    ) {
        public BillingSlipData(
                String patientName,
                String patientCode,
                String birthYear,
                String age,
                String gender,
                String feeCode,
                String bhytCode,
                String daysLeft,
                String address,
                String bhytPercent,
                BigDecimal totalAmount,
                BigDecimal bhytAmount,
                BigDecimal patientAmount) {
            this(patientName, patientCode, birthYear, age, gender, feeCode, bhytCode, daysLeft,
                    address, bhytPercent, totalAmount, bhytAmount, patientAmount,
                    "Khoa khám bệnh", "K01", "", "", "", "", "", "", "", true, List.of());
        }
    }

    public static BillingSlipData fromInvoice(HoaDonDuLieu invoice, VienPhiManHinhReadConnection.ThongTin info) {
        List<RawLine> rawLines = new ArrayList<>();
        if (invoice.lines() != null) {
            for (HoaDonDongDuLieu l : invoice.lines()) {
                BigDecimal q = l.quantity() != null && l.quantity().signum() > 0 ? l.quantity() : BigDecimal.ONE;
                BigDecimal p = nz(l.unitPrice());
                String t = safe(l.itemType());
                rawLines.add(new RawLine(classifyGroup(t, t), safe(l.description()), t.contains("THUOC") ? "Viên" : "Lần", q, p,
                        new Funding(l.payerType(), l.insurancePrice(), l.coverageRate(), l.insuranceAmount(), l.discountAmount(), l.patientAmount())));
            }
        }
        BigDecimal total = nz(invoice.totalAmount());
        BigDecimal bh = nz(invoice.insurancePaidAmount());
        BigDecimal pt = nz(invoice.patientPaidAmount());
        String pName = info != null ? safe(info.patientName()).toUpperCase(Locale.ROOT) : "";
        String pCode = info != null ? safe(info.patientCode()) : "";
        List<CostRow> rows = buildGroupedCostRows("Khoa khám bệnh", rawLines, total, bh, pt, bh.signum() > 0 ? 80 : 0);
        return new BillingSlipData(
                pName, pCode, "", "", "", String.valueOf(invoice.visitId()),
                invoice.invoiceNumber(), "", "", bh.signum() > 0 ? "80%" : "0%",
                total, bh, pt, "Khoa khám bệnh", "K01", "", "", "", "", "", "", "", true, rows);
    }

    public record Funding(String payer, BigDecimal insurancePrice, int coverage, BigDecimal insurance,
                          BigDecimal discount, BigDecimal patient) {
        private boolean coPay() {
            return nz(insurance).signum() > 0 || "BHYT".equalsIgnoreCase(payer) || "BHYT_DICH_VU".equalsIgnoreCase(payer);
        }
    }

    public record RawLine(String group, String name, String unit, BigDecimal qty, BigDecimal price, Funding funding) {
        public RawLine(String group, String name, String unit, BigDecimal qty, BigDecimal price) {
            this(group, name, unit, qty, price, null);
        }
    }

    public static String classifyGroup(String itemType, String serviceType) {
        String s = (itemType + " " + serviceType).toUpperCase(Locale.ROOT);
        if (s.contains("THUOC")) return "6. Thuốc, dịch truyền:";
        if (s.contains("VAT_TU") || s.contains("VATTU")) return "7. Vật tư y tế:";
        if (s.contains("XET_NGHIEM")) return "3. Xét nghiệm:";
        if (s.contains("CHAN_DOAN_HINH_ANH") || s.contains("CDHA")) return "4. Chẩn đoán hình ảnh:";
        if (s.contains("DICH_VU_KY_THUAT") || s.contains("THU_THUAT") || s.contains("CHUYEN_KHOA")) return "5. Thủ thuật, phẫu thuật:";
        return "1. Khám bệnh:";
    }

    public static List<CostRow> buildGroupedCostRows(
            String dept, List<RawLine> rawLines,
            BigDecimal totalAmt, BigDecimal bhytAmt, BigDecimal patientAmt, int bhRate) {
        List<CostRow> rows = new ArrayList<>();
        boolean hasFunding = rawLines.stream().anyMatch(line -> line.funding() != null);
        BigDecimal coPay = BigDecimal.ZERO;
        BigDecimal selfPay = patientAmt;
        BigDecimal discount = BigDecimal.ZERO;
        if (hasFunding) {
            coPay = rawLines.stream().map(PhieuInVienPhiDuLieu::coPay).reduce(BigDecimal.ZERO, BigDecimal::add);
            selfPay = patientAmt.subtract(coPay);
            discount = rawLines.stream().map(PhieuInVienPhiDuLieu::discount).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        BigDecimal invRatio = !hasFunding && totalAmt.signum() > 0
                ? bhytAmt.divide(totalAmt, 4, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        if (!hasFunding && bhytAmt.signum() > 0) {
            coPay = patientAmt;
            selfPay = BigDecimal.ZERO;
        }
        rows.add(new CostRow(dept, "", "", "", "", "", fmt(totalAmt), "", fmt(bhytAmt), fmt(bhytAmt),
                fmt(coPay), fmt(discount), fmt(selfPay), true, 0));

        Map<String, List<RawLine>> grouped = new LinkedHashMap<>();
        for (RawLine rl : rawLines) {
            grouped.computeIfAbsent(rl.group, k -> new ArrayList<>()).add(rl);
        }

        for (var entry : grouped.entrySet()) {
            BigDecimal groupTotal = BigDecimal.ZERO, groupInsurance = BigDecimal.ZERO;
            BigDecimal groupCoPay = BigDecimal.ZERO, groupSelfPay = BigDecimal.ZERO, groupDiscount = BigDecimal.ZERO;
            List<CostRow> detail = new ArrayList<>();
            for (RawLine l : entry.getValue()) {
                BigDecimal amount = l.qty.multiply(l.price);
                var funding = l.funding();
                BigDecimal insurance = funding != null ? nz(funding.insurance())
                        : amount.multiply(invRatio).setScale(0, RoundingMode.HALF_UP);
                BigDecimal patient = funding != null ? nz(funding.patient()) : amount.subtract(insurance).max(BigDecimal.ZERO);
                BigDecimal lineCoPay = coPay(l);
                BigDecimal lineSelfPay = patient.subtract(lineCoPay);
                BigDecimal lineDiscount = discount(l);
                groupTotal = groupTotal.add(amount);
                groupInsurance = groupInsurance.add(insurance);
                groupCoPay = groupCoPay.add(lineCoPay);
                groupSelfPay = groupSelfPay.add(lineSelfPay);
                groupDiscount = groupDiscount.add(lineDiscount);
                detail.add(new CostRow(l.name, l.unit, l.qty.stripTrailingZeros().toPlainString(),
                        fmt(l.price), funding != null ? fmt(funding.insurancePrice()) : bhRate > 0 ? fmt(l.price) : "0",
                        "100", fmt(amount), String.valueOf(funding == null ? bhRate : funding.coverage()),
                        fmt(insurance), fmt(insurance), fmt(lineCoPay), fmt(lineDiscount), fmt(lineSelfPay), false, 1));
            }
            rows.add(new CostRow(entry.getKey(), "", "", "", "", "", fmt(groupTotal), "", fmt(groupInsurance),
                    fmt(groupInsurance), fmt(groupCoPay), fmt(groupDiscount), fmt(groupSelfPay), true, 0));
            rows.addAll(detail);
        }
        rows.add(new CostRow("Cộng", "", "", "", "", "", fmt(totalAmt), "", fmt(bhytAmt), fmt(bhytAmt),
                fmt(coPay), fmt(discount), fmt(selfPay), true, 0));
        return rows;
    }

    private static BigDecimal coPay(RawLine line) {
        return line.funding() != null && line.funding().coPay() ? nz(line.funding().patient()) : BigDecimal.ZERO;
    }

    private static BigDecimal discount(RawLine line) {
        return line.funding() == null ? BigDecimal.ZERO : nz(line.funding().discount());
    }

    private static String fmt(BigDecimal value) {
        return MONEY_FMT.get().format(nz(value));
    }

    public static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    public static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
