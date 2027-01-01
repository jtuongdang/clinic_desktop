package vn.clinicmanagement.application.billing.sync;

import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.CongNoBenhNhan;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.common.enums.TrangThaiCongNo;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;

/** Dong bo vien phi chi dinh can lam sang voi hoa don luot kham. */
public final class ClsVienPhiDongBo {
    // Ma loai dong hoa don dai dien cho chi dinh can lam sang.
    public static final String CLS_DONG_CHI_TIET = "DICH_VU_CLS";

    // Cong truy cap va luu hoa don.
    private final IHoaDonRepository cacHoaDonThanhVien;

    // Tao bo dong bo voi cong hoa don bat buoc.
    public ClsVienPhiDongBo(IHoaDonRepository invoices) {
        this.cacHoaDonThanhVien = Objects.requireNonNull(invoices);
    }

    // Them chi phi chi dinh vao hoa don voi muc huong mac dinh.
    public KetQua<HoaDon> addKhoanThuDichVu(ChiDinhDichVu order, String description, int employeeId, int facilityId) {
        return addKhoanThuDichVu(order, description, BigDecimal.ZERO, false, 0, employeeId, facilityId);
    }

    // Them chi phi chi dinh va ap dung muc huong BHYT neu du dieu kien.
    public KetQua<HoaDon> addKhoanThuDichVu(ChiDinhDichVu order, String description, BigDecimal catalogBhytPrice,
                                    boolean visitIsBhyt, int bhytRate, int employeeId, int facilityId) {
        var timThay = editableInvoice(order.getMaLuotKham(), facilityId);
        if (timThay.isFailure()) return timThay;
        HoaDon hoaDon = timThay.valueOrThrow();
        if (order.getId() == null || order.getId() <= 0) {
            throw new IllegalStateException("Chỉ định phải được lưu trước khi ghi nhận chi phí.");
        }
        if (hoaDon.getChiTietHoaDons().stream().anyMatch(line -> isChiTietHoaDonTuongUng(line, order))) {
            return KetQua.success(hoaDon);
        }
        ChiTietHoaDon dongChiTiet = new ChiTietHoaDon();
        dongChiTiet.setLoaiDoiTuong(CLS_DONG_CHI_TIET);
        dongChiTiet.setMaDoiTuong(order.getId());
        dongChiTiet.setMoTa(description);
        dongChiTiet.setSoLuong(order.getSoLuong());
        dongChiTiet.setDonGia(order.getDonGia());
        dongChiTiet.setCreatedBy(employeeId);
        int tyLeHieuLuc = calculateTyLeHuongBaoHiem(hoaDon, visitIsBhyt, bhytRate);
        if (visitIsBhyt && tyLeHieuLuc > 0 && catalogBhytPrice != null && catalogBhytPrice.signum() > 0) {
            dongChiTiet.applyPayerRule("BHYT", order.getDonGia(), catalogBhytPrice, tyLeHieuLuc);
        } else {
            dongChiTiet.applyPayerRule("THU_PHI", order.getDonGia(), BigDecimal.ZERO, 0);
        }
        hoaDon.addChiTiet(dongChiTiet);
        persist(hoaDon, employeeId);
        return KetQua.success(hoaDon);
    }

    // Chon muc huong BHYT tu yeu cau, hoa don cu hoac gia tri mac dinh.
    private int calculateTyLeHuongBaoHiem(HoaDon invoice, boolean visitIsBhyt, int requestedRate) {
        if (!visitIsBhyt) return 0;
        if (requestedRate > 0) return requestedRate;
        if (invoice != null && invoice.getChiTietHoaDons() != null) {
            for (ChiTietHoaDon existing : invoice.getChiTietHoaDons()) {
                if (existing != null && !existing.isDeleted() && existing.getTyLeHuong() > 0) {
                    return existing.getTyLeHuong();
                }
            }
        }
        // Không đoán khi biết thẻ: hết hạn thì không hưởng, còn hạn thì hưởng đúng mức ghi trên thẻ.
        int theoThe = invoice == null ? -1 : cacHoaDonThanhVien.getMucHuongTheoThe(invoice.getMaBenhNhan(),
                invoice.getNgayLap() == null ? null : invoice.getNgayLap().toLocalDate());
        if (theoThe >= 0) return theoThe;
        return 80;
    }

    // Xoa mem chi phi chi dinh khoi hoa don.
    public KetQua<HoaDon> cancelPhiChiDinhDichVu(ChiDinhDichVu order, int employeeId, int facilityId) {
        var timThay = editableInvoice(order.getMaLuotKham(), facilityId);
        if (timThay.isFailure()) return timThay;
        HoaDon hoaDon = timThay.valueOrThrow();
        var dongChiTiet = hoaDon.getChiTietHoaDons().stream().filter(item -> isChiTietHoaDonTuongUng(item, order)).findFirst();
        if (dongChiTiet.isEmpty()) {
            return KetQua.failure("CHARGE_NOT_FOUND", "Chỉ định chưa có khoản phí tương ứng. Vui lòng đối soát tại thu ngân trước khi hủy.");
        }
        BigDecimal tongKeTiep = hoaDon.getChiTietHoaDons().stream()
                .filter(item -> !item.isDeleted() && item != dongChiTiet.get())
                .map(item -> item.getSoLuong().multiply(item.getDonGia()).setScale(2, RoundingMode.HALF_UP))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (hoaDon.patientAmountFor(tongKeTiep).compareTo(hoaDon.getDaThanhToan()) < 0) {
            return KetQua.failure("REFUND_REQUIRED", "Không thể hủy vì chi phí sau hủy thấp hơn số đã thu. Vui lòng liên hệ thu ngân để hoàn tiền.");
        }
        dongChiTiet.get().softDelete(employeeId);
        persist(hoaDon, employeeId);
        return KetQua.success(hoaDon);
    }

    // Tim va kiem tra hoa don co the cap nhat tai co so hien tai.
    private KetQua<HoaDon> editableInvoice(int visitId, int facilityId) {
        var timThay = cacHoaDonThanhVien.getHoaDonTheoLuotKham(visitId);
        if (timThay.isEmpty()) {
            return KetQua.failure("INVOICE_NOT_FOUND", "Lượt khám chưa có hóa đơn. Vui lòng lập hóa đơn tại thu ngân trước khi cập nhật chi phí CLS.");
        }
        HoaDon hoaDon = timThay.get();
        if (hoaDon.getMaCoSo() != facilityId) {
            return KetQua.failure("AUTH_ACCESS_DENIED", "Hóa đơn không thuộc cơ sở đang làm việc.");
        }
        if (hoaDon.getTrangThai() == TrangThaiHoaDon.DA_HUY) {
            return KetQua.failure("INVOICE_CANCELLED", "Hóa đơn lượt khám đã hủy.");
        }
        if (hoaDon.getSoHoaDonDienTu() != null && !hoaDon.getSoHoaDonDienTu().isBlank()) {
            return KetQua.failure("INVOICE_FINALIZED", "Hóa đơn đã phát hành điện tử. Vui lòng liên hệ thu ngân để điều chỉnh.");
        }
        BigDecimal tongPhieuThu = cacHoaDonThanhVien.getPhieuThuTheoHoaDon(hoaDon.getId()).stream()
                .map(vn.clinicmanagement.domain.billing.PhieuThu::getSoTien).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal tongHoanTra = cacHoaDonThanhVien.getPhieuHoanTraTheoHoaDon(hoaDon.getId()).stream()
                .map(vn.clinicmanagement.domain.billing.PhieuHoanTra::getSoTien).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (tongPhieuThu.subtract(tongHoanTra).compareTo(hoaDon.getDaThanhToan()) != 0) {
            return KetQua.failure("BILLING_BALANCE_MISMATCH", "Số đã thu chưa khớp lịch sử phiếu thu. Vui lòng đối soát tại thu ngân.");
        }
        return KetQua.success(hoaDon);
    }

    // Xac dinh dong hoa don co thuoc ve chi dinh da cho.
    private static boolean isChiTietHoaDonTuongUng(ChiTietHoaDon line, ChiDinhDichVu order) {
        return !line.isDeleted() && CLS_DONG_CHI_TIET.equals(line.getLoaiDoiTuong())
                && Objects.equals(line.getMaDoiTuong(), order.getId());
    }

    // Tinh lai tien va luu hoa don cung cong no.
    private void persist(HoaDon invoice, int employeeId) {
        invoice.recalculateCharges();
        invoice.markAsUpdated(employeeId);
        // Header version is the shared concurrency guard for payment and charge mutations.
        cacHoaDonThanhVien.luu(invoice);
        synchronizeDebt(cacHoaDonThanhVien, invoice, employeeId, null);
    }

    // Cap nhat so tien va trang thai cong no tu hoa don.
    public static TrangThaiCongNo synchronizeDebt(IHoaDonRepository invoices, HoaDon invoice,
                                                   int employeeId, LocalDate dueDate) {
        CongNoBenhNhan congNo = invoices.findCongNoTheoHoaDon(invoice.getId()).orElseGet(() -> {
            CongNoBenhNhan created = new CongNoBenhNhan();
            created.setMaHoaDon(invoice.getId());
            created.setMaBenhNhan(invoice.getMaBenhNhan());
            created.setHanThanhToan(dueDate != null ? dueDate : LocalDate.now().plusDays(30));
            created.setCreatedBy(employeeId);
            return created;
        });
        congNo.setSoTienNo(invoice.getSoTienBenhNhanChiTra());
        congNo.setSoTienDaTra(invoice.getDaThanhToan());
        congNo.setTrangThai(congNo.getSoTienConLai().signum() > 0 ? TrangThaiCongNo.DANG_NO : TrangThaiCongNo.DA_TAT_TOAN);
        congNo.markAsUpdated(employeeId);
        invoices.saveCongNo(congNo);
        return congNo.getTrangThai();
    }
}
