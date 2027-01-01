package vn.clinicmanagement.web.billing;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import vn.clinicmanagement.application.billing.dto.AnhXaHoaDonDTO;
import vn.clinicmanagement.application.billing.dto.HoaDonDTO;
import vn.clinicmanagement.application.billing.handler.PhieuInVienPhiHandler;
import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository.ThongTin;
import vn.clinicmanagement.application.billing.record.RecordThanhToanBienNhan;
import vn.clinicmanagement.application.billing.record.RecordThanhToanCommand;
import vn.clinicmanagement.application.billing.record.RecordThanhToanHandler;
import vn.clinicmanagement.application.billing.refund.RecordHoanTraBienNhan;
import vn.clinicmanagement.application.billing.refund.RecordHoanTraCommand;
import vn.clinicmanagement.application.billing.refund.RecordHoanTraHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.reports.print.PhieuInVienPhiDTO;
import vn.clinicmanagement.application.reports.print.PhieuInVienPhiDTO.BillingSlipData;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.HoaDonRepository;
import vn.clinicmanagement.infrastructure.persistence.vienphi.thanhtoan.ThongTinVienPhiTheoLuotKhamRepository;
import vn.clinicmanagement.web.common.ApiException;
import vn.clinicmanagement.web.security.HisAuthFilter;
import vn.clinicmanagement.web.security.HisSessionPrincipal;
import vn.clinicmanagement.web.security.QuyenWeb;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/his/billing")
public class HisBillingController {

    public record InvoiceSummaryItem(HoaDonDTO invoice, ThongTin info) {}
    public record PayRequest(BigDecimal amount, String paymentMethod, String note, String qrTransactionRef) {}
    public record RefundRequest(BigDecimal amount, String paymentMethod, String reason) {}

    private final HoaDonRepository invoiceRepo;
    private final ThongTinVienPhiTheoLuotKhamRepository visitInfoRepo;
    private final RecordThanhToanHandler payHandler;
    private final RecordHoanTraHandler refundHandler;
    private final PhieuInVienPhiHandler slipHandler;
    private final QuyenWeb quyen;
    private final vn.clinicmanagement.infrastructure.persistence.khambenh.LuotKhamRepository visitRepo;

    public HisBillingController(
            HoaDonRepository invoiceRepo,
            ThongTinVienPhiTheoLuotKhamRepository visitInfoRepo,
            RecordThanhToanHandler payHandler,
            RecordHoanTraHandler refundHandler,
            PhieuInVienPhiHandler slipHandler,
            QuyenWeb quyen,
            vn.clinicmanagement.infrastructure.persistence.khambenh.LuotKhamRepository visitRepo) {
        this.visitRepo = visitRepo;
        this.quyen = quyen;
        this.invoiceRepo = invoiceRepo;
        this.visitInfoRepo = visitInfoRepo;
        this.payHandler = payHandler;
        this.refundHandler = refundHandler;
        this.slipHandler = slipHandler;
    }

    @GetMapping("/invoices")
    public Map<String, Object> listInvoices(
            HttpServletRequest req,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "true") boolean bhyt,
            @RequestParam(defaultValue = "true") boolean fee,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "PRIORITY") String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        LocalDate fromDate = (from == null || from.isBlank()) ? LocalDate.now().minusDays(7) : LocalDate.parse(from);
        LocalDate toDate = (to == null || to.isBlank()) ? LocalDate.now() : LocalDate.parse(to);

        List<Integer> visitIds = loadVisitIdsWithInvoices(p.facilityId(), fromDate, toDate, chiCuaBacSi(p));
        List<InvoiceSummaryItem> all = new ArrayList<>();
        for (int i = 0; i < visitIds.size(); i += 100) {
            List<Integer> batch = visitIds.subList(i, Math.min(i + 100, visitIds.size()));
            var loadedOpt = visitInfoRepo.taiNhieuHoaDon(batch, p.facilityId(), null, null);
            if (loadedOpt.isPresent()) {
                for (var item : loadedOpt.get()) {
                    all.add(new InvoiceSummaryItem(item.hoaDon(), item.thongTin()));
                }
            }
        }

        int bhCount = 0;
        int vpCount = 0;
        int unpaidCount = 0;
        int partialCount = 0;
        int paidCount = 0;
        String kw = keyword.trim().toLowerCase(Locale.ROOT);
        List<InvoiceSummaryItem> filtered = new ArrayList<>();
        for (InvoiceSummaryItem row : all) {
            HoaDonDTO inv = row.invoice();
            ThongTin info = row.info();
            boolean isBhyt = info != null
                    ? "BHYT".equalsIgnoreCase(info.doiTuong())
                    : (inv.soTienBaoHiemDaTra() != null && inv.soTienBaoHiemDaTra().signum() > 0);
            if (isBhyt) bhCount++;
            else vpCount++;

            if (isBhyt && !bhyt) continue;
            if (!isBhyt && !fee) continue;
            if (!kw.isEmpty()) {
                String haystack = (safe(inv.soHoaDon()) + " " + inv.idBenhNhan() + " " + inv.idLuotKham()
                        + " " + (info == null ? "" : safe(info.maBenhNhan()) + " " + safe(info.tenBenhNhan()) + " " + safe(info.soDienThoai())))
                        .toLowerCase(Locale.ROOT);
                if (!haystack.contains(kw)) continue;
            }

            int rank = billingStatusRank(inv);
            if (rank == 0) unpaidCount++;
            else if (rank == 1) partialCount++;
            else if (rank == 2) paidCount++;

            if (!matchesStatus(inv, status)) continue;
            filtered.add(row);
        }

        String sortMode = sort == null ? "PRIORITY" : sort.trim().toUpperCase(Locale.ROOT);
        if ("NEWEST".equals(sortMode)) {
            filtered.sort((a, b) -> Integer.compare(b.invoice().id(), a.invoice().id()));
        } else if ("DEBT_DESC".equals(sortMode)) {
            filtered.sort((a, b) -> {
                BigDecimal ra = a.invoice().soTienConLai() == null ? BigDecimal.ZERO : a.invoice().soTienConLai();
                BigDecimal rb = b.invoice().soTienConLai() == null ? BigDecimal.ZERO : b.invoice().soTienConLai();
                int cmp = rb.compareTo(ra);
                return cmp != 0 ? cmp : Integer.compare(b.invoice().id(), a.invoice().id());
            });
        } else {
            // PRIORITY (mặc định): Chờ thu -> Thu 1 phần -> Đã thu -> Đã hủy, mới nhất lên đầu trong từng nhóm
            filtered.sort((a, b) -> {
                int cmp = Integer.compare(billingStatusRank(a.invoice()), billingStatusRank(b.invoice()));
                return cmp != 0 ? cmp : Integer.compare(b.invoice().id(), a.invoice().id());
            });
        }

        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(200, pageSize));
        int fromIdx = Math.min((safePage - 1) * safeSize, filtered.size());
        int toIdx = Math.min(fromIdx + safeSize, filtered.size());
        int totalPages = Math.max(1, (int) Math.ceil((double) filtered.size() / safeSize));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("items", filtered.subList(fromIdx, toIdx));
        out.put("total", filtered.size());
        out.put("page", safePage);
        out.put("pageSize", safeSize);
        out.put("totalPages", totalPages);
        out.put("bhytCount", bhCount);
        out.put("feeCount", vpCount);
        out.put("unpaidCount", unpaidCount);
        out.put("partialCount", partialCount);
        out.put("paidCount", paidCount);
        return out;
    }

    /** @return mã bác sĩ khi quyền xem hóa đơn chỉ giới hạn ở lượt được phân công, null khi được xem cả cơ sở. */
    private Integer chiCuaBacSi(HisSessionPrincipal p) {
        return quyen.yeuCau("VIEN_PHI", HanhDongQuyen.XEM_HOA_DON) == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG ? p.userId() : null;
    }

    private static int billingStatusRank(HoaDonDTO inv) {
        String st = inv.trangThai() == null ? "" : inv.trangThai().name().toUpperCase(Locale.ROOT);
        if ("DA_HUY".equals(st) || "HUY".equals(st)) return 3;
        if ("DA_THANH_TOAN".equals(st)) return 2;
        if ("THANH_TOAN_MOT_PHAN".equals(st) || "THU_MOT_PHAN".equals(st)) return 1;
        return 0; // CHUA_THANH_TOAN / CHO_THU
    }

    @GetMapping("/invoices/{id}")
    public InvoiceSummaryItem getInvoice(HttpServletRequest req, @PathVariable int id) {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        Integer bacSi = chiCuaBacSi(p);
        HoaDon hd = invoiceRepo.findTheoId(id)
                .orElseThrow(() -> new ApiException(404, "INVOICE_NOT_FOUND", "Không tìm thấy hóa đơn #" + id));
        if (hd.getMaCoSo() != p.facilityId()) {
            throw new ApiException(403, "FORBIDDEN", "Hóa đơn thuộc cơ sở khác.");
        }
        if (bacSi != null && visitRepo.findTheoId(hd.getMaLuotKham()).filter(v -> bacSi.equals(v.getMaBacSi())).isEmpty()) {
            throw new ApiException(403, "AUTHORIZATION_DENIED", "Hóa đơn không thuộc lượt khám của bạn.");
        }
        var receipts = invoiceRepo.getPhieuThuTheoHoaDon(hd.getId());
        var refunds = invoiceRepo.getPhieuHoanTraTheoHoaDon(hd.getId());
        HoaDonDTO dto = AnhXaHoaDonDTO.chuyen(hd, receipts, refunds);
        ThongTin info = visitInfoRepo.getHoaDonTheoLuotKham(hd.getMaLuotKham(), p.facilityId()).orElse(null);
        return new InvoiceSummaryItem(dto, info);
    }

    @PostMapping("/invoices/{id}/pay")
    public Map<String, Object> recordPayment(
            HttpServletRequest req,
            @PathVariable int id,
            @RequestBody PayRequest body) {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        if (body == null || body.amount() == null || body.amount().signum() <= 0) {
            throw new ApiException(400, "INVALID_AMOUNT", "Số tiền thanh toán phải lớn hơn 0.");
        }
        PhuongThucThanhToan method = parsePaymentMethod(body.paymentMethod());
        String note = (body.note() == null || body.note().isBlank()) ? "Thu tiền tại quầy thu ngân (Web HIS)" : body.note().trim();

        UUID requestId = UUID.randomUUID();
        if (body.qrTransactionRef() != null) {
            if (method != PhuongThucThanhToan.CHUYEN_KHOAN || !body.qrTransactionRef().matches("VNP[0-9]{16}")) {
                throw new ApiException(400, "INVALID_QR_TRANSACTION", "Mã giao dịch VNPay-QR không hợp lệ.");
            }
            requestId = UUID.nameUUIDFromBytes(("VNPay-QR:" + body.qrTransactionRef()).getBytes(StandardCharsets.UTF_8));
        }
        RecordThanhToanCommand cmd = new RecordThanhToanCommand(
                id, body.amount(), method, null, note,
                p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh(), requestId);
        KetQua<RecordThanhToanBienNhan> res = payHandler.handle(cmd);
        if (res.isFailure()) {
            var err = res.getError().orElseThrow();
            throw new ApiException(400, err.ma(), err.thongDiep());
        }
        return Map.of(
                "receipt", res.valueOrThrow(),
                "detail", getInvoice(req, id)
        );
    }

    @PostMapping("/invoices/{id}/refund")
    public Map<String, Object> recordRefund(
            HttpServletRequest req,
            @PathVariable int id,
            @RequestBody RefundRequest body) {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        if (body == null || body.amount() == null || body.amount().signum() <= 0) {
            throw new ApiException(400, "INVALID_AMOUNT", "Số tiền hoàn trả phải lớn hơn 0.");
        }
        PhuongThucThanhToan method = parsePaymentMethod(body.paymentMethod());
        String reason = (body.reason() == null || body.reason().isBlank())
                ? "Hoàn tiền tại quầy thu ngân (Web HIS)" : body.reason().trim();

        RecordHoanTraCommand cmd = new RecordHoanTraCommand(
                id, body.amount(), method, reason,
                p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh());
        KetQua<RecordHoanTraBienNhan> res = refundHandler.handle(cmd);
        if (res.isFailure()) {
            var err = res.getError().orElseThrow();
            throw new ApiException(400, err.ma(), err.thongDiep());
        }
        return Map.of(
                "refund", res.valueOrThrow(),
                "detail", getInvoice(req, id)
        );
    }

    @GetMapping("/invoices/{id}/slip-01kccb")
    public BillingSlipData getBillingSlip(HttpServletRequest req, @PathVariable int id) {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        InvoiceSummaryItem item = getInvoice(req, id);
        BillingSlipData dbData = slipHandler.getDuLieuInPhieuVienPhi(item.invoice().idLuotKham());
        if (dbData != null && dbData.cacDongChiPhi() != null && !dbData.cacDongChiPhi().isEmpty()) {
            return dbData;
        }
        return PhieuInVienPhiDTO.fromInvoice(item.invoice(), item.info());
    }

    private static List<Integer> loadVisitIdsWithInvoices(int facilityId, LocalDate from, LocalDate to, Integer doctorId) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        String sql = "SELECT DISTINCT h.maLuotKham, h.id FROM dbo.HoaDon h "
                + "WHERE h.isDeleted = 0 AND h.maCoSo = ? AND h.ngayLap >= ? AND h.ngayLap < ? "
                + (doctorId == null ? "" : "AND EXISTS (SELECT 1 FROM dbo.LuotKham l WHERE l.id = h.maLuotKham AND l.maBacSi = ?) ")
                + "ORDER BY h.id DESC";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            ps.setTimestamp(2, Timestamp.valueOf(from.atStartOfDay()));
            ps.setTimestamp(3, Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
            if (doctorId != null) ps.setInt(4, doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                Set<Integer> seen = new LinkedHashSet<>();
                while (rs.next()) {
                    seen.add(rs.getInt(1));
                }
                ids.addAll(seen);
            }
        }
        return ids;
    }

    private static boolean matchesStatus(HoaDonDTO inv, String status) {
        if (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)) return true;
        return switch (status.toUpperCase(Locale.ROOT)) {
            case "CHUA_THANH_TOAN", "CHO_THANH_TOAN" -> inv.trangThai() == TrangThaiHoaDon.CHO_THANH_TOAN
                    || (inv.soTienConLai() != null && inv.soTienConLai().signum() > 0 && inv.trangThai() != TrangThaiHoaDon.DA_HUY);
            case "THANH_TOAN_MOT_PHAN" -> inv.trangThai() == TrangThaiHoaDon.THANH_TOAN_MOT_PHAN;
            case "DA_THANH_TOAN" -> inv.trangThai() == TrangThaiHoaDon.DA_THANH_TOAN;
            case "CO_HOAN_TRA" -> inv.soTienHoanTien() != null && inv.soTienHoanTien().signum() > 0;
            case "DA_HUY" -> inv.trangThai() == TrangThaiHoaDon.DA_HUY;
            default -> true;
        };
    }

    private static PhuongThucThanhToan parsePaymentMethod(String raw) {
        if (raw == null || raw.isBlank()) return PhuongThucThanhToan.TIEN_MAT;
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "CHUYEN_KHOAN", "VNPAY", "VNPAY_QR" -> PhuongThucThanhToan.CHUYEN_KHOAN;
            case "THE_NGAN_HANG", "THE" -> PhuongThucThanhToan.THE;
            default -> PhuongThucThanhToan.TIEN_MAT;
        };
    }

    private static String safe(String s) { return s == null ? "" : s.trim(); }
}
