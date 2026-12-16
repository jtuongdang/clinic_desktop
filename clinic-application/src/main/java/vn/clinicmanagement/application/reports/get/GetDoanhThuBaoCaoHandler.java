package vn.clinicmanagement.application.reports.get;

import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.QueryHandler;
import vn.clinicmanagement.application.reports.DoanhThuBaoCaoDuLieu;
import vn.clinicmanagement.application.reports.DoanhThuBaoCaoMatHangDuLieu;
import vn.clinicmanagement.application.reports.IDoanhThuBaoCaoDuLieuNguon;
import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Xử lý truy vấn báo cáo doanh thu tài chính phòng khám (RPT-01).
 * Thẩm quyền yêu cầu: ADMIN, DIRECTOR, ACCOUNTANT.
 */
public final class GetDoanhThuBaoCaoHandler implements QueryHandler<GetDoanhThuBaoCaoQuery, DoanhThuBaoCaoDuLieu> {

    private static final Set<String> ALLOWED_ROLES = Set.of("ADMIN", "DIRECTOR", "ACCOUNTANT");

    private final IDoanhThuBaoCaoDuLieuNguon dataSource;
    private final KiemToanWriteConnection auditWritePort;

    public GetDoanhThuBaoCaoHandler(IDoanhThuBaoCaoDuLieuNguon dataSource, KiemToanWriteConnection auditWritePort) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
        this.auditWritePort = auditWritePort;
    }

    public GetDoanhThuBaoCaoHandler(IDoanhThuBaoCaoDuLieuNguon dataSource) {
        this(dataSource, null);
    }

    public GetDoanhThuBaoCaoHandler(IHoaDonRepository invoiceRepository, KiemToanWriteConnection auditWritePort) {
        this(fromRepository(invoiceRepository), auditWritePort);
    }

    public GetDoanhThuBaoCaoHandler(IHoaDonRepository invoiceRepository) {
        this(fromRepository(invoiceRepository), null);
    }

    public GetDoanhThuBaoCaoHandler(IHoaDonRepository invoiceRepository, IDoanhThuBaoCaoDuLieuNguon dataSource) {
        this(dataSource != null ? dataSource : fromRepository(invoiceRepository), null);
    }

    public GetDoanhThuBaoCaoHandler(IHoaDonRepository invoiceRepository, IDoanhThuBaoCaoDuLieuNguon dataSource, KiemToanWriteConnection auditWritePort) {
        this(dataSource != null ? dataSource : fromRepository(invoiceRepository), auditWritePort);
    }

    private static IDoanhThuBaoCaoDuLieuNguon fromRepository(IHoaDonRepository invoiceRepository) {
        Objects.requireNonNull(invoiceRepository, "invoiceRepository");
        return (from, to, facId, deptId) -> {
            List<HoaDon> all = invoiceRepository.getAll();
            if (all == null) return List.of();
            return all.stream()
                    .filter(Objects::nonNull)
                    .filter(h -> !h.isDeleted())
                    .filter(h -> h.getTrangThai() != TrangThaiHoaDon.DA_HUY)
                    .filter(h -> {
                        if (h.getNgayLap() == null) return false;
                        LocalDate d = h.getNgayLap().toLocalDate();
                        return (from == null || !d.isBefore(from)) && (to == null || !d.isAfter(to));
                    })
                    .filter(h -> facId == null || facId == 0 || h.getMaCoSo() == facId)
                    .toList();
        };
    }

    @Override
    public KetQua<DoanhThuBaoCaoDuLieu> handle(GetDoanhThuBaoCaoQuery query) {
        if (query == null) {
            return KetQua.failure("QUERY_INVALID", "Truy vấn báo cáo doanh thu không được để trống.");
        }

        if (!BaoCaoTruyVanHoTro.isRoleAllowed(query.getEffectiveRole(), ALLOWED_ROLES)) {
            BaoCaoTruyVanHoTro.logAudit(auditWritePort, query.getAuditActorContext(),
                    null, null, KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN);
            return KetQua.failure("AUTHZ_DENIED",
                    "Chỉ Quản trị viên (ADMIN), Giám đốc (DIRECTOR) hoặc Kế toán (ACCOUNTANT) mới có quyền xem báo cáo doanh thu.");
        }

        LocalDate fromDate = query.getFromDate() != null ? query.getFromDate() : LocalDate.now().withDayOfMonth(1);
        LocalDate toDate = query.getToDate() != null ? query.getToDate() : LocalDate.now();
        if (fromDate.isAfter(toDate)) {
            return KetQua.failure("INVALID_DATE_RANGE", "Từ ngày không được lớn hơn đến ngày.");
        }

        List<HoaDon> invoices;
        try {
            invoices = dataSource.getInvoices(fromDate, toDate, query.getFacilityId(), query.getDepartmentId());
            if (invoices == null) invoices = List.of();
        } catch (Exception ex) {
            return KetQua.failure("DATA_FETCH_FAILED", "Không thể lấy dữ liệu hóa đơn: " + ex.getMessage());
        }

        BigDecimal totalRevenue = BigDecimal.ZERO;
        BigDecimal consultationRevenue = BigDecimal.ZERO;
        BigDecimal paraclinicalRevenue = BigDecimal.ZERO;
        BigDecimal medicationRevenue = BigDecimal.ZERO;
        BigDecimal otherRevenue = BigDecimal.ZERO;

        BigDecimal totalInsurance = BigDecimal.ZERO;
        BigDecimal totalPatient = BigDecimal.ZERO;
        BigDecimal totalCash = BigDecimal.ZERO;
        BigDecimal totalTransfer = BigDecimal.ZERO;
        BigDecimal totalDiscount = BigDecimal.ZERO;
        BigDecimal totalAdvance = BigDecimal.ZERO;

        long consultationCount = 0, paraclinicalCount = 0, medicationCount = 0, otherCount = 0;
        long paidInvoices = 0;
        long totalInvoices = invoices.size();

        for (HoaDon hd : invoices) {
            if (hd == null) continue;
            BigDecimal invoiceTotal = hd.getTongTien() != null ? hd.getTongTien() : BigDecimal.ZERO;
            totalRevenue = totalRevenue.add(invoiceTotal);
            if (hd.getSoTienBaoHiemChiTra() != null) totalInsurance = totalInsurance.add(hd.getSoTienBaoHiemChiTra());
            if (hd.getSoTienBenhNhanChiTra() != null) totalPatient = totalPatient.add(hd.getSoTienBenhNhanChiTra());
            if (hd.getSoTienGiamGia() != null) totalDiscount = totalDiscount.add(hd.getSoTienGiamGia());
            if (hd.getSoTienTamUng() != null) totalAdvance = totalAdvance.add(hd.getSoTienTamUng());
            if (hd.getTrangThai() == TrangThaiHoaDon.DA_THANH_TOAN) paidInvoices++;

            if (hd.getPhieuThus() != null) {
                for (PhieuThu pt : hd.getPhieuThus()) {
                    if (pt == null || pt.getSoTien() == null) continue;
                    if (pt.getPhuongThuc() == PhuongThucThanhToan.TIEN_MAT) {
                        totalCash = totalCash.add(pt.getSoTien());
                    } else if (pt.getPhuongThuc() == PhuongThucThanhToan.CHUYEN_KHOAN || pt.getPhuongThuc() == PhuongThucThanhToan.THE) {
                        totalTransfer = totalTransfer.add(pt.getSoTien());
                    }
                }
            }

            List<ChiTietHoaDon> details = hd.getChiTietHoaDons();
            if (details != null && !details.isEmpty()) {
                for (ChiTietHoaDon d : details) {
                    if (d == null) continue;
                    BigDecimal qty = d.getSoLuong() != null ? d.getSoLuong() : BigDecimal.ONE;
                    BigDecimal price = d.getDonGia() != null ? d.getDonGia() : BigDecimal.ZERO;
                    BigDecimal lineAmount = qty.multiply(price);
                    long lineCount = qty.longValue() > 0 ? qty.longValue() : 1;

                    String type = d.getLoaiDoiTuong() != null ? d.getLoaiDoiTuong().trim().toUpperCase(Locale.ROOT) : "";
                    String desc = d.getMoTa() != null ? d.getMoTa().trim().toLowerCase(Locale.ROOT) : "";

                    if (type.contains("KHAM") || type.equals("CONSULTATION") || (type.isBlank() && desc.contains("khám"))) {
                        consultationRevenue = consultationRevenue.add(lineAmount);
                        consultationCount += lineCount;
                    } else if (type.contains("CLS") || type.contains("CAN_LAM_SANG") || type.contains("DICH_VU")
                            || type.contains("XET_NGHIEM") || type.contains("SIEU_AM") || type.contains("XQUANG")
                            || desc.contains("xét nghiệm") || desc.contains("siêu âm") || desc.contains("chụp")) {
                        paraclinicalRevenue = paraclinicalRevenue.add(lineAmount);
                        paraclinicalCount += lineCount;
                    } else if (type.contains("THUOC") || type.contains("DUOC") || type.contains("MEDICATION")
                            || desc.contains("thuốc") || desc.contains("viên") || desc.contains("gói")) {
                        medicationRevenue = medicationRevenue.add(lineAmount);
                        medicationCount += lineCount;
                    } else {
                        otherRevenue = otherRevenue.add(lineAmount);
                        otherCount += lineCount;
                    }
                }
            } else {
                otherRevenue = otherRevenue.add(invoiceTotal);
                otherCount++;
            }
        }

        List<DoanhThuBaoCaoMatHangDuLieu> items = new ArrayList<>();
        items.add(new DoanhThuBaoCaoMatHangDuLieu(1, "Doanh thu dịch vụ khám bệnh", "VNĐ", consultationCount,
                consultationRevenue, BigDecimal.ZERO, null, BigDecimal.ZERO, consultationRevenue,
                BaoCaoTruyVanHoTro.calcPercent(consultationRevenue, totalRevenue), "Công khám ban đầu & chuyên khoa"));
        items.add(new DoanhThuBaoCaoMatHangDuLieu(2, "Doanh thu cận lâm sàng & kỹ thuật", "VNĐ", paraclinicalCount,
                paraclinicalRevenue, BigDecimal.ZERO, null, BigDecimal.ZERO, paraclinicalRevenue,
                BaoCaoTruyVanHoTro.calcPercent(paraclinicalRevenue, totalRevenue), "Xét nghiệm, CĐHA, TDCN"));
        items.add(new DoanhThuBaoCaoMatHangDuLieu(3, "Doanh thu thuốc & vật tư y tế", "VNĐ", medicationCount,
                medicationRevenue, BigDecimal.ZERO, null, BigDecimal.ZERO, medicationRevenue,
                BaoCaoTruyVanHoTro.calcPercent(medicationRevenue, totalRevenue), "Dược phẩm bán lẻ & cấp phát ngoại trú"));
        if (otherRevenue.compareTo(BigDecimal.ZERO) > 0) {
            items.add(new DoanhThuBaoCaoMatHangDuLieu(4, "Doanh thu dịch vụ khác", "VNĐ", otherCount,
                    otherRevenue, BigDecimal.ZERO, null, BigDecimal.ZERO, otherRevenue,
                    BaoCaoTruyVanHoTro.calcPercent(otherRevenue, totalRevenue), "Dịch vụ phát sinh ngoài"));
        }
        items.add(new DoanhThuBaoCaoMatHangDuLieu(items.size() + 1, "Tổng doanh thu viện phí", "VNĐ", totalInvoices,
                totalRevenue, BigDecimal.ZERO, null, totalInsurance, totalPatient, 100.0, "Đã gồm BHYT chi trả và bệnh nhân chi trả"));

        DoanhThuBaoCaoDuLieu dto = new DoanhThuBaoCaoDuLieu(
                fromDate, toDate, totalRevenue, consultationRevenue, paraclinicalRevenue, medicationRevenue,
                otherRevenue, totalInsurance, totalPatient, totalCash, totalTransfer, totalDiscount, totalAdvance,
                totalInvoices, paidInvoices, items);

        BaoCaoTruyVanHoTro.logAudit(auditWritePort, query.getAuditActorContext(),
                null, null, KiemToanKetQua.SUCCESS, null);
        return KetQua.success(dto);
    }
}
