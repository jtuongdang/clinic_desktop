package vn.clinicmanagement.desktop.modules.billing.print;

import vn.clinicmanagement.application.billing.DonThuocVienPhiDongBo;
import vn.clinicmanagement.application.billing.HoaDonDongDuLieu;
import vn.clinicmanagement.application.billing.HoaDonDuLieu;
import vn.clinicmanagement.application.billing.VienPhiManHinhReadConnection;
import vn.clinicmanagement.application.reports.PhieuInVienPhiDuLieu.BillingSlipData;
import vn.clinicmanagement.desktop.modules.billing.dialogs.DanhSachPhieuThuHopThoai;
import vn.clinicmanagement.desktop.modules.print.billing.PhieuThanhToanThuocInDesktop;
import vn.clinicmanagement.desktop.modules.print.billing.YTeVienPhiPhieuDesktop;
import vn.clinicmanagement.desktop.modules.print.billing.YTeVienPhiPhieuHopThoai;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static vn.clinicmanagement.desktop.modules.billing.components.VienPhiHoaDonUiHoTro.safeMoney;

/**
 * Điều phối in phiếu viện phí, phiếu thanh toán thuốc và mở hộp thoại lịch sử phiếu thu.
 */
public final class VienPhiInVaPhieuHoTro {
    private VienPhiInVaPhieuHoTro() {}

    // Hiển thị phiếu thu lịch sử
    public static void showReceiptHistory(Component parent, DanhSachPhieuThuHopThoai panel) {
        if (GraphicsEnvironment.isHeadless()) return;
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(parent), "JTuongTech - Danh Sách Phiếu Thu", Dialog.ModalityType.MODELESS);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setContentPane(panel);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    // Mở bảng kê chi phí khám chữa bệnh đầy đủ (Mẫu 01/KCCB)
    public static void openBillingSlip(
            Component parent,
            HoaDonDuLieu invoice,
            Map<Integer, VienPhiManHinhReadConnection.ThongTin> visitDetails,
            Map<Integer, String> patientNamesByVisitId) {
        if (GraphicsEnvironment.isHeadless() || invoice == null) return;
        var info = visitDetails.get(invoice.visitId());
        Window owner = SwingUtilities.getWindowAncestor(parent);
        new SwingWorker<BillingSlipData, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected BillingSlipData doInBackground() {
                return YTeVienPhiPhieuDesktop.fromInvoice(invoice, info);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    var data = get();
                    if (data != null) {
                        new YTeVienPhiPhieuHopThoai(owner, data).setVisible(true);
                    }
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Kiểm tra có tồn tại thuốc các dòng
    public static boolean hasDrugLines(HoaDonDuLieu invoice) {
        if (invoice == null || invoice.lines() == null) return false;
        return invoice.lines().stream().anyMatch(l ->
                DonThuocVienPhiDongBo.RX_LINE.equalsIgnoreCase(l.itemType())
                        || "THUOC".equalsIgnoreCase(l.itemType()));
    }

    // Mở thuốc thanh toán tính tiền
    public static void openDrugPaymentBill(
            Component parent,
            HoaDonDuLieu invoice,
            Map<Integer, VienPhiManHinhReadConnection.ThongTin> visitDetails,
            Map<Integer, String> patientNamesByVisitId) {
        if (invoice == null || invoice.lines() == null) return;
        var info = visitDetails.get(invoice.visitId());
        BigDecimal invTotal = safeMoney(invoice.totalAmount());
        BigDecimal invIns = safeMoney(invoice.insurancePaidAmount());
        boolean hasIns = invIns.signum() > 0 && invTotal.signum() > 0;

        List<PhieuThanhToanThuocInDesktop.DrugBillLine> billLines = new ArrayList<>();
        BigDecimal sumTotal = BigDecimal.ZERO;
        BigDecimal sumIns = BigDecimal.ZERO;
        BigDecimal sumPatient = BigDecimal.ZERO;
        for (HoaDonDongDuLieu line : invoice.lines()) {
            if (!DonThuocVienPhiDongBo.RX_LINE.equalsIgnoreCase(line.itemType())
                    && !"THUOC".equalsIgnoreCase(line.itemType())) {
                continue;
            }
            String rawDesc = Objects.toString(line.description(), "").trim();
            String drugName = rawDesc;
            String unit = "Viên";
            int lp = rawDesc.lastIndexOf('(');
            int rp = rawDesc.lastIndexOf(')');
            if (lp > 0 && rp == rawDesc.length() - 1 && rp > lp + 1) {
                drugName = rawDesc.substring(0, lp).trim();
                unit = rawDesc.substring(lp + 1, rp).trim();
            }
            BigDecimal lineTotal = safeMoney(line.lineTotal());
            BigDecimal insPart = hasIns
                    ? lineTotal.multiply(invIns).divide(invTotal, 0, RoundingMode.HALF_UP).min(lineTotal)
                    : BigDecimal.ZERO;
            BigDecimal patPart = lineTotal.subtract(insPart).max(BigDecimal.ZERO);
            billLines.add(new PhieuThanhToanThuocInDesktop.DrugBillLine(
                    drugName, unit, safeMoney(line.quantity()), safeMoney(line.unitPrice()),
                    lineTotal, insPart, patPart));
            sumTotal = sumTotal.add(lineTotal);
            sumIns = sumIns.add(insPart);
            sumPatient = sumPatient.add(patPart);
        }
        if (billLines.isEmpty()) return;

        String pid = info != null && info.patientCode() != null && !info.patientCode().isBlank()
                ? info.patientCode() : String.valueOf(invoice.patientId());
        String pName = info != null && info.patientName() != null && !info.patientName().isBlank()
                ? info.patientName() : patientNamesByVisitId.getOrDefault(invoice.visitId(), "Bệnh nhân #" + invoice.patientId());
        String birthYear = info != null && info.birthDate() != null ? String.valueOf(info.birthDate().getYear()) : "";
        String gender = info == null ? "" : ("M".equalsIgnoreCase(info.gender()) ? "Nam" : "F".equalsIgnoreCase(info.gender()) ? "Nữ" : Objects.toString(info.gender(), ""));
        String address = info != null ? Objects.toString(info.address(), "") : "";
        String subject = info != null && "BHYT".equalsIgnoreCase(info.subject()) ? "Bảo hiểm" : "Viện phí";
        String bhytNo = info != null ? Objects.toString(info.bhytNumber(), "") : "";
        LocalDate bhytExp = info != null ? info.bhytExpiry() : null;
        String deptRoom = info != null
                ? (Objects.toString(info.room(), "").isBlank() ? Objects.toString(info.department(), "") : info.room())
                : "";
        String diagnosis = info != null ? Objects.toString(info.diagnosis(), "") : "";
        String facility = info != null ? Objects.toString(info.facilityName(), "") : "";

        var billData = new PhieuThanhToanThuocInDesktop.DrugBillData(
                facility, pid, pName, birthYear, gender, address, subject,
                bhytNo, bhytExp, deptRoom, diagnosis, LocalDateTime.now(),
                billLines, sumTotal, sumIns, sumPatient);
        PhieuThanhToanThuocInDesktop.showPreviewDialog(parent, billData);
    }
}
