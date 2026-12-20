package vn.clinicmanagement.application.reports.get;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
import vn.clinicmanagement.application.reports.dto.DoanhThuBaoCaoDTO;
import vn.clinicmanagement.application.reports.dto.DoanhThuBaoCaoMatHangDTO;
import vn.clinicmanagement.application.reports.interfaces.IThongKeBaoCaoDoanhThuRepository;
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
public final class GetDoanhThuBaoCaoHandler extends BoXuLyCoPhanQuyen implements IQueryHandler<GetDoanhThuBaoCaoQuery, DoanhThuBaoCaoDTO> {


    private final IThongKeBaoCaoDoanhThuRepository duLieuNguon;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;

    public GetDoanhThuBaoCaoHandler(IThongKeBaoCaoDoanhThuRepository dataSource, IKiemToanWriteRepository auditWritePort) {
        this.duLieuNguon = Objects.requireNonNull(dataSource, "dataSource");
        this.congGhiKiemToanThanhVien = auditWritePort;
    }

    public GetDoanhThuBaoCaoHandler(IThongKeBaoCaoDoanhThuRepository dataSource) {
        this(dataSource, null);
    }

    public GetDoanhThuBaoCaoHandler(IHoaDonRepository invoiceRepository, IKiemToanWriteRepository auditWritePort) {
        this(fromRepository(invoiceRepository), auditWritePort);
    }

    public GetDoanhThuBaoCaoHandler(IHoaDonRepository invoiceRepository) {
        this(fromRepository(invoiceRepository), null);
    }

    public GetDoanhThuBaoCaoHandler(IHoaDonRepository invoiceRepository, IThongKeBaoCaoDoanhThuRepository dataSource) {
        this(dataSource != null ? dataSource : fromRepository(invoiceRepository), null);
    }

    public GetDoanhThuBaoCaoHandler(IHoaDonRepository invoiceRepository, IThongKeBaoCaoDoanhThuRepository dataSource, IKiemToanWriteRepository auditWritePort) {
        this(dataSource != null ? dataSource : fromRepository(invoiceRepository), auditWritePort);
    }

    private static IThongKeBaoCaoDoanhThuRepository fromRepository(IHoaDonRepository invoiceRepository) {
        Objects.requireNonNull(invoiceRepository, "invoiceRepository");
        return (from, to, facId, deptId) -> {
            List<HoaDon> tatCa = invoiceRepository.getTatCa();
            if (tatCa == null) return List.of();
            return tatCa.stream()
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
    public KetQua<DoanhThuBaoCaoDTO> handle(GetDoanhThuBaoCaoQuery query) {
        if (query == null) {
            return KetQua.failure("QUERY_INVALID", "Truy vấn báo cáo doanh thu không được để trống.");
        }

        var auth = query.getAuthorizationContext();
        var scope = phamViDuLieu(auth, "BAO_CAO", HanhDongQuyen.XEM_BAO_CAO_DOANH_THU);
        if (scope.isEmpty() || !TinhToanVaKiemToanBaoCao.khopCoSo(query.getFacilityId(), auth)) {
            TinhToanVaKiemToanBaoCao.logAudit(congGhiKiemToanThanhVien, query.getAuditActorContext(),
                    null, null, KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN);
            return KetQua.failure("AUTHZ_DENIED",
                    "Chỉ Quản trị viên (ADMIN), Giám đốc (DIRECTOR) hoặc Kế toán (ACCOUNTANT) mới có quyền xem báo cáo doanh thu.");
        }

        LocalDate tuNgay = query.getFromDate() != null ? query.getFromDate() : LocalDate.now().withDayOfMonth(1);
        LocalDate denNgay = query.getToDate() != null ? query.getToDate() : LocalDate.now();
        if (tuNgay.isAfter(denNgay)) {
            return KetQua.failure("INVALID_DATE_RANGE", "Từ ngày không được lớn hơn đến ngày.");
        }

        List<HoaDon> cacHoaDon;
        try {
            Integer khoa = TinhToanVaKiemToanBaoCao.khoaBaoCao(scope.orElseThrow(), auth, query.getDepartmentId());
            var rows = duLieuNguon.getHoaDonTheoKhoangNgay(tuNgay, denNgay, auth.idCoSo(), khoa);
            cacHoaDon = rows == null ? List.of() : rows.stream().filter(Objects::nonNull)
                    .filter(h -> h.getMaCoSo() == auth.idCoSo()).toList();
        } catch (Exception ex) {
            return KetQua.failure("DATA_FETCH_FAILED", "Không thể lấy dữ liệu hóa đơn: " + ex.getMessage());
        }

        BigDecimal tongDoanhThu = BigDecimal.ZERO;
        BigDecimal tuVanDoanhThu = BigDecimal.ZERO;
        BigDecimal canLamSangDoanhThu = BigDecimal.ZERO;
        BigDecimal thuocDoanhThu = BigDecimal.ZERO;
        BigDecimal khacDoanhThu = BigDecimal.ZERO;

        BigDecimal tongBaoHiem = BigDecimal.ZERO;
        BigDecimal tongBenhNhan = BigDecimal.ZERO;
        BigDecimal tongTienMat = BigDecimal.ZERO;
        BigDecimal tongChuyen = BigDecimal.ZERO;
        BigDecimal tongGiamGia = BigDecimal.ZERO;
        BigDecimal tongTamUng = BigDecimal.ZERO;

        long soLuongTuVan = 0, soLuongCanLamSang = 0, soLuongThuoc = 0, soLuongKhac = 0;
        long daTraCacHoaDon = 0;
        long tongCacHoaDon = cacHoaDon.size();

        for (HoaDon hd : cacHoaDon) {
            if (hd == null) continue;
            BigDecimal tongHoaDon = hd.getTongTien() != null ? hd.getTongTien() : BigDecimal.ZERO;
            tongDoanhThu = tongDoanhThu.add(tongHoaDon);
            if (hd.getSoTienBaoHiemChiTra() != null) tongBaoHiem = tongBaoHiem.add(hd.getSoTienBaoHiemChiTra());
            if (hd.getSoTienBenhNhanChiTra() != null) tongBenhNhan = tongBenhNhan.add(hd.getSoTienBenhNhanChiTra());
            if (hd.getSoTienGiamGia() != null) tongGiamGia = tongGiamGia.add(hd.getSoTienGiamGia());
            if (hd.getSoTienTamUng() != null) tongTamUng = tongTamUng.add(hd.getSoTienTamUng());
            if (hd.getTrangThai() == TrangThaiHoaDon.DA_THANH_TOAN) daTraCacHoaDon++;

            if (hd.getPhieuThus() != null) {
                for (PhieuThu pt : hd.getPhieuThus()) {
                    if (pt == null || pt.getSoTien() == null) continue;
                    if (pt.getPhuongThuc() == PhuongThucThanhToan.TIEN_MAT) {
                        tongTienMat = tongTienMat.add(pt.getSoTien());
                    } else if (pt.getPhuongThuc() == PhuongThucThanhToan.CHUYEN_KHOAN || pt.getPhuongThuc() == PhuongThucThanhToan.THE) {
                        tongChuyen = tongChuyen.add(pt.getSoTien());
                    }
                }
            }

            List<ChiTietHoaDon> cacChiTiet = hd.getChiTietHoaDons();
            if (cacChiTiet != null && !cacChiTiet.isEmpty()) {
                for (ChiTietHoaDon d : cacChiTiet) {
                    if (d == null) continue;
                    BigDecimal qty = d.getSoLuong() != null ? d.getSoLuong() : BigDecimal.ONE;
                    BigDecimal gia = d.getDonGia() != null ? d.getDonGia() : BigDecimal.ZERO;
                    BigDecimal soTienDongChiTiet = qty.multiply(gia);
                    long soLuongDongChiTiet = qty.longValue() > 0 ? qty.longValue() : 1;

                    String loai = d.getLoaiDoiTuong() != null ? d.getLoaiDoiTuong().trim().toUpperCase(Locale.ROOT) : "";
                    String desc = d.getMoTa() != null ? d.getMoTa().trim().toLowerCase(Locale.ROOT) : "";

                    if (loai.contains("KHAM") || loai.equals("CONSULTATION") || (loai.isBlank() && desc.contains("khám"))) {
                        tuVanDoanhThu = tuVanDoanhThu.add(soTienDongChiTiet);
                        soLuongTuVan += soLuongDongChiTiet;
                    } else if (loai.contains("CLS") || loai.contains("CAN_LAM_SANG") || loai.contains("DICH_VU")
                            || loai.contains("XET_NGHIEM") || loai.contains("SIEU_AM") || loai.contains("XQUANG")
                            || desc.contains("xét nghiệm") || desc.contains("siêu âm") || desc.contains("chụp")) {
                        canLamSangDoanhThu = canLamSangDoanhThu.add(soTienDongChiTiet);
                        soLuongCanLamSang += soLuongDongChiTiet;
                    } else if (loai.contains("THUOC") || loai.contains("DUOC") || loai.contains("MEDICATION")
                            || desc.contains("thuốc") || desc.contains("viên") || desc.contains("gói")) {
                        thuocDoanhThu = thuocDoanhThu.add(soTienDongChiTiet);
                        soLuongThuoc += soLuongDongChiTiet;
                    } else {
                        khacDoanhThu = khacDoanhThu.add(soTienDongChiTiet);
                        soLuongKhac += soLuongDongChiTiet;
                    }
                }
            } else {
                khacDoanhThu = khacDoanhThu.add(tongHoaDon);
                soLuongKhac++;
            }
        }

        List<DoanhThuBaoCaoMatHangDTO> cacPhanTu = new ArrayList<>();
        cacPhanTu.add(new DoanhThuBaoCaoMatHangDTO(1, "Doanh thu dịch vụ khám bệnh", "VNĐ", soLuongTuVan,
                tuVanDoanhThu, BigDecimal.ZERO, null, BigDecimal.ZERO, tuVanDoanhThu,
                TinhToanVaKiemToanBaoCao.calcPercent(tuVanDoanhThu, tongDoanhThu), "Công khám ban đầu & chuyên khoa"));
        cacPhanTu.add(new DoanhThuBaoCaoMatHangDTO(2, "Doanh thu cận lâm sàng & kỹ thuật", "VNĐ", soLuongCanLamSang,
                canLamSangDoanhThu, BigDecimal.ZERO, null, BigDecimal.ZERO, canLamSangDoanhThu,
                TinhToanVaKiemToanBaoCao.calcPercent(canLamSangDoanhThu, tongDoanhThu), "Xét nghiệm, CĐHA, TDCN"));
        cacPhanTu.add(new DoanhThuBaoCaoMatHangDTO(3, "Doanh thu thuốc & vật tư y tế", "VNĐ", soLuongThuoc,
                thuocDoanhThu, BigDecimal.ZERO, null, BigDecimal.ZERO, thuocDoanhThu,
                TinhToanVaKiemToanBaoCao.calcPercent(thuocDoanhThu, tongDoanhThu), "Dược phẩm bán lẻ & cấp phát ngoại trú"));
        if (khacDoanhThu.compareTo(BigDecimal.ZERO) > 0) {
            cacPhanTu.add(new DoanhThuBaoCaoMatHangDTO(4, "Doanh thu dịch vụ khác", "VNĐ", soLuongKhac,
                    khacDoanhThu, BigDecimal.ZERO, null, BigDecimal.ZERO, khacDoanhThu,
                    TinhToanVaKiemToanBaoCao.calcPercent(khacDoanhThu, tongDoanhThu), "Dịch vụ phát sinh ngoài"));
        }
        cacPhanTu.add(new DoanhThuBaoCaoMatHangDTO(cacPhanTu.size() + 1, "Tổng doanh thu viện phí", "VNĐ", tongCacHoaDon,
                tongDoanhThu, BigDecimal.ZERO, null, tongBaoHiem, tongBenhNhan, 100.0, "Đã gồm BHYT chi trả và bệnh nhân chi trả"));

        DoanhThuBaoCaoDTO dto = new DoanhThuBaoCaoDTO(
                tuNgay, denNgay, tongDoanhThu, tuVanDoanhThu, canLamSangDoanhThu, thuocDoanhThu,
                khacDoanhThu, tongBaoHiem, tongBenhNhan, tongTienMat, tongChuyen, tongGiamGia, tongTamUng,
                tongCacHoaDon, daTraCacHoaDon, cacPhanTu);

        TinhToanVaKiemToanBaoCao.logAudit(congGhiKiemToanThanhVien, query.getAuditActorContext(),
                null, null, KiemToanKetQua.SUCCESS, null);
        return KetQua.success(dto);
    }
}
