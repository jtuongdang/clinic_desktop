package vn.clinicmanagement.application.reports;

import vn.clinicmanagement.application.billing.HoaDonDongDuLieu;
import vn.clinicmanagement.application.billing.HoaDonDuLieu;
import vn.clinicmanagement.application.billing.VienPhiManHinhReadCongKetNoi;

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

    public static BillingSlipData fromInvoice(HoaDonDuLieu invoice, VienPhiManHinhReadCongKetNoi.ThongTin info) {
        List<RawLine> rawLines = new ArrayList<>();
        if (invoice.lines() != null) {
            for (HoaDonDongDuLieu l : invoice.lines()) {
                BigDecimal q = l.quantity() != null && l.quantity().signum() > 0 ? l.quantity() : BigDecimal.ONE;
                BigDecimal p = nz(l.unitPrice());
                String t = safe(l.itemType());
                rawLines.add(new RawLine(classifyGroup(t, t), safe(l.description()), t.contains("THUOC") ? "Viên" : "Lần", q, p));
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

    public record RawLine(String group, String name, String unit, BigDecimal qty, BigDecimal price) {}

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
        BigDecimal invRatio = totalAmt.signum() > 0 ? bhytAmt.divide(totalAmt, 4, RoundingMode.HALF_UP) : BigDecimal.ZERO;

        rows.add(new CostRow(dept, "", "", "", "", "", fmt(totalAmt), "", fmt(bhytAmt), fmt(bhytAmt),
                fmt(patientAmt.subtract(BigDecimal.ZERO)), "0", fmt(bhytAmt.signum() > 0 ? BigDecimal.ZERO : patientAmt), true, 0));

        Map<String, List<RawLine>> grouped = new LinkedHashMap<>();
        for (RawLine rl : rawLines) {
            grouped.computeIfAbsent(rl.group, k -> new ArrayList<>()).add(rl);
        }

        for (var entry : grouped.entrySet()) {
            BigDecimal grpTotal = BigDecimal.ZERO;
            BigDecimal grpBh = BigDecimal.ZERO;
            for (RawLine l : entry.getValue()) {
                BigDecimal lineAmt = l.qty.multiply(l.price);
                grpTotal = grpTotal.add(lineAmt);
                grpBh = grpBh.add(lineAmt.multiply(invRatio).setScale(0, RoundingMode.HALF_UP));
            }
            BigDecimal grpPt = grpTotal.subtract(grpBh).max(BigDecimal.ZERO);
            rows.add(new CostRow(entry.getKey(), "", "", "", "", "", fmt(grpTotal), "", fmt(grpBh), fmt(grpBh),
                    "0", "0", fmt(grpPt), true, 0));

            for (RawLine l : entry.getValue()) {
                BigDecimal lineAmt = l.qty.multiply(l.price);
                BigDecimal lineBh = lineAmt.multiply(invRatio).setScale(0, RoundingMode.HALF_UP);
                BigDecimal linePt = lineAmt.subtract(lineBh).max(BigDecimal.ZERO);
                rows.add(new CostRow(
                        l.name, l.unit, l.qty.stripTrailingZeros().toPlainString(),
                        fmt(l.price), bhRate > 0 ? fmt(l.price) : "0", "100",
                        fmt(lineAmt), String.valueOf(bhRate), fmt(lineBh), fmt(lineBh),
                        "0", "0", fmt(linePt), false, 1));
            }
        }

        BigDecimal totalSelf = bhytAmt.signum() > 0 ? BigDecimal.ZERO : patientAmt;
        BigDecimal totalCoPay = bhytAmt.signum() > 0 ? patientAmt : BigDecimal.ZERO;
        rows.add(new CostRow("Cộng", "", "", "", "", "", fmt(totalAmt), "", fmt(bhytAmt), fmt(bhytAmt),
                fmt(totalCoPay), "0", fmt(totalSelf), true, 0));
        return rows;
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
