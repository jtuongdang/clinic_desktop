package vn.clinicmanagement.application.billing.get;

import vn.clinicmanagement.application.billing.dto.BienNhanDTO;
import vn.clinicmanagement.application.billing.dto.BienNhanHoanTraDTO;
import vn.clinicmanagement.application.billing.dto.HoaDonDongDTO;
import vn.clinicmanagement.application.billing.dto.HoaDonDTO;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.common.support.HandlerQuyenHoTro;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.QueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuHoanTra;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class GetHoaDonTheoLuotKhamHandler implements QueryHandler<GetHoaDonTheoLuotKhamQuery, HoaDonDTO> {

    private static final Set<String> DUOC_PHEP_CAC_VAI_TRO = Set.of("CASHIER", "ADMIN", "DOCTOR", "RECEPTIONIST");

    private final IHoaDonRepository hoaDonKhoLuuTruThanhVien2;
    private final KiemToanWriteConnection congGhiKiemToanThanhVien;

    public GetHoaDonTheoLuotKhamHandler(IHoaDonRepository invoiceRepository, KiemToanWriteConnection auditWritePort) {
        this.hoaDonKhoLuuTruThanhVien2 = Objects.requireNonNull(invoiceRepository, "invoiceRepository");
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
    }

    @Override
    public KetQua<HoaDonDTO> handle(GetHoaDonTheoLuotKhamQuery query) {
        if (query == null) {
            return KetQua.failure("VALIDATION_ERROR", "Truy vấn hóa đơn không được để trống.");
        }

        // 1. Phân quyền
        PhanQuyenNguCanh auth = query.nguCanhPhanQuyen();
        if (auth == null || !HandlerQuyenHoTro.isRoleAllowed(auth.maVaiTro(), DUOC_PHEP_CAC_VAI_TRO)) {
            HandlerKiemToanHoTro.appendIndependentOptional(congGhiKiemToanThanhVien, query.nguCanhTacNhanKiemToan(),
                    KiemToanHanhDongMa.CATALOG_VIEW, KiemToanTaiNguyenLoai.INVOICE, 0,
                    KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN);
            return KetQua.failure("AUTHORIZATION_DENIED", "Tài khoản không có quyền xem thông tin hóa đơn.");
        }

        if (query.idLuotKham() <= 0) {
            return KetQua.failure("INVALID_VISIT", "Mã lượt khám không hợp lệ.");
        }

        // 2. Tra cứu hóa đơn
        Optional<HoaDon> hoaDonTuyChon = hoaDonKhoLuuTruThanhVien2.getByLuotKham(query.idLuotKham());
        if (hoaDonTuyChon.isEmpty()) {
            return KetQua.failure("INVOICE_NOT_FOUND", "Không tìm thấy hóa đơn cho lượt khám: " + query.idLuotKham());
        }

        HoaDon hoaDon = hoaDonTuyChon.get();
        int maHoaDon = hoaDon.getId() != null ? hoaDon.getId() : 0;

        // 3. Tra cứu danh sách phiếu thu
        List<PhieuThu> cacPhieuThu = hoaDonKhoLuuTruThanhVien2.getPhieuThuByHoaDon(maHoaDon);
        List<BienNhanDTO> phieuThuCacDto = new ArrayList<>();
        if (cacPhieuThu != null) {
            for (PhieuThu pt : cacPhieuThu) {
                phieuThuCacDto.add(new BienNhanDTO(
                        pt.getId() != null ? pt.getId() : 0,
                        pt.getMaHoaDon(),
                        pt.getSoTien(),
                        pt.getNgayThu(),
                        pt.getPhuongThuc(),
                        pt.getNguoiThu(),
                        pt.getGhiChu()
                ));
            }
        }

        // 4. Tra cứu danh sách phiếu hoàn trả
        List<PhieuHoanTra> cacPhieuHoanTra = hoaDonKhoLuuTruThanhVien2.getPhieuHoanTraByHoaDon(maHoaDon);
        List<BienNhanHoanTraDTO> hoanTraCacDto = new ArrayList<>();
        if (cacPhieuHoanTra != null) {
            for (PhieuHoanTra pht : cacPhieuHoanTra) {
                hoanTraCacDto.add(new BienNhanHoanTraDTO(
                        pht.getId() != null ? pht.getId() : 0,
                        pht.getMaHoaDon(),
                        pht.getSoTien(),
                        pht.getNgayHoan(),
                        pht.getPhuongThuc(),
                        pht.getNguoiHoan(),
                        pht.getLyDo()
                ));
            }
        }

        // 5. Chi tiết các dòng hóa đơn
        List<HoaDonDongDTO> dongChiTietCacDto = new ArrayList<>();
        if (hoaDon.getChiTietHoaDons() != null) {
            for (ChiTietHoaDon ct : hoaDon.getChiTietHoaDons()) {
                BigDecimal tong = ct.getThanhTien();
                dongChiTietCacDto.add(new HoaDonDongDTO(
                        ct.getId() != null ? ct.getId() : 0,
                        ct.getLoaiDoiTuong(),
                        ct.getMaDoiTuong(),
                        ct.getMoTa(),
                        ct.getSoLuong(),
                        ct.getDonGia(),
                        tong,
                        ct.getDoiTuongThanhToan(),
                        ct.getGiaBHYT(),
                        ct.getTyLeHuong(),
                        ct.getSoTienBHYT(),
                        ct.getSoTienMienGiam(),
                        ct.getSoTienBenhNhan()
                ));
            }
        }

        BigDecimal remaining = hoaDon.getRemainingAmount();
        BigDecimal dangChoHoanTra = hoaDon.getPendingRefundAmount();

        HoaDonDTO dto = new HoaDonDTO(
                maHoaDon,
                hoaDon.getSoHoaDon(),
                hoaDon.getMaLuotKham(),
                hoaDon.getMaBenhNhan(),
                hoaDon.getMaCoSo(),
                hoaDon.getNgayLap(),
                hoaDon.getTongTien(),
                hoaDon.getSoTienBaoHiemChiTra(),
                hoaDon.getSoTienTamUng(),
                hoaDon.getSoTienGiamGia(),
                hoaDon.getChietKhauPhanTram(),
                hoaDon.getLyDoGiamGia(),
                hoaDon.getSoTienBenhNhanChiTra(),
                hoaDon.getDaThanhToan(),
                remaining,
                hoaDon.getTrangThai(),
                hoaDon.getGhiChu(),
                dongChiTietCacDto,
                phieuThuCacDto,
                hoaDon.getTotalServiceDiscountAmount(),
                hoaDon.getSoTienHoanTra() != null ? hoaDon.getSoTienHoanTra() : BigDecimal.ZERO,
                dangChoHoanTra,
                hoanTraCacDto
        );

        HandlerKiemToanHoTro.appendIndependentOptional(congGhiKiemToanThanhVien, query.nguCanhTacNhanKiemToan(),
                KiemToanHanhDongMa.CATALOG_VIEW, KiemToanTaiNguyenLoai.INVOICE, maHoaDon,
                KiemToanKetQua.SUCCESS, null);
        return KetQua.success(dto);
    }
}
