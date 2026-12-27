package vn.clinicmanagement.application.billing.payer;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.common.support.XuLyLoiVaGiaoDich;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.billing.sync.ClsVienPhiDongBo;
import vn.clinicmanagement.application.billing.interfaces.IDuLieuThanhToanDichVuRepository;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuHoanTra;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class ChangeChiTietHoaDonDoiTuongHandler extends BoXuLyCoPhanQuyen
        implements ICommandHandler<ChangeChiTietHoaDonDoiTuongCommand, ChangeChiTietHoaDonDoiTuongBienNhan> {

    private static final Set<String> DUOC_HO_TRO_CAC_BEN_CHI_TRA = Set.of("BHYT", "BHYT_DICH_VU", "THU_PHI", "MIEN_PHI");

    private final IHoaDonRepository hoaDonKhoLuuTruThanhVien2;
    private final IDuLieuThanhToanDichVuRepository dichVuCongDoc;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;

    public ChangeChiTietHoaDonDoiTuongHandler(
            IHoaDonRepository invoiceRepository,
            IDuLieuThanhToanDichVuRepository serviceReadPort,
            IKiemToanWriteRepository auditWritePort
    ) {
        this(invoiceRepository, serviceReadPort, auditWritePort, XuLyLoiVaGiaoDich.directTransaction());
    }

    public ChangeChiTietHoaDonDoiTuongHandler(
            IHoaDonRepository invoiceRepository,
            IDuLieuThanhToanDichVuRepository serviceReadPort,
            IKiemToanWriteRepository auditWritePort,
            ITransactionBoundary transactions
    ) {
        this.hoaDonKhoLuuTruThanhVien2 = Objects.requireNonNull(invoiceRepository, "invoiceRepository");
        this.dichVuCongDoc = Objects.requireNonNull(serviceReadPort, "serviceReadPort");
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
    }

    @Override
    public KetQua<ChangeChiTietHoaDonDoiTuongBienNhan> handle(ChangeChiTietHoaDonDoiTuongCommand command) {
        return quanLyGiaoDichThanhVien.inTransaction(() -> handleInTransaction(command));
    }

    private KetQua<ChangeChiTietHoaDonDoiTuongBienNhan> handleInTransaction(ChangeChiTietHoaDonDoiTuongCommand command) {
        if (command == null) {
            return KetQua.failure("VALIDATION_ERROR", "Lệnh chuyển đối tượng thanh toán không được để trống.");
        }
        PhanQuyenNguCanh auth = command.nguCanhPhanQuyen();
        if (phamViDuLieu(auth, "VIEN_PHI", HanhDongQuyen.DOI_DOI_TUONG_CHI_TRA).isEmpty()) {
            GhiNhatKyKiemToan.appendByOutcome(congGhiKiemToanThanhVien, command.nguCanhTacNhanKiemToan(),
                    KiemToanHanhDongMa.BILL_DISCOUNT_APPLIED, KiemToanTaiNguyenLoai.INVOICE, command.idHoaDon(),
                    KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN);
            return KetQua.failure("AUTHORIZATION_DENIED", "Tài khoản không có quyền chuyển đối tượng thanh toán dịch vụ.");
        }
        if (command.idHoaDon() <= 0 || command.idDong() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Mã hóa đơn và mã dòng dịch vụ không hợp lệ.");
        }
        String dichBenChiTra = command.loaiBenTraDichDen() == null
                ? ""
                : command.loaiBenTraDichDen().trim().toUpperCase(Locale.ROOT);
        if ("DICH_VU".equals(dichBenChiTra) || "VIEN_PHI".equals(dichBenChiTra)) {
            dichBenChiTra = "THU_PHI";
        }
        if (!DUOC_HO_TRO_CAC_BEN_CHI_TRA.contains(dichBenChiTra)) {
            return KetQua.failure("VALIDATION_ERROR", "Đối tượng thanh toán không hợp lệ: " + command.loaiBenTraDichDen());
        }

        Optional<HoaDon> hoaDonTuyChon = hoaDonKhoLuuTruThanhVien2.findTheoId(command.idHoaDon());
        if (hoaDonTuyChon.isEmpty()) {
            return KetQua.failure("INVOICE_NOT_FOUND", "Không tìm thấy hóa đơn mã: " + command.idHoaDon());
        }
        HoaDon hoaDon = hoaDonTuyChon.get();
        if (hoaDon.getMaCoSo() != auth.idCoSo()) {
            GhiNhatKyKiemToan.appendByOutcome(congGhiKiemToanThanhVien, command.nguCanhTacNhanKiemToan(),
                    KiemToanHanhDongMa.BILL_DISCOUNT_APPLIED, KiemToanTaiNguyenLoai.INVOICE, command.idHoaDon(),
                    KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN);
            return KetQua.failure("AUTHORIZATION_DENIED", "Hóa đơn không thuộc cơ sở đang làm việc.");
        }
        if (hoaDon.getTrangThai() == TrangThaiHoaDon.DA_HUY) {
            return KetQua.failure("INVOICE_CANCELLED", "Hóa đơn đã hủy, không thể chuyển đối tượng dịch vụ.");
        }
        if (hoaDon.getSoHoaDonDienTu() != null && !hoaDon.getSoHoaDonDienTu().isBlank()) {
            return KetQua.failure("INVOICE_FINALIZED", "Hóa đơn đã phát hành điện tử, không thể chỉnh sửa đối tượng dịch vụ.");
        }

        BigDecimal tongPhieuThu = hoaDonKhoLuuTruThanhVien2.getPhieuThuTheoHoaDon(hoaDon.getId()).stream()
                .map(PhieuThu::getSoTien).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal tongHoanTra = hoaDonKhoLuuTruThanhVien2.getPhieuHoanTraTheoHoaDon(hoaDon.getId()).stream()
                .map(PhieuHoanTra::getSoTien).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (tongPhieuThu.subtract(tongHoanTra).compareTo(hoaDon.getDaThanhToan()) != 0) {
            return KetQua.failure("BILLING_BALANCE_MISMATCH", "Số đã thu chưa khớp lịch sử phiếu thu/hoàn trả. Vui lòng đối soát tại Thu ngân.");
        }

        ChiTietHoaDon dongChiTiet = hoaDon.getChiTietHoaDons().stream()
                .filter(item -> item != null && !item.isDeleted() && item.getId() != null && item.getId() == command.idDong())
                .findFirst()
                .orElse(null);
        if (dongChiTiet == null) {
            return KetQua.failure("LINE_NOT_FOUND", "Không tìm thấy dòng dịch vụ cần chuyển đối tượng.");
        }

        Map<Integer, IDuLieuThanhToanDichVuRepository.NguonDong> cacNguon =
                dichVuCongDoc.getHoaDonTheoMa(hoaDon.getId(), hoaDon.getMaLuotKham(), auth.idCoSo());
        IDuLieuThanhToanDichVuRepository.NguonDong nguon = cacNguon != null ? cacNguon.get(dongChiTiet.getId()) : null;

        BigDecimal giaDichVu = firstPositive(
                nguon != null ? nguon.giaDichVuDanhMuc() : null,
                command.giaDichVuDuPhong(),
                dongChiTiet.getDonGia());
        BigDecimal giaBhyt = firstPositive(
                nguon != null ? nguon.giaBaoHiemDanhMuc() : null,
                command.giaBaoHiemDuPhong(),
                dongChiTiet.getGiaBHYT());

        int tyLeMucHuong = 0;
        if ("BHYT".equals(dichBenChiTra) || "BHYT_DICH_VU".equals(dichBenChiTra)) {
            if (giaBhyt.signum() <= 0) {
                return KetQua.failure("BHYT_PRICE_MISSING",
                        "Dịch vụ/thuốc \"" + dongChiTiet.getMoTa() + "\" không có đơn giá BHYT trong danh mục.");
            }
            LocalDate ngayThamChieu = hoaDon.getNgayLap() != null ? hoaDon.getNgayLap().toLocalDate() : LocalDate.now();
            Optional<IDuLieuThanhToanDichVuRepository.ThongTinBaoHiemBenhNhan> theTuyChon =
                    dichVuCongDoc.getBaoHiemDangHoatDongCuaBenhNhan(hoaDon.getMaBenhNhan());
            if (theTuyChon.isPresent()) {
                var the = theTuyChon.get();
                if (!the.hasHieuLucVaoNgay(ngayThamChieu) || the.mucHuong() <= 0) {
                    return KetQua.failure("BHYT_CARD_EXPIRED",
                            "Thẻ BHYT của bệnh nhân đã hết hạn hoặc chưa đến ngày hiệu lực.");
                }
                tyLeMucHuong = the.mucHuong();
            } else if (command.tyLeMucHuongGhiDe() != null && command.tyLeMucHuongGhiDe() > 0) {
                tyLeMucHuong = command.tyLeMucHuongGhiDe();
            } else {
                return KetQua.failure("BHYT_CARD_MISSING",
                        "Bệnh nhân chưa có thông tin thẻ BHYT hợp lệ để chuyển sang đối tượng Bảo hiểm.");
            }
        }

        String truocBenChiTra = dongChiTiet.getDoiTuongThanhToan();
        dongChiTiet.applyPayerRule(dichBenChiTra, giaDichVu, giaBhyt, tyLeMucHuong);
        hoaDon.recalculateAfterPayerChange();
        hoaDon.markAsUpdated(auth.idNhanVien());
        hoaDonKhoLuuTruThanhVien2.luu(hoaDon);
        ClsVienPhiDongBo.synchronizeDebt(hoaDonKhoLuuTruThanhVien2, hoaDon, auth.idNhanVien(), null);

        GhiNhatKyKiemToan.appendByOutcome(congGhiKiemToanThanhVien, command.nguCanhTacNhanKiemToan(),
                KiemToanHanhDongMa.BILL_DISCOUNT_APPLIED, KiemToanTaiNguyenLoai.INVOICE, hoaDon.getId(),
                KiemToanKetQua.SUCCESS, null);

        return KetQua.success(new ChangeChiTietHoaDonDoiTuongBienNhan(
                hoaDon.getId(),
                dongChiTiet.getId(),
                truocBenChiTra,
                dongChiTiet.getDoiTuongThanhToan(),
                hoaDon.getTongTien(),
                hoaDon.getSoTienBaoHiemChiTra(),
                hoaDon.getTotalServiceDiscountAmount(),
                hoaDon.getSoTienBenhNhanChiTra(),
                hoaDon.getDaThanhToan(),
                hoaDon.getRemainingAmount(),
                hoaDon.getPendingRefundAmount(),
                hoaDon.getTrangThai()
        ));
    }

    private static BigDecimal firstPositive(BigDecimal... candidates) {
        if (candidates != null) {
            for (BigDecimal c : candidates) {
                if (c != null && c.signum() > 0) return c;
            }
        }
        return BigDecimal.ZERO;
    }
}
